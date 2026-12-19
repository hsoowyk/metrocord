package app.metrocord

import app.metrocord.voice.Calls
import app.metrocord.voice.IpDiscovery
import app.metrocord.voice.RtpCrypto
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class VoiceTest {
    private val key = ByteArray(32) { it.toByte() }

    @Test fun rtpRoundTrip() {
        val a = RtpCrypto(key); val b = RtpCrypto(key)
        val opus = byteArrayOf(1, 2, 3, 4, 5, 6, 7)
        val pkt = a.seal(513, 960 * 3, 0x11223344, opus)
        assertEquals(12 + opus.size + 16 + 4, pkt.size)
        val p = b.open(pkt)!!
        assertEquals(0x11223344, p.ssrc); assertEquals(513, p.sequence); assertEquals(2880, p.timestamp); assertEquals(120, p.payloadType)
        assertArrayEquals(opus, p.payload)
        // o contador avança a cada pacote
        val second = a.seal(514, 3840, 0x11223344, opus)
        assertArrayEquals(byteArrayOf(0, 0, 0, 1), second.copyOfRange(second.size - 4, second.size))
    }

    @Test fun rtpRejectsTamperingAndRtcp() {
        val c = RtpCrypto(key)
        val pkt = c.seal(1, 960, 7, byteArrayOf(9, 9, 9))
        assertNull(c.open(pkt.copyOf().also { it[3] = (it[3] + 1).toByte() }))     // cabeçalho é AAD
        assertNull(c.open(pkt.copyOf().also { it[13] = (it[13].toInt() xor 1).toByte() })) // carga
        assertNull(RtpCrypto(ByteArray(32)).open(pkt))                                // chave errada
        assertNull(c.open(pkt.copyOf().also { it[1] = 0xC9.toByte() }))                 // RTCP (pt 73)
        assertNull(c.open(ByteArray(10)))
    }

    @Test fun rtpExtensionIsSkipped() {
        // pacote como o Discord manda: bit X, preâmbulo BEDE em claro, corpo da extensão cifrado
        val h = RtpCrypto.header(5, 4800, 42).also { it[0] = 0x90.toByte() }
        val pre = byteArrayOf(0xBE.toByte(), 0xDE.toByte(), 0, 1)
        val extBody = byteArrayOf(0x10, 0x7F, 0, 0)
        val opus = byteArrayOf(0x55, 0x66, 0x77)
        val nonce = byteArrayOf(0, 0, 0, 9)
        val iv = ByteArray(12).also { System.arraycopy(nonce, 0, it, 0, 4) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv)); updateAAD(h + pre) }
        val pkt = h + pre + cipher.doFinal(extBody + opus) + nonce
        val p = RtpCrypto(key).open(pkt)!!
        assertEquals(42, p.ssrc)
        assertArrayEquals(opus, p.payload)
    }

    @Test fun ipDiscovery() {
        val req = IpDiscovery.request(0x0A0B0C0D)
        assertEquals(74, req.size); assertEquals(1, req[1].toInt()); assertEquals(70, req[3].toInt())
        assertArrayEquals(byteArrayOf(10, 11, 12, 13), req.copyOfRange(4, 8))
        val resp = ByteArray(74).also { b ->
            b[1] = 2; b[3] = 70
            "203.0.113.7".toByteArray().copyInto(b, 8)
            b[72] = (50004 shr 8).toByte(); b[73] = 50004.toByte()
        }
        assertEquals("203.0.113.7" to 50004, IpDiscovery.parse(resp, 74))
        assertNull(IpDiscovery.parse(req, 74))
    }

    private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    @Test fun privacyCodeMatchesLibdave() {
        assertEquals("05870 81055 56138 05211 95724 94877", Calls.displayableCode(hex("aabbccddeebbccddeeffccddeeffaaddeeffaabbeeffaabbccffaabbccdd")))
        assertEquals("05870", Calls.displayableCode(hex("aabbccddee"), 5))
    }
}
