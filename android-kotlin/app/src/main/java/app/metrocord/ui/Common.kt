package app.metrocord.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.metrocord.Client
import app.metrocord.data.Guild
import app.metrocord.data.Presence
import app.metrocord.data.User
import coil3.compose.AsyncImage
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

val StatusOnline = Color(0xFF23A55A)
val StatusIdle = Color(0xFFF0B232)
val StatusDnd = Color(0xFFF23F43)
val StatusOffline = Color(0xFF80848E)

fun statusColor(s: String?) = when (s) {
    "online" -> StatusOnline; "idle" -> StatusIdle; "dnd" -> StatusDnd; else -> StatusOffline
}

fun statusLabel(s: String?) = when (s) {
    "online" -> "Online"; "idle" -> "Ausente"; "dnd" -> "Não perturbe"; "invisible" -> "Invisível"; else -> "Offline"
}

fun Int.toColor() = Color(0xFF000000 or (this.toLong() and 0xFFFFFF))

@Composable
fun Avatar(user: User?, size: Dp = 40.dp, presence: Presence? = null, showStatus: Boolean = false, modifier: Modifier = Modifier) {
    Box(modifier.size(size)) {
        val px = (size.value * 2).toInt().coerceAtMost(256)
        val sizeParam = listOf(32, 48, 64, 80, 96, 128, 256).first { it >= px.coerceAtMost(256) }
        AsyncImage(
            model = user?.avatarUrl(sizeParam).let { if (!Client.prefs.animate) it?.replace(".gif", ".webp") else it },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        if (showStatus) {
            val dot = (size.value * 0.32f).dp
            Box(
                Modifier.align(Alignment.BottomEnd).size(dot)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .padding(2.dp).clip(CircleShape).background(statusColor(presence?.status))
            )
        }
    }
}

@Composable
fun GuildIcon(guild: Guild?, size: Dp = 48.dp, shape: Shape = CircleShape, modifier: Modifier = Modifier) {
    val url = guild?.iconUrl(96)?.let { if (!Client.prefs.animate) it.replace(".gif", ".webp") else it }
    Box(modifier.size(size).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
        if (url != null) AsyncImage(url, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Text(guild?.acronym ?: "?", style = MaterialTheme.typography.labelLarge, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun CountBadge(n: Int, modifier: Modifier = Modifier) {
    if (n > 0) Badge(modifier, containerColor = MaterialTheme.colorScheme.error) { Text(if (n > 99) "99+" else n.toString()) }
}

@Composable
fun Loading(modifier: Modifier = Modifier.fillMaxWidth().padding(24.dp)) {
    Box(modifier, contentAlignment = Alignment.Center) { LoadingIndicator() }
}

@Composable
fun Empty(text: String, modifier: Modifier = Modifier.fillMaxWidth().padding(32.dp)) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold, modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
    )
}

/** Tela simples com barra superior e botão de voltar. */
@Composable
fun SubScreen(title: String, onBack: () -> Unit, subtitle: String? = null, actions: @Composable () -> Unit = {}, content: @Composable (PaddingValues) -> Unit) {
    val behavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(behavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        subtitle?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1) }
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                actions = { actions() },
                scrollBehavior = behavior,
            )
        },
        content = content,
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String = "Confirmar", destructive: Boolean = false, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text(confirm, color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun InputDialog(
    title: String, label: String, initial: String = "", confirm: String = "Salvar", singleLine: Boolean = true,
    number: Boolean = false, password: Boolean = false, supporting: String? = null, onDismiss: () -> Unit, onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                text, { text = it }, label = { Text(label) }, singleLine = singleLine, maxLines = if (singleLine) 1 else 6,
                supportingText = supporting?.let { { Text(it) } },
                visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = when { number -> KeyboardType.Number; password -> KeyboardType.Password; else -> KeyboardType.Text }),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text); onDismiss() }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun Pill(text: String, color: Color = MaterialTheme.colorScheme.secondaryContainer, textColor: Color = MaterialTheme.colorScheme.onSecondaryContainer) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(color).padding(horizontal = 6.dp, vertical = 1.dp)) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textColor, maxLines = 1)
    }
}

@Composable
fun BotTag(verified: Boolean = false) = Pill(if (verified) "✓ APP" else "APP", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)

@Composable
fun KeyValue(key: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(key, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.widthIn(min = 120.dp))
        Spacer(Modifier.width(8.dp))
        Text(value, modifier = Modifier.weight(1f))
    }
}

@Composable
fun VSpace(h: Dp) = Spacer(Modifier.height(h))

fun copy(ctx: Context, text: String, label: String = "Copiado") {
    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("metrocord", text))
    Client.toast(label)
}

fun openUrl(ctx: Context, url: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Client.toast("Não foi possível abrir o link") }
}

fun share(ctx: Context, text: String) {
    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

// ---------- datas ----------

private fun sameDay(a: Long, b: Long): Boolean {
    val ca = Calendar.getInstance().apply { timeInMillis = a }; val cb = Calendar.getInstance().apply { timeInMillis = b }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) && ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
}

fun isSameDay(a: Long, b: Long) = sameDay(a, b)

fun formatTime(ms: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ms))
fun formatDate(ms: Long): String = DateFormat.getDateInstance(DateFormat.LONG).format(Date(ms))
fun formatDateTime(ms: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(ms))

fun formatMessageTime(ms: Long): String {
    val now = System.currentTimeMillis()
    return when {
        sameDay(ms, now) -> "Hoje às ${formatTime(ms)}"
        sameDay(ms, now - 86_400_000) -> "Ontem às ${formatTime(ms)}"
        else -> DateFormat.getDateInstance(DateFormat.SHORT).format(Date(ms)) + " " + formatTime(ms)
    }
}

fun relative(ms: Long): String {
    val d = (ms - System.currentTimeMillis()) / 1000
    val a = kotlin.math.abs(d)
    val (n, unit) = when {
        a < 60 -> a to "segundo"
        a < 3600 -> a / 60 to "minuto"
        a < 86400 -> a / 3600 to "hora"
        a < 2_592_000 -> a / 86400 to "dia"
        a < 31_536_000 -> a / 2_592_000 to "mês"
        else -> a / 31_536_000 to "ano"
    }
    val u = if (n == 1L) unit else if (unit == "mês") "meses" else unit + "s"
    return if (d >= 0) "em $n $u" else "há $n $u"
}

fun formatSize(b: Long): String = when {
    b < 1024 -> "$b B"
    b < 1024 * 1024 -> "%.1f KB".format(b / 1024.0)
    b < 1024L * 1024 * 1024 -> "%.1f MB".format(b / 1048576.0)
    else -> "%.2f GB".format(b / 1073741824.0)
}
