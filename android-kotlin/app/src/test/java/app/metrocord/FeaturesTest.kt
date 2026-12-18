package app.metrocord

import app.metrocord.data.Message
import app.metrocord.net.Api
import app.metrocord.test.Env
import app.metrocord.test.Env.waitUntil
import app.metrocord.test.Fx
import app.metrocord.ui.VoiceRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Funções novas: mensagens de voz, 2FA, GIFs, permissões por canal, integração e verificação de membro. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FeaturesTest {
    private val s get() = Client.store
    private val fake get() = Env.fake

    @Before fun setUp() = Env.boot()

    private fun <T> io(block: suspend () -> T): T {
        val d = CoroutineScope(Dispatchers.IO).async { block() }
        waitUntil(what = "chamada terminar") { d.isCompleted }
        @Suppress("OPT_IN_USAGE") return d.getCompleted()
    }

    @Test fun voiceMessageUploadsThenSends() {
        val uploads = java.util.concurrent.atomic.AtomicInteger()
        fake.on("POST", "/channels/\\d+/attachments") { Fx.o("attachments" to Fx.a(Fx.o("id" to "0", "upload_url" to fake.base + "/upload/voz", "upload_filename" to "abc/voice-message.ogg"))) }
        fake.on("PUT", "/upload/voz") { uploads.incrementAndGet(); "{}" }
        // Canal sem abrir: não mexe no estado de leitura usado por outros testes.
        val f = java.io.File.createTempFile("voz", ".ogg").apply { writeBytes(ByteArray(2048) { it.toByte() }) }
        val mark = fake.requests.size
        Client.sendVoice(Fx.MEDIA, f, 3.5, VoiceRecorder.waveform(List(60) { it / 60f }))
        waitUntil(what = "mensagem de voz enviada") { Env.requestsSince(mark).any { it.method == "POST" && it.path == "/channels/${Fx.MEDIA}/messages" } }
        val ask = JSONObject(Env.requestsSince(mark).first { it.path.endsWith("/attachments") }.body).getJSONArray("files").getJSONObject(0)
        assertEquals("voice-message.ogg", ask.getString("filename"))
        assertEquals(2048L, ask.getLong("file_size"))
        assertEquals("o arquivo foi enviado à URL de upload", 1, uploads.get())
        val body = JSONObject(Env.requestsSince(mark).first { it.method == "POST" && it.path == "/channels/${Fx.MEDIA}/messages" }.body)
        assertEquals(8192, body.getInt("flags"))
        val att = body.getJSONArray("attachments").getJSONObject(0)
        assertEquals("abc/voice-message.ogg", att.getString("uploaded_filename"))
        assertEquals(3.5, att.getDouble("duration_secs"), 0.001)
        assertTrue(android.util.Base64.decode(att.getString("waveform"), 0).size in 1..256)
        waitUntil(what = "mensagem confirmada") { s.messagesOf(Fx.MEDIA).none { it.state != Message.SENT && it.localUploads == 1 } }
        assertTrue("arquivo temporário apagado", !f.exists())
    }

    @Test fun waveformIsCappedAt256() {
        assertEquals(256, VoiceRecorder.waveform(List(5000) { 0.5f }).size)
        assertEquals(10, VoiceRecorder.waveform(List(10) { 1f }).size)
        assertEquals(255.toByte(), VoiceRecorder.waveform(listOf(1f))[0])
    }

    @Test fun mfaRequiredRetriesWithToken() {
        fake.onStatus("POST", "/users/@me/mfa/totp/disable") { r ->
            if (r.headers["x-discord-mfa-authorization"] == "jwt-ok") 200 to Fx.o("token" to "novo-token")
            else 401 to Fx.o("code" to 60003, "message" to "Two factor is required for this operation",
                "mfa" to Fx.o("ticket" to "tkt", "methods" to Fx.a(Fx.o("type" to "totp", "backup_codes_allowed" to true), Fx.o("type" to "backup"))))
        }
        fake.on("POST", "/mfa/finish") { Fx.o("token" to "jwt-ok") }
        Client.mfaPrompt = null
        val mark = fake.requests.size
        val d = CoroutineScope(Dispatchers.IO).async { Client.withMfa { t -> Api.disableTotp(t) } }
        waitUntil(what = "pedido de código") { Client.mfaPrompt != null }
        assertEquals(listOf("totp", "backup"), Client.mfaPrompt!!.methods)
        Client.mfaPrompt!!.answer.complete("totp" to "123456")
        waitUntil(what = "repetição com token") { d.isCompleted }
        @Suppress("OPT_IN_USAGE") assertEquals("novo-token", d.getCompleted()?.optString("token"))
        val finish = JSONObject(Env.requestsSince(mark).first { it.path == "/mfa/finish" }.body)
        assertEquals("tkt", finish.getString("ticket")); assertEquals("totp", finish.getString("mfa_type")); assertEquals("123456", finish.getString("data"))
        waitUntil(what = "diálogo fechado") { Client.mfaPrompt == null }
    }

    @Test fun enableTotpSendsSecretAndCode() {
        fake.on("POST", "/users/@me/mfa/totp/enable") { Fx.o("token" to "tok2", "backup_codes" to Fx.a(Fx.o("user_id" to "1000", "code" to "abcd1234", "consumed" to false))) }
        val mark = fake.requests.size
        val r = io { Api.enableTotp("senha", "JBSWY3DPEHPK3PXP", "123456") }
        val b = JSONObject(Env.requestsSince(mark).last().body)
        assertEquals("senha", b.getString("password")); assertEquals("JBSWY3DPEHPK3PXP", b.getString("secret")); assertEquals("123456", b.getString("code"))
        assertEquals(1, r.getJSONArray("backup_codes").length())
    }

    @Test fun gifsSearchAndTrending() {
        fake.on("GET", "/gifs/search") { Fx.a(Fx.o("id" to "1", "url" to "https://tenor.com/view/x", "src" to "a.mp4", "gif_src" to "a.gif", "preview" to "CDN/p.png", "width" to 200, "height" to 100)) }
        fake.on("GET", "/gifs/trending") { Fx.o("categories" to Fx.a(Fx.o("name" to "feliz", "src" to "CDN/c.png")), "gifs" to Fx.a()) }
        val mark = fake.requests.size
        assertEquals(1, io { Api.gifSearch("gato") }.length())
        assertEquals("feliz", io { Api.gifTrending() }.getJSONArray("categories").getJSONObject(0).getString("name"))
        val q = Env.requestsSince(mark).first { it.path == "/gifs/search" }.query!!
        assertTrue(q, q.contains("q=gato") && q.contains("media_format=mp4"))
    }

    @Test fun permissionOverwriteBody() {
        val mark = fake.requests.size
        io { Api.setOverwrite(Fx.GENERAL, Fx.GUILD, 0, 1L shl 11, 1L shl 10) }
        val r = Env.requestsSince(mark).first { it.method == "PUT" }
        assertEquals("/channels/${Fx.GENERAL}/permissions/${Fx.GUILD}", r.path)
        val b = JSONObject(r.body)
        assertEquals(0, b.getInt("type")); assertEquals("2048", b.getString("allow")); assertEquals("1024", b.getString("deny"))
    }

    @Test fun onboardingResponses() {
        val mark = fake.requests.size
        io { Api.setOnboardingResponses(Fx.GUILD, listOf(11L, 12L), listOf(5L)) }
        val r = Env.requestsSince(mark).first { it.method == "PUT" }
        assertEquals("/guilds/${Fx.GUILD}/onboarding-responses", r.path)
        val b = JSONObject(r.body)
        assertEquals(JSONArray(listOf("11", "12")).toString(), b.getJSONArray("onboarding_responses").toString())
        assertTrue(b.getJSONObject("onboarding_prompts_seen").has("5"))
        assertTrue(b.getJSONObject("onboarding_responses_seen").has("12"))
    }

    @Test fun joinRequestSendsFormAndVersion() {
        val mark = fake.requests.size
        val fields = Fx.a(Fx.o("field_type" to "TERMS", "label" to "Regras", "required" to true, "values" to Fx.a("seja legal"), "response" to true))
        io { Api.submitJoinRequest(Fx.GUILD, fields, "2026-01-01T00:00:00+00:00") }
        val b = JSONObject(Env.requestsSince(mark).first { it.method == "PUT" }.body)
        assertEquals("2026-01-01T00:00:00+00:00", b.getString("version"))
        assertEquals(true, b.getJSONArray("form_fields").getJSONObject(0).getBoolean("response"))
    }

    @Test fun qrLoginProtocol() {
        val events = java.util.concurrent.CopyOnWriteArrayList<app.metrocord.net.RemoteAuth.Event>()
        val ra = app.metrocord.net.RemoteAuth { events += it }
        ra.start()
        waitUntil(20_000, "token pelo QR") { events.any { it is app.metrocord.net.RemoteAuth.Event.Token || it is app.metrocord.net.RemoteAuth.Event.Failed } }
        val qr = events.filterIsInstance<app.metrocord.net.RemoteAuth.Event.Qr>().single()
        assertTrue(qr.url, qr.url.startsWith("https://discord.com/ra/"))
        assertEquals("https://discord.com", fake.raOrigin)
        val who = events.filterIsInstance<app.metrocord.net.RemoteAuth.Event.Scanned>().single()
        assertEquals("1000", who.userId); assertEquals("kywoosh", who.username); assertEquals("av1000", who.avatar)
        assertEquals(fake.raToken, events.filterIsInstance<app.metrocord.net.RemoteAuth.Event.Token>().single().token)
        ra.stop()
    }

    @Test fun remoteAuthLinkParsing() {
        assertEquals("abc_-12", app.metrocord.ui.remoteAuthFingerprint("https://discord.com/ra/abc_-12"))
        assertEquals(null, app.metrocord.ui.remoteAuthFingerprint("https://discord.com/channels/1/2"))
    }

    @Test fun multipleAccounts() {
        waitUntil(what = "conta atual salva") { Client.accounts.any { it.id == Fx.ME && it.token == "fake-token" } }
        val me = Client.accounts.first { it.id == Fx.ME }
        // Uma segunda conta salva (o servidor falso aceita qualquer token).
        Client.addAccount()
        assertEquals(null, Client.token)
        assertTrue("a conta continua salva depois de \"adicionar conta\"", Client.accounts.any { it.id == Fx.ME })
        Client.loginWith("outro-token")
        waitUntil(20_000, "segunda sessão") { Client.connection == app.metrocord.net.Gateway.State.CONNECTED && s.me != null }
        // Mesmo usuário no servidor falso: a entrada é atualizada com o novo token.
        assertEquals("outro-token", Client.accounts.first { it.id == Fx.ME }.token)
        Client.switchAccount(me.copy(token = "fake-token"))
        waitUntil(20_000, "voltou para a conta") { Client.token == "fake-token" && Client.connection == app.metrocord.net.Gateway.State.CONNECTED && s.me != null && s.guilds.size == 2 }
        assertEquals("fake-token", Client.accounts.first { it.id == Fx.ME }.token)
    }
}
