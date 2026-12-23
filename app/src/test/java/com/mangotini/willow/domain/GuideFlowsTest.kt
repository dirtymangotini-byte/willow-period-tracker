package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for the fixed, rule-based guide flows. No AI and no network are involved. */
class GuideFlowsTest {

    @Test
    fun thereAreFourFlows_eachWithTwoOrThreeQuestions() {
        assertEquals(listOf("late", "heavy", "irregular", "pain"), GuideFlows.flows.map { it.id })
        for (flow in GuideFlows.flows) {
            assertTrue("${flow.id} needs 2 or 3 questions", flow.questions.size in 2..3)
            assertTrue(flow.summary.isNotBlank())
            for (question in flow.questions) {
                assertTrue("${question.id} needs at least 2 options", question.options.size >= 2)
                assertTrue(question.options.distinct().size == question.options.size)
            }
            assertTrue("${flow.id} must link to NHS guidance", flow.source.url.contains("nhs.uk"))
        }
    }

    @Test
    fun completeness_needsEveryQuestionAnsweredInRange() {
        val flow = GuideFlows.late
        val empty = emptyMap<String, Int>()
        assertFalse(GuideFlows.isComplete(flow, empty))
        val partial = mapOf("sex" to 0, "test" to 0)
        assertFalse(GuideFlows.isComplete(flow, partial))
        val full = mapOf("sex" to 0, "test" to 0, "late" to 1)
        assertTrue(GuideFlows.isComplete(flow, full))
        val outOfRange = mapOf("sex" to 0, "test" to 9, "late" to 0)
        assertFalse(GuideFlows.isComplete(flow, outOfRange))
    }

    @Test
    fun everyOutcome_hasMeaningWatchAndSeeGp() {
        for (flow in GuideFlows.flows) {
            // Try every single-answer combination; each flow has at most 3^3 = 27.
            val size = flow.questions.fold(1) { acc, q -> acc * q.options.size }
            for (mask in 0 until size) {
                var rest = mask
                val answers = mutableMapOf<String, Int>()
                for (q in flow.questions) {
                    answers[q.id] = rest % q.options.size
                    rest /= q.options.size
                }
                val outcome = flow.outcome(answers)
                assertTrue("Empty title in ${flow.id}", outcome.title.isNotBlank())
                assertTrue("Empty meaning in ${flow.id}", outcome.meaning.isNotEmpty())
                assertTrue("Empty watch in ${flow.id}", outcome.watch.isNotEmpty())
                assertTrue("Empty seeGp in ${flow.id}", outcome.seeGp.isNotEmpty())
                assertTrue("No source in ${flow.id}", outcome.source.url.startsWith("https://"))
                // The same answers always give the same answer.
                assertEquals(outcome, flow.outcome(answers))
            }
        }
    }

    @Test
    fun lateFlow_positiveTestIsUrgentAndPointsToCare() {
        val outcome = GuideFlows.late.outcome(mapOf("sex" to 0, "test" to 2, "late" to 1))
        assertEquals("A positive pregnancy test", outcome.title)
        assertTrue(outcome.urgent)
        assertTrue(outcome.watch.joinedToString().contains("GP or midwife"))
    }

    @Test
    fun lateFlow_noPregnancyRiskMentionsOtherCauses() {
        val outcome = GuideFlows.late.outcome(mapOf("sex" to 1, "test" to 0, "late" to 0))
        assertFalse(outcome.urgent)
        val text = (outcome.meaning + outcome.seeGp).joinedToString()
        assertTrue(text.contains("stress"))
        assertTrue(text.contains("35 days"))
    }

    @Test
    fun lateFlow_veryLateNegativeTestSendsYouToGp() {
        val outcome = GuideFlows.late.outcome(mapOf("sex" to 0, "test" to 1, "late" to 2))
        assertTrue(outcome.seeGp.joinedToString().contains("more than 2 weeks late"))
        val text = (outcome.meaning + outcome.watch).joinedToString()
        assertTrue(text.contains("retest") || text.contains("pregnancy"))
    }

    @Test
    fun heavyFlow_frequentChangesOrLongBleedingFlagsHeavy() {
        val heavy = GuideFlows.heavy.outcome(mapOf("change" to 0, "length" to 0, "tired" to 0))
        assertTrue(heavy.title.contains("may be heavy"))
        assertTrue(heavy.seeGp.joinedToString().contains("1 to 2 hours"))
        assertTrue(heavy.seeGp.joinedToString().contains("iron"))

        val longOnly = GuideFlows.heavy.outcome(mapOf("change" to 2, "length" to 1, "tired" to 0))
        assertTrue(longOnly.title.contains("may be heavy"))

        val typical = GuideFlows.heavy.outcome(mapOf("change" to 1, "length" to 0, "tired" to 0))
        assertTrue(typical.title.contains("usual range"))
        assertTrue(typical.seeGp.joinedToString().contains("changes suddenly"))
    }

    @Test
    fun heavyFlow_tirednessAddsAnIronCheck() {
        val outcome = GuideFlows.heavy.outcome(mapOf("change" to 1, "length" to 0, "tired" to 1))
        assertTrue(outcome.meaning.joinedToString().contains("iron"))
        assertTrue(outcome.seeGp.joinedToString().contains("iron levels"))
    }

    @Test
    fun irregularFlow_variationAndLongCyclesPointToGp() {
        val varies = GuideFlows.irregular.outcome(mapOf("spread" to 2, "length" to 0, "other" to 0))
        assertTrue(varies.title.contains("vary more than usual"))
        assertTrue(varies.seeGp.joinedToString().contains("35 days apart"))

        val regular = GuideFlows.irregular.outcome(mapOf("spread" to 0, "length" to 0, "other" to 0))
        assertTrue(regular.title.contains("fairly regular"))
        assertFalse(regular.meaning.joinedToString().contains("PCOS"))
    }

    @Test
    fun irregularFlow_hairAndAcneMentionPcos() {
        val outcome = GuideFlows.irregular.outcome(mapOf("spread" to 1, "length" to 1, "other" to 1))
        assertTrue(outcome.meaning.joinedToString().contains("PCOS"))
        assertTrue(outcome.seeGp.joinedToString().contains("blood test"))
    }

    @Test
    fun painFlow_stoppingDailyLifeOrNoReliefIsFlagged() {
        val bad = GuideFlows.pain.outcome(mapOf("stops" to 0, "relief" to 2, "other" to 0))
        assertTrue(bad.title.contains("deserves a check"))
        assertTrue(bad.seeGp.joinedToString().contains("Endometriosis"))

        val mild = GuideFlows.pain.outcome(mapOf("stops" to 1, "relief" to 0, "other" to 0))
        assertTrue(mild.title.contains("manageable"))
    }

    @Test
    fun painFlow_otherPainIsAlwaysWorthMentioning() {
        val outcome = GuideFlows.pain.outcome(mapOf("stops" to 1, "relief" to 0, "other" to 1))
        assertTrue(outcome.meaning.joinedToString().lowercase().contains("pain during or after sex"))
    }

    @Test
    fun flowById_findsFlowsAndIgnoresUnknownIds() {
        assertNotNull(GuideFlows.flowById("heavy"))
        assertEquals(null, GuideFlows.flowById("nope"))
    }

    private fun List<String>.joinedToString(): String = joinToString(" ")
}
