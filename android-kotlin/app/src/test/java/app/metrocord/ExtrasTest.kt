package app.metrocord

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import app.metrocord.test.Env
import app.metrocord.test.Fx
import app.metrocord.ui.AppState
import app.metrocord.ui.HomeScreen
import app.metrocord.ui.MetrocordTheme
import app.metrocord.ui.Screen
import app.metrocord.ui.SummariesSheet
import app.metrocord.voice.Calls
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Telas e ações ligadas aos endpoints adicionados por último (conta, servidor, missões, apps, chamadas). */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h860dp-hdpi")
class ExtrasTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val s get() = Client.store

    @Before fun setUp() { Env.boot(); fixtures() }

    private fun settle(ms: Long = 700) { rule.waitForIdle(); Env.pump(ms); rule.waitForIdle() }
    private fun shot(name: String, ms: Long = 900) { settle(ms); File("build/shots").mkdirs(); captureScreenRoboImage("build/shots/$name.png") }
    private fun page(content: @Composable () -> Unit) = rule.setContent { MetrocordTheme { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) { Box(Modifier.fillMaxSize()) { content() } } } }
    private fun home(block: (AppState) -> Unit = {}): AppState { val app = AppState(); rule.setContent { MetrocordTheme { HomeScreen(app) } }; block(app); return app }
    private fun see(text: String, timeout: Long = 10_000) = Env.waitUntil(timeout, "\"$text\"") { rule.waitForIdle(); rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun sent(method: String, path: String, mark: Int) = Env.waitUntil(what = "$method $path") { Env.requestsSince(mark).any { it.method == method && it.path == path } }
    private fun body(method: String, path: String, mark: Int) = JSONObject(Env.requestsSince(mark).last { it.method == method && it.path == path }.body.ifBlank { "{}" })
    /** Diálogos com campo de texto: o cursor anima para sempre no Robolectric, então o relógio vira manual. */
    private fun manual() { rule.mainClock.autoAdvance = false }
    private fun tick(ms: Long = 600) { rule.mainClock.advanceTimeBy(ms); Env.pump(200); rule.mainClock.advanceTimeBy(100) }
    private fun shotNow(name: String) { tick(); File("build/shots").mkdirs(); captureScreenRoboImage("build/shots/$name.png") }
    private fun scrollIn(anchor: String, text: String) = rule.onNode(hasScrollToNodeAction() and hasAnyDescendant(hasText(anchor))).performScrollToNode(hasText(text))
    private fun now(daysAgo: Int = 0) = Fx.iso(System.currentTimeMillis() - daysAgo * 86_400_000L)

    private fun fixtures() {
        val f = Env.fake
        val g = Fx.GUILD
        f.on("GET", "/oauth2/tokens") { Fx.a(Fx.o("id" to "7001", "scopes" to Fx.a("identify", "guilds"), "application" to Fx.o("id" to "${Fx.BOT}", "name" to "MoonBot", "icon" to null))) }
        f.on("GET", "/users/@me/billing/subscriptions") { Fx.a(Fx.o("id" to "7101", "type" to 1, "status" to 1, "current_period_end" to now(-20), "items" to Fx.a(Fx.o("plan_id" to "511651880837840896")))) }
        f.on("GET", "/users/@me/guilds/premium/subscription-slots") { Fx.a(
            Fx.o("id" to "7201", "canceled" to false, "cooldown_ends_at" to null, "premium_guild_subscription" to Fx.o("id" to "7301", "guild_id" to "$g", "user_id" to "${Fx.ME}", "ended" to false)),
            Fx.o("id" to "7202", "canceled" to false, "cooldown_ends_at" to null, "premium_guild_subscription" to null),
        ) }
        f.on("GET", "/users/@me/entitlements/gift-codes") { Fx.a(Fx.o("code" to "presente123", "uses" to 0, "max_uses" to 1, "store_listing" to Fx.o("sku" to Fx.o("name" to "Nitro (1 mês)")))) }
        f.on("GET", "/users/@me/billing/payments") { Fx.a(Fx.o("id" to "7401", "amount" to 4999, "currency" to "brl", "status" to 1, "created_at" to now(10), "description" to "Nitro mensal")) }
        f.on("GET", "/entitlements/gift-codes/[^/]+") { Fx.o("code" to "abc", "uses" to 0, "max_uses" to 1, "redeemed" to false, "user" to Fx.u(Fx.ANNE), "subscription_plan" to Fx.o("name" to "Nitro Mensal")) }
        f.on("GET", "/safety-hub/@me") { Fx.o("account_standing" to Fx.o("state" to 200), "is_appeal_eligible" to true, "classifications" to Fx.a(
            Fx.o("id" to "7501", "description" to "Spam em mensagens diretas", "explainer_link" to "", "is_spam" to false, "is_coppa" to false, "appeal_status" to null, "appeal_ingestion_type" to 1,
                "actions" to Fx.a(Fx.o("id" to "1", "action_type" to 3, "descriptions" to Fx.a("Envio de DMs limitado por 7 dias"))), "max_expiration_time" to now(-7)),
        ), "guild_classifications" to Fx.a()) }
        f.on("GET", "/users/@me/invites") { Fx.a(Fx.o("code" to "amigo42", "uses" to 1, "max_uses" to 5, "expires_at" to now(-7), "type" to 2)) }
        f.on("GET", "/users/@me/email-settings") { Fx.o("categories" to Fx.o("social" to true, "communication" to true, "tips" to false, "updates_and_announcements" to false, "recommendations_and_events" to true, "family_center_digest" to false)) }
        f.on("GET", "/users/@me/harvest") { Fx.o("harvest_id" to "1", "status" to 3, "created_at" to now(40), "completed_at" to now(39)) }
        f.on("GET", "/family-center/@me") { Fx.o("linked_users" to Fx.a()) }
        f.on("GET", "/guilds/$g/requests") { Fx.o("total" to 1, "guild_join_requests" to Fx.a(Fx.o("id" to "7601", "user_id" to "${Fx.STRANGER}", "user" to Fx.u(Fx.STRANGER), "guild_id" to "$g",
            "created_at" to now(1), "application_status" to "SUBMITTED", "form_responses" to Fx.a(
                Fx.o("field_type" to "TERMS", "label" to "Li as regras", "response" to true),
                Fx.o("field_type" to "TEXT_INPUT", "label" to "Por que quer entrar?", "response" to "Gosto de astronomia"))))) }
        f.on("GET", "/guilds/$g/vanity-url") { Fx.o("code" to "moonlight", "uses" to 42) }
        f.on("GET", "/guilds/$g/widget") { Fx.o("enabled" to true, "channel_id" to "${Fx.GENERAL}") }
        f.on("GET", "/guilds/$g/welcome-screen") { Fx.o("description" to "Bem-vindo à Moonlight!", "welcome_channels" to Fx.a(Fx.o("channel_id" to "${Fx.GENERAL}", "description" to "Converse aqui", "emoji_name" to "💬", "emoji_id" to null))) }
        f.on("GET", "/guilds/$g/soundboard-sounds") { Fx.o("items" to Fx.a(Fx.o("sound_id" to "7701", "name" to "Buzina", "volume" to 0.8, "emoji_name" to "📯", "available" to true, "guild_id" to "$g"))) }
        f.on("GET", "/guilds/$g/premium/subscriptions") { Fx.a(Fx.o("id" to "7301", "user_id" to "${Fx.ANNE}", "user" to Fx.u(Fx.ANNE), "guild_id" to "$g", "ended" to false)) }
        f.on("GET", "/guilds/$g/analytics/engagement/overview") { Fx.a(*(6 downTo 0).map { d -> Fx.o("interval_start_timestamp" to now(d), "visitors" to 30 + d * 3, "communicators" to 10 + d, "messages" to 100 + d * 17, "speaking_minutes" to 20 * d) }.toTypedArray()) }
        f.on("GET", "/guilds/$g/analytics/growth-activation/overview") { Fx.a(*(6 downTo 0).map { d -> Fx.o("interval_start_timestamp" to now(d), "new_members" to d + 1, "new_communicators" to d / 2) }.toTypedArray()) }
        f.on("GET", "/quests/@me") { Fx.o("quests" to Fx.a(
            Fx.o("id" to "7801", "config" to Fx.o("expires_at" to now(-14), "messages" to Fx.o("quest_name" to "Missão Estelar", "game_publisher" to "Estúdio Lua", "game_title" to "Estelar"),
                "rewards_config" to Fx.o("platforms" to Fx.a(0), "rewards" to Fx.a(Fx.o("type" to 4, "messages" to Fx.o("name" to "700 Orbs")))),
                "task_config" to Fx.o("tasks" to Fx.o("WATCH_VIDEO_ON_MOBILE" to Fx.o("type" to "WATCH_VIDEO_ON_MOBILE", "target" to 900)))),
                "user_status" to null),
            Fx.o("id" to "7802", "config" to Fx.o("expires_at" to now(-3), "messages" to Fx.o("quest_name" to "Jogue 15 minutos", "game_publisher" to "Pixel Co."),
                "rewards_config" to Fx.o("platforms" to Fx.a(0), "rewards" to Fx.a(Fx.o("type" to 3, "messages" to Fx.o("name" to "Decoração de avatar")))),
                "task_config" to Fx.o("tasks" to Fx.o("PLAY_ON_DESKTOP" to Fx.o("type" to "PLAY_ON_DESKTOP", "target" to 900)))),
                "user_status" to Fx.o("enrolled_at" to now(1), "completed_at" to now(0), "claimed_at" to null, "progress" to Fx.o("PLAY_ON_DESKTOP" to Fx.o("value" to 900)))),
        )) }
        f.on("GET", "/application-directory-static/search") { Fx.o("type" to 1, "result_count" to 1, "results" to Fx.a(Fx.o("type" to 1, "data" to Fx.o("id" to "7901", "name" to "Rádio Lua",
            "description" to "Toca música no canal de voz", "icon" to null, "install_params" to Fx.o("scopes" to Fx.a("bot", "applications.commands"), "permissions" to "3145728"),
            "integration_types_config" to Fx.o("0" to Fx.o(), "1" to Fx.o()))))) }
        f.on("GET", "/channels/${Fx.GENERAL}/summaries") { Fx.o("summaries" to Fx.a(Fx.o("id" to "7951", "topic" to "Planejamento do evento", "summ_short" to "Decidiram fazer a observação no sábado",
            "count" to 24, "people" to Fx.a("${Fx.ANNE}", "${Fx.LOOPY}"), "start_id" to "${Fx.sf(50.0)}", "end_id" to "${Fx.sf(40.0)}", "unsafe" to false))) }
        f.on("GET", "/stage-instances/\\d+") { Fx.o("id" to "1", "channel_id" to "${Fx.STAGE}", "topic" to "Noite de perguntas", "privacy_level" to 2) }
    }

    // ---------------------------------------------------------------- conta


    @Test fun authorizedApps() {
        val mark = Env.fake.requests.size
        page { app.metrocord.ui.AuthorizedAppsPage() }
        see("MoonBot"); shot("a1_apps_autorizados")
        rule.onNodeWithText("Revogar").performClick(); settle(300)
        rule.onAllNodesWithText("Revogar").onLast().performClick()
        sent("DELETE", "/oauth2/tokens/7001", mark)
    }

    @Test fun nitro() {
        val mark = Env.fake.requests.size
        page { app.metrocord.ui.NitroPage() }
        see("Impulso livre"); shot("a2_nitro", 1200)
        // Aplica o impulso livre no servidor.
        rule.onNodeWithText("Impulso livre").performClick(); settle(300)
        rule.onAllNodesWithText("Moonlight").onLast().performClick()
        sent("PUT", "/guilds/${Fx.GUILD}/premium/subscriptions", mark)
        assertEquals("7202", body("PUT", "/guilds/${Fx.GUILD}/premium/subscriptions", mark).getJSONArray("user_premium_guild_subscription_slot_ids").getString(0))
    }

    @Test fun redeemGift() {
        page { app.metrocord.ui.NitroPage() }
        see("Impulso livre")
        // Só abre o diálogo: digitar num campo dentro de diálogo trava a sincronização do Robolectric.
        manual()
        rule.onNodeWithText("Resgatar código de presente").performClick()
        shotNow("a3_resgatar_presente")
    }

    @Test fun standing() {
        val mark = Env.fake.requests.size
        page { app.metrocord.ui.StandingPage() }
        see("Spam em mensagens diretas"); shot("a4_situacao_conta")
        manual()
        rule.onNodeWithText("Pedir revisão").performClick(); tick()
        shotNow("a4b_pedir_revisao")
        rule.onNodeWithText("Enviar").performClick()
        sent("PUT", "/safety-hub/request-review/7501", mark)
    }

    @Test fun friendInvites() {
        page { app.metrocord.ui.FriendInvitesPage() }
        see("discord.gg/amigo42"); shot("a5_links_amizade")
    }

    @Test fun emailSettings() {
        val mark = Env.fake.requests.size
        page { app.metrocord.ui.EmailSettingsPage() }
        see("Dicas", 5_000); shot("a6_emails")
        rule.onAllNodes(androidx.compose.ui.test.isToggleable()).get(2).performClick()
        sent("PATCH", "/users/@me/email-settings", mark)
    }

    @Test fun settingsListHasNewPages() {
        home { it.push(Screen.Settings) }; settle()
        listOf("Aplicativos autorizados", "Nitro, impulsos e presentes", "Situação da conta", "Links de amizade", "E-mails").forEach { scrollIn("Minha conta", it); see(it) }
        scrollIn("Minha conta", "Avançado"); rule.onNodeWithText("Avançado").performClick(); settle()
        see("Explorador da API")
    }

    // ------------------------------------------------------------- servidor

    @Test fun joinRequests() {
        val mark = Env.fake.requests.size
        page { app.metrocord.ui.JoinRequestsPage(Fx.GUILD) }
        see("Gosto de astronomia"); shot("b1_solicitacoes")
        rule.onNodeWithContentDescription("Aprovar").performClick()
        sent("PATCH", "/guilds/${Fx.GUILD}/requests/id/7601", mark)
        assertEquals("APPROVED", body("PATCH", "/guilds/${Fx.GUILD}/requests/id/7601", mark).getString("action"))
    }

    @Test fun community() {
        page { app.metrocord.ui.CommunityPage(s.guilds[Fx.GUILD]!!) }
        see("Bem-vindo à Moonlight", 5_000); shot("b2_comunidade", 1200)
    }

    @Test fun soundboardAdmin() {
        page { app.metrocord.ui.SoundboardAdminPage(Fx.GUILD) }
        see("Buzina"); shot("b3_soundboard")
    }

    @Test fun boosts() {
        page { app.metrocord.ui.BoostsPage(s.guilds[Fx.GUILD]!!) }
        see("Ativo"); shot("b4_impulsos")
    }

    @Test fun analytics() {
        page { app.metrocord.ui.AnalyticsPage(Fx.GUILD) }
        see("Visitantes"); see("Novos membros"); shot("b5_estatisticas", 1200)
    }

    @Test fun guildSettingsHasNewPages() {
        home { it.selectGuild(Fx.GUILD); it.push(Screen.GuildSettings(Fx.GUILD)) }; settle()
        listOf("Solicitações de entrada", "Segurança, link, widget e boas-vindas", "Soundboard", "Impulsos", "Estatísticas").forEach { scrollIn("Cargos", it); see(it) }
    }

    // ------------------------------------------------------- missões e apps

    @Test fun quests() {
        val mark = Env.fake.requests.size
        home { it.push(Screen.Quests) }
        see("Missão Estelar"); shot("c1_missoes", 1500)
        rule.onNodeWithText("Aceitar missão").performClick()
        sent("POST", "/quests/7801/enroll", mark)
        rule.onNodeWithText("Resgatar recompensa").performClick()
        sent("POST", "/quests/7802/claim-reward", mark)
        assertEquals(0, body("POST", "/quests/7802/claim-reward", mark).getInt("platform"))
    }

    @Test fun appDirectory() {
        val mark = Env.fake.requests.size
        home { it.push(Screen.Apps(Fx.GUILD)) }
        see("Rádio Lua"); shot("c2_diretorio_apps")
        rule.onNodeWithText("Rádio Lua").performClick(); settle(300)
        shot("c3_adicionar_app")
        rule.onNodeWithText("Adicionar a um servidor").performClick()
        sent("POST", "/oauth2/authorize", mark)
        val b = body("POST", "/oauth2/authorize", mark)
        assertEquals("${Fx.GUILD}", b.getString("guild_id")); assertEquals("3145728", b.getString("permissions"))
    }

    @Test fun apiExplorer() {
        val mark = Env.fake.requests.size
        page { app.metrocord.ui.ApiExplorerScreen(AppState()) }; settle()
        shot("c4_explorador_api")
        rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction()).onFirst().performTextInput("/users/@me/affinities/users")
        settle(300)
        rule.onNodeWithText("GET /users/@me/affinities/users").performClick(); settle(300)
        rule.onNodeWithText("Enviar").performClick()
        sent("GET", "/users/@me/affinities/users", mark)
        shot("c5_explorador_resposta")
    }

    @Test fun summaries() {
        page { SummariesSheet(AppState(), Fx.GENERAL) {} }
        see("Planejamento do evento"); shot("c6_resumos")
    }

    // -------------------------------------------------------------- chamadas

    private fun withCalls(block: () -> Unit) {
        org.robolectric.Shadows.shadowOf(rule.activity.application).grantPermissions(android.Manifest.permission.RECORD_AUDIO)
        Calls.forceSupported = true
        try { block() } finally { rule.runOnUiThread { Calls.leave() }; Calls.forceSupported = false }
    }

    @Test fun callActions() = withCalls {
        val mark = Env.fake.requests.size
        val app = home { it.openChannel(Fx.GENERAL) }
        rule.runOnUiThread { Calls.join(Fx.GUILD, Fx.VOICE); app.push(Screen.Call) }
        see("Soundboard"); shot("d1_chamada_acoes")
        rule.onAllNodesWithText("🔥").onLast().performClick()
        sent("POST", "/channels/${Fx.VOICE}/voice-channel-effects", mark)
        assertEquals("🔥", body("POST", "/channels/${Fx.VOICE}/voice-channel-effects", mark).getString("emoji_name"))
        rule.onNodeWithText("Soundboard").performClick()
        see("Buzina"); shot("d2_soundboard")
        rule.onNodeWithText("Buzina").performClick()
        sent("POST", "/channels/${Fx.VOICE}/send-soundboard-sound", mark)
        assertEquals("7701", body("POST", "/channels/${Fx.VOICE}/send-soundboard-sound", mark).getString("sound_id"))
    }

    @Test fun stageRaiseHand() = withCalls {
        val mark = Env.fake.requests.size
        val app = home { it.openChannel(Fx.GENERAL) }
        rule.runOnUiThread { Calls.join(Fx.GUILD, Fx.STAGE); app.push(Screen.Call) }
        // No palco, quem entra começa como ouvinte (suppress).
        Env.fake.dispatch("VOICE_STATE_UPDATE", Fx.o("guild_id" to "${Fx.GUILD}", "channel_id" to "${Fx.STAGE}", "user_id" to "${Fx.ME}", "session_id" to "x",
            "self_mute" to false, "self_deaf" to false, "mute" to false, "deaf" to false, "suppress" to true, "request_to_speak_timestamp" to null))
        see("Noite de perguntas"); see("Pedir para falar"); shot("d3_palco")
        rule.onNodeWithText("Pedir para falar").performClick()
        sent("PATCH", "/guilds/${Fx.GUILD}/voice-states/@me", mark)
        assertTrue(body("PATCH", "/guilds/${Fx.GUILD}/voice-states/@me", mark).has("request_to_speak_timestamp"))
    }
}
