package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * Calendar predictions for past months (1.7.0). Months without a recorded period still show the
 * predicted period days and the estimated fertile window and ovulation day from the logged
 * history, using the same honest forecast rule as future months. Recorded days always win.
 * A refused forecast shows nothing in past months too.
 */
class PastMonthPredictionTest {

    private val today = date("2026-12-23")

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private fun run(start: LocalDate, length: Int): List<LocalDate> =
        (0 until length).map { start.plusDays(it.toLong()) }

    /**
     * Steady history with one long gap where the October period was not logged until Oct 28:
     * Jun 10, Jul 8, Aug 5, Sep 2, then Oct 28, Nov 25, Dec 20. The 56 day gap is outside the
     * plausible cycle range so the learned cycle length stays about 27 days (28, 28, 28, 28, 25)
     * and the forecast is allowed.
     */
    private fun history(): Map<LocalDate, DayLog> {
        val logs = mutableMapOf<LocalDate, DayLog>()
        val starts = listOf(
            "2026-06-10", "2026-07-08", "2026-08-05", "2026-09-02",
            "2026-10-28", "2026-11-25", "2026-12-20"
        )
        for (text in starts) {
            val start = date(text)
            val length = if (text == "2026-12-20") 4 else 5
            for (day in run(start, length)) {
                logs[day] = DayLog(date = day, flow = FlowLevel.MEDIUM)
            }
        }
        return logs
    }

    private fun predict(
        logs: Map<LocalDate, DayLog> = history(),
        ranges: List<PregnantRange> = emptyList()
    ): CyclePrediction = CyclePredictor.predict(
        CycleProfile(lastPeriodStart = date("2026-12-20")),
        logs.values.filter { it.isPeriodDay }.map { it.date },
        today,
        ranges
    )

    @Test
    fun pastMonthWithoutRecordedPeriod_showsEstimatedPeriodDays() {
        val logs = history()
        val prediction = predict(logs)
        assertTrue(prediction.forecastable)
        // Median of the kept lengths 25, 28, 28, 28, 28 is 28.
        assertEquals(28, prediction.effectiveCycleLength)
        assertEquals(5, prediction.effectivePeriodLength)

        // The September cycle starts Sep 2, so the next period was expected from Sep 30.
        val expectedStart = date("2026-09-30")
        for (offset in 0L..4L) {
            val day = expectedStart.plusDays(offset)
            val status = CyclePredictor.statusFor(prediction, day)
            assertTrue("$day must be an estimated period day", status.isPredictedPeriod)
            assertTrue("$day must also be inside the estimate range", status.isPeriodRange)
            assertFalse(CalendarMonthMarks.forDay(day, logs[day], status).loggedPeriod)
        }

        // Median 28 with half-width 2: the expected range runs Sep 28 to Oct 6.
        val beforeRange = CyclePredictor.statusFor(prediction, date("2026-09-27"))
        assertFalse(beforeRange.isPredictedPeriod)
        assertFalse(beforeRange.isPeriodRange)
        val rangeOnly = CyclePredictor.statusFor(prediction, date("2026-10-06"))
        assertTrue(rangeOnly.isPeriodRange)
        assertFalse("Oct 6 is after the 5 day estimate", rangeOnly.isPredictedPeriod)
        val afterRange = CyclePredictor.statusFor(prediction, date("2026-10-07"))
        assertFalse(afterRange.isPredictedPeriod)
        assertFalse(afterRange.isPeriodRange)
        assertFalse(afterRange.isFertile)
        assertFalse(afterRange.isFertileRange)

        // October is the month with no recorded period at its start: days 1 to 4 are estimated
        // period days, and the recorded period from Oct 28 stays recorded.
        val october = CalendarMonthMarks.forMonth(YearMonth.of(2026, 10), logs) {
            CyclePredictor.statusFor(prediction, it)
        }
        for (d in 1..4) {
            val marks = october.getValue(LocalDate.of(2026, 10, d))
            assertTrue("Oct $d must be estimated as a predicted period", marks.predictedPeriod)
            assertFalse("Oct $d is not recorded", marks.loggedPeriod)
        }
        val recorded = october.getValue(date("2026-10-28"))
        assertTrue("Oct 28 must stay a recorded period day", recorded.loggedPeriod)
        assertEquals(FlowLevel.MEDIUM, recorded.flow)
        assertFalse("A recorded day is not marked as predicted", recorded.predictedPeriod)
    }

    @Test
    fun pastMonths_showEstimatedFertileWindowAndOvulation() {
        val logs = history()
        val prediction = predict(logs)

        // June cycle starts Jun 10, cycle length 28, luteal 14: ovulation Jun 24, fertile Jun 19-24.
        for (d in 19..24) {
            val day = LocalDate.of(2026, 6, d)
            val status = CyclePredictor.statusFor(prediction, day)
            assertTrue("Jun $d must be in the estimated fertile window", status.isFertile)
            assertTrue("Jun $d must be in the fertile estimate range", status.isFertileRange)
        }
        val ovulation = CyclePredictor.statusFor(prediction, date("2026-06-24"))
        assertTrue("Ovulation day must be marked", ovulation.isPredictedOvulation)
        assertFalse(CyclePredictor.statusFor(prediction, date("2026-06-18")).isFertile)
        assertFalse(CyclePredictor.statusFor(prediction, date("2026-06-25")).isFertile)

        // Estimated marks never pretend to be a cycle day or phase; the log screen stays honest.
        assertEquals(null, ovulation.cycleDay)
        assertEquals(null, ovulation.phase)
    }

    @Test
    fun datesBeforeTheFirstLoggedPeriod_haveNoMarks() {
        val logs = history()
        val prediction = predict(logs)
        // The first logged period starts Jun 10, so May has no predicted marks at all.
        val may = CalendarMonthMarks.forMonth(YearMonth.of(2026, 5), logs) {
            CyclePredictor.statusFor(prediction, it)
        }
        for (marks in may.values) {
            assertFalse(marks.loggedPeriod)
            assertFalse(marks.predictedPeriod)
            assertFalse(marks.predictedOvulation)
        }
        assertEquals(DayStatus(), CyclePredictor.statusFor(prediction, date("2026-05-15")))
        assertEquals(DayStatus(), CyclePredictor.statusFor(prediction, date("2026-01-01")))
    }

    @Test
    fun refusedForecast_showsNothingInPastMonths() {
        // Three complete cycles with 21, 31 and 26 days: spread 10 days, above the 9 day limit.
        val logs = mutableMapOf<LocalDate, DayLog>()
        for (start in listOf("2026-05-01", "2026-05-22", "2026-06-22", "2026-07-18")) {
            for (day in run(date(start), 5)) {
                logs[day] = DayLog(date = day, flow = FlowLevel.MEDIUM)
            }
        }
        val prediction = predict(logs)
        assertFalse(prediction.forecastable)
        for (d in 1..30) {
            assertEquals(DayStatus(), CyclePredictor.statusFor(prediction, LocalDate.of(2026, 6, d)))
        }
        for (d in 1..31) {
            assertEquals(DayStatus(), CyclePredictor.statusFor(prediction, LocalDate.of(2026, 7, d)))
        }
    }

    @Test
    fun tooFewCycles_showsNothingInPastMonths() {
        // Only one complete cycle: below the honest forecast minimum of three.
        val logs = mutableMapOf<LocalDate, DayLog>()
        for (start in listOf("2026-10-28", "2026-11-25")) {
            for (day in run(date(start), 5)) {
                logs[day] = DayLog(date = day, flow = FlowLevel.MEDIUM)
            }
        }
        val prediction = predict(logs)
        assertFalse(prediction.forecastable)
        assertEquals(DayStatus(), CyclePredictor.statusFor(prediction, date("2026-11-10")))
        assertEquals(DayStatus(), CyclePredictor.statusFor(prediction, date("2026-12-02")))
    }

    @Test
    fun pregnantDaysInPastMonths_stayPregnantAndHideEstimates() {
        val logs = history()
        val ranges = listOf(PregnantRange(date("2026-06-18"), date("2026-06-23")))
        val prediction = predict(logs, ranges)
        assertTrue(prediction.forecastable)
        for (d in 18..23) {
            val day = LocalDate.of(2026, 6, d)
            val status = CyclePredictor.statusFor(prediction, day)
            assertTrue("$day must be pregnant", status.isPregnant)
            assertFalse(status.isFertile)
            assertFalse(status.isPredictedOvulation)
            assertFalse(status.isPredictedPeriod)
        }
        // Pregnant days in the past are never counted as an estimated period either.
        val october = CalendarMonthMarks.forMonth(YearMonth.of(2026, 10), logs) {
            CyclePredictor.statusFor(prediction, it)
        }
        assertTrue(october.getValue(date("2026-10-01")).predictedPeriod)
    }

    @Test
    fun completedCycleBeforeRecordedStart_showsNoPredictedPeriod() {
        val logs = history()
        val prediction = predict(logs)
        // The June 10 cycle ended with the recorded July 8 start (28 days). July 7 was the
        // expected start, but the real period began on July 8, so no predicted period or
        // period range may stay on July 7 or earlier in that cycle.
        for (d in 1..7) {
            val status = CyclePredictor.statusFor(prediction, LocalDate.of(2026, 7, d))
            assertFalse("Jul $d must not be a predicted period", status.isPredictedPeriod)
            assertFalse("Jul $d must not be in a period estimate range", status.isPeriodRange)
        }
        // A missed-log gap still shows the expected period, for example October 1 to 3.
        assertTrue(CyclePredictor.statusFor(prediction, date("2026-10-01")).isPredictedPeriod)
        assertTrue(CyclePredictor.statusFor(prediction, date("2026-10-03")).isPredictedPeriod)
    }

    @Test
    fun recordedPeriodDaysInPastMonths_staySolidAndWinOverEstimates() {
        val logs = history()
        val prediction = predict(logs)
        val july = CalendarMonthMarks.forMonth(YearMonth.of(2026, 7), logs) {
            CyclePredictor.statusFor(prediction, it)
        }
        for (d in 8..12) {
            val day = LocalDate.of(2026, 7, d)
            val marks = july.getValue(day)
            assertTrue("Jul $d must stay recorded", marks.loggedPeriod)
            assertEquals(FlowLevel.MEDIUM, marks.flow)
            assertFalse("Recorded days do not show as predicted", marks.predictedPeriod)
            assertFalse("No dotted outline on a recorded day", CyclePredictor.statusFor(prediction, day).isPredictedPeriod)
        }
    }
}
