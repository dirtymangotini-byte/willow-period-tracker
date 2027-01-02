package com.mangotini.willow.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BasalBodyTemperatureRecord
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
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.mangotini.willow.domain.DayLog
import java.time.LocalDate
import java.time.ZoneId
import kotlin.reflect.KClass

/** What the phone can do with Health Connect right now. */
enum class HealthConnectAvailability { AVAILABLE, NOT_INSTALLED, UPDATE_REQUIRED }

/**
 * Thin wrapper around the Health Connect client. Every call is wrapped so a missing app,
 * a missing permission or a provider error never crashes Willow or blocks the rest of the app.
 * Health Connect runs on the device and needs no internet connection.
 */
class HealthConnectManager(context: Context) {

    private val appContext = context.applicationContext

    fun availability(): HealthConnectAvailability = runCatching {
        when (HealthConnectClient.getSdkStatus(appContext)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.NOT_INSTALLED
        }
    }.getOrDefault(HealthConnectAvailability.NOT_INSTALLED)

    private fun clientOrNull(): HealthConnectClient? {
        if (availability() != HealthConnectAvailability.AVAILABLE) return null
        return runCatching { HealthConnectClient.getOrCreate(appContext) }.getOrNull()
    }

    /** Permissions the Health Connect app has granted to Willow. Empty when unavailable. */
    suspend fun grantedPermissions(): Set<String> =
        runCatching { clientOrNull()?.permissionController?.getGrantedPermissions() ?: emptySet() }
            .getOrDefault(emptySet())

    /** Removes Willow's access to Health Connect. Records that were already written stay there. */
    suspend fun revokePermissions() {
        runCatching { clientOrNull()?.permissionController?.revokeAllPermissions() }
    }

    private suspend fun replaceDayRecords(client: HealthConnectClient, log: DayLog, zone: ZoneId) {
        // Remove our own records for this day first, so cleared fields do not linger.
        for ((kind, klass) in HealthConnectMapper.singleDayKinds()) {
            val id = HealthConnectMapper.dayClientId(kind, log.date)
            runCatching { client.deleteRecords(klass, emptyList(), listOf(id)) }
        }
        val records = HealthConnectMapper.recordsForLog(log, zone)
        if (records.isNotEmpty()) client.insertRecords(records)
    }

    /** Replaces Willow's period records with one record per current run of period days. */
    private suspend fun replacePeriodRecords(client: HealthConnectClient, allLogs: Collection<DayLog>, zone: ZoneId) {
        runCatching {
            val today = LocalDate.now()
            val earliestDay = (allLogs.minOfOrNull { it.date } ?: today).minusDays(2)
            val latestDay = (allLogs.maxOfOrNull { it.date } ?: today).plusDays(2)
            val earliest = earliestDay.atStartOfDay(zone).toInstant()
            val latest = latestDay.plusDays(1).atStartOfDay(zone).toInstant()
            val existing = client.readRecords(
                ReadRecordsRequest(recordType = MenstruationPeriodRecord::class, timeRangeFilter = TimeRangeFilter.between(earliest, latest))
            ).records
            val mine = existing
                .filter { it.metadata.dataOrigin.packageName == appContext.packageName }
                .map { it.metadata.id }
            if (mine.isNotEmpty()) client.deleteRecords(MenstruationPeriodRecord::class, mine, emptyList())
            val records = HealthConnectMapper.periodRecords(allLogs, zone)
            if (records.isNotEmpty()) client.insertRecords(records)
        }
    }

    /**
     * Shares one saved day with Health Connect. Period records are rebuilt from [allLogs]
     * because a run of period days can span several days. Returns false when nothing was shared.
     */
    suspend fun pushLog(log: DayLog, allLogs: Collection<DayLog>): Boolean = runCatching {
        val client = clientOrNull() ?: return false
        val zone = ZoneId.systemDefault()
        replaceDayRecords(client, log, zone)
        replacePeriodRecords(client, allLogs, zone)
        true
    }.getOrDefault(false)

    /** Shares every local log with Health Connect. Returns false when nothing was shared. */
    suspend fun pushAll(logs: Collection<DayLog>): Boolean = runCatching {
        val client = clientOrNull() ?: return false
        val zone = ZoneId.systemDefault()
        for (log in logs) replaceDayRecords(client, log, zone)
        replacePeriodRecords(client, logs, zone)
        true
    }.getOrDefault(false)

    /**
     * Reads records from Health Connect for the last [daysBack] days and turns them into
     * daily logs. Each record type is read on its own, so one refused type does not stop
     * the others. Returns an empty map when Health Connect is not available.
     */
    suspend fun pull(daysBack: Long = 366, today: LocalDate = LocalDate.now()): Map<LocalDate, DayLog> = runCatching {
        val client = clientOrNull() ?: return emptyMap()
        val zone = ZoneId.systemDefault()
        val start = today.minusDays(daysBack).atStartOfDay(zone).toInstant()
        val end = today.plusDays(2).atStartOfDay(zone).toInstant()
        val filter = TimeRangeFilter.between(start, end)

        suspend fun <T : Record> read(klass: KClass<T>): List<T> =
            runCatching {
                client.readRecords(ReadRecordsRequest(recordType = klass, timeRangeFilter = filter)).records
            }.getOrDefault(emptyList())

        val bundle = HealthConnectMapper.RecordBundle(
            flow = read(MenstruationFlowRecord::class),
            periods = read(MenstruationPeriodRecord::class),
            spotting = read(IntermenstrualBleedingRecord::class),
            mucus = read(CervicalMucusRecord::class),
            ovulation = read(OvulationTestRecord::class),
            sex = read(SexualActivityRecord::class),
            temperature = read(BasalBodyTemperatureRecord::class),
            weight = read(WeightRecord::class),
            water = read(HydrationRecord::class),
            sleep = read(SleepSessionRecord::class),
            exercise = read(ExerciseSessionRecord::class)
        )
        HealthConnectMapper.toDayLogs(bundle, zone)
    }.getOrDefault(emptyMap())

    /**
     * Deletes records that came from other apps only. Willow's own records and Willow's own
     * logs are never touched. Returns the number of deleted records, or -1 when unavailable.
     */
    suspend fun deleteImportedRecords(daysBack: Long = 366, today: LocalDate = LocalDate.now()): Int = runCatching {
        val client = clientOrNull() ?: return -1
        val zone = ZoneId.systemDefault()
        val start = today.minusDays(daysBack).atStartOfDay(zone).toInstant()
        val end = today.plusDays(2).atStartOfDay(zone).toInstant()
        val filter = TimeRangeFilter.between(start, end)
        var deleted = 0
        @Suppress("UNCHECKED_CAST")
        for (klass in recordClasses()) {
            val typed = klass as KClass<Record>
            val records = runCatching {
                client.readRecords(ReadRecordsRequest(recordType = typed, timeRangeFilter = filter)).records
            }.getOrDefault(emptyList())
            val ids = com.mangotini.willow.domain.ProvenanceRules.deletableSampleIds(
                records.map { it.metadata.dataOrigin.packageName to it.metadata.id },
                appContext.packageName
            )
            if (ids.isNotEmpty()) {
                runCatching { client.deleteRecords(typed, ids, emptyList()) }
                    .onSuccess { deleted += ids.size }
            }
        }
        deleted
    }.getOrDefault(0)

    companion object {
        const val PLAY_STORE_PACKAGE = "com.google.android.apps.healthdata"

        /** Record types Willow reads and writes. */
        fun recordClasses(): List<KClass<out Record>> = listOf(
            MenstruationFlowRecord::class,
            MenstruationPeriodRecord::class,
            IntermenstrualBleedingRecord::class,
            CervicalMucusRecord::class,
            OvulationTestRecord::class,
            SexualActivityRecord::class,
            BasalBodyTemperatureRecord::class,
            WeightRecord::class,
            HydrationRecord::class,
            SleepSessionRecord::class,
            ExerciseSessionRecord::class
        )

        /** Every read and write permission Willow asks for. Duplicates are removed. */
        val permissions: Set<String> = recordClasses()
            .flatMap { listOf(HealthPermission.getReadPermission(it), HealthPermission.getWritePermission(it)) }
            .toSet()
    }
}
