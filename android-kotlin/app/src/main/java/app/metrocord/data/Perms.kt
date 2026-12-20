package app.metrocord.data

/** Bits de permissão do Discord e cálculo local de permissões efetivas. */
object Perm {
    const val CREATE_INVITE = 1L shl 0
    const val KICK = 1L shl 1
    const val BAN = 1L shl 2
    const val ADMIN = 1L shl 3
    const val MANAGE_CHANNELS = 1L shl 4
    const val MANAGE_GUILD = 1L shl 5
    const val ADD_REACTIONS = 1L shl 6
    const val VIEW_AUDIT_LOG = 1L shl 7
    const val VIEW_CHANNEL = 1L shl 10
    const val SEND_MESSAGES = 1L shl 11
    const val MANAGE_MESSAGES = 1L shl 13
    const val EMBED_LINKS = 1L shl 14
    const val ATTACH_FILES = 1L shl 15
    const val READ_HISTORY = 1L shl 16
    const val MENTION_EVERYONE = 1L shl 17
    const val EXTERNAL_EMOJIS = 1L shl 18
    const val VIEW_GUILD_ANALYTICS = 1L shl 19
    const val CONNECT = 1L shl 20
    const val SPEAK = 1L shl 21
    const val MUTE_MEMBERS = 1L shl 22
    const val DEAFEN_MEMBERS = 1L shl 23
    const val MOVE_MEMBERS = 1L shl 24
    const val REQUEST_TO_SPEAK = 1L shl 32
    const val USE_SOUNDBOARD = 1L shl 42
    const val CHANGE_NICKNAME = 1L shl 26
    const val MANAGE_NICKNAMES = 1L shl 27
    const val MANAGE_ROLES = 1L shl 28
    const val MANAGE_WEBHOOKS = 1L shl 29
    const val MANAGE_EXPRESSIONS = 1L shl 30
    const val USE_COMMANDS = 1L shl 31
    const val MANAGE_EVENTS = 1L shl 33
    const val MANAGE_THREADS = 1L shl 34
    const val CREATE_PUBLIC_THREADS = 1L shl 35
    const val CREATE_PRIVATE_THREADS = 1L shl 36
    const val SEND_IN_THREADS = 1L shl 38
    const val MODERATE_MEMBERS = 1L shl 40
    const val SEND_VOICE_MESSAGES = 1L shl 46
    const val SEND_POLLS = 1L shl 49
    const val PIN_MESSAGES = 1L shl 51
    const val ALL = -1L

    /** Nomes legíveis para a tela de cargos. */
    val names = listOf(
        ADMIN to "Administrador", VIEW_AUDIT_LOG to "Ver registro de auditoria", MANAGE_GUILD to "Gerenciar servidor",
        MANAGE_ROLES to "Gerenciar cargos", MANAGE_CHANNELS to "Gerenciar canais", KICK to "Expulsar membros", BAN to "Banir membros",
        MODERATE_MEMBERS to "Castigar membros", CREATE_INVITE to "Criar convite", CHANGE_NICKNAME to "Alterar apelido",
        MANAGE_NICKNAMES to "Gerenciar apelidos", MANAGE_EXPRESSIONS to "Gerenciar expressões", MANAGE_WEBHOOKS to "Gerenciar webhooks",
        MANAGE_EVENTS to "Gerenciar eventos", VIEW_CHANNEL to "Ver canais", SEND_MESSAGES to "Enviar mensagens",
        SEND_IN_THREADS to "Enviar em threads", CREATE_PUBLIC_THREADS to "Criar threads públicas", CREATE_PRIVATE_THREADS to "Criar threads privadas",
        EMBED_LINKS to "Inserir links", ATTACH_FILES to "Anexar arquivos", ADD_REACTIONS to "Adicionar reações",
        EXTERNAL_EMOJIS to "Usar emojis externos", MENTION_EVERYONE to "Mencionar @everyone", MANAGE_MESSAGES to "Gerenciar mensagens",
        PIN_MESSAGES to "Fixar mensagens", MANAGE_THREADS to "Gerenciar threads", READ_HISTORY to "Ver histórico",
        USE_COMMANDS to "Usar comandos", SEND_POLLS to "Criar enquetes", SEND_VOICE_MESSAGES to "Enviar mensagens de voz",
        CONNECT to "Conectar (voz)", SPEAK to "Falar (voz)", MUTE_MEMBERS to "Silenciar membros", DEAFEN_MEMBERS to "Ensurdecer membros",
        MOVE_MEMBERS to "Mover membros", REQUEST_TO_SPEAK to "Pedir para falar (palco)", USE_SOUNDBOARD to "Usar soundboard",
        VIEW_GUILD_ANALYTICS to "Ver estatísticas do servidor",
    )

    fun base(guild: Guild, roles: Map<Long, Role>, member: Member?, userId: Long): Long {
        if (guild.ownerId == userId) return ALL
        var p = roles[guild.id]?.permissions ?: 0L
        member?.roles?.forEach { p = p or (roles[it]?.permissions ?: 0L) }
        return if (p and ADMIN != 0L) ALL else p
    }

    fun channel(base: Long, guildId: Long, channel: Channel, member: Member?, userId: Long, parent: Channel? = null): Long {
        if (base == ALL) return ALL
        // Threads herdam as permissões do canal pai.
        val ch = if (channel.isThread && parent != null) parent else channel
        var p = base
        ch.overwrites.firstOrNull { it.id == guildId }?.let { p = (p and it.deny.inv()) or it.allow }
        var allow = 0L; var deny = 0L
        member?.roles?.forEach { r -> ch.overwrites.firstOrNull { it.id == r && it.type == 0 }?.let { allow = allow or it.allow; deny = deny or it.deny } }
        p = (p and deny.inv()) or allow
        ch.overwrites.firstOrNull { it.id == userId && it.type == 1 }?.let { p = (p and it.deny.inv()) or it.allow }
        if (member != null && member.timeoutUntil > System.currentTimeMillis()) p = p and (VIEW_CHANNEL or READ_HISTORY)
        if (p and VIEW_CHANNEL == 0L) return 0
        return p
    }
}
