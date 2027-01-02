package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for urgent-symptom routing, care levels, named sources and the safety caveat. */
class UrgentRoutingTest {

    @Test
    fun heavy_bleeding_with_each_red_flag_routes_to_emergency() {
        listOf(
            UrgentInput(veryHeavyBleeding = true, dizziness = true),
            UrgentInput(veryHeavyBleeding = true, chestPain = true),
            UrgentInput(veryHeavyBleeding = true, breathlessness = true)
        ).forEach { input ->
            val result = UrgentRouting.evaluate(input)
            val match = result.matches.single { it.topic == UrgentTopic.HEAVY_BLEEDING }
            assertEquals(CareLevel.EMERGENCY, match.level)
            assertTrue(match.sourceName.contains("NHS"))
            assertTrue(match.sourceUrl.startsWith("https://"))
        }
    }

    @Test
    fun heavy_bleeding_without_a_red_flag_does_not_route() {
        val result = UrgentRouting.evaluate(UrgentInput(veryHeavyBleeding = true))
        assertFalse(result.hasMatch)
    }

    @Test
    fun possible_pregnancy_with_bleeding_or_pain_routes_to_same_day_care() {
        listOf(
            UrgentInput(possiblePregnancy = true, pregnancyBleedingOrPain = true),
            UrgentInput(possiblePregnancy = true, pregnancyBleedingOrPain = true, dizziness = true)
        ).forEach { input ->
            val match = UrgentRouting.evaluate(input).matches.single { it.topic == UrgentTopic.POSSIBLE_PREGNANCY }
            assertEquals(CareLevel.SAME_DAY, match.level)
            assertNotNull(match.sourceName)
        }
    }

    @Test
    fun possible_pregnancy_with_each_red_flag_routes_to_emergency() {
        listOf(
            UrgentInput(possiblePregnancy = true, pregnancyBleedingOrPain = true, fainting = true),
            UrgentInput(possiblePregnancy = true, pregnancyBleedingOrPain = true, shoulderPain = true),
            UrgentInput(possiblePregnancy = true, pregnancyBleedingOrPain = true, suddenSeverePain = true)
        ).forEach { input ->
            val match = UrgentRouting.evaluate(input).matches.single { it.topic == UrgentTopic.POSSIBLE_PREGNANCY }
            assertEquals(CareLevel.EMERGENCY, match.level)
            assertTrue(match.advice.contains("ectopic") || match.advice.isNotBlank())
        }
    }

    @Test
    fun red_flag_without_possible_pregnancy_does_not_route() {
        val result = UrgentRouting.evaluate(UrgentInput(fainting = true, shoulderPain = true, suddenSeverePain = true))
        assertFalse(result.hasMatch)
    }

    @Test
    fun thoughts_of_self_harm_route_to_crisis_support_with_source() {
        val result = UrgentRouting.evaluate(UrgentInput(selfHarmThoughts = true))
        val match = result.matches.single { it.topic == UrgentTopic.SELF_HARM }
        assertEquals(CareLevel.CRISIS_SUPPORT, match.level)
        assertTrue(match.sourceName.contains("NHS"))
        assertTrue(match.sourceUrl.startsWith("https://"))
    }

    @Test
    fun every_result_carries_the_no_match_caveat() {
        assertTrue(UrgentRouting.evaluate(UrgentInput()).caveat.isNotBlank())
        assertTrue(UrgentRouting.evaluate(UrgentInput(selfHarmThoughts = true)).caveat.contains("No match does not mean safe"))
        assertTrue(UrgentRouting.noMatchNote().contains("No match does not mean safe"))
    }

    @Test
    fun multiple_rules_can_match_and_emergency_is_highest() {
        val result = UrgentRouting.evaluate(
            UrgentInput(veryHeavyBleeding = true, dizziness = true, possiblePregnancy = true, pregnancyBleedingOrPain = true, selfHarmThoughts = true)
        )
        assertEquals(3, result.matches.size)
        assertEquals(CareLevel.EMERGENCY, result.highestLevel)
    }
}
