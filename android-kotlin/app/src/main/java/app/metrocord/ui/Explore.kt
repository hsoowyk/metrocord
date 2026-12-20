package app.metrocord.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.metrocord.Client
import app.metrocord.data.Perm
import app.metrocord.net.Endpoints
import app.metrocord.net.Rest
import app.metrocord.net.json
import app.metrocord.net.map
import app.metrocord.net.str
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import org.json.JSONObject

private fun Any?.obj(): JSONObject = this as? JSONObject ?: JSONObject()
private fun JSONObject.txt(k: String) = str(k)?.takeIf { it.isNotBlank() && it != "null" }

/** Local de onde partem as ações de missão (tela de missões no celular). */
private const val QUEST_HOME_MOBILE = 12

// ---------------------------------------------------------------- Missões

@Composable
fun QuestsScreen(app: AppState) {
    val list = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(true) }
    var blocked by remember { mutableStateOf<String?>(null) }
    suspend fun load() {
        runCatching { Endpoints.listCurrentUserQuests().obj() }.onSuccess { r ->
            list.clear(); list.addAll(r.optJSONArray("quests").map { it }.sortedBy { it.optJSONObject("user_status")?.txt("claimed_at") != null })
            blocked = r.txt("quest_enrollment_blocked_until")
        }.onFailure { Client.toast(Client.errorText(it)) }
        loading = false
    }
    LaunchedEffect(Unit) { load() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    SubScreen("Missões", { app.pop() }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            blocked?.let { item { Text("Novas missões liberadas a partir de ${it.take(10)}", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) } }
            if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhuma missão disponível agora.") }
            items(list, key = { it.optString("id") }) { q -> QuestCard(q) { scope.launchSafe { load() } } }
        }
    }
}

@Composable
private fun QuestCard(q: JSONObject, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val cfg = q.optJSONObject("config") ?: JSONObject()
    val msgs = cfg.optJSONObject("messages") ?: JSONObject()
    val status = q.optJSONObject("user_status")
    val reward = cfg.optJSONObject("rewards_config")?.optJSONArray("rewards")?.optJSONObject(0)
    val tasks = cfg.optJSONObject("task_config_v2")?.optJSONObject("tasks") ?: cfg.optJSONObject("task_config")?.optJSONObject("tasks")
    val task = tasks?.keys()?.asSequence()?.firstOrNull()?.let { k -> k to tasks.optJSONObject(k) }
    val progress = task?.let { (k, t) -> (status?.optJSONObject("progress")?.optJSONObject(k)?.optDouble("value", 0.0) ?: 0.0) / (t?.optDouble("target", 1.0) ?: 1.0) }?.toFloat()?.coerceIn(0f, 1f) ?: 0f
    val hero = cfg.optJSONObject("assets")?.txt("hero")
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column {
            hero?.let { h -> AsyncImage(if (h.startsWith("http")) h else "${Rest.CDN}/${if (h.startsWith("quests/")) h else "quests/${q.optString("id")}/$h"}", null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(120.dp)) }
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(msgs.optString("game_publisher"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(msgs.optString("quest_name"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                reward?.optJSONObject("messages")?.txt("name")?.let { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.EmojiEvents, null, Modifier.size(16.dp)); Text(" $it") } }
                task?.second?.let { t ->
                    Text(questTaskLabel(t.optString("type"), t.optInt("target")), style = MaterialTheme.typography.bodyMedium)
                    if (status?.txt("enrolled_at") != null) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
                }
                Text("Termina em ${cfg.optString("expires_at").take(10)}", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when {
                        status?.txt("claimed_at") != null -> {
                            Text("Recompensa resgatada ✓", color = StatusOnline, fontWeight = FontWeight.Bold)
                            reward?.txt("redemption_link")?.let { url -> TextButton(onClick = { openUrl(ctx, url) }) { Text("Abrir recompensa") } }
                        }
                        status?.txt("completed_at") != null -> Button(onClick = {
                            val platform = cfg.optJSONObject("rewards_config")?.optJSONArray("platforms")?.optInt(0, 0) ?: 0
                            Client.act("Recompensa resgatada!") { Endpoints.claimQuestReward(q.optString("id").toLong(), json("location" to QUEST_HOME_MOBILE, "platform" to platform)); onChanged() }
                        }) { Text("Resgatar recompensa") }
                        status?.txt("enrolled_at") != null -> Text("Em andamento — ${(progress * 100).toInt()}%", color = MaterialTheme.colorScheme.primary)
                        else -> FilledTonalButton(onClick = { Client.act("Missão aceita") { Endpoints.acceptQuest(q.optString("id").toLong(), json("location" to QUEST_HOME_MOBILE)); onChanged() } }) { Text("Aceitar missão") }
                    }
                }
            }
        }
    }
}

private fun questTaskLabel(type: String, target: Int) = when (type) {
    "WATCH_VIDEO", "WATCH_VIDEO_ON_MOBILE" -> "Assistir ao vídeo (${target}s)"
    "PLAY_ON_DESKTOP", "PLAY_ON_XBOX", "PLAY_ON_PLAYSTATION", "PLAY_ACTIVITY" -> "Jogar por ${target / 60} min"
    "STREAM_ON_DESKTOP" -> "Transmitir o jogo por ${target / 60} min"
    else -> type.lowercase().replace('_', ' ')
}

// ---------------------------------------------------------------- Diretório de aplicativos

@Composable
fun AppDirectoryScreen(app: AppState, guildId: Long?) {
    var query by remember { mutableStateOf("") }
    val results = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(true) }
    var adding by remember { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(query) {
        if (query.isNotEmpty()) delay(350)
        loading = true
        runCatching { Endpoints.searchApplicationsDirectory(mapOf("query" to query.ifBlank { null }, "page_size" to 30, "guild_id" to guildId?.toString(), "locale" to "pt-BR")).obj() }
            .onSuccess { r -> results.clear(); results.addAll(r.optJSONArray("results").map { it.optJSONObject("data") ?: it }) }
            .onFailure { Client.toast(Client.errorText(it)) }
        loading = false
    }
    SubScreen("Aplicativos", { app.pop() }, subtitle = "Diretório de apps do Discord") { pad ->
        Column(Modifier.padding(pad)) {
            OutlinedTextField(query, { query = it }, placeholder = { Text("Buscar bots e apps") }, singleLine = true, leadingIcon = { Icon(Icons.Default.Search, null) },
                shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().padding(12.dp))
            LazyColumn(Modifier.fillMaxSize()) {
                if (loading) item { Loading() } else if (results.isEmpty()) item { Empty("Nada encontrado.") }
                items(results, key = { it.optString("id") }) { a ->
                    ListItem(
                        headlineContent = { Text(a.optString("name"), fontWeight = FontWeight.Bold) },
                        supportingContent = { Text(a.txt("description") ?: a.optJSONObject("directory_entry")?.txt("short_description") ?: "", maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        leadingContent = {
                            val icon = a.txt("icon")
                            if (icon != null) AsyncImage("${Rest.CDN}/app-icons/${a.optString("id")}/$icon.webp?size=96", null, Modifier.size(44.dp))
                            else Icon(Icons.Default.Apps, null, Modifier.size(44.dp))
                        },
                        modifier = Modifier.clickable { adding = a },
                    )
                }
            }
        }
    }
    adding?.let { a -> AddAppDialog(a, guildId) { adding = null } }
}

/** Adicionar um app a um servidor (bot) ou à sua conta (comandos em qualquer lugar). */
@Composable
fun AddAppDialog(a: JSONObject, guildId: Long?, onDismiss: () -> Unit) {
    val s = Client.store
    var pickGuild by remember { mutableStateOf(false) }
    val id = a.optString("id")
    val install = a.optJSONObject("install_params")
    val userInstall = a.optJSONObject("integration_types_config")?.has("1") == true
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(a.optString("name")) },
        text = { Text(a.txt("description") ?: "Sem descrição.", maxLines = 8, overflow = TextOverflow.Ellipsis) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                Button(onClick = { if (guildId != null && s.can(guildId, null, Perm.MANAGE_GUILD)) authorize(id, guildId, install, onDismiss) else pickGuild = true }) { Text("Adicionar a um servidor") }
                if (userInstall) TextButton(onClick = {
                    Client.act("Adicionado à sua conta") {
                        Endpoints.createOAuth2Authorization(json("authorize" to true, "integration_type" to 1), mapOf("client_id" to id, "scope" to "applications.commands"))
                        onDismiss()
                    }
                }) { Text("Adicionar à minha conta") }
                TextButton(onClick = onDismiss) { Text("Fechar") }
            }
        },
    )
    if (pickGuild) GuildPickerDialog("Adicionar a qual servidor?", { pickGuild = false }) { g ->
        if (!s.can(g, null, Perm.MANAGE_GUILD)) Client.toast("Você precisa de \"Gerenciar servidor\" nesse servidor") else { pickGuild = false; authorize(id, g, install, onDismiss) }
    }
}

private fun authorize(appId: String, guildId: Long, install: JSONObject?, done: () -> Unit) {
    val scopes = install?.optJSONArray("scopes")?.let { sc -> (0 until sc.length()).joinToString(" ") { sc.optString(it) } }?.ifBlank { null } ?: "bot applications.commands"
    Client.act("App adicionado ao servidor") {
        Endpoints.createOAuth2Authorization(
            json("authorize" to true, "guild_id" to guildId.toString(), "permissions" to (install?.optString("permissions")?.ifBlank { null } ?: "0"), "integration_type" to 0),
            mapOf("client_id" to appId, "scope" to scopes),
        )
        done()
    }
}
