package com.mangotini.willow.domain

import java.time.LocalDate

/** One heading with its lines in the clinic summary. */
data class ClinicSection(val heading: String, val lines: List<String>)

/** Everything a one-page clinic summary needs. Built on the phone and shared only by the user. */
data class ClinicReport(
    val title: String,
    val subtitle: String,
    val sections: List<ClinicSection>,
    val footer: List<String>
)

/**
 * Builds a plain-language summary for a GP or gynaecologist appointment: cycle history,
 * averages, symptoms over time, notes and recent predictions. Pure Kotlin so it can be tested.
 */
object ClinicSummary {

    private const val MAX_CYCLES = 12
    private const val MAX_SYMPTOM_LINES = 12
    private const val MAX_NOTES = 5
    private const val MAX_NOTE_CHARS = 200

    fun build(
        goal: Goal,
        prediction: CyclePrediction,
        logs: List<DayLog>,
        today: LocalDate = prediction.today
    ): ClinicReport {
        val insights = prediction.insights
        val cycles = prediction.cycles.take(MAX_CYCLES)
        val sortedLogs = logs.sortedBy { it.date }

        val summary = mutableListOf<String>()
        summary += "As of: ${DateMath.formatFull(today)}"
        summary += "Goal in the app: ${goal.title}"
        summary += "Last period started: ${DateMath.formatFull(prediction.cycleStart)}"
        summary += "Average cycle: ${prediction.effectiveCycleLength} days (" +
            (if (prediction.usingHistory) "learned from logged cycles" else "app setting") + ")"
        summary += "Average period: ${prediction.effectivePeriodLength} days"
        summary += when {
            insights.variationDays != null ->
                "Cycle variation: ${insights.variationDays} days (longest minus shortest of last " +
                    "${CyclePredictor.HISTORY_WINDOW} logged cycles)"
            else -> "Cycle variation: not enough logged cycles yet"
        }
        summary += "Logged cycles: ${insights.cycleCount}"
        summary += "Next period estimate: ${DateMath.formatRange(prediction.nextPeriodEarliest, prediction.nextPeriodLatest)} " +
            "(middle estimate ${DateMath.formatShortWithYear(prediction.nextPeriodStart)})"
        summary += "Estimated fertile window: ${DateMath.formatRange(prediction.fertileEarliest, prediction.fertileLatest)}, " +
            "estimated ovulation ${DateMath.formatShort(prediction.ovulation)}"
        summary += "Estimate confidence: ${prediction.certainty.label}"
        summary += prediction.explanation
        prediction.irregularNote?.let { summary += "Note: $it" }

        val historyLines = if (cycles.isEmpty()) {
            listOf("No cycles logged yet.")
        } else {
            cycles.map { cycle ->
                val length = cycle.cycleLengthDays?.let { "$it days" } ?: "ongoing"
                "Started ${DateMath.formatFull(cycle.start)} · cycle length $length · period ${cycle.periodLengthDays} days"
            }
        }

        val symptomCounts = sortedLogs.flatMap { it.symptoms }
            .groupingBy { it }.eachCount()
            .toList().sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
        val moodCounts = sortedLogs.flatMap { it.moods }
            .groupingBy { it }.eachCount()
            .toList().sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
        val symptomLines = buildList {
            if (symptomCounts.isEmpty() && moodCounts.isEmpty()) {
                add("No symptoms or moods logged.")
            }
            if (symptomCounts.isNotEmpty()) {
                add("Symptoms (days logged): " + symptomCounts.take(MAX_SYMPTOM_LINES).joinToString(", ") { "${it.first} ${it.second}" })
            }
            if (moodCounts.isNotEmpty()) {
                add("Moods (days logged): " + moodCounts.take(MAX_SYMPTOM_LINES).joinToString(", ") { "${it.first} ${it.second}" })
            }
            val discharge = sortedLogs.mapNotNull { it.discharge }.groupingBy { it }.eachCount()
            if (discharge.isNotEmpty()) {
                add("Discharge: " + discharge.entries.joinToString(", ") { "${it.key} ${it.value}" })
            }
            val temps = sortedLogs.mapNotNull { it.temperatureC }
            if (temps.isNotEmpty()) {
                add("Temperature logged on ${temps.size} days (${temps.min()}–${temps.max()} °C)")
            }
            val weights = sortedLogs.mapNotNull { it.weightKg }
            if (weights.isNotEmpty()) {
                add("Weight logged on ${weights.size} days (${weights.min()}–${weights.max()} kg)")
            }
            val positiveTests = sortedLogs.count { it.ovulationTest == "Positive" }
            if (positiveTests > 0) add("Positive ovulation tests: $positiveTests days")
            val sleep = sortedLogs.mapNotNull { it.sleepHours }
            if (sleep.isNotEmpty()) add("Sleep logged on ${sleep.size} days (average ${((sleep.sum() / sleep.size) * 10).toInt() / 10.0} hours)")
            val exercise = sortedLogs.mapNotNull { it.exerciseMinutes }.filter { it > 0 }
            if (exercise.isNotEmpty()) add("Exercise logged on ${exercise.size} days (average ${exercise.sum() / exercise.size} minutes)")
            val headacheDays = sortedLogs.count { it.headache in 1..3 }
            if (headacheDays > 0) add("Headache logged on $headacheDays days")
            val backPainDays = sortedLogs.count { it.backPain in 1..3 }
            if (backPainDays > 0) add("Back pain logged on $backPainDays days")
            val tendernessDays = sortedLogs.count { it.breastTenderness in 1..3 }
            if (tendernessDays > 0) add("Breast tenderness logged on $tendernessDays days")
            val cravings = sortedLogs.mapNotNull { it.cravings }.groupingBy { it }.eachCount()
            if (cravings.isNotEmpty()) add("Cravings: " + cravings.entries.joinToString(", ") { "${it.key} ${it.value}" })
            val signs = sortedLogs.flatMap { it.menopauseSigns }.groupingBy { it }.eachCount()
            if (signs.isNotEmpty()) add("Perimenopause signs (days logged): " + signs.entries.joinToString(", ") { "${it.key} ${it.value}" })
            val medications = sortedLogs.mapNotNull { it.medication?.takeIf { m -> m.isNotBlank() } }
            if (medications.isNotEmpty()) {
                val days = medications.size
                add("Medication logged on $days ${if (days == 1) "day" else "days"}: " + medications.distinct().take(5).joinToString(", ").take(160))
            }
            if (prediction.today.let { today -> sortedLogs.any { !it.date.isBefore(today) && it.appointment?.isNotBlank() == true } }) {
                val next = sortedLogs.filter { !it.date.isBefore(prediction.today) && it.appointment?.isNotBlank() == true }.minByOrNull { it.date }
                if (next != null) add("Next appointment: ${DateMath.formatFull(next.date)} · ${next.appointment}")
            }
        }

        val noteLines = sortedLogs.filter { it.note.isNotBlank() }
            .takeLast(MAX_NOTES)
            .map { log ->
                val note = log.note.trim().replace('\n', ' ')
                val clipped = if (note.length > MAX_NOTE_CHARS) note.take(MAX_NOTE_CHARS) + "…" else note
                "${DateMath.formatFull(log.date)}: $clipped"
            }
            .ifEmpty { listOf("No notes logged.") }

        return ClinicReport(
            title = "Willow cycle summary",
            subtitle = "For a GP or gynaecologist appointment · prepared ${DateMath.formatFull(today)}",
            sections = listOf(
                ClinicSection("Summary", summary),
                ClinicSection("Cycle history", historyLines + if (prediction.cycles.size > cycles.size) listOf("(older cycles not shown)") else emptyList()),
                ClinicSection("Symptoms and moods over time", symptomLines),
                ClinicSection("Recent notes", noteLines)
            ),
            footer = listOf(
                "Predictions in Willow are estimates based on logged dates. They are not medical advice and must not be used as contraception.",
                "This summary was generated on the phone by Willow. No data was sent anywhere."
            )
        )
    }
}
