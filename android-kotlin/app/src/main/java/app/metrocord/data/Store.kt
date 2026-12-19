package app.metrocord.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import app.metrocord.net.each
import app.metrocord.net.id
import app.metrocord.net.idOrNull
import app.metrocord.net.ids
import app.metrocord.net.map
import app.metrocord.net.str
import org.json.JSONArray
import org.json.JSONObject

/**
 * Estado local do cliente, alimentado pelo Gateway e pelas respostas REST.
 * Tudo aqui é estado do Compose, então a interface se atualiza sozinha.
 * Só deve ser alterado na thread principal.
 */
class Store {
    var me by mutableStateOf<User?>(null)
    val users = mutableStateMapOf<Long, User>()
    val guilds = mutableStateMapOf<Long, Guild>()
    var folders by mutableStateOf<List<GuildFolder>>(emptyList())
    val roles = mutableStateMapOf<Long, Map<Long, Role>>()
    val emojis = mutableStateMapOf<Long, List<Emoji>>()
    val stickers = mutableStateMapOf<Long, List<Sticker>>()
    val channels = mutableStateMapOf<Long, Channel>()
    val members = HashMap<Long, SnapshotStateMap<Long, Member>>()
    val presences = mutableStateMapOf<Long, Presence>()
    val relationships = mutableStateMapOf<Long, Relationship>()
    val readStates = mutableStateMapOf<Long, ReadState>()
    val guildSettings = mutableStateMapOf<Long, GuildSettings>()
    val messages = HashMap<Long, SnapshotStateList<Message>>()
    val reachedStart = mutableStateMapOf<Long, Boolean>()
    /** Canais cujo histórico já foi buscado na sessão atual (a lista pode ter só mensagens ao vivo). */
    val historyLoaded = HashSet<Long>()
    val typing = mutableStateMapOf<Long, Map<Long, Long>>()
    val voiceStates = mutableStateMapOf<Long, VoiceState>()
    val memberList = mutableStateMapOf<Long, List<ListItem>>()
    val events = mutableStateMapOf<Long, List<ScheduledEvent>>()
    val notes = mutableStateMapOf<Long, String>()
    val stageTopics = mutableStateMapOf<Long, String>()
    var status by mutableStateOf("online")
    var customStatus by mutableStateOf<String?>(null)
    var customEmoji by mutableStateOf<Emoji?>(null)
    var settings by mutableStateOf(JSONObject())
    var sessions by mutableStateOf<List<JSONObject>>(emptyList())
    var sessionId: String? = null
    var readyVersion by mutableIntStateOf(0)
    var friendSuggestionCount by mutableIntStateOf(0)
    var ackToken: String? = null

    /**
     * Limpa o estado. Com [keepMessageLists] (usado no READY de uma reconexão), as listas de
     * mensagens NÃO são removidas do mapa — só esvaziadas —, porque a tela de chat aberta
     * guarda a referência da lista; trocá-la deixava o chat congelado após reconectar.
     */
    fun reset(keepMessageLists: Boolean = false) {
        if (!keepMessageLists) me = null
        users.clear(); guilds.clear(); folders = emptyList(); roles.clear(); emojis.clear(); stickers.clear()
        channels.clear(); members.clear(); presences.clear(); relationships.clear(); readStates.clear(); guildSettings.clear()
        if (keepMessageLists) messages.values.forEach { it.removeAll { m -> m.state == Message.SENT } } else messages.clear()
        reachedStart.clear(); historyLoaded.clear(); typing.clear(); voiceStates.clear(); memberList.clear(); events.clear(); notes.clear()
    }

    fun membersOf(guildId: Long): SnapshotStateMap<Long, Member> = members.getOrPut(guildId) { mutableStateMapOf() }
    fun messagesOf(channelId: Long): SnapshotStateList<Message> = messages.getOrPut(channelId) { mutableStateListOf() }

    fun putUser(o: JSONObject): User {
        val u = User.parse(o)
        val old = users[u.id]
        // Objetos parciais (sem e-mail etc.) não devem apagar dados do usuário atual.
        if (old != u) users[u.id] = if (u.id == me?.id) u.copy(email = u.email ?: old?.email, phone = u.phone ?: old?.phone) else u
        return u
    }

    fun userFrom(o: JSONObject): User = putUser(o)

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    fun displayName(userId: Long, guildId: Long?): String {
        if (guildId != null) members[guildId]?.get(userId)?.nick?.let { return it }
        relationships[userId]?.nickname?.takeIf { it.isNotBlank() }?.let { return it }
        return users[userId]?.displayName ?: "Usuário desconhecido"
    }

    fun roleColor(userId: Long, guildId: Long?): Int? {
        if (guildId == null) return null
        val m = members[guildId]?.get(userId) ?: return null
        val rs = roles[guildId] ?: return null
        return m.roles.mapNotNull { rs[it] }.filter { it.color != 0 }.maxByOrNull { it.position }?.color
    }

    fun permissions(guildId: Long?, channelId: Long?): Long {
        if (guildId == null) return Perm.ALL
        val g = guilds[guildId] ?: return 0
        val myId = me?.id ?: return 0
        val m = members[guildId]?.get(myId)
        val base = Perm.base(g, roles[guildId] ?: emptyMap(), m, myId)
        val ch = channelId?.let { channels[it] } ?: return base
        return Perm.channel(base, guildId, ch, m, myId, ch.parentId?.let { channels[it] })
    }

    fun can(guildId: Long?, channelId: Long?, perm: Long) = permissions(guildId, channelId) and perm == perm

    fun channelName(c: Channel): String = when (c.type) {
        ChannelType.DM -> c.recipients.firstOrNull()?.let { displayName(it, null) } ?: "DM"
        ChannelType.GROUP_DM -> c.name.ifBlank { c.recipients.joinToString(", ") { displayName(it, null) }.ifBlank { "Grupo vazio" } }
        else -> c.name
    }

    fun isUnread(c: Channel): Boolean {
        val rs = readStates[c.id]
            ?: return c.guildId != null && c.lastMessageId > snowflakeAt(guilds[c.guildId]?.joinedAt ?: Long.MAX_VALUE / 4)
        return c.lastMessageId > rs.lastAcked
    }

    fun mentionCount(channelId: Long) = readStates[channelId]?.mentions ?: 0

    fun isMuted(c: Channel): Boolean {
        val s = guildSettings[c.guildId ?: 0L] ?: return false
        return s.channelMuted(c.id) || (c.parentId != null && s.channelMuted(c.parentId))
    }

    fun guildMentions(guildId: Long): Int = channels.values.sumOf { if (it.guildId == guildId) mentionCount(it.id) else 0 }

    fun guildUnread(guildId: Long): Boolean {
        val gs = guildSettings[guildId]
        if (gs?.isMuted() == true) return false
        return channels.values.any { c ->
            c.guildId == guildId && !c.isThread && ChannelType.isText(c.type) && !ChannelType.isVoice(c.type) &&
                isUnread(c) && !isMuted(c) && can(guildId, c.id, Perm.VIEW_CHANNEL)
        }
    }

    fun privateChannels(): List<Channel> = channels.values.filter { ChannelType.isPrivate(it.type) }
        .sortedByDescending { maxOf(it.lastMessageId, it.id) }

    fun dmUnreadCount(): Int = channels.values.sumOf { if (ChannelType.isPrivate(it.type)) mentionCount(it.id) else 0 } +
        relationships.values.count { it.type == Relationship.INCOMING }

    fun sortedGuilds(): List<Long> {
        val inFolders = folders.flatMap { it.guildIds }.filter { guilds.containsKey(it) }
        val rest = guilds.keys.filter { it !in inFolders.toSet() }.sortedByDescending { guilds[it]?.joinedAt ?: 0 }
        return rest + inFolders
    }

    // ------------------------------------------------------------------
    // Despacho do Gateway
    // ------------------------------------------------------------------

    /** Contagem de eventos recebidos (para a tela de depuração). */
    val eventCounts = java.util.concurrent.ConcurrentHashMap<String, Int>()

    fun dispatch(t: String, d: JSONObject) {
        eventCounts.merge(t, 1, Int::plus)
        when (t) {
            "READY" -> ready(d)
            "READY_SUPPLEMENTAL" -> readySupplemental(d)
            "GUILD_CREATE" -> guildCreate(d)
            "GUILD_UPDATE" -> guilds[d.id("id")]?.let { old -> guilds[old.id] = Guild.parse(d).copy(joinedAt = old.joinedAt, memberCount = maxOf(old.memberCount, d.optInt("member_count"))) }
            "GUILD_DELETE" -> if (!d.optBoolean("unavailable")) removeGuild(d.id("id")) else guilds[d.id("id")]?.let { guilds[it.id] = it.copy(unavailable = true) }
            "GUILD_ROLE_CREATE", "GUILD_ROLE_UPDATE" -> {
                val g = d.id("guild_id"); val r = Role.parse(d.getJSONObject("role"))
                roles[g] = (roles[g] ?: emptyMap()) + (r.id to r)
            }
            "GUILD_ROLE_DELETE" -> { val g = d.id("guild_id"); roles[g] = (roles[g] ?: emptyMap()) - d.id("role_id") }
            "GUILD_EMOJIS_UPDATE" -> emojis[d.id("guild_id")] = d.optJSONArray("emojis").map { Emoji.parse(it, d.id("guild_id")) }
            "GUILD_STICKERS_UPDATE" -> stickers[d.id("guild_id")] = d.optJSONArray("stickers").map(Sticker::parse)
            "GUILD_MEMBER_ADD", "GUILD_MEMBER_UPDATE" -> {
                val g = d.id("guild_id")
                d.optJSONObject("user")?.let { u -> val user = putUser(u); membersOf(g)[user.id] = Member.parse(d, user.id) }
            }
            "GUILD_MEMBER_REMOVE" -> d.optJSONObject("user")?.let { members[d.id("guild_id")]?.remove(it.id("id")) }
            "GUILD_MEMBERS_CHUNK" -> {
                val g = d.id("guild_id"); val ms = membersOf(g)
                d.optJSONArray("members").each { m -> m.optJSONObject("user")?.let { putUser(it) }?.let { ms[it.id] = Member.parse(m, it.id) } }
                d.optJSONArray("presences").each { p -> p.optJSONObject("user")?.id("id")?.let { presences[it] = Presence.parse(p) } }
            }
            "GUILD_MEMBER_LIST_UPDATE" -> memberListUpdate(d)
            "CHANNEL_CREATE", "CHANNEL_UPDATE", "THREAD_CREATE", "THREAD_UPDATE" -> {
                d.optJSONArray("recipients").each { putUser(it) }
                val c = Channel.parse(d)
                val old = channels[c.id]
                channels[c.id] = if (old != null && c.lastMessageId == 0L) c.copy(lastMessageId = old.lastMessageId) else c
            }
            "CHANNEL_DELETE", "THREAD_DELETE" -> channels.remove(d.id("id"))
            "THREAD_LIST_SYNC" -> d.optJSONArray("threads").each { val c = Channel.parse(it); channels[c.id] = c }
            "THREAD_MEMBERS_UPDATE" -> channels[d.id("id")]?.let { channels[it.id] = it.copy(memberCount = d.optInt("member_count", it.memberCount)) }
            "CHANNEL_PINS_UPDATE" -> channels[d.id("channel_id")]?.let { channels[it.id] = it.copy(lastPinTimestamp = ts(d.str("last_pin_timestamp"))) }
            "CHANNEL_RECIPIENT_ADD" -> d.optJSONObject("user")?.let { u ->
                val user = putUser(u); channels[d.id("channel_id")]?.let { channels[it.id] = it.copy(recipients = (it.recipients + user.id).distinct()) }
            }
            "CHANNEL_RECIPIENT_REMOVE" -> d.optJSONObject("user")?.let { u ->
                channels[d.id("channel_id")]?.let { channels[it.id] = it.copy(recipients = it.recipients - u.id("id")) }
            }
            "MESSAGE_CREATE" -> messageCreate(d)
            "MESSAGE_UPDATE" -> messageUpdate(d)
            "MESSAGE_DELETE" -> messages[d.id("channel_id")]?.removeAll { it.id == d.id("id") }
            "MESSAGE_DELETE_BULK" -> { val ids = d.ids("ids").toSet(); messages[d.id("channel_id")]?.removeAll { it.id in ids } }
            "MESSAGE_REACTION_ADD" -> reaction(d, +1)
            "MESSAGE_REACTION_REMOVE" -> reaction(d, -1)
            "MESSAGE_REACTION_REMOVE_ALL" -> editMessage(d.id("channel_id"), d.id("message_id")) { it.copy(reactions = emptyList()) }
            "MESSAGE_REACTION_REMOVE_EMOJI" -> {
                val e = Emoji.parse(d.getJSONObject("emoji"))
                editMessage(d.id("channel_id"), d.id("message_id")) { m -> m.copy(reactions = m.reactions.filterNot { it.emoji.apiName == e.apiName }) }
            }
            "MESSAGE_POLL_VOTE_ADD", "MESSAGE_POLL_VOTE_REMOVE" -> pollVote(d, if (t.endsWith("ADD")) 1 else -1)
            "MESSAGE_ACK" -> {
                val c = d.id("channel_id")
                d.str("ack_type")?.let { if (it != "0") return }
                readStates[c] = ReadState(d.id("message_id"), d.optInt("mention_count", 0), readStates[c]?.lastPin ?: 0)
            }
            "CHANNEL_UNREAD_UPDATE" -> d.optJSONArray("channel_unread_updates").each { u ->
                channels[u.id("id")]?.let { channels[it.id] = it.copy(lastMessageId = u.optString("last_message_id", "0").toLongOrNull() ?: it.lastMessageId) }
            }
            "TYPING_START" -> {
                val c = d.id("channel_id"); val u = d.id("user_id")
                if (u == me?.id) return
                d.optJSONObject("member")?.let { m -> m.optJSONObject("user")?.let(::putUser); d.idOrNull("guild_id")?.let { membersOf(it)[u] = Member.parse(m, u) } }
                typing[c] = (typing[c] ?: emptyMap()) + (u to System.currentTimeMillis() + 10_000)
            }
            "PRESENCE_UPDATE" -> {
                val u = d.optJSONObject("user") ?: return
                val id = u.id("id")
                if (u.has("username")) putUser(u)
                presences[id] = Presence.parse(d)
            }
            "RELATIONSHIP_ADD" -> {
                d.optJSONObject("user")?.let(::putUser)
                relationships[d.id("id")] = Relationship(d.id("id"), d.optInt("type"), d.str("nickname"), ts(d.str("since")))
            }
            "RELATIONSHIP_UPDATE" -> relationships[d.id("id")]?.let { relationships[it.id] = it.copy(type = d.optInt("type", it.type), nickname = d.str("nickname")) }
            "RELATIONSHIP_REMOVE" -> relationships.remove(d.id("id"))
            "USER_UPDATE" -> { val u = putUser(d); if (u.id == me?.id) me = users[u.id] }
            "USER_NOTE_UPDATE" -> notes[d.id("id")] = d.optString("note")
            "USER_GUILD_SETTINGS_UPDATE" -> { val s = GuildSettings.parse(d); guildSettings[s.guildId] = s }
            "USER_SETTINGS_UPDATE" -> applySettings(d)
            "VOICE_STATE_UPDATE" -> {
                val vs = VoiceState.parse(d)
                d.optJSONObject("member")?.optJSONObject("user")?.let(::putUser)
                if (vs.channelId == 0L) voiceStates.remove(vs.userId) else voiceStates[vs.userId] = vs
            }
            "CALL_CREATE" -> d.optJSONArray("voice_states").each { val v = VoiceState.parse(it); if (v.channelId != 0L) voiceStates[v.userId] = v }
            "GUILD_SCHEDULED_EVENT_CREATE", "GUILD_SCHEDULED_EVENT_UPDATE" -> {
                val e = ScheduledEvent.parse(d); events[e.guildId] = (events[e.guildId] ?: emptyList()).filterNot { it.id == e.id } + e
            }
            "GUILD_SCHEDULED_EVENT_DELETE" -> { val g = d.id("guild_id"); events[g] = (events[g] ?: emptyList()).filterNot { it.id == d.id("id") } }
            "STAGE_INSTANCE_CREATE", "STAGE_INSTANCE_UPDATE" -> stageTopics[d.id("channel_id")] = d.optString("topic")
            "STAGE_INSTANCE_DELETE" -> stageTopics.remove(d.id("channel_id"))
            "SESSIONS_REPLACE" -> d.optJSONArray("_array")?.let(::sessionsReplace)
        }
    }

    /** SESSIONS_REPLACE chega como array; o Gateway entrega array como "d" dentro de um objeto. */
    fun sessionsReplace(a: JSONArray) {
        sessions = a.map { it }
        val all = a.optJSONObject(0)?.takeIf { it.optString("session_id") == "all" } ?: return
        me?.id?.let { presences[it] = Presence.parse(all) }
    }

    private fun ready(d: JSONObject) {
        reset(keepMessageLists = true)
        sessionId = d.str("session_id")
        d.optJSONArray("users").each { putUser(it) }
        me = putUser(d.getJSONObject("user"))
        val myId = me!!.id
        // Servidores (com membros deduplicados em merged_members)
        val merged = d.optJSONArray("merged_members")
        val guildArr = d.optJSONArray("guilds") ?: JSONArray()
        for (i in 0 until guildArr.length()) {
            val g = guildArr.optJSONObject(i) ?: continue
            guildCreate(g)
            merged?.optJSONArray(i).each { m ->
                val uid = m.idOrNull("user_id") ?: return@each
                membersOf(g.id("id"))[uid] = Member.parse(m, uid)
            }
        }
        d.optJSONArray("private_channels").each { c ->
            c.optJSONArray("recipients").each { putUser(it) }
            val ch = Channel.parse(c); channels[ch.id] = ch
        }
        d.optJSONArray("relationships").each { r ->
            r.optJSONObject("user")?.let(::putUser)
            val id = r.idOrNull("user_id") ?: r.id("id")
            relationships[id] = Relationship(id, r.optInt("type"), r.str("nickname"), ts(r.str("since")))
        }
        friendSuggestionCount = d.optInt("friend_suggestion_count")
        // read_state pode vir versionado (objeto com entries) ou como array simples
        val rs = d.opt("read_state")
        val rsEntries = (rs as? JSONObject)?.optJSONArray("entries") ?: rs as? JSONArray
        rsEntries.each { e ->
            if (e.optInt("read_state_type", 0) != 0) return@each
            readStates[e.id("id")] = ReadState(e.optString("last_message_id", "0").toLongOrNull() ?: 0L, e.optInt("mention_count"), ts(e.str("last_pin_timestamp")))
        }
        val gs = d.opt("user_guild_settings")
        ((gs as? JSONObject)?.optJSONArray("entries") ?: gs as? JSONArray).each { s -> val p = GuildSettings.parse(s); guildSettings[p.guildId] = p }
        d.optJSONObject("user_settings")?.let(::applySettings)
        d.optJSONObject("notes")?.let { n -> n.keys().forEach { k -> k.toLongOrNull()?.let { notes[it] = n.optString(k) } } }
        d.optJSONArray("sessions")?.let(::sessionsReplace)
        mergedPresences(d.optJSONObject("merged_presences"), guildArr)
        d.optJSONArray("presences").each { p -> (p.optJSONObject("user")?.id("id") ?: p.idOrNull("user_id"))?.let { presences[it] = Presence.parse(p) } }
        presences[myId] = presences[myId]?.copy(status = status) ?: Presence(status, emptyList(), true, false, false)
        readyVersion++
    }

    private fun readySupplemental(d: JSONObject) {
        val guildArr = d.optJSONArray("guilds") ?: JSONArray()
        val merged = d.optJSONArray("merged_members")
        for (i in 0 until guildArr.length()) {
            val g = guildArr.optJSONObject(i) ?: continue
            val gid = g.id("id")
            merged?.optJSONArray(i).each { m -> m.idOrNull("user_id")?.let { membersOf(gid)[it] = Member.parse(m, it) } }
            g.optJSONArray("voice_states").each { val v = VoiceState.parse(it, gid); voiceStates[v.userId] = v }
        }
        mergedPresences(d.optJSONObject("merged_presences"), guildArr)
    }

    private fun mergedPresences(mp: JSONObject?, guildArr: JSONArray) {
        mp ?: return
        mp.optJSONArray("friends").each { p -> p.idOrNull("user_id")?.let { presences[it] = Presence.parse(p) } }
        val gp = mp.optJSONArray("guilds") ?: return
        for (i in 0 until gp.length()) gp.optJSONArray(i).each { p -> p.idOrNull("user_id")?.let { presences[it] = Presence.parse(p) } }
    }

    fun applySettings(s: JSONObject) {
        val merged = JSONObject(settings.toString())
        s.keys().forEach { merged.put(it, s.opt(it)) }
        settings = merged
        s.str("status")?.let { status = it; me?.id?.let { id -> presences[id] = (presences[id] ?: Presence.OFFLINE).copy(status = it) } }
        if (s.has("custom_status")) {
            val cs = s.optJSONObject("custom_status")
            customStatus = cs?.str("text")
            customEmoji = cs?.let { c -> c.str("emoji_name")?.let { Emoji(c.idOrNull("emoji_id"), it) } }
        }
        s.optJSONArray("guild_folders")?.let { arr ->
            folders = arr.map { f -> GuildFolder(f.optString("id").toLongOrNull(), f.str("name"), if (f.isNull("color")) null else f.optInt("color"), f.ids("guild_ids")) }
        }
    }

    private fun guildCreate(g: JSONObject) {
        val props = g.optJSONObject("properties") ?: g
        val id = g.id("id")
        guilds[id] = Guild.parse(props.apply { if (!has("id")) put("id", id.toString()) }, g)
        roles[id] = g.optJSONArray("roles").map(Role::parse).associateBy { it.id }
        emojis[id] = g.optJSONArray("emojis").map { Emoji.parse(it, id) }
        stickers[id] = g.optJSONArray("stickers").map(Sticker::parse)
        g.optJSONArray("channels").each { val c = Channel.parse(it, id); channels[c.id] = c }
        g.optJSONArray("threads").each { val c = Channel.parse(it, id); channels[c.id] = c }
        g.optJSONArray("members").each { m -> m.optJSONObject("user")?.let(::putUser)?.let { membersOf(id)[it.id] = Member.parse(m, it.id) } }
        g.optJSONArray("voice_states").each { val v = VoiceState.parse(it, id); voiceStates[v.userId] = v }
        g.optJSONArray("guild_scheduled_events")?.let { events[id] = it.map(ScheduledEvent::parse) }
        g.optJSONArray("stage_instances").each { stageTopics[it.id("channel_id")] = it.optString("topic") }
        g.optJSONArray("presences").each { p -> p.optJSONObject("user")?.id("id")?.let { presences[it] = Presence.parse(p) } }
    }

    private fun removeGuild(id: Long) {
        guilds.remove(id); roles.remove(id); emojis.remove(id); stickers.remove(id); members.remove(id); memberList.remove(id)
        channels.values.filter { it.guildId == id }.forEach { channels.remove(it.id) }
    }

    private fun memberListUpdate(d: JSONObject) {
        val g = d.id("guild_id")
        // Cada canal tem sua própria lista; quando o id muda, recomeça do zero.
        val sameList = currentListId[g] == d.optString("id")
        currentListId[g] = d.optString("id")
        val list = (if (sameList) memberList[g] ?: emptyList() else emptyList()).toMutableList()
        fun item(o: JSONObject): ListItem? {
            o.optJSONObject("group")?.let { return ListItem.Group(it.optString("id"), it.optInt("count")) }
            val m = o.optJSONObject("member") ?: return null
            val u = putUser(m.getJSONObject("user"))
            membersOf(g)[u.id] = Member.parse(m, u.id)
            m.optJSONObject("presence")?.let { presences[u.id] = Presence.parse(it) }
            return ListItem.Row(u.id)
        }
        d.optJSONArray("ops").each { op ->
            when (op.optString("op")) {
                "SYNC" -> {
                    val r = op.optJSONArray("range"); val start = r?.optInt(0) ?: 0
                    val items = op.optJSONArray("items").map { item(it) }.filterNotNull()
                    while (list.size < start) list.add(ListItem.Group("", 0))
                    items.forEachIndexed { i, it -> if (start + i < list.size) list[start + i] = it else list.add(it) }
                }
                "INSERT" -> item(op.getJSONObject("item"))?.let { val i = op.optInt("index"); if (i <= list.size) list.add(i, it) else list.add(it) }
                "UPDATE" -> item(op.getJSONObject("item"))?.let { val i = op.optInt("index"); if (i < list.size) list[i] = it }
                "DELETE" -> { val i = op.optInt("index"); if (i < list.size) list.removeAt(i) }
                "INVALIDATE" -> {}
            }
        }
        // Atualiza as contagens dos grupos.
        val counts = d.optJSONArray("groups").map { it.optString("id") to it.optInt("count") }.toMap()
        memberList[g] = list.map { if (it is ListItem.Group && counts.containsKey(it.id)) it.copy(count = counts[it.id] ?: it.count) else it }
            .filterNot { it is ListItem.Group && it.id.isEmpty() }
    }

    private val currentListId = HashMap<Long, String>()

    private fun messageCreate(d: JSONObject) {
        val gid = d.idOrNull("guild_id")
        d.optJSONObject("member")?.let { m -> gid?.let { g -> d.optJSONObject("author")?.let { a -> membersOf(g)[a.id("id")] = Member.parse(m, a.id("id")) } } }
        d.optJSONArray("mentions").each { u -> putUser(u); u.optJSONObject("member")?.let { m -> gid?.let { membersOf(it)[u.id("id")] = Member.parse(m, u.id("id")) } } }
        val msg = Message.parse(d, ::userFrom)
        channels[msg.channelId]?.let { channels[it.id] = it.copy(lastMessageId = msg.id) }
        // Quem envia uma mensagem para de digitar.
        typing[msg.channelId]?.let { if (msg.author.id in it) typing[msg.channelId] = it - msg.author.id }
        val list = messages[msg.channelId]
        if (list != null) {
            val pending = msg.nonce?.let { n -> list.indexOfFirst { it.nonce == n && it.state != Message.SENT } } ?: -1
            when {
                pending >= 0 -> list[pending] = msg
                list.none { it.id == msg.id } -> list.add(msg)
            }
        }
        if (msg.author.id == me?.id) readStates[msg.channelId] = ReadState(msg.id, 0, readStates[msg.channelId]?.lastPin ?: 0)
        else if (mentionsMe(msg)) readStates[msg.channelId] = (readStates[msg.channelId] ?: ReadState(0, 0)).let { it.copy(mentions = it.mentions + 1) }
    }

    /** Se a mensagem deve notificar/contar como menção (DMs sempre contam). */
    fun mentionsMe(m: Message): Boolean {
        val myId = me?.id ?: return false
        if (m.author.id == myId) return false
        if (m.guildId == null && ChannelType.isPrivate(channels[m.channelId]?.type ?: -1)) return true
        return highlights(m)
    }

    /** Se a mensagem me menciona de fato (usado para destacar a mensagem na conversa). */
    fun highlights(m: Message): Boolean {
        val myId = me?.id ?: return false
        if (m.author.id == myId) return false
        if (myId in m.mentions) return true
        val gs = guildSettings[m.guildId ?: 0L]
        if (m.mentionEveryone && gs?.suppressEveryone != true) return true
        val myRoles = m.guildId?.let { members[it]?.get(myId)?.roles } ?: emptyList()
        return gs?.suppressRoles != true && m.mentionRoles.any { it in myRoles }
    }

    private fun messageUpdate(d: JSONObject) {
        val list = messages[d.id("channel_id")] ?: return
        val i = list.indexOfFirst { it.id == d.id("id") }
        if (i < 0) return
        if (d.has("author") && d.has("timestamp")) {
            list[i] = Message.parse(d, ::userFrom).copy(replied = list[i].replied ?: d.optJSONObject("referenced_message")?.let { Message.parse(it, ::userFrom) })
        } else {
            val old = list[i]
            list[i] = old.copy(
                content = d.str("content") ?: old.content,
                edited = ts(d.str("edited_timestamp")).takeIf { it > 0 } ?: old.edited,
                embeds = d.optJSONArray("embeds")?.map(Embed::parse) ?: old.embeds,
                pinned = if (d.has("pinned")) d.optBoolean("pinned") else old.pinned,
                flags = if (d.has("flags")) d.optLong("flags") else old.flags,
            )
        }
    }

    fun editMessage(channelId: Long, id: Long, f: (Message) -> Message) {
        val list = messages[channelId] ?: return
        val i = list.indexOfFirst { it.id == id }
        if (i >= 0) list[i] = f(list[i])
    }

    private fun reaction(d: JSONObject, delta: Int) {
        val emoji = Emoji.parse(d.getJSONObject("emoji"))
        val mine = d.id("user_id") == me?.id
        val burst = d.optBoolean("burst") || d.optInt("type") == 1
        editMessage(d.id("channel_id"), d.id("message_id")) { m ->
            val list = m.reactions.toMutableList()
            val i = list.indexOfFirst { it.emoji.apiName == emoji.apiName || (emoji.id == null && it.emoji.name == emoji.name) }
            if (i < 0) {
                if (delta > 0) list.add(Reaction(emoji, 1, mine && !burst, if (burst) 1 else 0, mine && burst))
            } else {
                val r = list[i]
                // Se já aplicamos a reação de forma otimista, não conta de novo.
                if (mine && delta > 0 && ((burst && r.meBurst) || (!burst && r.me))) return@editMessage m
                if (mine && delta < 0 && !((burst && r.meBurst) || (!burst && r.me))) return@editMessage m
                val nr = r.copy(
                    count = r.count + delta,
                    me = if (mine && !burst) delta > 0 else r.me,
                    meBurst = if (mine && burst) delta > 0 else r.meBurst,
                    burstCount = if (burst) r.burstCount + delta else r.burstCount,
                )
                if (nr.count <= 0) list.removeAt(i) else list[i] = nr
            }
            m.copy(reactions = list)
        }
    }

    private fun pollVote(d: JSONObject, delta: Int) {
        val mine = d.id("user_id") == me?.id
        editMessage(d.id("channel_id"), d.id("message_id")) { m ->
            val p = m.poll ?: return@editMessage m
            m.copy(poll = p.copy(answers = p.answers.map { a ->
                if (a.id == d.optInt("answer_id")) a.copy(count = a.count + delta, meVoted = if (mine) delta > 0 else a.meVoted) else a
            }))
        }
    }

    /** Remove indicadores de digitação expirados. */
    fun pruneTyping() {
        val now = System.currentTimeMillis()
        for ((c, m) in typing.toMap()) {
            val f = m.filterValues { it > now }
            if (f.size != m.size) { if (f.isEmpty()) typing.remove(c) else typing[c] = f }
        }
    }
}
