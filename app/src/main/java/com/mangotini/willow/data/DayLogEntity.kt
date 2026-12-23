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
    val note: String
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
    note = note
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
    note = note
)

private fun splitList(value: String): Set<String> =
    if (value.isEmpty()) emptySet() else value.split(SEPARATOR).filter { it.isNotEmpty() }.toSet()
