package app.metrocord.ui

import android.Manifest
import android.os.Build
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.metrocord.BuildConfig
import app.metrocord.Client
import app.metrocord.net.Api
import app.metrocord.net.Rest
import app.metrocord.net.json
import app.metrocord.net.map
import app.metrocord.notify.GatewayService
import org.json.JSONObject

private enum class Page(val title: String, val icon: ImageVector) {
    ACCOUNT("Minha conta", Icons.Default.AccountCircle),
    PROFILE("Perfil", Icons.Default.Person),
    PRIVACY("Privacidade e segurança", Icons.Default.Shield),
    SESSIONS("Dispositivos", Icons.Default.Devices),
    CONNECTIONS("Conexões", Icons.Default.Link),
    APPS("Aplicativos autorizados", Icons.Default.Apps),
    NITRO("Nitro, impulsos e presentes", Icons.Default.RocketLaunch),
    STANDING("Situação da conta", Icons.Default.VerifiedUser),
    FRIEND_INVITES("Links de amizade", Icons.Default.PersonAdd),
    EMAILS("E-mails", Icons.Default.Email),
    APPEARANCE("Aparência", Icons.Default.Brush),
    NOTIFICATIONS("Notificações", Icons.Default.Notifications),
    ADVANCED("Avançado", Icons.Default.Code),
    ABOUT("Sobre", Icons.Default.Info),
}

@Composable
fun SettingsScreen(app: AppState) {
    var page by remember { mutableStateOf<Page?>(null) }
    val p = page
    if (p != null) {
        androidx.activity.compose.BackHandler { page = null }
        SubScreen(p.title, { page = null }) { pad ->
            Column(Modifier.padding(pad)) {
                when (p) {
                    Page.ACCOUNT -> AccountPage(app)
                    Page.PROFILE -> ProfilePage()
                    Page.PRIVACY -> PrivacyPage()
                    Page.SESSIONS -> SessionsPage()
                    Page.CONNECTIONS -> ConnectionsPage()
                    Page.APPS -> AuthorizedAppsPage()
                    Page.NITRO -> NitroPage()
                    Page.STANDING -> StandingPage()
                    Page.FRIEND_INVITES -> FriendInvitesPage()
                    Page.EMAILS -> EmailSettingsPage()
                    Page.APPEARANCE -> AppearancePage()
                    Page.NOTIFICATIONS -> NotificationsPage()
                    Page.ADVANCED -> AdvancedPage(app)
                    Page.ABOUT -> AboutPage()
                }
            }
        }
        return
    }
    val s = Client.store
    var logout by remember { mutableStateOf(false) }
    SubScreen("Configurações", { app.pop() }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            item {
                Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(12.dp).clickable { app.show(Overlay.Status) }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(s.me, 56.dp, s.presences[s.me?.id ?: 0], showStatus = true)
                        Column(Modifier.padding(start = 14.dp)) {
                            Text(s.me?.displayName ?: "", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(s.me?.username ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(statusLabel(s.status) + (s.customStatus?.let { " · $it" } ?: ""), style = MaterialTheme.typography.labelMedium, color = statusColor(s.status))
                        }
                    }
                }
            }
            items(Page.entries) { pg ->
                ListItem(headlineContent = { Text(pg.title) }, leadingContent = { Icon(pg.icon, null) }, modifier = Modifier.clickable { page = pg })
            }
            item { HorizontalDivider() }
            item { MenuItem(Icons.AutoMirrored.Filled.Logout, "Sair", true) { logout = true } }
        }
    }
    if (logout) ConfirmDialog("Sair", "Deseja sair da sua conta neste aparelho?", "Sair", true, { logout = false }) { Client.logout() }
}

@Composable
private fun SwitchRow(title: String, subtitle: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = subtitle?.let { { Text(it) } },
        trailingContent = { Switch(checked, onChange) },
        modifier = Modifier.clickable { onChange(!checked) },
    )
}

// ---------------------------------------------------------------------------

@Composable
private fun AccountPage(app: AppState) {
    val s = Client.store
    val me = s.me ?: return
    val ctx = LocalContext.current
    var edit by remember { mutableStateOf<String?>(null) }
    var pwPrompt by remember { mutableStateOf<String?>(null) }
    var newValue by remember { mutableStateOf("") }
    var danger by remember { mutableStateOf<String?>(null) }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        Client.act("Avatar atualizado") {
            val data = Client.io { imageDataUri(ctx, uri) }
            s.putUser(Api.modifyMe(json("avatar" to data)))
            s.me = s.users[me.id]
        }
    }
    LazyColumn {
        item {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(me, 72.dp)
                Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Trocar avatar") }
                    if (me.avatar != null) TextButton(onClick = { Client.act("Avatar removido") { s.putUser(Api.modifyMe(json("avatar" to null))); s.me = s.users[me.id] } }) { Text("Remover avatar") }
                }
            }
        }
        item { ListItem(headlineContent = { Text("Nome exibido") }, supportingContent = { Text(me.globalName ?: "—") }, modifier = Modifier.clickable { edit = "global_name" }) }
        item { ListItem(headlineContent = { Text("Nome de usuário") }, supportingContent = { Text(me.username) }, modifier = Modifier.clickable { newValue = me.username; edit = "username" }) }
        item { ListItem(headlineContent = { Text("E-mail") }, supportingContent = { Text(me.email?.let { e -> e.take(2) + "•••" + e.substringAfter('@').let { "@$it" } } ?: "—") }, modifier = Modifier.clickable { edit = "email" }) }
        item { PhoneRow() }
        item { ListItem(headlineContent = { Text("Autenticação em dois fatores") }, supportingContent = { Text(if (me.mfaEnabled) "Ativada" else "Desativada") }, leadingContent = { Icon(Icons.Default.Lock, null) }, modifier = Modifier.clickable { app.push(Screen.TwoFactor) }) }
        item { ListItem(headlineContent = { Text("Senha") }, supportingContent = { Text("Alterar senha") }, modifier = Modifier.clickable { edit = "password" }) }
        item { SectionLabel("HypeSquad") }
        item {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1 to "Bravery", 2 to "Brilliance", 3 to "Balance").forEach { (h, n) -> FilledTonalButton(onClick = { Client.act("Casa alterada para $n") { Api.hypesquad(h) } }) { Text(n) } }
                TextButton(onClick = { Client.act("Você saiu do HypeSquad") { Api.hypesquad(null) } }) { Text("Sair") }
            }
        }
        item { SectionLabel("Zona de perigo") }
        item { MenuItem(Icons.Default.Lock, "Desativar conta", true) { danger = "disable" } }
        item { MenuItem(Icons.Default.Lock, "Excluir conta", true) { danger = "delete" } }
    }
    when (edit) {
        "global_name" -> InputDialog("Nome exibido", "Nome exibido", me.globalName ?: "", onDismiss = { edit = null }) { v ->
            Client.act("Nome alterado") { s.putUser(Api.modifyMe(json("global_name" to v.ifBlank { null }))); s.me = s.users[me.id] }
        }
        "username" -> InputDialog("Novo nome de usuário", "Nome de usuário", me.username, "Continuar", onDismiss = { edit = null }) { v -> newValue = v; pwPrompt = "username" }
        "email" -> InputDialog("Novo e-mail", "E-mail", me.email ?: "", "Continuar", onDismiss = { edit = null }) { v -> newValue = v; pwPrompt = "email" }
        "password" -> InputDialog("Nova senha", "Nova senha", password = true, confirm = "Continuar", onDismiss = { edit = null }) { v -> newValue = v; pwPrompt = "new_password" }
    }
    pwPrompt?.let { field ->
        InputDialog("Confirme com sua senha", "Senha atual", password = true, confirm = "Salvar", onDismiss = { pwPrompt = null; edit = null }) { pw ->
            Client.act("Conta atualizada") {
                val r = Api.modifyMe(json(field to newValue, "password" to pw))
                r.optString("token").takeIf { it.isNotBlank() }?.let { t -> Client.loginWith(t) }
                s.putUser(r); s.me = s.users[me.id]
            }
        }
    }
    danger?.let { d ->
        InputDialog(if (d == "delete") "Excluir conta" else "Desativar conta", "Senha", password = true, confirm = if (d == "delete") "Excluir" else "Desativar",
            supporting = if (d == "delete") "Sua conta será excluída após 14 dias." else "Você pode reativar entrando de novo.", onDismiss = { danger = null }) { pw ->
            Client.act { if (d == "delete") Api.deleteAccount(pw) else Api.disableAccount(pw); Client.logout(remote = false) }
        }
    }
}

fun imageDataUri(ctx: android.content.Context, uri: android.net.Uri): String {
    val mime = ctx.contentResolver.getType(uri) ?: "image/png"
    val bytes = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
    return "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
}

@Composable
private fun ProfilePage() {
    val s = Client.store
    val me = s.me ?: return
    var bio by remember { mutableStateOf("") }
    var pronouns by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        runCatching { Api.profile(me.id) }.onSuccess { o ->
            val up = o.optJSONObject("user_profile")
            bio = up?.optString("bio").orEmpty(); pronouns = up?.optString("pronouns").orEmpty()
        }
        loaded = true
    }
    if (!loaded) { Loading(); return }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(pronouns, { pronouns = it.take(40) }, label = { Text("Pronomes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(bio, { bio = it.take(190) }, label = { Text("Sobre mim") }, supportingText = { Text("${bio.length}/190 · aceita markdown") }, minLines = 4, modifier = Modifier.fillMaxWidth())
        FilledTonalButton(onClick = { Client.act("Perfil salvo") { Api.modifyProfile(json("bio" to bio, "pronouns" to pronouns)) } }) { Text("Salvar perfil") }
        HorizontalDivider()
        Text("Tag de servidor", style = MaterialTheme.typography.titleMedium)
        Text("Mostra a tag de um servidor ao lado do seu nome.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = { Client.act("Tag removida") { Api.setGuildIdentity(null, false) } }) { Text("Remover tag de servidor") }
    }
}

@Composable
private fun PrivacyPage() {
    val s = Client.store
    val st = s.settings
    fun set(k: String, v: Any?) = Client.act { Api.modifySettings(JSONObject().put(k, v ?: JSONObject.NULL)); s.applySettings(JSONObject().put(k, v ?: JSONObject.NULL)) }
    val friendSrc = st.optJSONObject("friend_source_flags") ?: JSONObject().put("all", true)
    LazyColumn {
        item { SectionLabel("Mensagens diretas") }
        item { SwitchRow("Permitir DMs de membros dos servidores", "Vale para servidores em que você entrar", !st.optBoolean("default_guilds_restricted"), { set("default_guilds_restricted", !it) }) }
        item { SwitchRow("Pedidos de mensagem", "Filtrar DMs de pessoas que não são suas amigas", st.optBoolean("message_request_restricted_default", false).not().not(), { set("message_request_restricted_default", it) }) }
        item { SectionLabel("Filtro de conteúdo explícito") }
        listOf(0 to "Não filtrar", 1 to "Filtrar de quem não é amigo", 2 to "Filtrar tudo").forEach { (v, l) ->
            item { ListItem(headlineContent = { Text(l) }, trailingContent = { androidx.compose.material3.RadioButton(st.optInt("explicit_content_filter", 1) == v, null) }, modifier = Modifier.clickable { set("explicit_content_filter", v) }) }
        }
        item { SectionLabel("Quem pode te adicionar") }
        item { SwitchRow("Todos", null, friendSrc.optBoolean("all"), { set("friend_source_flags", if (it) json("all" to true) else json("mutual_friends" to true, "mutual_guilds" to true)) }) }
        item { SwitchRow("Amigos de amigos", null, friendSrc.optBoolean("all") || friendSrc.optBoolean("mutual_friends"), { set("friend_source_flags", JSONObject(friendSrc.toString()).put("all", false).put("mutual_friends", it)) }) }
        item { SwitchRow("Membros do mesmo servidor", null, friendSrc.optBoolean("all") || friendSrc.optBoolean("mutual_guilds"), { set("friend_source_flags", JSONObject(friendSrc.toString()).put("all", false).put("mutual_guilds", it)) }) }
        item { SectionLabel("Atividade") }
        item { SwitchRow("Mostrar atividade atual", "Exibir jogos e status para outras pessoas", st.optBoolean("show_current_game", true), { set("show_current_game", it) }) }
        item { SectionLabel("Uso de dados") }
        item {
            var consent by remember { mutableStateOf<JSONObject?>(null) }
            LaunchedEffect(Unit) { consent = runCatching { Api.consent() }.getOrNull() }
            Column {
                listOf("usage_statistics" to "Usar dados para melhorar o Discord", "personalization" to "Usar dados para personalizar a experiência").forEach { (k, l) ->
                    val granted = consent?.optJSONObject(k)?.optBoolean("consented") == true
                    SwitchRow(l, null, granted, { v -> Client.act { Api.modifyConsent(if (v) listOf(k) else emptyList(), if (v) emptyList() else listOf(k)); consent = Api.consent() } })
                }
            }
        }
        item { DataAndFamilySection() }
    }
}

@Composable
private fun SessionsPage() {
    val list = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(true) }
    suspend fun load() { list.clear(); runCatching { Api.sessions() }.onSuccess { r -> list.addAll(r.optJSONArray("user_sessions").map { it }) }.onFailure { Client.toast(Client.errorText(it)) }; loading = false }
    LaunchedEffect(Unit) { load() }
    LazyColumn {
        if (loading) item { Loading() }
        item {
            if (list.size > 1) TextButton(onClick = {
                Client.act("Outras sessões encerradas") { Api.logoutSessions(list.drop(1).map { it.optString("id_hash") }); load() }
            }, modifier = Modifier.padding(horizontal = 8.dp)) { Text("Sair de todos os outros dispositivos", color = MaterialTheme.colorScheme.error) }
        }
        items(list) { s ->
            val c = s.optJSONObject("client_info") ?: JSONObject()
            ListItem(
                headlineContent = { Text(listOf(c.optString("os"), c.optString("platform")).filter { it.isNotBlank() && it != "null" }.joinToString(" · ").ifBlank { "Dispositivo" }) },
                supportingContent = { Text(listOf(c.optString("location"), s.optString("approx_last_used_time").take(10)).filter { it.isNotBlank() && it != "null" }.joinToString(" · ")) },
                leadingContent = { Icon(Icons.Default.Devices, null) },
                trailingContent = { TextButton(onClick = { Client.act("Sessão encerrada") { Api.logoutSessions(listOf(s.optString("id_hash"))); load() } }) { Text("Sair") } },
            )
        }
    }
}

@Composable
private fun ConnectionsPage() {
    val list = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(true) }
    suspend fun load() { list.clear(); runCatching { Api.connections() }.onSuccess { a -> list.addAll(a.map { it }) }; loading = false }
    LaunchedEffect(Unit) { load() }
    LazyColumn {
        if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhuma conta conectada. Conexões novas precisam ser feitas pelo app oficial ou navegador.") }
        items(list) { c ->
            val type = c.optString("type"); val id = c.optString("id")
            Column(Modifier.padding(vertical = 4.dp)) {
                ListItem(
                    headlineContent = { Text(c.optString("name")) },
                    supportingContent = { Text(type.replaceFirstChar { it.uppercase() } + if (c.optBoolean("verified")) " · verificada" else "") },
                    trailingContent = { TextButton(onClick = { Client.act("Conexão removida") { Api.deleteConnection(type, id); load() } }) { Text("Remover", color = MaterialTheme.colorScheme.error) } },
                )
                SwitchRow("Mostrar no perfil", null, c.optInt("visibility") == 1, { v -> Client.act { Api.modifyConnection(type, id, json("visibility" to if (v) 1 else 0)); load() } })
            }
        }
    }
}

@Composable
private fun AppearancePage() {
    val p = Client.prefs
    LazyColumn {
        item { SectionLabel("Tema") }
        item {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                listOf(0 to "Sistema", 1 to "Claro", 2 to "Escuro").forEach { (v, l) ->
                    ToggleButton(p.theme == v, { p.theme = v }, modifier = Modifier.weight(1f)) { Text(l) }
                }
            }
        }
        item { SwitchRow("AMOLED (preto puro)", "No tema escuro", p.amoled, { p.amoled = it }) }
        if (Build.VERSION.SDK_INT >= 31) item { SwitchRow("Cores dinâmicas (Material You)", "Usa as cores do papel de parede", p.dynamicColor, { p.dynamicColor = it }) }
        item { SectionLabel("Mensagens") }
        item { SwitchRow("Modo compacto", "Sem avatares, com horário ao lado do nome", p.compact, { p.compact = it }) }
        item { SwitchRow("Mostrar embeds e prévias de links", null, p.showEmbeds, { p.showEmbeds = it }) }
        item { SwitchRow("Mostrar imagens e vídeos", "Desligar economiza dados", p.showImages, { p.showImages = it }) }
        item { SwitchRow("Animar GIFs e emojis", "Desligar deixa o app mais leve", p.animate, { p.animate = it }) }
        item {
            Column(Modifier.padding(16.dp)) {
                Text("Tamanho do texto: ${(p.fontScale * 100).toInt()}%")
                Slider(p.fontScale, { p.fontScale = (it * 20).toInt() / 20f }, valueRange = 0.8f..1.4f, steps = 11)
            }
        }
        item { SectionLabel("Canais") }
        item { SwitchRow("Ocultar canais silenciados", "Em todos os servidores", p.hideMuted, { p.hideMuted = it }) }
        item { SectionLabel("Teclado") }
        item { SwitchRow("Enter envia a mensagem", null, p.enterSends, { p.enterSends = it }) }
        item { SwitchRow("Mostrar que estou digitando", null, p.sendTyping, { p.sendTyping = it }) }
    }
}

@Composable
private fun NotificationsPage() {
    val p = Client.prefs
    val ctx = LocalContext.current
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LazyColumn {
        item { SwitchRow("Notificações de mensagens", "Menções e DMs enquanto o app está conectado", p.notifications, { p.notifications = it; if (it && Build.VERSION.SDK_INT >= 33) perm.launch(Manifest.permission.POST_NOTIFICATIONS) }) }
        item {
            SwitchRow(
                "Manter conectado em segundo plano",
                "Usa um serviço em primeiro plano para receber notificações com o app fechado (gasta mais bateria)",
                p.keepAlive,
                { p.keepAlive = it; if (it) GatewayService.start(ctx) else GatewayService.stop(ctx) },
            )
        }
        item {
            Text(
                "O Discord só envia notificações push para o app oficial. Sem a opção acima, as notificações chegam apenas enquanto o Metrocord está aberto ou em memória.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp),
            )
        }
        item {
            val st = Client.store.settings
            SwitchRow("Notificações por e-mail para DMs perdidas", null, st.optBoolean("notifications_email_enabled", false)) { }
        }
    }
}

@Composable
private fun AdvancedPage(app: AppState) {
    val p = Client.prefs
    val ctx = LocalContext.current
    var build by remember { mutableStateOf(false) }
    LazyColumn {
        item {
            ListItem(
                headlineContent = { Text("Depuração e logs") }, supportingContent = { Text("Requisições, eventos do Gateway, erros e estado interno") },
                leadingContent = { Icon(Icons.Default.BugReport, null) }, modifier = Modifier.clickable { app.push(Screen.Logs) },
            )
        }
        item {
            ListItem(
                headlineContent = { Text("Explorador da API") }, supportingContent = { Text("Todos os endpoints do discord.food, com parâmetros e resposta") },
                leadingContent = { Icon(Icons.Default.Api, null) }, modifier = Modifier.clickable { app.push(Screen.ApiExplorer) },
            )
        }
        item { SwitchRow("Modo desenvolvedor", "Mostra opções para copiar IDs", p.devMode, { p.devMode = it }) }
        item { ListItem(headlineContent = { Text("Número de build do cliente") }, supportingContent = { Text(Rest.buildNumber.toString()) }, modifier = Modifier.clickable { build = true }) }
        item { ListItem(headlineContent = { Text("Reconectar ao Gateway") }, supportingContent = { Text(Client.connection.name) }, modifier = Modifier.clickable { Client.reconnect() }) }
        item {
            ListItem(headlineContent = { Text("Limpar cache de imagens") }, modifier = Modifier.clickable {
                Client.act("Cache limpo") { Client.io { ctx.cacheDir.resolve("img").deleteRecursively(); ctx.cacheDir.resolve("http").deleteRecursively() } }
            })
        }
        item { ListItem(headlineContent = { Text("Copiar meu token") }, supportingContent = { Text("Nunca compartilhe com ninguém") }, modifier = Modifier.clickable { Client.token?.let { copy(ctx, it, "Token copiado") } }) }
    }
    if (build) InputDialog("Número de build", "client_build_number", Rest.buildNumber.toString(), number = true, onDismiss = { build = false }) { v -> v.toIntOrNull()?.let { Client.setBuildNumber(it) } }
}

@Composable
private fun AboutPage() {
    val ctx = LocalContext.current
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Metrocord ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Cliente de Discord leve, não oficial, feito em Kotlin com Jetpack Compose e Material 3 Expressive.")
        Text(
            "Usar clientes de terceiros vai contra os Termos de Serviço do Discord e pode levar à suspensão da conta. Use por sua conta e risco.",
            color = MaterialTheme.colorScheme.error,
        )
        Text("Endpoints baseados na documentação não oficial Discord Userdoccers (docs.discord.food).", color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = { openUrl(ctx, "https://docs.discord.food") }) { Text("docs.discord.food") }
        Spacer(Modifier.height(8.dp))
        Text("Dados de emoji: gemoji (MIT). Ícones: Material Icons (Apache 2.0).", style = MaterialTheme.typography.bodySmall)
    }
}
