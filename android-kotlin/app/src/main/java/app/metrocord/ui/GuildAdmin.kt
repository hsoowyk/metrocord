package app.metrocord.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.metrocord.Client
import app.metrocord.data.Channel
import app.metrocord.data.ChannelType
import app.metrocord.data.Emoji
import app.metrocord.data.Guild
import app.metrocord.data.Member
import app.metrocord.data.Perm
import app.metrocord.data.Role
import app.metrocord.data.Sticker
import app.metrocord.data.User
import app.metrocord.data.snowflakeTime
import app.metrocord.net.Api
import app.metrocord.net.id
import app.metrocord.net.json
import app.metrocord.net.map
import app.metrocord.net.str
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import org.json.JSONObject

private enum class GPage(val title: String, val icon: ImageVector, val perm: Long) {
    OVERVIEW("Visão geral", Icons.Default.Info, Perm.MANAGE_GUILD),
    ROLES("Cargos", Icons.Default.Badge, Perm.MANAGE_ROLES),
    MEMBERS("Membros", Icons.Default.People, Perm.KICK or 0),
    BANS("Banimentos", Icons.Default.Gavel, Perm.BAN),
    INVITES("Convites", Icons.Default.Link, Perm.MANAGE_GUILD),
    EMOJIS("Emojis", Icons.Default.EmojiEmotions, Perm.MANAGE_EXPRESSIONS),
    STICKERS("Figurinhas", Icons.Default.Sell, Perm.MANAGE_EXPRESSIONS),
    WEBHOOKS("Webhooks", Icons.Default.Webhook, Perm.MANAGE_WEBHOOKS),
    INTEGRATIONS("Integrações", Icons.Default.Extension, Perm.MANAGE_GUILD),
    AUTOMOD("AutoMod", Icons.Default.Security, Perm.MANAGE_GUILD),
    AUDIT("Registro de auditoria", Icons.Default.History, Perm.VIEW_AUDIT_LOG),
    PRUNE("Remover inativos", Icons.Default.ContentCut, Perm.KICK),
    TEMPLATES("Modelo do servidor", Icons.Default.ContentCopy, Perm.MANAGE_GUILD),
    JOIN_REQUESTS("Solicitações de entrada", Icons.Default.HowToReg, Perm.KICK),
    COMMUNITY("Segurança, link, widget e boas-vindas", Icons.Default.Public, Perm.MANAGE_GUILD),
    SOUNDBOARD("Soundboard", Icons.Default.GraphicEq, Perm.MANAGE_EXPRESSIONS),
    BOOSTS("Impulsos", Icons.Default.RocketLaunch, Perm.MANAGE_GUILD),
    ANALYTICS("Estatísticas", Icons.Default.Insights, Perm.VIEW_GUILD_ANALYTICS),
}

@Composable
fun GuildSettingsScreen(app: AppState, guildId: Long) {
    val s = Client.store
    val g = s.guilds[guildId] ?: return
    var page by remember { mutableStateOf<GPage?>(null) }
    var deleteGuild by remember { mutableStateOf(false) }
    val p = page
    if (p != null) {
        androidx.activity.compose.BackHandler { page = null }
        SubScreen(p.title, { page = null }, subtitle = g.name) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (p) {
                    GPage.OVERVIEW -> Overview(g)
                    GPage.ROLES -> Roles(guildId)
                    GPage.MEMBERS -> Members(app, guildId)
                    GPage.BANS -> Bans(guildId)
                    GPage.INVITES -> Invites(guildId)
                    GPage.EMOJIS -> Emojis(guildId)
                    GPage.STICKERS -> Stickers(guildId)
                    GPage.WEBHOOKS -> Webhooks(guildId)
                    GPage.INTEGRATIONS -> Integrations(guildId)
                    GPage.AUTOMOD -> AutoMod(guildId)
                    GPage.AUDIT -> AuditLog(guildId)
                    GPage.PRUNE -> Prune(guildId)
                    GPage.TEMPLATES -> Templates(guildId)
                    GPage.JOIN_REQUESTS -> JoinRequestsPage(guildId)
                    GPage.COMMUNITY -> CommunityPage(s.guilds[guildId] ?: g)
                    GPage.SOUNDBOARD -> SoundboardAdminPage(guildId)
                    GPage.BOOSTS -> BoostsPage(s.guilds[guildId] ?: g)
                    GPage.ANALYTICS -> AnalyticsPage(guildId)
                }
            }
        }
        return
    }
    SubScreen("Configurações do servidor", { app.pop() }, subtitle = g.name) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            items(GPage.entries.filter { s.can(guildId, null, it.perm) || (it == GPage.MEMBERS && (s.can(guildId, null, Perm.BAN) || s.can(guildId, null, Perm.MODERATE_MEMBERS) || s.can(guildId, null, Perm.MANAGE_ROLES))) }) { pg ->
                ListItem(headlineContent = { Text(pg.title) }, leadingContent = { Icon(pg.icon, null) }, modifier = Modifier.clickable { page = pg })
            }
            if (g.ownerId == s.me?.id) item { HorizontalDivider(); MenuItem(Icons.Default.Delete, "Excluir servidor", true) { deleteGuild = true } }
        }
    }
    if (deleteGuild) InputDialog("Excluir ${g.name}", "Digite o nome do servidor para confirmar", confirm = "Excluir", onDismiss = { deleteGuild = false }) { v ->
        if (v == g.name) Client.act("Servidor excluído") { Api.deleteGuild(guildId); app.pop(); app.selectGuild(null) } else Client.toast("O nome não confere")
    }
}

@Composable
private fun Overview(g: Guild) {
    val ctx = LocalContext.current
    val s = Client.store
    var name by remember { mutableStateOf(g.name) }
    var desc by remember { mutableStateOf(g.description ?: "") }
    var verification by remember { mutableStateOf(g.verificationLevel) }
    var notif by remember { mutableStateOf(g.defaultNotifications) }
    var filter by remember { mutableStateOf(g.explicitFilter) }
    var system by remember { mutableStateOf(g.systemChannelId) }
    val icon = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        Client.act("Ícone atualizado") { val r = Api.modifyGuild(g.id, json("icon" to Client.io { imageDataUri(ctx, uri) })); s.guilds[g.id] = Guild.parse(r).copy(joinedAt = g.joinedAt, memberCount = g.memberCount) }
    }
    LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GuildIcon(s.guilds[g.id], 72.dp, RoundedCornerShape(20.dp))
                Column(Modifier.padding(start = 16.dp)) {
                    FilledTonalButton(onClick = { icon.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Trocar ícone") }
                    if (g.icon != null) TextButton(onClick = { Client.act("Ícone removido") { Api.modifyGuild(g.id, json("icon" to null)) } }) { Text("Remover") }
                }
            }
        }
        item { OutlinedTextField(name, { name = it }, label = { Text("Nome do servidor") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(desc, { desc = it }, label = { Text("Descrição") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
        item {
            Text("Canal de mensagens do sistema", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(system == null, { system = null }, { Text("Nenhum") })
                s.channels.values.filter { it.guildId == g.id && it.type == ChannelType.TEXT }.sortedBy { it.position }.forEach { c -> FilterChip(system == c.id, { system = c.id }, { Text("#${c.name}") }) }
            }
        }
        item { ChoiceRow("Nível de verificação", verification, listOf(0 to "Nenhum", 1 to "Baixo", 2 to "Médio", 3 to "Alto", 4 to "Máximo")) { verification = it } }
        item { ChoiceRow("Notificações padrão", notif, listOf(0 to "Todas as mensagens", 1 to "Só menções")) { notif = it } }
        item { ChoiceRow("Filtro de conteúdo explícito", filter, listOf(0 to "Desativado", 1 to "Membros sem cargo", 2 to "Todos")) { filter = it } }
        item {
            Button(onClick = {
                Client.act("Servidor atualizado") {
                    val r = Api.modifyGuild(g.id, json(
                        "name" to name, "description" to desc.ifBlank { null }, "verification_level" to verification,
                        "default_message_notifications" to notif, "explicit_content_filter" to filter, "system_channel_id" to system?.toString(),
                    ))
                    s.guilds[g.id] = Guild.parse(r).copy(joinedAt = g.joinedAt, memberCount = g.memberCount)
                }
            }) { Text("Salvar alterações") }
        }
        item {
            HorizontalDivider()
            KeyValue("ID", g.id.toString())
            KeyValue("Criado em", formatDate(snowflakeTime(g.id)))
            KeyValue("Dono", s.displayName(g.ownerId, g.id))
            KeyValue("Membros", g.memberCount.toString())
            KeyValue("Impulsos", "${g.premiumCount} (nível ${g.premiumTier})")
            g.vanity?.let { KeyValue("URL personalizada", "discord.gg/$it") }
            if (g.features.isNotEmpty()) KeyValue("Recursos", g.features.joinToString(", ") { it.lowercase().replace('_', ' ') })
        }
    }
}

@Composable
private fun ChoiceRow(title: String, value: Int, options: List<Pair<Int, String>>, onChange: (Int) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { (v, l) -> FilterChip(value == v, { onChange(v) }, { Text(l) }) }
        }
    }
}

// ---------------------------------------------------------------------------
// Cargos
// ---------------------------------------------------------------------------

@Composable
private fun Roles(guildId: Long) {
    val s = Client.store
    var editing by remember { mutableStateOf<Role?>(null) }
    var counts by remember { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(Unit) { counts = runCatching { Api.roleMemberCounts(guildId) }.getOrNull() }
    val roles = s.roles[guildId].orEmpty().values.sortedByDescending { it.position }
    LazyColumn {
        item {
            FilledTonalButton(onClick = {
                Client.act("Cargo criado") { val r = Role.parse(Api.createRole(guildId, json("name" to "novo cargo"))); s.roles[guildId] = s.roles[guildId].orEmpty() + (r.id to r); editing = r }
            }, modifier = Modifier.padding(12.dp)) { Icon(Icons.Default.Add, null); Text(" Criar cargo") }
        }
        items(roles, key = { it.id }) { r ->
            ListItem(
                headlineContent = { Text(if (r.id == guildId) "@everyone" else r.name, color = if (r.color != 0) r.color.toColor() else MaterialTheme.colorScheme.onSurface) },
                supportingContent = { Text(listOfNotNull(counts?.optInt(r.id.toString())?.let { "$it membros" }, if (r.managed) "gerenciado por integração" else null, if (r.hoist) "exibido separadamente" else null).joinToString(" · ")) },
                leadingContent = { Box(Modifier.size(16.dp).clip(CircleShape).background(if (r.color != 0) r.color.toColor() else MaterialTheme.colorScheme.outline)) },
                modifier = Modifier.clickable { editing = r },
            )
        }
    }
    editing?.let { RoleEditor(guildId, it) { editing = null } }
}

@Composable
private fun RoleEditor(guildId: Long, role: Role, onDismiss: () -> Unit) {
    val s = Client.store
    var name by remember { mutableStateOf(role.name) }
    var color by remember { mutableStateOf(if (role.color == 0) "" else "%06X".format(role.color)) }
    var hoist by remember { mutableStateOf(role.hoist) }
    var mentionable by remember { mutableStateOf(role.mentionable) }
    var perms by remember { mutableLongStateOf(role.permissions) }
    var delete by remember { mutableStateOf(false) }
    val everyone = role.id == guildId
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar cargo") },
        text = {
            LazyColumn {
                if (!everyone) {
                    item { OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        OutlinedTextField(color, { color = it.removePrefix("#").take(6) }, label = { Text("Cor (hex)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Box(Modifier.size(20.dp).clip(CircleShape).background(color.toIntOrNull(16)?.toColor() ?: MaterialTheme.colorScheme.outline)) })
                    }
                    item { Row(verticalAlignment = Alignment.CenterVertically) { Text("Exibir separadamente", Modifier.weight(1f)); Switch(hoist, { hoist = it }) } }
                    item { Row(verticalAlignment = Alignment.CenterVertically) { Text("Permitir que todos mencionem", Modifier.weight(1f)); Switch(mentionable, { mentionable = it }) } }
                }
                item { SectionLabel("Permissões") }
                items(Perm.names) { (bit, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(perms and bit != 0L, { perms = if (it) perms or bit else perms and bit.inv() })
                    }
                }
                if (!everyone && !role.managed) item { TextButton(onClick = { delete = true }) { Text("Excluir cargo", color = MaterialTheme.colorScheme.error) } }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                Client.act("Cargo salvo") {
                    val body = json("permissions" to perms.toString())
                    if (!everyone) { body.put("name", name); body.put("color", color.toIntOrNull(16) ?: 0); body.put("hoist", hoist); body.put("mentionable", mentionable) }
                    val r = Role.parse(Api.modifyRole(guildId, role.id, body)); s.roles[guildId] = s.roles[guildId].orEmpty() + (r.id to r)
                }
                onDismiss()
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
    if (delete) ConfirmDialog("Excluir ${role.name}", "Isso remove o cargo de todos os membros.", "Excluir", true, { delete = false }) {
        Client.act("Cargo excluído") { Api.deleteRole(guildId, role.id); s.roles[guildId] = s.roles[guildId].orEmpty() - role.id }; onDismiss()
    }
}

// ---------------------------------------------------------------------------
// Membros
// ---------------------------------------------------------------------------

@Composable
private fun Members(app: AppState, guildId: Long) {
    val s = Client.store
    var q by remember { mutableStateOf("") }
    val results = remember { mutableStateListOf<Member>() }
    LaunchedEffect(q) {
        if (q.length < 1) return@LaunchedEffect
        kotlinx.coroutines.delay(300)
        runCatching { Api.searchMembers(guildId, q) }.onSuccess { a ->
            results.clear(); results.addAll(a.map { m -> val u = s.putUser(m.getJSONObject("user")); Member.parse(m, u.id).also { s.membersOf(guildId)[u.id] = it } })
        }.onFailure { Client.toast(Client.errorText(it)) }
    }
    Column {
        OutlinedTextField(q, { q = it }, placeholder = { Text("Buscar membros por nome") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(12.dp))
        LazyColumn {
            val list = if (q.isBlank()) s.membersOf(guildId).values.toList().take(200) else results
            items(list, key = { it.userId }) { m ->
                val u = s.users[m.userId]
                ListItem(
                    headlineContent = { Text(m.nick ?: u?.displayName ?: m.userId.toString()) },
                    supportingContent = { Text(listOfNotNull(u?.username, m.joinedAt.takeIf { it > 0 }?.let { "entrou ${formatDate(it)}" }).joinToString(" · ")) },
                    leadingContent = { Avatar(u, 40.dp) },
                    modifier = Modifier.clickable { app.show(Overlay.Profile(m.userId, guildId)) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Banimentos
// ---------------------------------------------------------------------------

@Composable
private fun Bans(guildId: Long) {
    val s = Client.store
    val list = remember { mutableStateListOf<Pair<User, String?>>() }
    var loading by remember { mutableStateOf(true) }
    var q by remember { mutableStateOf("") }
    var bulk by remember { mutableStateOf(false) }
    if (bulk) BulkBanDialog(guildId, { bulk = false }) { bulk = false }
    LaunchedEffect(Unit) {
        runCatching { Api.bans(guildId) }.onSuccess { a -> list.addAll(a.map { s.putUser(it.getJSONObject("user")) to it.str("reason") }) }.onFailure { Client.toast(Client.errorText(it)) }
        loading = false
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(q, { q = it }, placeholder = { Text("Buscar banidos") }, singleLine = true, modifier = Modifier.weight(1f).padding(12.dp))
            if (s.can(guildId, null, Perm.MANAGE_GUILD)) TextButton(onClick = { bulk = true }) { Text("Banir vários") }
        }
        LazyColumn {
            if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Ninguém foi banido.") }
            items(list.filter { q.isBlank() || it.first.username.contains(q, true) }, key = { it.first.id }) { (u, reason) ->
                ListItem(
                    headlineContent = { Text(u.displayName) }, supportingContent = { Text(reason ?: "Sem motivo") }, leadingContent = { Avatar(u, 40.dp) },
                    trailingContent = { TextButton(onClick = { Client.act("Banimento removido") { Api.unban(guildId, u.id); list.removeAll { it.first.id == u.id } } }) { Text("Revogar") } },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Convites
// ---------------------------------------------------------------------------

@Composable
private fun Invites(guildId: Long) {
    val s = Client.store
    val ctx = LocalContext.current
    val list = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { runCatching { Api.guildInvites(guildId) }.onSuccess { a -> list.addAll(a.map { it }) }.onFailure { Client.toast(Client.errorText(it)) }; loading = false }
    LazyColumn {
        if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhum convite ativo.") }
        items(list, key = { it.optString("code") }) { i ->
            val code = i.optString("code")
            val inviter = i.optJSONObject("inviter")?.let { s.putUser(it) }
            ListItem(
                headlineContent = { Text("discord.gg/$code") },
                supportingContent = {
                    Text(listOfNotNull(
                        inviter?.let { "por ${it.displayName}" }, "#${i.optJSONObject("channel")?.optString("name")}",
                        "${i.optInt("uses")}${i.optInt("max_uses").takeIf { it > 0 }?.let { "/$it" } ?: ""} usos",
                        i.optInt("max_age").let { if (it == 0) "não expira" else "expira em ${it / 3600}h" },
                    ).joinToString(" · "))
                },
                leadingContent = { Avatar(inviter, 36.dp) },
                trailingContent = {
                    Row {
                        IconButton(onClick = { copy(ctx, "https://discord.gg/$code", "Convite copiado") }) { Icon(Icons.Default.ContentCopy, "Copiar") }
                        IconButton(onClick = { Client.act("Convite revogado") { Api.deleteInvite(code); list.remove(i) } }) { Icon(Icons.Default.Block, "Revogar") }
                    }
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Emojis e figurinhas
// ---------------------------------------------------------------------------

@Composable
private fun Emojis(guildId: Long) {
    val s = Client.store
    val ctx = LocalContext.current
    var pendingName by remember { mutableStateOf<String?>(null) }
    var pendingData by remember { mutableStateOf<String?>(null) }
    var rename by remember { mutableStateOf<Emoji?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        Client.act { pendingData = Client.io { imageDataUri(ctx, uri) }; pendingName = "emoji" }
    }
    val list = s.emojis[guildId].orEmpty()
    LazyColumn {
        item {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${list.size} emojis", Modifier.weight(1f))
                FilledTonalButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Icon(Icons.Default.Add, null); Text(" Enviar emoji") }
            }
        }
        items(list, key = { it.id ?: 0 }) { e ->
            ListItem(
                headlineContent = { Text(":${e.name}:") },
                supportingContent = { Text(if (e.animated) "Animado" else "Estático") },
                leadingContent = { EmojiImage(e, 32.dp) },
                trailingContent = {
                    Row {
                        TextButton(onClick = { rename = e }) { Text("Renomear") }
                        IconButton(onClick = { Client.act("Emoji excluído") { Api.deleteEmoji(guildId, e.id!!); s.emojis[guildId] = s.emojis[guildId].orEmpty().filterNot { it.id == e.id } } }) { Icon(Icons.Default.Delete, "Excluir") }
                    }
                },
            )
        }
    }
    pendingName?.let { n ->
        InputDialog("Nome do emoji", "Nome", n, "Enviar", onDismiss = { pendingName = null }) { name ->
            val data = pendingData ?: return@InputDialog
            Client.act("Emoji enviado") { val e = Emoji.parse(Api.createEmoji(guildId, name.replace(Regex("[^\\w]"), "_"), data), guildId); s.emojis[guildId] = s.emojis[guildId].orEmpty() + e }
        }
    }
    rename?.let { e ->
        InputDialog("Renomear emoji", "Nome", e.name, onDismiss = { rename = null }) { name -> Client.act("Emoji renomeado") { Api.renameEmoji(guildId, e.id!!, name) } }
    }
}

@Composable
private fun Stickers(guildId: Long) {
    val s = Client.store
    val list = s.stickers[guildId].orEmpty()
    LazyColumn {
        if (list.isEmpty()) item { Empty("Nenhuma figurinha. Figurinhas novas podem ser enviadas pelo app oficial.") }
        items(list, key = { it.id }) { st ->
            ListItem(
                headlineContent = { Text(st.name) }, supportingContent = st.description?.let { { Text(it) } },
                leadingContent = { st.url?.let { AsyncImage(it, null, Modifier.size(48.dp)) } },
                trailingContent = { IconButton(onClick = { Client.act("Figurinha excluída") { Api.deleteSticker(guildId, st.id); s.stickers[guildId] = s.stickers[guildId].orEmpty().filterNot { it.id == st.id } } }) { Icon(Icons.Default.Delete, "Excluir") } },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Webhooks e integrações
// ---------------------------------------------------------------------------

@Composable
private fun Webhooks(guildId: Long) {
    val s = Client.store
    val ctx = LocalContext.current
    val list = remember { mutableStateListOf<JSONObject>() }
    var create by remember { mutableStateOf(false) }
    var channel by remember { mutableStateOf<Long?>(null) }
    suspend fun load() { list.clear(); runCatching { Api.webhooks(guildId) }.onSuccess { a -> list.addAll(a.map { it }) }.onFailure { Client.toast(Client.errorText(it)) } }
    LaunchedEffect(Unit) { load() }
    LazyColumn {
        item { FilledTonalButton(onClick = { create = true }, modifier = Modifier.padding(12.dp)) { Icon(Icons.Default.Add, null); Text(" Novo webhook") } }
        items(list, key = { it.optString("id") }) { w ->
            val url = w.str("token")?.let { "https://discord.com/api/webhooks/${w.optString("id")}/$it" }
            ListItem(
                headlineContent = { Text(w.optString("name")) },
                supportingContent = { Text("#" + (s.channels[w.id("channel_id")]?.name ?: "?") + " · criado ${formatDate(snowflakeTime(w.id("id")))}") },
                trailingContent = {
                    Row {
                        if (url != null) IconButton(onClick = { copy(ctx, url, "URL do webhook copiada") }) { Icon(Icons.Default.ContentCopy, "Copiar URL") }
                        IconButton(onClick = { Client.act("Webhook excluído") { Api.deleteWebhook(w.id("id")); load() } }) { Icon(Icons.Default.Delete, "Excluir") }
                    }
                },
            )
        }
    }
    if (create) AlertDialog(
        onDismissRequest = { create = false },
        title = { Text("Canal do webhook") },
        text = {
            LazyColumn {
                items(s.channels.values.filter { it.guildId == guildId && (it.type == ChannelType.TEXT || it.type == ChannelType.ANNOUNCEMENT) }.sortedBy { it.position }) { c ->
                    ListItem(headlineContent = { Text("#${c.name}") }, trailingContent = { androidx.compose.material3.RadioButton(channel == c.id, null) }, modifier = Modifier.clickable { channel = c.id })
                }
            }
        },
        confirmButton = { TextButton(enabled = channel != null, onClick = { Client.act("Webhook criado") { Api.createWebhook(channel!!, "Webhook"); load() }; create = false }) { Text("Criar") } },
        dismissButton = { TextButton(onClick = { create = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun Integrations(guildId: Long) {
    val list = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { runCatching { Api.integrations(guildId) }.onSuccess { a -> list.addAll(a.map { it }) }; loading = false }
    LazyColumn {
        if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhuma integração.") }
        items(list, key = { it.optString("id") }) { i ->
            ListItem(
                headlineContent = { Text(i.optJSONObject("application")?.optString("name") ?: i.optString("name")) },
                supportingContent = { Text(i.optString("type") + (i.optJSONObject("user")?.let { " · adicionado por ${it.optString("username")}" } ?: "")) },
                trailingContent = { TextButton(onClick = { Client.act("Integração removida") { Api.deleteIntegration(guildId, i.id("id")); list.remove(i) } }) { Text("Remover", color = MaterialTheme.colorScheme.error) } },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// AutoMod
// ---------------------------------------------------------------------------

@Composable
private fun AutoMod(guildId: Long) {
    val list = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(true) }
    suspend fun load() { list.clear(); runCatching { Api.automodRules(guildId) }.onSuccess { a -> list.addAll(a.map { it }) }.onFailure { Client.toast(Client.errorText(it)) }; loading = false }
    LaunchedEffect(Unit) { load() }
    LazyColumn {
        if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhuma regra do AutoMod.") }
        items(list, key = { it.optString("id") }) { r ->
            val keywords = r.optJSONObject("trigger_metadata")?.optJSONArray("keyword_filter")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty()
            ListItem(
                headlineContent = { Text(r.optString("name")) },
                supportingContent = {
                    Text(when (r.optInt("trigger_type")) { 1 -> "Palavras-chave"; 3 -> "Spam"; 4 -> "Lista predefinida"; 5 -> "Excesso de menções"; 6 -> "Perfil do membro"; else -> "Regra" } +
                        if (keywords.isNotEmpty()) ": " + keywords.take(5).joinToString(", ") else "", maxLines = 2, overflow = TextOverflow.Ellipsis)
                },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(r.optBoolean("enabled"), { v -> Client.act { Api.modifyAutomodRule(guildId, r.id("id"), json("enabled" to v)); load() } })
                        IconButton(onClick = { Client.act("Regra excluída") { Api.deleteAutomodRule(guildId, r.id("id")); load() } }) { Icon(Icons.Default.Delete, "Excluir") }
                    }
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Registro de auditoria
// ---------------------------------------------------------------------------

private val AUDIT_ACTIONS = mapOf(
    1 to "atualizou o servidor", 10 to "criou um canal", 11 to "atualizou um canal", 12 to "excluiu um canal",
    13 to "criou uma permissão de canal", 14 to "atualizou uma permissão de canal", 15 to "excluiu uma permissão de canal",
    20 to "expulsou", 21 to "removeu membros inativos", 22 to "baniu", 23 to "revogou o banimento de", 24 to "atualizou o membro",
    25 to "alterou cargos de", 26 to "moveu um membro", 27 to "desconectou um membro", 28 to "adicionou um bot",
    30 to "criou um cargo", 31 to "atualizou um cargo", 32 to "excluiu um cargo", 40 to "criou um convite", 41 to "atualizou um convite", 42 to "excluiu um convite",
    50 to "criou um webhook", 51 to "atualizou um webhook", 52 to "excluiu um webhook", 60 to "criou um emoji", 61 to "atualizou um emoji", 62 to "excluiu um emoji",
    72 to "apagou mensagens de", 73 to "apagou mensagens em massa", 74 to "fixou uma mensagem", 75 to "desafixou uma mensagem",
    80 to "criou uma integração", 81 to "atualizou uma integração", 82 to "excluiu uma integração", 90 to "criou uma figurinha", 92 to "excluiu uma figurinha",
    100 to "criou um evento", 101 to "atualizou um evento", 102 to "excluiu um evento", 110 to "criou uma thread", 111 to "atualizou uma thread", 112 to "excluiu uma thread",
    140 to "criou uma regra do AutoMod", 141 to "atualizou uma regra do AutoMod", 142 to "excluiu uma regra do AutoMod", 143 to "AutoMod bloqueou uma mensagem de",
)

@Composable
private fun AuditLog(guildId: Long) {
    val s = Client.store
    val entries = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(false) }
    var end by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun load() {
        if (loading || end) return
        loading = true
        scope.launchSafe {
            val r = Api.auditLog(guildId, entries.lastOrNull()?.id("id"))
            r.optJSONArray("users").map { s.putUser(it) }
            val e = r.optJSONArray("audit_log_entries").map { it }
            entries.addAll(e); if (e.size < 50) end = true
            loading = false
        }
    }
    LaunchedEffect(Unit) { load() }
    LazyColumn {
        items(entries, key = { it.optString("id") }) { e ->
            val uid = e.id("user_id"); val target = e.optString("target_id").toLongOrNull()
            val targetName = target?.let { t -> s.users[t]?.displayName ?: s.channels[t]?.name?.let { "#$it" } ?: s.roles[guildId]?.get(t)?.name?.let { "@$it" } }
            ListItem(
                headlineContent = { Text("${s.displayName(uid, guildId)} ${AUDIT_ACTIONS[e.optInt("action_type")] ?: "fez a ação ${e.optInt("action_type")}"}${targetName?.let { " $it" } ?: ""}") },
                supportingContent = { Text(listOfNotNull(formatDateTime(snowflakeTime(e.id("id"))), e.str("reason")?.let { "Motivo: $it" }).joinToString(" · ")) },
                leadingContent = { Avatar(s.users[uid], 36.dp) },
            )
        }
        if (loading) item { Loading() } else if (!end) item { LaunchedEffect(entries.size) { load() } }
    }
}

fun kotlinx.coroutines.CoroutineScope.launchSafe(block: suspend () -> Unit) = launch {
    try { block() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Throwable) { Client.toast(Client.errorText(e)) }
}

// ---------------------------------------------------------------------------
// Remover inativos e modelos
// ---------------------------------------------------------------------------

@Composable
private fun Prune(guildId: Long) {
    var days by remember { mutableStateOf(30) }
    var count by remember { mutableStateOf<Int?>(null) }
    var confirm by remember { mutableStateOf(false) }
    LaunchedEffect(days) { count = null; count = runCatching { Api.pruneCount(guildId, days).optInt("pruned") }.getOrNull() }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Remove membros sem cargo que não aparecem há algum tempo.")
        ChoiceRow("Inativos há", days, listOf(1 to "1 dia", 7 to "7 dias", 30 to "30 dias")) { days = it }
        Text(count?.let { "$it membro(s) serão removidos." } ?: "Calculando…", fontWeight = FontWeight.SemiBold)
        Button(onClick = { confirm = true }, enabled = (count ?: 0) > 0) { Text("Remover") }
    }
    if (confirm) ConfirmDialog("Remover inativos", "Remover $count membro(s)?", "Remover", true, { confirm = false }) { Client.act("Membros removidos") { Api.prune(guildId, days) } }
}

@Composable
private fun Templates(guildId: Long) {
    val ctx = LocalContext.current
    val list = remember { mutableStateListOf<JSONObject>() }
    var create by remember { mutableStateOf(false) }
    suspend fun load() { list.clear(); runCatching { Api.templates(guildId) }.onSuccess { a -> list.addAll(a.map { it }) } }
    LaunchedEffect(Unit) { load() }
    LazyColumn {
        if (list.isEmpty()) item {
            Column(Modifier.padding(16.dp)) {
                Text("Um modelo copia canais, cargos e permissões (sem mensagens nem membros).")
                Button(onClick = { create = true }, modifier = Modifier.padding(top = 8.dp)) { Text("Gerar modelo") }
            }
        }
        items(list, key = { it.optString("code") }) { t ->
            ListItem(
                headlineContent = { Text(t.optString("name")) },
                supportingContent = { Text("discord.new/${t.optString("code")} · usado ${t.optInt("usage_count")} vezes") },
                trailingContent = { IconButton(onClick = { copy(ctx, "https://discord.new/${t.optString("code")}", "Link copiado") }) { Icon(Icons.Default.ContentCopy, "Copiar") } },
            )
        }
    }
    if (create) InputDialog("Nome do modelo", "Nome", onDismiss = { create = false }) { n -> Client.act("Modelo criado") { Api.createTemplate(guildId, n, null); load() } }
}

// ---------------------------------------------------------------------------
// Configurações de canal
// ---------------------------------------------------------------------------

@Composable
fun ChannelSettingsScreen(app: AppState, channelId: Long) {
    val s = Client.store
    val c = s.channels[channelId] ?: return
    var name by remember { mutableStateOf(c.name) }
    var topic by remember { mutableStateOf(c.topic ?: "") }
    var slow by remember { mutableStateOf(c.rateLimit) }
    var nsfw by remember { mutableStateOf(c.nsfw) }
    var archived by remember { mutableStateOf(c.archived) }
    var locked by remember { mutableStateOf(c.locked) }
    var status by remember { mutableStateOf(c.status ?: "") }
    SubScreen("Editar canal", { app.pop() }, subtitle = "#${c.name}") { pad ->
        LazyColumn(Modifier.padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            if (c.type != ChannelType.CATEGORY && !ChannelType.isVoice(c.type) && !c.isThread) item {
                OutlinedTextField(topic, { topic = it.take(1024) }, label = { Text(if (ChannelType.isForum(c.type)) "Diretrizes" else "Tópico") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
            if (ChannelType.isVoice(c.type)) item { OutlinedTextField(status, { status = it.take(500) }, label = { Text("Status do canal de voz") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            if (c.type != ChannelType.CATEGORY) item {
                ChoiceRow("Modo lento", slow, listOf(0 to "Desligado", 5 to "5s", 10 to "10s", 30 to "30s", 60 to "1min", 300 to "5min", 900 to "15min", 3600 to "1h", 21600 to "6h")) { slow = it }
            }
            if (!c.isThread && c.type != ChannelType.CATEGORY) item { Row(verticalAlignment = Alignment.CenterVertically) { Text("Canal +18", Modifier.weight(1f)); Switch(nsfw, { nsfw = it }) } }
            if (c.isThread) {
                item { Row(verticalAlignment = Alignment.CenterVertically) { Text("Arquivada", Modifier.weight(1f)); Switch(archived, { archived = it }) } }
                item { Row(verticalAlignment = Alignment.CenterVertically) { Text("Trancada", Modifier.weight(1f)); Switch(locked, { locked = it }) } }
            }
            item {
                Button(onClick = {
                    Client.act("Canal atualizado") {
                        val body = json("name" to name)
                        if (c.type != ChannelType.CATEGORY) body.put("rate_limit_per_user", slow)
                        if (!c.isThread && c.type != ChannelType.CATEGORY) { body.put("nsfw", nsfw); if (!ChannelType.isVoice(c.type)) body.put("topic", topic) }
                        if (c.isThread) { body.put("archived", archived); body.put("locked", locked) }
                        val r = Api.modifyChannel(channelId, body)
                        s.channels[channelId] = Channel.parse(r, c.guildId)
                        if (ChannelType.isVoice(c.type) && status != (c.status ?: "")) Api.setVoiceStatus(channelId, status.ifBlank { null })
                    }
                }) { Text("Salvar") }
            }
            item { ForumTagsSection(channelId) }
            if (!c.isThread) item { OverwritesSection(s.channels[channelId] ?: c) }
            if (c.type == ChannelType.ANNOUNCEMENT) item {
                HorizontalDivider()
                Text("Seguir este canal", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                Text("Publica as mensagens deste canal em um canal de outro servidor seu.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                var pick by remember { mutableStateOf(false) }
                TextButton(onClick = { pick = true }) { Text("Escolher canal de destino") }
                if (pick) AlertDialog(
                    onDismissRequest = { pick = false },
                    title = { Text("Canal de destino") },
                    text = {
                        LazyColumn {
                            items(s.channels.values.filter { it.type == ChannelType.TEXT && it.guildId != null && s.can(it.guildId, it.id, Perm.MANAGE_WEBHOOKS) }.toList()) { t ->
                                ListItem(headlineContent = { Text("#${t.name}") }, supportingContent = { Text(s.guilds[t.guildId]?.name ?: "") },
                                    modifier = Modifier.clickable { Client.act("Canal seguido") { Api.followChannel(channelId, t.id) }; pick = false })
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { pick = false }) { Text("Fechar") } },
                )
            }
            item { Spacer(Modifier.height(48.dp)) }
        }
    }
}

@Suppress("unused") private val unusedSticker: Sticker? = null
