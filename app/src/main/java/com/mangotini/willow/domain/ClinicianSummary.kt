package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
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
            // Every period run here comes from logged period days, so it is labelled Recorded.
            val daysRangeText = if (run.first() == run.last()) {
                DateMath.formatFull(runStart)
            } else {
                AppStrings.get(
                    R.string.clin_range_short_full,
                    DateMath.formatShort(runStart),
                    DateMath.formatFull(runEnd)
                )
            }
            val recordedTag = AppStrings.get(R.string.clinician_source_recorded)
            val daysText = "$daysRangeText ($recordedTag)"
            val cyclePart = if (nextStart != null) {
                val length = ChronoUnit.DAYS.between(runStart, nextStart).toInt()
                AppStrings.get(R.string.clin_timeline_cycle_length, length)
            } else {
                AppStrings.get(R.string.clin_timeline_next_not_in_range)
            }
            timeline += AppStrings.plural(R.plurals.clin_timeline_line, run.size, daysText, run.size, cyclePart)
            // Short text bar of the cycle: one letter per day, P for period, . for other.
            if (nextStart != null) {
                val length = ChronoUnit.DAYS.between(runStart, nextStart).toInt().coerceAtMost(45)
                val bar = buildString {
                    for (d in 0 until length) {
                        append(if (d < run.size) 'P' else '.')
                    }
                    if (length > 45) append('+')
                }
                timeline += AppStrings.get(R.string.clin_timeline_bar, bar)
            }
        }
        if (timeline.isEmpty()) timeline += AppStrings.get(R.string.clin_no_periods_in_range)

        // ---------------------------------------------------------------- averages
        val completeLengths = mutableListOf<Int>()
        for ((index, run) in runs.withIndex()) {
            val next = runs.getOrNull(index + 1) ?: continue
            completeLengths += ChronoUnit.DAYS.between(run.first(), next.first()).toInt()
        }
        val averages = mutableListOf<String>()
        averages += AppStrings.plural(
            R.plurals.clin_date_range,
            days,
            DateMath.formatFull(start),
            DateMath.formatFull(end),
            days
        )
        averages += AppStrings.get(R.string.clin_goal_in_app, goal.title)
        if (completeLengths.isNotEmpty()) {
            val avgCycle = completeLengths.average()
            val variation = completeLengths.max() - completeLengths.min()
            averages += AppStrings.get(R.string.clin_cycles_complete, completeLengths.size)
            averages += AppStrings.get(
                R.string.clin_average_cycle_range,
                oneDecimal(avgCycle),
                completeLengths.min(),
                completeLengths.max(),
                variation
            )
            averages += AppStrings.get(
                R.string.clin_period_length_range,
                runs.joinToString(", ") { it.size.toString() }
            )
        } else {
            averages += AppStrings.get(R.string.clin_not_enough_cycles)
        }
        averages += AppStrings.get(
            R.string.clin_avg_cycle_used,
            prediction.effectiveCycleLength,
            AppStrings.get(
                if (prediction.usingHistory) R.string.clin_learned_from_logged else R.string.clin_app_setting
            )
        )
        averages += AppStrings.get(R.string.clin_avg_period_used, prediction.effectivePeriodLength)
        // Range first, then the single most likely date, labelled Estimated. When the honest
        // forecast rule refuses, no date is written and the plain reason is given instead.
        averages += ForecastWording.clinicianNextPeriodLine(prediction)
        if (prediction.forecastable) {
            averages += AppStrings.get(
                R.string.clinic_fertile_estimate,
                DateMath.formatRange(prediction.fertileEarliest, prediction.fertileLatest),
                DateMath.formatShort(prediction.ovulation)
            )
        }

        // ---------------------------------------------------------------- symptom patterns
        val symptomLines = mutableListOf<String>()
        val counts = inRange.flatMap { it.symptoms }.groupingBy { it }.eachCount()
            .toList().sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
        if (counts.isNotEmpty()) {
            symptomLines += AppStrings.get(
                R.string.clin_symptoms_days_logged,
                counts.take(12).joinToString(", ") { "${LogOptions.symptomLabel(it.first)} ${it.second}" }
            )
        }
        val rich = buildList {
            inRange.count { it.headache in 1..3 }.takeIf { it > 0 }?.let {
                add(AppStrings.plural(R.plurals.clin_headache_days, it, it))
            }
            inRange.count { it.backPain in 1..3 }.takeIf { it > 0 }?.let {
                add(AppStrings.plural(R.plurals.clin_back_pain_days, it, it))
            }
            inRange.count { it.breastTenderness in 1..3 }.takeIf { it > 0 }?.let {
                add(AppStrings.plural(R.plurals.clin_breast_tenderness_days, it, it))
            }
            inRange.mapNotNull { it.sleepHours }.takeIf { it.isNotEmpty() }?.let {
                add(AppStrings.plural(R.plurals.clin_sleep_average, it.size, oneDecimal(it.average()), it.size))
            }
            inRange.mapNotNull { it.exerciseMinutes }.takeIf { it.isNotEmpty() }?.let {
                add(AppStrings.plural(R.plurals.clin_exercise_average, it.size, it.average().toInt(), it.size))
            }
            inRange.flatMap { it.menopauseSigns }.groupingBy { it }.eachCount().takeIf { it.isNotEmpty() }?.let { map ->
                add(
                    AppStrings.get(
                        R.string.clin_perimenopause_signs,
                        map.entries.joinToString(", ") { "${LogOptions.menopauseSignLabel(it.key)} ${it.value}" }
                    )
                )
            }
        }
        symptomLines += rich
        if (symptomLines.isEmpty()) symptomLines += AppStrings.get(R.string.clin_no_symptoms_in_range)

        // ---------------------------------------------------------------- insights
        val insightLines = cards.map { card ->
            AppStrings.get(R.string.clin_insight_line, card.title, card.body, card.basis)
        }

        // ---------------------------------------------------------------- notes
        val noteLines = if (includeNotes) {
            inRange.filter { it.note.isNotBlank() }.takeLast(MAX_NOTES).map { log ->
                val note = log.note.trim().replace('\n', ' ')
                val clipped = if (note.length > MAX_NOTE_CHARS) note.take(MAX_NOTE_CHARS) + "\u2026" else note
                AppStrings.get(R.string.clin_note_line, DateMath.formatShortWithYear(log.date), clipped)
            }.ifEmpty { listOf(AppStrings.get(R.string.clin_no_notes_in_range)) }
        } else {
            emptyList()
        }

        val sections = buildList {
            add(ClinicSection(AppStrings.get(R.string.clin_section_summary), averages))
            add(
                ClinicSection(
                    AppStrings.get(R.string.clin_section_timeline),
                    timeline + if (runs.size > MAX_TIMELINE) listOf(AppStrings.get(R.string.clin_older_periods_not_shown)) else emptyList()
                )
            )
            add(ClinicSection(AppStrings.get(R.string.clin_section_symptoms), symptomLines))
            add(ClinicSection(AppStrings.get(R.string.clin_section_insights), insightLines))
            if (includeNotes) add(ClinicSection(AppStrings.get(R.string.clin_section_notes), noteLines))
        }

        val title = AppStrings.get(R.string.clin_title)
        val subtitle = AppStrings.get(
            R.string.clin_subtitle,
            DateMath.formatFull(start),
            DateMath.formatFull(end)
        )
        val footer = listOf(
            AppStrings.get(R.string.clin_footer_1),
            AppStrings.get(R.string.clin_footer_2)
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

    private fun oneDecimal(value: Double): String = DateMath.formatOneDecimal(value)
}
