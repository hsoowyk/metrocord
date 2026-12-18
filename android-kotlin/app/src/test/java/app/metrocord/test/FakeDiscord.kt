package app.metrocord.test

import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.Buffer
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.Deflater

/**
 * Servidor Discord falso: REST (/api/v9), CDN (imagens geradas) e Gateway (WebSocket com zlib-stream).
 * Registra tudo o que o app envia para os testes conferirem.
 */
class FakeDiscord : AutoCloseable {
    data class Req(val method: String, val path: String, val query: String?, val body: String, val headers: Map<String, String>)

    val server = MockWebServer()
    val requests = CopyOnWriteArrayList<Req>()
    val gatewayOps = CopyOnWriteArrayList<JSONObject>()
    @Volatile var socket: WebSocket? = null
    @Volatile var allowResume = true
    @Volatile var compress = true
    val connections = AtomicInteger()
    val identifies = AtomicInteger()
    @Volatile var echoBeforeResponse = false
    val resumes = AtomicInteger()
    private val seq = AtomicLong()
    private var deflater = Deflater()
    private val idGen = AtomicLong(app.metrocord.data.snowflakeAt(System.currentTimeMillis()))

    /** Respostas personalizadas: (método, regex do caminho) → corpo JSON. */
    val overrides = CopyOnWriteArrayList<Triple<String, Regex, (Req) -> MockResponse>>()

    val base get() = server.url("/").toString().trimEnd('/')
    val api get() = "$base/api/v9"
    val cdn get() = "$base/cdn"
    val gateway get() = base.replace("http", "ws") + "/gateway?encoding=json&v=9&compress=zlib-stream"
    val remoteAuth get() = base.replace("http", "ws") + "/ra-gateway/?v=2"

    // ---------------------------------------------------------- login por QR (remote auth)
    @Volatile var raPublicKey: java.security.PublicKey? = null
    @Volatile var raOrigin: String? = null
    val raToken = "token-do-qr"
    private val oaep = javax.crypto.spec.OAEPParameterSpec("SHA-256", "MGF1", java.security.spec.MGF1ParameterSpec.SHA256, javax.crypto.spec.PSource.PSpecified.DEFAULT)
    fun raEncrypt(b: ByteArray): String = java.util.Base64.getEncoder().encodeToString(
        javax.crypto.Cipher.getInstance("RSA/ECB/OAEPPadding").apply { init(javax.crypto.Cipher.ENCRYPT_MODE, raPublicKey, oaep) }.doFinal(b))

    private inner class RemoteAuthListener : WebSocketListener() {
        private val nonce = ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }
        private fun b64url(b: ByteArray) = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(b)
        override fun onOpen(webSocket: WebSocket, response: Response) {
            webSocket.send(Fx.o("op" to "hello", "heartbeat_interval" to 41250, "timeout_ms" to 120000).toString())
        }
        override fun onMessage(webSocket: WebSocket, text: String) {
            val o = JSONObject(text)
            when (o.getString("op")) {
                "init" -> {
                    val spki = java.util.Base64.getDecoder().decode(o.getString("encoded_public_key"))
                    raPublicKey = java.security.KeyFactory.getInstance("RSA").generatePublic(java.security.spec.X509EncodedKeySpec(spki))
                    webSocket.send(Fx.o("op" to "nonce_proof", "encrypted_nonce" to raEncrypt(nonce)).toString())
                }
                "nonce_proof" -> {
                    if (o.getString("nonce") != b64url(nonce)) { webSocket.close(4002, "handshake"); return }
                    val fp = b64url(java.security.MessageDigest.getInstance("SHA-256").digest(raPublicKey!!.encoded))
                    webSocket.send(Fx.o("op" to "pending_remote_init", "fingerprint" to fp).toString())
                    Thread {
                        Thread.sleep(150)
                        webSocket.send(Fx.o("op" to "pending_ticket", "encrypted_user_payload" to raEncrypt("1000:0:av1000:kywoosh".toByteArray())).toString())
                        Thread.sleep(150)
                        webSocket.send(Fx.o("op" to "pending_login", "ticket" to "ticket-qr").toString())
                    }.start()
                }
            }
        }
    }

    fun start(): FakeDiscord {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = handle(request)
        }
        server.start()
        return this
    }

    override fun close() { runCatching { socket?.close(1000, null) }; runCatching { server.close() } }

    fun on(method: String, path: String, body: (Req) -> Any) {
        overrides.add(0, Triple(method, Regex(path), { r -> json(body(r)) }))
    }
    /** Como [on], mas a função escolhe o status HTTP. */
    fun onStatus(method: String, path: String, body: (Req) -> Pair<Int, Any>) {
        overrides.add(0, Triple(method, Regex(path), { r -> body(r).let { (code, v) -> json(v, code) } }))
    }

    private fun fix(s: String) = s.replace("CDN/", "$cdn/").replace("CDN\\/", "$cdn/")
    fun json(v: Any?, code: Int = 200): MockResponse = MockResponse.Builder().code(code)
        .addHeader("Content-Type", "application/json")
        .body(fix(when (v) { null -> "{}"; is Unit -> "{}"; else -> v.toString() })).build()

    private fun handle(r: RecordedRequest): MockResponse {
        val url = r.url
        val path = url.encodedPath
        if (path.startsWith("/gateway")) return MockResponse.Builder().webSocketUpgrade(GatewayListener()).build()
        if (path.startsWith("/ra-gateway")) { raOrigin = r.headers["Origin"]; return MockResponse.Builder().webSocketUpgrade(RemoteAuthListener()).build() }
        if (path.startsWith("/cdn/")) return image(path)
        val req = Req(r.method ?: "GET", path.removePrefix("/api/v9"), url.encodedQuery, r.body?.utf8() ?: "", r.headers.associate { it.first.lowercase() to it.second })
        requests.add(req)
        overrides.firstOrNull { it.first == req.method && it.second.matches(req.path) }?.let { return it.third(req) }
        return route(req)
    }

    // ------------------------------------------------------------------ REST

    private val listEndpoints = listOf(
        Regex("/channels/\\d+/messages"), Regex("/channels/\\d+/pins"), Regex("/channels/\\d+/invites"), Regex("/channels/\\d+/webhooks"),
        Regex("/channels/\\d+/thread-members"), Regex("/channels/\\d+/messages/\\d+/reactions/.+"),
        Regex("/guilds/\\d+/(bans|invites|webhooks|integrations|templates|emojis|stickers|roles|scheduled-events|channels|members|members/search|auto-moderation/rules)"),
        Regex("/users/@me/(channels|relationships|guilds|connections|mentions|billing/.+|affinities/.+)"), Regex("/sticker-packs"),
        Regex("/users/@me/scheduled-events"), Regex("/users/\\d+/relationships"), Regex("/friend-suggestions"),
        Regex("/channels/\\d+/messages/\\d+/poll/answers/\\d+"), Regex("/guilds/\\d+/scheduled-events/\\d+/users"),
        Regex("/soundboard-default-sounds"), Regex("/users/@me/saved-messages"), Regex("/discovery/categories"),
    )

    private fun route(r: Req): MockResponse {
        val p = r.path
        fun id(i: Int) = p.split('/')[i].toLong()
        return when {
            r.method == "GET" && p.matches(Regex("/channels/\\d+/messages")) -> {
                val ch = id(2)
                val before = Regex("before=(\\d+)").find(r.query ?: "")?.groupValues?.get(1)?.toLong()
                val all = Fx.messagesFor(ch).sortedByDescending { it.getString("id").toLong() }
                json(JSONArray(all.filter { before == null || it.getString("id").toLong() < before }.take(50)))
            }
            r.method == "POST" && p.matches(Regex("/channels/\\d+/messages")) -> {
                val ch = id(2)
                val body = if (r.headers["content-type"]?.startsWith("multipart") == true)
                    JSONObject(Regex("name=\"payload_json\"\\r?\\n(?:Content-Type: [^\\r\\n]*\\r?\\n)?(?:Content-Length: \\d+\\r?\\n)?\\r?\\n(\\{.*?\\})\\r?\\n--", RegexOption.DOT_MATCHES_ALL).find(r.body)?.groupValues?.get(1) ?: "{}")
                else JSONObject(r.body.ifBlank { "{}" })
                val guild = Fx.ready().getJSONArray("guilds").let { gs -> (0 until gs.length()).map { gs.getJSONObject(it) }.firstOrNull { g -> g.getJSONArray("channels").let { c -> (0 until c.length()).any { c.getJSONObject(it).getString("id").toLong() == ch } } }?.getString("id") }
                val m = Fx.msg(idGen.addAndGet(1L shl 22), ch, Fx.meUser, body.optString("content"), guild?.toLong()).put("nonce", body.opt("nonce") ?: JSONObject.NULL)
                body.optJSONObject("message_reference")?.let { m.put("message_reference", it); m.put("referenced_message", Fx.messagesFor(ch).firstOrNull { x -> x.getString("id") == it.optString("message_id") } ?: JSONObject.NULL) }
                body.optJSONObject("poll")?.let { m.put("poll", it.put("results", Fx.o("is_finalized" to false, "answer_counts" to Fx.a()))) }
                // O Discord também entrega a mensagem pelo Gateway.
                // Como no Discord real, o eco pelo Gateway pode chegar antes da resposta HTTP.
                if (echoBeforeResponse) { dispatch("MESSAGE_CREATE", JSONObject(m.toString())); Thread.sleep(300) }
                else Thread { Thread.sleep(50); dispatch("MESSAGE_CREATE", JSONObject(m.toString())) }.start()
                json(m)
            }
            r.method == "PATCH" && p.matches(Regex("/channels/\\d+/messages/\\d+")) -> {
                val m = Fx.messagesFor(id(2)).firstOrNull { it.getString("id") == p.split('/')[4] } ?: Fx.msg(id(4), id(2), Fx.meUser, "")
                val upd = JSONObject(m.toString()).put("content", JSONObject(r.body).optString("content")).put("edited_timestamp", Fx.iso(System.currentTimeMillis()))
                Thread { Thread.sleep(50); dispatch("MESSAGE_UPDATE", upd) }.start()
                json(upd)
            }
            r.method == "DELETE" && p.matches(Regex("/channels/\\d+/messages/\\d+")) -> {
                Thread { Thread.sleep(50); dispatch("MESSAGE_DELETE", Fx.o("id" to p.split('/')[4], "channel_id" to p.split('/')[2])) }.start()
                MockResponse.Builder().code(204).build()
            }
            r.method == "POST" && p == "/users/@me/remote-auth/login" ->
                if (JSONObject(r.body).optString("ticket") == "ticket-qr") json(Fx.o("encrypted_token" to raEncrypt(raToken.toByteArray()))) else json(Fx.o("code" to 50035, "message" to "ticket inválido"), 400)
            r.method == "POST" && p == "/users/@me/remote-auth" -> json(Fx.o("handshake_token" to "hs-1"))
            r.method == "POST" && p.matches(Regex("/channels/\\d+/messages/\\d+/ack")) -> json(Fx.o("token" to "ack-token"))
            r.method == "GET" && p.matches(Regex("/users/\\d+/profile")) -> json(Fx.profile(id(2)))
            r.method == "GET" && p == "/users/@me" -> json(Fx.meUser)
            r.method == "GET" && p.matches(Regex("/users/\\d+")) -> json(Fx.u(id(2)))
            r.method == "POST" && p == "/users/@me/channels" -> {
                val ids = JSONObject(r.body).optJSONArray("recipients")
                json(Fx.o("id" to "${Fx.DM_ANNE}", "type" to 1, "recipients" to Fx.a(Fx.u(ids?.optString(0)?.toLongOrNull() ?: Fx.ANNE)), "last_message_id" to null))
            }
            r.method == "GET" && p.matches(Regex("/channels/\\d+/pins")) -> json(Fx.o("items" to Fx.a(Fx.o("pinned_at" to Fx.iso(System.currentTimeMillis()), "message" to Fx.generalMessages()[1])), "has_more" to false))
            r.method == "GET" && p.matches(Regex("/(guilds|channels)/\\d+/messages/search")) -> json(Fx.o("total_results" to 2, "messages" to Fx.a(Fx.a(Fx.generalMessages()[3]), Fx.a(Fx.generalMessages()[9])), "threads" to Fx.a(), "members" to Fx.a()))
            r.method == "GET" && p == "/users/@me/mentions" -> json(JSONArray(listOf(Fx.generalMessages()[8])))
            r.method == "GET" && p.matches(Regex("/channels/\\d+/threads/search")) -> json(Fx.o("threads" to Fx.a(
                Fx.channel(9100, 11, "Adicionar canal de música", 0, Fx.FORUM, last = Fx.sf(20.0)).put("guild_id", "${Fx.GUILD}").put("owner_id", "${Fx.ANNE}").put("applied_tags", Fx.a("6001")).put("message_count", 4)
                    .put("thread_metadata", Fx.o("archived" to false, "locked" to false, "archive_timestamp" to Fx.iso(System.currentTimeMillis()))),
                Fx.channel(9101, 11, "O bot caiu de novo", 1, Fx.FORUM, last = Fx.sf(200.0)).put("guild_id", "${Fx.GUILD}").put("owner_id", "${Fx.LOOPY}").put("applied_tags", Fx.a("6002")).put("message_count", 9)
                    .put("thread_metadata", Fx.o("archived" to false, "locked" to false, "archive_timestamp" to Fx.iso(System.currentTimeMillis()))),
            ), "members" to Fx.a(), "has_more" to false, "total_results" to 2, "first_messages" to Fx.a(
                Fx.msg(9100, 9100, Fx.u(Fx.ANNE), "Um canal só para compartilhar músicas 🎵", Fx.GUILD),
            )))
            r.method == "GET" && p.matches(Regex("/channels/\\d+/threads/archived/.+")) -> json(Fx.o("threads" to Fx.a(), "members" to Fx.a(), "has_more" to false))
            r.method == "GET" && p.matches(Regex("/guilds/\\d+/roles/member-counts")) -> json(Fx.o("${Fx.ROLE_MOD}" to 3, "${Fx.ROLE_ART}" to 12))
            r.method == "GET" && p.matches(Regex("/guilds/\\d+/audit-logs")) -> json(Fx.o("users" to Fx.a(Fx.u(Fx.ANNE)), "audit_log_entries" to Fx.a(
                Fx.o("id" to "${Fx.sf(60.0)}", "user_id" to "${Fx.ANNE}", "target_id" to "${Fx.GENERAL}", "action_type" to 11, "reason" to "organização"),
                Fx.o("id" to "${Fx.sf(90.0)}", "user_id" to "${Fx.ME}", "target_id" to "${Fx.STRANGER}", "action_type" to 22, "reason" to "spam"),
            ), "webhooks" to Fx.a(), "integrations" to Fx.a(), "threads" to Fx.a(), "application_commands" to Fx.a(), "auto_moderation_rules" to Fx.a(), "guild_scheduled_events" to Fx.a()))
            r.method == "GET" && p.matches(Regex("/guilds/\\d+/bans")) -> json(Fx.a(Fx.o("user" to Fx.u(Fx.STRANGER), "reason" to "spam")))
            r.method == "GET" && p.matches(Regex("/guilds/\\d+/invites")) -> json(Fx.a(Fx.o("code" to "moon123", "uses" to 4, "max_uses" to 0, "max_age" to 0, "inviter" to Fx.u(Fx.ANNE), "channel" to Fx.o("id" to "${Fx.GENERAL}", "name" to "general"))))
            r.method == "GET" && p.matches(Regex("/guilds/\\d+/auto-moderation/rules")) -> json(Fx.a(Fx.o("id" to "8100", "name" to "Palavrões", "trigger_type" to 1, "enabled" to true, "trigger_metadata" to Fx.o("keyword_filter" to Fx.a("palavra1", "palavra2")))))
            r.method == "GET" && p.matches(Regex("/guilds/\\d+/prune")) -> json(Fx.o("pruned" to 3))
            r.method == "GET" && p.matches(Regex("/invites/[\\w-]+")) -> json(Fx.o("code" to p.substringAfterLast('/'), "guild" to Fx.o("id" to "777", "name" to "Servidor Convidado", "icon" to null, "features" to Fx.a(), "description" to "Um servidor legal"),
                "channel" to Fx.o("id" to "778", "name" to "boas-vindas", "type" to 0), "inviter" to Fx.u(Fx.KYO), "approximate_member_count" to 1500, "approximate_presence_count" to 321))
            r.method == "GET" && p == "/auth/sessions" -> json(Fx.o("user_sessions" to Fx.a(
                Fx.o("id_hash" to "h1", "approx_last_used_time" to Fx.iso(System.currentTimeMillis()), "client_info" to Fx.o("os" to "Android", "platform" to "Metrocord", "location" to "São Paulo, BR")),
                Fx.o("id_hash" to "h2", "approx_last_used_time" to Fx.iso(System.currentTimeMillis() - 86_400_000L * 3), "client_info" to Fx.o("os" to "Windows", "platform" to "Discord Client", "location" to "Rio de Janeiro, BR")),
            )))
            r.method == "GET" && p == "/users/@me/connections" -> json(Fx.a(Fx.o("type" to "github", "id" to "1", "name" to "kywoosh", "verified" to true, "visibility" to 1)))
            r.method == "GET" && p.matches(Regex("/guilds/\\d+/scheduled-events")) -> json(Fx.guild().getJSONArray("guild_scheduled_events"))
            r.method == "GET" && p.matches(Regex("/channels/\\d+/application-command-index|/guilds/\\d+/application-command-index|/users/@me/application-command-index")) ->
                json(Fx.o("applications" to Fx.a(Fx.o("id" to "${Fx.BOT}", "name" to "MoonBot", "icon" to null)), "application_commands" to Fx.a(
                    Fx.o("id" to "8201", "application_id" to "${Fx.BOT}", "name" to "help", "description" to "Mostra a ajuda", "type" to 1, "version" to "1", "options" to Fx.a()),
                    Fx.o("id" to "8202", "application_id" to "${Fx.BOT}", "name" to "role", "description" to "Pega um cargo", "type" to 1, "version" to "1", "options" to Fx.a(
                        Fx.o("type" to 3, "name" to "nome", "description" to "Nome do cargo", "required" to true, "choices" to Fx.a(Fx.o("name" to "Artistas", "value" to "art"))))),
                ), "version" to "1"))
            r.method == "POST" && p == "/interactions" -> MockResponse.Builder().code(204).build()
            r.method == "GET" && p.matches(Regex("/guilds/\\d+/members/search")) -> json(Fx.a(Fx.o("user" to Fx.u(Fx.ANNE), "nick" to "anne ✿", "roles" to Fx.a("${Fx.ROLE_ART}"), "joined_at" to Fx.iso(0))))
            r.method == "GET" && p.matches(Regex("/discoverable-guilds|/discovery/search")) -> json(Fx.o("guilds" to Fx.a(Fx.o("id" to "900", "name" to "Comunidade de Teste", "description" to "Um lugar legal", "icon" to null, "approximate_member_count" to 10000, "approximate_presence_count" to 1200, "features" to Fx.a())), "total" to 1))
            r.method == "GET" && p.matches(Regex("/users/@me/settings-proto/\\d+|/users/@me/settings")) -> json(Fx.ready().getJSONObject("user_settings"))
            r.method == "POST" && p == "/auth/login" -> {
                val b = JSONObject(r.body)
                when (b.optString("password")) {
                    "mfa" -> json(Fx.o("mfa" to true, "ticket" to "ticket-1", "totp" to true, "sms" to true, "backup" to true, "login_instance_id" to "inst"))
                    "captcha" -> json(Fx.o("captcha_key" to Fx.a("captcha-required"), "captcha_sitekey" to "x", "captcha_service" to "hcaptcha"), 400)
                    "certa" -> json(Fx.o("token" to "fake-token-from-login", "user_id" to "${Fx.ME}"))
                    else -> json(Fx.o("code" to 50035, "message" to "Invalid Form Body", "errors" to Fx.o("login" to Fx.o("_errors" to Fx.a(Fx.o("code" to "INVALID_LOGIN", "message" to "Login ou senha inválidos."))))), 400)
                }
            }
            r.method == "POST" && p.startsWith("/auth/mfa/") && !p.endsWith("/send") ->
                if (JSONObject(r.body).optString("code") == "123456") json(Fx.o("token" to "fake-token-from-mfa")) else json(Fx.o("code" to 60008, "message" to "Código inválido"), 400)
            r.method == "DELETE" -> MockResponse.Builder().code(204).build()
            r.method == "PUT" && p.contains("/reactions/") -> MockResponse.Builder().code(204).build()
            r.method == "GET" && listEndpoints.any { it.matches(p) } -> json(JSONArray())
            r.method == "GET" -> json(JSONObject())
            else -> json(Fx.o("id" to "${idGen.addAndGet(1L shl 22)}", "name" to "criado", "code" to "abc123", "channel_id" to "${Fx.GENERAL}", "type" to 0, "guild_id" to "${Fx.GUILD}", "position" to 0, "permissions" to "0", "color" to 0))
        }
    }

    /** Gera um PNG colorido (avatar/ícone/anexo) a partir do caminho. */
    private fun image(path: String): MockResponse {
        val big = path.contains("attachments") || path.contains("banners")
        val w = if (big) 640 else 128; val h = if (big) (if (path.contains("banners")) 240 else 480) else 128
        // java.awt (headless) em vez de android.graphics: esta thread é do servidor, não do Robolectric.
        val img = java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        val hue = ((path.hashCode().toLong() and 0xffff) % 360) / 360f
        g.color = java.awt.Color.getHSBColor(hue, 0.55f, 0.85f); g.fillRect(0, 0, w, h)
        g.color = java.awt.Color.getHSBColor((hue + 0.5f) % 1f, 0.5f, 0.95f)
        val r = (minOf(w, h) * 0.22).toInt()
        g.fillOval(w / 2 - r, (h * 0.42).toInt() - r, r * 2, r * 2)
        g.fillRect((w * 0.2).toInt(), (h * 0.72).toInt(), (w * 0.6).toInt(), (h * 0.23).toInt())
        g.dispose()
        val out = ByteArrayOutputStream(); javax.imageio.ImageIO.write(img, "png", out)
        return MockResponse.Builder().code(200).addHeader("Content-Type", "image/png").addHeader("Cache-Control", "max-age=3600").body(Buffer().write(out.toByteArray())).build()
    }

    // ------------------------------------------------------------------ Gateway

    fun send(payload: JSONObject) {
        val ws = socket ?: error("Gateway sem conexão")
        val text = fix(payload.toString())
        if (!compress) { ws.send(text); return }
        synchronized(this) {
            deflater.setInput(text.toByteArray())
            val out = ByteArrayOutputStream(); val buf = ByteArray(64 * 1024)
            while (true) { val n = deflater.deflate(buf, 0, buf.size, Deflater.SYNC_FLUSH); if (n <= 0) break; out.write(buf, 0, n); if (n < buf.size) break }
            ws.send(out.toByteArray().toByteString())
        }
    }

    fun dispatch(t: String, d: Any) = send(JSONObject().put("op", 0).put("t", t).put("s", seq.incrementAndGet()).put("d", d))

    /** Fecha a conexão do Gateway com um código (simula queda/reinício). */
    fun kill(code: Int = 4000, reason: String = "teste") { socket?.close(code, reason); socket = null }

    fun lastOp(op: Int) = gatewayOps.lastOrNull { it.optInt("op") == op }

    private inner class GatewayListener : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            synchronized(this@FakeDiscord) { deflater = Deflater() }
            socket = webSocket
            connections.incrementAndGet()
            send(JSONObject().put("op", 10).put("d", JSONObject().put("heartbeat_interval", 41250)))
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val o = JSONObject(text)
            gatewayOps.add(o)
            when (o.optInt("op")) {
                1 -> send(JSONObject().put("op", 11))
                2 -> {
                    identifies.incrementAndGet(); seq.set(0)
                    val ready = Fx.ready("sess-${identifies.get()}").put("resume_gateway_url", base.replace("http", "ws") + "/gateway")
                    dispatch("READY", ready)
                    val vs = Fx.o("user_id" to "${Fx.LOOPY}", "channel_id" to "${Fx.VOICE}", "session_id" to "v", "self_mute" to true, "self_deaf" to false, "mute" to false, "deaf" to false, "self_video" to false)
                    val guilds = Fx.a(Fx.o("id" to "${Fx.GUILD}", "voice_states" to Fx.a(vs)), Fx.o("id" to "${Fx.GUILD2}", "voice_states" to Fx.a()))
                    dispatch("READY_SUPPLEMENTAL", Fx.o("guilds" to guilds, "merged_members" to Fx.a(Fx.a(), Fx.a()), "merged_presences" to Fx.o("guilds" to Fx.a(Fx.a(), Fx.a()), "friends" to Fx.a())))
                }
                37 -> {
                    // Lista de membros "lazy" do canal assinado.
                    val subs = o.getJSONObject("d").getJSONObject("subscriptions")
                    if (subs.has("${Fx.GUILD}")) {
                        fun mem(id: Long, status: String, vararg roles: Long) = Fx.o("member" to Fx.o("user" to Fx.u(id), "roles" to JSONArray(roles.map { "$it" }), "nick" to if (id == Fx.ANNE) "anne ✿" else null,
                            "presence" to Fx.o("user" to Fx.o("id" to "$id"), "status" to status, "activities" to Fx.a(), "client_status" to Fx.o())))
                        dispatch("GUILD_MEMBER_LIST_UPDATE", Fx.o("guild_id" to "${Fx.GUILD}", "id" to "everyone", "member_count" to 5, "online_count" to 4,
                            "groups" to Fx.a(Fx.o("id" to "${Fx.ROLE_MOD}", "count" to 1), Fx.o("id" to "${Fx.ROLE_ART}", "count" to 2), Fx.o("id" to "online", "count" to 1), Fx.o("id" to "offline", "count" to 1)),
                            "ops" to Fx.a(Fx.o("op" to "SYNC", "range" to Fx.a(0, 99), "items" to Fx.a(
                                Fx.o("group" to Fx.o("id" to "${Fx.ROLE_MOD}", "count" to 1)), mem(Fx.ME, "online", Fx.ROLE_MOD),
                                Fx.o("group" to Fx.o("id" to "${Fx.ROLE_ART}", "count" to 2)), mem(Fx.ANNE, "dnd", Fx.ROLE_ART), mem(Fx.LOOPY, "idle", Fx.ROLE_ART),
                                Fx.o("group" to Fx.o("id" to "online", "count" to 1)), mem(Fx.BOT, "online"),
                                Fx.o("group" to Fx.o("id" to "offline", "count" to 1)), mem(Fx.KYO, "offline"),
                            )))))
                    }
                }
                6 -> {
                    resumes.incrementAndGet()
                    if (allowResume) dispatch("RESUMED", JSONObject())
                    else send(JSONObject().put("op", 9).put("d", false))
                }
            }
        }

        override fun onMessage(webSocket: WebSocket, bytes: ByteString) = onMessage(webSocket, bytes.utf8())
        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(code, null) }
    }
}
