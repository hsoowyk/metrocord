package app.metrocord

import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasScrollToNodeAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.onRoot
import app.metrocord.data.Message
import app.metrocord.test.Env
import app.metrocord.test.Fx
import app.metrocord.ui.AppState
import app.metrocord.ui.HomeScreen
import app.metrocord.ui.LoginScreen
import app.metrocord.ui.MetrocordTheme
import app.metrocord.ui.Overlay
import app.metrocord.ui.Screen
import app.metrocord.voice.Calls
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Abre cada tela do app contra o servidor falso e salva uma captura em app/build/shots/.
 * Falha se alguma tela lançar exceção ao compor.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h860dp-hdpi")
class ScreensTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val s get() = Client.store
    private var lastApp: AppState? = null

    @Before fun setUp() { Env.boot() }

    private fun settle(ms: Long = 700) {
        rule.waitForIdle(); Env.pump(ms); rule.waitForIdle()
    }

    private fun shot(name: String, ms: Long = 700) {
        settle(ms)
        File("build/shots").mkdirs()
        captureScreenRoboImage("build/shots/$name.png")
    }

    private fun home(block: (AppState) -> Unit = {}): AppState {
        val app = AppState()
        lastApp = app
        rule.setContent { MetrocordTheme { HomeScreen(app) } }
        block(app)
        return app
    }

    private fun msg(channel: Long, pred: (Message) -> Boolean): Message {
        Env.waitUntil(what = "mensagens de $channel") { s.messagesOf(channel).any(pred) }
        return s.messagesOf(channel).first(pred)
    }

    @Test fun login() {
        rule.setContent { MetrocordTheme { LoginScreen() } }
        shot("01_login")
        rule.onNodeWithText("E-mail ou telefone").performTextInput("eu@example.com")
        rule.onNodeWithText("Senha").performTextInput("mfa")
        rule.onNodeWithText("Entrar").performClick()
        Env.waitUntil(what = "tela de MFA") { rule.onAllNodesWithText("Autenticação em duas etapas").fetchSemanticsNodes().isNotEmpty() }
        shot("02_login_mfa")
    }

    @Test fun loginError() {
        rule.setContent { MetrocordTheme { LoginScreen() } }
        rule.onNodeWithText("E-mail ou telefone").performTextInput("eu@example.com")
        rule.onNodeWithText("Senha").performTextInput("errada")
        rule.onNodeWithText("Entrar").performClick()
        Env.waitUntil(what = "erro de login") { rule.onAllNodesWithText("Login ou senha inválidos.").fetchSemanticsNodes().isNotEmpty() }
        shot("03_login_erro")
    }

    @Test fun drawerDms() { home { it.selectGuild(null); it.tab = 0 }; shot("10_aba_servidores_dms") }
    @Test fun tabMessages() { home { it.tab = 1 }; shot("13_aba_mensagens") }
    @Test fun tabNotifications() { home { it.tab = 2 }; shot("14_aba_notificacoes", 1200) }
    @Test fun tabYou() { home { it.tab = 3 }; shot("15_aba_voce", 1200) }

    @Test fun swipeToReply() {
        home { it.openChannel(Fx.GENERAL) }
        msg(Fx.GENERAL) { it.content == "eu sei! manda aí" }
        settle()
        rule.onNodeWithText("eu sei! manda aí").performTouchInput { swipeLeft(startX = centerX + 200f, endX = centerX - 400f, durationMillis = 300) }
        settle(300)
        rule.onAllNodesWithText("Respondendo", substring = true).fetchSemanticsNodes().let { assert(it.isNotEmpty()) { "deslizar para a esquerda deveria responder" } }
        shot("27_deslizar_responder")
    }

    @Test fun swipeBack() {
        val app = home { it.openChannel(Fx.GENERAL) }
        msg(Fx.GENERAL) { true }
        settle()
        rule.onRoot().performTouchInput { swipeRight(startX = 40f, endX = width * 0.9f, durationMillis = 300) }
        settle(500)
        assert(app.drawerOpen) { "deslizar para a direita deveria voltar para a lista" }
    }
    @Test fun drawerGuild() { home { it.selectGuild(Fx.GUILD); it.tab = 0 }; shot("11_aba_servidores_canais") }
    @Test fun friends() { home { it.openFriends() }; shot("12_amigos") }

    @Test fun chatGuild() { home { it.openChannel(Fx.GENERAL) }; msg(Fx.GENERAL) { true }; shot("20_chat_servidor", 2500); File("build/shots/log_chat.txt").writeText(app.metrocord.Log.entries.joinToString("\n")) }
    @Test fun chatDm() { home { it.openChannel(Fx.DM_ANNE) }; msg(Fx.DM_ANNE) { true }; shot("21_chat_dm", 1200) }
    @Test fun chatGroup() { home { it.openChannel(Fx.GROUP) }; msg(Fx.GROUP) { true }; shot("22_chat_grupo") }
    @Test fun chatThread() { home { it.openChannel(Fx.THREAD) }; msg(Fx.THREAD) { true }; shot("23_chat_thread") }
    @Test fun forum() { home { it.openChannel(Fx.FORUM) }; shot("24_forum", 1200) }
    @Test fun messageRequest() { home { it.openChannel(Fx.DM_REQUEST) }; shot("25_pedido_mensagem") }

    @Test fun typingAndSend() {
        home { it.openChannel(Fx.GENERAL) }
        msg(Fx.GENERAL) { true }
        Env.fake.dispatch("TYPING_START", Fx.o("channel_id" to "${Fx.GENERAL}", "guild_id" to "${Fx.GUILD}", "user_id" to "${Fx.LOOPY}", "timestamp" to System.currentTimeMillis() / 1000))
        rule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextInput("@an")
        shot("26_autocomplete_e_digitando")
    }

    @Test fun profile() { home { it.openChannel(Fx.DM_ANNE); it.show(Overlay.Profile(Fx.ANNE, null)) }; shot("30_perfil", 1500) }
    @Test fun profileMember() { home { it.openChannel(Fx.GENERAL); it.show(Overlay.Profile(Fx.ANNE, Fx.GUILD)) }; shot("31_perfil_membro", 1500) }
    @Test fun myProfile() { home { it.show(Overlay.Profile(Fx.ME, null)) }; shot("32_meu_perfil", 1200) }
    @Test fun messageMenu() { val app = home { it.openChannel(Fx.GENERAL) }; app.show(Overlay.MessageMenu(msg(Fx.GENERAL) { it.content == "olha esse gato" })); shot("33_menu_mensagem") }
    @Test fun reactions() { val app = home { it.openChannel(Fx.GENERAL) }; app.show(Overlay.Reactions(msg(Fx.GENERAL) { it.poll != null })); shot("34_reacoes") }
    @Test fun forward() { val app = home { it.openChannel(Fx.GENERAL) }; app.show(Overlay.Forward(msg(Fx.GENERAL) { it.content == "olha esse gato" })); shot("35_encaminhar") }
    @Test fun imageViewer() { home { it.openChannel(Fx.GENERAL); it.show(Overlay.Image(listOf("${Env.fake.cdn}/attachments/1/2/gato.png"), 0)) }; shot("36_imagem", 1200) }
    @Test fun invite() { home { it.show(Overlay.Invite("moon123")) }; shot("37_convite", 1200) }
    @Test fun addServer() { home { it.show(Overlay.AddServer) }; shot("38_adicionar_servidor") }
    @Test fun status() { home { it.show(Overlay.Status) }; shot("39_status") }
    @Test fun guildMenu() { home { it.selectGuild(Fx.GUILD); it.show(Overlay.GuildMenu(Fx.GUILD)) }; shot("40_menu_servidor") }
    @Test fun channelMenu() { home { it.openChannel(Fx.GENERAL); it.show(Overlay.ChannelMenu(Fx.GENERAL)) }; shot("41_menu_canal") }
    @Test fun notifications() { home { it.openChannel(Fx.GENERAL); it.show(Overlay.Notifications(Fx.GUILD, Fx.GENERAL)) }; shot("42_notificacoes") }
    @Test fun createChannel() {
        // Diálogo com campo de texto: o cursor anima para sempre no Robolectric, então o relógio é manual.
        home { it.selectGuild(Fx.GUILD) }
        settle()
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { }
        val app = AppState()
        Client.store.channels[Fx.GENERAL]
        rule.mainClock.advanceTimeBy(500)
        lastApp?.show(Overlay.CreateChannel(Fx.GUILD, Fx.CAT_TEXT))
        rule.mainClock.advanceTimeBy(1000)
        Env.pump(300)
        rule.mainClock.advanceTimeBy(500)
        File("build/shots").mkdirs(); captureScreenRoboImage("build/shots/43_criar_canal.png")
        app.hashCode()
    }
    @Test fun newGroup() { home { it.show(Overlay.NewGroup()) }; shot("44_novo_grupo") }

    @Test fun search() { home { it.openChannel(Fx.GENERAL); it.push(Screen.Search(Fx.GUILD, null)) }; shot("50_busca") }
    @Test fun pins() { home { it.openChannel(Fx.GENERAL); it.push(Screen.Pins(Fx.GENERAL)) }; shot("51_fixadas", 1000) }
    @Test fun mentions() { home { it.push(Screen.Mentions) }; shot("52_mencoes", 1000) }
    @Test fun saved() { home { it.push(Screen.Saved) }; shot("53_salvas") }
    @Test fun threads() { home { it.openChannel(Fx.GENERAL); it.push(Screen.Threads(Fx.GENERAL)) }; shot("54_threads", 1000) }
    @Test fun members() { home { it.openChannel(Fx.GENERAL); it.push(Screen.Members(Fx.GUILD, Fx.GENERAL)) }; shot("55_membros") }
    @Test fun events() { home { it.selectGuild(Fx.GUILD); it.push(Screen.Events(Fx.GUILD)) }; shot("56_eventos") }
    @Test fun discover() { home { it.push(Screen.Discover) }; shot("57_explorar", 1000) }
    @Test fun messageRequests() { home { it.push(Screen.MessageRequests) }; shot("58_pedidos") }

    @Test fun settings() {
        home { it.push(Screen.Settings) }
        shot("60_config")
        listOf("Minha conta", "Perfil", "Privacidade e segurança", "Dispositivos", "Conexões", "Aparência", "Notificações", "Avançado", "Sobre").forEachIndexed { i, page ->
            rule.onAllNodesWithText(page).onFirstSafe()?.performClick() ?: return@forEachIndexed
            shot("6${i + 1}_config_${page.lowercase().replace(' ', '_')}", 900)
            back()
        }
    }

    @Test fun guildSettings() {
        home { it.selectGuild(Fx.GUILD); it.push(Screen.GuildSettings(Fx.GUILD)) }
        shot("70_servidor_config")
        listOf("Visão geral", "Cargos", "Membros", "Banimentos", "Convites", "Emojis", "Webhooks", "AutoMod", "Registro de auditoria", "Remover inativos").forEachIndexed { i, page ->
            rule.onAllNodesWithText(page).onFirstSafe()?.performClick() ?: return@forEachIndexed
            shot("7${i}_servidor_${page.lowercase().replace(' ', '_')}", 900)
            back()
        }
    }

    @Test fun logs() {
        home { it.push(Screen.Logs) }
        shot("85_depuracao_logs")
        rule.onNodeWithText("Estado").performClick()
        shot("86_depuracao_estado")
    }

    @Test fun crashDialog() {
        rule.setContent { MetrocordTheme { app.metrocord.ui.CrashReportDialog("java.lang.IllegalStateException: teste\n\tat app.metrocord.Exemplo.kt:1") {} } }
        shot("87_relatorio_crash")
    }

    @Test fun channelSettings() { home { it.openChannel(Fx.GENERAL); it.push(Screen.ChannelSettings(Fx.GENERAL)) }; shot("80_canal_config") }

    private fun gifFixtures() {
        Env.fake.on("GET", "/gifs/trending") { Fx.o("categories" to Fx.a(Fx.o("name" to "feliz", "src" to "CDN/c.png"), Fx.o("name" to "triste", "src" to "CDN/d.png")), "gifs" to Fx.a()) }
        Env.fake.on("GET", "/gifs/search") { Fx.a(Fx.o("id" to "1", "url" to "https://tenor.com/view/gato-1", "src" to "x.mp4", "gif_src" to "x.gif", "preview" to "CDN/p.png", "width" to 200, "height" to 120)) }
    }

    @Test fun gifSheet() {
        gifFixtures()
        home { it.openChannel(Fx.GENERAL) }
        msg(Fx.GENERAL) { true }
        rule.onNodeWithContentDescription("GIFs e figurinhas").performClick()
        shot("94_gifs_categorias", 1000)
    }

    @Test fun gifAndStickerPicker() {
        // Conteúdo da folha testado direto: os nós de uma folha modal não ficam acessíveis no Robolectric.
        gifFixtures()
        var sent: String? = null
        var sticker: Long? = null
        rule.setContent { MetrocordTheme { androidx.compose.material3.Surface { app.metrocord.ui.GifStickerContent(Fx.GUILD, { sent = it }, { sticker = it }) } } }
        settle(800)
        rule.onNodeWithText("feliz").performClick()
        Env.waitUntil(what = "resultados de GIF") { rule.waitForIdle(); rule.onAllNodesWithContentDescription("GIF 1").fetchSemanticsNodes().isNotEmpty() }
        shot("95_gifs_resultados", 1200)
        rule.onNodeWithContentDescription("GIF 1").performClick()
        assertEquals("https://tenor.com/view/gato-1", sent)
        rule.onNodeWithText("Figurinhas").performClick()
        shot("96_figurinhas")
        rule.onNodeWithContentDescription("Gato").performClick()
        assertEquals(5101L, sticker)
    }

    @Test fun micButtonWhenEmpty() {
        home { it.openChannel(Fx.GENERAL) }
        msg(Fx.GENERAL) { true }
        rule.onNodeWithContentDescription("Gravar mensagem de voz").assertExists()
    }

    @Test fun twoFactor() {
        home { it.push(Screen.TwoFactor) }
        shot("97_2fa")
        // Diálogo com campo de texto: relógio manual (o cursor anima para sempre no Robolectric).
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Ativar app autenticador").performClick()
        rule.mainClock.advanceTimeBy(800); Env.pump(200); rule.mainClock.advanceTimeBy(300)
        File("build/shots").mkdirs(); captureScreenRoboImage("build/shots/98_2fa_senha.png")
    }

    @Test fun mfaPrompt() {
        val d = kotlinx.coroutines.CompletableDeferred<Pair<String, String>?>()
        try {
            rule.setContent { MetrocordTheme { app.metrocord.ui.MfaPromptDialog() } }
            settle(100)
            // Campo de texto: relógio manual e nenhuma sincronização depois que o diálogo aparece.
            rule.mainClock.autoAdvance = false
            rule.runOnUiThread { Client.mfaPrompt = Client.MfaPrompt(listOf("totp", "backup", "webauthn"), d) }
            rule.mainClock.advanceTimeBy(800); Env.pump(100); rule.mainClock.advanceTimeBy(300)
            File("build/shots").mkdirs(); captureScreenRoboImage("build/shots/99_mfa_pedido.png")
        } finally {
            d.complete(null)
            rule.runOnUiThread { Client.mfaPrompt = null }
        }
    }

    @Test fun channelPermissions() {
        home { it.openChannel(Fx.GENERAL); it.push(Screen.ChannelSettings(Fx.GENERAL)) }
        settle()
        rule.onNode(hasScrollToNodeAction() and hasAnyDescendant(hasText("Salvar"))).performScrollToNode(hasText("Adicionar cargo ou membro"))
        rule.onNodeWithText("Adicionar cargo ou membro").performClick()
        shot("9a_permissoes_adicionar")
        rule.onAllNodesWithText("@everyone").onFirst().performClick()
        shot("9b_permissoes_editor")
    }

    @Test fun onboarding() {
        Env.fake.on("GET", "/guilds/\\d+/onboarding") {
            Fx.o("guild_id" to "${Fx.GUILD}", "enabled" to true, "mode" to 0, "default_channel_ids" to Fx.a(), "responses" to Fx.a("12"),
                "prompts" to Fx.a(Fx.o("id" to "5", "type" to 0, "title" to "Do que você gosta?", "single_select" to false, "required" to true, "in_onboarding" to true,
                    "options" to Fx.a(Fx.o("id" to "11", "title" to "Jogos", "emoji" to Fx.o("name" to "🎮"), "role_ids" to Fx.a(), "channel_ids" to Fx.a()),
                        Fx.o("id" to "12", "title" to "Música", "emoji" to Fx.o("name" to "🎵"), "role_ids" to Fx.a(), "channel_ids" to Fx.a())))))
        }
        home { it.push(Screen.Onboarding(Fx.GUILD)) }
        shot("9c_integracao", 1000)
    }

    @Test fun memberVerification() {
        Env.fake.on("GET", "/guilds/\\d+/member-verification") {
            Fx.o("version" to "2026-01-01T00:00:00+00:00", "description" to "Bem-vindo!", "form_fields" to Fx.a(
                Fx.o("field_type" to "TERMS", "label" to "Leia as regras", "required" to true, "values" to Fx.a("Respeite todos", "Sem spam")),
                Fx.o("field_type" to "MULTIPLE_CHOICE", "label" to "Como chegou aqui?", "required" to false, "choices" to Fx.a("Amigo", "Site"))))
        }
        rule.setContent { MetrocordTheme { app.metrocord.ui.MemberVerificationDialog(Fx.GUILD) {} } }
        shot("9d_verificacao_membro", 1000)
        rule.onNodeWithText("Li e aceito as regras").performClick()
        val mark = Env.fake.requests.size
        rule.onNodeWithText("Enviar").performClick()
        Env.waitUntil(what = "pedido enviado") { Env.requestsSince(mark).any { it.method == "PUT" && it.path.endsWith("/requests/@me") } }
    }

    @Test fun loginQr() {
        rule.setContent { MetrocordTheme { LoginScreen() } }
        settle()
        rule.onNodeWithText("QR code").performClick()
        Env.waitUntil(20_000, "QR code ou conta escaneada") { rule.waitForIdle(); rule.onAllNodesWithText("Confirme o login no outro aparelho.").fetchSemanticsNodes().isNotEmpty() || rule.onAllNodesWithText("Escaneie", substring = true).fetchSemanticsNodes().isNotEmpty() }
        shot("9e_login_qr", 300)
    }

    @Test fun accountsSheetContent() {
        Env.waitUntil(what = "conta salva") { Client.accounts.isNotEmpty() }
        rule.setContent { MetrocordTheme { androidx.compose.material3.Surface { app.metrocord.ui.AccountsContent({}, {}, {}) } } }
        shot("9f_contas")
        rule.onNodeWithText("Adicionar conta").assertExists()
    }

    @Test fun remoteAuthApprove() {
        val mark = Env.fake.requests.size
        rule.setContent { MetrocordTheme { app.metrocord.ui.RemoteAuthApproveDialog("fp123") {} } }
        Env.waitUntil(what = "handshake") { rule.waitForIdle(); rule.onAllNodesWithText("Entrar").fetchSemanticsNodes().isNotEmpty() && Env.requestsSince(mark).any { it.path == "/users/@me/remote-auth" } }
        shot("9g_aprovar_qr")
        rule.onNodeWithText("Entrar").performClick()
        Env.waitUntil(what = "finish") { Env.requestsSince(mark).any { it.path == "/users/@me/remote-auth/finish" } }
        val fin = org.json.JSONObject(Env.requestsSince(mark).first { it.path == "/users/@me/remote-auth/finish" }.body)
        assertEquals("hs-1", fin.getString("handshake_token"))
    }

    private fun withCalls(block: () -> Unit) {
        org.robolectric.Shadows.shadowOf(rule.activity.application).grantPermissions(android.Manifest.permission.RECORD_AUDIO)
        Calls.forceSupported = true
        try { block() } finally { rule.runOnUiThread { Calls.leave(); Calls.ringing.clear() }; Calls.forceSupported = false }
    }

    private fun voiceOps(channel: Long?) = Env.fake.gatewayOps.filter { it.optInt("op") == 4 }.map { it.getJSONObject("d") }
        .filter { if (channel == null) it.isNull("channel_id") else it.optString("channel_id") == channel.toString() }

    @Test fun voiceChannelCall() = withCalls {
        val app = home { it.openChannel(Fx.GENERAL) }
        rule.runOnUiThread { Calls.join(Fx.GUILD, Fx.VOICE); app.push(Screen.Call) }
        Env.waitUntil(what = "op 4") { voiceOps(Fx.VOICE).isNotEmpty() }
        assertEquals(Fx.GUILD.toString(), voiceOps(Fx.VOICE).last().getString("guild_id"))
        rule.onNodeWithText("Entrando…").assertExists()
        shot("9h_chamada_voz")
        rule.onNodeWithContentDescription("Desligar microfone").performClick()
        settle(200)
        assertTrue(Calls.muted)
        rule.onNodeWithContentDescription("Ligar microfone").performClick()
        rule.onNodeWithContentDescription("Desligar").performClick()
        Env.waitUntil(what = "saiu") { voiceOps(null).isNotEmpty() }
        assertEquals(null, Calls.channelId)
    }

    @Test fun dmCallButton() = withCalls {
        val mark = Env.fake.requests.size
        val app = home { it.openChannel(Fx.DM_ANNE) }
        msg(Fx.DM_ANNE) { true }
        rule.onNodeWithContentDescription("Ligar").performClick()
        Env.waitUntil(what = "ring") { Env.requestsSince(mark).any { it.path == "/channels/${Fx.DM_ANNE}/call/ring" } }
        assertTrue(voiceOps(Fx.DM_ANNE).isNotEmpty())
        settle()
        assertEquals(Screen.Call, app.stack.lastOrNull())
        back()
        shot("9i_chamada_pilula")
        rule.onNodeWithText("Entrando…", substring = true).assertExists()
    }

    @Test fun incomingCall() = withCalls {
        val mark = Env.fake.requests.size
        home { it.openChannel(Fx.GENERAL) }
        settle()
        rule.runOnUiThread { Calls.ringing[Fx.DM_ANNE] = listOf(s.me!!.id) }
        shot("9j_chamada_recebida")
        rule.onNodeWithText("Atender").assertExists()
        rule.onNodeWithText("Recusar").performClick()
        Env.waitUntil(what = "stop-ringing") { Env.requestsSince(mark).any { it.path == "/channels/${Fx.DM_ANNE}/call/stop-ringing" } }
    }

    @Test @Config(qualifiers = "w1000dp-h700dp-mdpi") fun tablet() { home { it.openChannel(Fx.GENERAL) }; msg(Fx.GENERAL) { true }; shot("90_tablet", 1500) }
    @Test @Config(qualifiers = "w400dp-h860dp-notnight-hdpi") fun lightTheme() { home { it.openChannel(Fx.GENERAL) }; msg(Fx.GENERAL) { true }; shot("91_tema_claro", 1200) }
    @Test @Config(qualifiers = "w400dp-h860dp-night-hdpi") fun darkTheme() { home { it.openChannel(Fx.GENERAL) }; msg(Fx.GENERAL) { true }; shot("92_tema_escuro", 1500) }
    @Test @Config(qualifiers = "w400dp-h860dp-night-hdpi") fun darkDm() { home { it.openChannel(Fx.DM_ANNE) }; msg(Fx.DM_ANNE) { true }; shot("93_dm_escuro", 1200) }

    private fun back() { rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; settle(200) }

    private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.onFirstSafe() =
        if (fetchSemanticsNodes().isNotEmpty()) get(0) else null
}
