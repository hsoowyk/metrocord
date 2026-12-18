package app.metrocord.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.metrocord.Client
import app.metrocord.net.RemoteAuth
import app.metrocord.net.Rest
import app.metrocord.net.json
import coil3.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.launch
import org.json.JSONObject

// ===========================================================================
// QR code
// ===========================================================================

/** Desenha um QR code (preto sobre branco, com margem) para [text]. */
@Composable
fun QrCode(text: String, modifier: Modifier = Modifier.size(220.dp)) {
    val matrix = remember(text) {
        QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M))
    }
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).padding(14.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val n = matrix.width
            val cell = size.minDimension / n
            for (y in 0 until n) for (x in 0 until n) if (matrix[x, y]) drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
        }
    }
}

/** Login por QR: mostra o código, depois quem escaneou, até receber o token. */
@Composable
fun QrLogin(onToken: (String) -> Unit) {
    var url by remember { mutableStateOf<String?>(null) }
    var scanned by remember { mutableStateOf<RemoteAuth.Event.Scanned?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    DisposableEffect(attempt) {
        url = null; scanned = null; error = null
        val ra = RemoteAuth { e ->
            Client.scope.launch {
                when (e) {
                    is RemoteAuth.Event.Qr -> url = e.url
                    is RemoteAuth.Event.Scanned -> scanned = e
                    is RemoteAuth.Event.Token -> onToken(e.token)
                    is RemoteAuth.Event.Failed -> error = e.reason
                    RemoteAuth.Event.Cancelled -> error = "O login foi recusado no outro aparelho."
                }
            }
        }
        ra.start()
        onDispose { ra.stop() }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val s = scanned
        when {
            error != null -> {
                Text(error!!, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                FilledTonalButton(onClick = { attempt++ }) { Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(6.dp)); Text("Gerar novo QR code") }
            }
            s != null -> {
                AsyncImage(s.avatar?.let { "${Rest.CDN}/avatars/${s.userId}/$it.webp?size=128" }, null, Modifier.size(88.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer))
                Text(s.username, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Confirme o login no outro aparelho.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                LoadingIndicator()
            }
            url == null -> { LoadingIndicator(); Text("Gerando QR code…", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else -> {
                QrCode(url!!)
                Text(
                    "Abra o Discord (ou o Metrocord) em um aparelho conectado e escaneie este código para entrar aqui.",
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

// ===========================================================================
// Aprovar login de outro aparelho (escaneou o QR com a câmera ou colou o link)
// ===========================================================================

fun remoteAuthFingerprint(url: String): String? = Regex("https?://(?:\\w+\\.)?discord(?:app)?\\.com/ra/([\\w-]+)").find(url)?.groupValues?.get(1)

@Composable
fun RemoteAuthApproveDialog(fingerprint: String, onDismiss: () -> Unit) {
    var handshake by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(fingerprint) {
        runCatching { (Rest.request("POST", "/users/@me/remote-auth", json("fingerprint" to fingerprint)) as JSONObject).getString("handshake_token") }
            .onSuccess { handshake = it }.onFailure { error = Client.errorText(it) }
    }
    fun cancel() {
        handshake?.let { h -> if (!done) Client.act { Rest.request("POST", "/users/@me/remote-auth/cancel", json("handshake_token" to h)) } }
        onDismiss()
    }
    AlertDialog(
        onDismissRequest = { cancel() },
        title = { Text("Entrar em outro aparelho?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    error != null -> Text(error!!, color = MaterialTheme.colorScheme.error)
                    handshake == null -> LoadingIndicator()
                    else -> {
                        Text("Um aparelho está pedindo para entrar como ${Client.store.me?.displayName ?: "você"}.")
                        Text("Só confirme se foi você que mostrou esse QR code agora. Quem entrar terá acesso total à sua conta.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = handshake != null && error == null, onClick = {
                val h = handshake ?: return@TextButton
                done = true
                Client.act("Login aprovado") { Rest.request("POST", "/users/@me/remote-auth/finish", json("handshake_token" to h, "temporary_token" to false)) }
                onDismiss()
            }) { Text("Entrar") }
        },
        dismissButton = { TextButton(onClick = { cancel() }) { Text("Cancelar") } },
    )
}

/** Explica como escanear (a câmera do celular abre o link no app) e aceita o link colado. */
@Composable
fun ScanQrDialog(onFingerprint: (String) -> Unit, onDismiss: () -> Unit) {
    var link by remember { mutableStateOf("") }
    val fp = remoteAuthFingerprint(link)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Entrar em outro aparelho") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Aponte a câmera do celular para o QR code mostrado no outro aparelho e toque no link: ele abre aqui no Metrocord.")
                Text("Ou cole o link do QR code:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(link, { link = it.trim() }, placeholder = { Text("https://discord.com/ra/…") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    isError = link.isNotEmpty() && fp == null)
            }
        },
        confirmButton = { TextButton(enabled = fp != null, onClick = { onFingerprint(fp!!) }) { Text("Continuar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

// ===========================================================================
// Várias contas
// ===========================================================================

@Composable
fun AccountAvatar(a: Client.Account, size: androidx.compose.ui.unit.Dp = 40.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
        Text(a.displayName.take(1).uppercase(), color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
        a.avatarUrl()?.let { AsyncImage(it, null, Modifier.fillMaxSize()) }
    }
}

@Composable
fun AccountsSheet(app: AppState) {
    var forget by remember { mutableStateOf<Client.Account?>(null) }
    ModalBottomSheet({ app.dismiss() }) {
        AccountsContent(
            onSwitch = { app.dismiss(); app.resetNavigation(); Client.switchAccount(it) },
            onAdd = { app.dismiss(); app.resetNavigation(); Client.addAccount() },
            onForget = { forget = it },
        )
    }
    forget?.let { a ->
        AlertDialog(
            onDismissRequest = { forget = null },
            title = { Text("Sair de ${a.username}?") },
            text = { Text("A conta sai da lista e a sessão é encerrada.") },
            confirmButton = { TextButton(onClick = { forget = null; if (a.token == Client.token) { app.dismiss(); app.resetNavigation() }; Client.forgetAccount(a) }) { Text("Sair", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { forget = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
fun AccountsContent(onSwitch: (Client.Account) -> Unit, onAdd: () -> Unit, onForget: (Client.Account) -> Unit) {
    Column(Modifier.padding(bottom = 24.dp)) {
        Text("Contas", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        Client.accounts.forEach { a ->
            val current = a.token == Client.token
            ListItem(
                headlineContent = { Text(a.displayName, fontWeight = if (current) FontWeight.Bold else null) },
                supportingContent = { Text(a.username) },
                leadingContent = { AccountAvatar(a) },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (current) Icon(Icons.Default.Check, "Conta atual", tint = MaterialTheme.colorScheme.primary)
                        IconButton(onClick = { onForget(a) }) { Icon(Icons.Default.Close, "Sair da conta") }
                    }
                },
                modifier = Modifier.clickable(enabled = !current) { onSwitch(a) },
            )
        }
        ListItem(
            headlineContent = { Text("Adicionar conta") },
            leadingContent = { Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(40.dp)) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, null) } } },
            modifier = Modifier.clickable(onClick = onAdd),
        )
    }
}

/** Contas salvas na tela de login (para voltar a uma conta sem digitar a senha). */
@Composable
fun SavedAccountsRow() {
    if (Client.accounts.isEmpty()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Contas salvas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Client.accounts.forEach { a ->
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { Client.switchAccount(a) }) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    AccountAvatar(a, 36.dp)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(a.displayName, fontWeight = FontWeight.SemiBold)
                        Text(a.username, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
