package app.metrocord.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.metrocord.Client
import app.metrocord.R
import app.metrocord.net.Api
import app.metrocord.net.ApiException
import app.metrocord.net.str
import kotlinx.coroutines.launch
import org.json.JSONObject
import app.metrocord.net.Rest

private class MfaState(val ticket: String, val instance: String?, val totp: Boolean, val sms: Boolean, val backup: Boolean)

@Composable
fun LoginScreen() {
    var mode by remember { mutableStateOf(0) } // 0 email, 1 QR code, 2 token
    var web by remember { mutableStateOf(false) }
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }
    var token by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var mfa by remember { mutableStateOf<MfaState?>(null) }
    val scope = rememberCoroutineScope()

    if (web) { WebLogin { web = false }; return }

    fun handleResult(r: JSONObject) {
        val t = r.str("token")
        when {
            t != null -> Client.loginWith(t)
            r.optBoolean("mfa") || r.has("ticket") -> mfa = MfaState(r.optString("ticket"), r.str("login_instance_id"), r.optBoolean("totp", true), r.optBoolean("sms"), r.optBoolean("backup", true))
            r.has("suspended_user_token") -> error = "Esta conta está suspensa."
            else -> error = "Resposta inesperada do Discord."
        }
    }

    fun doLogin() {
        if (busy) return
        busy = true; error = null
        scope.launch {
            try { handleResult(Api.login(login.trim(), password)) }
            catch (e: ApiException) {
                error = if (e.captchaRequired) "O Discord exigiu um captcha. Use \"Entrar pelo navegador\" para concluir o login."
                else e.body?.optJSONObject("errors")?.let { errs ->
                    listOf("login", "password", "email").firstNotNullOfOrNull { k -> errs.optJSONObject(k)?.optJSONArray("_errors")?.optJSONObject(0)?.optString("message") }
                } ?: Client.errorText(e)
            } catch (e: Throwable) { error = Client.errorText(e) }
            busy = false
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(96.dp).clip(MaterialShapes.Cookie9Sided.toShape()), contentAlignment = Alignment.Center) {
                    Image(painterResource(R.mipmap.ic_launcher), null, Modifier.fillMaxSize())
                }
                Text("Metrocord", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                val m = mfa
                if (m != null) { MfaForm(m, onBack = { mfa = null }, onToken = { Client.loginWith(it) }); return@Column }
                Text("Um cliente leve do Discord", color = MaterialTheme.colorScheme.onSurfaceVariant)

                SavedAccountsRow()
                Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                    listOf("E-mail", "QR code", "Token").forEachIndexed { i, label ->
                        ToggleButton(
                            checked = mode == i, onCheckedChange = { mode = i; error = null },
                            shapes = when (i) { 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes(); 2 -> ButtonGroupDefaults.connectedTrailingButtonShapes(); else -> ButtonGroupDefaults.connectedMiddleButtonShapes() },
                        ) { Text(label) }
                    }
                }

                if (mode == 1) QrLogin { Client.loginWith(it) }
                else if (mode == 0) {
                    OutlinedTextField(
                        login, { login = it }, label = { Text("E-mail ou telefone") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    )
                    OutlinedTextField(
                        password, { password = it }, label = { Text("Senha") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { doLogin() }),
                        trailingIcon = { IconButton(onClick = { showPw = !showPw }) { Icon(if (showPw) Icons.Default.VisibilityOff else Icons.Default.Visibility, null) } },
                    )
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
                    if (busy) LoadingIndicator() else Button(onClick = { doLogin() }, enabled = login.isNotBlank() && password.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Entrar") }
                    TextButton(onClick = {
                        if (login.isBlank()) { error = "Digite seu e-mail primeiro." ; return@TextButton }
                        Client.act("Enviamos um e-mail para redefinir sua senha") { Api.forgotPassword(login.trim()) }
                    }) { Text("Esqueci minha senha") }
                } else {
                    OutlinedTextField(
                        token, { token = it }, label = { Text("Token de usuário") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        supportingText = { Text("Nunca compartilhe seu token. Ele dá acesso total à sua conta.") },
                    )
                    Button(onClick = { Client.loginWith(token) }, enabled = token.length > 20, modifier = Modifier.fillMaxWidth()) { Text("Entrar com token") }
                }
                FilledTonalButton(onClick = { web = true }, modifier = Modifier.fillMaxWidth()) { Text("Entrar pelo navegador (captcha / passkey)") }
                Text(
                    "Clientes de terceiros não são permitidos pelos Termos de Serviço do Discord. Use por sua conta e risco.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun MfaForm(m: MfaState, onBack: () -> Unit, onToken: (String) -> Unit) {
    var type by remember { mutableStateOf(if (m.totp) "totp" else if (m.sms) "sms" else "backup") }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    BackHandler(onBack = onBack)
    Text("Autenticação em duas etapas", style = MaterialTheme.typography.titleLarge)
    val types = listOfNotNull("totp".takeIf { m.totp }, "sms".takeIf { m.sms }, "backup".takeIf { m.backup })
    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        types.forEachIndexed { i, t ->
            ToggleButton(
                checked = type == t, onCheckedChange = { type = t; code = "" },
                shapes = when { types.size == 1 -> ButtonGroupDefaults.connectedMiddleButtonShapes(); i == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes(); i == types.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes(); else -> ButtonGroupDefaults.connectedMiddleButtonShapes() },
            ) { Text(when (t) { "totp" -> "Autenticador"; "sms" -> "SMS"; else -> "Backup" }) }
        }
    }
    if (type == "sms") TextButton(onClick = { Client.act("Código enviado por SMS") { Api.sendMfaSms(m.ticket) } }) { Text("Enviar código por SMS") }
    OutlinedTextField(
        code, { code = it.trim() }, label = { Text(if (type == "backup") "Código de backup" else "Código de 6 dígitos") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = if (type == "backup") KeyboardType.Text else KeyboardType.NumberPassword),
    )
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    if (busy) LoadingIndicator() else Button(onClick = {
        busy = true; error = null
        scope.launch {
            try {
                val r = Api.verifyMfa(type, m.ticket, code, m.instance)
                r.str("token")?.let(onToken) ?: run { error = "Código inválido" }
            } catch (e: Throwable) { error = Client.errorText(e) }
            busy = false
        }
    }, enabled = code.length >= 6, modifier = Modifier.fillMaxWidth()) { Text("Verificar") }
    TextButton(onClick = onBack) { Text("Voltar") }
}

/** Login pelo site oficial dentro de um WebView; captura o token do cabeçalho Authorization. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebLogin(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    var done by remember { mutableStateOf(false) }
    fun found(t: String?) {
        if (done || t.isNullOrBlank() || t.length < 20 || t == "undefined" || t == "null") return
        done = true
        Client.scope.launch {
            CookieManager.getInstance().removeAllCookies(null)
            Client.loginWith(t)
        }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose) { Text("Cancelar") }
            Text("Entre na sua conta", style = MaterialTheme.typography.titleMedium)
        }
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.userAgentString = Rest.userAgent
                    addJavascriptInterface(object {
                        @JavascriptInterface fun token(t: String?) { post { found(t) } }
                    }, "Metrocord")
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                            val auth = request.requestHeaders.entries.firstOrNull { it.key.equals("Authorization", true) }?.value
                            if (auth != null && request.url.host?.endsWith("discord.com") == true && request.url.path?.startsWith("/api") == true) view.post { found(auth) }
                            return null
                        }
                        override fun onPageFinished(view: WebView, url: String?) {
                            view.evaluateJavascript(HOOK, null)
                        }
                    }
                    loadUrl("https://discord.com/login")
                }
            },
        )
    }
}

// Intercepta setRequestHeader para capturar o token quando o app web faz chamadas autenticadas.
private const val HOOK = """
(function(){
  if (window.__mc) return; window.__mc = true;
  var o = XMLHttpRequest.prototype.setRequestHeader;
  XMLHttpRequest.prototype.setRequestHeader = function(k, v){ if (k && k.toLowerCase() === 'authorization') { try { Metrocord.token(v) } catch(e){} } return o.apply(this, arguments); };
  var f = window.fetch;
  if (f) window.fetch = function(i, init){ try { var h = init && init.headers; var v = h && (h.Authorization || h.authorization || (h.get && h.get('Authorization'))); if (v) Metrocord.token(v); } catch(e){} return f.apply(this, arguments); };
  setInterval(function(){ try { var t = window.localStorage && localStorage.getItem('token'); if (t) Metrocord.token(JSON.parse(t)); } catch(e){} }, 1000);
})();
"""
