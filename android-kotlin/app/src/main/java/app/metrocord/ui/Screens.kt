package app.metrocord.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.metrocord.Client
import app.metrocord.data.Channel
import app.metrocord.data.ChannelType
import app.metrocord.data.Guild
import app.metrocord.data.ListItem as MemberItem
import app.metrocord.data.Message
import app.metrocord.data.Perm
import app.metrocord.data.Relationship
import app.metrocord.data.ScheduledEvent
import app.metrocord.data.User
import app.metrocord.net.Api
import app.metrocord.net.each
import app.metrocord.net.id
import app.metrocord.net.json
import app.metrocord.net.map
import app.metrocord.net.toJsonArray
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import app.metrocord.data.Member
import app.metrocord.data.snowflakeTime
import app.metrocord.net.Rest

/** Cartão de mensagem usado em listas (busca, fixadas, menções, salvas). */
@Composable
fun MessageCard(app: AppState, m: Message, header: String? = null, trailing: (@Composable () -> Unit)? = null) {
    val s = Client.store
    val ctx = LocalContext.current
    val gid = m.guildId ?: s.channels[m.channelId]?.guildId
    val md = remember(gid) { MdContext(gid, onUser = { app.show(Overlay.Profile(it, gid)) }, onChannel = { app.openChannel(it) }, onLink = { if (!app.handleLink(it)) openUrl(ctx, it) }) }
    Surface(
        onClick = { if (s.channels[m.channelId] != null) app.openChannel(m.channelId, jump = m.id) else Client.toast("Canal indisponível") },
        shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            header?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 6.dp)) }
            Row(verticalAlignment = Alignment.Top) {
                Avatar(s.users[m.author.id] ?: m.author, 36.dp)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(s.displayName(m.author.id, gid), fontWeight = FontWeight.SemiBold, color = s.roleColor(m.author.id, gid)?.toColor() ?: MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        Text("  " + formatMessageTime(m.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    MessageBody(m, gid, md, app, interactive = false)
                }
                trailing?.invoke()
            }
        }
    }
}

private fun channelLabel(channelId: Long): String {
    val s = Client.store
    val c = s.channels[channelId] ?: return "canal desconhecido"
    return if (c.guildId != null) "#${c.name} · ${s.guilds[c.guildId]?.name ?: ""}" else s.channelName(c)
}

// ---------------------------------------------------------------------------
// Busca
// ---------------------------------------------------------------------------

@Composable
fun SearchScreen(app: AppState, guildId: Long?, channelId: Long?) {
    val s = Client.store
    var query by remember { mutableStateOf("") }
    var author by remember { mutableStateOf<Long?>(searchPreset?.removePrefix("from:")?.toLongOrNull().also { searchPreset = null }) }
    var inChannel by remember { mutableStateOf(channelId) }
    val has = remember { mutableStateListOf<String>() }
    var pinned by remember { mutableStateOf(false) }
    var mentionsMe by remember { mutableStateOf(false) }
    var sortOld by remember { mutableStateOf(false) }
    val results = remember { mutableStateListOf<Message>() }
    var total by remember { mutableStateOf(-1) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun run(offset: Int = 0) {
        loading = true
        if (offset == 0) results.clear()
        scope.launch {
            runCatching {
                Api.search(guildId, inChannel, mapOf(
                    "content" to query.ifBlank { null }, "author_id" to author, "has" to has.toList().ifEmpty { null },
                    "pinned" to if (pinned) true else null, "mentions" to if (mentionsMe) s.me?.id else null,
                    "sort_by" to "timestamp", "sort_order" to if (sortOld) "asc" else "desc", "offset" to offset.takeIf { it > 0 },
                    "include_nsfw" to true,
                ))
            }.onSuccess { r ->
                total = r.optInt("total_results")
                r.optJSONArray("messages")?.let { arr ->
                    for (i in 0 until arr.length()) arr.optJSONArray(i)?.optJSONObject(0)?.let { results.add(Message.parse(it, s::userFrom)) }
                }
                r.optJSONArray("members").each { m -> m.optJSONObject("user")?.let { u -> guildId?.let { g -> s.membersOf(g)[u.id("id")] = Member.parse(m, u.id("id")) } } }
            }.onFailure { Client.toast(Client.errorText(it)) }
            loading = false
        }
    }
    LaunchedEffect(Unit) { if (author != null) run() }
    SubScreen(if (guildId != null) "Buscar em ${s.guilds[guildId]?.name}" else "Buscar na conversa", { app.pop() }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            item {
                OutlinedTextField(
                    query, { query = it }, placeholder = { Text("Buscar mensagens") }, singleLine = true, leadingIcon = { Icon(Icons.Default.Search, null) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { run() }),
                    shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                )
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    author?.let { a -> FilterChip(true, { author = null; run() }, { Text("de: ${s.displayName(a, guildId)}") }, trailingIcon = { Icon(Icons.Default.Close, null, Modifier.size(16.dp)) }) }
                    if (guildId != null) inChannel?.let { c -> FilterChip(true, { inChannel = null; run() }, { Text("em: #${s.channels[c]?.name}") }, trailingIcon = { Icon(Icons.Default.Close, null, Modifier.size(16.dp)) }) }
                    listOf("link" to "Link", "embed" to "Embed", "file" to "Arquivo", "image" to "Imagem", "video" to "Vídeo", "sound" to "Áudio", "sticker" to "Figurinha", "poll" to "Enquete").forEach { (k, l) ->
                        FilterChip(k in has, { if (k in has) has.remove(k) else has.add(k); run() }, { Text(l) })
                    }
                    FilterChip(pinned, { pinned = !pinned; run() }, { Text("Fixadas") })
                    FilterChip(mentionsMe, { mentionsMe = !mentionsMe; run() }, { Text("Me mencionam") })
                    FilterChip(sortOld, { sortOld = !sortOld; run() }, { Text("Mais antigas") })
                }
                if (total >= 0) Text("$total resultados", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }
            items(results, key = { it.id }) { m -> MessageCard(app, m, channelLabel(m.channelId)) }
            if (loading) item { Loading() }
            else if (total > results.size && results.isNotEmpty()) item { TextButton(onClick = { run(results.size) }, modifier = Modifier.fillMaxWidth()) { Text("Carregar mais") } }
            else if (total == 0) item { Empty("Nenhum resultado.") }
        }
    }
}

// ---------------------------------------------------------------------------
// Mensagens fixadas
// ---------------------------------------------------------------------------

@Composable
fun PinsScreen(app: AppState, channelId: Long) {
    val s = Client.store
    val pins = remember { mutableStateListOf<Message>() }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(channelId) {
        runCatching { Api.pins(channelId) }.onSuccess { r -> pins.addAll(r.optJSONArray("items").map { Message.parse(it.getJSONObject("message"), s::userFrom) }) }
            .onFailure { Client.toast(Client.errorText(it)) }
        loading = false
        Api.ackPins(channelId)
    }
    val canPin = s.channels[channelId]?.let { s.can(it.guildId, it.id, Perm.PIN_MESSAGES) || s.can(it.guildId, it.id, Perm.MANAGE_MESSAGES) } == true
    SubScreen("Mensagens fixadas", { app.pop() }, subtitle = channelLabel(channelId)) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            if (loading) item { Loading() } else if (pins.isEmpty()) item { Empty("Este canal não tem mensagens fixadas.") }
            items(pins, key = { it.id }) { m ->
                MessageCard(app, m, trailing = if (canPin) ({ IconButton(onClick = { Client.act("Desafixada") { Api.unpin(channelId, m.id); pins.remove(m) } }) { Icon(Icons.Default.Close, "Desafixar") } }) else null)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Menções recentes
// ---------------------------------------------------------------------------

@Composable
fun MentionsScreen(app: AppState) {
    val s = Client.store
    val list = remember { mutableStateListOf<Message>() }
    var loading by remember { mutableStateOf(false) }
    var everyone by remember { mutableStateOf(true) }
    var roles by remember { mutableStateOf(true) }
    var end by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun load(reset: Boolean) {
        if (loading) return
        loading = true
        if (reset) { list.clear(); end = false }
        scope.launch {
            runCatching { Api.mentions(list.lastOrNull()?.id, null, everyone, roles) }
                .onSuccess { a -> val p = a.map { Message.parse(it, s::userFrom) }; list.addAll(p); if (p.size < 25) end = true }
                .onFailure { Client.toast(Client.errorText(it)) }
            loading = false
        }
    }
    LaunchedEffect(everyone, roles) { load(true) }
    SubScreen("Menções recentes", { app.pop() }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            item {
                Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(everyone, { everyone = !everyone }, { Text("@everyone") })
                    FilterChip(roles, { roles = !roles }, { Text("Cargos") })
                }
            }
            items(list, key = { it.id }) { m ->
                MessageCard(app, m, channelLabel(m.channelId), trailing = {
                    IconButton(onClick = { Client.act { Api.deleteMention(m.id); list.remove(m) } }) { Icon(Icons.Default.Close, "Remover") }
                })
            }
            if (loading) item { Loading() }
            else if (!end && list.isNotEmpty()) item { LaunchedEffect(list.size) { load(false) } }
            else if (list.isEmpty()) item { Empty("Nenhuma menção recente.") }
        }
    }
}

// ---------------------------------------------------------------------------
// Mensagens salvas
// ---------------------------------------------------------------------------

@Composable
fun SavedScreen(app: AppState) {
    val s = Client.store
    val list = remember { mutableStateListOf<Message>() }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        runCatching { Api.savedMessages() }.onSuccess { r ->
            r.optJSONArray("results").each { it.optJSONObject("message")?.let { m -> list.add(Message.parse(m, s::userFrom)) } }
        }.onFailure { Client.toast(Client.errorText(it)) }
        loading = false
    }
    SubScreen("Mensagens salvas", { app.pop() }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhuma mensagem salva. Use \"Salvar mensagem\" no menu de uma mensagem.") }
            items(list, key = { it.id }) { m ->
                MessageCard(app, m, channelLabel(m.channelId), trailing = {
                    IconButton(onClick = { Client.act("Removida") { Api.unsaveMessage(m.channelId, m.id); list.remove(m) } }) { Icon(Icons.Default.Delete, "Remover dos salvos") }
                })
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Pedidos de mensagem
// ---------------------------------------------------------------------------

@Composable
fun MessageRequestsScreen(app: AppState) {
    val s = Client.store
    val reqs = s.channels.values.filter { it.isMessageRequest }
    SubScreen("Pedidos de mensagem", { app.pop() }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            if (reqs.isEmpty()) item { Empty("Nenhum pedido pendente.") }
            items(reqs, key = { it.id }) { c ->
                val u = s.users[c.recipients.firstOrNull() ?: 0]
                ListItem(
                    headlineContent = { Text(u?.displayName ?: "?") }, supportingContent = { Text(if (c.isSpam) "Possível spam" else u?.username ?: "") },
                    leadingContent = { Avatar(u, 40.dp) },
                    trailingContent = {
                        Row {
                            TextButton(onClick = { Client.act { Api.acceptMessageRequest(c.id); s.channels[c.id] = c.copy(isMessageRequest = false) } }) { Text("Aceitar") }
                            IconButton(onClick = { Client.act { Api.rejectMessageRequest(c.id); s.channels.remove(c.id) } }) { Icon(Icons.Default.Close, "Ignorar") }
                        }
                    },
                    modifier = Modifier.clickable { app.openChannel(c.id) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Threads de um canal
// ---------------------------------------------------------------------------

@Composable
fun ThreadsScreen(app: AppState, channelId: Long) {
    val s = Client.store
    val ch = s.channels[channelId]
    var tab by remember { mutableStateOf(0) }
    val archived = remember { mutableStateListOf<Channel>() }
    var loading by remember { mutableStateOf(false) }
    var create by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        ch?.guildId?.let { g -> runCatching { Api.activeThreads(g) }.onSuccess { r -> r.optJSONArray("threads").each { val t = Channel.parse(it, g); s.channels[t.id] = t } } }
    }
    LaunchedEffect(tab) {
        if (tab == 0) return@LaunchedEffect
        loading = true; archived.clear()
        runCatching { Api.archivedThreads(channelId, private = tab == 2) }.onSuccess { r -> archived.addAll(r.optJSONArray("threads").map { Channel.parse(it, ch?.guildId) }) }
            .onFailure { Client.toast(Client.errorText(it)) }
        loading = false
    }
    val active = s.channels.values.filter { it.parentId == channelId && it.isThread && !it.archived }.sortedByDescending { it.lastMessageId }
    SubScreen("Threads", { app.pop() }, subtitle = ch?.let { "#${it.name}" }, actions = {
        if (ch != null && s.can(ch.guildId, ch.id, Perm.CREATE_PUBLIC_THREADS)) IconButton(onClick = { create = true }) { Icon(Icons.Default.Add, "Criar thread") }
    }) { pad ->
        Column(Modifier.padding(pad)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(tab == 0, { tab = 0 }, text = { Text("Ativas") })
                Tab(tab == 1, { tab = 1 }, text = { Text("Arquivadas") })
                if (ch != null && s.can(ch.guildId, ch.id, Perm.MANAGE_THREADS)) Tab(tab == 2, { tab = 2 }, text = { Text("Privadas") })
            }
            LazyColumn(Modifier.fillMaxSize()) {
                val list = if (tab == 0) active else archived
                if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhuma thread aqui.") }
                items(list, key = { it.id }) { t -> ThreadRow(app, t) }
            }
        }
    }
    if (create && ch != null) InputDialog("Criar thread", "Nome da thread", confirm = "Criar", onDismiss = { create = false }) { name ->
        Client.act { val t = Channel.parse(Api.createThread(ch.id, name), ch.guildId); s.channels[t.id] = t; app.openChannel(t.id) }
    }
}

@Composable
private fun ThreadRow(app: AppState, t: Channel) {
    val s = Client.store
    ListItem(
        headlineContent = { Text(t.name, fontWeight = if (s.isUnread(t)) FontWeight.Bold else FontWeight.Normal, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Text(listOfNotNull(
                "${t.messageCount} mensagens", t.ownerId?.let { "por ${s.displayName(it, t.guildId)}" },
                if (t.archived) "arquivada" else null, if (t.locked) "trancada" else null,
                t.lastMessageId.takeIf { it > 0 }?.let { relative(snowflakeTime(it)) },
            ).joinToString(" · "))
        },
        leadingContent = { Icon(Icons.Default.Forum, null) },
        trailingContent = { CountBadge(s.mentionCount(t.id)) },
        modifier = Modifier.clickable { s.channels[t.id] = s.channels[t.id] ?: t; app.openChannel(t.id) },
    )
}

// ---------------------------------------------------------------------------
// Fórum e mídia
// ---------------------------------------------------------------------------

@Composable
fun ForumView(app: AppState, ch: Channel, modifier: Modifier) {
    val s = Client.store
    val posts = remember(ch.id) { mutableStateListOf<Channel>() }
    val firstMessages = remember(ch.id) { mutableStateOf<Map<Long, Message>>(emptyMap()) }
    var loading by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(true) }
    var tag by remember { mutableStateOf<Long?>(null) }
    var create by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun load(reset: Boolean) {
        if (loading) return
        loading = true
        if (reset) { posts.clear(); hasMore = true }
        scope.launch {
            runCatching { Api.searchThreads(ch.id, posts.size, tags = listOfNotNull(tag)) }.onSuccess { r ->
                val ts = r.optJSONArray("threads").map { Channel.parse(it, ch.guildId) }
                r.optJSONArray("first_messages").each { m -> val msg = Message.parse(m, s::userFrom); firstMessages.value = firstMessages.value + (msg.channelId to msg) }
                ts.forEach { if (s.channels[it.id] == null) s.channels[it.id] = it }
                posts.addAll(ts.filter { t -> posts.none { it.id == t.id } })
                hasMore = r.optBoolean("has_more")
            }.onFailure { Client.toast(Client.errorText(it)) }
            loading = false
        }
    }
    LaunchedEffect(ch.id, tag) { load(true) }
    Box(modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
            ch.topic?.let { item { Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(12.dp)) { Markdown(it, MdContext(ch.guildId), Modifier.padding(12.dp)) } } }
            if (ch.availableTags.isNotEmpty()) item {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ch.availableTags.forEach { t -> FilterChip(tag == t.id, { tag = if (tag == t.id) null else t.id }, { Text(listOfNotNull(t.emojiName, t.name).joinToString(" ")) }) }
                }
            }
            items(posts, key = { it.id }) { p ->
                val first = firstMessages.value[p.id]
                Surface(onClick = { app.openChannel(p.id) }, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)) {
                    Row(Modifier.padding(14.dp)) {
                        Column(Modifier.weight(1f)) {
                            if (p.appliedTags.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                                p.appliedTags.mapNotNull { id -> ch.availableTags.firstOrNull { it.id == id } }.forEach { Pill(listOfNotNull(it.emojiName, it.name).joinToString(" ")) }
                            }
                            Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            first?.let { Text("${s.displayName(it.author.id, ch.guildId)}: ${plainPreview(it.content, ch.guildId)}", maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                                Icon(Icons.Default.Forum, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(" ${p.messageCount}  ·  ${relative(snowflakeTime(maxOf(p.lastMessageId, p.id)))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                first?.reactions?.firstOrNull()?.let { r -> Text("  ·  "); EmojiImage(r.emoji, 14.dp); Text(" ${r.count}", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                        first?.attachments?.firstOrNull { it.isImage }?.let { a ->
                            AsyncImage(a.preview(200), null, contentScale = ContentScale.Crop, modifier = Modifier.padding(start = 10.dp).size(72.dp).clip(RoundedCornerShape(12.dp)))
                        }
                    }
                }
            }
            if (loading) item { Loading() }
            else if (hasMore && posts.isNotEmpty()) item { LaunchedEffect(posts.size) { load(false) } }
            else if (posts.isEmpty()) item { Empty("Nenhuma publicação ainda.") }
        }
        if (Client.canSend(ch)) ExtendedFloatingActionButton(
            onClick = { create = true }, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Nova publicação") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
    if (create) NewPostDialog(ch, onDismiss = { create = false }) { title, content, tags ->
        Client.act("Publicado") {
            val t = Channel.parse(Api.createThread(ch.id, title, 11, json("content" to content), tags), ch.guildId)
            s.channels[t.id] = t; app.openChannel(t.id)
        }
    }
}

@Composable
private fun NewPostDialog(ch: Channel, onDismiss: () -> Unit, onCreate: (String, String, List<Long>) -> Unit) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    val tags = remember { mutableStateListOf<Long>() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova publicação") },
        text = {
            Column {
                OutlinedTextField(title, { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(content, { content = it }, label = { Text("Mensagem") }, minLines = 3, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                if (ch.availableTags.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ch.availableTags.forEach { t -> FilterChip(t.id in tags, { if (t.id in tags) tags.remove(t.id) else if (tags.size < 5) tags.add(t.id) }, { Text(listOfNotNull(t.emojiName, t.name).joinToString(" ")) }) }
                }
            }
        },
        confirmButton = { TextButton(enabled = title.isNotBlank() && content.isNotBlank(), onClick = { onCreate(title, content, tags.toList()); onDismiss() }) { Text("Publicar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ---------------------------------------------------------------------------
// Lista de membros
// ---------------------------------------------------------------------------

@Composable
fun MemberList(app: AppState, guildId: Long?, channelId: Long, modifier: Modifier = Modifier) {
    val s = Client.store
    val ch = s.channels[channelId]
    Column(modifier) {
        if (guildId == null) {
            val ids = (ch?.recipients.orEmpty() + listOfNotNull(s.me?.id)).distinct()
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Membros — ${ids.size}", Modifier.weight(1f))
                if (ch?.type == ChannelType.GROUP_DM) IconButton(onClick = { app.show(Overlay.NewGroup(ch.id)) }) { Icon(Icons.Default.Add, "Adicionar pessoas") }
            }
            LazyColumn {
                items(ids, key = { it }) { id ->
                    MemberRow(app, id, null, trailing = if (ch?.type == ChannelType.GROUP_DM && ch.ownerId == s.me?.id && id != s.me?.id) ({
                        IconButton(onClick = { Client.act { Api.removeRecipient(ch.id, id) } }) { Icon(Icons.Default.Close, "Remover do grupo") }
                    }) else null, owner = ch?.ownerId == id)
                }
            }
            return@Column
        }
        // Lista do servidor (op 37). Enquanto não chega — ou se o servidor não mandar —, monta uma
        // lista local com os membros conhecidos: cargos exibidos separadamente, Online e Offline.
        val list = s.memberList[guildId].orEmpty().ifEmpty { localMemberList(guildId) }
        var query by remember { mutableStateOf("") }
        OutlinedTextField(
            query, { query = it; if (it.length >= 2) Client.queryMembers(guildId, it) }, placeholder = { Text("Buscar membros") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, null) }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().padding(8.dp),
        )
        LazyColumn {
            if (query.isNotBlank()) {
                val q = query.lowercase()
                val found = s.membersOf(guildId).values.filter { m -> val u = s.users[m.userId]; u != null && (u.username.lowercase().contains(q) || u.displayName.lowercase().contains(q) || m.nick?.lowercase()?.contains(q) == true) }.take(50)
                items(found, key = { it.userId }) { m -> MemberRow(app, m.userId, guildId) }
                return@LazyColumn
            }
            if (list.isEmpty()) item { Loading() }
            items(list.size, key = { i -> list[i].let { if (it is MemberItem.Row) "u${it.userId}" else "g${(it as MemberItem.Group).id}$i" } }) { i ->
                when (val it = list[i]) {
                    is MemberItem.Group -> SectionLabel(
                        when (it.id) { "online" -> "Online"; "offline" -> "Offline"; else -> s.roles[guildId]?.get(it.id.toLongOrNull() ?: 0)?.name ?: it.id } + " — ${it.count}",
                    )
                    is MemberItem.Row -> MemberRow(app, it.userId, guildId, owner = s.guilds[guildId]?.ownerId == it.userId)
                }
            }
        }
    }
}

@Composable
private fun MemberRow(app: AppState, userId: Long, guildId: Long?, trailing: (@Composable () -> Unit)? = null, owner: Boolean = false) {
    val s = Client.store
    val u = s.users[userId]
    val p = s.presences[userId]
    Row(Modifier.fillMaxWidth().clickable { app.show(Overlay.Profile(userId, guildId)) }.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(u, 36.dp, p, showStatus = true, modifier = Modifier.then(if ((p?.status ?: "offline") == "offline") Modifier.background(androidx.compose.ui.graphics.Color.Transparent) else Modifier))
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.displayName(userId, guildId), color = s.roleColor(userId, guildId)?.toColor() ?: MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                if (owner) Text(" 👑")
                if (u?.bot == true) { Spacer(Modifier.width(4.dp)); BotTag() }
            }
            val sub = p?.custom?.state ?: p?.main?.let { a -> when (a.type) { 0 -> "Jogando ${a.name}"; 1 -> "Transmitindo ${a.name}"; 2 -> "Ouvindo ${a.name}"; 3 -> "Assistindo ${a.name}"; else -> a.name } }
            sub?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        trailing?.invoke()
    }
}

@Composable
fun MembersScreen(app: AppState, guildId: Long?, channelId: Long) {
    SubScreen("Membros", { app.pop() }) { pad -> MemberList(app, guildId, channelId, Modifier.padding(pad).fillMaxSize()) }
}

// ---------------------------------------------------------------------------
// Eventos do servidor
// ---------------------------------------------------------------------------

@Composable
fun EventsScreen(app: AppState, guildId: Long) {
    val s = Client.store
    var create by remember { mutableStateOf(false) }
    val interested = remember { mutableStateListOf<Long>() }
    LaunchedEffect(guildId) {
        runCatching { Api.events(guildId) }.onSuccess { s.events[guildId] = it.map(ScheduledEvent::parse) }
        runCatching { Api.myEvents() }.onSuccess { a -> a.each { interested.add(it.id("guild_scheduled_event_id")) } }
    }
    val canManage = s.can(guildId, null, Perm.MANAGE_EVENTS)
    SubScreen("Eventos", { app.pop() }, subtitle = s.guilds[guildId]?.name, actions = {
        if (canManage) IconButton(onClick = { create = true }) { Icon(Icons.Default.Add, "Criar evento") }
    }) { pad ->
        val list = s.events[guildId].orEmpty().sortedBy { it.start }
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            if (s.events[guildId] == null) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhum evento programado.") }
            items(list, key = { it.id }) { e ->
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Column {
                        e.image?.let { AsyncImage("${Rest.CDN}/guild-events/${e.id}/$it.webp?size=600", null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(140.dp)) }
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Event, null, Modifier.size(16.dp), tint = if (e.status == 2) StatusOnline else MaterialTheme.colorScheme.primary)
                                Text(if (e.status == 2) " Acontecendo agora" else " " + formatDateTime(e.start), style = MaterialTheme.typography.labelLarge, color = if (e.status == 2) StatusOnline else MaterialTheme.colorScheme.primary)
                            }
                            Text(e.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            e.description?.let { Markdown(it, MdContext(guildId), Modifier.padding(top = 4.dp)) }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                                Icon(if (e.location != null) Icons.Default.LocationOn else channelIcon(s.channels[e.channelId ?: 0] ?: Channel(0, 2)), null, Modifier.size(16.dp))
                                Text(" " + (e.location ?: s.channels[e.channelId ?: 0]?.name ?: ""), style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.weight(1f))
                                Icon(Icons.Default.People, null, Modifier.size(16.dp)); Text(" ${e.userCount}")
                            }
                            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val yes = e.id in interested
                                if (yes) Button(onClick = { Client.act { Api.interested(guildId, e.id, false); interested.remove(e.id) } }) { Icon(Icons.Default.Star, null); Text(" Interessado") }
                                else OutlinedButton(onClick = { Client.act { Api.interested(guildId, e.id, true); interested.add(e.id) } }) { Icon(Icons.Default.StarBorder, null); Text(" Tenho interesse") }
                                if (canManage) {
                                    if (e.status == 1) TextButton(onClick = { Client.act("Evento iniciado") { Api.modifyEvent(guildId, e.id, json("status" to 2)) } }) { Text("Iniciar") }
                                    if (e.status == 2) TextButton(onClick = { Client.act("Evento encerrado") { Api.modifyEvent(guildId, e.id, json("status" to 3)) } }) { Text("Encerrar") }
                                    IconButton(onClick = { Client.act("Evento excluído") { Api.deleteEvent(guildId, e.id); s.events[guildId] = s.events[guildId].orEmpty().filterNot { it.id == e.id } } }) { Icon(Icons.Default.Delete, "Excluir") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (create) CreateEventDialog(guildId) { create = false }
}

@Composable
private fun CreateEventDialog(guildId: Long, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf(24) }
    var duration by remember { mutableStateOf(2) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Criar evento externo") },
        text = {
            Column {
                OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(location, { location = it }, label = { Text("Local ou link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
                Text("Começa em", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1 to "1 h", 3 to "3 h", 24 to "1 dia", 72 to "3 dias", 168 to "1 semana").forEach { (h, l) -> FilterChip(hours == h, { hours = h }, { Text(l) }) }
                }
                Text("Duração", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1 to "1 h", 2 to "2 h", 4 to "4 h", 24 to "1 dia").forEach { (h, l) -> FilterChip(duration == h, { duration = h }, { Text(l) }) }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && location.isNotBlank(), onClick = {
                val start = System.currentTimeMillis() + hours * 3_600_000L
                Client.act("Evento criado") {
                    val e = ScheduledEvent.parse(Api.createEvent(guildId, json(
                        "name" to name, "description" to desc.ifBlank { null }, "privacy_level" to 2, "entity_type" to 3,
                        "entity_metadata" to json("location" to location),
                        "scheduled_start_time" to java.time.Instant.ofEpochMilli(start).toString(),
                        "scheduled_end_time" to java.time.Instant.ofEpochMilli(start + duration * 3_600_000L).toString(),
                    )))
                    Client.store.events[guildId] = Client.store.events[guildId].orEmpty().filterNot { it.id == e.id } + e
                }
                onDismiss()
            }) { Text("Criar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ---------------------------------------------------------------------------
// Explorar servidores
// ---------------------------------------------------------------------------

@Composable
fun DiscoverScreen(app: AppState) {
    val s = Client.store
    var query by remember { mutableStateOf("") }
    val list = remember { mutableStateListOf<org.json.JSONObject>() }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun run() {
        loading = true; list.clear()
        scope.launch {
            runCatching { Api.discoverable(query) }.onSuccess { r ->
                (r.optJSONArray("guilds") ?: r.optJSONArray("hits")).each { list.add(it) }
            }.onFailure { Client.toast(Client.errorText(it)) }
            loading = false
        }
    }
    LaunchedEffect(Unit) { run() }
    SubScreen("Explorar servidores", { app.pop() }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            item {
                OutlinedTextField(
                    query, { query = it }, placeholder = { Text("Buscar comunidades") }, singleLine = true, leadingIcon = { Icon(Icons.Default.Search, null) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { run() }),
                    shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
            }
            if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nada encontrado.") }
            items(list, key = { it.optString("id") }) { o ->
                val g = Guild.parse(o)
                val joined = s.guilds.containsKey(g.id)
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)) {
                    Column {
                        (o.optString("discovery_splash").takeIf { it.isNotBlank() && it != "null" } ?: o.optString("splash").takeIf { it.isNotBlank() && it != "null" })?.let {
                            AsyncImage("${Rest.CDN}/discovery-splashes/${g.id}/$it.jpg?size=600", null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(110.dp))
                        }
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            GuildIcon(g, 48.dp, RoundedCornerShape(14.dp))
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(g.name, fontWeight = FontWeight.Bold)
                                g.description?.let { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(StatusOnline)); Text(" ${o.optInt("approximate_presence_count")}  ", style = MaterialTheme.typography.labelSmall)
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(StatusOffline)); Text(" ${o.optInt("approximate_member_count")} membros", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Button(onClick = {
                                if (joined) app.selectGuild(g.id) else Client.act("Você entrou!") { Api.joinGuild(g.id); kotlinx.coroutines.delay(1000); app.selectGuild(g.id) }
                            }) { Text(if (joined) "Abrir" else "Entrar") }
                        }
                    }
                }
            }
        }
    }
}

@Suppress("unused") private val unusedDiv = @Composable { HorizontalDivider() }
@Suppress("unused") private fun unusedTA(l: List<Long>) = l.toJsonArray()
@Suppress("unused") private val unusedUser: User? = null
@Suppress("unused") private val unusedRel = Relationship.FRIEND
@Suppress("unused") private val unusedSpacer = @Composable { Spacer(Modifier.height(1.dp)) }


/** Lista de membros montada com o que já está em memória (fallback do op 37). */
private fun localMemberList(guildId: Long): List<MemberItem> {
    val s = Client.store
    val roles = s.roles[guildId].orEmpty()
    val hoisted = roles.values.filter { it.hoist && it.id != guildId }.sortedByDescending { it.position }
    val members = s.membersOf(guildId).values.toList()
    if (members.isEmpty()) return emptyList()
    val online = members.filter { (s.presences[it.userId]?.status ?: "offline") != "offline" }
    val offline = members - online.toSet()
    val out = ArrayList<MemberItem>()
    val placed = HashSet<Long>()
    for (r in hoisted) {
        val inRole = online.filter { it.userId !in placed && r.id in it.roles && hoisted.firstOrNull { h -> h.id in it.roles }?.id == r.id }
        if (inRole.isEmpty()) continue
        out += MemberItem.Group(r.id.toString(), inRole.size)
        inRole.sortedBy { s.displayName(it.userId, guildId).lowercase() }.forEach { out += MemberItem.Row(it.userId); placed += it.userId }
    }
    val rest = online.filter { it.userId !in placed }
    if (rest.isNotEmpty()) { out += MemberItem.Group("online", rest.size); rest.sortedBy { s.displayName(it.userId, guildId).lowercase() }.forEach { out += MemberItem.Row(it.userId) } }
    if (offline.isNotEmpty()) { out += MemberItem.Group("offline", offline.size); offline.sortedBy { s.displayName(it.userId, guildId).lowercase() }.take(200).forEach { out += MemberItem.Row(it.userId) } }
    return out
}
