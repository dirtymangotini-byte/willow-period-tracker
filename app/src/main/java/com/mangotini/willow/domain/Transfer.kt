package com.mangotini.willow.domain

import java.util.UUID

/** One person who logs on this phone. More than one person can share the phone. */
data class Person(
    val id: String,
    val name: String,
    /** Logs kept for this person, as transfer code text. Empty when not saved yet. */
    val logsCode: String = ""
) {
    companion object {
        fun create(name: String): Person {
            val clean = name.trim().take(40)
            return Person(id = UUID.randomUUID().toString(), name = clean.ifEmpty { "Me" })
        }
    }
}

/** Result of merging two sets of logs. The original author stays on every entry. */
data class MergeOutcome(
    val logs: List<DayLog>,
    val added: Int,
    /** Entries already present for the same day by another author; these stay as they are. */
    val keptLocal: Int
)

/**
 * Merge two people's logs. Every entry keeps its original author. An entry with a new date or a
 * new author is added. When two different authors logged the same day, the local entry stays
 * and the incoming one is counted in [MergeOutcome.keptLocal] so nothing is silently replaced.
 * Merging in either direction works the same way for every entry that is added.
 */
object TransferMerge {

    fun merge(local: List<DayLog>, incoming: List<DayLog>): MergeOutcome {
        val merged = local.associateBy { it.date }.toMutableMap()
        var added = 0
        var kept = 0
        for (entry in incoming.sortedBy { it.date }) {
            val existing = merged[entry.date]
            when {
                existing == null -> {
                    merged[entry.date] = entry
                    added++
                }
                existing.author.isNotBlank() && entry.author.isNotBlank() &&
                    !existing.author.equals(entry.author, ignoreCase = true) -> {
                    kept++
                }
                // Same author and same day: add what the incoming day knows, keep local values first.
                else -> {
                    merged[entry.date] = combine(existing, entry)
                    if (entry != existing) added++
                }
            }
        }
        return MergeOutcome(merged.values.sortedBy { it.date }, added, kept)
    }

    /** Union of two logs for the same day by the same author. */
    fun combine(local: DayLog, incoming: DayLog): DayLog = local.copy(
        flow = local.flow ?: incoming.flow,
        symptoms = local.symptoms + incoming.symptoms,
        moods = local.moods + incoming.moods,
        discharge = local.discharge ?: incoming.discharge,
        sex = local.sex ?: incoming.sex,
        sexNote = local.sexNote.ifBlank { incoming.sexNote },
        ovulationTest = local.ovulationTest ?: incoming.ovulationTest,
        waterMl = local.waterMl ?: incoming.waterMl,
        temperatureC = local.temperatureC ?: incoming.temperatureC,
        weightKg = local.weightKg ?: incoming.weightKg,
        sleepHours = local.sleepHours ?: incoming.sleepHours,
        exerciseMinutes = local.exerciseMinutes ?: incoming.exerciseMinutes,
        cravings = local.cravings ?: incoming.cravings,
        appetite = local.appetite ?: incoming.appetite,
        headache = local.headache ?: incoming.headache,
        backPain = local.backPain ?: incoming.backPain,
        breastTenderness = local.breastTenderness ?: incoming.breastTenderness,
        skin = local.skin ?: incoming.skin,
        digestion = local.digestion ?: incoming.digestion,
        libido = local.libido ?: incoming.libido,
        medication = local.medication ?: incoming.medication,
        temperatureEveningC = local.temperatureEveningC ?: incoming.temperatureEveningC,
        menopauseSigns = local.menopauseSigns + incoming.menopauseSigns,
        appointment = local.appointment ?: incoming.appointment,
        note = local.note.ifBlank { incoming.note },
        clots = local.clots ?: incoming.clots,
        symptomDetails = incoming.symptomDetails + local.symptomDetails,
        intimacyEvents = local.intimacyEvents + incoming.intimacyEvents,
        movementTypes = local.movementTypes + incoming.movementTypes,
        lifestyle = local.lifestyle + incoming.lifestyle,
        sleepQuality = local.sleepQuality ?: incoming.sleepQuality,
        contraception = local.contraception + incoming.contraception,
        care = local.care + incoming.care,
        completeCheckIn = local.completeCheckIn || incoming.completeCheckIn
    )
}
