package com.mangotini.willow.data

import android.content.Context
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * A very short recent error log kept in this app's private storage on the phone only. It holds
 * the last [MAX_LINES] one-line messages, never cycle details, and is only read by the
 * Diagnostics screen. Nothing here is uploaded.
 *
 * Normal messages are cut to [MAX_MESSAGE_CHARS]. Crash entries written by [recordCrash] may be
 * longer ([MAX_CRASH_CHARS]) so they can hold the exception type, message and a short stack
 * trace, but they still stay on a single line. All writes are synchronised so a crash on a
 * background thread cannot corrupt the file.
 */
object ErrorLog {

    const val MAX_LINES = 20
    private const val MAX_MESSAGE_CHARS = 200
    private const val MAX_CRASH_CHARS = 600
    private const val FILE_NAME = "willow-errors.log"
    private val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.getDefault())

    private fun file(context: Context): File = File(context.applicationContext.filesDir, FILE_NAME)

    /** Adds one short line. Safe to call from anywhere: a failure here is ignored. */
    @Synchronized
    fun record(context: Context, message: String) {
        write(context, message, MAX_MESSAGE_CHARS)
    }

    /**
     * Adds one compact crash entry: exception type, message and a short stack trace. Safe to
     * call from an uncaught-exception handler: never throws, never recurses.
     */
    @Synchronized
    fun recordCrash(context: Context, throwable: Throwable) {
        val text = runCatching { CrashLogger.formatCrash(throwable) }
            .getOrElse { "Crash: ${throwable.javaClass.name}" }
        write(context, text, MAX_CRASH_CHARS)
    }

    private fun write(context: Context, message: String, maxChars: Int) {
        runCatching {
            val clean = message.replace('\n', ' ').replace('\r', ' ').trim().take(maxChars)
            if (clean.isEmpty()) return
            val file = file(context)
            val existing = readLines(file)
            val next = (existing + "${LocalDateTime.now().format(stamp)} \u00b7 $clean").takeLast(MAX_LINES)
            file.writeText(next.joinToString("\n"), Charsets.UTF_8)
        }
    }

    /** The recent lines, oldest first. Empty when nothing was recorded. */
    @Synchronized
    fun recent(context: Context): List<String> = runCatching { readLines(file(context)) }.getOrDefault(emptyList())

    @Synchronized
    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    private fun readLines(file: File): List<String> =
        if (file.isFile) file.readLines(Charsets.UTF_8).filter { it.isNotBlank() } else emptyList()
}
