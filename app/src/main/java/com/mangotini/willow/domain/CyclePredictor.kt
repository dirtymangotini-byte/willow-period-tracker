package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Pure cycle prediction logic. No Android types live here, so every rule can be unit tested
 * on the JVM.
 *
 * Rules:
 * - A period day is any day with flow Light, Medium or Heavy. Spotting is not a period day.
 * - A period run is a block of consecutive period days. The first day of a run starts a cycle.
 * - A cycle length is the number of days from one run start to the next run start.
 * - With at least two complete logged cycles (a run with a following run start), the cycle and
 *   period lengths are learned from the last [HISTORY_WINDOW] complete cycles. The cycle length
 *   is their median. Gaps outside the plausible range and gaps that look like missed logs (much
 *   longer than the median) are ignored. Without enough history, or when the user turns learning
 *   off, the settings are used.
 * - Ovulation is predicted [lutealPhase] days before the next period. The fertile window is the
 *   five days before ovulation plus ovulation day.
 * - Every prediction is an estimate with a range. The half-width comes from the spread of the
 *   kept cycle lengths: 1.4826 x MAD and the 80th-percentile residual, plus 2 days, clamped to
 *   [MIN_RANGE_HALF_WIDTH]..[MAX_RANGE_HALF_WIDTH]. A chosen health context (irregular cycles,
 *   PCOS, perimenopause) widens it by 4, 5 or 6 days, capped at 14. Without enough history the
 *   range is the effective cycle length plus or minus [DEFAULT_RANGE_DAYS].
 * - If today is past the predicted next period start and no new period is logged, the prediction
 *   is marked late. Dates stay anchored to the last period start. A forecast is withdrawn when
 *   the upper bound of the predicted period window plus [FORECAST_GRACE_DAYS] days has passed.
 * - When the last period start is more than [STALE_HISTORY_DAYS] days ago, the cycle day and all
 *   predictions are withheld and the user is asked for a new period date.
 * - Honest forecast rule: Willow shows a predicted date only when at least
 *   [MIN_FORECAST_CYCLES] complete cycles are logged and their lengths (the recent plausible
 *   complete cycles used for the learned average, see [keptCycleLengths]) vary by no more than
 *   [MAX_FORECAST_VARIATION_DAYS] days (longest minus shortest). Otherwise [CyclePrediction.forecastable]
 *   is false, [CyclePrediction.isLate] is false, [statusFor] returns no predicted marks and the UI
 *   must not show any single date.
 */
object CyclePredictor {

    const val MIN_CYCLE_LENGTH = 20
    const val MAX_CYCLE_LENGTH = 45
    const val MIN_PERIOD_LENGTH = 1
    const val MAX_PERIOD_LENGTH = 10
    const val MIN_LUTEAL_PHASE = 10
    const val MAX_LUTEAL_PHASE = 16
    const val HISTORY_WINDOW = 6
    const val MIN_COMPLETE_CYCLES = 2
    /**
     * Honest forecast rule: fewer than this many complete logged cycles is too little history
     * to show a predicted date.
     */
    const val MIN_FORECAST_CYCLES = 3
    /**
     * Honest forecast rule: when the recent complete cycle lengths vary by more than this many
     * days (longest minus shortest), no single predicted date is shown.
     */
    const val MAX_FORECAST_VARIATION_DAYS = 9
    /** A gap longer than this times the median gap looks like a missed log. */
    const val MISSED_LOG_FACTOR = 1.75
    const val FERTILE_DAYS_BEFORE_OVULATION = 5
    const val REGULAR_VARIATION_MAX = 7
    const val FORECAST_CYCLES = 18
    /** Days added on each side of the settings value when there is no history to learn from. */
    const val DEFAULT_RANGE_DAYS = 2
    /** The forecast range is never narrower than estimate -/+ this many days. */
    const val MIN_RANGE_HALF_WIDTH = 2
    /** The forecast range is never wider than estimate -/+ this many days. */
    const val MAX_RANGE_HALF_WIDTH = 14
    /** Conservative ovulation window: earliest possible ovulation sits this many days before the next-period window start. */
    const val OVULATION_WINDOW_EARLIEST_BEFORE_PERIOD = 16
    /** Conservative ovulation window: latest possible ovulation sits this many days before the next-period window start. */
    const val OVULATION_WINDOW_LATEST_BEFORE_PERIOD = 10
    /** Scale factor that turns the median absolute deviation into a normal-like spread. */
    const val MAD_SCALE = 1.4826
    /** After this many days without a period start, the cycle day and forecasts are withheld. */
    const val STALE_HISTORY_DAYS = 90
    /** Cycle day never goes above this; a cycle start older than STALE_HISTORY_DAYS withholds the day. */
    const val MAX_PLAUSIBLE_CYCLE_DAY = STALE_HISTORY_DAYS + 1
    /** Days after the latest possible period start before a forecast is withdrawn. */
    const val FORECAST_GRACE_DAYS = 21
    /** Typical cycle range used in notes. */
    const val TYPICAL_MIN = 21
    const val TYPICAL_MAX = 35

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
        today: LocalDate,
        pregnantRanges: List<PregnantRange> = emptyList(),
        bbtAnchor: LocalDate? = null
    ): CyclePrediction {
        val ranges = pregnantRanges.filter { it.isValid }.sortedBy { it.start }
        val cycles = buildCycles(periodDays)
        val loggedLastStart = cycles.maxOfOrNull { it.start }
        val cycleStart = if (loggedLastStart != null && loggedLastStart.isAfter(profile.lastPeriodStart)) {
            loggedLastStart
        } else {
            profile.lastPeriodStart
        }

        val rawLengths = completeCycleLengths(cycles)
        val keptLengths = keptCycleLengths(cycles)
        val droppedGap = rawLengths.size > keptLengths.size
        val learnedCycle = learnedCycleLength(cycles)
        val learnedPeriod = learnedPeriodLength(cycles)
        val usingHistory = profile.learnFromHistory && learnedCycle != null && learnedPeriod != null

        val cycleLength = if (usingHistory) {
            learnedCycle!!.coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        } else {
            profile.averageCycleLength.coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        }
        val periodLength = if (usingHistory) {
            learnedPeriod!!.coerceIn(MIN_PERIOD_LENGTH, MAX_PERIOD_LENGTH)
        } else {
            profile.periodLength.coerceIn(MIN_PERIOD_LENGTH, MAX_PERIOD_LENGTH)
        }
        // Estimate range: the estimate plus or minus a half-width taken from the spread of the
        // kept cycle lengths (1.4826 x MAD and the 80th-percentile residual, +2 days, clamped
        // 2..14). A chosen health context widens it further, capped at 14. Without usable history
        // the range is the setting plus or minus DEFAULT_RANGE_DAYS.
        val variationForKept = if (keptLengths.size >= MIN_COMPLETE_CYCLES) {
            keptLengths.max() - keptLengths.min()
        } else {
            null
        }
        val baseHalfWidth = if (keptLengths.size >= MIN_COMPLETE_CYCLES) {
            rangeHalfWidth(keptLengths)
        } else {
            DEFAULT_RANGE_DAYS
        }
        val halfWidth = (baseHalfWidth + contextWideningDays(profile.cycleContext))
            .coerceIn(MIN_RANGE_HALF_WIDTH, MAX_RANGE_HALF_WIDTH)
        val earliestCycle = (cycleLength - halfWidth).coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        val latestCycle = (cycleLength + halfWidth).coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)

        // BBT retrospective anchor (TTC mode only; null in cycle mode). When the caller passes a
        // plausible next-period date from a sustained temperature shift and a median luteal
        // length of 9..18 days, that date becomes the estimate and the range stays halfWidth wide.
        val anchoredOffset = bbtAnchor
            ?.let { ChronoUnit.DAYS.between(cycleStart, it).toInt() }
            ?.takeIf { it in MIN_CYCLE_LENGTH..MAX_CYCLE_LENGTH }
        val estimateCycleLength = anchoredOffset ?: cycleLength
        val cycleLengthEarliest = if (anchoredOffset != null) {
            (anchoredOffset - halfWidth).coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        } else {
            earliestCycle
        }
        val cycleLengthLatest = if (anchoredOffset != null) {
            (anchoredOffset + halfWidth).coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        } else {
            latestCycle
        }

        val nextPeriodStart = cycleStart.plusDays(estimateCycleLength.toLong())
        val nextPeriodEnd = nextPeriodStart.plusDays(periodLength - 1L)
        val nextPeriodEarliest = cycleStart.plusDays(cycleLengthEarliest.toLong())
        val nextPeriodLatestStart = cycleStart.plusDays(cycleLengthLatest.toLong())
        val nextPeriodLatest = nextPeriodLatestStart.plusDays(periodLength - 1L)

        // Core estimate: ovulation is luteal days before the most likely next period; the core
        // fertile window is the five days before that plus ovulation day.
        val maxLuteal = (estimateCycleLength - MIN_FOLLICULAR_PHASE).coerceAtLeast(MIN_LUTEAL_PHASE)
        val luteal = profile.lutealPhase.coerceIn(MIN_LUTEAL_PHASE, MAX_LUTEAL_PHASE).coerceAtMost(maxLuteal)
        val ovulationOffset = estimateCycleLength - luteal
        val ovulation = cycleStart.plusDays(ovulationOffset.toLong())
        val fertileStart = ovulation.minusDays(FERTILE_DAYS_BEFORE_OVULATION.toLong())

        // Conservative windows for the range: ovulation sits 10 to 16 days before the next-period
        // window, and the fertile window range runs from 5 days before the earliest possible
        // ovulation to the latest possible ovulation. This is an estimate, never contraception.
        val ovulationEarliest = nextPeriodEarliest.minusDays(OVULATION_WINDOW_EARLIEST_BEFORE_PERIOD.toLong())
        val ovulationLatest = nextPeriodLatestStart.minusDays(OVULATION_WINDOW_LATEST_BEFORE_PERIOD.toLong())
        val fertileEarliest = ovulationEarliest.minusDays(FERTILE_DAYS_BEFORE_OVULATION.toLong())
        val fertileLatest = ovulationLatest

        val rawCycleDay = ChronoUnit.DAYS.between(cycleStart, today).toInt() + 1
        val daysSinceCycleStart = rawCycleDay - 1
        // Stale-history guard: after STALE_HISTORY_DAYS without a period start the cycle day and
        // every forecast are withheld, so the count cannot run on to 300 days or more.
        val staleHistory = daysSinceCycleStart > STALE_HISTORY_DAYS
        val cycleDay: Int? = if (staleHistory) null else rawCycleDay.coerceIn(1, MAX_PLAUSIBLE_CYCLE_DAY)

        // Honest forecast rule. Variation is longest minus shortest of the recent plausible
        // complete cycle lengths that feed the learned median. With fewer than three cycles the
        // spread is still reported (all plausible complete cycles) so the refusal sentence can
        // name it when relevant.
        val loggedCompleteCount = rawLengths.size
        val forecastVariation = when {
            keptLengths.size >= MIN_COMPLETE_CYCLES -> keptLengths.max() - keptLengths.min()
            rawLengths.size >= 2 -> rawLengths.max() - rawLengths.min()
            else -> 0
        }
        val historyForecastable = loggedCompleteCount >= MIN_FORECAST_CYCLES &&
            forecastVariation <= MAX_FORECAST_VARIATION_DAYS

        val daysUntilNextPeriod = ChronoUnit.DAYS.between(today, nextPeriodStart)
        // Pregnant days never count as late or missed: suppress the late state while today,
        // the expected period start, or any day from the expected start to today is pregnant.
        val todayPregnant = PregnantRange.anyContains(ranges, today)
        var expectedInPregnancy = PregnantRange.anyContains(ranges, nextPeriodStart)
        if (!expectedInPregnancy && daysUntilNextPeriod < 0) {
            var cursor = nextPeriodStart
            while (!cursor.isAfter(today)) {
                if (PregnantRange.anyContains(ranges, cursor)) {
                    expectedInPregnancy = true
                    break
                }
                cursor = cursor.plusDays(1)
            }
        }
        // Expired-anchor guard: once the upper bound of the predicted period window plus the
        // grace days has passed, the forecast is withdrawn instead of staying "late" forever.
        val forecastExpired = historyForecastable && !todayPregnant && !staleHistory &&
            today.isAfter(nextPeriodLatest.plusDays(FORECAST_GRACE_DAYS.toLong()))
        val forecastable = historyForecastable && !staleHistory && !forecastExpired
        val isLate = forecastable && daysUntilNextPeriod < 0 && !todayPregnant && !expectedInPregnancy
        val lateDays = if (isLate) (-daysUntilNextPeriod).toInt() else 0
        val daysUntilOvulation = ChronoUnit.DAYS.between(today, ovulation)

        val phase = when {
            rawCycleDay <= periodLength -> Phase.PERIOD
            today.isBefore(fertileStart) -> Phase.FOLLICULAR
            !today.isAfter(ovulation) -> Phase.OVULATION
            else -> Phase.LUTEAL
        }

        // Qualitative fertility band: core window = higher-fertility estimate, outer range =
        // possible, anywhere else = outside window. Never a numeric chance.
        val inCoreFertile = !today.isBefore(fertileStart) && !today.isAfter(ovulation)
        val inWideFertile = !today.isBefore(fertileEarliest) && !today.isAfter(fertileLatest)
        val fertilityBand = when {
            inCoreFertile -> FertilityBand.HIGHER_ESTIMATE
            inWideFertile -> FertilityBand.POSSIBLE
            else -> FertilityBand.OUTSIDE_WINDOW
        }

        val variation = if (rawLengths.size >= 2) rawLengths.max() - rawLengths.min() else null

        // Honest labels: say when cycles are too irregular or long/short for a firm estimate.
        val hasUnusualLength = keptLengths.any { it < TYPICAL_MIN || it > TYPICAL_MAX }
        val irregular = keptLengths.size >= MIN_COMPLETE_CYCLES &&
            ((variationForKept != null && variationForKept > REGULAR_VARIATION_MAX) || hasUnusualLength)
        val irregularNote = when {
            keptLengths.size < MIN_COMPLETE_CYCLES -> null
            variationForKept != null && variationForKept > REGULAR_VARIATION_MAX ->
                AppStrings.get(R.string.predictor_irregular_variation, variationForKept)
            hasUnusualLength ->
                AppStrings.get(R.string.predictor_irregular_unusual, TYPICAL_MIN, TYPICAL_MAX)
            droppedGap ->
                AppStrings.get(R.string.predictor_irregular_gap)
            else -> null
        }
        val certainty = when {
            keptLengths.size < MIN_COMPLETE_CYCLES -> PredictionCertainty.SETTINGS
            irregular -> PredictionCertainty.IRREGULAR
            (variationForKept ?: 0) >= 3 -> PredictionCertainty.VARIABLE
            else -> PredictionCertainty.STEADY
        }
        val baseExplanation = when {
            usingHistory -> AppStrings.plural(
                R.plurals.predictor_explanation_history, keptLengths.size, keptLengths.size, cycleLength
            )
            completeCycles(cycles).size >= 1 ->
                AppStrings.get(R.string.predictor_explanation_settings_more, cycleLength)
            else -> AppStrings.get(R.string.predictor_explanation_settings, cycleLength, periodLength)
        }
        // Say why the range is wider when the user chose a health context.
        val contextReason = when (profile.cycleContext) {
            CycleContext.NONE -> null
            CycleContext.IRREGULAR -> AppStrings.get(R.string.predictor_context_irregular)
            CycleContext.PCOS -> AppStrings.get(R.string.predictor_context_pcos)
            CycleContext.PERIMENOPAUSE -> AppStrings.get(R.string.predictor_context_perimenopause)
        }
        val explanation = if (contextReason == null) baseExplanation else "$baseExplanation $contextReason"

        val insights = CycleInsights(
            averageCycleLength = learnedCycle,
            averagePeriodLength = learnedPeriod,
            variationDays = variation,
            isRegular = variation?.let { it <= REGULAR_VARIATION_MAX },
            cycleCount = cycles.size
        )

        return CyclePrediction(
            today = today,
            cycleStart = cycleStart,
            cycleDay = cycleDay,
            phase = phase,
            effectiveCycleLength = estimateCycleLength,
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
            fertilityBand = fertilityBand,
            usingHistory = usingHistory,
            insights = insights,
            cycles = cycles.reversed(),
            cycleLengthEarliest = cycleLengthEarliest,
            cycleLengthLatest = cycleLengthLatest,
            nextPeriodEarliest = nextPeriodEarliest,
            nextPeriodLatest = nextPeriodLatest,
            ovulationEarliest = ovulationEarliest,
            ovulationLatest = ovulationLatest,
            fertileEarliest = fertileEarliest,
            fertileLatest = fertileLatest,
            certainty = certainty,
            explanation = explanation,
            irregularNote = irregularNote,
            cyclesUsed = if (keptLengths.size >= MIN_COMPLETE_CYCLES) keptLengths.size else 0,
            pregnantRanges = ranges,
            forecastable = forecastable,
            blockedCyclesLogged = loggedCompleteCount,
            blockedCyclesNeeded = (MIN_FORECAST_CYCLES - loggedCompleteCount).coerceAtLeast(0),
            variationDays = forecastVariation,
            staleHistory = staleHistory,
            forecastExpired = forecastExpired
        )
    }

    /**
     * Complete cycles are runs that have a next run start, so their real length is known.
     * Oldest first.
     */
    fun completeCycles(cycles: List<CycleRecord>): List<CycleRecord> =
        cycles.filter { it.cycleLengthDays != null }

    /** Plausible cycle lengths from complete cycles, last [HISTORY_WINDOW] first. */
    fun completeCycleLengths(cycles: List<CycleRecord>): List<Int> =
        completeCycles(cycles)
            .mapNotNull { it.cycleLengthDays }
            .filter { it in MIN_CYCLE_LENGTH..MAX_CYCLE_LENGTH }
            .takeLast(HISTORY_WINDOW)

    /**
     * The plausible recent cycle lengths that are actually used for the average: lengths far
     * longer than the median (a likely missed log) are dropped. Empty when there are fewer than
     * [MIN_COMPLETE_CYCLES] complete cycles.
     */
    fun keptCycleLengths(cycles: List<CycleRecord>): List<Int> {
        if (completeCycles(cycles).size < MIN_COMPLETE_CYCLES) return emptyList()
        val raw = completeCycleLengths(cycles)
        if (raw.size < MIN_COMPLETE_CYCLES) return emptyList()
        val median = raw.sorted()[raw.size / 2]
        val kept = raw.filter { it <= median * MISSED_LOG_FACTOR }
        return if (kept.size < MIN_COMPLETE_CYCLES) emptyList() else kept
    }

    /**
     * Average length of the last [HISTORY_WINDOW] complete cycles, or null when fewer than
     * [MIN_COMPLETE_CYCLES] complete cycles are logged. Lengths outside the plausible range are
     * dropped, and so are gaps much longer than the median gap (a likely missed log).
     */
    fun learnedCycleLength(cycles: List<CycleRecord>): Int? {
        val kept = keptCycleLengths(cycles)
        if (kept.size < MIN_COMPLETE_CYCLES) return null
        return median(kept).roundToInt().coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
    }

    /** Median of [values] as a double: the middle value, or the mean of the two middle values. */
    fun median(values: List<Int>): Double = medianOf(values.map { it.toDouble() })

    /** Median of doubles: the middle value, or the mean of the two middle values. */
    fun medianOf(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle]
        else (sorted[middle - 1] + sorted[middle]) / 2.0
    }

    /**
     * Half-width of the forecast range from the spread of the kept cycle lengths: the larger of
     * 1.4826 x MAD and the 80th-percentile residual (absolute distance from the median), rounded
     * up, plus 2 days, clamped to [MIN_RANGE_HALF_WIDTH]..[MAX_RANGE_HALF_WIDTH].
     */
    fun rangeHalfWidth(lengths: List<Int>): Int {
        if (lengths.isEmpty()) return DEFAULT_RANGE_DAYS
        val med = median(lengths)
        val residuals = lengths.map { abs(it - med) }.sorted()
        val mad = medianOf(residuals)
        val scaledMad = MAD_SCALE * mad
        // 80th-percentile residual, nearest-rank: the smallest value at or above 80 percent.
        val rank = ceil(0.8 * residuals.size).toInt().coerceIn(1, residuals.size)
        val p80 = residuals[rank - 1]
        val spread = maxOf(scaledMad, p80)
        return (ceil(spread).toInt() + DEFAULT_RANGE_DAYS)
            .coerceIn(MIN_RANGE_HALF_WIDTH, MAX_RANGE_HALF_WIDTH)
    }

    /** Extra days added to the forecast half-width for a chosen health context. */
    fun contextWideningDays(context: CycleContext): Int = when (context) {
        CycleContext.NONE -> 0
        CycleContext.IRREGULAR -> 4
        CycleContext.PCOS -> 5
        CycleContext.PERIMENOPAUSE -> 6
    }

    /**
     * Average length of the last [HISTORY_WINDOW] periods from complete cycles, or null when
     * fewer than [MIN_COMPLETE_CYCLES] complete cycles are logged.
     */
    fun learnedPeriodLength(cycles: List<CycleRecord>): Int? {
        val complete = completeCycles(cycles)
        if (complete.size < MIN_COMPLETE_CYCLES) return null
        val periods = complete.map { it.periodLengthDays }
            .filter { it in 1..15 }
            .takeLast(HISTORY_WINDOW)
        if (periods.isEmpty()) return null
        return average(periods).coerceIn(MIN_PERIOD_LENGTH, MAX_PERIOD_LENGTH)
    }

    /**
     * Days to mark as a period when a period starts on [start]: the start day plus the next
     * days up to [periodLength]. Days after today are included too, so a newly logged period is
     * marked as a period instead of staying predicted. Every day stays editable.
     */
    fun periodDaysFromStart(start: LocalDate, periodLength: Int): List<LocalDate> {
        val length = periodLength.coerceIn(MIN_PERIOD_LENGTH, MAX_PERIOD_LENGTH)
        return (0 until length).map { start.plusDays(it.toLong()) }
    }

    /** The run of consecutive period days that contains [day], oldest first. */
    fun periodRunContaining(periodDays: Collection<LocalDate>, day: LocalDate): List<LocalDate> =
        periodRuns(periodDays).firstOrNull { day in it } ?: emptyList()

    /**
     * Predicted state for any date. Dates up to today stay in the current cycle (so a late
     * period does not roll the calendar forward). Future dates roll forward through up to
     * [FORECAST_CYCLES] predicted cycles.
     *
     * Past dates before the current cycle are shown against the logged history: each earlier
     * cycle gets its estimated fertile window and ovulation day, and a predicted period where
     * the next period was expected from the learned cycle length and no period was logged. A
     * cycle that ended in a recorded period within a plausible length shows no predicted period
     * or range, so a stale prediction never sits on or before the latest recorded period.
     * Recorded days still win in the UI. Dates before the first logged period get no marks, and
     * a refused forecast ([CyclePrediction.forecastable] is false) shows nothing anywhere.
     */
    fun statusFor(prediction: CyclePrediction, date: LocalDate): DayStatus {
        // Pregnant days have no period, fertile window or ovulation prediction, even when a
        // forecast cycle would otherwise start or be fertile on that day.
        if (PregnantRange.anyContains(prediction.pregnantRanges, date)) {
            return DayStatus(isPregnant = true)
        }
        val cycleStart = prediction.cycleStart
        // Refused forecast: no predicted period, fertile, ovulation or range marks anywhere.
        if (!prediction.forecastable) return DayStatus()
        if (date.isBefore(cycleStart)) {
            return pastStatusFor(prediction, date)
        }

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
                val core = DayStatus(
                    isPredictedPeriod = inPeriod,
                    isFertile = isFertile,
                    isPredictedOvulation = date == ovulation,
                    cycleDay = cycleDay,
                    phase = phase
                )
                if (!isFuture) return core
                val (periodRange, fertileRange) = rangeFlags(prediction, date)
                return core.copy(
                    isPeriodRange = periodRange || inPeriod,
                    isFertileRange = fertileRange || isFertile
                )
            }
            k++
            start = start.plusDays(cycleLengthLong)
        }
        return DayStatus()
    }

    /**
     * Estimated marks for a date in an earlier cycle (before [CyclePrediction.cycleStart]).
     * Each logged cycle start anchors its own fertile window and ovulation day using the
     * learned cycle length. A predicted period sits where the next period was expected (the
     * cycle start plus the learned cycle length, for the learned period length) only when the
     * period was missed in that gap. When a later period was logged within a plausible cycle,
     * the actual period replaces the estimate: no predicted period or range stays on or before
     * that recorded period start, so a new period added on 30 December does not leave a
     * predicted period on 29 December from the old cycle. A date before the first logged cycle
     * start has no marks. Cycle day and phase stay null so the log screen does not show
     * estimates as facts.
     */
    private fun pastStatusFor(prediction: CyclePrediction, date: LocalDate): DayStatus {
        val cycleStart = prediction.cycleStart
        val starts = (prediction.cycles.map { it.start } + cycleStart).distinct().sorted()
        val start = starts.lastOrNull { !it.isAfter(date) } ?: return DayStatus()
        val cycleLength = prediction.effectiveCycleLength.toLong()
        val periodLength = prediction.effectivePeriodLength.toLong()
        val luteal = prediction.lutealPhase().toLong()
        val earliest = prediction.cycleLengthEarliest.toLong()
        val latest = prediction.cycleLengthLatest.toLong()

        // A recorded next period within a plausible cycle supersedes the period estimate for
        // this cycle. Estimates stay in a gap where a period was not logged.
        val nextStart = starts.firstOrNull { it.isAfter(start) }
        val gap = prediction.cycles.firstOrNull { it.start == start }?.cycleLengthDays
        val showPeriodEstimate = nextStart == null || gap == null || isMissedLogGap(gap, prediction)

        val ovulation = start.plusDays(cycleLength - luteal)
        val fertileStart = ovulation.minusDays(FERTILE_DAYS_BEFORE_OVULATION.toLong())
        val expectedStart = start.plusDays(cycleLength)
        val expectedEnd = expectedStart.plusDays(periodLength - 1)
        val inExpectedPeriod = showPeriodEstimate &&
            !date.isBefore(expectedStart) && !date.isAfter(expectedEnd)
        val isFertile = !date.isBefore(fertileStart) && !date.isAfter(ovulation)
        val ovulationDay = date == ovulation

        val periodEarliest = start.plusDays(earliest)
        val periodLatest = start.plusDays(latest + periodLength - 1)
        val periodRange = showPeriodEstimate && !date.isBefore(periodEarliest) && !date.isAfter(periodLatest)
        val ovEarliest = start.plusDays(earliest - OVULATION_WINDOW_EARLIEST_BEFORE_PERIOD)
        val ovLatest = start.plusDays(latest - OVULATION_WINDOW_LATEST_BEFORE_PERIOD)
        val fertileRange = !date.isBefore(ovEarliest.minusDays(FERTILE_DAYS_BEFORE_OVULATION.toLong())) &&
            !date.isAfter(ovLatest)

        return DayStatus(
            isPredictedPeriod = inExpectedPeriod,
            isFertile = isFertile,
            isPredictedOvulation = ovulationDay,
            isPeriodRange = periodRange,
            isFertileRange = fertileRange
        )
    }

    /** True when a logged gap is outside the plausible range or much longer than the median. */
    private fun isMissedLogGap(gap: Int, prediction: CyclePrediction): Boolean {
        if (gap !in MIN_CYCLE_LENGTH..MAX_CYCLE_LENGTH) return true
        val completeCount = prediction.cycles.count { it.cycleLengthDays != null }
        if (completeCount < MIN_COMPLETE_CYCLES) return false
        val raw = prediction.cycles
            .mapNotNull { it.cycleLengthDays }
            .filter { it in MIN_CYCLE_LENGTH..MAX_CYCLE_LENGTH }
            .take(HISTORY_WINDOW)
        if (raw.size < MIN_COMPLETE_CYCLES) return false
        val median = raw.sorted()[raw.size / 2]
        val kept = raw.filter { it <= median * MISSED_LOG_FACTOR }
        return kept.size >= MIN_COMPLETE_CYCLES && gap > median * MISSED_LOG_FACTOR
    }

    /**
     * True when [date] falls inside the wider estimate range of a predicted period or fertile
     * window (future days only). Used by the calendar to draw the range around the main estimate.
     */
    fun rangeFlags(prediction: CyclePrediction, date: LocalDate): Pair<Boolean, Boolean> {
        if (!prediction.forecastable) return false to false
        if (PregnantRange.anyContains(prediction.pregnantRanges, date)) return false to false
        val cycleStart = prediction.cycleStart
        val cycleLength = prediction.effectiveCycleLength.toLong()
        val periodLength = prediction.effectivePeriodLength.toLong()
        val earliest = prediction.cycleLengthEarliest.toLong()
        val latest = prediction.cycleLengthLatest.toLong()
        var base = cycleStart
        var periodFlag = false
        var fertileFlag = false
        for (k in 0 until FORECAST_CYCLES) {
            if (base.isAfter(date)) break
            val periodEarliest = base.plusDays(earliest)
            val periodLatest = base.plusDays(latest).plusDays(periodLength - 1)
            val periodRange = !date.isBefore(periodEarliest) && !date.isAfter(periodLatest)
            val ovEarliest = base.plusDays(earliest - OVULATION_WINDOW_EARLIEST_BEFORE_PERIOD)
            val ovLatest = base.plusDays(latest - OVULATION_WINDOW_LATEST_BEFORE_PERIOD)
            val fertileRange = !date.isBefore(ovEarliest.minusDays(FERTILE_DAYS_BEFORE_OVULATION.toLong())) &&
                !date.isAfter(ovLatest)
            // Ranges from neighbouring cycles can overlap on one date, so keep both flags.
            if (periodRange) periodFlag = true
            if (fertileRange) fertileFlag = true
            base = base.plusDays(cycleLength)
        }
        return periodFlag to fertileFlag
    }

    private fun CyclePrediction.lutealPhase(): Int =
        ChronoUnit.DAYS.between(ovulation, nextPeriodStart).toInt()

    private fun average(values: List<Int>): Int =
        (values.sum().toDouble() / values.size).roundToInt()
}
