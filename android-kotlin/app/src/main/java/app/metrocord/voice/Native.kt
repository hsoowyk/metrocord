package app.metrocord.voice

import app.metrocord.Log

/** Carrega libmetrodave.so (libdave + Opus): arm64-v8a, armeabi-v7a e x86_64. */
object NativeLib {
    val loaded: Boolean by lazy {
        try { System.loadLibrary("metrodave"); true } catch (e: Throwable) { Log.w("voz", "biblioteca nativa indisponível: ${e.message}"); false }
    }
}

/** Ponte para a libdave (protocolo DAVE: criptografia de ponta a ponta de chamadas). Handles são ponteiros nativos. */
object Dave {
    const val MEDIA_AUDIO = 0
    const val CODEC_OPUS = 1
    const val COMMIT_OK = 0
    const val COMMIT_FAILED = 1
    const val COMMIT_IGNORED = 2

    val available get() = NativeLib.loaded
    val maxVersion: Int get() = if (available) maxProtocolVersion() else 0

    @JvmStatic fun onMlsFailure(source: String, reason: String) { Log.w("dave", "falha MLS em $source: $reason") }
    @JvmStatic fun onNativeLog(severity: Int, text: String) { if (severity >= 3) Log.e("dave", text) else Log.w("dave", text) }

    @JvmStatic external fun maxProtocolVersion(): Int
    @JvmStatic external fun sessionCreate(authSessionId: String?): Long
    @JvmStatic external fun sessionDestroy(h: Long)
    @JvmStatic external fun sessionInit(h: Long, version: Int, groupId: Long, selfUserId: String)
    @JvmStatic external fun sessionReset(h: Long)
    @JvmStatic external fun sessionSetProtocolVersion(h: Long, version: Int)
    @JvmStatic external fun sessionGetProtocolVersion(h: Long): Int
    @JvmStatic external fun sessionSetExternalSender(h: Long, data: ByteArray)
    @JvmStatic external fun sessionAddRecognizedUser(h: Long, userId: String)
    @JvmStatic external fun sessionRemoveRecognizedUser(h: Long, userId: String)
    @JvmStatic external fun sessionProcessProposals(h: Long, data: ByteArray): ByteArray?
    @JvmStatic external fun sessionProcessCommit(h: Long, data: ByteArray): Int
    @JvmStatic external fun sessionProcessWelcome(h: Long, data: ByteArray): Boolean
    @JvmStatic external fun sessionGetKeyPackage(h: Long): ByteArray?
    @JvmStatic external fun sessionGetEpochAuthenticator(h: Long): ByteArray?
    @JvmStatic external fun sessionGetKeyRatchet(h: Long, userId: String): Long
    @JvmStatic external fun keyRatchetDestroy(k: Long)

    @JvmStatic external fun encryptorCreate(): Long
    @JvmStatic external fun encryptorDestroy(h: Long)
    @JvmStatic external fun encryptorSetKeyRatchet(h: Long, k: Long)
    @JvmStatic external fun encryptorSetPassthrough(h: Long, on: Boolean)
    @JvmStatic external fun encryptorAssignSsrc(h: Long, ssrc: Int, codec: Int)
    @JvmStatic external fun encryptorEncrypt(h: Long, mediaType: Int, ssrc: Int, frame: ByteArray, len: Int): ByteArray?

    @JvmStatic external fun decryptorCreate(): Long
    @JvmStatic external fun decryptorDestroy(h: Long)
    @JvmStatic external fun decryptorTransitionToKeyRatchet(h: Long, k: Long)
    @JvmStatic external fun decryptorTransitionToPassthrough(h: Long, on: Boolean)
    @JvmStatic external fun decryptorDecrypt(h: Long, mediaType: Int, frame: ByteArray, offset: Int, len: Int): ByteArray?
}

/** Opus via libopus: 48 kHz, quadros de 20 ms. */
object Opus {
    const val RATE = 48_000
    const val FRAME = 960
    val SILENCE = byteArrayOf(0xF8.toByte(), 0xFF.toByte(), 0xFE.toByte())

    @JvmStatic external fun encoderCreate(channels: Int, bitrate: Int): Long
    @JvmStatic external fun encoderDestroy(h: Long)
    @JvmStatic external fun encoderSetBitrate(h: Long, bitrate: Int)
    @JvmStatic external fun encode(h: Long, pcm: ShortArray, frameSize: Int): ByteArray?
    @JvmStatic external fun decoderCreate(channels: Int): Long
    @JvmStatic external fun decoderDestroy(h: Long)
    @JvmStatic external fun decode(h: Long, data: ByteArray?, offset: Int, len: Int, pcm: ShortArray, frameSize: Int): Int
}
