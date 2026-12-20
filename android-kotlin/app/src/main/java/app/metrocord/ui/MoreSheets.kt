package app.metrocord.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.metrocord.Client
import app.metrocord.data.User
import app.metrocord.net.Api
import app.metrocord.net.Endpoints
import app.metrocord.net.id
import app.metrocord.net.ids
import app.metrocord.net.map
import org.json.JSONObject

/** Resumos automáticos da conversa (quando o servidor tem o recurso). Tocar pula para o início do trecho. */
@Composable
fun SummariesSheet(app: AppState, channelId: Long, onDismiss: () -> Unit) {
    val s = Client.store
    val list = remember { mutableStateListOf<JSONObject>() }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(channelId) {
        runCatching { (Endpoints.listConversationSummaries(channelId) as? JSONObject)?.optJSONArray("summaries").map { it } }
            .onSuccess { list.addAll(it.orEmpty().reversed()) }.onFailure { Client.toast(Client.errorText(it)) }
        loading = false
    }
    Sheet(onDismiss) {
        Text("Resumos da conversa", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
        LazyColumn(Modifier.heightIn(max = 560.dp)) {
            if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhum resumo. O Discord só gera resumos em alguns servidores.") }
            items(list, key = { it.optString("id") }) { sm ->
                Surface(
                    shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clickable { onDismiss(); app.openChannel(channelId, jump = sm.id("start_id")) },
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(sm.optString("topic"), fontWeight = FontWeight.Bold)
                        Text(sm.optString("summ_short"), style = MaterialTheme.typography.bodyMedium)
                        Text("${sm.optInt("count")} mensagens · " + sm.ids("people").take(5).joinToString(", ") { s.displayName(it, s.channels[channelId]?.guildId) },
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Quem está na thread. */
@Composable
fun ThreadMembersSheet(app: AppState, threadId: Long, onDismiss: () -> Unit) {
    val s = Client.store
    val guildId = s.channels[threadId]?.guildId
    val list = remember { mutableStateListOf<User>() }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(threadId) {
        runCatching { Api.threadMembers(threadId).map { m -> m.optJSONObject("member")?.optJSONObject("user")?.let(s::putUser) ?: s.users[m.id("user_id")] } }
            .onSuccess { list.addAll(it.filterNotNull()) }.onFailure { Client.toast(Client.errorText(it)) }
        loading = false
    }
    Sheet(onDismiss) {
        Text("Membros da thread — ${list.size}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
        LazyColumn(Modifier.heightIn(max = 520.dp)) {
            if (loading) item { Loading() }
            items(list, key = { it.id }) { u ->
                ListItem(headlineContent = { Text(s.displayName(u.id, guildId)) }, leadingContent = { Avatar(u, 36.dp) }, modifier = Modifier.clickable { onDismiss(); app.show(Overlay.Profile(u.id, guildId)) })
            }
        }
    }
}

/** Quem votou numa resposta de enquete. */
@Composable
fun PollVotersDialog(channelId: Long, messageId: Long, answerId: Int, title: String, guildId: Long?, onDismiss: () -> Unit) {
    val s = Client.store
    val list = remember { mutableStateListOf<User>() }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(answerId) {
        runCatching { Api.pollVoters(channelId, messageId, answerId).optJSONArray("users").map { s.putUser(it) } }.onSuccess { list.addAll(it) }.onFailure { Client.toast(Client.errorText(it)) }
        loading = false
    }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                if (loading) item { Loading() } else if (list.isEmpty()) item { Text("Ninguém votou nesta resposta.") }
                items(list, key = { it.id }) { u -> Row { ListItem(headlineContent = { Text(s.displayName(u.id, guildId)) }, leadingContent = { Avatar(u, 32.dp) }) } }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}
