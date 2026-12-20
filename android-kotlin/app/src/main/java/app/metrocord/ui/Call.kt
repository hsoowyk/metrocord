package app.metrocord.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.HeadsetOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.metrocord.net.Api
import app.metrocord.Client
import app.metrocord.data.ChannelType
import app.metrocord.voice.Calls
import kotlinx.coroutines.delay

/** Garante a permissão de microfone antes de entrar numa chamada. */
@Composable
fun rememberCallAction(): ((() -> Unit) -> Unit) {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) pending?.invoke() else Client.toast("O microfone é necessário para chamadas")
        pending = null
    }
    return { action ->
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) action()
        else { pending = action; perm.launch(Manifest.permission.RECORD_AUDIO) }
    }
}

private fun phaseText(): String = when (Calls.phase) {
    Calls.Phase.IDLE -> "Fora da chamada"
    Calls.Phase.JOINING -> "Entrando…"
    Calls.Phase.CONNECTING -> "Conectando…"
    Calls.Phase.RECONNECTING -> "Reconectando…"
    Calls.Phase.CONNECTED -> if (Calls.e2ee) "Conectado · ponta a ponta" else "Conectado"
}

/** Pílula flutuante no topo enquanto há chamada e a tela da chamada não está aberta. */
@Composable
fun CallPill(app: AppState, modifier: Modifier = Modifier) {
    val ch = Calls.channelId ?: return
    if (app.stack.lastOrNull() == Screen.Call) return
    val name = Client.store.channels[ch]?.let { Client.store.channelName(it) } ?: "chamada"
    Surface(
        shape = RoundedCornerShape(50), color = Color(0xFF2E7D32), contentColor = Color.White, shadowElevation = 4.dp,
        modifier = modifier.statusBarsPadding().padding(top = 68.dp).clip(RoundedCornerShape(50)).clickable { app.push(Screen.Call) },
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.PhoneInTalk, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("$name · ${phaseText()}", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun CallScreen(app: AppState) {
    val s = Client.store
    val ch = Calls.channelId?.let { s.channels[it] }
    LaunchedEffect(Calls.channelId) { if (Calls.channelId == null) app.pop() }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(150) } }
    var showCode by remember { mutableStateOf(false) }
    val me = s.me
    val inCall = s.voiceStates.values.filter { it.channelId == Calls.channelId }.map { it.userId }.toMutableSet()
    me?.let { inCall += it.id }
    val stage = ch?.type == ChannelType.STAGE
    // No palco, quem fala vem primeiro e quem pediu para falar logo depois.
    val ordered = inCall.sortedWith(compareBy({ s.voiceStates[it]?.suppress == true }, { s.voiceStates[it]?.requestToSpeak == null }))
    var menuFor by remember { mutableStateOf<Long?>(null) }
    var topic by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(ch?.id) { if (stage && ch != null) topic = runCatching { Api.stageInstance(ch.id).optString("topic").ifBlank { null } }.getOrNull() }
    menuFor?.let { uid -> ParticipantMenu(uid, { menuFor = null }) { app.show(Overlay.Profile(uid, ch?.guildId)) } }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(ch?.let { (if (it.guildId != null) "🔊 " else "") + s.channelName(it) } ?: "Chamada", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    topic?.let { Text(it, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    Text(phaseText(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                Surface(shape = RoundedCornerShape(50), color = if (Calls.e2ee) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(enabled = Calls.e2ee) { showCode = true }) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (Calls.e2ee) Icons.Default.Lock else Icons.Default.LockOpen, null, Modifier.size(16.dp))
                        Text(if (Calls.e2ee) " E2EE" else " Sem E2EE", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            LazyVerticalGrid(GridCells.Adaptive(140.dp), Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(ordered, key = { it }) { uid ->
                    val talking = now - Calls.lastHeard(uid) < 400
                    val vs = s.voiceStates[uid]
                    val mutedNow = if (uid == me?.id) Calls.muted else vs?.mute == true
                    val ring by animateDpAsState(if (talking) 3.dp else 0.dp, label = "falando")
                    val effect = Calls.effects[uid]?.takeIf { now - it.second < 3000 }?.first
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable { menuFor = uid }) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (stage) Text(when { vs?.suppress != true -> "No palco"; vs.requestToSpeak != null -> "✋ Pediu para falar"; else -> "Plateia" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Box(Modifier.size(84.dp).then(if (ring > 0.dp) Modifier.border(ring, Color(0xFF43A047), CircleShape) else Modifier).padding(5.dp)) {
                                Avatar(s.users[uid], 74.dp)
                                if (effect != null) Text(effect, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.align(Alignment.TopEnd))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (mutedNow) Icon(Icons.Default.MicOff, "Microfone desligado", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                Text(s.displayName(uid, ch?.guildId), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
            CallActionsRow()
            Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconToggleButton(!Calls.muted, { Calls.toggleMute() }, Modifier.size(60.dp)) {
                    Icon(if (Calls.muted) Icons.Default.MicOff else Icons.Default.Mic, if (Calls.muted) "Ligar microfone" else "Desligar microfone")
                }
                FilledTonalIconToggleButton(!Calls.deafened, { Calls.toggleDeafen() }, Modifier.size(60.dp)) {
                    Icon(if (Calls.deafened) Icons.Default.HeadsetOff else Icons.Default.Headset, if (Calls.deafened) "Ligar áudio" else "Ensurdecer")
                }
                FilledTonalIconToggleButton(Calls.speaker, { Calls.toggleSpeaker() }, Modifier.size(60.dp)) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, "Alto-falante")
                }
                FilledIconButton(onClick = { Calls.leave(); app.pop() }, Modifier.size(68.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFD32F2F), contentColor = Color.White)) {
                    Icon(Icons.Default.CallEnd, "Desligar")
                }
            }
        }
    }
    if (showCode) AlertDialog(
        onDismissRequest = { showCode = false },
        title = { Text("Código de privacidade") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Todos na chamada veem o mesmo código. Se for igual ao dos outros, ninguém está interceptando a conversa.")
                Text(Calls.verificationCode() ?: "Ainda sendo gerado…", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { showCode = false }) { Text("Fechar") } },
    )
}

/** Chamada recebida em DM ou grupo. */
@Composable
fun IncomingCallDialog(app: AppState) {
    val (chId, _) = Calls.ringing.entries.firstOrNull()?.toPair() ?: return
    val s = Client.store
    val ch = s.channels[chId] ?: return
    val call = rememberCallAction()
    val caller = ch.recipients.firstOrNull()?.let { s.users[it] }
    AlertDialog(
        onDismissRequest = {},
        icon = { Avatar(caller, 72.dp) },
        title = { Text(s.channelName(ch), textAlign = TextAlign.Center) },
        text = { Text(if (ch.type == ChannelType.GROUP_DM) "Chamada em grupo" else "Chamada de voz recebida", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        confirmButton = {
            TextButton(onClick = { call { Calls.accept(chId); app.push(Screen.Call) } }) { Icon(Icons.Default.Call, null); Spacer(Modifier.width(6.dp)); Text("Atender") }
        },
        dismissButton = { TextButton(onClick = { Calls.decline(chId) }) { Text("Recusar", color = MaterialTheme.colorScheme.error) } },
    )
}
