package com.mangotini.willow.data

import com.mangotini.willow.domain.DayLog
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Short phone-to-phone transfer code. The code holds the person's logs as compressed JSON with
 * the author on every entry. It is not encrypted, so it is only as private as the place it is
 * shared to. The receiver enters the code, and [decode] gives back the logs for merging.
 */
object TransferCodec {

    const val PREFIX = "WILLOW-TRANSFER-1:"

    /** Encodes one person's logs into a single transfer code. */
    fun encode(authorName: String, logs: List<DayLog>): String {
        val author = authorName.trim().ifEmpty { "Me" }
        val stamped = logs.sortedBy { it.date }.map { if (it.author.isBlank()) it.copy(author = author) else it }
        val profile = UserProfile(onboarded = true, lastPeriodStart = stamped.firstOrNull()?.date ?: java.time.LocalDate.now())
        val json = BackupCodec.encode(profile, ReminderSettings(), stamped)
        val gz = ByteArrayOutputStream()
        GZIPOutputStream(gz).use { it.write(json.toByteArray(Charsets.UTF_8)) }
        return PREFIX + Base64.getEncoder().encodeToString(gz.toByteArray())
    }

    /** Reads a transfer code back into logs. Returns null when the code is not valid. */
    fun decode(code: String?): List<DayLog>? {
        val clean = code?.trim().orEmpty()
        if (!clean.startsWith(PREFIX)) return null
        return runCatching {
            val bytes = Base64.getDecoder().decode(clean.removePrefix(PREFIX))
            val json = GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes().toString(Charsets.UTF_8) }
            val parsed = BackupCodec.decode(json)
            (parsed as? BackupParseResult.Success)?.data?.logs
        }.getOrNull()
    }
}
