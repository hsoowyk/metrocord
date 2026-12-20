package app.metrocord.ui

import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.metrocord.Client
import app.metrocord.data.Message
import app.metrocord.data.Relationship
import app.metrocord.net.Api
import app.metrocord.net.map
import app.metrocord.Log
import coil3.compose.AsyncImage

/** Tela inicial do celular: abas embaixo, como no app do Discord. */
@Composable
fun HomeTabs(app: AppState, snackbar: SnackbarHostState) {
    val s = Client.store
    val guildBadge = s.guilds.keys.sumOf { s.guildMentions(it) }
    val dmBadge = s.dmUnreadCount()
    val notifBadge = s.relationships.values.count { it.type == Relationship.INCOMING }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                TabItem(app, 0, "Servidores", Icons.Filled.Home, Icons.Outlined.Home, guildBadge)
                TabItem(app, 1, "Mensagens", Icons.AutoMirrored.Filled.Chat, Icons.Outlined.ChatBubbleOutline, dmBadge)
                TabItem(app, 2, "Notificações", Icons.Filled.Notifications, Icons.Outlined.Notifications, notifBadge)
                NavigationBarItem(
                    selected = app.tab == 3, onClick = { app.tab = 3 },
                    icon = { Avatar(s.me, 26.dp, s.presences[s.me?.id ?: 0L], showStatus = true) },
                    label = { Text("Você") },
                )
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
            when (app.tab) {
                0 -> Sidebar(app, Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)))
                1 -> DmList(app)
                2 -> NotificationsTab(app)
                else -> YouTab(app)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabItem(app: AppState, index: Int, label: String, selected: ImageVector, unselected: ImageVector, badge: Int) {
    NavigationBarItem(
        selected = app.tab == index,
        onClick = { if (app.tab == index && index == 0) app.selectGuild(null) else app.tab = index },
        icon = {
            Box {
                Icon(if (app.tab == index) selected else unselected, label)
                if (badge > 0) CountBadge(badge, Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-6).dp))
            }
        },
        label = { Text(label, maxLines = 1) },
    )
}

// ---------------------------------------------------------------------------
// Notificações: pedidos de amizade, pedidos de mensagem e menções recentes
// ---------------------------------------------------------------------------

@Composable
fun NotificationsTab(app: AppState) {
    val s = Client.store
    val mentions = remember { mutableStateListOf<Message>() }
    var loading by remember { mutableStateOf(true) }
    var everyone by remember { mutableStateOf(true) }
    LaunchedEffect(everyone, s.readyVersion) {
        loading = true
        runCatching { Api.mentions(null, null, everyone, true) }
            .onSuccess { a -> mentions.clear(); mentions.addAll(a.map { Message.parse(it, s::userFrom) }) }
            .onFailure { Log.w("notif", "menções: ${it.message}") }
        loading = false
    }
    val incoming = s.relationships.values.filter { it.type == Relationship.INCOMING }.sortedByDescending { it.since }
    val requests = s.channels.values.count { it.isMessageRequest }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { Text("Notificações", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp)) }
        if (incoming.isNotEmpty()) {
            item { SectionLabel("Pedidos de amizade — ${incoming.size}") }
            items(incoming, key = { "r${it.id}" }) { r ->
                val u = s.users[r.id]
                ListItem(
                    headlineContent = { Text(u?.displayName ?: r.id.toString(), fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text("${u?.username ?: ""} · quer ser seu amigo · ${relative(r.since)}") },
                    leadingContent = { Avatar(u, 44.dp) },
                    trailingContent = {
                        Row {
                            FilledTonalIconButton(onClick = { Client.act("Pedido aceito") { Api.addFriend(r.id) } }) { Icon(Icons.Default.Check, "Aceitar") }
                            IconButton(onClick = { Client.act("Pedido ignorado") { Api.removeRelationship(r.id) } }) { Icon(Icons.Default.Close, "Ignorar") }
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.clickable { app.show(Overlay.Profile(r.id, null)) },
                )
            }
        }
        if (requests > 0) item {
            ListItem(
                headlineContent = { Text("Pedidos de mensagem") }, supportingContent = { Text("$requests conversa(s) aguardando") },
                leadingContent = { Icon(Icons.Default.MarkEmailUnread, null) },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.clickable { app.push(Screen.MessageRequests) },
            )
        }
        item {
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Menções recentes", Modifier.weight(1f))
                FilterChip(everyone, { everyone = !everyone }, { Text("@everyone") })
            }
        }
        if (loading && mentions.isEmpty()) item { Loading() }
        else if (mentions.isEmpty()) item { Empty("Nada por aqui. Quando alguém te mencionar, aparece aqui.") }
        items(mentions, key = { "m${it.id}" }) { m ->
            MessageCard(app, m, channelLabel(m.channelId), trailing = {
                IconButton(onClick = { Client.act { Api.deleteMention(m.id); mentions.remove(m) } }) { Icon(Icons.Default.Close, "Remover") }
            })
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

// ---------------------------------------------------------------------------
// Você: perfil, status e atalhos
// ---------------------------------------------------------------------------

@Composable
fun YouTab(app: AppState) {
    val s = Client.store
    val me = s.me ?: return
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Box(Modifier.fillMaxWidth().height(150.dp)) {
                val banner = me.bannerUrl()
                if (banner != null) AsyncImage(banner, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Box(Modifier.fillMaxSize().background(me.accentColor?.toColor() ?: MaterialTheme.colorScheme.primaryContainer))
                Row(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp)) {
                    FilledTonalIconButton(onClick = { app.push(Screen.Settings) }) { Icon(Icons.Default.Settings, "Configurações") }
                }
                Box(Modifier.align(Alignment.BottomStart).offset(x = 16.dp, y = 44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(5.dp)) {
                    Avatar(me, 92.dp, s.presences[me.id], showStatus = true, modifier = Modifier.clickable { app.show(Overlay.Status) })
                }
            }
        }
        item {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 52.dp)) {
                Text(me.displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(me.username, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.padding(top = 12.dp).fillMaxWidth().clickable { app.show(Overlay.Status) },
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(statusColor(s.status)))
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(statusLabel(s.status), fontWeight = FontWeight.SemiBold)
                            Text(s.customStatus ?: "Definir status personalizado", color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { app.show(Overlay.Profile(me.id, null)) }, modifier = Modifier.weight(1f)) { Text("Ver perfil") }
                    FilledTonalButton(onClick = { app.push(Screen.Settings) }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Edit, null, Modifier.size(18.dp)); Text(" Editar perfil") }
                }
            }
        }
        item { HorizontalDivider(Modifier.padding(vertical = 12.dp)) }
        item { YouRow(Icons.Default.People, "Amigos") { app.openFriends() } }
        item { YouRow(Icons.Default.AlternateEmail, "Menções") { app.push(Screen.Mentions) } }
        item { YouRow(Icons.Default.Bookmark, "Mensagens salvas") { app.push(Screen.Saved) } }
        item { YouRow(Icons.Default.EmojiEvents, "Missões") { app.push(Screen.Quests) } }
        item { YouRow(Icons.Default.Apps, "Aplicativos e bots") { app.push(Screen.Apps(null)) } }
        item { YouRow(Icons.Default.Settings, "Configurações") { app.push(Screen.Settings) } }
        item { YouRow(Icons.Default.BugReport, "Depuração e logs") { app.push(Screen.Logs) } }
        item { YouRow(Icons.Default.QrCodeScanner, "Entrar em outro aparelho (QR code)") { app.show(Overlay.ScanQr) } }
        item { YouRow(Icons.Default.SwitchAccount, if (Client.accounts.size > 1) "Trocar de conta (${Client.accounts.size})" else "Trocar de conta") { app.show(Overlay.Accounts) } }
        item { YouRow(Icons.AutoMirrored.Filled.Logout, "Sair", danger = true) { Client.logout() } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun YouRow(icon: ImageVector, label: String, danger: Boolean = false, onClick: () -> Unit) {
    val color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    ListItem(
        headlineContent = { Text(label, color = color) }, leadingContent = { Icon(icon, null, tint = color) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.clickable(onClick = onClick),
    )
}
