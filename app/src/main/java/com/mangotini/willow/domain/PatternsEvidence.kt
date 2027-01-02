package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/** How much evidence backs a finding: early, developing or established. */
enum class PatternConfidence(private val labelRes: Int) {
    EARLY(R.string.patterns_confidence_early),
    DEVELOPING(R.string.patterns_confidence_developing),
    ESTABLISHED(R.string.patterns_confidence_established);

    val label: String get() = AppStrings.get(labelRes)
}

/** One row of the symptoms-by-phase table. Counts follow [SymptomsPhaseTable.phaseLabels]. */
data class SymptomPhaseRow(
    val symptom: String,
    val counts: List<Int>,
    val total: Int
)

/**
 * Symptoms by phase table with denominators: [denominators] holds the number of complete
 * check-in days in each phase, so every count can be read against its denominator. Partial
 * days never enter these numbers.
 */
data class SymptomsPhaseTable(
    val phaseLabels: List<String>,
    val denominators: List<Int>,
    val rows: List<SymptomPhaseRow>,
    val completeDays: Int,
    val partialDays: Int
) {
    companion object {
        val EMPTY = SymptomsPhaseTable(emptyList(), emptyList(), emptyList(), 0, 0)
    }
}

data class EvidenceResult(
    val findings: List<PatternFinding>,
    val table: SymptomsPhaseTable
)

/**
 * Evidence-backed symptom patterns, built only from complete check-in days:
 * - phase association: 3 or more occurrences across 2 or more cycles, and a rate at least 35%
 *   above the symptom's overall baseline rate;
 * - cycle-day cluster: interquartile range of 4 days or less across 3 or more cycles;
 * - co-occurrence pair: two symptoms together on at least half the days of the less frequent one,
 *   on 3 or more days across 2 or more cycles.
 * Every finding states its confidence and a plain "why this appeared" line.
 */
object PatternsEvidence {
    const val MIN_PHASE_OCCURRENCES = 3
    const val MIN_PHASE_CYCLES = 2
    const val PHASE_RATE_ABOVE_BASELINE = 1.35
    const val MAX_CLUSTER_IQR = 4.0
    const val MIN_CLUSTER_CYCLES = 3
    const val MIN_COOCCURRENCE_DAYS = 3
    const val MIN_COOCCURRENCE_CYCLES = 2
    const val MIN_COOCCURRENCE_SHARE = 0.5
    const val LUTEAL_DAYS = 14

    private const val PERIOD = "period"
    private const val BEFORE = "before"
    private const val OVULATION = "ovulation"
    private const val MIDDLE = "middle"
    private val BUCKETS = listOf(PERIOD, BEFORE, OVULATION, MIDDLE)

    private data class Day(
        val log: DayLog,
        val cycleStart: LocalDate,
        val index: Int,
        val cycleLength: Int,
        val periodLength: Int,
        val bucket: String
    )

    private fun symptomNames(log: DayLog): Set<String> {
        val names = mutableSetOf<String>()
        names += log.symptoms
        if (log.headache != null) names += "Headache"
        if (log.backPain != null) names += "Back pain"
        if (log.breastTenderness != null) names += "Breast tenderness"
        return names
    }

    private fun displaySymptom(name: String): String = when (name) {
        "Headache" -> AppStrings.get(R.string.insight_symptom_headache)
        "Back pain" -> AppStrings.get(R.string.insight_symptom_back_pain)
        "Breast tenderness" -> AppStrings.get(R.string.insight_symptom_breast_tenderness)
        else -> LogOptions.symptomLabel(name)
    }

    private fun bucketLabel(bucket: String): String = when (bucket) {
        PERIOD -> AppStrings.get(R.string.insight_phase_period)
        BEFORE -> AppStrings.get(R.string.insight_phase_before)
        OVULATION -> AppStrings.get(R.string.insight_phase_ovulation)
        else -> AppStrings.get(R.string.insight_phase_middle)
    }

    private fun percentile(sorted: List<Int>, p: Double): Double {
        if (sorted.isEmpty()) return 0.0
        val pos = (sorted.size - 1) * p
        val lower = sorted[pos.toInt()]
        val upper = sorted[minOf(pos.toInt() + 1, sorted.size - 1)]
        return lower + (upper - lower) * (pos - pos.toInt())
    }

    private fun oneDec(value: Double): String = DateMath.formatOneDecimal(value)

    private fun pct(value: Double): String = "${(value * 100).roundToInt()}%"

    private fun classify(prediction: CyclePrediction, logs: List<DayLog>): List<Day> {
        val cycles = prediction.cycles.sortedBy { it.start }
        val fallback = prediction.effectiveCycleLength
        val out = mutableListOf<Day>()
        for (log in logs) {
            val cycle = cycles.lastOrNull { !it.start.isAfter(log.date) } ?: continue
            val length = cycle.cycleLengthDays ?: fallback
            val index = ChronoUnit.DAYS.between(cycle.start, log.date).toInt()
            val bucket = when {
                index < cycle.periodLengthDays -> PERIOD
                length - index in 1..5 -> BEFORE
                abs(index - (length - LUTEAL_DAYS)) <= 1 -> OVULATION
                else -> MIDDLE
            }
            out += Day(log, cycle.start, index, length, cycle.periodLengthDays, bucket)
        }
        return out
    }

    fun build(prediction: CyclePrediction, completeLogs: List<DayLog>, partialDays: Int): EvidenceResult {
        val days = classify(prediction, completeLogs)
        val findings = mutableListOf<PatternFinding>()

        val denominators = BUCKETS.map { bucket -> days.count { it.bucket == bucket } }
        val table = buildTable(days, denominators, partialDays)

        phaseAssociations(days, denominators, findings)
        cycleDayClusters(days, findings)
        coOccurrencePairs(days, findings)

        return EvidenceResult(findings, table)
    }

    private fun buildTable(days: List<Day>, denominators: List<Int>, partialDays: Int): SymptomsPhaseTable {
        val totals = linkedMapOf<String, IntArray>()
        val overall = mutableMapOf<String, Int>()
        for (day in days) {
            val bucketIndex = BUCKETS.indexOf(day.bucket)
            for (name in symptomNames(day.log)) {
                val counts = totals.getOrPut(name) { IntArray(BUCKETS.size) }
                counts[bucketIndex]++
                overall[name] = (overall[name] ?: 0) + 1
            }
        }
        val rows = totals.entries
            .sortedWith(compareByDescending<Map.Entry<String, IntArray>> { overall[it.key] ?: 0 }.thenBy { it.key })
            .map { (name, counts) ->
                SymptomPhaseRow(
                    symptom = displaySymptom(name),
                    counts = counts.toList(),
                    total = overall[name] ?: 0
                )
            }
        return SymptomsPhaseTable(
            phaseLabels = BUCKETS.map { bucketLabel(it) },
            denominators = denominators,
            rows = rows,
            completeDays = days.size,
            partialDays = partialDays
        )
    }

    private fun phaseAssociations(days: List<Day>, denominators: List<Int>, findings: MutableList<PatternFinding>) {
        if (days.isEmpty()) return
        val totalDays = days.size
        val occurrences = linkedMapOf<String, MutableList<Day>>()
        for (day in days) {
            for (name in symptomNames(day.log)) {
                occurrences.getOrPut(name) { mutableListOf() } += day
            }
        }
        val candidates = mutableListOf<PatternFinding>()
        for ((name, entries) in occurrences) {
            val count = entries.size
            val cycles = entries.map { it.cycleStart }.distinct().size
            if (count < MIN_PHASE_OCCURRENCES || cycles < MIN_PHASE_CYCLES) continue
            val baseline = count.toDouble() / totalDays
            for ((i, bucket) in BUCKETS.withIndex()) {
                val inPhase = entries.count { it.bucket == bucket }
                if (inPhase < MIN_PHASE_OCCURRENCES) continue
                val denominator = denominators[i]
                if (denominator <= 0) continue
                val rate = inPhase.toDouble() / denominator
                if (rate < baseline * PHASE_RATE_ABOVE_BASELINE - 1e-9) continue
                val phaseCycles = entries.filter { it.bucket == bucket }.map { it.cycleStart }.distinct().size
                if (phaseCycles < MIN_PHASE_CYCLES) continue
                val confidence = when {
                    inPhase >= 8 && phaseCycles >= 3 -> PatternConfidence.ESTABLISHED
                    inPhase >= 5 && phaseCycles >= 2 -> PatternConfidence.DEVELOPING
                    else -> PatternConfidence.EARLY
                }
                val ratio = if (baseline > 0.0) rate / baseline else 0.0
                val label = displaySymptom(name)
                val phaseText = bucketLabel(bucket)
                candidates += PatternFinding(
                    id = "phase_${bucket}_$name",
                    label = AppStrings.get(R.string.patterns_phase_label),
                    title = AppStrings.get(R.string.patterns_phase_title, label, phaseText),
                    meaning = AppStrings.get(R.string.patterns_phase_meaning, label, phaseText),
                    numbers = listOf(
                        FindingNumber(pct(rate), AppStrings.get(R.string.patterns_num_phase_rate)),
                        FindingNumber(pct(baseline), AppStrings.get(R.string.patterns_num_baseline_rate)),
                        FindingNumber("$inPhase / $denominator", AppStrings.get(R.string.patterns_num_phase_days)),
                        FindingNumber(phaseCycles.toString(), AppStrings.get(R.string.patterns_num_cycles))
                    ),
                    basis = AppStrings.get(R.string.patterns_basis_complete_days, totalDays),
                    strength = ((ratio - 1.0) / 1.5).coerceIn(0.0, 1.0),
                    usefulness = 0.95,
                    confidence = confidence,
                    why = AppStrings.get(
                        R.string.patterns_why_phase,
                        label,
                        inPhase,
                        denominator,
                        phaseText,
                        pct(rate),
                        pct(baseline),
                        phaseCycles
                    )
                )
            }
        }
        findings += candidates
            .sortedWith(compareByDescending<PatternFinding> { it.strength }.thenBy { it.id })
            .distinctBy { it.id }
            .take(4)
    }

    private fun cycleDayClusters(days: List<Day>, findings: MutableList<PatternFinding>) {
        val occurrences = linkedMapOf<String, MutableList<Day>>()
        for (day in days) {
            for (name in symptomNames(day.log)) {
                occurrences.getOrPut(name) { mutableListOf() } += day
            }
        }
        val candidates = mutableListOf<PatternFinding>()
        for ((name, entries) in occurrences) {
            val cycles = entries.map { it.cycleStart }.distinct().size
            if (entries.size < MIN_CLUSTER_CYCLES || cycles < MIN_CLUSTER_CYCLES) continue
            val indices = entries.map { it.index }.sorted()
            val q1 = percentile(indices, 0.25)
            val q3 = percentile(indices, 0.75)
            val iqr = q3 - q1
            if (iqr > MAX_CLUSTER_IQR + 1e-9) continue
            val median = percentile(indices, 0.5)
            val medianDay = median.roundToInt() + 1
            val confidence = when {
                cycles >= 5 && entries.size >= 5 -> PatternConfidence.ESTABLISHED
                cycles >= 3 -> PatternConfidence.DEVELOPING
                else -> PatternConfidence.EARLY
            }
            val label = displaySymptom(name)
            candidates += PatternFinding(
                id = "cluster_day_$name",
                label = AppStrings.get(R.string.patterns_cluster_day_label),
                title = AppStrings.get(R.string.patterns_cluster_day_title, label, medianDay),
                meaning = AppStrings.get(R.string.patterns_cluster_day_meaning, label),
                numbers = listOf(
                    FindingNumber(AppStrings.get(R.string.patterns_day_value, medianDay), AppStrings.get(R.string.patterns_num_median_day)),
                    FindingNumber(oneDec(iqr), AppStrings.get(R.string.patterns_num_iqr)),
                    FindingNumber(entries.size.toString(), AppStrings.get(R.string.patterns_num_logged_days)),
                    FindingNumber(cycles.toString(), AppStrings.get(R.string.patterns_num_cycles))
                ),
                basis = AppStrings.get(R.string.patterns_basis_days_cycles, entries.size, cycles),
                strength = (1.0 - (iqr / 8.0)).coerceIn(0.0, 1.0),
                usefulness = 0.9,
                confidence = confidence,
                why = AppStrings.get(
                    R.string.patterns_why_cluster,
                    label,
                    entries.size,
                    cycles,
                    medianDay,
                    oneDec(iqr)
                )
            )
        }
        findings += candidates
            .sortedWith(compareByDescending<PatternFinding> { it.strength }.thenBy { it.id })
            .take(3)
    }

    private fun coOccurrencePairs(days: List<Day>, findings: MutableList<PatternFinding>) {
        val bySymptom = linkedMapOf<String, MutableList<Day>>()
        for (day in days) {
            for (name in symptomNames(day.log)) {
                bySymptom.getOrPut(name) { mutableListOf() } += day
            }
        }
        val names = bySymptom.keys.sorted()
        val candidates = mutableListOf<PatternFinding>()
        for (i in names.indices) {
            for (j in i + 1 until names.size) {
                val a = names[i]
                val b = names[j]
                val aDays = bySymptom.getValue(a).map { it.log.date }.toSet()
                val bDays = bySymptom.getValue(b).map { it.log.date }.toSet()
                val shared = aDays intersect bDays
                if (shared.size < MIN_COOCCURRENCE_DAYS) continue
                val sharedCycles = bySymptom.getValue(a)
                    .filter { it.log.date in shared }.map { it.cycleStart }.distinct().size
                if (sharedCycles < MIN_COOCCURRENCE_CYCLES) continue
                val lessFrequent = minOf(aDays.size, bDays.size)
                val share = shared.size.toDouble() / lessFrequent
                if (share < MIN_COOCCURRENCE_SHARE - 1e-9) continue
                val confidence = when {
                    shared.size >= 6 && sharedCycles >= 3 -> PatternConfidence.ESTABLISHED
                    shared.size >= 4 && sharedCycles >= 2 -> PatternConfidence.DEVELOPING
                    else -> PatternConfidence.EARLY
                }
                val labelA = displaySymptom(a)
                val labelB = displaySymptom(b)
                candidates += PatternFinding(
                    id = "pair_${a}_$b",
                    label = AppStrings.get(R.string.patterns_pair_label),
                    title = AppStrings.get(R.string.patterns_pair_title, labelA, labelB),
                    meaning = AppStrings.get(R.string.patterns_pair_meaning, labelA, labelB),
                    numbers = listOf(
                        FindingNumber("${shared.size} / $lessFrequent", AppStrings.get(R.string.patterns_num_together)),
                        FindingNumber(pct(share), AppStrings.get(R.string.patterns_num_share)),
                        FindingNumber("${aDays.size} / ${bDays.size}", AppStrings.get(R.string.patterns_num_each_days)),
                        FindingNumber(sharedCycles.toString(), AppStrings.get(R.string.patterns_num_cycles))
                    ),
                    basis = AppStrings.get(R.string.patterns_basis_days_cycles, shared.size, sharedCycles),
                    strength = share.coerceIn(0.0, 1.0),
                    usefulness = 0.85,
                    confidence = confidence,
                    why = AppStrings.get(
                        R.string.patterns_why_pair,
                        labelA,
                        labelB,
                        shared.size,
                        lessFrequent,
                        pct(share),
                        sharedCycles
                    )
                )
            }
        }
        findings += candidates
            .sortedWith(compareByDescending<PatternFinding> { it.strength }.thenBy { it.id })
            .take(3)
    }
}
