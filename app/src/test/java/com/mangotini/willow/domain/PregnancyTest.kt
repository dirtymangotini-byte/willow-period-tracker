package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for pregnancy mode maths: due date, week, trimester and appointments. */
class PregnancyTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    @Test
    fun dueDate_is280DaysAfterTheLastPeriodStart() {
        assertEquals(date("2026-10-08"), Pregnancy.dueDateFor(date("2026-01-01")))
        assertEquals(date("2026-03-11"), Pregnancy.dueDateFor(date("2025-06-04")))
    }

    @Test
    fun progress_onTheFirstDayIsWeekZero() {
        val progress = Pregnancy.progress(date("2026-10-08"), date("2026-01-01"))!!
        assertEquals(0, progress.week)
        assertEquals(0, progress.dayOfWeek)
        assertEquals(1, progress.trimester)
        assertEquals(280L, progress.daysToGo)
        assertEquals("Week 0", Pregnancy.weekLabel(progress))
        assertEquals("280 days to go", Pregnancy.dueText(progress))
    }

    @Test
    fun progress_midPregnancyGivesWeekAndDay() {
        val progress = Pregnancy.progress(date("2026-10-08"), date("2026-05-01"))!!
        assertEquals(17, progress.week)
        assertEquals(1, progress.dayOfWeek)
        assertEquals(2, progress.trimester)
        assertEquals(160L, progress.daysToGo)
        assertEquals("Week 17 · day 2", Pregnancy.weekLabel(progress))
    }

    @Test
    fun trimester_boundaries_followWeekNumber() {
        val due = date("2026-10-08")
        // 13 full weeks + 0 days: 280 - 91 = 189 days before the due date.
        val week13 = Pregnancy.progress(due, due.minusDays(280 - 13 * 7L))!!
        assertEquals(13, week13.week)
        assertEquals(1, week13.trimester)
        val week14 = Pregnancy.progress(due, due.minusDays(280 - 14 * 7L))!!
        assertEquals(14, week14.week)
        assertEquals(2, week14.trimester)
        val week27 = Pregnancy.progress(due, due.minusDays(280 - 27 * 7L))!!
        assertEquals(27, week27.week)
        assertEquals(2, week27.trimester)
        val week28 = Pregnancy.progress(due, due.minusDays(280 - 28 * 7L))!!
        assertEquals(28, week28.week)
        assertEquals(3, week28.trimester)
        val week40 = Pregnancy.progress(due, due)!!
        assertEquals(40, week40.week)
        assertEquals(3, week40.trimester)
        assertEquals(0L, week40.daysToGo)
        assertEquals("Due today", Pregnancy.dueText(week40))
    }

    @Test
    fun dueTomorrow_andOverdueDatesReadPlainly() {
        val due = date("2026-10-08")
        assertEquals("Due tomorrow", Pregnancy.dueText(Pregnancy.progress(due, due.minusDays(1))!!))
        val oneLate = Pregnancy.progress(due, due.plusDays(1))!!
        assertEquals(-1L, oneLate.daysToGo)
        assertEquals("1 day past the due date", Pregnancy.dueText(oneLate))
        val threeLate = Pregnancy.progress(due, due.plusDays(3))!!
        assertEquals("3 days past the due date", Pregnancy.dueText(threeLate))
    }

    @Test
    fun missingDueDate_givesNullProgress() {
        assertNull(Pregnancy.progress(null, date("2026-05-01")))
    }

    @Test
    fun weekNote_isAlwaysPresentAndCoversLatePregnancy() {
        for (week in 0..45) {
            assertTrue("Empty note for week $week", Pregnancy.weekNote(week).length > 15)
        }
        assertTrue(Pregnancy.weekNote(30).contains("third trimester"))
        assertTrue(Pregnancy.weekNote(42).contains("Past the due date"))
        assertTrue(Pregnancy.weekNote(9).contains("first antenatal appointment"))
    }

    @Test
    fun nextAppointment_findsTheEarliestFutureAppointmentOnly() {
        val today = date("2026-05-01")
        val logs = listOf(
            DayLog(date = date("2026-04-20"), appointment = "Booking, 09:00"),
            DayLog(date = date("2026-05-01"), appointment = "Midwife, 10:30"),
            DayLog(date = date("2026-06-12"), appointment = "Scan, 14:00"),
            DayLog(date = date("2026-05-03"), note = "Not an appointment"),
            DayLog(date = date("2026-05-05"))
        )
        val next = Pregnancy.nextAppointment(logs, today)!!
        assertEquals(date("2026-05-01"), next.date)
        assertEquals("Midwife, 10:30", next.appointment)
        // With no future appointment there is none to show.
        assertNull(Pregnancy.nextAppointment(logs.filter { it.date.isBefore(today) }, today))
    }
}
