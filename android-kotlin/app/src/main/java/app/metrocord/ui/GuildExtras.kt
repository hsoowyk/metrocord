package app.metrocord.ui

import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.metrocord.Client
import app.metrocord.data.ChannelType
import app.metrocord.data.ForumTag
import app.metrocord.data.Guild
import app.metrocord.net.Api
import app.metrocord.net.Endpoints
import app.metrocord.net.Rest
import app.metrocord.net.id
import app.metrocord.net.json
import app.metrocord.net.map
import app.metrocord.net.str
import app.metrocord.net.toJsonArray
import org.json.JSONArray
import org.json.JSONObject

private fun Any?.arr(): JSONArray = this as? JSONArray ?: JSONArray()
private fun Any?.obj(): JSONObject = this as? JSONObject ?: JSONObject()
private fun JSONObject.txt(k: String) = str(k)?.takeIf { it.isNotBlank() && it != "null" }

// ---------------------------------------------------------------- Solicitações de entrada

@Composable
fun JoinRequestsPage(guildId: Long) {
    val s = Client.store
    var status by remember { mutableStateOf("SUBMITTED") }
    val list = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(true) }
    var reject by remember { mutableStateOf<JSONObject?>(null) }
    suspend fun load() {
        loading = true
        runCatching { Endpoints.listGuildJoinRequests(guildId, mapOf("status" to status, "limit" to 100)).obj() }
            .onSuccess { r -> list.clear(); list.addAll(r.optJSONArray("guild_join_requests").map { it.also { j -> j.optJSONObject("user")?.let(s::putUser) } }) }
            .onFailure { Client.toast(Client.errorText(it)) }
        loading = false
    }
    LaunchedEffect(status) { load() }
    fun act(r: JSONObject, action: String, reason: String? = null) = Client.act(if (action == "APPROVED") "Aprovado" else "Recusado") {
        Endpoints.actionGuildJoinRequestByID(guildId, r.id("id"), json("action" to action, "rejection_reason" to reason))
        list.removeAll { it.optString("id") == r.optString("id") }
    }
    Column {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("SUBMITTED" to "Pendentes", "APPROVED" to "Aprovadas", "REJECTED" to "Recusadas").forEach { (k, l) -> FilterChip(status == k, { status = k }, label = { Text(l) }) }
        }
        LazyColumn {
            if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhuma solicitação.") }
            items(list, key = { it.optString("id") }) { r ->
                val u = s.users[r.id("user_id")]
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(u, 40.dp)
                            Column(Modifier.padding(start = 10.dp).weight(1f)) {
                                Text(u?.displayName ?: r.optString("user_id"), fontWeight = FontWeight.Bold)
                                Text(r.optString("created_at").take(10), style = MaterialTheme.typography.bodySmall)
                            }
                            if (status == "SUBMITTED") {
                                IconButton(onClick = { reject = r }) { Icon(Icons.Default.Close, "Recusar", tint = MaterialTheme.colorScheme.error) }
                                IconButton(onClick = { act(r, "APPROVED") }) { Icon(Icons.Default.Check, "Aprovar", tint = StatusOnline) }
                            }
                        }
                        r.optJSONArray("form_responses").map { it }.forEach { f ->
                            val answer = f.txt("response") ?: f.optJSONArray("values")?.let { v -> (0 until v.length()).joinToString(", ") { v.optString(it) } }
                                ?: if (f.optBoolean("response")) "Aceitou" else ""
                            if (f.txt("label") != null) Text("${f.optString("label")}: $answer", style = MaterialTheme.typography.bodyMedium)
                        }
                        r.txt("rejection_reason")?.let { Text("Motivo: $it", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
    reject?.let { r -> InputDialog("Recusar solicitação", "Motivo (opcional)", confirm = "Recusar", onDismiss = { reject = null }) { v -> act(r, "REJECTED", v.ifBlank { null }?.take(160)) } }
}

// ---------------------------------------------------------------- Widget, link, segurança e boas-vindas

@Composable
fun CommunityPage(g: Guild) {
    val s = Client.store
    var widget by remember { mutableStateOf<JSONObject?>(null) }
    var vanity by remember { mutableStateOf<JSONObject?>(null) }
    var welcome by remember { mutableStateOf<JSONObject?>(null) }
    var editVanity by remember { mutableStateOf(false) }
    var editWelcome by remember { mutableStateOf(false) }
    var widgetChannel by remember { mutableStateOf(false) }
    LaunchedEffect(g.id) {
        widget = runCatching { Endpoints.getGuildWidgetSettings(g.id).obj() }.getOrDefault(JSONObject())
        vanity = runCatching { Api.vanity(g.id) }.getOrNull()
        welcome = runCatching { Api.welcomeScreen(g.id) }.getOrNull()
    }
    val ctx = LocalContext.current
    LazyColumn {
        item { SectionLabel("Segurança") }
        item {
            ListItem(
                headlineContent = { Text("Exigir 2FA para moderadores") },
                supportingContent = { Text("Quem tem permissões de moderação precisa ter autenticação em dois fatores") },
                trailingContent = {
                    Switch(g.mfaLevel == 1, { v -> Client.act(if (v) "2FA exigida" else "2FA não é mais exigida") { Endpoints.modifyGuildMFALevel(g.id, json("level" to if (v) 1 else 0)); s.guilds[g.id] = g.copy(mfaLevel = if (v) 1 else 0) } },
                        enabled = g.ownerId == s.me?.id)
                },
            )
        }
        item { SectionLabel("Link personalizado") }
        item {
            val code = vanity?.txt("code") ?: g.vanity
            ListItem(
                headlineContent = { Text(code?.let { "discord.gg/$it" } ?: "Nenhum") },
                supportingContent = { Text(if ("VANITY_URL" in g.features) "Usos: ${vanity?.optInt("uses") ?: 0} · toque para mudar" else "Disponível com nível 3 de impulsos") },
                modifier = Modifier.clickable(enabled = "VANITY_URL" in g.features) { editVanity = true },
            )
        }
        item { SectionLabel("Widget do servidor") }
        widget?.let { w ->
            item {
                ListItem(
                    headlineContent = { Text("Ativar widget") }, supportingContent = { Text("Permite que sites mostrem quem está online") },
                    trailingContent = { Switch(w.optBoolean("enabled"), { v -> Client.act { widget = Endpoints.modifyGuildWidget(g.id, json("enabled" to v)).obj() } }) },
                )
            }
            item {
                val ch = w.idOrNullSafe("channel_id")?.let { s.channels[it] }
                ListItem(headlineContent = { Text("Canal de convite") }, supportingContent = { Text(ch?.let { "#${it.name}" } ?: "Nenhum") }, modifier = Modifier.clickable { widgetChannel = true })
            }
            if (w.optBoolean("enabled")) item {
                TextButton(onClick = { copy(ctx, "https://discord.com/api/guilds/${g.id}/widget.json", "Link do widget copiado") }, modifier = Modifier.padding(horizontal = 8.dp)) { Text("Copiar link do widget (JSON)") }
            }
        }
        item { SectionLabel("Tela de boas-vindas") }
        item {
            val w = welcome
            ListItem(
                headlineContent = { Text(w?.txt("description") ?: "Sem descrição") },
                supportingContent = { Text("${w?.optJSONArray("welcome_channels")?.length() ?: 0} canais em destaque · toque para editar") },
                modifier = Modifier.clickable { editWelcome = true },
            )
        }
        welcome?.optJSONArray("welcome_channels").map { it }.forEach { wc ->
            item { ListItem(headlineContent = { Text("#" + (s.channels[wc.id("channel_id")]?.name ?: "?")) }, supportingContent = { Text((wc.txt("emoji_name")?.plus(" ") ?: "") + wc.optString("description")) }) }
        }
    }
    if (editVanity) InputDialog("Link personalizado", "discord.gg/…", vanity?.txt("code") ?: "", onDismiss = { editVanity = false }) { v ->
        Client.act("Link alterado") { vanity = Endpoints.modifyGuildVanityInvite(g.id, json("code" to v.trim())).obj() }
    }
    if (editWelcome) {
        var enabled by remember { mutableStateOf(welcome?.optBoolean("enabled", true) ?: true) }
        var desc by remember { mutableStateOf(welcome?.txt("description") ?: "") }
        AlertDialog(
            onDismissRequest = { editWelcome = false }, title = { Text("Tela de boas-vindas") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Ativada", Modifier.weight(1f)); Switch(enabled, { enabled = it }) }
                    OutlinedTextField(desc, { desc = it.take(140) }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { Client.act("Salvo") { welcome = Endpoints.modifyGuildWelcomeScreen(g.id, json("enabled" to enabled, "description" to desc.ifBlank { null })).obj(); editWelcome = false } }) { Text("Salvar") } },
            dismissButton = { TextButton(onClick = { editWelcome = false }) { Text("Cancelar") } },
        )
    }
    if (widgetChannel) AlertDialog(
        onDismissRequest = { widgetChannel = false }, title = { Text("Canal de convite") },
        text = {
            LazyColumn {
                item { ListItem(headlineContent = { Text("Nenhum") }, modifier = Modifier.clickable { Client.act { widget = Endpoints.modifyGuildWidget(g.id, json("channel_id" to null)).obj(); widgetChannel = false } }) }
                items(s.channels.values.filter { it.guildId == g.id && it.type == ChannelType.TEXT }.sortedBy { it.position }, key = { it.id }) { c ->
                    ListItem(headlineContent = { Text("#${c.name}") }, modifier = Modifier.clickable { Client.act { widget = Endpoints.modifyGuildWidget(g.id, json("channel_id" to c.id.toString())).obj(); widgetChannel = false } })
                }
            }
        },
        confirmButton = { TextButton(onClick = { widgetChannel = false }) { Text("Fechar") } },
    )
}

private fun JSONObject.idOrNullSafe(k: String): Long? = if (isNull(k)) null else optString(k).toLongOrNull()

// ---------------------------------------------------------------- Soundboard

/** Toca um som do soundboard (prévia). */
fun playSound(soundId: Long, volume: Float = 1f) {
    runCatching {
        MediaPlayer().apply {
            setDataSource("${Rest.CDN}/soundboard-sounds/$soundId")
            setVolume(volume, volume)
            setOnPreparedListener { it.start() }
            setOnCompletionListener { it.release() }
            prepareAsync()
        }
    }
}

@Composable
fun SoundboardAdminPage(guildId: Long) {
    val ctx = LocalContext.current
    val list = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(true) }
    var pendingFile by remember { mutableStateOf<String?>(null) }
    suspend fun load() {
        runCatching { Endpoints.listGuildSoundboardSounds(guildId).obj().optJSONArray("items").map { it } }.onSuccess { list.clear(); list.addAll(it) }.onFailure { Client.toast(Client.errorText(it)) }
        loading = false
    }
    LaunchedEffect(guildId) { load() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        Client.act {
            pendingFile = Client.io {
                val bytes = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                require(bytes.size <= 512 * 1024) { "O som precisa ter até 512 KB" }
                val mime = ctx.contentResolver.getType(uri) ?: "audio/mpeg"
                "data:$mime;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            }
        }
    }
    LazyColumn {
        item { FilledTonalButton(onClick = { picker.launch("audio/*") }, modifier = Modifier.padding(12.dp)) { Icon(Icons.Default.Add, null); Text(" Enviar som (MP3/OGG, até 5 s)") } }
        if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhum som neste servidor.") }
        items(list, key = { it.optString("sound_id") }) { snd ->
            val id = snd.id("sound_id")
            ListItem(
                headlineContent = { Text((snd.txt("emoji_name")?.plus(" ") ?: "") + snd.optString("name")) },
                supportingContent = { Text("Volume ${(snd.optDouble("volume", 1.0) * 100).toInt()}%" + if (!snd.optBoolean("available", true)) " · indisponível" else "") },
                leadingContent = { IconButton(onClick = { playSound(id, snd.optDouble("volume", 1.0).toFloat()) }) { Icon(Icons.Default.PlayArrow, "Ouvir") } },
                trailingContent = { IconButton(onClick = { Client.act("Som excluído") { Endpoints.deleteGuildSoundboardSound(guildId, id); load() } }) { Icon(Icons.Default.Delete, "Excluir") } },
            )
        }
    }
    pendingFile?.let { data ->
        InputDialog("Nome do som", "Nome (2-32 caracteres)", confirm = "Enviar", onDismiss = { pendingFile = null }) { name ->
            Client.act("Som adicionado") { Endpoints.createGuildSoundboardSound(guildId, json("name" to name.take(32), "sound" to data, "volume" to 1.0)); pendingFile = null; load() }
        }
    }
}

// ---------------------------------------------------------------- Impulsos

@Composable
fun BoostsPage(g: Guild) {
    val s = Client.store
    val list = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(g.id) {
        runCatching { Endpoints.listPremiumGuildSubscriptions(g.id).arr().map { it.also { b -> b.optJSONObject("user")?.let(s::putUser) } } }
            .onSuccess { list.addAll(it) }.onFailure { Client.toast(Client.errorText(it)) }
        loading = false
    }
    LazyColumn {
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.RocketLaunch, null, tint = androidx.compose.ui.graphics.Color(0xFFFF73FA), modifier = Modifier.padding(end = 12.dp))
                    Column {
                        Text("Nível ${g.premiumTier}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${g.premiumCount} impulsos · próximo nível em ${listOf(2, 7, 14).firstOrNull { it > g.premiumCount }?.let { it - g.premiumCount } ?: 0}")
                    }
                }
            }
        }
        if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Ninguém impulsiona este servidor ainda.") }
        items(list, key = { it.optString("id") }) { b ->
            val u = s.users[b.id("user_id")]
            ListItem(headlineContent = { Text(u?.displayName ?: b.optString("user_id")) }, supportingContent = { Text(if (b.optBoolean("ended")) "Encerrado" else "Ativo") }, leadingContent = { Avatar(u, 40.dp) })
        }
    }
}

// ---------------------------------------------------------------- Estatísticas

@Composable
fun AnalyticsPage(guildId: Long) {
    var engagement by remember { mutableStateOf<List<JSONObject>?>(null) }
    var growth by remember { mutableStateOf<List<JSONObject>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(guildId) {
        val q = mapOf("interval" to 1)
        runCatching { engagement = Endpoints.listGuildEngagementOverview(guildId, q).arr().map { it } }.onFailure { error = Client.errorText(it) }
        runCatching { growth = Endpoints.listGuildGrowthActivationOverview(guildId, q).arr().map { it } }
    }
    // Lê o estado aqui fora: a lista é montada a partir de valores fixos desta composição.
    val eng = engagement
    val gro = growth
    val err = error
    LazyColumn {
        if (err != null && eng == null) { item { Empty("Estatísticas indisponíveis: $err\n(o Discord libera para servidores com mais de 500 membros ou de comunidade)") }; return@LazyColumn }
        if (eng == null) { item { Loading() }; return@LazyColumn }
        val e = eng
        item { SectionLabel("Engajamento (últimos ${e.size} dias)") }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Visitantes", e.sumOf { it.optInt("visitors") }, Modifier.weight(1f))
                StatTile("Falaram", e.sumOf { it.optInt("communicators") }, Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Mensagens", e.sumOf { it.optInt("messages") }, Modifier.weight(1f))
                StatTile("Min. em voz", e.sumOf { it.optInt("speaking_minutes") }, Modifier.weight(1f))
            }
        }
        item { Bars("Mensagens por dia", e.map { it.optInt("messages") }) }
        gro?.let { gr ->
            item { SectionLabel("Crescimento") }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Novos membros", gr.sumOf { it.optInt("new_members") }, Modifier.weight(1f))
                    StatTile("Novos que falaram", gr.sumOf { it.optInt("new_communicators") }, Modifier.weight(1f))
                }
            }
            item { Bars("Novos membros por dia", gr.map { it.optInt("new_members") }) }
        }
    }
}

@Composable
private fun StatTile(label: String, value: Int, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text("%,d".format(value).replace(',', '.'), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Barras simples, uma por dia. */
@Composable
private fun Bars(title: String, values: List<Int>) {
    if (values.isEmpty()) return
    val max = values.max().coerceAtLeast(1)
    Column(Modifier.padding(12.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth().height(96.dp).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
            values.forEach { v ->
                Box(Modifier.weight(1f).fillMaxHeight(v / max.toFloat()).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)))
            }
        }
    }
}

// ---------------------------------------------------------------- Banimento em massa

@Composable
fun BulkBanDialog(guildId: Long, onDismiss: () -> Unit, onDone: () -> Unit) {
    var ids by remember { mutableStateOf("") }
    var deleteDays by remember { mutableStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("Banir vários") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(ids, { ids = it }, label = { Text("IDs de usuário (um por linha, até 200)") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                Text("Apagar mensagens dos últimos:")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(0 to "Nada", 1 to "1 dia", 7 to "7 dias").forEach { (d, l) -> FilterChip(deleteDays == d, { deleteDays = d }, label = { Text(l) }) } }
            }
        },
        confirmButton = {
            Button(onClick = {
                val list = ids.split(Regex("[\\s,;]+")).mapNotNull { it.trim().toLongOrNull()?.toString() }.distinct().take(200)
                if (list.isEmpty()) { Client.toast("Nenhum ID válido"); return@Button }
                Client.act {
                    val r = Endpoints.bulkGuildBan(guildId, json("user_ids" to list.toJsonArray(), "delete_message_seconds" to deleteDays * 86400)).obj()
                    Client.toast("Banidos: ${r.optJSONArray("banned_users")?.length() ?: 0} · falharam: ${r.optJSONArray("failed_users")?.length() ?: 0}")
                    onDone()
                }
            }) { Text("Banir") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ---------------------------------------------------------------- Tags de fórum

@Composable
fun ForumTagsSection(channelId: Long) {
    val s = Client.store
    val ch = s.channels[channelId] ?: return
    if (ch.type != ChannelType.FORUM && ch.type != ChannelType.MEDIA) return
    var edit by remember { mutableStateOf<ForumTag?>(null) }
    var create by remember { mutableStateOf(false) }
    fun apply(r: Any?) { (r as? JSONObject)?.let { s.channels[channelId] = app.metrocord.data.Channel.parse(it, ch.guildId) } }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Tags do fórum", Modifier.weight(1f))
            IconButton(onClick = { create = true }) { Icon(Icons.Default.Add, "Nova tag") }
        }
        if (ch.availableTags.isEmpty()) Text("Nenhuma tag.", modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        ch.availableTags.forEach { t ->
            ListItem(
                headlineContent = { Text((t.emojiName?.plus(" ") ?: "") + t.name) },
                supportingContent = if (t.moderated) ({ Text("Só moderadores podem aplicar") }) else null,
                trailingContent = { IconButton(onClick = { Client.act("Tag excluída") { apply(Endpoints.deleteChannelTag(channelId, t.id)) } }) { Icon(Icons.Default.Delete, "Excluir tag") } },
                modifier = Modifier.clickable { edit = t },
            )
        }
    }
    if (create) TagDialog(null, { create = false }) { body -> Client.act("Tag criada") { apply(Endpoints.createChannelTag(channelId, body)) } }
    edit?.let { t -> TagDialog(t, { edit = null }) { body -> Client.act("Tag salva") { apply(Endpoints.modifyChannelTag(channelId, t.id, body)) } } }
}

@Composable
private fun TagDialog(tag: ForumTag?, onDismiss: () -> Unit, onSave: (JSONObject) -> Unit) {
    var name by remember { mutableStateOf(tag?.name ?: "") }
    var emoji by remember { mutableStateOf(tag?.emojiName ?: "") }
    var moderated by remember { mutableStateOf(tag?.moderated ?: false) }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(if (tag == null) "Nova tag" else "Editar tag") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it.take(20) }, label = { Text("Nome") }, singleLine = true)
                OutlinedTextField(emoji, { emoji = it.take(8) }, label = { Text("Emoji (opcional)") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Só moderadores", Modifier.weight(1f)); Switch(moderated, { moderated = it }) }
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank(), onClick = { onSave(json("name" to name.trim(), "emoji_name" to emoji.ifBlank { null }, "emoji_id" to tag?.emojiId?.toString(), "moderated" to moderated)); onDismiss() }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
