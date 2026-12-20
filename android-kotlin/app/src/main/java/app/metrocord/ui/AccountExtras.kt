package app.metrocord.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.metrocord.Client
import app.metrocord.net.Api
import app.metrocord.net.Endpoints
import app.metrocord.net.Rest
import app.metrocord.net.id
import app.metrocord.net.json
import app.metrocord.net.map
import app.metrocord.net.str
import app.metrocord.net.toJsonArray
import coil3.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject

private fun Any?.arr(): JSONArray = this as? JSONArray ?: JSONArray()
private fun Any?.obj(): JSONObject = this as? JSONObject ?: JSONObject()
private fun JSONObject.txt(k: String) = str(k)?.takeIf { it.isNotBlank() && it != "null" }

/** Carrega uma lista ao abrir a tela; [reload] recarrega. */
@Composable
private fun rememberList(key: Any? = Unit, load: suspend () -> List<JSONObject>): Triple<List<JSONObject>, Boolean, suspend () -> Unit> {
    val list = remember(key) { mutableStateListOf<JSONObject>() }
    var loading by remember(key) { mutableStateOf(true) }
    val reload: suspend () -> Unit = {
        runCatching { load() }.onSuccess { list.clear(); list.addAll(it) }.onFailure { Client.toast(Client.errorText(it)) }
        loading = false
    }
    LaunchedEffect(key) { reload() }
    return Triple(list, loading, reload)
}

// ---------------------------------------------------------------- Aplicativos autorizados

@Composable
fun AuthorizedAppsPage() {
    val (list, loading, reload) = rememberList { Endpoints.getOAuth2Authorizations().arr().map { it } }
    var revoke by remember { mutableStateOf<JSONObject?>(null) }
    LazyColumn {
        if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhum aplicativo tem acesso à sua conta.") }
        items(list, key = { it.optString("id") }) { a ->
            val app = a.optJSONObject("application") ?: JSONObject()
            ListItem(
                headlineContent = { Text(app.optString("name")) },
                supportingContent = { Text(a.optJSONArray("scopes")?.let { s -> (0 until s.length()).joinToString(" · ") { scopeLabel(s.optString(it)) } } ?: "") },
                leadingContent = {
                    val icon = app.txt("icon")
                    if (icon != null) AsyncImage("${Rest.CDN}/app-icons/${app.optString("id")}/$icon.webp?size=64", null, Modifier.size(40.dp))
                    else Icon(Icons.Default.Apps, null, Modifier.size(40.dp))
                },
                trailingContent = { TextButton(onClick = { revoke = a }) { Text("Revogar", color = MaterialTheme.colorScheme.error) } },
            )
        }
    }
    revoke?.let { a ->
        ConfirmDialog("Revogar acesso", "${a.optJSONObject("application")?.optString("name")} não poderá mais acessar sua conta.", "Revogar", true, { revoke = null }) {
            Client.act("Acesso revogado") { Endpoints.deleteOAuth2Authorization(a.id("id")); reload() }
        }
    }
}

private fun scopeLabel(s: String) = when (s) {
    "identify" -> "Perfil"; "email" -> "E-mail"; "guilds" -> "Servidores"; "guilds.join" -> "Entrar em servidores"; "bot" -> "Bot"
    "applications.commands" -> "Comandos"; "connections" -> "Conexões"; "guilds.members.read" -> "Membros"; "rpc" -> "RPC"; "messages.read" -> "Ler mensagens"
    else -> s
}

// ---------------------------------------------------------------- Nitro, impulsos e presentes

@Composable
fun NitroPage() {
    val s = Client.store
    var subs by remember { mutableStateOf<JSONArray?>(null) }
    var slots by remember { mutableStateOf<JSONArray?>(null) }
    var gifts by remember { mutableStateOf<JSONArray?>(null) }
    var payments by remember { mutableStateOf<JSONArray?>(null) }
    var redeem by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<Pair<String, JSONObject>?>(null) }
    var boostSlot by remember { mutableStateOf<JSONObject?>(null) }
    suspend fun load() {
        subs = runCatching { Endpoints.listSubscriptions().arr() }.getOrDefault(JSONArray())
        slots = runCatching { Endpoints.listPremiumGuildSubscriptionSlots().arr() }.getOrDefault(JSONArray())
        gifts = runCatching { Endpoints.listUserGiftCodes().arr() }.getOrDefault(JSONArray())
        payments = runCatching { Endpoints.listPayments(mapOf("limit" to 20)).arr() }.getOrDefault(JSONArray())
    }
    LaunchedEffect(Unit) { load() }
    LazyColumn {
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth().padding(12.dp).clickable { redeem = true }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CardGiftcard, null)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("Resgatar código de presente", fontWeight = FontWeight.Bold)
                        Text("Links discord.gift ou o código sozinho", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item { SectionLabel("Assinaturas") }
        when {
            subs == null -> item { Loading() }
            subs!!.length() == 0 -> item { Empty("Você não tem assinaturas ativas.") }
            else -> items(subs!!.map { it }) { sub ->
                val ends = sub.txt("current_period_end")?.take(10) ?: "—"
                ListItem(
                    headlineContent = { Text(subscriptionName(sub)) },
                    supportingContent = { Text((if (sub.optInt("status") == 3) "Cancelada · termina em " else "Renova em ") + ends) },
                    leadingContent = { Icon(Icons.Default.RocketLaunch, null) },
                )
            }
        }
        item { SectionLabel("Impulsos de servidor") }
        when {
            slots == null -> item { Loading() }
            slots!!.length() == 0 -> item { Empty("Sem impulsos disponíveis.") }
            else -> items(slots!!.map { it }) { slot ->
                val applied = slot.optJSONObject("premium_guild_subscription")
                val gid = applied?.id("guild_id")
                ListItem(
                    headlineContent = { Text(gid?.let { s.guilds[it]?.name ?: "Servidor $it" } ?: "Impulso livre") },
                    supportingContent = {
                        Text(listOfNotNull(
                            if (slot.optBoolean("canceled")) "Cancelado" else null,
                            slot.txt("cooldown_ends_at")?.let { "Em espera até ${it.take(10)}" },
                        ).joinToString(" · ").ifBlank { if (gid == null) "Toque para impulsionar um servidor" else "Ativo" })
                    },
                    leadingContent = { Icon(Icons.Default.RocketLaunch, null, tint = Color(0xFFFF73FA)) },
                    trailingContent = {
                        val id = slot.id("id")
                        if (slot.optBoolean("canceled")) TextButton(onClick = { Client.act("Impulso reativado") { Endpoints.uncancelPremiumGuildSubscriptionSlot(id); load() } }) { Text("Reativar") }
                        else if (gid != null && applied.optLong("id") != 0L) TextButton(onClick = { Client.act("Impulso removido") { Endpoints.deletePremiumGuildSubscription(gid, applied.id("id")); load() } }) { Text("Remover") }
                    },
                    modifier = Modifier.clickable(enabled = gid == null && slot.txt("cooldown_ends_at") == null) { boostSlot = slot },
                )
            }
        }
        gifts?.takeIf { it.length() > 0 }?.let { g ->
            item { SectionLabel("Presentes criados por você") }
            items(g.map { it }) { gift ->
                ListItem(
                    headlineContent = { Text(gift.optJSONObject("store_listing")?.optJSONObject("sku")?.optString("name") ?: "Presente") },
                    supportingContent = { Text("discord.gift/${gift.optString("code")} · usado ${gift.optInt("uses")}/${gift.optInt("max_uses")}") },
                    trailingContent = { TextButton(onClick = { Client.act("Presente revogado") { Endpoints.revokeUserGiftCode(gift.optString("code")); load() } }) { Text("Revogar") } },
                )
            }
        }
        item { SectionLabel("Histórico de pagamentos") }
        when {
            payments == null -> item { Loading() }
            payments!!.length() == 0 -> item { Empty("Nenhum pagamento.") }
            else -> items(payments!!.map { it }) { p ->
                val amount = p.optInt("amount") / 100.0
                ListItem(
                    headlineContent = { Text(p.txt("description") ?: p.optJSONObject("sku")?.optString("name") ?: "Pagamento") },
                    supportingContent = { Text("${p.optString("created_at").take(10)} · ${"%.2f".format(amount)} ${p.optString("currency").uppercase()}" + if (p.optInt("status") == 5) " · reembolsado" else "") },
                    leadingContent = { Icon(Icons.Default.Receipt, null) },
                )
            }
        }
    }
    if (redeem) InputDialog("Resgatar presente", "Código ou link", confirm = "Ver presente", onDismiss = { redeem = false }) { v ->
        val code = v.trim().substringAfterLast('/').substringBefore('?')
        Client.act { preview = code to Endpoints.getGiftCode(code, mapOf("with_application" to false, "with_subscription_plan" to true)).obj() }
    }
    preview?.let { (code, g) ->
        val name = g.optJSONObject("subscription_plan")?.optString("name") ?: g.optJSONObject("store_listing")?.optJSONObject("sku")?.optString("name") ?: "Presente"
        AlertDialog(
            onDismissRequest = { preview = null }, icon = { Icon(Icons.Default.CardGiftcard, null) }, title = { Text(name) },
            text = { Text(g.optJSONObject("user")?.let { "Enviado por ${it.optString("global_name").takeIf { n -> n.isNotBlank() && n != "null" } ?: it.optString("username")}. " }.orEmpty() +
                if (g.optBoolean("redeemed") || g.optInt("uses") >= g.optInt("max_uses", 1)) "Este presente já foi resgatado." else "Usos: ${g.optInt("uses")}/${g.optInt("max_uses")}") },
            confirmButton = { Button(onClick = { Client.act("Presente resgatado!") { Endpoints.redeemGiftCode(code, json("channel_id" to null)); preview = null; load() } }) { Text("Resgatar") } },
            dismissButton = { TextButton(onClick = { preview = null }) { Text("Cancelar") } },
        )
    }
    boostSlot?.let { slot ->
        GuildPickerDialog("Impulsionar qual servidor?", { boostSlot = null }) { gid ->
            Client.act("Servidor impulsionado!") {
                Endpoints.createPremiumGuildSubscriptions(gid, json("user_premium_guild_subscription_slot_ids" to listOf(slot.optString("id")).toJsonArray()))
                boostSlot = null; load()
            }
        }
    }
}

private fun subscriptionName(sub: JSONObject): String {
    val plan = sub.optJSONArray("items")?.optJSONObject(0)?.optString("plan_id")
    return when (sub.optInt("type")) { 1 -> "Nitro"; 2 -> "Impulsos de servidor"; 3 -> "Assinatura de aplicativo"; 4 -> "Assinatura de cargo"; else -> "Assinatura" } +
        (plan?.let { "" } ?: "")
}

/** Escolhe um dos seus servidores. */
@Composable
fun GuildPickerDialog(title: String, onDismiss: () -> Unit, onPick: (Long) -> Unit) {
    val s = Client.store
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title) },
        text = {
            LazyColumn {
                items(s.sortedGuilds().mapNotNull { s.guilds[it] }, key = { it.id }) { g ->
                    ListItem(headlineContent = { Text(g.name) }, leadingContent = { GuildIcon(g, 36.dp) }, modifier = Modifier.clickable { onPick(g.id) })
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ---------------------------------------------------------------- Situação da conta

@Composable
fun StandingPage() {
    var hub by remember { mutableStateOf<JSONObject?>(null) }
    var appeal by remember { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(Unit) { hub = runCatching { Endpoints.getUserSafetyHub().obj() }.onFailure { Client.toast(Client.errorText(it)) }.getOrDefault(JSONObject()) }
    val h = hub
    LazyColumn {
        if (h == null) { item { Loading() }; return@LazyColumn }
        val state = h.optJSONObject("account_standing")?.optInt("state") ?: 100
        item {
            val (label, color) = when (state) {
                100 -> "Tudo certo" to StatusOnline
                200 -> "Limitada" to Color(0xFFF0B232)
                300 -> "Muito limitada" to Color(0xFFF57C00)
                400 -> "Em risco" to MaterialTheme.colorScheme.error
                else -> "Suspensa" to MaterialTheme.colorScheme.error
            }
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (state == 100) Icons.Default.CheckCircle else Icons.Default.Warning, null, tint = color, modifier = Modifier.size(40.dp))
                    Column(Modifier.padding(start = 14.dp)) {
                        Text("Situação da conta", style = MaterialTheme.typography.labelLarge)
                        Text(label, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = color)
                    }
                }
            }
        }
        val list = h.optJSONArray("classifications").map { it }
        if (list.isEmpty()) item { Empty("Nenhuma violação registrada na sua conta.") }
        else item { SectionLabel("Violações") }
        items(list) { c ->
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(c.optString("description"), fontWeight = FontWeight.Bold)
                    c.optJSONArray("actions").map { a -> a.optJSONArray("descriptions")?.let { d -> (0 until d.length()).joinToString("; ") { d.optString(it) } } ?: "" }
                        .filter { it.isNotBlank() }.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                    c.txt("max_expiration_time")?.let { Text("Expira em ${it.take(10)}", style = MaterialTheme.typography.bodySmall) }
                    c.optJSONObject("appeal_status")?.let { Text("Recurso: ${appealStatus(it.optInt("status"))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                    val ctx = LocalContext.current
                    Row {
                        c.txt("explainer_link")?.let { url -> TextButton(onClick = { openUrl(ctx, url) }) { Text("Saiba mais") } }
                        if (h.optBoolean("is_appeal_eligible") && c.optJSONObject("appeal_status") == null && !c.optBoolean("is_spam") && !c.optBoolean("is_coppa"))
                            TextButton(onClick = { appeal = c }) { Text("Pedir revisão") }
                    }
                }
            }
        }
    }
    appeal?.let { c ->
        InputDialog("Pedir revisão", "Explique por que isso foi um erro", confirm = "Enviar", onDismiss = { appeal = null }) { text ->
            Client.act("Pedido de revisão enviado") {
                Endpoints.requestClassificationReview(c.id("id"), json("signal" to c.optInt("appeal_ingestion_type", 1), "user_input" to text.take(1000)))
                hub = Endpoints.getUserSafetyHub().obj()
            }
        }
    }
}

private fun appealStatus(s: Int) = when (s) { 1 -> "em análise"; 2 -> "aceito"; 3 -> "negado"; else -> "enviado" }

// ---------------------------------------------------------------- Convites de amizade

@Composable
fun FriendInvitesPage() {
    val ctx = LocalContext.current
    val (list, loading, reload) = rememberList { Api.friendInvites().map { it } }
    LazyColumn {
        item {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { Client.act { val inv = Api.createFriendInvite(); copy(ctx, "https://discord.gg/${inv.optString("code")}", "Link de amizade copiado"); reload() } }) {
                    Icon(Icons.Default.Link, null); Text(" Criar link de amizade")
                }
                if (list.isNotEmpty()) TextButton(onClick = { Client.act("Links revogados") { Api.revokeFriendInvites(); reload() } }) { Text("Revogar todos", color = MaterialTheme.colorScheme.error) }
            }
        }
        item { Text("Quem abrir o link vira seu amigo na hora.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp)) }
        if (loading) item { Loading() } else if (list.isEmpty()) item { Empty("Nenhum link ativo.") }
        items(list, key = { it.optString("code") }) { inv ->
            ListItem(
                headlineContent = { Text("discord.gg/${inv.optString("code")}") },
                supportingContent = { Text("Usos: ${inv.optInt("uses")}/${inv.optInt("max_uses").takeIf { it > 0 } ?: "∞"} · expira ${inv.optString("expires_at").take(10)}") },
                modifier = Modifier.clickable { copy(ctx, "https://discord.gg/${inv.optString("code")}", "Link copiado") },
            )
        }
    }
}

// ---------------------------------------------------------------- E-mails

private val EMAIL_CATEGORIES = listOf(
    "communication" to "Comunicação", "social" to "Social", "updates_and_announcements" to "Novidades e anúncios",
    "tips" to "Dicas", "recommendations_and_events" to "Recomendações e eventos",
)

@Composable
fun EmailSettingsPage() {
    var cats by remember { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(Unit) { cats = runCatching { Api.emailSettings().optJSONObject("categories") ?: JSONObject() }.onFailure { Client.toast(Client.errorText(it)) }.getOrDefault(JSONObject()) }
    val c = cats
    LazyColumn {
        if (c == null) { item { Loading() }; return@LazyColumn }
        item { Text("Escolha quais e-mails do Discord você quer receber.", modifier = Modifier.padding(16.dp)) }
        items(EMAIL_CATEGORIES) { (k, label) ->
            ListItem(
                headlineContent = { Text(label) },
                trailingContent = {
                    androidx.compose.material3.Switch(c.optBoolean(k, true), { v ->
                        val n = JSONObject(c.toString()).put(k, v); cats = n
                        Client.act { Api.modifyEmailSettings(json(k to v)) }
                    })
                },
            )
        }
    }
}

// ---------------------------------------------------------------- Telefone

/** Linha "Telefone" da conta: adicionar (SMS + código + senha) ou remover. */
@Composable
fun PhoneRow() {
    val s = Client.store
    val me = s.me ?: return
    var step by remember { mutableStateOf(0) } // 1 número, 2 código, 3 senha, 9 remover
    var phone by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    ListItem(
        headlineContent = { Text("Telefone") }, supportingContent = { Text(me.phone?.let { "•••" + it.takeLast(4) + " · toque para remover" } ?: "Nenhum · toque para adicionar") },
        leadingContent = { Icon(Icons.Default.Phone, null) }, modifier = Modifier.clickable { step = if (me.phone != null) 9 else 1 },
    )
    when (step) {
        1 -> InputDialog("Adicionar telefone", "Número com DDI (ex.: +5511999999999)", confirm = "Enviar código", onDismiss = { step = 0 }) { v ->
            phone = v.filter { it.isDigit() || it == '+' }.let { if (it.startsWith("+")) it else "+$it" }
            Client.act("Código enviado por SMS") { Endpoints.addPhoneNumber(json("phone" to phone, "change_phone_reason" to "user_settings_update")); step = 2 }
        }
        2 -> InputDialog("Código do SMS", "Código", number = true, confirm = "Verificar", onDismiss = { step = 0 }) { code ->
            Client.act { token = Endpoints.verifyPhoneNumber(json("phone" to phone, "code" to code.trim())).obj().optString("token"); step = 3 }
        }
        3 -> InputDialog("Confirme com sua senha", "Senha", password = true, confirm = "Salvar", onDismiss = { step = 0 }) { pw ->
            Client.act("Telefone adicionado") { Endpoints.addPhoneNumber(json("phone_token" to token, "password" to pw, "change_phone_reason" to "user_settings_update")); s.putUser(Api.me()); s.me = s.users[me.id]; step = 0 }
        }
        9 -> InputDialog("Remover telefone", "Senha", password = true, confirm = "Remover", onDismiss = { step = 0 }) { pw ->
            Client.act("Telefone removido") { Endpoints.removePhoneNumber(body = json("password" to pw, "change_phone_reason" to "user_settings_update")); s.putUser(Api.me()); s.me = s.users[me.id]; step = 0 }
        }
    }
}

// ---------------------------------------------------------------- Privacidade: dados e família

@Composable
fun DataAndFamilySection() {
    var harvest by remember { mutableStateOf<JSONObject?>(null) }
    var family by remember { mutableStateOf<JSONObject?>(null) }
    var ask by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        harvest = runCatching { Endpoints.getUserHarvest().obj() }.getOrNull()
        family = runCatching { Endpoints.getFamilyCenterOverview().obj() }.getOrNull()
    }
    Column {
        SectionLabel("Seus dados")
        val h = harvest
        val pending = h != null && h.has("harvest_id") && h.txt("completed_at") == null
        ListItem(
            headlineContent = { Text("Solicitar cópia dos meus dados") },
            supportingContent = {
                Text(when {
                    pending -> "Pedido de ${h!!.optString("created_at").take(10)} em andamento; você receberá por e-mail"
                    h?.txt("completed_at") != null -> "Último pacote pronto em ${h.optString("completed_at").take(10)}"
                    else -> "Mensagens, servidores, conta e atividade, enviado por e-mail"
                })
            },
            leadingContent = { Icon(Icons.Default.Download, null) },
            modifier = Modifier.clickable(enabled = !pending) { ask = true },
        )
        family?.takeIf { it.length() > 0 }?.let { f ->
            SectionLabel("Central da família")
            val links = f.optJSONArray("linked_users")?.length() ?: 0
            ListItem(
                headlineContent = { Text(if (links > 0) "$links conta(s) vinculada(s)" else "Nenhuma conta vinculada") },
                supportingContent = { Text("Responsáveis podem ver com quem a conta conversa, sem ver as mensagens") },
                leadingContent = { Icon(Icons.Default.FamilyRestroom, null) },
            )
        }
    }
    if (ask) ConfirmDialog("Solicitar dados", "O Discord vai preparar um pacote com seus dados e enviar um link para o seu e-mail. Pode levar até 30 dias.", "Solicitar", false, { ask = false }) {
        Client.act("Pedido enviado") { harvest = Endpoints.createUserHarvest(json("backends" to null)).obj() }
    }
}
