package com.mangotini.willow.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A clinician summary for a chosen date range, as text and as a [ClinicReport] for the PDF writer. */
data class ClinicianSummaryData(
    val from: LocalDate,
    val to: LocalDate,
    val report: ClinicReport,
    val text: String
)

/**
 * Builds a compact timeline of cycles and periods, averages, symptom patterns, the cycle
 * insight cards and (optionally) the user's notes for a chosen date range. Pure Kotlin.
 */
object ClinicianSummary {

    private const val MAX_TIMELINE = 24
    private const val MAX_NOTES = 10
    private const val MAX_NOTE_CHARS = 240

    fun build(
        goal: Goal,
        prediction: CyclePrediction,
        logs: List<DayLog>,
        from: LocalDate,
        to: LocalDate,
        includeNotes: Boolean,
        hideGendered: Boolean = false
    ): ClinicianSummaryData {
        val start = if (from.isAfter(to)) to else from
        val end = if (from.isAfter(to)) from else to
        val inRange = logs.filter { !it.date.isBefore(start) && !it.date.isAfter(end) }.sortedBy { it.date }
        val periodDays = inRange.filter { it.isPeriodDay }.map { it.date }
        val runs = CyclePredictor.periodRuns(periodDays)
        val days = ChronoUnit.DAYS.between(start, end).toInt() + 1
        val cards = CycleInsightEngine.build(prediction, logs, hideGendered)

        // ---------------------------------------------------------------- timeline
        val timeline = mutableListOf<String>()
        for ((index, run) in runs.withIndex()) {
            val runStart = run.first()
            val runEnd = run.last()
            val nextStart = runs.getOrNull(index + 1)?.first()
            val daysText = if (run.first() == run.last()) {
                DateMath.formatFull(runStart)
            } else {
                "${DateMath.formatShort(runStart)} - ${DateMath.formatFull(runEnd)}"
            }
            val cyclePart = if (nextStart != null) {
                val length = ChronoUnit.DAYS.between(runStart, nextStart).toInt()
                " \u00b7 cycle length $length days"
            } else {
                " \u00b7 next period not in range"
            }
            timeline += "Period $daysText \u00b7 ${run.size} ${if (run.size == 1) "day" else "days"}$cyclePart"
            // Short text bar of the cycle: one letter per day, P for period, . for other.
            if (nextStart != null) {
                val length = ChronoUnit.DAYS.between(runStart, nextStart).toInt().coerceAtMost(45)
                val bar = buildString {
                    for (d in 0 until length) {
                        append(if (d < run.size) 'P' else '.')
                    }
                    if (length > 45) append('+')
                }
                timeline += "  $bar"
            }
        }
        if (timeline.isEmpty()) timeline += "No periods logged in this date range."

        // ---------------------------------------------------------------- averages
        val completeLengths = mutableListOf<Int>()
        for ((index, run) in runs.withIndex()) {
            val next = runs.getOrNull(index + 1) ?: continue
            completeLengths += ChronoUnit.DAYS.between(run.first(), next.first()).toInt()
        }
        val averages = mutableListOf<String>()
        averages += "Date range: ${DateMath.formatFull(start)} to ${DateMath.formatFull(end)} ($days ${if (days == 1) "day" else "days"})"
        averages += "Goal in the app: ${goal.title}"
        if (completeLengths.isNotEmpty()) {
            val avgCycle = completeLengths.average()
            val variation = completeLengths.max() - completeLengths.min()
            averages += "Cycles complete in range: ${completeLengths.size}"
            averages += "Average cycle in range: ${oneDecimal(avgCycle)} days (shortest ${completeLengths.min()}, longest ${completeLengths.max()}, variation $variation days)"
            averages += "Period length in range: ${runs.joinToString(", ") { it.size.toString() }} days"
        } else {
            averages += "Not enough completed cycles in this range to average. Log at least 2 periods."
        }
        averages += "Average cycle used for predictions: ${prediction.effectiveCycleLength} days (" +
            (if (prediction.usingHistory) "learned from logged cycles" else "app setting") + ")"
        averages += "Average period used for predictions: ${prediction.effectivePeriodLength} days"

        // ---------------------------------------------------------------- symptom patterns
        val symptomLines = mutableListOf<String>()
        val counts = inRange.flatMap { it.symptoms }.groupingBy { it }.eachCount()
            .toList().sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
        if (counts.isNotEmpty()) {
            symptomLines += "Symptoms (days logged): " + counts.take(12).joinToString(", ") { "${it.first} ${it.second}" }
        }
        val rich = buildList {
            inRange.count { it.headache in 1..3 }.takeIf { it > 0 }?.let { add("Headache on $it days") }
            inRange.count { it.backPain in 1..3 }.takeIf { it > 0 }?.let { add("Back pain on $it days") }
            inRange.count { it.breastTenderness in 1..3 }.takeIf { it > 0 }?.let { add("Breast tenderness on $it days") }
            inRange.mapNotNull { it.sleepHours }.takeIf { it.isNotEmpty() }?.let {
                add("Sleep average ${oneDecimal(it.average())} hours on ${it.size} days")
            }
            inRange.mapNotNull { it.exerciseMinutes }.takeIf { it.isNotEmpty() }?.let {
                add("Exercise average ${it.average().toInt()} minutes on ${it.size} days")
            }
            inRange.flatMap { it.menopauseSigns }.groupingBy { it }.eachCount().takeIf { it.isNotEmpty() }?.let { map ->
                add("Perimenopause signs: " + map.entries.joinToString(", ") { "${it.key} ${it.value}" })
            }
        }
        symptomLines += rich
        if (symptomLines.isEmpty()) symptomLines += "No symptoms or rich log fields in this range."

        // ---------------------------------------------------------------- insights
        val insightLines = cards.map { card -> "${card.title}. ${card.body} (${card.basis})" }

        // ---------------------------------------------------------------- notes
        val noteLines = if (includeNotes) {
            inRange.filter { it.note.isNotBlank() }.takeLast(MAX_NOTES).map { log ->
                val note = log.note.trim().replace('\n', ' ')
                val clipped = if (note.length > MAX_NOTE_CHARS) note.take(MAX_NOTE_CHARS) + "\u2026" else note
                "${DateMath.formatShortWithYear(log.date)}: $clipped"
            }.ifEmpty { listOf("No notes in this range.") }
        } else {
            emptyList()
        }

        val sections = buildList {
            add(ClinicSection("Summary", averages))
            add(ClinicSection("Timeline (P = period day, . = other day)", timeline + if (runs.size > MAX_TIMELINE) listOf("(older periods not shown)") else emptyList()))
            add(ClinicSection("Symptom patterns", symptomLines))
            add(ClinicSection("Cycle insights", insightLines))
            if (includeNotes) add(ClinicSection("Notes chosen by the user", noteLines))
        }

        val title = "Willow clinician summary"
        val subtitle = "For a GP or gynaecologist appointment \u00b7 ${DateMath.formatFull(start)} to ${DateMath.formatFull(end)}"
        val footer = listOf(
            "Predictions in Willow are estimates based on logged dates. They are not medical advice and must not be used as contraception.",
            "This summary was generated on the phone by Willow. No data was sent anywhere."
        )
        val report = ClinicReport(title = title, subtitle = subtitle, sections = sections, footer = footer)
        val text = buildString {
            appendLine(title)
            appendLine(subtitle)
            for (section in sections) {
                appendLine()
                appendLine(section.heading.uppercase())
                for (line in section.lines) appendLine(line)
            }
            appendLine()
            for (line in footer) appendLine(line)
        }.trimEnd()
        return ClinicianSummaryData(from = start, to = end, report = report, text = text)
    }

    private fun oneDecimal(value: Double): String = String.format(java.util.Locale.getDefault(), "%.1f", value)
}
