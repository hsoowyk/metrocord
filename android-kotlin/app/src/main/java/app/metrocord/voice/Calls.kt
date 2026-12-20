package app.metrocord.voice

import kotlinx.coroutines.launch
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.metrocord.Client
import app.metrocord.Log
import app.metrocord.net.Rest
import app.metrocord.net.json
import app.metrocord.net.toJsonArray
import org.json.JSONObject

/**
 * Chamada atual (uma por vez, como no Discord): pede a entrada pelo gateway principal (op 4),
 * espera VOICE_STATE_UPDATE (nossa sessão) e VOICE_SERVER_UPDATE (servidor e token) e então
 * abre a [VoiceSession]. Também acompanha chamadas recebidas em DMs (CALL_CREATE/UPDATE/DELETE).
 */
object Calls {
    enum class Phase { IDLE, JOINING, CONNECTING, CONNECTED, RECONNECTING }

    var channelId by mutableStateOf<Long?>(null); private set
    var guildId by mutableStateOf<Long?>(null); private set
    var phase by mutableStateOf(Phase.IDLE); private set
    var e2ee by mutableStateOf(false); private set
    var muted by mutableStateOf(false); private set
    var deafened by mutableStateOf(false); private set
    var speaker by mutableStateOf(false); private set
    var lastError by mutableStateOf<String?>(null)
    /** Chamadas tocando em DMs: canal → quem está sendo chamado. */
    val ringing = mutableStateMapOf<Long, List<Long>>()
    /** Último efeito (emoji) de cada participante, com a hora, para mostrar sobre o avatar. */
    val effects = mutableStateMapOf<Long, Pair<String, Long>>()

    private lateinit var ctx: Context
    private var voiceSessionId: String? = null
    private var server: Pair<String, String>? = null // endpoint, token
    private var session: VoiceSession? = null
    private var engine: AudioEngine? = null

    /** Só para testes: o Robolectric não carrega a biblioteca nativa. */
    @androidx.annotation.VisibleForTesting var forceSupported = false
    val supported get() = forceSupported || Dave.available
    val active get() = channelId != null

    fun init(context: Context) { ctx = context.applicationContext }

    /** Hora em que [userId] foi ouvido pela última vez (para o anel de "falando"). */
    fun lastHeard(userId: Long): Long = if (userId == Client.store.me?.id) { if (engine?.selfSpeaking == true) System.currentTimeMillis() else 0 } else engine?.lastHeard?.get(userId) ?: 0

    fun join(guildId: Long?, channelId: Long) {
        if (!supported) { Client.toast("Chamadas não são suportadas neste aparelho (biblioteca nativa indisponível)"); return }
        if (this.channelId == channelId && phase != Phase.IDLE) return
        if (this.channelId != null) teardown()
        Log.i("voz", "entrando em $channelId (servidor ${guildId ?: "DM"})")
        this.channelId = channelId; this.guildId = guildId
        lastError = null; e2ee = false; voiceSessionId = null; server = null
        phase = Phase.JOINING
        Client.updateVoiceState(guildId, channelId, muted, deafened)
        CallService.start(ctx)
    }

    /** Começa uma chamada em DM/grupo e toca para os outros. */
    fun startDmCall(channelId: Long) {
        join(null, channelId)
        Client.act { Rest.request("POST", "/channels/$channelId/call/ring", json("recipients" to null)) }
    }

    fun accept(channelId: Long) { ringing.remove(channelId); join(null, channelId) }

    fun decline(channelId: Long) {
        ringing.remove(channelId)
        val me = Client.store.me?.id ?: return
        Client.act { Rest.request("POST", "/channels/$channelId/call/stop-ringing", json("recipients" to listOf(me.toString()).toJsonArray())) }
    }

    fun leave() {
        if (channelId == null) return
        Log.i("voz", "saindo da chamada")
        Client.updateVoiceState(null, null, muted, deafened)
        teardown()
    }

    private fun teardown() {
        session?.close(); session = null
        engine?.stop(); engine = null
        channelId = null; guildId = null; phase = Phase.IDLE; e2ee = false
        voiceSessionId = null; server = null
        CallService.stop(ctx)
    }

    fun toggleMute() {
        muted = !muted
        if (!muted && deafened) deafened = false
        engine?.muted = muted; engine?.deafened = deafened
        channelId?.let { Client.updateVoiceState(guildId, it, muted, deafened) }
    }

    fun toggleDeafen() {
        deafened = !deafened
        if (deafened) muted = true
        engine?.muted = muted; engine?.deafened = deafened
        channelId?.let { Client.updateVoiceState(guildId, it, muted, deafened) }
    }

    fun sendEffect(emoji: String) {
        val ch = channelId ?: return
        Client.act { app.metrocord.net.Endpoints.sendVoiceChannelEffect(ch, json("emoji_name" to emoji, "animation_type" to 1, "animation_id" to 0)) }
    }

    fun sendSound(soundId: Long, sourceGuildId: Long?) {
        val ch = channelId ?: return
        Client.act { app.metrocord.net.Endpoints.sendSoundboardSound(ch, json("sound_id" to soundId.toString(), "source_guild_id" to sourceGuildId?.toString())) }
    }

    /** Palco: levantar a mão (ou baixar). */
    fun requestToSpeak(raise: Boolean) {
        val ch = channelId ?: return; val g = guildId ?: return
        Client.act { app.metrocord.net.Endpoints.modifyCurrentUserVoiceState(g, json("channel_id" to ch.toString(), "request_to_speak_timestamp" to if (raise) java.time.Instant.now().toString() else null)) }
    }

    /** Palco: virar ouvinte (ou falar, para quem tem permissão). */
    fun setSuppressed(suppress: Boolean) {
        val ch = channelId ?: return; val g = guildId ?: return
        Client.act { app.metrocord.net.Endpoints.modifyCurrentUserVoiceState(g, json("channel_id" to ch.toString(), "suppress" to suppress)) }
    }

    fun toggleSpeaker() { speaker = !speaker; engine?.speaker = speaker }

    /** Eventos do gateway principal relevantes para voz. Chamado na thread principal. */
    fun onDispatch(t: String, d: JSONObject) {
        val me = Client.store.me?.id ?: return
        when (t) {
            "VOICE_STATE_UPDATE" -> {
                if (d.optString("user_id").toLongOrNull() != me) return
                val ch = d.optString("channel_id").toLongOrNull()
                if (ch == null) { if (channelId != null && phase != Phase.JOINING) { Log.i("voz", "removido da chamada pelo servidor"); teardown() }; return }
                if (ch != channelId) return
                voiceSessionId = d.optString("session_id").ifBlank { null }
                maybeConnect()
            }
            "VOICE_SERVER_UPDATE" -> {
                val target = d.optString("guild_id").toLongOrNull() ?: d.optString("channel_id").toLongOrNull()
                if (target != (guildId ?: channelId)) return
                val endpoint = d.optString("endpoint").ifBlank { null }
                if (endpoint == null) { Log.w("voz", "servidor de voz indisponível, aguardando"); return }
                server = endpoint to d.getString("token")
                // Troca de servidor no meio da chamada: reconecta do zero.
                session?.close(); session = null
                maybeConnect()
            }
            "CALL_CREATE", "CALL_UPDATE" -> {
                val ch = d.optString("channel_id").toLongOrNull() ?: return
                val list = d.optJSONArray("ringing")?.let { a -> (0 until a.length()).mapNotNull { a.optString(it).toLongOrNull() } }.orEmpty()
                if (me in list && channelId != ch) ringing[ch] = list else ringing.remove(ch)
            }
            "VOICE_CHANNEL_EFFECT_SEND" -> {
                if (d.optString("channel_id").toLongOrNull() != channelId) return
                val uid = d.optString("user_id").toLongOrNull() ?: return
                d.optJSONObject("emoji")?.let { e -> effects[uid] = (e.optString("name").takeIf { it.isNotBlank() && it != "null" } ?: "✨") to System.currentTimeMillis() }
                // O soundboard é tocado por cada cliente ao receber o efeito.
                d.optString("sound_id").toLongOrNull()?.takeIf { !deafened }?.let { app.metrocord.ui.playSound(it, d.optDouble("sound_volume", 1.0).toFloat()) }
            }
            "CALL_DELETE" -> {
                val ch = d.optString("channel_id").toLongOrNull() ?: return
                ringing.remove(ch)
                if (ch == channelId) { Log.i("voz", "chamada encerrada"); teardown() }
            }
        }
    }

    private fun maybeConnect() {
        val ch = channelId ?: return
        val sid = voiceSessionId ?: return
        val (endpoint, token) = server ?: return
        val me = Client.store.me?.id ?: return
        if (session != null) return
        phase = Phase.CONNECTING
        val eng = engine ?: AudioEngine(ctx, onFrame = { session?.send(it) }, onStopSpeaking = { session?.sendSilence() }).also {
            it.muted = muted; it.deafened = deafened; engine = it
        }
        val s = VoiceSession(guildId ?: ch, ch, me, sid, token, endpoint, object : VoiceSession.Listener {
            override fun onState(state: VoiceSession.State, reason: String?) = Client.scope.launchMain {
                when (state) {
                    VoiceSession.State.CONNECTED -> { phase = Phase.CONNECTED; eng.start(); eng.speaker = speaker }
                    VoiceSession.State.RECONNECTING -> phase = Phase.RECONNECTING
                    VoiceSession.State.CONNECTING -> phase = Phase.CONNECTING
                    VoiceSession.State.CLOSED -> if (reason != null) { lastError = reason; Client.toast(reason); leave() }
                }
            }
            override fun onE2ee(enabled: Boolean) = Client.scope.launchMain { e2ee = enabled }
            override fun onAudio(userId: Long, ssrc: Int, opus: ByteArray, sequence: Int) = eng.push(userId, ssrc, opus, sequence)
        })
        session = s
        s.start()
    }

    /** Código de privacidade da chamada (30 dígitos), derivado do autenticador do epoch MLS. */
    fun verificationCode(): String? = session?.dave?.epochAuthenticator()?.let { displayableCode(it) }

    /** Mesmo algoritmo da libdave (generateDisplayableCode): grupos de 5 bytes → 5 dígitos. */
    fun displayableCode(data: ByteArray, length: Int = 30, group: Int = 5): String? {
        if (data.size < length || length % group != 0) return null
        val mod = java.math.BigInteger.TEN.pow(group)
        return (0 until length step group).joinToString(" ") { i ->
            var v = java.math.BigInteger.ZERO
            for (j in 0 until group) v = v.shiftLeft(8).or(java.math.BigInteger.valueOf((data[i + j].toLong() and 0xff)))
            v.mod(mod).toString().padStart(group, '0')
        }
    }

    private fun kotlinx.coroutines.CoroutineScope.launchMain(block: () -> Unit) {
        launch(kotlinx.coroutines.Dispatchers.Main) { block() }
    }
}
