package com.mangotini.willow.health

import androidx.health.connect.client.records.BasalBodyTemperatureRecord
import androidx.health.connect.client.records.BodyTemperatureMeasurementLocation
import androidx.health.connect.client.records.CervicalMucusRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.IntermenstrualBleedingRecord
import androidx.health.connect.client.records.MenstruationFlowRecord
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.records.OvulationTestRecord
import androidx.health.connect.client.records.SexualActivityRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Temperature
import androidx.health.connect.client.units.Volume
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class HealthConnectMapperTest {

    private val utc: ZoneId = ZoneId.of("UTC")

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private fun instant(text: String): Instant = Instant.parse(text)

    private fun meta(id: String): Metadata = Metadata.manualEntry(clientRecordId = id)

    private fun flowRecord(time: String, flow: Int): MenstruationFlowRecord = MenstruationFlowRecord(
        time = instant(time),
        zoneOffset = ZoneOffset.UTC,
        metadata = meta("flow"),
        flow = flow
    )

    private fun periodRecord(start: String, end: String): MenstruationPeriodRecord = MenstruationPeriodRecord(
        startTime = instant(start),
        startZoneOffset = ZoneOffset.UTC,
        endTime = instant(end),
        endZoneOffset = ZoneOffset.UTC,
        metadata = meta("period")
    )

    // ---------------------------------------------------------------- write side

    @Test
    fun recordsForLog_mapsEverySupportedField() {
        val log = DayLog(
            date = date("2026-12-23"),
            flow = FlowLevel.HEAVY,
            symptoms = setOf("Cramps"),
            moods = setOf("Calm"),
            discharge = "Egg white",
            sex = "Protected",
            ovulationTest = "Positive",
            waterMl = 1500,
            temperatureC = 36.6,
            weightKg = 62.5,
            note = "A note"
        )
        val records = HealthConnectMapper.recordsForLog(log, utc)

        assertEquals(7, records.size)
        val flow = records.filterIsInstance<MenstruationFlowRecord>().single()
        assertEquals(MenstruationFlowRecord.FLOW_HEAVY, flow.flow)
        assertEquals(instant("2026-12-23T12:00:00Z"), flow.time)
        assertEquals(ZoneOffset.UTC, flow.zoneOffset)
        assertEquals("willow-flow-2026-12-23", flow.metadata.clientRecordId)
        assertEquals(Metadata.RECORDING_METHOD_MANUAL_ENTRY, flow.metadata.recordingMethod)

        val mucus = records.filterIsInstance<CervicalMucusRecord>().single()
        assertEquals(CervicalMucusRecord.APPEARANCE_EGG_WHITE, mucus.appearance)
        assertEquals(CervicalMucusRecord.SENSATION_UNKNOWN, mucus.sensation)
        assertEquals("willow-mucus-2026-12-23", mucus.metadata.clientRecordId)

        val ovulation = records.filterIsInstance<OvulationTestRecord>().single()
        assertEquals(OvulationTestRecord.RESULT_POSITIVE, ovulation.result)
        assertEquals("willow-ovulation-2026-12-23", ovulation.metadata.clientRecordId)

        val sex = records.filterIsInstance<SexualActivityRecord>().single()
        assertEquals(SexualActivityRecord.PROTECTION_USED_PROTECTED, sex.protectionUsed)
        assertEquals("willow-sex-2026-12-23", sex.metadata.clientRecordId)

        val temperature = records.filterIsInstance<BasalBodyTemperatureRecord>().single()
        assertEquals(36.6, temperature.temperature.inCelsius, 0.0001)
        assertEquals(BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_UNKNOWN, temperature.measurementLocation)
        assertEquals("willow-temperature-2026-12-23", temperature.metadata.clientRecordId)

        val weight = records.filterIsInstance<WeightRecord>().single()
        assertEquals(62.5, weight.weight.inKilograms, 0.0001)
        assertEquals("willow-weight-2026-12-23", weight.metadata.clientRecordId)

        val water = records.filterIsInstance<HydrationRecord>().single()
        assertEquals(1500.0, water.volume.inMilliliters, 0.0001)
        assertEquals(instant("2026-12-23T12:00:00Z"), water.startTime)
        assertEquals(instant("2026-12-23T12:01:00Z"), water.endTime)
        assertEquals("willow-water-2026-12-23", water.metadata.clientRecordId)

        // Symptoms, moods and the note have no matching Health Connect type.
        assertTrue(records.none { it.javaClass.simpleName.contains("Symptom") })
    }

    @Test
    fun recordsForLog_spottingBecomesIntermenstrualBleeding() {
        val records = HealthConnectMapper.recordsForLog(DayLog(date("2026-12-10"), flow = FlowLevel.SPOTTING), utc)
        assertEquals(1, records.size)
        val spotting = records.single() as IntermenstrualBleedingRecord
        assertEquals(instant("2026-12-10T12:00:00Z"), spotting.time)
        assertEquals("willow-spotting-2026-12-10", spotting.metadata.clientRecordId)
        assertTrue(records.none { it is MenstruationFlowRecord })
    }

    @Test
    fun recordsForLog_lightAndMediumFlowsMapExactly() {
        val light = HealthConnectMapper.recordsForLog(DayLog(date("2026-12-01"), flow = FlowLevel.LIGHT), utc)
            .filterIsInstance<MenstruationFlowRecord>().single()
        val medium = HealthConnectMapper.recordsForLog(DayLog(date("2026-12-02"), flow = FlowLevel.MEDIUM), utc)
            .filterIsInstance<MenstruationFlowRecord>().single()
        assertEquals(MenstruationFlowRecord.FLOW_LIGHT, light.flow)
        assertEquals(MenstruationFlowRecord.FLOW_MEDIUM, medium.flow)
    }

    @Test
    fun recordsForLog_emptyOrUnsupportedLog_writesNothing() {
        assertTrue(HealthConnectMapper.recordsForLog(DayLog(date("2026-12-23")), utc).isEmpty())
        val unsupportedOnly = DayLog(
            date = date("2026-12-23"),
            symptoms = setOf("Cramps"),
            moods = setOf("Calm"),
            note = "Only text"
        )
        assertTrue(HealthConnectMapper.recordsForLog(unsupportedOnly, utc).isEmpty())
    }

    @Test
    fun recordsForLog_zeroWater_writesNoHydrationRecord() {
        val records = HealthConnectMapper.recordsForLog(DayLog(date("2026-12-23"), waterMl = 0), utc)
        assertTrue(records.isEmpty())
    }

    @Test
    fun recordsForLog_usesLocalZoneForNoonTime() {
        val zone = ZoneId.of("Europe/London")
        val records = HealthConnectMapper.recordsForLog(DayLog(date("2026-07-01"), flow = FlowLevel.LIGHT), zone)
        val flow = records.filterIsInstance<MenstruationFlowRecord>().single()
        // Noon in British Summer Time is 11:00 UTC, and the offset is +01:00.
        assertEquals(instant("2026-07-01T11:00:00Z"), flow.time)
        assertEquals(ZoneOffset.ofHours(1), flow.zoneOffset)
    }

    @Test
    fun periodRecords_buildsOneRecordPerRun() {
        val logs = listOf(
            DayLog(date("2026-10-03"), flow = FlowLevel.MEDIUM),
            DayLog(date("2026-10-04"), flow = FlowLevel.HEAVY),
            DayLog(date("2026-10-05"), flow = FlowLevel.LIGHT),
            DayLog(date("2026-10-10"), flow = FlowLevel.SPOTTING),
            DayLog(date("2026-11-28"), flow = FlowLevel.MEDIUM),
            DayLog(date("2026-11-29"), flow = FlowLevel.MEDIUM)
        )
        val records = HealthConnectMapper.periodRecords(logs, utc)
        assertEquals(2, records.size)
        val first = records[0]
        assertEquals(instant("2026-10-03T00:00:00Z"), first.startTime)
        assertEquals(instant("2026-10-06T00:00:00Z"), first.endTime)
        assertEquals("willow-period-2026-10-03", first.metadata.clientRecordId)
        val second = records[1]
        assertEquals(instant("2026-11-28T00:00:00Z"), second.startTime)
        assertEquals(instant("2026-11-30T00:00:00Z"), second.endTime)
        assertEquals("willow-period-2026-11-28", second.metadata.clientRecordId)
    }

    @Test
    fun periodRecords_noPeriodDays_returnsEmpty() {
        val logs = listOf(DayLog(date("2026-10-10"), flow = FlowLevel.SPOTTING), DayLog(date("2026-10-11"), note = "Hi"))
        assertTrue(HealthConnectMapper.periodRecords(logs, utc).isEmpty())
    }

    // ---------------------------------------------------------------- read side

    @Test
    fun toDayLogs_readsEveryRecordType() {
        val bundle = HealthConnectMapper.RecordBundle(
            flow = listOf(flowRecord("2026-12-20T12:00:00Z", MenstruationFlowRecord.FLOW_LIGHT)),
            periods = listOf(periodRecord("2026-12-01T00:00:00Z", "2026-12-04T00:00:00Z")),
            spotting = listOf(
                IntermenstrualBleedingRecord(
                    time = instant("2026-12-10T12:00:00Z"),
                    zoneOffset = ZoneOffset.UTC,
                    metadata = meta("s")
                )
            ),
            mucus = listOf(
                CervicalMucusRecord(
                    time = instant("2026-12-08T12:00:00Z"),
                    zoneOffset = ZoneOffset.UTC,
                    metadata = meta("m"),
                    appearance = CervicalMucusRecord.APPEARANCE_EGG_WHITE,
                    sensation = CervicalMucusRecord.SENSATION_UNKNOWN
                )
            ),
            ovulation = listOf(
                OvulationTestRecord(
                    time = instant("2026-12-09T12:00:00Z"),
                    zoneOffset = ZoneOffset.UTC,
                    result = OvulationTestRecord.RESULT_POSITIVE,
                    metadata = meta("o")
                )
            ),
            sex = listOf(
                SexualActivityRecord(
                    time = instant("2026-12-09T12:00:00Z"),
                    zoneOffset = ZoneOffset.UTC,
                    protectionUsed = SexualActivityRecord.PROTECTION_USED_UNPROTECTED,
                    metadata = meta("x")
                )
            ),
            temperature = listOf(
                BasalBodyTemperatureRecord(
                    time = instant("2026-12-07T07:00:00Z"),
                    zoneOffset = ZoneOffset.UTC,
                    metadata = meta("t"),
                    temperature = Temperature.celsius(36.5),
                    measurementLocation = BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_MOUTH
                )
            ),
            weight = listOf(
                WeightRecord(
                    time = instant("2026-12-07T07:00:00Z"),
                    zoneOffset = ZoneOffset.UTC,
                    weight = Mass.kilograms(62.0),
                    metadata = meta("w")
                )
            ),
            water = listOf(
                HydrationRecord(
                    startTime = instant("2026-12-07T09:00:00Z"),
                    startZoneOffset = ZoneOffset.UTC,
                    endTime = instant("2026-12-07T09:01:00Z"),
                    endZoneOffset = ZoneOffset.UTC,
                    volume = Volume.milliliters(500.0),
                    metadata = meta("h1")
                ),
                HydrationRecord(
                    startTime = instant("2026-12-07T15:00:00Z"),
                    startZoneOffset = ZoneOffset.UTC,
                    endTime = instant("2026-12-07T15:01:00Z"),
                    endZoneOffset = ZoneOffset.UTC,
                    volume = Volume.milliliters(750.0),
                    metadata = meta("h2")
                )
            )
        )

        val days = HealthConnectMapper.toDayLogs(bundle, utc)

        // Period record 1-3 Dec fills three days as Medium.
        assertEquals(FlowLevel.MEDIUM, days[date("2026-12-01")]?.flow)
        assertEquals(FlowLevel.MEDIUM, days[date("2026-12-02")]?.flow)
        assertEquals(FlowLevel.MEDIUM, days[date("2026-12-03")]?.flow)
        assertNull(days[date("2026-12-04")])

        assertEquals(36.5, days[date("2026-12-07")]!!.temperatureC!!, 0.0001)
        assertEquals(62.0, days[date("2026-12-07")]!!.weightKg!!, 0.0001)
        assertEquals(1250, days[date("2026-12-07")]!!.waterMl)
        assertEquals("Egg white", days[date("2026-12-08")]!!.discharge)
        assertEquals("Positive", days[date("2026-12-09")]!!.ovulationTest)
        assertEquals("Unprotected", days[date("2026-12-09")]!!.sex)
        assertEquals(FlowLevel.SPOTTING, days[date("2026-12-10")]!!.flow)
        assertEquals(FlowLevel.LIGHT, days[date("2026-12-20")]!!.flow)
        assertEquals(8, days.size)
    }

    @Test
    fun toDayLogs_flowRecordWinsInsideAPeriodRecord() {
        val bundle = HealthConnectMapper.RecordBundle(
            flow = listOf(flowRecord("2026-12-02T12:00:00Z", MenstruationFlowRecord.FLOW_HEAVY)),
            periods = listOf(periodRecord("2026-12-01T00:00:00Z", "2026-12-04T00:00:00Z"))
        )
        val days = HealthConnectMapper.toDayLogs(bundle, utc)
        assertEquals(FlowLevel.MEDIUM, days[date("2026-12-01")]?.flow)
        assertEquals(FlowLevel.HEAVY, days[date("2026-12-02")]?.flow)
        assertEquals(FlowLevel.MEDIUM, days[date("2026-12-03")]?.flow)
    }

    @Test
    fun toDayLogs_spottingInsideAPeriodRecordBecomesPeriod() {
        val bundle = HealthConnectMapper.RecordBundle(
            spotting = listOf(
                IntermenstrualBleedingRecord(
                    time = instant("2026-12-02T12:00:00Z"),
                    zoneOffset = ZoneOffset.UTC,
                    metadata = meta("s")
                )
            ),
            periods = listOf(periodRecord("2026-12-01T00:00:00Z", "2026-12-03T00:00:00Z"))
        )
        val days = HealthConnectMapper.toDayLogs(bundle, utc)
        assertEquals(FlowLevel.MEDIUM, days[date("2026-12-02")]?.flow)
    }

    @Test
    fun toDayLogs_laterFlowRecordOnTheSameDayWins() {
        val bundle = HealthConnectMapper.RecordBundle(
            flow = listOf(
                flowRecord("2026-12-20T20:00:00Z", MenstruationFlowRecord.FLOW_MEDIUM),
                flowRecord("2026-12-20T08:00:00Z", MenstruationFlowRecord.FLOW_LIGHT)
            )
        )
        assertEquals(FlowLevel.MEDIUM, HealthConnectMapper.toDayLogs(bundle, utc)[date("2026-12-20")]?.flow)
    }

    @Test
    fun toDayLogs_ignoresUnknownValues() {
        val bundle = HealthConnectMapper.RecordBundle(
            flow = listOf(flowRecord("2026-12-20T12:00:00Z", MenstruationFlowRecord.FLOW_UNKNOWN)),
            mucus = listOf(
                CervicalMucusRecord(
                    time = instant("2026-12-20T12:00:00Z"),
                    zoneOffset = ZoneOffset.UTC,
                    metadata = meta("m"),
                    appearance = CervicalMucusRecord.APPEARANCE_UNUSUAL,
                    sensation = CervicalMucusRecord.SENSATION_UNKNOWN
                )
            ),
            ovulation = listOf(
                OvulationTestRecord(
                    time = instant("2026-12-20T12:00:00Z"),
                    zoneOffset = ZoneOffset.UTC,
                    result = OvulationTestRecord.RESULT_INCONCLUSIVE,
                    metadata = meta("o")
                )
            )
        )
        assertTrue(HealthConnectMapper.toDayLogs(bundle, utc).isEmpty())
    }

    @Test
    fun toDayLogs_emptyBundle_returnsEmptyMap() {
        assertTrue(HealthConnectMapper.toDayLogs(HealthConnectMapper.RecordBundle(), utc).isEmpty())
    }

    @Test
    fun toDayLogs_usesLocalZoneToChooseTheDay() {
        val zone = ZoneId.of("Asia/Tokyo")
        // 23:30 UTC on 1 Dec is 08:30 on 2 Dec in Tokyo.
        val bundle = HealthConnectMapper.RecordBundle(
            flow = listOf(flowRecord("2026-12-01T23:30:00Z", MenstruationFlowRecord.FLOW_LIGHT))
        )
        val days = HealthConnectMapper.toDayLogs(bundle, zone)
        assertEquals(setOf(date("2026-12-02")), days.keys)
    }

    // ---------------------------------------------------------------- value mapping

    @Test
    fun valueMaps_areSymmetricForEveryLoggedOption() {
        assertEquals(FlowLevel.LIGHT, HealthConnectMapper.flowFromHealthConnect(HealthConnectMapper.flowToHealthConnect(FlowLevel.LIGHT)))
        assertEquals(FlowLevel.MEDIUM, HealthConnectMapper.flowFromHealthConnect(HealthConnectMapper.flowToHealthConnect(FlowLevel.MEDIUM)))
        assertEquals(FlowLevel.HEAVY, HealthConnectMapper.flowFromHealthConnect(HealthConnectMapper.flowToHealthConnect(FlowLevel.HEAVY)))
        for (option in listOf("None", "Sticky", "Creamy", "Watery", "Egg white")) {
            val code = HealthConnectMapper.mucusToHealthConnect(option)
            assertEquals(option, HealthConnectMapper.mucusFromHealthConnect(code!!))
        }
        for (option in listOf("Negative", "Positive")) {
            val code = HealthConnectMapper.ovulationToHealthConnect(option)
            assertEquals(option, HealthConnectMapper.ovulationFromHealthConnect(code!!))
        }
        for (option in listOf("Protected", "Unprotected", "Solo")) {
            val code = HealthConnectMapper.sexToHealthConnect(option)
            assertEquals(option, HealthConnectMapper.sexFromHealthConnect(code!!))
        }
    }

    @Test
    fun ovulation_highResultReadsAsPositive() {
        assertEquals("Positive", HealthConnectMapper.ovulationFromHealthConnect(OvulationTestRecord.RESULT_HIGH))
        assertNull(HealthConnectMapper.ovulationFromHealthConnect(OvulationTestRecord.RESULT_INCONCLUSIVE))
    }

    @Test
    fun unknownTextValues_mapToNull() {
        assertNull(HealthConnectMapper.mucusToHealthConnect("Something else"))
        assertNull(HealthConnectMapper.ovulationToHealthConnect("Maybe"))
        assertNull(HealthConnectMapper.sexToHealthConnect("Unknown option"))
        assertNull(HealthConnectMapper.mucusFromHealthConnect(CervicalMucusRecord.APPEARANCE_UNKNOWN))
        assertNull(HealthConnectMapper.flowFromHealthConnect(42))
        assertNull(HealthConnectMapper.sexFromHealthConnect(42))
    }

    // ---------------------------------------------------------------- round trip and merge

    @Test
    fun recordsForLog_roundTripThroughBundleKeepsSupportedFields() {
        val log = DayLog(
            date = date("2026-12-23"),
            flow = FlowLevel.MEDIUM,
            symptoms = setOf("Cramps"),
            moods = setOf("Calm"),
            discharge = "Creamy",
            sex = "Solo",
            ovulationTest = "Negative",
            waterMl = 1000,
            temperatureC = 36.4,
            weightKg = 63.2,
            note = "Note stays in Willow"
        )
        val records = HealthConnectMapper.recordsForLog(log, utc)
        val bundle = HealthConnectMapper.RecordBundle(
            flow = records.filterIsInstance<MenstruationFlowRecord>(),
            mucus = records.filterIsInstance<CervicalMucusRecord>(),
            ovulation = records.filterIsInstance<OvulationTestRecord>(),
            sex = records.filterIsInstance<SexualActivityRecord>(),
            temperature = records.filterIsInstance<BasalBodyTemperatureRecord>(),
            weight = records.filterIsInstance<WeightRecord>(),
            water = records.filterIsInstance<HydrationRecord>()
        )
        val back = HealthConnectMapper.toDayLogs(bundle, utc).getValue(date("2026-12-23"))
        assertEquals(log.flow, back.flow)
        assertEquals(log.discharge, back.discharge)
        assertEquals(log.sex, back.sex)
        assertEquals(log.ovulationTest, back.ovulationTest)
        assertEquals(log.waterMl, back.waterMl)
        assertEquals(log.temperatureC!!, back.temperatureC!!, 0.0001)
        assertEquals(log.weightKg!!, back.weightKg!!, 0.0001)
        assertTrue(back.symptoms.isEmpty())
        assertTrue(back.moods.isEmpty())
        assertEquals("", back.note)
    }

    @Test
    fun mergeFilled_localValuesWinAndGapsAreFilled() {
        val local = mapOf(
            date("2026-12-01") to DayLog(date = date("2026-12-01"), flow = FlowLevel.LIGHT, note = "Mine")
        )
        val incoming = mapOf(
            date("2026-12-01") to DayLog(
                date = date("2026-12-01"),
                flow = FlowLevel.HEAVY,
                discharge = "Watery",
                waterMl = 750,
                note = "Theirs"
            ),
            date("2026-12-02") to DayLog(date = date("2026-12-02"), flow = FlowLevel.MEDIUM),
            date("2026-12-03") to DayLog(date = date("2026-12-03"))
        )

        val merged = HealthConnectMapper.mergeFilled(local, incoming)

        val day1 = merged.getValue(date("2026-12-01"))
        assertEquals(FlowLevel.LIGHT, day1.flow)
        assertEquals("Watery", day1.discharge)
        assertEquals(750, day1.waterMl)
        assertEquals("Mine", day1.note)
        assertEquals(FlowLevel.MEDIUM, merged.getValue(date("2026-12-02")).flow)
        assertEquals(setOf(date("2026-12-01"), date("2026-12-02")), merged.keys)
    }

    @Test
    fun changedDays_returnsOnlyNewOrChangedDays() {
        val unchanged = DayLog(date = date("2026-12-01"), flow = FlowLevel.LIGHT)
        val local = mapOf(date("2026-12-01") to unchanged)
        val merged = mapOf(
            date("2026-12-01") to unchanged,
            date("2026-12-05") to DayLog(date = date("2026-12-05"), flow = FlowLevel.MEDIUM),
            date("2026-12-02") to DayLog(date = date("2026-12-02"), discharge = "Sticky")
        )
        val changed = HealthConnectMapper.changedDays(local, merged)
        assertEquals(listOf(date("2026-12-02"), date("2026-12-05")), changed.map { it.date })
    }

    @Test
    fun clientIds_areStableAndDistinctPerKind() {
        val day = date("2026-12-23")
        assertEquals("willow-flow-2026-12-23", HealthConnectMapper.dayClientId(HealthConnectMapper.KIND_FLOW, day))
        assertEquals("willow-water-2026-12-23", HealthConnectMapper.dayClientId(HealthConnectMapper.KIND_WATER, day))
        assertEquals("willow-period-2026-12-23", HealthConnectMapper.periodClientId(day))
        val ids = HealthConnectMapper.singleDayKinds().map { HealthConnectMapper.dayClientId(it.first, day) }
        assertEquals(ids.size, ids.toSet().size)
        // 8 original kinds plus sleep, exercise and the second temperature reading.
        assertEquals(11, ids.size)
        assertTrue(ids.contains("willow-sleep-2026-12-23"))
        assertTrue(ids.contains("willow-exercise-2026-12-23"))
        assertTrue(ids.contains("willow-temperature_evening-2026-12-23"))
        // Every single-day kind has a matching client record id prefix used above.
        assertTrue(ids.contains("willow-flow-2026-12-23"))
        assertTrue(ids.contains("willow-spotting-2026-12-23"))
    }
}
