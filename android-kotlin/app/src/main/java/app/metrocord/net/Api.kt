package app.metrocord.net

import org.json.JSONArray
import org.json.JSONObject

/**
 * Endpoints REST do Discord usados pelo app, organizados como na documentação do discord.food
 * (Discord Userdoccers). Cada função é um wrapper fino sobre [Rest].
 */
object Api {
    private fun e(s: String) = Rest.enc(s)

    // ===================== Autenticação =====================
    suspend fun login(login: String, password: String, captchaKey: String? = null, undelete: Boolean = false): JSONObject {
        val body = json("login" to login, "password" to password, "undelete" to undelete, "login_source" to null, "gift_code_sku_id" to null)
        val headers = captchaKey?.let { mapOf("X-Captcha-Key" to it) } ?: emptyMap()
        return Rest.request("POST", "/auth/login", body, auth = false, headers = headers) as JSONObject
    }
    suspend fun verifyMfa(type: String, ticket: String, code: String, instance: String?) = Rest.request(
        "POST", "/auth/mfa/$type", json("ticket" to ticket, "code" to code, "login_instance_id" to instance, "login_source" to null, "gift_code_sku_id" to null), auth = false,
    ) as JSONObject
    suspend fun sendMfaSms(ticket: String) = Rest.request("POST", "/auth/mfa/sms/send", json("ticket" to ticket), auth = false)
    suspend fun forgotPassword(login: String) = Rest.request("POST", "/auth/forgot", json("login" to login), auth = false)
    suspend fun logout() = runCatching { Rest.post("/auth/logout", json("provider" to null, "voip_provider" to null)) }
    suspend fun sessions() = Rest.obj("/auth/sessions")
    suspend fun logoutSessions(hashes: List<String>) = Rest.post("/auth/sessions/logout", json("session_id_hashes" to hashes.toJsonArray()))

    // ===================== Usuário =====================
    suspend fun me() = Rest.obj("/users/@me")
    suspend fun user(id: Long) = Rest.obj("/users/$id")
    suspend fun profile(id: Long, guildId: Long? = null) = Rest.obj(
        "/users/$id/profile",
        mapOf("with_mutual_guilds" to true, "with_mutual_friends" to true, "with_mutual_friends_count" to false, "guild_id" to guildId),
    )
    suspend fun modifyMe(body: JSONObject) = Rest.patch("/users/@me", body) as JSONObject
    suspend fun modifyProfile(body: JSONObject) = Rest.patch("/users/@me/profile", body)
    suspend fun modifyGuildProfile(guildId: Long, body: JSONObject) = Rest.patch("/guilds/$guildId/profile/@me", body)
    suspend fun note(userId: Long) = runCatching { Rest.obj("/users/@me/notes/$userId").optString("note") }.getOrNull()
    suspend fun setNote(userId: Long, note: String) = Rest.put("/users/@me/notes/$userId", json("note" to note))
    suspend fun mentions(before: Long? = null, guildId: Long? = null, everyone: Boolean = true, roles: Boolean = true) = Rest.arr(
        "/users/@me/mentions", mapOf("limit" to 25, "roles" to roles, "everyone" to everyone, "before" to before, "guild_id" to guildId),
    )
    suspend fun deleteMention(messageId: Long) = Rest.delete("/users/@me/mentions/$messageId")
    suspend fun savedMessages() = Rest.obj("/users/@me/saved-messages")
    suspend fun saveMessage(channelId: Long, messageId: Long) = Rest.put("/users/@me/saved-messages/$channelId/$messageId", JSONObject())
    suspend fun unsaveMessage(channelId: Long, messageId: Long) = Rest.delete("/users/@me/saved-messages/$channelId/$messageId")
    suspend fun connections() = Rest.arr("/users/@me/connections")
    suspend fun modifyConnection(type: String, id: String, body: JSONObject) = Rest.patch("/users/@me/connections/$type/${e(id)}", body)
    suspend fun deleteConnection(type: String, id: String) = Rest.delete("/users/@me/connections/$type/${e(id)}")
    suspend fun mutualRelationships(userId: Long) = Rest.arr("/users/$userId/relationships")
    suspend fun recentAvatars() = Rest.arr("/users/@me/avatars")
    suspend fun setGuildIdentity(guildId: Long?, enabled: Boolean) = Rest.put("/users/@me/clan", json("identity_guild_id" to guildId?.toString(), "identity_enabled" to enabled))
    suspend fun hypesquad(house: Int?) = if (house == null) Rest.delete("/hypesquad/online") else Rest.post("/hypesquad/online", json("house_id" to house))
    suspend fun disableAccount(password: String) = Rest.post("/users/@me/disable", json("password" to password))
    suspend fun deleteAccount(password: String) = Rest.post("/users/@me/delete", json("password" to password))
    suspend fun affinities() = Rest.obj("/users/@me/affinities/users")

    // ===================== Configurações =====================
    suspend fun settings() = Rest.obj("/users/@me/settings")
    suspend fun modifySettings(body: JSONObject) = Rest.patch("/users/@me/settings", body)
    suspend fun modifyGuildSettings(guildId: Long?, body: JSONObject) = Rest.patch("/users/@me/guilds/${guildId ?: "@me"}/settings", body)
    suspend fun consent() = Rest.obj("/users/@me/consent")
    suspend fun modifyConsent(grant: List<String>, revoke: List<String>) = Rest.post("/users/@me/consent", json("grant" to grant.toJsonArray(), "revoke" to revoke.toJsonArray()))
    suspend fun emailSettings() = Rest.obj("/users/@me/email-settings")
    suspend fun modifyEmailSettings(categories: JSONObject) = Rest.patch("/users/@me/email-settings", json("settings" to json("categories" to categories)))

    // ===================== Relacionamentos =====================
    suspend fun relationships() = Rest.arr("/users/@me/relationships")
    suspend fun sendFriendRequest(username: String) = Rest.post("/users/@me/relationships", json("username" to username, "discriminator" to null))
    suspend fun addFriend(userId: Long) = Rest.put("/users/@me/relationships/$userId", JSONObject())
    suspend fun block(userId: Long) = Rest.put("/users/@me/relationships/$userId", json("type" to 2))
    suspend fun removeRelationship(userId: Long) = Rest.delete("/users/@me/relationships/$userId")
    suspend fun setFriendNickname(userId: Long, nick: String?) = Rest.patch("/users/@me/relationships/$userId", json("nickname" to nick))
    suspend fun ignore(userId: Long) = Rest.put("/users/@me/relationships/$userId/ignore", JSONObject())
    suspend fun unignore(userId: Long) = Rest.delete("/users/@me/relationships/$userId/ignore")
    suspend fun friendSuggestions() = Rest.arr("/friend-suggestions")
    suspend fun removeFriendSuggestion(userId: Long) = Rest.delete("/friend-suggestions/$userId")
    suspend fun bulkRemoveRelationships(type: Int) = Rest.request("DELETE", "/users/@me/relationships", query = mapOf("relationship_type" to type))

    // ===================== Canais =====================
    suspend fun channel(id: Long) = Rest.obj("/channels/$id")
    suspend fun privateChannels() = Rest.arr("/users/@me/channels")
    suspend fun openDm(userId: Long) = Rest.post("/users/@me/channels", json("recipients" to jsonArrayOf(userId.toString()))) as JSONObject
    suspend fun createGroup(userIds: List<Long>) = Rest.post("/users/@me/channels", json("recipients" to userIds.map { it.toString() }.toJsonArray())) as JSONObject
    suspend fun modifyChannel(id: Long, body: JSONObject, reason: String? = null) = Rest.patch("/channels/$id", body, reason) as JSONObject
    suspend fun deleteChannel(id: Long, silent: Boolean = false) = Rest.request("DELETE", "/channels/$id", query = mapOf("silent" to silent.takeIf { it }))
    suspend fun createChannel(guildId: Long, body: JSONObject) = Rest.post("/guilds/$guildId/channels", body) as JSONObject
    suspend fun channelPositions(guildId: Long, body: JSONArray) = Rest.patch("/guilds/$guildId/channels", body)
    suspend fun setOverwrite(channelId: Long, id: Long, type: Int, allow: Long, deny: Long) =
        Rest.put("/channels/$channelId/permissions/$id", json("type" to type, "allow" to allow.toString(), "deny" to deny.toString()))
    suspend fun deleteOverwrite(channelId: Long, id: Long) = Rest.delete("/channels/$channelId/permissions/$id")
    suspend fun followChannel(channelId: Long, target: Long) = Rest.post("/channels/$channelId/followers", json("webhook_channel_id" to target.toString()))
    suspend fun typing(channelId: Long) = runCatching { Rest.post("/channels/$channelId/typing", null) }
    suspend fun addRecipient(channelId: Long, userId: Long) = Rest.put("/channels/$channelId/recipients/$userId", JSONObject())
    suspend fun removeRecipient(channelId: Long, userId: Long) = Rest.delete("/channels/$channelId/recipients/$userId")
    suspend fun acceptMessageRequest(channelId: Long) = Rest.put("/channels/$channelId/recipients/@me", json("consent_status" to 2))
    suspend fun rejectMessageRequest(channelId: Long) = Rest.delete("/channels/$channelId/recipients/@me")
    suspend fun setVoiceStatus(channelId: Long, status: String?) = Rest.put("/channels/$channelId/voice-status", json("status" to status))
    suspend fun ring(channelId: Long) = Rest.post("/channels/$channelId/call/ring", json("recipients" to null))
    suspend fun stopRinging(channelId: Long) = Rest.post("/channels/$channelId/call/stop-ringing", json("recipients" to null))

    // ===================== Threads e fóruns =====================
    suspend fun activeThreads(guildId: Long) = Rest.obj("/guilds/$guildId/threads/active")
    suspend fun archivedThreads(channelId: Long, private: Boolean = false, before: String? = null) =
        Rest.obj("/channels/$channelId/threads/archived/${if (private) "private" else "public"}", mapOf("limit" to 50, "before" to before))
    suspend fun searchThreads(channelId: Long, offset: Int = 0, sort: String = "last_message_time", tags: List<Long> = emptyList(), archived: Boolean? = null) =
        Rest.obj("/channels/$channelId/threads/search", mapOf("limit" to 25, "offset" to offset, "sort_by" to sort, "sort_order" to "desc", "tag" to tags.takeIf { it.isNotEmpty() }, "archived" to archived))
    suspend fun createThreadFromMessage(channelId: Long, messageId: Long, name: String, archive: Int = 1440) =
        Rest.post("/channels/$channelId/messages/$messageId/threads", json("name" to name, "auto_archive_duration" to archive)) as JSONObject
    suspend fun createThread(channelId: Long, name: String, type: Int = 11, message: JSONObject? = null, tags: List<Long> = emptyList(), files: List<Upload> = emptyList()): JSONObject {
        val body = json("name" to name, "type" to type, "auto_archive_duration" to 1440)
        if (message != null) body.put("message", message)
        if (tags.isNotEmpty()) body.put("applied_tags", tags.map { it.toString() }.toJsonArray())
        return (if (files.isEmpty()) Rest.post("/channels/$channelId/threads", body) else Rest.request("POST", "/channels/$channelId/threads", Rest.multipart(body, files))) as JSONObject
    }
    suspend fun postData(channelId: Long, threadIds: List<Long>) = Rest.post("/channels/$channelId/post-data", json("thread_ids" to threadIds.map { it.toString() }.toJsonArray())) as? JSONObject
    suspend fun joinThread(id: Long) = Rest.put("/channels/$id/thread-members/@me")
    suspend fun leaveThread(id: Long) = Rest.delete("/channels/$id/thread-members/@me")
    suspend fun threadMembers(id: Long) = Rest.arr("/channels/$id/thread-members", mapOf("with_member" to true, "limit" to 100))
    suspend fun addThreadMember(id: Long, userId: Long) = Rest.put("/channels/$id/thread-members/$userId")
    suspend fun removeThreadMember(id: Long, userId: Long) = Rest.delete("/channels/$id/thread-members/$userId")
    suspend fun threadSettings(id: Long, flags: Int?, muted: Boolean?) = Rest.patch("/channels/$id/thread-members/@me/settings", JSONObject().apply { flags?.let { put("flags", it) }; muted?.let { put("muted", it) } })

    // ===================== Mensagens =====================
    suspend fun messages(channelId: Long, before: Long? = null, after: Long? = null, around: Long? = null, limit: Int = 50) =
        Rest.arr("/channels/$channelId/messages", mapOf("limit" to limit, "before" to before, "after" to after, "around" to around))
    suspend fun message(channelId: Long, id: Long) = Rest.obj("/channels/$channelId/messages/$id")
    suspend fun sendMessage(channelId: Long, body: JSONObject, files: List<Upload> = emptyList()) =
        (if (files.isEmpty()) Rest.post("/channels/$channelId/messages", body) else Rest.request("POST", "/channels/$channelId/messages", Rest.multipart(body, files))) as JSONObject
    suspend fun editMessage(channelId: Long, id: Long, body: JSONObject) = Rest.patch("/channels/$channelId/messages/$id", body) as JSONObject
    suspend fun deleteMessage(channelId: Long, id: Long, reason: String? = null) = Rest.delete("/channels/$channelId/messages/$id", reason)
    suspend fun bulkDelete(channelId: Long, ids: List<Long>) = Rest.post("/channels/$channelId/messages/bulk-delete", json("messages" to ids.map { it.toString() }.toJsonArray()))
    suspend fun crosspost(channelId: Long, id: Long) = Rest.post("/channels/$channelId/messages/$id/crosspost", null)
    suspend fun pins(channelId: Long, before: String? = null) = Rest.obj("/channels/$channelId/messages/pins", mapOf("limit" to 50, "before" to before))
    suspend fun pin(channelId: Long, id: Long) = Rest.put("/channels/$channelId/messages/pins/$id")
    suspend fun unpin(channelId: Long, id: Long) = Rest.delete("/channels/$channelId/messages/pins/$id")
    suspend fun react(channelId: Long, id: Long, emoji: String, burst: Boolean = false) =
        Rest.request("PUT", "/channels/$channelId/messages/$id/reactions/${e(emoji)}/@me", query = mapOf("location" to "Message", "type" to if (burst) 1 else 0))
    suspend fun unreact(channelId: Long, id: Long, emoji: String, burst: Boolean = false) =
        Rest.delete("/channels/$channelId/messages/$id/reactions/${e(emoji)}/${if (burst) 1 else 0}/@me")
    suspend fun removeReaction(channelId: Long, id: Long, emoji: String, userId: Long) = Rest.delete("/channels/$channelId/messages/$id/reactions/${e(emoji)}/0/$userId")
    suspend fun removeAllReactions(channelId: Long, id: Long) = Rest.delete("/channels/$channelId/messages/$id/reactions")
    suspend fun removeReactionEmoji(channelId: Long, id: Long, emoji: String) = Rest.delete("/channels/$channelId/messages/$id/reactions/${e(emoji)}")
    suspend fun reactions(channelId: Long, id: Long, emoji: String, burst: Boolean = false) =
        Rest.arr("/channels/$channelId/messages/$id/reactions/${e(emoji)}", mapOf("limit" to 100, "type" to if (burst) 1 else 0))
    suspend fun vote(channelId: Long, id: Long, answers: List<Int>) = Rest.put("/channels/$channelId/polls/$id/answers/@me", json("answer_ids" to answers.map { it.toString() }.toJsonArray()))
    suspend fun endPoll(channelId: Long, id: Long) = Rest.post("/channels/$channelId/polls/$id/expire", null)
    suspend fun pollVoters(channelId: Long, id: Long, answer: Int) = Rest.obj("/channels/$channelId/polls/$id/answers/$answer", mapOf("limit" to 100))
    suspend fun search(guildId: Long?, channelId: Long?, query: Map<String, Any?>): JSONObject {
        val path = if (guildId != null) "/guilds/$guildId/messages/search" else "/channels/$channelId/messages/search"
        val q = query.toMutableMap()
        if (guildId != null && channelId != null) q["channel_id"] = channelId
        // A busca pode responder 202 enquanto o índice é montado: o Rest repete apenas 429, então tentamos de novo aqui.
        repeat(3) {
            val r = Rest.request("GET", path, query = q) as? JSONObject ?: JSONObject()
            if (!r.has("retry_after") || r.has("messages")) return r
            kotlinx.coroutines.delay((r.optDouble("retry_after", 2.0) * 1000).toLong())
        }
        return JSONObject()
    }
    suspend fun ack(channelId: Long, messageId: Long, token: String?, manual: Boolean = false, mentions: Int? = null): String? {
        val body = json("token" to token)
        if (manual) { body.put("manual", true); body.put("mention_count", mentions ?: 0) }
        return (runCatching { Rest.post("/channels/$channelId/messages/$messageId/ack", body) }.getOrNull() as? JSONObject)?.str("token")
    }
    suspend fun ackBulk(pairs: List<Pair<Long, Long>>) = Rest.post(
        "/read-states/ack-bulk",
        json("read_states" to pairs.map { json("channel_id" to it.first.toString(), "message_id" to it.second.toString(), "read_state_type" to 0) }.toJsonArray()),
    )
    suspend fun ackPins(channelId: Long) = runCatching { Rest.post("/channels/$channelId/pins/ack", null) }
    suspend fun ackGuild(guildId: Long) = Rest.post("/guilds/$guildId/ack", null)

    // ===================== Convites =====================
    suspend fun invite(code: String) = Rest.obj("/invites/${e(code)}", mapOf("with_counts" to true, "with_expiration" to true))
    suspend fun acceptInvite(code: String) = Rest.post("/invites/${e(code)}", json("session_id" to null)) as JSONObject
    suspend fun deleteInvite(code: String) = Rest.delete("/invites/${e(code)}")
    suspend fun guildInvites(guildId: Long) = Rest.arr("/guilds/$guildId/invites")
    suspend fun channelInvites(channelId: Long) = Rest.arr("/channels/$channelId/invites")
    suspend fun createInvite(channelId: Long, maxAge: Int = 86400, maxUses: Int = 0, temporary: Boolean = false) =
        Rest.post("/channels/$channelId/invites", json("max_age" to maxAge, "max_uses" to maxUses, "temporary" to temporary, "unique" to false, "validate" to null, "target_type" to null)) as JSONObject
    suspend fun friendInvites() = Rest.arr("/users/@me/invites")
    suspend fun createFriendInvite() = Rest.post("/users/@me/invites", JSONObject()) as JSONObject
    suspend fun revokeFriendInvites() = Rest.delete("/users/@me/invites")

    // ===================== Servidores =====================
    suspend fun guild(id: Long) = Rest.obj("/guilds/$id", mapOf("with_counts" to true))
    suspend fun guildPreview(id: Long) = Rest.obj("/guilds/$id/preview")
    suspend fun createGuild(name: String, icon: String? = null) = Rest.post("/guilds", json("name" to name, "icon" to icon, "channels" to JSONArray(), "system_channel_id" to null, "guild_template_code" to "2TffvPucqHkN")) as JSONObject
    suspend fun modifyGuild(id: Long, body: JSONObject) = Rest.patch("/guilds/$id", body) as JSONObject
    suspend fun deleteGuild(id: Long) = Rest.delete("/guilds/$id")
    suspend fun leaveGuild(id: Long) = Rest.request("DELETE", "/users/@me/guilds/$id", json("lurking" to false))
    suspend fun joinGuild(id: Long) = Rest.put("/guilds/$id/members/@me", JSONObject(), null)
    suspend fun member(guildId: Long, userId: Long) = Rest.obj("/guilds/$guildId/members/$userId")
    suspend fun searchMembers(guildId: Long, query: String) = Rest.arr("/guilds/$guildId/members/search", mapOf("query" to query, "limit" to 100))
    suspend fun modifyMember(guildId: Long, userId: Long, body: JSONObject, reason: String? = null) = Rest.patch("/guilds/$guildId/members/$userId", body, reason)
    suspend fun modifyMe(guildId: Long, body: JSONObject) = Rest.patch("/guilds/$guildId/members/@me", body)
    suspend fun addRole(guildId: Long, userId: Long, roleId: Long) = Rest.put("/guilds/$guildId/members/$userId/roles/$roleId")
    suspend fun removeRole(guildId: Long, userId: Long, roleId: Long) = Rest.delete("/guilds/$guildId/members/$userId/roles/$roleId")
    suspend fun kick(guildId: Long, userId: Long, reason: String?) = Rest.delete("/guilds/$guildId/members/$userId", reason)
    suspend fun bans(guildId: Long) = Rest.arr("/guilds/$guildId/bans", mapOf("limit" to 1000))
    suspend fun ban(guildId: Long, userId: Long, deleteSeconds: Int, reason: String?) = Rest.put("/guilds/$guildId/bans/$userId", json("delete_message_seconds" to deleteSeconds), reason)
    suspend fun unban(guildId: Long, userId: Long) = Rest.delete("/guilds/$guildId/bans/$userId")
    suspend fun roles(guildId: Long) = Rest.arr("/guilds/$guildId/roles")
    suspend fun createRole(guildId: Long, body: JSONObject) = Rest.post("/guilds/$guildId/roles", body) as JSONObject
    suspend fun modifyRole(guildId: Long, roleId: Long, body: JSONObject) = Rest.patch("/guilds/$guildId/roles/$roleId", body) as JSONObject
    suspend fun deleteRole(guildId: Long, roleId: Long) = Rest.delete("/guilds/$guildId/roles/$roleId")
    suspend fun roleMemberCounts(guildId: Long) = Rest.obj("/guilds/$guildId/roles/member-counts")
    suspend fun pruneCount(guildId: Long, days: Int) = Rest.obj("/guilds/$guildId/prune", mapOf("days" to days))
    suspend fun prune(guildId: Long, days: Int) = Rest.post("/guilds/$guildId/prune", json("days" to days, "compute_prune_count" to true))
    suspend fun vanity(guildId: Long) = Rest.obj("/guilds/$guildId/vanity-url")
    suspend fun welcomeScreen(guildId: Long) = Rest.obj("/guilds/$guildId/welcome-screen")
    suspend fun auditLog(guildId: Long, before: Long? = null, userId: Long? = null, action: Int? = null) =
        Rest.obj("/guilds/$guildId/audit-logs", mapOf("limit" to 50, "before" to before, "user_id" to userId, "action_type" to action))
    suspend fun automodRules(guildId: Long) = Rest.arr("/guilds/$guildId/auto-moderation/rules")
    suspend fun modifyAutomodRule(guildId: Long, ruleId: Long, body: JSONObject) = Rest.patch("/guilds/$guildId/auto-moderation/rules/$ruleId", body)
    suspend fun deleteAutomodRule(guildId: Long, ruleId: Long) = Rest.delete("/guilds/$guildId/auto-moderation/rules/$ruleId")
    suspend fun webhooks(guildId: Long) = Rest.arr("/guilds/$guildId/webhooks")
    suspend fun channelWebhooks(channelId: Long) = Rest.arr("/channels/$channelId/webhooks")
    suspend fun createWebhook(channelId: Long, name: String) = Rest.post("/channels/$channelId/webhooks", json("name" to name)) as JSONObject
    suspend fun deleteWebhook(id: Long) = Rest.delete("/webhooks/$id")
    suspend fun integrations(guildId: Long) = Rest.arr("/guilds/$guildId/integrations", mapOf("include_applications" to true))
    suspend fun deleteIntegration(guildId: Long, id: Long) = Rest.delete("/guilds/$guildId/integrations/$id")
    suspend fun templates(guildId: Long) = Rest.arr("/guilds/$guildId/templates")
    suspend fun createTemplate(guildId: Long, name: String, description: String?) = Rest.post("/guilds/$guildId/templates", json("name" to name, "description" to description))
    suspend fun template(code: String) = Rest.obj("/guilds/templates/${e(code)}")
    suspend fun useTemplate(code: String, name: String) = Rest.post("/guilds/templates/${e(code)}", json("name" to name)) as JSONObject
    suspend fun memberVerification(guildId: Long) = Rest.obj("/guilds/$guildId/member-verification", mapOf("with_guild" to false))
    suspend fun completeVerification(guildId: Long, form: JSONObject) = Rest.put("/guilds/$guildId/requests/@me", form)
    suspend fun discoverable(query: String?, offset: Int = 0) =
        if (query.isNullOrBlank()) Rest.obj("/discoverable-guilds", mapOf("limit" to 48, "offset" to offset))
        else Rest.obj("/discovery/search", mapOf("query" to query, "limit" to 48, "offset" to offset))
    suspend fun discoveryCategories() = Rest.arr("/discovery/categories", mapOf("primary_only" to true))

    // ===================== Emojis e stickers =====================
    suspend fun emojis(guildId: Long) = Rest.arr("/guilds/$guildId/emojis")
    suspend fun createEmoji(guildId: Long, name: String, image: String) = Rest.post("/guilds/$guildId/emojis", json("name" to name, "image" to image, "roles" to JSONArray())) as JSONObject
    suspend fun renameEmoji(guildId: Long, id: Long, name: String) = Rest.patch("/guilds/$guildId/emojis/$id", json("name" to name))
    suspend fun deleteEmoji(guildId: Long, id: Long) = Rest.delete("/guilds/$guildId/emojis/$id")
    suspend fun emojiGuild(id: Long) = Rest.obj("/emojis/$id/guild")
    suspend fun stickerPacks() = Rest.obj("/sticker-packs")
    suspend fun guildStickers(guildId: Long) = Rest.arr("/guilds/$guildId/stickers")
    suspend fun deleteSticker(guildId: Long, id: Long) = Rest.delete("/guilds/$guildId/stickers/$id")
    suspend fun sticker(id: Long) = Rest.obj("/stickers/$id")

    // ===================== Eventos =====================
    suspend fun events(guildId: Long) = Rest.arr("/guilds/$guildId/scheduled-events", mapOf("with_user_count" to true))
    suspend fun createEvent(guildId: Long, body: JSONObject) = Rest.post("/guilds/$guildId/scheduled-events", body) as JSONObject
    suspend fun modifyEvent(guildId: Long, id: Long, body: JSONObject) = Rest.patch("/guilds/$guildId/scheduled-events/$id", body)
    suspend fun deleteEvent(guildId: Long, id: Long) = Rest.delete("/guilds/$guildId/scheduled-events/$id")
    suspend fun interested(guildId: Long, id: Long, yes: Boolean) =
        if (yes) Rest.put("/guilds/$guildId/scheduled-events/$id/users/@me", JSONObject()) else Rest.delete("/guilds/$guildId/scheduled-events/$id/users/@me")
    suspend fun eventUsers(guildId: Long, id: Long) = Rest.arr("/guilds/$guildId/scheduled-events/$id/users", mapOf("limit" to 100, "with_member" to true))
    suspend fun myEvents() = Rest.arr("/users/@me/scheduled-events")

    // ===================== Palco / soundboard =====================
    suspend fun stageInstance(channelId: Long) = Rest.obj("/stage-instances/$channelId")
    suspend fun soundboardDefaults() = Rest.arr("/soundboard-default-sounds")

    // ===================== Comandos de apps e interações =====================
    suspend fun commandIndex(channelId: Long? = null, guildId: Long? = null) = when {
        guildId != null -> Rest.obj("/guilds/$guildId/application-command-index")
        channelId != null -> Rest.obj("/channels/$channelId/application-command-index")
        else -> Rest.obj("/users/@me/application-command-index")
    }
    suspend fun userCommandIndex() = Rest.obj("/users/@me/application-command-index")
    suspend fun interaction(body: JSONObject) = Rest.post("/interactions", body)

    // ===================== Central de notificações =====================
    suspend fun notificationCenter(before: Long? = null) = Rest.obj("/users/@me/notification-center/items", mapOf("limit" to 50, "with_mentions" to true, "with_match_mentions" to true, "before" to before))
    suspend fun ackNotification(id: Long) = Rest.post("/users/@me/notification-center/items/$id/ack", null)
    suspend fun deleteNotification(id: Long) = Rest.delete("/users/@me/notification-center/items/$id")

    // ===================== Outros =====================
    suspend fun unfurl(url: String) = Rest.post("/unfurler/unfurl", json("url" to url)) as? JSONObject
    suspend fun applicationsPublic(ids: List<Long>) = Rest.arr("/applications/public", mapOf("application_ids" to ids))
    suspend fun reportMessage(channelId: Long, messageId: Long, breadcrumbs: List<Int>, variant: String = "1") = Rest.post(
        "/reporting/message",
        json("version" to "1.0", "variant" to variant, "language" to "en", "breadcrumbs" to breadcrumbs.toJsonArray(), "elements" to JSONObject(), "name" to "message",
            "channel_id" to channelId.toString(), "message_id" to messageId.toString()),
    )

    // ===================== MFA (2FA) =====================
    /** Etapa sensível: a resposta 401/60003 traz um ticket que é verificado em /mfa/finish. */
    suspend fun mfaFinish(ticket: String, type: String, data: String) =
        (Rest.post("/mfa/finish", json("ticket" to ticket, "mfa_type" to type, "data" to data)) as JSONObject).getString("token")
    suspend fun enableTotp(password: String, secret: String, code: String) =
        Rest.post("/users/@me/mfa/totp/enable", json("password" to password, "secret" to secret, "code" to code)) as JSONObject
    suspend fun disableTotp(mfaToken: String?) = Rest.request("POST", "/users/@me/mfa/totp/disable", JSONObject(),
        headers = mfaToken?.let { mapOf("X-Discord-MFA-Authorization" to it) } ?: emptyMap()) as? JSONObject
    /** Envia ao e-mail a chave para ver os códigos de backup; devolve nonce e regenerate_nonce. */
    suspend fun backupCodesChallenge(password: String) = Rest.post("/auth/verify/view-backup-codes-challenge", json("password" to password)) as? JSONObject ?: JSONObject()
    suspend fun backupCodes(key: String, nonce: String, regenerate: Boolean) =
        (Rest.post("/users/@me/mfa/codes-verification", json("key" to key, "nonce" to nonce, "regenerate" to regenerate)) as JSONObject).optJSONArray("backup_codes") ?: JSONArray()

    // ===================== GIFs =====================
    suspend fun gifSearch(q: String) = Rest.get("/gifs/search", mapOf("q" to q, "media_format" to "mp4", "locale" to Rest.locale(), "limit" to 50)).let { (it as? JSONArray) ?: (it as? JSONObject)?.optJSONArray("gifs") ?: JSONArray() }
    suspend fun gifTrending() = Rest.obj("/gifs/trending", mapOf("media_format" to "mp4", "locale" to Rest.locale()))
    suspend fun gifTrendingGifs() = Rest.get("/gifs/trending-gifs", mapOf("media_format" to "mp4", "locale" to Rest.locale(), "limit" to 50)).let { (it as? JSONArray) ?: JSONArray() }
    suspend fun gifSuggest(q: String) = Rest.get("/gifs/suggest", mapOf("q" to q, "limit" to 8, "locale" to Rest.locale())).let { (it as? JSONArray) ?: JSONArray() }
    suspend fun gifSelect(id: String, q: String) = runCatching { Rest.post("/gifs/select", json("id" to id, "q" to q)) }

    // ===================== Uploads na nuvem (mensagens de voz) =====================
    suspend fun requestUploads(channelId: Long, files: List<Pair<String, Long>>) =
        (Rest.post("/channels/$channelId/attachments", json("files" to JSONArray().apply {
            files.forEachIndexed { i, (name, size) -> put(json("id" to i.toString(), "filename" to name, "file_size" to size)) }
        })) as JSONObject).getJSONArray("attachments")

    // ===================== Integração de membros =====================
    suspend fun onboarding(guildId: Long) = Rest.obj("/guilds/$guildId/onboarding")
    suspend fun setOnboardingResponses(guildId: Long, options: List<Long>, prompts: List<Long>) {
        val now = System.currentTimeMillis()
        Rest.put("/guilds/$guildId/onboarding-responses", json(
            "onboarding_responses" to options.map { it.toString() }.toJsonArray(),
            "onboarding_prompts_seen" to JSONObject().apply { prompts.forEach { put(it.toString(), now) } },
            "onboarding_responses_seen" to JSONObject().apply { options.forEach { put(it.toString(), now) } },
        ))
    }
    suspend fun submitJoinRequest(guildId: Long, formFields: JSONArray, version: Any?) =
        Rest.put("/guilds/$guildId/requests/@me", json("form_fields" to formFields, "version" to version))
}
