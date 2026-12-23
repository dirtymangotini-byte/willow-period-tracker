package com.mangotini.willow.domain

import java.time.LocalDate

/** Builds a plain-text summary of the user's data. Used by "Share summary" and by tests. */
object DataSummary {

    fun build(
        goal: Goal,
        prediction: CyclePrediction,
        logs: List<DayLog>
    ): String = buildString {
        appendLine("Willow Period Tracker – data summary")
        appendLine("Created: ${DateMath.formatFull(prediction.today)}")
        appendLine()
        appendLine("Goal: ${goal.title}")
        appendLine("Last period start: ${DateMath.formatFull(prediction.cycleStart)}")
        appendLine("Average cycle length: ${prediction.effectiveCycleLength} days")
        appendLine("Average period length: ${prediction.effectivePeriodLength} days")
        appendLine("Predicted next period: ${DateMath.formatFull(prediction.nextPeriodStart)}")
        appendLine("Predicted ovulation: ${DateMath.formatFull(prediction.ovulation)}")
        appendLine(
            "Predicted fertile window: " +
                DateMath.formatRange(prediction.fertileStart, prediction.fertileEnd)
        )
        appendLine()
        val insights = prediction.insights
        appendLine("Cycle history (${insights.cycleCount} recorded)")
        val cycles = prediction.cycles
        if (cycles.isEmpty()) {
            appendLine("- No cycles recorded yet")
        } else {
            for (cycle in cycles) {
                val length = cycle.cycleLengthDays?.let { "$it days" } ?: "ongoing"
                appendLine(
                    "- Start ${DateMath.formatFull(cycle.start)} · cycle $length · " +
                        "period ${cycle.periodLengthDays} days"
                )
            }
        }
        appendLine()
        appendLine("Daily logs (${logs.size})")
        val sorted = logs.sortedBy { it.date }
        if (sorted.isEmpty()) {
            appendLine("- No days logged yet")
        } else {
            for (log in sorted) {
                val parts = mutableListOf<String>()
                log.flow?.let { parts += "flow: ${it.label}" }
                if (log.symptoms.isNotEmpty()) parts += "symptoms: ${log.symptoms.joinToString(", ")}"
                if (log.moods.isNotEmpty()) parts += "mood: ${log.moods.joinToString(", ")}"
                log.discharge?.let { parts += "discharge: $it" }
                log.sex?.let { parts += "sex: $it" }
                log.ovulationTest?.let { parts += "ovulation test: $it" }
                log.waterMl?.takeIf { it > 0 }?.let { parts += "water: ${LogOptions.waterLitres(it)}" }
                log.temperatureC?.let { parts += "temperature: $it °C" }
                log.weightKg?.let { parts += "weight: $it kg" }
                log.sleepHours?.let { parts += "sleep: $it h" }
                log.exerciseMinutes?.let { parts += "exercise: ${LogOptions.exerciseLabel(it)}" }
                log.cravings?.let { parts += "cravings: $it" }
                log.appetite?.let { parts += "appetite: $it" }
                log.headache?.let { parts += "headache: ${LogOptions.severityLabel(it)}" }
                log.backPain?.let { parts += "back pain: ${LogOptions.severityLabel(it)}" }
                log.breastTenderness?.let { parts += "breast tenderness: ${LogOptions.severityLabel(it)}" }
                log.skin?.let { parts += "skin: $it" }
                log.digestion?.let { parts += "digestion: $it" }
                log.libido?.let { parts += "libido: $it" }
                log.medication?.let { parts += "medication: $it" }
                log.temperatureEveningC?.let { parts += "evening temperature: $it °C" }
                if (log.menopauseSigns.isNotEmpty()) parts += "perimenopause signs: ${log.menopauseSigns.joinToString(", ")}"
                log.appointment?.let { parts += "appointment: $it" }
                if (log.note.isNotBlank()) parts += "note: ${log.note.trim()}"
                appendLine("- ${DateMath.formatFull(log.date)}: ${parts.joinToString(" · ")}")
            }
        }
        appendLine()
        appendLine("Predictions are estimates based on logged dates. Willow is not medical advice")
        appendLine("and must not be used as contraception.")
    }

    /** Returns true if stats should be shown as a period count for the given date. */
    fun isPeriodDay(logs: Map<LocalDate, DayLog>, date: LocalDate): Boolean =
        logs[date]?.isPeriodDay == true
}
