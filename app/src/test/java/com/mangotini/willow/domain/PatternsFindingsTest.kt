package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for the Patterns findings engine: honest bars, real counts, and no invented links. */
class PatternsFindingsTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private fun periodDays(starts: List<String>, length: Int = 5): List<LocalDate> =
        starts.flatMap { start -> (0 until length).map { date(start).plusDays(it.toLong()) } }

    private fun prediction(
        starts: List<String>,
        today: String,
        periodLength: Int = 5
    ): CyclePrediction {
        val days = periodDays(starts, periodLength)
        val profile = CycleProfile(
            lastPeriodStart = starts.lastOrNull()?.let { date(it) } ?: date(today),
            averageCycleLength = 28,
            periodLength = periodLength,
            lutealPhase = 14
        )
        return CyclePredictor.predict(profile, days, date(today))
    }

    private fun regularStarts(count: Int, first: String = "2026-01-01"): List<String> {
        val start = date(first)
        return (0 until count).map { start.plusDays((it * 28).toLong()).toString() }
    }

    @Test
    fun thinData_noFindings_andNeedsSayHowMuchIsNeeded() {
        val p = prediction(listOf("2026-06-01"), "2026-06-10")
        val report = PatternsFindings.build(p, emptyList())
        assertTrue(report.findings.isEmpty())
        val drift = report.needs.first { it.id == "cycle_drift" }
        assertTrue(drift.text.contains("4 complete cycles"))
        assertTrue(drift.text.contains("you have 0"))
        assertTrue(report.needs.any { it.id == "logging_days" })
        assertTrue(report.needs.any { it.id == "symptom_cluster" })
        assertTrue(report.needs.any { it.id == "mood_cluster" })
    }

    @Test
    fun steadyCycles_noDriftFindingAndNoDriftNeed() {
        val p = prediction(regularStarts(7), "2026-07-20")
        val report = PatternsFindings.build(p, emptyList())
        assertFalse(report.findings.any { it.id == "cycle_drift" })
        assertFalse(report.findings.any { it.id == "period_drift" })
        assertFalse(report.needs.any { it.id == "cycle_drift" })
        assertFalse(report.needs.any { it.id == "period_drift" })
    }

    @Test
    fun lengtheningCycles_cycleDriftFindingWithNumbersAndBasis() {
        val starts = listOf(
            "2026-01-01", "2026-01-27", "2026-02-23", "2026-03-23", "2026-04-24", "2026-05-27", "2026-06-30"
        )
        val p = prediction(starts, "2026-08-01")
        val report = PatternsFindings.build(p, emptyList())
        val drift = report.findings.first { it.id == "cycle_drift" }
        assertTrue(drift.title.contains("getting longer"))
        assertTrue(drift.meaning.contains("6.0"))
        assertEquals("Based on 6 cycles.", drift.basis)
        assertEquals(4, drift.numbers.size)
        assertTrue(drift.numbers.any { it.value == "27.0 days" })
        assertTrue(drift.numbers.any { it.value == "33.0 days" })
        assertTrue(drift.numbers.any { it.value == "+6.0 days" })
        // Highest possible score: strongest and most useful finding comes first.
        assertEquals("cycle_drift", report.findings.first().id)
        assertEquals(1.0, drift.score, 0.0001)
    }

    @Test
    fun shorteningCycles_reportsShorterDirection() {
        val starts = listOf(
            "2026-01-01", "2026-02-05", "2026-03-10", "2026-04-10", "2026-05-08", "2026-06-03", "2026-06-29"
        )
        val p = prediction(starts, "2026-08-01")
        val report = PatternsFindings.build(p, emptyList())
        val drift = report.findings.firstOrNull { it.id == "cycle_drift" }
        assertTrue(drift != null)
        assertTrue(drift!!.title.contains("getting shorter"))
        assertTrue(drift.numbers.any { it.value.startsWith("-") })
    }

    @Test
    fun symptomCluster_countsDaysAcrossCyclesAndNamesPhase() {
        val p = prediction(regularStarts(5), "2026-03-15")
        val logs = listOf(
            DayLog(completeCheckIn = true, date = date("2026-01-26"), headache = 2),
            DayLog(completeCheckIn = true, date = date("2026-01-27"), headache = 1),
            DayLog(completeCheckIn = true, date = date("2026-02-23"), headache = 3)
        )
        val report = PatternsFindings.build(p, logs)
        val cluster = report.findings.first { it.id == "symptom_Headache" }
        assertTrue(cluster.title.contains("Headache"))
        assertTrue(cluster.title.contains("in the days before your period"))
        assertEquals("Based on 3 logged days across 2 cycles.", cluster.basis)
        assertTrue(cluster.numbers.any { it.value == "3 / 3" })
        assertTrue(cluster.numbers.any { it.value == "100%" })
        assertTrue(cluster.numbers.any { it.value == "2" })
    }

    @Test
    fun symptomOnMiddleDays_noClusterFinding() {
        val p = prediction(regularStarts(5), "2026-03-15")
        // Cycle day 10 of the cycle: middle of the cycle, not period, pre-period or ovulation.
        val logs = (0 until 3).map { i ->
            DayLog(completeCheckIn = true, date = date(regularStarts(5)[i]).plusDays(9), symptoms = setOf("Bloating"))
        }
        val report = PatternsFindings.build(p, logs)
        assertFalse(report.findings.any { it.id.startsWith("symptom_") })
        val need = report.needs.first { it.id == "symptom_cluster" }
        assertTrue(need.text.contains("you have 3 days"))
    }

    @Test
    fun moodCluster_foundOnPeriodDays() {
        val p = prediction(regularStarts(5), "2026-03-15")
        val logs = listOf(
            DayLog(completeCheckIn = true, date = date("2026-01-02"), moods = setOf("Irritable")),
            DayLog(completeCheckIn = true, date = date("2026-01-30"), moods = setOf("Irritable")),
            DayLog(completeCheckIn = true, date = date("2026-02-27"), moods = setOf("Irritable"))
        )
        val report = PatternsFindings.build(p, logs)
        val cluster = report.findings.first { it.id == "mood_Irritable" }
        assertEquals("Mood timing", cluster.label)
        assertTrue(cluster.title.contains("Irritable"))
        assertTrue(cluster.title.contains("on your period"))
        assertEquals("Based on 3 logged days across 3 cycles.", cluster.basis)
    }

    @Test
    fun heavyFlow_samePeriodDayInMostCycles() {
        val p = prediction(regularStarts(5), "2026-03-15")
        val logs = listOf(
            DayLog(completeCheckIn = true, date = date("2026-01-02"), flow = FlowLevel.HEAVY),
            DayLog(completeCheckIn = true, date = date("2026-01-30"), flow = FlowLevel.HEAVY),
            DayLog(completeCheckIn = true, date = date("2026-02-27"), flow = FlowLevel.HEAVY)
        )
        val report = PatternsFindings.build(p, logs)
        val finding = report.findings.first { it.id == "heavy_timing" }
        assertTrue(finding.title.contains("day 2"))
        assertTrue(finding.numbers.any { it.value == "3 / 3" })
        assertTrue(finding.numbers.any { it.value == "100%" })
        assertEquals("Based on 3 cycles.", finding.basis)
    }

    @Test
    fun spottingBeforeShorterCycles_comparesAverageLengths() {
        val starts = listOf("2026-01-01", "2026-01-27", "2026-02-22", "2026-03-26", "2026-04-27")
        val p = prediction(starts, "2026-06-01")
        val logs = listOf(
            DayLog(completeCheckIn = true, date = date("2026-01-26"), flow = FlowLevel.SPOTTING),
            DayLog(completeCheckIn = true, date = date("2026-02-21"), flow = FlowLevel.SPOTTING)
        )
        val report = PatternsFindings.build(p, logs)
        val finding = report.findings.first { it.id == "spotting" }
        assertTrue(finding.title.contains("Spotting"))
        assertTrue(finding.numbers.any { it.value == "26.0 days" })
        assertTrue(finding.numbers.any { it.value == "32.0 days" })
        assertTrue(finding.numbers.any { it.value == "6.0 days" })
        assertEquals("Based on 4 cycles.", finding.basis)
    }

    @Test
    fun sleepOnPeriodDays_showsAveragesAndDifference() {
        val starts = regularStarts(4)
        val p = prediction(starts, "2026-05-01")
        val logs = mutableListOf<DayLog>()
        // Three period nights with 5 hours of sleep.
        listOf("2026-01-02", "2026-01-30", "2026-02-27").forEach {
            logs += DayLog(completeCheckIn = true, date = date(it), sleepHours = 5.0)
        }
        // Five other nights with 7.5 hours of sleep.
        listOf("2026-01-11", "2026-01-13", "2026-02-08", "2026-03-08", "2026-04-05").forEach {
            logs += DayLog(completeCheckIn = true, date = date(it), sleepHours = 7.5)
        }
        val report = PatternsFindings.build(p, logs)
        val finding = report.findings.first { it.id == "sleep_period" }
        assertTrue(finding.title.contains("Sleep drops"))
        assertTrue(finding.meaning.contains("2.5"))
        assertTrue(finding.numbers.any { it.value == "5.0 h" })
        assertTrue(finding.numbers.any { it.value == "7.5 h" })
        assertTrue(finding.numbers.any { it.value == "2.5 h" })
    }

    @Test
    fun waterOnPeriodDays_onlyWithEnoughDaysOnBothSides() {
        val starts = regularStarts(4)
        val p = prediction(starts, "2026-05-01")
        val logs = mutableListOf<DayLog>()
        listOf("2026-01-02", "2026-01-30", "2026-02-27").forEach {
            logs += DayLog(completeCheckIn = true, date = date(it), waterMl = 1200)
        }
        listOf("2026-01-11", "2026-01-13", "2026-02-08", "2026-03-08", "2026-04-05").forEach {
            logs += DayLog(completeCheckIn = true, date = date(it), waterMl = 2200)
        }
        val report = PatternsFindings.build(p, logs)
        val finding = report.findings.first { it.id == "water_period" }
        assertTrue(finding.title.contains("less water"))
        assertTrue(finding.numbers.any { it.value == "1200 ml" })
        assertTrue(finding.numbers.any { it.value == "2200 ml" })
        assertTrue(finding.numbers.any { it.value == "1000 ml" })

        // With only two period days the finding is withheld and the need says what is missing.
        val thin = logs.filterNot { it.date == date("2026-02-27") }
        val thinReport = PatternsFindings.build(p, thin)
        assertFalse(thinReport.findings.any { it.id == "water_period" })
        val need = thinReport.needs.first { it.id == "water" }
        assertTrue(need.text.contains("you have 2 and 5"))
    }

    @Test
    fun temperatureAfterOvulation_usesBothHalvesOfCycle() {
        val starts = regularStarts(4)
        val p = prediction(starts, "2026-05-01")
        val logs = mutableListOf<DayLog>()
        listOf("2026-01-09", "2026-02-06", "2026-03-06").forEach {
            logs += DayLog(completeCheckIn = true, date = date(it), temperatureC = 36.30)
        }
        listOf("2026-01-21", "2026-02-18", "2026-03-18").forEach {
            logs += DayLog(completeCheckIn = true, date = date(it), temperatureC = 36.70)
        }
        val report = PatternsFindings.build(p, logs)
        val finding = report.findings.first { it.id == "temperature_ovulation" }
        assertTrue(finding.title.contains("rises after ovulation"))
        assertTrue(finding.numbers.any { it.value == "36.30 °C" })
        assertTrue(finding.numbers.any { it.value == "36.70 °C" })
        assertTrue(finding.numbers.any { it.value == "0.40 °C" })
    }

    @Test
    fun symptomInLongerCycles_comparesRatesPerCycle() {
        val starts = listOf("2026-01-01", "2026-01-27", "2026-02-22", "2026-03-26", "2026-04-27")
        val p = prediction(starts, "2026-06-01")
        // Two 32-day cycles, two 26-day cycles. Bloating is logged twice in each long cycle only.
        val logs = listOf(
            DayLog(completeCheckIn = true, date = date("2026-03-02"), symptoms = setOf("Bloating")),
            DayLog(completeCheckIn = true, date = date("2026-03-03"), symptoms = setOf("Bloating")),
            DayLog(completeCheckIn = true, date = date("2026-04-03"), symptoms = setOf("Bloating")),
            DayLog(completeCheckIn = true, date = date("2026-04-04"), symptoms = setOf("Bloating"))
        )
        val report = PatternsFindings.build(p, logs)
        val finding = report.findings.first { it.id == "long_short_Bloating" }
        assertTrue(finding.title.contains("Bloating"))
        assertTrue(finding.title.contains("longer cycles"))
        assertTrue(finding.numbers.any { it.value == "2.0" })
        assertTrue(finding.numbers.any { it.value == "0.0" })
        assertEquals("Based on 4 cycles.", finding.basis)
    }

    @Test
    fun loggingLapsesByWeekday_findsTheQuietDay() {
        val today = date("2026-03-15")
        val start = today.minusDays(55)
        val logs = mutableListOf<DayLog>()
        var day = start
        while (!day.isAfter(today)) {
            if (day.dayOfWeek != java.time.DayOfWeek.FRIDAY) {
                logs += DayLog(completeCheckIn = true, date = day, note = "logged")
            }
            day = day.plusDays(1)
        }
        val p = CyclePredictor.predict(
            CycleProfile(lastPeriodStart = today, averageCycleLength = 28, periodLength = 5),
            emptyList(),
            today
        )
        val report = PatternsFindings.build(p, logs)
        val finding = report.findings.first { it.id == "logging_days" }
        assertTrue(finding.title.contains("Friday"))
        assertTrue(finding.numbers.any { it.value == "0%" })
        assertTrue(finding.numbers.any { it.value == "100%" })
        assertTrue(finding.basis.startsWith("Based on "))
    }

    @Test
    fun findingsAreOrderedStrongestFirst_andComplete() {
        val starts = listOf(
            "2026-01-01", "2026-01-27", "2026-02-23", "2026-03-23", "2026-04-24", "2026-05-27", "2026-06-30"
        )
        val p = prediction(starts, "2026-08-01")
        val logs = listOf(
            DayLog(completeCheckIn = true, date = date("2026-01-02"), headache = 1, moods = setOf("Irritable"), sleepHours = 5.0),
            DayLog(completeCheckIn = true, date = date("2026-01-30"), headache = 1, moods = setOf("Irritable"), sleepHours = 5.0),
            DayLog(completeCheckIn = true, date = date("2026-02-27"), headache = 1, moods = setOf("Irritable"), sleepHours = 5.0)
        )
        val report = PatternsFindings.build(p, logs)
        assertTrue(report.findings.size >= 3)
        val scores = report.findings.map { it.score }
        assertEquals(scores.sortedDescending(), scores)
        for (finding in report.findings) {
            assertTrue(finding.id, finding.title.isNotBlank())
            assertTrue(finding.id, finding.meaning.isNotBlank())
            assertTrue(finding.id, finding.basis.isNotBlank())
            assertTrue(finding.id, finding.numbers.size >= 2)
            assertTrue(finding.id, finding.numbers.all { it.value.isNotBlank() && it.label.isNotBlank() })
            assertTrue(finding.id, finding.score in 0.0..1.0)
        }
    }
}
