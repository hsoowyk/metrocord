package app.metrocord.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.metrocord.Client
import app.metrocord.data.ChannelType
import app.metrocord.data.Message
import app.metrocord.data.Perm

/** Telas empilhadas sobre a tela principal. */
sealed interface Screen {
    data object Settings : Screen
    data class GuildSettings(val guildId: Long) : Screen
    data class ChannelSettings(val channelId: Long) : Screen
    data class Search(val guildId: Long?, val channelId: Long?) : Screen
    data class Pins(val channelId: Long) : Screen
    data object Mentions : Screen
    data object Saved : Screen
    data class Threads(val channelId: Long) : Screen
    data class Members(val guildId: Long?, val channelId: Long) : Screen
    data class Events(val guildId: Long) : Screen
    data object Discover : Screen
    data object MessageRequests : Screen
    data object Logs : Screen
    data object TwoFactor : Screen
    data class Onboarding(val guildId: Long) : Screen
    data object Call : Screen
    data object ApiExplorer : Screen
    data object Quests : Screen
    data class Apps(val guildId: Long?) : Screen
}

/** Folhas (bottom sheets) e diálogos globais. */
sealed interface Overlay {
    data class Profile(val userId: Long, val guildId: Long?) : Overlay
    data class MessageMenu(val message: Message) : Overlay
    data class Reactions(val message: Message) : Overlay
    data class Forward(val message: Message) : Overlay
    data class Image(val urls: List<String>, val index: Int, val video: Boolean = false) : Overlay
    data class Invite(val code: String) : Overlay
    data object AddServer : Overlay
    data object Status : Overlay
    data class GuildMenu(val guildId: Long) : Overlay
    data class ChannelMenu(val channelId: Long) : Overlay
    data class Notifications(val guildId: Long?, val channelId: Long?) : Overlay
    data class CreateChannel(val guildId: Long, val parentId: Long?) : Overlay
    data class NewGroup(val addTo: Long? = null) : Overlay
    data object Accounts : Overlay
    data object ScanQr : Overlay
    data class RemoteAuth(val fingerprint: String) : Overlay
}

@Stable
class AppState {
    /** null = mensagens diretas. */
    var guild by mutableStateOf<Long?>(null)
    var channel by mutableStateOf<Long?>(null)
    val stack = mutableStateListOf<Screen>()
    var overlay by mutableStateOf<Overlay?>(null)
    /** No celular: true = listas (abas), false = conversa aberta em tela cheia. */
    var drawerOpen by mutableStateOf(true)
    /** Aba inferior no celular: 0 servidores, 1 mensagens, 2 notificações, 3 você. */
    var tab by mutableStateOf(0)
    var showFriends by mutableStateOf(true)
    /** Mensagem para rolar até, depois de abrir o canal. */
    var jumpTo by mutableStateOf<Long?>(null)
    /** Texto ou arquivos recebidos de outro app (compartilhar). */
    var sharedText by mutableStateOf<String?>(null)
    var sharedUris by mutableStateOf<List<android.net.Uri>>(emptyList())
    val lastChannel = HashMap<Long, Long>()

    fun push(s: Screen) { stack.add(s) }
    fun pop(): Boolean = if (stack.isNotEmpty()) { stack.removeAt(stack.lastIndex); true } else false
    fun show(o: Overlay) { overlay = o }
    fun dismiss() { overlay = null }

    /** Volta ao estado inicial (ao trocar de conta). */
    fun resetNavigation() {
        guild = null; channel = null; stack.clear(); overlay = null; drawerOpen = true; tab = 0; showFriends = true; jumpTo = null; lastChannel.clear()
        Client.visibleChannel = null
    }

    fun selectGuild(id: Long?) {
        guild = id
        if (id == null) {
            showFriends = channel == null || Client.store.channels[channel]?.guildId != null
            if (showFriends) channel = null
            return
        }
        val remembered = lastChannel[id]?.takeIf { Client.store.channels[it] != null }
        val target = remembered ?: Client.store.channels.values
            .filter { it.guildId == id && ChannelType.isText(it.type) && !ChannelType.isVoice(it.type) && !it.isThread && Client.store.can(id, it.id, Perm.VIEW_CHANNEL) }
            .sortedWith(compareBy({ Client.store.channels[it.parentId ?: 0]?.position ?: -1 }, { it.position }))
            .firstOrNull()?.id
        target?.let { openChannel(it, closeDrawer = false) }
    }

    fun openChannel(id: Long, closeDrawer: Boolean = true, jump: Long? = null) {
        val ch = Client.store.channels[id]
        if (ch != null) {
            guild = ch.guildId
            ch.guildId?.let { lastChannel[it] = id }
        }
        channel = id
        showFriends = false
        jumpTo = jump
        stack.clear()
        if (closeDrawer) drawerOpen = false
        Client.openChannel(id)
    }

    fun openFriends() {
        guild = null; channel = null; showFriends = true; drawerOpen = false
        Client.visibleChannel = null
    }

    fun openDm(userId: Long) = Client.openDm(userId) { openChannel(it) ; dismiss() }

    /** Trata links do Discord (convites e links de mensagem). Retorna true se tratou. */
    fun handleLink(url: String): Boolean {
        remoteAuthFingerprint(url)?.let { show(Overlay.RemoteAuth(it)); return true }
        val invite = Regex("(?:https?://)?(?:www\\.)?(?:discord\\.gg|discord(?:app)?\\.com/invite)/([\\w-]+)").find(url)
        if (invite != null) { show(Overlay.Invite(invite.groupValues[1])); return true }
        val msg = Regex("https?://(?:\\w+\\.)?discord(?:app)?\\.com/channels/(@me|\\d+)/(\\d+)(?:/(\\d+))?").find(url)
        if (msg != null) {
            val ch = msg.groupValues[2].toLong()
            if (Client.store.channels[ch] != null) { openChannel(ch, jump = msg.groupValues[3].toLongOrNull()); return true }
            Client.toast("Você não tem acesso a esse canal")
            return true
        }
        return false
    }
}
