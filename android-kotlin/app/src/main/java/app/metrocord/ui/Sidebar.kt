package app.metrocord.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.metrocord.voice.Calls
import app.metrocord.Client
import app.metrocord.data.Channel
import app.metrocord.data.ChannelType
import app.metrocord.data.GuildFolder
import app.metrocord.data.Perm
import app.metrocord.data.Relationship
import coil3.compose.AsyncImage
import app.metrocord.net.Api
import app.metrocord.net.Rest

@Composable
fun Sidebar(app: AppState, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxHeight()) {
        GuildRail(app)
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(topStart = 24.dp), modifier = Modifier.fillMaxHeight().weight(1f)) {
            val g = app.guild
            if (g == null) DmList(app) else ChannelList(app, g)
        }
    }
}

// ---------------------------------------------------------------------------
// Barra de servidores
// ---------------------------------------------------------------------------

@Composable
private fun GuildRail(app: AppState) {
    val s = Client.store
    val openFolders = remember { mutableStateMapOf<Long, Boolean>() }
    val order = s.sortedGuilds()
    val folders = s.folders
    LazyColumn(
        Modifier.width(72.dp).fillMaxHeight().statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
    ) {
        item {
            RailItem(selected = app.guild == null, unread = false, mentions = s.dmUnreadCount(), onClick = { app.selectGuild(null) }) { shape ->
                Box(Modifier.size(48.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.Chat, "Mensagens diretas", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        // DMs com mensagens não lidas aparecem logo abaixo, como atalhos.
        items(s.privateChannels().filter { s.mentionCount(it.id) > 0 }.take(5), key = { "dm${it.id}" }) { ch ->
            RailItem(selected = false, unread = true, mentions = s.mentionCount(ch.id), onClick = { app.openChannel(ch.id) }) {
                if (ch.type == ChannelType.DM) Avatar(s.users[ch.recipients.firstOrNull()], 48.dp)
                else GroupIcon(ch, 48.dp)
            }
        }
        item { HorizontalDivider(Modifier.width(32.dp)) }
        val shown = HashSet<Long>()
        val entries = ArrayList<Any>()
        if (folders.isNotEmpty()) {
            folders.forEach { f -> val ids = f.guildIds.filter { s.guilds.containsKey(it) }; if (ids.isNotEmpty()) { entries.add(f.copy(guildIds = ids)); shown.addAll(ids) } }
            order.filter { it !in shown }.forEach { entries.add(0, it) }
        } else entries.addAll(order)
        items(entries, key = { if (it is GuildFolder) "f${it.id}${it.guildIds.firstOrNull()}" else "g$it" }) { e ->
            if (e is GuildFolder && (e.id == null || e.guildIds.size == 1)) {
                e.guildIds.forEach { GuildButton(app, it) }
            } else if (e is GuildFolder) {
                val key = e.id ?: 0
                val open = openFolders[key] == true
                val color = e.color?.toColor() ?: MaterialTheme.colorScheme.primary
                Column(
                    Modifier.clip(RoundedCornerShape(16.dp)).background(if (open) color.copy(alpha = 0.15f) else androidx.compose.ui.graphics.Color.Transparent),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RailItem(
                        selected = false, unread = e.guildIds.any { s.guildUnread(it) }, mentions = e.guildIds.sumOf { s.guildMentions(it) },
                        onClick = { openFolders[key] = !open },
                    ) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
                            if (open) Icon(Icons.Default.Folder, e.name, tint = color)
                            else Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                e.guildIds.take(4).chunked(2).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { row.forEach { GuildIcon(s.guilds[it], 16.dp) } }
                                }
                            }
                        }
                    }
                    AnimatedVisibility(open) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) { e.guildIds.forEach { GuildButton(app, it) } }
                    }
                }
            } else GuildButton(app, e as Long)
        }
        item {
            RailItem(false, false, 0, onClick = { app.show(Overlay.AddServer) }) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, "Adicionar servidor", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            RailItem(false, false, 0, onClick = { app.push(Screen.Discover) }) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Explore, "Explorar", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun GuildButton(app: AppState, id: Long) {
    val s = Client.store
    val g = s.guilds[id] ?: return
    val selected = app.guild == id
    val radius by animateDpAsState(if (selected) 16.dp else 24.dp, label = "r")
    RailItem(
        selected = selected, unread = s.guildUnread(id), mentions = s.guildMentions(id),
        onClick = { app.selectGuild(id) }, onLong = { app.show(Overlay.GuildMenu(id)) },
    ) {
        GuildIcon(g, 48.dp, RoundedCornerShape(radius), Modifier.alpha(if (g.unavailable) 0.4f else 1f))
    }
}

@Composable
private fun RailItem(selected: Boolean, unread: Boolean, mentions: Int, onClick: () -> Unit, onLong: (() -> Unit)? = null, icon: @Composable (Any?) -> Unit) {
    Box(Modifier.width(72.dp), contentAlignment = Alignment.Center) {
        val h by animateDpAsState(if (selected) 36.dp else if (unread) 8.dp else 0.dp, label = "pill")
        Box(
            Modifier.align(Alignment.CenterStart).width(4.dp).height(h)
                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)).background(MaterialTheme.colorScheme.onSurface)
        )
        Box(Modifier.combinedClickable(onClick = onClick, onLongClick = onLong)) {
            icon(null)
            if (mentions > 0) CountBadge(mentions, Modifier.align(Alignment.BottomEnd))
        }
    }
}

@Composable
fun GroupIcon(ch: Channel, size: androidx.compose.ui.unit.Dp) {
    val url = ch.icon?.let { "${Rest.CDN}/channel-icons/${ch.id}/$it.webp?size=96" }
    Box(Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.tertiaryContainer), contentAlignment = Alignment.Center) {
        if (url != null) AsyncImage(url, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Icon(Icons.Default.Group, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
    }
}

// ---------------------------------------------------------------------------
// Lista de DMs
// ---------------------------------------------------------------------------

@Composable
fun DmList(app: AppState) {
    val s = Client.store
    var filter by rememberSaveable { mutableStateOf("") }
    val pending = s.relationships.values.count { it.type == Relationship.INCOMING }
    val requests = s.channels.values.count { it.isMessageRequest }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item {
            Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Mensagens", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = { app.show(Overlay.NewGroup()) }) { Icon(Icons.Default.Add, "Nova conversa em grupo") }
            }
            OutlinedTextField(
                filter, { filter = it }, placeholder = { Text("Buscar conversas") }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) }, shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
        item { NavRow(Icons.Default.People, "Amigos", pending, app.showFriends && app.guild == null) { app.openFriends() } }
        if (requests > 0) item { NavRow(Icons.Default.MarkEmailUnread, "Pedidos de mensagem", requests, false) { app.push(Screen.MessageRequests) } }
        item { NavRow(Icons.Default.AlternateEmail, "Menções", 0, false) { app.push(Screen.Mentions) } }
        item { NavRow(Icons.Default.Bookmark, "Mensagens salvas", 0, false) { app.push(Screen.Saved) } }
        item { SectionLabel("Mensagens diretas") }
        val list = s.privateChannels().filter { !it.isMessageRequest && !it.isSpam }.filter { filter.isBlank() || s.channelName(it).contains(filter, true) }
        items(list, key = { it.id }) { ch -> DmRow(app, ch) }
    }
}

@Composable
private fun NavRow(icon: ImageVector, label: String, badge: Int, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            CountBadge(badge)
        }
    }
}

@Composable
private fun DmRow(app: AppState, ch: Channel) {
    val s = Client.store
    val selected = app.channel == ch.id
    val unread = s.mentionCount(ch.id) > 0 || s.isUnread(ch)
    val other = ch.recipients.firstOrNull()?.let { s.users[it] }
    var menu by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp).clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = { app.openChannel(ch.id) }, onLongClick = { menu = true }),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (ch.type == ChannelType.DM) Avatar(other, 40.dp, s.presences[other?.id ?: 0], showStatus = true) else GroupIcon(ch, 40.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    s.channelName(ch), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal,
                    color = if (unread || selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val sub = if (ch.type == ChannelType.GROUP_DM) "${ch.recipients.size + 1} membros"
                else s.presences[other?.id ?: 0]?.let { p -> p.custom?.state ?: p.main?.name?.let { "Jogando $it" } }
                sub?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            CountBadge(s.mentionCount(ch.id))
        }
        androidx.compose.material3.DropdownMenu(menu, { menu = false }) {
            androidx.compose.material3.DropdownMenuItem({ Text("Marcar como lida") }, { Client.markRead(ch.id); menu = false })
            if (ch.type == ChannelType.DM && other != null) androidx.compose.material3.DropdownMenuItem({ Text("Ver perfil") }, { app.show(Overlay.Profile(other.id, null)); menu = false })
            androidx.compose.material3.DropdownMenuItem({ Text("Notificações") }, { app.show(Overlay.Notifications(null, ch.id)); menu = false })
            androidx.compose.material3.DropdownMenuItem(
                { Text(if (ch.type == ChannelType.GROUP_DM) "Sair do grupo" else "Fechar conversa", color = MaterialTheme.colorScheme.error) },
                { menu = false; Client.act { Api.deleteChannel(ch.id); s.channels.remove(ch.id); if (app.channel == ch.id) app.openFriends() } },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Lista de canais de um servidor
// ---------------------------------------------------------------------------

fun channelIcon(c: Channel): ImageVector = when (c.type) {
    ChannelType.VOICE -> Icons.Default.VolumeUp
    ChannelType.STAGE -> Icons.Default.Podcasts
    ChannelType.ANNOUNCEMENT -> Icons.Default.Campaign
    ChannelType.FORUM -> Icons.Default.Forum
    ChannelType.MEDIA -> Icons.Default.PhotoLibrary
    ChannelType.DM, ChannelType.GROUP_DM -> Icons.AutoMirrored.Filled.Chat
    else -> if (c.isThread) Icons.Default.Forum else if (c.nsfw) Icons.Default.Warning else Icons.Outlined.Tag
}

@Composable
private fun ChannelList(app: AppState, guildId: Long) {
    val s = Client.store
    val g = s.guilds[guildId] ?: return
    val collapsed = remember(guildId) { mutableStateMapOf<Long, Boolean>() }
    val settings = s.guildSettings[guildId]
    val hideMuted = settings?.hideMutedChannels == true || Client.prefs.hideMuted
    val visible = s.channels.values.filter { it.guildId == guildId && (it.type == ChannelType.CATEGORY || s.can(guildId, it.id, Perm.VIEW_CHANNEL)) }
    val top = visible.filter { it.parentId == null && it.type != ChannelType.CATEGORY && !it.isThread }.sortedWith(compareBy({ ChannelType.isVoice(it.type) }, { it.position }, { it.id }))
    val cats = visible.filter { it.type == ChannelType.CATEGORY }.sortedWith(compareBy({ it.position }, { it.id }))
    val byParent = visible.filter { it.parentId != null && !it.isThread }.groupBy { it.parentId!! }
    val threads = visible.filter { it.isThread && !it.archived && (it.joined || app.channel == it.id) }.groupBy { it.parentId ?: 0 }
    val events = s.events[guildId].orEmpty().filter { it.status == 1 || it.status == 2 }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Box(Modifier.fillMaxWidth().combinedClickable(onClick = { app.show(Overlay.GuildMenu(guildId)) })) {
                val banner = g.bannerUrl(600)
                if (banner != null) {
                    AsyncImage(banner, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(120.dp))
                }
                Row(
                    Modifier.fillMaxWidth().then(if (banner != null) Modifier.padding(top = 84.dp) else Modifier.statusBarsPadding())
                        .background(if (banner != null) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f) else androidx.compose.ui.graphics.Color.Transparent)
                        .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(g.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (g.premiumTier > 0) Text("Nível ${g.premiumTier} · ${g.premiumCount} impulsos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                    IconButton(onClick = { app.push(Screen.Search(guildId, null)) }) { Icon(Icons.Default.Search, "Buscar") }
                    IconButton(onClick = { app.show(Overlay.GuildMenu(guildId)) }) { Icon(Icons.Default.MoreVert, "Opções do servidor") }
                }
            }
        }
        if (events.isNotEmpty() || s.events[guildId] != null) item {
            NavRow(Icons.Default.Event, if (events.isEmpty()) "Eventos" else "${events.size} evento(s)", 0, false) { app.push(Screen.Events(guildId)) }
        }
        items(top, key = { it.id }) { ChannelRow(app, it, threads[it.id].orEmpty(), hideMuted) }
        cats.forEach { cat ->
            val children = byParent[cat.id].orEmpty().sortedWith(compareBy({ ChannelType.isVoice(it.type) }, { it.position }, { it.id }))
            if (children.isEmpty() && !s.can(guildId, null, Perm.MANAGE_CHANNELS)) return@forEach
            val isCollapsed = collapsed[cat.id] ?: (settings?.channels?.get(cat.id)?.collapsed == true)
            item(key = cat.id) {
                Row(
                    Modifier.fillMaxWidth().combinedClickable(onClick = { collapsed[cat.id] = !isCollapsed }, onLongClick = { app.show(Overlay.ChannelMenu(cat.id)) })
                        .padding(start = 8.dp, top = 16.dp, bottom = 4.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (isCollapsed) Icons.Default.KeyboardArrowRight else Icons.Default.KeyboardArrowDown, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(cat.name.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (s.can(guildId, cat.id, Perm.MANAGE_CHANNELS)) Icon(Icons.Default.Add, "Criar canal", Modifier.size(18.dp).combinedClickable(onClick = { app.show(Overlay.CreateChannel(guildId, cat.id)) }), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val shownChildren = if (isCollapsed) children.filter { app.channel == it.id || s.mentionCount(it.id) > 0 || (s.isUnread(it) && !s.isMuted(it)) } else children
            items(shownChildren, key = { it.id }) { ChannelRow(app, it, threads[it.id].orEmpty(), hideMuted) }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun ChannelRow(app: AppState, c: Channel, threads: List<Channel>, hideMuted: Boolean) {
    val s = Client.store
    val muted = s.isMuted(c)
    if (hideMuted && muted && app.channel != c.id && s.mentionCount(c.id) == 0) return
    val selected = app.channel == c.id
    val mentions = s.mentionCount(c.id)
    val voice = ChannelType.isVoice(c.type)
    val unread = !voice && s.isUnread(c) && !muted
    val call = rememberCallAction()
    Column {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp).clip(RoundedCornerShape(12.dp))
                .combinedClickable(onClick = {
                    if (!voice) app.openChannel(c.id)
                    else if (Calls.channelId == c.id) app.push(Screen.Call)
                    else call { Calls.join(c.guildId, c.id); app.push(Screen.Call) }
                }, onLongClick = { app.show(Overlay.ChannelMenu(c.id)) }),
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    Icon(channelIcon(c), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (c.overwrites.any { it.id == c.guildId && it.deny and Perm.VIEW_CHANNEL != 0L }) Icon(Icons.Default.Lock, null, Modifier.size(10.dp).align(Alignment.BottomEnd), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    c.name, Modifier.weight(1f).padding(start = 10.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    fontWeight = if (unread || mentions > 0) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        selected || unread || mentions > 0 -> MaterialTheme.colorScheme.onSurface
                        muted -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                if (c.status != null && voice) Text(c.status, style = MaterialTheme.typography.labelSmall, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 4.dp))
                CountBadge(mentions)
            }
        }
        if (voice) {
            val people = s.voiceStates.values.filter { it.channelId == c.id }
            people.forEach { vs ->
                Row(Modifier.fillMaxWidth().padding(start = 44.dp, top = 2.dp, bottom = 2.dp, end = 12.dp).combinedClickable(onClick = { app.show(Overlay.Profile(vs.userId, c.guildId)) }), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(s.users[vs.userId], 22.dp)
                    Text(s.displayName(vs.userId, c.guildId), Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    if (vs.video) Icon(Icons.Default.Videocam, null, Modifier.size(14.dp))
                    if (vs.stream) Pill("AO VIVO", MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError)
                    Icon(if (vs.mute) Icons.Default.MicOff else Icons.Default.Mic, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            s.stageTopics[c.id]?.let { Text("🎙 $it", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 44.dp), color = MaterialTheme.colorScheme.tertiary) }
        }
        threads.forEach { t ->
            val tsel = app.channel == t.id
            Row(
                Modifier.fillMaxWidth().padding(start = 30.dp, end = 8.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (tsel) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                    .combinedClickable(onClick = { app.openChannel(t.id) }, onLongClick = { app.show(Overlay.ChannelMenu(t.id)) })
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("└ ", color = MaterialTheme.colorScheme.outline)
                Text(t.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (s.isUnread(t)) FontWeight.Bold else FontWeight.Normal)
                CountBadge(s.mentionCount(t.id))
            }
        }
    }
}

@Suppress("unused")
private val TagIcon = Icons.Default.Tag
@Suppress("unused")
private val SettingsIcon = Icons.Default.Settings
