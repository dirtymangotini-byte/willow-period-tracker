package com.mangotini.willow.domain

import com.mangotini.willow.data.BackupCodec
import com.mangotini.willow.data.BackupParseResult
import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.data.UserProfile
import com.mangotini.willow.data.ProfileRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Pregnant date ranges: predictions stay off inside them and they survive backup. */
class PregnantRangeTest {

    private val today = LocalDate.of(2026, 6, 20)
    private val profile = CycleProfile(lastPeriodStart = LocalDate.of(2026, 5, 20), averageCycleLength = 28, periodLength = 5)

    private fun periodDays(from: LocalDate, count: Int): List<LocalDate> =
        (0 until count).map { from.plusDays(it.toLong()) }

    /** Steady logged history: 3 complete 28-day cycles ending with a start at [lastStart]. */
    private fun steadyHistory(lastStart: LocalDate): List<LocalDate> =
        (0..3).flatMap { back -> periodDays(lastStart.minusDays(28L * (3 - back)), 5) }

    @Test
    fun contains_includesBothEndsAndOngoing() {
        val closed = PregnantRange(LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 20))
        assertTrue(closed.contains(LocalDate.of(2026, 1, 10)))
        assertTrue(closed.contains(LocalDate.of(2026, 1, 20)))
        assertFalse(closed.contains(LocalDate.of(2026, 1, 21)))
        assertFalse(closed.contains(LocalDate.of(2026, 1, 9)))
        val ongoing = PregnantRange(LocalDate.of(2026, 1, 10), null)
        assertTrue(ongoing.contains(LocalDate.of(2030, 5, 1)))
        assertFalse(ongoing.contains(LocalDate.of(2026, 1, 9)))
    }

    @Test
    fun invalidRangeWithEndBeforeStartIsRejected() {
        assertEquals(null, PregnantRange.of(LocalDate.of(2026, 2, 10), LocalDate.of(2026, 2, 1)))
        assertEquals(PregnantRange(LocalDate.of(2026, 2, 10), null), PregnantRange.of(LocalDate.of(2026, 2, 10), null))
    }

    @Test
    fun predictedPeriodFertileWindowAndOvulationAreOffInsidePregnantDays() {
        // Next period would fall around 17 June; make 10..25 June pregnant.
        val ranges = listOf(PregnantRange(LocalDate.of(2026, 6, 10), LocalDate.of(2026, 6, 25)))
        val prediction = CyclePredictor.predict(profile, periodDays(LocalDate.of(2026, 5, 20), 5), today, ranges)
        for (offset in 10..25) {
            val date = LocalDate.of(2026, 6, offset)
            val status = CyclePredictor.statusFor(prediction, date)
            assertTrue("$date should be pregnant", status.isPregnant)
            assertFalse("$date must not be a predicted period", status.isPredictedPeriod)
            assertFalse("$date must not be fertile", status.isFertile)
            assertFalse("$date must not be predicted ovulation", status.isPredictedOvulation)
            assertFalse(status.isPeriodRange)
            assertFalse(status.isFertileRange)
        }
    }

    @Test
    fun pregnantDaysAreNotCountedAsLate() {
        // Steady history ending 1 May with a 28 day cycle: expected next on 29 May. Still no period on 20 June.
        val lateProfile = CycleProfile(lastPeriodStart = LocalDate.of(2026, 5, 1), averageCycleLength = 28, periodLength = 5)
        val history = steadyHistory(LocalDate.of(2026, 5, 1))
        val noRanges = CyclePredictor.predict(lateProfile, history, today)
        assertTrue(noRanges.forecastable)
        assertTrue(noRanges.isLate)
        val ranges = listOf(PregnantRange(LocalDate.of(2026, 5, 25), null))
        val withPregnancy = CyclePredictor.predict(lateProfile, history, today, ranges)
        assertFalse(withPregnancy.isLate)
        assertEquals(0, withPregnancy.lateDays)
    }

    @Test
    fun pregnantDaysStayInTheDataAndOtherDaysStillPredict() {
        // Steady 28-day history ending 20 May so the honest forecast rule allows a prediction.
        val logs = steadyHistory(LocalDate.of(2026, 5, 20))
        val ranges = listOf(PregnantRange(LocalDate.of(2026, 6, 10), LocalDate.of(2026, 6, 25)))
        val prediction = CyclePredictor.predict(profile, logs, today, ranges)
        assertEquals(ranges, prediction.pregnantRanges)
        assertTrue(prediction.forecastable)
        // A day outside the range still has its normal prediction status.
        val outside = CyclePredictor.statusFor(prediction, LocalDate.of(2026, 5, 21))
        assertFalse(outside.isPregnant)
        assertEquals(2, outside.cycleDay)
        // Logged period days are untouched: 4 runs of 5 days, May 20 to May 24 included.
        assertEquals(20, logs.size)
        assertEquals(5, logs.count { !it.isBefore(LocalDate.of(2026, 5, 20)) && !it.isAfter(LocalDate.of(2026, 5, 24)) })
    }

    @Test
    fun pregnantRangeRoundTripsThroughBackup() {
        val logs = periodDays(LocalDate.of(2026, 5, 20), 5).map { DayLog(date = it, flow = FlowLevel.MEDIUM) }
        val ranges = listOf(
            PregnantRange(LocalDate.of(2024, 1, 10), LocalDate.of(2024, 9, 1)),
            PregnantRange(LocalDate.of(2026, 6, 10), null)
        )
        val json = BackupCodec.encode(
            UserProfile(onboarded = true, lastPeriodStart = LocalDate.of(2026, 5, 20)),
            ReminderSettings(),
            logs,
            ranges
        )
        val parsed = BackupCodec.decode(json)
        assertTrue(parsed is BackupParseResult.Success)
        val data = (parsed as BackupParseResult.Success).data
        assertEquals(ranges, data.pregnantRanges)
        assertEquals(5, data.logs.size)
    }

    @Test
    fun oldBackupWithoutPregnantRangesStillOpens() {
        val json = BackupCodec.encode(
            UserProfile(onboarded = true, lastPeriodStart = LocalDate.of(2026, 5, 20)),
            ReminderSettings(),
            listOf(DayLog(date = LocalDate.of(2026, 5, 20), flow = FlowLevel.LIGHT))
        )
        val parsed = BackupCodec.decode(json)
        assertTrue(parsed is BackupParseResult.Success)
        assertEquals(emptyList<PregnantRange>(), (parsed as BackupParseResult.Success).data.pregnantRanges)
    }

    @Test
    fun profileRepositoryRangeEncodingRoundTrips() {
        val ranges = listOf(
            PregnantRange(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31)),
            PregnantRange(LocalDate.of(2026, 2, 2), null)
        )
        val text = ProfileRepository.encodePregnantRanges(ranges)
        assertEquals(ranges, ProfileRepository.decodePregnantRanges(text))
        assertEquals(emptyList<PregnantRange>(), ProfileRepository.decodePregnantRanges(null))
    }
}
