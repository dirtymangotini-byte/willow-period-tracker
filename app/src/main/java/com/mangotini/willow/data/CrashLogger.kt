package com.mangotini.willow.data

import android.content.Context
import android.os.Process
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Global uncaught-exception handler. Any crash on the main thread or a background thread first
 * writes the exception type, message and a short stack trace into the same phone-only log that
 * Diagnostics reads ([ErrorLog]), then hands the exception to the previous/default handler so
 * Android behaves as usual. Nothing here is uploaded and no cycle details are recorded.
 */
object CrashLogger {

    private const val MAX_FRAMES = 6
    private const val MAX_ENTRY_CHARS = 600

    private val installed = AtomicBoolean(false)
    private val lock = Any()

    @Volatile
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    /** Installs the handler once. Safe to call more than once. */
    fun install(context: Context) {
        if (!installed.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val default = Thread.getDefaultUncaughtExceptionHandler()
        synchronized(lock) { previousHandler = default }
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            // Never let logging fail or recurse into the crash path.
            runCatching { ErrorLog.recordCrash(appContext, throwable) }
            try {
                val previous = previousHandler
                if (previous != null) {
                    previous.uncaughtException(thread, throwable)
                } else {
                    Process.killProcess(Process.myPid())
                    kotlin.system.exitProcess(10)
                }
            } catch (_: Throwable) {
                Process.killProcess(Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    /** Records a crash into [ErrorLog]. Exposed so tests and other callers can use the same path. */
    fun record(context: Context, throwable: Throwable) {
        runCatching { ErrorLog.recordCrash(context.applicationContext, throwable) }
    }

    /** Builds one compact log line: type, message and a short stack trace. No newlines. */
    fun formatCrash(throwable: Throwable, maxFrames: Int = MAX_FRAMES): String {
        val type = throwable.javaClass.name.ifBlank { "Throwable" }
        val message = throwable.message?.replace('\n', ' ')?.replace('\r', ' ')?.trim().orEmpty()
            .ifBlank { "(no message)" }
        val frames = throwable.stackTrace
            .take(maxFrames)
            .joinToString(" <- ") { frame -> "${frame.className}.${frame.methodName}(${frame.fileName ?: "?"}:${frame.lineNumber})" }
        val head = "Crash: $type: $message"
        val full = if (frames.isBlank()) head else "$head [$frames]"
        return full.take(MAX_ENTRY_CHARS)
    }
}
