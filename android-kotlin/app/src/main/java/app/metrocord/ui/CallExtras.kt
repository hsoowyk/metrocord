package app.metrocord.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.HeadsetOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VoiceOverOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.metrocord.Client
import app.metrocord.data.ChannelType
import app.metrocord.data.Perm
import app.metrocord.net.Api
import app.metrocord.net.Endpoints
import app.metrocord.net.json
import app.metrocord.net.map
import app.metrocord.voice.Calls
import org.json.JSONObject

private val QUICK_EFFECTS = listOf("👍", "😂", "❤️", "🔥", "🎉", "😮", "👏", "😭")

/** Linha acima dos botões: reações rápidas, soundboard e, no palco, levantar a mão / falar. */
@Composable
fun CallActionsRow() {
    val s = Client.store
    val ch = Calls.channelId?.let { s.channels[it] } ?: return
    val me = s.me ?: return
    var sounds by remember { mutableStateOf(false) }
    val stage = ch.type == ChannelType.STAGE
    val myState = s.voiceStates[me.id]
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (stage && myState != null) {
            if (myState.suppress) {
                val raised = myState.requestToSpeak != null
                AssistChip({ Calls.requestToSpeak(!raised) }, label = { Text(if (raised) "Baixar a mão" else "Pedir para falar") }, leadingIcon = { Icon(Icons.Default.PanTool, null) })
                if (s.can(ch.guildId, ch.id, Perm.MUTE_MEMBERS)) AssistChip({ Calls.setSuppressed(false) }, label = { Text("Subir ao palco") }, leadingIcon = { Icon(Icons.Default.RecordVoiceOver, null) })
            } else AssistChip({ Calls.setSuppressed(true) }, label = { Text("Virar ouvinte") }, leadingIcon = { Icon(Icons.Default.VoiceOverOff, null) })
        }
        if (!stage || myState?.suppress == false) {
            AssistChip({ sounds = true }, label = { Text("Soundboard") }, leadingIcon = { Icon(Icons.Default.GraphicEq, null) })
            QUICK_EFFECTS.forEach { e -> Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.clickable { Calls.sendEffect(e) }) { Text(e, Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) } }
        }
    }
    if (sounds) Sheet({ sounds = false }) { SoundboardPicker(ch.guildId) { id, gid -> Calls.sendSound(id, gid); sounds = false } }
}

/** Sons padrão + sons dos seus servidores. Toque longo só ouve, sem enviar. */
@Composable
fun SoundboardPicker(guildId: Long?, onSend: (Long, Long?) -> Unit) {
    val s = Client.store
    val defaults = remember { mutableStateListOf<JSONObject>() }
    val byGuild = remember { mutableStateListOf<Pair<Long, List<JSONObject>>>() }
    LaunchedEffect(Unit) {
        runCatching { Api.soundboardDefaults().map { it } }.onSuccess { defaults.addAll(it) }
        val order = listOfNotNull(guildId) + s.sortedGuilds().filter { it != guildId }
        for (g in order.take(25)) runCatching { Endpoints.listGuildSoundboardSounds(g) as? JSONObject }.getOrNull()
            ?.optJSONArray("items").map { it }.filter { it.optBoolean("available", true) }.takeIf { it.isNotEmpty() }?.let { byGuild.add(g to it) }
    }
    LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) { Text("Toque para tocar na chamada · segure para ouvir só você", style = MaterialTheme.typography.bodySmall) }
        byGuild.forEach { (g, list) ->
            item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel(s.guilds[g]?.name ?: "Servidor") }
            items(list, key = { "g" + it.optString("sound_id") }) { snd -> SoundCell(snd) { onSend(snd.optString("sound_id").toLong(), g) } }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel("Padrão do Discord") }
        if (defaults.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { Loading() }
        items(defaults, key = { "d" + it.optString("sound_id") }) { snd -> SoundCell(snd) { onSend(snd.optString("sound_id").toLong(), null) } }
    }
}

@Composable
private fun SoundCell(snd: JSONObject, onClick: () -> Unit) {
    val id = snd.optString("sound_id").toLongOrNull() ?: 0
    Surface(
        shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.combinedClickable(onClick = onClick, onLongClick = { playSound(id, snd.optDouble("volume", 1.0).toFloat()) }),
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(snd.optString("emoji_name").takeIf { it.isNotBlank() && it != "null" } ?: "🔊")
            Text(snd.optString("name"), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
        }
    }
}


/** Menu de um participante (moderação de voz e palco). */
@Composable
fun ParticipantMenu(userId: Long, onDismiss: () -> Unit, onProfile: () -> Unit) {
    val s = Client.store
    val ch = Calls.channelId?.let { s.channels[it] } ?: return
    val g = ch.guildId
    val vs = s.voiceStates[userId]
    Sheet(onDismiss) {
        Column(Modifier.padding(bottom = 16.dp)) {
            Text(s.displayName(userId, g), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
            MenuItem(Icons.Default.RecordVoiceOver, "Ver perfil") { onDismiss(); onProfile() }
            if (g != null && userId != s.me?.id) {
                if (ch.type == ChannelType.STAGE && s.can(g, ch.id, Perm.MUTE_MEMBERS) && vs != null) {
                    if (vs.suppress) MenuItem(Icons.Default.RecordVoiceOver, if (vs.requestToSpeak != null) "Aceitar pedido para falar" else "Convidar para falar") {
                        Client.act { Endpoints.modifyUserVoiceState(g, userId, json("channel_id" to ch.id.toString(), "suppress" to false)) }; onDismiss()
                    } else MenuItem(Icons.Default.VoiceOverOff, "Mover para a plateia") {
                        Client.act { Endpoints.modifyUserVoiceState(g, userId, json("channel_id" to ch.id.toString(), "suppress" to true)) }; onDismiss()
                    }
                }
                if (s.can(g, ch.id, Perm.MUTE_MEMBERS)) MenuItem(if (vs?.serverMute == true) Icons.Default.Mic else Icons.Default.MicOff, if (vs?.serverMute == true) "Tirar silêncio do servidor" else "Silenciar no servidor") {
                    Client.act { Api.modifyMember(g, userId, json("mute" to (vs?.serverMute != true))) }; onDismiss()
                }
                if (s.can(g, ch.id, Perm.DEAFEN_MEMBERS)) MenuItem(if (vs?.serverDeaf == true) Icons.Default.Headset else Icons.Default.HeadsetOff, if (vs?.serverDeaf == true) "Tirar ensurdecimento" else "Ensurdecer no servidor") {
                    Client.act { Api.modifyMember(g, userId, json("deaf" to (vs?.serverDeaf != true))) }; onDismiss()
                }
                if (s.can(g, ch.id, Perm.MOVE_MEMBERS)) MenuItem(Icons.Default.CallEnd, "Desconectar da chamada", danger = true) {
                    Client.act("Desconectado") { Api.modifyMember(g, userId, json("channel_id" to null)) }; onDismiss()
                }
            }
        }
    }
}
