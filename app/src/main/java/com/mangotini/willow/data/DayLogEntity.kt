package com.mangotini.willow.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.SymptomDetail
import java.time.LocalDate

@Entity(tableName = "day_logs")
data class DayLogEntity(
    @PrimaryKey val epochDay: Long,
    val flow: String?,
    val symptoms: String,
    val moods: String,
    val discharge: String?,
    val sex: String?,
    val ovulationTest: String?,
    val waterMl: Int?,
    val temperatureC: Double?,
    val weightKg: Double?,
    val note: String,
    val sleepHours: Double? = null,
    val exerciseMinutes: Int? = null,
    val cravings: String? = null,
    val appetite: String? = null,
    val headache: Int? = null,
    val backPain: Int? = null,
    val breastTenderness: Int? = null,
    val skin: String? = null,
    val digestion: String? = null,
    val libido: String? = null,
    val medication: String? = null,
    val temperatureEveningC: Double? = null,
    val menopauseSigns: String = "",
    val appointment: String? = null,
    val sexNote: String = "",
    val clots: String? = null,
    val symptomDetails: String = "",
    val intimacyEvents: String = "",
    val movementTypes: String = "",
    val lifestyle: String = "",
    val sleepQuality: String? = null,
    val contraception: String = "",
    val care: String = "",
    val completeCheckIn: Boolean = false,
    val author: String = "",
    val provenance: String = ""
)

private const val SEPARATOR = "\u001F"

fun DayLog.toEntity(): DayLogEntity = DayLogEntity(
    epochDay = date.toEpochDay(),
    flow = flow?.name,
    symptoms = symptoms.joinToString(SEPARATOR),
    moods = moods.joinToString(SEPARATOR),
    discharge = discharge,
    sex = sex,
    ovulationTest = ovulationTest,
    waterMl = waterMl,
    temperatureC = temperatureC,
    weightKg = weightKg,
    note = note,
    sleepHours = sleepHours,
    exerciseMinutes = exerciseMinutes,
    cravings = cravings,
    appetite = appetite,
    headache = headache,
    backPain = backPain,
    breastTenderness = breastTenderness,
    skin = skin,
    digestion = digestion,
    libido = libido,
    medication = medication,
    temperatureEveningC = temperatureEveningC,
    menopauseSigns = menopauseSigns.joinToString(SEPARATOR),
    appointment = appointment,
    sexNote = sexNote,
    clots = clots,
    symptomDetails = encodeSymptomDetails(symptomDetails),
    intimacyEvents = intimacyEvents.joinToString(SEPARATOR),
    movementTypes = movementTypes.joinToString(SEPARATOR),
    lifestyle = lifestyle.joinToString(SEPARATOR),
    sleepQuality = sleepQuality,
    contraception = contraception.joinToString(SEPARATOR),
    care = care.joinToString(SEPARATOR),
    completeCheckIn = completeCheckIn,
    author = author,
    provenance = com.mangotini.willow.domain.ProvenanceRules.encode(provenance)
)

fun DayLogEntity.toDomain(): DayLog = DayLog(
    date = LocalDate.ofEpochDay(epochDay),
    flow = FlowLevel.fromName(flow),
    symptoms = splitList(symptoms),
    moods = splitList(moods),
    discharge = discharge,
    sex = sex,
    ovulationTest = ovulationTest,
    waterMl = waterMl,
    temperatureC = temperatureC,
    weightKg = weightKg,
    note = note,
    sleepHours = sleepHours,
    exerciseMinutes = exerciseMinutes,
    cravings = cravings,
    appetite = appetite,
    headache = headache,
    backPain = backPain,
    breastTenderness = breastTenderness,
    skin = skin,
    digestion = digestion,
    libido = libido,
    medication = medication,
    temperatureEveningC = temperatureEveningC,
    menopauseSigns = splitList(menopauseSigns),
    appointment = appointment,
    sexNote = sexNote,
    clots = clots,
    symptomDetails = decodeSymptomDetails(symptomDetails),
    intimacyEvents = splitList(intimacyEvents),
    movementTypes = splitList(movementTypes),
    lifestyle = splitList(lifestyle),
    sleepQuality = sleepQuality,
    contraception = splitList(contraception),
    care = splitList(care),
    completeCheckIn = completeCheckIn,
    author = author,
    provenance = com.mangotini.willow.domain.ProvenanceRules.decode(provenance)
)

private const val DETAIL_SEPARATOR = "\u001E"

/** Encodes symptom details as name<RS>severity<RS>limited, joined by the list separator. */
private fun encodeSymptomDetails(details: Map<String, SymptomDetail>): String =
    details.filterValues { !it.isEmpty }
        .map { (name, d) -> "$name$DETAIL_SEPARATOR${d.severity ?: ""}$DETAIL_SEPARATOR${if (d.limitedRoutine) "1" else "0"}" }
        .joinToString(SEPARATOR)

private fun decodeSymptomDetails(value: String): Map<String, SymptomDetail> {
    if (value.isEmpty()) return emptyMap()
    val out = linkedMapOf<String, SymptomDetail>()
    for (part in value.split(SEPARATOR)) {
        if (part.isEmpty()) continue
        val pieces = part.split(DETAIL_SEPARATOR)
        val name = pieces.getOrNull(0)?.takeIf { it.isNotEmpty() } ?: continue
        val severity = pieces.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..3 }
        val limited = pieces.getOrNull(2) == "1"
        out[name] = SymptomDetail(severity, limited)
    }
    return out
}

private fun splitList(value: String): Set<String> =
    if (value.isEmpty()) emptySet() else value.split(SEPARATOR).filter { it.isNotEmpty() }.toSet()
