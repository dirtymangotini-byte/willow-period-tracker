package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate

/** Builds a plain-text summary of the user's data. Used by "Share summary" and by tests. */
object DataSummary {

    fun build(
        goal: Goal,
        prediction: CyclePrediction,
        logs: List<DayLog>
    ): String = buildString {
        appendLine(AppStrings.get(R.string.dsum_title))
        appendLine(AppStrings.get(R.string.dsum_created, DateMath.formatFull(prediction.today)))
        appendLine()
        appendLine(AppStrings.get(R.string.dsum_goal, goal.title))
        appendLine(AppStrings.get(R.string.dsum_last_period_start, DateMath.formatFull(prediction.cycleStart)))
        appendLine(AppStrings.get(R.string.dsum_avg_cycle, prediction.effectiveCycleLength))
        appendLine(AppStrings.get(R.string.dsum_avg_period, prediction.effectivePeriodLength))
        appendLine(AppStrings.get(R.string.dsum_next_period, DateMath.formatFull(prediction.nextPeriodStart)))
        appendLine(AppStrings.get(R.string.dsum_ovulation, DateMath.formatFull(prediction.ovulation)))
        appendLine(
            AppStrings.get(
                R.string.dsum_fertile_window,
                DateMath.formatRange(prediction.fertileStart, prediction.fertileEnd)
            )
        )
        appendLine()
        val insights = prediction.insights
        appendLine(AppStrings.get(R.string.dsum_cycle_history, insights.cycleCount))
        val cycles = prediction.cycles
        if (cycles.isEmpty()) {
            appendLine(AppStrings.get(R.string.dsum_no_cycles))
        } else {
            for (cycle in cycles) {
                val length = cycle.cycleLengthDays?.let { AppStrings.get(R.string.dsum_cycle_length_days, it) }
                    ?: AppStrings.get(R.string.dsum_ongoing)
                appendLine(
                    AppStrings.get(
                        R.string.dsum_cycle_line,
                        DateMath.formatFull(cycle.start),
                        length,
                        cycle.periodLengthDays
                    )
                )
            }
        }
        appendLine()
        appendLine(AppStrings.get(R.string.dsum_daily_logs, logs.size))
        val sorted = logs.sortedBy { it.date }
        if (sorted.isEmpty()) {
            appendLine(AppStrings.get(R.string.dsum_no_days))
        } else {
            for (log in sorted) {
                val parts = mutableListOf<String>()
                log.flow?.let { parts += AppStrings.get(R.string.dsum_part_flow, it.label) }
                if (log.symptoms.isNotEmpty()) {
                    parts += AppStrings.get(
                        R.string.dsum_part_symptoms,
                        log.symptoms.joinToString(", ") { LogOptions.symptomLabel(it) }
                    )
                }
                if (log.moods.isNotEmpty()) {
                    parts += AppStrings.get(
                        R.string.dsum_part_mood,
                        log.moods.joinToString(", ") { LogOptions.moodLabel(it) }
                    )
                }
                log.discharge?.let { parts += AppStrings.get(R.string.dsum_part_discharge, LogOptions.dischargeLabel(it)) }
                log.sex?.let { parts += AppStrings.get(R.string.dsum_part_sex, LogOptions.sexLabel(it)) }
                log.ovulationTest?.let {
                    parts += AppStrings.get(R.string.dsum_part_ovulation_test, LogOptions.ovulationTestLabel(it))
                }
                log.waterMl?.takeIf { it > 0 }?.let {
                    parts += AppStrings.get(R.string.dsum_part_water, LogOptions.waterLitres(it))
                }
                log.temperatureC?.let {
                    parts += AppStrings.get(R.string.dsum_part_temperature, DateMath.formatOneDecimal(it))
                }
                log.weightKg?.let {
                    parts += AppStrings.get(R.string.dsum_part_weight, DateMath.formatOneDecimal(it))
                }
                log.sleepHours?.let {
                    parts += AppStrings.get(R.string.dsum_part_sleep, DateMath.formatOneDecimal(it))
                }
                log.exerciseMinutes?.let {
                    parts += AppStrings.get(R.string.dsum_part_exercise, LogOptions.exerciseLabel(it))
                }
                log.cravings?.let {
                    parts += AppStrings.get(R.string.dsum_part_cravings, LogOptions.cravingsLabel(it))
                }
                log.appetite?.let {
                    parts += AppStrings.get(R.string.dsum_part_appetite, LogOptions.appetiteLabel(it))
                }
                log.headache?.let {
                    parts += AppStrings.get(R.string.dsum_part_headache, LogOptions.severityLabel(it))
                }
                log.backPain?.let {
                    parts += AppStrings.get(R.string.dsum_part_back_pain, LogOptions.severityLabel(it))
                }
                log.breastTenderness?.let {
                    parts += AppStrings.get(R.string.dsum_part_breast_tenderness, LogOptions.severityLabel(it))
                }
                log.skin?.let { parts += AppStrings.get(R.string.dsum_part_skin, LogOptions.skinLabel(it)) }
                log.digestion?.let {
                    parts += AppStrings.get(R.string.dsum_part_digestion, LogOptions.digestionLabel(it))
                }
                log.libido?.let { parts += AppStrings.get(R.string.dsum_part_libido, LogOptions.libidoLabel(it)) }
                log.medication?.let { parts += AppStrings.get(R.string.dsum_part_medication, it) }
                log.temperatureEveningC?.let {
                    parts += AppStrings.get(R.string.dsum_part_evening_temperature, DateMath.formatOneDecimal(it))
                }
                if (log.menopauseSigns.isNotEmpty()) {
                    parts += AppStrings.get(
                        R.string.dsum_part_perimenopause,
                        log.menopauseSigns.joinToString(", ") { LogOptions.menopauseSignLabel(it) }
                    )
                }
                log.appointment?.let { parts += AppStrings.get(R.string.dsum_part_appointment, it) }
                if (log.note.isNotBlank()) parts += AppStrings.get(R.string.dsum_part_note, log.note.trim())
                appendLine(
                    AppStrings.get(R.string.dsum_log_line, DateMath.formatFull(log.date), parts.joinToString(" · "))
                )
            }
        }
        appendLine()
        appendLine(AppStrings.get(R.string.dsum_footer_1))
        appendLine(AppStrings.get(R.string.dsum_footer_2))
    }

    /** Returns true if stats should be shown as a period count for the given date. */
    fun isPeriodDay(logs: Map<LocalDate, DayLog>, date: LocalDate): Boolean =
        logs[date]?.isPeriodDay == true
}
