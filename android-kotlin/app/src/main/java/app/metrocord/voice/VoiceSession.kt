package app.metrocord.voice

import app.metrocord.Log
import app.metrocord.net.Rest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap

/**
 * Uma conexão de voz: gateway de voz (WebSocket v8), UDP com RTP cifrado e DAVE.
 * O áudio entra e sai por [AudioSink]/[send]; quem decide o que tocar é o [AudioEngine].
 */
class VoiceSession(
    private val serverId: Long,
    private val channelId: Long,
    private val userId: Long,
    private val sessionId: String,
    private val token: String,
    endpoint: String,
    private val listener: Listener,
) {
    enum class State { CONNECTING, CONNECTED, RECONNECTING, CLOSED }

    interface Listener {
        fun onState(state: State, reason: String?)
        fun onE2ee(enabled: Boolean) {}
        fun onSpeaking(userId: Long, speaking: Boolean) {}
        /** Quadro Opus já decifrado de [userId] (ssrc para separar decodificadores). */
        fun onAudio(userId: Long, ssrc: Int, opus: ByteArray, sequence: Int)
    }

    companion object {
        const val VERSION = 8
        /** Códigos de fechamento em que não adianta tentar de novo. */
        val FATAL = setOf(4004, 4006, 4011, 4012, 4014, 4016, 4017, 4022)
    }

    private val url = (if (endpoint.startsWith("ws://")) endpoint else "wss://" + endpoint.removePrefix("wss://")).removeSuffix("/") + "/?v=$VERSION"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var ws: WebSocket? = null
    private var heartbeat: Job? = null
    @Volatile private var seq = -1
    @Volatile private var resumable = false
    @Volatile private var attempts = 0
    @Volatile var state = State.CONNECTING; private set
    @Volatile var closed = false; private set

    private var udp: DatagramSocket? = null
    private var server: InetSocketAddress? = null
    @Volatile var ssrc = 0; private set
    @Volatile private var crypto: RtpCrypto? = null
    private var sequence = 0
    private var timestamp = 0
    val ssrcUsers = ConcurrentHashMap<Int, Long>()
    private var speakingSent = false

    val dave: DaveHandler? = if (Dave.available) DaveHandler(userId, channelId, ::sendJson, ::sendBinary).also { d -> d.onE2eeChanged = { listener.onE2ee(it) } } else null

    fun start() { connect(resume = false) }

    private fun setState(s: State, reason: String? = null) {
        if (state == s && reason == null) return
        state = s
        Log.i("voz", "estado: $s${reason?.let { " ($it)" } ?: ""}")
        listener.onState(s, reason)
    }

    private fun connect(resume: Boolean) {
        if (closed) return
        Log.i("voz", "conectando a $url (resume=$resume)")
        val req = Request.Builder().url(url).header("User-Agent", Rest.userAgent).build()
        ws = Rest.client.newWebSocket(req, Ws(resume))
    }

    private fun sendJson(op: Int, d: Any) {
        val ok = ws?.send(JSONObject().put("op", op).put("d", d).toString()) ?: false
        if (op != 3) Log.d("voz", "→ op $op${if (ok) "" else " (falhou)"}")
    }

    private fun sendBinary(op: Int, data: ByteArray) {
        val ok = ws?.send((byteArrayOf(op.toByte()) + data).toByteString()) ?: false
        Log.d("voz", "→ op $op binário (${data.size} bytes)${if (ok) "" else " (falhou)"}")
    }

    private inner class Ws(private val resume: Boolean) : WebSocketListener() {
        override fun onMessage(webSocket: WebSocket, text: String) {
            if (webSocket !== ws) return
            val o = runCatching { JSONObject(text) }.getOrNull() ?: return
            if (o.has("seq")) seq = o.optInt("seq", seq)
            val d = o.optJSONObject("d") ?: JSONObject()
            try { handle(o.optInt("op", -1), d, o) } catch (e: Exception) { Log.e("voz", "erro no op ${o.optInt("op")}: ${e.message}") }
        }

        override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
            if (webSocket !== ws) return
            val b = bytes.toByteArray()
            if (b.size < 3) return
            seq = ((b[0].toInt() and 0xff) shl 8) or (b[1].toInt() and 0xff)
            val op = b[2].toInt() and 0xff
            Log.d("voz", "← op $op binário (${b.size - 3} bytes)")
            try { dave?.onBinary(op, b, 3) } catch (e: Exception) { Log.e("voz", "DAVE op $op: ${e.message}") }
        }

        private fun handle(op: Int, d: JSONObject, raw: JSONObject) {
            when (op) {
                8 -> { // Hello
                    val interval = d.optDouble("heartbeat_interval", 13_750.0).toLong()
                    heartbeat?.cancel()
                    heartbeat = scope.launch { while (isActive) { delay(interval); sendJson(3, JSONObject().put("t", System.currentTimeMillis()).put("seq_ack", seq)) } }
                    if (resume) sendJson(7, JSONObject().put("server_id", serverId.toString()).put("session_id", sessionId).put("token", token).put("seq_ack", seq))
                    else sendJson(0, JSONObject().put("server_id", serverId.toString()).put("user_id", userId.toString()).put("session_id", sessionId)
                        .put("token", token).put("max_dave_protocol_version", Dave.maxVersion))
                }
                2 -> { // Ready
                    ssrc = d.getInt("ssrc")
                    val modes = d.optJSONArray("modes")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty()
                    if (RtpCrypto.MODE !in modes) { fail("modo de criptografia não suportado: $modes"); return }
                    dave?.assignSsrc(ssrc)
                    scope.launch { discover(d.getString("ip"), d.getInt("port")) }
                }
                4 -> { // Session Description
                    val k = d.getJSONArray("secret_key")
                    crypto = RtpCrypto(ByteArray(k.length()) { k.getInt(it).toByte() })
                    resumable = true; attempts = 0
                    dave?.onSessionDescription(d.optInt("dave_protocol_version", 0))
                    setSpeaking(true)
                    setState(State.CONNECTED)
                    scope.launch { receiveLoop() }
                }
                5 -> { // Speaking
                    val uid = d.optString("user_id").toLongOrNull() ?: return
                    ssrcUsers[d.optInt("ssrc")] = uid
                    dave?.usersConnected(listOf(uid))
                    listener.onSpeaking(uid, d.optInt("speaking") != 0)
                }
                6 -> {} // Heartbeat ACK
                9 -> { attempts = 0; setState(State.CONNECTED) } // Resumed
                DaveHandler.OP_CLIENTS_CONNECT, DaveHandler.OP_CLIENT_DISCONNECT -> {
                    if (op == DaveHandler.OP_CLIENT_DISCONNECT) d.optString("user_id").toLongOrNull()?.let { u -> ssrcUsers.entries.removeAll { it.value == u }; listener.onSpeaking(u, false) }
                    dave?.onJson(op, d)
                }
                DaveHandler.OP_PREPARE_TRANSITION, DaveHandler.OP_EXECUTE_TRANSITION, DaveHandler.OP_PREPARE_EPOCH -> dave?.onJson(op, d)
                else -> Log.v("voz", "← op $op ${raw.toString().take(200)}")
            }
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(1000, null) }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) { if (webSocket === ws) lost(code, reason) }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { if (webSocket === ws) lost(-1, t.message ?: "falha") }
    }

    private fun lost(code: Int, reason: String) {
        heartbeat?.cancel()
        if (closed) return
        Log.w("voz", "gateway de voz fechou: $code $reason")
        when {
            code == 4017 -> fail("Esta chamada exige criptografia de ponta a ponta (DAVE), indisponível neste aparelho")
            code in FATAL -> fail(when (code) { 4014, 4022 -> "Você foi desconectado da chamada"; 4006 -> "Sessão de voz inválida"; else -> "Conexão de voz encerrada ($code)" })
            attempts >= 5 -> fail("Não foi possível reconectar à voz")
            else -> {
                attempts++
                setState(State.RECONNECTING)
                scope.launch { delay(1000L * attempts); connect(resume = resumable && code != 4009) }
            }
        }
    }

    private fun fail(reason: String) {
        Log.e("voz", reason)
        close()
        listener.onState(State.CLOSED, reason)
    }

    // --------------------------------------------------------------- UDP

    private fun discover(ip: String, port: Int) {
        try {
            udp?.close()
            val s = DatagramSocket().apply { soTimeout = 3000 }
            udp = s
            server = InetSocketAddress(ip, port)
            val req = IpDiscovery.request(ssrc)
            val buf = ByteArray(128)
            var mine: Pair<String, Int>? = null
            repeat(3) {
                if (mine != null) return@repeat
                s.send(DatagramPacket(req, req.size, server))
                val p = DatagramPacket(buf, buf.size)
                runCatching { s.receive(p); mine = IpDiscovery.parse(buf, p.length) }
            }
            val (myIp, myPort) = mine ?: run { fail("Sem resposta do servidor de voz (UDP bloqueado?)"); return }
            s.soTimeout = 0
            Log.i("voz", "UDP pronto, endereço externo $myIp:$myPort")
            sendJson(1, JSONObject().put("protocol", "udp").put("data", JSONObject().put("address", myIp).put("port", myPort).put("mode", RtpCrypto.MODE)))
        } catch (e: Exception) {
            fail("Falha no UDP: ${e.message}")
        }
    }

    private fun receiveLoop() {
        val s = udp ?: return
        val buf = ByteArray(2048)
        while (!closed && !s.isClosed) {
            val p = DatagramPacket(buf, buf.size)
            try { s.receive(p) } catch (e: Exception) { break }
            val c = crypto ?: continue
            val pkt = c.open(buf, p.length) ?: continue
            if (pkt.payloadType != RtpCrypto.PAYLOAD_OPUS) continue
            val uid = ssrcUsers[pkt.ssrc] ?: continue
            val frame = dave?.decrypt(uid, pkt.payload) ?: if (dave == null) pkt.payload else null
            if (frame == null || frame.isEmpty()) continue
            listener.onAudio(uid, pkt.ssrc, frame, pkt.sequence)
        }
    }

    private fun setSpeaking(on: Boolean) {
        if (speakingSent == on) return
        speakingSent = on
        sendJson(5, JSONObject().put("speaking", if (on) 1 else 0).put("delay", 0).put("ssrc", ssrc))
    }

    /** Envia um quadro Opus de 20 ms (cifrado com DAVE e depois no transporte). */
    fun send(opus: ByteArray) {
        if (state != State.CONNECTED) return
        val c = crypto ?: return
        val s = udp ?: return
        val dst = server ?: return
        val frame = dave?.encrypt(ssrc, opus) ?: if (dave == null) opus else return
        sequence = (sequence + 1) and 0xFFFF
        timestamp += Opus.FRAME
        val pkt = c.seal(sequence, timestamp, ssrc, frame)
        runCatching { s.send(DatagramPacket(pkt, pkt.size, dst)) }
    }

    /** Ao parar de falar: 5 quadros de silêncio evitam interpolação estranha do outro lado. */
    fun sendSilence() = repeat(5) { send(Opus.SILENCE) }

    fun close() {
        if (closed) return
        closed = true
        heartbeat?.cancel()
        ws?.close(1000, null); ws = null
        udp?.close(); udp = null
        dave?.close()
        scope.cancel()
        state = State.CLOSED
    }
}
