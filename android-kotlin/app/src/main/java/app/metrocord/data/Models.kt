package app.metrocord.data

import androidx.compose.runtime.Immutable
import app.metrocord.net.Rest
import app.metrocord.net.each
import app.metrocord.net.id
import app.metrocord.net.idOrNull
import app.metrocord.net.ids
import app.metrocord.net.map
import app.metrocord.net.str
import org.json.JSONObject
import java.time.Instant

/** Tipos de canal do Discord. */
object ChannelType {
    const val TEXT = 0; const val DM = 1; const val VOICE = 2; const val GROUP_DM = 3; const val CATEGORY = 4
    const val ANNOUNCEMENT = 5; const val ANNOUNCEMENT_THREAD = 10; const val PUBLIC_THREAD = 11
    const val PRIVATE_THREAD = 12; const val STAGE = 13; const val DIRECTORY = 14; const val FORUM = 15; const val MEDIA = 16
    fun isThread(t: Int) = t == 10 || t == 11 || t == 12
    fun isVoice(t: Int) = t == VOICE || t == STAGE
    fun isPrivate(t: Int) = t == DM || t == GROUP_DM
    fun isForum(t: Int) = t == FORUM || t == MEDIA
    fun isText(t: Int) = t == TEXT || t == ANNOUNCEMENT || isThread(t) || isPrivate(t) || isVoice(t)
}

/** Converte um timestamp ISO-8601 do Discord ("2026-12-17T16:30:45.123000+00:00") para epoch ms. */
fun ts(s: String?): Long {
    if (s.isNullOrBlank()) return 0L
    return runCatching { java.time.OffsetDateTime.parse(s).toInstant().toEpochMilli() }
        .recoverCatching { Instant.parse(s).toEpochMilli() }
        .onFailure { app.metrocord.Log.w("ts", "timestamp inválido: $s") }
        .getOrDefault(0L)
}
fun snowflakeTime(id: Long): Long = (id shr 22) + 1420070400000L
fun snowflakeAt(ms: Long): Long = (ms - 1420070400000L) shl 22

fun cdnUrl(path: String, hash: String?, size: Int = 128, animated: Boolean = true): String? {
    if (hash == null) return null
    val ext = if (animated && hash.startsWith("a_")) "gif" else "webp"
    return "${Rest.CDN}/$path/$hash.$ext?size=$size"
}

@Immutable
data class User(
    val id: Long,
    val username: String,
    val globalName: String? = null,
    val discriminator: String = "0",
    val avatar: String? = null,
    val bot: Boolean = false,
    val system: Boolean = false,
    val publicFlags: Long = 0,
    val banner: String? = null,
    val accentColor: Int? = null,
    val avatarDecoration: String? = null,
    val clanTag: String? = null,
    val pronouns: String? = null,
    val bio: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val mfaEnabled: Boolean = false,
    val premiumType: Int = 0,
    val verified: Boolean = false,
) {
    val displayName get() = globalName?.takeIf { it.isNotBlank() } ?: username
    val tag get() = if (discriminator == "0" || discriminator.isBlank()) "@$username" else "$username#$discriminator"
    fun avatarUrl(size: Int = 96): String = cdnUrl("avatars/$id", avatar, size)
        ?: "${Rest.CDN}/embed/avatars/${if (discriminator == "0" || discriminator.isBlank()) ((id shr 22) % 6) else (discriminator.toIntOrNull() ?: 0) % 5}.png"

    fun bannerUrl(size: Int = 600) = cdnUrl("banners/$id", banner, size)

    companion object {
        fun parse(o: JSONObject) = User(
            id = o.id("id"),
            username = o.optString("username", "?"),
            globalName = o.str("global_name"),
            discriminator = o.optString("discriminator", "0"),
            avatar = o.str("avatar"),
            bot = o.optBoolean("bot"),
            system = o.optBoolean("system"),
            publicFlags = o.optLong("public_flags"),
            banner = o.str("banner"),
            accentColor = if (o.isNull("accent_color")) null else o.optInt("accent_color"),
            avatarDecoration = o.optJSONObject("avatar_decoration_data")?.str("asset"),
            clanTag = (o.optJSONObject("primary_guild") ?: o.optJSONObject("clan"))?.takeIf { it.optBoolean("identity_enabled") }?.str("tag"),
            pronouns = o.str("pronouns"),
            bio = o.str("bio"),
            email = o.str("email"),
            phone = o.str("phone"),
            mfaEnabled = o.optBoolean("mfa_enabled"),
            premiumType = o.optInt("premium_type"),
            verified = o.optBoolean("verified"),
        )
    }
}

@Immutable
data class Member(
    val userId: Long,
    val nick: String? = null,
    val roles: List<Long> = emptyList(),
    val avatar: String? = null,
    val joinedAt: Long = 0,
    val premiumSince: Long = 0,
    val timeoutUntil: Long = 0,
    val pending: Boolean = false,
    val flags: Long = 0,
) {
    companion object {
        fun parse(o: JSONObject, userId: Long = 0) = Member(
            userId = o.optJSONObject("user")?.id("id") ?: o.idOrNull("user_id") ?: userId,
            nick = o.str("nick"),
            roles = o.ids("roles"),
            avatar = o.str("avatar"),
            joinedAt = ts(o.str("joined_at")),
            premiumSince = ts(o.str("premium_since")),
            timeoutUntil = ts(o.str("communication_disabled_until")),
            pending = o.optBoolean("pending"),
            flags = o.optLong("flags"),
        )
    }
}

@Immutable
data class Role(
    val id: Long, val name: String, val color: Int, val position: Int, val permissions: Long,
    val hoist: Boolean, val mentionable: Boolean, val managed: Boolean, val icon: String?, val unicodeEmoji: String?,
) {
    companion object {
        fun parse(o: JSONObject) = Role(
            id = o.id("id"), name = o.optString("name"),
            color = o.optJSONObject("colors")?.optInt("primary_color", o.optInt("color")) ?: o.optInt("color"),
            position = o.optInt("position"),
            permissions = o.optString("permissions", "0").toLongOrNull() ?: 0L,
            hoist = o.optBoolean("hoist"), mentionable = o.optBoolean("mentionable"), managed = o.optBoolean("managed"),
            icon = o.str("icon"), unicodeEmoji = o.str("unicode_emoji"),
        )
    }
}

@Immutable
data class Emoji(val id: Long?, val name: String, val animated: Boolean = false, val available: Boolean = true, val guildId: Long? = null) {
    val url get() = id?.let { "${Rest.CDN}/emojis/$it.${if (animated) "gif" else "webp"}?size=48&quality=lossless" }
    /** Formato usado nas rotas de reação: `nome:id` ou o próprio caractere unicode. */
    val apiName get() = if (id != null) "$name:$id" else name
    val markdown get() = if (id != null) "<${if (animated) "a" else ""}:$name:$id>" else name

    companion object {
        fun parse(o: JSONObject, guildId: Long? = null) = Emoji(
            o.idOrNull("id"), o.optString("name", "?"), o.optBoolean("animated"), o.optBoolean("available", true), guildId,
        )
    }
}

@Immutable
data class Sticker(val id: Long, val name: String, val format: Int, val description: String? = null, val guildId: Long? = null) {
    val url get() = when (format) {
        4 -> "https://media.discordapp.net/stickers/$id.gif"
        3 -> null // Lottie: não renderizado
        else -> "https://media.discordapp.net/stickers/$id.webp?size=160"
    }
    companion object {
        fun parse(o: JSONObject) = Sticker(o.id("id"), o.optString("name"), o.optInt("format_type", 1), o.str("description"), o.idOrNull("guild_id"))
    }
}

@Immutable
data class Overwrite(val id: Long, val type: Int, val allow: Long, val deny: Long) {
    companion object {
        fun parse(o: JSONObject) = Overwrite(o.id("id"), o.optInt("type"), o.optString("allow", "0").toLongOrNull() ?: 0, o.optString("deny", "0").toLongOrNull() ?: 0)
    }
}

@Immutable
data class ForumTag(val id: Long, val name: String, val emojiName: String?, val emojiId: Long?, val moderated: Boolean)

@Immutable
data class Channel(
    val id: Long,
    val type: Int,
    val guildId: Long? = null,
    val name: String = "",
    val topic: String? = null,
    val position: Int = 0,
    val parentId: Long? = null,
    val nsfw: Boolean = false,
    val lastMessageId: Long = 0,
    val rateLimit: Int = 0,
    val overwrites: List<Overwrite> = emptyList(),
    val recipients: List<Long> = emptyList(),
    val icon: String? = null,
    val ownerId: Long? = null,
    val archived: Boolean = false,
    val locked: Boolean = false,
    val archiveTimestamp: Long = 0,
    val autoArchive: Int = 0,
    val memberCount: Int = 0,
    val messageCount: Int = 0,
    val appliedTags: List<Long> = emptyList(),
    val availableTags: List<ForumTag> = emptyList(),
    val flags: Long = 0,
    val bitrate: Int = 0,
    val userLimit: Int = 0,
    val lastPinTimestamp: Long = 0,
    val status: String? = null,
    val isMessageRequest: Boolean = false,
    val isSpam: Boolean = false,
    val joined: Boolean = false,
) {
    val isThread get() = ChannelType.isThread(type)
    companion object {
        fun parse(o: JSONObject, guildId: Long? = null): Channel {
            val meta = o.optJSONObject("thread_metadata")
            val recips = o.optJSONArray("recipients")?.let { a -> List(a.length()) { a.optJSONObject(it)?.id("id") ?: 0L } }
                ?: o.ids("recipient_ids")
            return Channel(
                id = o.id("id"), type = o.optInt("type"),
                guildId = o.idOrNull("guild_id") ?: guildId,
                name = o.optString("name", ""),
                topic = o.str("topic"),
                position = o.optInt("position"),
                parentId = o.idOrNull("parent_id"),
                nsfw = o.optBoolean("nsfw"),
                lastMessageId = o.optString("last_message_id", "0").toLongOrNull() ?: 0L,
                rateLimit = o.optInt("rate_limit_per_user"),
                overwrites = o.optJSONArray("permission_overwrites").map(Overwrite::parse),
                recipients = recips,
                icon = o.str("icon"),
                ownerId = o.idOrNull("owner_id"),
                archived = meta?.optBoolean("archived") ?: false,
                locked = meta?.optBoolean("locked") ?: false,
                archiveTimestamp = ts(meta?.str("archive_timestamp")),
                autoArchive = meta?.optInt("auto_archive_duration") ?: o.optInt("default_auto_archive_duration"),
                memberCount = o.optInt("member_count"),
                messageCount = o.optInt("message_count"),
                appliedTags = o.ids("applied_tags"),
                availableTags = o.optJSONArray("available_tags").map {
                    ForumTag(it.id("id"), it.optString("name"), it.str("emoji_name"), it.idOrNull("emoji_id"), it.optBoolean("moderated"))
                },
                flags = o.optLong("flags"),
                bitrate = o.optInt("bitrate"),
                userLimit = o.optInt("user_limit"),
                lastPinTimestamp = ts(o.str("last_pin_timestamp")),
                status = o.str("status"),
                isMessageRequest = o.optBoolean("is_message_request"),
                isSpam = o.optBoolean("is_spam"),
                joined = o.has("member"),
            )
        }
    }
}

@Immutable
data class Guild(
    val id: Long,
    val name: String,
    val icon: String? = null,
    val banner: String? = null,
    val splash: String? = null,
    val description: String? = null,
    val ownerId: Long = 0,
    val memberCount: Int = 0,
    val premiumTier: Int = 0,
    val premiumCount: Int = 0,
    val features: List<String> = emptyList(),
    val systemChannelId: Long? = null,
    val rulesChannelId: Long? = null,
    val afkChannelId: Long? = null,
    val vanity: String? = null,
    val verificationLevel: Int = 0,
    val mfaLevel: Int = 0,
    val nsfwLevel: Int = 0,
    val explicitFilter: Int = 0,
    val defaultNotifications: Int = 0,
    val joinedAt: Long = 0,
    val unavailable: Boolean = false,
) {
    fun iconUrl(size: Int = 96) = cdnUrl("icons/$id", icon, size)
    fun bannerUrl(size: Int = 600) = cdnUrl("banners/$id", banner, size)
    val acronym get() = name.split(' ').filter { it.isNotBlank() }.joinToString("") { it.take(1) }.take(4)

    companion object {
        fun parse(o: JSONObject, base: JSONObject = o) = Guild(
            id = o.id("id"),
            name = o.optString("name", "?"),
            icon = o.str("icon"),
            banner = o.str("banner"),
            splash = o.str("splash"),
            description = o.str("description"),
            ownerId = o.id("owner_id"),
            memberCount = base.optInt("member_count", o.optInt("approximate_member_count")),
            premiumTier = o.optInt("premium_tier"),
            premiumCount = base.optInt("premium_subscription_count", o.optInt("premium_subscription_count")),
            features = o.optJSONArray("features")?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList(),
            systemChannelId = o.idOrNull("system_channel_id"),
            rulesChannelId = o.idOrNull("rules_channel_id"),
            afkChannelId = o.idOrNull("afk_channel_id"),
            vanity = o.str("vanity_url_code"),
            verificationLevel = o.optInt("verification_level"),
            mfaLevel = o.optInt("mfa_level"),
            nsfwLevel = o.optInt("nsfw_level"),
            explicitFilter = o.optInt("explicit_content_filter"),
            defaultNotifications = o.optInt("default_message_notifications"),
            joinedAt = ts(base.str("joined_at")),
            unavailable = base.optBoolean("unavailable"),
        )
    }
}

@Immutable
data class Attachment(
    val id: Long, val filename: String, val url: String, val proxyUrl: String, val size: Long,
    val width: Int, val height: Int, val contentType: String?, val description: String?, val duration: Double, val spoiler: Boolean,
) {
    val isImage get() = contentType?.startsWith("image/") == true || (width > 0 && contentType?.startsWith("video/") != true)
    val isVideo get() = contentType?.startsWith("video/") == true
    val isAudio get() = contentType?.startsWith("audio/") == true
    fun preview(maxW: Int): String {
        val sep = if (proxyUrl.contains('?')) '&' else '?'
        if (!isImage || width == 0) return proxyUrl
        val w = minOf(width, maxW); val h = if (width == 0) 0 else (height.toLong() * w / width).toInt()
        return "$proxyUrl${sep}format=webp&width=$w&height=$h"
    }
    companion object {
        fun parse(o: JSONObject) = Attachment(
            o.id("id"), o.optString("filename"), o.optString("url"), o.optString("proxy_url", o.optString("url")), o.optLong("size"),
            o.optInt("width"), o.optInt("height"), o.str("content_type"), o.str("description"), o.optDouble("duration_secs", 0.0),
            o.optString("filename").startsWith("SPOILER_") || (o.optLong("flags") and 8L) != 0L,
        )
    }
}

@Immutable
data class EmbedField(val name: String, val value: String, val inline: Boolean)

@Immutable
data class Embed(
    val type: String, val title: String?, val description: String?, val url: String?, val color: Int?,
    val authorName: String?, val authorIcon: String?, val authorUrl: String?,
    val footer: String?, val footerIcon: String?, val timestamp: Long,
    val image: String?, val imageW: Int, val imageH: Int, val thumbnail: String?, val thumbW: Int, val thumbH: Int,
    val video: String?, val provider: String?, val fields: List<EmbedField>,
) {
    companion object {
        fun parse(o: JSONObject): Embed {
            val img = o.optJSONObject("image"); val th = o.optJSONObject("thumbnail"); val vid = o.optJSONObject("video")
            fun media(m: JSONObject?) = m?.let { it.str("proxy_url") ?: it.str("url") }
            return Embed(
                o.optString("type", "rich"), o.str("title"), o.str("description"), o.str("url"),
                if (o.has("color")) o.optInt("color") else null,
                o.optJSONObject("author")?.str("name"), o.optJSONObject("author")?.let { it.str("proxy_icon_url") ?: it.str("icon_url") }, o.optJSONObject("author")?.str("url"),
                o.optJSONObject("footer")?.str("text"), o.optJSONObject("footer")?.let { it.str("proxy_icon_url") ?: it.str("icon_url") }, ts(o.str("timestamp")),
                media(img), img?.optInt("width") ?: 0, img?.optInt("height") ?: 0,
                media(th), th?.optInt("width") ?: 0, th?.optInt("height") ?: 0,
                vid?.str("url"), o.optJSONObject("provider")?.str("name"),
                o.optJSONArray("fields").map { EmbedField(it.optString("name"), it.optString("value"), it.optBoolean("inline")) },
            )
        }
    }
}

@Immutable
data class Reaction(val emoji: Emoji, val count: Int, val me: Boolean, val burstCount: Int = 0, val meBurst: Boolean = false) {
    companion object {
        fun parse(o: JSONObject): Reaction {
            val d = o.optJSONObject("count_details")
            return Reaction(Emoji.parse(o.getJSONObject("emoji")), o.optInt("count"), o.optBoolean("me"), d?.optInt("burst") ?: 0, o.optBoolean("me_burst"))
        }
    }
}

@Immutable
data class PollAnswer(val id: Int, val text: String, val emoji: Emoji?, val count: Int, val meVoted: Boolean)

@Immutable
data class Poll(val question: String, val answers: List<PollAnswer>, val expiry: Long, val multiselect: Boolean, val finalized: Boolean) {
    val total get() = answers.sumOf { it.count }
    companion object {
        fun parse(o: JSONObject): Poll {
            val counts = HashMap<Int, Pair<Int, Boolean>>()
            val res = o.optJSONObject("results")
            res?.optJSONArray("answer_counts").each { counts[it.optInt("id")] = it.optInt("count") to it.optBoolean("me_voted") }
            return Poll(
                o.optJSONObject("question")?.optString("text") ?: "",
                o.optJSONArray("answers").map {
                    val m = it.optJSONObject("poll_media")
                    val id = it.optInt("answer_id")
                    PollAnswer(id, m?.optString("text") ?: "", m?.optJSONObject("emoji")?.let(Emoji::parse), counts[id]?.first ?: 0, counts[id]?.second ?: false)
                },
                ts(o.str("expiry")), o.optBoolean("allow_multiselect"), res?.optBoolean("is_finalized") ?: false,
            )
        }
    }
}

/** Componente de mensagem (botões, menus, e os componentes de layout novos). */
@Immutable
data class Component(
    val type: Int,
    val id: Int = 0,
    val style: Int = 0,
    val label: String? = null,
    val emoji: Emoji? = null,
    val customId: String? = null,
    val url: String? = null,
    val disabled: Boolean = false,
    val placeholder: String? = null,
    val options: List<SelectOption> = emptyList(),
    val minValues: Int = 1,
    val maxValues: Int = 1,
    val content: String? = null,
    val media: List<String> = emptyList(),
    val accent: Int? = null,
    val spoiler: Boolean = false,
    val children: List<Component> = emptyList(),
    val accessory: Component? = null,
) {
    companion object {
        fun parse(o: JSONObject): Component {
            val media = buildList {
                o.optJSONObject("media")?.let { m -> (m.str("proxy_url") ?: m.str("url"))?.let(::add) }
                o.optJSONArray("items").each { i -> i.optJSONObject("media")?.let { m -> (m.str("proxy_url") ?: m.str("url"))?.let(::add) } }
                o.optJSONObject("file")?.let { m -> (m.str("proxy_url") ?: m.str("url"))?.let(::add) }
            }
            return Component(
                type = o.optInt("type"), id = o.optInt("id"), style = o.optInt("style"), label = o.str("label"),
                emoji = o.optJSONObject("emoji")?.let(Emoji::parse), customId = o.str("custom_id"), url = o.str("url"),
                disabled = o.optBoolean("disabled"), placeholder = o.str("placeholder"),
                options = o.optJSONArray("options").map {
                    SelectOption(it.optString("label"), it.optString("value"), it.str("description"), it.optJSONObject("emoji")?.let(Emoji::parse), it.optBoolean("default"))
                },
                minValues = o.optInt("min_values", 1), maxValues = o.optInt("max_values", 1),
                content = o.str("content"), media = media,
                accent = if (o.has("accent_color") && !o.isNull("accent_color")) o.optInt("accent_color") else null,
                spoiler = o.optBoolean("spoiler"),
                children = o.optJSONArray("components").map(::parse),
                accessory = o.optJSONObject("accessory")?.let(::parse),
            )
        }
    }
}

@Immutable
data class SelectOption(val label: String, val value: String, val description: String?, val emoji: Emoji?, val default: Boolean)

/** Mensagem encaminhada (snapshot). */
@Immutable
data class Snapshot(val content: String, val attachments: List<Attachment>, val embeds: List<Embed>, val timestamp: Long)

@Immutable
data class Message(
    val id: Long,
    val channelId: Long,
    val guildId: Long? = null,
    val author: User,
    val content: String,
    val timestamp: Long,
    val edited: Long = 0,
    val type: Int = 0,
    val attachments: List<Attachment> = emptyList(),
    val embeds: List<Embed> = emptyList(),
    val reactions: List<Reaction> = emptyList(),
    val mentions: List<Long> = emptyList(),
    val mentionRoles: List<Long> = emptyList(),
    val mentionEveryone: Boolean = false,
    val pinned: Boolean = false,
    val flags: Long = 0,
    val refChannelId: Long? = null,
    val refMessageId: Long? = null,
    val refGuildId: Long? = null,
    val refType: Int = 0,
    val replied: Message? = null,
    val stickers: List<Sticker> = emptyList(),
    val poll: Poll? = null,
    val components: List<Component> = emptyList(),
    val snapshots: List<Snapshot> = emptyList(),
    val threadId: Long? = null,
    val threadName: String? = null,
    val threadCount: Int = 0,
    val interactionName: String? = null,
    val interactionUser: User? = null,
    val applicationId: Long? = null,
    val webhookId: Long? = null,
    val nonce: String? = null,
    val callParticipants: List<Long> = emptyList(),
    val callEnded: Long = 0,
    val state: Int = SENT,
    val localUploads: Int = 0,
) {
    val isSystem get() = type !in setOf(0, 19, 20, 23)
    val isEphemeral get() = flags and 64L != 0L
    val isForward get() = refType == 1 && snapshots.isNotEmpty()

    companion object {
        const val SENT = 0; const val SENDING = 1; const val FAILED = 2

        fun parse(o: JSONObject, users: (JSONObject) -> User = User::parse): Message {
            val ref = o.optJSONObject("message_reference")
            val thread = o.optJSONObject("thread")
            val im = o.optJSONObject("interaction_metadata") ?: o.optJSONObject("interaction")
            return Message(
                id = o.id("id"),
                channelId = o.id("channel_id"),
                guildId = o.idOrNull("guild_id"),
                author = o.optJSONObject("author")?.let(users) ?: User(0, "?"),
                content = o.optString("content"),
                timestamp = ts(o.str("timestamp")).takeIf { it > 0 } ?: snowflakeTime(o.id("id")),
                edited = ts(o.str("edited_timestamp")),
                type = o.optInt("type"),
                attachments = o.optJSONArray("attachments").map(Attachment::parse),
                embeds = o.optJSONArray("embeds").map(Embed::parse),
                reactions = o.optJSONArray("reactions").map(Reaction::parse),
                mentions = o.optJSONArray("mentions").map { users(it).id },
                mentionRoles = o.ids("mention_roles"),
                mentionEveryone = o.optBoolean("mention_everyone"),
                pinned = o.optBoolean("pinned"),
                flags = o.optLong("flags"),
                refChannelId = ref?.idOrNull("channel_id"),
                refMessageId = ref?.idOrNull("message_id"),
                refGuildId = ref?.idOrNull("guild_id"),
                refType = ref?.optInt("type") ?: 0,
                replied = o.optJSONObject("referenced_message")?.let { runCatching { parse(it, users) }.getOrNull() },
                stickers = o.optJSONArray("sticker_items").map(Sticker::parse),
                poll = o.optJSONObject("poll")?.let(Poll::parse),
                components = o.optJSONArray("components").map(Component::parse),
                snapshots = o.optJSONArray("message_snapshots").map {
                    val m = it.optJSONObject("message") ?: JSONObject()
                    Snapshot(m.optString("content"), m.optJSONArray("attachments").map(Attachment::parse), m.optJSONArray("embeds").map(Embed::parse), ts(m.str("timestamp")))
                },
                threadId = thread?.id("id"),
                threadName = thread?.optString("name"),
                threadCount = thread?.optInt("message_count") ?: 0,
                interactionName = im?.str("name") ?: im?.optJSONObject("target_message")?.let { null },
                interactionUser = im?.optJSONObject("user")?.let(users),
                applicationId = o.idOrNull("application_id"),
                webhookId = o.idOrNull("webhook_id"),
                nonce = o.str("nonce"),
                callParticipants = o.optJSONObject("call")?.ids("participants") ?: emptyList(),
                callEnded = ts(o.optJSONObject("call")?.str("ended_timestamp")),
            )
        }
    }
}

@Immutable
data class Activity(val name: String, val type: Int, val state: String?, val details: String?, val emoji: Emoji?, val url: String?, val start: Long, val appId: Long?, val largeImage: String?) {
    companion object {
        fun parse(o: JSONObject) = Activity(
            o.optString("name"), o.optInt("type"), o.str("state"), o.str("details"), o.optJSONObject("emoji")?.let(Emoji::parse), o.str("url"),
            o.optJSONObject("timestamps")?.optLong("start") ?: 0L, o.idOrNull("application_id"), o.optJSONObject("assets")?.str("large_image"),
        )
    }
}

@Immutable
data class Presence(val status: String, val activities: List<Activity>, val mobile: Boolean, val desktop: Boolean, val web: Boolean) {
    val custom get() = activities.firstOrNull { it.type == 4 }
    val main get() = activities.firstOrNull { it.type != 4 }
    companion object {
        val OFFLINE = Presence("offline", emptyList(), false, false, false)
        fun parse(o: JSONObject): Presence {
            val cs = o.optJSONObject("client_status")
            return Presence(
                o.optString("status", "offline"), o.optJSONArray("activities").map(Activity::parse),
                cs?.has("mobile") == true, cs?.has("desktop") == true, cs?.has("web") == true,
            )
        }
    }
}

@Immutable
data class Relationship(val id: Long, val type: Int, val nickname: String?, val since: Long) {
    companion object {
        const val FRIEND = 1; const val BLOCKED = 2; const val INCOMING = 3; const val OUTGOING = 4; const val IMPLICIT = 5
    }
}

@Immutable
data class VoiceState(
    val userId: Long, val channelId: Long, val guildId: Long?, val mute: Boolean, val deaf: Boolean, val video: Boolean, val stream: Boolean,
    val suppress: Boolean = false, val requestToSpeak: String? = null, val serverMute: Boolean = false, val serverDeaf: Boolean = false,
) {
    companion object {
        fun parse(o: JSONObject, guildId: Long? = null) = VoiceState(
            o.id("user_id"), o.id("channel_id"), o.idOrNull("guild_id") ?: guildId,
            o.optBoolean("self_mute") || o.optBoolean("mute"), o.optBoolean("self_deaf") || o.optBoolean("deaf"),
            o.optBoolean("self_video"), o.optBoolean("self_stream"),
            o.optBoolean("suppress"), o.str("request_to_speak_timestamp"), o.optBoolean("mute"), o.optBoolean("deaf"),
        )
    }
}

@Immutable
data class ChannelOverride(val muted: Boolean, val muteEnd: Long, val notifications: Int, val collapsed: Boolean)

@Immutable
data class GuildSettings(
    val guildId: Long,
    val muted: Boolean = false,
    val muteEnd: Long = 0,
    val notifications: Int = 3,
    val suppressEveryone: Boolean = false,
    val suppressRoles: Boolean = false,
    val mobilePush: Boolean = true,
    val hideMutedChannels: Boolean = false,
    val channels: Map<Long, ChannelOverride> = emptyMap(),
) {
    fun channelMuted(id: Long, now: Long = System.currentTimeMillis()) = channels[id]?.let { it.muted && (it.muteEnd == 0L || it.muteEnd > now) } == true
    fun isMuted(now: Long = System.currentTimeMillis()) = muted && (muteEnd == 0L || muteEnd > now)
    companion object {
        fun parse(o: JSONObject): GuildSettings {
            val ch = HashMap<Long, ChannelOverride>()
            o.optJSONArray("channel_overrides").each {
                ch[it.id("channel_id")] = ChannelOverride(
                    it.optBoolean("muted"), ts(it.optJSONObject("mute_config")?.str("end_time")),
                    it.optInt("message_notifications", 3), it.optBoolean("collapsed"),
                )
            }
            return GuildSettings(
                o.optString("guild_id", "0").toLongOrNull() ?: 0L, o.optBoolean("muted"), ts(o.optJSONObject("mute_config")?.str("end_time")),
                o.optInt("message_notifications", 3), o.optBoolean("suppress_everyone"), o.optBoolean("suppress_roles"),
                o.optBoolean("mobile_push", true), o.optBoolean("hide_muted_channels"), ch,
            )
        }
    }
}

@Immutable
data class ReadState(val lastAcked: Long, val mentions: Int, val lastPin: Long = 0)

@Immutable
data class GuildFolder(val id: Long?, val name: String?, val color: Int?, val guildIds: List<Long>)

/** Comando de aplicativo (slash command). */
@Immutable
data class AppCommand(
    val id: Long, val appId: Long, val version: String, val name: String, val description: String, val type: Int,
    val options: List<CommandOption>, val guildId: Long?, val appName: String?, val appIcon: String?,
)

@Immutable
data class CommandOption(
    val type: Int, val name: String, val description: String, val required: Boolean,
    val choices: List<Pair<String, Any>>, val options: List<CommandOption>, val autocomplete: Boolean,
) {
    companion object {
        fun parse(o: JSONObject): CommandOption = CommandOption(
            o.optInt("type"), o.optString("name"), o.optString("description"), o.optBoolean("required"),
            o.optJSONArray("choices").map { it.optString("name") to it.opt("value") },
            o.optJSONArray("options").map(::parse), o.optBoolean("autocomplete"),
        )
    }
}

@Immutable
data class ScheduledEvent(
    val id: Long, val guildId: Long, val channelId: Long?, val name: String, val description: String?, val start: Long, val end: Long,
    val status: Int, val entityType: Int, val location: String?, val userCount: Int, val image: String?, val creatorId: Long?,
) {
    companion object {
        fun parse(o: JSONObject) = ScheduledEvent(
            o.id("id"), o.id("guild_id"), o.idOrNull("channel_id"), o.optString("name"), o.str("description"),
            ts(o.str("scheduled_start_time")), ts(o.str("scheduled_end_time")), o.optInt("status"), o.optInt("entity_type"),
            o.optJSONObject("entity_metadata")?.str("location"), o.optInt("user_count"), o.str("image"), o.idOrNull("creator_id"),
        )
    }
}

/** Item da lista de membros preguiçosa (op 37 / GUILD_MEMBER_LIST_UPDATE). */
@Immutable
sealed interface ListItem {
    data class Group(val id: String, val count: Int) : ListItem
    data class Row(val userId: Long) : ListItem
}

/** Perfil completo (GET /users/{id}/profile). */
@Immutable
data class Profile(
    val user: User,
    val bio: String?,
    val pronouns: String?,
    val accentColor: Int?,
    val themeColors: List<Int>,
    val banner: String?,
    val premiumSince: Long,
    val badges: List<Pair<String, String>>, // descrição, ícone
    val connections: List<Triple<String, String, Boolean>>, // tipo, nome, verificado
    val mutualGuilds: List<Pair<Long, String?>>, // id, apelido
    val mutualFriends: List<User>,
    val guildMember: Member?,
    val guildBio: String?,
    val note: String?,
)
