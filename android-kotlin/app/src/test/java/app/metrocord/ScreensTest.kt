package app.metrocord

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

    @Test @Config(qualifiers = "w1000dp-h700dp-mdpi") fun tablet() { home { it.openChannel(Fx.GENERAL) }; msg(Fx.GENERAL) { true }; shot("90_tablet", 1500) }
    @Test @Config(qualifiers = "w400dp-h860dp-notnight-hdpi") fun lightTheme() { home { it.openChannel(Fx.GENERAL) }; msg(Fx.GENERAL) { true }; shot("91_tema_claro", 1200) }
    @Test @Config(qualifiers = "w400dp-h860dp-night-hdpi") fun darkTheme() { home { it.openChannel(Fx.GENERAL) }; msg(Fx.GENERAL) { true }; shot("92_tema_escuro", 1500) }
    @Test @Config(qualifiers = "w400dp-h860dp-night-hdpi") fun darkDm() { home { it.openChannel(Fx.DM_ANNE) }; msg(Fx.DM_ANNE) { true }; shot("93_dm_escuro", 1200) }

    private fun back() { rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; settle(200) }

    private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.onFirstSafe() =
        if (fetchSemanticsNodes().isNotEmpty()) get(0) else null
}
