// Gerado por tools/gen_endpoints.py a partir do discord.food — não editar à mão.
@file:Suppress("unused")

package app.metrocord.net

import org.json.JSONObject

/**
 * Todos os endpoints documentados no discord.food que não têm uma função própria em [Api].
 * Cada função devolve o JSON da resposta (JSONObject, JSONArray ou null em 204).
 * Corpos e consultas seguem a documentação de cada rota.
 */
object Endpoints {
    private fun e(s: String) = Rest.enc(s)

    // ===================== authentication =====================
    /** Start Passwordless Login — `POST /auth/passwordless/start` (authentication) */
    suspend fun startPasswordlessLogin(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/passwordless/start", body = body, query = query, reason = reason, auth = false)
    /** Start Conditional Login — `POST /auth/conditional/start` (authentication) */
    suspend fun startConditionalLogin(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/conditional/start", body = body, query = query, reason = reason, auth = false)
    /** Finish Passwordless Login — `POST /auth/conditional/finish` (authentication) */
    suspend fun finishPasswordlessLogin(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/conditional/finish", body = body, query = query, reason = reason, auth = false)
    /** Authorize IP Address — `POST /auth/authorize-ip` (authentication) */
    suspend fun authorizeIPAddress(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/authorize-ip", body = body, query = query, reason = reason, auth = false)
    /** Create Handoff Token — `POST /auth/handoff` (authentication) */
    suspend fun createHandoffToken(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/handoff", body = body, query = query, reason = reason, auth = false)
    /** Exchange Handoff Token — `POST /auth/handoff/exchange` (authentication) */
    suspend fun exchangeHandoffToken(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/handoff/exchange", body = body, query = query, reason = reason, auth = false)
    /** Register Account — `POST /auth/register` (authentication) */
    suspend fun registerAccount(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/register", body = body, query = query, reason = reason, auth = false)
    /** Register Account with Phone Number — `POST /auth/register/phone` (authentication) */
    suspend fun registerAccountWithPhoneNumber(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/register/phone", body = body, query = query, reason = reason, auth = false)
    /** Get Location Metadata — `GET /auth/location-metadata` (authentication) */
    suspend fun getLocationMetadata(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/auth/location-metadata", query = query, reason = reason, auth = false)
    /** Get Password Strength — `POST /auth/password/validate` (authentication) */
    suspend fun getPasswordStrength(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/password/validate", body = body, query = query, reason = reason, auth = false)
    /** Get Unique Username Suggestions — `GET /unique-username/username-suggestions-unauthed` (authentication) */
    suspend fun getUniqueUsernameSuggestions(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/unique-username/username-suggestions-unauthed", query = query, reason = reason, auth = false)
    /** Get Unique Username Eligibility — `POST /unique-username/username-attempt-unauthed` (authentication) */
    suspend fun getUniqueUsernameEligibility(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/unique-username/username-attempt-unauthed", body = body, query = query, reason = reason, auth = false)
    /** Reset Password — `POST /auth/reset` (authentication) */
    suspend fun resetPassword(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/reset", body = body, query = query, reason = reason, auth = false)
    /** One-Time Login — `POST /auth/one-time-login` (authentication) */
    suspend fun oneTimeLogin(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/one-time-login", body = body, query = query, reason = reason, auth = false)
    /** Revert Account — `POST /auth/revert` (authentication) */
    suspend fun revertAccount(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/revert", body = body, query = query, reason = reason, auth = false)

    // ===================== gateway_using-gateway =====================
    /** Get Gateway — `GET /gateway` (gateway_using-gateway) */
    suspend fun getGateway(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/gateway", query = query, reason = reason)
    /** Get Gateway Bot — `GET /gateway/bot` (gateway_using-gateway) */
    suspend fun getGatewayBot(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/gateway/bot", query = query, reason = reason)

    // ===================== interactions_application-commands =====================
    /** Get Application Command Index — `GET /applications/{application.id}/application-command-index` (interactions_application-commands) */
    suspend fun getApplicationCommandIndex(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/application-command-index", query = query, reason = reason)
    /** Get Channel Application Command Index — `GET /channels/{channel.id}/application-command-index` (interactions_application-commands) */
    suspend fun getChannelApplicationCommandIndex(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/application-command-index", query = query, reason = reason)
    /** Get Guild Application Command Index — `GET /guilds/{guild.id}/application-command-index` (interactions_application-commands) */
    suspend fun getGuildApplicationCommandIndex(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/application-command-index", query = query, reason = reason)
    /** List Global Application Commands — `GET /applications/{application.id}/commands` (interactions_application-commands) */
    suspend fun listGlobalApplicationCommands(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/commands", query = query, reason = reason)
    /** Create Global Application Command — `POST /applications/{application.id}/commands` (interactions_application-commands) */
    suspend fun createGlobalApplicationCommand(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/commands", body = body, query = query, reason = reason)
    /** Get Global Application Command — `GET /applications/{application.id}/commands/{command.id}` (interactions_application-commands) */
    suspend fun getGlobalApplicationCommand(applicationId: Long, commandId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/commands/${commandId}", query = query, reason = reason)
    /** Modify Global Application Command — `PATCH /applications/{application.id}/commands/{command.id}` (interactions_application-commands) */
    suspend fun modifyGlobalApplicationCommand(applicationId: Long, commandId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/applications/${applicationId}/commands/${commandId}", body = body, query = query, reason = reason)
    /** Delete Global Application Command — `DELETE /applications/{application.id}/commands/{command.id}` (interactions_application-commands) */
    suspend fun deleteGlobalApplicationCommand(applicationId: Long, commandId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/applications/${applicationId}/commands/${commandId}", query = query, body = body, reason = reason)
    /** Bulk Modify Global Application Commands — `PUT /applications/{application.id}/commands` (interactions_application-commands) */
    suspend fun bulkModifyGlobalApplicationCommands(applicationId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/applications/${applicationId}/commands", body = body, query = query, reason = reason)
    /** List Guild Application Commands — `GET /applications/{application.id}/guilds/{guild.id}/commands` (interactions_application-commands) */
    suspend fun listGuildApplicationCommands(applicationId: Long, guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/guilds/${guildId}/commands", query = query, reason = reason)
    /** Create Guild Application Command — `POST /applications/{application.id}/guilds/{guild.id}/commands` (interactions_application-commands) */
    suspend fun createGuildApplicationCommand(applicationId: Long, guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/guilds/${guildId}/commands", body = body, query = query, reason = reason)
    /** Get Guild Application Command — `GET /applications/{application.id}/guilds/{guild.id}/commands/{command.id}` (interactions_application-commands) */
    suspend fun getGuildApplicationCommand(applicationId: Long, guildId: Long, commandId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/guilds/${guildId}/commands/${commandId}", query = query, reason = reason)
    /** Modify Guild Application Command — `PATCH /applications/{application.id}/guilds/{guild.id}/commands/{command.id}` (interactions_application-commands) */
    suspend fun modifyGuildApplicationCommand(applicationId: Long, guildId: Long, commandId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/applications/${applicationId}/guilds/${guildId}/commands/${commandId}", body = body, query = query, reason = reason)
    /** Delete Guild Application Command — `DELETE /applications/{application.id}/guilds/{guild.id}/commands/{command.id}` (interactions_application-commands) */
    suspend fun deleteGuildApplicationCommand(applicationId: Long, guildId: Long, commandId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/applications/${applicationId}/guilds/${guildId}/commands/${commandId}", query = query, body = body, reason = reason)
    /** Bulk Modify Guild Application Commands — `PUT /applications/{application.id}/guilds/{guild.id}/commands` (interactions_application-commands) */
    suspend fun bulkModifyGuildApplicationCommands(applicationId: Long, guildId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/applications/${applicationId}/guilds/${guildId}/commands", body = body, query = query, reason = reason)
    /** List Guild Application Command Permissions — `GET /applications/{application.id}/guilds/{guild.id}/commands/permissions` (interactions_application-commands) */
    suspend fun listGuildApplicationCommandPermissions(applicationId: Long, guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/guilds/${guildId}/commands/permissions", query = query, reason = reason)
    /** Get Application Command Permissions — `GET /applications/{application.id}/guilds/{guild.id}/commands/{command.id}/permissions` (interactions_application-commands) */
    suspend fun getApplicationCommandPermissions(applicationId: Long, guildId: Long, commandId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/guilds/${guildId}/commands/${commandId}/permissions", query = query, reason = reason)
    /** Modify Application Command Permissions — `PUT /applications/{application.id}/guilds/{guild.id}/commands/{command.id}/permissions` (interactions_application-commands) */
    suspend fun modifyApplicationCommandPermissions(applicationId: Long, guildId: Long, commandId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/applications/${applicationId}/guilds/${guildId}/commands/${commandId}/permissions", body = body, query = query, reason = reason)

    // ===================== interactions_receiving-and-responding =====================
    /** Create Interaction Response — `POST /interactions/{interaction.id}/{interaction.token}/callback` (interactions_receiving-and-responding) */
    suspend fun createInteractionResponse(interactionId: Long, interactionToken: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/interactions/${interactionId}/${e(interactionToken)}/callback", body = body, query = query, reason = reason)
    /** Get Original Interaction Response — `GET /webhooks/{application.id}/{interaction.token}/messages/@original` (interactions_receiving-and-responding) */
    suspend fun getOriginalInteractionResponse(applicationId: Long, interactionToken: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/webhooks/${applicationId}/${e(interactionToken)}/messages/@original", query = query, reason = reason)
    /** Modify Original Interaction Response — `PATCH /webhooks/{application.id}/{interaction.token}/messages/@original` (interactions_receiving-and-responding) */
    suspend fun modifyOriginalInteractionResponse(applicationId: Long, interactionToken: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/webhooks/${applicationId}/${e(interactionToken)}/messages/@original", body = body, query = query, reason = reason)
    /** Delete Original Interaction Response — `DELETE /webhooks/{application.id}/{interaction.token}/messages/@original` (interactions_receiving-and-responding) */
    suspend fun deleteOriginalInteractionResponse(applicationId: Long, interactionToken: String, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/webhooks/${applicationId}/${e(interactionToken)}/messages/@original", query = query, body = body, reason = reason)
    /** Create Followup Message — `POST /webhooks/{application.id}/{interaction.token}` (interactions_receiving-and-responding) */
    suspend fun createFollowupMessage(applicationId: Long, interactionToken: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/webhooks/${applicationId}/${e(interactionToken)}", body = body, query = query, reason = reason)
    /** Get Followup Message — `GET /webhooks/{application.id}/{interaction.token}/messages/{message.id}` (interactions_receiving-and-responding) */
    suspend fun getFollowupMessage(applicationId: Long, interactionToken: String, messageId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/webhooks/${applicationId}/${e(interactionToken)}/messages/${messageId}", query = query, reason = reason)
    /** Modify Followup Message — `PATCH /webhooks/{application.id}/{interaction.token}/messages/{message.id}` (interactions_receiving-and-responding) */
    suspend fun modifyFollowupMessage(applicationId: Long, interactionToken: String, messageId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/webhooks/${applicationId}/${e(interactionToken)}/messages/${messageId}", body = body, query = query, reason = reason)
    /** Delete Followup Message — `DELETE /webhooks/{application.id}/{interaction.token}/messages/{message.id}` (interactions_receiving-and-responding) */
    suspend fun deleteFollowupMessage(applicationId: Long, interactionToken: String, messageId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/webhooks/${applicationId}/${e(interactionToken)}/messages/${messageId}", query = query, body = body, reason = reason)

    // ===================== remote-authentication_desktop =====================
    /** Exchange Remote Auth Ticket — `POST /users/@me/remote-auth/login` (remote-authentication_desktop) */
    suspend fun exchangeRemoteAuthTicket(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/remote-auth/login", body = body, query = query, reason = reason)

    // ===================== remote-authentication_mobile =====================
    /** Create Remote Auth Session — `POST /users/@me/remote-auth` (remote-authentication_mobile) */
    suspend fun createRemoteAuthSession(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/remote-auth", body = body, query = query, reason = reason)
    /** Finish Remote Auth — `POST /users/@me/remote-auth/finish` (remote-authentication_mobile) */
    suspend fun finishRemoteAuth(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/remote-auth/finish", body = body, query = query, reason = reason)
    /** Cancel Remote Auth — `POST /users/@me/remote-auth/cancel` (remote-authentication_mobile) */
    suspend fun cancelRemoteAuth(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/remote-auth/cancel", body = body, query = query, reason = reason)

    // ===================== resources_ai =====================
    /** Translate Message — `POST /ai/translate` (resources_ai) */
    suspend fun translateMessage(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/ai/translate", body = body, query = query, reason = reason)
    /** Paraphrase Thread Title — `POST /ai/title` (resources_ai) */
    suspend fun paraphraseThreadTitle(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/ai/title", body = body, query = query, reason = reason)
    /** Fix Grammar — `POST /ai/fix-grammar` (resources_ai) */
    suspend fun fixGrammar(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/ai/fix-grammar", body = body, query = query, reason = reason)
    /** Summarize Thread — `POST /ai/summarize-thread/{channel.id}` (resources_ai) */
    suspend fun summarizeThread(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/ai/summarize-thread/${channelId}", body = body, query = query, reason = reason)

    // ===================== resources_application-directory =====================
    /** List Application Directory Categories — `GET /application-directory-static/categories` (resources_application-directory) */
    suspend fun listApplicationDirectoryCategories(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/application-directory-static/categories", query = query, reason = reason)
    /** List Application Directory Collections — `GET /application-directory-static/collections` (resources_application-directory) */
    suspend fun listApplicationDirectoryCollections(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/application-directory-static/collections", query = query, reason = reason)
    /** Get Application Directory Application — `GET /application-directory-static/applications/{application.id}` (resources_application-directory) */
    suspend fun getApplicationDirectoryApplication(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/application-directory-static/applications/${applicationId}", query = query, reason = reason)
    /** Get Application Directory Application Embed — `GET /application-directory/applications/{application.id}/embed` (resources_application-directory) */
    suspend fun getApplicationDirectoryApplicationEmbed(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/application-directory/applications/${applicationId}/embed", query = query, reason = reason)
    /** List Application Directory Similar Applications — `GET /application-directory-static/applications/{application.id}/similar` (resources_application-directory) */
    suspend fun listApplicationDirectorySimilarApplications(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/application-directory-static/applications/${applicationId}/similar", query = query, reason = reason)
    /** Search Applications Directory — `GET /application-directory-static/search` (resources_application-directory) */
    suspend fun searchApplicationsDirectory(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/application-directory-static/search", query = query, reason = reason)

    // ===================== resources_application =====================
    /** List Applications — `GET /applications` (resources_application) */
    suspend fun listApplications(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications", query = query, reason = reason)
    /** List Applications with Assets — `GET /applications-with-assets` (resources_application) */
    suspend fun listApplicationsWithAssets(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications-with-assets", query = query, reason = reason)
    /** Create Application — `POST /applications` (resources_application) */
    suspend fun createApplication(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications", body = body, query = query, reason = reason)
    /** Get Application — `GET /applications/{application.id}` (resources_application) */
    suspend fun getApplication(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}", query = query, reason = reason)
    /** Get Current Application — `GET /applications/@me` (resources_application) */
    suspend fun getCurrentApplication(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/@me", query = query, reason = reason)
    /** Modify Application — `PATCH /applications/{application.id}` (resources_application) */
    suspend fun modifyApplication(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/applications/${applicationId}", body = body, query = query, reason = reason)
    /** Modify Current Application — `PATCH /applications/@me` (resources_application) */
    suspend fun modifyCurrentApplication(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/applications/@me", body = body, query = query, reason = reason)
    /** Delete Application — `POST /applications/{application.id}/delete` (resources_application) */
    suspend fun deleteApplication(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/delete", body = body, query = query, reason = reason)
    /** Transfer Application — `POST /applications/{application.id}/transfer` (resources_application) */
    suspend fun transferApplication(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/transfer", body = body, query = query, reason = reason)
    /** Reset Application Secret — `POST /applications/{application.id}/reset` (resources_application) */
    suspend fun resetApplicationSecret(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/reset", body = body, query = query, reason = reason)
    /** List Application Testers — `GET /oauth2/applications/{application.id}/allowlist` (resources_application) */
    suspend fun listApplicationTesters(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/oauth2/applications/${applicationId}/allowlist", query = query, reason = reason)
    /** Add Application Tester — `POST /oauth2/applications/{application.id}/allowlist` (resources_application) */
    suspend fun addApplicationTester(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/oauth2/applications/${applicationId}/allowlist", body = body, query = query, reason = reason)
    /** Accept Application Tester Invitation — `POST /oauth2/allowlist/accept` (resources_application) */
    suspend fun acceptApplicationTesterInvitation(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/oauth2/allowlist/accept", body = body, query = query, reason = reason)
    /** Remove Application Tester — `DELETE /oauth2/applications/{application.id}/allowlist/{user.id}` (resources_application) */
    suspend fun removeApplicationTester(applicationId: Long, userId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/oauth2/applications/${applicationId}/allowlist/${userId}", query = query, body = body, reason = reason)
    /** Create Application Bot — `POST /applications/{application.id}/bot` (resources_application) */
    suspend fun createApplicationBot(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/bot", body = body, query = query, reason = reason)
    /** Modify Application Bot — `PATCH /applications/{application.id}/bot` (resources_application) */
    suspend fun modifyApplicationBot(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/applications/${applicationId}/bot", body = body, query = query, reason = reason)
    /** Reset Application Bot Token — `POST /applications/{application.id}/bot/reset` (resources_application) */
    suspend fun resetApplicationBotToken(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/bot/reset", body = body, query = query, reason = reason)
    /** Request Application Gateway Intents — `POST /applications/{application.id}/request-additional-intents` (resources_application) */
    suspend fun requestApplicationGatewayIntents(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/request-additional-intents", body = body, query = query, reason = reason)
    /** Get Application Discoverability State — `GET /applications/{application.id}/discoverability-state` (resources_application) */
    suspend fun getApplicationDiscoverabilityState(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/discoverability-state", query = query, reason = reason)
    /** Query Application Test Mode — `GET /activities/{application.id}/test-mode` (resources_application) */
    suspend fun queryApplicationTestMode(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/activities/${applicationId}/test-mode", query = query, reason = reason)
    /** List Embedded Activities — `GET /activities/shelf` (resources_application) */
    suspend fun listEmbeddedActivities(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/activities/shelf", query = query, reason = reason)
    /** Set Application Embeddability — `POST /applications/{application.id}/set-embedded` (resources_application) */
    suspend fun setApplicationEmbeddability(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/set-embedded", body = body, query = query, reason = reason)
    /** Get Embedded Activity Config — `GET /applications/{application.id}/embedded-activity-config` (resources_application) */
    suspend fun getEmbeddedActivityConfig(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/embedded-activity-config", query = query, reason = reason)
    /** Modify Embedded Activity Config — `PATCH /applications/{application.id}/embedded-activity-config` (resources_application) */
    suspend fun modifyEmbeddedActivityConfig(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/applications/${applicationId}/embedded-activity-config", body = body, query = query, reason = reason)
    /** List Embedded Activity Instances — `GET /activities/{application.id}/instances/{channel.id}` (resources_application) */
    suspend fun listEmbeddedActivityInstances(applicationId: Long, channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/activities/${applicationId}/instances/${channelId}", query = query, reason = reason)
    /** Get Embedded Activity Instance — `GET /applications/{application.id}/activity-instances/{activity_instance.composite_instance_id}` (resources_application) */
    suspend fun getEmbeddedActivityInstance(applicationId: Long, activityInstanceCompositeInstanceId: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/activity-instances/${e(activityInstanceCompositeInstanceId)}", query = query, reason = reason)
    /** Launch Embedded Activity — `POST /activities/{channel.id}/{application.id}` (resources_application) */
    suspend fun launchEmbeddedActivity(channelId: Long, applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/activities/${channelId}/${applicationId}", body = body, query = query, reason = reason)
    /** Leave Embedded Activity Instance — `POST /applications/{application.id}/activities/{instance.location.id}/instances/{instance.instance_id}/leave` (resources_application) */
    suspend fun leaveEmbeddedActivityInstance(applicationId: Long, instanceLocationId: String, instanceInstanceId: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/activities/${e(instanceLocationId)}/instances/${e(instanceInstanceId)}/leave", body = body, query = query, reason = reason)
    /** Get Application Proxy Config — `GET /applications/{application.id}/proxy-config` (resources_application) */
    suspend fun getApplicationProxyConfig(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/proxy-config", query = query, reason = reason)
    /** Modify Application Proxy Config — `POST /applications/{application.id}/proxy-config` (resources_application) */
    suspend fun modifyApplicationProxyConfig(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/proxy-config", body = body, query = query, reason = reason)
    /** List OAuth2 Application Assets — `GET /oauth2/applications/{application.id}/assets` (resources_application) */
    suspend fun listOAuth2ApplicationAssets(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/oauth2/applications/${applicationId}/assets", query = query, reason = reason)
    /** Create OAuth2 Application Asset — `POST /oauth2/applications/{application.id}/assets` (resources_application) */
    suspend fun createOAuth2ApplicationAsset(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/oauth2/applications/${applicationId}/assets", body = body, query = query, reason = reason)
    /** Delete OAuth2 Application Asset — `DELETE /oauth2/applications/{application.id}/assets/{oauth2_application_asset.id}` (resources_application) */
    suspend fun deleteOAuth2ApplicationAsset(applicationId: Long, oauth2ApplicationAssetId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/oauth2/applications/${applicationId}/assets/${oauth2ApplicationAssetId}", query = query, body = body, reason = reason)
    /** Proxy Application Assets — `POST /applications/{application.id}/external-assets` (resources_application) */
    suspend fun proxyApplicationAssets(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/external-assets", body = body, query = query, reason = reason)
    /** Get Application Assets — `GET /applications/{application.id}/assets` (resources_application) */
    suspend fun getApplicationAssets(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/assets", query = query, reason = reason)
    /** Upload Application Asset — `POST /applications/{application.id}/assets/upload` (resources_application) */
    suspend fun uploadApplicationAsset(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/assets/upload", body = body, query = query, reason = reason)
    /** Create Application Asset — `POST /applications/{application.id}/assets` (resources_application) */
    suspend fun createApplicationAsset(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/assets", body = body, query = query, reason = reason)
    /** Update Application Asset — `PATCH /applications/{application.id}/{application_asset.key}` (resources_application) */
    suspend fun updateApplicationAsset(applicationId: Long, applicationAssetKey: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/applications/${applicationId}/${e(applicationAssetKey)}", body = body, query = query, reason = reason)
    /** Delete Application Asset — `DELETE /applications/{application.id}/{application_asset.key}` (resources_application) */
    suspend fun deleteApplicationAsset(applicationId: Long, applicationAssetKey: String, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/applications/${applicationId}/${e(applicationAssetKey)}", query = query, body = body, reason = reason)
    /** Create Application Attachment — `POST /applications/{application.id}/attachment` (resources_application) */
    suspend fun createApplicationAttachment(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/attachment", body = body, query = query, reason = reason)
    /** Get Partial Application — `GET /applications/{application.id}/public` (resources_application) */
    suspend fun getPartialApplication(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/public", query = query, reason = reason)
    /** Get RPC Application — `GET /applications/{application.id}/rpc` (resources_application) */
    suspend fun getRPCApplication(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/rpc", query = query, reason = reason)
    /** List Application Disclosures — `GET /applications/{application.id}/disclosures` (resources_application) */
    suspend fun listApplicationDisclosures(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/disclosures", query = query, reason = reason)
    /** Acknowledge Application Disclosures — `POST /applications/{application.id}/disclosures` (resources_application) */
    suspend fun acknowledgeApplicationDisclosures(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/disclosures", body = body, query = query, reason = reason)
    /** List Guild Applications — `GET /guilds/{guild.id}/applications` (resources_application) */
    suspend fun listGuildApplications(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/applications", query = query, reason = reason)
    /** Report Unverified Application — `POST /unverified-applications` (resources_application) */
    suspend fun reportUnverifiedApplication(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/unverified-applications", body = body, query = query, reason = reason)
    /** Upload Unverified Application Icon — `POST /unverified-applications/icons` (resources_application) */
    suspend fun uploadUnverifiedApplicationIcon(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/unverified-applications/icons", body = body, query = query, reason = reason)
    /** List User Application Role Connections — `GET /users/@me/applications/role-connections` (resources_application) */
    suspend fun listUserApplicationRoleConnections(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/applications/role-connections", query = query, reason = reason)
    /** Get User Application Role Connection — `GET /users/@me/applications/{application.id}/role-connection` (resources_application) */
    suspend fun getUserApplicationRoleConnection(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/applications/${applicationId}/role-connection", query = query, reason = reason)
    /** Modify User Application Role Connection — `PUT /users/@me/applications/{application.id}/role-connection` (resources_application) */
    suspend fun modifyUserApplicationRoleConnection(applicationId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/users/@me/applications/${applicationId}/role-connection", body = body, query = query, reason = reason)
    /** List Application Managed Links — `GET /applications/{application.id}/managed-links/` (resources_application) */
    suspend fun listApplicationManagedLinks(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/managed-links/", query = query, reason = reason)
    /** Create Application Managed Link — `POST /applications/{application.id}/managed-links/` (resources_application) */
    suspend fun createApplicationManagedLink(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/managed-links/", body = body, query = query, reason = reason)
    /** Get Application Managed Link — `GET /applications/{application.id}/managed-links/{activity_link.id}` (resources_application) */
    suspend fun getApplicationManagedLink(applicationId: Long, activityLinkId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/managed-links/${activityLinkId}", query = query, reason = reason)
    /** Update Application Managed Link — `PATCH /applications/{application.id}/managed-links/{activity_link.id}` (resources_application) */
    suspend fun updateApplicationManagedLink(applicationId: Long, activityLinkId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/applications/${applicationId}/managed-links/${activityLinkId}", body = body, query = query, reason = reason)
    /** Delete Application Managed Link — `DELETE /applications/{application.id}/managed-links/{activity_link.id}` (resources_application) */
    suspend fun deleteApplicationManagedLink(applicationId: Long, activityLinkId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/applications/${applicationId}/managed-links/${activityLinkId}", query = query, body = body, reason = reason)
    /** Create Application Quick Link — `POST /applications/{application.id}/quick-links/` (resources_application) */
    suspend fun createApplicationQuickLink(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/quick-links/", body = body, query = query, reason = reason)
    /** Get Application Quick Link — `GET /applications/{application.id}/quick-links/{activity_link.id}` (resources_application) */
    suspend fun getApplicationQuickLink(applicationId: Long, activityLinkId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/quick-links/${activityLinkId}", query = query, reason = reason)
    /** Get Application Verification Eligibility — `GET /applications/{application.id}/verification` (resources_application) */
    suspend fun getApplicationVerificationEligibility(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/verification", query = query, reason = reason)
    /** Verify Application — `POST /applications/{application.id}/auto-verification` (resources_application) */
    suspend fun verifyApplication(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/auto-verification", body = body, query = query, reason = reason)
    /** List Social SDK Releases — `GET /social-sdk/releases` (resources_application) */
    suspend fun listSocialSDKReleases(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/social-sdk/releases", query = query, reason = reason)
    /** Get Social SDK Release — `GET /social-sdk/releases/{sdk_release.version}` (resources_application) */
    suspend fun getSocialSDKRelease(sdkReleaseVersion: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/social-sdk/releases/${e(sdkReleaseVersion)}", query = query, reason = reason)
    /** Enable Social SDK — `POST /applications/{application.id}/social-sdk/enable` (resources_application) */
    suspend fun enableSocialSDK(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/social-sdk/enable", body = body, query = query, reason = reason)
    /** List Application External Identity Provider Configurations — `GET /applications/{application.id}/external-identity-provider-configurations` (resources_application) */
    suspend fun listApplicationExternalIdentityProviderConfigurations(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/external-identity-provider-configurations", query = query, reason = reason)
    /** Create Application External Identity Provider Configuration — `PUT /applications/{application.id}/external-identity-provider-configurations/{identity_provider_type}` (resources_application) */
    suspend fun createApplicationExternalIdentityProviderConfiguration(applicationId: Long, identityProviderType: String, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/applications/${applicationId}/external-identity-provider-configurations/${e(identityProviderType)}", body = body, query = query, reason = reason)
    /** Remove Application External Identity Provider Configuration — `DELETE /applications/{application.id}/external-identity-provider-configurations/{identity_provider_type}` (resources_application) */
    suspend fun removeApplicationExternalIdentityProviderConfiguration(applicationId: Long, identityProviderType: String, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/applications/${applicationId}/external-identity-provider-configurations/${e(identityProviderType)}", query = query, body = body, reason = reason)
    /** Get Application Undeletable Reason — `GET /applications/{application.id}/can-delete` (resources_application) */
    suspend fun getApplicationUndeletableReason(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/can-delete", query = query, reason = reason)

    // ===================== resources_auto-moderation =====================
    /** Get Guild AutoMod Rule — `GET /guilds/{guild.id}/auto-moderation/rules/{automod_rule.id}` (resources_auto-moderation) */
    suspend fun getGuildAutoModRule(guildId: Long, automodRuleId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/auto-moderation/rules/${automodRuleId}", query = query, reason = reason)
    /** Create Guild AutoMod Rule — `POST /guilds/{guild.id}/auto-moderation/rules` (resources_auto-moderation) */
    suspend fun createGuildAutoModRule(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/auto-moderation/rules", body = body, query = query, reason = reason)
    /** Validate Guild AutoMod Rule — `POST /guilds/{guild.id}/auto-moderation/rules/validate` (resources_auto-moderation) */
    suspend fun validateGuildAutoModRule(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/auto-moderation/rules/validate", body = body, query = query, reason = reason)
    /** Execute AutoMod Alert Action — `POST /guilds/{guild.id}/auto-moderation/alert-action` (resources_auto-moderation) */
    suspend fun executeAutoModAlertAction(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/auto-moderation/alert-action", body = body, query = query, reason = reason)
    /** Modify AutoMod Incident Actions — `PUT /guilds/{guild.id}/incident-actions` (resources_auto-moderation) */
    suspend fun modifyAutoModIncidentActions(guildId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/incident-actions", body = body, query = query, reason = reason)
    /** Resolve AutoMod Incident — `POST /guilds/{guild.id}/auto-moderation/false-alarm` (resources_auto-moderation) */
    suspend fun resolveAutoModIncident(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/auto-moderation/false-alarm", body = body, query = query, reason = reason)
    /** Report AutoMod Incident — `POST /guilds/{guild.id}/auto-moderation/report-raid` (resources_auto-moderation) */
    suspend fun reportAutoModIncident(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/auto-moderation/report-raid", body = body, query = query, reason = reason)
    /** Clear Mention Raid Incident — `POST /guilds/{guild.id}/auto-moderation/clear-mention-raid` (resources_auto-moderation) */
    suspend fun clearMentionRaidIncident(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/auto-moderation/clear-mention-raid", body = body, query = query, reason = reason)

    // ===================== resources_billing =====================
    /** Get Billing Country Code — `GET /users/@me/billing/country-code` (resources_billing) */
    suspend fun getBillingCountryCode(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/country-code", query = query, reason = reason)
    /** Get Billing Location Info — `GET /users/@me/billing/location-info` (resources_billing) */
    suspend fun getBillingLocationInfo(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/location-info", query = query, reason = reason)
    /** List Payment Sources — `GET /users/@me/billing/payment-sources` (resources_billing) */
    suspend fun listPaymentSources(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/payment-sources", query = query, reason = reason)
    /** Get Payment Source — `GET /users/@me/billing/payment-sources/{payment_source.id}` (resources_billing) */
    suspend fun getPaymentSource(paymentSourceId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/payment-sources/${paymentSourceId}", query = query, reason = reason)
    /** Get Payment Source Creation Context — `GET /users/@me/billing/payment-source-creation-context` (resources_billing) */
    suspend fun getPaymentSourceCreationContext(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/payment-source-creation-context", query = query, reason = reason)
    /** Create Payment Source — `POST /users/@me/billing/payment-sources` (resources_billing) */
    suspend fun createPaymentSource(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/payment-sources", body = body, query = query, reason = reason)
    /** Modify Payment Source — `PATCH /users/@me/billing/payment-sources/{payment_source.id}` (resources_billing) */
    suspend fun modifyPaymentSource(paymentSourceId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/billing/payment-sources/${paymentSourceId}", body = body, query = query, reason = reason)
    /** Delete Payment Source — `DELETE /users/@me/billing/payment-sources/{payment_source.id}` (resources_billing) */
    suspend fun deletePaymentSource(paymentSourceId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/@me/billing/payment-sources/${paymentSourceId}", query = query, body = body, reason = reason)
    /** Validate Billing Address — `POST /users/@me/billing/payment-sources/validate-billing-address` (resources_billing) */
    suspend fun validateBillingAddress(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/payment-sources/validate-billing-address", body = body, query = query, reason = reason)
    /** Get Stripe Setup Intent Secret — `POST /users/@me/billing/stripe/setup-intents` (resources_billing) */
    suspend fun getStripeSetupIntentSecret(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/stripe/setup-intents", body = body, query = query, reason = reason)
    /** Create PayPal Billing Agreement Token — `POST /users/@me/billing/paypal/billing-agreement-tokens` (resources_billing) */
    suspend fun createPayPalBillingAgreementToken(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/paypal/billing-agreement-tokens", body = body, query = query, reason = reason)
    /** List Available Adyen Payment Methods — `GET /users/@me/billing/adyen/payment-methods` (resources_billing) */
    suspend fun listAvailableAdyenPaymentMethods(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/adyen/payment-methods", query = query, reason = reason)
    /** Create Billing Popup Bridge — `POST /billing/popup-bridge/{payment_source.type}` (resources_billing) */
    suspend fun createBillingPopupBridge(paymentSourceType: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/billing/popup-bridge/${e(paymentSourceType)}", body = body, query = query, reason = reason)
    /** Create Billing Popup Bridge Redirect — `GET /billing/popup-bridge/{payment_source.type}/callback/{state}/{response_type}` (resources_billing) */
    suspend fun createBillingPopupBridgeRedirect(paymentSourceType: String, state: String, responseType: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/billing/popup-bridge/${e(paymentSourceType)}/callback/${e(state)}/${e(responseType)}", query = query, reason = reason)
    /** Create Billing Popup Bridge Callback — `POST /billing/popup-bridge/{payment_source.type}/callback` (resources_billing) */
    suspend fun createBillingPopupBridgeCallback(paymentSourceType: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/billing/popup-bridge/${e(paymentSourceType)}/callback", body = body, query = query, reason = reason)
    /** Get Localized Pricing Promo — `GET /users/@me/billing/localized-pricing-promo` (resources_billing) */
    suspend fun getLocalizedPricingPromo(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/localized-pricing-promo", query = query, reason = reason)
    /** Get User Offer — `POST /users/@me/billing/user-offer` (resources_billing) */
    suspend fun getUserOffer(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/user-offer", body = body, query = query, reason = reason)
    /** Acknowledge User Offer — `POST /users/@me/billing/user-offer/ack` (resources_billing) */
    suspend fun acknowledgeUserOffer(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/user-offer/ack", body = body, query = query, reason = reason)
    /** Create Churn User Offer — `POST /users/@me/billing/churn-user-offer` (resources_billing) */
    suspend fun createChurnUserOffer(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/churn-user-offer", body = body, query = query, reason = reason)
    /** Get Churn User Offer — `GET /users/@me/billing/churn-user-offer` (resources_billing) */
    suspend fun getChurnUserOffer(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/churn-user-offer", query = query, reason = reason)
    /** Get User Trial Offer — `GET /users/@me/billing/user-trial-offer` (resources_billing) */
    suspend fun getUserTrialOffer(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/user-trial-offer", query = query, reason = reason)
    /** Acknowledge User Trial Offer — `POST /users/@me/billing/user-trial-offer/{user_trial_offer.id}/ack` (resources_billing) */
    suspend fun acknowledgeUserTrialOffer(userTrialOfferId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/user-trial-offer/${userTrialOfferId}/ack", body = body, query = query, reason = reason)
    /** Redeem User Offer — `POST /users/@me/billing/user-offer/redeem` (resources_billing) */
    suspend fun redeemUserOffer(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/user-offer/redeem", body = body, query = query, reason = reason)
    /** Get Checkout Recovery — `GET /users/@me/billing/checkout-recovery` (resources_billing) */
    suspend fun getCheckoutRecovery(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/checkout-recovery", query = query, reason = reason)
    /** List Premium User Affinities — `GET /users/@me/billing/nitro-affinity` (resources_billing) */
    suspend fun listPremiumUserAffinities(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/nitro-affinity", query = query, reason = reason)
    /** List Eligible Application Subscription Guilds — `GET /users/@me/billing/eligible-application-subscription-guilds` (resources_billing) */
    suspend fun listEligibleApplicationSubscriptionGuilds(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/eligible-application-subscription-guilds", query = query, reason = reason)

    // ===================== resources_channel =====================
    /** Get DM Channel — `GET /users/@me/dms/{user.id}` (resources_channel) */
    suspend fun getDMChannel(userId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/dms/${userId}", query = query, reason = reason)
    /** Create Group DM Shell — `POST /users/@me/channels/group-dm-shell` (resources_channel) */
    suspend fun createGroupDMShell(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/channels/group-dm-shell", body = body, query = query, reason = reason)
    /** List Guild Channels — `GET /guilds/{guild.id}/channels` (resources_channel) */
    suspend fun listGuildChannels(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/channels", query = query, reason = reason)
    /** List Guild Top Read Channels — `GET /guilds/{guild.id}/top-read-channels` (resources_channel) */
    suspend fun listGuildTopReadChannels(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/top-read-channels", query = query, reason = reason)
    /** Bulk Leave Group DMs — `POST /users/@me/channels/bulk-leave` (resources_channel) */
    suspend fun bulkLeaveGroupDMs(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/channels/bulk-leave", body = body, query = query, reason = reason)
    /** Get Call Eligibility — `GET /channels/{channel.id}/call` (resources_channel) */
    suspend fun getCallEligibility(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/call", query = query, reason = reason)
    /** Modify Call — `PATCH /channels/{channel.id}/call` (resources_channel) */
    suspend fun modifyCall(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/channels/${channelId}/call", body = body, query = query, reason = reason)
    /** Batch Reject Message Requests — `PUT /channels/recipients/@me/batch-reject` (resources_channel) */
    suspend fun batchRejectMessageRequests(body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/channels/recipients/@me/batch-reject", body = body, query = query, reason = reason)
    /** Get Supplemental Message Request Data — `GET /users/@me/message-requests/supplemental-data` (resources_channel) */
    suspend fun getSupplementalMessageRequestData(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/message-requests/supplemental-data", query = query, reason = reason)
    /** Acknowledge Blocked User Warning — `POST /channels/{channel.id}/blocked-user-warning-dismissal` (resources_channel) */
    suspend fun acknowledgeBlockedUserWarning(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/${channelId}/blocked-user-warning-dismissal", body = body, query = query, reason = reason)
    /** Acknowledge Safety Warnings — `POST /channels/{channel.id}/safety-warnings/ack` (resources_channel) */
    suspend fun acknowledgeSafetyWarnings(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/${channelId}/safety-warnings/ack", body = body, query = query, reason = reason)
    /** Add Safety Warning — `POST /channels/{channel.id}/add-safety-warning` (resources_channel) */
    suspend fun addSafetyWarning(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/${channelId}/add-safety-warning", body = body, query = query, reason = reason)
    /** Delete Safety Warnings — `DELETE /channels/{channel.id}/safety-warnings` (resources_channel) */
    suspend fun deleteSafetyWarnings(channelId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/channels/${channelId}/safety-warnings", query = query, body = body, reason = reason)
    /** Report Safety Warning False Positive — `POST /channels/{channel.id}/safety-warning/report-false-positive` (resources_channel) */
    suspend fun reportSafetyWarningFalsePositive(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/${channelId}/safety-warning/report-false-positive", body = body, query = query, reason = reason)
    /** List Active Threads — `GET /channels/{channel.id}/threads/active` (resources_channel) */
    suspend fun listActiveThreads(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/threads/active", query = query, reason = reason)
    /** List Public Archived Threads — `GET /channels/{channel.id}/threads/archived/public` (resources_channel) */
    suspend fun listPublicArchivedThreads(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/threads/archived/public", query = query, reason = reason)
    /** List Private Archived Threads — `GET /channels/{channel.id}/threads/archived/private` (resources_channel) */
    suspend fun listPrivateArchivedThreads(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/threads/archived/private", query = query, reason = reason)
    /** List Joined Private Archived Threads — `GET /channels/{channel.id}/users/@me/threads/archived/private` (resources_channel) */
    suspend fun listJoinedPrivateArchivedThreads(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/users/@me/threads/archived/private", query = query, reason = reason)
    /** Get Thread Member — `GET /channels/{channel.id}/thread-members/{user.id}` (resources_channel) */
    suspend fun getThreadMember(channelId: Long, userId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/thread-members/${userId}", query = query, reason = reason)
    /** Create Channel Tag — `POST /channels/{channel.id}/tags` (resources_channel) */
    suspend fun createChannelTag(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/${channelId}/tags", body = body, query = query, reason = reason)
    /** Modify Channel Tag — `PUT /channels/{channel.id}/tags/{forum_tag.id}` (resources_channel) */
    suspend fun modifyChannelTag(channelId: Long, forumTagId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/channels/${channelId}/tags/${forumTagId}", body = body, query = query, reason = reason)
    /** Delete Channel Tag — `DELETE /channels/{channel.id}/tags/{forum_tag.id}` (resources_channel) */
    suspend fun deleteChannelTag(channelId: Long, forumTagId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/channels/${channelId}/tags/${forumTagId}", query = query, body = body, reason = reason)
    /** Get Channel Linked Accounts — `GET /channels/{channel.id}/linked-accounts` (resources_channel) */
    suspend fun getChannelLinkedAccounts(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/linked-accounts", query = query, reason = reason)
    /** Remove Lobby Link — `DELETE /channels/{channel.id}/linked-lobby` (resources_channel) */
    suspend fun removeLobbyLink(channelId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/channels/${channelId}/linked-lobby", query = query, body = body, reason = reason)

    // ===================== resources_checkpoint =====================
    /** Get Checkpoint — `GET /checkpoint` (resources_checkpoint) */
    suspend fun getCheckpoint(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/checkpoint", query = query, reason = reason)
    /** Claim Checkpoint Avatar Decoration — `POST /checkpoint/loot` (resources_checkpoint) */
    suspend fun claimCheckpointAvatarDecoration(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/checkpoint/loot", body = body, query = query, reason = reason)

    // ===================== resources_collectibles =====================
    /** List Collectibles Categories — `GET /collectibles-categories` (resources_collectibles) */
    suspend fun listCollectiblesCategories(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/collectibles-categories", query = query, reason = reason)
    /** List Collectibles Categories V2 — `GET /collectibles-categories/v2` (resources_collectibles) */
    suspend fun listCollectiblesCategoriesV2(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/collectibles-categories/v2", query = query, reason = reason)
    /** Get Collectibles Shop — `GET /collectibles-shop` (resources_collectibles) */
    suspend fun getCollectiblesShop(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/collectibles-shop", query = query, reason = reason)
    /** Search Collectibles — `GET /shop/search` (resources_collectibles) */
    suspend fun searchCollectibles(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/shop/search", query = query, reason = reason)
    /** Get Collectibles Product — `GET /collectibles-products/{sku.id}` (resources_collectibles) */
    suspend fun getCollectiblesProduct(skuId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/collectibles-products/${skuId}", query = query, reason = reason)
    /** List User Purchased Collectibles — `GET /users/@me/collectibles-purchases` (resources_collectibles) */
    suspend fun listUserPurchasedCollectibles(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/collectibles-purchases", query = query, reason = reason)
    /** Get Valid Collectibles Gift Recipient — `GET /users/@me/valid-collectibles-gift-recipient` (resources_collectibles) */
    suspend fun getValidCollectiblesGiftRecipient(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/valid-collectibles-gift-recipient", query = query, reason = reason)
    /** Get Valid Collectibles Gift Recipients Batch — `GET /users/@me/valid-collectibles-gift-recipients-batch` (resources_collectibles) */
    suspend fun getValidCollectiblesGiftRecipientsBatch(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/valid-collectibles-gift-recipients-batch", query = query, reason = reason)
    /** Claim Premium Collectibles Product — `PUT /users/@me/claim-premium-collectibles-product` (resources_collectibles) */
    suspend fun claimPremiumCollectiblesProduct(body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/users/@me/claim-premium-collectibles-product", body = body, query = query, reason = reason)
    /** Claim Reward Category Product — `PUT /users/@me/claim-reward-category-product` (resources_collectibles) */
    suspend fun claimRewardCategoryProduct(body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/users/@me/claim-reward-category-product", body = body, query = query, reason = reason)
    /** Get Collectibles Marketing — `GET /users/@me/collectibles-marketing` (resources_collectibles) */
    suspend fun getCollectiblesMarketing(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/collectibles-marketing", query = query, reason = reason)
    /** Get Collectibles Shop Tab Layout — `GET /collectibles-shop-tab-layouts/{collectibles_shop_tab}` (resources_collectibles) */
    suspend fun getCollectiblesShopTabLayout(collectiblesShopTab: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/collectibles-shop-tab-layouts/${e(collectiblesShopTab)}", query = query, reason = reason)

    // ===================== resources_connected-accounts =====================
    /** Authorize User Connection — `GET /connections/{connection.type}/authorize` (resources_connected-accounts) */
    suspend fun authorizeUserConnection(connectionType: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/connections/${e(connectionType)}/authorize", query = query, reason = reason)
    /** Create User Connection Callback — `POST /connections/{connection.type}/callback` (resources_connected-accounts) */
    suspend fun createUserConnectionCallback(connectionType: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/connections/${e(connectionType)}/callback", body = body, query = query, reason = reason)
    /** Create Contact Sync Connection — `PUT /users/@me/connections/contacts/{connection.id}` (resources_connected-accounts) */
    suspend fun createContactSyncConnection(connectionId: String, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/users/@me/connections/contacts/${e(connectionId)}", body = body, query = query, reason = reason)
    /** Update External Friend List Entries — `PUT /users/@me/connections/contacts/{connection.id}/external-friend-list-entries` (resources_connected-accounts) */
    suspend fun updateExternalFriendListEntries(connectionId: String, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/users/@me/connections/contacts/${e(connectionId)}/external-friend-list-entries", body = body, query = query, reason = reason)
    /** Contact Sync Settings — `GET /users/@me/connections/contacts/{connection.id}/external-friend-list-entries/settings` (resources_connected-accounts) */
    suspend fun contactSyncSettings(connectionId: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/connections/contacts/${e(connectionId)}/external-friend-list-entries/settings", query = query, reason = reason)
    /** Create Domain Connection — `POST /users/@me/connections/domain/{connection.id}` (resources_connected-accounts) */
    suspend fun createDomainConnection(connectionId: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/connections/domain/${e(connectionId)}", body = body, query = query, reason = reason)
    /** Get User Connection Access Token — `GET /users/@me/connections/{connection.type}/{connection.id}/access-token` (resources_connected-accounts) */
    suspend fun getUserConnectionAccessToken(connectionType: String, connectionId: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/connections/${e(connectionType)}/${e(connectionId)}/access-token", query = query, reason = reason)
    /** List User Connection Subreddits — `GET /users/@me/connections/reddit/{connection.id}/subreddits` (resources_connected-accounts) */
    suspend fun listUserConnectionSubreddits(connectionId: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/connections/reddit/${e(connectionId)}/subreddits", query = query, reason = reason)
    /** Refresh User Connection — `POST /users/@me/connections/{connection.type}/{connection.id}/refresh` (resources_connected-accounts) */
    suspend fun refreshUserConnection(connectionType: String, connectionId: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/connections/${e(connectionType)}/${e(connectionId)}/refresh", body = body, query = query, reason = reason)
    /** List User Linked Connections — `GET /users/@me/linked-connections` (resources_connected-accounts) */
    suspend fun listUserLinkedConnections(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/linked-connections", query = query, reason = reason)
    /** Create Console Connection — `POST /consoles/connect-request` (resources_connected-accounts) */
    suspend fun createConsoleConnection(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/consoles/connect-request", body = body, query = query, reason = reason)
    /** Cancel Console Connection Request — `DELETE /consoles/connect-request/{nonce}` (resources_connected-accounts) */
    suspend fun cancelConsoleConnectionRequest(nonce: String, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/consoles/connect-request/${e(nonce)}", query = query, body = body, reason = reason)
    /** List Console Devices — `GET /consoles/{connection.type}/devices` (resources_connected-accounts) */
    suspend fun listConsoleDevices(connectionType: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/consoles/${e(connectionType)}/devices", query = query, reason = reason)
    /** Send Console Command — `POST /consoles/{connection.type}/devices/{device.id}/commands` (resources_connected-accounts) */
    suspend fun sendConsoleCommand(connectionType: String, deviceId: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/consoles/${e(connectionType)}/devices/${e(deviceId)}/commands", body = body, query = query, reason = reason)
    /** Cancel Console Command — `DELETE /consoles/{connection.type}/devices/{device.id}/commands/{command_id}` (resources_connected-accounts) */
    suspend fun cancelConsoleCommand(connectionType: String, deviceId: String, commandId: String, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/consoles/${e(connectionType)}/devices/${e(deviceId)}/commands/${e(commandId)}", query = query, body = body, reason = reason)

    // ===================== resources_directory-entry =====================
    /** Get Directory Counts — `GET /channels/{channel.id}/directory-entries/counts` (resources_directory-entry) */
    suspend fun getDirectoryCounts(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/directory-entries/counts", query = query, reason = reason)
    /** List Directory Entries — `GET /channels/{channel.id}/directory-entries` (resources_directory-entry) */
    suspend fun listDirectoryEntries(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/directory-entries", query = query, reason = reason)
    /** List Partial Directory Entries — `GET /channels/{channel.id}/directory-entries/list` (resources_directory-entry) */
    suspend fun listPartialDirectoryEntries(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/directory-entries/list", query = query, reason = reason)
    /** Search Directory Entries — `GET /channels/{channel.id}/directory-entries/search` (resources_directory-entry) */
    suspend fun searchDirectoryEntries(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/directory-entries/search", query = query, reason = reason)
    /** Get Directory Entry — `GET /channels/{channel.id}/directory-entry/{entity.id}` (resources_directory-entry) */
    suspend fun getDirectoryEntry(channelId: Long, entityId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/directory-entry/${entityId}", query = query, reason = reason)
    /** Create Directory Entry — `POST /channels/{channel.id}/directory-entry/{entity.id}` (resources_directory-entry) */
    suspend fun createDirectoryEntry(channelId: Long, entityId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/${channelId}/directory-entry/${entityId}", body = body, query = query, reason = reason)
    /** Modify Directory Entry — `PATCH /channels/{channel.id}/directory-entry/{entity.id}` (resources_directory-entry) */
    suspend fun modifyDirectoryEntry(channelId: Long, entityId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/channels/${channelId}/directory-entry/${entityId}", body = body, query = query, reason = reason)
    /** Delete Directory Entry — `DELETE /channels/{channel.id}/directory-entry/{entity.id}` (resources_directory-entry) */
    suspend fun deleteDirectoryEntry(channelId: Long, entityId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/channels/${channelId}/directory-entry/${entityId}", query = query, body = body, reason = reason)
    /** Get Directory Broadcast Info — `GET /guilds/{guild.id}/directory-entries/broadcast` (resources_directory-entry) */
    suspend fun getDirectoryBroadcastInfo(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/directory-entries/broadcast", query = query, reason = reason)

    // ===================== resources_discovery =====================
    /** List Discoverable Guilds — `GET /discoverable-guilds` (resources_discovery) */
    suspend fun listDiscoverableGuilds(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/discoverable-guilds", query = query, reason = reason)
    /** Search Discoverable Guilds — `GET /discoverable-guilds/search` (resources_discovery) */
    suspend fun searchDiscoverableGuilds(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/discoverable-guilds/search", query = query, reason = reason)
    /** Get Discovery Slug — `GET /discovery/{guild.id}` (resources_discovery) */
    suspend fun getDiscoverySlug(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/discovery/${guildId}", query = query, reason = reason)
    /** Validate Discovery Search Term — `GET /discovery/valid-term` (resources_discovery) */
    suspend fun validateDiscoverySearchTerm(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/discovery/valid-term", query = query, reason = reason)
    /** Get Guild Discovery Requirements — `GET /guilds/{guild.id}/discovery-requirements` (resources_discovery) */
    suspend fun getGuildDiscoveryRequirements(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/discovery-requirements", query = query, reason = reason)
    /** Get Guild Discovery Metadata — `GET /guilds/{guild.id}/discovery-metadata` (resources_discovery) */
    suspend fun getGuildDiscoveryMetadata(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/discovery-metadata", query = query, reason = reason)
    /** Modify Guild Discovery Metadata — `PATCH /guilds/{guild.id}/discovery-metadata` (resources_discovery) */
    suspend fun modifyGuildDiscoveryMetadata(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/discovery-metadata", body = body, query = query, reason = reason)
    /** Add Guild Discovery Subcategory — `PUT /guilds/{guild.id}/discovery-categories/{discovery_category.id}` (resources_discovery) */
    suspend fun addGuildDiscoverySubcategory(guildId: Long, discoveryCategoryId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/discovery-categories/${discoveryCategoryId}", body = body, query = query, reason = reason)
    /** Remove Guild Discovery Subcategory — `DELETE /guilds/{guild.id}/discovery-categories/{discovery_category.id}` (resources_discovery) */
    suspend fun removeGuildDiscoverySubcategory(guildId: Long, discoveryCategoryId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/guilds/${guildId}/discovery-categories/${discoveryCategoryId}", query = query, body = body, reason = reason)
    /** Get Guild Profile — `GET /guilds/{guild.id}/profile` (resources_discovery) */
    suspend fun getGuildProfile(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/profile", query = query, reason = reason)
    /** Modify Guild Profile — `PATCH /guilds/{guild.id}/profile` (resources_discovery) */
    suspend fun modifyGuildProfile(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/profile", body = body, query = query, reason = reason)

    // ===================== resources_emoji =====================
    /** Get Guild Emoji — `GET /guilds/{guild.id}/emojis/{emoji.id}` (resources_emoji) */
    suspend fun getGuildEmoji(guildId: Long, emojiId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/emojis/${emojiId}", query = query, reason = reason)
    /** List Guild Top Emojis — `GET /guilds/{guild.id}/top-emojis` (resources_emoji) */
    suspend fun listGuildTopEmojis(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/top-emojis", query = query, reason = reason)
    /** Get Emoji Source — `GET /emojis/{emoji.id}/source` (resources_emoji) */
    suspend fun getEmojiSource(emojiId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/emojis/${emojiId}/source", query = query, reason = reason)
    /** List Application Emojis — `GET /applications/{application.id}/emojis` (resources_emoji) */
    suspend fun listApplicationEmojis(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/emojis", query = query, reason = reason)
    /** Get Application Emoji — `GET /applications/{application.id}/emojis/{emoji.id}` (resources_emoji) */
    suspend fun getApplicationEmoji(applicationId: Long, emojiId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/emojis/${emojiId}", query = query, reason = reason)
    /** Create Application Emoji — `POST /applications/{application.id}/emojis` (resources_emoji) */
    suspend fun createApplicationEmoji(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/emojis", body = body, query = query, reason = reason)
    /** Modify Application Emoji — `PATCH /applications/{application.id}/emojis/{emoji.id}` (resources_emoji) */
    suspend fun modifyApplicationEmoji(applicationId: Long, emojiId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/applications/${applicationId}/emojis/${emojiId}", body = body, query = query, reason = reason)
    /** Delete Application Emoji — `DELETE /applications/{application.id}/emojis/{emoji.id}` (resources_emoji) */
    suspend fun deleteApplicationEmoji(applicationId: Long, emojiId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/applications/${applicationId}/emojis/${emojiId}", query = query, body = body, reason = reason)

    // ===================== resources_entitlement =====================
    /** List User Entitlements — `GET /users/@me/entitlements` (resources_entitlement) */
    suspend fun listUserEntitlements(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/entitlements", query = query, reason = reason)
    /** List User Giftable Entitlements — `GET /users/@me/entitlements/gifts` (resources_entitlement) */
    suspend fun listUserGiftableEntitlements(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/entitlements/gifts", query = query, reason = reason)
    /** List Guild Entitlements — `GET /guilds/{guild.id}/entitlements` (resources_entitlement) */
    suspend fun listGuildEntitlements(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/entitlements", query = query, reason = reason)
    /** List Application Entitlements — `GET /applications/{application.id}/entitlements` (resources_entitlement) */
    suspend fun listApplicationEntitlements(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/entitlements", query = query, reason = reason)
    /** List User Application Entitlements — `GET /users/@me/applications/{application.id}/entitlements` (resources_entitlement) */
    suspend fun listUserApplicationEntitlements(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/applications/${applicationId}/entitlements", query = query, reason = reason)
    /** Get Application Entitlement — `GET /applications/{application.id}/entitlements/{entitlement.id}` (resources_entitlement) */
    suspend fun getApplicationEntitlement(applicationId: Long, entitlementId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/entitlements/${entitlementId}", query = query, reason = reason)
    /** Create Application Entitlement — `POST /applications/{application.id}/entitlements` (resources_entitlement) */
    suspend fun createApplicationEntitlement(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/entitlements", body = body, query = query, reason = reason)
    /** Consume Application Entitlement — `POST /applications/{application.id}/entitlements/{entitlement.id}/consume` (resources_entitlement) */
    suspend fun consumeApplicationEntitlement(applicationId: Long, entitlementId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/entitlements/${entitlementId}/consume", body = body, query = query, reason = reason)
    /** Delete Application Entitlement — `DELETE /applications/{application.id}/entitlements/{entitlement.id}` (resources_entitlement) */
    suspend fun deleteApplicationEntitlement(applicationId: Long, entitlementId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/applications/${applicationId}/entitlements/${entitlementId}", query = query, body = body, reason = reason)
    /** Get Gift Code — `GET /entitlements/gift-codes/{gift_code.code}` (resources_entitlement) */
    suspend fun getGiftCode(giftCodeCode: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/entitlements/gift-codes/${e(giftCodeCode)}", query = query, reason = reason)
    /** Redeem Gift Code — `POST /entitlements/gift-codes/{gift_code.code}/redeem` (resources_entitlement) */
    suspend fun redeemGiftCode(giftCodeCode: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/entitlements/gift-codes/${e(giftCodeCode)}/redeem", body = body, query = query, reason = reason)
    /** List User Gift Codes — `GET /users/@me/entitlements/gift-codes` (resources_entitlement) */
    suspend fun listUserGiftCodes(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/entitlements/gift-codes", query = query, reason = reason)
    /** Create User Gift Code — `POST /users/@me/entitlements/gift-codes` (resources_entitlement) */
    suspend fun createUserGiftCode(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/entitlements/gift-codes", body = body, query = query, reason = reason)
    /** Revoke User Gift Code — `DELETE /users/@me/entitlements/gift-codes/{gift_code.code}` (resources_entitlement) */
    suspend fun revokeUserGiftCode(giftCodeCode: String, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/@me/entitlements/gift-codes/${e(giftCodeCode)}", query = query, body = body, reason = reason)
    /** List Application Gift Code Batches — `GET /applications/{application.id}/gift-code-batches` (resources_entitlement) */
    suspend fun listApplicationGiftCodeBatches(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/gift-code-batches", query = query, reason = reason)
    /** Create Application Gift Code Batch — `POST /applications/{application.id}/gift-code-batches` (resources_entitlement) */
    suspend fun createApplicationGiftCodeBatch(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/gift-code-batches", body = body, query = query, reason = reason)
    /** Get Application Gift Code Batch — `GET /applications/{application.id}/gift-code-batches/{gift_code_batch.id}` (resources_entitlement) */
    suspend fun getApplicationGiftCodeBatch(applicationId: Long, giftCodeBatchId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/gift-code-batches/${giftCodeBatchId}", query = query, reason = reason)

    // ===================== resources_family-center =====================
    /** Get Family Center Overview — `GET /family-center/@me` (resources_family-center) */
    suspend fun getFamilyCenterOverview(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/family-center/@me", query = query, reason = reason)
    /** Get Link Code — `GET /family-center/@me/link-code` (resources_family-center) */
    suspend fun getLinkCode(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/family-center/@me/link-code", query = query, reason = reason)
    /** Get Linked Users — `GET /users/@me/linked-users` (resources_family-center) */
    suspend fun getLinkedUsers(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/linked-users", query = query, reason = reason)
    /** Create Linked User Request — `POST /users/@me/linked-users` (resources_family-center) */
    suspend fun createLinkedUserRequest(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/linked-users", body = body, query = query, reason = reason)
    /** Modify Linked User — `PATCH /users/@me/linked-users` (resources_family-center) */
    suspend fun modifyLinkedUser(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/linked-users", body = body, query = query, reason = reason)
    /** Remove Linked User — `DELETE /users/@me/linked-users` (resources_family-center) */
    suspend fun removeLinkedUser(query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/@me/linked-users", query = query, body = body, reason = reason)

    // ===================== resources_game-invite =====================
    /** Create Game Invite — `POST /game-invite/@me` (resources_game-invite) */
    suspend fun createGameInvite(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/game-invite/@me", body = body, query = query, reason = reason)
    /** Delete Game Invite — `DELETE /game-invite/@me/{game_invite.invite_id}` (resources_game-invite) */
    suspend fun deleteGameInvite(gameInviteInviteId: String, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/game-invite/@me/${e(gameInviteInviteId)}", query = query, body = body, reason = reason)
    /** Delete Game Invites — `DELETE /game-invite/@me` (resources_game-invite) */
    suspend fun deleteGameInvites(query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/game-invite/@me", query = query, body = body, reason = reason)

    // ===================== resources_game =====================
    /** List Application Game Claims — `GET /applications/{application.id}/game-claims` (resources_game) */
    suspend fun listApplicationGameClaims(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/game-claims", query = query, reason = reason)
    /** Get Application Game Claim — `GET /applications/{application.id}/game-claims/{game_claim.id}` (resources_game) */
    suspend fun getApplicationGameClaim(applicationId: Long, gameClaimId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/game-claims/${gameClaimId}", query = query, reason = reason)
    /** Create Application Game Claim — `PUT /applications/{application.id}/game-claims/{game.id}` (resources_game) */
    suspend fun createApplicationGameClaim(applicationId: Long, gameId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/applications/${applicationId}/game-claims/${gameId}", body = body, query = query, reason = reason)
    /** Modify Application Game Claim — `PATCH /applications/{application.id}/game-claims/{game_claim.id}` (resources_game) */
    suspend fun modifyApplicationGameClaim(applicationId: Long, gameClaimId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/applications/${applicationId}/game-claims/${gameClaimId}", body = body, query = query, reason = reason)
    /** Delete Application Game Claim — `DELETE /applications/{application.id}/game-claims/{game_claim.id}` (resources_game) */
    suspend fun deleteApplicationGameClaim(applicationId: Long, gameClaimId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/applications/${applicationId}/game-claims/${gameClaimId}", query = query, body = body, reason = reason)
    /** List Detectable Non Game Applications — `GET /applications/non-games/detectable` (resources_game) */
    suspend fun listDetectableNonGameApplications(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/non-games/detectable", query = query, reason = reason)
    /** List Detectable Games — `GET /games/detectable` (resources_game) */
    suspend fun listDetectableGames(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/games/detectable", query = query, reason = reason)
    /** List Detectable Game Exclusions — `GET /games/detectable/exclusions` (resources_game) */
    suspend fun listDetectableGameExclusions(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/games/detectable/exclusions", query = query, reason = reason)
    /** List Games — `GET /games` (resources_game) */
    suspend fun listGames(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/games", query = query, reason = reason)
    /** Get Game — `GET /games/{game.id}` (resources_game) */
    suspend fun getGame(gameId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/games/${gameId}", query = query, reason = reason)
    /** List Game Announcements — `GET /games/{game.id}/announcements` (resources_game) */
    suspend fun listGameAnnouncements(gameId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/games/${gameId}/announcements", query = query, reason = reason)

    // ===================== resources_guild-analytics =====================
    /** List Guild Growth Activation Overview — `GET /guilds/{guild.id}/analytics/growth-activation/overview` (resources_guild-analytics) */
    suspend fun listGuildGrowthActivationOverview(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/growth-activation/overview", query = query, reason = reason)
    /** List Guild Growth Activation Joins — `GET /guilds/{guild.id}/analytics/growth-activation/joins` (resources_guild-analytics) */
    suspend fun listGuildGrowthActivationJoins(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/growth-activation/joins", query = query, reason = reason)
    /** List Guild Growth Activation Joins by Invite — `GET /guilds/{guild.id}/analytics/growth-activation/joins-by-invite-link` (resources_guild-analytics) */
    suspend fun listGuildGrowthActivationJoinsByInvite(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/growth-activation/joins-by-invite-link", query = query, reason = reason)
    /** List Guild Growth Activation Joins by Referrer — `GET /guilds/{guild.id}/analytics/growth-activation/joins-by-referrer` (resources_guild-analytics) */
    suspend fun listGuildGrowthActivationJoinsByReferrer(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/growth-activation/joins-by-referrer", query = query, reason = reason)
    /** List Guild Growth Activation Joins by Sources — `GET /guilds/{guild.id}/analytics/growth-activation/joins-by-source` (resources_guild-analytics) */
    suspend fun listGuildGrowthActivationJoinsBySources(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/growth-activation/joins-by-source", query = query, reason = reason)
    /** List Guild Growth Activation Leavers — `GET /guilds/{guild.id}/analytics/growth-activation/leavers` (resources_guild-analytics) */
    suspend fun listGuildGrowthActivationLeavers(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/growth-activation/leavers", query = query, reason = reason)
    /** List Guild Growth Activation Percentages — `GET /guilds/{guild.id}/analytics/growth-activation/activation` (resources_guild-analytics) */
    suspend fun listGuildGrowthActivationPercentages(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/growth-activation/activation", query = query, reason = reason)
    /** List Guild Growth Activation Retention — `GET /guilds/{guild.id}/analytics/growth-activation/retention` (resources_guild-analytics) */
    suspend fun listGuildGrowthActivationRetention(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/growth-activation/retention", query = query, reason = reason)
    /** List Guild Growth Activation Membership — `GET /guilds/{guild.id}/analytics/growth-activation/membership` (resources_guild-analytics) */
    suspend fun listGuildGrowthActivationMembership(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/growth-activation/membership", query = query, reason = reason)
    /** List Guild Engagement Base — `GET /guilds/{guild.id}/analytics/engagement/base` (resources_guild-analytics) */
    suspend fun listGuildEngagementBase(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/engagement/base", query = query, reason = reason)
    /** List Guild Engagement Overview — `GET /guilds/{guild.id}/analytics/engagement/overview` (resources_guild-analytics) */
    suspend fun listGuildEngagementOverview(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/engagement/overview", query = query, reason = reason)
    /** List Guild Engagement Muters — `GET /guilds/{guild.id}/analytics/engagement/muters` (resources_guild-analytics) */
    suspend fun listGuildEngagementMuters(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/engagement/muters", query = query, reason = reason)
    /** List Guild Engagement Pruneable Members — `GET /guilds/{guild.id}/analytics/engagement/pruneable-members` (resources_guild-analytics) */
    suspend fun listGuildEngagementPruneableMembers(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/engagement/pruneable-members", query = query, reason = reason)
    /** List Guild Engagement Text Channels — `GET /guilds/{guild.id}/analytics/engagement/text-channels` (resources_guild-analytics) */
    suspend fun listGuildEngagementTextChannels(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/engagement/text-channels", query = query, reason = reason)
    /** List Guild Engagement Voice Channels — `GET /guilds/{guild.id}/analytics/engagement/voice-channels` (resources_guild-analytics) */
    suspend fun listGuildEngagementVoiceChannels(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/engagement/voice-channels", query = query, reason = reason)
    /** List Guild Audience New Members by Discord Tenure — `GET /guilds/{guild.id}/analytics/audience/new-members-by-discord-tenure` (resources_guild-analytics) */
    suspend fun listGuildAudienceNewMembersByDiscordTenure(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/audience/new-members-by-discord-tenure", query = query, reason = reason)
    /** List Guild Audience Participators by Guild Tenure — `GET /guilds/{guild.id}/analytics/audience/participators-by-guild-tenure` (resources_guild-analytics) */
    suspend fun listGuildAudienceParticipatorsByGuildTenure(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/audience/participators-by-guild-tenure", query = query, reason = reason)
    /** List Guild Audience Participators by Platform — `GET /guilds/{guild.id}/analytics/audience/participators-by-platform` (resources_guild-analytics) */
    suspend fun listGuildAudienceParticipatorsByPlatform(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/audience/participators-by-platform", query = query, reason = reason)
    /** List Guild Audience Participators by Registration Country — `GET /guilds/{guild.id}/analytics/audience/participators-by-reg-country` (resources_guild-analytics) */
    suspend fun listGuildAudienceParticipatorsByRegistrationCountry(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/audience/participators-by-reg-country", query = query, reason = reason)
    /** List Guild Channel Following Overview — `GET /guilds/{guild.id}/analytics/channel-following/overview` (resources_guild-analytics) */
    suspend fun listGuildChannelFollowingOverview(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/channel-following/overview", query = query, reason = reason)
    /** List Guild Channel Following by Channel — `GET /guilds/{guild.id}/analytics/channel-following/announcements-by-channel` (resources_guild-analytics) */
    suspend fun listGuildChannelFollowingByChannel(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/channel-following/announcements-by-channel", query = query, reason = reason)
    /** List Guild Channel Following Reach — `GET /guilds/{guild.id}/analytics/channel-following/reach` (resources_guild-analytics) */
    suspend fun listGuildChannelFollowingReach(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/channel-following/reach", query = query, reason = reason)
    /** List Guild Channel Following Guild Size — `GET /guilds/{guild.id}/analytics/channel-following/following-guild-size` (resources_guild-analytics) */
    suspend fun listGuildChannelFollowingGuildSize(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/channel-following/following-guild-size", query = query, reason = reason)
    /** List Guild Channel Following Guild Size by Channel — `GET /guilds/{guild.id}/analytics/channel-following/following-guild-size-by-channel` (resources_guild-analytics) */
    suspend fun listGuildChannelFollowingGuildSizeByChannel(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/channel-following/following-guild-size-by-channel", query = query, reason = reason)
    /** List Guild Welcome Screen Funnel — `GET /guilds/{guild.id}/analytics/welcome-screen/funnel` (resources_guild-analytics) */
    suspend fun listGuildWelcomeScreenFunnel(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/welcome-screen/funnel", query = query, reason = reason)
    /** List Guild Welcome Screen Users — `GET /guilds/{guild.id}/analytics/welcome-screen/users` (resources_guild-analytics) */
    suspend fun listGuildWelcomeScreenUsers(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/analytics/welcome-screen/users", query = query, reason = reason)

    // ===================== resources_guild-scheduled-event =====================
    /** Get Guild Scheduled Event — `GET /guilds/{guild.id}/scheduled-events/{guild_scheduled_event.id}` (resources_guild-scheduled-event) */
    suspend fun getGuildScheduledEvent(guildId: Long, guildScheduledEventId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/scheduled-events/${guildScheduledEventId}", query = query, reason = reason)
    /** Create Guild Scheduled Event Exception — `POST /guilds/{guild.id}/scheduled-events/{guild_scheduled_event.id}/exceptions` (resources_guild-scheduled-event) */
    suspend fun createGuildScheduledEventException(guildId: Long, guildScheduledEventId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/scheduled-events/${guildScheduledEventId}/exceptions", body = body, query = query, reason = reason)
    /** Modify Guild Scheduled Event Exception — `PATCH /guilds/{guild.id}/scheduled-events/{guild_scheduled_event.id}/exceptions/{guild_scheduled_event_exception.id}` (resources_guild-scheduled-event) */
    suspend fun modifyGuildScheduledEventException(guildId: Long, guildScheduledEventId: Long, guildScheduledEventExceptionId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/scheduled-events/${guildScheduledEventId}/exceptions/${guildScheduledEventExceptionId}", body = body, query = query, reason = reason)
    /** Delete Guild Scheduled Event Exception — `DELETE /guilds/{guild.id}/scheduled-events/{guild_scheduled_event.id}/exceptions/{guild_scheduled_event_exception.id}` (resources_guild-scheduled-event) */
    suspend fun deleteGuildScheduledEventException(guildId: Long, guildScheduledEventId: Long, guildScheduledEventExceptionId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/guilds/${guildId}/scheduled-events/${guildScheduledEventId}/exceptions/${guildScheduledEventExceptionId}", query = query, body = body, reason = reason)
    /** Get Guild Scheduled Event User Count — `GET /guilds/{guild.id}/scheduled-events/{guild_scheduled_event.id}/users/counts` (resources_guild-scheduled-event) */
    suspend fun getGuildScheduledEventUserCount(guildId: Long, guildScheduledEventId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/scheduled-events/${guildScheduledEventId}/users/counts", query = query, reason = reason)
    /** Create Guild Scheduled Event User — `PUT /guilds/{guild.id}/scheduled-events/{guild_scheduled_event.id}/users/@me` (resources_guild-scheduled-event) */
    suspend fun createGuildScheduledEventUser(guildId: Long, guildScheduledEventId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/scheduled-events/${guildScheduledEventId}/users/@me", body = body, query = query, reason = reason)
    /** List Guild Scheduled Event Exception Users — `GET /guilds/{guild.id}/scheduled-events/{guild_scheduled_event.id}/{guild_scheduled_event_exception.id}/users` (resources_guild-scheduled-event) */
    suspend fun listGuildScheduledEventExceptionUsers(guildId: Long, guildScheduledEventId: Long, guildScheduledEventExceptionId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/scheduled-events/${guildScheduledEventId}/${guildScheduledEventExceptionId}/users", query = query, reason = reason)
    /** Create Guild Scheduled Event Exception User — `PUT /guilds/{guild.id}/scheduled-events/{guild_scheduled_event.id}/{guild_scheduled_event_exception.id}/users/@me` (resources_guild-scheduled-event) */
    suspend fun createGuildScheduledEventExceptionUser(guildId: Long, guildScheduledEventId: Long, guildScheduledEventExceptionId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/scheduled-events/${guildScheduledEventId}/${guildScheduledEventExceptionId}/users/@me", body = body, query = query, reason = reason)
    /** Delete Guild Scheduled Event Exception User — `DELETE /guilds/{guild.id}/scheduled-events/{guild_scheduled_event.id}/{guild_scheduled_event_exception.id}/users/@me` (resources_guild-scheduled-event) */
    suspend fun deleteGuildScheduledEventExceptionUser(guildId: Long, guildScheduledEventId: Long, guildScheduledEventExceptionId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/guilds/${guildId}/scheduled-events/${guildScheduledEventId}/${guildScheduledEventExceptionId}/users/@me", query = query, body = body, reason = reason)

    // ===================== resources_guild-template =====================
    /** Sync Guild Template — `PUT /guilds/{guild.id}/templates/{template.code}` (resources_guild-template) */
    suspend fun syncGuildTemplate(guildId: Long, templateCode: String, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/templates/${e(templateCode)}", body = body, query = query, reason = reason)
    /** Modify Guild Template — `PATCH /guilds/{guild.id}/templates/{template.code}` (resources_guild-template) */
    suspend fun modifyGuildTemplate(guildId: Long, templateCode: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/templates/${e(templateCode)}", body = body, query = query, reason = reason)
    /** Delete Guild Template — `DELETE /guilds/{guild.id}/templates/{template.code}` (resources_guild-template) */
    suspend fun deleteGuildTemplate(guildId: Long, templateCode: String, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/guilds/${guildId}/templates/${e(templateCode)}", query = query, body = body, reason = reason)

    // ===================== resources_guild =====================
    /** List User Guilds — `GET /users/@me/guilds` (resources_guild) */
    suspend fun listUserGuilds(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/guilds", query = query, reason = reason)
    /** List Join Request Guilds — `GET /users/@me/join-request-guilds` (resources_guild) */
    suspend fun listJoinRequestGuilds(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/join-request-guilds", query = query, reason = reason)
    /** Get Guild Basic — `GET /guilds/{guild.id}/basic` (resources_guild) */
    suspend fun getGuildBasic(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/basic", query = query, reason = reason)
    /** Modify Guild MFA Level — `POST /guilds/{guild.id}/mfa` (resources_guild) */
    suspend fun modifyGuildMFALevel(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/mfa", body = body, query = query, reason = reason)
    /** Get Guild Ownership Transfer Code — `PUT /guilds/{guild.id}/pincode` (resources_guild) */
    suspend fun getGuildOwnershipTransferCode(guildId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/pincode", body = body, query = query, reason = reason)
    /** List Guild Members — `GET /guilds/{guild.id}/members` (resources_guild) */
    suspend fun listGuildMembers(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/members", query = query, reason = reason)
    /** Search Guild Members — `POST /guilds/{guild.id}/members-search` (resources_guild) */
    suspend fun searchGuildMembers(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/members-search", body = body, query = query, reason = reason)
    /** List Guild Members Supplemental — `POST /guilds/{guild.id}/members/supplemental` (resources_guild) */
    suspend fun listGuildMembersSupplemental(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/members/supplemental", body = body, query = query, reason = reason)
    /** List Guild Members With Unusual DM Activity — `GET /guilds/{guild.id}/members/unusual-dm-activity` (resources_guild) */
    suspend fun listGuildMembersWithUnusualDMActivity(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/members/unusual-dm-activity", query = query, reason = reason)
    /** Get Current Guild Member — `GET /users/@me/guilds/{guild.id}/member` (resources_guild) */
    suspend fun getCurrentGuildMember(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/guilds/${guildId}/member", query = query, reason = reason)
    /** Add Guild Member — `PUT /guilds/{guild.id}/members/{user.id}` (resources_guild) */
    suspend fun addGuildMember(guildId: Long, userId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/members/${userId}", body = body, query = query, reason = reason)
    /** Modify Current Guild Member Nick — `PATCH /guilds/{guild.id}/members/@me/nick` (resources_guild) */
    suspend fun modifyCurrentGuildMemberNick(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/members/@me/nick", body = body, query = query, reason = reason)
    /** Acknowledge DM Settings Upsell Modal — `POST /users/@me/guilds/{guild.id}/member/ack-dm-upsell-settings` (resources_guild) */
    suspend fun acknowledgeDMSettingsUpsellModal(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/guilds/${guildId}/member/ack-dm-upsell-settings", body = body, query = query, reason = reason)
    /** Search Guild Bans — `GET /guilds/{guild.id}/bans/search` (resources_guild) */
    suspend fun searchGuildBans(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/bans/search", query = query, reason = reason)
    /** Get Guild Ban — `GET /guilds/{guild.id}/bans/{user.id}` (resources_guild) */
    suspend fun getGuildBan(guildId: Long, userId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/bans/${userId}", query = query, reason = reason)
    /** Bulk Guild Ban — `POST /guilds/{guild.id}/bulk-ban` (resources_guild) */
    suspend fun bulkGuildBan(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/bulk-ban", body = body, query = query, reason = reason)
    /** Bulk Guild Ban V2 — `POST /guilds/{guild.id}/bulk-ban/v2` (resources_guild) */
    suspend fun bulkGuildBanV2(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/bulk-ban/v2", body = body, query = query, reason = reason)
    /** Get Guild Role — `GET /guilds/{guild.id}/roles/{role.id}` (resources_guild) */
    suspend fun getGuildRole(guildId: Long, roleId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/roles/${roleId}", query = query, reason = reason)
    /** List Guild Role Members — `GET /guilds/{guild.id}/roles/{role.id}/member-ids` (resources_guild) */
    suspend fun listGuildRoleMembers(guildId: Long, roleId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/roles/${roleId}/member-ids", query = query, reason = reason)
    /** Add Guild Role Members — `PATCH /guilds/{guild.id}/roles/{role.id}/members` (resources_guild) */
    suspend fun addGuildRoleMembers(guildId: Long, roleId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/roles/${roleId}/members", body = body, query = query, reason = reason)
    /** List Guild Role Connections Configurations — `GET /guilds/{guild.id}/roles/connections-configurations` (resources_guild) */
    suspend fun listGuildRoleConnectionsConfigurations(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/roles/connections-configurations", query = query, reason = reason)
    /** Get Guild Role Connection Configuration — `GET /guilds/{guild.id}/roles/{role.id}/connections/configuration` (resources_guild) */
    suspend fun getGuildRoleConnectionConfiguration(guildId: Long, roleId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/roles/${roleId}/connections/configuration", query = query, reason = reason)
    /** Modify Guild Role Connection Configuration — `PUT /guilds/{guild.id}/roles/{role.id}/connections/configuration` (resources_guild) */
    suspend fun modifyGuildRoleConnectionConfiguration(guildId: Long, roleId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/roles/${roleId}/connections/configuration", body = body, query = query, reason = reason)
    /** Get Guild Role Connection Eligibility — `GET /guilds/{guild.id}/roles/{role.id}/connections/eligibility` (resources_guild) */
    suspend fun getGuildRoleConnectionEligibility(guildId: Long, roleId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/roles/${roleId}/connections/eligibility", query = query, reason = reason)
    /** Assign Guild Role Connection — `PUT /guilds/{guild.id}/roles/{role.id}/connections/assign` (resources_guild) */
    suspend fun assignGuildRoleConnection(guildId: Long, roleId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/roles/${roleId}/connections/assign", body = body, query = query, reason = reason)
    /** Unassign Guild Role Connection — `POST /guilds/{guild.id}/roles/{role.id}/connections/unassign` (resources_guild) */
    suspend fun unassignGuildRoleConnection(guildId: Long, roleId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/roles/${roleId}/connections/unassign", body = body, query = query, reason = reason)
    /** Modify Guild Role Positions — `PATCH /guilds/{guild.id}/roles` (resources_guild) */
    suspend fun modifyGuildRolePositions(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/roles", body = body, query = query, reason = reason)
    /** Get Guild Widget Settings — `GET /guilds/{guild.id}/widget` (resources_guild) */
    suspend fun getGuildWidgetSettings(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/widget", query = query, reason = reason)
    /** Modify Guild Widget — `PATCH /guilds/{guild.id}/widget` (resources_guild) */
    suspend fun modifyGuildWidget(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/widget", body = body, query = query, reason = reason)
    /** Get Guild Widget — `GET /guilds/{guild.id}/widget.json` (resources_guild) */
    suspend fun getGuildWidget(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/widget.json", query = query, reason = reason)
    /** Get Guild Widget Image — `GET /guilds/{guild.id}/widget.png` (resources_guild) */
    suspend fun getGuildWidgetImage(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/widget.png", query = query, reason = reason)
    /** Modify Guild Vanity Invite — `PATCH /guilds/{guild.id}/vanity-url` (resources_guild) */
    suspend fun modifyGuildVanityInvite(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/vanity-url", body = body, query = query, reason = reason)
    /** Modify Guild Member Verification — `PATCH /guilds/{guild.id}/member-verification` (resources_guild) */
    suspend fun modifyGuildMemberVerification(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/member-verification", body = body, query = query, reason = reason)
    /** List Guild Join Requests — `GET /guilds/{guild.id}/requests` (resources_guild) */
    suspend fun listGuildJoinRequests(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/requests", query = query, reason = reason)
    /** Get Guild Join Request — `GET /join-requests/{guild_join_request.id}` (resources_guild) */
    suspend fun getGuildJoinRequest(guildJoinRequestId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/join-requests/${guildJoinRequestId}", query = query, reason = reason)
    /** Get Current User Guild Join Request — `GET /guilds/{guild.id}/requests/@me` (resources_guild) */
    suspend fun getCurrentUserGuildJoinRequest(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/requests/@me", query = query, reason = reason)
    /** Get Guild Join Request Cooldown — `GET /guilds/{guild.id}/requests/@me/cooldown` (resources_guild) */
    suspend fun getGuildJoinRequestCooldown(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/requests/@me/cooldown", query = query, reason = reason)
    /** Reset Guild Join Request — `POST /guilds/{guild.id}/requests/@me` (resources_guild) */
    suspend fun resetGuildJoinRequest(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/requests/@me", body = body, query = query, reason = reason)
    /** Acknowledge Guild Join Request — `POST /guilds/{guild.id}/requests/{guild_join_request.id}/ack` (resources_guild) */
    suspend fun acknowledgeGuildJoinRequest(guildId: Long, guildJoinRequestId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/requests/${guildJoinRequestId}/ack", body = body, query = query, reason = reason)
    /** Delete Guild Join Request — `DELETE /guilds/{guild.id}/requests/@me` (resources_guild) */
    suspend fun deleteGuildJoinRequest(guildId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/guilds/${guildId}/requests/@me", query = query, body = body, reason = reason)
    /** Create Guild Join Request Interview — `POST /join-requests/{guild_join_request.id}/interview` (resources_guild) */
    suspend fun createGuildJoinRequestInterview(guildJoinRequestId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/join-requests/${guildJoinRequestId}/interview", body = body, query = query, reason = reason)
    /** Action Guild Join Request — `PATCH /guilds/{guild.id}/requests/{guild_join_request.id}` (resources_guild) */
    suspend fun actionGuildJoinRequest(guildId: Long, guildJoinRequestId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/requests/${guildJoinRequestId}", body = body, query = query, reason = reason)
    /** Action Guild Join Request by ID — `PATCH /guilds/{guild.id}/requests/id/{guild_join_request.id}` (resources_guild) */
    suspend fun actionGuildJoinRequestByID(guildId: Long, guildJoinRequestId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/requests/id/${guildJoinRequestId}", body = body, query = query, reason = reason)
    /** Bulk Action Guild Join Requests — `PATCH /guilds/{guild.id}/requests` (resources_guild) */
    suspend fun bulkActionGuildJoinRequests(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/requests", body = body, query = query, reason = reason)
    /** List User Guild Join Requests — `GET /guilds/{guild.id}/requests/users/{user.id}` (resources_guild) */
    suspend fun listUserGuildJoinRequests(guildId: Long, userId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/requests/users/${userId}", query = query, reason = reason)
    /** Modify Guild Welcome Screen — `PATCH /guilds/{guild.id}/welcome-screen` (resources_guild) */
    suspend fun modifyGuildWelcomeScreen(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/welcome-screen", body = body, query = query, reason = reason)
    /** Modify Guild Onboarding — `PUT /guilds/{guild.id}/onboarding` (resources_guild) */
    suspend fun modifyGuildOnboarding(guildId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/onboarding", body = body, query = query, reason = reason)
    /** List Guild Onboarding Allowed Applications — `GET /guilds/{guild.id}/onboarding/allowed-applications` (resources_guild) */
    suspend fun listGuildOnboardingAllowedApplications(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/onboarding/allowed-applications", query = query, reason = reason)
    /** Create Guild Onboarding Responses — `POST /guilds/{guild.id}/onboarding-responses` (resources_guild) */
    suspend fun createGuildOnboardingResponses(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/onboarding-responses", body = body, query = query, reason = reason)
    /** Get Guild New Member Welcome — `GET /guilds/{guild.id}/new-member-welcome` (resources_guild) */
    suspend fun getGuildNewMemberWelcome(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/new-member-welcome", query = query, reason = reason)
    /** Modify Guild New Member Welcome — `PUT /guilds/{guild.id}/new-member-welcome` (resources_guild) */
    suspend fun modifyGuildNewMemberWelcome(guildId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/new-member-welcome", body = body, query = query, reason = reason)
    /** Modify Guild New Member Action — `PATCH /guilds/{guild.id}/new-member-actions/{channel.id}` (resources_guild) */
    suspend fun modifyGuildNewMemberAction(guildId: Long, channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/new-member-actions/${channelId}", body = body, query = query, reason = reason)
    /** Modify Guild Resource Channel — `PUT /guilds/{guild.id}/resource-channels/{channel.id}` (resources_guild) */
    suspend fun modifyGuildResourceChannel(guildId: Long, channelId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/resource-channels/${channelId}", body = body, query = query, reason = reason)
    /** Get Guild New Member Actions — `GET /guilds/{guild.id}/new-member-actions` (resources_guild) */
    suspend fun getGuildNewMemberActions(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/new-member-actions", query = query, reason = reason)
    /** Complete Guild New Member Action — `POST /guilds/{guild.id}/new-member-action/{channel.id}` (resources_guild) */
    suspend fun completeGuildNewMemberAction(guildId: Long, channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/new-member-action/${channelId}", body = body, query = query, reason = reason)
    /** List Guild Top Games — `GET /guilds/{guild.id}/top-games` (resources_guild) */
    suspend fun listGuildTopGames(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/top-games", query = query, reason = reason)
    /** List Premium Guild Subscriptions — `GET /guilds/{guild.id}/premium/subscriptions` (resources_guild) */
    suspend fun listPremiumGuildSubscriptions(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/premium/subscriptions", query = query, reason = reason)
    /** Create Premium Guild Subscriptions — `PUT /guilds/{guild.id}/premium/subscriptions` (resources_guild) */
    suspend fun createPremiumGuildSubscriptions(guildId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/guilds/${guildId}/premium/subscriptions", body = body, query = query, reason = reason)
    /** Delete Premium Guild Subscription — `DELETE /guilds/{guild.id}/premium/subscriptions/{premium_guild_subscription.id}` (resources_guild) */
    suspend fun deletePremiumGuildSubscription(guildId: Long, premiumGuildSubscriptionId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/guilds/${guildId}/premium/subscriptions/${premiumGuildSubscriptionId}", query = query, body = body, reason = reason)
    /** List Guild Powerups — `GET /guilds/{guild.id}/powerups` (resources_guild) */
    suspend fun listGuildPowerups(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/powerups", query = query, reason = reason)
    /** Add Guild Powerup — `POST /guilds/{guild.id}/skus/{sku.id}` (resources_guild) */
    suspend fun addGuildPowerup(guildId: Long, skuId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/skus/${skuId}", body = body, query = query, reason = reason)
    /** Modify Guild Powerup — `PATCH /guilds/{guild.id}/entitlements/{entitlement.id}` (resources_guild) */
    suspend fun modifyGuildPowerup(guildId: Long, entitlementId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/entitlements/${entitlementId}", body = body, query = query, reason = reason)
    /** Remove Guild Powerup — `DELETE /guilds/{guild.id}/skus/{sku.id}` (resources_guild) */
    suspend fun removeGuildPowerup(guildId: Long, skuId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/guilds/${guildId}/skus/${skuId}", query = query, body = body, reason = reason)
    /** List Guild Game Servers — `GET /guilds/{guild.id}/game-servers` (resources_guild) */
    suspend fun listGuildGameServers(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/game-servers", query = query, reason = reason)
    /** List Guild Game Server Regions — `GET /guilds/{guild.id}/game-server-regions` (resources_guild) */
    suspend fun listGuildGameServerRegions(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/game-server-regions", query = query, reason = reason)
    /** Wake Guild Game Server — `POST /guilds/{guild.id}/game-servers/{game_server.id}/wake` (resources_guild) */
    suspend fun wakeGuildGameServer(guildId: Long, gameServerId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/game-servers/${gameServerId}/wake", body = body, query = query, reason = reason)
    /** Get Admin Community Eligibility — `GET /guilds/{guild.id}/admin-server-eligibility` (resources_guild) */
    suspend fun getAdminCommunityEligibility(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/admin-server-eligibility", query = query, reason = reason)
    /** Join Admin Community — `POST /guilds/{guild.id}/join-admin-server` (resources_guild) */
    suspend fun joinAdminCommunity(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/join-admin-server", body = body, query = query, reason = reason)
    /** Migrate Pin Permission — `POST /guilds/{guild.id}/migrate-pin-permission` (resources_guild) */
    suspend fun migratePinPermission(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/migrate-pin-permission", body = body, query = query, reason = reason)
    /** Migrate Bypass Slowmode Permission — `POST /guilds/{guild.id}/migrate-bypass-slowmode-permission` (resources_guild) */
    suspend fun migrateBypassSlowmodePermission(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/migrate-bypass-slowmode-permission", body = body, query = query, reason = reason)
    /** Query Student Hubs — `POST /guilds/automations/email-domain-lookup` (resources_guild) */
    suspend fun queryStudentHubs(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/automations/email-domain-lookup", body = body, query = query, reason = reason)
    /** Join Student Hub — `POST /guilds/automations/email-domain-lookup/verify-code` (resources_guild) */
    suspend fun joinStudentHub(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/automations/email-domain-lookup/verify-code", body = body, query = query, reason = reason)
    /** Join Student Hub Waitlist — `POST /hub-waitlist/signup` (resources_guild) */
    suspend fun joinStudentHubWaitlist(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/hub-waitlist/signup", body = body, query = query, reason = reason)
    /** Get Guild Role Subscriptions Settings — `GET /guilds/{guild.id}/role-subscriptions/settings` (resources_guild) */
    suspend fun getGuildRoleSubscriptionsSettings(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/role-subscriptions/settings", query = query, reason = reason)
    /** Modify Guild Role Subscriptions Settings — `PATCH /guilds/{guild.id}/role-subscriptions/settings` (resources_guild) */
    suspend fun modifyGuildRoleSubscriptionsSettings(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/role-subscriptions/settings", body = body, query = query, reason = reason)
    /** Create Guild Role Subscription Group Listing — `POST /guilds/{guild.id}/role-subscriptions/group-listings` (resources_guild) */
    suspend fun createGuildRoleSubscriptionGroupListing(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/role-subscriptions/group-listings", body = body, query = query, reason = reason)
    /** Get Guild Role Subscription Group Listing — `GET /guilds/{guild.id}/role-subscriptions/group-listings/{subscription_group_listing.id}` (resources_guild) */
    suspend fun getGuildRoleSubscriptionGroupListing(guildId: Long, subscriptionGroupListingId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/role-subscriptions/group-listings/${subscriptionGroupListingId}", query = query, reason = reason)
    /** List Guild Role Subscription Group Listings — `GET /guilds/{guild.id}/role-subscriptions/group-listings` (resources_guild) */
    suspend fun listGuildRoleSubscriptionGroupListings(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/role-subscriptions/group-listings", query = query, reason = reason)
    /** Modify Guild Role Subscription Group Listing — `PATCH /guilds/{guild.id}/role-subscriptions/group-listings/{subscription_group_listing.id}` (resources_guild) */
    suspend fun modifyGuildRoleSubscriptionGroupListing(guildId: Long, subscriptionGroupListingId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/role-subscriptions/group-listings/${subscriptionGroupListingId}", body = body, query = query, reason = reason)
    /** Delete Guild Role Subscription Group Listing — `DELETE /guilds/{guild.id}/role-subscriptions/group-listings/{subscription_group_listing.id}` (resources_guild) */
    suspend fun deleteGuildRoleSubscriptionGroupListing(guildId: Long, subscriptionGroupListingId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/guilds/${guildId}/role-subscriptions/group-listings/${subscriptionGroupListingId}", query = query, body = body, reason = reason)
    /** Create Guild Role Subscription Listing — `POST /guilds/{guild.id}/role-subscriptions/group-listings/{subscription_group_listing.id}/subscription-listings` (resources_guild) */
    suspend fun createGuildRoleSubscriptionListing(guildId: Long, subscriptionGroupListingId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/role-subscriptions/group-listings/${subscriptionGroupListingId}/subscription-listings", body = body, query = query, reason = reason)
    /** Modify Guild Role Subscription Listing — `PATCH /guilds/{guild.id}/role-subscriptions/group-listings/{subscription_group_listing.id}/subscription-listings/{subscription_listing.id}` (resources_guild) */
    suspend fun modifyGuildRoleSubscriptionListing(guildId: Long, subscriptionGroupListingId: Long, subscriptionListingId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/role-subscriptions/group-listings/${subscriptionGroupListingId}/subscription-listings/${subscriptionListingId}", body = body, query = query, reason = reason)
    /** Delete Guild Role Subscription Listing — `DELETE /guilds/{guild.id}/role-subscriptions/group-listings/{subscription_group_listing.id}/subscription-listings/{subscription_listing.id}` (resources_guild) */
    suspend fun deleteGuildRoleSubscriptionListing(guildId: Long, subscriptionGroupListingId: Long, subscriptionListingId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/guilds/${guildId}/role-subscriptions/group-listings/${subscriptionGroupListingId}/subscription-listings/${subscriptionListingId}", query = query, body = body, reason = reason)
    /** Archive Guild Role Subscription Listing — `POST /guilds/{guild.id}/role-subscriptions/group-listings/{subscription_group_listing.id}/subscription-listings/{subscription_listing.id}/archive` (resources_guild) */
    suspend fun archiveGuildRoleSubscriptionListing(guildId: Long, subscriptionGroupListingId: Long, subscriptionListingId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/role-subscriptions/group-listings/${subscriptionGroupListingId}/subscription-listings/${subscriptionListingId}/archive", body = body, query = query, reason = reason)
    /** List Guild Role Subscription Trials — `GET /guilds/{guild.id}/role-subscriptions/trials` (resources_guild) */
    suspend fun listGuildRoleSubscriptionTrials(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/role-subscriptions/trials", query = query, reason = reason)
    /** Modify Guild Role Subscription Listing Trial — `PATCH /guilds/{guild.id}/role-subscriptions/subscription-listings/{subscription_listing.id}/trial` (resources_guild) */
    suspend fun modifyGuildRoleSubscriptionListingTrial(guildId: Long, subscriptionListingId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/role-subscriptions/subscription-listings/${subscriptionListingId}/trial", body = body, query = query, reason = reason)
    /** List Guild Role Subscription Listing Templates — `GET /guilds/{guild.id}/role-subscriptions/templates` (resources_guild) */
    suspend fun listGuildRoleSubscriptionListingTemplates(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/role-subscriptions/templates", query = query, reason = reason)
    /** Get Guild Role Subscription Listing Trial Eligibility — `GET /guilds/{guild.id}/role-subscriptions/subscription-listings/{subscription_listing.id}/trial/{subscription_trial.id}/eligibility` (resources_guild) */
    suspend fun getGuildRoleSubscriptionListingTrialEligibility(guildId: Long, subscriptionListingId: Long, subscriptionTrialId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/role-subscriptions/subscription-listings/${subscriptionListingId}/trial/${subscriptionTrialId}/eligibility", query = query, reason = reason)
    /** Get Creator Monetization Eligibility — `GET /guilds/{guild.id}/creator-monetization/requirements` (resources_guild) */
    suspend fun getCreatorMonetizationEligibility(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/creator-monetization/requirements", query = query, reason = reason)
    /** Create Creator Monetization Enable Request — `POST /guilds/{guild.id}/creator-monetization/enable-requests` (resources_guild) */
    suspend fun createCreatorMonetizationEnableRequest(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/creator-monetization/enable-requests", body = body, query = query, reason = reason)
    /** Accept Creator Monetization Enable Request Terms — `POST /guilds/{guild.id}/creator-monetization/enable-requests/{creator_monetization_request.id}/accept-terms` (resources_guild) */
    suspend fun acceptCreatorMonetizationEnableRequestTerms(guildId: Long, creatorMonetizationRequestId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/creator-monetization/enable-requests/${creatorMonetizationRequestId}/accept-terms", body = body, query = query, reason = reason)
    /** Accept Creator Monetization Terms — `POST /guilds/{guild.id}/creator-monetization/accept-terms` (resources_guild) */
    suspend fun acceptCreatorMonetizationTerms(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/creator-monetization/accept-terms", body = body, query = query, reason = reason)
    /** Get Creator Monetization Restrictions — `GET /guilds/{guild.id}/creator-monetization/restrictions` (resources_guild) */
    suspend fun getCreatorMonetizationRestrictions(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/creator-monetization/restrictions", query = query, reason = reason)
    /** Get Creator Monetization Marketing Onboarding — `GET /guilds/{guild.id}/creator-monetization/marketing/onboarding` (resources_guild) */
    suspend fun getCreatorMonetizationMarketingOnboarding(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/creator-monetization/marketing/onboarding", query = query, reason = reason)
    /** Update Creator Monetization Team — `POST /guilds/{guild.id}/creator-monetization/ownership-transfer/onboarding` (resources_guild) */
    suspend fun updateCreatorMonetizationTeam(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/creator-monetization/ownership-transfer/onboarding", body = body, query = query, reason = reason)
    /** Accept Creator Monetization New Terms Demonetized — `POST /guilds/{guild.id}/creator-monetization/accept-new-terms-demonetized` (resources_guild) */
    suspend fun acceptCreatorMonetizationNewTermsDemonetized(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/creator-monetization/accept-new-terms-demonetized", body = body, query = query, reason = reason)
    /** Remove Creator Monetization — `POST /guilds/{guild.id}/creator-monetization/remove-monetization` (resources_guild) */
    suspend fun removeCreatorMonetization(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/creator-monetization/remove-monetization", body = body, query = query, reason = reason)
    /** Create Guild Product Listing — `POST /guilds/{guild.id}/products` (resources_guild) */
    suspend fun createGuildProductListing(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/products", body = body, query = query, reason = reason)
    /** List Guild Product Listings — `GET /guilds/{guild.id}/products/listings` (resources_guild) */
    suspend fun listGuildProductListings(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/products/listings", query = query, reason = reason)
    /** Get Guild Product Listing — `GET /guilds/{guild.id}/products/listings/{product_listing.id}` (resources_guild) */
    suspend fun getGuildProductListing(guildId: Long, productListingId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/products/listings/${productListingId}", query = query, reason = reason)
    /** Modify Guild Product Listing — `PATCH /guilds/{guild.id}/products/listings/{product_listing.id}` (resources_guild) */
    suspend fun modifyGuildProductListing(guildId: Long, productListingId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/products/listings/${productListingId}", body = body, query = query, reason = reason)
    /** Delete Guild Product Listing — `DELETE /guilds/{guild.id}/products/listings/{product_listing.id}` (resources_guild) */
    suspend fun deleteGuildProductListing(guildId: Long, productListingId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/guilds/${guildId}/products/listings/${productListingId}", query = query, body = body, reason = reason)
    /** Get Guild Product Listing Attachment URL — `POST /guilds/{guild.id}/products/listings/{product_listing.id}/attachments/{attachment.id}/download` (resources_guild) */
    suspend fun getGuildProductListingAttachmentURL(guildId: Long, productListingId: Long, attachmentId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/products/listings/${productListingId}/attachments/${attachmentId}/download", body = body, query = query, reason = reason)

    // ===================== resources_integration =====================
    /** Create Guild Integration — `POST /guilds/{guild.id}/integrations` (resources_integration) */
    suspend fun createGuildIntegration(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/integrations", body = body, query = query, reason = reason)
    /** Sync Guild Integration — `POST /guilds/{guild.id}/integrations/{integration.id}/sync` (resources_integration) */
    suspend fun syncGuildIntegration(guildId: Long, integrationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/integrations/${integrationId}/sync", body = body, query = query, reason = reason)
    /** Modify Guild Integration — `PATCH /guilds/{guild.id}/integrations/{integration.id}` (resources_integration) */
    suspend fun modifyGuildIntegration(guildId: Long, integrationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/integrations/${integrationId}", body = body, query = query, reason = reason)
    /** Migrate Guild Command Scope — `POST /guilds/{guild.id}/migrate-command-scope` (resources_integration) */
    suspend fun migrateGuildCommandScope(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/migrate-command-scope", body = body, query = query, reason = reason)
    /** Get Guild Integration Application IDs — `GET /users/@me/guilds/integration-application-ids` (resources_integration) */
    suspend fun getGuildIntegrationApplicationIDs(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/guilds/integration-application-ids", query = query, reason = reason)
    /** List Channel Integrations — `GET /channels/{channel.id}/integrations` (resources_integration) */
    suspend fun listChannelIntegrations(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/integrations", query = query, reason = reason)
    /** Delete Channel Integration — `DELETE /channels/{channel.id}/integrations/{integration.id}` (resources_integration) */
    suspend fun deleteChannelIntegration(channelId: Long, integrationId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/channels/${channelId}/integrations/${integrationId}", query = query, body = body, reason = reason)
    /** Join Integration Guild — `POST /integrations/{integration.id}/join` (resources_integration) */
    suspend fun joinIntegrationGuild(integrationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/integrations/${integrationId}/join", body = body, query = query, reason = reason)
    /** List Trending GIF Search Terms — `GET /gifs/trending-search` (resources_integration) */
    suspend fun listTrendingGIFSearchTerms(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/gifs/trending-search", query = query, reason = reason)

    // ===================== resources_invite =====================
    /** List Invite Friend Members — `GET /invites/{invite.code}/friend-members` (resources_invite) */
    suspend fun listInviteFriendMembers(inviteCode: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/invites/${e(inviteCode)}/friend-members", query = query, reason = reason)
    /** List Invite Target Users — `GET /invites/{invite.code}/target-users` (resources_invite) */
    suspend fun listInviteTargetUsers(inviteCode: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/invites/${e(inviteCode)}/target-users", query = query, reason = reason)
    /** Update Invite Target Users — `PUT /invites/{invite.code}/target-users` (resources_invite) */
    suspend fun updateInviteTargetUsers(inviteCode: String, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/invites/${e(inviteCode)}/target-users", body = body, query = query, reason = reason)
    /** Get Invite Target Users Job Status — `GET /invites/{invite.code}/target-users/job-status` (resources_invite) */
    suspend fun getInviteTargetUsersJobStatus(inviteCode: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/invites/${e(inviteCode)}/target-users/job-status", query = query, reason = reason)

    // ===================== resources_lobby =====================
    /** Create Lobby — `POST /lobbies` (resources_lobby) */
    suspend fun createLobby(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/lobbies", body = body, query = query, reason = reason)
    /** Join or Create Lobby — `PUT /lobbies` (resources_lobby) */
    suspend fun joinOrCreateLobby(body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/lobbies", body = body, query = query, reason = reason)
    /** Get Lobby — `GET /lobbies/{lobby.id}` (resources_lobby) */
    suspend fun getLobby(lobbyId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/lobbies/${lobbyId}", query = query, reason = reason)
    /** Modify Lobby — `PATCH /lobbies/{lobby.id}` (resources_lobby) */
    suspend fun modifyLobby(lobbyId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/lobbies/${lobbyId}", body = body, query = query, reason = reason)
    /** Delete Lobby — `DELETE /lobbies/{lobby.id}` (resources_lobby) */
    suspend fun deleteLobby(lobbyId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/lobbies/${lobbyId}", query = query, body = body, reason = reason)
    /** Add Lobby Member — `PUT /lobbies/{lobby.id}/members/{user.id}` (resources_lobby) */
    suspend fun addLobbyMember(lobbyId: Long, userId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/lobbies/${lobbyId}/members/${userId}", body = body, query = query, reason = reason)
    /** Remove Lobby Member — `DELETE /lobbies/{lobby.id}/members/{user.id}` (resources_lobby) */
    suspend fun removeLobbyMember(lobbyId: Long, userId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/lobbies/${lobbyId}/members/${userId}", query = query, body = body, reason = reason)
    /** Leave Lobby — `DELETE /lobbies/{lobby.id}/members/@me` (resources_lobby) */
    suspend fun leaveLobby(lobbyId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/lobbies/${lobbyId}/members/@me", query = query, body = body, reason = reason)
    /** Bulk Update Lobby Members — `POST /lobbies/{lobby.id}/members/bulk` (resources_lobby) */
    suspend fun bulkUpdateLobbyMembers(lobbyId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/lobbies/${lobbyId}/members/bulk", body = body, query = query, reason = reason)
    /** Create Lobby Invite for Current User — `POST /lobbies/{lobby.id}/members/@me/invites` (resources_lobby) */
    suspend fun createLobbyInviteForCurrentUser(lobbyId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/lobbies/${lobbyId}/members/@me/invites", body = body, query = query, reason = reason)
    /** Create Lobby Invite — `POST /lobbies/{lobby.id}/members/{user.id}/invites` (resources_lobby) */
    suspend fun createLobbyInvite(lobbyId: Long, userId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/lobbies/${lobbyId}/members/${userId}/invites", body = body, query = query, reason = reason)
    /** Modify Lobby Linked Channel — `PATCH /lobbies/{lobby.id}/channel-linking` (resources_lobby) */
    suspend fun modifyLobbyLinkedChannel(lobbyId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/lobbies/${lobbyId}/channel-linking", body = body, query = query, reason = reason)
    /** List Lobby Messages — `GET /lobbies/{lobby.id}/messages` (resources_lobby) */
    suspend fun listLobbyMessages(lobbyId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/lobbies/${lobbyId}/messages", query = query, reason = reason)
    /** Create Lobby Message — `POST /lobbies/{lobby.id}/messages` (resources_lobby) */
    suspend fun createLobbyMessage(lobbyId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/lobbies/${lobbyId}/messages", body = body, query = query, reason = reason)
    /** Update Lobby Message Moderation Metadata — `PUT /lobbies/{lobby.id}/messages/{message.id}/moderation-metadata` (resources_lobby) */
    suspend fun updateLobbyMessageModerationMetadata(lobbyId: Long, messageId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/lobbies/${lobbyId}/messages/${messageId}/moderation-metadata", body = body, query = query, reason = reason)

    // ===================== resources_message =====================
    /** List DM Messages — `GET /users/{user.id}/messages` (resources_message) */
    suspend fun listDMMessages(userId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/${userId}/messages", query = query, reason = reason)
    /** Preload Messages — `POST /channels/preload-messages` (resources_message) */
    suspend fun preloadMessages(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/preload-messages", body = body, query = query, reason = reason)
    /** Search Guild Messages — `GET /guilds/{guild.id}/messages/search` (resources_message) */
    suspend fun searchGuildMessages(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/messages/search", query = query, reason = reason)
    /** Search Channel Messages — `GET /channels/{channel.id}/messages/search` (resources_message) */
    suspend fun searchChannelMessages(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/messages/search", query = query, reason = reason)
    /** Search Guild Messages by Tab — `POST /guilds/{guild.id}/messages/search/tabs` (resources_message) */
    suspend fun searchGuildMessagesByTab(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/messages/search/tabs", body = body, query = query, reason = reason)
    /** Search Channel Messages by Tab — `POST /channels/{channel.id}/messages/search/tabs` (resources_message) */
    suspend fun searchChannelMessagesByTab(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/${channelId}/messages/search/tabs", body = body, query = query, reason = reason)
    /** Search User Messages by Tab — `POST /users/@me/messages/search/tabs` (resources_message) */
    suspend fun searchUserMessagesByTab(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/messages/search/tabs", body = body, query = query, reason = reason)
    /** Create DM Message — `POST /users/{user.id}/messages` (resources_message) */
    suspend fun createDMMessage(userId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/${userId}/messages", body = body, query = query, reason = reason)
    /** Create Greet Message — `POST /channels/{channel.id}/greet` (resources_message) */
    suspend fun createGreetMessage(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/${channelId}/greet", body = body, query = query, reason = reason)
    /** Scan Explicit Media — `PATCH /channels/{channel.id}/explicit-media` (resources_message) */
    suspend fun scanExplicitMedia(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/channels/${channelId}/explicit-media", body = body, query = query, reason = reason)
    /** Bulk Scan Explicit Media — `PATCH /messages/explicit-media` (resources_message) */
    suspend fun bulkScanExplicitMedia(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/messages/explicit-media", body = body, query = query, reason = reason)
    /** Report Sent Explicit Content False Positive — `POST /attachments/sender-report-false-positive` (resources_message) */
    suspend fun reportSentExplicitContentFalsePositive(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/attachments/sender-report-false-positive", body = body, query = query, reason = reason)
    /** Report Explicit Content False Positive — `POST /attachments/report-false-positive` (resources_message) */
    suspend fun reportExplicitContentFalsePositive(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/attachments/report-false-positive", body = body, query = query, reason = reason)
    /** Hide Message from Guild Feed — `POST /channels/{channel.id}/messages/{message.id}/hide-guild-feed` (resources_message) */
    suspend fun hideMessageFromGuildFeed(channelId: Long, messageId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/${channelId}/messages/${messageId}/hide-guild-feed", body = body, query = query, reason = reason)
    /** Unhide Message from Guild Feed — `DELETE /channels/{channel.id}/messages/{message.id}/hide-guild-feed` (resources_message) */
    suspend fun unhideMessageFromGuildFeed(channelId: Long, messageId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/channels/${channelId}/messages/${messageId}/hide-guild-feed", query = query, body = body, reason = reason)
    /** Get Message Interaction Data — `GET /channels/{channel.id}/messages/{message.id}/interaction-data` (resources_message) */
    suspend fun getMessageInteractionData(channelId: Long, messageId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/messages/${messageId}/interaction-data", query = query, reason = reason)
    /** Edit DM Message — `PATCH /users/{user.id}/messages/{message.id}` (resources_message) */
    suspend fun editDMMessage(userId: Long, messageId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/${userId}/messages/${messageId}", body = body, query = query, reason = reason)
    /** Delete DM Message — `DELETE /users/{user.id}/messages/{message.id}` (resources_message) */
    suspend fun deleteDMMessage(userId: Long, messageId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/${userId}/messages/${messageId}", query = query, body = body, reason = reason)
    /** List Pinned Messages — `GET /channels/{channel.id}/pins` (resources_message) */
    suspend fun listPinnedMessages(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/pins", query = query, reason = reason)
    /** Get Channel Media Preview — `GET /channels/{channel.id}/media-post-preview` (resources_message) */
    suspend fun getChannelMediaPreview(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/media-post-preview", query = query, reason = reason)
    /** Unfurl Embeds — `POST /unfurler/embed-urls` (resources_message) */
    suspend fun unfurlEmbeds(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/unfurler/embed-urls", body = body, query = query, reason = reason)
    /** List Conversation Summaries — `GET /channels/{channel.id}/summaries` (resources_message) */
    suspend fun listConversationSummaries(channelId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/channels/${channelId}/summaries", query = query, reason = reason)
    /** Delete Conversation Summary — `DELETE /channels/{channel.id}/summaries/{summary.id}` (resources_message) */
    suspend fun deleteConversationSummary(channelId: Long, summaryId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/channels/${channelId}/summaries/${summaryId}", query = query, body = body, reason = reason)
    /** List User Message Summaries — `GET /partner-sdk/users/@me/channels` (resources_message) */
    suspend fun listUserMessageSummaries(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/partner-sdk/users/@me/channels", query = query, reason = reason)
    /** Update User Message Moderation Metadata — `PUT /partner-sdk/dms/{user_1.id}/{user_2.id}/messages/{message.id}/moderation-metadata` (resources_message) */
    suspend fun updateUserMessageModerationMetadata(user1Id: Long, user2Id: Long, messageId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/partner-sdk/dms/${user1Id}/${user2Id}/messages/${messageId}/moderation-metadata", body = body, query = query, reason = reason)

    // ===================== resources_notification-center =====================
    /** Bulk Acknowledge Notification Center Items — `POST /users/@me/notification-center/items/bulk-ack` (resources_notification-center) */
    suspend fun bulkAcknowledgeNotificationCenterItems(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/notification-center/items/bulk-ack", body = body, query = query, reason = reason)

    // ===================== resources_payment =====================
    /** Verify Purchase Request — `POST /billing/verify-purchase-request` (resources_payment) */
    suspend fun verifyPurchaseRequest(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/billing/verify-purchase-request", body = body, query = query, reason = reason)
    /** Resend Payment Verification Email — `POST /store/email/resend-payment-verification` (resources_payment) */
    suspend fun resendPaymentVerificationEmail(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/store/email/resend-payment-verification", body = body, query = query, reason = reason)
    /** List Payments — `GET /users/@me/billing/payments` (resources_payment) */
    suspend fun listPayments(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/payments", query = query, reason = reason)
    /** Get Payment — `GET /users/@me/billing/payments/{payment.id}` (resources_payment) */
    suspend fun getPayment(paymentId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/payments/${paymentId}", query = query, reason = reason)
    /** Void Payment — `POST /users/@me/billing/payments/{payment.id}/void` (resources_payment) */
    suspend fun voidPayment(paymentId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/payments/${paymentId}/void", body = body, query = query, reason = reason)
    /** Get Payment Invoice Breakdown — `GET /users/@me/billing/invoice/breakdown` (resources_payment) */
    suspend fun getPaymentInvoiceBreakdown(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/invoice/breakdown", query = query, reason = reason)

    // ===================== resources_premium-referral =====================
    /** Get Premium Referral — `GET /referrals/{referral.id}` (resources_premium-referral) */
    suspend fun getPremiumReferral(referralId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/referrals/${referralId}", query = query, reason = reason)
    /** Get Premium Referral Eligibility — `GET /users/@me/referrals/eligibility` (resources_premium-referral) */
    suspend fun getPremiumReferralEligibility(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/referrals/eligibility", query = query, reason = reason)
    /** Get Premium Referral Incentive Eligibility — `GET /users/@me/referrals/incentive-eligibility` (resources_premium-referral) */
    suspend fun getPremiumReferralIncentiveEligibility(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/referrals/incentive-eligibility", query = query, reason = reason)
    /** List Premium Referral Eligible Users — `POST /users/@me/referrals/eligible-users` (resources_premium-referral) */
    suspend fun listPremiumReferralEligibleUsers(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/referrals/eligible-users", body = body, query = query, reason = reason)
    /** Create Premium Referral — `POST /users/@me/referrals/{user.id}` (resources_premium-referral) */
    suspend fun createPremiumReferral(userId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/referrals/${userId}", body = body, query = query, reason = reason)

    // ===================== resources_presence =====================
    /** List Presences — `GET /presences` (resources_presence) */
    suspend fun listPresences(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/presences", query = query, reason = reason)
    /** List Presences for Xbox — `GET /consoles/xbox/presences` (resources_presence) */
    suspend fun listPresencesForXbox(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/consoles/xbox/presences", query = query, reason = reason)
    /** Update Presence — `POST /presences` (resources_presence) */
    suspend fun updatePresence(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/presences", body = body, query = query, reason = reason)
    /** List Global Activity Statistics — `GET /activities` (resources_presence) */
    suspend fun listGlobalActivityStatistics(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/activities", query = query, reason = reason)
    /** List Application Activity Statistics — `GET /activities/statistics/applications/{application.id}` (resources_presence) */
    suspend fun listApplicationActivityStatistics(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/activities/statistics/applications/${applicationId}", query = query, reason = reason)
    /** List User Application Activity Statistics — `GET /users/@me/activities/statistics/applications` (resources_presence) */
    suspend fun listUserApplicationActivityStatistics(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/activities/statistics/applications", query = query, reason = reason)
    /** Update Activity Session — `POST /activities` (resources_presence) */
    suspend fun updateActivitySession(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/activities", body = body, query = query, reason = reason)
    /** Create Headless Session — `POST /users/@me/headless-sessions` (resources_presence) */
    suspend fun createHeadlessSession(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/headless-sessions", body = body, query = query, reason = reason)
    /** Delete Headless Session — `POST /users/@me/headless-sessions/delete` (resources_presence) */
    suspend fun deleteHeadlessSession(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/headless-sessions/delete", body = body, query = query, reason = reason)
    /** Get Activity Metadata — `GET /users/{user.id}/sessions/{session_id}/activities/{application.id}/metadata` (resources_presence) */
    suspend fun getActivityMetadata(userId: Long, sessionId: String, applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/${userId}/sessions/${e(sessionId)}/activities/${applicationId}/metadata", query = query, reason = reason)
    /** Get Activity Secret — `GET /users/{user.id}/sessions/{session_id}/activities/{application.id}/{activity_action_type}` (resources_presence) */
    suspend fun getActivitySecret(userId: Long, sessionId: String, applicationId: Long, activityActionType: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/${userId}/sessions/${e(sessionId)}/activities/${applicationId}/${e(activityActionType)}", query = query, reason = reason)
    /** Update Activity Subscriptions — `POST /users/@me/activities/subscribe` (resources_presence) */
    suspend fun updateActivitySubscriptions(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/activities/subscribe", body = body, query = query, reason = reason)

    // ===================== resources_promotion =====================
    /** List Outbound Promotions — `GET /outbound-promotions` (resources_promotion) */
    suspend fun listOutboundPromotions(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/outbound-promotions", query = query, reason = reason)
    /** List Promotions — `GET /promotions` (resources_promotion) */
    suspend fun listPromotions(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/promotions", query = query, reason = reason)
    /** List BOGO Promotions — `GET /bogo-promotions` (resources_promotion) */
    suspend fun listBOGOPromotions(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/bogo-promotions", query = query, reason = reason)
    /** List Claimed Promotions — `GET /users/@me/outbound-promotions/codes` (resources_promotion) */
    suspend fun listClaimedPromotions(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/outbound-promotions/codes", query = query, reason = reason)
    /** Claim Promotion — `POST /outbound-promotions/{promotion.id}/claim` (resources_promotion) */
    suspend fun claimPromotion(promotionId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/outbound-promotions/${promotionId}/claim", body = body, query = query, reason = reason)

    // ===================== resources_quests =====================
    /** List Current User Quests — `GET /quests/@me` (resources_quests) */
    suspend fun listCurrentUserQuests(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/quests/@me", query = query, reason = reason)
    /** List Claimed Quests — `GET /quests/@me/claimed` (resources_quests) */
    suspend fun listClaimedQuests(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/quests/@me/claimed", query = query, reason = reason)
    /** Get Quest Config — `GET /quests/{quest.id}` (resources_quests) */
    suspend fun getQuestConfig(questId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/quests/${questId}", query = query, reason = reason)
    /** Get Quest Preview — `GET /quests/{quest.id}/preview` (resources_quests) */
    suspend fun getQuestPreview(questId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/quests/${questId}/preview", query = query, reason = reason)
    /** Get Quest Placement — `GET /quests/decision` (resources_quests) */
    suspend fun getQuestPlacement(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/quests/decision", query = query, reason = reason)
    /** Get Earned Quest Placement — `GET /quests/earned-decision` (resources_quests) */
    suspend fun getEarnedQuestPlacement(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/quests/earned-decision", query = query, reason = reason)
    /** Get Quest Decisions — `GET /quests/get-decisions` (resources_quests) */
    suspend fun getQuestDecisions(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/quests/get-decisions", query = query, reason = reason)
    /** Get Quest Creative Preview — `GET /quests/preview` (resources_quests) */
    suspend fun getQuestCreativePreview(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/quests/preview", query = query, reason = reason)
    /** Accept Quest — `POST /quests/{quest.id}/enroll` (resources_quests) */
    suspend fun acceptQuest(questId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/quests/${questId}/enroll", body = body, query = query, reason = reason)
    /** Claim Quest Reward — `POST /quests/{quest.id}/claim-reward` (resources_quests) */
    suspend fun claimQuestReward(questId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/quests/${questId}/claim-reward", body = body, query = query, reason = reason)
    /** Claim Quest Creative Reward — `POST /quests/creatives/{ad_creative.id}/claim-reward` (resources_quests) */
    suspend fun claimQuestCreativeReward(adCreativeId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/quests/creatives/${adCreativeId}/claim-reward", body = body, query = query, reason = reason)
    /** Get Quest Reward Code — `GET /quests/{quest.id}/reward-code` (resources_quests) */
    suspend fun getQuestRewardCode(questId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/quests/${questId}/reward-code", query = query, reason = reason)
    /** Send Quest Heartbeat — `POST /quests/{quest.id}/heartbeat` (resources_quests) */
    suspend fun sendQuestHeartbeat(questId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/quests/${questId}/heartbeat", body = body, query = query, reason = reason)
    /** Send Quest Video Progress — `POST /quests/{quest.id}/video-progress` (resources_quests) */
    suspend fun sendQuestVideoProgress(questId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/quests/${questId}/video-progress", body = body, query = query, reason = reason)
    /** Start Console Quest — `POST /quests/{quest.id}/console/start` (resources_quests) */
    suspend fun startConsoleQuest(questId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/quests/${questId}/console/start", body = body, query = query, reason = reason)
    /** Stop Console Quest — `POST /quests/{quest.id}/console/stop` (resources_quests) */
    suspend fun stopConsoleQuest(questId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/quests/${questId}/console/stop", body = body, query = query, reason = reason)
    /** Complete Quest — `POST /quests/{quest.id}/preview/complete` (resources_quests) */
    suspend fun completeQuest(questId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/quests/${questId}/preview/complete", body = body, query = query, reason = reason)
    /** Reset Quest — `DELETE /quests/{quest.id}/preview/status` (resources_quests) */
    suspend fun resetQuest(questId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/quests/${questId}/preview/status", query = query, body = body, reason = reason)
    /** Reset Recent Quest Completions — `DELETE /quests/reset-recent-quest-completions` (resources_quests) */
    suspend fun resetRecentQuestCompletions(query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/quests/reset-recent-quest-completions", query = query, body = body, reason = reason)
    /** Dismiss Quest Content — `POST /quests/{quest.id}/dismissible-content/{quest_content_type}/dismiss` (resources_quests) */
    suspend fun dismissQuestContent(questId: Long, questContentType: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/quests/${questId}/dismissible-content/${e(questContentType)}/dismiss", body = body, query = query, reason = reason)
    /** Reset Quest Dismissibility — `DELETE /quests/{quest.id}/preview/dismissibility` (resources_quests) */
    suspend fun resetQuestDismissibility(questId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/quests/${questId}/preview/dismissibility", query = query, body = body, reason = reason)

    // ===================== resources_relationships =====================
    /** Bulk Add Relationships — `POST /users/@me/relationships/bulk` (resources_relationships) */
    suspend fun bulkAddRelationships(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/relationships/bulk", body = body, query = query, reason = reason)
    /** List Game Relationships — `GET /users/@me/game-relationships` (resources_relationships) */
    suspend fun listGameRelationships(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/game-relationships", query = query, reason = reason)
    /** Send Game Friend Request — `POST /users/@me/game-relationships` (resources_relationships) */
    suspend fun sendGameFriendRequest(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/game-relationships", body = body, query = query, reason = reason)
    /** Create Game Relationship — `PUT /users/@me/game-relationships/{user.id}` (resources_relationships) */
    suspend fun createGameRelationship(userId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/users/@me/game-relationships/${userId}", body = body, query = query, reason = reason)
    /** Create Game Relationship by Application — `PUT /users/@me/game-relationships/{user.id}/{application.id}` (resources_relationships) */
    suspend fun createGameRelationshipByApplication(userId: Long, applicationId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/users/@me/game-relationships/${userId}/${applicationId}", body = body, query = query, reason = reason)
    /** Remove Game Relationship — `DELETE /users/@me/game-relationships/{user.id}` (resources_relationships) */
    suspend fun removeGameRelationship(userId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/@me/game-relationships/${userId}", query = query, body = body, reason = reason)
    /** Remove Game Relationship by Application — `DELETE /users/@me/game-relationships/{user.id}/{application.id}` (resources_relationships) */
    suspend fun removeGameRelationshipByApplication(userId: Long, applicationId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/@me/game-relationships/${userId}/${applicationId}", query = query, body = body, reason = reason)

    // ===================== resources_safety-hub =====================
    /** Get User Safety Hub — `GET /safety-hub/@me` (resources_safety-hub) */
    suspend fun getUserSafetyHub(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/safety-hub/@me", query = query, reason = reason)
    /** Get Suspended User Safety Hub — `POST /safety-hub/suspended/@me` (resources_safety-hub) */
    suspend fun getSuspendedUserSafetyHub(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/safety-hub/suspended/@me", body = body, query = query, reason = reason)
    /** Request Classification Review — `PUT /safety-hub/request-review/{classification.id}` (resources_safety-hub) */
    suspend fun requestClassificationReview(classificationId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/safety-hub/request-review/${classificationId}", body = body, query = query, reason = reason)
    /** Request Classification Review for Suspended User — `PUT /safety-hub/suspended/request-review/{classification.id}` (resources_safety-hub) */
    suspend fun requestClassificationReviewForSuspendedUser(classificationId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/safety-hub/suspended/request-review/${classificationId}", body = body, query = query, reason = reason)
    /** Check Age Verification for Suspended User — `POST /safety-hub/suspended/check-verification` (resources_safety-hub) */
    suspend fun checkAgeVerificationForSuspendedUser(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/safety-hub/suspended/check-verification", body = body, query = query, reason = reason)
    /** Request Age Verification for Suspended User — `POST /safety-hub/suspended/request-verification` (resources_safety-hub) */
    suspend fun requestAgeVerificationForSuspendedUser(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/safety-hub/suspended/request-verification", body = body, query = query, reason = reason)

    // ===================== resources_soundboard =====================
    /** List Guild Soundboard Sounds — `GET /guilds/{guild.id}/soundboard-sounds` (resources_soundboard) */
    suspend fun listGuildSoundboardSounds(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/soundboard-sounds", query = query, reason = reason)
    /** Get Guild Soundboard Sound — `GET /guilds/{guild.id}/soundboard-sounds/{sound.id}` (resources_soundboard) */
    suspend fun getGuildSoundboardSound(guildId: Long, soundId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/soundboard-sounds/${soundId}", query = query, reason = reason)
    /** Create Guild Soundboard Sound — `POST /guilds/{guild.id}/soundboard-sounds` (resources_soundboard) */
    suspend fun createGuildSoundboardSound(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/soundboard-sounds", body = body, query = query, reason = reason)
    /** Modify Guild Soundboard Sound — `PATCH /guilds/{guild.id}/soundboard-sounds/{sound.id}` (resources_soundboard) */
    suspend fun modifyGuildSoundboardSound(guildId: Long, soundId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/soundboard-sounds/${soundId}", body = body, query = query, reason = reason)
    /** Delete Guild Soundboard Sound — `DELETE /guilds/{guild.id}/soundboard-sounds/{sound.id}` (resources_soundboard) */
    suspend fun deleteGuildSoundboardSound(guildId: Long, soundId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/guilds/${guildId}/soundboard-sounds/${soundId}", query = query, body = body, reason = reason)
    /** Get Soundboard Sound Guild — `GET /soundboard-sounds/{sound.id}/guild/{guild.id}` (resources_soundboard) */
    suspend fun getSoundboardSoundGuild(soundId: Long, guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/soundboard-sounds/${soundId}/guild/${guildId}", query = query, reason = reason)
    /** Send Soundboard Sound — `POST /channels/{channel.id}/send-soundboard-sound` (resources_soundboard) */
    suspend fun sendSoundboardSound(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/${channelId}/send-soundboard-sound", body = body, query = query, reason = reason)

    // ===================== resources_stage-instance =====================
    /** Create Stage Instance — `POST /stage-instances` (resources_stage-instance) */
    suspend fun createStageInstance(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/stage-instances", body = body, query = query, reason = reason)
    /** Modify Stage Instance — `PATCH /stage-instances/{channel.id}` (resources_stage-instance) */
    suspend fun modifyStageInstance(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/stage-instances/${channelId}", body = body, query = query, reason = reason)
    /** Delete Stage Instance — `DELETE /stage-instances/{channel.id}` (resources_stage-instance) */
    suspend fun deleteStageInstance(channelId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/stage-instances/${channelId}", query = query, body = body, reason = reason)

    // ===================== resources_sticker =====================
    /** Get Sticker Pack — `GET /sticker-packs/{sticker_pack.id}` (resources_sticker) */
    suspend fun getStickerPack(stickerPackId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/sticker-packs/${stickerPackId}", query = query, reason = reason)
    /** Get Sticker Guild — `GET /stickers/{sticker.id}/guild` (resources_sticker) */
    suspend fun getStickerGuild(stickerId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/stickers/${stickerId}/guild", query = query, reason = reason)
    /** Get Guild Sticker — `GET /guilds/{guild.id}/stickers/{sticker.id}` (resources_sticker) */
    suspend fun getGuildSticker(guildId: Long, stickerId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/stickers/${stickerId}", query = query, reason = reason)
    /** Create Guild Sticker — `POST /guilds/{guild.id}/stickers` (resources_sticker) */
    suspend fun createGuildSticker(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/stickers", body = body, query = query, reason = reason)
    /** Modify Guild Sticker — `PATCH /guilds/{guild.id}/stickers/{sticker.id}` (resources_sticker) */
    suspend fun modifyGuildSticker(guildId: Long, stickerId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/stickers/${stickerId}", body = body, query = query, reason = reason)

    // ===================== resources_store =====================
    /** List Application SKUs — `GET /applications/{application.id}/skus` (resources_store) */
    suspend fun listApplicationSKUs(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/skus", query = query, reason = reason)
    /** Create SKU — `POST /store/skus` (resources_store) */
    suspend fun createSKU(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/store/skus", body = body, query = query, reason = reason)
    /** Get SKU — `GET /store/skus/{sku.id}` (resources_store) */
    suspend fun getSKU(skuId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/skus/${skuId}", query = query, reason = reason)
    /** Modify SKU — `PATCH /store/skus/{sku.id}` (resources_store) */
    suspend fun modifySKU(skuId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/store/skus/${skuId}", body = body, query = query, reason = reason)
    /** List SKU Store Listings — `GET /store/skus/{sku.id}/listings` (resources_store) */
    suspend fun listSKUStoreListings(skuId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/skus/${skuId}/listings", query = query, reason = reason)
    /** Create Store Listing — `POST /store/listings` (resources_store) */
    suspend fun createStoreListing(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/store/listings", body = body, query = query, reason = reason)
    /** Get Store Listing — `GET /store/listings/{store_listing.id}` (resources_store) */
    suspend fun getStoreListing(storeListingId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/listings/${storeListingId}", query = query, reason = reason)
    /** Modify Store Listing — `PATCH /store/listings/{store_listing.id}` (resources_store) */
    suspend fun modifyStoreListing(storeListingId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/store/listings/${storeListingId}", body = body, query = query, reason = reason)
    /** Delete Store Listing — `DELETE /store/listings/{store_listing.id}` (resources_store) */
    suspend fun deleteStoreListing(storeListingId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/store/listings/${storeListingId}", query = query, body = body, reason = reason)
    /** List Application Published Store Listings — `GET /store/published-listings/skus` (resources_store) */
    suspend fun listApplicationPublishedStoreListings(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/published-listings/skus", query = query, reason = reason)
    /** Get Application Primary Store Listing — `GET /store/published-listings/applications/{application.id}` (resources_store) */
    suspend fun getApplicationPrimaryStoreListing(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/published-listings/applications/${applicationId}", query = query, reason = reason)
    /** List Bulk Application Primary Store Listing — `GET /store/published-listings/applications` (resources_store) */
    suspend fun listBulkApplicationPrimaryStoreListing(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/published-listings/applications", query = query, reason = reason)
    /** Get SKU Published Store Listing — `GET /store/published-listings/skus/{sku.id}` (resources_store) */
    suspend fun getSKUPublishedStoreListing(skuId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/published-listings/skus/${skuId}", query = query, reason = reason)
    /** List Subscription Plans — `GET /store/skus/{sku.id}/plans` (resources_store) */
    suspend fun listSubscriptionPlans(skuId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/skus/${skuId}/plans", query = query, reason = reason)
    /** List Published Subscription Plans — `GET /store/published-listings/skus/{sku.id}/subscription-plans` (resources_store) */
    suspend fun listPublishedSubscriptionPlans(skuId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/published-listings/skus/${skuId}/subscription-plans", query = query, reason = reason)
    /** List Bulk Published Subscription Plans — `GET /store/published-listings/skus/subscription-plans` (resources_store) */
    suspend fun listBulkPublishedSubscriptionPlans(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/published-listings/skus/subscription-plans", query = query, reason = reason)
    /** Get Subscription Group Listing By Subscription Plan — `GET /subscription-plans/{subscription_plan.id}/subscription-group-listing` (resources_store) */
    suspend fun getSubscriptionGroupListingBySubscriptionPlan(subscriptionPlanId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/subscription-plans/${subscriptionPlanId}/subscription-group-listing", query = query, reason = reason)
    /** Get SKU Purchase Preview — `GET /store/skus/{sku.id}/purchase` (resources_store) */
    suspend fun getSKUPurchasePreview(skuId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/skus/${skuId}/purchase", query = query, reason = reason)
    /** Create SKU Purchase — `POST /store/skus/{sku.id}/purchase` (resources_store) */
    suspend fun createSKUPurchase(skuId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/store/skus/${skuId}/purchase", body = body, query = query, reason = reason)
    /** List Application Store Assets — `GET /store/applications/{application.id}/assets` (resources_store) */
    suspend fun listApplicationStoreAssets(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/applications/${applicationId}/assets", query = query, reason = reason)
    /** Create Application Store Asset — `POST /store/applications/{application.id}/assets` (resources_store) */
    suspend fun createApplicationStoreAsset(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/store/applications/${applicationId}/assets", body = body, query = query, reason = reason)
    /** Delete Application Store Asset — `DELETE /store/applications/{application.id}/assets/{asset.id}` (resources_store) */
    suspend fun deleteApplicationStoreAsset(applicationId: Long, assetId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/store/applications/${applicationId}/assets/${assetId}", query = query, body = body, reason = reason)
    /** List Store Price Tiers — `GET /store/price-tiers` (resources_store) */
    suspend fun listStorePriceTiers(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/price-tiers", query = query, reason = reason)
    /** Get Store Price Tier — `GET /store/price-tiers/{price_tier}` (resources_store) */
    suspend fun getStorePriceTier(priceTier: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/price-tiers/${e(priceTier)}", query = query, reason = reason)
    /** Get EULA — `GET /store/eulas/{eula.id}` (resources_store) */
    suspend fun getEULA(eulaId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/eulas/${eulaId}", query = query, reason = reason)
    /** Get Application Store Layout — `GET /applications/{application.id}/store-layout` (resources_store) */
    suspend fun getApplicationStoreLayout(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/store-layout", query = query, reason = reason)
    /** Modify Application Storefront Publish States — `POST /applications/{application.id}/storefront/publish` (resources_store) */
    suspend fun modifyApplicationStorefrontPublishStates(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/storefront/publish", body = body, query = query, reason = reason)
    /** Get Consumable SKU Pricing — `GET /store/consumable/pricing/{sku.id}` (resources_store) */
    suspend fun getConsumableSKUPricing(skuId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/store/consumable/pricing/${skuId}", query = query, reason = reason)
    /** Get HD Streaming Consumable — `GET /users/@me/consumable/hd-streaming` (resources_store) */
    suspend fun getHDStreamingConsumable(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/consumable/hd-streaming", query = query, reason = reason)
    /** Apply HD Streaming Consumable — `POST /users/@me/consumable/hd-streaming` (resources_store) */
    suspend fun applyHDStreamingConsumable(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/consumable/hd-streaming", body = body, query = query, reason = reason)
    /** Get Confetti Consumable — `GET /users/@me/consumable/confetti` (resources_store) */
    suspend fun getConfettiConsumable(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/consumable/confetti", query = query, reason = reason)
    /** Apply Confetti Consumable — `POST /users/@me/consumable/confetti` (resources_store) */
    suspend fun applyConfettiConsumable(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/consumable/confetti", body = body, query = query, reason = reason)
    /** Get Virtual Currency Balance — `GET /users/@me/virtual-currency/balance` (resources_store) */
    suspend fun getVirtualCurrencyBalance(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/virtual-currency/balance", query = query, reason = reason)
    /** Redeem Virtual Currency — `POST /virtual-currency/skus/{sku.id}/redeem` (resources_store) */
    suspend fun redeemVirtualCurrency(skuId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/virtual-currency/skus/${skuId}/redeem", body = body, query = query, reason = reason)
    /** Get Application Storefront for Premium Button — `GET /applications/storefront/interactions/premium-button/{store_listing.id}` (resources_store) */
    suspend fun getApplicationStorefrontForPremiumButton(storeListingId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/storefront/interactions/premium-button/${storeListingId}", query = query, reason = reason)
    /** Get Storefront Collection — `GET /storefront/collections/{collection.id}` (resources_store) */
    suspend fun getStorefrontCollection(collectionId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/storefront/collections/${collectionId}", query = query, reason = reason)
    /** Get Storefront Product — `GET /storefront/products/{product.id}` (resources_store) */
    suspend fun getStorefrontProduct(productId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/storefront/products/${productId}", query = query, reason = reason)
    /** Get Storefront Product By SKU ID — `GET /storefront/products/sku/{sku.id}` (resources_store) */
    suspend fun getStorefrontProductBySKUID(skuId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/storefront/products/sku/${skuId}", query = query, reason = reason)
    /** List Storefront Products By SKU ID — `GET /storefront/products/skus` (resources_store) */
    suspend fun listStorefrontProductsBySKUID(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/storefront/products/skus", query = query, reason = reason)
    /** List Storefront SKU Prices — `GET /storefront/skus/prices` (resources_store) */
    suspend fun listStorefrontSKUPrices(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/storefront/skus/prices", query = query, reason = reason)
    /** Get Guild Application Storefront — `GET /partner-sdk/guilds/{guild.id}/application-storefront` (resources_store) */
    suspend fun getGuildApplicationStorefront(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/partner-sdk/guilds/${guildId}/application-storefront", query = query, reason = reason)
    /** List Social Layer SKUs — `GET /partner-sdk/application/{application.id}/skus` (resources_store) */
    suspend fun listSocialLayerSKUs(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/partner-sdk/application/${applicationId}/skus", query = query, reason = reason)
    /** Create Social Layer SKU — `POST /partner-sdk/application/{application.id}/skus` (resources_store) */
    suspend fun createSocialLayerSKU(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/partner-sdk/application/${applicationId}/skus", body = body, query = query, reason = reason)
    /** Get Application Storefront — `GET /partner-sdk/applications/{application.id}/storefront` (resources_store) */
    suspend fun getApplicationStorefront(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/partner-sdk/applications/${applicationId}/storefront", query = query, reason = reason)
    /** Modify Application Storefront — `PUT /partner-sdk/applications/{application.id}/storefront` (resources_store) */
    suspend fun modifyApplicationStorefront(applicationId: Long, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/partner-sdk/applications/${applicationId}/storefront", body = body, query = query, reason = reason)
    /** Delete Application Storefront — `DELETE /partner-sdk/applications/{application.id}/storefront` (resources_store) */
    suspend fun deleteApplicationStorefront(applicationId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/partner-sdk/applications/${applicationId}/storefront", query = query, body = body, reason = reason)
    /** Get Guild Application SKU Storefront — `GET /partner-sdk/guilds/{guild.id}/application-storefront/skus/{sku.id}` (resources_store) */
    suspend fun getGuildApplicationSKUStorefront(guildId: Long, skuId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/partner-sdk/guilds/${guildId}/application-storefront/skus/${skuId}", query = query, reason = reason)
    /** Get Application SKU Storefront — `GET /partner-sdk/applications/{application.id}/storefront/skus/{sku.id}` (resources_store) */
    suspend fun getApplicationSKUStorefront(applicationId: Long, skuId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/partner-sdk/applications/${applicationId}/storefront/skus/${skuId}", query = query, reason = reason)
    /** Get Guild Application Storefront Announcement — `GET /partner-sdk/guilds/{guild.id}/application-storefront/announcement` (resources_store) */
    suspend fun getGuildApplicationStorefrontAnnouncement(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/partner-sdk/guilds/${guildId}/application-storefront/announcement", query = query, reason = reason)
    /** Check Social Layer SKU Purchase Eligibility By Guild — `POST /partner-sdk/guilds/{guild.id}/application-storefront/skus/{sku.id}/eligibility` (resources_store) */
    suspend fun checkSocialLayerSKUPurchaseEligibilityByGuild(guildId: Long, skuId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/partner-sdk/guilds/${guildId}/application-storefront/skus/${skuId}/eligibility", body = body, query = query, reason = reason)
    /** Check Social Layer SKU Purchase Eligibility — `POST /partner-sdk/applications/{application.id}/storefront/skus/{sku.id}/eligibility` (resources_store) */
    suspend fun checkSocialLayerSKUPurchaseEligibility(applicationId: Long, skuId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/partner-sdk/applications/${applicationId}/storefront/skus/${skuId}/eligibility", body = body, query = query, reason = reason)
    /** Get Social Layer Storefront Config — `GET /partner-sdk/storefront-config` (resources_store) */
    suspend fun getSocialLayerStorefrontConfig(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/partner-sdk/storefront-config", query = query, reason = reason)
    /** Get Social Layer Storefront Eligibilities — `GET /partner-sdk/storefront-eligibility` (resources_store) */
    suspend fun getSocialLayerStorefrontEligibilities(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/partner-sdk/storefront-eligibility", query = query, reason = reason)

    // ===================== resources_subscription =====================
    /** List Subscriptions — `GET /users/@me/billing/subscriptions` (resources_subscription) */
    suspend fun listSubscriptions(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/subscriptions", query = query, reason = reason)
    /** Get Subscription — `GET /users/@me/billing/subscriptions/{subscription.id}` (resources_subscription) */
    suspend fun getSubscription(subscriptionId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/subscriptions/${subscriptionId}", query = query, reason = reason)
    /** Create Subscription — `POST /users/@me/billing/subscriptions` (resources_subscription) */
    suspend fun createSubscription(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/subscriptions", body = body, query = query, reason = reason)
    /** Modify Subscription — `PATCH /users/@me/billing/subscriptions/{subscription.id}` (resources_subscription) */
    suspend fun modifySubscription(subscriptionId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/billing/subscriptions/${subscriptionId}", body = body, query = query, reason = reason)
    /** Delete Subscription — `DELETE /users/@me/billing/subscriptions/{subscription.id}` (resources_subscription) */
    suspend fun deleteSubscription(subscriptionId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/@me/billing/subscriptions/${subscriptionId}", query = query, body = body, reason = reason)
    /** Create Subscription Preview — `POST /users/@me/billing/subscriptions/preview` (resources_subscription) */
    suspend fun createSubscriptionPreview(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/subscriptions/preview", body = body, query = query, reason = reason)
    /** Get Subscription Preview — `GET /users/@me/billing/subscriptions/{subscription.id}/preview` (resources_subscription) */
    suspend fun getSubscriptionPreview(subscriptionId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/subscriptions/${subscriptionId}/preview", query = query, reason = reason)
    /** Modify Subscription Preview — `PATCH /users/@me/billing/subscriptions/{subscription.id}/preview` (resources_subscription) */
    suspend fun modifySubscriptionPreview(subscriptionId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/billing/subscriptions/${subscriptionId}/preview", body = body, query = query, reason = reason)
    /** List Subscription Invoices — `GET /users/@me/billing/subscriptions/{subscription.id}/invoices` (resources_subscription) */
    suspend fun listSubscriptionInvoices(subscriptionId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/billing/subscriptions/${subscriptionId}/invoices", query = query, reason = reason)
    /** Pay Subscription Invoice — `POST /users/@me/billing/subscriptions/{subscription.id}/invoices/{subscription_invoice.id}/pay` (resources_subscription) */
    suspend fun paySubscriptionInvoice(subscriptionId: Long, subscriptionInvoiceId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/subscriptions/${subscriptionId}/invoices/${subscriptionInvoiceId}/pay", body = body, query = query, reason = reason)
    /** Claim Subscription Promotion Reward — `POST /users/@me/billing/subscriptions/{subscription.id}/promotion-reward` (resources_subscription) */
    suspend fun claimSubscriptionPromotionReward(subscriptionId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/billing/subscriptions/${subscriptionId}/promotion-reward", body = body, query = query, reason = reason)
    /** Get Premium Guild Subscription Cooldown — `GET /users/@me/guilds/premium/subscriptions/cooldown` (resources_subscription) */
    suspend fun getPremiumGuildSubscriptionCooldown(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/guilds/premium/subscriptions/cooldown", query = query, reason = reason)
    /** List Applied Premium Guild Subscriptions — `GET /users/@me/guilds/premium/subscriptions` (resources_subscription) */
    suspend fun listAppliedPremiumGuildSubscriptions(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/guilds/premium/subscriptions", query = query, reason = reason)
    /** List Premium Guild Subscription Slots — `GET /users/@me/guilds/premium/subscription-slots` (resources_subscription) */
    suspend fun listPremiumGuildSubscriptionSlots(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/guilds/premium/subscription-slots", query = query, reason = reason)
    /** Cancel Premium Guild Subscription Slot — `POST /users/@me/guilds/premium/subscription-slots/{premium_guild_subscription_slot.id}/cancel` (resources_subscription) */
    suspend fun cancelPremiumGuildSubscriptionSlot(premiumGuildSubscriptionSlotId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/guilds/premium/subscription-slots/${premiumGuildSubscriptionSlotId}/cancel", body = body, query = query, reason = reason)
    /** Uncancel Premium Guild Subscription Slot — `POST /users/@me/guilds/premium/subscription-slots/{premium_guild_subscription_slot.id}/uncancel` (resources_subscription) */
    suspend fun uncancelPremiumGuildSubscriptionSlot(premiumGuildSubscriptionSlotId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/guilds/premium/subscription-slots/${premiumGuildSubscriptionSlotId}/uncancel", body = body, query = query, reason = reason)

    // ===================== resources_team =====================
    /** List Teams — `GET /teams` (resources_team) */
    suspend fun listTeams(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/teams", query = query, reason = reason)
    /** Create Team — `POST /teams` (resources_team) */
    suspend fun createTeam(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/teams", body = body, query = query, reason = reason)
    /** Get Team — `GET /teams/{team.id}` (resources_team) */
    suspend fun getTeam(teamId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/teams/${teamId}", query = query, reason = reason)
    /** Modify Team — `PATCH /teams/{team.id}` (resources_team) */
    suspend fun modifyTeam(teamId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/teams/${teamId}", body = body, query = query, reason = reason)
    /** Delete Team — `POST /teams/{team.id}/delete` (resources_team) */
    suspend fun deleteTeam(teamId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/teams/${teamId}/delete", body = body, query = query, reason = reason)
    /** Accept Team Invite — `POST /teams/invite/accept` (resources_team) */
    suspend fun acceptTeamInvite(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/teams/invite/accept", body = body, query = query, reason = reason)
    /** List Team Members — `GET /teams/{team.id}/members` (resources_team) */
    suspend fun listTeamMembers(teamId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/teams/${teamId}/members", query = query, reason = reason)
    /** Add Team Member — `POST /teams/{team.id}/members` (resources_team) */
    suspend fun addTeamMember(teamId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/teams/${teamId}/members", body = body, query = query, reason = reason)
    /** Modify Team Member — `PATCH /teams/{team.id}/members/{user.id}` (resources_team) */
    suspend fun modifyTeamMember(teamId: Long, userId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/teams/${teamId}/members/${userId}", body = body, query = query, reason = reason)
    /** Remove Team Member — `DELETE /teams/{team.id}/members/{user.id}` (resources_team) */
    suspend fun removeTeamMember(teamId: Long, userId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/teams/${teamId}/members/${userId}", query = query, body = body, reason = reason)
    /** List Team Applications — `GET /teams/{team.id}/applications` (resources_team) */
    suspend fun listTeamApplications(teamId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/teams/${teamId}/applications", query = query, reason = reason)
    /** Get Team Stripe Connect URL — `POST /teams/{team.id}/stripe/connect/redirect-url` (resources_team) */
    suspend fun getTeamStripeConnectURL(teamId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/teams/${teamId}/stripe/connect/redirect-url", body = body, query = query, reason = reason)
    /** Get Team Payout Onboarding — `GET /teams/{team.id}/payouts/onboarding` (resources_team) */
    suspend fun getTeamPayoutOnboarding(teamId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/teams/${teamId}/payouts/onboarding", query = query, reason = reason)
    /** List Team Payouts — `GET /teams/{team.id}/payouts` (resources_team) */
    suspend fun listTeamPayouts(teamId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/teams/${teamId}/payouts", query = query, reason = reason)
    /** Get Team Payout Report — `GET /teams/{team.id}/payouts/{payout.id}/report` (resources_team) */
    suspend fun getTeamPayoutReport(teamId: Long, payoutId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/teams/${teamId}/payouts/${payoutId}/report", query = query, reason = reason)
    /** Search Companies — `GET /companies` (resources_team) */
    suspend fun searchCompanies(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/companies", query = query, reason = reason)
    /** Get Company — `GET /company/{company.id}` (resources_team) */
    suspend fun getCompany(companyId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/company/${companyId}", query = query, reason = reason)
    /** Create Company — `POST /teams/{team.id}/companies` (resources_team) */
    suspend fun createCompany(teamId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/teams/${teamId}/companies", body = body, query = query, reason = reason)
    /** Create Team Identity Verification — `POST /teams/{team.id}/identity/verification` (resources_team) */
    suspend fun createTeamIdentityVerification(teamId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/teams/${teamId}/identity/verification", body = body, query = query, reason = reason)
    /** Get Team Identity Verification — `GET /teams/{team.id}/identity/verification` (resources_team) */
    suspend fun getTeamIdentityVerification(teamId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/teams/${teamId}/identity/verification", query = query, reason = reason)

    // ===================== resources_user-settings-proto =====================
    /** Get User Settings Proto — `GET /users/@me/settings-proto/{user_settings_proto_type}` (resources_user-settings-proto) */
    suspend fun getUserSettingsProto(userSettingsProtoType: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/settings-proto/${e(userSettingsProtoType)}", query = query, reason = reason)
    /** Modify User Settings Proto — `PATCH /users/@me/settings-proto/{user_settings_proto_type}` (resources_user-settings-proto) */
    suspend fun modifyUserSettingsProto(userSettingsProtoType: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/settings-proto/${e(userSettingsProtoType)}", body = body, query = query, reason = reason)

    // ===================== resources_user-settings =====================
    /** Modify Notification Settings — `PATCH /users/@me/notification-settings` (resources_user-settings) */
    suspend fun modifyNotificationSettings(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/notification-settings", body = body, query = query, reason = reason)
    /** List Notification Settings Snapshots — `GET /users/@me/notification-settings/snapshots` (resources_user-settings) */
    suspend fun listNotificationSettingsSnapshots(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/notification-settings/snapshots", query = query, reason = reason)
    /** Create Notification Settings Snapshot — `POST /users/@me/notification-settings/snapshots` (resources_user-settings) */
    suspend fun createNotificationSettingsSnapshot(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/notification-settings/snapshots", body = body, query = query, reason = reason)
    /** Restore Notification Settings Snapshot — `POST /users/@me/notification-settings/snapshots/{notification_settings_snapshot.id}/restore-guilds` (resources_user-settings) */
    suspend fun restoreNotificationSettingsSnapshot(notificationSettingsSnapshotId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/notification-settings/snapshots/${notificationSettingsSnapshotId}/restore-guilds", body = body, query = query, reason = reason)
    /** Delete Notification Settings Snapshot — `DELETE /users/@me/notification-settings/snapshots/{notification_settings_snapshot.id}` (resources_user-settings) */
    suspend fun deleteNotificationSettingsSnapshot(notificationSettingsSnapshotId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/@me/notification-settings/snapshots/${notificationSettingsSnapshotId}", query = query, body = body, reason = reason)
    /** Modify User Guild Settings — `PATCH /users/@me/guilds/{guild.id}/settings` (resources_user-settings) */
    suspend fun modifyUserGuildSettings(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/guilds/${guildId}/settings", body = body, query = query, reason = reason)
    /** Bulk Modify User Guild Settings — `PATCH /users/@me/guilds/settings` (resources_user-settings) */
    suspend fun bulkModifyUserGuildSettings(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/guilds/settings", body = body, query = query, reason = reason)
    /** Modify Audio Settings — `PATCH /users/@me/audio-settings/{audio_context_type}/{user.id}` (resources_user-settings) */
    suspend fun modifyAudioSettings(audioContextType: String, userId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/audio-settings/${e(audioContextType)}/${userId}", body = body, query = query, reason = reason)
    /** List Video Filter Assets — `GET /users/@me/video-filters/assets` (resources_user-settings) */
    suspend fun listVideoFilterAssets(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/video-filters/assets", query = query, reason = reason)
    /** Create Video Filter Asset — `POST /users/@me/video-filters/assets` (resources_user-settings) */
    suspend fun createVideoFilterAsset(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/video-filters/assets", body = body, query = query, reason = reason)
    /** Delete Video Filter Asset — `DELETE /users/@me/video-filters/assets/{video_filter_asset.id}` (resources_user-settings) */
    suspend fun deleteVideoFilterAsset(videoFilterAssetId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/@me/video-filters/assets/${videoFilterAssetId}", query = query, body = body, reason = reason)
    /** Mark Video Filter Asset Last Used — `POST /users/@me/video-filters/assets/{video_filter_asset.id}/last-used` (resources_user-settings) */
    suspend fun markVideoFilterAssetLastUsed(videoFilterAssetId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/video-filters/assets/${videoFilterAssetId}/last-used", body = body, query = query, reason = reason)

    // ===================== resources_user =====================
    /** Modify Current User Account — `PATCH /users/@me/account` (resources_user) */
    suspend fun modifyCurrentUserAccount(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/account", body = body, query = query, reason = reason)
    /** Report Meaningfully Online — `POST /users/@me/meaningfully-online` (resources_user) */
    suspend fun reportMeaningfullyOnline(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/meaningfully-online", body = body, query = query, reason = reason)
    /** Delete Recent Avatar — `DELETE /users/@me/avatars/{avatar.id}` (resources_user) */
    suspend fun deleteRecentAvatar(avatarId: String, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/@me/avatars/${e(avatarId)}", query = query, body = body, reason = reason)
    /** Enable SMS MFA — `POST /users/@me/mfa/sms/enable` (resources_user) */
    suspend fun enableSMSMFA(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/mfa/sms/enable", body = body, query = query, reason = reason)
    /** Disable SMS MFA — `POST /users/@me/mfa/sms/disable` (resources_user) */
    suspend fun disableSMSMFA(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/mfa/sms/disable", body = body, query = query, reason = reason)
    /** List WebAuthn Authenticators — `GET /users/@me/mfa/webauthn/credentials` (resources_user) */
    suspend fun listWebAuthnAuthenticators(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/mfa/webauthn/credentials", query = query, reason = reason)
    /** Create WebAuthn Authenticator — `POST /users/@me/mfa/webauthn/credentials` (resources_user) */
    suspend fun createWebAuthnAuthenticator(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/mfa/webauthn/credentials", body = body, query = query, reason = reason)
    /** Modify WebAuthn Authenticator — `PATCH /users/@me/mfa/webauthn/credentials/{authenticator.id}` (resources_user) */
    suspend fun modifyWebAuthnAuthenticator(authenticatorId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/mfa/webauthn/credentials/${authenticatorId}", body = body, query = query, reason = reason)
    /** Delete WebAuthn Authenticator — `DELETE /users/@me/mfa/webauthn/credentials/{authenticator.id}` (resources_user) */
    suspend fun deleteWebAuthnAuthenticator(authenticatorId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/@me/mfa/webauthn/credentials/${authenticatorId}", query = query, body = body, reason = reason)
    /** Verify User Captcha — `POST /users/@me/captcha/verify` (resources_user) */
    suspend fun verifyUserCaptcha(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/captcha/verify", body = body, query = query, reason = reason)
    /** Modify User Agreements — `PATCH /users/@me/agreements` (resources_user) */
    suspend fun modifyUserAgreements(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/agreements", body = body, query = query, reason = reason)
    /** Get Unique Username Suggestions — `GET /users/@me/pomelo-suggestions` (resources_user) */
    suspend fun getUniqueUsernameSuggestionsUser(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/pomelo-suggestions", query = query, reason = reason)
    /** Get Unique Username Eligibility — `POST /users/@me/pomelo-attempt` (resources_user) */
    suspend fun getUniqueUsernameEligibilityUser(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/pomelo-attempt", body = body, query = query, reason = reason)
    /** Create Unique Username — `POST /users/@me/pomelo` (resources_user) */
    suspend fun createUniqueUsername(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/pomelo", body = body, query = query, reason = reason)
    /** Get User Harvest — `GET /users/@me/harvest` (resources_user) */
    suspend fun getUserHarvest(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/harvest", query = query, reason = reason)
    /** Create User Harvest — `POST /users/@me/harvest` (resources_user) */
    suspend fun createUserHarvest(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/harvest", body = body, query = query, reason = reason)
    /** Get User Survey — `GET /users/@me/survey` (resources_user) */
    suspend fun getUserSurvey(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/survey", query = query, reason = reason)
    /** Acknowledge User Survey — `POST /users/@me/survey/{survey.id}/seen` (resources_user) */
    suspend fun acknowledgeUserSurvey(surveyId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/survey/${surveyId}/seen", body = body, query = query, reason = reason)
    /** Get User Notes — `GET /users/@me/notes` (resources_user) */
    suspend fun getUserNotes(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/notes", query = query, reason = reason)
    /** List User Affinities v2 — `GET /users/@me/affinities/v2/users` (resources_user) */
    suspend fun listUserAffinitiesV2(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/affinities/v2/users", query = query, reason = reason)
    /** List Guild Affinities — `GET /users/@me/affinities/guilds` (resources_user) */
    suspend fun listGuildAffinities(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/affinities/guilds", query = query, reason = reason)
    /** List Channel Affinities — `GET /users/@me/affinities/channels` (resources_user) */
    suspend fun listChannelAffinities(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/affinities/channels", query = query, reason = reason)
    /** Get Tutorial — `GET /tutorial` (resources_user) */
    suspend fun getTutorial(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/tutorial", query = query, reason = reason)
    /** Confirm Tutorial Indicator — `PUT /tutorial/indicators/{indicator}` (resources_user) */
    suspend fun confirmTutorialIndicator(indicator: String, body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/tutorial/indicators/${e(indicator)}", body = body, query = query, reason = reason)
    /** Suppress Tutorial — `POST /tutorial/indicators/suppress` (resources_user) */
    suspend fun suppressTutorial(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/tutorial/indicators/suppress", body = body, query = query, reason = reason)
    /** Leave HypeSquad Online — `DELETE /hypesquad/online` (resources_user) */
    suspend fun leaveHypeSquadOnline(query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/hypesquad/online", query = query, body = body, reason = reason)
    /** Submit Developer Portal CSAT Survey — `POST /dev-portal-csat-survey-response` (resources_user) */
    suspend fun submitDeveloperPortalCSATSurvey(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/dev-portal-csat-survey-response", body = body, query = query, reason = reason)
    /** Get User Premium Usage — `GET /users/@me/premium-usage` (resources_user) */
    suspend fun getUserPremiumUsage(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/premium-usage", query = query, reason = reason)
    /** Verify Age — `POST /age-verification/verify` (resources_user) */
    suspend fun verifyAge(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/age-verification/verify", body = body, query = query, reason = reason)
    /** Create User Identity Verification — `POST /users/@me/identity/verification` (resources_user) */
    suspend fun createUserIdentityVerification(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/identity/verification", body = body, query = query, reason = reason)
    /** Get User Identity Verification — `GET /users/@me/identity/verification` (resources_user) */
    suspend fun getUserIdentityVerification(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/identity/verification", query = query, reason = reason)

    // ===================== resources_voice =====================
    /** List Voice Regions — `GET /voice/regions` (resources_voice) */
    suspend fun listVoiceRegions(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/voice/regions", query = query, reason = reason)
    /** List Guild Voice Regions — `GET /guilds/{guild.id}/regions` (resources_voice) */
    suspend fun listGuildVoiceRegions(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/regions", query = query, reason = reason)
    /** Upload Voice Public Key — `PUT /voice/public-keys` (resources_voice) */
    suspend fun uploadVoicePublicKey(body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/voice/public-keys", body = body, query = query, reason = reason)
    /** Verify Voice Public Key — `POST /voice/{user.id}/match-public-key` (resources_voice) */
    suspend fun verifyVoicePublicKey(userId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/voice/${userId}/match-public-key", body = body, query = query, reason = reason)
    /** Get Current User Voice State — `GET /guilds/{guild.id}/voice-states/@me` (resources_voice) */
    suspend fun getCurrentUserVoiceState(guildId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/voice-states/@me", query = query, reason = reason)
    /** Get User Voice State — `GET /guilds/{guild.id}/voice-states/{user.id}` (resources_voice) */
    suspend fun getUserVoiceState(guildId: Long, userId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/guilds/${guildId}/voice-states/${userId}", query = query, reason = reason)
    /** Modify Current User Voice State — `PATCH /guilds/{guild.id}/voice-states/@me` (resources_voice) */
    suspend fun modifyCurrentUserVoiceState(guildId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/voice-states/@me", body = body, query = query, reason = reason)
    /** Modify User Voice State — `PATCH /guilds/{guild.id}/voice-states/{user.id}` (resources_voice) */
    suspend fun modifyUserVoiceState(guildId: Long, userId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/guilds/${guildId}/voice-states/${userId}", body = body, query = query, reason = reason)
    /** Send Voice Channel Effect — `POST /channels/{channel.id}/voice-channel-effects` (resources_voice) */
    suspend fun sendVoiceChannelEffect(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/${channelId}/voice-channel-effects", body = body, query = query, reason = reason)
    /** Send Custom Call Sound — `POST /channels/{channel.id}/custom-call-sounds` (resources_voice) */
    suspend fun sendCustomCallSound(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/channels/${channelId}/custom-call-sounds", body = body, query = query, reason = reason)
    /** Modify Stream — `PATCH /streams/{stream_key}/stream` (resources_voice) */
    suspend fun modifyStream(streamKey: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/streams/${e(streamKey)}/stream", body = body, query = query, reason = reason)
    /** Get Stream Preview — `GET /streams/{stream_key}/preview` (resources_voice) */
    suspend fun getStreamPreview(streamKey: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/streams/${e(streamKey)}/preview", query = query, reason = reason)
    /** Upload Stream Preview — `POST /streams/{stream_key}/preview` (resources_voice) */
    suspend fun uploadStreamPreview(streamKey: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/streams/${e(streamKey)}/preview", body = body, query = query, reason = reason)
    /** Upload Video Stream Preview — `POST /streams/{stream_key}/preview/video` (resources_voice) */
    suspend fun uploadVideoStreamPreview(streamKey: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/streams/${e(streamKey)}/preview/video", body = body, query = query, reason = reason)
    /** Broadcast Stream Notification — `POST /streams/{stream_key}/notify` (resources_voice) */
    suspend fun broadcastStreamNotification(streamKey: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/streams/${e(streamKey)}/notify", body = body, query = query, reason = reason)

    // ===================== resources_webhook =====================
    /** Get Webhook — `GET /webhooks/{webhook.id}` (resources_webhook) */
    suspend fun getWebhook(webhookId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/webhooks/${webhookId}", query = query, reason = reason)
    /** Get Webhook with Token — `GET /webhooks/{webhook.id}/{webhook.token}` (resources_webhook) */
    suspend fun getWebhookWithToken(webhookId: Long, webhookToken: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/webhooks/${webhookId}/${e(webhookToken)}", query = query, reason = reason)
    /** Modify Webhook — `PATCH /webhooks/{webhook.id}` (resources_webhook) */
    suspend fun modifyWebhook(webhookId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/webhooks/${webhookId}", body = body, query = query, reason = reason)
    /** Modify Webhook with Token — `PATCH /webhooks/{webhook.id}/{webhook.token}` (resources_webhook) */
    suspend fun modifyWebhookWithToken(webhookId: Long, webhookToken: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/webhooks/${webhookId}/${e(webhookToken)}", body = body, query = query, reason = reason)
    /** Delete Webhook with Token — `DELETE /webhooks/{webhook.id}/{webhook.token}` (resources_webhook) */
    suspend fun deleteWebhookWithToken(webhookId: Long, webhookToken: String, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/webhooks/${webhookId}/${e(webhookToken)}", query = query, body = body, reason = reason)
    /** Execute Webhook — `POST /webhooks/{webhook.id}/{webhook.token}` (resources_webhook) */
    suspend fun executeWebhook(webhookId: Long, webhookToken: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/webhooks/${webhookId}/${e(webhookToken)}", body = body, query = query, reason = reason)
    /** Get Service Webhook — `GET /webhooks/{webhook.id}/{webhook.token}/{webhook_service}` (resources_webhook) */
    suspend fun getServiceWebhook(webhookId: Long, webhookToken: String, webhookService: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/webhooks/${webhookId}/${e(webhookToken)}/${e(webhookService)}", query = query, reason = reason)
    /** Execute Service Webhook — `POST /webhooks/{webhook.id}/{webhook.token}/{webhook_service}` (resources_webhook) */
    suspend fun executeServiceWebhook(webhookId: Long, webhookToken: String, webhookService: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/webhooks/${webhookId}/${e(webhookToken)}/${e(webhookService)}", body = body, query = query, reason = reason)
    /** Get Webhook Message — `GET /webhooks/{webhook.id}/{webhook.token}/messages/{message.id}` (resources_webhook) */
    suspend fun getWebhookMessage(webhookId: Long, webhookToken: String, messageId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/webhooks/${webhookId}/${e(webhookToken)}/messages/${messageId}", query = query, reason = reason)
    /** Edit Webhook Message — `PATCH /webhooks/{webhook.id}/{webhook.token}/messages/{message.id}` (resources_webhook) */
    suspend fun editWebhookMessage(webhookId: Long, webhookToken: String, messageId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/webhooks/${webhookId}/${e(webhookToken)}/messages/${messageId}", body = body, query = query, reason = reason)
    /** Delete Webhook Message — `DELETE /webhooks/{webhook.id}/{webhook.token}/messages/{message.id}` (resources_webhook) */
    suspend fun deleteWebhookMessage(webhookId: Long, webhookToken: String, messageId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/webhooks/${webhookId}/${e(webhookToken)}/messages/${messageId}", query = query, body = body, reason = reason)

    // ===================== resources_widgets =====================
    /** Modify Profile Widgets — `PUT /users/@me/widgets` (resources_widgets) */
    suspend fun modifyProfileWidgets(body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/users/@me/widgets", body = body, query = query, reason = reason)
    /** Get Profile Widgets Suggested Games — `GET /users/@me/widgets/suggested-games` (resources_widgets) */
    suspend fun getProfileWidgetsSuggestedGames(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/widgets/suggested-games", query = query, reason = reason)
    /** List Bulk Application Identities — `POST /application-identities` (resources_widgets) */
    suspend fun listBulkApplicationIdentities(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/application-identities", body = body, query = query, reason = reason)
    /** Get User Application Profile — `GET /applications/{application.id}/users/{user.id}/identities/{external_user_id}/profile` (resources_widgets) */
    suspend fun getUserApplicationProfile(applicationId: Long, userId: Long, externalUserId: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/users/${userId}/identities/${e(externalUserId)}/profile", query = query, reason = reason)
    /** Modify User Application Profile — `PATCH /applications/{application.id}/users/{user.id}/identities/{external_user_id}/profile` (resources_widgets) */
    suspend fun modifyUserApplicationProfile(applicationId: Long, userId: Long, externalUserId: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/applications/${applicationId}/users/${userId}/identities/${e(externalUserId)}/profile", body = body, query = query, reason = reason)
    /** List User Application Identities — `GET /users/{user.id}/application-identities` (resources_widgets) */
    suspend fun listUserApplicationIdentities(userId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/${userId}/application-identities", query = query, reason = reason)
    /** Modify User Application Profile Config — `PATCH /users/@me/application-identities/{application.id}/{external_user_id}/config` (resources_widgets) */
    suspend fun modifyUserApplicationProfileConfig(applicationId: Long, externalUserId: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/users/@me/application-identities/${applicationId}/${e(externalUserId)}/config", body = body, query = query, reason = reason)
    /** List Featured Application Widget Configs — `GET /widget-configs/featured` (resources_widgets) */
    suspend fun listFeaturedApplicationWidgetConfigs(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/widget-configs/featured", query = query, reason = reason)
    /** Get Developer Application Widget Configs — `GET /widget-configs/developer` (resources_widgets) */
    suspend fun getDeveloperApplicationWidgetConfigs(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/widget-configs/developer", query = query, reason = reason)
    /** Get Layout Definitions — `GET /widget-configs/layout-definitions` (resources_widgets) */
    suspend fun getLayoutDefinitions(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/widget-configs/layout-definitions", query = query, reason = reason)
    /** List Application Widget Configs — `GET /applications/{application.id}/widget-configs` (resources_widgets) */
    suspend fun listApplicationWidgetConfigs(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/applications/${applicationId}/widget-configs", query = query, reason = reason)
    /** Create Application Widget Config — `POST /applications/{application.id}/widget-configs` (resources_widgets) */
    suspend fun createApplicationWidgetConfig(applicationId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/widget-configs", body = body, query = query, reason = reason)
    /** Delete Application Widget Config — `DELETE /applications/{application.id}/widget-configs/{widget_config.id}` (resources_widgets) */
    suspend fun deleteApplicationWidgetConfig(applicationId: Long, widgetConfigId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/applications/${applicationId}/widget-configs/${widgetConfigId}", query = query, body = body, reason = reason)
    /** Modify Application Widget Config — `PATCH /applications/{application.id}/widget-configs/{widget_config.id}` (resources_widgets) */
    suspend fun modifyApplicationWidgetConfig(applicationId: Long, widgetConfigId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PATCH", "/applications/${applicationId}/widget-configs/${widgetConfigId}", body = body, query = query, reason = reason)
    /** Publish Application Widget Config — `POST /applications/{application.id}/widget-configs/{widget_config.id}/publish` (resources_widgets) */
    suspend fun publishApplicationWidgetConfig(applicationId: Long, widgetConfigId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/widget-configs/${widgetConfigId}/publish", body = body, query = query, reason = reason)
    /** Unpublish Application Widget Config — `POST /applications/{application.id}/widget-configs/{widget_config.id}/unpublish` (resources_widgets) */
    suspend fun unpublishApplicationWidgetConfig(applicationId: Long, widgetConfigId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/applications/${applicationId}/widget-configs/${widgetConfigId}/unpublish", body = body, query = query, reason = reason)

    // ===================== topics_client-distribution =====================
    /** Get Latest Application Installer — `GET /download/{release_channel}` (topics_client-distribution) */
    suspend fun getLatestApplicationInstaller(releaseChannel: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/download/${e(releaseChannel)}", query = query, reason = reason)
    /** Get Application Updates — `GET /updates/{release_channel}` (topics_client-distribution) */
    suspend fun getApplicationUpdates(releaseChannel: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/updates/${e(releaseChannel)}", query = query, reason = reason)
    /** Get Native Module Versions — `GET /modules/{release_channel}/versions.json` (topics_client-distribution) */
    suspend fun getNativeModuleVersions(releaseChannel: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/modules/${e(releaseChannel)}/versions.json", query = query, reason = reason)
    /** Get Native Module — `GET /modules/{release_channel}/{module_name}/{module_version}` (topics_client-distribution) */
    suspend fun getNativeModule(releaseChannel: String, moduleName: String, moduleVersion: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/modules/${e(releaseChannel)}/${e(moduleName)}/${e(moduleVersion)}", query = query, reason = reason)
    /** Get Latest Distributed Application Installer — `GET /downloads/distributions/app/installers/latest` (topics_client-distribution) */
    suspend fun getLatestDistributedApplicationInstaller(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/downloads/distributions/app/installers/latest", query = query, reason = reason)
    /** Get Latest Distributed Application Manifest — `GET /updates/distributions/app/manifests/latest` (topics_client-distribution) */
    suspend fun getLatestDistributedApplicationManifest(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/updates/distributions/app/manifests/latest", query = query, reason = reason)

    // ===================== topics_cloud-uploads =====================
    /** Create Guild Product Attachments — `POST /guilds/{channel.id}/products/attachments` (topics_cloud-uploads) */
    suspend fun createGuildProductAttachments(channelId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${channelId}/products/attachments", body = body, query = query, reason = reason)
    /** Create Gravity Attachments — `POST /users/@me/gravity-attachments` (topics_cloud-uploads) */
    suspend fun createGravityAttachments(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/gravity-attachments", body = body, query = query, reason = reason)
    /** Delete Attachment — `DELETE /attachments/{cloud_attachment.upload_filename}` (topics_cloud-uploads) */
    suspend fun deleteAttachment(cloudAttachmentUploadFilename: String, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/attachments/${e(cloudAttachmentUploadFilename)}", query = query, body = body, reason = reason)
    /** Refresh Attachment URLs — `POST /attachments/refresh-urls` (topics_cloud-uploads) */
    suspend fun refreshAttachmentURLs(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/attachments/refresh-urls", body = body, query = query, reason = reason)

    // ===================== topics_email-verification =====================
    /** Verify Email Address — `POST /auth/verify` (topics_email-verification) */
    suspend fun verifyEmailAddress(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/verify", body = body, query = query, reason = reason)
    /** Resend Verification Email — `POST /auth/verify/resend` (topics_email-verification) */
    suspend fun resendVerificationEmail(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/verify/resend", body = body, query = query, reason = reason)
    /** Send Email Change Challenge — `PUT /users/@me/email` (topics_email-verification) */
    suspend fun sendEmailChangeChallenge(body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/users/@me/email", body = body, query = query, reason = reason)
    /** Verify Email Change Code — `POST /users/@me/email/verify-code` (topics_email-verification) */
    suspend fun verifyEmailChangeCode(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/email/verify-code", body = body, query = query, reason = reason)

    // ===================== topics_experiments =====================
    /** Get Experiment Assignments — `GET /experiments` (topics_experiments) */
    suspend fun getExperimentAssignments(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/experiments", query = query, reason = reason)
    /** Create Fingerprint — `POST /auth/fingerprint` (topics_experiments) */
    suspend fun createFingerprint(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/auth/fingerprint", body = body, query = query, reason = reason)
    /** Get Apex Experiment Assignments — `GET /apex/experiments` (topics_experiments) */
    suspend fun getApexExperimentAssignments(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/apex/experiments", query = query, reason = reason)
    /** Get Metadata for Apex Experiments — `GET /apex/experiments/metadata` (topics_experiments) */
    suspend fun getMetadataForApexExperiments(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/apex/experiments/metadata", query = query, reason = reason)

    // ===================== topics_oauth2 =====================
    /** Get Current Authorization Information — `GET /oauth2/@me` (topics_oauth2) */
    suspend fun getCurrentAuthorizationInformation(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/oauth2/@me", query = query, reason = reason)
    /** Get OpenID Connect Keys — `GET /oauth2/keys` (topics_oauth2) */
    suspend fun getOpenIDConnectKeys(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/oauth2/keys", query = query, reason = reason)
    /** Get OpenID User Information — `GET /oauth2/userinfo` (topics_oauth2) */
    suspend fun getOpenIDUserInformation(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/oauth2/userinfo", query = query, reason = reason)
    /** Get OAuth2 Device Code — `POST /oauth2/device/authorize` (topics_oauth2) */
    suspend fun getOAuth2DeviceCode(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/oauth2/device/authorize", body = body, query = query, reason = reason)
    /** Get OAuth2 Device Flow — `POST /oauth2/device/verify` (topics_oauth2) */
    suspend fun getOAuth2DeviceFlow(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/oauth2/device/verify", body = body, query = query, reason = reason)
    /** Finish OAuth2 Device Flow — `POST /oauth2/device/finish` (topics_oauth2) */
    suspend fun finishOAuth2DeviceFlow(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/oauth2/device/finish", body = body, query = query, reason = reason)
    /** Get OAuth2 Token — `POST /oauth2/token` (topics_oauth2) */
    suspend fun getOAuth2Token(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/oauth2/token", body = body, query = query, reason = reason)
    /** Revoke OAuth2 Token — `POST /oauth2/token/revoke` (topics_oauth2) */
    suspend fun revokeOAuth2Token(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/oauth2/token/revoke", body = body, query = query, reason = reason)
    /** Get Provisional Account Token — `POST /partner-sdk/token` (topics_oauth2) */
    suspend fun getProvisionalAccountToken(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/partner-sdk/token", body = body, query = query, reason = reason)
    /** Exchange Provisional Account Child Token — `POST /partner-sdk/child-token` (topics_oauth2) */
    suspend fun exchangeProvisionalAccountChildToken(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/partner-sdk/child-token", body = body, query = query, reason = reason)
    /** Get Provisional Account Token with Bot — `POST /partner-sdk/token/bot` (topics_oauth2) */
    suspend fun getProvisionalAccountTokenWithBot(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/partner-sdk/token/bot", body = body, query = query, reason = reason)
    /** Unmerge Provisional Account — `POST /partner-sdk/provisional-accounts/unmerge` (topics_oauth2) */
    suspend fun unmergeProvisionalAccount(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/partner-sdk/provisional-accounts/unmerge", body = body, query = query, reason = reason)
    /** Unmerge Provisional Account with Bot — `POST /partner-sdk/provisional-accounts/unmerge/bot` (topics_oauth2) */
    suspend fun unmergeProvisionalAccountWithBot(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/partner-sdk/provisional-accounts/unmerge/bot", body = body, query = query, reason = reason)
    /** Get OAuth2 Authorizations — `GET /oauth2/tokens` (topics_oauth2) */
    suspend fun getOAuth2Authorizations(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/oauth2/tokens", query = query, reason = reason)
    /** Get Application OAuth2 Authorizations — `GET /oauth2/applications/{application.id}/tokens` (topics_oauth2) */
    suspend fun getApplicationOAuth2Authorizations(applicationId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/oauth2/applications/${applicationId}/tokens", query = query, reason = reason)
    /** Preview OAuth2 Authorization — `GET /oauth2/authorize` (topics_oauth2) */
    suspend fun previewOAuth2Authorization(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/oauth2/authorize", query = query, reason = reason)
    /** Create OAuth2 Authorization — `POST /oauth2/authorize` (topics_oauth2) */
    suspend fun createOAuth2Authorization(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/oauth2/authorize", body = body, query = query, reason = reason)
    /** Get OAuth2 Authorization — `GET /oauth2/tokens/{token.id}` (topics_oauth2) */
    suspend fun getOAuth2Authorization(tokenId: Long, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/oauth2/tokens/${tokenId}", query = query, reason = reason)
    /** Delete OAuth2 Authorization — `DELETE /oauth2/tokens/{token.id}` (topics_oauth2) */
    suspend fun deleteOAuth2Authorization(tokenId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/oauth2/tokens/${tokenId}", query = query, body = body, reason = reason)

    // ===================== topics_phone-verification =====================
    /** Verify Phone Number — `POST /phone-verifications/verify` (topics_phone-verification) */
    suspend fun verifyPhoneNumber(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/phone-verifications/verify", body = body, query = query, reason = reason)
    /** Resend Verification Code — `POST /phone-verifications/resend` (topics_phone-verification) */
    suspend fun resendVerificationCode(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/phone-verifications/resend", body = body, query = query, reason = reason)
    /** Add Phone Number — `POST /users/@me/phone` (topics_phone-verification) */
    suspend fun addPhoneNumber(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/phone", body = body, query = query, reason = reason)
    /** Reverify Phone Number — `POST /users/@me/phone/reverify` (topics_phone-verification) */
    suspend fun reverifyPhoneNumber(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/phone/reverify", body = body, query = query, reason = reason)
    /** Remove Phone Number — `DELETE /users/@me/phone` (topics_phone-verification) */
    suspend fun removePhoneNumber(query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/@me/phone", query = query, body = body, reason = reason)

    // ===================== topics_push-notifications =====================
    /** Register Device — `POST /users/@me/devices` (topics_push-notifications) */
    suspend fun registerDevice(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/devices", body = body, query = query, reason = reason)
    /** Unregister Device — `DELETE /users/@me/devices` (topics_push-notifications) */
    suspend fun unregisterDevice(query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/users/@me/devices", query = query, body = body, reason = reason)
    /** Get Device Sync Token — `GET /users/@me/devices/sync-token` (topics_push-notifications) */
    suspend fun getDeviceSyncToken(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/users/@me/devices/sync-token", query = query, reason = reason)
    /** Sync Devices — `PUT /users/@me/devices/sync` (topics_push-notifications) */
    suspend fun syncDevices(body: Any? = null, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("PUT", "/users/@me/devices/sync", body = body, query = query, reason = reason)

    // ===================== topics_read-state =====================
    /** Acknowledge Guild Feature — `POST /guilds/{guild.id}/ack/{read_state.type}/{entity.id}` (topics_read-state) */
    suspend fun acknowledgeGuildFeature(guildId: Long, readStateType: String, entityId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/guilds/${guildId}/ack/${e(readStateType)}/${entityId}", body = body, query = query, reason = reason)
    /** Acknowledge User Feature — `POST /users/@me/{read_state.type}/{entity.id}/ack` (topics_read-state) */
    suspend fun acknowledgeUserFeature(readStateType: String, entityId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/users/@me/${e(readStateType)}/${entityId}/ack", body = body, query = query, reason = reason)
    /** Delete Read State — `DELETE /channels/{read_state.id}/messages/ack` (topics_read-state) */
    suspend fun deleteReadState(readStateId: Long, query: Map<String, Any?> = emptyMap(), body: Any? = null, reason: String? = null): Any? =
        Rest.request("DELETE", "/channels/${readStateId}/messages/ack", query = query, body = body, reason = reason)

    // ===================== topics_reports =====================
    /** Get Report Reasons — `GET /report` (topics_reports) */
    suspend fun getReportReasons(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/report", query = query, reason = reason)
    /** Create Report — `POST /report` (topics_reports) */
    suspend fun createReport(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/report", body = body, query = query, reason = reason)
    /** Get Report Options — `GET /report/options` (topics_reports) */
    suspend fun getReportOptions(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/report/options", query = query, reason = reason)
    /** Stage Report — `POST /reports/channels/{channel.id}/messages/{message.id}` (topics_reports) */
    suspend fun stageReport(channelId: Long, messageId: Long, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/reports/channels/${channelId}/messages/${messageId}", body = body, query = query, reason = reason)
    /** Create Staged Report — `POST /reports` (topics_reports) */
    suspend fun createStagedReport(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/reports", body = body, query = query, reason = reason)
    /** Get Report Menu — `GET /reporting/menu/{type}` (topics_reports) */
    suspend fun getReportMenu(type: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/reporting/menu/${e(type)}", query = query, reason = reason)
    /** Query Unauthenticated Report Eligibility — `GET /reporting/unauthenticated/experiment` (topics_reports) */
    suspend fun queryUnauthenticatedReportEligibility(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/reporting/unauthenticated/experiment", query = query, reason = reason, auth = false)
    /** Get Unauthenticated Report Capabilities — `GET /reporting/unauthenticated/capabilities` (topics_reports) */
    suspend fun getUnauthenticatedReportCapabilities(query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/reporting/unauthenticated/capabilities", query = query, reason = reason, auth = false)
    /** Get Unauthenticated Report Verification Code — `POST /reporting/unauthenticated/{type}/code` (topics_reports) */
    suspend fun getUnauthenticatedReportVerificationCode(type: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/reporting/unauthenticated/${e(type)}/code", body = body, query = query, reason = reason, auth = false)
    /** Verify Unauthenticated Report — `POST /reporting/unauthenticated/{type}/verify` (topics_reports) */
    suspend fun verifyUnauthenticatedReport(type: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/reporting/unauthenticated/${e(type)}/verify", body = body, query = query, reason = reason, auth = false)
    /** Get Unauthenticated Report Menu — `GET /reporting/unauthenticated/menu/{type}` (topics_reports) */
    suspend fun getUnauthenticatedReportMenu(type: String, query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("GET", "/reporting/unauthenticated/menu/${e(type)}", query = query, reason = reason, auth = false)
    /** Submit Unauthenticated Report Menu — `POST /reporting/unauthenticated/{type}` (topics_reports) */
    suspend fun submitUnauthenticatedReportMenu(type: String, body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/reporting/unauthenticated/${e(type)}", body = body, query = query, reason = reason, auth = false)
    /** Request Report Review — `POST /reporting/review` (topics_reports) */
    suspend fun requestReportReview(body: Any? = JSONObject(), query: Map<String, Any?> = emptyMap(), reason: String? = null): Any? =
        Rest.request("POST", "/reporting/review", body = body, query = query, reason = reason)
}
