package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for Health Connect per-field provenance rules. */
class ProvenanceTest {

    private val provenance = mapOf(
        ProvenanceRules.FIELD_FLOW to FieldProvenance("com.fitbit.app", listOf("sample-1", "sample-2"), 1000L),
        ProvenanceRules.FIELD_WEIGHT to FieldProvenance("com.fitbit.app", listOf("sample-3"), 2000L)
    )

    @Test
    fun manual_edit_drops_all_provenance() {
        val imported = DayLog(date = LocalDate.parse("2026-12-20"), flow = FlowLevel.MEDIUM, weightKg = 61.5, provenance = provenance)
        val edited = ProvenanceRules.afterManualEdit(imported)
        assertTrue(edited.provenance.isEmpty())
        assertEquals(imported.flow, edited.flow)
        assertEquals(imported.weightKg, edited.weightKg)
    }

    @Test
    fun provenance_round_trips_through_encoding() {
        assertEquals(provenance, ProvenanceRules.decode(ProvenanceRules.encode(provenance)))
        assertTrue(ProvenanceRules.decode(null).isEmpty())
        assertTrue(ProvenanceRules.decode("nonsense").isEmpty())
        assertFalse(ProvenanceRules.decode(ProvenanceRules.encode(provenance)).isEmpty())
    }

    @Test
    fun only_known_fields_with_a_source_are_kept() {
        val dirty = provenance + mapOf(
            "unknown" to FieldProvenance("app", listOf("x"), 1L),
            ProvenanceRules.FIELD_SLEEP to FieldProvenance("", listOf("x"), 1L)
        )
        val clean = ProvenanceRules.sanitize(dirty)
        assertEquals(setOf(ProvenanceRules.FIELD_FLOW, ProvenanceRules.FIELD_WEIGHT), clean.keys)
    }

    @Test
    fun imported_means_a_source_from_another_app() {
        assertTrue(ProvenanceRules.isImported("com.fitbit.app", "com.mangotini.willow"))
        assertFalse(ProvenanceRules.isImported("com.mangotini.willow", "com.mangotini.willow"))
        assertFalse(ProvenanceRules.isImported("", "com.mangotini.willow"))
    }

    @Test
    fun deleting_imported_records_never_deletes_the_apps_own_records() {
        val records = listOf(
            "com.fitbit.app" to "foreign-1",
            "com.mangotini.willow" to "own-1",
            "com.samsung.health" to "foreign-2",
            "com.fitbit.app" to "foreign-1"
        )
        assertEquals(listOf("foreign-1", "foreign-2"), ProvenanceRules.deletableSampleIds(records, "com.mangotini.willow"))
        assertTrue(ProvenanceRules.deletableSampleIds(listOf("com.mangotini.willow" to "own-1"), "com.mangotini.willow").isEmpty())
    }

    @Test
    fun field_description_names_source_sample_ids_and_imported_time() {
        val line = ProvenanceRules.describe(
            fieldLabel = "Flow",
            provenance = provenance.getValue(ProvenanceRules.FIELD_FLOW),
            importedTime = "20 Dec 10:30"
        )
        assertTrue(line.contains("Flow"))
        assertTrue(line.contains("com.fitbit.app"))
        assertTrue(line.contains("sample-1"))
        assertTrue(line.contains("sample-2"))
        assertTrue(line.contains("20 Dec 10:30"))
    }
}
