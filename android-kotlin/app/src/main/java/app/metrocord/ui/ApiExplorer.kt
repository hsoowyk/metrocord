package app.metrocord.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.metrocord.net.ApiException
import app.metrocord.net.Rest
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/** Um endpoint da documentação do discord.food (assets/endpoints.tsv). */
data class DocEndpoint(val group: String, val method: String, val path: String, val name: String) {
    val params: List<String> get() = Regex("\\{([^}]+)\\}").findAll(path).map { it.groupValues[1] }.toList()
    val section: String get() = group.substringAfter('_').replace('-', ' ').replaceFirstChar { it.uppercase() }
}

object DocEndpoints {
    @Volatile private var cache: List<DocEndpoint>? = null
    fun all(ctx: android.content.Context): List<DocEndpoint> = cache ?: ctx.assets.open("endpoints.tsv").bufferedReader().readLines()
        .mapNotNull { l -> l.split('\t').takeIf { it.size >= 4 }?.let { DocEndpoint(it[0], it[1], it[2], it[3]) } }.also { cache = it }
}

private fun pretty(v: Any?): String = when (v) {
    null -> "(sem conteúdo — 204)"
    is JSONObject -> v.toString(2)
    is JSONArray -> v.toString(2)
    else -> v.toString()
}

/**
 * Explorador da API: lista todos os endpoints documentados, preenche os parâmetros da rota,
 * consulta e corpo JSON, e mostra a resposta. Dá acesso a tudo o que não tem tela própria.
 */
@Composable
fun ApiExplorerScreen(app: AppState) {
    val ctx = LocalContext.current
    val all = remember { DocEndpoints.all(ctx) }
    var query by remember { mutableStateOf("") }
    var method by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<DocEndpoint?>(null) }
    val sel = selected
    if (sel != null) {
        androidx.activity.compose.BackHandler { selected = null }
        EndpointRunner(sel) { selected = null }
        return
    }
    SubScreen("Explorador da API", { app.pop() }, subtitle = "${all.size} endpoints do discord.food") { pad ->
        Column(Modifier.padding(pad)) {
            OutlinedTextField(
                query, { query = it }, placeholder = { Text("Buscar por nome ou rota") }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("GET", "POST", "PUT", "PATCH", "DELETE").forEach { m -> FilterChip(method == m, { method = if (method == m) null else m }, label = { Text(m) }) }
            }
            val q = query.trim().lowercase()
            val list = all.filter { (method == null || it.method == method) && (q.isEmpty() || it.name.lowercase().contains(q) || it.path.lowercase().contains(q) || it.section.lowercase().contains(q)) }
            LazyColumn(Modifier.fillMaxSize()) {
                if (list.isEmpty()) item { Empty("Nenhum endpoint encontrado.") }
                var last: String? = null
                list.forEach { e ->
                    if (e.section != last) { last = e.section; item(key = "s" + e.group) { SectionLabel(e.section) } }
                    item(key = e.method + e.path) {
                        ListItem(
                            headlineContent = { Text(e.name) },
                            supportingContent = { Text("${e.method} ${e.path}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.clickable { selected = e },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EndpointRunner(e: DocEndpoint, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val values = remember(e) { mutableStateMapOf<String, String>() }
    var queryText by remember(e) { mutableStateOf("") }
    var body by remember(e) { mutableStateOf(if (e.method in setOf("POST", "PATCH", "PUT")) "{\n  \n}" else "") }
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    SubScreen(e.name, onBack, subtitle = e.section) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${e.method} ${e.path}", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            e.params.forEach { p ->
                OutlinedTextField(values[p].orEmpty(), { values[p] = it.trim() }, label = { Text(p) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            OutlinedTextField(queryText, { queryText = it }, label = { Text("Consulta (chave=valor&…)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (e.method != "GET") OutlinedTextField(
                body, { body = it }, label = { Text("Corpo JSON") }, textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
            )
            Button(enabled = !running && e.params.all { !values[it].isNullOrBlank() }, onClick = {
                running = true; result = null; status = null
                scope.launch {
                    val path = e.path.replace(Regex("\\{([^}]+)\\}")) { m -> Rest.enc(values[m.groupValues[1]].orEmpty()) }.substringBefore('?')
                    val q = queryText.split('&').filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') as Any? }
                    val parsed = body.trim().takeIf { it.isNotEmpty() && it != "{}" && e.method != "GET" }?.let { runCatching { JSONTokener(it).nextValue() }.getOrNull() }
                    runCatching { Rest.request(e.method, path, parsed ?: if (e.method in setOf("POST", "PATCH")) JSONObject() else null, query = q) }
                        .onSuccess { status = "Sucesso"; result = pretty(it) }
                        .onFailure { t -> status = if (t is ApiException) "Erro ${t.status} (código ${t.code})" else "Falha"; result = (t as? ApiException)?.body?.toString(2) ?: t.message }
                    running = false
                }
            }) { Text(if (running) "Enviando…" else "Enviar") }
            status?.let { st ->
                Row { Text(st, fontWeight = FontWeight.Bold, color = if (st == "Sucesso") StatusOnline else MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                    IconButton(onClick = { copy(ctx, result.orEmpty(), "Resposta copiada") }) { Icon(Icons.Default.ContentCopy, "Copiar resposta") } }
            }
            result?.let {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    SelectionContainer { Text(it.take(60_000), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp)) }
                }
            }
        }
    }
}
