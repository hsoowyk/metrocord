package app.metrocord.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.Inflater
import kotlin.random.Random

/**
 * Conexão com o Gateway (v9, JSON, zlib-stream). Faz heartbeat, resume e reconexão automática.
 * Os eventos de dispatch são entregues ao [onDispatch] já decodificados, na thread do OkHttp.
 */
class Gateway(
    private val onDispatch: (String, JSONObject) -> Unit,
    private val onState: (State, String?) -> Unit,
) {
    enum class State { DISCONNECTED, CONNECTING, CONNECTED, AUTH_FAILED }

    companion object {
        @Volatile var URL = "wss://gateway.discord.gg/?encoding=json&v=9&compress=zlib-stream"
        // LAZY_USER_NOTES | NO_AFFINE_USER_IDS | VERSIONED_READ_STATES | VERSIONED_USER_GUILD_SETTINGS | DEDUPE_USER_OBJECTS
        const val CAPABILITIES = 1 or 2 or 4 or 8 or 16
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var ws: WebSocket? = null
    private var heartbeat: Job? = null
    private var reconnectJob: Job? = null
    private var inflater = Inflater()
    private val buffer = ByteArrayOutputStream()
    @Volatile private var seq: Long? = null
    @Volatile private var sessionId: String? = null
    @Volatile private var resumeUrl: String? = null
    @Volatile private var acked = true
    @Volatile private var stopped = true
    @Volatile var state = State.DISCONNECTED; private set
    private var attempts = 0
    private var token: String = ""
    private var generation = 0

    var initialStatus: String = "online"

    fun start(token: String) {
        this.token = token
        stopped = false
        connect(resume = false)
    }

    fun stop() {
        stopped = true
        heartbeat?.cancel(); reconnectJob?.cancel()
        ws?.close(1000, null); ws = null
        sessionId = null; seq = null
        setState(State.DISCONNECTED, null)
    }

    /** Força uma reconexão (por exemplo, quando a rede volta). */
    fun poke() {
        if (stopped) return
        // Já conectando: não derruba a tentativa em andamento (antes o app abria 3 conexões ao iniciar).
        if (state == State.CONNECTING) return
        if (state != State.CONNECTED) { reconnectJob?.cancel(); attempts = 0; connect(resume = sessionId != null); return }
        // Conexão "conectada" pode estar morta (ex.: app em segundo plano, troca de rede):
        // manda um heartbeat e, se não houver ACK em alguns segundos, reconecta e retoma a sessão.
        acked = false
        val gen = generation
        if (!send(1, seq)) { closed(-1, "socket fechado"); return }
        scope.launch {
            delay(6_000)
            if (gen == generation && !acked && !stopped) {
                app.metrocord.Log.w("gateway", "sem ACK após verificação; reconectando")
                ws?.cancel(); closed(-1, "conexão inativa")
            }
        }
    }

    private fun setState(s: State, msg: String?) { state = s; app.metrocord.Log.i("gateway", "estado: $s${msg?.let { " ($it)" } ?: ""}"); onState(s, msg) }

    private fun connect(resume: Boolean) {
        heartbeat?.cancel()
        ws?.cancel()
        inflater = Inflater(); buffer.reset()
        if (!resume) { sessionId = null; seq = null }
        val url = if (resume && resumeUrl != null) "$resumeUrl/?encoding=json&v=9&compress=zlib-stream" else URL
        setState(State.CONNECTING, null)
        val gen = ++generation
        val req = Request.Builder().url(url).header("User-Agent", Rest.userAgent).header("Origin", "https://discord.com").build()
        ws = Rest.client.newWebSocket(req, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                if (gen != generation) return
                buffer.write(bytes.toByteArray())
                val n = buffer.size()
                val arr = buffer.toByteArray()
                if (n < 4 || arr[n - 4] != 0.toByte() || arr[n - 3] != 0.toByte() || arr[n - 2] != 0xff.toByte() || arr[n - 1] != 0xff.toByte()) return
                buffer.reset()
                inflater.setInput(arr)
                val out = ByteArrayOutputStream(maxOf(n * 4, 1024))
                val chunk = ByteArray(64 * 1024)
                while (true) {
                    val r = inflater.inflate(chunk)
                    if (r <= 0) break
                    out.write(chunk, 0, r)
                }
                handle(out.toString(Charsets.UTF_8.name()))
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (gen == generation) handle(text)
            }

            override fun onOpen(webSocket: WebSocket, response: Response) {
                app.metrocord.Log.i("gateway", "conectado a ${response.request.url.host} (resume=$resume)")
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                app.metrocord.Log.w("gateway", "fechando: $code $reason")
                webSocket.close(code, null)
                if (gen == generation) closed(code, reason)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                app.metrocord.Log.w("gateway", "falha: ${t.javaClass.simpleName}: ${t.message} (http ${response?.code})")
                if (gen == generation) closed(-1, t.message ?: "falha de rede")
            }
        })
    }

    private fun closed(code: Int, reason: String) {
        heartbeat?.cancel()
        if (stopped) return
        when (code) {
            4004 -> { stopped = true; setState(State.AUTH_FAILED, "Token inválido"); return }
            4007, 4009 -> { sessionId = null; seq = null }
            4010, 4011, 4012, 4013, 4014 -> { stopped = true; setState(State.DISCONNECTED, reason); return }
        }
        setState(State.DISCONNECTED, reason)
        scheduleReconnect()
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        val wait = minOf(30_000L, 1000L * (1L shl minOf(attempts, 5))) + Random.nextLong(500)
        attempts++
        reconnectJob = scope.launch { delay(wait); if (!stopped) connect(resume = sessionId != null) }
    }

    private fun handle(text: String) {
        val o = runCatching { JSONObject(text) }.getOrElse { app.metrocord.Log.e("gateway", "JSON inválido (${text.length} bytes): ${text.take(200)}", it); return }
        if (!o.isNull("s")) seq = o.optLong("s")
        when (o.optInt("op", -1)) {
            0 -> {
                val t = o.optString("t")
                val d = o.optJSONObject("d") ?: o.optJSONArray("d")?.let { JSONObject().put("_array", it) } ?: JSONObject()
                when (t) {
                    "READY" -> {
                        sessionId = d.optString("session_id"); resumeUrl = d.str("resume_gateway_url")
                        attempts = 0; setState(State.CONNECTED, null)
                    }
                    "RESUMED" -> { attempts = 0; setState(State.CONNECTED, null) }
                }
                app.metrocord.Log.v("gateway", "← $t #$seq ${if (app.metrocord.Log.verbose) text.take(1500) else ""}")
                if (t == "READY" || t == "RESUMED") app.metrocord.Log.i("gateway", "← $t (${text.length / 1024} KB)")
                runCatching { onDispatch(t, d) }.onFailure { app.metrocord.Log.e("gateway", "erro ao entregar $t", it) }
            }
            1 -> send(1, seq)
            7 -> { app.metrocord.Log.i("gateway", "servidor pediu reconexão (op 7)"); scope.launch { connect(resume = true) } }
            9 -> {
                val resumable = o.optBoolean("d")
                app.metrocord.Log.w("gateway", "sessão inválida (op 9), resumable=$resumable")
                if (!resumable) { sessionId = null; seq = null }
                scope.launch { delay(1000L + Random.nextLong(4000)); connect(resume = resumable) }
            }
            10 -> {
                val interval = o.optJSONObject("d")?.optLong("heartbeat_interval") ?: 41250L
                acked = true
                heartbeat?.cancel()
                heartbeat = scope.launch {
                    delay((interval * Random.nextDouble()).toLong())
                    while (isActive) {
                        if (!acked) { ws?.cancel(); closed(-1, "heartbeat sem resposta"); return@launch }
                        acked = false
                        send(1, seq)
                        delay(interval)
                    }
                }
                val sid = sessionId; val s = seq
                if (sid != null && s != null) {
                    send(6, json("token" to token, "session_id" to sid, "seq" to s))
                } else {
                    send(2, json(
                        "token" to token,
                        "capabilities" to CAPABILITIES,
                        "properties" to Rest.properties(),
                        "presence" to json("status" to initialStatus, "since" to 0, "activities" to org.json.JSONArray(), "afk" to false),
                        "compress" to false,
                        "client_state" to json("guild_versions" to JSONObject()),
                    ))
                }
            }
            11 -> acked = true
        }
    }

    fun send(op: Int, d: Any?): Boolean {
        if (op != 1) app.metrocord.Log.d("gateway", "→ op $op ${if (op == 2 || op == 6) "(identificação)" else d.toString().take(300)}")
        val ok = ws?.send(JSONObject().put("op", op).put("d", d ?: JSONObject.NULL).toString()) ?: false
        if (!ok && op != 1) app.metrocord.Log.w("gateway", "não foi possível enviar op $op (sem conexão)")
        return ok
    }

    // ---------- comandos enviados ao Gateway ----------

    fun updatePresence(status: String, activities: org.json.JSONArray = org.json.JSONArray(), afk: Boolean = false) =
        send(3, json("status" to status, "since" to 0, "activities" to activities, "afk" to afk))

    /** Inscreve-se em um servidor (digitação, atividades, threads e a lista de membros de um canal). */
    fun subscribeGuild(guildId: Long, channelId: Long?, ranges: Int = 1) {
        val sub = json("typing" to true, "activities" to true, "threads" to true, "member_updates" to true)
        if (channelId != null) {
            val r = org.json.JSONArray()
            for (i in 0 until ranges) r.put(jsonArrayOf(i * 100, i * 100 + 99))
            sub.put("channels", JSONObject().put(channelId.toString(), r))
        }
        send(37, json("subscriptions" to JSONObject().put(guildId.toString(), sub)))
    }

    fun requestMembers(guildId: Long, userIds: List<Long> = emptyList(), query: String? = null, limit: Int = 0) {
        val d = json("guild_id" to jsonArrayOf(guildId.toString()), "presences" to true, "limit" to limit)
        if (userIds.isNotEmpty()) d.put("user_ids", userIds.map { it.toString() }.toJsonArray()) else d.put("query", query ?: "")
        send(8, d)
    }

    fun voiceState(guildId: Long?, channelId: Long?, mute: Boolean, deaf: Boolean) =
        send(4, json("guild_id" to guildId?.toString(), "channel_id" to channelId?.toString(), "self_mute" to mute, "self_deaf" to deaf, "self_video" to false))

    fun requestCallConnect(channelId: Long) = send(13, json("channel_id" to channelId.toString()))
}
