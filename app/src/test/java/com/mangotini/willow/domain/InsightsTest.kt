package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for the cycle insight cards, trends and symptom-to-phase patterns. */
class InsightsTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private fun prediction(starts: List<String>, today: String): CyclePrediction {
        val periodDays = starts.map { date(it) }
        val profile = CycleProfile(lastPeriodStart = periodDays.lastOrNull() ?: date(today), averageCycleLength = 28, periodLength = 5, lutealPhase = 14)
        return CyclePredictor.predict(profile, periodDays, date(today))
    }

    private val regularStarts = listOf(
        "2026-01-01", "2026-01-29", "2026-02-26", "2026-03-26", "2026-04-23", "2026-05-21", "2026-06-18"
    )

    @Test
    fun noHistory_everyCardSaysNotEnoughPlainly() {
        val p = prediction(emptyList(), "2026-07-01")
        val cards = CycleInsightEngine.build(p, emptyList())
        assertEquals(7, cards.size)
        for (card in cards) {
            assertFalse("${card.id} should say not enough history", card.hasEnough)
            assertTrue(card.basis.isNotBlank())
        }
        val average = cards.first { it.id == "average" }
        assertTrue(average.body.contains("at least 2 complete cycles"))
    }

    @Test
    fun enoughHistory_averageShortestLongestAndBasis() {
        val p = prediction(regularStarts, "2026-07-10")
        val cards = CycleInsightEngine.build(p, emptyList())
        val average = cards.first { it.id == "average" }
        assertTrue(average.hasEnough)
        assertEquals("Based on 6 cycles.", average.basis)
        assertTrue(average.body.contains("range from 28 days to 28 days"))
        assertTrue(average.body.contains("Shortest cycle started"))
        val variation = cards.first { it.id == "variation" }
        assertTrue(variation.hasEnough)
        assertTrue(variation.title.contains("very steady"))
    }

    @Test
    fun trendWord_isPlainAndNeedsFourCycles() {
        assertEquals("not enough data", CycleInsightEngine.trendWord(listOf(28, 29, 28)))
        assertEquals("steady", CycleInsightEngine.trendWord(listOf(28, 29, 28, 29, 28, 28)))
        assertEquals("getting shorter", CycleInsightEngine.trendWord(listOf(34, 33, 30, 29, 28, 27)))
        assertEquals("getting longer", CycleInsightEngine.trendWord(listOf(26, 27, 28, 31, 32, 33)))
    }

    @Test
    fun trendCards_respectSixAndTwelveCycleRules() {
        val p = prediction(regularStarts, "2026-07-10")
        val cards = CycleInsightEngine.build(p, emptyList())
        val six = cards.first { it.id == "trend6" }
        assertTrue(six.hasEnough)
        assertTrue(six.body.contains("steady"))
        val twelve = cards.first { it.id == "trend12" }
        assertFalse("12-cycle trend needs 8 cycles", twelve.hasEnough)
        assertTrue(twelve.body.contains("needs at least 8 complete cycles"))
        assertTrue(twelve.body.contains("6 cycles so far"))
    }

    @Test
    fun periodLengthTrend_needsFourCyclesAndThenGivesAWord() {
        val p = prediction(regularStarts, "2026-07-10")
        val cards = CycleInsightEngine.build(p, emptyList())
        val period = cards.first { it.id == "periodTrend" }
        assertTrue(period.hasEnough)
        assertTrue(period.title.contains("Period length trend"))
    }

    @Test
    fun phaseGroupFor_matchesEachPartOfTheCycle() {
        val cycles = listOf(
            CycleRecord(date("2026-01-01"), 5, 28, date("2026-01-28")),
            CycleRecord(date("2026-01-29"), 5, null, null)
        )
        assertEquals(CycleInsightEngine.PHASE_PERIOD, CycleInsightEngine.phaseGroupFor(date("2026-01-03"), cycles, 28))
        assertEquals(CycleInsightEngine.PHASE_OVULATION, CycleInsightEngine.phaseGroupFor(date("2026-01-15"), cycles, 28))
        assertEquals(CycleInsightEngine.PHASE_MIDDLE, CycleInsightEngine.phaseGroupFor(date("2026-01-09"), cycles, 28))
        assertEquals(CycleInsightEngine.PHASE_BEFORE, CycleInsightEngine.phaseGroupFor(date("2026-01-26"), cycles, 28))
        assertNull("Dates before the first logged cycle are not classified", CycleInsightEngine.phaseGroupFor(date("2025-12-20"), cycles, 28))
    }

    @Test
    fun symptomCard_putsHeadachesBeforeThePeriod() {
        val p = prediction(regularStarts, "2026-07-10")
        // 23..27 Feb are the last five days of the cycle that started on 29 Jan.
        val logs = listOf(
            DayLog(date = date("2026-02-23"), symptoms = setOf("Headache")),
            DayLog(date = date("2026-02-24"), symptoms = setOf("Headache")),
            DayLog(date = date("2026-02-25"), symptoms = setOf("Headache")),
            DayLog(date = date("2026-02-26"), symptoms = setOf("Headache")),
            DayLog(date = date("2026-02-27"), symptoms = setOf("Headache")),
            DayLog(date = date("2026-02-27"), symptoms = setOf("Cramps")),
            DayLog(date = date("2026-03-26"), symptoms = setOf("Cramps"))
        )
        val cards = CycleInsightEngine.build(p, logs)
        val symptoms = cards.first { it.id == "symptoms" }
        assertTrue(symptoms.hasEnough)
        assertTrue(symptoms.body, symptoms.body.contains("Headache"))
        assertTrue(symptoms.body.contains("in the days before your period"))
    }

    @Test
    fun symptomCard_richHeadacheFieldCountsAsAFeverSymptom() {
        val p = prediction(regularStarts, "2026-07-10")
        val logs = listOf(
            DayLog(date = date("2026-02-23"), headache = 2),
            DayLog(date = date("2026-02-24"), headache = 1),
            DayLog(date = date("2026-02-25"), headache = 3)
        )
        val symptoms = CycleInsightEngine.build(p, logs).first { it.id == "symptoms" }
        assertTrue(symptoms.hasEnough)
        assertTrue(symptoms.body.contains("Headache"))
    }

    @Test
    fun rangeCheck_regularCyclesArriveInsideTheRange() {
        val p = prediction(regularStarts, "2026-07-10")
        val periodDays = regularStarts.map { date(it) }
        val check = CycleInsightEngine.rangeCheck(p, periodDays)
        // 6 complete cycles, and the first of them has no earlier history to be checked against.
        assertEquals(5, check.checked)
        assertEquals(0, check.outside)
    }

    @Test
    fun rangeCheck_aLateCycleIsCaught() {
        // Two regular 28-day cycles, then a 36-day gap, then another 28-day gap.
        val starts = listOf("2026-01-01", "2026-01-29", "2026-02-26", "2026-04-03", "2026-05-01")
        val p = prediction(starts, "2026-05-20")
        val check = CycleInsightEngine.rangeCheck(p, starts.map { date(it) })
        assertTrue(check.checked >= 2)
        assertTrue("Expected at least one late cycle", check.late >= 1)
        val card = CycleInsightEngine.build(p, starts.map { DayLog(date = date(it), flow = FlowLevel.MEDIUM) })
            .first { it.id == "range" }
        assertTrue(card.hasEnough)
        assertTrue(card.title.contains("outside the predicted range"))
        assertTrue(card.body.contains("late"))
    }

    @Test
    fun tenCycles_giveTheTwelveCycleTrendOnceThereAreEight() {
        val starts = mutableListOf(date("2025-09-04"))
        repeat(9) { starts += starts.last().plusDays(28) }
        val p = prediction(starts.map { it.toString() }, starts.last().plusDays(10).toString())
        val cards = CycleInsightEngine.build(p, starts.map { DayLog(date = it, flow = FlowLevel.MEDIUM) })
        val twelve = cards.first { it.id == "trend12" }
        assertTrue(twelve.hasEnough)
        assertTrue(twelve.basis.contains("8 cycles") || twelve.basis.contains("9 cycles"))
    }
}
