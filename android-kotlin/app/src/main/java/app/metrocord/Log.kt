package app.metrocord

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.Snapshot
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors

/**
 * Logger do app: guarda as últimas entradas em memória (para a tela de logs),
 * grava em arquivo (para compartilhar) e repassa ao logcat.
 * Nunca registre tokens: o interceptor de REST já omite o cabeçalho Authorization.
 */
object Log {
    enum class Level(val tag: String) { V("V"), D("D"), I("I"), W("W"), E("E") }

    class Entry(val time: Long, val level: Level, val tag: String, val msg: String) {
        override fun toString() = "${FMT.get()!!.format(Date(time))} ${level.tag}/$tag: $msg"
    }

    private val FMT = ThreadLocal.withInitial { SimpleDateFormat("HH:mm:ss.SSS", Locale.US) }
    private const val MAX = 3000
    private const val MAX_FILE = 2L * 1024 * 1024

    /** Entradas visíveis na tela de logs (atualizadas na thread principal). */
    val entries = mutableStateListOf<Entry>()
    private val pending = ConcurrentLinkedQueue<Entry>()
    private val io = Executors.newSingleThreadExecutor { Thread(it, "log-writer").apply { isDaemon = true } }
    private var file: File? = null
    private var crashFile: File? = null
    @Volatile var verbose = false
    @Volatile private var flushScheduled = false
    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    fun init(ctx: Context) {
        if (file != null) return
        val dir = File(ctx.filesDir, "logs").apply { mkdirs() }
        file = File(dir, "metrocord.log")
        crashFile = File(dir, "crash.txt")
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                val text = "Thread: ${t.name}\nVersão: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
                    "Android: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}) ${android.os.Build.MODEL}\n\n" + stack(e) +
                    "\n\nÚltimos logs:\n" + entries.takeLast(80).joinToString("\n")
                crashFile?.writeText(text)
                file?.appendText("CRASH ${stack(e)}\n")
            }
            previous?.uncaughtException(t, e)
        }
        i("app", "Metrocord ${BuildConfig.VERSION_NAME} iniciado · Android ${android.os.Build.VERSION.RELEASE} (${android.os.Build.MODEL})")
    }

    fun v(tag: String, msg: String) { if (verbose) log(Level.V, tag, msg) }
    fun d(tag: String, msg: String) = log(Level.D, tag, msg)
    fun i(tag: String, msg: String) = log(Level.I, tag, msg)
    fun w(tag: String, msg: String, e: Throwable? = null) = log(Level.W, tag, if (e == null) msg else "$msg\n${stack(e)}")
    fun e(tag: String, msg: String, e: Throwable? = null) = log(Level.E, tag, if (e == null) msg else "$msg\n${stack(e)}")

    fun stack(e: Throwable): String = StringWriter().also { e.printStackTrace(PrintWriter(it)) }.toString().take(6000)

    fun log(level: Level, tag: String, msg: String) {
        val entry = Entry(System.currentTimeMillis(), level, tag, msg)
        runCatching {
            val prio = when (level) { Level.V -> 2; Level.D -> 3; Level.I -> 4; Level.W -> 5; Level.E -> 6 }
            android.util.Log.println(prio, "Metrocord/$tag", msg.take(4000))
        }
        pending.add(entry)
        if (!flushScheduled) { flushScheduled = true; main.post(::flush) }
        val f = file ?: return
        io.execute {
            runCatching {
                if (f.length() > MAX_FILE) { f.copyTo(File(f.parentFile, "metrocord.old.log"), overwrite = true); f.writeText("") }
                f.appendText(entry.toString() + "\n")
            }
        }
    }

    private fun flush() {
        flushScheduled = false
        val batch = generateSequence { pending.poll() }.toList()
        if (batch.isEmpty()) return
        Snapshot.withMutableSnapshot {
            entries.addAll(batch)
            if (entries.size > MAX) entries.removeRange(0, entries.size - MAX)
        }
    }

    /** Crash da execução anterior (se houver); apaga depois de ler. */
    fun takeCrash(): String? = crashFile?.takeIf { it.exists() }?.let { f -> runCatching { f.readText() }.getOrNull().also { f.delete() } }

    fun clear() { entries.clear(); io.execute { runCatching { file?.writeText("") } } }

    /** Arquivo com o log completo (para compartilhar). */
    fun export(ctx: Context): File {
        val out = File(ctx.cacheDir, "metrocord-log.txt")
        val old = file?.parentFile?.let { File(it, "metrocord.old.log") }
        out.writeText(
            "Metrocord ${BuildConfig.VERSION_NAME} · Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}) · ${android.os.Build.MODEL}\n\n" +
                (old?.takeIf { it.exists() }?.readText() ?: "") + (file?.takeIf { it.exists() }?.readText() ?: entries.joinToString("\n")),
        )
        return out
    }
}
