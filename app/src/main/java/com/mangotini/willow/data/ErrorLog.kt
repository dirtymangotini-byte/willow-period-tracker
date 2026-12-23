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
 */
object ErrorLog {

    const val MAX_LINES = 20
    private const val FILE_NAME = "willow-errors.log"
    private val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.getDefault())

    private fun file(context: Context): File = File(context.applicationContext.filesDir, FILE_NAME)

    /** Adds one short line. Safe to call from anywhere: a failure here is ignored. */
    fun record(context: Context, message: String) {
        runCatching {
            val clean = message.replace('\n', ' ').replace('\r', ' ').trim().take(200)
            if (clean.isEmpty()) return
            val file = file(context)
            val existing = readLines(file)
            val next = (existing + "${LocalDateTime.now().format(stamp)} \u00b7 $clean").takeLast(MAX_LINES)
            file.writeText(next.joinToString("\n"), Charsets.UTF_8)
        }
    }

    /** The recent lines, oldest first. Empty when nothing was recorded. */
    fun recent(context: Context): List<String> = runCatching { readLines(file(context)) }.getOrDefault(emptyList())

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    private fun readLines(file: File): List<String> =
        if (file.isFile) file.readLines(Charsets.UTF_8).filter { it.isNotBlank() } else emptyList()
}
