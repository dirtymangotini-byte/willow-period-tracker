package com.mangotini.willow.domain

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

    const val PHASE_PERIOD = "on your period"
    const val PHASE_BEFORE = "in the days before your period"
    const val PHASE_OVULATION = "around ovulation"
    const val PHASE_MIDDLE = "in the middle of your cycle"

    fun cycleWord(count: Int): String = if (count == 1) "1 cycle" else "$count cycles"

    /** Direction of a series of numbers: getting shorter, getting longer or steady. */
    fun trendWord(lengths: List<Int>): String {
        if (lengths.size < MIN_TREND_CYCLES) return "not enough data"
        val half = lengths.size / 2
        val first = lengths.take(half).average()
        val second = lengths.takeLast(half).average()
        val diff = second - first
        return when {
            diff <= -2.0 -> "getting shorter"
            diff >= 2.0 -> "getting longer"
            else -> "steady"
        }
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
                title = "Your average cycle is ${oneDecimal(avg)} days",
                body = "Your cycles range from ${shortest.cycleLengthDays} days to ${longest.cycleLengthDays} days. " +
                    "Shortest cycle started ${DateMath.formatFull(shortest.start)}. Longest cycle started ${DateMath.formatFull(longest.start)}.",
                basis = "Based on ${cycleWord(complete.size)}.",
                hasEnough = true
            )
        } else {
            cards += InsightCard(
                id = "average",
                title = "Not enough history yet",
                body = "Willow needs at least 2 complete cycles to show your average and range. " +
                    "Right now predictions use your setting of ${prediction.effectiveCycleLength} days.",
                basis = "Based on ${cycleWord(complete.size)}.",
                hasEnough = false
            )
        }

        // 2. Variability.
        if (lengths.size >= 2) {
            val variation = lengths.max() - lengths.min()
            val word = when {
                variation <= 2 -> "very steady"
                variation <= 4 -> "fairly steady"
                variation <= 7 -> "changeable"
                else -> "quite variable"
            }
            cards += InsightCard(
                id = "variation",
                title = "Your cycles are $word",
                body = "The longest and shortest of your recent cycles differ by $variation ${if (variation == 1) "day" else "days"}.",
                basis = "Based on ${cycleWord(lengths.size)}.",
                hasEnough = true
            )
        } else {
            cards += InsightCard(
                id = "variation",
                title = "Not enough history yet",
                body = "Log 2 complete cycles to see how much your cycle length varies.",
                basis = "Based on ${cycleWord(lengths.size)}.",
                hasEnough = false
            )
        }

        // 3. Trend over the last 6 cycles.
        cards += trendCard(
            id = "trend6",
            title = "Trend over your last 6 cycles",
            lengths = lengths.takeLast(6),
            needed = MIN_TREND_CYCLES,
            have = lengths.size,
            minLabel = "$MIN_TREND_CYCLES complete cycles",
            unit = "days"
        )

        // 4. Trend over the last 12 cycles.
        cards += trendCard(
            id = "trend12",
            title = "Trend over your last 12 cycles",
            lengths = lengths.takeLast(12),
            needed = MIN_TREND_12_CYCLES,
            have = lengths.size,
            minLabel = "$MIN_TREND_12_CYCLES complete cycles",
            unit = "days"
        )

        // 5. Period length trend.
        val periodLengths = complete.map { it.periodLengthDays }
        cards += trendCard(
            id = "periodTrend",
            title = "Period length trend",
            lengths = periodLengths.takeLast(6),
            needed = MIN_TREND_CYCLES,
            have = periodLengths.size,
            minLabel = "$MIN_TREND_CYCLES complete cycles",
            unit = "days",
            steadyText = "Your period length is steady at about ${oneDecimal(periodLengths.takeLast(6).average())} days."
        )

        // 6. Symptom-to-phase patterns.
        cards += symptomCard(prediction, logs)

        // 7. How often the period arrived outside the predicted range.
        val check = rangeCheck(prediction, logs.filter { it.isPeriodDay }.map { it.date })
        cards += if (check.checked >= 1) {
            val detail = buildString {
                if (check.early > 0) append("${check.early} early")
                if (check.early > 0 && check.late > 0) append(", ")
                if (check.late > 0) append("${check.late} late")
            }
            InsightCard(
                id = "range",
                title = "Your period arrived outside the predicted range in ${check.outside} of ${check.checked} ${if (check.checked == 1) "cycle" else "cycles"}",
                body = if (check.outside == 0) {
                    "Every period in this history started inside the estimate range Willow gave at the time."
                } else {
                    "It started outside the range ($detail). A range is an estimate, so an occasional miss is normal. " +
                        "If many cycles fall outside, talk to a GP."
                },
                basis = "Based on ${cycleWord(check.checked)} where a prediction was available.",
                hasEnough = true
            )
        } else {
            InsightCard(
                id = "range",
                title = "Not enough history yet",
                body = "Willow needs at least 2 complete cycles to check whether your period arrives inside the predicted range.",
                basis = "Based on ${cycleWord(check.checked)}.",
                hasEnough = false
            )
        }

        return cards
    }

    private fun oneDecimal(value: Double): String = String.format(java.util.Locale.getDefault(), "%.1f", value)

    private fun trendCard(
        id: String,
        title: String,
        lengths: List<Int>,
        needed: Int,
        have: Int,
        minLabel: String,
        unit: String,
        steadyText: String? = null
    ): InsightCard {
        if (lengths.size < needed) {
            return InsightCard(
                id = id,
                title = "$title: not enough history",
                body = "Willow needs at least $minLabel to say anything. You have ${cycleWord(have)} so far.",
                basis = "Based on ${cycleWord(have)}.",
                hasEnough = false
            )
        }
        val word = trendWord(lengths)
        val first = lengths.take(lengths.size / 2).average()
        val last = lengths.takeLast(lengths.size / 2).average()
        val body = when (word) {
            "steady" -> steadyText ?: "Your cycle length is steady at about ${oneDecimal(lengths.average())} $unit."
            else -> "Your cycle length is $word: about ${oneDecimal(first)} $unit earlier and ${oneDecimal(last)} $unit more recently."
        }
        return InsightCard(
            id = id,
            title = "$title: $word",
            body = body,
            basis = "Based on your last ${cycleWord(lengths.size)}.",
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
                title = "No symptom patterns yet",
                body = "Log symptoms, headaches, back pain or breast tenderness on a few days. Symptoms are matched to the part of your cycle they fell in.",
                basis = "Based on 0 symptom days.",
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
                patterns += "$name was most often logged $top.key ($top.value of $total logged days)." to top.value
            }
        }

        if (patterns.isEmpty()) {
            return InsightCard(
                id = "symptoms",
                title = "No clear symptom pattern yet",
                body = "No single symptom was logged often enough in one part of your cycle to call it a pattern yet. Keep logging, or log on more days.",
                basis = "Based on ${classified.size} ${if (classified.size == 1) "day" else "days"} with a symptom.",
                hasEnough = false
            )
        }

        val sentence = patterns.sortedByDescending { it.second }.take(3).joinToString(" ") { it.first }
        return InsightCard(
            id = "symptoms",
            title = "Symptoms and where they fall in your cycle",
            body = sentence,
            basis = "Based on ${classified.size} ${if (classified.size == 1) "day" else "days"} with a symptom in your logged cycles.",
            hasEnough = true
        )
    }
}
