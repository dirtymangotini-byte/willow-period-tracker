package com.mangotini.willow.domain

import java.time.LocalDate
import kotlin.math.roundToInt

/** One point on a trend chart. */
data class TrendPoint(val date: LocalDate, val value: Float)

/** A label and how many days it was logged. */
data class TrendCount(val label: String, val count: Int)

/**
 * Pure helpers for the Patterns screen: turns logs into simple series and counts. No Android
 * types, so every rule can be unit tested.
 */
object Trends {

    const val DEFAULT_DAYS = 30

    /** Sleep hours from the most recent logged days, oldest first. */
    fun sleepPoints(logs: Collection<DayLog>, limit: Int = DEFAULT_DAYS): List<TrendPoint> =
        logs.filter { it.sleepHours != null && it.sleepHours in 0.0..24.0 }
            .sortedBy { it.date }
            .takeLast(limit)
            .map { TrendPoint(it.date, it.sleepHours!!.toFloat()) }

    /** Exercise minutes from the most recent logged days, oldest first. */
    fun exercisePoints(logs: Collection<DayLog>, limit: Int = DEFAULT_DAYS): List<TrendPoint> =
        logs.filter { it.exerciseMinutes != null && it.exerciseMinutes in 0..LogOptions.EXERCISE_MAX_MINUTES }
            .sortedBy { it.date }
            .takeLast(limit)
            .map { TrendPoint(it.date, it.exerciseMinutes!!.toFloat()) }

    fun averageSleep(logs: Collection<DayLog>): Double? {
        val values = logs.mapNotNull { it.sleepHours }.filter { it in 0.0..24.0 }
        return if (values.isEmpty()) null else ((values.sum() / values.size) * 10).roundToInt() / 10.0
    }

    fun averageExercise(logs: Collection<DayLog>): Int? {
        val values = logs.mapNotNull { it.exerciseMinutes }.filter { it in 0..LogOptions.EXERCISE_MAX_MINUTES }
        return if (values.isEmpty()) null else values.sum() / values.size
    }

    /** Counts of mild, moderate and severe for a 1..3 severity field (headache, back pain...). */
    fun severityCounts(logs: Collection<DayLog>, selector: (DayLog) -> Int?): List<TrendCount> {
        val levels = logs.mapNotNull { selector(it) }.filter { it in 1..3 }
        return listOf(1, 2, 3).map { level ->
            TrendCount(LogOptions.severity[level - 1], levels.count { it == level })
        }
    }

    /** Number of days a severity field was logged at all. */
    fun severityDays(logs: Collection<DayLog>, selector: (DayLog) -> Int?): Int =
        logs.count { selector(it) in 1..3 }

    /** Counts of each label chosen for a single-choice field, most common first. */
    fun countOptions(logs: Collection<DayLog>, selector: (DayLog) -> String?): List<TrendCount> {
        val counts = logs.mapNotNull { selector(it) }.filter { it.isNotBlank() }
            .groupingBy { it }.eachCount()
        return counts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { TrendCount(it.key, it.value) }
    }

    /** How many days each menopause sign was logged, most common first. */
    fun menopauseSignCounts(logs: Collection<DayLog>): List<TrendCount> {
        val counts = logs.flatMap { it.menopauseSigns }
            .filter { it.isNotBlank() }
            .groupingBy { it }.eachCount()
        return counts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { TrendCount(it.key, it.value) }
    }

    /**
     * How many days each symptom was logged, most common first. Built-in names are shown in
     * the current language; custom names are shown as the user typed them.
     */
    fun symptomCounts(logs: Collection<DayLog>): List<TrendCount> =
        nameCounts(logs.flatMap { it.symptoms }) { LogOptions.symptomLabel(it) }

    /**
     * How many days each mood was logged, most common first. Built-in names are shown in the
     * current language; custom names are shown as the user typed them.
     */
    fun moodCounts(logs: Collection<DayLog>): List<TrendCount> =
        nameCounts(logs.flatMap { it.moods }) { LogOptions.moodLabel(it) }

    private fun nameCounts(names: List<String>, display: (String) -> String): List<TrendCount> =
        names.filter { it.isNotBlank() }
            .groupingBy { it }.eachCount()
            .map { (name, count) -> TrendCount(display(name), count) }
            .sortedWith(compareByDescending<TrendCount> { it.count }.thenBy { it.label })

    /** True when there is at least one of the newer optional fields to chart. */
    fun hasData(logs: Collection<DayLog>): Boolean = logs.any {
        it.sleepHours != null || it.exerciseMinutes != null || it.headache != null ||
            it.backPain != null || it.breastTenderness != null || it.cravings != null ||
            it.appetite != null || it.skin != null || it.digestion != null || it.libido != null ||
            it.menopauseSigns.isNotEmpty()
    }
}
