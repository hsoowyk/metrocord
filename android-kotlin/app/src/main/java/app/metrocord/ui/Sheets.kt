package app.metrocord.ui

import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Tune
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shortcut
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.metrocord.Client
import app.metrocord.data.Channel
import app.metrocord.data.ChannelType
import app.metrocord.data.Emoji
import app.metrocord.data.Guild
import app.metrocord.data.Message
import app.metrocord.data.Perm
import app.metrocord.data.Relationship
import app.metrocord.data.User
import app.metrocord.net.Api
import app.metrocord.net.id
import app.metrocord.net.json
import app.metrocord.net.map
import coil3.compose.AsyncImage
import org.json.JSONObject
import app.metrocord.data.GuildSettings

/** Mostra a folha/diálogo global ativo. */
@Composable
fun Overlays(app: AppState) {
    when (val o = app.overlay) {
        null -> {}
        is Overlay.Profile -> ProfileSheet(app, o.userId, o.guildId)
        is Overlay.MessageMenu -> MessageMenu(app, o.message)
        is Overlay.Reactions -> ReactionsSheet(app, o.message)
        is Overlay.Forward -> ForwardSheet(app, o.message)
        is Overlay.Image -> ImageViewer(o.urls, o.index, o.video) { app.dismiss() }
        is Overlay.Invite -> InviteSheet(app, o.code)
        Overlay.AddServer -> AddServerSheet(app)
        Overlay.Status -> StatusSheet(app)
        is Overlay.GuildMenu -> GuildMenu(app, o.guildId)
        is Overlay.ChannelMenu -> ChannelMenu(app, o.channelId)
        is Overlay.Notifications -> NotificationSheet(app, o.guildId, o.channelId)
        is Overlay.CreateChannel -> CreateChannelDialog(app, o.guildId, o.parentId)
        is Overlay.NewGroup -> NewGroupSheet(app, o.addTo)
        Overlay.Accounts -> AccountsSheet(app)
        Overlay.ScanQr -> ScanQrDialog(onFingerprint = { app.show(Overlay.RemoteAuth(it)) }, onDismiss = { app.dismiss() })
        is Overlay.RemoteAuth -> RemoteAuthApproveDialog(o.fingerprint) { app.dismiss() }
    }
}

@Composable
fun Sheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)) { content() }
}

@Composable
fun MenuItem(icon: ImageVector, label: String, danger: Boolean = false, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label, color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface) },
        leadingContent = { Icon(icon, null, tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

// ---------------------------------------------------------------------------
// Menu de ações da mensagem
// ---------------------------------------------------------------------------

private val QUICK = listOf("👍", "❤️", "😂", "😮", "😢", "🔥")

@Composable
private fun MessageMenu(app: AppState, m: Message) {
    val s = Client.store
    val ctx = LocalContext.current
    val ch = s.channels[m.channelId]
    val gid = ch?.guildId
    val mine = m.author.id == s.me?.id
    val canManage = s.can(gid, m.channelId, Perm.MANAGE_MESSAGES)
    val canPin = s.can(gid, m.channelId, Perm.PIN_MESSAGES) || canManage
    var emoji by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var threadName by remember { mutableStateOf<String?>(null) }
    var report by remember { mutableStateOf(false) }
    val link = "https://discord.com/channels/${gid ?: "@me"}/${m.channelId}/${m.id}"
    Sheet({ app.dismiss() }) {
        LazyColumn {
            if (m.state == Message.SENT && (gid == null || s.can(gid, m.channelId, Perm.ADD_REACTIONS) || m.reactions.isNotEmpty())) item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val quick = (Client.recentEmojis().take(4) + QUICK.map { Emoji(null, it) }).distinctBy { it.apiName }.take(7)
                    quick.forEach { e ->
                        Surface(onClick = { Client.toggleReaction(m, e); app.dismiss() }, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { EmojiImage(e, 26.dp) }
                        }
                    }
                    Surface(onClick = { emoji = true }, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { Icon(Icons.Default.AddReaction, "Mais reações") }
                    }
                }
            }
            if (m.state == Message.FAILED) {
                item { MenuItem(Icons.Default.Refresh, "Tentar enviar de novo") { Client.retry(m); app.dismiss() } }
                item { MenuItem(Icons.Default.Delete, "Descartar", true) { Client.discardFailed(m); app.dismiss() } }
            }
            if (m.state != Message.SENT) return@LazyColumn
            if (ch != null && Client.canSend(ch)) item { MenuItem(Icons.AutoMirrored.Filled.Reply, "Responder") { replyRequests[m.channelId]?.invoke(m); app.dismiss() } }
            item { MenuItem(Icons.Default.Shortcut, "Encaminhar") { app.show(Overlay.Forward(m)) } }
            if (mine && m.type in setOf(0, 19) && m.poll == null) item { MenuItem(Icons.Default.Edit, "Editar") { editRequests[m.channelId]?.invoke(m); app.dismiss() } }
            if (m.content.isNotEmpty()) item { MenuItem(Icons.Default.ContentCopy, "Copiar texto") { copy(ctx, m.content, "Texto copiado"); app.dismiss() } }
            if (m.reactions.isNotEmpty()) item { MenuItem(Icons.Default.AddReaction, "Ver reações") { app.show(Overlay.Reactions(m)) } }
            item { MenuItem(Icons.Default.MarkChatUnread, "Marcar como não lida") { Client.markUnread(m); app.dismiss() } }
            if (canPin && gid != null || gid == null) item { MenuItem(Icons.Default.PushPin, if (m.pinned) "Desafixar" else "Fixar") { Client.togglePin(m); app.dismiss() } }
            item { MenuItem(Icons.Default.Bookmark, "Salvar mensagem") { Client.act("Mensagem salva") { Api.saveMessage(m.channelId, m.id) }; app.dismiss() } }
            if (gid != null && ch?.isThread == false && m.threadId == null && (s.can(gid, m.channelId, Perm.CREATE_PUBLIC_THREADS))) item {
                MenuItem(Icons.Default.Forum, "Criar thread") { threadName = plainPreview(m.content, gid).take(40).ifBlank { "Nova thread" } }
            }
            if (ch?.type == ChannelType.ANNOUNCEMENT && (mine || canManage) && m.flags and 1L == 0L) item {
                MenuItem(Icons.Default.Campaign, "Publicar para seguidores") { Client.act("Mensagem publicada") { Api.crosspost(m.channelId, m.id) }; app.dismiss() }
            }
            if (m.poll != null && mine && !m.poll.finalized) item { MenuItem(Icons.Default.StopCircle, "Encerrar enquete agora") { Client.act("Enquete encerrada") { Api.endPoll(m.channelId, m.id) }; app.dismiss() } }
            m.attachments.forEach { a -> item { MenuItem(Icons.Default.Download, "Baixar ${a.filename}") { download(ctx, a.url, a.filename); app.dismiss() } } }
            item { MenuItem(Icons.Default.Link, "Copiar link") { copy(ctx, link, "Link copiado"); app.dismiss() } }
            item { MenuItem(Icons.Default.Share, "Compartilhar") { share(ctx, link); app.dismiss() } }
            if (Client.prefs.devMode) item { MenuItem(Icons.Default.Numbers, "Copiar ID da mensagem") { copy(ctx, m.id.toString(), "ID copiado"); app.dismiss() } }
            if (canManage && m.reactions.isNotEmpty()) item { MenuItem(Icons.Default.Delete, "Remover todas as reações", true) { Client.act { Api.removeAllReactions(m.channelId, m.id) }; app.dismiss() } }
            if (!mine) item { MenuItem(Icons.Default.Flag, "Denunciar mensagem", true) { report = true } }
            if (mine || canManage) item { MenuItem(Icons.Default.Delete, "Apagar mensagem", true) { confirmDelete = true } }
        }
    }
    if (emoji) EmojiPickerSheet(gid, onDismiss = { emoji = false }) { e -> Client.toggleReaction(m, e); emoji = false; app.dismiss() }
    if (confirmDelete) ConfirmDialog("Apagar mensagem", "Tem certeza de que quer apagar esta mensagem?", "Apagar", true, { confirmDelete = false }) { Client.delete(m); app.dismiss() }
    threadName?.let { n ->
        InputDialog("Criar thread", "Nome da thread", n, "Criar", onDismiss = { threadName = null }) { name ->
            Client.act { val t = Api.createThreadFromMessage(m.channelId, m.id, name); val c = Channel.parse(t); s.channels[c.id] = c; app.openChannel(c.id) }
            app.dismiss()
        }
    }
    if (report) ConfirmDialog(
        "Denunciar mensagem", "A mensagem será enviada ao Trust & Safety do Discord como spam ou conteúdo abusivo.", "Denunciar", true, { report = false },
    ) { Client.act("Denúncia enviada") { Api.reportMessage(m.channelId, m.id, listOf(3, 28, 72)) }; app.dismiss() }
}

// ---------------------------------------------------------------------------
// Seletor de emojis
// ---------------------------------------------------------------------------

@Composable
fun EmojiPickerSheet(guildId: Long?, onDismiss: () -> Unit, onPick: (Emoji) -> Unit) {
    val ctx = LocalContext.current
    val s = Client.store
    var query by remember { mutableStateOf("") }
    val all = remember { Emojis.all(ctx) }
    val nitro = (s.me?.premiumType ?: 0) != 0
    val guildEmojis = s.sortedGuilds().mapNotNull { g -> s.emojis[g]?.filter { it.available && (nitro || g == guildId) }?.takeIf { it.isNotEmpty() }?.let { s.guilds[g] to it } }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        OutlinedTextField(
            query, { query = it }, placeholder = { Text("Buscar emoji") }, leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        LazyVerticalGrid(GridCells.Adaptive(46.dp), Modifier.fillMaxWidth().heightIn(max = 520.dp).padding(horizontal = 8.dp)) {
            if (query.isNotBlank()) {
                val q = query.lowercase().trim(':')
                items(guildEmojis.flatMap { it.second }.filter { it.name.lowercase().contains(q) }.take(60)) { e -> EmojiCell(e, onPick) }
                items(Emojis.search(ctx, q, 120)) { e -> EmojiCell(Emoji(null, e.glyph), onPick) }
            } else {
                val recent = Client.recentEmojis()
                if (recent.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel("Recentes") }
                    items(recent) { EmojiCell(it, onPick) }
                }
                guildEmojis.forEach { (g, list) ->
                    item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel(g?.name ?: "Servidor") }
                    items(list) { EmojiCell(it, onPick) }
                }
                var cat = 0
                val starts = Emojis.categories.map { (n, first) -> n to all.indexOfFirst { it.name == first } }
                item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel(starts[0].first) }
                val distinct = all.distinctBy { it.glyph }
                distinct.forEach { e ->
                    val next = starts.getOrNull(cat + 1)
                    if (next != null && all.indexOf(e) >= next.second && next.second >= 0) {
                        cat++
                        item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel(next.first) }
                    }
                    item { EmojiCell(Emoji(null, e.glyph), onPick) }
                }
            }
        }
    }
}

@Composable
private fun EmojiCell(e: Emoji, onPick: (Emoji) -> Unit) {
    Box(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).clickable { onPick(e) }, contentAlignment = Alignment.Center) { EmojiImage(e, 30.dp) }
}

// ---------------------------------------------------------------------------
// Quem reagiu
// ---------------------------------------------------------------------------

@Composable
private fun ReactionsSheet(app: AppState, m: Message) {
    val s = Client.store
    var tab by remember { mutableStateOf(0) }
    val users = remember { mutableStateListOf<User>() }
    var loading by remember { mutableStateOf(false) }
    val reactions = (s.messages[m.channelId]?.firstOrNull { it.id == m.id } ?: m).reactions
    val canManage = s.can(m.guildId ?: s.channels[m.channelId]?.guildId, m.channelId, Perm.MANAGE_MESSAGES)
    LaunchedEffect(tab, reactions.size) {
        val r = reactions.getOrNull(tab) ?: return@LaunchedEffect
        loading = true; users.clear()
        runCatching { Api.reactions(m.channelId, m.id, r.emoji.apiName) }.onSuccess { a -> users.addAll(a.map { s.putUser(it) }) }
        runCatching { if (r.burstCount > 0) Api.reactions(m.channelId, m.id, r.emoji.apiName, burst = true) else null }.getOrNull()?.let { a -> users.addAll(a.map { s.putUser(it) }.filter { u -> users.none { it.id == u.id } }) }
        loading = false
    }
    Sheet({ app.dismiss() }) {
        if (reactions.isEmpty()) { Empty("Sem reações"); return@Sheet }
        PrimaryScrollableTabRow(selectedTabIndex = tab.coerceAtMost(reactions.lastIndex), edgePadding = 8.dp) {
            reactions.forEachIndexed { i, r -> Tab(tab == i, { tab = i }, text = { Row(verticalAlignment = Alignment.CenterVertically) { EmojiImage(r.emoji, 18.dp); Text(" ${r.count}") } }) }
        }
        if (canManage && reactions.getOrNull(tab) != null) TextButton(onClick = {
            val r = reactions[tab]; Client.act("Reação removida de todos") { Api.removeReactionEmoji(m.channelId, m.id, r.emoji.apiName); users.clear() }
        }, modifier = Modifier.padding(horizontal = 8.dp)) { Text("Remover esta reação de todos", color = MaterialTheme.colorScheme.error) }
        if (loading) Loading()
        LazyColumn(Modifier.heightIn(max = 480.dp)) {
            items(users, key = { it.id }) { u ->
                ListItem(
                    headlineContent = { Text(s.displayName(u.id, m.guildId)) },
                    supportingContent = { Text(u.username) },
                    leadingContent = { Avatar(u, 40.dp) },
                    trailingContent = if (canManage || u.id == s.me?.id) ({
                        IconButton(onClick = {
                            val e = reactions[tab].emoji.apiName
                            Client.act { if (u.id == s.me?.id) Api.unreact(m.channelId, m.id, e) else Api.removeReaction(m.channelId, m.id, e, u.id); users.remove(u) }
                        }) { Icon(Icons.Default.Close, "Remover") }
                    }) else null,
                    modifier = Modifier.clickable { app.show(Overlay.Profile(u.id, m.guildId)) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Encaminhar
// ---------------------------------------------------------------------------

@Composable
private fun ForwardSheet(app: AppState, m: Message) {
    val s = Client.store
    var q by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    val targets = remember(q) {
        val dms = s.privateChannels().take(40)
        val guildChans = s.channels.values.filter { it.guildId != null && (it.type == ChannelType.TEXT || it.type == ChannelType.ANNOUNCEMENT) && Client.canSend(it) }
        (dms + guildChans).filter { q.isBlank() || s.channelName(it).contains(q, true) || (it.guildId?.let { g -> s.guilds[g]?.name?.contains(q, true) } == true) }.take(60)
    }
    Sheet({ app.dismiss() }) {
        Text("Encaminhar para", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp))
        OutlinedTextField(q, { q = it }, placeholder = { Text("Buscar") }, singleLine = true, leadingIcon = { Icon(Icons.Default.Search, null) }, modifier = Modifier.fillMaxWidth().padding(16.dp, 8.dp))
        OutlinedTextField(comment, { comment = it }, placeholder = { Text("Adicionar uma mensagem (opcional)") }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        LazyColumn(Modifier.heightIn(max = 460.dp)) {
            items(targets, key = { it.id }) { c ->
                ListItem(
                    headlineContent = { Text(if (c.guildId != null) "#${c.name}" else s.channelName(c)) },
                    supportingContent = c.guildId?.let { g -> { Text(s.guilds[g]?.name ?: "") } },
                    leadingContent = {
                        when {
                            c.type == ChannelType.DM -> Avatar(s.users[c.recipients.firstOrNull() ?: 0], 36.dp)
                            c.type == ChannelType.GROUP_DM -> GroupIcon(c, 36.dp)
                            else -> GuildIcon(s.guilds[c.guildId], 36.dp)
                        }
                    },
                    modifier = Modifier.clickable { Client.forward(m, c.id, comment); app.dismiss() },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Visualizador de imagens e vídeos
// ---------------------------------------------------------------------------

@Composable
fun ImageViewer(urls: List<String>, index: Int, video: Boolean, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val pager = rememberPagerState(index) { urls.size }
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                val url = urls[page]
                val isVideo = video || Regex("\\.(mp4|webm|mov|m4v)(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(url)
                if (isVideo) AndroidView(factory = { c ->
                    VideoView(c).apply {
                        setVideoPath(url)
                        setMediaController(android.widget.MediaController(c).also { it.setAnchorView(this) })
                        setOnPreparedListener { it.isLooping = true; start() }
                    }
                }, modifier = Modifier.fillMaxSize().padding(vertical = 48.dp))
                else {
                    var scale by remember { mutableFloatStateOf(1f) }
                    var ox by remember { mutableFloatStateOf(0f) }
                    var oy by remember { mutableFloatStateOf(0f) }
                    AsyncImage(
                        url, null, contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(1f, 6f)
                                    if (scale > 1f) { ox += pan.x; oy += pan.y } else { ox = 0f; oy = 0f }
                                }
                            }
                            .graphicsLayer(scaleX = scale, scaleY = scale, translationX = ox, translationY = oy),
                    )
                }
            }
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Fechar", tint = Color.White) }
                Spacer(Modifier.weight(1f))
                if (urls.size > 1) Text("${pager.currentPage + 1}/${urls.size}", color = Color.White)
                IconButton(onClick = { copy(ctx, urls[pager.currentPage], "Link copiado") }) { Icon(Icons.Default.Link, "Copiar link", tint = Color.White) }
                IconButton(onClick = { share(ctx, urls[pager.currentPage]) }) { Icon(Icons.Default.Share, "Compartilhar", tint = Color.White) }
                IconButton(onClick = {
                    val u = urls[pager.currentPage]
                    download(ctx, u, u.substringAfterLast('/').substringBefore('?').ifBlank { "imagem.png" })
                }) { Icon(Icons.Default.Download, "Baixar", tint = Color.White) }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Convites e adicionar servidor
// ---------------------------------------------------------------------------

@Composable
private fun InviteSheet(app: AppState, code: String) {
    var info by remember { mutableStateOf<JSONObject?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(code) { runCatching { Api.invite(code) }.onSuccess { info = it }.onFailure { error = Client.errorText(it) } }
    Sheet({ app.dismiss() }) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val i = info
            when {
                error != null -> Text("Convite inválido ou expirado.\n$error", color = MaterialTheme.colorScheme.error)
                i == null -> Loading()
                else -> {
                    val g = i.optJSONObject("guild")
                    val inviter = i.optJSONObject("inviter")?.let(User::parse)
                    if (g != null) {
                        GuildIcon(Guild.parse(g), 80.dp, RoundedCornerShape(24.dp))
                        inviter?.let { Text("${it.displayName} convidou você para entrar em", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp)) }
                        Text(g.optString("name"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        g.optString("description").takeIf { it.isNotBlank() && it != "null" }?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(StatusOnline)); Text(" ${i.optInt("approximate_presence_count")} online   ")
                            Box(Modifier.size(8.dp).clip(CircleShape).background(StatusOffline)); Text(" ${i.optInt("approximate_member_count")} membros")
                        }
                        val joined = Client.store.guilds.containsKey(g.id("id"))
                        Button(onClick = {
                            if (joined) { app.selectGuild(g.id("id")); app.dismiss() }
                            else Client.act("Você entrou no servidor!") {
                                val r = Api.acceptInvite(code)
                                app.dismiss()
                                r.optJSONObject("guild")?.id("id")?.let { gid -> kotlinx.coroutines.delay(1200); app.selectGuild(gid) }
                            }
                        }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text(if (joined) "Ir para o servidor" else "Aceitar convite") }
                    } else {
                        val ch = i.optJSONObject("channel")
                        Text("Convite para grupo: ${ch?.optString("name") ?: ""}", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = { Client.act("Você entrou no grupo") { Api.acceptInvite(code); app.dismiss() } }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Entrar no grupo") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddServerSheet(app: AppState) {
    var join by remember { mutableStateOf(false) }
    var create by remember { mutableStateOf(false) }
    var template by remember { mutableStateOf(false) }
    Sheet({ app.dismiss() }) {
        Text("Adicionar um servidor", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        MenuItem(Icons.Default.Link, "Entrar com um convite") { join = true }
        MenuItem(Icons.Default.Edit, "Criar um servidor") { create = true }
        MenuItem(Icons.Default.ContentCopy, "Criar a partir de um modelo") { template = true }
        MenuItem(Icons.Default.Search, "Explorar servidores públicos") { app.dismiss(); app.push(Screen.Discover) }
        Spacer(Modifier.height(24.dp))
    }
    if (join) InputDialog("Entrar em um servidor", "Link ou código do convite", confirm = "Continuar", supporting = "Ex.: discord.gg/abc123", onDismiss = { join = false }) {
        val code = it.trim().substringAfterLast('/').substringBefore('?')
        if (code.isNotBlank()) app.show(Overlay.Invite(code))
    }
    if (create) InputDialog("Criar servidor", "Nome do servidor", "Servidor de ${Client.store.me?.displayName ?: ""}", "Criar", onDismiss = { create = false }) { name ->
        Client.act("Servidor criado") { val g = Api.createGuild(name); app.dismiss(); kotlinx.coroutines.delay(1000); app.selectGuild(g.id("id")) }
    }
    if (template) InputDialog("Usar modelo", "Link ou código do modelo", onDismiss = { template = false }) { raw ->
        val code = raw.trim().substringAfterLast('/')
        Client.act("Servidor criado") { val t = Api.template(code); val g = Api.useTemplate(code, t.optString("name", "Novo servidor")); app.dismiss(); kotlinx.coroutines.delay(1000); app.selectGuild(g.id("id")) }
    }
}

// ---------------------------------------------------------------------------
// Status
// ---------------------------------------------------------------------------

@Composable
private fun StatusSheet(app: AppState) {
    val s = Client.store
    var custom by remember { mutableStateOf(false) }
    Sheet({ app.dismiss() }) {
        Text("Status", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        listOf("online", "idle", "dnd", "invisible").forEach { st ->
            ListItem(
                headlineContent = { Text(statusLabel(st)) },
                supportingContent = when (st) { "dnd" -> ({ Text("Você não receberá notificações") }); "invisible" -> ({ Text("Você aparecerá offline") }); else -> null },
                leadingContent = { Box(Modifier.size(14.dp).clip(CircleShape).background(statusColor(if (st == "invisible") "offline" else st))) },
                trailingContent = { RadioButton(s.status == st, null) },
                modifier = Modifier.clickable { Client.setStatus(st); app.dismiss() },
            )
        }
        HorizontalDivider()
        ListItem(
            headlineContent = { Text(if (s.customStatus != null || s.customEmoji != null) "Editar status personalizado" else "Definir status personalizado") },
            supportingContent = s.customStatus?.let { { Text(it) } },
            leadingContent = { s.customEmoji?.let { EmojiImage(it, 22.dp) } ?: Icon(Icons.Default.Edit, null) },
            trailingContent = if (s.customStatus != null || s.customEmoji != null) ({ IconButton(onClick = { Client.setCustomStatus(null, null, null) }) { Icon(Icons.Default.Close, "Limpar") } }) else null,
            modifier = Modifier.clickable { custom = true },
        )
        Spacer(Modifier.height(24.dp))
    }
    if (custom) CustomStatusDialog(onDismiss = { custom = false; app.dismiss() })
}

@Composable
private fun CustomStatusDialog(onDismiss: () -> Unit) {
    val s = Client.store
    var text by remember { mutableStateOf(s.customStatus ?: "") }
    var emoji by remember { mutableStateOf(s.customEmoji) }
    var picker by remember { mutableStateOf(false) }
    var clearAfter by remember { mutableStateOf(0L) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Status personalizado") },
        text = {
            Column {
                OutlinedTextField(text, { text = it.take(128) }, singleLine = true, placeholder = { Text("O que está rolando?") },
                    leadingIcon = { IconButton(onClick = { picker = true }) { emoji?.let { EmojiImage(it, 22.dp) } ?: Icon(Icons.Default.AddReaction, null) } }, modifier = Modifier.fillMaxWidth())
                Text("Limpar depois de", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
                listOf(0L to "Não limpar", 1_800_000L to "30 minutos", 3_600_000L to "1 hora", 14_400_000L to "4 horas", 86_400_000L to "Hoje").forEach { (ms, l) ->
                    Row(Modifier.fillMaxWidth().clickable { clearAfter = ms }, verticalAlignment = Alignment.CenterVertically) { RadioButton(clearAfter == ms, { clearAfter = ms }); Text(l) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { Client.setCustomStatus(text, emoji, clearAfter.takeIf { it > 0 }?.let { System.currentTimeMillis() + it }); onDismiss() }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
    if (picker) EmojiPickerSheet(null, onDismiss = { picker = false }) { emoji = it; picker = false }
}

// ---------------------------------------------------------------------------
// Menus de servidor e canal
// ---------------------------------------------------------------------------

@Composable
private fun GuildMenu(app: AppState, guildId: Long) {
    val s = Client.store
    val ctx = LocalContext.current
    val g = s.guilds[guildId] ?: return
    var leave by remember { mutableStateOf(false) }
    var nick by remember { mutableStateOf(false) }
    var invite by remember { mutableStateOf(false) }
    val owner = g.ownerId == s.me?.id
    val manage = s.can(guildId, null, Perm.MANAGE_GUILD) || s.can(guildId, null, Perm.MANAGE_ROLES) || s.can(guildId, null, Perm.BAN) ||
        s.can(guildId, null, Perm.KICK) || s.can(guildId, null, Perm.VIEW_AUDIT_LOG) || s.can(guildId, null, Perm.MANAGE_EXPRESSIONS)
    Sheet({ app.dismiss() }) {
        Row(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            GuildIcon(g, 56.dp, RoundedCornerShape(16.dp))
            Column(Modifier.padding(start = 12.dp)) {
                Text(g.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${g.memberCount} membros", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LazyColumn {
            item { MenuItem(Icons.Default.MarkChatUnread, "Marcar como lido") { Client.markGuildRead(guildId); app.dismiss() } }
            if (s.can(guildId, null, Perm.CREATE_INVITE)) item { MenuItem(Icons.Default.Link, "Convidar pessoas") { invite = true } }
            item { MenuItem(Icons.Default.Campaign, "Notificações") { app.show(Overlay.Notifications(guildId, null)) } }
            item { MenuItem(Icons.Default.Edit, "Editar perfil no servidor") { nick = true } }
            item { MenuItem(Icons.Default.Search, "Buscar no servidor") { app.dismiss(); app.push(Screen.Search(guildId, null)) } }
            item { MenuItem(Icons.Default.Forum, "Eventos") { app.dismiss(); app.push(Screen.Events(guildId)) } }
            if (manage) item { MenuItem(Icons.Default.Apps, "Adicionar app ou bot") { app.dismiss(); app.push(Screen.Apps(guildId)) } }
            if (s.guilds[guildId]?.features?.contains("GUILD_ONBOARDING") == true) item { MenuItem(Icons.Default.Tune, "Canais e cargos") { app.dismiss(); app.push(Screen.Onboarding(guildId)) } }
            if (s.can(guildId, null, Perm.MANAGE_CHANNELS)) item { MenuItem(Icons.Default.Edit, "Criar canal") { app.show(Overlay.CreateChannel(guildId, null)) } }
            if (manage) item { MenuItem(Icons.Default.Edit, "Configurações do servidor") { app.dismiss(); app.push(Screen.GuildSettings(guildId)) } }
            item {
                ListItem(
                    headlineContent = { Text("Ocultar canais silenciados") },
                    trailingContent = { Switch(s.guildSettings[guildId]?.hideMutedChannels == true, { v -> Client.act { Api.modifyGuildSettings(guildId, json("hide_muted_channels" to v)) } }) },
                )
            }
            if (Client.prefs.devMode) item { MenuItem(Icons.Default.Numbers, "Copiar ID do servidor") { copy(ctx, guildId.toString(), "ID copiado"); app.dismiss() } }
            if (!owner) item { MenuItem(Icons.Default.Close, "Sair do servidor", true) { leave = true } }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (leave) ConfirmDialog("Sair de ${g.name}", "Você não poderá voltar a menos que seja convidado de novo.", "Sair", true, { leave = false }) {
        Client.act("Você saiu do servidor") { Api.leaveGuild(guildId); app.dismiss(); app.selectGuild(null) }
    }
    if (nick) InputDialog("Apelido no servidor", "Apelido", s.members[guildId]?.get(s.me?.id ?: 0)?.nick ?: "", supporting = "Deixe vazio para remover", onDismiss = { nick = false }) { v ->
        Client.act("Apelido alterado") { Api.modifyMe(guildId, json("nick" to v.ifBlank { null })) }
    }
    if (invite) InviteCreateDialog(app, guildId, null) { invite = false }
}

@Composable
fun InviteCreateDialog(app: AppState, guildId: Long, channelId: Long?, onDismiss: () -> Unit) {
    val s = Client.store
    val ctx = LocalContext.current
    var link by remember { mutableStateOf<String?>(null) }
    var age by remember { mutableStateOf(604800) }
    var uses by remember { mutableStateOf(0) }
    val target = channelId ?: s.guilds[guildId]?.let { g -> g.systemChannelId?.takeIf { s.can(guildId, it, Perm.CREATE_INVITE) } }
        ?: s.channels.values.filter { it.guildId == guildId && it.type == ChannelType.TEXT && s.can(guildId, it.id, Perm.CREATE_INVITE) }.minByOrNull { it.position }?.id
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Convidar para o servidor") },
        text = {
            Column {
                if (link != null) {
                    OutlinedTextField(link!!, {}, readOnly = true, modifier = Modifier.fillMaxWidth())
                } else {
                    Text("Expira em", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(1800 to "30 min", 3600 to "1 h", 21600 to "6 h", 86400 to "1 dia", 604800 to "7 dias", 0 to "Nunca").forEach { (v, l) -> androidx.compose.material3.FilterChip(age == v, { age = v }, { Text(l) }) }
                    }
                    Text("Máximo de usos", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0 to "Sem limite", 1 to "1", 5 to "5", 10 to "10", 25 to "25", 100 to "100").forEach { (v, l) -> androidx.compose.material3.FilterChip(uses == v, { uses = v }, { Text(l) }) }
                    }
                }
            }
        },
        confirmButton = {
            if (link == null) TextButton(enabled = target != null, onClick = { Client.act { link = "https://discord.gg/" + Api.createInvite(target!!, age, uses).optString("code") } }) { Text("Gerar link") }
            else TextButton(onClick = { copy(ctx, link!!, "Convite copiado") }) { Text("Copiar") }
        },
        dismissButton = {
            if (link != null) TextButton(onClick = { share(ctx, link!!) }) { Text("Compartilhar") } else TextButton(onClick = onDismiss) { Text("Fechar") }
        },
    )
}

@Composable
private fun ChannelMenu(app: AppState, channelId: Long) {
    val s = Client.store
    val ctx = LocalContext.current
    val c = s.channels[channelId] ?: return
    var invite by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var summaries by remember { mutableStateOf(false) }
    var threadMembers by remember { mutableStateOf(false) }
    val gid = c.guildId
    if (summaries) { SummariesSheet(app, channelId) { summaries = false; app.dismiss() }; return }
    if (threadMembers) { ThreadMembersSheet(app, channelId) { threadMembers = false; app.dismiss() }; return }
    Sheet({ app.dismiss() }) {
        Row(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(channelIcon(c), null); Text("  " + s.channelName(c), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        LazyColumn {
            item { MenuItem(Icons.Default.MarkChatUnread, "Marcar como lido") { Client.markRead(channelId); app.dismiss() } }
            item { MenuItem(Icons.Default.Campaign, "Notificações") { app.show(Overlay.Notifications(gid, channelId)) } }
            if (gid != null && s.can(gid, channelId, Perm.CREATE_INVITE) && c.type != ChannelType.CATEGORY) item { MenuItem(Icons.Default.Link, "Convidar para o canal") { invite = true } }
            if (gid != null && (c.type == ChannelType.TEXT || c.isThread)) item { MenuItem(Icons.Default.Summarize, "Resumos da conversa") { summaries = true } }
            if (c.isThread) item { MenuItem(Icons.Default.People, "Membros da thread") { threadMembers = true } }
            if (c.isThread) item {
                MenuItem(Icons.Default.Forum, if (c.joined) "Sair da thread" else "Entrar na thread") {
                    Client.act { if (c.joined) Api.leaveThread(c.id) else Api.joinThread(c.id); s.channels[c.id] = c.copy(joined = !c.joined) }; app.dismiss()
                }
            }
            if (gid != null && s.can(gid, channelId, Perm.MANAGE_CHANNELS)) {
                item { MenuItem(Icons.Default.Edit, "Editar canal") { app.dismiss(); app.push(Screen.ChannelSettings(channelId)) } }
                if (c.type == ChannelType.CATEGORY) item { MenuItem(Icons.Default.Edit, "Criar canal nesta categoria") { app.show(Overlay.CreateChannel(gid, c.id)) } }
                item { MenuItem(Icons.Default.Delete, "Excluir ${if (c.type == ChannelType.CATEGORY) "categoria" else "canal"}", true) { confirmDelete = true } }
            }
            item { MenuItem(Icons.Default.Link, "Copiar link") { copy(ctx, "https://discord.com/channels/${gid ?: "@me"}/$channelId", "Link copiado"); app.dismiss() } }
            if (Client.prefs.devMode) item { MenuItem(Icons.Default.Numbers, "Copiar ID do canal") { copy(ctx, channelId.toString(), "ID copiado"); app.dismiss() } }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (invite && gid != null) InviteCreateDialog(app, gid, channelId) { invite = false }
    if (confirmDelete) ConfirmDialog("Excluir #${c.name}", "Esta ação não pode ser desfeita.", "Excluir", true, { confirmDelete = false }) {
        Client.act("Canal excluído") { Api.deleteChannel(channelId); s.channels.remove(channelId) }; app.dismiss()
    }
}

// ---------------------------------------------------------------------------
// Notificações (servidor e canal)
// ---------------------------------------------------------------------------

@Composable
private fun NotificationSheet(app: AppState, guildId: Long?, channelId: Long?) {
    val s = Client.store
    val gs = s.guildSettings[guildId ?: 0L] ?: GuildSettings(guildId ?: 0L)
    val override = channelId?.let { gs.channels[it] }
    val muted = if (channelId != null) gs.channelMuted(channelId) else gs.isMuted()
    val level = if (channelId != null) override?.notifications ?: 3 else gs.notifications

    fun update(body: JSONObject) = Client.act {
        val target = if (channelId != null) json("channel_overrides" to JSONObject().put(channelId.toString(), body)) else body
        val r = Api.modifyGuildSettings(guildId, target) as? JSONObject
        r?.let { s.guildSettings[guildId ?: 0L] = GuildSettings.parse(it) }
    }

    fun mute(ms: Long?) = update(json("muted" to (ms != 0L), "mute_config" to if (ms == null || ms == 0L) null else json(
        "selected_time_window" to (ms / 1000), "end_time" to java.time.Instant.ofEpochMilli(System.currentTimeMillis() + ms).toString(),
    )))

    Sheet({ app.dismiss() }) {
        Text(if (channelId != null) "Notificações do canal" else "Notificações do servidor", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        LazyColumn {
            item { SectionLabel("Silenciar") }
            if (muted) item { MenuItem(Icons.Default.Campaign, "Reativar notificações") { mute(0L) } }
            else listOf(900_000L to "Por 15 minutos", 3_600_000L to "Por 1 hora", 10_800_000L to "Por 3 horas", 28_800_000L to "Por 8 horas", 86_400_000L to "Por 24 horas", null to "Até eu reativar").forEach { (ms, l) ->
                item { ListItem(headlineContent = { Text(l) }, modifier = Modifier.clickable { mute(ms) }) }
            }
            item { SectionLabel("Notificar sobre") }
            val levels = if (channelId != null) listOf(3 to "Usar padrão da categoria/servidor", 0 to "Todas as mensagens", 1 to "Só @menções", 2 to "Nada") else listOf(0 to "Todas as mensagens", 1 to "Só @menções", 2 to "Nada")
            levels.forEach { (v, l) ->
                item { ListItem(headlineContent = { Text(l) }, trailingContent = { RadioButton(level == v, null) }, modifier = Modifier.clickable { update(json("message_notifications" to v)) }) }
            }
            if (channelId == null) {
                item { ListItem(headlineContent = { Text("Suprimir @everyone e @here") }, trailingContent = { Switch(gs.suppressEveryone, { update(json("suppress_everyone" to it)) }) }) }
                item { ListItem(headlineContent = { Text("Suprimir menções de cargos") }, trailingContent = { Switch(gs.suppressRoles, { update(json("suppress_roles" to it)) }) }) }
                item { ListItem(headlineContent = { Text("Notificações push no celular") }, trailingContent = { Switch(gs.mobilePush, { update(json("mobile_push" to it)) }) }) }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

// ---------------------------------------------------------------------------
// Criar canal e grupo
// ---------------------------------------------------------------------------

@Composable
private fun CreateChannelDialog(app: AppState, guildId: Long, parentId: Long?) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ChannelType.TEXT) }
    var private by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { app.dismiss() },
        title = { Text("Criar canal") },
        text = {
            Column {
                listOf(ChannelType.TEXT to "Texto", ChannelType.VOICE to "Voz", ChannelType.FORUM to "Fórum", ChannelType.ANNOUNCEMENT to "Anúncios", ChannelType.STAGE to "Palco", ChannelType.CATEGORY to "Categoria").forEach { (t, l) ->
                    Row(Modifier.fillMaxWidth().clickable { type = t }, verticalAlignment = Alignment.CenterVertically) { RadioButton(type == t, { type = t }); Text(l) }
                }
                OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(private, { private = it }); Text("Canal privado") }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                val body = json("name" to if (type == ChannelType.TEXT || type == ChannelType.ANNOUNCEMENT) name.lowercase().replace(' ', '-') else name, "type" to type)
                if (parentId != null && type != ChannelType.CATEGORY) body.put("parent_id", parentId.toString())
                if (private) body.put("permission_overwrites", org.json.JSONArray().put(json("id" to guildId.toString(), "type" to 0, "allow" to "0", "deny" to Perm.VIEW_CHANNEL.toString())))
                Client.act("Canal criado") { val c = Api.createChannel(guildId, body); val ch = Channel.parse(c, guildId); Client.store.channels[ch.id] = ch; if (ChannelType.isText(ch.type) && !ChannelType.isVoice(ch.type)) app.openChannel(ch.id) }
                app.dismiss()
            }) { Text("Criar") }
        },
        dismissButton = { TextButton(onClick = { app.dismiss() }) { Text("Cancelar") } },
    )
}

@Composable
private fun NewGroupSheet(app: AppState, addTo: Long?) {
    val s = Client.store
    val picked = remember { mutableStateListOf<Long>() }
    var q by remember { mutableStateOf("") }
    val friends = s.relationships.values.filter { it.type == Relationship.FRIEND }.mapNotNull { s.users[it.id] }
        .filter { q.isBlank() || it.displayName.contains(q, true) || it.username.contains(q, true) }.sortedBy { it.displayName.lowercase() }
    Sheet({ app.dismiss() }) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (addTo != null) "Adicionar ao grupo" else "Nova mensagem", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Button(enabled = picked.isNotEmpty(), onClick = {
                Client.act {
                    if (addTo != null) { picked.forEach { Api.addRecipient(addTo, it) }; app.dismiss(); return@act }
                    if (picked.size == 1) { app.openDm(picked[0]); return@act }
                    val c = Api.createGroup(picked.toList())
                    c.optJSONArray("recipients").map { s.putUser(it) }
                    val ch = Channel.parse(c); s.channels[ch.id] = ch; app.openChannel(ch.id); app.dismiss()
                }
            }) { Text(if (addTo != null) "Adicionar" else if (picked.size > 1) "Criar grupo" else "Conversar") }
        }
        OutlinedTextField(q, { q = it }, placeholder = { Text("Buscar amigos") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(16.dp, 8.dp))
        LazyColumn(Modifier.heightIn(max = 480.dp)) {
            items(friends, key = { it.id }) { u ->
                ListItem(
                    headlineContent = { Text(u.displayName) }, supportingContent = { Text(u.username) }, leadingContent = { Avatar(u, 40.dp) },
                    trailingContent = { Checkbox(u.id in picked, null) },
                    modifier = Modifier.clickable { if (u.id in picked) picked.remove(u.id) else if (picked.size < 9) picked.add(u.id) },
                )
            }
        }
    }
}

@Suppress("unused") private val unusedSp = 1.sp
@Suppress("unused") private val unusedW = Modifier.width(1.dp)
