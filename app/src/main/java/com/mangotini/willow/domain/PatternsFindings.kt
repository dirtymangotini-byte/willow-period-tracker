package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/** One number behind a finding, for example "27.5 days" + "earlier cycles". */
data class FindingNumber(val value: String, val label: String)

/**
 * A specific finding from the logged data. [title] says what was found, [meaning] is a plain
 * sentence about what it means, [numbers] are the figures behind it, and [basis] says how
 * many cycles or logged days it rests on. [score] orders findings, strongest and most useful first.
 */
data class PatternFinding(
    val id: String,
    val label: String,
    val title: String,
    val meaning: String,
    val numbers: List<FindingNumber>,
    val basis: String,
    val strength: Double,
    val usefulness: Double,
    /** Confidence label: early, developing or established. */
    val confidence: PatternConfidence = PatternConfidence.EARLY,
    /** Plain "why this appeared" line with the counts behind the finding. */
    val why: String = ""
) {
    val score: Double get() = strength * 0.65 + usefulness * 0.35
}

/** A finding Willow cannot show yet because there is too little data. [text] says how much is needed. */
data class PatternNeed(val id: String, val text: String)

data class PatternsReport(
    val findings: List<PatternFinding>,
    val needs: List<PatternNeed>,
    /** Symptoms by phase table with denominators, from complete check-ins only. */
    val phaseTable: SymptomsPhaseTable = SymptomsPhaseTable.EMPTY,
    /** Number of complete check-in days counted in pattern analysis. */
    val completeDays: Int = 0,
    /** Logged days that are partial and excluded from pattern analysis. */
    val partialDays: Int = 0
)

/**
 * Builds the Patterns findings from real logged days and cycle history only. No link is ever
 * invented: every finding is a counted comparison with an honest minimum bar. Below the bar the
 * engine emits a [PatternNeed] that says what is missing and how much the user has.
 * Pure Kotlin, so every rule can be unit tested.
 */
object PatternsFindings {

    private const val MIN_TREND_CYCLES = 4
    private const val LUTEAL_DAYS = 14
    private const val MIN_PRE_MID = 1.5
    private const val MIN_PERIOD_TREND = 1.0
    private const val MIN_HEAVY_CYCLES = 3
    private const val MIN_CLUSTER_DAYS = 3
    private const val MIN_CLUSTER_CYCLES = 2
    private const val MIN_CLUSTER_SHARE = 0.6
    private const val MIN_SPOTTING_CYCLES = 2
    private const val MIN_SPOTTING_DIFF = 2.0
    private const val MIN_LONG_SHORT_CYCLES = 4
    private const val MIN_SLEEP_PERIOD = 3
    private const val MIN_SLEEP_OTHER = 5
    private const val MIN_SLEEP_DIFF = 0.5
    private const val MIN_WATER_PERIOD = 3
    private const val MIN_WATER_OTHER = 5
    private const val MIN_WATER_DIFF = 200.0
    private const val MIN_TEMP_EACH = 3
    private const val MIN_TEMP_DIFF = 0.15
    private const val LOGGING_WINDOW_DAYS = 56
    private const val MIN_LOGGING_DAYS = 8
    private const val MIN_LOGGING_GAP = 0.4

    private data class Classified(
        val log: DayLog,
        val cycleStart: LocalDate,
        val index: Int,
        val cycleLength: Int,
        val periodLength: Int,
        val group: String
    )

    fun build(prediction: CyclePrediction, logs: List<DayLog>): PatternsReport {
        // Only complete check-ins count in pattern analysis. Partial days are never treated as
        // symptom-free; they are simply left out and counted for the note on the screen.
        val completeLogs = logs.filter { it.completeCheckIn }
        val partialDays = logs.count { !it.completeCheckIn && it.hasAnything }
        // prediction.cycles is newest first. Every rule works oldest first.
        val cycles = prediction.cycles.sortedBy { it.start }
        val complete = cycles.filter { it.cycleLengthDays != null }
        val fallbackLength = prediction.effectiveCycleLength
        val classified = classify(completeLogs, cycles, fallbackLength)
        val findings = mutableListOf<PatternFinding>()
        val needs = mutableListOf<PatternNeed>()

        cycleDrift(complete, findings, needs)
        periodDrift(complete, findings, needs)
        heavyTiming(cycles, fallbackLength, completeLogs, findings, needs)
        symptomClusters(classified, findings, needs)
        moodClusters(classified, findings, needs)
        spottingBeforeShortCycles(complete, completeLogs, findings, needs)
        symptomLongVsShortCycles(complete, completeLogs, findings, needs)
        sleepOnPeriodDays(classified, findings, needs)
        waterOnPeriodDays(classified, findings, needs)
        temperatureAfterOvulation(classified, findings, needs)
        loggingLapses(prediction.today, completeLogs, findings, needs)

        // Evidence-backed symptom patterns: phase association, cycle-day clusters, co-occurrence.
        val evidence = PatternsEvidence.build(prediction, completeLogs, partialDays)
        findings += evidence.findings
        needs += PatternNeed(
            "complete_checkins",
            AppStrings.get(R.string.patterns_need_complete, completeLogs.size, partialDays)
        )

        // Every finding gets a confidence label and a plain "why this appeared" line.
        val enriched = findings.map { finding ->
            if (finding.why.isNotBlank()) finding else finding.copy(
                confidence = confidenceFor(finding),
                why = AppStrings.get(R.string.patterns_why_generic, finding.basis)
            )
        }
        val sorted = enriched.sortedWith(
            compareByDescending<PatternFinding> { it.score }.thenBy { it.id }
        )
        return PatternsReport(
            findings = sorted,
            needs = needs,
            phaseTable = evidence.table,
            completeDays = completeLogs.size,
            partialDays = partialDays
        )
    }

    /** Confidence for older findings that do not set their own: more data and a stronger score mean more trust. */
    private fun confidenceFor(finding: PatternFinding): PatternConfidence = when {
        finding.strength >= 0.75 && finding.usefulness >= 0.8 -> PatternConfidence.ESTABLISHED
        finding.strength >= 0.45 -> PatternConfidence.DEVELOPING
        else -> PatternConfidence.EARLY
    }

    // ------------------------------------------------------------------ helpers

    private fun oneDec(value: Double): String = DateMath.formatOneDecimal(value)

    private fun twoDec(value: Double): String = String.format(java.util.Locale.US, "%.2f", value)

    private fun days(value: Double): String = "${oneDec(value)} ${AppStrings.get(R.string.insight_unit_days)}"

    private fun signedDays(value: Double): String {
        val sign = if (value >= 0) "+" else "-"
        return "$sign${oneDec(abs(value))} ${AppStrings.get(R.string.insight_unit_days)}"
    }

    private fun cycleBasis(count: Int): String =
        AppStrings.get(R.string.insight_basis_based_on, CycleInsightEngine.cycleWord(count))

    private fun daysBasis(days: Int): String = AppStrings.get(R.string.patterns_basis_days, days)

    private fun daysCyclesBasis(days: Int, cycles: Int): String =
        AppStrings.get(R.string.patterns_basis_days_cycles, days, cycles)

    private fun phaseLabel(group: String): String = when (group) {
        CycleInsightEngine.PHASE_PERIOD -> AppStrings.get(R.string.insight_phase_period)
        CycleInsightEngine.PHASE_BEFORE -> AppStrings.get(R.string.insight_phase_before)
        CycleInsightEngine.PHASE_OVULATION -> AppStrings.get(R.string.insight_phase_ovulation)
        else -> AppStrings.get(R.string.insight_phase_middle)
    }

    private fun displaySymptom(name: String): String = when (name) {
        "Headache" -> AppStrings.get(R.string.insight_symptom_headache)
        "Back pain" -> AppStrings.get(R.string.insight_symptom_back_pain)
        "Breast tenderness" -> AppStrings.get(R.string.insight_symptom_breast_tenderness)
        else -> LogOptions.symptomLabel(name)
    }

    private fun symptomNames(log: DayLog): Set<String> {
        val names = mutableSetOf<String>()
        names += log.symptoms
        if (log.headache != null) names += "Headache"
        if (log.backPain != null) names += "Back pain"
        if (log.breastTenderness != null) names += "Breast tenderness"
        return names
    }

    /** Places each log inside the cycle it belongs to. Logs outside the known cycles are skipped. */
    private fun classify(logs: List<DayLog>, cycles: List<CycleRecord>, fallbackLength: Int): List<Classified> {
        val result = mutableListOf<Classified>()
        for (log in logs) {
            val cycle = cycles.lastOrNull { !it.start.isAfter(log.date) } ?: continue
            val length = cycle.cycleLengthDays ?: fallbackLength
            val index = ChronoUnit.DAYS.between(cycle.start, log.date).toInt()
            val group = when {
                index < cycle.periodLengthDays -> CycleInsightEngine.PHASE_PERIOD
                length - index in 1..5 -> CycleInsightEngine.PHASE_BEFORE
                abs(index - (length - LUTEAL_DAYS)) <= 1 -> CycleInsightEngine.PHASE_OVULATION
                else -> CycleInsightEngine.PHASE_MIDDLE
            }
            result += Classified(log, cycle.start, index, length, cycle.periodLengthDays, group)
        }
        return result
    }

    // ------------------------------------------------------------------ 1. Cycle length drift

    private fun cycleDrift(complete: List<CycleRecord>, findings: MutableList<PatternFinding>, needs: MutableList<PatternNeed>) {
        if (complete.size < MIN_TREND_CYCLES) {
            needs += PatternNeed(
                "cycle_drift",
                AppStrings.get(R.string.patterns_need_cycle_drift, MIN_TREND_CYCLES, complete.size)
            )
            return
        }
        val lengths = complete.map { it.cycleLengthDays!!.toDouble() }
        val half = lengths.size / 2
        val first = lengths.take(half).average()
        val last = lengths.takeLast(half).average()
        val diff = last - first
        if (abs(diff) < MIN_PRE_MID) return
        val longer = diff > 0
        findings += PatternFinding(
            id = "cycle_drift",
            label = AppStrings.get(R.string.patterns_cycle_label),
            title = AppStrings.get(if (longer) R.string.patterns_cycle_long_title else R.string.patterns_cycle_short_title),
            meaning = AppStrings.get(
                if (longer) R.string.patterns_cycle_long_meaning else R.string.patterns_cycle_short_meaning,
                oneDec(abs(diff))
            ),
            numbers = listOf(
                FindingNumber(days(first), AppStrings.get(R.string.patterns_num_earlier)),
                FindingNumber(days(last), AppStrings.get(R.string.patterns_num_recent)),
                FindingNumber(signedDays(diff), AppStrings.get(R.string.patterns_num_change)),
                FindingNumber(complete.size.toString(), AppStrings.get(R.string.patterns_num_cycles))
            ),
            basis = cycleBasis(complete.size),
            strength = (abs(diff) / 6.0).coerceIn(0.0, 1.0),
            usefulness = 1.0
        )
    }

    // ------------------------------------------------------------------ 2. Period length drift

    private fun periodDrift(complete: List<CycleRecord>, findings: MutableList<PatternFinding>, needs: MutableList<PatternNeed>) {
        if (complete.size < MIN_TREND_CYCLES) {
            needs += PatternNeed(
                "period_drift",
                AppStrings.get(R.string.patterns_need_period_drift, MIN_TREND_CYCLES, complete.size)
            )
            return
        }
        val lengths = complete.map { it.periodLengthDays.toDouble() }
        val half = lengths.size / 2
        val first = lengths.take(half).average()
        val last = lengths.takeLast(half).average()
        val diff = last - first
        if (abs(diff) < MIN_PERIOD_TREND) return
        val longer = diff > 0
        findings += PatternFinding(
            id = "period_drift",
            label = AppStrings.get(R.string.patterns_period_label),
            title = AppStrings.get(if (longer) R.string.patterns_period_long_title else R.string.patterns_period_short_title),
            meaning = AppStrings.get(
                if (longer) R.string.patterns_period_long_meaning else R.string.patterns_period_short_meaning,
                oneDec(abs(diff))
            ),
            numbers = listOf(
                FindingNumber(days(first), AppStrings.get(R.string.patterns_num_earlier)),
                FindingNumber(days(last), AppStrings.get(R.string.patterns_num_recent)),
                FindingNumber(signedDays(diff), AppStrings.get(R.string.patterns_num_change)),
                FindingNumber(complete.size.toString(), AppStrings.get(R.string.patterns_num_cycles))
            ),
            basis = cycleBasis(complete.size),
            strength = (abs(diff) / 3.0).coerceIn(0.0, 1.0),
            usefulness = 0.8
        )
    }

    // ------------------------------------------------------------------ 3. Heavy flow timing

    private fun heavyTiming(
        cycles: List<CycleRecord>,
        fallbackLength: Int,
        logs: List<DayLog>,
        findings: MutableList<PatternFinding>,
        needs: MutableList<PatternNeed>
    ) {
        val heavyByDate = logs.filter { it.flow == FlowLevel.HEAVY }.associateBy { it.date }
        val firstHeavyDays = mutableListOf<Int>()
        for (cycle in cycles) {
            val length = cycle.cycleLengthDays ?: fallbackLength
            val end = cycle.start.plusDays((length - 1).toLong())
            val first = heavyByDate.keys
                .filter { !it.isBefore(cycle.start) && !it.isAfter(end) }
                .minOrNull() ?: continue
            firstHeavyDays += ChronoUnit.DAYS.between(cycle.start, first).toInt()
        }
        if (firstHeavyDays.size < MIN_HEAVY_CYCLES) {
            needs += PatternNeed(
                "heavy_timing",
                AppStrings.get(R.string.patterns_need_flow, MIN_HEAVY_CYCLES, firstHeavyDays.size)
            )
            return
        }
        val counts = firstHeavyDays.groupingBy { it }.eachCount()
        val top = counts.entries.sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key }).first()
        val share = top.value.toDouble() / firstHeavyDays.size
        if (share < MIN_CLUSTER_SHARE) return
        val pct = (share * 100).roundToInt()
        findings += PatternFinding(
            id = "heavy_timing",
            label = AppStrings.get(R.string.patterns_flow_label),
            title = AppStrings.get(R.string.patterns_flow_title, top.key + 1),
            meaning = AppStrings.get(R.string.patterns_flow_meaning),
            numbers = listOf(
                FindingNumber("${top.key + 1}", AppStrings.get(R.string.patterns_num_most_common_day)),
                FindingNumber("${top.value} / ${firstHeavyDays.size}", AppStrings.get(R.string.patterns_num_heavy_cycles)),
                FindingNumber("$pct%", AppStrings.get(R.string.patterns_num_same_day)),
                FindingNumber(firstHeavyDays.size.toString(), AppStrings.get(R.string.patterns_num_cycles))
            ),
            basis = cycleBasis(firstHeavyDays.size),
            strength = share.coerceIn(0.0, 1.0),
            usefulness = 0.9
        )
    }

    // ------------------------------------------------------------------ 4 and 5. Symptom and mood clusters

    private fun symptomClusters(
        classified: List<Classified>,
        findings: MutableList<PatternFinding>,
        needs: MutableList<PatternNeed>
    ) {
        val byName = linkedMapOf<String, MutableList<Classified>>()
        for (c in classified) {
            for (name in symptomNames(c.log)) {
                byName.getOrPut(name) { mutableListOf() } += c
            }
        }
        var bestDays = 0
        var bestCycles = 0
        var emitted = 0
        val ordered = byName.entries.sortedWith(
            compareByDescending<Map.Entry<String, MutableList<Classified>>> { it.value.size }.thenBy { it.key }
        )
        for ((name, entries) in ordered) {
            val distinctCycles = entries.map { it.cycleStart }.distinct().size
            if (entries.size > bestDays) {
                bestDays = entries.size
                bestCycles = distinctCycles
            }
        }
        for ((name, entries) in ordered) {
            if (emitted >= 3) break
            val total = entries.size
            val distinctCycles = entries.map { it.cycleStart }.distinct().size
            if (total < MIN_CLUSTER_DAYS || distinctCycles < MIN_CLUSTER_CYCLES) continue
            val phaseCounts = entries
                .filter { it.group == CycleInsightEngine.PHASE_PERIOD || it.group == CycleInsightEngine.PHASE_BEFORE || it.group == CycleInsightEngine.PHASE_OVULATION }
                .groupingBy { it.group }.eachCount()
            val top = phaseCounts.entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .firstOrNull() ?: continue
            val share = top.value.toDouble() / total
            if (share < MIN_CLUSTER_SHARE) continue
            val pct = (share * 100).roundToInt()
            findings += PatternFinding(
                id = "symptom_$name",
                label = AppStrings.get(R.string.patterns_symptom_label),
                title = AppStrings.get(R.string.patterns_cluster_title, displaySymptom(name), phaseLabel(top.key)),
                meaning = AppStrings.get(R.string.patterns_cluster_meaning),
                numbers = listOf(
                    FindingNumber("${top.value} / $total", AppStrings.get(R.string.patterns_num_logged_days)),
                    FindingNumber("$pct%", AppStrings.get(R.string.patterns_num_in_phase)),
                    FindingNumber(distinctCycles.toString(), AppStrings.get(R.string.patterns_num_cycles))
                ),
                basis = daysCyclesBasis(total, distinctCycles),
                strength = share.coerceIn(0.0, 1.0),
                usefulness = 0.95
            )
            emitted++
        }
        if (emitted == 0) {
            needs += PatternNeed(
                "symptom_cluster",
                AppStrings.get(R.string.patterns_need_symptom, MIN_CLUSTER_DAYS, MIN_CLUSTER_CYCLES, bestDays, bestCycles)
            )
        }
    }

    private fun moodClusters(
        classified: List<Classified>,
        findings: MutableList<PatternFinding>,
        needs: MutableList<PatternNeed>
    ) {
        val byName = linkedMapOf<String, MutableList<Classified>>()
        for (c in classified) {
            for (mood in c.log.moods) {
                if (mood.isBlank()) continue
                byName.getOrPut(mood) { mutableListOf() } += c
            }
        }
        var bestDays = 0
        var bestCycles = 0
        val ordered = byName.entries.sortedWith(
            compareByDescending<Map.Entry<String, MutableList<Classified>>> { it.value.size }.thenBy { it.key }
        )
        for ((_, entries) in ordered) {
            val distinctCycles = entries.map { it.cycleStart }.distinct().size
            if (entries.size > bestDays) {
                bestDays = entries.size
                bestCycles = distinctCycles
            }
        }
        var emitted = 0
        for ((name, entries) in ordered) {
            if (emitted >= 2) break
            val total = entries.size
            val distinctCycles = entries.map { it.cycleStart }.distinct().size
            if (total < MIN_CLUSTER_DAYS || distinctCycles < MIN_CLUSTER_CYCLES) continue
            val phaseCounts = entries
                .filter { it.group == CycleInsightEngine.PHASE_PERIOD || it.group == CycleInsightEngine.PHASE_BEFORE || it.group == CycleInsightEngine.PHASE_OVULATION }
                .groupingBy { it.group }.eachCount()
            val top = phaseCounts.entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .firstOrNull() ?: continue
            val share = top.value.toDouble() / total
            if (share < MIN_CLUSTER_SHARE) continue
            val pct = (share * 100).roundToInt()
            findings += PatternFinding(
                id = "mood_$name",
                label = AppStrings.get(R.string.patterns_mood_label),
                title = AppStrings.get(R.string.patterns_cluster_title, LogOptions.moodLabel(name), phaseLabel(top.key)),
                meaning = AppStrings.get(R.string.patterns_cluster_meaning),
                numbers = listOf(
                    FindingNumber("${top.value} / $total", AppStrings.get(R.string.patterns_num_logged_days)),
                    FindingNumber("$pct%", AppStrings.get(R.string.patterns_num_in_phase)),
                    FindingNumber(distinctCycles.toString(), AppStrings.get(R.string.patterns_num_cycles))
                ),
                basis = daysCyclesBasis(total, distinctCycles),
                strength = share.coerceIn(0.0, 1.0),
                usefulness = 0.85
            )
            emitted++
        }
        if (emitted == 0) {
            needs += PatternNeed(
                "mood_cluster",
                AppStrings.get(R.string.patterns_need_mood, MIN_CLUSTER_DAYS, MIN_CLUSTER_CYCLES, bestDays, bestCycles)
            )
        }
    }

    // ------------------------------------------------------------------ 6. Spotting before shorter cycles

    private fun spottingBeforeShortCycles(
        complete: List<CycleRecord>,
        logs: List<DayLog>,
        findings: MutableList<PatternFinding>,
        needs: MutableList<PatternNeed>
    ) {
        val spottingDates = logs.filter { it.flow == FlowLevel.SPOTTING }.map { it.date }
        val withSpotting = mutableListOf<Int>()
        val withoutSpotting = mutableListOf<Int>()
        for (cycle in complete) {
            val length = cycle.cycleLengthDays ?: continue
            val hasPrePeriodSpotting = spottingDates.any { date ->
                if (date.isBefore(cycle.start)) return@any false
                val index = ChronoUnit.DAYS.between(cycle.start, date).toInt()
                if (index < cycle.periodLengthDays) return@any false
                val offset = length - 1 - index
                offset in 0..2
            }
            if (hasPrePeriodSpotting) withSpotting += length else withoutSpotting += length
        }
        if (withSpotting.size < MIN_SPOTTING_CYCLES || withoutSpotting.size < MIN_SPOTTING_CYCLES) {
            needs += PatternNeed(
                "spotting",
                AppStrings.get(
                    R.string.patterns_need_spotting,
                    MIN_SPOTTING_CYCLES,
                    MIN_SPOTTING_CYCLES,
                    withSpotting.size,
                    withoutSpotting.size
                )
            )
            return
        }
        val spotAvg = withSpotting.average()
        val otherAvg = withoutSpotting.average()
        val diff = otherAvg - spotAvg
        if (diff < MIN_SPOTTING_DIFF) return
        findings += PatternFinding(
            id = "spotting",
            label = AppStrings.get(R.string.patterns_spotting_label),
            title = AppStrings.get(R.string.patterns_spotting_title),
            meaning = AppStrings.get(R.string.patterns_spotting_meaning),
            numbers = listOf(
                FindingNumber(days(spotAvg), AppStrings.get(R.string.patterns_num_with_spotting)),
                FindingNumber(days(otherAvg), AppStrings.get(R.string.patterns_num_other_cycles)),
                FindingNumber(days(diff), AppStrings.get(R.string.patterns_num_difference)),
                FindingNumber(withSpotting.size.toString(), AppStrings.get(R.string.patterns_num_cycles))
            ),
            basis = cycleBasis(withSpotting.size + withoutSpotting.size),
            strength = (diff / 6.0).coerceIn(0.0, 1.0),
            usefulness = 0.8
        )
    }

    // ------------------------------------------------------------------ 7. Symptom in long versus short cycles

    private fun symptomLongVsShortCycles(
        complete: List<CycleRecord>,
        logs: List<DayLog>,
        findings: MutableList<PatternFinding>,
        needs: MutableList<PatternNeed>
    ) {
        if (complete.size < MIN_LONG_SHORT_CYCLES) {
            needs += PatternNeed(
                "long_short",
                AppStrings.get(R.string.patterns_need_long_short, MIN_LONG_SHORT_CYCLES, complete.size)
            )
            return
        }
        val sortedLengths = complete.map { it.cycleLengthDays!! }.sorted()
        val mid = sortedLengths.size / 2
        val median = if (sortedLengths.size % 2 == 1) {
            sortedLengths[mid].toDouble()
        } else {
            (sortedLengths[mid - 1] + sortedLengths[mid]) / 2.0
        }
        val longCycles = complete.filter { it.cycleLengthDays!! > median }
        val shortCycles = complete.filter { it.cycleLengthDays!! <= median }
        if (longCycles.size < 2 || shortCycles.size < 2) {
            needs += PatternNeed(
                "long_short",
                AppStrings.get(R.string.patterns_need_long_short, MIN_LONG_SHORT_CYCLES, complete.size)
            )
            return
        }
        fun countsFor(cycles: List<CycleRecord>): Map<String, Int> {
            val counts = mutableMapOf<String, Int>()
            for (log in logs) {
                val cycle = cycles.lastOrNull { c ->
                    !log.date.isBefore(c.start) && (c.endInclusive == null || !log.date.isAfter(c.endInclusive))
                } ?: continue
                for (name in symptomNames(log)) {
                    counts[name] = (counts[name] ?: 0) + 1
                }
            }
            return counts
        }
        val longCounts = countsFor(longCycles)
        val shortCounts = countsFor(shortCycles)
        data class Candidate(val name: String, val longRate: Double, val shortRate: Double, val total: Int, val longCycleCount: Int)
        val candidates = mutableListOf<Candidate>()
        for ((name, longDays) in longCounts) {
            val shortDays = shortCounts[name] ?: 0
            val longRate = longDays.toDouble() / longCycles.size
            val shortRate = shortDays.toDouble() / shortCycles.size
            val longCycleCount = longCycles.count { c ->
                logs.any { log ->
                    symptomNames(log).contains(name) && !log.date.isBefore(c.start) &&
                        (c.endInclusive == null || !log.date.isAfter(c.endInclusive))
                }
            }
            val total = longDays + shortDays
            if (total < 3) continue
            if (longCycleCount < 2) continue
            if (longRate < 0.5) continue
            if (longRate - shortRate < 0.5) continue
            if (longRate < 1.8 * shortRate) continue
            candidates += Candidate(name, longRate, shortRate, total, longCycleCount)
        }
        val best = candidates.sortedWith(
            compareByDescending<Candidate> { it.longRate - it.shortRate }.thenBy { it.name }
        ).firstOrNull() ?: return
        val ratio = if (best.shortRate <= 0.0) {
            best.longRate.toString()
        } else {
            oneDec(best.longRate / best.shortRate)
        }
        findings += PatternFinding(
            id = "long_short_${best.name}",
            label = AppStrings.get(R.string.patterns_long_short_label),
            title = AppStrings.get(R.string.patterns_long_short_title, displaySymptom(best.name)),
            meaning = AppStrings.get(R.string.patterns_long_short_meaning),
            numbers = listOf(
                FindingNumber(oneDec(best.longRate), AppStrings.get(R.string.patterns_num_per_long)),
                FindingNumber(oneDec(best.shortRate), AppStrings.get(R.string.patterns_num_per_short)),
                FindingNumber("$ratio×", AppStrings.get(R.string.patterns_num_more_often)),
                FindingNumber(complete.size.toString(), AppStrings.get(R.string.patterns_num_cycles))
            ),
            basis = cycleBasis(complete.size),
            strength = ((best.longRate - best.shortRate) / 2.0).coerceIn(0.0, 1.0),
            usefulness = 0.85
        )
    }

    // ------------------------------------------------------------------ 8. Sleep on period days

    private fun sleepOnPeriodDays(
        classified: List<Classified>,
        findings: MutableList<PatternFinding>,
        needs: MutableList<PatternNeed>
    ) {
        val periodValues = mutableListOf<Double>()
        val otherValues = mutableListOf<Double>()
        for (c in classified) {
            val value = c.log.sleepHours ?: continue
            if (value !in 0.0..24.0) continue
            if (c.index < c.periodLength) periodValues += value else otherValues += value
        }
        if (periodValues.size < MIN_SLEEP_PERIOD || otherValues.size < MIN_SLEEP_OTHER) {
            needs += PatternNeed(
                "sleep",
                AppStrings.get(
                    R.string.patterns_need_sleep,
                    MIN_SLEEP_PERIOD,
                    MIN_SLEEP_OTHER,
                    periodValues.size,
                    otherValues.size
                )
            )
            return
        }
        val periodAvg = periodValues.average()
        val otherAvg = otherValues.average()
        val diff = periodAvg - otherAvg
        if (abs(diff) < MIN_SLEEP_DIFF) return
        val word = AppStrings.get(if (diff < 0) R.string.patterns_less else R.string.patterns_more)
        findings += PatternFinding(
            id = "sleep_period",
            label = AppStrings.get(R.string.patterns_sleep_finding_label),
            title = AppStrings.get(if (diff < 0) R.string.patterns_sleep_title_less else R.string.patterns_sleep_title_more),
            meaning = AppStrings.get(R.string.patterns_sleep_meaning, oneDec(abs(diff)), word),
            numbers = listOf(
                FindingNumber("${oneDec(periodAvg)} h", AppStrings.get(R.string.patterns_num_period_days)),
                FindingNumber("${oneDec(otherAvg)} h", AppStrings.get(R.string.patterns_num_other_days)),
                FindingNumber("${oneDec(abs(diff))} h", AppStrings.get(R.string.patterns_num_difference)),
                FindingNumber((periodValues.size + otherValues.size).toString(), AppStrings.get(R.string.patterns_num_nights))
            ),
            basis = daysBasis(periodValues.size + otherValues.size),
            strength = (abs(diff) / 2.0).coerceIn(0.0, 1.0),
            usefulness = 0.7
        )
    }

    // ------------------------------------------------------------------ 9. Water on period days

    private fun waterOnPeriodDays(
        classified: List<Classified>,
        findings: MutableList<PatternFinding>,
        needs: MutableList<PatternNeed>
    ) {
        val periodValues = mutableListOf<Double>()
        val otherValues = mutableListOf<Double>()
        for (c in classified) {
            val value = c.log.waterMl ?: continue
            if (value <= 0) continue
            if (c.index < c.periodLength) periodValues += value.toDouble() else otherValues += value.toDouble()
        }
        if (periodValues.size < MIN_WATER_PERIOD || otherValues.size < MIN_WATER_OTHER) {
            needs += PatternNeed(
                "water",
                AppStrings.get(
                    R.string.patterns_need_water,
                    MIN_WATER_PERIOD,
                    MIN_WATER_OTHER,
                    periodValues.size,
                    otherValues.size
                )
            )
            return
        }
        val periodAvg = periodValues.average()
        val otherAvg = otherValues.average()
        val diff = periodAvg - otherAvg
        if (abs(diff) < MIN_WATER_DIFF) return
        val word = AppStrings.get(if (diff < 0) R.string.patterns_less else R.string.patterns_more)
        findings += PatternFinding(
            id = "water_period",
            label = AppStrings.get(R.string.patterns_water_label),
            title = AppStrings.get(if (diff < 0) R.string.patterns_water_title_less else R.string.patterns_water_title_more),
            meaning = AppStrings.get(R.string.patterns_water_meaning, abs(diff).roundToInt(), word),
            numbers = listOf(
                FindingNumber("${periodAvg.roundToInt()} ml", AppStrings.get(R.string.patterns_num_period_days)),
                FindingNumber("${otherAvg.roundToInt()} ml", AppStrings.get(R.string.patterns_num_other_days)),
                FindingNumber("${abs(diff).roundToInt()} ml", AppStrings.get(R.string.patterns_num_difference)),
                FindingNumber((periodValues.size + otherValues.size).toString(), AppStrings.get(R.string.patterns_num_logged_days))
            ),
            basis = daysBasis(periodValues.size + otherValues.size),
            strength = (abs(diff) / 500.0).coerceIn(0.0, 1.0),
            usefulness = 0.6
        )
    }

    // ------------------------------------------------------------------ 10. Temperature after ovulation

    private fun temperatureAfterOvulation(
        classified: List<Classified>,
        findings: MutableList<PatternFinding>,
        needs: MutableList<PatternNeed>
    ) {
        val before = mutableListOf<Double>()
        val after = mutableListOf<Double>()
        for (c in classified) {
            val value = c.log.temperatureC ?: c.log.temperatureEveningC ?: continue
            if (value <= 0.0 || value > 45.0) continue
            if (c.index < c.periodLength) continue
            if (c.index >= c.cycleLength) continue
            if (c.index < c.cycleLength - LUTEAL_DAYS) before += value else after += value
        }
        if (before.size < MIN_TEMP_EACH || after.size < MIN_TEMP_EACH) {
            needs += PatternNeed(
                "temperature",
                AppStrings.get(R.string.patterns_need_temp, MIN_TEMP_EACH, MIN_TEMP_EACH, before.size, after.size)
            )
            return
        }
        val beforeAvg = before.average()
        val afterAvg = after.average()
        val diff = afterAvg - beforeAvg
        if (abs(diff) < MIN_TEMP_DIFF) return
        val word = AppStrings.get(if (diff > 0) R.string.patterns_more else R.string.patterns_less)
        findings += PatternFinding(
            id = "temperature_ovulation",
            label = AppStrings.get(R.string.patterns_temp_label),
            title = AppStrings.get(if (diff > 0) R.string.patterns_temp_title_higher else R.string.patterns_temp_title_lower),
            meaning = AppStrings.get(R.string.patterns_temp_meaning, twoDec(abs(diff)), word),
            numbers = listOf(
                FindingNumber("${twoDec(beforeAvg)} °C", AppStrings.get(R.string.patterns_num_before_ovulation)),
                FindingNumber("${twoDec(afterAvg)} °C", AppStrings.get(R.string.patterns_num_after_ovulation)),
                FindingNumber("${twoDec(abs(diff))} °C", AppStrings.get(R.string.patterns_num_difference)),
                FindingNumber((before.size + after.size).toString(), AppStrings.get(R.string.patterns_num_readings))
            ),
            basis = daysBasis(before.size + after.size),
            strength = (abs(diff) / 0.5).coerceIn(0.0, 1.0),
            usefulness = 0.75
        )
    }

    // ------------------------------------------------------------------ 11. Logging lapses by weekday

    private fun loggingLapses(
        today: LocalDate,
        logs: List<DayLog>,
        findings: MutableList<PatternFinding>,
        needs: MutableList<PatternNeed>
    ) {
        val start = today.minusDays((LOGGING_WINDOW_DAYS - 1).toLong())
        val loggedDates = logs
            .filter { !it.date.isBefore(start) && !it.date.isAfter(today) && it.hasAnything }
            .map { it.date }
            .distinct()
            .toSet()
        if (loggedDates.size < MIN_LOGGING_DAYS) {
            needs += PatternNeed(
                "logging_days",
                AppStrings.get(R.string.patterns_need_logging, MIN_LOGGING_DAYS, loggedDates.size)
            )
            return
        }
        val occurrences = mutableMapOf<DayOfWeek, Int>()
        val logged = mutableMapOf<DayOfWeek, Int>()
        var day = start
        while (!day.isAfter(today)) {
            val dow = day.dayOfWeek
            occurrences[dow] = (occurrences[dow] ?: 0) + 1
            if (day in loggedDates) logged[dow] = (logged[dow] ?: 0) + 1
            day = day.plusDays(1)
        }
        val rates = DayOfWeek.entries.associateWith { dow ->
            val occ = occurrences[dow] ?: 0
            if (occ == 0) 0.0 else (logged[dow] ?: 0).toDouble() / occ
        }
        val bestDay = DayOfWeek.entries.maxByOrNull { rates[it] ?: 0.0 } ?: return
        val worstDay = DayOfWeek.entries.minByOrNull { rates[it] ?: 0.0 } ?: return
        val bestRate = rates[bestDay] ?: 0.0
        val worstRate = rates[worstDay] ?: 0.0
        val gap = bestRate - worstRate
        if (bestRate < 0.6 || worstRate > 0.45 || gap < MIN_LOGGING_GAP) return
        val bestName = DateMath.formatWeekdayFull(bestDay)
        val worstName = DateMath.formatWeekdayFull(worstDay)
        findings += PatternFinding(
            id = "logging_days",
            label = AppStrings.get(R.string.patterns_logging_label),
            title = AppStrings.get(R.string.patterns_logging_title, worstName),
            meaning = AppStrings.get(R.string.patterns_logging_meaning, bestName, worstName),
            numbers = listOf(
                FindingNumber("${(worstRate * 100).roundToInt()}%", AppStrings.get(R.string.patterns_num_least_day)),
                FindingNumber("${(bestRate * 100).roundToInt()}%", AppStrings.get(R.string.patterns_num_best_day)),
                FindingNumber(loggedDates.size.toString(), AppStrings.get(R.string.patterns_num_8_weeks))
            ),
            basis = daysBasis(loggedDates.size),
            strength = gap.coerceIn(0.0, 1.0),
            usefulness = 0.55
        )
    }
}
