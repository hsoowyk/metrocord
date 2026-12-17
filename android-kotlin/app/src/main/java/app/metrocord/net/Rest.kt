package app.metrocord.net

import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/** Erro devolvido pela API do Discord (status HTTP + corpo em JSON, quando houver). */
class ApiException(val status: Int, val code: Int, override val message: String, val body: JSONObject?) : Exception(message) {
    val captchaRequired get() = body?.has("captcha_key") == true
}

/** Arquivo para upload em mensagens (multipart). */
class Upload(val name: String, val mime: String, val body: RequestBody, val spoiler: Boolean = false, val description: String? = null)

/**
 * Cliente HTTP único do app (REST, imagens e Gateway compartilham o mesmo pool de conexões).
 * Usa só o OkHttp e o org.json embutido no Android para manter o APK pequeno.
 */
/** Registra cada requisição (método, caminho, status, duração). Nunca registra o token. */
object LogInterceptor : okhttp3.Interceptor {
    override fun intercept(chain: okhttp3.Interceptor.Chain): okhttp3.Response {
        val req = chain.request()
        val api = req.url.encodedPath.startsWith("/api") || req.url.toString().startsWith(Rest.API)
        val start = System.nanoTime()
        val label = "${req.method} ${req.url.encodedPath}${req.url.encodedQuery?.let { "?$it" } ?: ""}"
        return try {
            val resp = chain.proceed(req)
            val ms = (System.nanoTime() - start) / 1_000_000
            when {
                resp.code == 404 && req.method == "GET" -> app.metrocord.Log.d("rest", "$label → 404 (${ms}ms)") // ex.: perfil sem nota
                !resp.isSuccessful && resp.code != 304 && resp.code != 101 -> {
                    val peek = runCatching { resp.peekBody(2048).string() }.getOrDefault("")
                    app.metrocord.Log.w("rest", "$label → ${resp.code} (${ms}ms) $peek")
                }
                api -> app.metrocord.Log.d("rest", "$label → ${resp.code} (${ms}ms)")
                else -> app.metrocord.Log.v("cdn", "$label → ${resp.code} (${ms}ms)")
            }
            resp
        } catch (e: java.io.IOException) {
            app.metrocord.Log.w("rest", "$label → falhou: ${e.javaClass.simpleName}: ${e.message}")
            throw e
        }
    }
}

object Rest {
    /** URLs base (alteráveis nos testes, que usam um servidor falso). */
    @Volatile var API = "https://discord.com/api/v9"
    @Volatile var CDN = "https://cdn.discordapp.com"
    const val CHROME = "142.0.0.0"
    var buildNumber = 480_000

    @Volatile var token: String? = null

    val userAgent: String =
        "Mozilla/5.0 (Linux; Android ${Build.VERSION.RELEASE}; ${Build.MODEL}) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$CHROME Mobile Safari/537.36"

    lateinit var client: OkHttpClient
        private set

    fun init(cacheDir: File) {
        if (::client.isInitialized) return
        client = OkHttpClient.Builder()
            .cache(Cache(File(cacheDir, "http"), 32L * 1024 * 1024))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .addInterceptor(LogInterceptor)
            .pingInterval(30, TimeUnit.SECONDS)
            .build()
    }

    fun locale(): String = Locale.getDefault().toLanguageTag().ifBlank { "pt-BR" }

    fun properties(): JSONObject = JSONObject()
        .put("os", "Android")
        .put("browser", "Chrome")
        .put("device", Build.MODEL ?: "")
        .put("system_locale", locale())
        .put("has_client_mods", false)
        .put("browser_user_agent", userAgent)
        .put("browser_version", CHROME)
        .put("os_version", Build.VERSION.RELEASE ?: "")
        .put("referrer", "")
        .put("referring_domain", "")
        .put("referrer_current", "")
        .put("referring_domain_current", "")
        .put("release_channel", "stable")
        .put("client_build_number", buildNumber)
        .put("client_event_source", JSONObject.NULL)

    private val superProps by lazy { Base64.encodeToString(properties().toString().toByteArray(), Base64.NO_WRAP) }

    private val JSON = "application/json".toMediaType()

    fun url(path: String, query: Map<String, Any?> = emptyMap()): String {
        val base = if (path.startsWith("http")) path else API + path
        if (query.isEmpty()) return base
        val q = buildList {
            query.forEach { (k, v) ->
                when (v) {
                    null -> {}
                    is Iterable<*> -> v.forEach { add(enc(k) + "=" + enc(it.toString())) }
                    else -> add(enc(k) + "=" + enc(v.toString()))
                }
            }
        }.joinToString("&")
        return if (q.isEmpty()) base else "$base?$q"
    }

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    /**
     * Faz uma requisição e devolve JSONObject, JSONArray ou null (204).
     * Repete automaticamente em caso de 429 (limite de taxa) e erros 5xx.
     */
    suspend fun request(
        method: String,
        path: String,
        body: Any? = null,
        query: Map<String, Any?> = emptyMap(),
        reason: String? = null,
        auth: Boolean = true,
        headers: Map<String, String> = emptyMap(),
    ): Any? = withContext(Dispatchers.IO) {
        var attempt = 0
        while (true) {
            attempt++
            val rb: RequestBody? = when (body) {
                null -> if (method == "GET" || method == "DELETE") null else "".toRequestBody(null)
                is RequestBody -> body
                is JSONObject, is JSONArray -> body.toString().toRequestBody(JSON)
                is String -> body.toRequestBody(JSON)
                else -> error("corpo inválido")
            }
            val b = Request.Builder().url(url(path, query)).method(method, rb)
                .header("User-Agent", userAgent)
                .header("X-Super-Properties", superProps)
                .header("X-Discord-Locale", locale())
                .header("X-Discord-Timezone", TimeZone.getDefault().id)
                .header("X-Debug-Options", "bugReporterEnabled")
                .header("Accept-Language", locale())
                .header("Origin", "https://discord.com")
                .header("Referer", "https://discord.com/channels/@me")
            if (auth) token?.let { b.header("Authorization", it) }
            reason?.let { b.header("X-Audit-Log-Reason", enc(it)) }
            headers.forEach { (k, v) -> b.header(k, v) }
            client.newCall(b.build()).execute().use { resp ->
                val text = resp.body.string()
                if (resp.code == 429 && attempt < 4) {
                    val after = runCatching { JSONObject(text).optDouble("retry_after", 1.0) }.getOrDefault(1.0)
                    delay((after * 1000).toLong().coerceIn(250, 30_000))
                    return@use null
                }
                if (resp.code >= 500 && attempt < 3) {
                    delay(800L * attempt)
                    return@use null
                }
                if (!resp.isSuccessful) {
                    val json = runCatching { JSONObject(text) }.getOrNull()
                    throw ApiException(resp.code, json?.optInt("code") ?: 0, errorMessage(resp.code, json, text), json)
                }
                listOf(if (text.isBlank()) null else JSONTokener(text).nextValue())
            }?.let { return@withContext it[0] }
        }
        @Suppress("UNREACHABLE_CODE") null
    }

    private fun errorMessage(status: Int, json: JSONObject?, raw: String): String {
        if (json == null) return "Erro HTTP $status"
        val msg = json.optString("message").ifBlank { "Erro HTTP $status" }
        // Mensagens de validação ficam aninhadas em "errors": pega a primeira.
        val errors = json.optJSONObject("errors") ?: return msg
        fun first(o: JSONObject): String? {
            o.optJSONArray("_errors")?.optJSONObject(0)?.optString("message")?.let { return it }
            for (k in o.keys()) o.optJSONObject(k)?.let { c -> first(c)?.let { return it } }
            return null
        }
        return first(errors)?.let { "$msg: $it" } ?: msg
    }

    suspend fun get(path: String, query: Map<String, Any?> = emptyMap()) = request("GET", path, query = query)
    suspend fun post(path: String, body: Any? = JSONObject(), reason: String? = null) = request("POST", path, body, reason = reason)
    suspend fun patch(path: String, body: Any? = JSONObject(), reason: String? = null) = request("PATCH", path, body, reason = reason)
    suspend fun put(path: String, body: Any? = null, reason: String? = null) = request("PUT", path, body, reason = reason)
    suspend fun delete(path: String, reason: String? = null, body: Any? = null) = request("DELETE", path, body, reason = reason)

    suspend fun obj(path: String, query: Map<String, Any?> = emptyMap()) = get(path, query) as? JSONObject ?: JSONObject()
    suspend fun arr(path: String, query: Map<String, Any?> = emptyMap()) = get(path, query) as? JSONArray ?: JSONArray()

    /** Envia payload_json + arquivos (files[n]) num multipart. */
    fun multipart(payload: JSONObject, files: List<Upload>): RequestBody {
        val mb = MultipartBody.Builder().setType(MultipartBody.FORM)
        val atts = JSONArray()
        files.forEachIndexed { i, f ->
            val name = if (f.spoiler && !f.name.startsWith("SPOILER_")) "SPOILER_${f.name}" else f.name
            atts.put(JSONObject().put("id", i).put("filename", name).apply { f.description?.let { put("description", it) } })
            mb.addFormDataPart("files[$i]", name, f.body)
        }
        if (files.isNotEmpty()) payload.put("attachments", atts)
        mb.addFormDataPart("payload_json", payload.toString())
        return mb.build()
    }
}

// ---------- utilidades de JSON ----------

fun JSONObject.str(key: String): String? = if (isNull(key)) null else optString(key, "").takeIf { has(key) }
fun JSONObject.id(key: String): Long = optString(key, "0").toLongOrNull() ?: 0L
fun JSONObject.idOrNull(key: String): Long? = if (isNull(key)) null else optString(key).toLongOrNull()
fun JSONObject.ids(key: String): List<Long> = optJSONArray(key)?.let { a -> List(a.length()) { a.optString(it).toLongOrNull() ?: 0L } } ?: emptyList()
inline fun <T> JSONArray?.map(f: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    val out = ArrayList<T>(length())
    for (i in 0 until length()) optJSONObject(i)?.let { out.add(f(it)) }
    return out
}
inline fun JSONArray?.each(f: (JSONObject) -> Unit) {
    if (this == null) return
    for (i in 0 until length()) optJSONObject(i)?.let(f)
}
fun jsonArrayOf(vararg v: Any?) = JSONArray().apply { v.forEach { put(it) } }
fun Iterable<Any?>.toJsonArray() = JSONArray().also { a -> forEach { a.put(it) } }
fun json(vararg pairs: Pair<String, Any?>) = JSONObject().apply { pairs.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) } }
