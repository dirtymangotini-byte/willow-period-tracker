package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Tests for the honest forecast rule (1.6.0): no predicted date when history is too thin or too
 * variable, range-first wording, and Recorded/Estimated labelling in the clinician text.
 */
class ForecastHonestyTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private fun run(start: LocalDate, length: Int): List<LocalDate> =
        (0 until length).map { start.plusDays(it.toLong()) }

    /**
     * Period days for consecutive period starts spaced by [lengths] (oldest first) plus a final
     * start at [lastStart]. Each period is [periodDays] days long.
     */
    private fun history(lastStart: LocalDate, vararg lengths: Int, periodDays: Int = 3): Set<LocalDate> {
        var cursor = lastStart
        val starts = mutableListOf(lastStart)
        for (length in lengths.reversed()) {
            cursor = cursor.minusDays(length.toLong())
            starts.add(cursor)
        }
        return starts.flatMap { run(it, periodDays) }.toSet()
    }

    private val profile = CycleProfile(
        lastPeriodStart = date("2026-03-01"),
        averageCycleLength = 28,
        periodLength = 5,
        lutealPhase = 14
    )

    // ---------------------------------------------------------------- refusal: too little history

    @Test
    fun fewerThanThreeCycles_refusesAndExposesNoPredictedDate() {
        // Jan 4 -> Feb 1 (+28) -> Mar 1 (+28): two complete cycles only.
        val prediction = CyclePredictor.predict(profile, history(date("2026-03-01"), 28, 28), date("2026-03-10"))

        assertFalse(prediction.forecastable)
        assertEquals(2, prediction.blockedCyclesLogged)
        assertEquals(1, prediction.blockedCyclesNeeded)
        assertEquals(0, prediction.variationDays)
        assertFalse("Refused forecast is never late", prediction.isLate)
        assertEquals(0, prediction.lateDays)

        // No predicted marks anywhere: not on the predicted period day, not in the fertile window.
        assertEquals(DayStatus(), CyclePredictor.statusFor(prediction, prediction.nextPeriodStart))
        assertEquals(false to false, CyclePredictor.rangeFlags(prediction, prediction.nextPeriodStart))
        val fertileDay = prediction.cycleStart.plusDays(10)
        val fertileStatus = CyclePredictor.statusFor(prediction, fertileDay)
        assertFalse(fertileStatus.isFertile)
        assertFalse(fertileStatus.isFertileRange)
        assertFalse(fertileStatus.isPredictedPeriod)
        assertFalse(fertileStatus.isPredictedOvulation)

        assertEquals(
            "Willow cannot predict your next period yet. You have 2 complete cycles logged, and 3 are needed.",
            ForecastWording.refusalReason(prediction)
        )
        val help = ForecastWording.refusalHelp(prediction).orEmpty()
        assertTrue(help.startsWith("Log the start of each period."))
        assertTrue(help.contains("1"))
    }

    @Test
    fun noCyclesAtAll_refusesWithThePlainNoHistorySentence() {
        val prediction = CyclePredictor.predict(profile, emptyList(), date("2026-03-05"))

        assertFalse(prediction.forecastable)
        assertEquals(0, prediction.blockedCyclesLogged)
        assertEquals(3, prediction.blockedCyclesNeeded)
        assertEquals(
            "Willow cannot predict your next period yet. Log the start of your period to get an estimate.",
            ForecastWording.refusalReason(prediction)
        )
        val help = ForecastWording.refusalHelp(prediction).orEmpty()
        assertTrue(help.startsWith("Log the start of each period."))
        assertTrue(help.contains("3"))
        assertEquals(
            "Next period: Willow cannot predict it yet. Willow cannot predict your next period yet. Log the start of your period to get an estimate.",
            ForecastWording.clinicianNextPeriodLine(prediction)
        )
    }

    @Test
    fun refusedForecast_isNeverLateEvenWhenTodayIsPastTheOldEstimate() {
        // Two complete cycles give an average, but the rule refuses a date. Past the old estimate
        // the app must not claim a period is late.
        val prediction = CyclePredictor.predict(
            profile,
            history(date("2026-03-01"), 28, 28),
            date("2026-05-01")
        )
        assertFalse(prediction.forecastable)
        assertFalse(prediction.isLate)
        assertEquals(0, prediction.lateDays)
        assertEquals(DayStatus(), CyclePredictor.statusFor(prediction, date("2026-03-29")))
    }

    // ---------------------------------------------------------------- refusal: too variable

    @Test
    fun cyclesVaryingMoreThanNineDays_refuseWithTheVariationSentence() {
        // Lengths 21, 31, 26: spread 10 days.
        val periodDays = history(date("2026-04-01"), 21, 31, 26)
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-04-05"))

        assertFalse(prediction.forecastable)
        assertEquals(3, prediction.blockedCyclesLogged)
        assertEquals(0, prediction.blockedCyclesNeeded)
        assertEquals(10, prediction.variationDays)
        assertEquals(
            "Willow cannot predict your next period yet. Your last 3 cycles varied by 10 days.",
            ForecastWording.refusalReason(prediction)
        )
        assertEquals(
            "Log the start of each period. Your cycles need to vary by no more than 9 days before Willow can show a date.",
            ForecastWording.refusalHelp(prediction)
        )
        // No predicted day anywhere, and a past estimate never turns into "late".
        assertEquals(DayStatus(), CyclePredictor.statusFor(prediction, prediction.nextPeriodStart))
        assertFalse(prediction.isLate)
        val late = CyclePredictor.predict(profile, periodDays, date("2026-05-05"))
        assertFalse(late.forecastable)
        assertFalse(late.isLate)
        assertEquals(
            "Next period: Willow cannot predict it yet. Willow cannot predict your next period yet. Your last 3 cycles varied by 10 days.",
            ForecastWording.clinicianNextPeriodLine(late)
        )
    }

    @Test
    fun variationBoundary_nineDaysIsAllowed_tenDaysIsRefused() {
        // 35 - 26 = 9 days: allowed.
        val nine = CyclePredictor.predict(profile, history(date("2026-06-01"), 26, 35, 30), date("2026-06-05"))
        assertTrue(nine.forecastable)
        assertEquals(9, nine.variationDays)
        assertNull(ForecastWording.refusalReason(nine))
        assertNull(ForecastWording.refusalHelp(nine))

        // 36 - 26 = 10 days: refused.
        val ten = CyclePredictor.predict(profile, history(date("2026-06-01"), 26, 36, 30), date("2026-06-05"))
        assertFalse(ten.forecastable)
        assertEquals(10, ten.variationDays)
        assertTrue(ForecastWording.refusalReason(ten).orEmpty().contains("varied by 10 days"))
    }

    // ---------------------------------------------------------------- allowed forecast wording

    @Test
    fun steadyCycles_allowForecast_rangeFirstThenMostLikely_sameMonth() {
        // Three 27-day cycles with one-day periods: start Apr 1, average 27, range 26..28.
        // Next period: earliest Apr 27, most likely Apr 28, latest Apr 29 (all in April).
        val prediction = CyclePredictor.predict(
            profile,
            history(date("2026-04-01"), 27, 27, 27, periodDays = 1),
            date("2026-04-02")
        )

        assertTrue(prediction.forecastable)
        assertEquals(3, prediction.blockedCyclesLogged)
        assertEquals(0, prediction.blockedCyclesNeeded)
        assertEquals(0, prediction.variationDays)
        assertEquals(date("2026-04-27"), prediction.nextPeriodEarliest)
        assertEquals(date("2026-04-28"), prediction.nextPeriodStart)
        assertEquals(date("2026-04-29"), prediction.nextPeriodLatest)

        assertEquals("Likely between 27 and 29 April", ForecastWording.periodRangeLine(prediction))
        assertEquals("Most likely 28 Apr", ForecastWording.mostLikelyLine(prediction))
        assertEquals(
            "Next period: likely between 27 Apr and 29 Apr. Most likely 28 Apr. Estimated.",
            ForecastWording.clinicianNextPeriodLine(prediction)
        )
        // Range leads, the single most likely date comes after it.
        val rangeIndex = ForecastWording.clinicianNextPeriodLine(prediction).indexOf("likely between")
        val likelyIndex = ForecastWording.clinicianNextPeriodLine(prediction).indexOf("Most likely")
        assertTrue(rangeIndex in 0 until likelyIndex)
        assertTrue(ForecastWording.clinicianNextPeriodLine(prediction).endsWith("Estimated."))
    }

    @Test
    fun steadyCycles_crossMonthRangeUsesBothMonths() {
        // Three 28-day cycles with 5-day periods from Mar 1: range Mar 28..Apr 3, most likely Mar 29.
        val prediction = CyclePredictor.predict(
            profile,
            history(date("2026-03-01"), 28, 28, 28, periodDays = 5),
            date("2026-03-04")
        )

        assertTrue(prediction.forecastable)
        assertEquals(date("2026-03-28"), prediction.nextPeriodEarliest)
        assertEquals(date("2026-03-29"), prediction.nextPeriodStart)
        assertEquals(date("2026-04-03"), prediction.nextPeriodLatest)
        assertEquals("Likely between 28 Mar and 3 Apr", ForecastWording.periodRangeLine(prediction))
        assertEquals("Most likely 29 Mar", ForecastWording.mostLikelyLine(prediction))
    }

    @Test
    fun latePeriodFlow_stillWorksWhenForecastIsAllowed() {
        // Steady history ending Mar 1; next period most likely Mar 29. Today Mar 30 is one day late.
        val prediction = CyclePredictor.predict(profile, history(date("2026-03-01"), 28, 28, 28), date("2026-03-30"))

        assertTrue(prediction.forecastable)
        assertTrue(prediction.isLate)
        assertEquals(1, prediction.lateDays)
        assertEquals(-1L, prediction.daysUntilNextPeriod)
        assertNull(ForecastWording.refusalReason(prediction))
        assertNull(ForecastWording.refusalHelp(prediction))
        // Today stays in the current cycle while late: no predicted period mark on today.
        val todayStatus = CyclePredictor.statusFor(prediction, date("2026-03-30"))
        assertFalse(todayStatus.isPredictedPeriod)
        assertFalse(todayStatus.isFertile)
    }
}
