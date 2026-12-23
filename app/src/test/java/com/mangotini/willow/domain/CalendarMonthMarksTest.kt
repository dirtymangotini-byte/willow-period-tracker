package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * Calendar marks must come from the logs of each month, not only from the latest cycle.
 * Older history (periods, flow levels, spotting, symptoms, moods, other logs and pregnant
 * days) keeps its marks in every month, including the first month of data.
 */
class CalendarMonthMarksTest {

    private val today = LocalDate.of(2026, 12, 23)

    private fun day(text: String): LocalDate = LocalDate.parse(text)

    private fun history(): Map<LocalDate, DayLog> {
        val logs = mutableMapOf<LocalDate, DayLog>()
        // First month of data: one heavy period day.
        logs[day("2026-03-04")] = DayLog(date = day("2026-03-04"), flow = FlowLevel.HEAVY)
        // A symptom-only day in May.
        logs[day("2026-05-09")] = DayLog(date = day("2026-05-09"), symptoms = setOf("Cramps"))
        // An older period in June.
        for (offset in 0L..4L) {
            val date = day("2026-06-10").plusDays(offset)
            logs[date] = DayLog(date = date, flow = FlowLevel.MEDIUM)
        }
        // Spotting with a symptom, and a mood-only day, in July.
        logs[day("2026-07-05")] = DayLog(date = day("2026-07-05"), flow = FlowLevel.SPOTTING, symptoms = setOf("Cramps"))
        logs[day("2026-07-06")] = DayLog(date = day("2026-07-06"), moods = setOf("Calm"))
        // A light flow day in August.
        logs[day("2026-08-01")] = DayLog(date = day("2026-08-01"), flow = FlowLevel.LIGHT)
        // Latest period, ending today.
        for (offset in 0L..3L) {
            val date = day("2026-12-20").plusDays(offset)
            logs[date] = DayLog(date = date, flow = FlowLevel.MEDIUM)
        }
        return logs
    }

    private fun prediction(logs: Map<LocalDate, DayLog>, ranges: List<PregnantRange>): CyclePrediction =
        CyclePredictor.predict(
            CycleProfile(lastPeriodStart = day("2026-12-20")),
            logs.values.filter { it.isPeriodDay }.map { it.date },
            today,
            ranges
        )

    @Test
    fun olderMonthsShowLoggedPeriodsWithFlowLevel() {
        val logs = history()
        val prediction = prediction(logs, emptyList())
        fun status(date: LocalDate) = CyclePredictor.statusFor(prediction, date)

        val june = CalendarMonthMarks.forMonth(YearMonth.of(2026, 6), logs, ::status)
        for (d in 10..14) {
            val marks = june.getValue(day("2026-06-$d"))
            assertTrue("June $d must be a logged period day", marks.loggedPeriod)
            assertEquals(FlowLevel.MEDIUM, marks.flow)
            assertFalse(marks.predictedPeriod)
        }
        assertFalse(june.getValue(day("2026-06-09")).loggedPeriod)

        val march = CalendarMonthMarks.forMonth(YearMonth.of(2026, 3), logs, ::status)
        val first = march.getValue(day("2026-03-04"))
        assertTrue("The first month of data must show its period day", first.loggedPeriod)
        assertEquals(FlowLevel.HEAVY, first.flow)

        val august = CalendarMonthMarks.forMonth(YearMonth.of(2026, 8), logs, ::status)
        assertEquals(FlowLevel.LIGHT, august.getValue(day("2026-08-01")).flow)

        val december = CalendarMonthMarks.forMonth(YearMonth.of(2026, 12), logs, ::status)
        assertTrue(december.getValue(today).loggedPeriod)
        assertFalse("Current month prediction must still roll forward", december.getValue(day("2026-12-29")).loggedPeriod)
    }

    @Test
    fun olderMonthsShowSpottingSymptomsAndMoods() {
        val logs = history()
        val prediction = prediction(logs, emptyList())
        fun status(date: LocalDate) = CyclePredictor.statusFor(prediction, date)

        val july = CalendarMonthMarks.forMonth(YearMonth.of(2026, 7), logs, ::status)
        val spotting = july.getValue(day("2026-07-05"))
        assertTrue(spotting.spotting)
        assertFalse(spotting.loggedPeriod)
        assertTrue(spotting.hasSymptoms)
        val mood = july.getValue(day("2026-07-06"))
        assertTrue(mood.hasMoods)
        assertFalse(mood.loggedPeriod)
        assertFalse(mood.spotting)

        val may = CalendarMonthMarks.forMonth(YearMonth.of(2026, 5), logs, ::status)
        val symptomDay = may.getValue(day("2026-05-09"))
        assertTrue(symptomDay.hasSymptoms)
        assertFalse("Symptoms have their own mark, not only the generic dot", symptomDay.hasOtherLog)
        assertFalse(symptomDay.loggedPeriod)
    }

    @Test
    fun pregnantDaysStayMarkedInOlderMonths() {
        val logs = history()
        val ranges = listOf(PregnantRange(day("2026-04-01"), day("2026-04-10")))
        val prediction = prediction(logs, ranges)
        fun status(date: LocalDate) = CyclePredictor.statusFor(prediction, date)

        val april = CalendarMonthMarks.forMonth(YearMonth.of(2026, 4), logs, ::status)
        for (d in 1..10) {
            assertTrue("April $d must be pregnant", april.getValue(LocalDate.of(2026, 4, d)).pregnant)
        }
        assertFalse(april.getValue(day("2026-04-11")).pregnant)

        // Logged history in other months is not affected by the pregnant band.
        val june = CalendarMonthMarks.forMonth(YearMonth.of(2026, 6), logs, ::status)
        assertTrue(june.getValue(day("2026-06-10")).loggedPeriod)
    }

    @Test
    fun everyMonthMarksAllOfItsLoggedPeriodDays() {
        val logs = history()
        val prediction = prediction(logs, emptyList())
        fun status(date: LocalDate) = CyclePredictor.statusFor(prediction, date)

        for (m in 3..12) {
            val month = YearMonth.of(2026, m)
            val marks = CalendarMonthMarks.forMonth(month, logs, ::status)
            val expected = logs.values
                .filter { it.isPeriodDay && YearMonth.from(it.date) == month }
                .map { it.date }
                .toSet()
            val marked = marks.filterValues { it.loggedPeriod }.keys
            assertEquals("All logged period days in $month must be marked", expected, marked)
        }
    }
}
