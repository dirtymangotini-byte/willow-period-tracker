package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** One plain-English insight card about the cycle history. [hasEnough] is false when there is too little history. */
data class InsightCard(
    val id: String,
    val title: String,
    val body: String,
    /** Plain statement of how many cycles the card is based on. */
    val basis: String,
    val hasEnough: Boolean
)

/**
 * Builds cycle-level insight cards from the logged history: average and range, shortest and
 * longest, variability, trend over the last 6 and 12 cycles, period length trend,
 * symptom-to-phase patterns and how often the period arrived outside the predicted range.
 * Pure Kotlin. Every card says how many cycles it is based on, or says plainly that there is
 * not enough history yet.
 */
object CycleInsightEngine {

    const val MIN_TREND_CYCLES = 4
    const val MIN_TREND_12_CYCLES = 8
    const val MIN_SYMPTOM_DAYS = 3

    // Canonical keys for the parts of the cycle. Shown to the user through [phaseLabel].
    const val PHASE_PERIOD = "on your period"
    const val PHASE_BEFORE = "in the days before your period"
    const val PHASE_OVULATION = "around ovulation"
    const val PHASE_MIDDLE = "in the middle of your cycle"

    fun cycleWord(count: Int): String = AppStrings.plural(R.plurals.insight_cycle_word, count, count)

    private fun trendKey(lengths: List<Int>): String {
        if (lengths.size < MIN_TREND_CYCLES) return "not_enough"
        val half = lengths.size / 2
        val first = lengths.take(half).average()
        val second = lengths.takeLast(half).average()
        val diff = second - first
        return when {
            diff <= -2.0 -> "shorter"
            diff >= 2.0 -> "longer"
            else -> "steady"
        }
    }

    private fun trendKeyWord(key: String): String = when (key) {
        "not_enough" -> AppStrings.get(R.string.insight_trend_not_enough)
        "shorter" -> AppStrings.get(R.string.insight_trend_shorter)
        "longer" -> AppStrings.get(R.string.insight_trend_longer)
        else -> AppStrings.get(R.string.insight_trend_steady)
    }

    /** Direction of a series of numbers: getting shorter, getting longer or steady. */
    fun trendWord(lengths: List<Int>): String = trendKeyWord(trendKey(lengths))

    /** Localized display name for an internal phase key. */
    private fun phaseLabel(key: String): String = when (key) {
        PHASE_PERIOD -> AppStrings.get(R.string.insight_phase_period)
        PHASE_BEFORE -> AppStrings.get(R.string.insight_phase_before)
        PHASE_OVULATION -> AppStrings.get(R.string.insight_phase_ovulation)
        else -> AppStrings.get(R.string.insight_phase_middle)
    }

    /** Localized display name for a canonical symptom stored in a log. */
    private fun displaySymptom(name: String): String = when (name) {
        "Headache" -> AppStrings.get(R.string.insight_symptom_headache)
        "Back pain" -> AppStrings.get(R.string.insight_symptom_back_pain)
        "Breast tenderness" -> AppStrings.get(R.string.insight_symptom_breast_tenderness)
        else -> LogOptions.symptomLabel(name)
    }

    /** Which part of the cycle [date] falls in, or null when the date is outside the logged cycles. */
    fun phaseGroupFor(date: LocalDate, cycles: List<CycleRecord>, fallbackCycleLength: Int, lutealPhase: Int = 14): String? {
        // prediction.cycles is newest first, so sort by start date before looking up the cycle.
        val cycle = cycles.sortedBy { it.start }.lastOrNull { !it.start.isAfter(date) } ?: return null
        val length = cycle.cycleLengthDays ?: fallbackCycleLength
        val index = ChronoUnit.DAYS.between(cycle.start, date).toInt()
        if (index < 0) return null
        return when {
            index < cycle.periodLengthDays -> PHASE_PERIOD
            length - index in 1..5 -> PHASE_BEFORE
            abs(index - (length - lutealPhase)) <= 1 -> PHASE_OVULATION
            else -> PHASE_MIDDLE
        }
    }

    /** Number and list of cycles that arrived outside the predicted range. */
    data class RangeCheck(val checked: Int, val early: Int, val late: Int) {
        val outside: Int get() = early + late
    }

    fun rangeCheck(prediction: CyclePrediction, periodDays: Collection<LocalDate>): RangeCheck {
        // Oldest first, so each cycle is checked against the periods logged before it.
        val cycles = prediction.cycles.sortedBy { it.start }
        var checked = 0
        var early = 0
        var late = 0
        for (i in 1 until cycles.size) {
            val cycle = cycles[i]
            if (cycle.cycleLengthDays == null) continue
            val priorDays = periodDays.filter { it.isBefore(cycle.start) }
            if (priorDays.isEmpty()) continue
            val priorStart = cycles.take(i).first().start
            val priorProfile = CycleProfile(
                lastPeriodStart = priorStart,
                averageCycleLength = prediction.effectiveCycleLength,
                periodLength = prediction.effectivePeriodLength,
                lutealPhase = 14,
                learnFromHistory = true
            )
            val prior = CyclePredictor.predict(priorProfile, priorDays, cycle.start)
            checked++
            when {
                cycle.start.isBefore(prior.nextPeriodEarliest) -> early++
                cycle.start.isAfter(prior.nextPeriodLatest) -> late++
            }
        }
        return RangeCheck(checked, early, late)
    }

    /** Blank line between cards is not used. Each card is short and self-contained. */
    fun build(
        prediction: CyclePrediction,
        logs: List<DayLog>,
        hideGendered: Boolean = false
    ): List<InsightCard> {
        // prediction.cycles is newest first. Every card works oldest first.
        val cycles = prediction.cycles.sortedBy { it.start }
        val complete = cycles.filter { it.cycleLengthDays != null }
        val lengths = complete.map { it.cycleLengthDays!! }
        val cards = mutableListOf<InsightCard>()

        // 1. Average and range, shortest and longest.
        if (complete.size >= 2) {
            val shortest = complete.minByOrNull { it.cycleLengthDays!! }!!
            val longest = complete.maxByOrNull { it.cycleLengthDays!! }!!
            val avg = lengths.average()
            cards += InsightCard(
                id = "average",
                title = AppStrings.get(R.string.insight_avg_title, oneDecimal(avg)),
                body = AppStrings.get(
                    R.string.insight_avg_body,
                    shortest.cycleLengthDays!!,
                    longest.cycleLengthDays!!,
                    DateMath.formatFull(shortest.start),
                    DateMath.formatFull(longest.start)
                ),
                basis = AppStrings.get(R.string.insight_basis_based_on, cycleWord(complete.size)),
                hasEnough = true
            )
        } else {
            cards += InsightCard(
                id = "average",
                title = AppStrings.get(R.string.insight_not_enough_title),
                body = AppStrings.get(R.string.insight_avg_not_enough_body, prediction.effectiveCycleLength),
                basis = AppStrings.get(R.string.insight_basis_based_on, cycleWord(complete.size)),
                hasEnough = false
            )
        }

        // 2. Variability.
        if (lengths.size >= 2) {
            val variation = lengths.max() - lengths.min()
            val word = when {
                variation <= 2 -> AppStrings.get(R.string.insight_var_very_steady)
                variation <= 4 -> AppStrings.get(R.string.insight_var_fairly_steady)
                variation <= 7 -> AppStrings.get(R.string.insight_var_changeable)
                else -> AppStrings.get(R.string.insight_var_quite_variable)
            }
            cards += InsightCard(
                id = "variation",
                title = AppStrings.get(R.string.insight_var_title, word),
                body = AppStrings.plural(R.plurals.insight_var_body, variation, variation),
                basis = AppStrings.get(R.string.insight_basis_based_on, cycleWord(lengths.size)),
                hasEnough = true
            )
        } else {
            cards += InsightCard(
                id = "variation",
                title = AppStrings.get(R.string.insight_not_enough_title),
                body = AppStrings.get(R.string.insight_var_not_enough_body),
                basis = AppStrings.get(R.string.insight_basis_based_on, cycleWord(lengths.size)),
                hasEnough = false
            )
        }

        // 3. Trend over the last 6 cycles.
        cards += trendCard(
            id = "trend6",
            title = AppStrings.get(R.string.insight_trend_title6),
            lengths = lengths.takeLast(6),
            needed = MIN_TREND_CYCLES,
            have = lengths.size,
            periodLength = false
        )

        // 4. Trend over the last 12 cycles.
        cards += trendCard(
            id = "trend12",
            title = AppStrings.get(R.string.insight_trend_title12),
            lengths = lengths.takeLast(12),
            needed = MIN_TREND_12_CYCLES,
            have = lengths.size,
            periodLength = false
        )

        // 5. Period length trend.
        val periodLengths = complete.map { it.periodLengthDays }
        cards += trendCard(
            id = "periodTrend",
            title = AppStrings.get(R.string.insight_period_trend_title),
            lengths = periodLengths.takeLast(6),
            needed = MIN_TREND_CYCLES,
            have = periodLengths.size,
            periodLength = true
        )

        // 6. Symptom-to-phase patterns.
        cards += symptomCard(prediction, logs)

        // 7. How often the period arrived outside the predicted range.
        val check = rangeCheck(prediction, logs.filter { it.isPeriodDay }.map { it.date })
        cards += if (check.checked >= 1) {
            val detail = buildString {
                if (check.early > 0) append(AppStrings.get(R.string.insight_range_early, check.early))
                if (check.early > 0 && check.late > 0) append(", ")
                if (check.late > 0) append(AppStrings.get(R.string.insight_range_late, check.late))
            }
            InsightCard(
                id = "range",
                title = AppStrings.plural(R.plurals.insight_range_title, check.checked, check.outside, check.checked),
                body = if (check.outside == 0) {
                    AppStrings.get(R.string.insight_range_body_all_inside)
                } else {
                    AppStrings.get(R.string.insight_range_body_outside, detail)
                },
                basis = AppStrings.get(R.string.insight_range_basis, cycleWord(check.checked)),
                hasEnough = true
            )
        } else {
            InsightCard(
                id = "range",
                title = AppStrings.get(R.string.insight_not_enough_title),
                body = AppStrings.get(R.string.insight_range_not_enough_body),
                basis = AppStrings.get(R.string.insight_basis_based_on, cycleWord(check.checked)),
                hasEnough = false
            )
        }

        return cards
    }

    private fun oneDecimal(value: Double): String = DateMath.formatOneDecimal(value)

    private fun trendCard(
        id: String,
        title: String,
        lengths: List<Int>,
        needed: Int,
        have: Int,
        periodLength: Boolean
    ): InsightCard {
        if (lengths.size < needed) {
            val minLabel = AppStrings.plural(R.plurals.insight_complete_cycles, needed, needed)
            return InsightCard(
                id = id,
                title = AppStrings.get(R.string.insight_trend_title_not_enough, title),
                body = AppStrings.get(R.string.insight_trend_not_enough_body, minLabel, cycleWord(have)),
                basis = AppStrings.get(R.string.insight_basis_based_on, cycleWord(have)),
                hasEnough = false
            )
        }
        val key = trendKey(lengths)
        val word = trendKeyWord(key)
        val first = lengths.take(lengths.size / 2).average()
        val last = lengths.takeLast(lengths.size / 2).average()
        val unit = AppStrings.get(R.string.insight_unit_days)
        val body = if (key == "steady") {
            if (periodLength) {
                AppStrings.get(R.string.insight_trend_steady_period, oneDecimal(lengths.average()))
            } else {
                AppStrings.get(R.string.insight_trend_steady_cycle, oneDecimal(lengths.average()), unit)
            }
        } else {
            AppStrings.get(
                R.string.insight_trend_body,
                word,
                oneDecimal(first),
                unit,
                oneDecimal(last),
                unit
            )
        }
        return InsightCard(
            id = id,
            title = AppStrings.get(R.string.insight_trend_title_with_word, title, word),
            body = body,
            basis = AppStrings.get(R.string.insight_basis_last_cycles, cycleWord(lengths.size)),
            hasEnough = true
        )
    }

    private fun symptomCard(prediction: CyclePrediction, logs: List<DayLog>): InsightCard {
        val cycles = prediction.cycles
        val classified = logs.mapNotNull { log ->
            val group = phaseGroupFor(log.date, cycles, prediction.effectiveCycleLength) ?: return@mapNotNull null
            val names = mutableSetOf<String>()
            names += log.symptoms
            if (log.headache != null) names += "Headache"
            if (log.backPain != null) names += "Back pain"
            if (log.breastTenderness != null) names += "Breast tenderness"
            log to names
        }.filter { it.second.isNotEmpty() }

        if (classified.isEmpty()) {
            return InsightCard(
                id = "symptoms",
                title = AppStrings.get(R.string.insight_no_symptom_patterns_title),
                body = AppStrings.get(R.string.insight_no_symptom_patterns_body),
                basis = AppStrings.get(R.string.insight_basis_zero_symptom_days),
                hasEnough = false
            )
        }

        val totals = mutableMapOf<String, Int>()
        val byPhase = mutableMapOf<String, MutableMap<String, Int>>()
        for ((log, names) in classified) {
            val group = phaseGroupFor(log.date, cycles, prediction.effectiveCycleLength) ?: PHASE_MIDDLE
            for (name in names) {
                totals[name] = (totals[name] ?: 0) + 1
                val map = byPhase.getOrPut(name) { mutableMapOf() }
                map[group] = (map[group] ?: 0) + 1
            }
        }

        val patterns = mutableListOf<Pair<String, Int>>()
        for ((name, total) in totals) {
            if (total < MIN_SYMPTOM_DAYS) continue
            val phases = byPhase[name] ?: continue
            val top = phases.maxByOrNull { it.value } ?: continue
            if (top.value * 2 > total) {
                patterns += AppStrings.get(
                    R.string.insight_symptom_pattern,
                    displaySymptom(name),
                    phaseLabel(top.key),
                    top.value,
                    total
                ) to top.value
            }
        }

        if (patterns.isEmpty()) {
            return InsightCard(
                id = "symptoms",
                title = AppStrings.get(R.string.insight_no_clear_pattern_title),
                body = AppStrings.get(R.string.insight_no_clear_pattern_body),
                basis = AppStrings.plural(R.plurals.insight_basis_symptom_simple, classified.size, classified.size),
                hasEnough = false
            )
        }

        val sentence = patterns.sortedByDescending { it.second }.take(3).joinToString(" ") { it.first }
        return InsightCard(
            id = "symptoms",
            title = AppStrings.get(R.string.insight_symptoms_title),
            body = sentence,
            basis = AppStrings.plural(R.plurals.insight_basis_symptom_days, classified.size, classified.size),
            hasEnough = true
        )
    }
}
