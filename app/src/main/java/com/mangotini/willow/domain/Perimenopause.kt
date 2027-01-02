package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Five everyday domains used for the 28-day tracking-burden snapshot. */
enum class BurdenDomain(private val labelRes: Int) {
    VASOMOTOR(R.string.peri_domain_vasomotor),
    SLEEP(R.string.peri_domain_sleep),
    MOOD(R.string.peri_domain_mood),
    CYCLE(R.string.peri_domain_cycle),
    BODY(R.string.peri_domain_body);

    val label: String get() = AppStrings.get(labelRes)
}

/** What one domain costs to track in a 28-day window: logged days and logged entries. */
data class DomainBurden(
    val domain: BurdenDomain,
    val loggedDays: Int,
    val entries: Int
)

/**
 * A 28-day snapshot of what tracking costs the person: how often they logged each of five
 * domains. It is a count of tracking work, not a health score, a stage or a likelihood.
 */
data class TrackingBurdenSnapshot(
    val windowStart: LocalDate,
    val windowEnd: LocalDate,
    val loggedDays: Int,
    val totalEntries: Int,
    val domains: List<DomainBurden>
)

/** One 28-day window in the six-window tracking trend. */
data class BurdenWindow(
    val index: Int,
    val start: LocalDate,
    val end: LocalDate,
    val loggedDays: Int,
    val entries: Int
)

/** Plain observations only. None of these is a stage, diagnosis or prediction of menopause. */
enum class PeriObservationKind {
    CYCLE_RANGE,
    CYCLE_OUTSIDE_RANGE,
    LONG_GAP,
    LONG_BLEEDING,
    NO_PERIOD_90
}

/** One plain observation with the numbers behind it. */
data class PeriObservation(
    val kind: PeriObservationKind,
    /** Cycle range in days, cycle length, gap in days, bleeding days, or days without a period. */
    val value: Int,
    /** Extra count: number of cycles, or cycles outside range. */
    val extra: Int = 0,
    val text: String
)

/** Whether something in the relief notebook helped. */
enum class ReliefOutcome(private val labelRes: Int) {
    HELPED(R.string.peri_relief_helped),
    DID_NOT_HELP(R.string.peri_relief_did_not_help),
    UNSURE(R.string.peri_relief_unsure);

    val label: String get() = AppStrings.get(labelRes)
}

/** One thing the person tried, and whether it helped. */
data class ReliefEntry(
    val date: LocalDate,
    val tried: String,
    val outcome: ReliefOutcome
)

object Perimenopause {

    const val WINDOW_DAYS = 28L
    const val TREND_WINDOWS = 6
    const val CYCLE_RANGE_LIMIT = 7
    const val CYCLE_MIN = 21
    const val CYCLE_MAX = 35
    const val GAP_LIMIT = 60
    const val BLEEDING_LIMIT = 7
    const val NO_PERIOD_LIMIT = 90

    private val domainSymptoms: Map<BurdenDomain, Set<String>> = mapOf(
        BurdenDomain.VASOMOTOR to setOf("Hot flushes", "Night sweats", "Chills", "Fever"),
        BurdenDomain.SLEEP to setOf("Insomnia", "Restless legs", "Night sweats", "Poor sleep"),
        BurdenDomain.MOOD to setOf(
            "Mood swings", "Irritable", "Anxious", "Low energy", "Overwhelmed", "Sad", "Hopeless", "Low mood"
        ),
        BurdenDomain.CYCLE to setOf(
            "Cramps", "Bloating", "Tender breasts", "Breast swelling", "Vaginal dryness", "Pelvic pain"
        ),
        BurdenDomain.BODY to setOf(
            "Headache", "Joint pain", "Muscle pain", "Brain fog", "Hair loss", "Dry skin", "Acne",
            "Leg cramps", "Swollen fingers", "Itchy skin"
        )
    )

    /** Counts of logged tracking work in one inclusive date range. */
    fun window(logs: Collection<DayLog>, start: LocalDate, end: LocalDate): TrackingBurdenSnapshot {
        val inWindow = logs.filter { !it.date.isBefore(start) && !it.date.isAfter(end) }
        val days = inWindow.count { it.hasAnything }
        val perDomain = BurdenDomain.entries.map { domain ->
            val symptoms = domainSymptoms.getValue(domain)
            val matchingDays = inWindow.filter { log -> hasDomain(log, domain, symptoms) }
            val entries = matchingDays.sumOf { log -> domainEntries(log, domain, symptoms) }
            DomainBurden(domain, matchingDays.size, entries)
        }
        val total = inWindow.sumOf { log ->
            log.symptoms.size + log.moods.size + log.menopauseSigns.size +
                listOf(log.flow, log.discharge, log.sleepQuality, log.skin, log.digestion, log.libido).count { it != null }
        }
        return TrackingBurdenSnapshot(start, end, days, total, perDomain)
    }

    /** Snapshot for the last 28 days that end on [today]. */
    fun snapshot(logs: Collection<DayLog>, today: LocalDate): TrackingBurdenSnapshot =
        window(logs, today.minusDays(WINDOW_DAYS - 1), today)

    /** Six consecutive 28-day windows ending on [today], oldest first. */
    fun trend(logs: Collection<DayLog>, today: LocalDate): List<BurdenWindow> =
        (TREND_WINDOWS - 1 downTo 0).map { offset ->
            val end = today.minusDays(offset * WINDOW_DAYS)
            val start = end.minusDays(WINDOW_DAYS - 1)
            val snap = window(logs, start, end)
            BurdenWindow(TREND_WINDOWS - offset, start, end, snap.loggedDays, snap.totalEntries)
        }

    private fun hasDomain(log: DayLog, domain: BurdenDomain, symptoms: Set<String>): Boolean =
        log.symptoms.any { it in symptoms } ||
            log.moods.any { it in symptoms } ||
            log.menopauseSigns.any { it in symptoms } ||
            (domain == BurdenDomain.SLEEP && (log.sleepQuality == "Poor" || (log.sleepHours ?: 8.0) < 6.0)) ||
            (domain == BurdenDomain.CYCLE && (log.isPeriodDay || log.flow == FlowLevel.SPOTTING))

    private fun domainEntries(log: DayLog, domain: BurdenDomain, symptoms: Set<String>): Int =
        log.symptoms.count { it in symptoms } +
            log.moods.count { it in symptoms } +
            log.menopauseSigns.count { it in symptoms } +
            (if (domain == BurdenDomain.SLEEP && (log.sleepQuality == "Poor" || (log.sleepHours ?: 8.0) < 6.0)) 1 else 0) +
            (if (domain == BurdenDomain.CYCLE && (log.isPeriodDay || log.flow == FlowLevel.SPOTTING)) 1 else 0)

    private data class BleedRun(val start: LocalDate, val days: Int)

    private fun bleedRuns(periodDays: Collection<LocalDate>): List<BleedRun> {
        val sorted = periodDays.distinct().sorted()
        val runs = mutableListOf<BleedRun>()
        var index = 0
        while (index < sorted.size) {
            val start = sorted[index]
            var end = start
            var next = index + 1
            while (next < sorted.size && sorted[next] == end.plusDays(1)) {
                end = sorted[next]
                next++
            }
            runs += BleedRun(start, ChronoUnit.DAYS.between(start, end).toInt() + 1)
            index = next
        }
        return runs
    }

    /**
     * Plain observations from logged period days. Never calls anything a stage, never gives a
     * likelihood or a prediction of menopause.
     */
    fun observations(logs: Collection<DayLog>, today: LocalDate, lastKnownPeriodStart: LocalDate? = null): List<PeriObservation> {
        val periodDays = logs.filter { it.isPeriodDay }.map { it.date }
        val runs = bleedRuns(periodDays)
        val starts = runs.map { it.start }
        val observations = mutableListOf<PeriObservation>()

        val cycles = starts.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toInt() }
        if (cycles.size >= 2) {
            val range = (cycles.maxOrNull() ?: 0) - (cycles.minOrNull() ?: 0)
            if (range >= CYCLE_RANGE_LIMIT) {
                observations += PeriObservation(
                    PeriObservationKind.CYCLE_RANGE,
                    value = range,
                    extra = cycles.size,
                    text = AppStrings.get(R.string.peri_obs_cycle_range, range, cycles.size)
                )
            }
            val outside = cycles.count { it < CYCLE_MIN || it > CYCLE_MAX }
            if (outside > 0) {
                observations += PeriObservation(
                    PeriObservationKind.CYCLE_OUTSIDE_RANGE,
                    value = cycles.filter { it < CYCLE_MIN || it > CYCLE_MAX }.let { list ->
                        list.maxByOrNull { kotlin.math.abs(it - 28) } ?: 28
                    },
                    extra = outside,
                    text = AppStrings.get(R.string.peri_obs_cycle_outside, outside, cycles.size)
                )
            }
        }

        val gaps = starts.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toInt() }
        val longestGap = gaps.maxOrNull() ?: 0
        if (longestGap >= GAP_LIMIT) {
            observations += PeriObservation(
                PeriObservationKind.LONG_GAP,
                value = longestGap,
                text = AppStrings.get(R.string.peri_obs_long_gap, longestGap)
            )
        }

        val longestBleed = runs.maxOfOrNull { it.days } ?: 0
        if (longestBleed > BLEEDING_LIMIT) {
            observations += PeriObservation(
                PeriObservationKind.LONG_BLEEDING,
                value = longestBleed,
                text = AppStrings.get(R.string.peri_obs_long_bleeding, longestBleed)
            )
        }

        val lastStart = starts.maxOrNull() ?: lastKnownPeriodStart
        if (lastStart != null) {
            val daysWithout = ChronoUnit.DAYS.between(lastStart, today).toInt()
            if (daysWithout >= NO_PERIOD_LIMIT) {
                observations += PeriObservation(
                    PeriObservationKind.NO_PERIOD_90,
                    value = daysWithout,
                    text = AppStrings.get(R.string.peri_obs_no_period, daysWithout)
                )
            }
        }

        return observations
    }

    /** Adds a relief notebook entry, replacing an entry with the same date and text. */
    fun addRelief(entries: List<ReliefEntry>, entry: ReliefEntry): List<ReliefEntry> {
        val clean = entry.copy(tried = entry.tried.trim())
        if (clean.tried.isEmpty()) return entries
        val rest = entries.filterNot { it.date == clean.date && it.tried.equals(clean.tried, ignoreCase = true) }
        return (rest + clean).sortedWith(compareByDescending<ReliefEntry> { it.date }.thenBy { it.tried })
    }

    fun removeRelief(entries: List<ReliefEntry>, entry: ReliefEntry): List<ReliefEntry> =
        entries.filterNot { it.date == entry.date && it.tried.equals(entry.tried, ignoreCase = true) }
}
