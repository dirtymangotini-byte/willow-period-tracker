package com.mangotini.willow.domain

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PartnerShareContentTest {
    private val today = LocalDate.parse("2027-01-02")

    @Test
    fun buildText_alwaysIncludesCycleSummaryAndFertility() {
        val profile = CycleProfile(lastPeriodStart = today.minusDays(28))
        val pred = CyclePredictor.predict(profile, listOf(today.minusDays(28)), today)
        val text = PartnerShareContent.buildText(pred, emptyMap(), today, PartnerShareOptions())
        assertTrue(text.contains("Cycle summary"))
        assertTrue(text.contains("Fertility today"))
    }

    @Test
    fun optionalFields_offByDefault() {
        val profile = CycleProfile(lastPeriodStart = today.minusDays(28))
        val pred = CyclePredictor.predict(profile, listOf(today.minusDays(28)), today)
        val text = PartnerShareContent.buildText(pred, emptyMap(), today, PartnerShareOptions())
        assertTrue(!text.contains("Symptoms today"))
        assertTrue(!text.contains("Intimacy today"))
        assertTrue(!text.contains("Notes today"))
    }

    @Test
    fun optionalFields_onWhenTicked() {
        val profile = CycleProfile(lastPeriodStart = today.minusDays(28))
        val pred = CyclePredictor.predict(profile, listOf(today.minusDays(28)), today)
        val log = DayLog(date = today, symptoms = setOf("cramps"))
        val text = PartnerShareContent.buildText(
            pred, mapOf(today to log), today,
            PartnerShareOptions(includeSymptoms = true, includeIntimacy = true, includeNotes = true)
        )
        assertTrue(text.contains("Symptoms today"))
        assertTrue(text.contains("Intimacy today"))
        assertTrue(text.contains("Notes today"))
    }

    @Test
    fun canShare_nonBlank() {
        assertTrue(PartnerShareContent.canShare("x"))
    }
}
