package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PeriodHelpersTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    @Test
    fun periodDaysFromStart_fillsTheStartAndFollowingDaysUpToTheLength() {
        val days = CyclePredictor.periodDaysFromStart(date("2026-10-01"), 5, date("2026-12-23"))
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
    fun periodDaysFromStart_neverFillsDaysAfterToday() {
        val days = CyclePredictor.periodDaysFromStart(date("2026-12-21"), 5, date("2026-12-23"))
        assertEquals(listOf(date("2026-12-21"), date("2026-12-22"), date("2026-12-23")), days)

        val today = CyclePredictor.periodDaysFromStart(date("2026-12-23"), 5, date("2026-12-23"))
        assertEquals(listOf(date("2026-12-23")), today)
    }

    @Test
    fun periodDaysFromStart_clampsTheLength() {
        assertEquals(10, CyclePredictor.periodDaysFromStart(date("2026-01-01"), 99, date("2026-12-23")).size)
        assertEquals(1, CyclePredictor.periodDaysFromStart(date("2026-01-01"), 0, date("2026-12-23")).size)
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
