package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for learning the cycle and period lengths from logged history. */
class CycleLearningTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private fun run(start: LocalDate, length: Int): List<LocalDate> =
        (0 until length).map { start.plusDays(it.toLong()) }

    private fun startsAt(vararg pairs: Pair<String, Int>): Set<LocalDate> =
        pairs.flatMap { (start, length) -> run(date(start), length) }.toSet()

    private val profile = CycleProfile(
        lastPeriodStart = date("2026-01-01"),
        averageCycleLength = 28,
        periodLength = 5,
        lutealPhase = 14
    )

    @Test
    fun oneCompleteCycle_isNotEnough_usesSettings() {
        // Two runs make one complete cycle (26 days), but learning needs two complete cycles.
        val periodDays = startsAt("2026-01-01" to 4, "2026-01-27" to 4)
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-02-01"))

        assertFalse(prediction.usingHistory)
        assertEquals(28, prediction.effectiveCycleLength)
        assertEquals(5, prediction.effectivePeriodLength)
        assertNull(prediction.insights.averageCycleLength)
        assertNull(prediction.insights.averagePeriodLength)
    }

    @Test
    fun learnedAverages_useCompleteCyclesForCycleAndPeriodLength() {
        // Starts: Jan 1 (4 day period), Jan 29 (+28, 6 day period), Feb 26 (+28, 5 days),
        // Mar 27 (+29, 5 days). Three complete cycles.
        val periodDays = startsAt(
            "2026-01-01" to 4,
            "2026-01-29" to 6,
            "2026-02-26" to 5,
            "2026-03-27" to 5
        )
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-04-02"))

        // Cycle lengths 28, 28, 29 average to 28.33 -> 28. Periods 4, 6, 5 average to 5.
        assertTrue(prediction.usingHistory)
        assertEquals(28, prediction.effectiveCycleLength)
        assertEquals(5, prediction.effectivePeriodLength)
        assertEquals(28, prediction.insights.averageCycleLength)
        assertEquals(5, prediction.insights.averagePeriodLength)
        assertEquals(date("2026-03-27"), prediction.cycleStart)
        assertEquals(7, prediction.cycleDay)
        assertEquals(date("2026-04-24"), prediction.nextPeriodStart)
    }

    @Test
    fun learnedAverages_ignoreAGapThatLooksLikeAMissedLog() {
        // Starts: Jan 1, Jan 29 (+28), Mar 26 (+56, a missed month), Apr 23 (+28), May 21 (+28).
        val periodDays = startsAt(
            "2026-01-01" to 5,
            "2026-01-29" to 5,
            "2026-03-26" to 5,
            "2026-04-23" to 5,
            "2026-05-21" to 5
        )
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-05-25"))

        // The 56 day gap is outside the plausible range, so the average stays 28.
        assertTrue(prediction.usingHistory)
        assertEquals(28, prediction.effectiveCycleLength)
        assertEquals(5, prediction.effectivePeriodLength)
        assertEquals(28, prediction.insights.averageCycleLength)
        assertEquals(5, prediction.insights.averagePeriodLength)
    }

    @Test
    fun learnedAverages_ignoreAnOutlierInsideThePlausibleRange() {
        // Starts: Jan 1, Jan 22 (+21), Feb 12 (+21), Mar 26 (+42). 42 is plausible but far
        // longer than the 21 day median, so it looks like a missed log and is dropped.
        val periodDays = startsAt(
            "2026-01-01" to 5,
            "2026-01-22" to 5,
            "2026-02-12" to 5,
            "2026-03-26" to 5
        )
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-04-05"))

        assertTrue(prediction.usingHistory)
        assertEquals(21, prediction.effectiveCycleLength)
        assertEquals(5, prediction.effectivePeriodLength)
        assertEquals(21, prediction.insights.averageCycleLength)
        assertEquals(date("2026-03-26"), prediction.cycleStart)
        assertEquals(date("2026-04-16"), prediction.nextPeriodStart)
    }

    @Test
    fun learningTurnedOff_usesManualSettingsButKeepsTheHistoryAverage() {
        val periodDays = startsAt(
            "2026-01-01" to 4,
            "2026-01-29" to 6,
            "2026-02-26" to 5,
            "2026-03-27" to 5
        )
        val manual = profile.copy(averageCycleLength = 30, periodLength = 6, learnFromHistory = false)
        val prediction = CyclePredictor.predict(manual, periodDays, date("2026-04-02"))

        assertFalse(prediction.usingHistory)
        assertEquals(30, prediction.effectiveCycleLength)
        assertEquals(6, prediction.effectivePeriodLength)
        // The learned numbers are still reported so the UI can offer them back.
        assertEquals(28, prediction.insights.averageCycleLength)
        assertEquals(5, prediction.insights.averagePeriodLength)
    }
}
