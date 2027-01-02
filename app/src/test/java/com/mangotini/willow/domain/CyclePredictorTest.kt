package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CyclePredictorTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private fun run(start: LocalDate, length: Int): List<LocalDate> =
        (0 until length).map { start.plusDays(it.toLong()) }

    private fun startsAt(vararg pairs: Pair<String, Int>): Set<LocalDate> =
        pairs.flatMap { (start, length) -> run(date(start), length) }.toSet()

    private val profile = CycleProfile(
        lastPeriodStart = date("2026-03-01"),
        averageCycleLength = 28,
        periodLength = 5,
        lutealPhase = 14
    )

    /**
     * Steady logged history: [complete] complete cycles of 28 days (each period 5 days) followed
     * by a last period start at [lastStart]. Enough for the honest forecast rule to allow a date.
     */
    private fun steadyHistory(lastStart: LocalDate, complete: Int = 3): Set<LocalDate> =
        (0..complete).flatMap { back ->
            run(lastStart.minusDays(28L * (complete - back)), 5)
        }.toSet()

    // ---------------------------------------------------------------- period runs and history

    @Test
    fun periodRuns_groupsOnlyConsecutiveDays() {
        val days = listOf(
            date("2026-03-01"), date("2026-03-02"), date("2026-03-03"),
            date("2026-03-10"), date("2026-03-11")
        )
        val runs = CyclePredictor.periodRuns(days.shuffled())
        assertEquals(2, runs.size)
        assertEquals(run(date("2026-03-01"), 3), runs[0])
        assertEquals(run(date("2026-03-10"), 2), runs[1])
    }

    @Test
    fun periodRuns_emptyInputGivesNoRuns() {
        assertTrue(CyclePredictor.periodRuns(emptyList()).isEmpty())
    }

    @Test
    fun buildCycles_computesLengthsAndPeriods() {
        val periodDays = startsAt(
            "2026-01-01" to 5,
            "2026-01-29" to 4,
            "2026-02-27" to 5
        )
        val cycles = CyclePredictor.buildCycles(periodDays)
        assertEquals(3, cycles.size)

        assertEquals(date("2026-01-01"), cycles[0].start)
        assertEquals(5, cycles[0].periodLengthDays)
        assertEquals(28, cycles[0].cycleLengthDays)
        assertEquals(date("2026-01-28"), cycles[0].endInclusive)

        assertEquals(date("2026-01-29"), cycles[1].start)
        assertEquals(4, cycles[1].periodLengthDays)
        assertEquals(29, cycles[1].cycleLengthDays)
        assertEquals(date("2026-02-26"), cycles[1].endInclusive)

        assertEquals(date("2026-02-27"), cycles[2].start)
        assertEquals(5, cycles[2].periodLengthDays)
        assertNull(cycles[2].cycleLengthDays)
        assertNull(cycles[2].endInclusive)
    }

    @Test
    fun flowLevel_onlyLightMediumHeavyArePeriodDays() {
        assertFalse(FlowLevel.SPOTTING.isPeriod)
        assertTrue(FlowLevel.LIGHT.isPeriod)
        assertTrue(FlowLevel.MEDIUM.isPeriod)
        assertTrue(FlowLevel.HEAVY.isPeriod)
    }

    @Test
    fun dayLog_hasAnythingReflectsContent() {
        assertFalse(DayLog(date("2026-03-01")).hasAnything)
        assertFalse(DayLog(date("2026-03-01"), note = "   ").hasAnything)
        assertTrue(DayLog(date("2026-03-01"), flow = FlowLevel.LIGHT).hasAnything)
        assertTrue(DayLog(date("2026-03-01"), symptoms = setOf("Cramps")).hasAnything)
        assertTrue(DayLog(date("2026-03-01"), waterMl = 250).hasAnything)
        assertFalse(DayLog(date("2026-03-01"), waterMl = 0).hasAnything)
    }

    // ---------------------------------------------------------------- prediction without history

    @Test
    fun predict_withoutHistory_usesProfileSettings() {
        val prediction = CyclePredictor.predict(profile, emptyList(), date("2026-03-04"))

        assertEquals(date("2026-03-01"), prediction.cycleStart)
        assertEquals(4, prediction.cycleDay)
        assertEquals(Phase.PERIOD, prediction.phase)
        assertEquals(28, prediction.effectiveCycleLength)
        assertEquals(5, prediction.effectivePeriodLength)
        assertEquals(date("2026-03-05"), prediction.currentPeriodEnd)
        assertEquals(date("2026-03-15"), prediction.ovulation)
        assertEquals(date("2026-03-10"), prediction.fertileStart)
        assertEquals(date("2026-03-15"), prediction.fertileEnd)
        assertEquals(date("2026-03-29"), prediction.nextPeriodStart)
        assertEquals(date("2026-04-02"), prediction.nextPeriodEnd)
        assertEquals(25L, prediction.daysUntilNextPeriod)
        assertEquals(11L, prediction.daysUntilOvulation)
        assertFalse(prediction.isLate)
        assertEquals(0, prediction.lateDays)
        assertEquals(FertilityBand.OUTSIDE_WINDOW, prediction.fertilityBand)
        assertEquals(0, prediction.insights.cycleCount)
        assertNull(prediction.insights.averageCycleLength)
        assertNull(prediction.insights.variationDays)
        assertNull(prediction.insights.isRegular)
        assertTrue(prediction.cycles.isEmpty())
    }

    @Test
    fun predict_phaseBoundariesAcrossTheWholeCycle() {
        // Period days: 1-5, core fertile window: 10-15, ovulation: 15, luteal after that.
        // The qualitative band is higher-fertility estimate in the core window, possible in the
        // wider conservative range (here Mar 6 to Mar 21), and outside window elsewhere.
        val cases = listOf(
            Triple("2026-03-05", Phase.PERIOD, FertilityBand.OUTSIDE_WINDOW),
            Triple("2026-03-06", Phase.FOLLICULAR, FertilityBand.POSSIBLE),
            Triple("2026-03-09", Phase.FOLLICULAR, FertilityBand.POSSIBLE),
            Triple("2026-03-10", Phase.OVULATION, FertilityBand.HIGHER_ESTIMATE),
            Triple("2026-03-14", Phase.OVULATION, FertilityBand.HIGHER_ESTIMATE),
            Triple("2026-03-15", Phase.OVULATION, FertilityBand.HIGHER_ESTIMATE),
            Triple("2026-03-16", Phase.LUTEAL, FertilityBand.POSSIBLE),
            Triple("2026-03-17", Phase.LUTEAL, FertilityBand.POSSIBLE),
            Triple("2026-03-28", Phase.LUTEAL, FertilityBand.OUTSIDE_WINDOW)
        )
        for ((today, phase, band) in cases) {
            val prediction = CyclePredictor.predict(profile, emptyList(), date(today))
            assertEquals("phase on $today", phase, prediction.phase)
            assertEquals("band on $today", band, prediction.fertilityBand)
            assertFalse("late on $today", prediction.isLate)
        }
    }

    @Test
    fun predict_ovulationDayAndCountdowns() {
        val onOvulation = CyclePredictor.predict(profile, emptyList(), date("2026-03-15"))
        assertEquals(0L, onOvulation.daysUntilOvulation)
        assertEquals(14L, onOvulation.daysUntilNextPeriod)
        assertEquals(15, onOvulation.cycleDay)

        val dayAfter = CyclePredictor.predict(profile, emptyList(), date("2026-03-16"))
        assertEquals(-1L, dayAfter.daysUntilOvulation)
        assertEquals(13L, dayAfter.daysUntilNextPeriod)
    }

    @Test
    fun predict_periodExpectedTodayIsNotLate() {
        val prediction = CyclePredictor.predict(profile, emptyList(), date("2026-03-29"))
        assertEquals(0L, prediction.daysUntilNextPeriod)
        assertFalse(prediction.isLate)
        assertEquals(0, prediction.lateDays)
        assertEquals(29, prediction.cycleDay)
        assertEquals(Phase.LUTEAL, prediction.phase)
    }

    @Test
    fun predict_periodPastPredictedDateIsLate() {
        // A steady logged history keeps the forecast allowed, so the late flow still works.
        val prediction = CyclePredictor.predict(profile, steadyHistory(date("2026-03-01")), date("2026-03-30"))
        assertTrue(prediction.forecastable)
        assertTrue(prediction.isLate)
        assertEquals(1, prediction.lateDays)
        assertEquals(-1L, prediction.daysUntilNextPeriod)
        assertEquals(30, prediction.cycleDay)
        assertEquals(Phase.LUTEAL, prediction.phase)
        assertEquals(date("2026-03-29"), prediction.nextPeriodStart)
    }

    @Test
    fun predict_clampsOutOfRangeSettings() {
        val longProfile = CycleProfile(date("2026-01-01"), averageCycleLength = 60, periodLength = 0, lutealPhase = 30)
        val long = CyclePredictor.predict(longProfile, emptyList(), date("2026-01-03"))
        assertEquals(45, long.effectiveCycleLength)
        assertEquals(1, long.effectivePeriodLength)
        assertEquals(date("2026-01-01").plusDays(29), long.ovulation)
        assertEquals(Phase.FOLLICULAR, long.phase)

        val shortProfile = CycleProfile(date("2026-01-01"), averageCycleLength = 10, periodLength = 20, lutealPhase = 5)
        val short = CyclePredictor.predict(shortProfile, emptyList(), date("2026-01-03"))
        assertEquals(20, short.effectiveCycleLength)
        assertEquals(10, short.effectivePeriodLength)
        assertEquals(date("2026-01-11"), short.ovulation)
        assertEquals(Phase.PERIOD, short.phase)
    }

    @Test
    fun predict_ovulationAlwaysStaysInsideShortCycle() {
        // 20 day cycle, luteal 14 leaves only 6 days before ovulation, so luteal is trimmed to 13.
        val shortCycle = CycleProfile(date("2026-01-01"), averageCycleLength = 20, periodLength = 5, lutealPhase = 14)
        val prediction = CyclePredictor.predict(shortCycle, emptyList(), date("2026-01-02"))
        assertEquals(date("2026-01-08"), prediction.ovulation)
        assertEquals(date("2026-01-21"), prediction.nextPeriodStart)
    }

    // ---------------------------------------------------------------- prediction with history

    @Test
    fun predict_withHistory_usesAverageOfLoggedCycles() {
        // Cycle starts: Jan 1, Jan 30 (+29), Feb 28 (+29), Mar 30 (+30). Periods are 5 days.
        val periodDays = startsAt(
            "2026-01-01" to 5,
            "2026-01-30" to 5,
            "2026-02-28" to 5,
            "2026-03-30" to 5
        )
        val oldProfile = profile.copy(lastPeriodStart = date("2026-03-01"))
        val prediction = CyclePredictor.predict(oldProfile, periodDays, date("2026-04-05"))

        // Average of 29, 29 and 30 is 29.33, which rounds to 29.
        assertEquals(date("2026-03-30"), prediction.cycleStart)
        assertEquals(29, prediction.effectiveCycleLength)
        assertEquals(5, prediction.effectivePeriodLength)
        assertEquals(7, prediction.cycleDay)
        assertEquals(Phase.FOLLICULAR, prediction.phase)
        assertEquals(date("2026-04-14"), prediction.ovulation)
        assertEquals(date("2026-04-09"), prediction.fertileStart)
        assertEquals(date("2026-04-28"), prediction.nextPeriodStart)
        assertEquals(23L, prediction.daysUntilNextPeriod)

        assertEquals(29, prediction.insights.averageCycleLength)
        assertEquals(5, prediction.insights.averagePeriodLength)
        assertEquals(1, prediction.insights.variationDays)
        assertEquals(true, prediction.insights.isRegular)
        assertEquals(4, prediction.insights.cycleCount)
        assertEquals(4, prediction.cycles.size)
        assertEquals(date("2026-03-30"), prediction.cycles.first().start)
        assertNull(prediction.cycles.first().cycleLengthDays)
    }

    @Test
    fun predict_withHistory_usesOnlyLastSixCycleLengths() {
        // Starts: Jan 1, Feb 5 (+35), Mar 12 (+35), Apr 16 (+35), May 12 (+26), Jun 7 (+26), Jul 3 (+26), Jul 29 (+26).
        val periodDays = startsAt(
            "2025-01-01" to 3,
            "2025-02-05" to 3,
            "2025-03-12" to 3,
            "2025-04-16" to 3,
            "2025-05-12" to 3,
            "2025-06-07" to 3,
            "2025-07-03" to 3,
            "2025-07-29" to 3
        )
        val oldProfile = CycleProfile(date("2025-01-01"), 28, 5, 14)
        val prediction = CyclePredictor.predict(oldProfile, periodDays, date("2025-08-10"))

        // Seven lengths exist: 35, 35, 35, 26, 26, 26, 26. The oldest 35 is outside the window.
        // The last six are 35, 35, 26, 26, 26, 26: their median is 26 (the mean would be 29).
        assertEquals(date("2025-07-29"), prediction.cycleStart)
        assertEquals(26, prediction.effectiveCycleLength)
        assertEquals(3, prediction.effectivePeriodLength)
        assertEquals(date("2025-08-10"), prediction.ovulation)
        assertEquals(date("2025-08-05"), prediction.fertileStart)
        assertEquals(date("2025-08-24"), prediction.nextPeriodStart)
        assertEquals(13, prediction.cycleDay)
        assertEquals(Phase.OVULATION, prediction.phase)

        assertEquals(8, prediction.insights.cycleCount)
        assertEquals(26, prediction.insights.averageCycleLength)
        assertEquals(3, prediction.insights.averagePeriodLength)
        assertEquals(9, prediction.insights.variationDays)
        assertEquals(false, prediction.insights.isRegular)
    }

    @Test
    fun predict_prefersNewerLoggedPeriodStartOverProfile() {
        val periodDays = run(date("2026-03-01"), 5).toSet()
        val oldProfile = profile.copy(lastPeriodStart = date("2026-01-01"))
        val prediction = CyclePredictor.predict(oldProfile, periodDays, date("2026-03-10"))

        assertEquals(date("2026-03-01"), prediction.cycleStart)
        assertEquals(10, prediction.cycleDay)
        assertEquals(Phase.OVULATION, prediction.phase)
        // One logged run has no following start, so the profile cycle length is still used.
        assertEquals(28, prediction.effectiveCycleLength)
        assertEquals(5, prediction.effectivePeriodLength)
        assertNull(prediction.insights.averageCycleLength)
        assertNull(prediction.insights.variationDays)
    }

    @Test
    fun predict_keepsNewerProfileStartWhenLogsAreOlder() {
        val periodDays = run(date("2026-01-01"), 5).toSet()
        val newProfile = profile.copy(lastPeriodStart = date("2026-03-01"))
        val prediction = CyclePredictor.predict(newProfile, periodDays, date("2026-03-04"))
        assertEquals(date("2026-03-01"), prediction.cycleStart)
        assertEquals(4, prediction.cycleDay)
    }

    @Test
    fun predict_spottingOnlyDoesNotCreateACycle() {
        val log = DayLog(date("2026-03-20"), flow = FlowLevel.SPOTTING)
        val periodDays = listOf(log).filter { it.isPeriodDay }.map { it.date }
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-03-21"))
        assertEquals(date("2026-03-01"), prediction.cycleStart)
        assertEquals(0, prediction.insights.cycleCount)
        assertTrue(prediction.cycles.isEmpty())
    }

    @Test
    fun predict_ignoresImpossibleCycleLengthsFromHistory() {
        // Two runs 100 days apart are treated as an outlier, so the profile length is used.
        val periodDays = startsAt("2026-01-01" to 5, "2026-04-11" to 5)
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-04-20"))
        assertEquals(date("2026-04-11"), prediction.cycleStart)
        assertEquals(28, prediction.effectiveCycleLength)
        assertNull(prediction.insights.averageCycleLength)
        // Two period runs exist, but the 100 day gap is not a usable cycle length.
        assertEquals(2, prediction.insights.cycleCount)
    }

    // ---------------------------------------------------------------- calendar status

    @Test
    fun statusFor_currentCycleMarksPeriodFertileAndOvulation() {
        val prediction = CyclePredictor.predict(profile, steadyHistory(date("2026-03-01")), date("2026-03-04"))

        // Before the first logged cycle start there are no marks at all. The cycle before the
        // Mar 1 period ended with that recorded start, so Feb 28 gets no predicted period or
        // period range: a stale prediction never sits before the latest recorded period.
        assertEquals(DayStatus(), CyclePredictor.statusFor(prediction, date("2025-12-06")))
        val feb28 = CyclePredictor.statusFor(prediction, date("2026-02-28"))
        assertFalse(feb28.isPeriodRange)
        assertFalse(feb28.isPredictedPeriod)

        val day4 = CyclePredictor.statusFor(prediction, date("2026-03-04"))
        assertTrue(day4.isPredictedPeriod)
        assertFalse(day4.isFertile)
        assertFalse(day4.isPredictedOvulation)
        assertEquals(4, day4.cycleDay)
        assertEquals(Phase.PERIOD, day4.phase)

        val day6 = CyclePredictor.statusFor(prediction, date("2026-03-06"))
        assertFalse(day6.isPredictedPeriod)
        assertFalse(day6.isFertile)
        assertEquals(Phase.FOLLICULAR, day6.phase)

        val day10 = CyclePredictor.statusFor(prediction, date("2026-03-10"))
        assertTrue(day10.isFertile)
        assertFalse(day10.isPredictedOvulation)
        assertEquals(Phase.OVULATION, day10.phase)

        val day15 = CyclePredictor.statusFor(prediction, date("2026-03-15"))
        assertTrue(day15.isFertile)
        assertTrue(day15.isPredictedOvulation)
        assertEquals(15, day15.cycleDay)

        val day16 = CyclePredictor.statusFor(prediction, date("2026-03-16"))
        assertFalse(day16.isFertile)
        assertFalse(day16.isPredictedOvulation)
        assertEquals(Phase.LUTEAL, day16.phase)
    }

    @Test
    fun statusFor_futureCyclesRollForward() {
        val prediction = CyclePredictor.predict(profile, steadyHistory(date("2026-03-01")), date("2026-03-04"))

        val nextDay1 = CyclePredictor.statusFor(prediction, date("2026-03-29"))
        assertTrue(nextDay1.isPredictedPeriod)
        assertEquals(1, nextDay1.cycleDay)
        assertEquals(Phase.PERIOD, nextDay1.phase)

        val nextDay5 = CyclePredictor.statusFor(prediction, date("2026-04-02"))
        assertTrue(nextDay5.isPredictedPeriod)
        assertEquals(5, nextDay5.cycleDay)

        val nextDay6 = CyclePredictor.statusFor(prediction, date("2026-04-03"))
        assertFalse(nextDay6.isPredictedPeriod)
        assertEquals(6, nextDay6.cycleDay)

        val nextFertileStart = CyclePredictor.statusFor(prediction, date("2026-04-07"))
        assertTrue(nextFertileStart.isFertile)
        assertFalse(nextFertileStart.isPredictedOvulation)
        assertEquals(10, nextFertileStart.cycleDay)

        val nextOvulation = CyclePredictor.statusFor(prediction, date("2026-04-12"))
        assertTrue(nextOvulation.isFertile)
        assertTrue(nextOvulation.isPredictedOvulation)
        assertEquals(15, nextOvulation.cycleDay)
        assertEquals(Phase.OVULATION, nextOvulation.phase)

        val nextDayAfter = CyclePredictor.statusFor(prediction, date("2026-04-13"))
        assertFalse(nextDayAfter.isFertile)
        assertEquals(Phase.LUTEAL, nextDayAfter.phase)
    }

    @Test
    fun statusFor_farFutureHasNoPrediction() {
        val prediction = CyclePredictor.predict(profile, steadyHistory(date("2026-03-01")), date("2026-03-04"))
        assertEquals(DayStatus(), CyclePredictor.statusFor(prediction, date("2028-03-01")))
    }

    @Test
    fun statusFor_latePeriodTodayStaysInCurrentCycle() {
        val prediction = CyclePredictor.predict(profile, steadyHistory(date("2026-03-01")), date("2026-04-10"))
        assertTrue(prediction.forecastable)
        assertTrue(prediction.isLate)
        assertEquals(12, prediction.lateDays)

        val lateToday = CyclePredictor.statusFor(prediction, date("2026-04-10"))
        assertEquals(41, lateToday.cycleDay)
        assertFalse(lateToday.isPredictedPeriod)
        assertFalse(lateToday.isFertile)
        assertEquals(Phase.LUTEAL, lateToday.phase)

        // Future dates still use the rolling forecast for the next predicted cycle.
        val tomorrow = CyclePredictor.statusFor(prediction, date("2026-04-11"))
        assertEquals(14, tomorrow.cycleDay)
        assertTrue(tomorrow.isFertile)
        assertFalse(tomorrow.isPredictedOvulation)
    }

    @Test
    fun newPeriodOnDec30_clearsDec29PredictionAndMovesNextPeriodAndFertileWindow() {
        // Steady 28 day history ending with a period start on Dec 1. The next period is
        // expected on Dec 29.
        val starts = listOf(
            "2026-04-21", "2026-05-19", "2026-06-16", "2026-07-14",
            "2026-08-11", "2026-09-08", "2026-10-06", "2026-11-03", "2026-12-01"
        )
        val history = starts.flatMap { run(date(it), 5) }.toSet()
        val cycleProfile = CycleProfile(
            lastPeriodStart = date("2026-12-01"),
            averageCycleLength = 28,
            periodLength = 5,
            lutealPhase = 14
        )
        val before = CyclePredictor.predict(cycleProfile, history, date("2026-12-30"))
        assertEquals("The old cycle predicts Dec 29 before the new period is logged", date("2026-12-29"), before.nextPeriodStart)
        assertTrue(before.isLate)

        // Log the new period on Dec 30, with the following days auto-filled as period days.
        val withNewPeriod = history + run(date("2026-12-30"), 5)
        val after = CyclePredictor.predict(cycleProfile, withNewPeriod, date("2026-12-30"))
        assertTrue(after.forecastable)
        assertEquals(date("2026-12-30"), after.cycleStart)
        assertEquals(28, after.effectiveCycleLength)
        assertEquals(date("2027-01-27"), after.nextPeriodStart)
        assertEquals(date("2027-01-08"), after.fertileStart)
        assertEquals(date("2027-01-13"), after.fertileEnd)

        // No predicted period or period range stays on 29 Dec or any earlier day.
        var day = date("2026-12-01")
        while (!day.isAfter(date("2026-12-29"))) {
            val status = CyclePredictor.statusFor(after, day)
            assertFalse("$day must not be a predicted period day", status.isPredictedPeriod)
            assertFalse("$day must not be in a period estimate range", status.isPeriodRange)
            day = day.plusDays(1)
        }

        // The next predicted period and fertile window start from the new period.
        assertTrue(CyclePredictor.statusFor(after, date("2027-01-27")).isPredictedPeriod)
        assertTrue(CyclePredictor.statusFor(after, date("2027-01-08")).isFertile)
        assertFalse(CyclePredictor.statusFor(after, date("2027-01-07")).isFertile)

        // Removing the new period puts the prediction back on the old cycle.
        val removed = CyclePredictor.predict(cycleProfile, history, date("2026-12-30"))
        assertEquals(date("2026-12-01"), removed.cycleStart)
        assertEquals(date("2026-12-29"), removed.nextPeriodStart)
        assertTrue(removed.isLate)
    }

    @Test
    fun predict_worksAcrossYearBoundary() {
        val newYearProfile = CycleProfile(date("2025-12-20"), 28, 5, 14)
        val history = steadyHistory(date("2025-12-20"))
        val prediction = CyclePredictor.predict(newYearProfile, history, date("2025-12-31"))

        assertEquals(12, prediction.cycleDay)
        assertEquals(Phase.OVULATION, prediction.phase)
        assertEquals(date("2026-01-03"), prediction.ovulation)
        assertEquals(date("2025-12-29"), prediction.fertileStart)
        assertEquals(date("2026-01-17"), prediction.nextPeriodStart)
        assertEquals(17L, prediction.daysUntilNextPeriod)

        val newYearDay = CyclePredictor.statusFor(prediction, date("2026-01-01"))
        assertTrue(newYearDay.isFertile)
        assertEquals(13, newYearDay.cycleDay)
    }
}
