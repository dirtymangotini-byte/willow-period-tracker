package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PeriodHelpersTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    @Test
    fun periodDaysFromStart_fillsTheStartAndFollowingDaysUpToTheLength() {
        val days = CyclePredictor.periodDaysFromStart(date("2026-10-01"), 5)
        assertEquals(
            listOf(
                date("2026-10-01"),
                date("2026-10-02"),
                date("2026-10-03"),
                date("2026-10-04"),
                date("2026-10-05")
            ),
            days
        )
    }

    @Test
    fun periodDaysFromStart_fillsDaysAfterTodayToo() {
        // A period that starts on 30 December fills 31 December and the days after it, so
        // those days are period days and not only predicted.
        val days = CyclePredictor.periodDaysFromStart(date("2026-12-30"), 5)
        assertEquals(
            listOf(
                date("2026-12-30"),
                date("2026-12-31"),
                date("2027-01-01"),
                date("2027-01-02"),
                date("2027-01-03")
            ),
            days
        )
    }

    @Test
    fun periodDaysFromStart_clampsTheLength() {
        assertEquals(10, CyclePredictor.periodDaysFromStart(date("2026-01-01"), 99).size)
        assertEquals(1, CyclePredictor.periodDaysFromStart(date("2026-01-01"), 0).size)
    }

    @Test
    fun periodRunContaining_returnsTheWholeRunOnlyForADayInsideIt() {
        val periodDays = listOf(
            date("2026-10-01"), date("2026-10-02"), date("2026-10-03"), date("2026-10-04"), date("2026-10-05"),
            date("2026-11-01"), date("2026-11-02"), date("2026-11-03")
        )
        assertEquals(
            listOf(date("2026-10-01"), date("2026-10-02"), date("2026-10-03"), date("2026-10-04"), date("2026-10-05")),
            CyclePredictor.periodRunContaining(periodDays, date("2026-10-03"))
        )
        assertEquals(
            listOf(date("2026-11-01"), date("2026-11-02"), date("2026-11-03")),
            CyclePredictor.periodRunContaining(periodDays, date("2026-11-02"))
        )
        assertTrue(CyclePredictor.periodRunContaining(periodDays, date("2026-10-10")).isEmpty())
        assertTrue(CyclePredictor.periodRunContaining(emptyList(), date("2026-10-03")).isEmpty())
    }
}
