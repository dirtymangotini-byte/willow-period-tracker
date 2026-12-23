package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for custom symptom and mood helpers: log choices, trend counts and name rules. */
class CustomEntriesLogicTest {

    private fun entry(
        id: Long,
        kind: CustomKind,
        name: String,
        position: Int,
        hidden: Boolean = false
    ) = CustomEntry(
        id = id,
        kind = kind,
        name = name,
        colorHex = "#3B6FB6",
        icon = "🌊",
        position = position,
        hidden = hidden
    )

    private val customs = listOf(
        entry(1, CustomKind.SYMPTOM, "Pelvic ache", position = 1),
        entry(2, CustomKind.SYMPTOM, "Jaw tension", position = 0),
        entry(3, CustomKind.SYMPTOM, "Old symptom", position = 2, hidden = true),
        entry(4, CustomKind.MOOD, "Foggy", position = 0),
        entry(5, CustomKind.MOOD, "Old mood", position = 1, hidden = true)
    )

    @Test
    fun symptomChoices_putBuiltInsFirstThenVisibleCustomInOrder() {
        val choices = LogOptions.symptomChoices(customs)
        assertEquals(LogOptions.symptoms.size + 2, choices.size)
        assertEquals(LogOptions.symptoms, choices.take(LogOptions.symptoms.size).map { it.value })
        assertTrue(choices.take(LogOptions.symptoms.size).none { it.custom })

        val custom = choices.filter { it.custom }
        assertEquals(listOf("Jaw tension", "Pelvic ache"), custom.map { it.value })
        assertEquals(listOf("Jaw tension", "Pelvic ache"), custom.map { it.label })
        assertTrue(custom.all { it.icon == "🌊" && it.colorHex == "#3B6FB6" })
        assertFalse(choices.any { it.value == "Old symptom" })
        assertFalse(choices.any { it.value == "Foggy" })
    }

    @Test
    fun moodChoices_putBuiltInsFirstThenVisibleCustomInOrder() {
        val choices = LogOptions.moodChoices(customs)
        assertEquals(LogOptions.moods.size + 1, choices.size)
        assertEquals(LogOptions.moods, choices.take(LogOptions.moods.size).map { it.value })
        val custom = choices.filter { it.custom }
        assertEquals(listOf("Foggy"), custom.map { it.value })
        assertFalse(choices.any { it.value == "Old mood" })
        assertFalse(choices.any { it.value == "Pelvic ache" })
    }

    @Test
    fun symptomCounts_countBuiltInAndCustomNamesByDay() {
        val logs = listOf(
            DayLog(date = LocalDate.parse("2026-11-01"), symptoms = setOf("Cramps", "Pelvic ache")),
            DayLog(date = LocalDate.parse("2026-11-02"), symptoms = setOf("Cramps", "Pelvic ache", "  ")),
            DayLog(date = LocalDate.parse("2026-11-03"), symptoms = setOf("Jaw tension"))
        )
        val counts = Trends.symptomCounts(logs)
        assertEquals(
            listOf("Cramps" to 2, "Pelvic ache" to 2, "Jaw tension" to 1),
            counts.map { it.label to it.count }
        )
    }

    @Test
    fun moodCounts_countBuiltInAndCustomNamesByDay() {
        val logs = listOf(
            DayLog(date = LocalDate.parse("2026-11-01"), moods = setOf("Calm", "Foggy")),
            DayLog(date = LocalDate.parse("2026-11-02"), moods = setOf("Foggy")),
            DayLog(date = LocalDate.parse("2026-11-03"), moods = setOf("Calm", "Foggy"))
        )
        val counts = Trends.moodCounts(logs)
        assertEquals(
            listOf("Foggy" to 3, "Calm" to 2),
            counts.map { it.label to it.count }
        )
    }

    @Test
    fun trends_areEmptyWhenNothingLogged() {
        assertTrue(Trends.symptomCounts(emptyList()).isEmpty())
        assertTrue(Trends.moodCounts(listOf(DayLog(date = LocalDate.parse("2026-11-01")))).isEmpty())
    }

    @Test
    fun cleanName_trimsCollapsesSpacesAndShortens() {
        assertEquals("Pelvic ache", CustomEntry.cleanName("  Pelvic   ache  "))
        assertEquals("", CustomEntry.cleanName("   "))
        val long = "a".repeat(60)
        assertEquals(CustomEntry.MAX_NAME_LENGTH, CustomEntry.cleanName(long).length)
    }

    @Test
    fun customKind_fromNameFallsBackToSymptom() {
        assertEquals(CustomKind.SYMPTOM, CustomKind.fromName("SYMPTOM"))
        assertEquals(CustomKind.MOOD, CustomKind.fromName("MOOD"))
        assertEquals(CustomKind.SYMPTOM, CustomKind.fromName(null))
        assertEquals(CustomKind.SYMPTOM, CustomKind.fromName("OTHER"))
    }

    @Test
    fun palettes_areNonEmptyAndDistinct() {
        assertTrue(CustomEntry.colors.size >= 6)
        assertTrue(CustomEntry.icons.size >= 8)
        assertEquals(CustomEntry.colors.size, CustomEntry.colors.toSet().size)
        assertEquals(CustomEntry.icons.size, CustomEntry.icons.toSet().size)
    }
}
