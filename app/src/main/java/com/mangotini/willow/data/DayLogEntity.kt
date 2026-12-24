package com.mangotini.willow.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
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
    val sexNote: String = ""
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
    sexNote = sexNote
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
    sexNote = sexNote
)

private fun splitList(value: String): Set<String> =
    if (value.isEmpty()) emptySet() else value.split(SEPARATOR).filter { it.isNotEmpty() }.toSet()
