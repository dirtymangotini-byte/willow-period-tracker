package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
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
        today: LocalDate = prediction.today,
        plans: List<DatedPlan> = emptyList()
    ): ClinicReport {
        val insights = prediction.insights
        val cycles = prediction.cycles.take(MAX_CYCLES)
        val sortedLogs = logs.sortedBy { it.date }

        val summary = mutableListOf<String>()
        summary += AppStrings.get(R.string.clinic_as_of, DateMath.formatFull(today))
        summary += AppStrings.get(R.string.clinic_goal_in_app, goal.title)
        val recordedTag = AppStrings.get(R.string.clinician_source_recorded)
        summary += AppStrings.get(R.string.clinic_last_period_started, DateMath.formatFull(prediction.cycleStart)) +
            " ($recordedTag)"
        summary += AppStrings.get(
            R.string.clinic_avg_cycle,
            prediction.effectiveCycleLength,
            AppStrings.get(
                if (prediction.usingHistory) R.string.clinic_learned_from_logged else R.string.clinic_app_setting
            )
        )
        summary += AppStrings.get(R.string.clinic_avg_period, prediction.effectivePeriodLength)
        summary += when {
            insights.variationDays != null ->
                AppStrings.get(R.string.clinic_variation, insights.variationDays, CyclePredictor.HISTORY_WINDOW)
            else -> AppStrings.get(R.string.clinic_variation_not_enough)
        }
        summary += AppStrings.get(R.string.clinic_logged_cycles, insights.cycleCount)
        // Range first, then the single most likely date, labelled Estimated. When the honest
        // forecast rule refuses, no date is written and the plain reason is given instead.
        summary += ForecastWording.clinicianNextPeriodLine(prediction)
        if (prediction.forecastable) {
            summary += AppStrings.get(
                R.string.clinic_fertile_estimate,
                DateMath.formatRange(prediction.fertileEarliest, prediction.fertileLatest),
                DateMath.formatShort(prediction.ovulation)
            )
        }
        summary += AppStrings.get(R.string.clinic_estimate_confidence, prediction.certainty.label)
        summary += prediction.explanation
        prediction.irregularNote?.let { summary += AppStrings.get(R.string.clinic_note_prefix, it) }

        val historyLines = if (cycles.isEmpty()) {
            listOf(AppStrings.get(R.string.clinic_no_cycles))
        } else {
            cycles.map { cycle ->
                val length = cycle.cycleLengthDays?.let { AppStrings.get(R.string.clinic_cycle_length_days, it) }
                    ?: AppStrings.get(R.string.clinic_ongoing)
                AppStrings.get(
                    R.string.clinic_cycle_line,
                    DateMath.formatFull(cycle.start) + " ($recordedTag)",
                    length,
                    cycle.periodLengthDays
                )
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
                add(AppStrings.get(R.string.clinic_no_symptoms))
            }
            if (symptomCounts.isNotEmpty()) {
                add(
                    AppStrings.get(
                        R.string.clinic_symptoms_days_logged,
                        symptomCounts.take(MAX_SYMPTOM_LINES).joinToString(", ") {
                            "${LogOptions.symptomLabel(it.first)} ${it.second}"
                        }
                    )
                )
            }
            if (moodCounts.isNotEmpty()) {
                add(
                    AppStrings.get(
                        R.string.clinic_moods_days_logged,
                        moodCounts.take(MAX_SYMPTOM_LINES).joinToString(", ") {
                            "${LogOptions.moodLabel(it.first)} ${it.second}"
                        }
                    )
                )
            }
            val discharge = sortedLogs.mapNotNull { it.discharge }.groupingBy { it }.eachCount()
            if (discharge.isNotEmpty()) {
                add(
                    AppStrings.get(
                        R.string.clinic_discharge,
                        discharge.entries.joinToString(", ") {
                            "${LogOptions.dischargeLabel(it.key)} ${it.value}"
                        }
                    )
                )
            }
            val temps = sortedLogs.mapNotNull { it.temperatureC }
            if (temps.isNotEmpty()) {
                add(
                    AppStrings.get(
                        R.string.clinic_temperature,
                        temps.size,
                        DateMath.formatOneDecimal(temps.min()),
                        DateMath.formatOneDecimal(temps.max())
                    )
                )
            }
            val weights = sortedLogs.mapNotNull { it.weightKg }
            if (weights.isNotEmpty()) {
                add(
                    AppStrings.get(
                        R.string.clinic_weight,
                        weights.size,
                        DateMath.formatOneDecimal(weights.min()),
                        DateMath.formatOneDecimal(weights.max())
                    )
                )
            }
            val positiveTests = sortedLogs.count { it.ovulationTest == "Positive" }
            if (positiveTests > 0) add(AppStrings.get(R.string.clinic_positive_ovulation, positiveTests))
            val sleep = sortedLogs.mapNotNull { it.sleepHours }
            if (sleep.isNotEmpty()) {
                add(
                    AppStrings.get(
                        R.string.clinic_sleep,
                        sleep.size,
                        DateMath.formatOneDecimal(((sleep.sum() / sleep.size) * 10).toInt() / 10.0)
                    )
                )
            }
            val exercise = sortedLogs.mapNotNull { it.exerciseMinutes }.filter { it > 0 }
            if (exercise.isNotEmpty()) {
                add(AppStrings.get(R.string.clinic_exercise, exercise.size, exercise.sum() / exercise.size))
            }
            val headacheDays = sortedLogs.count { it.headache in 1..3 }
            if (headacheDays > 0) add(AppStrings.get(R.string.clinic_headache_logged, headacheDays))
            val backPainDays = sortedLogs.count { it.backPain in 1..3 }
            if (backPainDays > 0) add(AppStrings.get(R.string.clinic_back_pain_logged, backPainDays))
            val tendernessDays = sortedLogs.count { it.breastTenderness in 1..3 }
            if (tendernessDays > 0) add(AppStrings.get(R.string.clinic_tenderness_logged, tendernessDays))
            val cravings = sortedLogs.mapNotNull { it.cravings }.groupingBy { it }.eachCount()
            if (cravings.isNotEmpty()) {
                add(
                    AppStrings.get(
                        R.string.clinic_cravings,
                        cravings.entries.joinToString(", ") {
                            "${LogOptions.cravingsLabel(it.key)} ${it.value}"
                        }
                    )
                )
            }
            val signs = sortedLogs.flatMap { it.menopauseSigns }.groupingBy { it }.eachCount()
            if (signs.isNotEmpty()) {
                add(
                    AppStrings.get(
                        R.string.clinic_perimenopause,
                        signs.entries.joinToString(", ") {
                            "${LogOptions.menopauseSignLabel(it.key)} ${it.value}"
                        }
                    )
                )
            }
            val medications = sortedLogs.mapNotNull { it.medication?.takeIf { m -> m.isNotBlank() } }
            if (medications.isNotEmpty()) {
                val days = medications.size
                add(
                    AppStrings.plural(
                        R.plurals.clinic_medication,
                        days,
                        days,
                        medications.distinct().take(5).joinToString(", ").take(160)
                    )
                )
            }
            if (prediction.today.let { today -> sortedLogs.any { !it.date.isBefore(today) && it.appointment?.isNotBlank() == true } }) {
                val next = sortedLogs.filter { !it.date.isBefore(prediction.today) && it.appointment?.isNotBlank() == true }
                    .minByOrNull { it.date }
                if (next != null) {
                    add(
                        AppStrings.get(
                            R.string.clinic_next_appointment,
                            DateMath.formatFull(next.date),
                            next.appointment.orEmpty()
                        )
                    )
                }
            }
        }

        val noteLines = sortedLogs.filter { it.note.isNotBlank() }
            .takeLast(MAX_NOTES)
            .map { log ->
                val note = log.note.trim().replace('\n', ' ')
                val clipped = if (note.length > MAX_NOTE_CHARS) note.take(MAX_NOTE_CHARS) + "…" else note
                AppStrings.get(R.string.clinic_note_line, DateMath.formatFull(log.date), clipped)
            }
            .ifEmpty { listOf(AppStrings.get(R.string.clinic_no_notes)) }

        val planLines = if (plans.isEmpty()) {
            emptyList()
        } else {
            val inEffectToday = Plans.inEffectOn(plans, today)
            buildList {
                if (inEffectToday.isEmpty()) add(AppStrings.get(R.string.clinic_plans_none_today))
                for (onDay in inEffectToday) {
                    add(
                        AppStrings.get(
                            R.string.clinic_plan_today,
                            onDay.plan.name.ifBlank { onDay.plan.kind.label },
                            AppStrings.get(if (onDay.dayOn) R.string.plan_day_on else R.string.plan_day_off),
                            onDay.plan.stop?.let { DateMath.formatShort(it) } ?: AppStrings.get(R.string.plan_no_stop)
                        )
                    )
                }
                for (plan in plans.sortedBy { it.start }) add(Plans.reportLine(plan, today))
            }
        }

        return ClinicReport(
            title = AppStrings.get(R.string.clinic_title),
            subtitle = AppStrings.get(R.string.clinic_subtitle, DateMath.formatFull(today)),
            sections = listOf(
                ClinicSection(AppStrings.get(R.string.clinic_section_summary), summary),
                ClinicSection(
                    AppStrings.get(R.string.clinic_section_history),
                    historyLines + if (prediction.cycles.size > cycles.size) {
                        listOf(AppStrings.get(R.string.clinic_older_cycles_not_shown))
                    } else {
                        emptyList()
                    }
                ),
                ClinicSection(AppStrings.get(R.string.clinic_section_symptoms), symptomLines),
                ClinicSection(AppStrings.get(R.string.clinic_section_plans), planLines),
                ClinicSection(AppStrings.get(R.string.clinic_section_notes), noteLines)
            ),
            footer = listOf(
                AppStrings.get(R.string.clinic_footer_1),
                AppStrings.get(R.string.clinic_missing_days_note),
                AppStrings.get(R.string.clinic_footer_2)
            )
        )
    }
}
