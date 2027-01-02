package com.mangotini.willow.domain

import com.mangotini.willow.text.AppStrings

/** Where one field of a day log came from when it was imported. */
data class FieldProvenance(
    val source: String,
    val sampleIds: List<String>,
    val importedAtMillis: Long
)

/**
 * Rules for per-field Health Connect provenance.
 *
 * A manual edit drops provenance for the edited day. Deleting imported records touches only
 * records that came from another app, never Willow's own records or Willow's own logs.
 */
object ProvenanceRules {

    const val FIELD_FLOW = "flow"
    const val FIELD_DISCHARGE = "discharge"
    const val FIELD_OVULATION = "ovulationTest"
    const val FIELD_SEX = "sex"
    const val FIELD_TEMPERATURE = "temperatureC"
    const val FIELD_WEIGHT = "weightKg"
    const val FIELD_WATER = "waterMl"
    const val FIELD_SLEEP = "sleepHours"
    const val FIELD_EXERCISE = "exerciseMinutes"

    val FIELDS: List<String> = listOf(
        FIELD_FLOW, FIELD_DISCHARGE, FIELD_OVULATION, FIELD_SEX, FIELD_TEMPERATURE,
        FIELD_WEIGHT, FIELD_WATER, FIELD_SLEEP, FIELD_EXERCISE
    )

    /** Returns a copy of [log] with no provenance, as a manual edit must do. */
    fun afterManualEdit(log: DayLog): DayLog = log.copy(provenance = emptyMap())

    /** Keeps provenance only for fields that still hold a value. */
    fun sanitize(provenance: Map<String, FieldProvenance>): Map<String, FieldProvenance> =
        provenance.filter { (field, p) -> field in FIELDS && p.source.isNotBlank() }

    /** A record is imported when its origin is not this app. */
    fun isImported(sourcePackage: String, ownPackage: String): Boolean =
        sourcePackage.isNotBlank() && sourcePackage != ownPackage

    /** Sample ids that may be deleted: imported records only, never the app's own. */
    fun deletableSampleIds(records: List<Pair<String, String>>, ownPackage: String): List<String> =
        records.filter { (source, _) -> isImported(source, ownPackage) }.map { it.second }.distinct()

    /** Human line for one field: field name, source, sample ids and imported time. */
    fun describe(fieldLabel: String, provenance: FieldProvenance, importedTime: String): String =
        listOf(
            fieldLabel,
            AppStrings.get(com.mangotini.willow.R.string.prov_source, provenance.source),
            AppStrings.get(com.mangotini.willow.R.string.prov_samples, provenance.sampleIds.joinToString(", ")),
            AppStrings.get(com.mangotini.willow.R.string.prov_imported, importedTime)
        ).joinToString(" · ")

    fun encode(provenance: Map<String, FieldProvenance>): String =
        provenance.entries.joinToString("\u001F") { (field, p) ->
            val ids = p.sampleIds.joinToString("\u001E")
            "$field\u001D${p.source}\u001D${p.importedAtMillis}\u001D$ids"
        }

    fun decode(text: String?): Map<String, FieldProvenance> {
        if (text.isNullOrEmpty()) return emptyMap()
        val out = linkedMapOf<String, FieldProvenance>()
        for (part in text.split("\u001F")) {
            val pieces = part.split("\u001D")
            if (pieces.size != 4) continue
            val field = pieces[0]
            if (field !in FIELDS) continue
            val source = pieces[1]
            if (source.isBlank()) continue
            val at = pieces[2].toLongOrNull() ?: continue
            val ids = pieces[3].split("\u001E").filter { it.isNotEmpty() }
            out[field] = FieldProvenance(source, ids, at)
        }
        return out
    }
}
