package app.metrocord.test

import app.metrocord.data.snowflakeAt
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Dados falsos, porém realistas, no formato que o Discord envia. */
object Fx {
    const val ME = 1000L
    const val ANNE = 1001L
    const val LOOPY = 1002L
    const val BOT = 1003L
    const val KYO = 1004L
    const val STRANGER = 1005L

    const val GUILD = 2000L
    const val GUILD2 = 2100L
    const val ROLE_MOD = 2001L
    const val ROLE_ART = 2002L

    const val CAT_TEXT = 3000L
    const val GENERAL = 3001L
    const val MEDIA = 3002L
    const val NEWS = 3003L
    const val FORUM = 3004L
    const val VOICE = 3005L
    const val STAGE = 3006L
    const val RULES = 3007L
    const val CAT_VOICE = 3008L
    const val THREAD = 3009L
    const val G2_GENERAL = 3101L

    const val DM_ANNE = 4000L
    const val GROUP = 4001L
    const val DM_REQUEST = 4002L

    val now: Long = System.currentTimeMillis()
    fun iso(ms: Long): String = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Instant.ofEpochMilli(ms).atOffset(ZoneOffset.UTC))
    /** Snowflake de "há [minutes] minutos" (+ um deslocamento para ser único). */
    fun sf(minutesAgo: Double, salt: Int = 0): Long = snowflakeAt(now - (minutesAgo * 60_000).toLong()) + salt

    fun o(vararg p: Pair<String, Any?>): JSONObject = JSONObject().apply { p.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) } }
    fun a(vararg v: Any?): JSONArray = JSONArray().apply { v.forEach { put(it ?: JSONObject.NULL) } }

    fun user(id: Long, username: String, global: String?, avatar: String? = "av$id", bot: Boolean = false, clan: String? = null) = o(
        "id" to "$id", "username" to username, "global_name" to global, "avatar" to avatar, "discriminator" to "0",
        "bot" to bot, "public_flags" to if (id == ANNE) (1 shl 6) or (1 shl 22) else 0,
        "primary_guild" to clan?.let { o("tag" to it, "identity_enabled" to true, "identity_guild_id" to "$GUILD", "badge" to null) },
    )

    val users = listOf(
        user(ANNE, ".a.n.n.e.__", "anne"),
        user(LOOPY, "loopy", "Loopy", clan = ":3"),
        user(BOT, "moonbot", "MoonBot", bot = true),
        user(KYO, "kyo.dev", "Kyo", avatar = null),
        user(STRANGER, "random_guy", "Random Guy"),
    )
    val meUser = user(ME, "kywoosh", "kywoosh", clan = "MONO").put("email", "eu@example.com").put("verified", true).put("mfa_enabled", false)
        .put("premium_type", 0).put("phone", JSONObject.NULL).put("bio", "oi, eu uso Metrocord")

    fun role(id: Long, name: String, color: Int, pos: Int, perms: Long, hoist: Boolean = false) = o(
        "id" to "$id", "name" to name, "color" to color, "position" to pos, "permissions" to "$perms", "hoist" to hoist,
        "managed" to false, "mentionable" to true,
    )

    fun channel(id: Long, type: Int, name: String, pos: Int, parent: Long? = null, topic: String? = null, last: Long = 0, extra: JSONObject? = null) = o(
        "id" to "$id", "type" to type, "name" to name, "position" to pos, "parent_id" to parent?.toString(), "topic" to topic,
        "last_message_id" to if (last > 0) "$last" else null, "permission_overwrites" to a(), "nsfw" to false, "rate_limit_per_user" to 0,
    ).also { c -> extra?.keys()?.forEach { c.put(it, extra.get(it)) } }

    val lastGeneral = sf(0.5, 9)

    fun guild(): JSONObject = o(
        "id" to "$GUILD",
        "properties" to o(
            "id" to "$GUILD", "name" to "Moonlight", "icon" to "gicon", "banner" to null, "owner_id" to "$ME",
            "description" to "Um servidor de teste", "premium_tier" to 1, "premium_subscription_count" to 6,
            "features" to a("COMMUNITY", "NEWS"), "verification_level" to 1, "default_message_notifications" to 1,
            "explicit_content_filter" to 2, "system_channel_id" to "$GENERAL", "vanity_url_code" to "moonlight", "preferred_locale" to "pt-BR",
        ),
        "joined_at" to iso(now - 400L * 86_400_000), "member_count" to 128,
        "roles" to a(
            role(GUILD, "@everyone", 0, 0, 1L or (1L shl 10) or (1L shl 11) or (1L shl 6) or (1L shl 14) or (1L shl 15) or (1L shl 16) or (1L shl 20) or (1L shl 21) or (1L shl 38)),
            role(ROLE_MOD, "Moderação", 0xE91E63, 2, 8L, hoist = true),
            role(ROLE_ART, "Artistas", 0x3498DB, 1, 0L, hoist = true),
        ),
        "emojis" to a(o("id" to "5001", "name" to "blobwave", "animated" to false, "available" to true), o("id" to "5002", "name" to "partyparrot", "animated" to true, "available" to true)),
        "stickers" to a(o("id" to "5101", "name" to "Gato", "format_type" to 1, "description" to "um gato")),
        "channels" to a(
            channel(RULES, 0, "📕║rules", 0, topic = "Leia antes de conversar"),
            channel(CAT_TEXT, 4, "Text Channels", 1),
            channel(GENERAL, 0, "┏ı|💬║general", 0, CAT_TEXT, "Conversa geral do **Moonlight** — seja gentil :)", lastGeneral),
            channel(MEDIA, 0, "media", 1, CAT_TEXT, last = sf(90.0)),
            channel(NEWS, 5, "announcements", 2, CAT_TEXT, last = sf(600.0)),
            channel(FORUM, 15, "suggestions", 3, CAT_TEXT, "Sugestões para o servidor", extra = o(
                "available_tags" to a(o("id" to "6001", "name" to "Ideia", "emoji_name" to "💡", "moderated" to false), o("id" to "6002", "name" to "Bug", "emoji_name" to "🐛", "moderated" to false)),
            )),
            channel(CAT_VOICE, 4, "Voz", 2),
            channel(VOICE, 2, "Geral", 0, CAT_VOICE, extra = o("bitrate" to 64000, "user_limit" to 0)),
            channel(STAGE, 13, "Palco", 1, CAT_VOICE),
        ),
        "threads" to a(
            channel(THREAD, 11, "Ideias de evento", 0, GENERAL, last = sf(30.0)).put("guild_id", "$GUILD").put("owner_id", "$ANNE")
                .put("thread_metadata", o("archived" to false, "locked" to false, "auto_archive_duration" to 1440, "archive_timestamp" to iso(now)))
                .put("member_count", 3).put("message_count", 12).put("member", o("user_id" to "$ME")),
        ),
        "guild_scheduled_events" to a(
            o("id" to "7001", "guild_id" to "$GUILD", "channel_id" to "$STAGE", "name" to "Noite de jogos", "description" to "Vamos jogar juntos!",
                "scheduled_start_time" to iso(now + 86_400_000), "scheduled_end_time" to null, "status" to 1, "entity_type" to 1, "user_count" to 14, "creator_id" to "$ANNE"),
        ),
        "stage_instances" to a(),
        "voice_states" to a(),
    )

    fun guild2(): JSONObject = o(
        "id" to "$GUILD2",
        "properties" to o("id" to "$GUILD2", "name" to "Rust BR", "icon" to null, "owner_id" to "$KYO", "features" to a(), "premium_tier" to 0),
        "joined_at" to iso(now - 30L * 86_400_000), "member_count" to 2048,
        "roles" to a(role(GUILD2, "@everyone", 0, 0, 1L or (1L shl 10) or (1L shl 11) or (1L shl 16) or (1L shl 6))),
        "emojis" to a(), "stickers" to a(), "threads" to a(), "guild_scheduled_events" to a(),
        "channels" to a(channel(G2_GENERAL, 0, "geral", 0, last = sf(2.0))),
    )

    fun member(uid: Long, nick: String? = null, vararg roles: Long) = o(
        "user_id" to "$uid", "nick" to nick, "roles" to JSONArray(roles.map { "$it" }), "joined_at" to iso(now - 100L * 86_400_000),
        "avatar" to null, "flags" to 0, "pending" to false, "communication_disabled_until" to null,
    )

    fun ready(sessionId: String = "sess-1"): JSONObject = o(
        "v" to 9, "session_id" to sessionId, "resume_gateway_url" to null, "analytics_token" to "x",
        "user" to meUser, "users" to JSONArray(users),
        "guilds" to a(guild(), guild2()),
        "merged_members" to a(
            a(member(ME, null, ROLE_MOD), member(ANNE, "anne ✿", ROLE_ART), member(LOOPY, null, ROLE_ART), member(BOT, null)),
            a(member(ME), member(KYO)),
        ),
        "private_channels" to a(
            o("id" to "$DM_ANNE", "type" to 1, "recipient_ids" to a("$ANNE"), "last_message_id" to "${sf(1.0, 3)}"),
            o("id" to "$GROUP", "type" to 3, "recipient_ids" to a("$ANNE", "$LOOPY", "$KYO"), "name" to "Rolê de sexta", "icon" to null, "owner_id" to "$ME", "last_message_id" to "${sf(45.0)}"),
            o("id" to "$DM_REQUEST", "type" to 1, "recipient_ids" to a("$STRANGER"), "last_message_id" to "${sf(200.0)}", "is_message_request" to true),
        ),
        "relationships" to a(
            o("id" to "$ANNE", "type" to 1, "nickname" to null, "since" to iso(now - 50L * 86_400_000)),
            o("id" to "$LOOPY", "type" to 1, "nickname" to "loopinho", "since" to iso(now - 20L * 86_400_000)),
            o("id" to "$KYO", "type" to 3, "nickname" to null, "since" to iso(now - 3_600_000)),
            o("id" to "$STRANGER", "type" to 2, "nickname" to null, "since" to iso(now - 3_600_000)),
        ),
        "read_state" to o("version" to 1, "partial" to false, "entries" to a(
            o("id" to "$GENERAL", "last_message_id" to "${sf(10.0)}", "mention_count" to 1, "last_pin_timestamp" to null),
            o("id" to "$MEDIA", "last_message_id" to "${sf(90.0)}", "mention_count" to 0),
            o("id" to "$NEWS", "last_message_id" to "${sf(600.0)}", "mention_count" to 0),
            o("id" to "$DM_ANNE", "last_message_id" to "${sf(5.0)}", "mention_count" to 2),
            o("id" to "$GROUP", "last_message_id" to "${sf(45.0)}", "mention_count" to 0),
        )),
        "user_guild_settings" to o("version" to 1, "partial" to false, "entries" to a(
            o("guild_id" to "$GUILD2", "muted" to false, "message_notifications" to 1, "suppress_everyone" to false, "suppress_roles" to false, "mobile_push" to true, "channel_overrides" to a()),
        )),
        "user_settings" to o("status" to "online", "custom_status" to o("text" to "programando 🌙", "emoji_name" to null),
            "guild_folders" to a(o("id" to null, "guild_ids" to a("$GUILD"), "name" to null, "color" to null), o("id" to null, "guild_ids" to a("$GUILD2"), "name" to null, "color" to null))),
        "notes" to o("$ANNE" to "amiga do servidor de arte"),
        "sessions" to a(o("session_id" to sessionId, "status" to "online", "activities" to a(), "client_info" to o("client" to "mobile", "os" to "android"))),
        "merged_presences" to o(
            "friends" to a(
                o("user_id" to "$ANNE", "status" to "dnd", "client_status" to o("mobile" to "dnd"), "activities" to a(o("type" to 0, "name" to "Half-Life 2", "timestamps" to o("start" to now - 720_000)))),
                o("user_id" to "$LOOPY", "status" to "idle", "client_status" to o("desktop" to "idle"), "activities" to a(o("type" to 4, "name" to "Custom Status", "state" to "desenhando 🎨"))),
            ),
            "guilds" to a(a(o("user_id" to "$BOT", "status" to "online", "client_status" to o("web" to "online"), "activities" to a(o("type" to 3, "name" to "/help")))), a()),
        ),
        "friend_suggestion_count" to 1,
        "country_code" to "BR",
    )

    // ---------------- mensagens ----------------

    fun msg(id: Long, channel: Long, author: JSONObject, content: String, guild: Long? = null, extra: JSONObject? = null) = o(
        "id" to "$id", "channel_id" to "$channel", "guild_id" to guild?.toString(), "author" to author, "content" to content,
        "timestamp" to iso(app.metrocord.data.snowflakeTime(id)), "edited_timestamp" to null, "type" to 0, "tts" to false,
        "mention_everyone" to false, "mentions" to a(), "mention_roles" to a(), "attachments" to a(), "embeds" to a(), "pinned" to false, "flags" to 0,
    ).also { m -> extra?.keys()?.forEach { m.put(it, extra.get(it)) } }

    fun u(id: Long) = if (id == ME) meUser else users.first { it.getString("id") == "$id" }

    fun generalMessages(): List<JSONObject> {
        val g = GUILD
        val first = sf(240.0)
        return listOf(
            msg(sf(300.0), GENERAL, u(ANNE), "", g, o("type" to 7)),
            msg(first, GENERAL, u(ANNE), "Bem-vindos ao **Moonlight**! Leiam <#$RULES> antes de tudo 🌙", g),
            msg(first + 1, GENERAL, u(ANNE), "e não esqueçam de pegar os cargos :blobwave: <:blobwave:5001>", g),
            msg(sf(200.0), GENERAL, u(LOOPY), "Markdown: **negrito**, *itálico*, __sublinhado__, ~~riscado~~, ||spoiler|| e `código`\n> citação de uma linha\n-# subtexto pequeno\n# Título", g),
            msg(sf(190.0), GENERAL, u(LOOPY), "```kotlin\nfun main() {\n    println(\"Olá, Metrocord!\") // comentário\n}\n```", g),
            msg(sf(120.0), GENERAL, u(BOT), "", g, o(
                "embeds" to a(o("type" to "rich", "title" to "Bem-vindo(a)!", "description" to "Use `/help` para ver os comandos.\n[Documentação](https://docs.discord.food)", "color" to 0x5865F2,
                    "fields" to a(o("name" to "Membros", "value" to "128", "inline" to true), o("name" to "Online", "value" to "42", "inline" to true)),
                    "footer" to o("text" to "MoonBot"), "timestamp" to iso(now - 7_200_000))),
                "components" to a(o("type" to 1, "components" to a(
                    o("type" to 2, "style" to 1, "label" to "Pegar cargo", "custom_id" to "role"),
                    o("type" to 2, "style" to 2, "label" to "Ajuda", "custom_id" to "help", "emoji" to o("name" to "❓")),
                    o("type" to 2, "style" to 5, "label" to "Site", "url" to "https://example.com"),
                ))),
                "interaction_metadata" to o("id" to "8001", "type" to 2, "name" to "welcome", "user" to u(ME)),
            )),
            msg(sf(60.0), GENERAL, u(ANNE), "qual jogo vocês preferem?", g, o(
                "poll" to o("question" to o("text" to "Jogo da noite de sexta?"), "answers" to a(
                    o("answer_id" to 1, "poll_media" to o("text" to "Minecraft", "emoji" to o("name" to "⛏️"))),
                    o("answer_id" to 2, "poll_media" to o("text" to "Among Us")),
                    o("answer_id" to 3, "poll_media" to o("text" to "Half-Life 2")),
                ), "expiry" to iso(now + 86_400_000), "allow_multiselect" to false, "layout_type" to 1,
                    "results" to o("is_finalized" to false, "answer_counts" to a(o("id" to 1, "count" to 5, "me_voted" to true), o("id" to 2, "count" to 2, "me_voted" to false), o("id" to 3, "count" to 7, "me_voted" to false)))),
                "reactions" to a(o("emoji" to o("id" to null, "name" to "🔥"), "count" to 3, "me" to true, "burst_count" to 0, "count_details" to o("normal" to 3, "burst" to 0)),
                    o("emoji" to o("id" to "5001", "name" to "blobwave"), "count" to 1, "me" to false, "count_details" to o("normal" to 1, "burst" to 0))),
            )),
            msg(sf(12.0), GENERAL, u(LOOPY), "olha esse gato", g, o(
                "attachments" to a(o("id" to "9001", "filename" to "gato.png", "size" to 123456, "url" to "CDN/attachments/$GENERAL/9001/gato.png",
                    "proxy_url" to "CDN/attachments/$GENERAL/9001/gato.png", "width" to 640, "height" to 480, "content_type" to "image/png")),
            )),
            msg(sf(8.0), GENERAL, u(ANNE), "<@$ME> você viu isso? <t:${(now / 1000) - 3600}:R>", g, o("mentions" to a(u(ME)))),
            msg(sf(6.0), GENERAL, u(ME), "vi sim kkkk", g, o(
                "message_reference" to o("message_id" to "${sf(8.0)}", "channel_id" to "$GENERAL", "guild_id" to "$g", "type" to 0),
                "referenced_message" to msg(sf(8.0), GENERAL, u(ANNE), "<@$ME> você viu isso?", g),
                "edited_timestamp" to iso(now - 300_000),
            )),
            msg(sf(3.0), GENERAL, u(KYO), "alguém sabe Kotlin? tô fazendo um cliente com **Compose** e *Material 3 Expressive*", g),
            msg(lastGeneral, GENERAL, u(ANNE), "eu sei! manda aí", g),
        )
    }

    fun dmMessages(): List<JSONObject> = listOf(
        msg(sf(30.0), DM_ANNE, u(ME), "do mal"),
        msg(sf(29.0), DM_ANNE, u(ANNE), "eu desativei o LG Channels"),
        msg(sf(28.0), DM_ANNE, u(ME), "imagem do speed com peak peak peak no fundo", extra = o(
            "message_reference" to o("message_id" to "${sf(29.0)}", "channel_id" to "$DM_ANNE"),
            "referenced_message" to msg(sf(29.0), DM_ANNE, u(ANNE), "eu desativei o LG Channels"),
        )),
        msg(sf(10.0), DM_ANNE, u(ANNE), "jailbreak em TV LG é muito fácil btw"),
        msg(sf(10.0, 1), DM_ANNE, u(ANNE), "finalmente larguei a North Tech"),
        msg(sf(5.0), DM_ANNE, u(ME), "Windows North Tech"),
        msg(sf(1.0, 3), DM_ANNE, u(ANNE), "haha eu peguei a referência"),
    )

    fun groupMessages(): List<JSONObject> = listOf(
        msg(sf(50.0), GROUP, u(ME), "", extra = o("type" to 1, "mentions" to a(u(KYO)))),
        msg(sf(45.0), GROUP, u(LOOPY), "bora sexta?"),
    )

    fun threadMessages(): List<JSONObject> = listOf(
        msg(sf(31.0), THREAD, u(ANNE), "Que tal uma noite de karaokê?", GUILD),
        msg(sf(30.0), THREAD, u(LOOPY), "apoio!!", GUILD),
    )

    fun messagesFor(channel: Long): List<JSONObject> = when (channel) {
        GENERAL -> generalMessages()
        DM_ANNE -> dmMessages()
        GROUP -> groupMessages()
        THREAD -> threadMessages()
        else -> emptyList()
    }

    fun profile(id: Long): JSONObject = o(
        "user" to u(id).put("bio", if (id == ANNE) "se eu for meio aleatória é só anne moments" else "").put("banner", if (id == ANNE) "banner1" else null).put("accent_color", 0xE91E63),
        "user_profile" to o("bio" to if (id == ANNE) "se eu for meio aleatória é só anne moments" else "", "pronouns" to if (id == ANNE) "she/her" else "", "accent_color" to 0xE91E63, "banner" to if (id == ANNE) "banner1" else null),
        "badges" to a(o("id" to "hypesquad_house_2", "description" to "HypeSquad Brilliance", "icon" to "badge1"), o("id" to "active_developer", "description" to "Desenvolvedor ativo", "icon" to "badge2")),
        "mutual_guilds" to a(o("id" to "$GUILD", "nick" to "anne ✿")),
        "mutual_friends" to a(u(LOOPY)),
        "mutual_friends_count" to 1,
        "connected_accounts" to a(o("type" to "github", "id" to "1", "name" to "keryhex", "verified" to true)),
        "premium_since" to null,
        "guild_member" to o("user" to u(id), "roles" to a("$ROLE_ART"), "nick" to "anne ✿", "joined_at" to iso(now - 100L * 86_400_000)),
        "guild_member_profile" to o("bio" to null, "pronouns" to null),
    )
}
