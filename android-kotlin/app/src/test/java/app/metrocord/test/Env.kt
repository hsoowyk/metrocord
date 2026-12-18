package app.metrocord.test

import android.os.Looper
import app.metrocord.Client
import app.metrocord.net.Gateway
import app.metrocord.net.Rest
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/**
 * Ambiente compartilhado: um único servidor falso e um único cliente logado para todos os testes
 * (o [Client] é um singleton, como no app de verdade).
 */
object Env {
    val fake: FakeDiscord by lazy { FakeDiscord().start() }
    private var logged = false

    fun boot() {
        // Inicializa a parte gráfica nativa na thread do teste (senão o Coil a inicializa
        // numa thread de fundo e o Robolectric aborta com "Class not found: java/nio/FloatBuffer").
        runCatching {
            val bmp = android.graphics.Bitmap.createBitmap(4, 4, android.graphics.Bitmap.Config.ARGB_8888)
            val out = java.io.ByteArrayOutputStream(); bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            android.graphics.BitmapFactory.decodeByteArray(out.toByteArray(), 0, out.size())
            java.nio.FloatBuffer.allocate(1)
        }
        // Coil decodifica imagens em threads de fundo; no Robolectric a parte gráfica nativa só
        // funciona na thread principal, então nos testes a decodificação roda nela.
        coil3.SingletonImageLoader.setUnsafe { ctx ->
            coil3.ImageLoader.Builder(ctx)
                .components { add(coil3.network.okhttp.OkHttpNetworkFetcherFactory(callFactory = { Rest.client })) }
                .eventListener(app.metrocord.ImageErrors)
                .decoderCoroutineContext(kotlinx.coroutines.Dispatchers.Main.immediate)
                .interceptorCoroutineContext(kotlinx.coroutines.Dispatchers.Main.immediate)
                .build()
        }
        Rest.API = fake.api
        Rest.CDN = fake.cdn
        Gateway.URL = fake.gateway
        app.metrocord.net.RemoteAuth.URL = fake.remoteAuth
        Client.init(ApplicationProvider.getApplicationContext())
        app.metrocord.Log.verbose = true
        if (!logged || Client.token == null) {
            Client.loginWith("fake-token")
            logged = true
        }
        waitUntil(15_000, "READY") { Client.store.me != null && Client.connection == Gateway.State.CONNECTED }
    }

    /** Processa a fila da thread principal (Robolectric) até [cond] ser verdadeira. */
    fun waitUntil(timeoutMs: Long = 5_000, what: String = "condição", cond: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        val looper = shadowOf(Looper.getMainLooper())
        while (true) {
            looper.idleFor(Duration.ofMillis(50))
            if (cond()) return
            if (System.currentTimeMillis() > end) {
                val logs = app.metrocord.Log.entries.takeLast(40).joinToString("\n")
                throw AssertionError("Tempo esgotado esperando $what.\nÚltimos logs:\n$logs")
            }
            Thread.sleep(15)
        }
    }

    /** Deixa a thread principal rodar por um tempo (para efeitos assíncronos). */
    fun pump(ms: Long = 300) {
        val end = System.currentTimeMillis() + ms
        val looper = shadowOf(Looper.getMainLooper())
        while (System.currentTimeMillis() < end) { looper.idleFor(Duration.ofMillis(50)); Thread.sleep(15) }
    }

    fun requestsSince(mark: Int) = fake.requests.drop(mark)
}
