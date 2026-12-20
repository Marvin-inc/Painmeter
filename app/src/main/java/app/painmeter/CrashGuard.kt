package app.painmeter

import android.content.Context
import java.io.File

/**
 * Keeps the app openable after a crash: the error is written to a file, and when the previous run
 * died in its first seconds the next launch starts without the active route (the usual culprit
 * when a crash repeats at every launch) and offers to share the error report.
 */
object CrashGuard {
    private var file: File? = null
    private var startMs = 0L

    fun install(context: Context) {
        if (file != null) return
        file = File(context.filesDir, "last_crash.txt")
        startMs = System.currentTimeMillis()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            runCatching {
                file?.writeText("${System.currentTimeMillis() - startMs}\n${e.stackTraceToString().take(12_000)}")
            }
            previous?.uncaughtException(thread, e)
        }
    }

    /** The crash left by the previous run, if any (then forgotten): ms after launch, report text. */
    fun takeLastCrash(): Pair<Long, String>? {
        val f = file ?: return null
        if (!f.exists()) return null
        val text = runCatching { f.readText() }.getOrNull()
        f.delete()
        text ?: return null
        val ms = text.substringBefore('\n').toLongOrNull() ?: Long.MAX_VALUE
        return ms to text.substringAfter('\n')
    }
}
