package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Tests for the 2.1.0 forecast rules: median and MAD range, stale-history and expired-anchor
 * guards, context-aware widening, and the plain caution lines.
 */
class NewForecastRulesTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private fun run(start: LocalDate, length: Int): List<LocalDate> =
        (0 until length).map { start.plusDays(it.toLong()) }

    /** Consecutive period starts spaced by [lengths] (oldest first) plus a final start. */
    private fun history(lastStart: LocalDate, vararg lengths: Int, periodDays: Int = 5): Set<LocalDate> {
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

    // ---------------------------------------------------------------- median and MAD

    @Test
    fun cycleLength_isTheMedianNotTheMean() {
        // Kept lengths: 26, 26, 26, 26, 35, 35. The mean would be 29, the median is 26.
        val prediction = CyclePredictor.predict(
            profile,
            history(date("2026-07-29"), 26, 26, 26, 26, 35, 35, periodDays = 4),
            date("2026-08-05")
        )
        assertEquals(26, prediction.effectiveCycleLength)
        assertEquals(26, prediction.insights.averageCycleLength)
        assertEquals(date("2026-08-24"), prediction.nextPeriodStart)
    }

    @Test
    fun rangeHalfWidth_usesMadAndP80PlusTwoDays() {
        // All the same: no spread, so the minimum half-width of 2 days applies.
        assertEquals(2, CyclePredictor.rangeHalfWidth(listOf(28, 28, 28)))
        // 27, 29, 30 around median 29: residuals 2, 1, 0. 1.4826 x MAD(1) = 1.48; p80 = 2.
        // ceil(2) + 2 = 4.
        assertEquals(4, CyclePredictor.rangeHalfWidth(listOf(27, 29, 30)))
        // 21, 33 around median 27: residuals 6, 6. 1.4826 x 6 = 8.9, p80 = 6, spread 8.9.
        // ceil(8.9) + 2 = 11.
        assertEquals(11, CyclePredictor.rangeHalfWidth(listOf(21, 33)))
        // Never more than 14 days each side.
        assertEquals(14, CyclePredictor.rangeHalfWidth(listOf(20, 45)))
    }

    @Test
    fun steadyHistory_givesATwoDayHalfWidthRange() {
        val prediction = CyclePredictor.predict(
            profile,
            history(date("2026-04-01"), 27, 27, 27, periodDays = 1),
            date("2026-04-02")
        )
        assertTrue(prediction.forecastable)
        assertEquals(27, prediction.effectiveCycleLength)
        assertEquals(25, prediction.cycleLengthEarliest)
        assertEquals(29, prediction.cycleLengthLatest)
        assertEquals(date("2026-04-26"), prediction.nextPeriodEarliest)
        assertEquals(date("2026-04-28"), prediction.nextPeriodStart)
        assertEquals(date("2026-04-30"), prediction.nextPeriodLatest)
        assertEquals("Likely between 26 and 30 April", ForecastWording.periodRangeLine(prediction))
        assertEquals("Most likely 28 Apr", ForecastWording.mostLikelyLine(prediction))
    }

    // ---------------------------------------------------------------- context-aware widening

    @Test
    fun contextWidening_hasTheSizesFromTheReport() {
        assertEquals(0, CyclePredictor.contextWideningDays(CycleContext.NONE))
        assertEquals(4, CyclePredictor.contextWideningDays(CycleContext.IRREGULAR))
        assertEquals(5, CyclePredictor.contextWideningDays(CycleContext.PCOS))
        assertEquals(6, CyclePredictor.contextWideningDays(CycleContext.PERIMENOPAUSE))
    }

    @Test
    fun contextWidening_addsDaysSaysWhyAndStaysCappedAt14() {
        val steady = history(date("2026-04-01"), 27, 27, 27, periodDays = 1)

        val none = CyclePredictor.predict(profile, steady, date("2026-04-02"))
        val irregular = CyclePredictor.predict(profile.copy(cycleContext = CycleContext.IRREGULAR), steady, date("2026-04-02"))
        val pcos = CyclePredictor.predict(profile.copy(cycleContext = CycleContext.PCOS), steady, date("2026-04-02"))
        val peri = CyclePredictor.predict(profile.copy(cycleContext = CycleContext.PERIMENOPAUSE), steady, date("2026-04-02"))

        assertEquals(2, none.cycleLengthLatest - none.effectiveCycleLength)
        assertEquals(6, irregular.cycleLengthLatest - irregular.effectiveCycleLength)
        assertEquals(7, pcos.cycleLengthLatest - pcos.effectiveCycleLength)
        assertEquals(8, peri.cycleLengthLatest - peri.effectiveCycleLength)
        assertTrue(pcos.explanation.contains("PCOS"))
        assertTrue(pcos.explanation.contains("5 days wider"))
        assertTrue(irregular.explanation.contains("4 days wider"))
        assertTrue(peri.explanation.contains("6 days wider"))
        assertFalse(none.explanation.contains("wider"))

        // Wide spread plus a context is capped at 14 days each side.
        val wide = history(date("2026-04-01"), 21, 35, 30, periodDays = 1)
        val capped = CyclePredictor.predict(profile.copy(cycleContext = CycleContext.PERIMENOPAUSE), wide, date("2026-04-02"))
        assertEquals(14, capped.cycleLengthLatest - capped.effectiveCycleLength)
    }

    @Test
    fun contextDoesNotBypassTheVariationRefusal() {
        // Spread 10 days: still refused, with the context set or not.
        val periodDays = history(date("2026-04-01"), 21, 31, 26, periodDays = 3)
        val prediction = CyclePredictor.predict(
            profile.copy(cycleContext = CycleContext.PCOS),
            periodDays,
            date("2026-04-05")
        )
        assertFalse(prediction.forecastable)
        assertFalse(prediction.isLate)
        assertTrue(ForecastWording.refusalReason(prediction).orEmpty().contains("varied by 10 days"))
    }

    // ---------------------------------------------------------------- stale history

    @Test
    fun staleHistory_withholdsCycleDayAndForecastAfter90Days() {
        val steady = history(date("2026-03-01"), 28, 28, 28)
        // Mar 1 + 90 days = May 30: still shown (forecast withdrawn earlier by expiry).
        val at90 = CyclePredictor.predict(profile, steady, date("2026-05-30"))
        assertFalse(at90.staleHistory)
        assertEquals(91, at90.cycleDay)

        // Mar 1 + 91 days = May 31: stale.
        val at91 = CyclePredictor.predict(profile, steady, date("2026-05-31"))
        assertTrue(at91.staleHistory)
        assertFalse(at91.forecastable)
        assertFalse(at91.isLate)
        assertNull(at91.cycleDay)
        assertEquals(DayStatus(), CyclePredictor.statusFor(at91, at91.nextPeriodStart))
        assertEquals(
            "Your last logged period started more than 90 days ago. Log a new period date to see a forecast.",
            ForecastWording.refusalReason(at91)
        )
        assertEquals(
            "Log your most recent period date on Today or in the calendar.",
            ForecastWording.refusalHelp(at91)
        )
        // A new period date brings the forecast back.
        val fresh = CyclePredictor.predict(profile, steady + run(date("2026-05-31"), 5), date("2026-06-02"))
        assertFalse(fresh.staleHistory)
        assertTrue(fresh.forecastable)
        assertEquals(3, fresh.cycleDay)
    }

    @Test
    fun cycleDayNeverCountsOnTo300Days() {
        val steady = history(date("2026-03-01"), 28, 28, 28)
        val far = CyclePredictor.predict(profile, steady, date("2026-12-31"))
        assertTrue(far.staleHistory)
        assertNull(far.cycleDay)
        assertFalse(far.forecastable)
    }

    // ---------------------------------------------------------------- expired anchor

    @Test
    fun forecastExpires_afterUpperBoundPlus21Days() {
        // Steady 28-day history with 5-day periods from Mar 1: upper bound of the next period
        // window is Mar 31 + 4 days = Apr 4. Plus 21 days = Apr 25.
        val steady = history(date("2026-03-01"), 28, 28, 28)

        val lastDay = CyclePredictor.predict(profile, steady, date("2026-04-25"))
        assertTrue(lastDay.forecastable)
        assertTrue(lastDay.isLate)
        assertFalse(lastDay.forecastExpired)
        assertNotNull(lastDay.cycleDay)

        val expired = CyclePredictor.predict(profile, steady, date("2026-04-26"))
        assertFalse(expired.forecastable)
        assertTrue(expired.forecastExpired)
        assertFalse(expired.isLate)
        assertEquals(0, expired.lateDays)
        assertEquals(DayStatus(), CyclePredictor.statusFor(expired, expired.nextPeriodStart))
        assertEquals(
            "Your last predicted period window ended more than 21 days ago. Log a new period date to see a forecast.",
            ForecastWording.refusalReason(expired)
        )
    }

    @Test
    fun lateCautionLine_isPresentOnTheRefusalAndLateStrings() {
        assertEquals(
            "A late estimate is not a diagnosis.",
            com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.caution_late_not_diagnosis)
        )
        assertEquals(
            "Missing days are never treated as symptom-free.",
            com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.patterns_missing_days_note)
        )
    }

    @Test
    fun clinicFooter_hasTheMissingDaysCaution() {
        val steady = history(date("2026-03-01"), 28, 28, 28)
        val prediction = CyclePredictor.predict(profile, steady, date("2026-03-04"))
        val report = ClinicSummary.build(Goal.TRACK_CYCLE, prediction, emptyList(), date("2026-03-04"))
        assertTrue(report.footer.contains("Missing days are never treated as symptom-free."))
    }
}
