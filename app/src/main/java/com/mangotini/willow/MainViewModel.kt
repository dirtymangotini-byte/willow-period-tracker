package com.mangotini.willow

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mangotini.willow.data.BackupCodec
import com.mangotini.willow.data.BackupData
import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.data.UserProfile
import com.mangotini.willow.data.toDomain
import com.mangotini.willow.data.toEntity
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DataSummary
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.health.HealthConnectAvailability
import com.mangotini.willow.health.HealthConnectManager
import com.mangotini.willow.health.HealthConnectMapper
import com.mangotini.willow.notifications.Reminders
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** State of the optional Health Connect sync. Off by default. */
data class HealthConnectState(
    val enabled: Boolean = false,
    val connected: Boolean = false,
    val needsPermission: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null
)

data class WillowUiState(
    val loaded: Boolean = false,
    val profile: UserProfile = UserProfile(),
    val reminders: ReminderSettings = ReminderSettings(),
    val logs: Map<LocalDate, DayLog> = emptyMap(),
    val prediction: CyclePrediction? = null,
    val healthConnect: HealthConnectState = HealthConnectState()
)

/** One view model for the whole app. The data set is small, so screens share one state. */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as WillowApp
    private val repo = app.container.repository
    private val dao = app.container.logDao
    private val health = HealthConnectManager(application)
    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val healthFlow = MutableStateFlow(HealthConnectState())

    val state: StateFlow<WillowUiState> =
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
            .stateIn(viewModelScope, SharingStarted.Eagerly, WillowUiState())

    init {
        // Health Connect stays off until the user turns it on, and stays off until the
        // permissions it needs are granted.
        viewModelScope.launch {
            repo.healthConnectEnabledFlow.collect { enabled -> refreshHealthConnect(enabled) }
        }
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

    fun saveLog(log: DayLog) {
        viewModelScope.launch {
            val current = state.value
            val previousDay = current.logs[log.date.minusDays(1)]?.isPeriodDay == true
            dao.upsert(log.toEntity())
            // A new period run that starts after the saved start becomes the current cycle start.
            if (log.isPeriodDay && !previousDay && log.date.isAfter(current.profile.lastPeriodStart)) {
                repo.updateProfile { it.copy(lastPeriodStart = log.date) }
            }
            // Share the day only when the user has turned Health Connect on and allowed it.
            if (healthFlow.value.connected) {
                val allLogs = current.logs + (log.date to log)
                health.pushLog(log, allLogs.values)
            }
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
