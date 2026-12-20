package app.metrocord

import app.metrocord.data.Message
import app.metrocord.data.snowflakeTime
import app.metrocord.net.Gateway
import app.metrocord.test.Env
import app.metrocord.test.Env.waitUntil
import app.metrocord.test.Fx
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Conexão com o Gateway, cache de mensagens e as ações básicas de chat, contra o servidor falso. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class GatewayStoreTest {
    private val s get() = Client.store
    private val fake get() = Env.fake

    @Before fun setUp() = Env.boot()

    @Test fun a01_readyLoadsEverything() {
        // Outras classes de teste podem ter lido canais nesta JVM: começa de uma sessão nova.
        Client.visibleChannel = null
        val before = fake.identifies.get()
        fake.allowResume = false
        fake.kill(4000)
        waitUntil(20_000, "sessão nova") { fake.identifies.get() > before && Client.connection == Gateway.State.CONNECTED && s.me != null && s.guilds.size == 2 }
        fake.allowResume = true
        assertEquals("kywoosh", s.me?.username)
        assertEquals(2, s.guilds.size)
        assertEquals(listOf(Fx.GUILD, Fx.GUILD2), s.sortedGuilds())
        assertNotNull(s.channels[Fx.GENERAL]); assertNotNull(s.channels[Fx.THREAD]); assertNotNull(s.channels[Fx.DM_ANNE])
        assertEquals(listOf(Fx.ANNE), s.channels[Fx.DM_ANNE]!!.recipients)
        assertEquals(4, s.relationships.size)
        assertEquals("dnd", s.presences[Fx.ANNE]?.status)
        assertEquals("anne ✿", s.membersOf(Fx.GUILD)[Fx.ANNE]?.nick)
        assertEquals("programando 🌙", s.customStatus)
        assertTrue("canal com mensagens não lidas: rs=${s.readStates[Fx.GENERAL]} last=${s.channels[Fx.GENERAL]?.lastMessageId} visible=${Client.visibleChannel}", s.isUnread(s.channels[Fx.GENERAL]!!))
        assertFalse("canal lido", s.isUnread(s.channels[Fx.MEDIA]!!))
        assertEquals(2, s.mentionCount(Fx.DM_ANNE))
        waitUntil(what = "estado de voz do READY_SUPPLEMENTAL") { s.voiceStates[Fx.LOOPY]?.channelId == Fx.VOICE }
        // Capabilities e propriedades enviadas no IDENTIFY
        val identify = fake.lastOp(2)!!.getJSONObject("d")
        assertEquals("fake-token", identify.getString("token"))
        assertEquals("Android", identify.getJSONObject("properties").getString("os"))
    }

    @Test fun a02_timestampsParsed() {
        Client.openChannel(Fx.GENERAL)
        waitUntil(what = "mensagens de #general") { s.messagesOf(Fx.GENERAL).size >= 10 }
        s.messagesOf(Fx.GENERAL).forEach { m ->
            assertTrue("timestamp de ${m.id} deve ser real (não 1969): ${m.timestamp}", m.timestamp > 1_600_000_000_000L)
            assertTrue("timestamp ≈ snowflake", kotlin.math.abs(m.timestamp - snowflakeTime(m.id)) < 2_000)
        }
        val edited = s.messagesOf(Fx.GENERAL).first { it.content == "vi sim kkkk" }
        assertTrue(edited.edited > 0)
        assertEquals("referência da resposta", "<@${Fx.ME}> você viu isso?", edited.replied?.content)
    }

    @Test fun a03_highlightOnlyRealMentions() {
        Client.openChannel(Fx.DM_ANNE)
        waitUntil(what = "mensagens da DM") { s.messagesOf(Fx.DM_ANNE).size >= 7 }
        val fromAnne = s.messagesOf(Fx.DM_ANNE).first { it.author.id == Fx.ANNE }
        assertFalse("mensagem de DM sem menção NÃO deve ser destacada", s.highlights(fromAnne))
        assertTrue("mas deve notificar", s.mentionsMe(fromAnne))
        val ping = s.messagesOf(Fx.GENERAL).first { it.content.startsWith("<@${Fx.ME}>") }
        assertTrue("menção direta é destacada", s.highlights(ping))
    }

    @Test fun a04_liveMessagesAppear() {
        Client.openChannel(Fx.GENERAL)
        waitUntil { s.messagesOf(Fx.GENERAL).isNotEmpty() }
        val list = s.messagesOf(Fx.GENERAL)
        val id = Fx.sf(0.0, 77)
        fake.dispatch("MESSAGE_CREATE", Fx.msg(id, Fx.GENERAL, Fx.u(Fx.ANNE), "mensagem ao vivo", Fx.GUILD))
        waitUntil(what = "MESSAGE_CREATE ao vivo") { list.any { it.id == id } }
        assertEquals("a última mensagem fica no fim", id, list.last().id)
    }

    @Test fun a05_liveMessagesAfterResume() {
        Client.openChannel(Fx.GENERAL)
        val list = s.messagesOf(Fx.GENERAL)
        val resumesBefore = fake.resumes.get()
        fake.allowResume = true
        fake.kill(4000)
        waitUntil(15_000, "RESUME") { fake.resumes.get() > resumesBefore && Client.connection == Gateway.State.CONNECTED }
        val id = Fx.sf(0.0, 78)
        fake.dispatch("MESSAGE_CREATE", Fx.msg(id, Fx.GENERAL, Fx.u(Fx.LOOPY), "depois do resume", Fx.GUILD))
        waitUntil(what = "mensagem após resume") { list.any { it.id == id } }
    }

    /** Regressão: após uma sessão nova (READY de novo), o chat aberto parava de atualizar. */
    @Test fun a06_liveMessagesAfterNewSession() {
        Client.openChannel(Fx.GENERAL)
        val list = s.messagesOf(Fx.GENERAL)
        val identifiesBefore = fake.identifies.get()
        fake.allowResume = false
        fake.kill(4000)
        waitUntil(20_000, "novo IDENTIFY/READY") { fake.identifies.get() > identifiesBefore && Client.connection == Gateway.State.CONNECTED && s.me != null }
        fake.allowResume = true
        waitUntil(what = "recarregar o canal aberto") { list.size >= 10 }
        assertSame("a tela continua com a mesma lista", list, s.messagesOf(Fx.GENERAL))
        val id = Fx.sf(0.0, 79)
        fake.dispatch("MESSAGE_CREATE", Fx.msg(id, Fx.GENERAL, Fx.u(Fx.KYO), "depois da sessão nova", Fx.GUILD))
        waitUntil(what = "mensagem após READY novo") { list.any { it.id == id } }
    }

    @Test fun a06b_liveMessageBeforeOpenStillLoadsHistory() {
        // Log do aparelho: uma mensagem ao vivo chegava antes de abrir o canal e o histórico nunca era buscado.
        s.historyLoaded.remove(Fx.NEWS); s.messages.remove(Fx.NEWS)
        val id = Fx.sf(0.0, 88)
        fake.dispatch("MESSAGE_CREATE", Fx.msg(id, Fx.NEWS, Fx.u(Fx.KYO), "ao vivo antes de abrir", Fx.GUILD))
        Env.pump(300)
        val mark = fake.requests.size
        Client.openChannel(Fx.NEWS)
        waitUntil(what = "GET do histórico") { Env.requestsSince(mark).any { it.method == "GET" && it.path == "/channels/${Fx.NEWS}/messages" } }
    }

    @Test fun a07_sendMessageOptimisticThenConfirmed() {
        Client.openChannel(Fx.GENERAL)
        val list = s.messagesOf(Fx.GENERAL)
        val mark = fake.requests.size
        Client.send(Fx.GENERAL, "olá do teste **forte**")
        waitUntil(what = "POST da mensagem") { Env.requestsSince(mark).any { it.method == "POST" && it.path == "/channels/${Fx.GENERAL}/messages" } }
        val post = Env.requestsSince(mark).first { it.method == "POST" && it.path == "/channels/${Fx.GENERAL}/messages" }
        val body = JSONObject(post.body)
        assertEquals("olá do teste **forte**", body.getString("content"))
        assertTrue("nonce enviado", body.has("nonce"))
        waitUntil(what = "mensagem confirmada") { list.count { it.content == "olá do teste **forte**" } == 1 && list.last().state == Message.SENT }
        Env.pump(400)
        assertEquals("sem duplicata após o MESSAGE_CREATE", 1, list.count { it.content == "olá do teste **forte**" })
    }

    @Test fun a07b_ownMessageStaysWhenGatewayEchoComesFirst() {
        // Relato do usuário: "quando eu digito e envio, minha mensagem não aparece".
        Client.openChannel(Fx.GENERAL)
        val list = s.messagesOf(Fx.GENERAL)
        fake.echoBeforeResponse = true
        try {
            val mark = fake.requests.size
            Client.send(Fx.GENERAL, "eco primeiro")
            waitUntil(what = "POST") { Env.requestsSince(mark).any { it.method == "POST" } }
            Env.pump(1500)
            assertEquals("a mensagem enviada continua na conversa", 1, list.count { it.content == "eco primeiro" })
            assertEquals(Message.SENT, list.last { it.content == "eco primeiro" }.state)
        } finally { fake.echoBeforeResponse = false }
    }

    @Test fun a08_editDeleteReact() {
        Client.openChannel(Fx.GENERAL)
        val list = s.messagesOf(Fx.GENERAL)
        waitUntil { list.isNotEmpty() }
        val mine = list.last { it.author.id == Fx.ME && it.state == Message.SENT }
        var mark = fake.requests.size
        Client.edit(mine, "editado!")
        waitUntil(what = "PATCH") { Env.requestsSince(mark).any { it.method == "PATCH" && it.path == "/channels/${Fx.GENERAL}/messages/${mine.id}" } }

        val target = list.first { it.content == "olha esse gato" }
        mark = fake.requests.size
        Client.toggleReaction(target, app.metrocord.data.Emoji(null, "👍"))
        waitUntil(what = "reação otimista") { list.first { it.id == target.id }.reactions.any { it.emoji.name == "👍" && it.me } }
        waitUntil(what = "PUT da reação") { Env.requestsSince(mark).any { it.method == "PUT" && it.path.contains("/messages/${target.id}/reactions/") && it.path.endsWith("/@me") } }

        mark = fake.requests.size
        Client.delete(mine)
        waitUntil(what = "DELETE") { Env.requestsSince(mark).any { it.method == "DELETE" && it.path == "/channels/${Fx.GENERAL}/messages/${mine.id}" } }
        waitUntil(what = "mensagem removida da lista") { list.none { it.id == mine.id } }
    }

    @Test fun a09_ackOnOpen() {
        // Garante que o canal tem algo não lido, independente da ordem dos testes
        // (um teste anterior pode ter deixado o canal aberto, o que marcaria a mensagem como lida).
        Client.visibleChannel = null
        val id = Fx.sf(0.0, 91)
        fake.dispatch("MESSAGE_CREATE", Fx.msg(id, Fx.GENERAL, Fx.u(Fx.KYO), "não lida", Fx.GUILD))
        waitUntil(what = "canal não lido") { s.isUnread(s.channels[Fx.GENERAL]!!) }
        val mark = fake.requests.size
        Client.openChannel(Fx.GENERAL)
        Client.onForeground(true)
        waitUntil(what = "ack do canal") { Env.requestsSince(mark).any { it.method == "POST" && it.path.startsWith("/channels/${Fx.GENERAL}/messages/") && it.path.endsWith("/ack") } }
        assertFalse(s.isUnread(s.channels[Fx.GENERAL]!!))
    }

    @Test fun a10_typingAndPresenceEvents() {
        fake.dispatch("TYPING_START", Fx.o("channel_id" to "${Fx.GENERAL}", "guild_id" to "${Fx.GUILD}", "user_id" to "${Fx.LOOPY}", "timestamp" to System.currentTimeMillis() / 1000))
        waitUntil(what = "digitando") { s.typing[Fx.GENERAL]?.containsKey(Fx.LOOPY) == true }
        fake.dispatch("PRESENCE_UPDATE", Fx.o("user" to Fx.o("id" to "${Fx.ANNE}"), "status" to "online", "activities" to Fx.a(), "client_status" to Fx.o("mobile" to "online")))
        waitUntil(what = "presença") { s.presences[Fx.ANNE]?.status == "online" }
        fake.dispatch("MESSAGE_REACTION_ADD", Fx.o("user_id" to "${Fx.ANNE}", "channel_id" to "${Fx.GENERAL}", "message_id" to "${Fx.lastGeneral}", "emoji" to Fx.o("id" to null, "name" to "🎉"), "type" to 0))
        waitUntil(what = "reação de outro usuário") { s.messagesOf(Fx.GENERAL).firstOrNull { it.id == Fx.lastGeneral }?.reactions?.any { it.emoji.name == "🎉" } == true }
    }

    @Test fun a11_messageNotInLoadedChannelUpdatesUnread() {
        val before = s.channels[Fx.MEDIA]!!.lastMessageId
        val id = Fx.sf(0.0, 81)
        fake.dispatch("MESSAGE_CREATE", Fx.msg(id, Fx.MEDIA, Fx.u(Fx.ANNE), "foto nova", Fx.GUILD))
        waitUntil(what = "last_message_id atualizado") { s.channels[Fx.MEDIA]!!.lastMessageId == id }
        assertTrue(id > before)
        assertTrue(s.isUnread(s.channels[Fx.MEDIA]!!))
    }
}
