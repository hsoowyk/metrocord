package app.metrocord.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import app.metrocord.Log
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.sqrt

/**
 * Captura do microfone → Opus → [onFrame]; quadros recebidos → decodificador por ssrc → mixagem → alto-falante.
 * Tudo em 48 kHz mono, 20 ms por quadro. A detecção de voz evita mandar pacotes em silêncio.
 */
class AudioEngine(private val ctx: Context, private val onFrame: (ByteArray) -> Unit, private val onStopSpeaking: () -> Unit) {
    @Volatile var muted = false
    @Volatile var deafened = false
    /** Sensibilidade: nível RMS (0..32767) acima do qual consideramos voz. */
    @Volatile var threshold = 500.0
    /** Quem falou por último (para os anéis de "falando" na interface). */
    val lastHeard = ConcurrentHashMap<Long, Long>()
    @Volatile var selfSpeaking = false; private set

    private class Stream(val decoder: Long) {
        val queue = ConcurrentLinkedQueue<ShortArray>()
        var lastSeq = -1
    }
    private val streams = ConcurrentHashMap<Int, Stream>()
    @Volatile private var running = false
    private var capture: Thread? = null
    private var playback: Thread? = null
    private val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var previousMode = AudioManager.MODE_NORMAL

    var speaker: Boolean
        get() = audio.isSpeakerphoneOn
        @Suppress("DEPRECATION") set(v) { audio.isSpeakerphoneOn = v }

    fun start() {
        if (running) return
        running = true
        previousMode = audio.mode
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        capture = Thread(::captureLoop, "voz-captura").apply { priority = Thread.MAX_PRIORITY; start() }
        playback = Thread(::playbackLoop, "voz-reprodução").apply { priority = Thread.MAX_PRIORITY; start() }
    }

    fun stop() {
        running = false
        capture?.interrupt(); playback?.interrupt()
        capture?.join(500); playback?.join(500)
        streams.values.forEach { Opus.decoderDestroy(it.decoder) }; streams.clear()
        audio.mode = previousMode
        @Suppress("DEPRECATION") audio.isSpeakerphoneOn = false
    }

    /** Quadro Opus recebido de [userId]. Decodifica já, com ocultação de perda para buracos curtos. */
    fun push(userId: Long, ssrc: Int, opus: ByteArray, sequence: Int) {
        lastHeard[userId] = System.currentTimeMillis()
        if (deafened) return
        val st = streams.getOrPut(ssrc) { Stream(Opus.decoderCreate(1)) }
        synchronized(st) {
            if (st.lastSeq >= 0) {
                val gap = (sequence - st.lastSeq - 1) and 0xFFFF
                if (gap in 1..3) repeat(gap) { decode(st, null) }
            }
            st.lastSeq = sequence
            decode(st, opus)
            while (st.queue.size > 12) st.queue.poll() // atraso demais: descarta o mais antigo
        }
    }

    private fun decode(st: Stream, data: ByteArray?) {
        val pcm = ShortArray(Opus.FRAME * 6)
        val n = Opus.decode(st.decoder, data, 0, data?.size ?: 0, pcm, pcm.size)
        if (n > 0) {
            var i = 0
            while (i < n) { st.queue.add(pcm.copyOfRange(i, minOf(n, i + Opus.FRAME)).let { if (it.size < Opus.FRAME) it.copyOf(Opus.FRAME) else it }); i += Opus.FRAME }
        }
    }

    @SuppressLint("MissingPermission")
    private fun captureLoop() {
        val min = AudioRecord.getMinBufferSize(Opus.RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = try {
            AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, Opus.RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, Opus.FRAME * 8))
        } catch (e: Exception) { Log.e("voz", "microfone indisponível: ${e.message}"); return }
        if (rec.state != AudioRecord.STATE_INITIALIZED) { Log.e("voz", "microfone não inicializou"); rec.release(); return }
        val aec = if (AcousticEchoCanceler.isAvailable()) runCatching { AcousticEchoCanceler.create(rec.audioSessionId)?.apply { enabled = true } }.getOrNull() else null
        val ns = if (NoiseSuppressor.isAvailable()) runCatching { NoiseSuppressor.create(rec.audioSessionId)?.apply { enabled = true } }.getOrNull() else null
        val enc = Opus.encoderCreate(1, 64_000)
        val pcm = ShortArray(Opus.FRAME)
        var hangover = 0
        try {
            rec.startRecording()
            while (running) {
                var read = 0
                while (read < pcm.size && running) { val r = rec.read(pcm, read, pcm.size - read); if (r <= 0) break; read += r }
                if (read < pcm.size) continue
                val loud = !muted && rms(pcm) > threshold
                // Mantém ~300 ms depois da última sílaba para não cortar finais de palavra.
                hangover = if (loud) 15 else (hangover - 1).coerceAtLeast(0)
                val talking = hangover > 0
                if (talking) Opus.encode(enc, pcm, Opus.FRAME)?.let(onFrame)
                if (selfSpeaking && !talking) onStopSpeaking()
                selfSpeaking = talking
            }
        } catch (e: Exception) {
            Log.e("voz", "captura: ${e.message}")
        } finally {
            runCatching { rec.stop() }; rec.release(); aec?.release(); ns?.release(); Opus.encoderDestroy(enc)
        }
    }

    private fun playbackLoop() {
        val min = AudioTrack.getMinBufferSize(Opus.RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(Opus.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setBufferSizeInBytes(maxOf(min, Opus.FRAME * 2 * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        val mix = IntArray(Opus.FRAME)
        val out = ShortArray(Opus.FRAME)
        try {
            track.play()
            while (running) {
                java.util.Arrays.fill(mix, 0)
                if (!deafened) streams.values.forEach { st -> st.queue.poll()?.let { f -> for (i in 0 until Opus.FRAME) mix[i] += f[i].toInt() } }
                for (i in 0 until Opus.FRAME) out[i] = mix[i].coerceIn(-32768, 32767).toShort()
                track.write(out, 0, out.size) // bloqueia ~20 ms: é o relógio da reprodução
            }
        } catch (e: Exception) {
            Log.e("voz", "reprodução: ${e.message}")
        } finally {
            runCatching { track.stop() }; track.release()
        }
    }

    companion object {
        fun rms(pcm: ShortArray): Double {
            var sum = 0.0
            for (s in pcm) sum += s.toDouble() * s
            return sqrt(sum / pcm.size)
        }
    }
}
