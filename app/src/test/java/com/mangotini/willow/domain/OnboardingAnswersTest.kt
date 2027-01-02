package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OnboardingAnswersTest {

    @Test
    fun defaultAnswersKeepContextNeutral() {
        val answers = OnboardingAnswers()
        assertEquals(CycleContext.NONE, answers.cycleContext())
        assertEquals(CycleRegularity.UNSURE, answers.regularity)
        assertEquals(OnboardingContraception.PREFER_NOT_TO_SAY, answers.contraception)
        assertFalse(answers.ageConfirmed)
    }

    @Test
    fun regularCyclesKeepContextNeutral() {
        val answers = OnboardingAnswers(regularity = CycleRegularity.REGULAR)
        assertEquals(CycleContext.NONE, answers.cycleContext())
    }

    @Test
    fun irregularRegularityWidensContext() {
        val answers = OnboardingAnswers(regularity = CycleRegularity.IRREGULAR)
        assertEquals(CycleContext.IRREGULAR, answers.cycleContext())
    }

    @Test
    fun irregularConditionWidensContext() {
        val answers = OnboardingAnswers(conditions = setOf(OnboardingCondition.IRREGULAR_CYCLES))
        assertEquals(CycleContext.IRREGULAR, answers.cycleContext())
    }

    @Test
    fun pcosConditionWinsOverIrregular() {
        val answers = OnboardingAnswers(
            regularity = CycleRegularity.IRREGULAR,
            conditions = setOf(OnboardingCondition.PCOS, OnboardingCondition.IRREGULAR_CYCLES)
        )
        assertEquals(CycleContext.PCOS, answers.cycleContext())
    }

    @Test
    fun perimenopauseConditionWidensContext() {
        val answers = OnboardingAnswers(conditions = setOf(OnboardingCondition.PERIMENOPAUSE))
        assertEquals(CycleContext.PERIMENOPAUSE, answers.cycleContext())
    }

    @Test
    fun preferNotToSayNeverChangesContext() {
        val answers = OnboardingAnswers(
            regularity = CycleRegularity.UNSURE,
            contraception = OnboardingContraception.PREFER_NOT_TO_SAY,
            conditions = setOf(OnboardingCondition.PREFER_NOT_TO_SAY)
        )
        assertEquals(CycleContext.NONE, answers.cycleContext())
        assertFalse(OnboardingCondition.PREFER_NOT_TO_SAY.id in setOf("PCOS", "PERIMENOPAUSE", "IRREGULAR"))
    }

    @Test
    fun lengthsAreClampedToSaneValues() {
        assertEquals(15, OnboardingAnswers(cycleLength = 3).effectiveCycleLength)
        assertEquals(60, OnboardingAnswers(cycleLength = 400).effectiveCycleLength)
        assertEquals(28, OnboardingAnswers(cycleLength = 28).effectiveCycleLength)
        assertEquals(1, OnboardingAnswers(periodLength = 0).effectivePeriodLength)
        assertEquals(14, OnboardingAnswers(periodLength = 60).effectivePeriodLength)
    }

    @Test
    fun allChoicesHaveLabelsAndAnswersSurviveCopy() {
        assertTrue(CycleRegularity.entries.all { it.label.isNotBlank() })
        assertTrue(OnboardingContraception.entries.all { it.label.isNotBlank() })
        assertTrue(OnboardingCondition.entries.all { it.label.isNotBlank() })
        assertEquals(OnboardingContraception.PILL, OnboardingContraception.fromName("PILL"))
        assertEquals(OnboardingContraception.PREFER_NOT_TO_SAY, OnboardingContraception.fromName("bogus"))
        val answers = OnboardingAnswers(
            goal = Goal.PERIMENOPAUSE,
            lastPeriodStart = LocalDate.of(2026, 1, 2),
            cycleLength = 31,
            periodLength = 4,
            ageConfirmed = true,
            regularity = CycleRegularity.IRREGULAR,
            contraception = OnboardingContraception.PILL,
            conditions = setOf(OnboardingCondition.PCOS),
            baselineSymptoms = setOf("Headache")
        )
        val copy = answers.copy(goal = Goal.TRACK_CYCLE)
        assertEquals(answers.baselineSymptoms, copy.baselineSymptoms)
        assertEquals(answers.conditions, copy.conditions)
        assertEquals(CycleContext.PCOS, copy.cycleContext())
    }
}
