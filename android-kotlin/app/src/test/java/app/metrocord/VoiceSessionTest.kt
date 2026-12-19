package app.metrocord

import app.metrocord.voice.IpDiscovery
import app.metrocord.voice.RtpCrypto
import app.metrocord.voice.VoiceSession
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** Fluxo completo da voz contra um servidor falso: gateway v8, descoberta UDP, RTP cifrado nos dois sentidos. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VoiceSessionTest {
    private val key = ByteArray(32) { (it * 7).toByte() }
    private val server = MockWebServer()
    private val udp = DatagramSocket(0, InetAddress.getLoopbackAddress())
    private val ops = LinkedBlockingQueue<JSONObject>()
    private val received = LinkedBlockingQueue<ByteArray>()
    @Volatile private var client: java.net.SocketAddress? = null

    @After fun tearDown() { udp.close(); runCatching { server.close() } }

    private fun udpLoop() = Thread {
        val buf = ByteArray(2048)
        while (!udp.isClosed) {
            val p = DatagramPacket(buf, buf.size)
            try { udp.receive(p) } catch (e: Exception) { break }
            val data = buf.copyOf(p.length)
            if (p.length == 74 && data[1].toInt() == 1) {
                client = p.socketAddress
                val resp = ByteArray(74).also { b -> b[1] = 2; b[3] = 70; "198.51.100.9".toByteArray().copyInto(b, 8); b[72] = 0x13; b[73] = 0x88.toByte() }
                udp.send(DatagramPacket(resp, 74, p.socketAddress))
            } else received.add(data)
        }
    }.apply { isDaemon = true; start() }

    @Test fun fullVoiceFlow() {
        udpLoop()
        server.enqueue(MockResponse.Builder().webSocketUpgrade(object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(JSONObject().put("op", 8).put("d", JSONObject().put("heartbeat_interval", 60000)).toString())
            }
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(1000, null) }
            override fun onMessage(webSocket: WebSocket, text: String) {
                val o = JSONObject(text); ops.add(o)
                when (o.getInt("op")) {
                    0 -> webSocket.send(JSONObject().put("op", 2).put("d", JSONObject().put("ssrc", 111).put("ip", "127.0.0.1").put("port", udp.localPort)
                        .put("modes", JSONArray().put("xsalsa20_poly1305").put(RtpCrypto.MODE))).toString())
                    1 -> {
                        webSocket.send(JSONObject().put("op", 4).put("seq", 1).put("d", JSONObject().put("mode", RtpCrypto.MODE).put("dave_protocol_version", 0)
                            .put("secret_key", JSONArray().apply { key.forEach { put(it.toInt() and 0xff) } })).toString())
                        webSocket.send(JSONObject().put("op", 5).put("seq", 2).put("d", JSONObject().put("user_id", "222").put("ssrc", 333).put("speaking", 1)).toString())
                    }
                }
            }
        }).build())
        server.start()

        val states = CopyOnWriteArrayList<VoiceSession.State>()
        val audio = LinkedBlockingQueue<Pair<Long, ByteArray>>()
        val s = VoiceSession(10, 20, 30, "sess", "tok", "ws://127.0.0.1:${server.port}", object : VoiceSession.Listener {
            override fun onState(state: VoiceSession.State, reason: String?) { states += state }
            override fun onAudio(userId: Long, ssrc: Int, opus: ByteArray, sequence: Int) { audio.add(userId to opus) }
        })
        s.start()

        val identify = ops.poll(5, TimeUnit.SECONDS)!!
        assertEquals(0, identify.getInt("op"))
        identify.getJSONObject("d").let { d ->
            assertEquals("10", d.getString("server_id")); assertEquals("30", d.getString("user_id"))
            assertEquals("sess", d.getString("session_id")); assertEquals("tok", d.getString("token"))
            assertTrue(d.has("max_dave_protocol_version"))
        }
        val select = ops.poll(10, TimeUnit.SECONDS)!!
        assertEquals(1, select.getInt("op"))
        select.getJSONObject("d").getJSONObject("data").let { d ->
            assertEquals("198.51.100.9", d.getString("address")); assertEquals(5000, d.getInt("port")); assertEquals(RtpCrypto.MODE, d.getString("mode"))
        }
        val speaking = ops.poll(5, TimeUnit.SECONDS)!!
        assertEquals(5, speaking.getInt("op")); assertEquals(111, speaking.getJSONObject("d").getInt("ssrc"))
        val deadline = System.currentTimeMillis() + 5000
        while (VoiceSession.State.CONNECTED !in states && System.currentTimeMillis() < deadline) Thread.sleep(20)
        assertTrue(VoiceSession.State.CONNECTED in states)

        // envio: o servidor abre o pacote com a mesma chave
        val frame = byteArrayOf(0x78, 1, 2, 3)
        s.send(frame)
        val pkt = received.poll(5, TimeUnit.SECONDS)!!
        val opened = RtpCrypto(key).open(pkt)!!
        assertEquals(111, opened.ssrc); assertArrayEquals(frame, opened.payload)

        // recebimento: pacote do ssrc 333 chega como áudio do usuário 222
        Thread.sleep(200) // laço de recepção iniciado após a descrição da sessão
        val incoming = RtpCrypto(key).seal(1, 960, 333, byteArrayOf(9, 8, 7))
        udp.send(DatagramPacket(incoming, incoming.size, client))
        val (uid, opus) = audio.poll(5, TimeUnit.SECONDS)!!
        assertEquals(222L, uid); assertArrayEquals(byteArrayOf(9, 8, 7), opus)

        s.close()
        assertEquals(IpDiscovery.request(111).size, 74)
    }
}
