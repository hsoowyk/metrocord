package app.metrocord.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Shortcut
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.metrocord.Client
import app.metrocord.data.Attachment
import app.metrocord.data.Component
import app.metrocord.data.Embed
import app.metrocord.data.Emoji
import app.metrocord.data.Message
import app.metrocord.data.Poll
import coil3.compose.AsyncImage

/** Linha de mensagem completa (cabeçalho opcional + conteúdo). */
@Composable
fun MessageRow(
    m: Message,
    grouped: Boolean,
    app: AppState,
    highlight: Boolean,
    onReply: (Message) -> Unit,
    onJump: (Long, Long) -> Unit,
) {
    val s = Client.store
    val gid = m.guildId ?: Client.store.channels[m.channelId]?.guildId
    val mentioned = remember(m) { s.highlights(m) }
    val ctx = LocalContext.current
    val md = remember(gid) {
        MdContext(gid, onUser = { app.show(Overlay.Profile(it, gid)) }, onChannel = { app.openChannel(it) }, onLink = { if (!app.handleLink(it)) openUrl(ctx, it) })
    }
    val compact = Client.prefs.compact
    val bg = when {
        highlight -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
        mentioned -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else -> Color.Transparent
    }
    if (m.isSystem) { SystemMessage(m, app, gid); return }
    // Deslizar para a esquerda responde (como no app do Discord). Para a direita fica livre para "voltar".
    val swipe = remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val trigger = with(density) { 64.dp.toPx() }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Box(Modifier.fillMaxWidth()) {
    if (swipe.value < -8f) Icon(
        Icons.AutoMirrored.Filled.Reply, "Responder",
        Modifier.align(Alignment.CenterEnd).padding(end = 20.dp).size(26.dp).alpha((-swipe.value / trigger).coerceIn(0f, 1f)),
        tint = MaterialTheme.colorScheme.primary,
    )
    Column(
        Modifier.fillMaxWidth()
            .graphicsLayer { translationX = swipe.value }
            .pointerInput(m.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var passed = false
                    val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                        if (over < 0 && m.state == Message.SENT) { change.consume(); passed = true }
                    } ?: return@awaitEachGesture
                    if (!passed) return@awaitEachGesture
                    var armed = false
                    horizontalDrag(start.id) { change ->
                        val next = (swipe.value + change.positionChange().x).coerceIn(-trigger * 1.4f, 0f)
                        change.consume()
                        scope.launch { swipe.snapTo(next) }
                        if (!armed && next <= -trigger) { armed = true; haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress) }
                        if (armed && next > -trigger) armed = false
                    }
                    if (swipe.value <= -trigger) onReply(m)
                    scope.launch { swipe.animateTo(0f) }
                }
            }
            .background(bg)
            .combinedClickable(onClick = {}, onLongClick = { app.show(Overlay.MessageMenu(m)) }, onDoubleClick = { if (m.state == Message.SENT) onReply(m) })
            .padding(start = 12.dp, end = 12.dp, top = if (grouped) 1.dp else 10.dp, bottom = 1.dp)
            .alpha(if (m.state == Message.SENDING) 0.55f else 1f),
    ) {
        if (m.refMessageId != null && !m.isForward && (m.type == 19 || m.replied != null)) ReplyPreview(m, gid, app, onJump)
        m.interactionName?.let { name ->
            Row(Modifier.padding(start = if (compact) 0.dp else 52.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(m.interactionUser, 16.dp)
                Text(" ${m.interactionUser?.let { s.displayName(it.id, gid) } ?: ""} usou ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("/$name", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        Row {
            if (!compact) {
                if (!grouped) Box(Modifier.clickable { app.show(Overlay.Profile(m.author.id, gid)) }) {
                    Avatar(s.users[m.author.id] ?: m.author, 40.dp)
                } else Spacer(Modifier.width(40.dp))
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                if (!grouped || compact) Header(m, gid, app, compact)
                MessageBody(m, gid, md, app)
                if (m.state == Message.FAILED) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Error, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    Text(" Falha ao enviar.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { Client.retry(m) }) { Text("Tentar de novo") }
                    TextButton(onClick = { Client.discardFailed(m) }) { Text("Descartar") }
                }
            }
        }
    }
    }
}

@Composable
private fun Header(m: Message, gid: Long?, app: AppState, compact: Boolean) {
    val s = Client.store
    val color = s.roleColor(m.author.id, gid)?.toColor() ?: MaterialTheme.colorScheme.onSurface
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (compact) Text(formatTime(m.timestamp) + "  ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            if (m.webhookId != null) m.author.displayName else s.displayName(m.author.id, gid),
            color = color, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).clickable { app.show(Overlay.Profile(m.author.id, gid)) },
        )
        (s.users[m.author.id] ?: m.author).clanTag?.let { Spacer(Modifier.width(4.dp)); Pill(it) }
        if (m.author.bot || m.webhookId != null) { Spacer(Modifier.width(4.dp)); BotTag(m.author.publicFlags and (1L shl 16) != 0L) }
        if (!compact) Text("  " + formatMessageTime(m.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        if (m.pinned) Icon(Icons.Default.PushPin, "Fixada", Modifier.padding(start = 4.dp).size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ReplyPreview(m: Message, gid: Long?, app: AppState, onJump: (Long, Long) -> Unit) {
    val s = Client.store
    val r = m.replied
    Row(
        Modifier.padding(start = if (Client.prefs.compact) 0.dp else 20.dp, bottom = 2.dp).fillMaxWidth()
            .clickable { m.refMessageId?.let { onJump(m.refChannelId ?: m.channelId, it) } },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Filled.Reply, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.width(4.dp))
        if (r == null) {
            Text("Mensagem original foi apagada", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Avatar(s.users[r.author.id] ?: r.author, 16.dp)
            Text(
                " " + s.displayName(r.author.id, gid), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                color = s.roleColor(r.author.id, gid)?.toColor() ?: MaterialTheme.colorScheme.onSurface,
            )
            Text(
                "  " + plainPreview(r.content, gid).ifBlank { if (r.attachments.isNotEmpty() || r.embeds.isNotEmpty()) "Clique para ver o anexo" else "" },
                style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun MessageBody(m: Message, gid: Long?, md: MdContext, app: AppState, interactive: Boolean = true) {
    val showEmbeds = Client.prefs.showEmbeds
    val content = m.content
    // Links de imagem/GIF sozinhos são mostrados só como mídia.
    val hideText = m.embeds.size == 1 && m.embeds[0].type in setOf("gifv", "image") && content.trim() == m.embeds[0].url
    if (content.isNotEmpty() && !hideText) {
        Row(verticalAlignment = Alignment.Bottom) {
            Markdown(content, md, Modifier.weight(1f, fill = false))
            if (m.edited > 0) Text(" (editado)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (m.isForward) m.snapshots.forEach { snap ->
        Row(Modifier.padding(vertical = 4.dp).height(IntrinsicSize.Min)) {
            Box(Modifier.width(3.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outline, RoundedCornerShape(2.dp)))
            Column(Modifier.padding(start = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shortcut, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(" Encaminhada", style = MaterialTheme.typography.labelMedium, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (snap.content.isNotEmpty()) Markdown(snap.content, md)
                Attachments(snap.attachments, app)
                if (showEmbeds) snap.embeds.forEach { EmbedView(it, md, app) }
                Text(formatMessageTime(snap.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (m.localUploads > 0 && m.state == Message.SENDING) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        LinearWavyProgressIndicator(Modifier.width(160.dp))
        Text("  Enviando ${m.localUploads} arquivo(s)…", style = MaterialTheme.typography.labelMedium)
    }
    Attachments(m.attachments, app)
    m.stickers.forEach { st ->
        val url = st.url
        if (url != null) AsyncImage(url, st.name, Modifier.padding(vertical = 4.dp).size(140.dp))
        else Text("[Figurinha: ${st.name}]", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (showEmbeds) m.embeds.forEach { EmbedView(it, md, app) }
    m.poll?.let { PollView(m, it) }
    if (m.components.isNotEmpty()) Components(m, m.components, md, app)
    if (m.threadId != null && m.threadName != null) Surface(
        onClick = { app.openChannel(m.threadId) }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.padding(vertical = 4.dp).widthIn(max = 420.dp),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Forum, null, Modifier.size(18.dp))
            Column(Modifier.padding(start = 8.dp)) {
                Text(m.threadName, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("${m.threadCount} mensagens", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
    if (m.reactions.isNotEmpty() && interactive) Reactions(m, app)
    if (m.isEphemeral) Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Visibility, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(" Só você pode ver esta mensagem", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------------------------------------------------------------------
// Mensagens de sistema
// ---------------------------------------------------------------------------

@Composable
private fun SystemMessage(m: Message, app: AppState, gid: Long?) {
    val s = Client.store
    val who = s.displayName(m.author.id, gid)
    val other = m.mentions.firstOrNull()?.let { s.displayName(it, gid) }
    val (icon, text) = when (m.type) {
        1 -> Icons.AutoMirrored.Filled.ArrowForward to "$who adicionou ${other ?: "alguém"} ao grupo."
        2 -> Icons.AutoMirrored.Filled.ArrowForward to "$who removeu ${other ?: "alguém"} do grupo."
        3 -> Icons.Default.Call to if (m.callEnded > 0) "$who iniciou uma chamada que durou ${((m.callEnded - m.timestamp) / 60000).coerceAtLeast(1)} min." else "$who iniciou uma chamada."
        4 -> Icons.Default.Forum to "$who mudou o nome do canal: ${m.content}"
        5 -> Icons.Default.Forum to "$who mudou o ícone do grupo."
        6 -> Icons.Default.PushPin to "$who fixou uma mensagem neste canal."
        7 -> Icons.AutoMirrored.Filled.ArrowForward to listOf("$who acabou de chegar!", "Boas-vindas, $who!", "$who entrou no servidor.", "Que bom ver você, $who.")[(m.id % 4).toInt()]
        8 -> Icons.Default.CheckCircle to "$who impulsionou o servidor!"
        9, 10, 11 -> Icons.Default.CheckCircle to "$who impulsionou o servidor! Nível ${m.type - 8} alcançado!"
        12 -> Icons.AutoMirrored.Filled.ArrowForward to "$who adicionou ${m.content} a este canal."
        18 -> Icons.Default.Forum to "$who iniciou uma thread: ${m.content}"
        21 -> Icons.Default.Forum to "Mensagem inicial da thread"
        24 -> Icons.Default.Error to "O AutoMod bloqueou uma mensagem."
        25 -> Icons.Default.CheckCircle to "$who comprou uma assinatura."
        36, 37 -> Icons.Default.Schedule to "Modo de incidente ${if (m.type == 36) "ativado" else "desativado"}."
        46 -> Icons.Default.CheckCircle to "Enquete encerrada."
        else -> Icons.Default.Forum to (m.content.ifBlank { "Mensagem de sistema (tipo ${m.type})" })
    }
    Row(Modifier.fillMaxWidth().combinedClickable(onClick = {}, onLongClick = { app.show(Overlay.MessageMenu(m)) }).padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Text("  $text", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(formatMessageTime(m.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
    }
    if (m.reactions.isNotEmpty()) Box(Modifier.padding(start = 48.dp)) { Reactions(m, app) }
}

// ---------------------------------------------------------------------------
// Anexos
// ---------------------------------------------------------------------------

@Composable
fun Attachments(list: List<Attachment>, app: AppState) {
    if (list.isEmpty()) return
    val ctx = LocalContext.current
    val media = list.filter { (it.isImage || it.isVideo) && it.width > 0 }
    val files = list - media.toSet()
    val showImages = Client.prefs.showImages
    if (media.isNotEmpty()) {
        if (!showImages) media.forEach { FileCard(it) } else
        if (media.size == 1) MediaItem(media[0], Modifier.widthIn(max = 400.dp).heightIn(max = 360.dp)) { app.show(Overlay.Image(listOf(mediaUrl(media[0])), 0, media[0].isVideo)) }
        else FlowRow(Modifier.padding(vertical = 4.dp).widthIn(max = 420.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp), maxItemsInEachRow = 2) {
            media.forEachIndexed { i, a ->
                MediaItem(a, Modifier.weight(1f).aspectRatio(1f), crop = true) {
                    app.show(Overlay.Image(media.map(::mediaUrl), i, a.isVideo))
                }
            }
        }
    }
    files.forEach { a ->
        if (a.isAudio) AudioPlayer(a) else FileCard(a)
    }
}

private fun mediaUrl(a: Attachment) = if (a.isVideo) a.url else a.url

@Composable
private fun MediaItem(a: Attachment, modifier: Modifier, crop: Boolean = false, onClick: () -> Unit) {
    var revealed by remember(a.id) { mutableStateOf(!a.spoiler) }
    val ratio = if (a.width > 0 && a.height > 0) a.width.toFloat() / a.height else 1f
    Box(
        // Como no Discord: mídia limitada a ~360dp, mantendo a proporção.
        modifier.padding(vertical = 2.dp)
            .then(if (!crop) Modifier.widthIn(max = (360f * minOf(1f, ratio.coerceIn(0.4f, 3f))).coerceAtLeast(160f).dp).aspectRatio(ratio.coerceIn(0.4f, 3f)) else Modifier)
            .clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable { if (!revealed) revealed = true else onClick() },
        contentAlignment = Alignment.Center,
    ) {
        val url = if (a.isVideo) a.proxyUrl + (if (a.proxyUrl.contains('?')) "&" else "?") + "format=webp" else a.preview(800).let { if (!Client.prefs.animate && it.contains(".gif")) "$it&animated=false" else it }
        AsyncImage(url, a.description ?: a.filename, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSizeCompat().then(if (!revealed) Modifier.blur(40.dp) else Modifier))
        if (!revealed) Pill("SPOILER", Color.Black.copy(alpha = 0.7f), Color.White)
        else if (a.isVideo) Icon(Icons.Default.PlayCircle, "Reproduzir", Modifier.size(56.dp), tint = Color.White)
        if (a.filename.endsWith(".gif", true) && revealed) Icon(Icons.Default.Gif, null, Modifier.align(Alignment.BottomStart).padding(4.dp), tint = Color.White)
    }
}

private fun Modifier.matchParentSizeCompat() = this.fillMaxWidth().fillMaxHeight()

@Composable
private fun FileCard(a: Attachment) {
    val ctx = LocalContext.current
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.padding(vertical = 3.dp).widthIn(max = 420.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.InsertDriveFile, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(a.filename, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatSize(a.size), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.IconButton(onClick = { download(ctx, a.url, a.filename) }) { Icon(Icons.Default.Download, "Baixar") }
        }
    }
}

fun download(ctx: android.content.Context, url: String, name: String) {
    runCatching {
        val dm = ctx.getSystemService(android.app.DownloadManager::class.java)
        dm.enqueue(
            android.app.DownloadManager.Request(android.net.Uri.parse(url))
                .setTitle(name)
                .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, name)
        )
        Client.toast("Baixando $name")
    }.onFailure { Client.toast("Falha ao baixar: ${it.message}") }
}

@Composable
private fun AudioPlayer(a: Attachment) {
    var player by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    var playing by remember { mutableStateOf(false) }
    androidx.compose.runtime.DisposableEffect(a.id) { onDispose { player?.release() } }
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.padding(vertical = 3.dp).widthIn(max = 360.dp)) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.FilledIconButton(onClick = {
                val p = player
                if (p == null) {
                    player = android.media.MediaPlayer().apply {
                        setDataSource(a.url); setOnPreparedListener { start(); playing = true }; setOnCompletionListener { playing = false }; prepareAsync()
                    }
                } else if (playing) { p.pause(); playing = false } else { p.start(); playing = true }
            }) { Icon(if (playing) Icons.Default.PauseCircle else Icons.Default.PlayCircle, null) }
            Icon(Icons.Default.MusicNote, null, Modifier.padding(start = 6.dp).size(16.dp))
            Column(Modifier.padding(start = 4.dp)) {
                Text(if (a.filename == "voice-message.ogg") "Mensagem de voz" else a.filename, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                if (a.duration > 0) Text("%d:%02d".format(a.duration.toInt() / 60, a.duration.toInt() % 60), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Embeds
// ---------------------------------------------------------------------------

@Composable
fun EmbedView(e: Embed, md: MdContext, app: AppState) {
    val ctx = LocalContext.current
    if (e.type == "image" || e.type == "gifv" || (e.type == "video" && e.title == null && e.description == null)) {
        val url = e.thumbnail ?: e.image ?: return
        val w = maxOf(e.thumbW, e.imageW); val h = maxOf(e.thumbH, e.imageH)
        Box(
            Modifier.padding(vertical = 3.dp).widthIn(max = 400.dp).aspectRatio(if (w > 0 && h > 0) (w.toFloat() / h).coerceIn(0.5f, 3f) else 1.6f)
                .clip(RoundedCornerShape(12.dp)).clickable { app.show(Overlay.Image(listOf(e.video ?: e.image ?: url), 0, e.video != null)) },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(url, null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSizeCompat())
            if (e.type == "gifv") Pill("GIF", Color.Black.copy(alpha = 0.6f), Color.White) else if (e.video != null) Icon(Icons.Default.PlayCircle, null, Modifier.size(48.dp), tint = Color.White)
        }
        return
    }
    val accent = e.color?.toColor() ?: MaterialTheme.colorScheme.outlineVariant
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.padding(vertical = 4.dp).widthIn(max = 460.dp)) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(accent))
            Column(Modifier.padding(12.dp).weight(1f)) {
                Row {
                    Column(Modifier.weight(1f)) {
                        e.provider?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        if (e.authorName != null) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                            e.authorIcon?.let { AsyncImage(it, null, Modifier.size(20.dp).clip(RoundedCornerShape(50))) ; Spacer(Modifier.width(6.dp)) }
                            Text(e.authorName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = e.authorUrl?.let { u -> Modifier.clickable { openUrl(ctx, u) } } ?: Modifier)
                        }
                        e.title?.let { t ->
                            Text(t, fontWeight = FontWeight.Bold, color = if (e.url != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = e.url?.let { u -> Modifier.clickable { if (!app.handleLink(u)) openUrl(ctx, u) } } ?: Modifier)
                        }
                        e.description?.let { Markdown(it, md, Modifier.padding(top = 4.dp), fontSize = MaterialTheme.typography.bodyMedium.fontSize) }
                    }
                    if (e.thumbnail != null && e.image == null && e.type != "video") {
                        AsyncImage(e.thumbnail, null, contentScale = ContentScale.Crop, modifier = Modifier.padding(start = 8.dp).size(72.dp).clip(RoundedCornerShape(8.dp)).clickable { app.show(Overlay.Image(listOf(e.thumbnail), 0)) })
                    }
                }
                if (e.fields.isNotEmpty()) FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    e.fields.forEach { f ->
                        Column(if (f.inline) Modifier.widthIn(min = 100.dp, max = 200.dp) else Modifier.fillMaxWidth()) {
                            Markdown(f.name, md, fontSize = MaterialTheme.typography.labelLarge.fontSize)
                            Markdown(f.value, md, fontSize = MaterialTheme.typography.bodyMedium.fontSize)
                        }
                    }
                }
                val big = e.image ?: if (e.type == "video") e.thumbnail else null
                big?.let { url ->
                    val w = if (e.image != null) e.imageW else e.thumbW; val h = if (e.image != null) e.imageH else e.thumbH
                    Box(Modifier.padding(top = 8.dp).fillMaxWidth().aspectRatio(if (w > 0 && h > 0) (w.toFloat() / h).coerceIn(0.5f, 3f) else 1.7f).clip(RoundedCornerShape(8.dp))
                        .clickable { if (e.type == "video" && e.url != null) openUrl(ctx, e.url) else app.show(Overlay.Image(listOf(url), 0)) }, contentAlignment = Alignment.Center) {
                        AsyncImage(url, null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSizeCompat())
                        if (e.type == "video") Icon(Icons.Default.PlayCircle, null, Modifier.size(56.dp), tint = Color.White)
                    }
                }
                if (e.footer != null || e.timestamp > 0) Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    e.footerIcon?.let { AsyncImage(it, null, Modifier.size(16.dp).clip(RoundedCornerShape(50))); Spacer(Modifier.width(6.dp)) }
                    Text(listOfNotNull(e.footer, e.timestamp.takeIf { it > 0 }?.let(::formatMessageTime)).joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Reações
// ---------------------------------------------------------------------------

@Composable
fun EmojiImage(e: Emoji, size: androidx.compose.ui.unit.Dp = 20.dp) {
    if (e.id != null) AsyncImage(e.url?.let { if (!Client.prefs.animate) it.replace(".gif", ".webp") else it }, e.name, Modifier.size(size))
    else Text(e.name, fontSize = (size.value * 0.8f).sp)
}

@Composable
private fun Reactions(m: Message, app: AppState) {
    FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        m.reactions.forEach { r ->
            val mine = r.me || r.meBurst
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.clip(RoundedCornerShape(10.dp))
                    .then(if (mine) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)) else Modifier)
                    .combinedClickable(onClick = { Client.toggleReaction(m, r.emoji, burst = r.meBurst && !r.me) }, onLongClick = { app.show(Overlay.Reactions(m)) }),
            ) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    EmojiImage(r.emoji, 18.dp)
                    Text(" ${r.count}", style = MaterialTheme.typography.labelLarge, color = if (mine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
                    if (r.burstCount > 0) Text("✨", fontSize = 10.sp)
                }
            }
        }
        Surface(onClick = { app.show(Overlay.MessageMenu(m)) }, shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Icon(Icons.Default.AddReaction, "Adicionar reação", Modifier.padding(horizontal = 8.dp, vertical = 4.dp).size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------------------------------------------------------------------------
// Enquetes
// ---------------------------------------------------------------------------

@Composable
private fun PollView(m: Message, p: Poll) {
    val selected = remember(m.id) { mutableStateListOf<Int>() }
    val voted = p.answers.any { it.meVoted }
    val ended = p.finalized || (p.expiry in 1..System.currentTimeMillis())
    var showResults by remember(m.id) { mutableStateOf(false) }
    var voters by remember(m.id) { mutableStateOf<app.metrocord.data.PollAnswer?>(null) }
    voters?.let { a -> PollVotersDialog(m.channelId, m.id, a.id, a.text, m.guildId) { voters = null } }
    val results = voted || ended || showResults
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.padding(vertical = 4.dp).widthIn(max = 440.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(p.question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(if (p.multiselect) "Selecione uma ou mais respostas" else "Selecione uma resposta", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            p.answers.forEach { a ->
                val frac = if (p.total == 0) 0f else a.count.toFloat() / p.total
                val isSel = a.id in selected
                Surface(
                    onClick = {
                        if (results) { voters = a; return@Surface }
                        if (p.multiselect) { if (isSel) selected.remove(a.id) else selected.add(a.id) } else { selected.clear(); selected.add(a.id) }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSel || a.meVoted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            a.emoji?.let { EmojiImage(it, 20.dp); Spacer(Modifier.width(6.dp)) }
                            Text(a.text, Modifier.weight(1f))
                            if (results) Text("${(frac * 100).toInt()}% (${a.count})", style = MaterialTheme.typography.labelMedium)
                            if (a.meVoted) Icon(Icons.Default.CheckCircle, null, Modifier.padding(start = 4.dp).size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        if (results) LinearProgressIndicator({ frac }, Modifier.fillMaxWidth().padding(top = 6.dp))
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    "${p.total} votos · " + when { ended -> "Encerrada"; p.expiry > 0 -> "Termina ${relative(p.expiry)}"; else -> "" },
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                )
                if (!ended) {
                    if (voted) TextButton(onClick = { Client.vote(m, emptyList()) }) { Text("Remover voto") }
                    else {
                        TextButton(onClick = { showResults = !showResults }) { Text(if (showResults) "Votar" else "Resultados") }
                        if (!showResults) Button(onClick = { Client.vote(m, selected.toList()) }, enabled = selected.isNotEmpty()) { Text("Votar") }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Componentes (botões, menus e layout v2)
// ---------------------------------------------------------------------------

@Composable
private fun Components(m: Message, list: List<Component>, md: MdContext, app: AppState) {
    val ctx = LocalContext.current
    Column(Modifier.padding(vertical = 4.dp).widthIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        list.forEach { c ->
            when (c.type) {
                1 -> FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    c.children.forEach { Components(m, listOf(it), md, app) }
                }
                2 -> {
                    val content: @Composable () -> Unit = {
                        c.emoji?.let { EmojiImage(it, 18.dp); if (c.label != null) Spacer(Modifier.width(6.dp)) }
                        c.label?.let { Text(it, maxLines = 1) }
                    }
                    val onClick: () -> Unit = {
                        if (c.style == 5 && c.url != null) { if (!app.handleLink(c.url)) openUrl(ctx, c.url) }
                        else c.customId?.let { Client.clickComponent(m, it, 2) }
                    }
                    when (c.style) {
                        1 -> Button(onClick, enabled = !c.disabled) { content() }
                        3 -> Button(onClick, enabled = !c.disabled, colors = ButtonDefaults.buttonColors(containerColor = StatusOnline, contentColor = Color.White)) { content() }
                        4 -> Button(onClick, enabled = !c.disabled, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)) { content() }
                        5 -> OutlinedButton(onClick, enabled = !c.disabled) { content(); Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.padding(start = 4.dp).size(14.dp)) }
                        else -> FilledTonalButton(onClick, enabled = !c.disabled) { content() }
                    }
                }
                3, 5, 6, 7, 8 -> SelectMenu(m, c)
                9 -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Components(m, c.children, md, app) }
                    c.accessory?.let { Box(Modifier.padding(start = 8.dp)) { Components(m, listOf(it), md, app) } }
                }
                10 -> c.content?.let { Markdown(it, md) }
                11 -> c.media.firstOrNull()?.let { AsyncImage(it, null, contentScale = ContentScale.Crop, modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp)).clickable { app.show(Overlay.Image(listOf(it), 0)) }) }
                12 -> FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp), maxItemsInEachRow = if (c.media.size == 1) 1 else 2) {
                    c.media.forEachIndexed { i, u ->
                        AsyncImage(u, null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).aspectRatio(if (c.media.size == 1) 1.6f else 1f).clip(RoundedCornerShape(8.dp)).clickable { app.show(Overlay.Image(c.media, i)) })
                    }
                }
                13 -> c.media.firstOrNull()?.let { u -> OutlinedButton({ download(ctx, u, u.substringAfterLast('/').substringBefore('?')) }) { Icon(Icons.AutoMirrored.Filled.InsertDriveFile, null); Text(" " + u.substringAfterLast('/').substringBefore('?')) } }
                14 -> if (c.spoiler || c.style != 0 || true) HorizontalDivider(Modifier.padding(vertical = 4.dp))
                17 -> Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(Modifier.height(IntrinsicSize.Min)) {
                        c.accent?.let { Box(Modifier.width(4.dp).fillMaxHeight().background(it.toColor())) }
                        Column(Modifier.padding(12.dp)) { Components(m, c.children, md, app) }
                    }
                }
                else -> {}
            }
        }
    }
}

@Composable
private fun SelectMenu(m: Message, c: Component) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, enabled = !c.disabled, modifier = Modifier.fillMaxWidth()) {
            Text(c.placeholder ?: "Selecione uma opção", Modifier.weight(1f), maxLines = 1)
            Icon(Icons.Default.ArrowDropDown, null)
        }
        DropdownMenu(open, { open = false }) {
            if (c.options.isEmpty()) DropdownMenuItem({ Text("Este tipo de menu não é suportado") }, { open = false })
            c.options.forEach { o ->
                DropdownMenuItem(
                    text = { Column { Text(o.label); o.description?.let { Text(it, style = MaterialTheme.typography.labelSmall) } } },
                    leadingIcon = o.emoji?.let { { EmojiImage(it) } },
                    onClick = { open = false; c.customId?.let { Client.clickComponent(m, it, c.type, listOf(o.value)) } },
                )
            }
        }
    }
}
