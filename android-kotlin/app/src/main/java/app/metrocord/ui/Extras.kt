package app.metrocord.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.metrocord.Client
import app.metrocord.Log
import app.metrocord.data.Channel
import app.metrocord.data.Overwrite
import app.metrocord.data.Perm
import app.metrocord.net.Api
import app.metrocord.net.ApiException
import app.metrocord.net.map
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import kotlin.math.sqrt

// ===========================================================================
// Mensagens de voz
// ===========================================================================

/** Grava áudio Opus em OGG (o formato que o Discord usa para mensagens de voz). Requer Android 10+. */
class VoiceRecorder(private val ctx: Context) {
    private var rec: MediaRecorder? = null
    private var file: File? = null
    private var started = 0L
    /** Amplitudes (0..1) amostradas a cada 100 ms: viram a forma de onda. */
    val levels = mutableStateListOf<Float>()
    var recording by mutableStateOf(false); private set

    fun start(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            val f = File(ctx.cacheDir, "voice-${System.currentTimeMillis()}.ogg")
            @Suppress("DEPRECATION")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(ctx) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.OGG)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.OPUS)
            r.setAudioChannels(1)
            r.setAudioSamplingRate(48_000)
            r.setAudioEncodingBitRate(32_000)
            r.setOutputFile(f.absolutePath)
            r.prepare(); r.start()
            rec = r; file = f; started = System.currentTimeMillis(); levels.clear(); recording = true
            Log.i("voice", "gravando")
            true
        } catch (e: Exception) {
            Log.e("voice", "não foi possível gravar: ${e.message}")
            cancel(); false
        }
    }

    fun sample() { rec?.let { r -> levels += (sqrt(runCatching { r.maxAmplitude }.getOrDefault(0) / 32767f)).coerceIn(0f, 1f) } }
    val elapsedMs get() = if (recording) System.currentTimeMillis() - started else 0L

    /** Para e devolve (arquivo, duração em segundos, forma de onda ≤256 bytes); null se curto demais. */
    fun finish(): Triple<File, Double, ByteArray>? {
        val r = rec ?: return null
        val f = file ?: return null
        val dur = (System.currentTimeMillis() - started) / 1000.0
        val ok = runCatching { r.stop() }.isSuccess
        r.release(); rec = null; recording = false
        if (!ok || dur < 0.8 || f.length() == 0L) { f.delete(); return null }
        return Triple(f, dur, waveform(levels.toList()))
    }

    fun cancel() {
        rec?.let { runCatching { it.stop() }; it.release() }
        rec = null; recording = false
        file?.delete(); file = null
    }

    companion object {
        fun waveform(levels: List<Float>): ByteArray {
            if (levels.isEmpty()) return ByteArray(1)
            val n = minOf(256, levels.size)
            return ByteArray(n) { i ->
                val from = i * levels.size / n; val to = maxOf(from + 1, (i + 1) * levels.size / n)
                (levels.subList(from, to).max() * 255).toInt().coerceIn(0, 255).toByte()
            }
        }
    }
}

/** Barra de gravação que substitui o campo de texto enquanto grava. */
@Composable
fun VoiceRecordBar(rec: VoiceRecorder, onCancel: () -> Unit, onSend: () -> Unit) {
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(rec.recording) { while (rec.recording) { rec.sample(); tick = rec.elapsedMs; delay(100) } }
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onCancel) { Icon(Icons.Default.Delete, "Descartar gravação", tint = MaterialTheme.colorScheme.error) }
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.weight(1f).height(48.dp)) {
            Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error))
                Text("  %d:%02d".format(tick / 60_000, tick / 1000 % 60), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(10.dp))
                val color = MaterialTheme.colorScheme.primary
                Canvas(Modifier.weight(1f).height(28.dp)) {
                    val bars = rec.levels.takeLast((size.width / 6.dp.toPx()).toInt().coerceAtLeast(1))
                    val w = 3.dp.toPx()
                    bars.forEachIndexed { i, v ->
                        val h = (size.height * v).coerceAtLeast(3.dp.toPx())
                        drawRoundRect(color, Offset(i * 6.dp.toPx(), (size.height - h) / 2), Size(w, h), CornerRadius(w / 2))
                    }
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        FilledIconButton(onClick = onSend, modifier = Modifier.size(48.dp)) { Icon(Icons.AutoMirrored.Filled.Send, "Enviar mensagem de voz") }
    }
}

/** Lança a permissão de microfone quando preciso e começa a gravar. */
@Composable
fun rememberVoiceStarter(rec: VoiceRecorder): () -> Unit {
    val ctx = LocalContext.current
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { if (!rec.start()) Client.toast("Não foi possível usar o microfone") } else Client.toast("Permissão de microfone negada")
    }
    DisposableEffect(rec) { onDispose { rec.cancel() } }
    return {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            if (!rec.start()) Client.toast("Não foi possível usar o microfone")
        } else perm.launch(Manifest.permission.RECORD_AUDIO)
    }
}

// ===========================================================================
// GIFs e figurinhas
// ===========================================================================

private class Gif(val id: String, val url: String, val preview: String, val w: Int, val h: Int)

private fun parseGifs(a: JSONArray) = a.map { Gif(it.optString("id"), it.optString("url"), it.optString("preview").ifBlank { it.optString("gif_src") }, it.optInt("width", 1), it.optInt("height", 1)) }
    .filter { it.url.isNotBlank() && it.preview.isNotBlank() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GifStickerSheet(guildId: Long?, onDismiss: () -> Unit, onGif: (String) -> Unit, onSticker: (Long) -> Unit) {
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        GifStickerContent(guildId, onGif, onSticker)
    }
}

@Composable
fun GifStickerContent(guildId: Long?, onGif: (String) -> Unit, onSticker: (Long) -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    Column {
        PrimaryTabRow(tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("GIFs") })
            Tab(tab == 1, { tab = 1 }, text = { Text("Figurinhas") })
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 420.dp)) {
            if (tab == 0) GifTab(onGif) else StickerTab(guildId, onSticker)
        }
    }
}

@Composable
private fun GifTab(onGif: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Gif>?>(null) }
    var categories by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    // Categoria tocada pesquisa na hora; só a digitação espera o usuário parar.
    var immediate by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        runCatching { Api.gifTrending() }.onSuccess { o -> categories = o.optJSONArray("categories").map { it.optString("name") to it.optString("src") } }
            .onFailure { error = it.message }
    }
    LaunchedEffect(q) {
        results = null; error = null
        if (q.isBlank()) return@LaunchedEffect
        if (!immediate) delay(350)
        immediate = false
        runCatching { if (q == TRENDING) Api.gifTrendingGifs() else Api.gifSearch(q) }.onSuccess { results = parseGifs(it) }.onFailure { error = it.message }
    }
    Column {
        OutlinedTextField(
            if (q == TRENDING) "" else q, { q = it }, placeholder = { Text("Pesquisar no Tenor") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = { if (q.isNotEmpty()) IconButton(onClick = { q = "" }) { Icon(Icons.Default.Close, "Limpar") } },
            modifier = Modifier.fillMaxWidth().padding(12.dp),
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
        when {
            q.isBlank() -> LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxWidth().heightIn(max = 520.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
                item { GifCategory("Em alta", null, Icons.Default.TrendingUp) { immediate = true; q = TRENDING } }
                items(categories, key = { it.first }) { (name, src) -> GifCategory(name, src, null) { immediate = true; q = name } }
            }
            results == null -> Loading()
            results!!.isEmpty() -> Text("Nenhum GIF encontrado.", Modifier.padding(16.dp))
            else -> LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxWidth().heightIn(max = 520.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
                items(results!!, key = { it.id + it.url }) { g ->
                    AsyncImage(
                        g.preview, "GIF ${g.id}", contentScale = ContentScale.Crop,
                        modifier = Modifier.padding(4.dp).fillMaxWidth().aspectRatio((g.w.toFloat() / g.h.coerceAtLeast(1)).coerceIn(0.6f, 2.2f)).clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onGif(g.url); val term = q; Client.act { Api.gifSelect(g.id, term) } },
                    )
                }
            }
        }
    }
}

private const val TRENDING = "\u0000trending"

@Composable
private fun GifCategory(name: String, src: String?, icon: androidx.compose.ui.graphics.vector.ImageVector?, onClick: () -> Unit) {
    Box(Modifier.padding(4.dp).fillMaxWidth().aspectRatio(1.8f).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primaryContainer).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        if (src != null) AsyncImage(src, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (src != null) 0.45f else 0f)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            icon?.let { Icon(it, null, tint = if (src != null) Color.White else MaterialTheme.colorScheme.onPrimaryContainer); Spacer(Modifier.width(6.dp)) }
            Text(name, fontWeight = FontWeight.Bold, color = if (src != null) Color.White else MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StickerTab(guildId: Long?, onSticker: (Long) -> Unit) {
    val s = Client.store
    val nitro = (s.me?.premiumType ?: 0) != 0
    // Servidor atual primeiro; sem Nitro, figurinhas de outros servidores não podem ser enviadas.
    val groups = s.stickers.entries.filter { (g, l) -> l.isNotEmpty() && s.guilds[g] != null }
        .sortedBy { if (it.key == guildId) 0 else 1 }
    if (groups.isEmpty()) { Text("Nenhuma figurinha disponível nos seus servidores.", Modifier.padding(16.dp)); return }
    LazyVerticalGrid(GridCells.Adaptive(84.dp), Modifier.fillMaxWidth().heightIn(max = 560.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
        groups.forEach { (g, list) ->
            val usable = g == guildId || nitro
            item(span = { GridItemSpan(maxLineSpan) }, key = "h$g") {
                Text(
                    (s.guilds[g]?.name ?: "Servidor") + if (usable) "" else " · requer Nitro",
                    style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(8.dp),
                    color = if (usable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(list.filter { it.url != null }, key = { it.id }) { st ->
                AsyncImage(
                    st.url, st.name,
                    modifier = Modifier.padding(4.dp).size(84.dp).clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = usable) { onSticker(st.id) },
                    alpha = if (usable) 1f else 0.4f,
                )
            }
        }
    }
}

// ===========================================================================
// Permissões por canal (overwrites)
// ===========================================================================

@Composable
fun OverwritesSection(c: Channel) {
    val s = Client.store
    val gid = c.guildId ?: return
    if (!s.can(gid, c.id, Perm.MANAGE_ROLES)) return
    var editing by remember { mutableStateOf<Overwrite?>(null) }
    var adding by remember { mutableStateOf(false) }
    Column {
        HorizontalDivider()
        Text("Permissões", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        Text("Substituem as permissões dos cargos só neste canal.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        val sorted = c.overwrites.sortedWith(compareBy({ it.type }, { -(s.roles[gid]?.get(it.id)?.position ?: 0) }))
        sorted.forEach { o ->
            ListItem(
                headlineContent = { Text(overwriteName(gid, o)) },
                supportingContent = { Text("${java.lang.Long.bitCount(o.allow)} permitidas · ${java.lang.Long.bitCount(o.deny)} negadas") },
                leadingContent = { Icon(if (o.type == 0) Icons.Default.Shield else Icons.Default.Person, null) },
                modifier = Modifier.clickable { editing = o },
            )
        }
        TextButton(onClick = { adding = true }) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Adicionar cargo ou membro") }
    }
    if (adding) AlertDialog(
        onDismissRequest = { adding = false },
        title = { Text("Adicionar") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                val have = c.overwrites.map { it.id }.toSet()
                val roles = s.roles[gid]?.values.orEmpty().filter { it.id !in have }.sortedByDescending { it.position }
                item { SectionLabel("Cargos") }
                items(roles, key = { "r${it.id}" }) { r ->
                    ListItem(headlineContent = { Text(if (r.id == gid) "@everyone" else r.name, color = if (r.color != 0) r.color.toColor() else Color.Unspecified) },
                        modifier = Modifier.clickable { editing = Overwrite(r.id, 0, 0, 0); adding = false })
                }
                val members = s.membersOf(gid).keys.filter { it !in have }.mapNotNull { s.users[it] }.sortedBy { it.displayName.lowercase() }.take(100)
                if (members.isNotEmpty()) item { SectionLabel("Membros") }
                items(members, key = { "m${it.id}" }) { u ->
                    ListItem(headlineContent = { Text(s.displayName(u.id, gid)) }, supportingContent = { Text(u.username) }, leadingContent = { Avatar(u, 32.dp) },
                        modifier = Modifier.clickable { editing = Overwrite(u.id, 1, 0, 0); adding = false })
                }
            }
        },
        confirmButton = { TextButton(onClick = { adding = false }) { Text("Fechar") } },
    )
    editing?.let { o -> OverwriteEditor(c, o) { editing = null } }
}

private fun overwriteName(gid: Long, o: Overwrite): String {
    val s = Client.store
    return if (o.type == 0) { if (o.id == gid) "@everyone" else s.roles[gid]?.get(o.id)?.name ?: "Cargo desconhecido" } else s.displayName(o.id, gid)
}

@Composable
private fun OverwriteEditor(c: Channel, initial: Overwrite, onDismiss: () -> Unit) {
    val gid = c.guildId ?: return
    var allow by remember { mutableLongStateOf(initial.allow) }
    var deny by remember { mutableLongStateOf(initial.deny) }
    val exists = c.overwrites.any { it.id == initial.id }
    fun update(o: Overwrite?) {
        val s = Client.store
        val cur = s.channels[c.id] ?: return
        s.channels[c.id] = cur.copy(overwrites = cur.overwrites.filter { it.id != initial.id } + listOfNotNull(o))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(overwriteName(gid, initial)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 480.dp)) {
                items(Perm.names.filter { it.first != Perm.ADMIN && it.first != Perm.MANAGE_GUILD && it.first != Perm.KICK && it.first != Perm.BAN && it.first != Perm.VIEW_AUDIT_LOG && it.first != Perm.MODERATE_MEMBERS && it.first != Perm.CHANGE_NICKNAME && it.first != Perm.MANAGE_NICKNAMES }, key = { it.first }) { (bit, label) ->
                    val state = when { allow and bit != 0L -> 2; deny and bit != 0L -> 0; else -> 1 }
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        SingleChoiceSegmentedButtonRow(Modifier.width(138.dp)) {
                            listOf(0 to Icons.Default.Close, 1 to Icons.Default.Remove, 2 to Icons.Default.Check).forEach { (v, icon) ->
                                SegmentedButton(
                                    selected = state == v,
                                    onClick = {
                                        allow = if (v == 2) allow or bit else allow and bit.inv()
                                        deny = if (v == 0) deny or bit else deny and bit.inv()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(v, 3),
                                    icon = {},
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = when (v) { 0 -> MaterialTheme.colorScheme.errorContainer; 2 -> MaterialTheme.colorScheme.primaryContainer; else -> MaterialTheme.colorScheme.secondaryContainer },
                                    ),
                                ) { Icon(icon, listOf("Negar", "Herdar", "Permitir")[v], Modifier.size(16.dp)) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val a = allow; val d = deny
                Client.act("Permissões salvas") { Api.setOverwrite(c.id, initial.id, initial.type, a, d); update(Overwrite(initial.id, initial.type, a, d)) }
                onDismiss()
            }) { Text("Salvar") }
        },
        dismissButton = {
            Row {
                if (exists) TextButton(onClick = { Client.act("Substituição removida") { Api.deleteOverwrite(c.id, initial.id); update(null) }; onDismiss() }) {
                    Text("Remover", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
}

// ===========================================================================
// Verificação em duas etapas
// ===========================================================================

private val mfaLabels = mapOf("totp" to "App autenticador", "backup" to "Código de backup", "password" to "Senha", "sms" to "SMS")

/** Pedido de verificação disparado por [Client.withMfa]; fica sobre qualquer tela. */
@Composable
fun MfaPromptDialog() {
    val p = Client.mfaPrompt ?: return
    val methods = p.methods.filter { it in setOf("totp", "backup", "password") }.ifEmpty { listOf("password") }
    var type by remember(p) { mutableStateOf(methods.first()) }
    var value by remember(p) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { p.answer.complete(null) },
        title = { Text("Confirme que é você") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (methods.size > 1) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    methods.forEach { m -> FilterChip(type == m, { type = m; value = "" }, label = { Text(mfaLabels[m] ?: m) }) }
                }
                OutlinedTextField(
                    value, { value = it.trim() }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text(when (type) { "totp" -> "Código de 6 dígitos"; "backup" -> "Código de backup"; else -> "Senha" }) },
                    visualTransformation = if (type == "password") PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(keyboardType = when (type) { "totp" -> KeyboardType.Number; "password" -> KeyboardType.Password; else -> KeyboardType.Text }),
                )
            }
        },
        confirmButton = { TextButton(onClick = { p.answer.complete(type to value.replace("-", "").let { if (type == "password") value else it }) }, enabled = value.isNotBlank()) { Text("Confirmar") } },
        dismissButton = { TextButton(onClick = { p.answer.complete(null) }) { Text("Cancelar") } },
    )
}

private fun base32(bytes: ByteArray): String {
    val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    val out = StringBuilder(); var buffer = 0; var bits = 0
    for (b in bytes) {
        buffer = (buffer shl 8) or (b.toInt() and 0xff); bits += 8
        while (bits >= 5) { out.append(alphabet[(buffer shr (bits - 5)) and 31]); bits -= 5 }
    }
    if (bits > 0) out.append(alphabet[(buffer shl (5 - bits)) and 31])
    return out.toString()
}

@Composable
fun TwoFactorScreen(app: AppState) {
    val s = Client.store
    val me = s.me ?: return
    val ctx = LocalContext.current
    var enabling by remember { mutableStateOf(false) }
    var codes by remember { mutableStateOf<List<JSONObject>?>(null) }
    var codesFlow by remember { mutableStateOf<Boolean?>(null) } // false = ver, true = gerar novos
    var disable by remember { mutableStateOf(false) }
    SubScreen("Autenticação em dois fatores", { app.pop() }) { pad ->
        LazyColumn(Modifier.padding(pad)) {
            item {
                ListItem(
                    headlineContent = { Text(if (me.mfaEnabled) "Ativada" else "Desativada", fontWeight = FontWeight.Bold) },
                    supportingContent = { Text(if (me.mfaEnabled) "Sua conta pede um código do app autenticador ao entrar." else "Proteja sua conta com um código gerado no celular, além da senha.") },
                    leadingContent = { Icon(if (me.mfaEnabled) Icons.Default.Shield else Icons.Default.Lock, null, tint = if (me.mfaEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
                )
            }
            if (!me.mfaEnabled) item {
                Button(onClick = { enabling = true }, modifier = Modifier.padding(16.dp)) { Text("Ativar app autenticador") }
            } else {
                item { MenuItem(Icons.Default.Key, "Ver códigos de backup") { codesFlow = false } }
                item { MenuItem(Icons.Default.Refresh, "Gerar novos códigos de backup") { codesFlow = true } }
                item { MenuItem(Icons.Default.Delete, "Remover app autenticador", true) { disable = true } }
            }
        }
    }
    if (enabling) EnableTotpDialog(me.username, onDismiss = { enabling = false }) { c -> codes = c }
    codesFlow?.let { regen -> BackupCodesFlow(regen, onDismiss = { codesFlow = null }) { c -> codes = c } }
    codes?.let { BackupCodesDialog(it) { codes = null } }
    if (disable) AlertDialog(
        onDismissRequest = { disable = false },
        title = { Text("Remover 2FA?") },
        text = { Text("Sua conta ficará protegida só pela senha.") },
        confirmButton = {
            TextButton(onClick = {
                disable = false
                Client.act("Autenticação em dois fatores desativada") {
                    val r = Client.withMfa { t -> Api.disableTotp(t) }
                    r?.optString("token")?.takeIf { it.isNotBlank() }?.let(Client::replaceToken)
                    s.me = s.me?.copy(mfaEnabled = false)
                }
            }) { Text("Remover", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { disable = false }) { Text("Cancelar") } },
    )
    @Suppress("UNUSED_EXPRESSION") ctx
}

@Composable
private fun EnableTotpDialog(username: String, onDismiss: () -> Unit, onCodes: (List<JSONObject>) -> Unit) {
    val ctx = LocalContext.current
    val secret = remember { base32(ByteArray(20).also { SecureRandom().nextBytes(it) }) }
    var step by remember { mutableIntStateOf(0) }
    var password by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (step == 0) "Confirme sua senha" else "Configure o autenticador") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step == 0) OutlinedTextField(password, { password = it }, label = { Text("Senha") }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
                else {
                    Text("1. Adicione esta chave no seu app autenticador (Aegis, Google Authenticator, 2FAS…):")
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) {
                        Text(secret.chunked(4).joinToString(" "), fontFamily = FontFamily.Monospace, modifier = Modifier.padding(12.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = {
                            val uri = Uri.parse("otpauth://totp/Discord:${Uri.encode(username)}?secret=$secret&issuer=Discord")
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) }.onFailure { Client.toast("Nenhum app autenticador encontrado") }
                        }) { Text("Abrir no app") }
                        TextButton(onClick = { copy(ctx, secret, "Chave copiada") }) { Icon(Icons.Default.ContentCopy, null); Spacer(Modifier.width(6.dp)); Text("Copiar") }
                    }
                    Text("2. Digite o código de 6 dígitos que o app mostra:")
                    OutlinedTextField(code, { code = it.filter(Char::isDigit).take(6) }, label = { Text("Código") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && (if (step == 0) password.isNotEmpty() else code.length == 6), onClick = {
                if (step == 0) { step = 1; return@TextButton }
                busy = true
                scope.launch {
                    try {
                        val r = Api.enableTotp(password, secret, code)
                        r.optString("token").takeIf { it.isNotBlank() }?.let(Client::replaceToken)
                        Client.store.me = Client.store.me?.copy(mfaEnabled = true)
                        Client.toast("Autenticação em dois fatores ativada")
                        onCodes(r.optJSONArray("backup_codes").map { it }); onDismiss()
                    } catch (e: ApiException) {
                        Client.toast(e.message); if (e.code == 50018) step = 0
                    } catch (e: Exception) {
                        Client.toast(e.message ?: "Erro")
                    } finally { busy = false }
                }
            }) { Text(if (step == 0) "Continuar" else "Ativar") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancelar") } },
    )
}

/** Senha → chave enviada por e-mail → códigos. */
@Composable
private fun BackupCodesFlow(regenerate: Boolean, onDismiss: () -> Unit, onCodes: (List<JSONObject>) -> Unit) {
    var nonce by remember { mutableStateOf<String?>(null) }
    if (nonce == null) InputDialog("Confirme sua senha", "Senha", confirm = "Continuar", password = true, onDismiss = { if (nonce == null) onDismiss() }) { pw ->
        Client.act(onError = { onDismiss() }) {
            val r = Api.backupCodesChallenge(pw)
            nonce = (if (regenerate) r.optString("regenerate_nonce") else r.optString("nonce")).ifBlank { throw IllegalStateException("O Discord não devolveu o desafio") }
        }
    } else InputDialog(
        "Verifique seu e-mail", "Chave de verificação", confirm = if (regenerate) "Gerar" else "Ver códigos",
        supporting = "Enviamos uma chave para o e-mail da sua conta.", onDismiss = onDismiss,
    ) { key ->
        val n = nonce!!
        Client.act(if (regenerate) "Novos códigos gerados" else null) { onCodes(Api.backupCodes(key.trim(), n, regenerate).map { it }) }
    }
}

@Composable
private fun BackupCodesDialog(codes: List<JSONObject>, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Códigos de backup") },
        text = {
            Column {
                Text("Cada código funciona uma vez, caso você perca o celular. Guarde em lugar seguro.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    codes.forEach { c ->
                        val used = c.optBoolean("consumed")
                        Text(c.optString("code").chunked(4).joinToString("-"), fontFamily = FontFamily.Monospace,
                            textDecoration = if (used) TextDecoration.LineThrough else null,
                            color = if (used) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Feito") } },
        dismissButton = { TextButton(onClick = { copy(ctx, codes.filter { !it.optBoolean("consumed") }.joinToString("\n") { it.optString("code") }, "Códigos copiados") }) { Text("Copiar") } },
    )
}

// ===========================================================================
// Integração (canais e cargos) e verificação de membro
// ===========================================================================

@Composable
fun OnboardingScreen(app: AppState, guildId: Long) {
    var data by remember { mutableStateOf<JSONObject?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val selected = remember { mutableStateMapOf<Long, Boolean>() }
    LaunchedEffect(guildId) {
        runCatching { Api.onboarding(guildId) }.onSuccess { o ->
            data = o
            o.optJSONArray("responses")?.let { a -> for (i in 0 until a.length()) a.optString(i).toLongOrNull()?.let { selected[it] = true } }
        }.onFailure { error = it.message }
    }
    SubScreen("Canais e cargos", { app.pop() }, subtitle = Client.store.guilds[guildId]?.name) { pad ->
        val d = data
        when {
            error != null -> Text(error!!, Modifier.padding(pad).padding(16.dp), color = MaterialTheme.colorScheme.error)
            d == null -> Loading(Modifier.padding(pad).fillMaxWidth().padding(24.dp))
            !d.optBoolean("enabled") || (d.optJSONArray("prompts")?.length() ?: 0) == 0 ->
                Text("Este servidor não tem perguntas de integração.", Modifier.padding(pad).padding(16.dp))
            else -> {
                val prompts = d.optJSONArray("prompts").map { it }
                LazyColumn(Modifier.padding(pad), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(prompts, key = { it.optString("id") }) { p ->
                        val single = p.optBoolean("single_select")
                        val options = p.optJSONArray("options").map { it }
                        Column {
                            Text(p.optString("title"), style = MaterialTheme.typography.titleMedium)
                            if (p.optBoolean("required")) Text("Obrigatória", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                options.forEach { o ->
                                    val id = o.optString("id").toLongOrNull() ?: return@forEach
                                    val emoji = o.optJSONObject("emoji")?.optString("name")?.takeIf { it.isNotBlank() && it != "null" }
                                    FilterChip(selected[id] == true, {
                                        if (single) options.forEach { x -> x.optString("id").toLongOrNull()?.let { selected.remove(it) } }
                                        if (selected[id] == true) selected.remove(id) else selected[id] = true
                                    }, label = { Text(listOfNotNull(emoji, o.optString("title")).joinToString(" ")) })
                                }
                            }
                        }
                    }
                    item {
                        Button(onClick = {
                            val missing = prompts.firstOrNull { p -> p.optBoolean("required") && p.optJSONArray("options").map { it.optString("id").toLongOrNull() }.none { selected[it] == true } }
                            if (missing != null) { Client.toast("Responda: ${missing.optString("title")}"); return@Button }
                            Client.act("Preferências salvas") {
                                Api.setOnboardingResponses(guildId, selected.filterValues { it }.keys.toList(), prompts.mapNotNull { it.optString("id").toLongOrNull() })
                                app.pop()
                            }
                        }) { Text("Salvar") }
                    }
                }
            }
        }
    }
}

/** Faixa mostrada no chat enquanto o servidor exige a verificação de membro. */
@Composable
fun MemberVerificationBar(guildId: Long) {
    val s = Client.store
    val me = s.me ?: return
    if (s.members[guildId]?.get(me.id)?.pending != true) return
    var open by remember { mutableStateOf(false) }
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Conclua a verificação do servidor para conversar.", Modifier.weight(1f), color = MaterialTheme.colorScheme.onTertiaryContainer)
            FilledTonalButton(onClick = { open = true }) { Text("Concluir") }
        }
    }
    if (open) MemberVerificationDialog(guildId) { open = false }
}

@Composable
fun MemberVerificationDialog(guildId: Long, onDismiss: () -> Unit) {
    var form by remember { mutableStateOf<JSONObject?>(null) }
    val answers = remember { mutableStateMapOf<Int, Any>() }
    LaunchedEffect(guildId) { runCatching { Api.memberVerification(guildId) }.onSuccess { form = it }.onFailure { Client.toast(it.message ?: "Erro"); onDismiss() } }
    val f = form
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Regras do servidor") },
        text = {
            if (f == null) Loading() else LazyColumn(Modifier.heightIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                f.optString("description").takeIf { it.isNotBlank() && it != "null" }?.let { d -> item { Text(d) } }
                val fields = f.optJSONArray("form_fields").map { it }
                items(fields.size) { i ->
                    val fl = fields[i]
                    Column {
                        Text(fl.optString("label"), fontWeight = FontWeight.SemiBold)
                        when (fl.optString("field_type")) {
                            "TERMS" -> {
                                var n = 1
                                fl.optJSONArray("values")?.let { a -> for (k in 0 until a.length()) Text("${n++}. ${a.optString(k)}", style = MaterialTheme.typography.bodySmall) }
                                Row(Modifier.fillMaxWidth().clickable { answers[i] = answers[i] != true }, verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(answers[i] == true, { answers[i] = it })
                                    Text("Li e aceito as regras")
                                }
                            }
                            "MULTIPLE_CHOICE" -> fl.optJSONArray("choices")?.let { a ->
                                for (k in 0 until a.length()) Row(Modifier.fillMaxWidth().selectable(answers[i] == k) { answers[i] = k }, verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(answers[i] == k, { answers[i] = k }); Text(a.optString(k))
                                }
                            }
                            else -> OutlinedTextField(
                                (answers[i] as? String) ?: "", { answers[i] = it }, modifier = Modifier.fillMaxWidth(),
                                placeholder = { fl.optString("placeholder").takeIf { it.isNotBlank() && it != "null" }?.let { Text(it) } },
                                singleLine = fl.optString("field_type") == "TEXT_INPUT", minLines = if (fl.optString("field_type") == "PARAGRAPH") 3 else 1,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = f != null, onClick = {
                val form0 = f ?: return@TextButton
                val fields = form0.optJSONArray("form_fields") ?: JSONArray()
                val out = JSONArray()
                for (i in 0 until fields.length()) {
                    val fl = JSONObject(fields.getJSONObject(i).toString())
                    val a = answers[i]
                    if (fl.optBoolean("required") && (a == null || a == false || (a is String && a.isBlank()))) { Client.toast("Responda: ${fl.optString("label")}"); return@TextButton }
                    if (a != null) fl.put("response", a)
                    out.put(fl)
                }
                Client.act("Pedido enviado") { Api.submitJoinRequest(guildId, out, form0.opt("version")) }
                onDismiss()
            }) { Text("Enviar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Depois") } },
    )
}
