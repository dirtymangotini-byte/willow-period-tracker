package com.mangotini.willow.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * Pure cycle prediction logic. No Android types live here, so every rule can be unit tested
 * on the JVM.
 *
 * Rules:
 * - A period day is any day with flow Light, Medium or Heavy. Spotting is not a period day.
 * - A period run is a block of consecutive period days. The first day of a run starts a cycle.
 * - A cycle length is the number of days from one run start to the next run start.
 * - The average cycle length uses the last [HISTORY_WINDOW] recorded cycles. Without recorded
 *   history, the user's own cycle length setting is used.
 * - Ovulation is predicted [lutealPhase] days before the next period. The fertile window is the
 *   five days before ovulation plus ovulation day.
 * - If today is past the predicted next period start and no new period is logged, the prediction
 *   is marked late. Dates stay anchored to the last period start.
 */
object CyclePredictor {

    const val MIN_CYCLE_LENGTH = 20
    const val MAX_CYCLE_LENGTH = 45
    const val MIN_PERIOD_LENGTH = 1
    const val MAX_PERIOD_LENGTH = 10
    const val MIN_LUTEAL_PHASE = 10
    const val MAX_LUTEAL_PHASE = 16
    const val HISTORY_WINDOW = 6
    const val FERTILE_DAYS_BEFORE_OVULATION = 5
    const val REGULAR_VARIATION_MAX = 7
    const val FORECAST_CYCLES = 18

    /** Smallest gap between ovulation and the next period, so ovulation stays inside the cycle. */
    private const val MIN_FOLLICULAR_PHASE = 7

    /** Groups period days into runs of consecutive days, oldest first. */
    fun periodRuns(periodDays: Collection<LocalDate>): List<List<LocalDate>> {
        val sorted = periodDays.distinct().sorted()
        val runs = mutableListOf<MutableList<LocalDate>>()
        for (day in sorted) {
            val last = runs.lastOrNull()
            if (last != null && ChronoUnit.DAYS.between(last.last(), day) == 1L) {
                last.add(day)
            } else {
                runs.add(mutableListOf(day))
            }
        }
        return runs
    }

    /** Builds cycle history from logged period days, oldest first. */
    fun buildCycles(periodDays: Collection<LocalDate>): List<CycleRecord> {
        val runs = periodRuns(periodDays)
        return runs.mapIndexed { index, run ->
            val next = runs.getOrNull(index + 1)
            CycleRecord(
                start = run.first(),
                periodLengthDays = run.size,
                cycleLengthDays = next?.let { ChronoUnit.DAYS.between(run.first(), it.first()).toInt() },
                endInclusive = next?.first()?.minusDays(1)
            )
        }
    }

    fun predict(
        profile: CycleProfile,
        periodDays: Collection<LocalDate>,
        today: LocalDate
    ): CyclePrediction {
        val cycles = buildCycles(periodDays)
        val loggedLastStart = cycles.maxOfOrNull { it.start }
        val cycleStart = if (loggedLastStart != null && loggedLastStart.isAfter(profile.lastPeriodStart)) {
            loggedLastStart
        } else {
            profile.lastPeriodStart
        }

        val recentLengths = cycles.mapNotNull { it.cycleLengthDays }
            .filter { it in 15..90 }
            .takeLast(HISTORY_WINDOW)
        val recentPeriods = cycles.map { it.periodLengthDays }
            .filter { it in 1..15 }
            .takeLast(HISTORY_WINDOW)

        val cycleLength = if (recentLengths.isNotEmpty()) {
            average(recentLengths).coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        } else {
            profile.averageCycleLength.coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        }
        val periodLength = if (recentPeriods.isNotEmpty()) {
            average(recentPeriods).coerceIn(MIN_PERIOD_LENGTH, MAX_PERIOD_LENGTH)
        } else {
            profile.periodLength.coerceIn(MIN_PERIOD_LENGTH, MAX_PERIOD_LENGTH)
        }
        val maxLuteal = (cycleLength - MIN_FOLLICULAR_PHASE).coerceAtLeast(MIN_LUTEAL_PHASE)
        val luteal = profile.lutealPhase.coerceIn(MIN_LUTEAL_PHASE, MAX_LUTEAL_PHASE).coerceAtMost(maxLuteal)

        val ovulationOffset = cycleLength - luteal
        val ovulation = cycleStart.plusDays(ovulationOffset.toLong())
        val fertileStart = ovulation.minusDays(FERTILE_DAYS_BEFORE_OVULATION.toLong())
        val nextPeriodStart = cycleStart.plusDays(cycleLength.toLong())
        val nextPeriodEnd = nextPeriodStart.plusDays(periodLength - 1L)

        val rawCycleDay = ChronoUnit.DAYS.between(cycleStart, today).toInt() + 1
        val cycleDay = rawCycleDay.coerceAtLeast(1)

        val daysUntilNextPeriod = ChronoUnit.DAYS.between(today, nextPeriodStart)
        val isLate = daysUntilNextPeriod < 0
        val lateDays = if (isLate) (-daysUntilNextPeriod).toInt() else 0
        val daysUntilOvulation = ChronoUnit.DAYS.between(today, ovulation)

        val phase = when {
            rawCycleDay <= periodLength -> Phase.PERIOD
            today.isBefore(fertileStart) -> Phase.FOLLICULAR
            !today.isAfter(ovulation) -> Phase.OVULATION
            else -> Phase.LUTEAL
        }

        val chance = when {
            phase == Phase.PERIOD -> PregnancyChance.LOW
            today.isBefore(fertileStart) -> PregnancyChance.LOW
            !today.isAfter(ovulation) -> PregnancyChance.HIGH
            today == ovulation.plusDays(1) -> PregnancyChance.MEDIUM
            else -> PregnancyChance.LOW
        }

        val averageCycle = recentLengths.takeIf { it.isNotEmpty() }?.let { average(it) }
        val averagePeriod = recentPeriods.takeIf { it.isNotEmpty() }?.let { average(it) }
        val variation = if (recentLengths.size >= 2) recentLengths.max() - recentLengths.min() else null

        val insights = CycleInsights(
            averageCycleLength = averageCycle,
            averagePeriodLength = averagePeriod,
            variationDays = variation,
            isRegular = variation?.let { it <= REGULAR_VARIATION_MAX },
            cycleCount = cycles.size
        )

        return CyclePrediction(
            today = today,
            cycleStart = cycleStart,
            cycleDay = cycleDay,
            phase = phase,
            effectiveCycleLength = cycleLength,
            effectivePeriodLength = periodLength,
            currentPeriodEnd = cycleStart.plusDays(periodLength - 1L),
            fertileStart = fertileStart,
            fertileEnd = ovulation,
            ovulation = ovulation,
            nextPeriodStart = nextPeriodStart,
            nextPeriodEnd = nextPeriodEnd,
            daysUntilNextPeriod = daysUntilNextPeriod,
            daysUntilOvulation = daysUntilOvulation,
            isLate = isLate,
            lateDays = lateDays,
            chance = chance,
            insights = insights,
            cycles = cycles.reversed()
        )
    }

    /**
     * Predicted state for any date. Dates up to today stay in the current cycle (so a late
     * period does not roll the calendar forward). Future dates roll forward through up to
     * [FORECAST_CYCLES] predicted cycles.
     */
    fun statusFor(prediction: CyclePrediction, date: LocalDate): DayStatus {
        val cycleStart = prediction.cycleStart
        if (date.isBefore(cycleStart)) return DayStatus()

        val cycleLength = prediction.effectiveCycleLength
        val cycleLengthLong = cycleLength.toLong()
        val isFuture = date.isAfter(prediction.today)
        val maxK = if (isFuture) FORECAST_CYCLES else 0

        var k = 0
        var start = cycleStart
        while (k <= maxK) {
            val endExclusive = start.plusDays(cycleLengthLong)
            // Past and present dates stay in the current cycle, even when a period is late.
            if (!isFuture || date.isBefore(endExclusive)) {
                val cycleDay = (ChronoUnit.DAYS.between(start, date) + 1).toInt()
                val ovulation = start.plusDays((cycleLength - prediction.lutealPhase()).toLong())
                val fertileStart = ovulation.minusDays(FERTILE_DAYS_BEFORE_OVULATION.toLong())
                val inPeriod = cycleDay <= prediction.effectivePeriodLength
                val isFertile = !date.isBefore(fertileStart) && !date.isAfter(ovulation)
                val phase = when {
                    inPeriod -> Phase.PERIOD
                    date.isBefore(fertileStart) -> Phase.FOLLICULAR
                    !date.isAfter(ovulation) -> Phase.OVULATION
                    else -> Phase.LUTEAL
                }
                return DayStatus(
                    isPredictedPeriod = inPeriod,
                    isFertile = isFertile,
                    isPredictedOvulation = date == ovulation,
                    cycleDay = cycleDay,
                    phase = phase
                )
            }
            k++
            start = start.plusDays(cycleLengthLong)
        }
        return DayStatus()
    }

    private fun CyclePrediction.lutealPhase(): Int =
        ChronoUnit.DAYS.between(ovulation, nextPeriodStart).toInt()

    private fun average(values: List<Int>): Int =
        (values.sum().toDouble() / values.size).roundToInt()
}
