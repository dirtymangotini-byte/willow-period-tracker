package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Random

/**
 * Seeded fuzz audit: hundreds of generated histories go through the predictor and every result
 * must satisfy the honesty invariants. Any single violation fails the test with the seed, the
 * history and the broken rule in the message.
 */
class ForecastFuzzTest {

    private val seed = 20270202L
    private val histories = 600
    private val base = LocalDate.of(2024, 1, 1)

    private fun check(historyId: Int, profile: CycleProfile, periodDays: List<LocalDate>, today: LocalDate) {
        val p = CyclePredictor.predict(profile, periodDays, today)
        val tag = "history=$historyId seed=$seed"

        // 1. Range contains the estimate.
        assertTrue("$tag: earliest after estimate", !p.nextPeriodEarliest.isAfter(p.nextPeriodStart))
        assertTrue("$tag: estimate after latest", !p.nextPeriodStart.isAfter(p.nextPeriodLatest))
        val latestStart = p.nextPeriodLatest.minusDays(p.effectivePeriodLength - 1L)
        assertTrue("$tag: estimate length outside range", !p.nextPeriodStart.isAfter(latestStart))
        assertTrue(
            "$tag: effective cycle length outside range",
            p.effectiveCycleLength in p.cycleLengthEarliest..p.cycleLengthLatest
        )

        // 2. Half-width within 2 to 14 days. The estimate length is the centre; clamping at the
        // plausible 20..45 bounds can shorten one side, but the wider side is the half-width and
        // neither side may exceed 14.
        val estimateOffset = p.effectiveCycleLength
        val lowerHalf = estimateOffset - p.cycleLengthEarliest
        val upperHalf = p.cycleLengthLatest - estimateOffset
        val halfWidth = maxOf(lowerHalf, upperHalf)
        assertTrue("$tag: half-width $halfWidth (lower $lowerHalf, upper $upperHalf) outside 2..14", halfWidth in 2..14)
        assertTrue("$tag: lower side over 14", lowerHalf in 0..14)
        assertTrue("$tag: upper side over 14", upperHalf in 0..14)
        assertTrue("$tag: lower side negative", lowerHalf >= 0)
        assertTrue("$tag: upper side negative", upperHalf >= 0)

        // Conservative ovulation and fertile windows: ovulation 10 to 16 days before the
        // next-period window, fertile range = ovulation window start -5 to ovulation window end.
        assertEquals("$tag: ovulation earliest", p.nextPeriodEarliest.minusDays(16), p.ovulationEarliest)
        assertEquals("$tag: ovulation latest", latestStart.minusDays(10), p.ovulationLatest)
        assertTrue("$tag: ovulation window inverted", !p.ovulationEarliest.isAfter(p.ovulationLatest))
        assertEquals("$tag: fertile earliest", p.ovulationEarliest.minusDays(5), p.fertileEarliest)
        assertEquals("$tag: fertile latest", p.ovulationLatest, p.fertileLatest)

        // 3. Refusal rule: fewer than three complete plausible cycles, or variation over 9 days.
        if (!p.forecastable) {
            val quiet = CyclePredictor.statusFor(p, today.plusDays(1))
            assertFalse("$tag: refused forecast marks period", quiet.isPredictedPeriod || quiet.isPeriodRange)
            assertFalse("$tag: refused forecast marks fertile", quiet.isFertile || quiet.isFertileRange)
            assertFalse("$tag: refused forecast marks ovulation", quiet.isPredictedOvulation)
            assertNull("$tag: refused forecast has a cycle day", quiet.cycleDay)
        }
        if (p.blockedCyclesLogged < CyclePredictor.MIN_FORECAST_CYCLES) {
            assertFalse("$tag: forecast with too few cycles", p.forecastable)
        }
        if (p.blockedCyclesLogged >= CyclePredictor.MIN_FORECAST_CYCLES &&
            p.variationDays > CyclePredictor.MAX_FORECAST_VARIATION_DAYS
        ) {
            assertFalse("$tag: forecast with variation over 9 days", p.forecastable)
        }
        if (p.forecastable) {
            assertEquals("$tag: blocked cycles needed", 0, p.blockedCyclesNeeded)
            assertTrue("$tag: variation over 9 days", p.variationDays <= CyclePredictor.MAX_FORECAST_VARIATION_DAYS)
            assertTrue("$tag: fewer than three cycles", p.blockedCyclesLogged >= CyclePredictor.MIN_FORECAST_CYCLES)
        }
        if (p.isLate) assertTrue("$tag: late without a forecast", p.forecastable)

        // 4. No forecast on stale history, and no cycle day above the plausible maximum.
        val daysSinceStart = ChronoUnit.DAYS.between(p.cycleStart, today).toInt()
        if (daysSinceStart > CyclePredictor.STALE_HISTORY_DAYS) {
            assertTrue("$tag: not stale after $daysSinceStart days", p.staleHistory)
            assertFalse("$tag: forecast on stale history", p.forecastable)
            assertNull("$tag: cycle day on stale history", p.cycleDay)
        } else {
            assertFalse("$tag: stale before 90 days", p.staleHistory)
            assertEquals("$tag: cycle day wrong", daysSinceStart + 1, p.cycleDay)
            assertTrue(
                "$tag: cycle day ${p.cycleDay} above plausible maximum",
                p.cycleDay!! in 1..CyclePredictor.MAX_PLAUSIBLE_CYCLE_DAY
            )
        }
        if (p.cycleDay != null) {
            assertTrue(
                "$tag: cycle day above plausible maximum",
                p.cycleDay!! <= CyclePredictor.MAX_PLAUSIBLE_CYCLE_DAY
            )
        }
    }

    @Test
    fun hundredsOfSeededHistoriesHaveZeroViolations() {
        val rng = Random(seed)
        val contexts = CycleContext.values()
        var forecastable = 0
        var refusedByCount = 0
        var refusedByVariation = 0
        var stale = 0
        var late = 0

        for (id in 0 until histories) {
            val cycleCount = rng.nextInt(8) // 0 to 7 period starts
            val periodDays = mutableListOf<LocalDate>()
            var cursor = base.plusDays(rng.nextInt(20).toLong())
            val starts = mutableListOf<LocalDate>()
            repeat(cycleCount) { i ->
                starts += cursor
                val periodLength = 1 + rng.nextInt(8)
                repeat(periodLength) { d -> periodDays += cursor.plusDays(d.toLong()) }
                // Gaps include very short and very long cycles so the refusal and clamp rules run.
                val gap = when {
                    rng.nextInt(10) == 0 -> 60 + rng.nextInt(30)
                    rng.nextInt(10) == 0 -> 15 + rng.nextInt(5)
                    else -> 24 + rng.nextInt(12)
                }
                cursor = cursor.plusDays(gap.toLong() + if (i == cycleCount - 1) rng.nextInt(4) else 0)
            }
            val profile = CycleProfile(
                lastPeriodStart = starts.firstOrNull() ?: base,
                averageCycleLength = 20 + rng.nextInt(26),
                periodLength = 1 + rng.nextInt(10),
                lutealPhase = 10 + rng.nextInt(7),
                learnFromHistory = rng.nextInt(5) != 0,
                cycleContext = contexts[rng.nextInt(contexts.size)]
            )
            val last = starts.lastOrNull() ?: profile.lastPeriodStart
            val today = last.plusDays(rng.nextInt(126).toLong())

            val p = CyclePredictor.predict(profile, periodDays, today)
            if (!p.forecastable) {
                if (p.blockedCyclesLogged < CyclePredictor.MIN_FORECAST_CYCLES) refusedByCount++
                else if (p.variationDays > CyclePredictor.MAX_FORECAST_VARIATION_DAYS) refusedByVariation++
                if (p.staleHistory) stale++
            } else {
                forecastable++
            }
            if (p.isLate) late++
            check(id, profile, periodDays, today)
        }

        // The generated set must actually exercise every branch.
        assertTrue("Too few forecastable histories: $forecastable", forecastable >= 50)
        assertTrue("Too few count refusals: $refusedByCount", refusedByCount >= 50)
        assertTrue("Too few variation refusals: $refusedByVariation", refusedByVariation >= 20)
        assertTrue("Too few stale histories: $stale", stale >= 20)
        assertTrue("Too few late forecasts: $late", late >= 10)
    }
}
