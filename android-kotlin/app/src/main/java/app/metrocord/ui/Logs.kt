package app.metrocord.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.metrocord.BuildConfig
import app.metrocord.Client
import app.metrocord.Log
import app.metrocord.net.Rest
import kotlinx.coroutines.delay

/** Depurador: logs do app (REST, Gateway, erros) e o estado interno do cliente. */
@Composable
fun LogsScreen(app: AppState) {
    var tab by remember { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    SubScreen("Depuração", { app.pop() }, actions = {
        IconButton(onClick = { copy(ctx, Log.entries.takeLast(400).joinToString("\n"), "Logs copiados") }) { Icon(Icons.Default.ContentCopy, "Copiar") }
        IconButton(onClick = {
            Client.act {
                val text = Client.io { Log.export(ctx).readText() }.takeLast(400_000)
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, "Logs do Metrocord").putExtra(Intent.EXTRA_TEXT, text), "Compartilhar logs"))
            }
        }) { Icon(Icons.Default.Share, "Compartilhar") }
        IconButton(onClick = { Log.clear() }) { Icon(Icons.Default.DeleteSweep, "Limpar") }
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(tab == 0, { tab = 0 }, text = { Text("Logs") })
                Tab(tab == 1, { tab = 1 }, text = { Text("Estado") })
            }
            if (tab == 0) LogList() else StatePanel()
        }
    }
}

@Composable
private fun LogList() {
    var level by remember { mutableStateOf(Log.Level.D) }
    var filter by remember { mutableStateOf("") }
    var follow by remember { mutableStateOf(true) }
    var verbose by remember { mutableStateOf(Log.verbose) }
    val entries = Log.entries.filter { it.level >= level && (filter.isBlank() || it.tag.contains(filter, true) || it.msg.contains(filter, true)) }
    val state = rememberLazyListState()
    LaunchedEffect(entries.size, follow) { if (follow && entries.isNotEmpty()) state.scrollToItem(entries.lastIndex) }
    Column {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Log.Level.V to "Tudo", Log.Level.D to "Debug", Log.Level.I to "Info", Log.Level.W to "Avisos", Log.Level.E to "Erros").forEach { (l, label) ->
                FilterChip(level == l, { level = l }, { Text(label) })
            }
            FilterChip(follow, { follow = !follow }, { Text("Seguir") })
        }
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(filter, { filter = it }, placeholder = { Text("Filtrar (ex.: gateway, rest, 429)") }, singleLine = true, modifier = Modifier.weight(1f))
            Column(Modifier.padding(start = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Switch(verbose, { verbose = it; Log.verbose = it; Client.prefs.verboseLog = it })
                Text("Eventos", style = MaterialTheme.typography.labelSmall)
            }
        }
        SelectionContainer {
            LazyColumn(state = state, modifier = Modifier.fillMaxSize().padding(top = 4.dp)) {
                items(entries, key = { System.identityHashCode(it) }) { e ->
                    val color = when (e.level) {
                        Log.Level.E -> MaterialTheme.colorScheme.error
                        Log.Level.W -> Color(0xFFE0A100)
                        Log.Level.I -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Text(
                        e.toString(), color = color, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 14.sp,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatePanel() {
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1000); tick++ } }
    val s = Client.store
    @Suppress("UNUSED_EXPRESSION") tick
    val rows = listOf(
        "Versão" to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        "Android" to "${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}) · ${android.os.Build.MODEL}",
        "Gateway" to "${Client.connection}${Client.connectionError?.let { " · $it" } ?: ""}",
        "Sessão" to (s.sessionId ?: "—"),
        "Build do cliente" to Rest.buildNumber.toString(),
        "Em primeiro plano" to Client.foreground.toString(),
        "Canal visível" to (Client.visibleChannel?.let { "${s.channels[it]?.let(s::channelName) ?: "?"} ($it)" } ?: "—"),
        "Usuário" to (s.me?.let { "${it.username} (${it.id})" } ?: "—"),
        "Servidores" to s.guilds.size.toString(),
        "Canais" to s.channels.size.toString(),
        "Usuários em cache" to s.users.size.toString(),
        "Membros em cache" to s.members.values.sumOf { it.size }.toString(),
        "Canais com mensagens" to s.messages.count { it.value.isNotEmpty() }.toString(),
        "Mensagens em cache" to s.messages.values.sumOf { it.size }.toString(),
        "Presenças" to s.presences.size.toString(),
        "Read states" to s.readStates.size.toString(),
        "Memória" to Runtime.getRuntime().let { "${(it.totalMemory() - it.freeMemory()) / 1_048_576} MB usados de ${it.maxMemory() / 1_048_576} MB" },
    )
    Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
        rows.forEach { (k, v) -> KeyValue(k, v) }
        SectionLabel("Eventos do Gateway recebidos")
        s.eventCounts.entries.sortedByDescending { it.value }.forEach { (k, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                Text(k, Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                Text(v.toString(), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
        }
    }
}

/** Mostra o crash da execução anterior, se houver. */
@Composable
fun CrashReportDialog(text: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("O Metrocord fechou inesperadamente") },
        text = {
            Column {
                Text("Copie ou compartilhe o relatório abaixo para ajudar a corrigir o problema.", Modifier.padding(bottom = 8.dp))
                SelectionContainer {
                    Text(
                        text, fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 12.sp,
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(6.dp).verticalScroll(rememberScrollState()),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Compartilhar relatório"))
                onDismiss()
            }) { Text("Compartilhar") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { copy(ctx, text, "Relatório copiado") }) { Text("Copiar") }
                TextButton(onClick = onDismiss) { Text("Fechar") }
            }
        },
    )
}
