package app.metrocord.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.metrocord.voice.Calls
import app.metrocord.Client
import app.metrocord.data.ChannelType
import app.metrocord.net.Gateway
import kotlinx.coroutines.launch
import app.metrocord.data.Perm

@Composable
fun HomeScreen(app: AppState) {
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { Client.toasts.collect { snackbar.showSnackbar(it) } }

    val top = app.stack.lastOrNull()
    BackHandler(enabled = app.overlay != null || top != null || (!wide && !app.drawerOpen) || (!wide && app.tab != 0)) {
        when {
            app.overlay == null && top == null && app.drawerOpen && app.tab != 0 -> app.tab = 0
            app.overlay != null -> app.dismiss()
            app.pop() -> {}
            else -> app.drawerOpen = true
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        if (wide) WideLayout(app, snackbar) else PhoneLayout(app, snackbar)
        AnimatedContent(
            targetState = top, label = "stack",
            transitionSpec = { (slideInHorizontally { it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { it / 4 } + fadeOut()) },
        ) { screen ->
            if (screen != null) Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) { StackScreen(app, screen) }
        }
        Overlays(app)
        CallPill(app, Modifier.align(Alignment.TopCenter))
        IncomingCallDialog(app)
    }
}

@Composable
private fun StackScreen(app: AppState, s: Screen) {
    when (s) {
        Screen.Settings -> SettingsScreen(app)
        is Screen.GuildSettings -> GuildSettingsScreen(app, s.guildId)
        is Screen.ChannelSettings -> ChannelSettingsScreen(app, s.channelId)
        is Screen.Search -> SearchScreen(app, s.guildId, s.channelId)
        is Screen.Pins -> PinsScreen(app, s.channelId)
        Screen.Mentions -> MentionsScreen(app)
        Screen.Saved -> SavedScreen(app)
        is Screen.Threads -> ThreadsScreen(app, s.channelId)
        is Screen.Members -> MembersScreen(app, s.guildId, s.channelId)
        is Screen.Events -> EventsScreen(app, s.guildId)
        Screen.Discover -> DiscoverScreen(app)
        Screen.MessageRequests -> MessageRequestsScreen(app)
        Screen.Logs -> LogsScreen(app)
        Screen.TwoFactor -> TwoFactorScreen(app)
        is Screen.Onboarding -> OnboardingScreen(app, s.guildId)
        Screen.Call -> CallScreen(app)
        Screen.ApiExplorer -> ApiExplorerScreen(app)
        Screen.Quests -> QuestsScreen(app)
        is Screen.Apps -> AppDirectoryScreen(app, s.guildId)
    }
}

@Composable
private fun PhoneLayout(app: AppState, snackbar: SnackbarHostState) {
    // Como no app do Discord: listas com abas embaixo; a conversa abre por cima, em tela cheia.
    val chatOpen = !app.drawerOpen && (app.channel != null || app.showFriends)
    AnimatedContent(
        targetState = chatOpen, label = "phone",
        transitionSpec = {
            if (targetState) (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
            else (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
        },
    ) { open ->
        if (open) SwipeBack(onBack = { app.drawerOpen = true }) {
            MainPane(app, snackbar, onMenu = { app.drawerOpen = true }, showMenu = true)
        } else HomeTabs(app, snackbar)
    }
}

/** Arrastar para a direita volta para a lista (o conteúdo acompanha o dedo). */
@Composable
private fun SwipeBack(onBack: () -> Unit, content: @Composable () -> Unit) {
    val offset = remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = rememberCoroutineScope()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val threshold = with(density) { 110.dp.toPx() }
    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { scope.launch { if (offset.value > threshold) { onBack(); offset.snapTo(0f) } else offset.animateTo(0f) } },
                    onDragCancel = { scope.launch { offset.animateTo(0f) } },
                ) { change, drag ->
                    val next = (offset.value + drag).coerceAtLeast(0f)
                    if (next > 0f || drag > 0f) { change.consume(); scope.launch { offset.snapTo(next) } }
                }
            }
            .graphicsLayer { translationX = offset.value },
    ) { content() }
}

@Composable
private fun WideLayout(app: AppState, snackbar: SnackbarHostState) {
    var members by remember { mutableStateOf(true) }
    Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical))) {
        Column(Modifier.width(340.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainer)) {
            Sidebar(app, Modifier.weight(1f))
            UserPanel(app)
        }
        Box(Modifier.weight(1f)) { MainPane(app, snackbar, onMenu = { members = !members }, showMenu = false, wideMembers = members) }
        val ch = app.channel?.let { Client.store.channels[it] }
        if (members && ch != null && !app.showFriends && (ch.guildId != null || ch.type == ChannelType.GROUP_DM)) {
            VerticalDivider()
            MemberList(app, ch.guildId, ch.id, Modifier.width(260.dp).fillMaxHeight())
        }
    }
}

@Composable
private fun MainPane(app: AppState, snackbar: SnackbarHostState, onMenu: () -> Unit, showMenu: Boolean, wideMembers: Boolean = false) {
    val s = Client.store
    val ch = app.channel?.let { s.channels[it] }
    var menu by remember { mutableStateOf(false) }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        // O compositor aplica navigationBars/ime por conta própria; aqui só as laterais.
        contentWindowInsets = if (showMenu) WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal) else WindowInsets(0),
        topBar = {
            Column {
                TopAppBar(
                    windowInsets = if (showMenu) TopAppBarDefaults.windowInsets else WindowInsets(0),
                    navigationIcon = {
                        if (showMenu) IconButton(onClick = onMenu) {
                            val badge = s.dmUnreadCount() + s.guilds.keys.sumOf { s.guildMentions(it) }
                            Box { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar"); if (badge > 0) CountBadge(badge, Modifier.align(Alignment.TopEnd)) }
                        }
                    },
                    title = {
                        when {
                            app.showFriends || ch == null -> Text("Amigos", fontWeight = FontWeight.Bold)
                            else -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable {
                                if (ch.guildId == null && ch.type == ChannelType.DM) ch.recipients.firstOrNull()?.let { app.show(Overlay.Profile(it, null)) }
                                else app.show(Overlay.ChannelMenu(ch.id))
                            }) {
                                if (ch.guildId != null) Icon(channelIcon(ch), null, Modifier.size(20.dp).padding(end = 4.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                else if (ch.type == ChannelType.DM) Avatar(s.users[ch.recipients.firstOrNull() ?: 0L], 28.dp, s.presences[ch.recipients.firstOrNull() ?: 0L], showStatus = true, modifier = Modifier.padding(end = 8.dp))
                                else GroupIcon(ch, 28.dp)
                                Column(Modifier.padding(start = 4.dp)) {
                                    Text(s.channelName(ch), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    val sub = ch.topic?.takeIf { it.isNotBlank() }?.let { plainPreview(it, ch.guildId) }
                                        ?: ch.parentId?.takeIf { ch.isThread }?.let { s.channels[it]?.name?.let { n -> "em #$n" } }
                                        ?: ch.guildId?.let { s.guilds[it]?.name }
                                    sub?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                }
                            }
                        }
                    },
                    actions = {
                        if (ch != null && !app.showFriends) {
                            if (ch.guildId != null && !ch.isThread && (ch.type == ChannelType.TEXT || ch.type == ChannelType.ANNOUNCEMENT))
                                IconButton(onClick = { app.push(Screen.Threads(ch.id)) }) { Icon(Icons.Default.Forum, "Threads") }
                            if (ch.guildId == null) {
                                val call = rememberCallAction()
                                IconButton(onClick = {
                                    if (Calls.channelId == ch.id) app.push(Screen.Call)
                                    else call { Calls.startDmCall(ch.id); app.push(Screen.Call) }
                                }) { Icon(Icons.Default.Call, "Ligar") }
                            }
                            IconButton(onClick = { app.push(Screen.Search(ch.guildId, if (ch.guildId == null) ch.id else null)) }) { Icon(Icons.Default.Search, "Buscar") }
                            if (showMenu || !wideMembers) IconButton(onClick = { if (showMenu) app.push(Screen.Members(ch.guildId, ch.id)) else onMenu() }) { Icon(Icons.Default.People, "Membros") }
                            else IconButton(onClick = onMenu) { Icon(Icons.Default.People, "Ocultar membros", tint = MaterialTheme.colorScheme.primary) }
                            Box {
                                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Mais") }
                                androidx.compose.material3.DropdownMenu(menu, { menu = false }) {
                                    @Composable fun item(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) =
                                        androidx.compose.material3.DropdownMenuItem(text = { Text(label) }, leadingIcon = { Icon(icon, null) }, onClick = { menu = false; onClick() })
                                    item("Mensagens fixadas", Icons.Default.PushPin) { app.push(Screen.Pins(ch.id)) }
                                    item("Menções", Icons.Default.AlternateEmail) { app.push(Screen.Mentions) }
                                    item("Notificações", Icons.Default.Tag) { app.show(Overlay.Notifications(ch.guildId, ch.id)) }
                                    if (ch.guildId != null && s.can(ch.guildId, ch.id, Perm.MANAGE_CHANNELS))
                                        item("Editar canal", Icons.Default.Settings) { app.push(Screen.ChannelSettings(ch.id)) }
                                    if (ch.type == ChannelType.GROUP_DM) item("Adicionar amigos", Icons.Default.People) { app.show(Overlay.NewGroup(ch.id)) }
                                    item("Mais opções", Icons.AutoMirrored.Filled.Chat) { app.show(Overlay.ChannelMenu(ch.id)) }
                                }
                            }
                        }
                    },
                )
                ConnectionBanner()
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when {
                Client.store.me == null -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
                    Loading(Modifier); Text("Conectando ao Discord…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                app.showFriends || ch == null -> FriendsScreen(app, Modifier.navigationBarsPadding())
                else -> ChatScreen(app, ch.id)
            }
        }
    }
}

@Composable
private fun ConnectionBanner() {
    val state = Client.connection
    AnimatedVisibility(state != Gateway.State.CONNECTED) {
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer)) {
            if (state == Gateway.State.CONNECTING) LinearWavyProgressIndicator(Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when (state) {
                        Gateway.State.CONNECTING -> "Conectando…"
                        Gateway.State.AUTH_FAILED -> "Falha na autenticação"
                        else -> Client.connectionError ?: "Desconectado"
                    },
                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                if (state != Gateway.State.CONNECTING) TextButton(onClick = { Client.reconnect() }) { Text("Reconectar") }
            }
        }
    }
}

@Composable
private fun UserPanel(app: AppState) {
    val s = Client.store
    val me = s.me ?: return
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable { app.show(Overlay.Status) }, verticalAlignment = Alignment.CenterVertically) {
                Avatar(me, 40.dp, s.presences[me.id], showStatus = true)
                Column(Modifier.padding(start = 10.dp)) {
                    Text(me.displayName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.customStatus ?: statusLabel(s.status), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = { app.show(Overlay.Profile(me.id, null)) }) { Icon(Icons.Default.AlternateEmail, "Meu perfil") }
            IconButton(onClick = { app.push(Screen.Settings) }) { Icon(Icons.Default.Settings, "Configurações") }
        }
    }
}
