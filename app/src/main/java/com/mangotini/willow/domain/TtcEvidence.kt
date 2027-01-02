package com.mangotini.willow.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** A sustained basal body temperature (BBT) shift: three contiguous readings above the baseline. */
data class BbtShift(
    /** First elevated morning reading. */
    val start: LocalDate,
    /** Third elevated morning reading. */
    val end: LocalDate,
    /** Mean of the 4 to 6 readings before the shift. */
    val baselineC: Double,
    /** Mean of the three elevated readings. */
    val elevatedMeanC: Double
)

/**
 * TTC overview data: evidence lines and counts shown in the TTC overview screen. Temperature and
 * OPK evidence are suggestions only and never confirm ovulation. Cycle-mode forecasts do not use
 * any of this.
 */
data class TtcOverviewData(
    val fertilityBand: FertilityBand,
    val forecastable: Boolean,
    /** Morning temperature readings in the current cycle. */
    val bbtReadings: Int,
    /** The readings themselves, oldest first, for the chart. Empty when none. */
    val bbtPoints: List<Pair<LocalDate, Double>>,
    val bbtShift: BbtShift?,
    /** Number of past cycles whose shift-to-period gap fed the median luteal length. */
    val lutealBasis: Int,
    val medianLutealDays: Int?,
    /** Next-period estimate that the test plan uses when no shift or OPK anchors it. */
    val nextPeriodStart: LocalDate,
    /** Test-plan date: expected period start, or ovulation plus 14 days. Never an earlier date. */
    val testDate: LocalDate,
    /** True when the test date comes from estimated ovulation plus 14 (BBT shift or positive OPK). */
    val testAnchoredToOvulation: Boolean,
    val latestPositiveOpk: LocalDate?,
    val positiveOpkCount: Int,
    val negativeOpkCount: Int,
    val sexDaysInFertileWindow: List<LocalDate>,
    val vitaminDaysLast14: Int
)

/**
 * Evidence rules for trying to conceive. All functions are pure so the rules can be tested
 * directly and the same logic feeds the overview screen, the calendar marker and the anchor.
 */
object TtcEvidence {
    /** Look for a shift only once this many morning readings exist in the cycle. */
    const val MIN_BBT_READINGS = 7
    const val SHIFT_DAYS = 3
    const val SHIFT_RISE_C = 0.2
    const val MIN_BASELINE_READINGS = 4
    const val MAX_BASELINE_READINGS = 6
    /** A median luteal length outside this range does not anchor the next period. */
    const val MIN_LUTEAL_DAYS = 9
    const val MAX_LUTEAL_DAYS = 18
    /** Days after estimated ovulation for a reliable test date. */
    const val TEST_DAYS_AFTER_OVULATION = 14
    /** Window for counting prenatal-vitamin days. */
    const val VITAMIN_WINDOW_DAYS = 14

    private val prenatalPattern =
        Regex("prenatal|folic|folate|antenatal|vitamin b9", RegexOption.IGNORE_CASE)

    /**
     * Conservative sustained shift: at least [MIN_BBT_READINGS] morning readings, contiguous
     * calendar days, a candidate run of [SHIFT_DAYS] consecutive readings that each sit at least
     * [SHIFT_RISE_C] above the mean of the 4 to 6 readings before the run. Readings do not need
     * to be contiguous across the whole cycle, only the three shifted days do.
     */
    fun detectBbtShift(readings: List<Pair<LocalDate, Double>>): BbtShift? {
        val sorted = readings
            .filter { it.second.isFinite() }
            .distinctBy { it.first }
            .sortedBy { it.first }
        if (sorted.size < MIN_BBT_READINGS) return null
        for (s in MIN_BASELINE_READINGS..sorted.size - SHIFT_DAYS) {
            val d0 = sorted[s].first
            val d1 = sorted[s + 1].first
            val d2 = sorted[s + 2].first
            if (ChronoUnit.DAYS.between(d0, d1) != 1L || ChronoUnit.DAYS.between(d1, d2) != 1L) continue
            val baselineFrom = maxOf(0, s - MAX_BASELINE_READINGS)
            val baseline = sorted.subList(baselineFrom, s).map { it.second }
            if (baseline.size < MIN_BASELINE_READINGS) continue
            val mean = baseline.average()
            val shifted = sorted.subList(s, s + SHIFT_DAYS).map { it.second }
            if (shifted.all { it >= mean + SHIFT_RISE_C - 1e-9 }) {
                return BbtShift(d0, d2, mean, shifted.average())
            }
        }
        return null
    }

    /** Morning readings (date to temperature) for a date range, end inclusive on both sides. */
    fun bbtReadings(logs: Collection<DayLog>, from: LocalDate, to: LocalDate): List<Pair<LocalDate, Double>> =
        logs.mapNotNull { log ->
            val temp = log.temperatureC
            if (temp != null && !log.date.isBefore(from) && !log.date.isAfter(to)) log.date to temp else null
        }.sortedBy { it.first }

    /**
     * Median luteal length from completed cycles that show a sustained shift. Ovulation is taken
     * as the day before the first elevated reading; the luteal length is the gap from that day to
     * the next recorded period start. Only cycles with a gap of 9 to 18 days count. Returns null
     * when no past cycle qualifies.
     */
    fun medianLutealDays(logs: Collection<DayLog>, periodDays: Collection<LocalDate>): Int? {
        val complete = completeCycleLuteals(logs, periodDays)
        if (complete.isEmpty()) return null
        return CyclePredictor.median(complete).roundToInt().coerceIn(MIN_LUTEAL_DAYS, MAX_LUTEAL_DAYS)
    }

    /** Luteal lengths (9 to 18 days) measured from past shifts, oldest first. */
    fun completeCycleLuteals(logs: Collection<DayLog>, periodDays: Collection<LocalDate>): List<Int> {
        val starts = CyclePredictor.periodRuns(periodDays).map { it.first() }.sorted()
        val out = mutableListOf<Int>()
        for (i in 0 until starts.size - 1) {
            val start = starts[i]
            val next = starts[i + 1]
            val length = ChronoUnit.DAYS.between(start, next).toInt()
            if (length !in CyclePredictor.MIN_CYCLE_LENGTH..CyclePredictor.MAX_CYCLE_LENGTH) continue
            val readings = bbtReadings(logs, start, next.minusDays(1))
            val shift = detectBbtShift(readings) ?: continue
            val ovulation = shift.start.minusDays(1)
            val luteal = ChronoUnit.DAYS.between(ovulation, next).toInt()
            if (luteal in MIN_LUTEAL_DAYS..MAX_LUTEAL_DAYS) out.add(luteal)
        }
        return out
    }

    /**
     * Next-period date suggested by retrospective BBT evidence, or null. Needs a sustained shift
     * in the current cycle and a median luteal length of 9 to 18 days from at least one completed
     * shifted cycle. Pass the result to [CyclePredictor.predict] as `bbtAnchor` in TTC mode only.
     */
    fun nextPeriodAnchor(logs: Collection<DayLog>, cycleStart: LocalDate): LocalDate? {
        val periodDays = logs.filter { it.isPeriodDay }.map { it.date }
        val medianLuteal = medianLutealDays(logs, periodDays) ?: return null
        val current = bbtReadings(logs, cycleStart, LocalDate.MAX)
        val shift = detectBbtShift(current) ?: return null
        val ovulation = shift.start.minusDays(1)
        if (ovulation.isBefore(cycleStart)) return null
        val anchor = ovulation.plusDays(medianLuteal.toLong())
        val offset = ChronoUnit.DAYS.between(cycleStart, anchor).toInt()
        if (offset !in CyclePredictor.MIN_CYCLE_LENGTH..CyclePredictor.MAX_CYCLE_LENGTH) return null
        return anchor
    }

    /** True when the free-text medication entry names a prenatal vitamin, folate or folic acid. */
    fun mentionsPrenatalVitamin(medication: String?): Boolean =
        medication != null && prenatalPattern.containsMatchIn(medication)

    /** Builds the TTC overview data for [prediction] from the logs up to [today]. */
    fun compute(prediction: CyclePrediction, logs: Collection<DayLog>, today: LocalDate): TtcOverviewData {
        val cycleStart = prediction.cycleStart
        val periodDays = logs.filter { it.isPeriodDay }.map { it.date }
        val completedLuteals = completeCycleLuteals(logs, periodDays)
        val medianLuteal = if (completedLuteals.isEmpty()) null
        else CyclePredictor.median(completedLuteals).roundToInt().coerceIn(MIN_LUTEAL_DAYS, MAX_LUTEAL_DAYS)
        val currentReadings = bbtReadings(logs, cycleStart, today)
        val shift = detectBbtShift(currentReadings)

        val inCycle = logs.filter { !it.date.isBefore(cycleStart) && !it.date.isAfter(today) }
        val positives = inCycle.filter { it.date <= today && it.ovulationTest == "Positive" }.map { it.date }.sorted()
        val negatives = inCycle.count { it.ovulationTest == "Negative" }
        val latestPositive = positives.lastOrNull()

        val inFertileRange = { date: LocalDate ->
            !date.isBefore(prediction.fertileEarliest) && !date.isAfter(prediction.fertileLatest) && !date.isAfter(today)
        }
        val sexDays = inCycle
            .filter { it.sex != null && it.sex != "Solo" && inFertileRange(it.date) }
            .map { it.date }
            .sorted()

        val vitaminFrom = today.minusDays((VITAMIN_WINDOW_DAYS - 1).toLong())
        val vitaminDays = logs.count { log ->
            !log.date.isBefore(vitaminFrom) && !log.date.isAfter(today) &&
                mentionsPrenatalVitamin(log.medication)
        }

        // Test plan: expected period start, or estimated ovulation plus 14 when evidence anchors
        // ovulation. Never an earlier invented date such as ovulation plus 10.
        val bbtTest = if (shift != null && medianLuteal != null) {
            shift.start.minusDays(1).plusDays(medianLuteal.toLong())
                .takeIf { !it.isBefore(cycleStart) && !it.isAfter(prediction.nextPeriodLatest) }
        } else null
        val opkTest = if (bbtTest == null && latestPositive != null && !prediction.ovulation.isBefore(cycleStart)) {
            prediction.ovulation.plusDays(TEST_DAYS_AFTER_OVULATION.toLong())
                .takeIf { !it.isAfter(prediction.nextPeriodLatest) }
        } else null
        val testDate = bbtTest ?: opkTest ?: prediction.nextPeriodStart
        val testFromOvulation = bbtTest != null || opkTest != null

        return TtcOverviewData(
            fertilityBand = prediction.fertilityBand,
            forecastable = prediction.forecastable,
            bbtReadings = currentReadings.size,
            bbtPoints = currentReadings,
            bbtShift = shift,
            lutealBasis = completedLuteals.size,
            medianLutealDays = medianLuteal,
            nextPeriodStart = prediction.nextPeriodStart,
            testDate = testDate,
            testAnchoredToOvulation = testFromOvulation,
            latestPositiveOpk = latestPositive,
            positiveOpkCount = positives.size,
            negativeOpkCount = negatives,
            sexDaysInFertileWindow = sexDays,
            vitaminDaysLast14 = vitaminDays
        )
    }
}
