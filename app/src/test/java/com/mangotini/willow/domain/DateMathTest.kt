package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class DateMathTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    // ---------------------------------------------------------------- month grid

    @Test
    fun monthGrid_december2026_startsOnTuesday() {
        val cells = DateMath.monthGrid(YearMonth.of(2026, 12))
        assertEquals(42, cells.size)
        assertNull(cells[0])
        assertEquals(date("2026-12-01"), cells[1])
        assertEquals(date("2026-12-31"), cells[31])
        for (i in 32 until 42) assertNull(cells[i])
    }

    @Test
    fun monthGrid_leapFebruary2024_has29Days() {
        val cells = DateMath.monthGrid(YearMonth.of(2024, 2))
        assertEquals(42, cells.size)
        assertNull(cells[0])
        assertNull(cells[1])
        assertNull(cells[2])
        assertEquals(date("2024-02-01"), cells[3])
        assertEquals(date("2024-02-29"), cells[31])
        for (i in 32 until 42) assertNull(cells[i])
    }

    @Test
    fun monthGrid_february2026_startsOnSunday() {
        val cells = DateMath.monthGrid(YearMonth.of(2026, 2))
        for (i in 0 until 6) assertNull(cells[i])
        assertEquals(date("2026-02-01"), cells[6])
        assertEquals(date("2026-02-28"), cells[33])
        for (i in 34 until 42) assertNull(cells[i])
    }

    @Test
    fun monthGrid_containsEveryDayExactlyOnce() {
        for (month in 1..12) {
            val yearMonth = YearMonth.of(2026, month)
            val dates = DateMath.monthGrid(yearMonth).filterNotNull()
            assertEquals(yearMonth.lengthOfMonth(), dates.size)
            assertEquals(yearMonth.atDay(1), dates.first())
            assertEquals(yearMonth.atEndOfMonth(), dates.last())
            assertEquals(dates.distinct().size, dates.size)
        }
    }

    @Test
    fun weekdayInitials_areMondayFirst() {
        assertEquals(7, DateMath.weekdayInitials.size)
        assertEquals("M", DateMath.weekdayInitials.first())
        assertEquals("S", DateMath.weekdayInitials.last())
        assertEquals(listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"), DateMath.weekdays)
    }

    // ---------------------------------------------------------------- day maths

    @Test
    fun daysBetween_handlesMonthAndYearBoundaries() {
        assertEquals(1L, DateMath.daysBetween(date("2025-12-31"), date("2026-01-01")))
        assertEquals(2L, DateMath.daysBetween(date("2024-02-28"), date("2024-03-01")))
        assertEquals(1L, DateMath.daysBetween(date("2026-02-28"), date("2026-03-01")))
        assertEquals(0L, DateMath.daysBetween(date("2026-03-01"), date("2026-03-01")))
        assertEquals(-29L, DateMath.daysBetween(date("2026-03-30"), date("2026-03-01")))
    }

    @Test
    fun plusDays_crossesYearBoundary() {
        assertEquals(date("2026-01-01"), DateMath.plusDays(date("2025-12-31"), 1))
        assertEquals(date("2025-12-31"), DateMath.plusDays(date("2026-01-01"), -1))
    }

    @Test
    fun epochDayAndUtcMillis_roundTrip() {
        val day = date("2026-12-23")
        assertEquals(day, DateMath.fromEpochDay(DateMath.toEpochDay(day)))
        assertEquals(day, DateMath.fromUtcMillis(DateMath.toUtcMillis(day)))
        assertEquals(0L, DateMath.toEpochDay(date("1970-01-01")))
    }

    // ---------------------------------------------------------------- formatting

    @Test
    fun formatters_produceBritishStyleDates() {
        val day = date("2026-12-23")
        assertEquals("Wed 23 Dec", DateMath.formatShort(day))
        assertEquals("Wednesday 23 December", DateMath.formatLong(day))
        assertEquals("23 December 2026", DateMath.formatFull(day))
        assertEquals("Wed 23 Dec 2026", DateMath.formatShortWithYear(day))
        assertEquals("December 2026", DateMath.formatMonthYear(YearMonth.of(2026, 12)))
        assertEquals("Dec", DateMath.formatMonthShort(YearMonth.of(2026, 12)))
        assertEquals("3 Oct", DateMath.formatDayMonth(date("2026-10-03")))
        assertEquals("31 Oct", DateMath.formatDayMonth(date("2026-10-31")))
    }

    @Test
    fun formatRelative_usesWordsNearToday() {
        val today = date("2026-12-23")
        assertEquals("Today", DateMath.formatRelative(today, today))
        assertEquals("Yesterday", DateMath.formatRelative(date("2026-12-22"), today))
        assertEquals("Tomorrow", DateMath.formatRelative(date("2026-12-24"), today))
        assertEquals("Mon 5 Jan", DateMath.formatRelative(date("2026-01-05"), today))
        assertEquals("Sun 1 Jun 2025", DateMath.formatRelative(date("2025-06-01"), today))
    }

    @Test
    fun formatCountdown_readsNaturally() {
        assertEquals("in 5 days", DateMath.formatCountdown(5))
        assertEquals("in 2 days", DateMath.formatCountdown(2))
        assertEquals("tomorrow", DateMath.formatCountdown(1))
        assertEquals("today", DateMath.formatCountdown(0))
        assertEquals("1 day late", DateMath.formatCountdown(-1))
        assertEquals("3 days late", DateMath.formatCountdown(-3))
    }

    @Test
    fun formatDays_usesSingularForOne() {
        assertEquals("1 day", DateMath.formatDays(1))
        assertEquals("0 days", DateMath.formatDays(0))
        assertEquals("5 days", DateMath.formatDays(5))
    }

    @Test
    fun formatRange_collapsesSingleDay() {
        assertEquals("Tue 10 Mar", DateMath.formatRange(date("2026-03-10"), date("2026-03-10")))
        assertEquals("Tue 10 Mar – Sun 15 Mar", DateMath.formatRange(date("2026-03-10"), date("2026-03-15")))
    }

    @Test
    fun formatTime_uses24HourClock() {
        assertEquals("20:00", DateMath.formatTime(20 * 60))
        assertEquals("07:05", DateMath.formatTime(7 * 60 + 5))
        assertEquals("00:00", DateMath.formatTime(0))
        assertEquals("23:59", DateMath.formatTime(23 * 60 + 59))
    }

    // ---------------------------------------------------------------- text summary

    @Test
    fun dataSummary_containsAllKeySections() {
        val profile = CycleProfile(date("2026-03-01"), 28, 5, 14)
        val prediction = CyclePredictor.predict(profile, emptyList(), date("2026-03-04"))
        val logs = listOf(
            DayLog(
                date = date("2026-03-02"),
                flow = FlowLevel.MEDIUM,
                symptoms = setOf("Cramps"),
                moods = setOf("Calm"),
                waterMl = 1500,
                temperatureC = 36.6,
                weightKg = 62.5,
                note = "Tired"
            )
        )

        val summary = DataSummary.build(Goal.TRACK_CYCLE, prediction, logs)

        assertTrue(summary.contains("Willow Period Tracker"))
        assertTrue(summary.contains("Goal: Track my cycle"))
        assertTrue(summary.contains("Last period start: 1 March 2026"))
        assertTrue(summary.contains("Average cycle length: 28 days"))
        assertTrue(summary.contains("Average period length: 5 days"))
        assertTrue(summary.contains("Predicted next period: 29 March 2026"))
        assertTrue(summary.contains("Predicted ovulation: 15 March 2026"))
        assertTrue(summary.contains("Predicted fertile window: Tue 10 Mar – Sun 15 Mar"))
        assertTrue(summary.contains("Cycle history (0 recorded)"))
        assertTrue(summary.contains("Daily logs (1)"))
        assertTrue(summary.contains("flow: Medium"))
        assertTrue(summary.contains("symptoms: Cramps"))
        assertTrue(summary.contains("mood: Calm"))
        assertTrue(summary.contains("water: 1.50 L"))
        assertTrue(summary.contains("note: Tired"))
        assertTrue(summary.contains("not medical advice"))
    }
}
