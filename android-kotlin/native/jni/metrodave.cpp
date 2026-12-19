// Ponte JNI fina sobre a API C da libdave (app.metrocord.voice.Dave).
// Handles nativos trafegam como jlong; buffers como byte[].
#include <jni.h>
#include <android/log.h>
#include <dave/dave.h>
#include <cstring>
#include <string>
#include <vector>

#define FN(ret, name) extern "C" JNIEXPORT ret JNICALL Java_app_metrocord_voice_Dave_##name
#define TAG "dave"

static JavaVM* gVm = nullptr;
static jclass gDave = nullptr;
static jmethodID gOnFailure = nullptr;
static jmethodID gOnLog = nullptr;

static JNIEnv* env() {
    JNIEnv* e = nullptr;
    if (gVm->GetEnv(reinterpret_cast<void**>(&e), JNI_VERSION_1_6) == JNI_EDETACHED) gVm->AttachCurrentThread(&e, nullptr);
    return e;
}

static void onFailure(const char* source, const char* reason, void*) {
    __android_log_print(ANDROID_LOG_WARN, TAG, "MLS: %s: %s", source, reason);
    if (!gOnFailure) return;
    JNIEnv* e = env();
    jstring s = e->NewStringUTF(source ? source : "");
    jstring r = e->NewStringUTF(reason ? reason : "");
    e->CallStaticVoidMethod(gDave, gOnFailure, s, r);
    e->DeleteLocalRef(s); e->DeleteLocalRef(r);
}

static void onLog(DAVELoggingSeverity sev, const char* file, int line, const char* msg) {
    if (sev < DAVE_LOGGING_SEVERITY_WARNING || !gOnLog) return;
    JNIEnv* e = env();
    std::string text = std::string(file ? file : "") + ":" + std::to_string(line) + " " + (msg ? msg : "");
    jstring t = e->NewStringUTF(text.c_str());
    e->CallStaticVoidMethod(gDave, gOnLog, static_cast<jint>(sev), t);
    e->DeleteLocalRef(t);
}

extern "C" JNIEXPORT jint JNI_OnLoad(JavaVM* vm, void*) {
    gVm = vm;
    JNIEnv* e = env();
    jclass c = e->FindClass("app/metrocord/voice/Dave");
    if (c) {
        gDave = static_cast<jclass>(e->NewGlobalRef(c));
        gOnFailure = e->GetStaticMethodID(gDave, "onMlsFailure", "(Ljava/lang/String;Ljava/lang/String;)V");
        gOnLog = e->GetStaticMethodID(gDave, "onNativeLog", "(ILjava/lang/String;)V");
        if (e->ExceptionCheck()) e->ExceptionClear();
    }
    daveSetLogSinkCallback(onLog);
    return JNI_VERSION_1_6;
}

static std::vector<uint8_t> bytes(JNIEnv* e, jbyteArray a) {
    if (!a) return {};
    jsize n = e->GetArrayLength(a);
    std::vector<uint8_t> v(static_cast<size_t>(n));
    if (n) e->GetByteArrayRegion(a, 0, n, reinterpret_cast<jbyte*>(v.data()));
    return v;
}

static jbyteArray toJava(JNIEnv* e, const uint8_t* p, size_t n) {
    jbyteArray a = e->NewByteArray(static_cast<jsize>(n));
    if (n) e->SetByteArrayRegion(a, 0, static_cast<jsize>(n), reinterpret_cast<const jbyte*>(p));
    return a;
}

// Converte e libera um buffer alocado pela libdave.
static jbyteArray takeBuffer(JNIEnv* e, uint8_t* p, size_t n) {
    if (!p) return nullptr;
    jbyteArray a = toJava(e, p, n);
    daveFree(p);
    return a;
}

struct Str {
    JNIEnv* e; jstring s; const char* c;
    Str(JNIEnv* e_, jstring s_) : e(e_), s(s_), c(s_ ? e_->GetStringUTFChars(s_, nullptr) : nullptr) {}
    ~Str() { if (c) e->ReleaseStringUTFChars(s, c); }
};

#define SESSION reinterpret_cast<DAVESessionHandle>(h)

FN(jint, maxProtocolVersion)(JNIEnv*, jclass) { return daveMaxSupportedProtocolVersion(); }

FN(jlong, sessionCreate)(JNIEnv* e, jclass, jstring authSessionId) {
    Str id(e, authSessionId);
    return reinterpret_cast<jlong>(daveSessionCreate(nullptr, id.c, onFailure, nullptr));
}
FN(void, sessionDestroy)(JNIEnv*, jclass, jlong h) { daveSessionDestroy(SESSION); }
FN(void, sessionInit)(JNIEnv* e, jclass, jlong h, jint version, jlong groupId, jstring self) {
    Str u(e, self);
    daveSessionInit(SESSION, static_cast<uint16_t>(version), static_cast<uint64_t>(groupId), u.c);
}
FN(void, sessionReset)(JNIEnv*, jclass, jlong h) { daveSessionReset(SESSION); }
FN(void, sessionSetProtocolVersion)(JNIEnv*, jclass, jlong h, jint v) { daveSessionSetProtocolVersion(SESSION, static_cast<uint16_t>(v)); }
FN(jint, sessionGetProtocolVersion)(JNIEnv*, jclass, jlong h) { return daveSessionGetProtocolVersion(SESSION); }
FN(void, sessionSetExternalSender)(JNIEnv* e, jclass, jlong h, jbyteArray data) {
    auto v = bytes(e, data);
    daveSessionSetExternalSender(SESSION, v.data(), v.size());
}
FN(void, sessionAddRecognizedUser)(JNIEnv* e, jclass, jlong h, jstring u) { Str s(e, u); daveSessionAddRecognizedUser(SESSION, s.c); }
FN(void, sessionRemoveRecognizedUser)(JNIEnv* e, jclass, jlong h, jstring u) { Str s(e, u); daveSessionRemoveRecognizedUser(SESSION, s.c); }
FN(jbyteArray, sessionProcessProposals)(JNIEnv* e, jclass, jlong h, jbyteArray data) {
    auto v = bytes(e, data);
    uint8_t* out = nullptr; size_t n = 0;
    daveSessionProcessProposals(SESSION, v.data(), v.size(), &out, &n);
    return takeBuffer(e, out, n);
}
// 0 = aplicado, 1 = falhou, 2 = ignorado
FN(jint, sessionProcessCommit)(JNIEnv* e, jclass, jlong h, jbyteArray data) {
    auto v = bytes(e, data);
    DAVECommitResultHandle r = daveSessionProcessCommit(SESSION, v.data(), v.size());
    if (!r) return 1;
    jint code = daveCommitResultIsFailed(r) ? 1 : daveCommitResultIsIgnored(r) ? 2 : 0;
    daveCommitResultDestroy(r);
    return code;
}
FN(jboolean, sessionProcessWelcome)(JNIEnv* e, jclass, jlong h, jbyteArray data) {
    auto v = bytes(e, data);
    DAVEWelcomeResultHandle r = daveSessionProcessWelcome(SESSION, v.data(), v.size());
    if (!r) return JNI_FALSE;
    daveWelcomeResultDestroy(r);
    return JNI_TRUE;
}
FN(jbyteArray, sessionGetKeyPackage)(JNIEnv* e, jclass, jlong h) {
    uint8_t* out = nullptr; size_t n = 0;
    daveSessionGetMarshalledKeyPackage(SESSION, &out, &n);
    return takeBuffer(e, out, n);
}
FN(jbyteArray, sessionGetEpochAuthenticator)(JNIEnv* e, jclass, jlong h) {
    uint8_t* out = nullptr; size_t n = 0;
    daveSessionGetLastEpochAuthenticator(SESSION, &out, &n);
    return takeBuffer(e, out, n);
}
FN(jlong, sessionGetKeyRatchet)(JNIEnv* e, jclass, jlong h, jstring user) {
    Str u(e, user);
    return reinterpret_cast<jlong>(daveSessionGetKeyRatchet(SESSION, u.c));
}
FN(void, keyRatchetDestroy)(JNIEnv*, jclass, jlong k) { daveKeyRatchetDestroy(reinterpret_cast<DAVEKeyRatchetHandle>(k)); }

#define ENC reinterpret_cast<DAVEEncryptorHandle>(h)
FN(jlong, encryptorCreate)(JNIEnv*, jclass) { return reinterpret_cast<jlong>(daveEncryptorCreate()); }
FN(void, encryptorDestroy)(JNIEnv*, jclass, jlong h) { daveEncryptorDestroy(ENC); }
FN(void, encryptorSetKeyRatchet)(JNIEnv*, jclass, jlong h, jlong k) { daveEncryptorSetKeyRatchet(ENC, reinterpret_cast<DAVEKeyRatchetHandle>(k)); }
FN(void, encryptorSetPassthrough)(JNIEnv*, jclass, jlong h, jboolean on) { daveEncryptorSetPassthroughMode(ENC, on); }
FN(void, encryptorAssignSsrc)(JNIEnv*, jclass, jlong h, jint ssrc, jint codec) { daveEncryptorAssignSsrcToCodec(ENC, static_cast<uint32_t>(ssrc), static_cast<DAVECodec>(codec)); }
FN(jbyteArray, encryptorEncrypt)(JNIEnv* e, jclass, jlong h, jint mediaType, jint ssrc, jbyteArray frame, jint len) {
    std::vector<uint8_t> in(static_cast<size_t>(len));
    e->GetByteArrayRegion(frame, 0, len, reinterpret_cast<jbyte*>(in.data()));
    auto type = static_cast<DAVEMediaType>(mediaType);
    std::vector<uint8_t> out(daveEncryptorGetMaxCiphertextByteSize(ENC, type, in.size()));
    size_t written = 0;
    auto rc = daveEncryptorEncrypt(ENC, type, static_cast<uint32_t>(ssrc), in.data(), in.size(), out.data(), out.size(), &written);
    if (rc != DAVE_ENCRYPTOR_RESULT_CODE_SUCCESS) return nullptr;
    return toJava(e, out.data(), written);
}

#define DEC reinterpret_cast<DAVEDecryptorHandle>(h)
FN(jlong, decryptorCreate)(JNIEnv*, jclass) { return reinterpret_cast<jlong>(daveDecryptorCreate()); }
FN(void, decryptorDestroy)(JNIEnv*, jclass, jlong h) { daveDecryptorDestroy(DEC); }
FN(void, decryptorTransitionToKeyRatchet)(JNIEnv*, jclass, jlong h, jlong k) { daveDecryptorTransitionToKeyRatchet(DEC, reinterpret_cast<DAVEKeyRatchetHandle>(k)); }
FN(void, decryptorTransitionToPassthrough)(JNIEnv*, jclass, jlong h, jboolean on) { daveDecryptorTransitionToPassthroughMode(DEC, on); }
FN(jbyteArray, decryptorDecrypt)(JNIEnv* e, jclass, jlong h, jint mediaType, jbyteArray frame, jint offset, jint len) {
    std::vector<uint8_t> in(static_cast<size_t>(len));
    e->GetByteArrayRegion(frame, offset, len, reinterpret_cast<jbyte*>(in.data()));
    auto type = static_cast<DAVEMediaType>(mediaType);
    std::vector<uint8_t> out(daveDecryptorGetMaxPlaintextByteSize(DEC, type, in.size()));
    size_t written = 0;
    auto rc = daveDecryptorDecrypt(DEC, type, in.data(), in.size(), out.data(), out.size(), &written);
    if (rc != DAVE_DECRYPTOR_RESULT_CODE_SUCCESS) return nullptr;
    return toJava(e, out.data(), written);
}

// ---------------------------------------------------------------------------
// Opus (app.metrocord.voice.Opus): 48 kHz, quadros de 20 ms (960 amostras/canal).
// ---------------------------------------------------------------------------
#include <opus/opus.h>
#define OFN(ret, name) extern "C" JNIEXPORT ret JNICALL Java_app_metrocord_voice_Opus_##name

OFN(jlong, encoderCreate)(JNIEnv*, jclass, jint channels, jint bitrate) {
    int err = 0;
    OpusEncoder* enc = opus_encoder_create(48000, channels, OPUS_APPLICATION_VOIP, &err);
    if (err != OPUS_OK) return 0;
    opus_encoder_ctl(enc, OPUS_SET_BITRATE(bitrate));
    opus_encoder_ctl(enc, OPUS_SET_INBAND_FEC(1));
    opus_encoder_ctl(enc, OPUS_SET_PACKET_LOSS_PERC(10));
    opus_encoder_ctl(enc, OPUS_SET_SIGNAL(OPUS_SIGNAL_VOICE));
    return reinterpret_cast<jlong>(enc);
}
OFN(void, encoderDestroy)(JNIEnv*, jclass, jlong h) { opus_encoder_destroy(reinterpret_cast<OpusEncoder*>(h)); }
OFN(void, encoderSetBitrate)(JNIEnv*, jclass, jlong h, jint bitrate) { opus_encoder_ctl(reinterpret_cast<OpusEncoder*>(h), OPUS_SET_BITRATE(bitrate)); }
OFN(jbyteArray, encode)(JNIEnv* e, jclass, jlong h, jshortArray pcm, jint frameSize) {
    jshort* in = e->GetShortArrayElements(pcm, nullptr);
    unsigned char out[1500];
    int n = opus_encode(reinterpret_cast<OpusEncoder*>(h), in, frameSize, out, sizeof(out));
    e->ReleaseShortArrayElements(pcm, in, JNI_ABORT);
    if (n < 0) return nullptr;
    return toJava(e, out, static_cast<size_t>(n));
}
OFN(jlong, decoderCreate)(JNIEnv*, jclass, jint channels) {
    int err = 0;
    OpusDecoder* dec = opus_decoder_create(48000, channels, &err);
    return err == OPUS_OK ? reinterpret_cast<jlong>(dec) : 0;
}
OFN(void, decoderDestroy)(JNIEnv*, jclass, jlong h) { opus_decoder_destroy(reinterpret_cast<OpusDecoder*>(h)); }
// data == null: oculta perda de pacote (PLC). Devolve amostras por canal ou < 0 em erro.
OFN(jint, decode)(JNIEnv* e, jclass, jlong h, jbyteArray data, jint offset, jint len, jshortArray pcm, jint frameSize) {
    std::vector<uint8_t> in;
    if (data) { in.resize(static_cast<size_t>(len)); e->GetByteArrayRegion(data, offset, len, reinterpret_cast<jbyte*>(in.data())); }
    jshort* out = e->GetShortArrayElements(pcm, nullptr);
    int n = opus_decode(reinterpret_cast<OpusDecoder*>(h), data ? in.data() : nullptr, data ? len : 0, out, frameSize, 0);
    e->ReleaseShortArrayElements(pcm, out, 0);
    return n;
}
