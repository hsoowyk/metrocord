package app.metrocord.net

import android.util.Base64
import app.metrocord.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.spec.MGF1ParameterSpec
import javax.crypto.Cipher
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource

/**
 * Login por QR code (protocolo "remote auth" v2): este aparelho mostra um QR e um aparelho já
 * conectado o escaneia e aprova. A chave RSA nunca sai daqui; o token chega cifrado para ela.
 */
class RemoteAuth(private val onEvent: (Event) -> Unit) {
    sealed interface Event {
        data class Qr(val url: String) : Event
        data class Scanned(val userId: String, val username: String, val avatar: String?) : Event
        data class Token(val token: String) : Event
        data class Failed(val reason: String) : Event
        data object Cancelled : Event
    }

    companion object {
        @Volatile var URL = "wss://remote-auth-gateway.discord.gg/?v=2"

        private val oaep = OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT)

        fun b64url(b: ByteArray): String = Base64.encodeToString(b, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        fun fingerprint(spki: ByteArray) = b64url(MessageDigest.getInstance("SHA-256").digest(spki))
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var ws: WebSocket? = null
    private var heartbeat: Job? = null
    private lateinit var keys: KeyPair
    @Volatile private var finished = false

    private fun decrypt(b64: String): ByteArray = Cipher.getInstance("RSA/ECB/OAEPPadding").run {
        init(Cipher.DECRYPT_MODE, keys.private, oaep)
        doFinal(Base64.decode(b64, Base64.DEFAULT))
    }

    fun start() {
        finished = false
        scope.launch {
            keys = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
            val req = Request.Builder().url(URL).header("Origin", "https://discord.com").header("User-Agent", Rest.userAgent).build()
            ws = Rest.client.newWebSocket(req, Listener())
        }
    }

    fun stop() {
        finished = true
        heartbeat?.cancel()
        ws?.close(1000, null); ws = null
    }

    private fun send(op: String, vararg fields: Pair<String, Any?>) {
        ws?.send(json("op" to op, *fields).toString())
    }

    private inner class Listener : WebSocketListener() {
        override fun onMessage(webSocket: WebSocket, text: String) {
            val o = runCatching { JSONObject(text) }.getOrNull() ?: return
            try {
                when (o.optString("op")) {
                    "hello" -> {
                        val interval = o.optLong("heartbeat_interval", 41_250)
                        heartbeat?.cancel()
                        heartbeat = scope.launch { while (true) { delay(interval); send("heartbeat") } }
                        send("init", "encoded_public_key" to Base64.encodeToString(keys.public.encoded, Base64.NO_WRAP))
                    }
                    "nonce_proof" -> send("nonce_proof", "nonce" to b64url(decrypt(o.getString("encrypted_nonce"))))
                    "pending_remote_init" -> {
                        val fp = o.getString("fingerprint")
                        if (fp != fingerprint(keys.public.encoded)) { Log.w("qr", "impressão digital não confere"); fail("Falha de segurança no QR code"); return }
                        onEvent(Event.Qr("https://discord.com/ra/$fp"))
                    }
                    "pending_ticket" -> {
                        val p = String(decrypt(o.getString("encrypted_user_payload"))).split(':')
                        onEvent(Event.Scanned(p.getOrElse(0) { "" }, p.getOrElse(3) { "" }, p.getOrNull(2)?.takeIf { it != "0" && it.isNotBlank() }))
                    }
                    "pending_login" -> scope.launch {
                        try {
                            val r = Rest.request("POST", "/users/@me/remote-auth/login", json("ticket" to o.getString("ticket")), auth = false) as JSONObject
                            val token = String(decrypt(r.getString("encrypted_token")))
                            finished = true
                            onEvent(Event.Token(token))
                            stop()
                        } catch (e: Exception) { fail(e.message ?: "Falha ao concluir o login") }
                    }
                    "cancel" -> { finished = true; onEvent(Event.Cancelled); stop() }
                    "heartbeat_ack" -> {}
                }
            } catch (e: Exception) {
                Log.e("qr", "erro no protocolo: ${e.message}")
                fail("Erro no login por QR code")
            }
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            heartbeat?.cancel()
            if (!finished) fail(if (code == 4003) "O QR code expirou" else "Conexão encerrada ($code)")
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            heartbeat?.cancel()
            if (!finished) fail("Sem conexão: ${t.message}")
        }
    }

    private fun fail(reason: String) {
        if (finished) return
        finished = true
        Log.w("qr", reason)
        onEvent(Event.Failed(reason))
        stop()
    }
}
