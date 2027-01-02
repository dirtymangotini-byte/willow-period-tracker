package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class TtcEvidenceTest {

    private val profile = CycleProfile(
        lastPeriodStart = LocalDate.of(2026, 3, 1),
        averageCycleLength = 28,
        periodLength = 5,
        lutealPhase = 14,
        learnFromHistory = false
    )

    private fun date(s: String) = LocalDate.parse(s)

    private fun periodLogs(start: LocalDate, length: Int = 5): List<DayLog> =
        (0 until length).map { DayLog(date = start.plusDays(it.toLong()), flow = FlowLevel.MEDIUM) }

    private fun tempLogs(start: LocalDate, temps: List<Double?>): List<DayLog> =
        temps.mapIndexed { i, t -> DayLog(date = start.plusDays(i.toLong()), temperatureC = t) }

    @Test
    fun bbtShift_waitsForSevenReadingsBeforeLooking() {
        val baseline = 36.4
        val six = tempLogs(
            date("2026-03-01"),
            listOf(baseline, baseline, baseline, baseline, baseline, baseline + 0.4)
        )
        // Six readings: not enough data to look, even with a rising end.
        assertNull(TtcEvidence.detectBbtShift(six.map { it.date to it.temperatureC!! }))

        val seven = tempLogs(
            date("2026-03-01"),
            listOf(baseline, baseline, baseline, baseline, baseline + 0.3, baseline + 0.35, baseline + 0.4)
        )
        val shift = TtcEvidence.detectBbtShift(seven.map { it.date to it.temperatureC!! })
        assertNotNull(shift)
        assertEquals(date("2026-03-05"), shift!!.start)
        assertEquals(date("2026-03-07"), shift.end)
    }

    @Test
    fun bbtShift_needsThreeContiguousDaysAtLeastPointTwoAboveMean() {
        // Baseline 36.4 x4 then 36.6, 36.65, 36.7: a sustained shift.
        val rising = tempLogs(
            date("2026-03-01"),
            listOf(36.4, 36.4, 36.4, 36.4, 36.6, 36.65, 36.7)
        ).map { it.date to it.temperatureC!! }
        val shift = TtcEvidence.detectBbtShift(rising)!!
        assertEquals(36.4, shift.baselineC, 0.0001)
        assertEquals(36.65, shift.elevatedMeanC, 0.0001)

        // Only +0.15 C: not enough (needs at least 0.2 C above the mean of the readings before).
        val small = tempLogs(
            date("2026-03-01"),
            listOf(36.4, 36.4, 36.4, 36.4, 36.55, 36.55, 36.55)
        ).map { it.date to it.temperatureC!! }
        assertNull(TtcEvidence.detectBbtShift(small))

        // Third raised day is missing: the three raised readings are not contiguous.
        val gap = tempLogs(
            date("2026-03-01"),
            listOf(36.4, 36.4, 36.4, 36.4, 36.6, 36.65, null)
        ).mapNotNull { log -> log.temperatureC?.let { log.date to it } } +
            (date("2026-03-08") to 36.7)
        assertNull(TtcEvidence.detectBbtShift(gap))

        // Baseline uses only the 4 to 6 readings before the shift: an old high reading is ignored.
        val longHistory = listOf(
            date("2026-02-20") to 37.5,
            date("2026-02-21") to 36.4,
            date("2026-02-22") to 36.4,
            date("2026-02-23") to 36.4,
            date("2026-02-24") to 36.4,
            date("2026-02-25") to 36.4,
            date("2026-02-26") to 36.4,
            date("2026-02-27") to 36.65,
            date("2026-02-28") to 36.65,
            date("2026-03-01") to 36.65
        )
        val later = TtcEvidence.detectBbtShift(longHistory)!!
        assertEquals(date("2026-02-27"), later.start)
        assertEquals(36.4, later.baselineC, 0.0001)
    }

    @Test
    fun bbtAnchor_usesMedianLutealLengthOfNineToEighteenDays() {
        val logs = mutableListOf<DayLog>()
        // Cycle 1: starts Jan 1, shift starts Jan 16 (ovulation Jan 15), next period Jan 29: 14 days.
        logs += periodLogs(date("2026-01-01"))
        logs += tempLogs(date("2026-01-09"), listOf(36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.65, 36.65, 36.65))
        // Cycle 2: starts Jan 29, shift starts Feb 12 (ovulation Feb 11), next period Feb 27: 16 days.
        logs += periodLogs(date("2026-01-29"))
        logs += tempLogs(date("2026-02-05"), listOf(36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.65, 36.65, 36.65))
        // Cycle 3: starts Feb 27, shift starts Mar 15 (ovulation Mar 14).
        logs += periodLogs(date("2026-02-27"))
        logs += tempLogs(date("2026-03-08"), listOf(36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.65, 36.65, 36.65))

        val periodDays = logs.filter { it.isPeriodDay }.map { it.date }
        assertEquals(listOf(14, 16), TtcEvidence.completeCycleLuteals(logs, periodDays))
        assertEquals(15, TtcEvidence.medianLutealDays(logs, periodDays))
        // Median luteal 15 days from shift day Mar 15 (ovulation Mar 14): next period around Mar 29.
        assertEquals(date("2026-03-29"), TtcEvidence.nextPeriodAnchor(logs, date("2026-02-27")))
    }

    @Test
    fun bbtAnchor_ignoresLutealLengthsOutsideNineToEighteenDays() {
        // A single past cycle with a 21-day gap from ovulation to period: outside 9..18, not used.
        val logs = mutableListOf<DayLog>()
        logs += periodLogs(date("2026-01-01"))
        logs += tempLogs(date("2026-01-05"), listOf(36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.65, 36.65, 36.65))
        // Ovulation Jan 11, next period Jan 25... 14 days is fine; move next start to Feb 1 = 21 days.
        logs += periodLogs(date("2026-02-01"))
        logs += periodLogs(date("2026-03-01"))
        logs += tempLogs(date("2026-03-09"), listOf(36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.65, 36.65, 36.65))
        val periodDays = logs.filter { it.isPeriodDay }.map { it.date }
        assertTrue(TtcEvidence.completeCycleLuteals(logs, periodDays).isEmpty())
        assertNull(TtcEvidence.medianLutealDays(logs, periodDays))
        assertNull(TtcEvidence.nextPeriodAnchor(logs, date("2026-03-01")))
    }

    @Test
    fun bbtAnchor_onlyChangesTheTtcForecast() {
        val logs = mutableListOf<DayLog>()
        logs += periodLogs(date("2026-01-01"))
        logs += tempLogs(date("2026-01-09"), listOf(36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.65, 36.65, 36.65))
        logs += periodLogs(date("2026-01-29"))
        logs += periodLogs(date("2026-02-27"))
        // Current cycle: shift starts Mar 13 (ovulation Mar 12); median luteal 14 days -> Mar 26.
        logs += tempLogs(date("2026-03-06"), listOf(36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.65, 36.65, 36.65))
        val periodDays = logs.filter { it.isPeriodDay }.map { it.date }
        val anchor = TtcEvidence.nextPeriodAnchor(logs, date("2026-02-27"))
        assertEquals(date("2026-03-26"), anchor)

        val ttcProfile = profile.copy(lastPeriodStart = date("2026-02-27"), learnFromHistory = true)
        val cycleMode = CyclePredictor.predict(ttcProfile, periodDays, date("2026-03-16"))
        val anchored = CyclePredictor.predict(ttcProfile, periodDays, date("2026-03-16"), emptyList(), anchor)

        // Cycle-mode call (no anchor): learned cycle length 29 days -> Mar 28, no BBT anchor.
        assertEquals(date("2026-03-28"), cycleMode.nextPeriodStart)
        assertEquals(date("2026-03-14"), cycleMode.ovulation)
        // TTC call with the anchor: the next period moves to the anchor, range stays halfWidth wide.
        assertEquals(anchor, anchored.nextPeriodStart)
        assertEquals(anchor!!.minusDays(3), anchored.nextPeriodEarliest)
        assertEquals(anchor.plusDays(3 + 4), anchored.nextPeriodLatest)
        assertEquals(6, anchored.cycleLengthLatest - anchored.cycleLengthEarliest)
    }

    @Test
    fun conservativeWindows_matchTheOpencycleRule() {
        val prediction = CyclePredictor.predict(profile, emptyList(), date("2026-03-04"))
        // Next-period window starts Mar 27 to Mar 31 (period length 5).
        assertEquals(date("2026-03-27"), prediction.nextPeriodEarliest)
        assertEquals(date("2026-03-31"), prediction.nextPeriodLatest.minusDays(4))
        // Ovulation window: 10 to 16 days before the next-period window.
        assertEquals(prediction.nextPeriodEarliest.minusDays(16), prediction.ovulationEarliest)
        assertEquals(date("2026-03-31").minusDays(10), prediction.ovulationLatest)
        // Fertile window range: ovulation window start minus 5 to ovulation window end.
        assertEquals(prediction.ovulationEarliest.minusDays(5), prediction.fertileEarliest)
        assertEquals(prediction.ovulationLatest, prediction.fertileLatest)
        // Core estimate is unchanged.
        assertEquals(date("2026-03-15"), prediction.ovulation)
        assertEquals(date("2026-03-10"), prediction.fertileStart)
        assertEquals(date("2026-03-15"), prediction.fertileEnd)
        assertTrue(prediction.ovulationEarliest.isBefore(prediction.ovulation))
        assertTrue(prediction.ovulation.isBefore(prediction.ovulationLatest))
    }

    @Test
    fun fertilityBand_isQualitativeOnly() {
        assertEquals(3, FertilityBand.values().size)
        val core = CyclePredictor.predict(profile, emptyList(), date("2026-03-12"))
        assertEquals(FertilityBand.HIGHER_ESTIMATE, core.fertilityBand)
        val edge = CyclePredictor.predict(profile, emptyList(), date("2026-03-07"))
        assertEquals(FertilityBand.POSSIBLE, edge.fertilityBand)
        val outside = CyclePredictor.predict(profile, emptyList(), date("2026-03-25"))
        assertEquals(FertilityBand.OUTSIDE_WINDOW, outside.fertilityBand)

        // No numeric chance or old Low/Medium/High chance label remains in the English strings.
        val strings = File("src/main/res/values/strings.xml").takeIf { it.exists() }
            ?: File("app/src/main/res/values/strings.xml")
        val all = strings.parentFile!!.listFiles { f -> f.name.endsWith(".xml") }!!
            .joinToString("\n") { it.readText() }
        for (old in listOf("model_chance_low", "model_chance_medium", "model_chance_high",
            "today_chance_of_pregnancy", "today_chance_est", "Chance of pregnancy")) {
            assertFalse("Old chance label $old must be removed", all.contains(old))
        }
        assertTrue(all.contains("Higher-fertility estimate"))
        assertTrue(all.contains("Outside window"))
    }

    @Test
    fun evidenceWording_neverClaimsToConfirmOvulation() {
        val strings = File("src/main/res/values/strings.xml").takeIf { it.exists() }
            ?: File("app/src/main/res/values/strings.xml")
        val all = strings.parentFile!!.listFiles { f -> f.name.endsWith(".xml") }!!
            .joinToString("\n") { it.readText() }
        val opk = Regex("<string name=\"ttc_opk_positive\">(.*?)</string>").find(all)!!.groupValues[1]
        assertTrue(opk.contains("suggestive only"))
        assertTrue(opk.contains("does not confirm ovulation"))
        val bbt = Regex("<string name=\"ttc_bbt_shift\">(.*?)</string>").find(all)!!.groupValues[1]
        assertTrue(bbt.contains("does not confirm ovulation"))
        val note = Regex("<string name=\"ttc_evidence_note\">(.*?)</string>").find(all)!!.groupValues[1]
        assertTrue(note.contains("never confirms ovulation"))
        assertTrue(note.contains("not contraception"))
    }

    @Test
    fun overview_countsSexVitaminsOpkTemperaturesAndTestPlan() {
        // Cycle starts Mar 1, luteal 12: ovulation Mar 17, next period Mar 29 (half-width 2).
        val p = profile.copy(lutealPhase = 12)
        val logs = mutableListOf<DayLog>()
        logs += periodLogs(date("2026-03-01"))
        logs += tempLogs(date("2026-03-01"), listOf(36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.65, 36.65, 36.65))
        logs += listOf(
            DayLog(date = date("2026-03-10"), ovulationTest = "Negative"),
            DayLog(date = date("2026-03-12"), ovulationTest = "Positive", sex = "Unprotected"),
            DayLog(date = date("2026-03-14"), ovulationTest = "Positive"),
            DayLog(date = date("2026-03-15"), sex = "Protected"),
            DayLog(date = date("2026-03-20"), sex = "Unprotected"),
            DayLog(date = date("2026-03-01"), sex = "Solo"),
            DayLog(date = date("2026-02-25"), sex = "Unprotected"),
            DayLog(date = date("2026-03-19"), medication = "Prenatal vitamin"),
            DayLog(date = date("2026-03-18"), medication = "Folic acid 400"),
            DayLog(date = date("2026-03-10"), medication = "Vitamin D"),
            DayLog(date = date("2026-03-02"), medication = "Prenatal vitamins"),
            DayLog(date = date("2026-03-06"), medication = "Antenatal vitamins"),
            DayLog(date = date("2026-03-04"), medication = "Folate")
        )
        val prediction = CyclePredictor.predict(p, logs.filter { it.isPeriodDay }.map { it.date }, date("2026-03-20"))
        val data = TtcEvidence.compute(prediction, logs, date("2026-03-20"))

        assertEquals(FertilityBand.POSSIBLE, data.fertilityBand) // Mar 20 is in the outer range
        assertEquals(10, data.bbtReadings)
        assertNotNull(data.bbtShift)
        assertEquals(date("2026-03-08"), data.bbtShift!!.start)
        assertEquals(2, data.positiveOpkCount)
        assertEquals(1, data.negativeOpkCount)
        assertEquals(date("2026-03-14"), data.latestPositiveOpk)
        // Fertile range for this cycle: Mar 6 to Mar 21. Sex on Mar 12, Mar 15 and Mar 20 counts;
        // Mar 1 (solo) and Feb 25 (outside the range) do not.
        assertEquals(
            listOf(date("2026-03-12"), date("2026-03-15"), date("2026-03-20")),
            data.sexDaysInFertileWindow
        )
        // Last 14 days from Mar 20 = Mar 7..Mar 20: Mar 19, Mar 18, Mar 10 is Vitamin D (not
        // counted), Mar 6 is outside the window. Mar 2/4 are older than 14 days.
        assertEquals(2, data.vitaminDaysLast14)
        // Positive OPK anchors the test plan to estimated ovulation + 14: Mar 17 + 14 = Mar 31.
        assertEquals(date("2026-03-31"), data.testDate)
        assertTrue(data.testAnchoredToOvulation)
        assertFalse(data.testDate == prediction.ovulation.plusDays(10))

        // Without a positive OPK the test plan uses the expected period date, not an early date.
        val noOpk = logs.filter { it.ovulationTest != "Positive" }
        val plain = TtcEvidence.compute(prediction, noOpk, date("2026-03-20"))
        assertNull(plain.latestPositiveOpk)
        assertEquals(prediction.nextPeriodStart, plain.testDate)
        assertFalse(plain.testAnchoredToOvulation)
    }

    @Test
    fun testPlan_withBbtShiftUsesShiftBasedPeriodDate() {
        val p = profile.copy(lutealPhase = 12)
        val logs = mutableListOf<DayLog>()
        logs += periodLogs(date("2026-01-01"))
        logs += tempLogs(date("2026-01-09"), listOf(36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.65, 36.65, 36.65))
        logs += periodLogs(date("2026-02-01"))
        logs += tempLogs(date("2026-02-07"), listOf(36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.65, 36.65, 36.65))
        logs += periodLogs(date("2026-03-01"))
        logs += tempLogs(date("2026-03-01"), listOf(36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.4, 36.65, 36.65, 36.65))
        val periodDays = logs.filter { it.isPeriodDay }.map { it.date }
        // Past cycle 1: shift Jan 16 (ovulation Jan 15) to Feb 1 = 17 days. Cycle 2: shift Feb 14
        // (ovulation Feb 13) to Mar 1 = 16 days. Median 17 (round 16.5 -> 17).
        val median = TtcEvidence.medianLutealDays(logs, periodDays)!!
        val prediction = CyclePredictor.predict(p, periodDays, date("2026-03-12"))
        val data = TtcEvidence.compute(prediction, logs, date("2026-03-12"))
        // Current shift started Mar 8 (ovulation Mar 7), plus median luteal.
        assertEquals(date("2026-03-08"), data.bbtShift!!.start)
        assertEquals(date("2026-03-07").plusDays(median.toLong()), data.testDate)
        assertTrue(data.testAnchoredToOvulation)
        // Never before the expected-period window end logic: the test date is not ovulation + 10.
        assertFalse(data.testDate == date("2026-03-07").plusDays(10))
    }
}
