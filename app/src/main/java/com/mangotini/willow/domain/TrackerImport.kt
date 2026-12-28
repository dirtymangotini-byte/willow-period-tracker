package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import net.lingala.zip4j.ZipFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Which tracker an imported CSV probably came from. Only a guess to pick default columns. */
enum class ImportSource(private val labelRes: Int) {
    FLO(R.string.import_src_flo),
    CLUE(R.string.import_src_clue),
    APPLE_HEALTH(R.string.import_src_apple_health),
    GOOGLE_HEALTH(R.string.import_src_google_health),
    GENERIC(R.string.import_src_generic);

    val label: String get() = AppStrings.get(labelRes)
}

/** A pasted CSV split into a header row and data rows, all kept as text. */
data class ImportTable(
    val headers: List<String>,
    val rows: List<List<String>>,
    val delimiter: Char
)

/** Result of mapping columns: the days Willow would import. */
data class ImportPreview(
    val logs: List<DayLog>,
    val totalRows: Int,
    val skipped: Int
)

/** Which kind of export file was opened. */
enum class ExportKind { FLO_JSON, CLUE_JSON, CLUE_ZIP, CSV }

/** A parsed export file, ready for the column check and preview. */
data class ImportFileData(
    val table: ImportTable,
    val source: ImportSource,
    val kind: ExportKind,
    val detail: String? = null
)

/** Why an export file could not be read. */
enum class ImportFileError { NEEDS_PASSWORD, WRONG_PASSWORD, NOT_RECOGNISED, UNREADABLE }

/** Result of reading a picked export file. */
sealed class ImportFileResult {
    data class Ok(val data: ImportFileData) : ImportFileResult()
    data class Error(val reason: ImportFileError) : ImportFileResult()
}

/**
 * Reads a CSV export from another period tracker (Flo, Clue, Apple Health, Google Health
 * History, or any CSV with a date and a flow column). No network, no file upload: the text
 * stays on the phone and is parsed here.
 *
 * The user picks the columns in a plain screen. These helpers guess the columns so the screen
 * can start with a sensible choice, and turn the rows into [DayLog]s.
 */
object TrackerImport {

    private val dayFirstFormats = listOf(
        DateTimeFormatter.ofPattern("d/M/yyyy", Locale.UK),
        DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.UK),
        DateTimeFormatter.ofPattern("d-M-yyyy", Locale.UK),
        DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.UK),
        DateTimeFormatter.ofPattern("d.M.yyyy", Locale.UK),
        DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.UK),
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK),
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)
    )

    private val monthFirstFormats = listOf(
        DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.UK),
        DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.UK),
        DateTimeFormatter.ofPattern("MMM d yyyy", Locale.UK),
        DateTimeFormatter.ofPattern("MMMM d yyyy", Locale.UK),
        DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.UK)
    )

    /**
     * Splits CSV text into headers and rows. Accepts comma, semicolon or tab separators and
     * quoted fields. Returns null when there is nothing usable.
     */
    fun parse(text: String): ImportTable? {
        val trimmed = text.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) return null
        val delimiter = detectDelimiter(trimmed)
        val records = splitRecords(trimmed, delimiter).filter { row -> row.any { it.isNotBlank() } }
        if (records.isEmpty()) return null
        val first = records.first()
        val firstCellDate = first.firstOrNull()?.let { parseDate(it) }
        return if (firstCellDate != null) {
            // No header row: make one up so every column can still be picked.
            val width = records.maxOf { it.size }
            val headers = (1..width).map { AppStrings.get(R.string.import_column, it) }
            ImportTable(headers, records, delimiter)
        } else {
            val headers = first.mapIndexed { index, name -> name.trim().ifBlank { AppStrings.get(R.string.import_column, index + 1) } }
            ImportTable(headers, records.drop(1), delimiter)
        }
    }

    /** Guesses which tracker the CSV came from, using the header words. */
    fun detectSource(table: ImportTable): ImportSource {
        val header = table.headers.joinToString(" ").lowercase(Locale.ROOT)
        return when {
            "clue" in header -> ImportSource.CLUE
            Regex("\\bflo\\b").containsMatchIn(header) -> ImportSource.FLO
            "google" in header || "fitbit" in header || "health connect" in header -> ImportSource.GOOGLE_HEALTH
            "apple" in header || "healthkit" in header || "health app" in header -> ImportSource.APPLE_HEALTH
            "startdate" in header || "start date" in header || "hkquantity" in header -> ImportSource.APPLE_HEALTH
            "menstruation" in header || "menstrual" in header || "period flow" in header || "cycle start" in header ->
                ImportSource.GOOGLE_HEALTH
            else -> ImportSource.GENERIC
        }
    }

    /** Best guess for the date column, or null when none looks like dates. */
    fun guessDateColumn(table: ImportTable): Int? {
        val byName = table.headers.indexOfFirst { header ->
            val h = header.lowercase(Locale.ROOT)
            "date" in h || "day" in h || "start" in h
        }
        if (byName >= 0) return byName
        return table.headers.indices.firstOrNull { column ->
            val values = table.rows.mapNotNull { it.getOrNull(column)?.takeIf { cell -> cell.isNotBlank() } }
            values.isNotEmpty() && values.count { parseDate(it) != null } * 2 > values.size
        }
    }

    /** Best guess for the flow column, or null when none looks like flow. */
    fun guessFlowColumn(table: ImportTable): Int? {
        val byName = table.headers.indexOfFirst { header ->
            val h = header.lowercase(Locale.ROOT)
            "flow" in h || "bleeding" in h || "menstruation" in h || "menstrual" in h || "period" in h
        }
        if (byName >= 0) return byName
        return table.headers.indices.firstOrNull { column ->
            val values = table.rows.mapNotNull { it.getOrNull(column)?.takeIf { cell -> cell.isNotBlank() } }
            values.isNotEmpty() && values.count { parseFlow(it) != null } * 2 > values.size
        }
    }

    /** Best guess for a note column, or null when there is none. */
    fun guessNoteColumn(table: ImportTable): Int? =
        table.headers.indexOfFirst { header ->
            val h = header.lowercase(Locale.ROOT)
            "note" in h || "comment" in h || "memo" in h
        }.takeIf { it >= 0 }

    /** Reads the common export date shapes: ISO, day-first, month-name and US numeric dates. */
    fun parseDate(text: String): LocalDate? {
        val raw = text.trim().trim('"')
        if (raw.isEmpty()) return null
        // Apple Health and Google exports often add a time and zone: "2026-12-01 00:00:00 +0000".
        val datePart = raw.substringBefore('T').substringBefore(' ').trim()
        val iso = datePart.replace('/', '-')
        runCatching { return LocalDate.parse(iso) }
        val withTimeRemoved = raw.substringBefore('T').trim()
        for (format in dayFirstFormats + monthFirstFormats) {
            runCatching { return LocalDate.parse(withTimeRemoved, format) }
            runCatching { return LocalDate.parse(datePart, format) }
        }
        return null
    }

    /** Reads a flow word from another app. Unknown or empty values give null. */
    fun parseFlow(text: String): FlowLevel? {
        val value = text.trim().lowercase(Locale.ROOT)
        if (value.isEmpty()) return null
        if (value in setOf("none", "no", "n/a", "na", "-", "–", "0", "false", "no flow", "dry")) return null
        return when {
            "spot" in value -> FlowLevel.SPOTTING
            "heavy" in value || "very heavy" in value -> FlowLevel.HEAVY
            "medium" in value || "moderate" in value || "normal" in value -> FlowLevel.MEDIUM
            "light" in value || "very light" in value -> FlowLevel.LIGHT
            else -> null
        }
    }

    /**
     * Turns the mapped rows into days to import. Rows with no readable date, rows dated after
     * [today], and rows with neither a flow nor a note are skipped. When a date appears twice,
     * the later flow wins and notes are joined.
     */
    fun buildLogs(
        table: ImportTable,
        dateColumn: Int,
        flowColumn: Int?,
        noteColumn: Int?,
        today: LocalDate
    ): ImportPreview {
        val byDate = LinkedHashMap<LocalDate, DayLog>()
        var skipped = 0
        for (row in table.rows) {
            val date = row.getOrNull(dateColumn)?.let { parseDate(it) }
            if (date == null || date.isAfter(today)) {
                skipped++
                continue
            }
            val flow = flowColumn?.let { column -> row.getOrNull(column)?.let { parseFlow(it) } }
            val note = noteColumn?.let { column -> row.getOrNull(column)?.trim().orEmpty() }.orEmpty().take(1000)
            if (flow == null && note.isBlank()) {
                skipped++
                continue
            }
            val previous = byDate[date]
            byDate[date] = if (previous == null) {
                DayLog(date = date, flow = flow, note = note)
            } else {
                previous.copy(
                    flow = flow ?: previous.flow,
                    note = listOf(previous.note, note).filter { it.isNotBlank() }.distinct().joinToString(" ")
                )
            }
        }
        return ImportPreview(
            logs = byDate.values.sortedBy { it.date },
            totalRows = table.rows.size,
            skipped = skipped
        )
    }

    // ---------------------------------------------------------------- Picked export files

    /**
     * Reads a picked export file on the phone. Accepts Flo JSON exports, Clue ZIP exports
     * (plain or password-protected) and CSV text files. Nothing leaves the phone.
     */
    fun readExportFile(file: File, password: String? = null): ImportFileResult {
        if (!file.exists() || file.length() == 0L) return ImportFileResult.Error(ImportFileError.NOT_RECOGNISED)
        return runCatching { readExportFileInner(file, password) }
            .getOrElse { ImportFileResult.Error(ImportFileError.UNREADABLE) }
    }

    /** True when the file starts with a ZIP header. */
    fun isZipFile(file: File): Boolean {
        if (!file.exists() || file.length() < 4) return false
        val head = runCatching {
            file.inputStream().use { input -> ByteArray(4).also { input.read(it) } }
        }.getOrNull() ?: return false
        return head[0] == 0x50.toByte() && head[1] == 0x4B.toByte() &&
            (head[2] == 0x03.toByte() || head[2] == 0x05.toByte() || head[2] == 0x07.toByte())
    }

    private fun readExportFileInner(file: File, password: String?): ImportFileResult {
        if (isZipFile(file)) return readZip(file, password)
        val text = file.readText(Charsets.UTF_8).removePrefix("\uFEFF")
        return parseExportText(text, null)
    }

    private fun readZip(file: File, password: String?): ImportFileResult {
        val zip = ZipFile(file)
        val isValid = runCatching { zip.isValidZipFile }.getOrDefault(false)
        if (!isValid) return ImportFileResult.Error(ImportFileError.NOT_RECOGNISED)
        val encrypted = runCatching { zip.isEncrypted }.getOrDefault(false)
        if (encrypted && password.isNullOrEmpty()) return ImportFileResult.Error(ImportFileError.NEEDS_PASSWORD)
        if (!password.isNullOrEmpty()) zip.setPassword(password.toCharArray())
        val headers = runCatching { zip.fileHeaders }.getOrNull()
            ?: return ImportFileResult.Error(if (encrypted) ImportFileError.WRONG_PASSWORD else ImportFileError.UNREADABLE)
        val files = headers.filter { !it.isDirectory && it.fileName.substringAfterLast('/').isNotEmpty() }
        val ordered = files.sortedBy { header ->
            val name = header.fileName.substringAfterLast('/').lowercase(Locale.ROOT)
            when {
                name == "measurements.json" -> 0
                name.endsWith(".json") -> 1
                name.endsWith(".csv") || name.endsWith(".txt") -> 2
                else -> 3
            }
        }.filter { header ->
            val name = header.fileName.lowercase(Locale.ROOT)
            name.endsWith(".json") || name.endsWith(".csv") || name.endsWith(".txt")
        }
        if (ordered.isEmpty()) return ImportFileResult.Error(ImportFileError.NOT_RECOGNISED)
        for (header in ordered) {
            val text = try {
                zip.getInputStream(header).use { input -> input.readBytes().toString(Charsets.UTF_8) }
            } catch (error: Exception) {
                if (encrypted) return ImportFileResult.Error(ImportFileError.WRONG_PASSWORD)
                continue
            }
            val entryName = header.fileName.substringAfterLast('/')
            val isJson = entryName.lowercase(Locale.ROOT).endsWith(".json")
            val parsed = parseExportText(text.removePrefix("\uFEFF"), if (isJson) entryName else null)
            if (parsed is ImportFileResult.Ok) {
                val base = parsed.data
                val kind = if (isJson) ExportKind.CLUE_ZIP else ExportKind.CSV
                return ImportFileResult.Ok(base.copy(kind = kind, detail = header.fileName))
            }
            if (parsed is ImportFileResult.Error && parsed.reason == ImportFileError.NOT_RECOGNISED) continue
        }
        return ImportFileResult.Error(ImportFileError.NOT_RECOGNISED)
    }

    private fun parseExportText(raw: String, entryName: String?): ImportFileResult {
        val text = raw.trim()
        if (text.isEmpty()) return ImportFileResult.Error(ImportFileError.NOT_RECOGNISED)
        if (entryName != null && entryName.equals("measurements.json", ignoreCase = true)) {
            parseClueJson(text)?.let {
                return ImportFileResult.Ok(ImportFileData(it, ImportSource.CLUE, ExportKind.CLUE_JSON, entryName))
            }
        }
        if (text.startsWith("{")) {
            parseFloJson(text)?.let {
                return ImportFileResult.Ok(ImportFileData(it, ImportSource.FLO, ExportKind.FLO_JSON, entryName))
            }
        }
        if (text.startsWith("[") || text.startsWith("{")) {
            parseClueJson(text)?.let {
                return ImportFileResult.Ok(ImportFileData(it, ImportSource.CLUE, ExportKind.CLUE_JSON, entryName))
            }
        }
        val table = parse(text)
        if (table != null && table.rows.isNotEmpty()) {
            return ImportFileResult.Ok(ImportFileData(table, detectSource(table), ExportKind.CSV, entryName))
        }
        return ImportFileResult.Error(ImportFileError.NOT_RECOGNISED)
    }

    /**
     * Reads a Flo JSON export: operationalData.cycles, each with period_start_date,
     * period_end_date and period_intensity (a day index to 0-3 flow map, plain or as text).
     */
    fun parseFloJson(text: String): ImportTable? {
        val root = runCatching { JSONObject(text.trim().removePrefix("\uFEFF")) }.getOrNull() ?: return null
        val operational = root.optJSONObject("operationalData") ?: root
        val cycles = operational.optJSONArray("cycles") ?: root.optJSONArray("cycles") ?: return null
        val byDate = LinkedHashMap<LocalDate, FlowLevel>()
        for (i in 0 until cycles.length()) {
            val cycle = cycles.optJSONObject(i) ?: continue
            val start = parseDate(cycle.optString("period_start_date").ifBlank { cycle.optString("start_date") }) ?: continue
            val end = parseDate(cycle.optString("period_end_date").ifBlank { cycle.optString("end_date") }) ?: start.plusDays(3)
            val days = ChronoUnit.DAYS.between(start, end).coerceIn(0L, 14L).toInt()
            val intensity = floIntensity(cycle.opt("period_intensity"))
            for (day in 0..days) {
                val date = start.plusDays(day.toLong())
                val flow = flowFromFloValue(intensity[day], intensity["default"]) ?: FlowLevel.MEDIUM
                byDate[date] = flow
            }
        }
        if (byDate.isEmpty()) return null
        val rows = byDate.toSortedMap().map { (date, flow) -> listOf(date.toString(), flowLabel(flow)) }
        return ImportTable(listOf("Date", "Flow"), rows, ',')
    }

    private fun floIntensity(value: Any?): Map<Any, Any?> {
        val source: JSONObject = when (value) {
            is JSONObject -> value
            is String -> runCatching { JSONObject(value) }.getOrNull() ?: return emptyMap()
            else -> return emptyMap()
        }
        val out = HashMap<Any, Any?>()
        for (key in source.keys()) {
            val raw = source.opt(key)
            val day = key.toIntOrNull() ?: if (key == "default") "default" else continue
            out[day] = raw
        }
        return out
    }

    private fun flowFromFloValue(value: Any?, fallback: Any?): FlowLevel? {
        val raw = value ?: fallback
        return when (raw) {
            null -> null
            is Number -> when (raw.toInt()) {
                0 -> FlowLevel.SPOTTING
                1 -> FlowLevel.LIGHT
                2 -> FlowLevel.MEDIUM
                3 -> FlowLevel.HEAVY
                else -> if (raw.toInt() < 0) null else FlowLevel.HEAVY
            }
            is String -> {
                val trimmed = raw.trim()
                trimmed.toIntOrNull()?.let { number ->
                    when (number) {
                        0 -> FlowLevel.SPOTTING
                        1 -> FlowLevel.LIGHT
                        2 -> FlowLevel.MEDIUM
                        3 -> FlowLevel.HEAVY
                        else -> if (number < 0) null else FlowLevel.HEAVY
                    }
                } ?: parseFlow(trimmed)
            }
            else -> parseFlow(raw.toString())
        }
    }

    /**
     * Reads Clue measurements.json: a list of records with date, type and value. Period and
     * spotting records become flow days.
     */
    fun parseClueJson(text: String): ImportTable? {
        val trimmed = text.trim().removePrefix("\uFEFF")
        val records: JSONArray = when {
            trimmed.startsWith("[") -> runCatching { JSONArray(trimmed) }.getOrNull() ?: return null
            trimmed.startsWith("{") -> runCatching { JSONObject(trimmed).optJSONArray("measurements") }.getOrNull() ?: return null
            else -> return null
        }
        val byDate = LinkedHashMap<LocalDate, FlowLevel>()
        for (i in 0 until records.length()) {
            val record = records.optJSONObject(i) ?: continue
            val date = parseDate(record.optString("date").ifBlank { record.optString("local_date") }) ?: continue
            val type = record.optString("type").trim().lowercase(Locale.ROOT)
            val flow = when (type) {
                "spotting" -> FlowLevel.SPOTTING
                "period", "bleeding", "menstruation" -> clueFlow(record.opt("value"))
                else -> null
            }
            if (flow != null) byDate[date] = flow
        }
        if (byDate.isEmpty()) return null
        val rows = byDate.toSortedMap().map { (date, flow) -> listOf(date.toString(), flowLabel(flow)) }
        return ImportTable(listOf("Date", "Flow"), rows, ',')
    }

    private fun clueFlow(value: Any?): FlowLevel? = when (value) {
        is JSONObject -> parseFlow(value.optString("option").ifBlank { value.optString("value") })
        is JSONArray -> {
            var found: FlowLevel? = null
            for (i in 0 until value.length()) {
                val item = value.opt(i) ?: continue
                found = clueFlow(item)
                if (found != null) break
            }
            found
        }
        is String -> parseFlow(value)
        else -> null
    }

    private fun flowLabel(flow: FlowLevel): String = when (flow) {
        FlowLevel.SPOTTING -> "Spotting"
        FlowLevel.LIGHT -> "Light"
        FlowLevel.MEDIUM -> "Medium"
        FlowLevel.HEAVY -> "Heavy"
    }

    /**
     * Merges imported days into the days already on the phone. Existing details (symptoms,
     * moods, note and so on) are kept. An imported flow fills a day that has no flow yet.
     * Returns only the days that change or are new, oldest first.
     */
    fun merge(existing: Map<LocalDate, DayLog>, imported: List<DayLog>): List<DayLog> {
        val out = mutableListOf<DayLog>()
        val merged = LinkedHashMap<LocalDate, DayLog>()
        for (log in imported) {
            val current = merged[log.date] ?: existing[log.date]
            val next = when {
                current == null -> log
                else -> current.copy(
                    flow = current.flow ?: log.flow,
                    note = current.note.ifBlank { log.note }
                )
            }
            if (current == null || next != current) {
                merged[log.date] = next
                out += next
            }
        }
        return out.distinctBy { it.date }.sortedBy { it.date }
    }

    private fun detectDelimiter(text: String): Char {
        val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() } ?: text
        val candidates = listOf(',', ';', '\t')
        var best = ','
        var bestCount = -1
        for (candidate in candidates) {
            var count = 0
            var inQuotes = false
            for (ch in firstLine) {
                if (ch == '"') inQuotes = !inQuotes
                if (!inQuotes && ch == candidate) count++
            }
            if (count > bestCount) {
                bestCount = count
                best = candidate
            }
        }
        return best
    }

    private fun splitRecords(text: String, delimiter: Char): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var index = 0
        while (index < text.length) {
            val ch = text[index]
            when {
                inQuotes && ch == '"' && index + 1 < text.length && text[index + 1] == '"' -> {
                    cell.append('"')
                    index++
                }
                ch == '"' -> inQuotes = !inQuotes
                !inQuotes && ch == delimiter -> {
                    row.add(cell.toString())
                    cell.clear()
                }
                !inQuotes && (ch == '\n' || ch == '\r') -> {
                    if (ch == '\r' && index + 1 < text.length && text[index + 1] == '\n') index++
                    row.add(cell.toString())
                    cell.clear()
                    records.add(row)
                    row = mutableListOf()
                }
                else -> cell.append(ch)
            }
            index++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) {
            row.add(cell.toString())
            records.add(row)
        }
        return records
    }
}
