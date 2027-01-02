package com.mangotini.willow.health

import androidx.health.connect.client.records.BasalBodyTemperatureRecord
import androidx.health.connect.client.records.BodyTemperatureMeasurementLocation
import androidx.health.connect.client.records.CervicalMucusRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.IntermenstrualBleedingRecord
import androidx.health.connect.client.records.MenstruationFlowRecord
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.records.OvulationTestRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SexualActivityRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Temperature
import androidx.health.connect.client.units.Volume
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.reflect.KClass

/**
 * Pure mapping between Willow's [DayLog] and Health Connect records. No Android framework
 * calls live here, so the mapping can be unit tested on the JVM.
 *
 * Willow only knows the date of a log, not the clock time, so every record is written at
 * [WRITE_TIME] local time on that date. Each record carries a stable client record id, so
 * Willow can replace its own records for a day without touching records from other apps.
 *
 * Health Connect 1.1 has no symptom record type, so symptoms and moods stay in Willow.
 */
object HealthConnectMapper {

    const val CLIENT_ID_PREFIX = "willow"
    const val CLIENT_RECORD_VERSION = 1L
    val WRITE_TIME: LocalTime = LocalTime.of(12, 0)
    /** Evening temperature and exercise are written at a fixed evening time on the same date. */
    val EVENING_TIME: LocalTime = LocalTime.of(20, 0)
    /** Sleep is written from 23:00 the night before to 07:00 on the logged date. */
    val SLEEP_END_TIME: LocalTime = LocalTime.of(7, 0)

    const val KIND_FLOW = "flow"
    const val KIND_SPOTTING = "spotting"
    const val KIND_MUCUS = "mucus"
    const val KIND_OVULATION = "ovulation"
    const val KIND_SEX = "sex"
    const val KIND_TEMPERATURE = "temperature"
    const val KIND_TEMPERATURE_EVENING = "temperature_evening"
    const val KIND_WEIGHT = "weight"
    const val KIND_WATER = "water"
    const val KIND_SLEEP = "sleep"
    const val KIND_EXERCISE = "exercise"
    const val KIND_PERIOD = "period"

    /** The record types Willow writes for one calendar day, with the client id used for each. */
    fun singleDayKinds(): List<Pair<String, KClass<out Record>>> = listOf(
        KIND_FLOW to MenstruationFlowRecord::class,
        KIND_SPOTTING to IntermenstrualBleedingRecord::class,
        KIND_MUCUS to CervicalMucusRecord::class,
        KIND_OVULATION to OvulationTestRecord::class,
        KIND_SEX to SexualActivityRecord::class,
        KIND_TEMPERATURE to BasalBodyTemperatureRecord::class,
        KIND_TEMPERATURE_EVENING to BasalBodyTemperatureRecord::class,
        KIND_WEIGHT to WeightRecord::class,
        KIND_WATER to HydrationRecord::class,
        KIND_SLEEP to SleepSessionRecord::class,
        KIND_EXERCISE to ExerciseSessionRecord::class
    )

    fun dayClientId(kind: String, date: LocalDate): String = "$CLIENT_ID_PREFIX-$kind-$date"

    fun periodClientId(runStart: LocalDate): String = "$CLIENT_ID_PREFIX-$KIND_PERIOD-$runStart"

    /**
     * Builds the Health Connect records that match one daily log. Fields Willow cannot store
     * in Health Connect (moods, symptoms, note) are skipped. Returns an empty list for a day
     * with nothing to share.
     */
    fun recordsForLog(log: DayLog, zone: ZoneId = ZoneId.systemDefault()): List<Record> {
        val time = log.date.atTime(WRITE_TIME).atZone(zone).toInstant()
        val offset = zone.rules.getOffset(time)
        val out = mutableListOf<Record>()

        when (log.flow) {
            FlowLevel.SPOTTING -> out += IntermenstrualBleedingRecord(
                time = time,
                zoneOffset = offset,
                metadata = metadata(dayClientId(KIND_SPOTTING, log.date))
            )
            FlowLevel.LIGHT, FlowLevel.MEDIUM, FlowLevel.HEAVY -> out += MenstruationFlowRecord(
                time = time,
                zoneOffset = offset,
                metadata = metadata(dayClientId(KIND_FLOW, log.date)),
                flow = flowToHealthConnect(log.flow)
            )
            null -> Unit
        }

        log.discharge?.let { value ->
            mucusToHealthConnect(value)?.let { appearance ->
                out += CervicalMucusRecord(
                    time = time,
                    zoneOffset = offset,
                    metadata = metadata(dayClientId(KIND_MUCUS, log.date)),
                    appearance = appearance,
                    sensation = CervicalMucusRecord.SENSATION_UNKNOWN
                )
            }
        }

        log.ovulationTest?.let { value ->
            ovulationToHealthConnect(value)?.let { result ->
                out += OvulationTestRecord(
                    time = time,
                    zoneOffset = offset,
                    result = result,
                    metadata = metadata(dayClientId(KIND_OVULATION, log.date))
                )
            }
        }

        log.sex?.let { value ->
            sexToHealthConnect(value)?.let { protection ->
                out += SexualActivityRecord(
                    time = time,
                    zoneOffset = offset,
                    protectionUsed = protection,
                    metadata = metadata(dayClientId(KIND_SEX, log.date))
                )
            }
        }

        log.temperatureC?.let { celsius ->
            out += BasalBodyTemperatureRecord(
                time = time,
                zoneOffset = offset,
                metadata = metadata(dayClientId(KIND_TEMPERATURE, log.date)),
                temperature = Temperature.celsius(celsius),
                measurementLocation = BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_UNKNOWN
            )
        }

        // The second reading of the day goes to Health Connect as its own basal temperature
        // record with a different client id and a fixed evening time, so a re-sync replaces it
        // instead of adding a duplicate.
        log.temperatureEveningC?.let { celsius ->
            val eveningTime = log.date.atTime(EVENING_TIME).atZone(zone).toInstant()
            out += BasalBodyTemperatureRecord(
                time = eveningTime,
                zoneOffset = zone.rules.getOffset(eveningTime),
                metadata = metadata(dayClientId(KIND_TEMPERATURE_EVENING, log.date)),
                temperature = Temperature.celsius(celsius),
                measurementLocation = BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_UNKNOWN
            )
        }

        log.sleepHours?.takeIf { it > 0 }?.let { hours ->
            val end = log.date.atTime(SLEEP_END_TIME).atZone(zone).toInstant()
            val start = end.minusSeconds((hours * 3600.0).roundToLong())
            out += SleepSessionRecord(
                startTime = start,
                startZoneOffset = zone.rules.getOffset(start),
                endTime = end,
                endZoneOffset = zone.rules.getOffset(end),
                metadata = metadata(dayClientId(KIND_SLEEP, log.date))
            )
        }

        log.exerciseMinutes?.takeIf { it > 0 }?.let { minutes ->
            val start = log.date.atTime(EVENING_TIME).atZone(zone).toInstant()
            val end = start.plusSeconds(minutes * 60L)
            out += ExerciseSessionRecord(
                startTime = start,
                startZoneOffset = zone.rules.getOffset(start),
                endTime = end,
                endZoneOffset = zone.rules.getOffset(end),
                exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT,
                metadata = metadata(dayClientId(KIND_EXERCISE, log.date))
            )
        }

        log.weightKg?.let { kilograms ->
            out += WeightRecord(
                time = time,
                zoneOffset = offset,
                weight = Mass.kilograms(kilograms),
                metadata = metadata(dayClientId(KIND_WEIGHT, log.date))
            )
        }

        log.waterMl?.takeIf { it > 0 }?.let { ml ->
            out += HydrationRecord(
                startTime = time,
                startZoneOffset = offset,
                endTime = time.plusSeconds(60),
                endZoneOffset = offset,
                volume = Volume.milliliters(ml.toDouble()),
                metadata = metadata(dayClientId(KIND_WATER, log.date))
            )
        }

        return out
    }

    /** One period record per run of consecutive period days. */
    fun periodRecords(logs: Collection<DayLog>, zone: ZoneId = ZoneId.systemDefault()): List<MenstruationPeriodRecord> {
        val periodDays = logs.filter { it.isPeriodDay }.map { it.date }
        return CyclePredictor.periodRuns(periodDays).map { run ->
            val start = run.first().atStartOfDay(zone).toInstant()
            val end = run.last().plusDays(1).atStartOfDay(zone).toInstant()
            MenstruationPeriodRecord(
                startTime = start,
                startZoneOffset = zone.rules.getOffset(start),
                endTime = end,
                endZoneOffset = zone.rules.getOffset(end),
                metadata = metadata(periodClientId(run.first()))
            )
        }
    }

    /** Records of each kind read from Health Connect, ready to be turned into daily logs. */
    data class RecordBundle(
        val flow: List<MenstruationFlowRecord> = emptyList(),
        val periods: List<MenstruationPeriodRecord> = emptyList(),
        val spotting: List<IntermenstrualBleedingRecord> = emptyList(),
        val mucus: List<CervicalMucusRecord> = emptyList(),
        val ovulation: List<OvulationTestRecord> = emptyList(),
        val sex: List<SexualActivityRecord> = emptyList(),
        val temperature: List<BasalBodyTemperatureRecord> = emptyList(),
        val weight: List<WeightRecord> = emptyList(),
        val water: List<HydrationRecord> = emptyList(),
        val sleep: List<SleepSessionRecord> = emptyList(),
        val exercise: List<ExerciseSessionRecord> = emptyList()
    )

    /**
     * Turns Health Connect records into daily logs, one per calendar day in [zone].
     *
     * - A flow record sets the flow. A period record fills days without a flow as Medium.
     * - A spotting (intermenstrual bleeding) record sets Spotting when no flow is known.
     * - Water records on the same day are added together.
     * - Sleep and exercise records are de-duplicated by client id, then added per day.
     * - Unknown record values are ignored.
     */
    fun toDayLogs(
        bundle: RecordBundle,
        zone: ZoneId = ZoneId.systemDefault(),
        importedAtMillis: Long = System.currentTimeMillis()
    ): Map<LocalDate, DayLog> {
        val days = LinkedHashMap<LocalDate, DayLog>()
        val provenance = LinkedHashMap<LocalDate, MutableMap<String, com.mangotini.willow.domain.FieldProvenance>>()

        fun prov(date: LocalDate, field: String, metadata: androidx.health.connect.client.records.metadata.Metadata) {
            val source = metadata.dataOrigin.packageName
            val id = metadata.id
            val map = provenance.getOrPut(date) { linkedMapOf() }
            val old = map[field]
            map[field] = if (old != null && old.source == source) {
                old.copy(sampleIds = (old.sampleIds + id).distinct(), importedAtMillis = importedAtMillis)
            } else {
                com.mangotini.willow.domain.FieldProvenance(source, listOf(id), importedAtMillis)
            }
        }

        fun update(date: LocalDate, transform: (DayLog) -> DayLog) {
            val current = days[date] ?: DayLog(date = date)
            days[date] = transform(current)
        }

        for (record in bundle.flow.sortedBy { it.time }) {
            val date = record.time.atZone(zone).toLocalDate()
            val level = flowFromHealthConnect(record.flow) ?: continue
            update(date) { it.copy(flow = level) }
            prov(date, com.mangotini.willow.domain.ProvenanceRules.FIELD_FLOW, record.metadata)
        }

        for (record in bundle.spotting.sortedBy { it.time }) {
            val date = record.time.atZone(zone).toLocalDate()
            update(date) { if (it.flow == null) it.copy(flow = FlowLevel.SPOTTING) else it }
            if (days[date]?.flow == FlowLevel.SPOTTING) prov(date, com.mangotini.willow.domain.ProvenanceRules.FIELD_FLOW, record.metadata)
        }

        for (record in bundle.periods.sortedBy { it.startTime }) {
            val first = record.startTime.atZone(zone).toLocalDate()
            val lastExclusive = record.endTime.atZone(zone).toLocalDate()
            var date = first
            while (date.isBefore(lastExclusive)) {
                val filled = days[date]?.flow == null || days[date]?.flow == FlowLevel.SPOTTING
                update(date) {
                    if (it.flow == null || it.flow == FlowLevel.SPOTTING) it.copy(flow = FlowLevel.MEDIUM) else it
                }
                if (filled) prov(date, com.mangotini.willow.domain.ProvenanceRules.FIELD_FLOW, record.metadata)
                date = date.plusDays(1)
            }
        }

        for (record in bundle.mucus.sortedBy { it.time }) {
            val date = record.time.atZone(zone).toLocalDate()
            val value = mucusFromHealthConnect(record.appearance) ?: continue
            update(date) { it.copy(discharge = value) }
            prov(date, com.mangotini.willow.domain.ProvenanceRules.FIELD_DISCHARGE, record.metadata)
        }

        for (record in bundle.ovulation.sortedBy { it.time }) {
            val date = record.time.atZone(zone).toLocalDate()
            val value = ovulationFromHealthConnect(record.result) ?: continue
            update(date) { it.copy(ovulationTest = value) }
            prov(date, com.mangotini.willow.domain.ProvenanceRules.FIELD_OVULATION, record.metadata)
        }

        for (record in bundle.sex.sortedBy { it.time }) {
            val date = record.time.atZone(zone).toLocalDate()
            val value = sexFromHealthConnect(record.protectionUsed) ?: continue
            update(date) { it.copy(sex = value) }
            prov(date, com.mangotini.willow.domain.ProvenanceRules.FIELD_SEX, record.metadata)
        }

        // Temperature: records are de-duplicated by client id first (a re-sync can return the
        // same record twice), then one per day becomes the waking reading and any second one
        // becomes the evening reading. The earliest reading of the day is the waking one.
        val seenTemperatureIds = HashSet<String>()
        val temperaturesByDay = LinkedHashMap<LocalDate, MutableList<BasalBodyTemperatureRecord>>()
        for (record in bundle.temperature.sortedBy { it.time }) {
            val celsius = record.temperature.inCelsius
            if (!celsius.isFinite() || celsius <= 0) continue
            val clientId = record.metadata.clientRecordId
            if (clientId != null && !seenTemperatureIds.add(clientId)) continue
            val date = record.time.atZone(zone).toLocalDate()
            temperaturesByDay.getOrPut(date) { mutableListOf() }.add(record)
        }
        for ((date, readings) in temperaturesByDay) {
            val distinct = readings.distinctBy { it.metadata.clientRecordId ?: "${it.time.toEpochMilli()}" }
            val wake = distinct.firstOrNull() ?: continue
            val evening = distinct.lastOrNull()?.takeIf { distinct.size >= 2 }
            update(date) { current ->
                current.copy(
                    temperatureC = wake.temperature.inCelsius,
                    temperatureEveningC = evening?.temperature?.inCelsius ?: current.temperatureEveningC
                )
            }
            prov(date, com.mangotini.willow.domain.ProvenanceRules.FIELD_TEMPERATURE, wake.metadata)
        }

        for (record in bundle.weight.sortedBy { it.time }) {
            val date = record.time.atZone(zone).toLocalDate()
            val kilograms = record.weight.inKilograms
            if (kilograms.isFinite() && kilograms > 0) {
                update(date) { it.copy(weightKg = kilograms) }
                prov(date, com.mangotini.willow.domain.ProvenanceRules.FIELD_WEIGHT, record.metadata)
            }
        }

        for (record in bundle.water) {
            val date = record.startTime.atZone(zone).toLocalDate()
            val ml = record.volume.inMilliliters
            if (!ml.isFinite() || ml <= 0) continue
            update(date) { it.copy(waterMl = (it.waterMl ?: 0) + ml.roundToInt()) }
            prov(date, com.mangotini.willow.domain.ProvenanceRules.FIELD_WATER, record.metadata)
        }

        // Sleep sessions are matched to the date they end on. Sessions on the same date add up.
        val seenSleepIds = HashSet<String>()
        for (record in bundle.sleep.sortedBy { it.endTime }) {
            val clientId = record.metadata.clientRecordId
            if (clientId != null && !seenSleepIds.add(clientId)) continue
            val seconds = (record.endTime.epochSecond - record.startTime.epochSecond).toDouble()
            if (seconds <= 0) continue
            val hours = (seconds / 3600.0 * 10.0).roundToInt() / 10.0
            if (hours > 24.0) continue
            val date = record.endTime.atZone(zone).toLocalDate()
            update(date) { it.copy(sleepHours = ((it.sleepHours ?: 0.0) + hours).coerceAtMost(24.0)) }
            prov(date, com.mangotini.willow.domain.ProvenanceRules.FIELD_SLEEP, record.metadata)
        }

        // Exercise sessions add up per date they start on, in whole minutes.
        val seenExerciseIds = HashSet<String>()
        for (record in bundle.exercise.sortedBy { it.startTime }) {
            val clientId = record.metadata.clientRecordId
            if (clientId != null && !seenExerciseIds.add(clientId)) continue
            val minutes = ((record.endTime.epochSecond - record.startTime.epochSecond) / 60.0).roundToInt()
            if (minutes <= 0) continue
            val date = record.startTime.atZone(zone).toLocalDate()
            update(date) {
                it.copy(exerciseMinutes = ((it.exerciseMinutes ?: 0) + minutes).coerceAtMost(1440))
            }
            prov(date, com.mangotini.willow.domain.ProvenanceRules.FIELD_EXERCISE, record.metadata)
        }

        return days.filterValues { it.hasAnything }.mapValues { (date, log) ->
            val p = provenance[date]
            if (p.isNullOrEmpty()) log else log.copy(provenance = com.mangotini.willow.domain.ProvenanceRules.sanitize(p))
        }
    }

    /**
     * Fills gaps in [local] with values from [incoming]. A value already set in [local] always
     * wins. Days that only exist in [incoming] are added.
     */
    fun mergeFilled(local: Map<LocalDate, DayLog>, incoming: Map<LocalDate, DayLog>): Map<LocalDate, DayLog> {
        val result = local.toMutableMap()
        for ((date, theirs) in incoming) {
            if (!theirs.hasAnything) continue
            val mine = result[date]
            if (mine == null) {
                result[date] = theirs.copy(date = date)
                continue
            }
            val merged = mine.copy(
                flow = mine.flow ?: theirs.flow,
                symptoms = if (mine.symptoms.isNotEmpty()) mine.symptoms else theirs.symptoms,
                moods = if (mine.moods.isNotEmpty()) mine.moods else theirs.moods,
                discharge = mine.discharge ?: theirs.discharge,
                sex = mine.sex ?: theirs.sex,
                ovulationTest = mine.ovulationTest ?: theirs.ovulationTest,
                waterMl = mine.waterMl?.takeIf { it > 0 } ?: theirs.waterMl,
                temperatureC = mine.temperatureC ?: theirs.temperatureC,
                temperatureEveningC = mine.temperatureEveningC ?: theirs.temperatureEveningC,
                weightKg = mine.weightKg ?: theirs.weightKg,
                sleepHours = mine.sleepHours ?: theirs.sleepHours,
                exerciseMinutes = mine.exerciseMinutes ?: theirs.exerciseMinutes,
                note = mine.note.ifBlank { theirs.note }
            )
            if (merged != mine) result[date] = merged
        }
        return result
    }

    /** Days in [merged] that are new or different compared with [local]. */
    fun changedDays(local: Map<LocalDate, DayLog>, merged: Map<LocalDate, DayLog>): List<DayLog> =
        merged.filter { (date, log) -> local[date] != log }.values.sortedBy { it.date }

    // ---------------------------------------------------------------- value mapping

    fun flowToHealthConnect(level: FlowLevel): Int = when (level) {
        FlowLevel.LIGHT -> MenstruationFlowRecord.FLOW_LIGHT
        FlowLevel.MEDIUM -> MenstruationFlowRecord.FLOW_MEDIUM
        FlowLevel.HEAVY -> MenstruationFlowRecord.FLOW_HEAVY
        // Spotting travels as an intermenstrual bleeding record instead.
        FlowLevel.SPOTTING -> MenstruationFlowRecord.FLOW_UNKNOWN
    }

    fun flowFromHealthConnect(flow: Int): FlowLevel? = when (flow) {
        MenstruationFlowRecord.FLOW_LIGHT -> FlowLevel.LIGHT
        MenstruationFlowRecord.FLOW_MEDIUM -> FlowLevel.MEDIUM
        MenstruationFlowRecord.FLOW_HEAVY -> FlowLevel.HEAVY
        else -> null
    }

    /** "None" (no discharge) maps to Dry, the closest Health Connect appearance. */
    fun mucusToHealthConnect(value: String): Int? = when (value) {
        "None" -> CervicalMucusRecord.APPEARANCE_DRY
        "Sticky" -> CervicalMucusRecord.APPEARANCE_STICKY
        "Creamy" -> CervicalMucusRecord.APPEARANCE_CREAMY
        "Watery" -> CervicalMucusRecord.APPEARANCE_WATERY
        "Egg white" -> CervicalMucusRecord.APPEARANCE_EGG_WHITE
        else -> null
    }

    fun mucusFromHealthConnect(appearance: Int): String? = when (appearance) {
        CervicalMucusRecord.APPEARANCE_DRY -> "None"
        CervicalMucusRecord.APPEARANCE_STICKY -> "Sticky"
        CervicalMucusRecord.APPEARANCE_CREAMY -> "Creamy"
        CervicalMucusRecord.APPEARANCE_WATERY -> "Watery"
        CervicalMucusRecord.APPEARANCE_EGG_WHITE -> "Egg white"
        else -> null
    }

    fun ovulationToHealthConnect(value: String): Int? = when (value) {
        "Negative" -> OvulationTestRecord.RESULT_NEGATIVE
        "Positive" -> OvulationTestRecord.RESULT_POSITIVE
        else -> null
    }

    /** A positive or high (LH surge) test reads back as "Positive". Inconclusive results are skipped. */
    fun ovulationFromHealthConnect(result: Int): String? = when (result) {
        OvulationTestRecord.RESULT_POSITIVE, OvulationTestRecord.RESULT_HIGH -> "Positive"
        OvulationTestRecord.RESULT_NEGATIVE -> "Negative"
        else -> null
    }

    /** "Solo" has no Health Connect value, so it travels as "protection not known". */
    fun sexToHealthConnect(value: String): Int? = when (value) {
        "Protected" -> SexualActivityRecord.PROTECTION_USED_PROTECTED
        "Unprotected" -> SexualActivityRecord.PROTECTION_USED_UNPROTECTED
        "Solo" -> SexualActivityRecord.PROTECTION_USED_UNKNOWN
        else -> null
    }

    fun sexFromHealthConnect(protectionUsed: Int): String? = when (protectionUsed) {
        SexualActivityRecord.PROTECTION_USED_PROTECTED -> "Protected"
        SexualActivityRecord.PROTECTION_USED_UNPROTECTED -> "Unprotected"
        SexualActivityRecord.PROTECTION_USED_UNKNOWN -> "Solo"
        else -> null
    }

    private fun metadata(clientRecordId: String): Metadata = Metadata.manualEntry(
        clientRecordId = clientRecordId,
        clientRecordVersion = CLIENT_RECORD_VERSION
    )
}
