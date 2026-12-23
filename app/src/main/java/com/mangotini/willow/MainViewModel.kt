package com.mangotini.willow

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mangotini.willow.data.BackupCodec
import com.mangotini.willow.data.BackupData
import com.mangotini.willow.data.DayLogEntity
import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.data.UserProfile
import com.mangotini.willow.data.toDomain
import com.mangotini.willow.data.toEntity
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DataSummary
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.health.HealthConnectAvailability
import com.mangotini.willow.health.HealthConnectManager
import com.mangotini.willow.health.HealthConnectMapper
import com.mangotini.willow.notifications.Reminders
import com.mangotini.willow.updates.UpdateCheck
import com.mangotini.willow.updates.UpdateInfo
import com.mangotini.willow.updates.UpdateManager
import com.mangotini.willow.updates.UpdateResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

/** State of the optional Health Connect sync. Off by default. */
data class HealthConnectState(
    val enabled: Boolean = false,
    val connected: Boolean = false,
    val needsPermission: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null
)

/** State of the in-app updater that talks to GitHub Releases. */
data class UpdateUiState(
    val info: UpdateInfo? = null,
    val checking: Boolean = false,
    val downloading: Boolean = false,
    val downloadedPath: String? = null,
    val message: String? = null
)

data class WillowUiState(
    val loaded: Boolean = false,
    val profile: UserProfile = UserProfile(),
    val reminders: ReminderSettings = ReminderSettings(),
    val logs: Map<LocalDate, DayLog> = emptyMap(),
    val prediction: CyclePrediction? = null,
    val healthConnect: HealthConnectState = HealthConnectState(),
    val update: UpdateUiState = UpdateUiState()
)

/** One view model for the whole app. The data set is small, so screens share one state. */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as WillowApp
    private val repo = app.container.repository
    private val dao = app.container.logDao
    private val health = HealthConnectManager(application)
    private val updates = UpdateManager(application)
    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val healthFlow = MutableStateFlow(HealthConnectState())
    private val updateFlow = MutableStateFlow(UpdateUiState())

    private val baseState =
        combine(
            combine(repo.profileFlow, repo.remindersFlow, dao.observeAll(), todayFlow) { profile, reminders, entities, today ->
                val logs = entities.map { it.toDomain() }.associateBy { it.date }
                val periodDays = logs.values.filter { it.isPeriodDay }.map { it.date }
                val prediction = CyclePredictor.predict(profile.toCycleProfile(), periodDays, today)
                WillowUiState(
                    loaded = true,
                    profile = profile,
                    reminders = reminders,
                    logs = logs,
                    prediction = prediction
                )
            },
            healthFlow
        ) { ui, hc -> ui.copy(healthConnect = hc) }

    val state: StateFlow<WillowUiState> =
        combine(baseState, updateFlow) { ui, update -> ui.copy(update = update) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, WillowUiState())

    init {
        // Health Connect stays off until the user turns it on, and stays off until the
        // permissions it needs are granted.
        viewModelScope.launch {
            repo.healthConnectEnabledFlow.collect { enabled -> refreshHealthConnect(enabled) }
        }
        // One quiet update check at app start, at most once a day, never blocking the UI.
        viewModelScope.launch { autoCheckForUpdate() }
    }

    /** Call when the app comes back to the foreground, so "today" never goes stale. */
    fun refreshToday() {
        todayFlow.value = LocalDate.now()
        viewModelScope.launch { refreshHealthConnect(state.value.healthConnect.enabled) }
    }

    fun completeOnboarding(goal: Goal, lastPeriodStart: LocalDate, cycleLength: Int, periodLength: Int) {
        viewModelScope.launch {
            repo.completeOnboarding(goal, lastPeriodStart, cycleLength, periodLength)
            Reminders.schedule(app, state.value.reminders)
        }
    }

    /**
     * Saves one day. When it starts a new period (a period day whose previous day is not a
     * period day), the following days up to the effective period length are filled as period
     * days too, never past today. Those days stay editable.
     */
    fun saveLog(log: DayLog) {
        viewModelScope.launch {
            val current = state.value
            val today = LocalDate.now()
            val previousIsPeriod = current.logs[log.date.minusDays(1)]?.isPeriodDay == true
            val startsPeriod = log.isPeriodDay && !previousIsPeriod
            val written = mutableListOf(log)
            dao.upsert(log.toEntity())
            if (startsPeriod) {
                val periodLength = current.prediction?.effectivePeriodLength ?: current.profile.periodLength
                val fills = CyclePredictor.periodDaysFromStart(log.date, periodLength, today)
                    .filter { it != log.date }
                    .mapNotNull { date ->
                        val existing = current.logs[date]
                        when {
                            existing == null -> DayLog(date = date, flow = FlowLevel.MEDIUM)
                            existing.flow?.isPeriod == true -> null
                            else -> existing.copy(flow = FlowLevel.MEDIUM)
                        }
                    }
                if (fills.isNotEmpty()) {
                    dao.upsertAll(fills.map { it.toEntity() })
                    written += fills
                }
            }
            val allLogs = current.logs + written.associateBy { it.date }
            if (log.isPeriodDay || startsPeriod) syncLastPeriodStart(current.profile, allLogs)
            // Share the day only when the user has turned Health Connect on and allowed it.
            if (healthFlow.value.connected) {
                health.pushAll(allLogs.values)
            }
        }
    }

    /**
     * Logs a period that started on [start], for example one from months ago. That day and the
     * following days up to the effective period length are marked as period days (not past
     * today). The days stay editable and can be deleted.
     */
    fun logPeriod(start: LocalDate) {
        viewModelScope.launch {
            val current = state.value
            val today = LocalDate.now()
            val startDate = if (start.isAfter(today)) today else start
            val periodLength = current.prediction?.effectivePeriodLength ?: current.profile.periodLength
            val days = CyclePredictor.periodDaysFromStart(startDate, periodLength, today)
            val updated = days.map { date ->
                val existing = current.logs[date]
                when {
                    existing == null -> DayLog(date = date, flow = FlowLevel.MEDIUM)
                    existing.flow?.isPeriod == true -> existing
                    else -> existing.copy(flow = FlowLevel.MEDIUM)
                }
            }
            if (updated.isNotEmpty()) dao.upsertAll(updated.map { it.toEntity() })
            val allLogs = current.logs + updated.associateBy { it.date }
            syncLastPeriodStart(current.profile, allLogs)
            if (healthFlow.value.connected) health.pushAll(allLogs.values)
        }
    }

    /**
     * Deletes the whole period run that contains [day]: its period days are cleared from the
     * logs. A day with other details keeps them; an empty day is removed. Predictions rebuild
     * from the remaining logs.
     */
    fun deletePeriod(day: LocalDate) {
        viewModelScope.launch {
            val current = state.value
            val periodDays = current.logs.values.filter { it.isPeriodDay }.map { it.date }
            val run = CyclePredictor.periodRunContaining(periodDays, day)
            if (run.isEmpty()) return@launch
            val runSet = run.toSet()
            val cleared = mutableListOf<DayLog>()
            val removed = mutableListOf<DayLogEntity>()
            for (date in run) {
                val existing = current.logs[date] ?: continue
                val withoutFlow = existing.copy(flow = null)
                if (withoutFlow.hasAnything) cleared += withoutFlow else removed += existing.toEntity()
            }
            if (cleared.isNotEmpty()) dao.upsertAll(cleared.map { it.toEntity() })
            for (entity in removed) dao.delete(entity.epochDay)
            val allLogs = current.logs - runSet + cleared.associateBy { it.date }
            syncLastPeriodStart(current.profile, allLogs)
            if (healthFlow.value.connected) health.pushAll(allLogs.values)
        }
    }

    /**
     * Keeps the saved last period start in line with the logs: the newest logged run wins. If
     * the saved start is later than every logged run, the newest logged run becomes the start,
     * so a past period is not hidden behind an old onboarding date.
     */
    private suspend fun syncLastPeriodStart(profile: UserProfile, logs: Map<LocalDate, DayLog>) {
        val periodDays = logs.values.filter { it.isPeriodDay }.map { it.date }
        val newest = CyclePredictor.periodRuns(periodDays).lastOrNull()?.first() ?: return
        val hasAtOrAfterProfile = periodDays.any { !it.isBefore(profile.lastPeriodStart) }
        val next = when {
            newest.isAfter(profile.lastPeriodStart) -> newest
            !hasAtOrAfterProfile -> newest
            else -> profile.lastPeriodStart
        }
        if (next != profile.lastPeriodStart) {
            repo.updateProfile { it.copy(lastPeriodStart = next) }
        }
    }

    fun setGoal(goal: Goal) = updateProfile { it.copy(goal = goal) }

    fun setCycleLength(days: Int) = updateProfile {
        it.copy(averageCycleLength = days.coerceIn(CyclePredictor.MIN_CYCLE_LENGTH, CyclePredictor.MAX_CYCLE_LENGTH))
    }

    fun setPeriodLength(days: Int) = updateProfile {
        it.copy(periodLength = days.coerceIn(CyclePredictor.MIN_PERIOD_LENGTH, CyclePredictor.MAX_PERIOD_LENGTH))
    }

    fun setLutealPhase(days: Int) = updateProfile {
        it.copy(lutealPhase = days.coerceIn(CyclePredictor.MIN_LUTEAL_PHASE, CyclePredictor.MAX_LUTEAL_PHASE))
    }

    /** True: use learned averages from logged history. False: use the manual settings. */
    fun setLearnFromHistory(enabled: Boolean) = updateProfile { it.copy(learnFromHistory = enabled) }

    fun setLastPeriodStart(date: LocalDate) = updateProfile {
        val today = LocalDate.now()
        it.copy(lastPeriodStart = if (date.isAfter(today)) today else date)
    }

    private fun updateProfile(transform: (UserProfile) -> UserProfile) {
        viewModelScope.launch { repo.updateProfile(transform) }
    }

    fun setDailyLogEnabled(enabled: Boolean) = updateReminders { it.copy(dailyLogEnabled = enabled) }

    fun setDailyLogMinutes(minutes: Int) = updateReminders { it.copy(dailyLogMinutes = minutes.coerceIn(0, 23 * 60 + 59)) }

    fun setPeriodReminderEnabled(enabled: Boolean) = updateReminders { it.copy(periodEnabled = enabled) }

    fun setPeriodReminderDays(days: Int) = updateReminders { it.copy(periodDaysBefore = days.coerceIn(1, 7)) }

    private fun updateReminders(transform: (ReminderSettings) -> ReminderSettings) {
        viewModelScope.launch {
            repo.updateReminders(transform)
            Reminders.schedule(app, state.value.reminders)
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            dao.clear()
            repo.reset()
            Reminders.cancelAll(app)
        }
    }

    fun summaryText(): String {
        val current = state.value
        val prediction = current.prediction ?: return ""
        return DataSummary.build(current.profile.goal, prediction, current.logs.values.toList())
    }

    fun backupJson(): String {
        val current = state.value
        return BackupCodec.encode(current.profile, current.reminders, current.logs.values.toList())
    }

    /** Replaces every log, the cycle settings and the reminder settings with a backup file. */
    fun restoreBackup(data: BackupData) {
        viewModelScope.launch {
            dao.clear()
            dao.upsertAll(data.logs.map { it.toEntity() })
            repo.restore(data.profile, data.reminders)
            Reminders.schedule(app, data.reminders)
        }
    }

    // ---------------------------------------------------------------- In-app update

    private suspend fun autoCheckForUpdate() {
        val prefs = repo.readUpdatePreferences()
        val today = LocalDate.now().toEpochDay()
        if (prefs.lastCheckDay == today) return
        repo.setUpdateLastCheckDay(today)
        when (val result = updates.fetchLatest()) {
            is UpdateResult.Ok -> {
                val info = result.value
                val newer = UpdateCheck.isNewer(info, BuildConfig.VERSION_NAME, BuildConfig.BUILD_NUMBER)
                if (newer && info.key != prefs.dismissedKey) {
                    updateFlow.update { it.copy(info = info, message = null) }
                }
            }
            is UpdateResult.Error -> Unit // Quiet on the automatic check; manual check shows errors.
        }
    }

    /** Manual "Check for updates". Shows "You are up to date" or the new version and notes. */
    fun checkForUpdates() {
        viewModelScope.launch {
            updateFlow.update { it.copy(checking = true, downloading = false, downloadedPath = null, message = null, info = null) }
            repo.setUpdateLastCheckDay(LocalDate.now().toEpochDay())
            when (val result = updates.fetchLatest()) {
                is UpdateResult.Ok -> {
                    val info = result.value
                    if (UpdateCheck.isNewer(info, BuildConfig.VERSION_NAME, BuildConfig.BUILD_NUMBER)) {
                        repo.clearDismissedUpdateKey()
                        updateFlow.update {
                            it.copy(checking = false, info = info, message = "Version ${info.versionName} is ready to download.")
                        }
                    } else {
                        updateFlow.update {
                            it.copy(checking = false, info = null, message = "You are up to date.")
                        }
                    }
                }
                is UpdateResult.Error -> updateFlow.update {
                    it.copy(checking = false, message = result.message)
                }
            }
        }
    }

    /** Dismisses the offered update for this version, so the start check will not nag again. */
    fun dismissUpdate() {
        val info = updateFlow.value.info ?: return
        viewModelScope.launch {
            repo.setDismissedUpdateKey(info.key)
            updateFlow.update { it.copy(info = null, message = null, downloadedPath = null) }
        }
    }

    /** Downloads the APK to the cache and checks it opens. Installing needs a second tap. */
    fun downloadUpdate() {
        val info = updateFlow.value.info ?: return
        if (updateFlow.value.downloading) return
        viewModelScope.launch {
            updateFlow.update { it.copy(downloading = true, message = "Downloading the update…") }
            when (val result = updates.downloadApk(info.apkUrl)) {
                is UpdateResult.Ok -> updateFlow.update {
                    it.copy(
                        downloading = false,
                        downloadedPath = result.value.absolutePath,
                        message = "Update downloaded. Tap Install update to open the Android installer."
                    )
                }
                is UpdateResult.Error -> updateFlow.update {
                    it.copy(downloading = false, message = result.message)
                }
            }
        }
    }

    /** True when Android allows Willow to open its own update installer. */
    fun canInstallUpdates(): Boolean = updates.canInstall()

    /** Opens the Android installer for the downloaded APK. Only called from an Update tap. */
    fun installDownloadedUpdate() {
        val path = updateFlow.value.downloadedPath ?: return
        when (val result = updates.install(File(path))) {
            is UpdateResult.Ok -> updateFlow.update {
                it.copy(message = "Follow the Android installer to finish the update.")
            }
            is UpdateResult.Error -> updateFlow.update {
                it.copy(message = result.message)
            }
        }
    }

    /** Android settings page where the user allows installs from Willow. */
    fun installPermissionSettingsIntent(): Intent = updates.installSettingsIntent()

    /** Result of returning from the install-permission settings page. */
    fun onInstallPermissionResult(granted: Boolean) {
        if (updateFlow.value.info == null) return
        updateFlow.update {
            it.copy(
                message = when {
                    granted && it.downloadedPath != null -> "Install permission is on. Tap Install update to open the Android installer."
                    granted -> "Install permission is on."
                    else -> "Install permission is still off. Willow needs it to install an update."
                }
            )
        }
    }

    // ---------------------------------------------------------------- Health Connect

    /** What this phone can do with Health Connect right now. Never throws. */
    fun healthConnectAvailability(): HealthConnectAvailability = health.availability()

    /** Checks the saved switch and the current permissions. Safe to call at any time. */
    private suspend fun refreshHealthConnect(enabled: Boolean) {
        val availability = health.availability()
        val granted = if (enabled && availability == HealthConnectAvailability.AVAILABLE) {
            health.grantedPermissions()
        } else {
            emptySet()
        }
        val connected = enabled && availability == HealthConnectAvailability.AVAILABLE &&
            granted.containsAll(HealthConnectManager.permissions)
        healthFlow.update { current ->
            current.copy(
                enabled = enabled,
                connected = connected,
                needsPermission = enabled && availability == HealthConnectAvailability.AVAILABLE && !connected
            )
        }
    }

    /**
     * Result of the Health Connect permission screen. When every permission is granted,
     * Willow saves the switch as on and runs the first sync. When anything is refused, the
     * switch stays off and nothing is shared.
     */
    fun onHealthConnectPermissionsResult(granted: Set<String>) {
        viewModelScope.launch {
            if (!granted.containsAll(HealthConnectManager.permissions)) {
                repo.setHealthConnectEnabled(false)
                healthFlow.update {
                    it.copy(
                        enabled = false,
                        connected = false,
                        needsPermission = false,
                        busy = false,
                        message = "Not connected. Willow needs permission to read and write health data. Nothing was shared."
                    )
                }
                return@launch
            }
            repo.setHealthConnectEnabled(true)
            healthFlow.update {
                it.copy(enabled = true, connected = true, needsPermission = false, busy = true, message = null)
            }
            val message = runHealthConnectSync()
            healthFlow.update { it.copy(busy = false, message = message) }
        }
    }

    /** Shares local logs with Health Connect and brings in records that are already there. */
    fun syncHealthConnect() {
        viewModelScope.launch {
            healthFlow.update { it.copy(busy = true, message = null) }
            val granted = health.grantedPermissions()
            if (!granted.containsAll(HealthConnectManager.permissions)) {
                refreshHealthConnect(enabled = true)
                healthFlow.update {
                    it.copy(
                        busy = false,
                        message = "Health Connect needs permission again. Turn the switch off and on to allow it."
                    )
                }
                return@launch
            }
            val message = runHealthConnectSync()
            healthFlow.update { it.copy(busy = false, connected = true, message = message) }
        }
    }

    /** Turns Health Connect sync off and removes Willow's access. Local data stays in Willow. */
    fun disableHealthConnect() {
        viewModelScope.launch {
            health.revokePermissions()
            repo.setHealthConnectEnabled(false)
            healthFlow.update {
                it.copy(
                    enabled = false,
                    connected = false,
                    needsPermission = false,
                    busy = false,
                    message = "Health Connect is off. Willow stopped sharing data."
                )
            }
        }
    }

    private suspend fun runHealthConnectSync(): String {
        val current = state.value
        val incoming = health.pull()
        val merged = HealthConnectMapper.mergeFilled(current.logs, incoming)
        val changed = HealthConnectMapper.changedDays(current.logs, merged)
        if (changed.isNotEmpty()) dbWrite(changed)

        // A newer period run brought in from Health Connect becomes the current cycle start.
        val newestRunStart = CyclePredictor.periodRuns(merged.values.filter { it.isPeriodDay }.map { it.date })
            .lastOrNull()?.first()
        if (newestRunStart != null && newestRunStart.isAfter(current.profile.lastPeriodStart)) {
            repo.updateProfile { it.copy(lastPeriodStart = newestRunStart) }
        }

        val pushed = health.pushAll(merged.values)
        val imported = changed.size
        val shared = merged.size
        return when {
            !pushed -> "Imported $imported ${dayWord(imported)} from Health Connect. Could not share your logs with Health Connect."
            imported == 0 -> "Connected. Willow shared $shared ${dayWord(shared)} with Health Connect. No new records to import."
            else -> "Connected. Imported $imported ${dayWord(imported)} from Health Connect and shared $shared ${dayWord(shared)}."
        }
    }

    private suspend fun dbWrite(logs: List<DayLog>) {
        dao.upsertAll(logs.map { it.toEntity() })
    }

    private fun dayWord(count: Int): String = if (count == 1) "day" else "days"

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { MainViewModel(application) }
        }
    }
}
