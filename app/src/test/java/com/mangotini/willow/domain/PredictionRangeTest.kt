package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for prediction ranges, plain-English explanations and irregular cycles. */
class PredictionRangeTest {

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

    /** Steady logged history: 3 complete cycles of [length] days ending with a start at [lastStart]. */
    private fun steadyHistory(lastStart: LocalDate, length: Int = 28): Set<LocalDate> =
        (0..3).flatMap { back ->
            run(lastStart.minusDays(length.toLong() * (3 - back)), 5)
        }.toSet()

    @Test
    fun noHistory_rangeSurroundsTheSettingAndSaysSo() {
        val prediction = CyclePredictor.predict(profile, emptyList(), date("2026-01-10"))

        assertEquals(PredictionCertainty.SETTINGS, prediction.certainty)
        assertEquals(26, prediction.cycleLengthEarliest)
        assertEquals(30, prediction.cycleLengthLatest)
        // Cycle starts Jan 1, so the next period could start Jan 27 to Jan 31.
        assertEquals(date("2026-01-27"), prediction.nextPeriodEarliest)
        assertEquals(date("2026-02-04"), prediction.nextPeriodLatest)
        assertEquals(date("2026-01-29"), prediction.nextPeriodStart)
        // Conservative window: ovulation sits 10 to 16 days before the next-period window, which
        // starts Jan 27 to Jan 31. Earliest ovulation Jan 11, latest Jan 21; the fertile range
        // runs from 5 days before the earliest ovulation (Jan 6) to the latest (Jan 21).
        assertEquals(date("2026-01-11"), prediction.ovulationEarliest)
        assertEquals(date("2026-01-21"), prediction.ovulationLatest)
        assertEquals(date("2026-01-06"), prediction.fertileEarliest)
        assertEquals(date("2026-01-21"), prediction.fertileLatest)
        assertTrue(prediction.explanation.startsWith("Based on your settings: 28 day cycle"))
        assertEquals(0, prediction.cyclesUsed)
        assertNull(prediction.irregularNote)
        // The range is never a single day.
        assertTrue(prediction.nextPeriodEarliest.isBefore(prediction.nextPeriodLatest))
    }

    @Test
    fun steadyHistory_explainsTheAverageAndGivesATightRange() {
        // Starts Jan 1, Jan 29 (+28), Feb 26 (+28), Mar 27 (+29): kept lengths 28, 28, 29.
        val periodDays = startsAt(
            "2026-01-01" to 4,
            "2026-01-29" to 6,
            "2026-02-26" to 5,
            "2026-03-27" to 5
        )
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-04-02"))

        // Lengths 28, 28, 29: median 28; residuals 0, 0, 1 -> half-width ceil(1) + 2 = 3.
        assertEquals(PredictionCertainty.STEADY, prediction.certainty)
        assertEquals(25, prediction.cycleLengthEarliest)
        assertEquals(31, prediction.cycleLengthLatest)
        assertEquals(date("2026-04-21"), prediction.nextPeriodEarliest)
        assertEquals(date("2026-05-01"), prediction.nextPeriodLatest)
        assertEquals("Based on your last 3 cycles, averaging 28 days.", prediction.explanation)
        assertEquals(3, prediction.cyclesUsed)
        assertNull(prediction.irregularNote)
    }

    @Test
    fun varyingCycles_useShortestAndLongestAndShowVariableCertainty() {
        // Lengths 27, 29, 30 -> spread 3 days, variation 3. Median 29; residuals 2, 1, 0 ->
        // half-width ceil(2) + 2 = 4.
        val periodDays = startsAt(
            "2026-01-01" to 5,
            "2026-01-28" to 5,
            "2026-02-26" to 5,
            "2026-03-28" to 5
        )
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-04-02"))

        assertEquals(PredictionCertainty.VARIABLE, prediction.certainty)
        assertEquals(25, prediction.cycleLengthEarliest)
        assertEquals(33, prediction.cycleLengthLatest)
        assertEquals(date("2026-04-22"), prediction.nextPeriodEarliest)
        assertEquals(date("2026-05-04"), prediction.nextPeriodLatest)
        assertEquals(29, prediction.effectiveCycleLength)
        assertTrue(prediction.explanation.startsWith("Based on your last 3 cycles, averaging 29 days."))
        assertNull(prediction.irregularNote)
    }

    @Test
    fun irregularCycles_giveAWideRangeAndAClearNote() {
        // Lengths 21 and 33 -> variation 12 days, well above the usual 7.
        val periodDays = startsAt(
            "2026-01-01" to 5,
            "2026-01-22" to 5,
            "2026-02-24" to 5
        )
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-03-01"))

        // Median 27; residuals 6, 6 -> half-width ceil(8.9) + 2 = 11 -> 20..38 after clamping.
        assertEquals(PredictionCertainty.IRREGULAR, prediction.certainty)
        assertEquals(20, prediction.cycleLengthEarliest)
        assertEquals(38, prediction.cycleLengthLatest)
        assertEquals(27, prediction.effectiveCycleLength)
        // Only two complete cycles were logged, so the honest forecast rule refuses a date.
        assertFalse(prediction.forecastable)
        assertEquals(2, prediction.blockedCyclesLogged)
        assertEquals(1, prediction.blockedCyclesNeeded)
        assertEquals(12, prediction.variationDays)
        assertNotNull(prediction.irregularNote)
        assertTrue(prediction.irregularNote!!.contains("varied by 12 days"))
        assertTrue(prediction.irregularNote!!.contains("rough guide"))
        // The range for the next period is much wider than a normal estimate.
        val span = prediction.nextPeriodLatest.toEpochDay() - prediction.nextPeriodEarliest.toEpochDay()
        assertEquals(38 - 20 + 4L, span)
    }

    @Test
    fun longCycles_areMarkedIrregularWithANote() {
        val periodDays = startsAt(
            "2026-01-01" to 5,
            "2026-02-10" to 5,
            "2026-03-24" to 5
        )
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-04-01"))

        // Median 41; residuals 1, 1 -> half-width ceil(1.4826) + 2 = 4 -> 37..45.
        assertEquals(41, prediction.effectiveCycleLength)
        assertEquals(37, prediction.cycleLengthEarliest)
        assertEquals(45, prediction.cycleLengthLatest)
        assertEquals(PredictionCertainty.IRREGULAR, prediction.certainty)
        assertTrue(prediction.irregularNote!!.contains("outside the typical 21–35 day range"))
    }

    @Test
    fun oneCompleteCycle_isShortHistorySoSettingsAndRangeStay() {
        val periodDays = startsAt("2026-01-01" to 5, "2026-01-27" to 5)
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-02-02"))

        assertFalse(prediction.usingHistory)
        assertEquals(PredictionCertainty.SETTINGS, prediction.certainty)
        assertEquals(26, prediction.cycleLengthEarliest)
        assertEquals(30, prediction.cycleLengthLatest)
        assertEquals(0, prediction.cyclesUsed)
        assertNull(prediction.irregularNote)
        assertTrue(prediction.explanation.contains("Log 2 complete cycles"))
    }

    @Test
    fun missedLogGap_isDroppedFromTheAverageButMentionedInTheNote() {
        // Lengths 21, 21, 42 (a missed month inside the plausible range), 21 -> the 42 is dropped.
        val periodDays = startsAt(
            "2026-01-01" to 5,
            "2026-01-22" to 5,
            "2026-02-12" to 5,
            "2026-03-26" to 5,
            "2026-04-16" to 5
        )
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-04-20"))

        assertEquals(21, prediction.effectiveCycleLength)
        assertEquals(3, prediction.cyclesUsed)
        assertEquals(PredictionCertainty.STEADY, prediction.certainty)
        assertTrue(prediction.irregularNote!!.contains("missed logs"))
        assertEquals("Based on your last 3 cycles, averaging 21 days.", prediction.explanation)
    }

    @Test
    fun calendarStatus_marksTheRangeAroundTheEstimate() {
        val prediction = CyclePredictor.predict(
            profile.copy(lastPeriodStart = date("2026-03-01")),
            steadyHistory(date("2026-03-01")),
            date("2026-03-04")
        )
        assertTrue(prediction.forecastable)
        // Median 28 days widens to a 26..30 range: earliest Mar 27, core Mar 29 to Apr 2, latest Apr 4.
        val beforeCore = CyclePredictor.statusFor(prediction, date("2026-03-27"))
        assertTrue(beforeCore.isPeriodRange)
        assertFalse(beforeCore.isPredictedPeriod)

        val core = CyclePredictor.statusFor(prediction, date("2026-03-29"))
        assertTrue(core.isPredictedPeriod)
        assertTrue(core.isPeriodRange)

        val afterCore = CyclePredictor.statusFor(prediction, date("2026-04-04"))
        assertTrue(afterCore.isPeriodRange)
        assertFalse(afterCore.isPredictedPeriod)

        val outside = CyclePredictor.statusFor(prediction, date("2026-04-06"))
        assertFalse(outside.isPeriodRange)

        // Next cycle (starts Mar 29): core fertile Apr 7-12, next-period window starts Apr 24 to
        // Apr 28, so the conservative fertile range runs Apr 3 to Apr 18.
        val fertileRangeDay = CyclePredictor.statusFor(prediction, date("2026-04-03"))
        assertTrue(fertileRangeDay.isFertileRange)
        assertFalse(fertileRangeDay.isFertile)
        val fertileLatest = CyclePredictor.statusFor(prediction, date("2026-04-18"))
        assertTrue(fertileLatest.isFertileRange)
        assertFalse(fertileLatest.isFertile)
        val fertileOutside = CyclePredictor.statusFor(prediction, date("2026-04-19"))
        assertFalse(fertileOutside.isFertileRange)
    }

    @Test
    fun pastDays_neverGetRangeFlags() {
        val prediction = CyclePredictor.predict(profile, emptyList(), date("2026-03-04"))
        val yesterday = CyclePredictor.statusFor(prediction, date("2026-03-03"))
        assertFalse(yesterday.isPeriodRange)
        assertFalse(yesterday.isFertileRange)
    }
}
