package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PerimenopauseTest {

    private val today = LocalDate.of(2026, 6, 30)

    private fun log(day: Long, vararg symptoms: String) =
        DayLog(date = today.minusDays(day), symptoms = symptoms.toSet())

    private fun period(day: Long) =
        DayLog(date = today.minusDays(day), flow = FlowLevel.MEDIUM)

    @Test
    fun snapshotCountsFiveDomains() {
        val logs = listOf(
            log(0, "Hot flushes", "Headache"),
            log(1, "Insomnia"),
            DayLog(date = today.minusDays(2), flow = FlowLevel.MEDIUM)
        )
        val snap = Perimenopause.snapshot(logs, today)
        assertEquals(5, snap.domains.size)
        assertEquals(3, snap.loggedDays)
        assertEquals(today.minusDays(27), snap.windowStart)
        assertEquals(today, snap.windowEnd)
        val byDomain = snap.domains.associateBy { it.domain }
        assertEquals(1, byDomain.getValue(BurdenDomain.VASOMOTOR).entries)
        assertEquals(1, byDomain.getValue(BurdenDomain.BODY).entries)
        assertEquals(1, byDomain.getValue(BurdenDomain.SLEEP).loggedDays)
        assertEquals(1, byDomain.getValue(BurdenDomain.CYCLE).entries)
        assertEquals(0, byDomain.getValue(BurdenDomain.MOOD).entries)
    }

    @Test
    fun snapshotIgnoresLogsOutsideWindow() {
        val logs = listOf(log(28, "Hot flushes"), log(0, "Headache"))
        val snap = Perimenopause.snapshot(logs, today)
        assertEquals(1, snap.loggedDays)
        assertEquals(today.minusDays(28), logs[0].date)
    }

    @Test
    fun trendHasSixConsecutiveWindowsOldestFirst() {
        val logs = listOf(log(0, "Headache"), log(28, "Headache"), log(140, "Headache"))
        val trend = Perimenopause.trend(logs, today)
        assertEquals(6, trend.size)
        assertEquals(1, trend.first().index)
        assertEquals(6, trend.last().index)
        assertTrue(trend.first().end.isBefore(trend.last().end))
        assertEquals(today, trend.last().end)
        // A window that just touches the log at today-28 also counts it. The oldest window holds the
        // log at today-140.
        assertTrue(trend.first().entries >= 1)
        assertTrue(trend[4].entries >= 1)
        assertTrue(trend.last().entries >= 1)
    }

    @Test
    fun noObservationsForSteadyRecentCycles() {
        val starts = listOf(0L, 28L, 56L, 84L).map { period(it) }
        val bleed = (0L..4L).map { period(it) }
        val result = Perimenopause.observations(starts + bleed, today)
        assertTrue(result.isEmpty())
    }

    @Test
    fun cycleRangeAndOutsideRangeObservations() {
        // Starts at today-70, today-50 and today-40: cycles of 20 and 10 days.
        val logs = listOf(period(70), period(50), period(40))
        val kinds = Perimenopause.observations(logs, today).associateBy { it.kind }
        val range = kinds[PeriObservationKind.CYCLE_RANGE]
        val outside = kinds[PeriObservationKind.CYCLE_OUTSIDE_RANGE]
        assertTrue(range != null)
        assertEquals(10, range!!.value)
        assertEquals(2, range.extra)
        assertTrue(outside != null)
        assertEquals(2, outside!!.extra)
    }

    @Test
    fun cycleRangeBelowSevenIsNotReported() {
        // Starts 0, 27, 53: cycles of 27 and 26, range 1, both inside 21 to 35.
        val logs = listOf(period(80), period(53), period(27))
        val kinds = Perimenopause.observations(logs, today).map { it.kind }
        assertFalse(PeriObservationKind.CYCLE_RANGE in kinds)
        assertFalse(PeriObservationKind.CYCLE_OUTSIDE_RANGE in kinds)
    }

    @Test
    fun gapOfSixtyDaysOrMoreIsReported() {
        val logs = listOf(period(80), period(15))
        val obs = Perimenopause.observations(logs, today).firstOrNull { it.kind == PeriObservationKind.LONG_GAP }
        assertTrue(obs != null)
        assertEquals(65, obs!!.value)
        val short = listOf(period(60), period(1))
        assertTrue(Perimenopause.observations(short, today).none { it.kind == PeriObservationKind.LONG_GAP })
    }

    @Test
    fun bleedingLongerThanSevenDaysIsReported() {
        val eight = (0L..7L).map { period(it) }
        val obs = Perimenopause.observations(eight, today).firstOrNull { it.kind == PeriObservationKind.LONG_BLEEDING }
        assertTrue(obs != null)
        assertEquals(8, obs!!.value)
        val seven = (0L..6L).map { period(it) }
        assertTrue(Perimenopause.observations(seven, today).none { it.kind == PeriObservationKind.LONG_BLEEDING })
    }

    @Test
    fun ninetyDaysWithoutPeriodIsReported() {
        val obs = Perimenopause.observations(emptyList(), today, lastKnownPeriodStart = today.minusDays(95))
            .firstOrNull { it.kind == PeriObservationKind.NO_PERIOD_90 }
        assertTrue(obs != null)
        assertEquals(95, obs!!.value)
        val recent = Perimenopause.observations(emptyList(), today, lastKnownPeriodStart = today.minusDays(89))
        assertTrue(recent.none { it.kind == PeriObservationKind.NO_PERIOD_90 })
    }

    @Test
    fun observationsNeverUseStageOrLikelihoodWording() {
        val logs = listOf(period(120), period(55), period(40), period(39), period(30), period(29), period(28), period(27))
        val texts = Perimenopause.observations(logs, today).map { it.text } +
            Perimenopause.snapshot(logs, today).domains.map { it.domain.label }
        for (text in texts) {
            val lower = text.lowercase()
            assertFalse(text, "stage" in lower)
            assertFalse(text, "likely" in lower)
            assertFalse(text, "chance" in lower)
            assertFalse(text, "probability" in lower)
            assertFalse(text, "menopause" in lower)
        }
    }

    @Test
    fun reliefNotebookAddsDeduplicatesAndRemoves() {
        val entry = ReliefEntry(today, "  Cooling pillow ", ReliefOutcome.HELPED)
        var entries = Perimenopause.addRelief(emptyList(), entry)
        assertEquals(1, entries.size)
        assertEquals("Cooling pillow", entries[0].tried)
        entries = Perimenopause.addRelief(entries, entry.copy(outcome = ReliefOutcome.UNSURE))
        assertEquals(1, entries.size)
        assertEquals(ReliefOutcome.UNSURE, entries[0].outcome)
        val blank = Perimenopause.addRelief(entries, ReliefEntry(today, "   ", ReliefOutcome.HELPED))
        assertEquals(1, blank.size)
        val removed = Perimenopause.removeRelief(entries, entries[0])
        assertTrue(removed.isEmpty())
    }
}
