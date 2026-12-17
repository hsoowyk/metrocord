package app.metrocord.ui

import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Gif
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.metrocord.Client
import app.metrocord.data.AppCommand
import app.metrocord.data.Channel
import app.metrocord.data.ChannelType
import app.metrocord.data.CommandOption
import app.metrocord.data.Emoji
import app.metrocord.data.Message
import app.metrocord.data.Perm
import app.metrocord.net.Api
import app.metrocord.net.Upload
import app.metrocord.net.json
import app.metrocord.net.toJsonArray
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import org.json.JSONArray
import app.metrocord.net.Rest

/** Arquivo escolhido pelo usuário, ainda não enviado. */
class PendingFile(val uri: Uri, val name: String, val size: Long, val mime: String) {
    var spoiler by mutableStateOf(false)
}

/** Estado do compositor, guardado por canal (rascunhos). */
class ComposerState {
    var text by mutableStateOf(TextFieldValue(""))
    var replyTo by mutableStateOf<Message?>(null)
    var replyMention by mutableStateOf(true)
    var editing by mutableStateOf<Message?>(null)
    val files = mutableStateListOf<PendingFile>()
    var silent by mutableStateOf(false)
}

private val drafts = HashMap<Long, ComposerState>()

@Composable
fun ChatScreen(app: AppState, channelId: Long, modifier: Modifier = Modifier) {
    val s = Client.store
    val ch = s.channels[channelId] ?: run { Empty("Canal não encontrado", modifier.fillMaxSize()); return }
    val composer = remember(channelId) { drafts.getOrPut(channelId) { ComposerState() } }
    if (ChannelType.isForum(ch.type)) { ForumView(app, ch, modifier); return }
    Column(modifier.fillMaxSize()) {
        MessageList(app, ch, composer, Modifier.weight(1f))
        TypingIndicator(ch)
        ch.guildId?.let { MemberVerificationBar(it) }
        when {
            ch.isMessageRequest -> MessageRequestBar(app, ch)
            !Client.canSend(ch) -> Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (ch.isThread && ch.locked) "Esta thread está trancada." else "Você não tem permissão para enviar mensagens neste canal.",
                    Modifier.padding(16.dp).navigationBarsPadding(), color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> Composer(app, ch, composer)
        }
    }
}

@Composable
private fun MessageRequestBar(app: AppState, ch: Channel) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp).navigationBarsPadding()) {
            Text("Esta pessoa quer conversar com você.", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                androidx.compose.material3.Button(onClick = { Client.act("Pedido aceito") { Api.acceptMessageRequest(ch.id); Client.store.channels[ch.id] = ch.copy(isMessageRequest = false) } }) { Text("Aceitar") }
                androidx.compose.material3.OutlinedButton(onClick = { Client.act("Pedido ignorado") { Api.rejectMessageRequest(ch.id); Client.store.channels.remove(ch.id); app.openFriends() } }) { Text("Ignorar") }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Lista de mensagens
// ---------------------------------------------------------------------------

@Composable
private fun MessageList(app: AppState, ch: Channel, composer: ComposerState, modifier: Modifier) {
    val s = Client.store
    val messages = s.messagesOf(ch.id)
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Linha de "novas mensagens": o último lido no momento em que o canal foi aberto.
    val unreadFrom = remember(ch.id) { s.readStates[ch.id]?.lastAcked ?: Long.MAX_VALUE }
    var highlight by remember(ch.id) { mutableStateOf<Long?>(null) }
    val loading = Client.loading[ch.id] == true

    suspend fun jump(cid: Long, mid: Long) {
        if (cid != ch.id) { app.openChannel(cid, jump = mid); return }
        var idx = messages.indexOfFirst { it.id == mid }
        if (idx < 0) {
            runCatching { Client.loadAround(cid, mid) }.onFailure { Client.toast("Não foi possível carregar a mensagem") }
            idx = messages.indexOfFirst { it.id == mid }
        }
        if (idx >= 0) { state.scrollToItem(messages.size - 1 - idx); highlight = mid }
    }

    LaunchedEffect(ch.id, app.jumpTo) {
        app.jumpTo?.let { jump(ch.id, it); app.jumpTo = null }
    }
    // Carrega mensagens antigas quando chega perto do topo.
    LaunchedEffect(ch.id) {
        snapshotFlow { state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }.distinctUntilChanged().collect { last ->
            if (messages.isNotEmpty() && last >= messages.size - 8 && s.reachedStart[ch.id] != true) Client.loadMessages(ch.id, before = messages.first().id)
        }
    }
    // Mantém a lista no fim quando chega mensagem nova e o usuário já está no fim.
    LaunchedEffect(ch.id) {
        snapshotFlow { messages.lastOrNull()?.id }.collect { if (state.firstVisibleItemIndex <= 2) state.scrollToItem(0) }
    }
    Box(modifier) {
        if (messages.isEmpty() && loading) Loading(Modifier.fillMaxSize())
        LazyColumn(state = state, reverseLayout = true, modifier = Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 8.dp)) {
            val n = messages.size
            itemsIndexed(List(n) { messages[n - 1 - it] }, key = { _, m -> m.nonce?.takeIf { m.state != Message.SENT } ?: m.id.toString() }, contentType = { _, m -> if (m.isSystem) 1 else 0 }) { i, m ->
                val prev = if (i + 1 < n) messages[n - 2 - i] else null
                val grouped = prev != null && prev.author.id == m.author.id && !prev.isSystem && !m.isSystem && m.type != 19 &&
                    m.timestamp - prev.timestamp < 7 * 60_000 && isSameDay(prev.timestamp, m.timestamp) && m.webhookId == null && m.interactionName == null &&
                    !(prev.id <= unreadFrom && m.id > unreadFrom)
                Column {
                    if (prev == null || !isSameDay(prev.timestamp, m.timestamp)) DateDivider(m.timestamp)
                    if (prev != null && prev.id <= unreadFrom && m.id > unreadFrom && m.author.id != s.me?.id && unreadFrom != Long.MAX_VALUE) NewDivider()
                    MessageRow(m, grouped, app, highlight == m.id, onReply = { composer.replyTo = it }, onJump = { c, id -> scope.launch { jump(c, id) } })
                }
            }
            if (s.reachedStart[ch.id] == true) item { ChannelStart(ch) }
            else if (loading && messages.isNotEmpty()) item { Loading() }
        }
        val atBottom by remember { derivedStateOf { state.firstVisibleItemIndex > 6 } }
        AnimatedVisibility(atBottom, Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            SmallFloatingActionButton(onClick = { scope.launch { state.animateScrollToItem(0) } }) { Icon(Icons.Default.KeyboardArrowDown, "Ir para o fim") }
        }
    }
}

@Composable
private fun DateDivider(ms: Long) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f))
        Text("  ${formatDate(ms)}  ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider(Modifier.weight(1f))
    }
}

@Composable
private fun NewDivider() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
        Pill("NOVAS", MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError)
    }
}

@Composable
private fun ChannelStart(ch: Channel) {
    val s = Client.store
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        if (ch.type == ChannelType.DM) {
            val u = s.users[ch.recipients.firstOrNull() ?: 0]
            Avatar(u, 80.dp)
            Text(u?.displayName ?: "", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Este é o começo do seu histórico de mensagens diretas com ${u?.displayName}.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) { Icon(channelIcon(ch), null, Modifier.padding(16.dp).size(36.dp)) }
            Text(if (ch.guildId != null) "Boas-vindas a #${ch.name}!" else s.channelName(ch), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Este é o começo do canal.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TypingIndicator(ch: Channel) {
    val s = Client.store
    val who = s.typing[ch.id]?.keys?.map { s.displayName(it, ch.guildId) }.orEmpty()
    AnimatedVisibility(who.isNotEmpty()) {
        Text(
            when (who.size) {
                0 -> ""; 1 -> "${who[0]} está digitando…"; 2 -> "${who[0]} e ${who[1]} estão digitando…"
                3 -> "${who[0]}, ${who[1]} e ${who[2]} estão digitando…"; else -> "Várias pessoas estão digitando…"
            },
            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
        )
    }
}

// ---------------------------------------------------------------------------
// Compositor
// ---------------------------------------------------------------------------

private sealed interface Suggestion {
    data class User(val id: Long, val label: String, val sub: String) : Suggestion
    data class Role(val id: Long, val name: String, val color: Int) : Suggestion
    data class Chan(val c: Channel) : Suggestion
    data class Emo(val e: Emoji, val code: String) : Suggestion
    data class Cmd(val c: AppCommand) : Suggestion
    data class Special(val text: String, val desc: String) : Suggestion
}

@Composable
private fun Composer(app: AppState, ch: Channel, st: ComposerState) {
    val s = Client.store
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var emojiPicker by remember { mutableStateOf(false) }
    var gifPicker by remember { mutableStateOf(false) }
    val recorder = remember(ch.id) { VoiceRecorder(ctx) }
    val startVoice = rememberVoiceStarter(recorder)
    var plusMenu by remember { mutableStateOf(false) }
    var pollDialog by remember { mutableStateOf(false) }
    var command by remember { mutableStateOf<AppCommand?>(null) }
    var commands by remember(ch.id) { mutableStateOf<List<AppCommand>?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> uris.forEach { pendingFrom(ctx, it)?.let(st.files::add) } }
    val media = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris -> uris.forEach { pendingFrom(ctx, it)?.let(st.files::add) } }

    // Conteúdo compartilhado de outro app vai para o canal aberto.
    LaunchedEffect(app.sharedText, app.sharedUris) {
        app.sharedText?.let { st.text = TextFieldValue(st.text.text + it, TextRange(st.text.text.length + it.length)); app.sharedText = null }
        if (app.sharedUris.isNotEmpty()) { app.sharedUris.forEach { pendingFrom(ctx, it)?.let(st.files::add) }; app.sharedUris = emptyList() }
    }

    // Sugestões de autocompletar com base na palavra sob o cursor.
    val text = st.text.text
    val cursor = st.text.selection.start.coerceIn(0, text.length)
    val wordStart = text.lastIndexOfAny(charArrayOf(' ', '\n'), (cursor - 1).coerceAtLeast(0)).let { if (it < 0 || cursor == 0) 0 else it + 1 }.coerceAtMost(cursor)
    val word = text.substring(wordStart, cursor)
    if (word.startsWith("/") && wordStart == 0 && commands == null) LaunchedEffect(ch.id) { commands = runCatching { Client.commandsFor(ch) }.getOrDefault(emptyList()) }
    val suggestions: List<Suggestion> = remember(word, ch.id, commands, s.readyVersion) {
        val q = word.drop(1).lowercase()
        when {
            word.startsWith("@") -> buildList {
                val gid = ch.guildId
                if (gid != null) {
                    if (q.isNotEmpty()) Client.queryMembers(gid, q)
                    s.membersOf(gid).values.asSequence().mapNotNull { m -> s.users[m.userId]?.let { u -> Triple(u, m.nick, m) } }
                        .filter { (u, nick, _) -> q.isEmpty() || u.username.lowercase().startsWith(q) || u.displayName.lowercase().startsWith(q) || nick?.lowercase()?.startsWith(q) == true }
                        .take(12).forEach { (u, nick, _) -> add(Suggestion.User(u.id, nick ?: u.displayName, u.username)) }
                    if (s.can(gid, ch.id, Perm.MENTION_EVERYONE) || true) {
                        if ("everyone".startsWith(q)) add(Suggestion.Special("@everyone", "Notifica todos que podem ver o canal"))
                        if ("here".startsWith(q)) add(Suggestion.Special("@here", "Notifica quem está online"))
                    }
                    s.roles[gid]?.values?.filter { it.id != gid && (it.mentionable || s.can(gid, ch.id, Perm.MENTION_EVERYONE)) && it.name.lowercase().startsWith(q) }?.take(5)
                        ?.forEach { add(Suggestion.Role(it.id, it.name, it.color)) }
                } else {
                    (ch.recipients + listOfNotNull(s.me?.id)).mapNotNull { s.users[it] }.filter { q.isEmpty() || it.username.lowercase().startsWith(q) || it.displayName.lowercase().startsWith(q) }
                        .forEach { add(Suggestion.User(it.id, it.displayName, it.username)) }
                }
            }
            word.startsWith("#") && ch.guildId != null -> s.channels.values.filter {
                it.guildId == ch.guildId && it.type != ChannelType.CATEGORY && it.name.lowercase().contains(q) && s.can(ch.guildId, it.id, Perm.VIEW_CHANNEL)
            }.sortedBy { !it.name.lowercase().startsWith(q) }.take(10).map { Suggestion.Chan(it) }
            word.startsWith(":") && q.length >= 2 && !q.endsWith(":") -> buildList {
                s.emojis.values.flatten().filter { it.name.lowercase().contains(q) && (it.guildId == ch.guildId || s.me?.premiumType != 0) }.take(10)
                    .forEach { add(Suggestion.Emo(it, it.markdown)) }
                Emojis.search(ctx, q, 15).forEach { add(Suggestion.Emo(Emoji(null, it.glyph), it.glyph)) }
            }
            word.startsWith("/") && wordStart == 0 -> buildList {
                listOf("shrug" to "¯\\_(ツ)_/¯", "tableflip" to "(╯°□°)╯︵ ┻━┻", "unflip" to "┬─┬ノ( º _ ºノ)", "me" to "Texto em itálico", "spoiler" to "Marca como spoiler")
                    .filter { it.first.startsWith(q) }.forEach { add(Suggestion.Special("/${it.first}", it.second)) }
                commands.orEmpty().filter { it.name.startsWith(q) }.take(25).forEach { add(Suggestion.Cmd(it)) }
            }
            else -> emptyList()
        }
    }

    fun replaceWord(with: String) {
        val t = text.substring(0, wordStart) + with + " " + text.substring(cursor)
        st.text = TextFieldValue(t, TextRange(wordStart + with.length + 1))
    }

    fun send() {
        var content = st.text.text.trim()
        val edit = st.editing
        if (edit != null) {
            if (content.isNotEmpty() && content != edit.content) Client.edit(edit, content)
            st.editing = null; st.text = TextFieldValue(""); return
        }
        // Atalhos de texto clássicos.
        when {
            content.startsWith("/shrug") -> content = content.removePrefix("/shrug").trim() + " ¯\\\\_(ツ)_/¯"
            content.startsWith("/tableflip") -> content = content.removePrefix("/tableflip").trim() + " (╯°□°)╯︵ ┻━┻"
            content.startsWith("/unflip") -> content = content.removePrefix("/unflip").trim() + " ┬─┬ノ( º _ ºノ)"
            content.startsWith("/me ") -> content = "_${content.removePrefix("/me ").trim()}_"
            content.startsWith("/spoiler ") -> content = "||${content.removePrefix("/spoiler ").trim()}||"
            content.startsWith("s/") && content.count { it == '/' } >= 2 -> {
                // s/antigo/novo edita a última mensagem enviada
                val p = content.split('/')
                s.messagesOf(ch.id).lastOrNull { it.author.id == s.me?.id && it.state == Message.SENT }?.let { Client.edit(it, it.content.replace(p[1], p.getOrElse(2) { "" })) }
                st.text = TextFieldValue(""); return
            }
        }
        if (content.isEmpty() && st.files.isEmpty()) return
        val uploads = st.files.map { f -> Upload(f.name, f.mime, uriBody(ctx, f.uri, f.mime, f.size), f.spoiler) }
        Client.send(ch.id, content, st.replyTo, st.replyMention, uploads, st.silent)
        st.text = TextFieldValue(""); st.replyTo = null; st.files.clear(); st.replyMention = true
    }

    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.navigationBarsPadding().imePadding()) {
            if (suggestions.isNotEmpty()) {
                LazyColumn(Modifier.heightIn(max = 240.dp).fillMaxWidth()) {
                    items(suggestions.size) { i ->
                        val sg = suggestions[i]
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                when (sg) {
                                    is Suggestion.User -> replaceWord("<@${sg.id}>")
                                    is Suggestion.Role -> replaceWord("<@&${sg.id}>")
                                    is Suggestion.Chan -> replaceWord("<#${sg.c.id}>")
                                    is Suggestion.Emo -> replaceWord(sg.code)
                                    is Suggestion.Special -> replaceWord(sg.text)
                                    is Suggestion.Cmd -> { command = sg.c; st.text = TextFieldValue("") }
                                }
                            }.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            when (sg) {
                                is Suggestion.User -> { Avatar(s.users[sg.id], 28.dp); Text("  ${sg.label}", fontWeight = FontWeight.SemiBold); Text("  ${sg.sub}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                                is Suggestion.Role -> Text("@${sg.name}", color = if (sg.color != 0) sg.color.toColor() else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                is Suggestion.Chan -> { Icon(channelIcon(sg.c), null, Modifier.size(20.dp)); Text("  ${sg.c.name}"); sg.c.parentId?.let { Text("  ${s.channels[it]?.name ?: ""}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) } }
                                is Suggestion.Emo -> { EmojiImage(sg.e, 24.dp); Text("  :${if (sg.e.id != null) sg.e.name else Emojis.all(ctx).firstOrNull { it.glyph == sg.e.name }?.name ?: sg.e.name}:") }
                                is Suggestion.Special -> { Text(sg.text, fontWeight = FontWeight.SemiBold); Text("  ${sg.desc}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                                is Suggestion.Cmd -> {
                                    if (sg.c.appIcon != null) AsyncImage("${Rest.CDN}/app-icons/${sg.c.appId}/${sg.c.appIcon}.webp?size=64", null, Modifier.size(28.dp).clip(RoundedCornerShape(50)))
                                    else Icon(Icons.Default.Terminal, null, Modifier.size(28.dp))
                                    Column(Modifier.padding(start = 10.dp)) {
                                        Text("/${sg.c.name}", fontWeight = FontWeight.SemiBold)
                                        Text(listOfNotNull(sg.c.appName, sg.c.description.ifBlank { null }).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
            }
            st.replyTo?.let { r ->
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Respondendo a ", style = MaterialTheme.typography.labelMedium)
                    Text(s.displayName(r.author.id, ch.guildId), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                    if (r.author.id != s.me?.id) TextButton(onClick = { st.replyMention = !st.replyMention }) {
                        Icon(Icons.Default.AlternateEmail, null, Modifier.size(16.dp)); Text(if (st.replyMention) " LIGADO" else " DESLIGADO")
                    }
                    IconButton(onClick = { st.replyTo = null }) { Icon(Icons.Default.Close, "Cancelar resposta") }
                }
            }
            st.editing?.let {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Edit, null, Modifier.size(16.dp))
                    Text("  Editando mensagem", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { st.editing = null; st.text = TextFieldValue("") }) { Icon(Icons.Default.Close, "Cancelar edição") }
                }
            }
            if (st.files.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                st.files.forEach { f -> FileChip(f) { st.files.remove(f) } }
            }
            if (recorder.recording) VoiceRecordBar(recorder, onCancel = { recorder.cancel() }, onSend = {
                val r = recorder.finish()
                if (r == null) Client.toast("Gravação curta demais") else { Client.sendVoice(ch.id, r.first, r.second, r.third, st.replyTo); st.replyTo = null }
            }) else Row(Modifier.padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.Bottom) {
                Box {
                    IconButton(onClick = { plusMenu = true }) { Icon(Icons.Default.Add, "Mais") }
                    DropdownMenu(plusMenu, { plusMenu = false }) {
                        DropdownMenuItem({ Text("Fotos e vídeos") }, { plusMenu = false; media.launch(androidx.activity.result.PickVisualMediaRequest()) }, leadingIcon = { Icon(Icons.Default.AttachFile, null) })
                        DropdownMenuItem({ Text("Arquivo") }, { plusMenu = false; pick.launch("*/*") }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.InsertDriveFile, null) })
                        if (ch.guildId == null || s.can(ch.guildId, ch.id, Perm.SEND_POLLS)) DropdownMenuItem({ Text("Criar enquete") }, { plusMenu = false; pollDialog = true }, leadingIcon = { Icon(Icons.Default.BarChart, null) })
                        DropdownMenuItem({ Text("Comandos de apps") }, { plusMenu = false; st.text = TextFieldValue("/", TextRange(1)) }, leadingIcon = { Icon(Icons.Default.Terminal, null) })
                        DropdownMenuItem(
                            { Text(if (st.silent) "Mensagem silenciosa: ligada" else "Mensagem silenciosa") }, { st.silent = !st.silent; plusMenu = false },
                            leadingIcon = { Icon(Icons.Default.NotificationsOff, null) },
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).padding(start = 16.dp, top = 12.dp, bottom = 12.dp)) {
                            if (st.text.text.isEmpty()) Text(
                                if (st.silent) "Mensagem silenciosa" else "Conversar em ${if (ch.guildId != null) "#" else "@"}${s.channelName(ch)}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            BasicTextField(
                                st.text,
                                onValueChange = {
                                    if (it.text != st.text.text && it.text.isNotEmpty()) Client.typing(ch.id)
                                    st.text = it
                                },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                maxLines = 8,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = if (Client.prefs.enterSends) ImeAction.Send else ImeAction.Default),
                                keyboardActions = KeyboardActions(onSend = { send() }),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (st.editing == null) IconButton(onClick = { gifPicker = true }) { Icon(Icons.Default.Gif, "GIFs e figurinhas") }
                        IconButton(onClick = { emojiPicker = true }) { Icon(Icons.Default.EmojiEmotions, "Emojis") }
                    }
                }
                Spacer(Modifier.width(6.dp))
                val canSend = st.text.text.isNotBlank() || st.files.isNotEmpty()
                val canVoice = !canSend && st.editing == null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q &&
                    (ch.guildId == null || s.can(ch.guildId, ch.id, Perm.SEND_VOICE_MESSAGES))
                if (canVoice) FilledIconButton(onClick = startVoice, modifier = Modifier.size(48.dp)) { Icon(Icons.Default.Mic, "Gravar mensagem de voz") }
                else FilledIconButton(onClick = { send() }, enabled = canSend, modifier = Modifier.size(48.dp)) {
                    Icon(if (st.editing != null) Icons.Default.Edit else Icons.AutoMirrored.Filled.Send, "Enviar")
                }
            }
            if (ch.rateLimit > 0 && !s.can(ch.guildId, ch.id, Perm.MANAGE_MESSAGES)) Text(
                "Modo lento: ${ch.rateLimit}s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 64.dp, bottom = 4.dp),
            )
        }
    }

    // Seta para cima (teclado físico) edita a última mensagem: aqui fica num gesto de menu.
    LaunchedEffect(Unit) { editRequests[ch.id] = { m -> st.editing = m; st.replyTo = null; st.text = TextFieldValue(m.content, TextRange(m.content.length)) } }
    LaunchedEffect(Unit) { replyRequests[ch.id] = { m -> st.replyTo = m; st.editing = null } }

    if (emojiPicker) EmojiPickerSheet(ch.guildId, onDismiss = { emojiPicker = false }) { e ->
        val code = if (e.id != null) e.markdown else e.name
        val t = st.text.text; val c = st.text.selection.start.coerceIn(0, t.length)
        st.text = TextFieldValue(t.substring(0, c) + code + t.substring(c), TextRange(c + code.length))
        Client.addRecentEmoji(e)
    }
    if (gifPicker) GifStickerSheet(ch.guildId, onDismiss = { gifPicker = false },
        onGif = { url -> gifPicker = false; Client.send(ch.id, url, st.replyTo, st.replyMention); st.replyTo = null },
        onSticker = { id -> gifPicker = false; Client.send(ch.id, "", st.replyTo, st.replyMention, stickers = listOf(id)); st.replyTo = null })
    if (pollDialog) PollDialog(onDismiss = { pollDialog = false }) { body -> Client.act { Api.sendMessage(ch.id, body) } }
    command?.let { c -> CommandDialog(ch, c, onDismiss = { command = null }) }
}

/** Pedidos de edição/resposta vindos do menu da mensagem para o compositor do canal. */
val editRequests = HashMap<Long, (Message) -> Unit>()
val replyRequests = HashMap<Long, (Message) -> Unit>()

@Composable
private fun FileChip(f: PendingFile, onRemove: () -> Unit) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Column(Modifier.width(120.dp)) {
            Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                if (f.mime.startsWith("image/")) AsyncImage(f.uri, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Icon(Icons.AutoMirrored.Filled.InsertDriveFile, null, Modifier.size(36.dp))
                Row(Modifier.align(Alignment.TopEnd)) {
                    IconButton(onClick = { f.spoiler = !f.spoiler }, modifier = Modifier.size(32.dp)) {
                        Icon(if (f.spoiler) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Spoiler", Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), RoundedCornerShape(50)).padding(4.dp))
                    }
                    IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, "Remover", Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), RoundedCornerShape(50)).padding(4.dp))
                    }
                }
            }
            Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(6.dp))
            Text(formatSize(f.size) + if (f.spoiler) " · spoiler" else "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
        }
    }
}

fun pendingFrom(ctx: android.content.Context, uri: Uri): PendingFile? = runCatching {
    var name = "arquivo"; var size = -1L
    ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { name = c.getString(it) ?: name }
            c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let { size = c.getLong(it) }
        }
    }
    PendingFile(uri, name, size, ctx.contentResolver.getType(uri) ?: "application/octet-stream")
}.getOrNull()

/** Corpo de requisição que lê o arquivo em streaming (sem carregar tudo na memória). */
fun uriBody(ctx: android.content.Context, uri: Uri, mime: String, size: Long) = object : RequestBody() {
    override fun contentType() = mime.toMediaTypeOrNull()
    override fun contentLength() = size
    override fun writeTo(sink: BufferedSink) { ctx.contentResolver.openInputStream(uri)?.source()?.use { sink.writeAll(it) } }
}

@Composable
private fun PollDialog(onDismiss: () -> Unit, onCreate: (org.json.JSONObject) -> Unit) {
    var q by remember { mutableStateOf("") }
    val answers = remember { mutableStateListOf("", "") }
    var multi by remember { mutableStateOf(false) }
    var hours by remember { mutableStateOf(24) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Criar enquete") },
        text = {
            LazyColumn {
                item { OutlinedTextField(q, { q = it }, label = { Text("Pergunta") }, modifier = Modifier.fillMaxWidth()) }
                items(answers.size) { i ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(answers[i], { answers[i] = it }, label = { Text("Resposta ${i + 1}") }, singleLine = true, modifier = Modifier.weight(1f))
                        if (answers.size > 1) IconButton(onClick = { answers.removeAt(i) }) { Icon(Icons.Default.Close, "Remover") }
                    }
                }
                item { if (answers.size < 10) TextButton(onClick = { answers.add("") }) { Text("Adicionar resposta") } }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(multi, { multi = it }); Text("Permitir várias respostas") }
                    Text("Duração", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(1 to "1 h", 4 to "4 h", 8 to "8 h", 24 to "1 dia", 72 to "3 dias", 168 to "1 semana", 336 to "2 semanas").forEach { (h, l) ->
                            androidx.compose.material3.FilterChip(hours == h, { hours = h }, { Text(l) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = q.isNotBlank() && answers.count { it.isNotBlank() } >= 1, onClick = {
                onCreate(json("content" to "", "poll" to json(
                    "question" to json("text" to q), "allow_multiselect" to multi, "duration" to hours, "layout_type" to 1,
                    "answers" to answers.filter { it.isNotBlank() }.map { json("poll_media" to json("text" to it)) }.toJsonArray(),
                )))
                onDismiss()
            }) { Text("Publicar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Formulário de opções de um comando de barra. */
@Composable
private fun CommandDialog(ch: Channel, cmd: AppCommand, onDismiss: () -> Unit) {
    val subs = cmd.options.filter { it.type == 1 || it.type == 2 }
    var path by remember { mutableStateOf<List<CommandOption>>(emptyList()) }
    val current: List<CommandOption> = when {
        subs.isEmpty() -> cmd.options
        path.isEmpty() -> emptyList()
        path.last().type == 2 -> emptyList()
        else -> path.last().options
    }
    val values = remember(path) { mutableStateMapOf<String, String>() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("/${cmd.name}" + path.joinToString("") { " ${it.name}" }) },
        text = {
            LazyColumn {
                item { Text(cmd.description, color = MaterialTheme.colorScheme.onSurfaceVariant); VSpace(8.dp) }
                // Escolha de subcomando
                val choices = when { subs.isNotEmpty() && path.isEmpty() -> subs; path.lastOrNull()?.type == 2 -> path.last().options; else -> emptyList() }
                items(choices.size) { i ->
                    val o = choices[i]
                    Surface(onClick = { path = path + o }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Column(Modifier.padding(12.dp)) { Text(o.name, fontWeight = FontWeight.SemiBold); Text(o.description, style = MaterialTheme.typography.bodySmall) }
                    }
                }
                items(current.size) { i ->
                    val o = current[i]
                    val label = o.name + if (o.required) " *" else ""
                    when {
                        o.choices.isNotEmpty() -> {
                            var open by remember { mutableStateOf(false) }
                            Box(Modifier.padding(vertical = 4.dp)) {
                                androidx.compose.material3.OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text("$label: " + (o.choices.firstOrNull { it.second.toString() == values[o.name] }?.first ?: "escolher"), Modifier.weight(1f))
                                }
                                DropdownMenu(open, { open = false }) { o.choices.forEach { (n, v) -> DropdownMenuItem({ Text(n) }, { values[o.name] = v.toString(); open = false }) } }
                            }
                        }
                        o.type == 5 -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, Modifier.weight(1f)); Switch(values[o.name] == "true", { values[o.name] = it.toString() })
                        }
                        else -> OutlinedTextField(
                            values[o.name] ?: "", { values[o.name] = it }, label = { Text(label) },
                            supportingText = { Text(o.description + when (o.type) { 6 -> " (ID ou @menção do usuário)"; 7 -> " (ID do canal)"; 8 -> " (ID do cargo)"; 9 -> " (ID)"; 11 -> " (anexos não suportados)"; else -> "" }) },
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            val ready = (subs.isEmpty() || (path.isNotEmpty() && path.last().type == 1)) && current.filter { it.required }.all { !values[it.name].isNullOrBlank() }
            TextButton(enabled = ready, onClick = {
                val opts = JSONArray()
                current.forEach { o ->
                    val raw = values[o.name]?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEach
                    val v: Any = when (o.type) {
                        4 -> raw.toLongOrNull() ?: raw; 10 -> raw.toDoubleOrNull() ?: raw; 5 -> raw == "true"
                        6, 7, 8, 9 -> Regex("\\d{15,21}").find(raw)?.value ?: raw
                        else -> o.choices.firstOrNull { it.second.toString() == raw }?.second ?: raw
                    }
                    opts.put(json("type" to o.type, "name" to o.name, "value" to v))
                }
                Client.runCommand(ch, cmd, opts, path.map { it.name })
                onDismiss()
            }) { Text("Executar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Suppress("unused")
private fun LazyListState.unused() = Unit
