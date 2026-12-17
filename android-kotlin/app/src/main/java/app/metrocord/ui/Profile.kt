package app.metrocord.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.metrocord.Client
import app.metrocord.data.Member
import app.metrocord.data.Perm
import app.metrocord.data.Presence
import app.metrocord.data.Profile
import app.metrocord.data.Relationship
import app.metrocord.data.User
import app.metrocord.data.snowflakeTime
import app.metrocord.data.ts
import app.metrocord.net.Api
import app.metrocord.net.each
import app.metrocord.net.id
import app.metrocord.net.ids
import app.metrocord.net.json
import app.metrocord.net.map
import app.metrocord.net.str
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import app.metrocord.data.cdnUrl
import app.metrocord.net.Rest

private suspend fun loadProfile(userId: Long, guildId: Long?): Profile {
    val s = Client.store
    val o = Api.profile(userId, guildId)
    val user = s.putUser(o.getJSONObject("user"))
    val up = o.optJSONObject("user_profile")
    val gm = o.optJSONObject("guild_member")?.let { Member.parse(it, userId) }
    if (gm != null && guildId != null) s.membersOf(guildId)[userId] = gm
    return Profile(
        user = user,
        bio = up?.str("bio") ?: o.getJSONObject("user").str("bio"),
        pronouns = up?.str("pronouns"),
        accentColor = up?.let { if (it.isNull("accent_color")) null else it.optInt("accent_color") } ?: user.accentColor,
        themeColors = up?.optJSONArray("theme_colors")?.let { a -> List(a.length()) { a.optInt(it) } } ?: emptyList(),
        banner = up?.str("banner") ?: user.banner,
        premiumSince = ts(o.str("premium_since")),
        badges = o.optJSONArray("badges").map { it.optString("description") to "${app.metrocord.net.Rest.CDN}/badge-icons/${it.optString("icon")}.png" },
        connections = o.optJSONArray("connected_accounts").map { Triple(it.optString("type"), it.optString("name"), it.optBoolean("verified")) },
        mutualGuilds = o.optJSONArray("mutual_guilds").map { it.id("id") to it.str("nick") },
        mutualFriends = o.optJSONArray("mutual_friends").map { s.putUser(it) },
        guildMember = gm,
        guildBio = o.optJSONObject("guild_member_profile")?.str("bio"),
        note = Api.note(userId),
    )
}

@Composable
fun ProfileSheet(app: AppState, userId: Long, guildId: Long?) {
    val s = Client.store
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var profile by remember { mutableStateOf<Profile?>(null) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var note by remember { mutableStateOf<String?>(null) }
    var modAction by remember { mutableStateOf<String?>(null) }
    var roles by remember { mutableStateOf(false) }
    var friendNick by remember { mutableStateOf(false) }
    LaunchedEffect(userId, guildId) {
        runCatching { loadProfile(userId, guildId) }.onSuccess { profile = it; note = it.note }.onFailure { if (s.users[userId] == null) Client.toast(Client.errorText(it)) }
    }
    val user = profile?.user ?: s.users[userId] ?: User(userId, "…")
    val presence = s.presences[userId]
    val rel = s.relationships[userId]
    val me = s.me?.id == userId
    val member = guildId?.let { s.members[it]?.get(userId) }
    ModalBottomSheet(onDismissRequest = { app.dismiss() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), dragHandle = null) {
        LazyColumn(Modifier.fillMaxWidth()) {
            item {
                Box(Modifier.fillMaxWidth().height(150.dp)) {
                    val banner = profile?.banner?.let { cdnUrl("banners/$userId", it, 600) }
                    val accent = profile?.themeColors?.firstOrNull()?.toColor() ?: profile?.accentColor?.toColor() ?: MaterialTheme.colorScheme.primaryContainer
                    Box(Modifier.fillMaxWidth().height(110.dp).background(accent)) {
                        if (banner != null) AsyncImage(banner, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Box(Modifier.padding(start = 16.dp).offset(y = 60.dp).border(6.dp, MaterialTheme.colorScheme.surfaceContainerLow, CircleShape)) {
                        Avatar(user, 84.dp, presence, showStatus = true)
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(member?.nick ?: rel?.nickname ?: user.displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, false))
                        user.clanTag?.let { Spacer(Modifier.width(6.dp)); Pill(it) }
                        if (user.bot) { Spacer(Modifier.width(6.dp)); BotTag() }
                    }
                    Text(user.username + (profile?.pronouns?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    profile?.badges?.takeIf { it.isNotEmpty() }?.let { badges ->
                        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            badges.forEach { (desc, icon) -> AsyncImage(icon, desc, Modifier.size(22.dp).clickable { Client.toast(desc) }) }
                        }
                    }
                    presence?.custom?.let { c ->
                        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            c.emoji?.let { EmojiImage(it, 18.dp); Spacer(Modifier.width(4.dp)) }
                            c.state?.let { Text(it) }
                        }
                    }
                }
            }
            item {
                // Ações principais
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!me) Button(onClick = { app.openDm(userId) }, modifier = Modifier.weight(1f)) { Icon(Icons.AutoMirrored.Filled.Chat, null); Text("  Mensagem") }
                    if (!me && !user.bot) when (rel?.type) {
                        Relationship.FRIEND -> FilledTonalButton(onClick = { modAction = "unfriend" }) { Icon(Icons.Default.PersonRemove, "Desfazer amizade") }
                        Relationship.INCOMING -> FilledTonalButton(onClick = { Client.act("Pedido aceito") { Api.addFriend(userId) } }) { Icon(Icons.Default.Check, null); Text(" Aceitar") }
                        Relationship.OUTGOING -> FilledTonalButton(onClick = { Client.act("Pedido cancelado") { Api.removeRelationship(userId) } }) { Text("Cancelar pedido") }
                        Relationship.BLOCKED -> FilledTonalButton(onClick = { Client.act("Desbloqueado") { Api.removeRelationship(userId) } }) { Text("Desbloquear") }
                        else -> FilledTonalButton(onClick = { Client.act("Pedido enviado") { Api.addFriend(userId) } }) { Icon(Icons.Default.PersonAdd, "Adicionar amigo") }
                    }
                    if (me) Button(onClick = { app.dismiss(); app.push(Screen.Settings) }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Edit, null); Text("  Editar perfil") }
                }
            }
            item {
                androidx.compose.material3.PrimaryScrollableTabRow(selectedTabIndex = tab, edgePadding = 16.dp) {
                    Tab(tab == 0, { tab = 0 }, text = { Text("Sobre", maxLines = 1) })
                    Tab(tab == 1, { tab = 1 }, text = { Text("Servidores · ${profile?.mutualGuilds?.size ?: 0}", maxLines = 1, softWrap = false) })
                    Tab(tab == 2, { tab = 2 }, text = { Text("Amigos · ${profile?.mutualFriends?.size ?: 0}", maxLines = 1, softWrap = false) })
                }
            }
            when (tab) {
                0 -> {
                    val bio = profile?.guildBio?.takeIf { it.isNotBlank() } ?: profile?.bio
                    if (!bio.isNullOrBlank()) item {
                        SectionLabel("Sobre mim")
                        Markdown(bio, MdContext(guildId, onLink = { if (!app.handleLink(it)) openUrl(ctx, it) }), Modifier.padding(horizontal = 16.dp))
                    }
                    presence?.activities?.filter { it.type != 4 }?.forEach { a ->
                        item {
                            SectionLabel(when (a.type) { 0 -> "Jogando"; 1 -> "Transmitindo"; 2 -> "Ouvindo"; 3 -> "Assistindo"; 5 -> "Competindo"; else -> "Atividade" })
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val img = a.largeImage?.let { li ->
                                        when {
                                            li.startsWith("mp:") -> "https://media.discordapp.net/" + li.removePrefix("mp:")
                                            li.startsWith("spotify:") -> "https://i.scdn.co/image/" + li.removePrefix("spotify:")
                                            a.appId != null -> "${Rest.CDN}/app-assets/${a.appId}/$li.png"
                                            else -> null
                                        }
                                    }
                                    if (img != null) AsyncImage(img, null, Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
                                    Column(Modifier.padding(start = 12.dp)) {
                                        Text(a.name, fontWeight = FontWeight.Bold)
                                        a.details?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                        a.state?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                        if (a.start > 0) Text("Desde ${formatTime(a.start)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        SectionLabel("Membro desde")
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Text("Discord: ${formatDate(snowflakeTime(userId))}")
                            member?.joinedAt?.takeIf { it > 0 }?.let { Text("${s.guilds[guildId]?.name}: ${formatDate(it)}") }
                            profile?.premiumSince?.takeIf { it > 0 }?.let { Text("Nitro desde ${formatDate(it)}", color = MaterialTheme.colorScheme.tertiary) }
                            member?.premiumSince?.takeIf { it > 0 }?.let { Text("Impulsionando desde ${formatDate(it)}", color = MaterialTheme.colorScheme.tertiary) }
                            member?.timeoutUntil?.takeIf { it > System.currentTimeMillis() }?.let { Text("Castigado até ${formatDateTime(it)}", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                    if (guildId != null && member != null) item {
                        val rs = s.roles[guildId].orEmpty()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionLabel("Cargos", Modifier.weight(1f))
                            if (s.can(guildId, null, Perm.MANAGE_ROLES)) IconButton(onClick = { roles = true }) { Icon(Icons.Default.Add, "Gerenciar cargos") }
                        }
                        FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            member.roles.mapNotNull { rs[it] }.sortedByDescending { it.position }.forEach { r ->
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                    Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(10.dp).clip(CircleShape).background(if (r.color != 0) r.color.toColor() else MaterialTheme.colorScheme.outline))
                                        Text(" ${r.name}", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                    profile?.connections?.takeIf { it.isNotEmpty() }?.let { conns ->
                        item {
                            SectionLabel("Conexões")
                            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                conns.forEach { (type, name, verified) ->
                                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(type.replaceFirstChar { it.uppercase() } + ": ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(name, style = MaterialTheme.typography.labelMedium)
                                            if (verified) Icon(Icons.Default.Verified, null, Modifier.padding(start = 2.dp).size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (!me) item {
                        SectionLabel("Nota (só você vê)")
                        OutlinedTextField(
                            note ?: "", { note = it }, placeholder = { Text("Clique para adicionar uma nota") },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            trailingIcon = { if (note != profile?.note) IconButton(onClick = { val n = note ?: ""; Client.act("Nota salva") { Api.setNote(userId, n); profile = profile?.copy(note = n) } }) { Icon(Icons.Default.Check, "Salvar nota") } },
                        )
                    }
                    item {
                        SectionLabel("Mais")
                        if (rel?.type == Relationship.FRIEND) MenuItem(Icons.Default.Edit, "Apelido de amigo") { friendNick = true }
                        if (!me && rel?.type != Relationship.BLOCKED) MenuItem(Icons.Default.Block, "Bloquear", true) { modAction = "block" }
                        if (!me) MenuItem(Icons.Default.VolumeOff, "Ignorar") { Client.act("Usuário ignorado") { Api.ignore(userId) } }
                        if (guildId != null && !me) {
                            if (s.can(guildId, null, Perm.MODERATE_MEMBERS)) MenuItem(Icons.Default.Timer, if ((member?.timeoutUntil ?: 0) > System.currentTimeMillis()) "Remover castigo" else "Castigar") { modAction = "timeout" }
                            if (s.can(guildId, null, Perm.MANAGE_NICKNAMES)) MenuItem(Icons.Default.Edit, "Alterar apelido") { modAction = "nick" }
                            if (s.can(guildId, null, Perm.KICK)) MenuItem(Icons.Default.PersonRemove, "Expulsar", true) { modAction = "kick" }
                            if (s.can(guildId, null, Perm.BAN)) MenuItem(Icons.Default.Gavel, "Banir", true) { modAction = "ban" }
                        }
                        MenuItem(Icons.Default.Search, "Mensagens desta pessoa") { app.dismiss(); app.push(Screen.Search(guildId, if (guildId == null) app.channel else null)); searchPreset = "from:$userId" }
                        if (Client.prefs.devMode) MenuItem(Icons.Default.Numbers, "Copiar ID do usuário") { copy(ctx, userId.toString(), "ID copiado") }
                        Spacer(Modifier.height(32.dp))
                    }
                }
                1 -> items(profile?.mutualGuilds.orEmpty()) { (g, nick) ->
                    ListItem(
                        headlineContent = { Text(s.guilds[g]?.name ?: "Servidor") }, supportingContent = nick?.let { { Text(it) } },
                        leadingContent = { GuildIcon(s.guilds[g], 40.dp, RoundedCornerShape(12.dp)) },
                        modifier = Modifier.clickable { app.dismiss(); app.selectGuild(g) },
                    )
                }
                2 -> items(profile?.mutualFriends.orEmpty(), key = { it.id }) { u ->
                    ListItem(
                        headlineContent = { Text(u.displayName) }, supportingContent = { Text(u.username) }, leadingContent = { Avatar(u, 40.dp, s.presences[u.id], true) },
                        modifier = Modifier.clickable { app.show(Overlay.Profile(u.id, null)) },
                    )
                }
            }
        }
    }
    when (modAction) {
        "unfriend" -> ConfirmDialog("Desfazer amizade", "Remover ${user.displayName} dos seus amigos?", "Remover", true, { modAction = null }) { Client.act("Amizade desfeita") { Api.removeRelationship(userId) } }
        "block" -> ConfirmDialog("Bloquear ${user.displayName}", "Você não verá mais as mensagens desta pessoa e ela será removida dos seus amigos.", "Bloquear", true, { modAction = null }) { Client.act("Usuário bloqueado") { Api.block(userId) } }
        "kick" -> InputDialog("Expulsar ${user.displayName}", "Motivo (opcional)", confirm = "Expulsar", onDismiss = { modAction = null }) { r -> Client.act("Membro expulso") { Api.kick(guildId!!, userId, r.ifBlank { null }); app.dismiss() } }
        "nick" -> InputDialog("Alterar apelido", "Apelido", member?.nick ?: "", onDismiss = { modAction = null }) { n -> Client.act("Apelido alterado") { Api.modifyMember(guildId!!, userId, json("nick" to n.ifBlank { null })) } }
        "ban" -> BanDialog(user, onDismiss = { modAction = null }) { secs, reason -> Client.act("Membro banido") { Api.ban(guildId!!, userId, secs, reason); app.dismiss() } }
        "timeout" -> if ((member?.timeoutUntil ?: 0) > System.currentTimeMillis()) {
            modAction = null; Client.act("Castigo removido") { Api.modifyMember(guildId!!, userId, json("communication_disabled_until" to null)) }
        } else TimeoutDialog(onDismiss = { modAction = null }) { ms, reason ->
            Client.act("Membro castigado") { Api.modifyMember(guildId!!, userId, json("communication_disabled_until" to java.time.Instant.ofEpochMilli(System.currentTimeMillis() + ms).toString()), reason) }
        }
    }
    if (friendNick) InputDialog("Apelido de amigo", "Apelido", rel?.nickname ?: "", onDismiss = { friendNick = false }) { n -> Client.act { Api.setFriendNickname(userId, n.ifBlank { null }) } }
    if (roles && guildId != null) RolesDialog(guildId, userId) { roles = false }
    @Suppress("UNUSED_EXPRESSION") scope
}

/** Filtro pré-preenchido para a busca aberta pelo perfil. */
var searchPreset: String? = null

@Composable
private fun BanDialog(user: User, onDismiss: () -> Unit, onBan: (Int, String?) -> Unit) {
    var reason by remember { mutableStateOf("") }
    var del by remember { mutableStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Banir ${user.displayName}") },
        text = {
            Column {
                Text("Apagar histórico de mensagens:", style = MaterialTheme.typography.labelLarge)
                listOf(0 to "Não apagar", 3600 to "Última hora", 86400 to "Últimas 24 horas", 604800 to "Últimos 7 dias").forEach { (v, l) ->
                    Row(Modifier.fillMaxWidth().clickable { del = v }, verticalAlignment = Alignment.CenterVertically) { RadioButton(del == v, { del = v }); Text(l) }
                }
                OutlinedTextField(reason, { reason = it }, label = { Text("Motivo") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { onBan(del, reason.ifBlank { null }); onDismiss() }) { Text("Banir", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun TimeoutDialog(onDismiss: () -> Unit, onApply: (Long, String?) -> Unit) {
    var ms by remember { mutableStateOf(600_000L) }
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Castigar membro") },
        text = {
            Column {
                listOf(60_000L to "60 segundos", 300_000L to "5 minutos", 600_000L to "10 minutos", 3_600_000L to "1 hora", 86_400_000L to "1 dia", 604_800_000L to "1 semana").forEach { (v, l) ->
                    Row(Modifier.fillMaxWidth().clickable { ms = v }, verticalAlignment = Alignment.CenterVertically) { RadioButton(ms == v, { ms = v }); Text(l) }
                }
                OutlinedTextField(reason, { reason = it }, label = { Text("Motivo") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { onApply(ms, reason.ifBlank { null }); onDismiss() }) { Text("Castigar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun RolesDialog(guildId: Long, userId: Long, onDismiss: () -> Unit) {
    val s = Client.store
    val myTop = s.members[guildId]?.get(s.me?.id ?: 0)?.roles?.mapNotNull { s.roles[guildId]?.get(it)?.position }?.maxOrNull() ?: 0
    val owner = s.guilds[guildId]?.ownerId == s.me?.id
    val roles = s.roles[guildId].orEmpty().values.filter { it.id != guildId && !it.managed }.sortedByDescending { it.position }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cargos") },
        text = {
            LazyColumn {
                items(roles, key = { it.id }) { r ->
                    val has = s.members[guildId]?.get(userId)?.roles?.contains(r.id) == true
                    val editable = owner || r.position < myTop
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(has, { v -> Client.act { if (v) Api.addRole(guildId, userId, r.id) else Api.removeRole(guildId, userId, r.id) } }, enabled = editable)
                        Box(Modifier.size(10.dp).clip(CircleShape).background(if (r.color != 0) r.color.toColor() else MaterialTheme.colorScheme.outline))
                        Text("  ${r.name}")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

// ---------------------------------------------------------------------------
// Amigos
// ---------------------------------------------------------------------------

@Composable
fun FriendsScreen(app: AppState, modifier: Modifier = Modifier) {
    val s = Client.store
    var tab by rememberSaveable { mutableStateOf(0) }
    var add by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf<List<User>?>(null) }
    val rels = s.relationships.values.toList()
    val list: List<Relationship> = when (tab) {
        0 -> rels.filter { it.type == Relationship.FRIEND && (s.presences[it.id]?.status ?: "offline") != "offline" }
        1 -> rels.filter { it.type == Relationship.FRIEND }
        2 -> rels.filter { it.type == Relationship.INCOMING || it.type == Relationship.OUTGOING }
        else -> rels.filter { it.type == Relationship.BLOCKED }
    }.sortedBy { s.displayName(it.id, null).lowercase() }
    LaunchedEffect(tab) { if (tab == 4 && suggestions == null) runCatching { Api.friendSuggestions() }.onSuccess { a -> suggestions = a.map { o -> s.putUser(o.optJSONObject("suggested_user") ?: o) } } }
    Column(modifier.fillMaxSize()) {
        androidx.compose.material3.PrimaryScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Online") })
            Tab(tab == 1, { tab = 1 }, text = { Text("Todos") })
            Tab(tab == 2, { tab = 2 }, text = {
                val n = rels.count { it.type == Relationship.INCOMING }
                Text(if (n > 0) "Pendentes ($n)" else "Pendentes")
            })
            Tab(tab == 3, { tab = 3 }, text = { Text("Bloqueados") })
            Tab(tab == 4, { tab = 4 }, text = { Text("Sugestões") })
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (tab == 4) "${suggestions?.size ?: 0} sugestões" else "${list.size} ${if (tab == 0) "online" else "pessoas"}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Button(onClick = { add = true }) { Icon(Icons.Default.PersonAdd, null); Text("  Adicionar amigo") }
        }
        LazyColumn(Modifier.fillMaxSize()) {
            if (tab == 4) {
                val sg = suggestions
                if (sg == null) item { Loading() } else if (sg.isEmpty()) item { Empty("Nenhuma sugestão no momento.") }
                items(sg.orEmpty(), key = { it.id }) { u ->
                    ListItem(
                        headlineContent = { Text(u.displayName) }, supportingContent = { Text(u.username) }, leadingContent = { Avatar(u, 40.dp) },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { Client.act("Pedido enviado") { Api.addFriend(u.id); suggestions = suggestions?.minus(u) } }) { Icon(Icons.Default.PersonAdd, "Adicionar") }
                                IconButton(onClick = { Client.act { Api.removeFriendSuggestion(u.id); suggestions = suggestions?.minus(u) } }) { Icon(Icons.Default.Close, "Dispensar") }
                            }
                        },
                        modifier = Modifier.clickable { app.show(Overlay.Profile(u.id, null)) },
                    )
                }
                return@LazyColumn
            }
            if (list.isEmpty()) item { Empty(when (tab) { 0 -> "Ninguém online agora."; 2 -> "Nenhum pedido pendente."; 3 -> "Você não bloqueou ninguém."; else -> "Você ainda não tem amigos aqui." }) }
            items(list, key = { it.id }) { r ->
                val u = s.users[r.id]
                val p = s.presences[r.id]
                ListItem(
                    headlineContent = { Text(r.nickname ?: u?.displayName ?: r.id.toString(), fontWeight = FontWeight.SemiBold) },
                    supportingContent = {
                        Text(
                            when (r.type) {
                                Relationship.INCOMING -> "Pedido de amizade recebido"
                                Relationship.OUTGOING -> "Pedido de amizade enviado"
                                Relationship.BLOCKED -> "Bloqueado"
                                else -> p?.custom?.state ?: p?.main?.let { "Jogando ${it.name}" } ?: statusLabel(p?.status)
                            }, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingContent = { Avatar(u, 42.dp, p, showStatus = r.type == Relationship.FRIEND) },
                    trailingContent = {
                        Row {
                            when (r.type) {
                                Relationship.FRIEND -> IconButton(onClick = { app.openDm(r.id) }) { Icon(Icons.AutoMirrored.Filled.Chat, "Mensagem") }
                                Relationship.INCOMING -> {
                                    IconButton(onClick = { Client.act("Pedido aceito") { Api.addFriend(r.id) } }) { Icon(Icons.Default.Check, "Aceitar", tint = StatusOnline) }
                                    IconButton(onClick = { Client.act { Api.removeRelationship(r.id) } }) { Icon(Icons.Default.Close, "Recusar", tint = MaterialTheme.colorScheme.error) }
                                }
                                Relationship.OUTGOING -> IconButton(onClick = { Client.act("Pedido cancelado") { Api.removeRelationship(r.id) } }) { Icon(Icons.Default.Close, "Cancelar") }
                                Relationship.BLOCKED -> TextButton(onClick = { Client.act("Desbloqueado") { Api.removeRelationship(r.id) } }) { Text("Desbloquear") }
                            }
                        }
                    },
                    modifier = Modifier.clickable { app.show(Overlay.Profile(r.id, null)) },
                )
            }
        }
    }
    if (add) InputDialog("Adicionar amigo", "Nome de usuário", confirm = "Enviar pedido", supporting = "Digite o nome de usuário (sem @)", onDismiss = { add = false }) { name ->
        Client.act("Pedido de amizade enviado para $name") { Api.sendFriendRequest(name.trim().removePrefix("@")) }
    }
}

@Suppress("unused") private val unusedPresence: Presence? = null
@Suppress("unused") @Composable private fun UnusedGroup() { ButtonGroup(overflowIndicator = {}) {} ; HorizontalDivider() }
@Suppress("unused") private fun unusedEach(o: org.json.JSONObject) { o.optJSONArray("x").each { }; o.ids("x") }
@Suppress("unused") private suspend fun unusedLaunch() = kotlinx.coroutines.coroutineScope { launch { } }
