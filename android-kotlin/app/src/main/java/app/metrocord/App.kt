package app.metrocord

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import app.metrocord.net.Rest

class App : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        Log.init(this)
        Client.init(this)
    }

    /** Carregador de imagens com cache em memória limitado (o app deve ser leve). */
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        Rest.init(cacheDir)
        return ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { Rest.client }))
                add(AnimatedImageDecoder.Factory())
            }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.15).build() }
            .diskCache {
                coil3.disk.DiskCache.Builder().directory(cacheDir.resolve("img").absolutePath.let { okio.Path.Companion.run { it.toPath() } })
                    .maxSizeBytes(128L * 1024 * 1024).build()
            }
            .crossfade(false)
            .eventListener(ImageErrors)
            .build()
    }
}

/** Registra no log as imagens que falharam ao carregar. */
object ImageErrors : coil3.EventListener() {
    override fun onError(request: coil3.request.ImageRequest, result: coil3.request.ErrorResult) {
        if (request.data == coil3.request.NullRequestData) return // imagem sem endereço (ex.: sem avatar): esperado
        Log.w("img", "falha ao carregar ${request.data}: ${result.throwable.javaClass.simpleName}: ${result.throwable.message}")
    }
}
