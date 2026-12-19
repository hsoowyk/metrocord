package app.metrocord.voice

import app.metrocord.Log
import org.json.JSONObject

/**
 * Lado cliente do protocolo DAVE no gateway de voz (opcodes 21–31).
 * Mantém a sessão MLS, o cifrador da nossa mídia e um decifrador por participante.
 * Os callbacks enviam mensagens JSON ou binárias (opcode + dados) ao gateway de voz.
 */
class DaveHandler(
    private val selfUserId: Long,
    private val groupId: Long,
    private val sendJson: (op: Int, d: JSONObject) -> Unit,
    private val sendBinary: (op: Int, data: ByteArray) -> Unit,
) {
    companion object {
        const val OP_CLIENTS_CONNECT = 11
        const val OP_CLIENT_DISCONNECT = 13
        const val OP_PREPARE_TRANSITION = 21
        const val OP_EXECUTE_TRANSITION = 22
        const val OP_TRANSITION_READY = 23
        const val OP_PREPARE_EPOCH = 24
        const val OP_EXTERNAL_SENDER = 25
        const val OP_KEY_PACKAGE = 26
        const val OP_PROPOSALS = 27
        const val OP_COMMIT_WELCOME = 28
        const val OP_ANNOUNCE_COMMIT = 29
        const val OP_WELCOME = 30
        const val OP_INVALID_COMMIT_WELCOME = 31

        private fun u16(b: ByteArray, o: Int) = ((b[o].toInt() and 0xff) shl 8) or (b[o + 1].toInt() and 0xff)
    }

    private val session = Dave.sessionCreate(null)
    private val encryptor = Dave.encryptorCreate()
    private val decryptors = HashMap<Long, Long>()
    private val recognized = LinkedHashSet<Long>()
    /** transition_id → versão do protocolo que entra em vigor no "execute". */
    private val pending = HashMap<Int, Int>()
    @Volatile var protocolVersion = 0; private set
    @Volatile var closed = false; private set
    /** Verdadeiro depois do primeiro epoch MLS: a mídia está cifrada de ponta a ponta. */
    @Volatile var e2ee = false; private set
    var onE2eeChanged: (Boolean) -> Unit = {}

    init {
        Dave.encryptorSetPassthrough(encryptor, true)
    }

    // --------------------------------------------------------------- participantes

    fun usersConnected(ids: List<Long>) = synchronized(this) {
        ids.filter { it != selfUserId }.forEach { id ->
            if (recognized.add(id)) Dave.sessionAddRecognizedUser(session, id.toString())
            decryptorFor(id)
        }
    }

    fun userDisconnected(id: Long) = synchronized(this) {
        recognized.remove(id)
        Dave.sessionRemoveRecognizedUser(session, id.toString())
        decryptors.remove(id)?.let(Dave::decryptorDestroy)
    }

    private fun decryptorFor(userId: Long): Long = decryptors.getOrPut(userId) {
        Dave.decryptorCreate().also { if (protocolVersion == 0) Dave.decryptorTransitionToPassthrough(it, true) }
    }

    // --------------------------------------------------------------- mídia

    fun assignSsrc(ssrc: Int) = Dave.encryptorAssignSsrc(encryptor, ssrc, Dave.CODEC_OPUS)

    /** Cifra um quadro Opus nosso (ou devolve o mesmo quadro no modo passthrough). */
    fun encrypt(ssrc: Int, frame: ByteArray): ByteArray? = synchronized(this) {
        if (closed) return null
        Dave.encryptorEncrypt(encryptor, Dave.MEDIA_AUDIO, ssrc, frame, frame.size)
    }

    /** Decifra um quadro de [userId]; null se não der (chave ainda não chegou, etc.). */
    fun decrypt(userId: Long, frame: ByteArray): ByteArray? = synchronized(this) {
        if (closed) return null
        if (protocolVersion == 0 && !e2ee) return frame
        Dave.decryptorDecrypt(decryptorFor(userId), Dave.MEDIA_AUDIO, frame, 0, frame.size)
    }

    // --------------------------------------------------------------- protocolo

    /** Descrição da sessão (op 4): define a versão inicial e, se > 0, entra no grupo MLS. */
    fun onSessionDescription(version: Int) = synchronized(this) {
        protocolVersion = version
        Log.i("dave", "versão do protocolo: $version")
        if (version > 0) startEpoch(version) else setPassthrough(true)
    }

    private fun startEpoch(version: Int) {
        Dave.sessionInit(session, version, groupId, selfUserId.toString())
        val kp = Dave.sessionGetKeyPackage(session)
        if (kp == null) { Log.e("dave", "sem key package"); return }
        sendBinary(OP_KEY_PACKAGE, kp)
    }

    fun onJson(op: Int, d: JSONObject): Unit = synchronized(this) {
        when (op) {
            OP_CLIENTS_CONNECT -> {
                val a = d.optJSONArray("user_ids") ?: return
                usersConnected((0 until a.length()).mapNotNull { a.optString(it).toLongOrNull() })
            }
            OP_CLIENT_DISCONNECT -> d.optString("user_id").toLongOrNull()?.let(::userDisconnected)
            OP_PREPARE_TRANSITION -> {
                val tid = d.optInt("transition_id"); val v = d.optInt("protocol_version")
                pending[tid] = v
                if (v == 0) decryptors.values.forEach { Dave.decryptorTransitionToPassthrough(it, true) }
                if (tid == 0) execute(tid) else sendJson(OP_TRANSITION_READY, JSONObject().put("transition_id", tid))
            }
            OP_EXECUTE_TRANSITION -> execute(d.optInt("transition_id"))
            OP_PREPARE_EPOCH -> {
                val epoch = d.optLong("epoch"); val v = d.optInt("protocol_version")
                // Epoch 1 = grupo novo (alguém saiu/entrou e o grupo foi refeito): começa de novo.
                if (epoch == 1L) { protocolVersion = v; Dave.sessionReset(session); startEpoch(v) }
            }
        }
    }

    /** Mensagem binária do servidor, já sem o número de sequência: [opcode][dados]. */
    fun onBinary(op: Int, data: ByteArray, offset: Int): Unit = synchronized(this) {
        val body = data.copyOfRange(offset, data.size)
        when (op) {
            OP_EXTERNAL_SENDER -> Dave.sessionSetExternalSender(session, body)
            OP_PROPOSALS -> Dave.sessionProcessProposals(session, body)?.let { sendBinary(OP_COMMIT_WELCOME, it) }
            OP_ANNOUNCE_COMMIT -> {
                if (body.size < 2) return
                val tid = u16(body, 0)
                val r = Dave.sessionProcessCommit(session, body.copyOfRange(2, body.size))
                when (r) {
                    Dave.COMMIT_OK -> keysReady(tid)
                    Dave.COMMIT_IGNORED -> Log.d("dave", "commit ignorado ($tid)")
                    else -> recover(tid, "commit inválido")
                }
            }
            OP_WELCOME -> {
                if (body.size < 2) return
                val tid = u16(body, 0)
                if (Dave.sessionProcessWelcome(session, body.copyOfRange(2, body.size))) keysReady(tid) else recover(tid, "welcome inválido")
            }
            else -> Log.d("dave", "opcode binário desconhecido $op")
        }
    }

    /** Novo epoch aplicado: decifradores trocam de chave já; o cifrador espera o "execute". */
    private fun keysReady(tid: Int) {
        val v = Dave.sessionGetProtocolVersion(session).takeIf { it > 0 } ?: protocolVersion.coerceAtLeast(1)
        recognized.forEach { id ->
            val k = Dave.sessionGetKeyRatchet(session, id.toString())
            if (k != 0L) { Dave.decryptorTransitionToKeyRatchet(decryptorFor(id), k); Dave.keyRatchetDestroy(k) }
        }
        pending[tid] = v
        if (tid == 0) execute(tid) else sendJson(OP_TRANSITION_READY, JSONObject().put("transition_id", tid))
    }

    private fun execute(tid: Int) {
        val v = pending.remove(tid) ?: protocolVersion
        protocolVersion = v
        if (v == 0) { setPassthrough(true); return }
        val k = Dave.sessionGetKeyRatchet(session, selfUserId.toString())
        if (k != 0L) {
            Dave.encryptorSetKeyRatchet(encryptor, k); Dave.keyRatchetDestroy(k)
            Dave.encryptorSetPassthrough(encryptor, false)
            if (!e2ee) { e2ee = true; onE2eeChanged(true) }
            Log.i("dave", "transição $tid aplicada: mídia cifrada de ponta a ponta")
        }
    }

    private fun setPassthrough(on: Boolean) {
        Dave.encryptorSetPassthrough(encryptor, on)
        decryptors.values.forEach { Dave.decryptorTransitionToPassthrough(it, on) }
        if (on && e2ee) { e2ee = false; onE2eeChanged(false) }
    }

    /** Commit/welcome inválido: avisa o servidor e entra de novo com um key package novo. */
    private fun recover(tid: Int, why: String) {
        Log.w("dave", "$why (transição $tid): reentrando no grupo")
        sendJson(OP_INVALID_COMMIT_WELCOME, JSONObject().put("transition_id", tid))
        Dave.sessionReset(session)
        startEpoch(protocolVersion.coerceAtLeast(1))
    }

    /** Código de verificação (como o do app oficial): derivado do autenticador do epoch atual. */
    fun epochAuthenticator(): ByteArray? = synchronized(this) { if (closed) null else Dave.sessionGetEpochAuthenticator(session) }

    fun close(): Unit = synchronized(this) {
        if (closed) return
        closed = true
        decryptors.values.forEach(Dave::decryptorDestroy); decryptors.clear()
        Dave.encryptorDestroy(encryptor)
        Dave.sessionDestroy(session)
    }
}
