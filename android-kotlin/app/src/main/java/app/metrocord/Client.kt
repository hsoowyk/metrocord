package app.metrocord

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.Network
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.metrocord.data.AppCommand
import app.metrocord.data.Channel
import app.metrocord.data.ChannelType
import app.metrocord.data.CommandOption
import app.metrocord.data.Emoji
import app.metrocord.data.Message
import app.metrocord.data.Perm
import app.metrocord.data.ReadState
import app.metrocord.data.Store
import app.metrocord.data.User
import app.metrocord.net.Api
import app.metrocord.net.ApiException
import app.metrocord.net.Gateway
import app.metrocord.net.Rest
import app.metrocord.net.Upload
import app.metrocord.net.each
import app.metrocord.net.id
import app.metrocord.net.json
import app.metrocord.net.map
import app.metrocord.net.toJsonArray
import app.metrocord.notify.GatewayService
import app.metrocord.notify.Notifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

/** Preferências locais do app (guardadas em SharedPreferences). */
class Prefs(private val sp: SharedPreferences) {
    var theme by pref("theme", 0)            // 0 sistema, 1 claro, 2 escuro
    var amoled by pref("amoled", false)
    var dynamicColor by pref("dynamic", true)
    var seed by pref("seed", 0xFF5865F2.toInt())
    var compact by pref("compact", false)
    var showEmbeds by pref("embeds", true)
    var showImages by pref("images", true)
    var animate by pref("animate", true)
    var keepAlive by pref("keep_alive", false)
    var notifications by pref("notify", true)
    var devMode by pref("dev", false)
    var hideMuted by pref("hide_muted", false)
    var sendTyping by pref("typing", true)
    var fontScale by pref("font_scale", 1f)
    var enterSends by pref("enter_sends", false)
    var showAvatars by pref("avatars", true)
    var recentEmojis by pref("recent_emojis", "")
    var verboseLog by pref("verbose_log", false)

    private fun <T> pref(key: String, def: T) = object : kotlin.properties.ReadWriteProperty<Any?, T> {
        val state = mutableStateOf(read(key, def))
        override fun getValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>): T = state.value
        override fun setValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>, value: T) {
            state.value = value
            sp.edit().apply {
                when (value) {
                    is Boolean -> putBoolean(key, value); is Int -> putInt(key, value); is Float -> putFloat(key, value)
                    is String -> putString(key, value); else -> {}
                }
            }.apply()
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> read(key: String, def: T): T = when (def) {
        is Boolean -> sp.getBoolean(key, def); is Int -> sp.getInt(key, def); is Float -> sp.getFloat(key, def)
        is String -> sp.getString(key, def); else -> def
    } as T
}

/**
 * Núcleo do app: guarda o token, o [Store], o [Gateway] e todas as ações que a interface dispara.
 * É um singleton para que a Activity e o serviço em segundo plano compartilhem a mesma conexão.
 */
@SuppressLint("StaticFieldLeak")
object Client {
    lateinit var ctx: Context
    lateinit var prefs: Prefs
    private lateinit var sp: SharedPreferences
    val store = Store()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val toasts = MutableSharedFlow<String>(extraBufferCapacity = 8)

    var token by mutableStateOf<String?>(null); private set
    var connection by mutableStateOf(Gateway.State.DISCONNECTED); private set
    var connectionError by mutableStateOf<String?>(null); private set
    /** Canal aberto na tela (para marcar como lido e não notificar). */
    var visibleChannel by mutableStateOf<Long?>(null)
    var foreground = false
    val loading = mutableStateMapOf<Long, Boolean>()
    val commandCache = HashMap<Long, List<AppCommand>>()

    private val gateway = Gateway(
        onDispatch = { t, d -> scope.launch { onDispatch(t, d) } },
        onState = { s, msg -> scope.launch { connection = s; connectionError = msg; if (s == Gateway.State.AUTH_FAILED) logout(remote = false) } },
    )

    fun init(context: Context) {
        if (::ctx.isInitialized) return
        ctx = context.applicationContext
        sp = ctx.getSharedPreferences("metrocord", Context.MODE_PRIVATE)
        prefs = Prefs(sp)
        Log.verbose = prefs.verboseLog
        Rest.init(ctx.cacheDir)
        sp.getInt("build_number", 0).takeIf { it > 0 }?.let { Rest.buildNumber = it }
        token = sp.getString("token", null)
        Rest.token = token
        loadAccounts()
        Notifier.init(ctx)
        app.metrocord.voice.Calls.init(ctx)
        token?.let { gateway.start(it) }
        scope.launch { while (isActive) { delay(3000); store.pruneTyping() } }
        (ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            // O Android chama onAvailable logo ao registrar; só reage se estivermos de fato sem conexão.
            override fun onAvailable(network: Network) { if (connection == Gateway.State.DISCONNECTED) gateway.poke() }
        })
    }

    fun loginWith(t: String) {
        val clean = t.trim().removeSurrounding("\"")
        token = clean; Rest.token = clean
        sp.edit().putString("token", clean).apply()
        gateway.start(clean)
        if (prefs.keepAlive) GatewayService.start(ctx)
    }

    fun logout(remote: Boolean = true) {
        val wasToken = token
        if (remote && wasToken != null) scope.launch(Dispatchers.IO) { Api.logout() }
        // Sai desta conta; se houver outra salva, entra nela (como o app oficial).
        accounts.removeAll { it.token == wasToken }
        saveAccounts()
        signOutLocally()
        accounts.firstOrNull()?.let { switchAccount(it) } ?: GatewayService.stop(ctx)
    }

    // ------------------------------------------------------------------
    // Várias contas
    // ------------------------------------------------------------------

    data class Account(val id: Long, val username: String, val displayName: String, val avatar: String?, val token: String) {
        fun avatarUrl() = avatar?.let { "${Rest.CDN}/avatars/$id/$it.webp?size=64" }
    }
    val accounts = mutableStateListOf<Account>()

    private fun loadAccounts() {
        accounts.clear()
        runCatching {
            val a = JSONArray(sp.getString("accounts", "[]"))
            for (i in 0 until a.length()) a.getJSONObject(i).let { o ->
                accounts += Account(o.getLong("id"), o.optString("username"), o.optString("display"), o.optString("avatar").ifBlank { null }, o.getString("token"))
            }
        }.onFailure { Log.w("contas", "lista de contas inválida: ${it.message}") }
    }

    private fun saveAccounts() {
        val a = JSONArray()
        accounts.forEach { a.put(json("id" to it.id, "username" to it.username, "display" to it.displayName, "avatar" to (it.avatar ?: ""), "token" to it.token)) }
        sp.edit().putString("accounts", a.toString()).apply()
    }

    /** Guarda (ou atualiza) a conta atual na lista, depois de cada READY. */
    private fun rememberCurrentAccount() {
        val me = store.me ?: return
        val t = token ?: return
        val acc = Account(me.id, me.username, me.displayName, me.avatar, t)
        val i = accounts.indexOfFirst { it.id == me.id }
        if (i >= 0) { if (accounts[i] != acc) accounts[i] = acc } else accounts += acc
        saveAccounts()
    }

    private fun signOutLocally() {
        gateway.stop()
        token = null; Rest.token = null
        sp.edit().remove("token").apply()
        visibleChannel = null; loading.clear(); commandCache.clear()
        store.reset()
    }

    fun switchAccount(a: Account) {
        if (a.token == token) return
        Log.i("contas", "trocando para ${a.username}")
        signOutLocally()
        loginWith(a.token)
    }

    /** Vai para a tela de login sem esquecer as contas salvas. */
    fun addAccount() { signOutLocally() }

    fun forgetAccount(a: Account) {
        if (a.token == token) { logout(); return }
        accounts.remove(a); saveAccounts()
        scope.launch(Dispatchers.IO) { runCatching { Rest.request("POST", "/auth/logout", json("provider" to null, "voip_provider" to null), headers = mapOf("Authorization" to a.token), auth = false) } }
    }

    fun setBuildNumber(n: Int) { Rest.buildNumber = n; sp.edit().putInt("build_number", n).apply() }

    fun onForeground(fg: Boolean) {
        foreground = fg
        if (fg) { gateway.poke(); visibleChannel?.let { markRead(it) } }
    }

    fun reconnect() = gateway.poke()

    // ------------------------------------------------------------------
    // Execução de ações com tratamento de erro
    // ------------------------------------------------------------------

    fun toast(msg: String) { toasts.tryEmit(msg) }

    /** Roda [block] em segundo plano e mostra o erro (se houver) num snackbar. */
    fun act(success: String? = null, onError: ((Throwable) -> Unit)? = null, block: suspend () -> Unit): Job = scope.launch {
        try {
            block()
            success?.let(::toast)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            onError?.invoke(e)
            toast(errorText(e))
        }
    }

    fun errorText(e: Throwable): String = when (e) {
        is ApiException -> when {
            e.captchaRequired -> "O Discord pediu um captcha. Tente entrar pelo navegador."
            e.status == 403 && e.code == 50013 -> "Você não tem permissão para isso."
            e.status == 401 -> "Sessão expirada. Entre novamente."
            else -> e.message
        }
        is java.net.UnknownHostException -> "Sem conexão com a internet"
        is java.net.SocketTimeoutException -> "Tempo de conexão esgotado"
        else -> e.message ?: e.javaClass.simpleName
    }

    // ------------------------------------------------------------------
    // Gateway
    // ------------------------------------------------------------------

    private var ackJob: Job? = null

    private fun onDispatch(t: String, d: JSONObject) {
        try {
            store.dispatch(t, d)
        } catch (e: Throwable) {
            Log.e("store", "falha ao processar $t", e)
            return
        }
        if (t.startsWith("VOICE_") || t.startsWith("CALL_")) runCatching { app.metrocord.voice.Calls.onDispatch(t, d) }.onFailure { Log.e("voz", "falha em $t", it) }
        when (t) {
            "READY" -> {
                Log.i("store", "READY: ${store.guilds.size} servidores, ${store.channels.size} canais, ${store.relationships.size} relações")
                rememberCurrentAccount()
                // Nova sessão: o que chegou enquanto estávamos desconectados não foi recebido.
                // Recarrega o canal aberto (as listas dos outros canais foram esvaziadas).
                visibleChannel?.let { c ->
                    store.channels[c]?.guildId?.let { subscribe(it, c) }
                    loading[c] = false
                    loadMessages(c)
                }
            }
            "MESSAGE_CREATE" -> {
                val cid = d.id("channel_id")
                val authorId = d.optJSONObject("author")?.id("id")
                if (cid == visibleChannel && foreground) scheduleAck(cid)
                else if (authorId != store.me?.id && prefs.notifications) maybeNotify(d)
            }
            "MESSAGE_ACK" -> Notifier.cancel(ctx, d.id("channel_id"))
        }
    }

    private fun maybeNotify(d: JSONObject) {
        // messages[...] e não messagesOf(): criar a lista aqui fazia o canal abrir sem histórico.
        val m = store.messages[d.id("channel_id")]?.lastOrNull { it.id == d.id("id") } ?: Message.parse(d)
        if (!store.mentionsMe(m)) return
        val ch = store.channels[m.channelId] ?: return
        val gs = store.guildSettings[ch.guildId ?: 0L]
        if (gs != null && (gs.isMuted() || store.isMuted(ch)) && store.me?.id !in m.mentions) return
        if (store.status == "dnd") return
        val title = if (ch.guildId == null) store.channelName(ch) else "#${ch.name} · ${store.guilds[ch.guildId]?.name ?: ""}"
        Notifier.message(ctx, ch.id, ch.guildId, title, store.displayName(m.author.id, ch.guildId), m.content.ifBlank { if (m.attachments.isNotEmpty()) "📎 Anexo" else "…" }, m.author.avatarUrl(128))
    }

    fun subscribe(guildId: Long, channelId: Long) = gateway.subscribeGuild(guildId, channelId)
    fun requestMembers(guildId: Long, ids: List<Long>) { if (ids.isNotEmpty()) gateway.requestMembers(guildId, ids) }
    fun queryMembers(guildId: Long, q: String) = gateway.requestMembers(guildId, query = q, limit = 20)

    // ------------------------------------------------------------------
    // Canais e mensagens
    // ------------------------------------------------------------------

    fun openChannel(id: Long) {
        visibleChannel = id
        val ch = store.channels[id]
        ch?.guildId?.let { subscribe(it, id) }
        if (id !in store.historyLoaded) loadMessages(id)
        markRead(id)
        Notifier.cancel(ctx, id)
    }

    fun loadMessages(channelId: Long, before: Long? = null) {
        if (loading[channelId] == true) return
        if (before != null && store.reachedStart[channelId] == true) return
        loading[channelId] = true
        act(onError = { loading[channelId] = false }) {
            val arr = Api.messages(channelId, before = before)
            val parsed = arr.map { Message.parse(it, store::userFrom) }.reversed()
            val gid = store.channels[channelId]?.guildId
            val list = store.messagesOf(channelId)
            if (before == null) {
                val pending = list.filter { it.state != Message.SENT }
                list.clear(); list.addAll(parsed); list.addAll(pending)
            } else {
                list.addAll(0, parsed.filter { p -> list.none { it.id == p.id } })
            }
            if (before == null) store.historyLoaded += channelId
            if (parsed.size < 50) store.reachedStart[channelId] = true
            loading[channelId] = false
            // Busca os membros (apelidos/cores) dos autores que ainda não conhecemos.
            if (gid != null) {
                val known = store.membersOf(gid)
                requestMembers(gid, parsed.map { it.author.id }.distinct().filter { it !in known && it != 0L }.take(100))
            }
        }
    }

    /** Carrega mensagens em volta de uma mensagem (para "ir até a mensagem"). */
    suspend fun loadAround(channelId: Long, messageId: Long) {
        val arr = Api.messages(channelId, around = messageId)
        val parsed = arr.map { Message.parse(it, store::userFrom) }.sortedBy { it.id }
        val list = store.messagesOf(channelId)
        list.clear(); list.addAll(parsed)
        store.reachedStart[channelId] = false
    }

    private fun scheduleAck(channelId: Long) {
        ackJob?.cancel()
        ackJob = scope.launch { delay(800); markRead(channelId) }
    }

    fun markRead(channelId: Long) {
        val ch = store.channels[channelId] ?: return
        val last = maxOf(ch.lastMessageId, store.messages[channelId]?.lastOrNull { it.state == Message.SENT }?.id ?: 0L)
        if (last == 0L) return
        val rs = store.readStates[channelId]
        if (rs != null && rs.lastAcked >= last && rs.mentions == 0) return
        store.readStates[channelId] = ReadState(last, 0, rs?.lastPin ?: 0)
        scope.launch(Dispatchers.IO) { Api.ack(channelId, last, store.ackToken)?.let { store.ackToken = it } }
    }

    fun markUnread(m: Message) {
        val list = store.messages[m.channelId] ?: return
        val prev = list.lastOrNull { it.id < m.id }?.id ?: (m.id - 1)
        store.readStates[m.channelId] = ReadState(prev, 0)
        act { Api.ack(m.channelId, prev, null, manual = true, mentions = 0) }
    }

    fun markGuildRead(guildId: Long) {
        val pairs = store.channels.values.filter { it.guildId == guildId && store.isUnread(it) }.map { it.id to it.lastMessageId }
        pairs.forEach { (c, m) -> store.readStates[c] = ReadState(m, 0) }
        if (pairs.isNotEmpty()) act { pairs.chunked(100).forEach { Api.ackBulk(it) } }
    }

    private var lastTyping = 0L
    fun typing(channelId: Long) {
        if (!prefs.sendTyping) return
        val now = System.currentTimeMillis()
        if (now - lastTyping < 8000) return
        lastTyping = now
        scope.launch(Dispatchers.IO) { Api.typing(channelId) }
    }

    /**
     * Envia uma mensagem com eco otimista: aparece na hora com estado "enviando" e é substituída
     * quando o Gateway confirma (pelo nonce). Mensagens acima de 2000 caracteres são divididas.
     */
    fun send(
        channelId: Long, content: String, replyTo: Message? = null, mention: Boolean = true,
        files: List<Upload> = emptyList(), silent: Boolean = false, stickers: List<Long> = emptyList(),
    ) {
        lastTyping = 0
        val parts = if (content.length <= 2000) listOf(content) else content.chunked(2000)
        parts.forEachIndexed { i, text ->
            val me = store.me ?: return
            val nonce = (snowflakeNow() + Random.nextLong(1 shl 20)).toString()
            val local = Message(
                id = Long.MAX_VALUE - Random.nextLong(1_000_000), channelId = channelId, guildId = store.channels[channelId]?.guildId,
                author = me, content = text, timestamp = System.currentTimeMillis(), nonce = nonce, state = Message.SENDING,
                refMessageId = replyTo?.id.takeIf { i == 0 }, replied = replyTo.takeIf { i == 0 }, localUploads = if (i == parts.lastIndex) files.size else 0,
            )
            store.messagesOf(channelId).add(local)
            doSend(local, mention, if (i == parts.lastIndex) files else emptyList(), silent, if (i == parts.lastIndex) stickers else emptyList())
        }
    }

    private fun doSend(local: Message, mention: Boolean, files: List<Upload>, silent: Boolean, stickers: List<Long>) {
        val body = json("content" to local.content, "nonce" to local.nonce, "tts" to false, "flags" to if (silent) 4096 else 0, "mobile_network_type" to "unknown")
        local.refMessageId?.let {
            body.put("message_reference", json("channel_id" to local.channelId.toString(), "message_id" to it.toString(), "guild_id" to local.guildId?.toString()))
            if (!mention) body.put("allowed_mentions", json("parse" to jsonArray("users", "roles", "everyone"), "replied_user" to false))
        }
        if (stickers.isNotEmpty()) body.put("sticker_ids", stickers.map { it.toString() }.toJsonArray())
        scope.launch {
            try {
                val resp = Api.sendMessage(local.channelId, body, files)
                confirmSent(local, resp)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                failSent(local, e)
            }
        }
    }

    private fun confirmSent(local: Message, resp: JSONObject) {
                val sent = Message.parse(resp, store::userFrom)
                val list = store.messagesOf(local.channelId)
                // O MESSAGE_CREATE do Gateway costuma chegar ANTES desta resposta e já substitui a mensagem local.
                // Antes, a busca por nonce achava essa mensagem já confirmada e a removia — a sua mensagem sumia.
                val i = list.indexOfFirst { it.nonce == local.nonce && it.state != Message.SENT }
                when {
                    i < 0 -> if (list.none { it.id == sent.id }) list.add(sent)
                    list.any { it.id == sent.id } -> list.removeAt(i)
                    else -> list[i] = sent
                }
                store.channels[local.channelId]?.let { store.channels[it.id] = it.copy(lastMessageId = maxOf(it.lastMessageId, sent.id)) }
                store.readStates[local.channelId] = ReadState(sent.id, 0)
    }

    private fun failSent(local: Message, e: Throwable) {
        Log.w("send", "falha ao enviar: ${e.message}")
        val list = store.messagesOf(local.channelId)
        val i = list.indexOfFirst { it.nonce == local.nonce && it.state != Message.SENT }
        if (i >= 0) list[i] = list[i].copy(state = Message.FAILED)
        toast(errorText(e))
    }

    /**
     * Mensagem de voz: o áudio vai para o upload na nuvem (PUT direto na URL assinada)
     * e a mensagem referencia o arquivo enviado, com duração e forma de onda.
     */
    fun sendVoice(channelId: Long, file: java.io.File, durationSecs: Double, waveform: ByteArray, replyTo: Message? = null) {
        val me = store.me ?: return
        val nonce = (snowflakeNow() + Random.nextLong(1 shl 20)).toString()
        val local = Message(
            id = Long.MAX_VALUE - Random.nextLong(1_000_000), channelId = channelId, guildId = store.channels[channelId]?.guildId,
            author = me, content = "", timestamp = System.currentTimeMillis(), nonce = nonce, state = Message.SENDING,
            refMessageId = replyTo?.id, replied = replyTo, localUploads = 1,
        )
        store.messagesOf(channelId).add(local)
        scope.launch {
            try {
                val up = Api.requestUploads(channelId, listOf("voice-message.ogg" to file.length())).getJSONObject(0)
                withContext(Dispatchers.IO) {
                    val req = okhttp3.Request.Builder().url(up.getString("upload_url"))
                        .put(file.asRequestBody("audio/ogg".toMediaType()))
                        .header("User-Agent", Rest.userAgent).build()
                    Rest.client.newCall(req).execute().use { if (!it.isSuccessful) throw java.io.IOException("upload falhou: HTTP ${it.code}") }
                }
                val att = json(
                    "id" to "0", "filename" to "voice-message.ogg", "uploaded_filename" to up.getString("upload_filename"),
                    "duration_secs" to durationSecs, "waveform" to android.util.Base64.encodeToString(waveform, android.util.Base64.NO_WRAP),
                )
                val body = json("content" to "", "nonce" to nonce, "flags" to 8192, "attachments" to JSONArray().put(att), "channel_id" to channelId.toString(), "type" to 0)
                replyTo?.let { body.put("message_reference", json("channel_id" to channelId.toString(), "message_id" to it.id.toString(), "guild_id" to local.guildId?.toString())) }
                confirmSent(local, Api.sendMessage(channelId, body))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                failSent(local, e)
            } finally {
                file.delete()
            }
        }
    }

    // ---------------------------------------------------------------------------
    // Verificação em duas etapas para ações sensíveis
    // ---------------------------------------------------------------------------

    /** Pedido de código exibido pela interface; [answer] recebe (tipo, dado) ou null se cancelado. */
    class MfaPrompt(val methods: List<String>, val answer: kotlinx.coroutines.CompletableDeferred<Pair<String, String>?>)
    var mfaPrompt by mutableStateOf<MfaPrompt?>(null)

    /**
     * Executa [block]; se o Discord responder 60003 (verificação necessária), pede o código ao usuário,
     * valida em /mfa/finish e repete com o cabeçalho X-Discord-MFA-Authorization.
     */
    suspend fun <T> withMfa(block: suspend (mfaToken: String?) -> T): T {
        try {
            return block(null)
        } catch (e: ApiException) {
            val mfa = e.body?.optJSONObject("mfa")
            if (e.code != 60003 || mfa == null) throw e
            val methods = mfa.optJSONArray("methods").map { it.optString("type") }.ifEmpty { listOf("password") }
            val answer = kotlinx.coroutines.CompletableDeferred<Pair<String, String>?>()
            withContext(Dispatchers.Main) { mfaPrompt = MfaPrompt(methods, answer) }
            val (type, data) = try { answer.await() } finally { withContext(Dispatchers.Main) { mfaPrompt = null } } ?: throw kotlinx.coroutines.CancellationException("verificação cancelada")
            val token = Api.mfaFinish(mfa.getString("ticket"), type, data)
            return block(token)
        }
    }

    /** O Discord troca o token ao ligar/desligar a 2FA: guarda o novo sem reiniciar a sessão. */
    fun replaceToken(newToken: String) {
        token = newToken; Rest.token = newToken
        sp.edit().putString("token", newToken).apply()
        rememberCurrentAccount()
    }

    fun retry(m: Message) {
        val list = store.messagesOf(m.channelId)
        val i = list.indexOfFirst { it.nonce == m.nonce }
        if (i >= 0) list[i] = m.copy(state = Message.SENDING)
        doSend(m, true, emptyList(), false, emptyList())
    }

    fun discardFailed(m: Message) { store.messagesOf(m.channelId).removeAll { it.nonce == m.nonce && it.state != Message.SENT } }

    fun edit(m: Message, content: String) = act {
        val r = Api.editMessage(m.channelId, m.id, json("content" to content))
        store.editMessage(m.channelId, m.id) { Message.parse(r, store::userFrom).copy(replied = it.replied) }
    }

    fun delete(m: Message) = act {
        Api.deleteMessage(m.channelId, m.id)
        store.messages[m.channelId]?.removeAll { it.id == m.id }
    }

    fun toggleReaction(m: Message, e: Emoji, burst: Boolean = false) {
        val r = m.reactions.firstOrNull { it.emoji.apiName == e.apiName }
        val had = if (burst) r?.meBurst == true else r?.me == true
        // Atualização otimista; o evento do Gateway é ignorado se já estiver aplicado.
        store.editMessage(m.channelId, m.id) { msg ->
            val list = msg.reactions.toMutableList()
            val i = list.indexOfFirst { it.emoji.apiName == e.apiName }
            if (i < 0) list.add(app.metrocord.data.Reaction(e, 1, !burst, if (burst) 1 else 0, burst))
            else {
                val x = list[i]
                val nx = x.copy(count = x.count + if (had) -1 else 1, me = if (!burst) !had else x.me, meBurst = if (burst) !had else x.meBurst)
                if (nx.count <= 0) list.removeAt(i) else list[i] = nx
            }
            msg.copy(reactions = list)
        }
        act { if (had) Api.unreact(m.channelId, m.id, e.apiName, burst) else Api.react(m.channelId, m.id, e.apiName, burst) }
        if (!had) addRecentEmoji(e)
    }

    fun addRecentEmoji(e: Emoji) {
        val key = if (e.id != null) "${e.name}:${e.id}:${if (e.animated) 1 else 0}" else e.name
        val list = prefs.recentEmojis.split('\u0001').filter { it.isNotBlank() && it != key }
        prefs.recentEmojis = (listOf(key) + list).take(24).joinToString("\u0001")
    }

    fun recentEmojis(): List<Emoji> = prefs.recentEmojis.split('\u0001').filter { it.isNotBlank() }.map {
        val p = it.split(':')
        if (p.size == 3) Emoji(p[1].toLongOrNull(), p[0], p[2] == "1") else Emoji(null, it)
    }

    fun togglePin(m: Message) = act(if (m.pinned) "Mensagem desafixada" else "Mensagem fixada") {
        if (m.pinned) Api.unpin(m.channelId, m.id) else Api.pin(m.channelId, m.id)
        store.editMessage(m.channelId, m.id) { it.copy(pinned = !m.pinned) }
    }

    fun vote(m: Message, answers: List<Int>) = act { Api.vote(m.channelId, m.id, answers) }

    fun forward(m: Message, target: Long, comment: String?) = act("Mensagem encaminhada") {
        Api.sendMessage(target, json(
            "content" to "", "nonce" to snowflakeNow().toString(),
            "message_reference" to json("type" to 1, "channel_id" to m.channelId.toString(), "message_id" to m.id.toString(), "guild_id" to m.guildId?.toString()),
        ))
        if (!comment.isNullOrBlank()) Api.sendMessage(target, json("content" to comment))
    }

    fun openDm(userId: Long, then: (Long) -> Unit) = act {
        val existing = store.channels.values.firstOrNull { it.type == ChannelType.DM && it.recipients == listOf(userId) }
        if (existing != null) { then(existing.id); return@act }
        val c = Api.openDm(userId)
        c.optJSONArray("recipients").each { store.putUser(it) }
        val ch = Channel.parse(c); store.channels[ch.id] = ch
        then(ch.id)
    }

    // ------------------------------------------------------------------
    // Presença e status
    // ------------------------------------------------------------------

    fun setStatus(status: String) = act {
        store.status = status
        gateway.updatePresence(status, customActivity())
        Api.modifySettings(json("status" to status))
    }

    fun setCustomStatus(text: String?, emoji: Emoji?, expiresMs: Long?) = act {
        val cs = if (text.isNullOrBlank() && emoji == null) JSONObject.NULL else json(
            "text" to text?.ifBlank { null }, "emoji_name" to emoji?.name, "emoji_id" to emoji?.id?.toString(),
            "expires_at" to expiresMs?.let { java.time.Instant.ofEpochMilli(it).toString() },
        )
        Api.modifySettings(JSONObject().put("custom_status", cs))
        store.customStatus = text?.ifBlank { null }; store.customEmoji = emoji
        gateway.updatePresence(store.status, customActivity())
    }

    private fun customActivity(): JSONArray {
        val t = store.customStatus; val e = store.customEmoji
        if (t == null && e == null) return JSONArray()
        val a = json("type" to 4, "name" to "Custom Status", "state" to t)
        e?.let { a.put("emoji", json("name" to it.name, "id" to it.id?.toString(), "animated" to it.animated)) }
        return JSONArray().put(a)
    }

    fun voiceJoin(guildId: Long?, channelId: Long?) { if (channelId == null) app.metrocord.voice.Calls.leave() else app.metrocord.voice.Calls.join(guildId, channelId) }
    fun updateVoiceState(guildId: Long?, channelId: Long?, mute: Boolean, deaf: Boolean) = gateway.voiceState(guildId, channelId, mute, deaf)

    // ------------------------------------------------------------------
    // Comandos de aplicativos (slash commands) e componentes
    // ------------------------------------------------------------------

    suspend fun commandsFor(channel: Channel): List<AppCommand> {
        val key = channel.guildId ?: channel.id
        commandCache[key]?.let { return it }
        val idx = runCatching { if (channel.guildId != null) Api.commandIndex(guildId = channel.guildId) else Api.commandIndex(channelId = channel.id) }.getOrNull()
        val user = runCatching { Api.userCommandIndex() }.getOrNull()
        val out = ArrayList<AppCommand>()
        for (src in listOfNotNull(idx, user)) {
            val apps = src.optJSONArray("applications").map { it.id("id") to (it.optString("name") to it.optString("icon").ifBlank { null }) }.toMap()
            src.optJSONArray("application_commands").each { c ->
                if (c.optInt("type", 1) != 1) return@each
                val app = apps[c.id("application_id")]
                out.add(AppCommand(
                    c.id("id"), c.id("application_id"), c.optString("version"), c.optString("name"), c.optString("description"), 1,
                    c.optJSONArray("options").map(CommandOption::parse), c.optString("guild_id").toLongOrNull(), app?.first, app?.second,
                ))
            }
        }
        val dedup = out.distinctBy { it.id }
        commandCache[key] = dedup
        return dedup
    }

    fun runCommand(channel: Channel, cmd: AppCommand, options: JSONArray, sub: List<String> = emptyList()) = act {
        var opts = options
        // Subcomandos: embrulha as opções dentro do(s) subcomando(s).
        for (name in sub.reversed()) {
            val type = if (sub.size == 2 && name == sub[0]) 2 else 1
            opts = JSONArray().put(json("type" to type, "name" to name, "options" to opts))
        }
        Api.interaction(json(
            "type" to 2, "application_id" to cmd.appId.toString(), "guild_id" to channel.guildId?.toString(), "channel_id" to channel.id.toString(),
            "session_id" to store.sessionId, "nonce" to snowflakeNow().toString(), "analytics_location" to "slash_ui",
            "data" to json("version" to cmd.version, "id" to cmd.id.toString(), "name" to cmd.name, "type" to 1, "options" to opts, "attachments" to JSONArray()),
        ))
    }

    fun clickComponent(m: Message, customId: String, type: Int, values: List<String>? = null) = act {
        val data = json("component_type" to type, "custom_id" to customId)
        values?.let { data.put("type", type); data.put("values", it.toJsonArray()) }
        Api.interaction(json(
            "type" to 3, "nonce" to snowflakeNow().toString(), "guild_id" to m.guildId?.toString(), "channel_id" to m.channelId.toString(),
            "message_flags" to m.flags, "message_id" to m.id.toString(), "application_id" to (m.applicationId ?: m.author.id).toString(),
            "session_id" to store.sessionId, "data" to data,
        ))
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    fun snowflakeNow(): Long = (System.currentTimeMillis() - 1420070400000L) shl 22

    fun canSend(ch: Channel): Boolean {
        if (ch.guildId == null) return true
        if (ch.isThread && ch.locked && !store.can(ch.guildId, ch.id, Perm.MANAGE_THREADS)) return false
        return store.can(ch.guildId, ch.id, if (ch.isThread) Perm.SEND_IN_THREADS else Perm.SEND_MESSAGES)
    }

    suspend fun <T> io(block: suspend () -> T): T = withContext(Dispatchers.IO) { block() }

    fun userOrFetch(id: Long): User? {
        store.users[id]?.let { return it }
        act { store.putUser(Api.user(id)) }
        return null
    }

    private fun jsonArray(vararg s: String) = JSONArray().apply { s.forEach { put(it) } }
}
