package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Date presets for the doctor report. */
enum class ReportRange {
    LAST_3_MONTHS, LAST_6_MONTHS, LAST_12_MONTHS, THIS_YEAR, CUSTOM;

    val label: String
        get() = AppStrings.get(
            when (this) {
                LAST_3_MONTHS -> R.string.report_range_last3
                LAST_6_MONTHS -> R.string.report_range_last6
                LAST_12_MONTHS -> R.string.report_range_last12
                THIS_YEAR -> R.string.report_range_this_year
                CUSTOM -> R.string.report_range_custom
            }
        )
}

/** One inclusive date window. */
data class DateWindow(val start: LocalDate, val end: LocalDate)

/** The per-section opt-in toggles shown before a doctor report is exported. */
enum class ReportSection {
    MOOD, SEXUAL, TESTS, PLANS, SYMPTOMS, CYCLES;

    val label: String
        get() = AppStrings.get(
            when (this) {
                MOOD -> R.string.report_section_mood
                SEXUAL -> R.string.report_section_sexual
                TESTS -> R.string.report_section_tests
                PLANS -> R.string.report_section_plans
                SYMPTOMS -> R.string.report_section_symptoms
                CYCLES -> R.string.report_section_cycles
            }
        )
}

/**
 * Choices for one export. Kept in the report screen only and never saved with the report or
 * in settings. [sections] holds only the sections the person opted in to.
 */
data class DoctorReportOptions(
    val range: ReportRange = ReportRange.LAST_3_MONTHS,
    val customStart: LocalDate? = null,
    val customEnd: LocalDate? = null,
    val sections: Set<ReportSection> = ReportSection.entries.toSet()
)

/** A ready report plus the list of sections that were left out. */
data class DoctorReportResult(
    val report: ClinicReport,
    val window: DateWindow,
    val included: List<ReportSection>,
    val omitted: List<ReportSection>
)

/**
 * Builds the doctor report for a date window with per-section opt-in. Nothing in this file
 * stores the choices. Sections that are off are named in [DoctorReportResult.omitted] so the
 * preview can show what is left out before sharing.
 */
object DoctorReportBuilder {

    fun window(range: ReportRange, today: LocalDate, customStart: LocalDate?, customEnd: LocalDate?): DateWindow? =
        when (range) {
            ReportRange.LAST_3_MONTHS -> DateWindow(today.minusMonths(3).plusDays(1), today)
            ReportRange.LAST_6_MONTHS -> DateWindow(today.minusMonths(6).plusDays(1), today)
            ReportRange.LAST_12_MONTHS -> DateWindow(today.minusMonths(12).plusDays(1), today)
            ReportRange.THIS_YEAR -> DateWindow(today.withDayOfYear(1), today)
            ReportRange.CUSTOM -> {
                if (customStart == null || customEnd == null || customStart.isAfter(customEnd)) null
                else DateWindow(customStart, customEnd)
            }
        }

    fun build(
        goal: Goal,
        prediction: CyclePrediction,
        logs: List<DayLog>,
        today: LocalDate,
        plans: List<DatedPlan>,
        options: DoctorReportOptions
    ): DoctorReportResult? {
        val window = window(options.range, today, options.customStart, options.customEnd) ?: return null
        val inWindow = logs.filter { !it.date.isBefore(window.start) && !it.date.isAfter(window.end) }.sortedBy { it.date }
        val wanted = ReportSection.entries.filter { it in options.sections }
        val omitted = ReportSection.entries.filter { it !in options.sections }
        val cycles = prediction.cycles.filter { !it.start.isBefore(window.start) && !it.start.isAfter(window.end) }
        val rangeText = AppStrings.get(
            R.string.report_subtitle,
            DateMath.formatFull(window.start),
            DateMath.formatFull(window.end)
        )

        val sections = mutableListOf<ClinicSection>()
        sections += ClinicSection(AppStrings.get(R.string.clinic_section_summary), buildSummary(goal, prediction, today, rangeText, cycles.size))
        if (ReportSection.CYCLES in wanted) sections += ClinicSection(AppStrings.get(R.string.report_section_cycles), cycleLines(cycles))
        if (ReportSection.SYMPTOMS in wanted) sections += ClinicSection(AppStrings.get(R.string.report_section_symptoms), symptomLines(inWindow))
        if (ReportSection.MOOD in wanted) sections += ClinicSection(AppStrings.get(R.string.report_section_mood), moodLines(inWindow))
        if (ReportSection.SEXUAL in wanted) sections += ClinicSection(AppStrings.get(R.string.report_section_sexual), sexualLines(inWindow))
        if (ReportSection.TESTS in wanted) sections += ClinicSection(AppStrings.get(R.string.report_section_tests), testLines(inWindow))
        if (ReportSection.PLANS in wanted) sections += ClinicSection(AppStrings.get(R.string.report_section_plans), planLines(plans, today, window))

        val report = ClinicReport(
            title = AppStrings.get(R.string.report_title),
            subtitle = rangeText,
            sections = sections,
            footer = listOf(
                AppStrings.get(R.string.clinic_footer_1),
                AppStrings.get(R.string.clinic_missing_days_note),
                AppStrings.get(R.string.report_footer_range)
            )
        )
        return DoctorReportResult(report, window, wanted, omitted)
    }

    private fun buildSummary(
        goal: Goal,
        prediction: CyclePrediction,
        today: LocalDate,
        rangeText: String,
        cycleCount: Int
    ): List<String> {
        val recordedTag = AppStrings.get(R.string.clinician_source_recorded)
        return listOf(
            AppStrings.get(R.string.clinic_as_of, DateMath.formatFull(today)),
            AppStrings.get(R.string.clinic_goal_in_app, goal.title),
            AppStrings.get(R.string.clinic_last_period_started, DateMath.formatFull(prediction.cycleStart)) + " ($recordedTag)",
            AppStrings.get(
                R.string.clinic_avg_cycle,
                prediction.effectiveCycleLength,
                AppStrings.get(if (prediction.usingHistory) R.string.clinic_learned_from_logged else R.string.clinic_app_setting)
            ),
            AppStrings.get(R.string.clinic_avg_period, prediction.effectivePeriodLength),
            AppStrings.get(R.string.report_periods_in_range, cycleCount),
            rangeText
        )
    }

    private fun cycleLines(cycles: List<CycleRecord>): List<String> {
        if (cycles.isEmpty()) return listOf(AppStrings.get(R.string.clinic_no_cycles))
        val recordedTag = AppStrings.get(R.string.clinician_source_recorded)
        return cycles.take(24).map { cycle ->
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

    private fun countText(values: List<String>, label: (String) -> String): String =
        values.groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(16).joinToString(", ") { "${label(it.key)} ${it.value}" }

    private fun symptomLines(logs: List<DayLog>): List<String> {
        val lines = mutableListOf<String>()
        val symptoms = logs.flatMap { it.symptoms }
        if (symptoms.isNotEmpty()) lines += AppStrings.get(R.string.clinic_symptoms_days_logged, countText(symptoms) { LogOptions.symptomLabel(it) })
        val discharge = logs.mapNotNull { it.discharge }
        if (discharge.isNotEmpty()) lines += AppStrings.get(R.string.clinic_discharge, countText(discharge) { LogOptions.dischargeLabel(it) })
        val clots = logs.mapNotNull { it.clots }
        if (clots.isNotEmpty()) lines += AppStrings.get(R.string.report_clots, countText(clots) { LogOptions.clotsLabel(it) })
        val signs = logs.flatMap { it.menopauseSigns }
        if (signs.isNotEmpty()) lines += AppStrings.get(R.string.clinic_perimenopause, countText(signs) { LogOptions.menopauseSignLabel(it) })
        val cravings = logs.mapNotNull { it.cravings }
        if (cravings.isNotEmpty()) lines += AppStrings.get(R.string.clinic_cravings, countText(cravings) { LogOptions.cravingsLabel(it) })
        val temps = logs.mapNotNull { it.temperatureC }
        if (temps.isNotEmpty()) lines += AppStrings.get(R.string.clinic_temperature, temps.size, DateMath.formatOneDecimal(temps.min()), DateMath.formatOneDecimal(temps.max()))
        val weights = logs.mapNotNull { it.weightKg }
        if (weights.isNotEmpty()) lines += AppStrings.get(R.string.clinic_weight, weights.size, DateMath.formatOneDecimal(weights.min()), DateMath.formatOneDecimal(weights.max()))
        val water = logs.mapNotNull { it.waterMl }.filter { it > 0 }
        if (water.isNotEmpty()) lines += AppStrings.get(R.string.report_water_days, water.size, water.sum() / water.size)
        val sleep = logs.mapNotNull { it.sleepHours }
        if (sleep.isNotEmpty()) lines += AppStrings.get(R.string.clinic_sleep, sleep.size, DateMath.formatOneDecimal(((sleep.sum() / sleep.size) * 10).toInt() / 10.0))
        val exercise = logs.mapNotNull { it.exerciseMinutes }.filter { it > 0 }
        if (exercise.isNotEmpty()) lines += AppStrings.get(R.string.clinic_exercise, exercise.size, exercise.sum() / exercise.size)
        val medications = logs.mapNotNull { it.medication?.takeIf { m -> m.isNotBlank() } }
        if (medications.isNotEmpty()) lines += AppStrings.get(R.string.report_medication_days, medications.size, medications.distinct().take(5).joinToString(", ").take(160))
        val notes = logs.filter { it.note.isNotBlank() }.takeLast(5)
        for (log in notes) {
            val clipped = log.note.trim().replace('\n', ' ').let { if (it.length > 180) it.take(180) + "…" else it }
            lines += AppStrings.get(R.string.clinic_note_line, DateMath.formatFull(log.date), clipped)
        }
        if (lines.isEmpty()) lines += AppStrings.get(R.string.report_none_logged)
        return lines
    }

    private fun moodLines(logs: List<DayLog>): List<String> {
        val lines = mutableListOf<String>()
        val moods = logs.flatMap { it.moods }
        if (moods.isNotEmpty()) lines += AppStrings.get(R.string.clinic_moods_days_logged, countText(moods) { LogOptions.moodLabel(it) })
        val headache = logs.count { it.headache in 1..3 }
        if (headache > 0) lines += AppStrings.get(R.string.clinic_headache_logged, headache)
        val sleepQuality = logs.mapNotNull { it.sleepQuality }
        if (sleepQuality.isNotEmpty()) lines += AppStrings.get(R.string.report_sleep_quality, countText(sleepQuality) { LogOptions.sleepQualityLabel(it) })
        if (lines.isEmpty()) lines += AppStrings.get(R.string.report_none_logged)
        return lines
    }

    private fun sexualLines(logs: List<DayLog>): List<String> {
        val lines = mutableListOf<String>()
        val sex = logs.mapNotNull { it.sex }
        if (sex.isNotEmpty()) lines += AppStrings.get(R.string.report_sex_days, countText(sex) { LogOptions.sexLabel(it) })
        val sexNotes = logs.count { it.sexNote.isNotBlank() }
        if (sexNotes > 0) lines += AppStrings.get(R.string.report_sex_notes, sexNotes)
        val libido = logs.mapNotNull { it.libido }
        if (libido.isNotEmpty()) lines += AppStrings.get(R.string.report_libido, countText(libido) { LogOptions.libidoLabel(it) })
        val intimacy = logs.flatMap { it.intimacyEvents }
        if (intimacy.isNotEmpty()) lines += AppStrings.get(R.string.report_intimacy, countText(intimacy) { LogOptions.intimacyLabel(it) })
        if (lines.isEmpty()) lines += AppStrings.get(R.string.report_none_logged)
        return lines
    }

    private fun testLines(logs: List<DayLog>): List<String> {
        val lines = mutableListOf<String>()
        val tests = logs.mapNotNull { it.ovulationTest }
        if (tests.isNotEmpty()) lines += AppStrings.get(R.string.report_ovulation_tests, countText(tests) { LogOptions.ovulationTestLabel(it) })
        val appointments = logs.count { it.appointment?.isNotBlank() == true }
        if (appointments > 0) lines += AppStrings.get(R.string.report_appointments, appointments)
        if (lines.isEmpty()) lines += AppStrings.get(R.string.report_none_logged)
        return lines
    }

    private fun planLines(plans: List<DatedPlan>, today: LocalDate, window: DateWindow): List<String> {
        val relevant = plans.filter { plan ->
            val stop = plan.stop ?: today
            !plan.start.isAfter(window.end) && !stop.isBefore(window.start)
        }
        if (relevant.isEmpty()) return listOf(AppStrings.get(R.string.report_none_logged))
        return relevant.sortedBy { it.start }.map { plan ->
            Plans.reportLine(plan, minOf(today, window.end))
        }
    }
}
