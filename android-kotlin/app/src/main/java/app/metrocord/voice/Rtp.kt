package app.metrocord.voice

import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pacotes RTP do Discord com criptografia de transporte "aead_aes256_gcm_rtpsize":
 * [cabeçalho RTP (autenticado, em claro)] [carga cifrada + tag de 16 bytes] [contador de 4 bytes].
 * O IV de 12 bytes é o contador (big-endian) seguido de zeros. Uma extensão RTP tem o
 * preâmbulo de 4 bytes em claro (no AAD) e o corpo cifrado no começo da carga.
 */
class RtpCrypto(key: ByteArray) {
    private val key = SecretKeySpec(key, "AES")
    private var counter = 0

    data class Packet(val ssrc: Int, val sequence: Int, val timestamp: Int, val payloadType: Int, val payload: ByteArray)

    companion object {
        const val MODE = "aead_aes256_gcm_rtpsize"
        const val PAYLOAD_OPUS = 120
        const val HEADER = 12

        fun header(sequence: Int, timestamp: Int, ssrc: Int, payloadType: Int = PAYLOAD_OPUS) = ByteArray(HEADER).also { h ->
            h[0] = 0x80.toByte(); h[1] = payloadType.toByte()
            h[2] = (sequence shr 8).toByte(); h[3] = sequence.toByte()
            for (i in 0..3) h[4 + i] = (timestamp shr (24 - 8 * i)).toByte()
            for (i in 0..3) h[8 + i] = (ssrc shr (24 - 8 * i)).toByte()
        }

        private fun iv(nonce: ByteArray, off: Int) = ByteArray(12).also { System.arraycopy(nonce, off, it, 0, 4) }
        private fun int(b: ByteArray, o: Int) = ((b[o].toInt() and 0xff) shl 24) or ((b[o + 1].toInt() and 0xff) shl 16) or ((b[o + 2].toInt() and 0xff) shl 8) or (b[o + 3].toInt() and 0xff)
        private fun u16(b: ByteArray, o: Int) = ((b[o].toInt() and 0xff) shl 8) or (b[o + 1].toInt() and 0xff)
    }

    /** Cifra [payload] e monta o pacote completo para enviar por UDP. */
    fun seal(sequence: Int, timestamp: Int, ssrc: Int, payload: ByteArray): ByteArray {
        val h = header(sequence, timestamp, ssrc)
        val nonce = counter++
        val n = byteArrayOf((nonce shr 24).toByte(), (nonce shr 16).toByte(), (nonce shr 8).toByte(), nonce.toByte())
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv(n, 0))); updateAAD(h) }
        val sealed = c.doFinal(payload)
        return h + sealed + n
    }

    /** Abre um pacote recebido; null se não for RTP de mídia ou se a autenticação falhar. */
    fun open(data: ByteArray, length: Int = data.size): Packet? {
        if (length < HEADER + 16 + 4) return null
        if ((data[0].toInt() and 0xC0) != 0x80) return null
        val pt = data[1].toInt() and 0x7F
        if (pt in 72..76) return null // RTCP
        val cc = data[0].toInt() and 0x0F
        val ext = (data[0].toInt() and 0x10) != 0
        var aadEnd = HEADER + 4 * cc
        var extWords = 0
        if (ext) { if (length < aadEnd + 4) return null; extWords = u16(data, aadEnd + 2); aadEnd += 4 }
        val nonceOff = length - 4
        if (nonceOff - aadEnd < 16) return null
        return try {
            val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv(data, nonceOff))); updateAAD(data, 0, aadEnd) }
            val plain = c.doFinal(data, aadEnd, nonceOff - aadEnd)
            val skip = extWords * 4
            if (skip > plain.size) return null
            Packet(int(data, 8), u16(data, 2), int(data, 4), pt, plain.copyOfRange(skip, plain.size))
        } catch (e: Exception) { null }
    }
}

/** Pacote de descoberta de IP (74 bytes): tipo, tamanho 70, SSRC, endereço (64, termina em NUL), porta. */
object IpDiscovery {
    fun request(ssrc: Int) = ByteArray(74).also { b ->
        b[1] = 1; b[3] = 70
        for (i in 0..3) b[4 + i] = (ssrc shr (24 - 8 * i)).toByte()
    }

    fun parse(b: ByteArray, length: Int): Pair<String, Int>? {
        if (length < 74 || b[1].toInt() != 2) return null
        val end = (8 until 72).firstOrNull { b[it].toInt() == 0 } ?: 72
        val ip = String(b, 8, end - 8, Charsets.US_ASCII)
        val port = ((b[72].toInt() and 0xff) shl 8) or (b[73].toInt() and 0xff)
        return ip to port
    }
}
