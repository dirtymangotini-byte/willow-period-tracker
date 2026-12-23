package com.mangotini.willow.domain

import java.time.LocalDate

/**
 * Builds CSV files for sharing. Pure Kotlin, no Android types, so it can be unit tested.
 *
 * Files follow RFC 4180 quoting: a field is wrapped in double quotes when it contains a comma,
 * a double quote, a line break or a carriage return, and inner double quotes are doubled.
 * Lines end with "\n".
 */
object CsvExport {

    fun logsCsv(logs: Collection<DayLog>): String = buildString {
        append(
            row(
                "date", "flow", "is_period_day", "symptoms", "moods", "discharge", "sex",
                "ovulation_test", "water_ml", "temperature_c", "weight_kg", "sleep_hours",
                "exercise_minutes", "cravings", "appetite", "headache", "back_pain",
                "breast_tenderness", "skin", "digestion", "libido", "medication",
                "temperature_evening_c", "menopause_signs", "appointment", "note"
            )
        )
        for (log in logs.sortedBy { it.date }) {
            append(
                row(
                    log.date.toString(),
                    log.flow?.label ?: "",
                    if (log.isPeriodDay) "yes" else "no",
                    log.symptoms.sorted().joinToString("; "),
                    log.moods.sorted().joinToString("; "),
                    log.discharge ?: "",
                    log.sex ?: "",
                    log.ovulationTest ?: "",
                    log.waterMl?.toString() ?: "",
                    log.temperatureC?.toString() ?: "",
                    log.weightKg?.toString() ?: "",
                    log.sleepHours?.toString() ?: "",
                    log.exerciseMinutes?.toString() ?: "",
                    log.cravings ?: "",
                    log.appetite ?: "",
                    log.headache?.let { LogOptions.severityLabel(it) } ?: "",
                    log.backPain?.let { LogOptions.severityLabel(it) } ?: "",
                    log.breastTenderness?.let { LogOptions.severityLabel(it) } ?: "",
                    log.skin ?: "",
                    log.digestion ?: "",
                    log.libido ?: "",
                    log.medication ?: "",
                    log.temperatureEveningC?.toString() ?: "",
                    log.menopauseSigns.sorted().joinToString("; "),
                    log.appointment ?: "",
                    log.note
                )
            )
        }
    }

    fun cyclesCsv(cycles: List<CycleRecord>): String = buildString {
        append(row("cycle_start", "cycle_start_weekday", "cycle_end", "cycle_length_days", "period_length_days", "status"))
        for (cycle in cycles.sortedBy { it.start }) {
            append(
                row(
                    cycle.start.toString(),
                    DateMath.formatWeekdayNarrow(cycle.start.dayOfWeek),
                    cycle.endInclusive?.toString() ?: "",
                    cycle.cycleLengthDays?.toString() ?: "",
                    cycle.periodLengthDays.toString(),
                    if (cycle.cycleLengthDays == null) "current" else "complete"
                )
            )
        }
    }

    fun logsFileName(today: LocalDate): String = "willow-daily-logs-$today.csv"

    fun cyclesFileName(today: LocalDate): String = "willow-cycle-history-$today.csv"

    /** Quotes one field when it needs quoting. */
    fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }

    private fun row(vararg cells: String): String = cells.joinToString(",") { escape(it) } + "\n"
}
