package app.metrocord

import app.metrocord.ui.MfaPromptDialog
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.core.content.IntentCompat
import app.metrocord.notify.GatewayService
import app.metrocord.ui.AppState
import app.metrocord.ui.CrashReportDialog
import app.metrocord.ui.HomeScreen
import app.metrocord.ui.LoginScreen
import app.metrocord.ui.MetrocordTheme

class MainActivity : ComponentActivity() {
    private val app = AppState()
    private var pending: Intent? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Client.init(applicationContext)
        if (savedInstanceState == null) pending = intent
        val crash = androidx.compose.runtime.mutableStateOf(Log.takeCrash())
        setContent {
            MetrocordTheme {
                crash.value?.let { CrashReportDialog(it) { crash.value = null } }
                MfaPromptDialog()
                Crossfade(Client.token != null, label = "auth") { logged ->
                    if (logged) HomeScreen(app) else LoginScreen()
                }
            }
            // Processa intents assim que a conta estiver pronta (canais carregados).
            val ready = Client.store.readyVersion
            androidx.compose.runtime.LaunchedEffect(ready, Client.token) {
                if (Client.token != null) {
                    askNotificationPermission()
                    if (Client.prefs.keepAlive) GatewayService.start(this@MainActivity)
                }
                if (ready > 0) pending?.let { pending = null; handle(it) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (Client.store.readyVersion > 0) handle(intent) else pending = intent
    }

    override fun onStart() { super.onStart(); Client.onForeground(true) }
    override fun onStop() { super.onStop(); Client.onForeground(false) }

    private fun handle(intent: Intent) {
        when (intent.action) {
            "open_channel" -> {
                val ch = intent.getLongExtra("channel", 0L)
                if (ch != 0L && Client.store.channels[ch] != null) app.openChannel(ch)
            }
            Intent.ACTION_VIEW -> intent.data?.toString()?.let { app.handleLink(it) }
            Intent.ACTION_SEND -> {
                intent.getStringExtra(Intent.EXTRA_TEXT)?.let { app.sharedText = it }
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let { app.sharedUris = listOf(it) }
                share()
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let { app.sharedUris = it }
                share()
            }
        }
    }

    private fun share() {
        Client.toast("Escolha uma conversa para compartilhar")
        app.drawerOpen = true
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && Client.prefs.notifications &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }
}
