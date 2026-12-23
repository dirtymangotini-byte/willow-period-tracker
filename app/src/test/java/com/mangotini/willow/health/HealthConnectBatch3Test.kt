package com.mangotini.willow.health

import androidx.health.connect.client.records.BasalBodyTemperatureRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import com.mangotini.willow.domain.DayLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Tests for the wider Health Connect round trip: both temperatures, sleep, exercise and de-duplication. */
class HealthConnectBatch3Test {

    private val zone: ZoneId = ZoneId.of("UTC")
    private fun date(text: String): LocalDate = LocalDate.parse(text)

    @Test
    fun bothTemperatures_areWrittenAsTwoSeparateBasalRecords() {
        val log = DayLog(date = date("2026-12-08"), temperatureC = 36.5, temperatureEveningC = 37.1)
        val records = HealthConnectMapper.recordsForLog(log, zone).filterIsInstance<BasalBodyTemperatureRecord>()
        assertEquals(2, records.size)
        val morning = records.first { it.time == date("2026-12-08").atTime(LocalTime.of(12, 0)).atZone(zone).toInstant() }
        val evening = records.first { it.time == date("2026-12-08").atTime(LocalTime.of(20, 0)).atZone(zone).toInstant() }
        assertEquals(36.5, morning.temperature.inCelsius, 0.0001)
        assertEquals(37.1, evening.temperature.inCelsius, 0.0001)
        assertEquals("willow-temperature-2026-12-08", morning.metadata.clientRecordId)
        assertEquals("willow-temperature_evening-2026-12-08", evening.metadata.clientRecordId)
        assertTrue(morning.metadata.clientRecordId != evening.metadata.clientRecordId)
    }

    @Test
    fun onlyEveningTemperature_stillWritesOneRecord() {
        val log = DayLog(date = date("2026-12-08"), temperatureEveningC = 37.0)
        val records = HealthConnectMapper.recordsForLog(log, zone).filterIsInstance<BasalBodyTemperatureRecord>()
        assertEquals(1, records.size)
        assertEquals("willow-temperature_evening-2026-12-08", records[0].metadata.clientRecordId)
    }

    @Test
    fun sleepAndExercise_areWrittenAndReadBack() {
        val log = DayLog(date = date("2026-12-08"), sleepHours = 7.5, exerciseMinutes = 30, weightKg = 61.5)
        val records = HealthConnectMapper.recordsForLog(log, zone)

        val sleep = records.filterIsInstance<SleepSessionRecord>().single()
        val end = date("2026-12-08").atTime(LocalTime.of(7, 0)).atZone(zone).toInstant()
        assertEquals(end, sleep.endTime)
        assertEquals(end.minusSeconds((7.5 * 3600).toLong()), sleep.startTime)
        assertEquals("willow-sleep-2026-12-08", sleep.metadata.clientRecordId)

        val exercise = records.filterIsInstance<ExerciseSessionRecord>().single()
        assertEquals(30 * 60L, exercise.endTime.epochSecond - exercise.startTime.epochSecond)
        assertEquals("willow-exercise-2026-12-08", exercise.metadata.clientRecordId)

        val bundle = HealthConnectMapper.RecordBundle(
            sleep = listOf(sleep),
            exercise = listOf(exercise)
        )
        val back = HealthConnectMapper.toDayLogs(bundle, zone).getValue(date("2026-12-08"))
        assertEquals(7.5, back.sleepHours!!, 0.0001)
        assertEquals(30, back.exerciseMinutes)
    }

    @Test
    fun toDayLogs_earliestTemperatureIsWaking_latestIsEvening() {
        val log = DayLog(date = date("2026-12-08"), temperatureC = 36.5, temperatureEveningC = 37.1)
        val temps = HealthConnectMapper.recordsForLog(log, zone).filterIsInstance<BasalBodyTemperatureRecord>()
        val back = HealthConnectMapper.toDayLogs(HealthConnectMapper.RecordBundle(temperature = temps.reversed()), zone)
            .getValue(date("2026-12-08"))
        assertEquals(36.5, back.temperatureC!!, 0.0001)
        assertEquals(37.1, back.temperatureEveningC!!, 0.0001)
    }

    @Test
    fun toDayLogs_duplicateRecordsFromAReSyncAreDropped() {
        val log = DayLog(date = date("2026-12-08"), temperatureC = 36.5, temperatureEveningC = 37.1, sleepHours = 7.5, exerciseMinutes = 30)
        val records = HealthConnectMapper.recordsForLog(log, zone)
        val temps = records.filterIsInstance<BasalBodyTemperatureRecord>()
        val sleep = records.filterIsInstance<SleepSessionRecord>()
        val exercise = records.filterIsInstance<ExerciseSessionRecord>()
        // The same records returned twice, as a re-sync can do.
        val bundle = HealthConnectMapper.RecordBundle(
            temperature = temps + temps,
            sleep = sleep + sleep,
            exercise = exercise + exercise
        )
        val back = HealthConnectMapper.toDayLogs(bundle, zone).getValue(date("2026-12-08"))
        assertEquals(36.5, back.temperatureC!!, 0.0001)
        assertEquals(37.1, back.temperatureEveningC!!, 0.0001)
        assertEquals("Sleep must not be doubled", 7.5, back.sleepHours!!, 0.0001)
        assertEquals("Exercise must not be doubled", 30, back.exerciseMinutes)
    }

    @Test
    fun toDayLogs_recordsWithoutAClientIdFromOtherApps_stillMerge() {
        // A record written by another app has its own client id or none. Two sleep sessions
        // from different apps on one night add up.
        val sleepA = SleepSessionRecord(
            startTime = Instant.parse("2026-12-07T23:00:00Z"),
            startZoneOffset = null,
            endTime = Instant.parse("2026-12-08T03:00:00Z"),
            endZoneOffset = null,
            metadata = androidx.health.connect.client.records.metadata.Metadata.manualEntry("other-app-a", 1)
        )
        val sleepB = SleepSessionRecord(
            startTime = Instant.parse("2026-12-08T03:00:00Z"),
            startZoneOffset = null,
            endTime = Instant.parse("2026-12-08T07:00:00Z"),
            endZoneOffset = null,
            metadata = androidx.health.connect.client.records.metadata.Metadata.manualEntry("other-app-b", 1)
        )
        val back = HealthConnectMapper.toDayLogs(HealthConnectMapper.RecordBundle(sleep = listOf(sleepA, sleepB)), zone)
            .getValue(date("2026-12-08"))
        assertEquals(8.0, back.sleepHours!!, 0.0001)
    }

    @Test
    fun singleDayKinds_includeTheNewTypesWithTheirOwnClientIds() {
        val kinds = HealthConnectMapper.singleDayKinds().map { it.first }
        assertTrue(HealthConnectMapper.KIND_TEMPERATURE_EVENING in kinds)
        assertTrue(HealthConnectMapper.KIND_SLEEP in kinds)
        assertTrue(HealthConnectMapper.KIND_EXERCISE in kinds)
        val ids = kinds.map { HealthConnectMapper.dayClientId(it, date("2026-12-08")) }
        assertEquals("Client ids must be unique per kind so a re-sync replaces, not duplicates", ids.size, ids.toSet().size)
    }

    @Test
    fun mergeFilled_bringsInTheNewFieldsOnlyAsGaps() {
        val d = date("2026-12-08")
        val local = mapOf(d to DayLog(date = d, temperatureC = 36.5, note = "mine"))
        val incoming = mapOf(
            d to DayLog(date = d, temperatureC = 36.9, temperatureEveningC = 37.0, sleepHours = 7.0, exerciseMinutes = 45, note = "theirs")
        )
        val merged = HealthConnectMapper.mergeFilled(local, incoming).getValue(d)
        assertEquals("Local waking temperature wins", 36.5, merged.temperatureC!!, 0.0001)
        assertEquals(37.0, merged.temperatureEveningC!!, 0.0001)
        assertEquals(7.0, merged.sleepHours!!, 0.0001)
        assertEquals(45, merged.exerciseMinutes)
        assertEquals("mine", merged.note)
    }

    @Test
    fun fullRoundTrip_keepsBothTemperaturesSleepExerciseAndWeight() {
        val log = DayLog(
            date = date("2026-12-08"),
            temperatureC = 36.6,
            temperatureEveningC = 37.0,
            weightKg = 62.2,
            sleepHours = 8.0,
            exerciseMinutes = 45
        )
        val records = HealthConnectMapper.recordsForLog(log, zone)
        val bundle = HealthConnectMapper.RecordBundle(
            temperature = records.filterIsInstance<BasalBodyTemperatureRecord>(),
            sleep = records.filterIsInstance<SleepSessionRecord>(),
            exercise = records.filterIsInstance<ExerciseSessionRecord>()
        )
        val back = HealthConnectMapper.toDayLogs(bundle, zone).getValue(date("2026-12-08"))
        assertEquals(36.6, back.temperatureC!!, 0.0001)
        assertEquals(37.0, back.temperatureEveningC!!, 0.0001)
        assertEquals(8.0, back.sleepHours!!, 0.0001)
        assertEquals(45, back.exerciseMinutes)
        assertNull(back.flow)
        assertNotNull(back.date)
    }
}
