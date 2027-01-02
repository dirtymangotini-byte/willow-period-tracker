package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for the evidence-backed pattern rules: phase association, cycle-day clusters, co-occurrence. */
class PatternsEvidenceTest {

    private val start = LocalDate.parse("2026-01-01")

    private fun day(cycleIndex: Int, dayIndex: Int, cycleLength: Int = 28): LocalDate =
        start.plusDays((cycleIndex * cycleLength + dayIndex).toLong())

    private fun prediction(cycles: Int, today: String = "2026-12-31"): CyclePrediction {
        val days = (0 until cycles).flatMap { c ->
            (0 until 5).map { d -> day(c, d) }
        }
        val profile = CycleProfile(
            lastPeriodStart = day(cycles - 1, 0),
            averageCycleLength = 28,
            periodLength = 5,
            lutealPhase = 14
        )
        return CyclePredictor.predict(profile, days, LocalDate.parse(today))
    }

    private fun fullCycles(cycles: Int): List<DayLog> = (0 until cycles).flatMap { c ->
        (0 until 28).map { d -> DayLog(date = day(c, d), completeCheckIn = true) }
    }

    private fun log(date: LocalDate, symptoms: Set<String> = emptySet(), complete: Boolean = true) =
        DayLog(date = date, symptoms = symptoms, completeCheckIn = complete)

    // ---------------------------------------------------------------- phase association

    @Test
    fun phaseAssociation_positive_symptomRisesInPeriodWithRateAndBaseline() {
        val cycles = 4
        val logs = fullCycles(cycles).map { base ->
            val d = (base.date.toEpochDay() - start.toEpochDay()).toInt() % 28
            if (d in 0..3) base.copy(symptoms = setOf("Cramps")) else base
        }
        val report = PatternsFindings.build(prediction(cycles), logs)
        val finding = report.findings.first { it.id == "phase_period_Cramps" }
        assertTrue(finding.title.contains("period"))
        assertEquals(PatternConfidence.ESTABLISHED, finding.confidence)
        assertTrue(finding.why.isNotBlank())
        assertTrue(finding.numbers.any { it.label == "Rate in phase" && it.value == "80%" })
        assertTrue(finding.numbers.any { it.label == "Baseline rate" })
        assertTrue(finding.numbers.any { it.label == "Days in phase" && it.value == "16 / 20" })
        // 16 of 112 complete days = 14% baseline; 80% rate is well above 35% over baseline.
    }

    @Test
    fun phaseAssociation_negative_tooFewOccurrences() {
        val cycles = 4
        val logs = fullCycles(cycles).map { base ->
            val d = (base.date.toEpochDay() - start.toEpochDay()).toInt() % 28
            val c = ((base.date.toEpochDay() - start.toEpochDay()).toInt()) / 28
            if (c == 0 && d in 0..1) base.copy(symptoms = setOf("Cramps")) else base
        }
        val report = PatternsFindings.build(prediction(cycles), logs)
        assertFalse(report.findings.any { it.id.startsWith("phase_") })
    }

    @Test
    fun phaseAssociation_negative_belowThirtyFivePercentAboveBaseline() {
        val cycles = 4
        val logs = fullCycles(cycles).map { base ->
            val index = (base.date.toEpochDay() - start.toEpochDay()).toInt()
            val d = index % 28
            // Period days 0..3 plus many other days so the baseline is high. Period rate is 80%
            // against a 75% baseline, under the 35% threshold, and no other phase stands out.
            if (d in 0..3 || d in 5..12 || d in 16..24) base.copy(symptoms = setOf("Cramps")) else base
        }
        val report = PatternsFindings.build(prediction(cycles), logs)
        assertFalse(report.findings.any { it.id.startsWith("phase_") })
    }

    // ---------------------------------------------------------------- cycle-day clusters

    @Test
    fun cycleDayCluster_positive_narrowSpreadAcrossThreeCycles() {
        val cycles = 4
        val logs = fullCycles(cycles).map { base ->
            val d = (base.date.toEpochDay() - start.toEpochDay()).toInt() % 28
            if (d in 10..12) base.copy(symptoms = setOf("Headache")) else base
        }
        val report = PatternsFindings.build(prediction(cycles), logs)
        val finding = report.findings.first { it.id == "cluster_day_Headache" }
        assertEquals(PatternConfidence.DEVELOPING, finding.confidence)
        assertTrue(finding.numbers.any { it.label == "Days IQR" })
        assertTrue(finding.numbers.any { it.label == "Median cycle day" && it.value == "Day 12" })
        assertTrue(finding.why.isNotBlank())
        assertTrue(finding.basis.isNotBlank())
    }

    @Test
    fun cycleDayCluster_negative_wideSpread() {
        val cycles = 4
        val logs = fullCycles(cycles).map { base ->
            val d = (base.date.toEpochDay() - start.toEpochDay()).toInt() % 28
            if (d in setOf(4, 9, 14, 20)) base.copy(symptoms = setOf("Bloating")) else base
        }
        val report = PatternsFindings.build(prediction(cycles), logs)
        assertFalse(report.findings.any { it.id == "cluster_day_Bloating" })
    }

    @Test
    fun cycleDayCluster_negative_fewerThanThreeCycles() {
        val cycles = 4
        val logs = fullCycles(cycles).map { base ->
            val index = (base.date.toEpochDay() - start.toEpochDay()).toInt()
            val c = index / 28
            val d = index % 28
            if (c in 0..1 && d in 10..12) base.copy(symptoms = setOf("Headache")) else base
        }
        val report = PatternsFindings.build(prediction(cycles), logs)
        assertFalse(report.findings.any { it.id == "cluster_day_Headache" })
    }

    // ---------------------------------------------------------------- co-occurrence pairs

    @Test
    fun coOccurrence_positive_pairThatKeepsAppearingTogether() {
        val logs = fullCycles(3).map { base ->
            val d = (base.date.toEpochDay() - start.toEpochDay()).toInt() % 28
            when (d) {
                8, 9, 10 -> base.copy(symptoms = setOf("Acne", "Cravings"))
                15 -> base.copy(symptoms = setOf("Cravings"))
                else -> base
            }
        }
        val report = PatternsFindings.build(prediction(3), logs)
        val finding = report.findings.first { it.id == "pair_Acne_Cravings" }
        assertEquals(PatternConfidence.ESTABLISHED, finding.confidence)
        assertTrue(finding.why.contains("Acne") && finding.why.contains("Cravings"))
        assertTrue(finding.numbers.any { it.label == "Days together" && it.value == "9 / 9" })
        assertTrue(finding.numbers.any { it.label == "Together share" && it.value == "100%" })
    }

    @Test
    fun coOccurrence_negative_belowHalfShare() {
        val logs = fullCycles(3).map { base ->
            val d = (base.date.toEpochDay() - start.toEpochDay()).toInt() % 28
            when {
                d in 8..10 -> base.copy(symptoms = setOf("Acne", "Cravings"))
                d in 11..17 -> base.copy(symptoms = setOf("Acne"))
                d in 20..26 -> base.copy(symptoms = setOf("Cravings"))
                else -> base
            }
        }
        val report = PatternsFindings.build(prediction(3), logs)
        // Shared 9 days out of 30 Acne days and 30 Cravings days is below half of the less frequent one.
        assertFalse(report.findings.any { it.id == "pair_Acne_Cravings" })
    }

    // ---------------------------------------------------------------- partial days

    @Test
    fun partialDays_neverEnterAnalysisAndNeverLookSymptomFree() {
        val cycles = 3
        val complete = fullCycles(cycles).map { base ->
            val d = (base.date.toEpochDay() - start.toEpochDay()).toInt() % 28
            if (d in 10..12) base.copy(symptoms = setOf("Headache")) else base
        }
        // Partial days carry period cramps in every cycle. If they entered analysis they would
        // create a strong "Cramps" phase association; they must not.
        val partial = (0 until cycles).flatMap { c ->
            (0..3).map { d -> log(day(c, d), symptoms = setOf("Cramps"), complete = false) }
        }
        val report = PatternsFindings.build(prediction(cycles), complete + partial)
        assertFalse(report.findings.any { it.id.contains("Cramps") || it.title.contains("Cramps") })
        assertEquals(cycles * 28, report.completeDays)
        assertEquals(cycles * 4, report.partialDays)
        assertEquals(cycles * 28, report.phaseTable.completeDays)
        assertEquals(cycles * 4, report.phaseTable.partialDays)
        // Phase denominators count complete days only: 5 period days per cycle.
        assertEquals(5 * cycles, report.phaseTable.denominators[0])
        // Complete-day cluster finding is still present, partial cramps are not in the table.
        assertTrue(report.findings.any { it.id == "cluster_day_Headache" })
        assertFalse(report.phaseTable.rows.any { it.symptom.equals("Cramps", ignoreCase = true) })
        assertTrue(report.phaseTable.rows.any { it.symptom.equals("Headache", ignoreCase = true) })
    }

    @Test
    fun everyFinding_hasConfidenceAndPlainWhyLine() {
        val logs = fullCycles(4).map { base ->
            val d = (base.date.toEpochDay() - start.toEpochDay()).toInt() % 28
            if (d in 0..3) base.copy(symptoms = setOf("Cramps")) else base
        }
        val report = PatternsFindings.build(prediction(4), logs)
        assertTrue(report.findings.isNotEmpty())
        report.findings.forEach { finding ->
            assertTrue(finding.why.isNotBlank())
            assertTrue(finding.confidence in PatternConfidence.entries)
            assertTrue(finding.confidence.label.isNotBlank())
        }
    }

    @Test
    fun symptomsByPhaseTable_countsRowsAndDenominators() {
        val logs = fullCycles(2).map { base ->
            val d = (base.date.toEpochDay() - start.toEpochDay()).toInt() % 28
            when (d) {
                1 -> base.copy(symptoms = setOf("Cramps"))
                18 -> base.copy(symptoms = setOf("Bloating"))
                else -> base
            }
        }
        val report = PatternsFindings.build(prediction(2), logs)
        val table = report.phaseTable
        assertEquals(4, table.phaseLabels.size)
        assertEquals(4, table.denominators.size)
        assertEquals(56, table.completeDays)
        assertEquals(0, table.partialDays)
        val cramps = table.rows.first { it.symptom == "Cramps" }
        assertEquals(2, cramps.total)
        assertEquals(2, cramps.counts[0]) // both on period phase
        val bloating = table.rows.first { it.symptom == "Bloating" }
        assertEquals(2, bloating.total)
        // Middle phase (day 18 of 28) holds both bloating days.
        assertEquals(2, bloating.counts[3])
    }
}
