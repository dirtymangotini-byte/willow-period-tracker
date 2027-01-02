package com.mangotini.willow

import android.app.Application
import android.content.Intent
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mangotini.willow.data.AutoBackup
import com.mangotini.willow.data.BackupCodec
import com.mangotini.willow.data.BackupData
import com.mangotini.willow.data.BackupSaveResult
import com.mangotini.willow.data.BackupService
import com.mangotini.willow.data.CustomEntryDao
import com.mangotini.willow.data.CustomEntryEntity
import com.mangotini.willow.data.DayLogDao
import com.mangotini.willow.data.DayLogEntity
import com.mangotini.willow.data.EncryptedBackup
import com.mangotini.willow.data.ErrorLog
import com.mangotini.willow.data.PrivacySettings
import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.data.UserProfile
import com.mangotini.willow.data.toDomain
import com.mangotini.willow.data.TransferCodec
import com.mangotini.willow.data.toEntity
import com.mangotini.willow.domain.ClinicReport
import com.mangotini.willow.domain.ClinicSummary
import com.mangotini.willow.domain.ContraceptionKind
import com.mangotini.willow.domain.DatedPlan
import com.mangotini.willow.domain.DatingMethod
import com.mangotini.willow.domain.DoseOutcome
import com.mangotini.willow.domain.OnboardingAnswers
import com.mangotini.willow.domain.Person
import com.mangotini.willow.domain.Plans
import com.mangotini.willow.domain.DoctorReportBuilder
import com.mangotini.willow.domain.DoctorReportOptions
import com.mangotini.willow.domain.DoctorReportResult
import com.mangotini.willow.domain.LearnBookmarks
import com.mangotini.willow.domain.HealthLibrary
import com.mangotini.willow.domain.ProvenanceRules
import com.mangotini.willow.domain.ReminderHistory
import com.mangotini.willow.domain.ReminderKind
import com.mangotini.willow.domain.ReminderPreset
import com.mangotini.willow.domain.ReminderPresets
import com.mangotini.willow.domain.ReminderRecord
import com.mangotini.willow.domain.PregnancyDatingCalc
import com.mangotini.willow.domain.ReliefEntry
import com.mangotini.willow.domain.TransferMerge
import com.mangotini.willow.domain.ContraceptionMethod
import com.mangotini.willow.domain.HygieneProduct
import com.mangotini.willow.domain.HygieneReminder
import com.mangotini.willow.domain.PillMark
import com.mangotini.willow.domain.PillPack
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.CustomEntry
import com.mangotini.willow.domain.CustomKind
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DataSummary
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.DiagnosticsInput
import com.mangotini.willow.domain.DiagnosticsReport
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.CycleContext
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.LogGroup
import com.mangotini.willow.domain.LogOptions
import com.mangotini.willow.domain.NotificationStyle
import com.mangotini.willow.domain.PregnantRange
import com.mangotini.willow.domain.Pronouns
import com.mangotini.willow.domain.ReminderPlan
import com.mangotini.willow.domain.TtcEvidence
import com.mangotini.willow.domain.TrackerImport
import com.mangotini.willow.domain.TrackingFor
import com.mangotini.willow.health.HealthConnectAvailability
import com.mangotini.willow.health.HealthConnectManager
import com.mangotini.willow.health.HealthConnectMapper
import com.mangotini.willow.notifications.Reminders
import com.mangotini.willow.widget.CalendarWidgetProvider
import com.mangotini.willow.security.PassphraseVault
import com.mangotini.willow.security.PinLock
import com.mangotini.willow.text.AppStrings
import com.mangotini.willow.updates.UpdateCheck
import com.mangotini.willow.updates.UpdateInfo
import com.mangotini.willow.updates.UpdateManager
import com.mangotini.willow.updates.UpdateResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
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

/** State of the optional app lock. [locked] hides every screen behind the PIN or biometric prompt. */
data class LockUiState(
    val locked: Boolean = false,
    val biometricAvailable: Boolean = false
)

data class WillowUiState(
    val loaded: Boolean = false,
    val profile: UserProfile = UserProfile(),
    val reminders: ReminderSettings = ReminderSettings(),
    val logs: Map<LocalDate, DayLog> = emptyMap(),
    val prediction: CyclePrediction? = null,
    val healthConnect: HealthConnectState = HealthConnectState(),
    val update: UpdateUiState = UpdateUiState(),
    val privacy: PrivacySettings = PrivacySettings(),
    val lock: LockUiState = LockUiState(),
    /** Pregnant date ranges. Predictions stay off inside them. */
    val pregnantRanges: List<PregnantRange> = emptyList(),
    val pillPack: PillPack? = null,
    val pillMarks: Map<LocalDate, PillMark> = emptyMap(),
    val contraception: List<ContraceptionMethod> = emptyList(),
    val hygiene: List<HygieneReminder> = HygieneReminder.defaults(),
    /** User-defined symptoms and moods, oldest position first. */
    val customEntries: List<CustomEntry> = emptyList(),
    /** Last backup save error, shown in Settings until the next try. */
    val backupError: String? = null,
    /** Last transfer or merge message, shown on the People and transfer screen. */
    val transferMessage: String? = null,
    /** Saved Learn article ids, in save order. */
    val savedArticles: List<String> = emptyList(),
    /** Done and missed records for reminders. */
    val reminderHistory: List<ReminderRecord> = emptyList()
)

/** One view model for the whole app. The data set is small, so screens share one state. */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as WillowApp
    private val repo = app.container.repository
    private val dao: DayLogDao get() = app.container.logDao
    private val customDao: CustomEntryDao get() = app.container.customDao
    private val health = HealthConnectManager(application)
    private val updates = UpdateManager(application)
    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val healthFlow = MutableStateFlow(HealthConnectState())
    private val updateFlow = MutableStateFlow(UpdateUiState())
    private val transferFlow = MutableStateFlow<String?>(null)
    private val privacyFlow = MutableStateFlow(PrivacySettings())
    private val lockFlow = MutableStateFlow(LockUiState())
    private val backupErrorFlow = MutableStateFlow<String?>(null)
    private var backgroundAt: Long? = null
    /** Serialises log changes so a fast save and delete cannot leave a stale saved period start. */
    private val logMutex = Mutex()

    /**
     * The database stays closed until the privacy settings are known and, when App lock is on,
     * until the lock gate has passed. While the gate is closed, logs are not read at all.
     */
    private val privacyKnown = MutableStateFlow(false)
    private val dbGate = MutableStateFlow(false)

    private val logsFlow: Flow<List<DayLogEntity>?> =
        combine(privacyKnown, dbGate) { known, open -> known to open }
            .flatMapLatest { (known, open) ->
                if (known && open) {
                    app.container.logDao.observeAll().map { it as List<DayLogEntity>? }
                } else {
                    flowOf(null)
                }
            }

    private val customEntriesFlow: Flow<List<CustomEntry>> =
        combine(privacyKnown, dbGate) { known, open -> known to open }
            .flatMapLatest { (known, open) ->
                if (known && open) {
                    app.container.customDao.observeAll().map { list ->
                        list.map { it.toDomain() }
                    }
                } else {
                    flowOf(emptyList())
                }
            }

    private data class BeyondData(
        val pillPack: PillPack?,
        val pillMarks: Map<LocalDate, PillMark>,
        val contraception: List<ContraceptionMethod>,
        val hygiene: List<HygieneReminder>
    )

    private val beyondFlow: Flow<BeyondData> = combine(
        repo.pillPackFlow,
        repo.pillMarksFlow,
        repo.contraceptionFlow,
        repo.hygieneFlow
    ) { pack, marks, contraception, hygiene -> BeyondData(pack, marks, contraception, hygiene) }

    private val baseState =
        combine(
            combine(repo.profileFlow, repo.remindersFlow, logsFlow) { profile, reminders, entities ->
                Triple(profile, reminders, entities)
            },
            combine(todayFlow, repo.pregnantRangesFlow, customEntriesFlow) { today, pregnant, custom ->
                Triple(today, pregnant, custom)
            }
        ) { (profile, reminders, entities), (today, pregnant, custom) ->
            val ready = entities != null
            val logs = entities?.map { it.toDomain() }?.associateBy { it.date } ?: emptyMap()
            val periodDays = logs.values.filter { it.isPeriodDay }.map { it.date }
            val cycleProfile = profile.toCycleProfile()
            // BBT evidence anchors the next period in TTC mode only. Cycle-mode forecasts are unchanged.
            val bbtAnchor = if (profile.goal == Goal.TRYING_TO_CONCEIVE) {
                val cycleStart = periodDays.filter { it.isAfter(cycleProfile.lastPeriodStart) }.maxOrNull()
                    ?: cycleProfile.lastPeriodStart
                TtcEvidence.nextPeriodAnchor(logs.values, cycleStart)
            } else {
                null
            }
            val prediction = CyclePredictor.predict(cycleProfile, periodDays, today, pregnant, bbtAnchor)
            WillowUiState(
                loaded = ready,
                profile = profile,
                reminders = reminders,
                logs = logs,
                prediction = if (ready) prediction else null,
                pregnantRanges = pregnant,
                customEntries = custom
            )
        }.let { base ->
            combine(base, combine(healthFlow, privacyFlow) { hc, privacy -> hc to privacy }) { ui, (hc, privacy) ->
                ui.copy(healthConnect = hc, privacy = privacy)
            }
        }.let { base ->
            combine(base, beyondFlow) { ui, beyond ->
                ui.copy(
                    pillPack = beyond.pillPack,
                    pillMarks = beyond.pillMarks,
                    contraception = beyond.contraception,
                    hygiene = beyond.hygiene
                )
            }
        }.let { base ->
            combine(base, combine(repo.savedArticlesFlow, repo.reminderHistoryFlow) { saved, history -> saved to history }) { ui, (saved, history) ->
                ui.copy(savedArticles = saved, reminderHistory = history)
            }
        }

    val state: StateFlow<WillowUiState> =
        combine(
            combine(baseState, updateFlow, backupErrorFlow) { ui, update, backupError ->
                ui.copy(update = update, backupError = backupError)
            },
            combine(lockFlow, transferFlow) { lock, message -> lock to message }
        ) { ui, (lock, message) -> ui.copy(lock = lock, transferMessage = message) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, WillowUiState())

    init {
        // Health Connect stays off until the user turns it on, and stays off until the
        // permissions it needs are granted.
        viewModelScope.launch {
            repo.healthConnectEnabledFlow.collect { enabled -> refreshHealthConnect(enabled) }
        }
        // Privacy settings: the lock starts closed on a cold start when it is turned on.
        // The database opens only after the settings are known and the gate is open.
        viewModelScope.launch {
            var first = true
            repo.privacyFlow.collect { privacy ->
                privacyFlow.value = privacy
                val biometric = privacy.biometricEnabled && biometricHardwareAvailable()
                if (first) {
                    privacyKnown.value = true
                    if (!privacy.lockEnabled) openDatabaseForSession()
                }
                lockFlow.update { current ->
                    val locked = when {
                        !privacy.lockEnabled -> false
                        first -> true
                        else -> current.locked
                    }
                    current.copy(locked = locked, biometricAvailable = biometric)
                }
                first = false
            }
        }
        // One quiet update check at app start, at most once a day, never blocking the UI.
        viewModelScope.launch { autoCheckForUpdate() }
    }

    /** Opens the encrypted database (or plain Room under Robolectric) and starts reading logs. */
    private fun openDatabaseForSession() {
        if (dbGate.value) return
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { app.container.openDatabase() }
            }.onSuccess {
                dbGate.value = true
            }.onFailure { error ->
                ErrorLog.record(app, "Database open failed: ${error.javaClass.simpleName}: ${error.message.orEmpty()}")
            }
        }
    }

    /** Closes the database and stops reading logs. Used when the lock gate closes. */
    private fun lockSession(lockApp: Boolean) {
        if (lockApp) lockFlow.update { it.copy(locked = true) }
        dbGate.value = false
        viewModelScope.launch(Dispatchers.IO) {
            app.container.closeDatabase()
        }
    }

    /** Call when the app comes back to the foreground, so "today" never goes stale. */
    fun refreshToday() {
        todayFlow.value = LocalDate.now()
        viewModelScope.launch {
            refreshHealthConnect(state.value.healthConnect.enabled)
            runAutoBackupIfDue()
        }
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
     * days too, including days after today. Those days stay editable and can be removed.
     */
    fun saveLog(log: DayLog) {
        viewModelScope.launch {
            logMutex.withLock {
                val current = state.value
                val activeAuthor = current.profile.activeAuthor
                val stamped = ProvenanceRules.afterManualEdit(
                    if (log.author.isBlank() && activeAuthor.isNotBlank()) log.copy(author = activeAuthor) else log
                )
                val previousIsPeriod = current.logs[stamped.date.minusDays(1)]?.isPeriodDay == true
                val startsPeriod = stamped.isPeriodDay && !previousIsPeriod
                val written = mutableListOf(stamped)
                dao.upsert(stamped.toEntity())
                if (startsPeriod) {
                    val periodLength = current.prediction?.effectivePeriodLength ?: current.profile.periodLength
                    val fills = CyclePredictor.periodDaysFromStart(stamped.date, periodLength)
                        .filter { it != stamped.date }
                        .mapNotNull { date ->
                            val existing = current.logs[date]
                            when {
                                existing == null -> DayLog(date = date, flow = FlowLevel.MEDIUM, author = activeAuthor)
                                existing.flow?.isPeriod == true -> null
                                else -> ProvenanceRules.afterManualEdit(existing.copy(flow = FlowLevel.MEDIUM))
                            }
                        }
                    if (fills.isNotEmpty()) {
                        dao.upsertAll(fills.map { it.toEntity() })
                        written += fills
                    }
                }
                val allLogs = current.logs + written.associateBy { it.date }
                if (stamped.isPeriodDay || startsPeriod) syncLastPeriodStart(allLogs)
                // Share the day only when the user has turned Health Connect on and allowed it.
                if (healthFlow.value.connected) {
                    health.pushAll(allLogs.values)
                }
                CalendarWidgetProvider.updateAll(app)
                runAutoBackupIfDue()
            }
        }
    }

    /**
     * Logs a period that started on [start], for example one from months ago. That day and the
     * following days up to the effective period length are marked as period days. The days stay
     * editable and can be deleted.
     */
    fun logPeriod(start: LocalDate) {
        viewModelScope.launch {
            logMutex.withLock {
                val current = state.value
                val today = LocalDate.now()
                val startDate = if (start.isAfter(today)) today else start
                val periodLength = current.prediction?.effectivePeriodLength ?: current.profile.periodLength
                val days = CyclePredictor.periodDaysFromStart(startDate, periodLength)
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
                syncLastPeriodStart(allLogs)
                if (healthFlow.value.connected) health.pushAll(allLogs.values)
                CalendarWidgetProvider.updateAll(app)
                runAutoBackupIfDue()
            }
        }
    }

    /**
     * Deletes the whole period run that contains [day]: its period days are cleared from the
     * logs. A day with other details keeps them; an empty day is removed. Predictions rebuild
     * from the remaining logs.
     */
    fun deletePeriod(day: LocalDate) {
        viewModelScope.launch {
            logMutex.withLock {
                val current = state.value
                val periodDays = current.logs.values.filter { it.isPeriodDay }.map { it.date }
                val run = CyclePredictor.periodRunContaining(periodDays, day)
                if (run.isEmpty()) return@withLock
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
                syncLastPeriodStart(allLogs)
                if (healthFlow.value.connected) health.pushAll(allLogs.values)
                runAutoBackupIfDue()
            }
        }
    }

    /**
     * Keeps the saved last period start in line with the logs: the newest logged run wins. If
     * the saved start is later than every logged run, the newest logged run becomes the start,
     * so a past period is not hidden behind an old onboarding date.
     */
    private suspend fun syncLastPeriodStart(logs: Map<LocalDate, DayLog>) {
        val periodDays = logs.values.filter { it.isPeriodDay }.map { it.date }
        val newest = CyclePredictor.periodRuns(periodDays).lastOrNull()?.first() ?: return
        // Read the latest saved profile inside the update so fast save/delete changes cannot
        // overwrite each other with a stale last period start.
        repo.updateProfile { profile ->
            val hasAtOrAfterProfile = periodDays.any { !it.isBefore(profile.lastPeriodStart) }
            val next = when {
                newest.isAfter(profile.lastPeriodStart) -> newest
                !hasAtOrAfterProfile -> newest
                else -> profile.lastPeriodStart
            }
            if (next == profile.lastPeriodStart) profile else profile.copy(lastPeriodStart = next)
        }
    }

    /**
     * Switches the life-stage or goal mode. All modes read and write the same logs, so no data
     * is lost or hidden when the mode changes.
     */
    fun setGoal(goal: Goal) = updateProfile { it.copy(goal = goal) }

    /** Sets or clears the due date used by pregnancy mode. */
    fun setPregnancyDueDate(date: LocalDate?) = updateProfile { it.copy(pregnancyDueDate = date) }

    // ---------------------------------------------------------------- v2.4.0 goal-mode depth

    fun completeOnboardingAnswers(answers: OnboardingAnswers) {
        viewModelScope.launch {
            repo.completeOnboardingAnswers(answers)
            Reminders.schedule(app, state.value.reminders)
        }
    }

    /** Sets the pregnancy due date from a dating method. Provisional for LMP, conception and IVF; borrowed for clinician EDD. */
    fun setPregnancyDating(method: DatingMethod, inputDate: LocalDate) {
        val result = PregnancyDatingCalc.date(method, inputDate) ?: return
        updateProfile {
            it.copy(
                pregnancyDueDate = result.dueDate,
                pregnancyDatingMethod = method.name,
                pregnancyDatingInput = inputDate
            )
        }
    }

    /** Loss-safe exit: leaving pregnancy mode keeps the dates and asks nothing. */
    fun leavePregnancyMode() = updateProfile { it.copy(goal = Goal.TRACK_CYCLE) }

    fun savePlan(plan: DatedPlan) = updateProfile { profile ->
        profile.copy(plans = (profile.plans.filterNot { it.id == plan.id } + plan).sortedBy { it.start })
    }

    fun removePlan(planId: String) = updateProfile { profile ->
        profile.copy(plans = profile.plans.filterNot { it.id == planId })
    }

    fun markPlanDose(planId: String, date: LocalDate, outcome: DoseOutcome?) = updateProfile { profile ->
        profile.copy(plans = profile.plans.map { if (it.id == planId) Plans.markDose(it, date, outcome) else it })
    }

    fun addReliefEntry(entry: ReliefEntry) = updateProfile { profile ->
        profile.copy(reliefEntries = com.mangotini.willow.domain.Perimenopause.addRelief(profile.reliefEntries, entry))
    }

    fun removeReliefEntry(entry: ReliefEntry) = updateProfile { profile ->
        profile.copy(reliefEntries = com.mangotini.willow.domain.Perimenopause.removeRelief(profile.reliefEntries, entry))
    }

    /** Adds a person who shares this phone. The first person becomes active. */
    fun addPerson(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        updateProfile { profile ->
            if (profile.people.any { it.name.equals(clean, ignoreCase = true) }) profile
            else {
                val person = Person.create(clean)
                val first = profile.people.isEmpty()
                profile.copy(
                    people = profile.people + person,
                    activePersonId = if (first) person.id else profile.activePersonId
                )
            }
        }
    }

    /** Current person's transfer code with every entry tagged with its author. */
    fun transferCode(): String {
        val profile = state.value.profile
        val author = profile.activeAuthor.ifBlank { "Me" }
        return TransferCodec.encode(author, state.value.logs.values.toList())
    }

    /**
     * Merges a transfer code into the local logs, both ways: entries with new dates are added
     * and keep their original author; entries already present stay. Saves the result for the
     * active person.
     */
    fun importTransferCode(code: String) {
        val incoming = TransferCodec.decode(code)
        if (incoming == null) {
            transferFlow.value = AppStrings.get(R.string.transfer_code_invalid)
            return
        }
        viewModelScope.launch {
            runCatching {
                val profile = state.value.profile
                val author = profile.activeAuthor.ifBlank { "Me" }
                val local = state.value.logs.values.map { if (it.author.isBlank()) it.copy(author = author) else it }
                val outcome = TransferMerge.merge(local, incoming)
                dao.clear()
                dao.upsertAll(outcome.logs.map { it.toEntity() })
                val updatedPeople = profile.people.map { person ->
                    if (person.id == profile.activePersonId) person.copy(logsCode = TransferCodec.encode(author, outcome.logs))
                    else person
                }
                repo.updateProfile { it.copy(people = updatedPeople) }
                transferFlow.value = AppStrings.get(R.string.transfer_merged, outcome.added, outcome.keptLocal)
                CalendarWidgetProvider.updateAll(app)
            }.onFailure { error ->
                transferFlow.value = AppStrings.get(R.string.transfer_code_invalid)
                ErrorLog.record(app, "Transfer merge failed: ${error.javaClass.simpleName}: ${error.message.orEmpty()}")
            }
        }
    }

    /**
     * Switches the active person on this phone. The current person's logs are saved into their
     * household slot, and the other person's logs are loaded into the log store.
     */
    fun switchPerson(personId: String) {
        viewModelScope.launch {
            runCatching {
                val profile = state.value.profile
                if (profile.people.none { it.id == personId }) return@runCatching
                if (personId == profile.activePersonId) return@runCatching
                val currentAuthor = profile.activeAuthor.ifBlank { "Me" }
                val targetBefore = profile.people.firstOrNull { it.id == personId } ?: return@runCatching
                val savedCurrent = TransferCodec.encode(currentAuthor, state.value.logs.values.toList())
                val updatedPeople = profile.people.map { person ->
                    if (person.id == profile.activePersonId) person.copy(logsCode = savedCurrent) else person
                }
                val targetLogs = TransferCodec.decode(targetBefore.logsCode).orEmpty()
                dao.clear()
                if (targetLogs.isNotEmpty()) dao.upsertAll(targetLogs.map { it.toEntity() })
                val newestPeriod = targetLogs.filter { it.isPeriodDay }.map { it.date }.maxOrNull()
                repo.updateProfile { current ->
                    current.copy(
                        people = updatedPeople,
                        activePersonId = personId,
                        lastPeriodStart = newestPeriod ?: current.lastPeriodStart
                    )
                }
                transferFlow.value = AppStrings.get(R.string.people_switched, targetBefore.name)
                CalendarWidgetProvider.updateAll(app)
            }.onFailure { error ->
                ErrorLog.record(app, "Person switch failed: ${error.javaClass.simpleName}: ${error.message.orEmpty()}")
            }
        }
    }

    fun clearTransferMessage() { transferFlow.value = null }

    // ---------------------------------------------------------------- Log groups (rich log)

    /** Shows or hides one optional group in the detailed log. Hiding keeps logged values. */
    fun setLogGroupVisible(group: LogGroup, visible: Boolean) {
        privacyFlow.update { current ->
            val nextGroups = if (visible) current.logGroups + group else current.logGroups - group
            val nextFavourites = if (visible) current.favouriteLogGroups else current.favouriteLogGroups - group
            current.copy(logGroups = nextGroups, favouriteLogGroups = nextFavourites)
        }
        viewModelScope.launch {
            repo.updatePrivacy { current ->
                val nextGroups = if (visible) current.logGroups + group else current.logGroups - group
                val nextFavourites = if (visible) current.favouriteLogGroups else current.favouriteLogGroups - group
                current.copy(logGroups = nextGroups, favouriteLogGroups = nextFavourites)
            }
        }
    }

    /** Marks a log group as a favourite (shown first) or removes the mark. */
    fun toggleFavouriteLogGroup(group: LogGroup) {
        privacyFlow.update { current ->
            val nextFavourites = if (group in current.favouriteLogGroups) {
                current.favouriteLogGroups - group
            } else {
                current.favouriteLogGroups + group
            }
            current.copy(favouriteLogGroups = nextFavourites, logGroups = current.logGroups + group)
        }
        viewModelScope.launch {
            repo.updatePrivacy { current ->
                val nextFavourites = if (group in current.favouriteLogGroups) {
                    current.favouriteLogGroups - group
                } else {
                    current.favouriteLogGroups + group
                }
                current.copy(favouriteLogGroups = nextFavourites, logGroups = current.logGroups + group)
            }
        }
    }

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

    /** Health context that widens the forecast range by a few days and says why. */
    fun setCycleContext(context: CycleContext) = updateProfile { it.copy(cycleContext = context) }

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

    fun setPeriodReminderDays(days: Int) = updateReminders { it.copy(periodDaysBefore = days.coerceIn(1, 3)) }

    /** Applies any change to the flexible reminder settings and re-schedules every alarm. */
    fun updateReminderSettings(transform: (ReminderSettings) -> ReminderSettings) = updateReminders(transform)

    /** One-tap silence: stops every reminder until turned back on. */
    fun setSilencedAll(silenced: Boolean) = updateReminders { it.copy(silencedAll = silenced) }

    private fun updateReminders(transform: (ReminderSettings) -> ReminderSettings) {
        val next = transform(state.value.reminders)
        viewModelScope.launch {
            repo.updateReminders(transform)
            Reminders.schedule(app, next)
        }
    }

    // ---------------------------------------------------------------- Identity and simple mode

    private fun updatePrivacySettings(transform: (PrivacySettings) -> PrivacySettings) {
        privacyFlow.update(transform)
        viewModelScope.launch { repo.updatePrivacy(transform) }
    }

    fun setPronouns(pronouns: Pronouns) = updatePrivacySettings { it.copy(pronouns = pronouns) }

    fun setHideGenderedWords(hide: Boolean) = updatePrivacySettings { it.copy(hideGenderedWords = hide) }

    fun setTrackingFor(trackingFor: TrackingFor) = updatePrivacySettings { it.copy(trackingFor = trackingFor) }

    fun setSimpleMode(enabled: Boolean) = updatePrivacySettings { it.copy(simpleMode = enabled) }
    fun setReducedMotion(enabled: Boolean) = updatePrivacySettings { it.copy(reducedMotion = enabled) }

    /** Hides Willow in the app switcher and blocks screenshots on sensitive screens. */
    fun setBlockScreenshots(enabled: Boolean) = updatePrivacySettings { it.copy(blockScreenshots = enabled) }

    fun resetAllData() {
        viewModelScope.launch {
            dao.clear()
            customDao.clear()
            repo.reset()
            PassphraseVault.clear(app)
            Reminders.cancelAll(app)
        }
    }

    /** "Start fresh": wipes every local log, setting, reminder and the short error log. */
    fun startFresh() {
        viewModelScope.launch {
            ErrorLog.clear(app)
            dao.clear()
            customDao.clear()
            repo.reset()
            PassphraseVault.clear(app)
            Reminders.cancelAll(app)
        }
    }

    // ---------------------------------------------------------------- Clinic summary and diagnostics

    /** Plain diagnostics text for the Diagnostics screen. It contains no cycle details. */
    fun diagnosticsText(): String {
        val current = state.value
        val periodDays = current.logs.values.count { it.isPeriodDay }
        return DiagnosticsReport.build(
            DiagnosticsInput(
                appVersion = BuildConfig.VERSION_NAME,
                buildNumber = BuildConfig.BUILD_NUMBER,
                androidVersion = Build.VERSION.RELEASE ?: "unknown",
                sdkInt = Build.VERSION.SDK_INT,
                device = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                databaseVersion = 4,
                totalRows = current.logs.size,
                periodDays = periodDays,
                healthConnectEnabled = current.healthConnect.enabled,
                healthConnectGranted = current.healthConnect.connected,
                healthConnectAvailability = runCatching { health.availability().name }.getOrDefault("UNKNOWN"),
                reminderLines = ReminderPlan.describe(current.reminders),
                simpleMode = current.privacy.simpleMode,
                lockEnabled = current.privacy.lockEnabled,
                autoBackupEnabled = current.privacy.autoBackupEnabled,
                errorLines = ErrorLog.recent(app)
            )
        )
    }

    /** Clears the short recent error log kept on the phone. */
    fun clearErrorLog() = ErrorLog.clear(app)

    fun summaryText(): String {
        val current = state.value
        val prediction = current.prediction ?: return ""
        return DataSummary.build(current.profile.goal, prediction, current.logs.values.toList())
    }

    fun backupJson(): String {
        val current = state.value
        return runCatching {
            BackupCodec.encode(
                profile = current.profile,
                reminders = current.reminders,
                logs = current.logs.values.toList(),
                pregnantRanges = current.pregnantRanges,
                pillPack = current.pillPack,
                pillMarks = current.pillMarks,
                contraception = current.contraception,
                hygiene = current.hygiene
            )
        }.getOrElse { error ->
            ErrorLog.record(app, "Backup encode failed: ${error.javaClass.simpleName}: ${error.message.orEmpty()}")
            throw error
        }
    }

    /** Clears the last backup error message. */
    fun clearBackupError() {
        backupErrorFlow.value = null
    }

    /** Replaces every log, the cycle settings and the reminder settings with a backup file. */
    fun restoreBackup(data: BackupData) {
        viewModelScope.launch {
            runCatching {
                dao.clear()
                dao.upsertAll(data.logs.map { it.toEntity() })
                repo.restore(
                    data.profile,
                    data.reminders,
                    pillPack = data.pillPack,
                    pillMarks = data.pillMarks,
                    contraception = data.contraception,
                    hygiene = data.hygiene
                )
                repo.setPregnantRanges(data.pregnantRanges)
                Reminders.schedule(app, data.reminders)
                Reminders.syncBeyond(app)
                CalendarWidgetProvider.updateAll(app)
            }.onFailure { error ->
                ErrorLog.record(app, "Restore failed: ${error.javaClass.simpleName}: ${error.message.orEmpty()}")
            }
        }
    }

    // ---------------------------------------------------------------- Custom symptoms and moods

    /**
     * Adds a custom symptom or mood. Returns false when the name is blank, too long after
     * trimming, or already used by a built-in option or another custom entry of the same kind.
     */
    fun addCustomEntry(kind: CustomKind, name: String, colorHex: String, icon: String): Boolean {
        val clean = CustomEntry.cleanName(name)
        if (clean.isEmpty()) return false
        val existing = state.value.customEntries.filter { it.kind == kind }.map { it.name.lowercase() }
        val builtIn = if (kind == CustomKind.SYMPTOM) LogOptions.symptoms else LogOptions.moods
        if (clean.lowercase() in existing || builtIn.any { it.lowercase() == clean.lowercase() }) return false
        val entry = CustomEntry(kind = kind, name = clean, colorHex = colorHex, icon = icon)
        viewModelScope.launch {
            val next = customDao.nextPosition(kind.name)
            customDao.upsert(entry.copy(position = next).toEntity())
        }
        return true
    }

    /** Renames or restyles a custom entry. A rename also updates the logs that use the old name. */
    fun updateCustomEntry(entry: CustomEntry, name: String, colorHex: String, icon: String): Boolean {
        val clean = CustomEntry.cleanName(name)
        if (clean.isEmpty()) return false
        val existing = state.value.customEntries
            .filter { it.kind == entry.kind && it.id != entry.id }
            .map { it.name.lowercase() }
        val builtIn = if (entry.kind == CustomKind.SYMPTOM) LogOptions.symptoms else LogOptions.moods
        if (clean.lowercase() in existing || builtIn.any { it.lowercase() == clean.lowercase() }) return false
        viewModelScope.launch {
            if (clean != entry.name) {
                val all = dao.getAll()
                val updated = all.mapNotNull { entity ->
                    val log = entity.toDomain()
                    val changed = if (entry.kind == CustomKind.SYMPTOM && entry.name in log.symptoms) {
                        log.copy(symptoms = log.symptoms - entry.name + clean)
                    } else if (entry.kind == CustomKind.MOOD && entry.name in log.moods) {
                        log.copy(moods = log.moods - entry.name + clean)
                    } else {
                        null
                    }
                    changed?.toEntity()
                }
                if (updated.isNotEmpty()) dao.upsertAll(updated)
            }
            customDao.upsert(entry.copy(name = clean, colorHex = colorHex, icon = icon).toEntity())
        }
        return true
    }

    fun setCustomEntryHidden(entry: CustomEntry, hidden: Boolean) {
        viewModelScope.launch { customDao.upsert(entry.copy(hidden = hidden).toEntity()) }
    }

    /** Moves a custom entry one place up or down inside its own kind. */
    fun moveCustomEntry(entry: CustomEntry, up: Boolean) {
        viewModelScope.launch {
            val sameKind = customDao.getAll().filter { it.kind == entry.kind.name }.sortedWith(
                compareBy<CustomEntryEntity> { it.position }.thenBy { it.id }
            ).toMutableList()
            val index = sameKind.indexOfFirst { it.id == entry.id }
            val swapWith = if (up) index - 1 else index + 1
            if (index < 0 || swapWith !in sameKind.indices) return@launch
            val a = sameKind[index]
            val b = sameKind[swapWith]
            val posA = a.position
            val posB = b.position
            sameKind[index] = b.copy(position = if (posA == posB) posB + (if (up) 1 else -1) else posA)
            sameKind[swapWith] = a.copy(position = if (posA == posB) posA + (if (up) -1 else 1) else posB)
            customDao.upsertAll(sameKind)
        }
    }

    /** Removes the custom entry and removes its name from every log that used it. */
    fun deleteCustomEntry(entry: CustomEntry) {
        viewModelScope.launch {
            val all = dao.getAll()
            val updated = all.mapNotNull { entity ->
                val log = entity.toDomain()
                val changed = when {
                    entry.kind == CustomKind.SYMPTOM && entry.name in log.symptoms ->
                        log.copy(symptoms = log.symptoms - entry.name)
                    entry.kind == CustomKind.MOOD && entry.name in log.moods ->
                        log.copy(moods = log.moods - entry.name)
                    else -> null
                }
                changed?.toEntity()
            }
            if (updated.isNotEmpty()) dao.upsertAll(updated)
            customDao.delete(entry.id)
        }
    }

    // ---------------------------------------------------------------- Pregnant date ranges

    /** Adds a pregnant range, or replaces [original] when it is edited. End null means ongoing. */
    fun savePregnantRange(original: PregnantRange?, start: LocalDate, end: LocalDate?) {
        val range = PregnantRange.of(start, end) ?: return
        viewModelScope.launch {
            val current = state.value.pregnantRanges
            val next = current.filterNot { it == original } + range
            repo.setPregnantRanges(next)
            CalendarWidgetProvider.updateAll(app)
        }
    }

    fun removePregnantRange(range: PregnantRange) {
        viewModelScope.launch {
            repo.setPregnantRanges(state.value.pregnantRanges.filterNot { it == range })
            CalendarWidgetProvider.updateAll(app)
        }
    }

    // ---------------------------------------------------------------- Beyond periods

    fun setPillPack(start: LocalDate, packSize: Int) {
        val size = packSize.coerceIn(PillPack.MIN_SIZE, PillPack.MAX_SIZE)
        viewModelScope.launch { repo.setPillPack(PillPack(start, size)) }
    }

    fun removePillPack() {
        viewModelScope.launch {
            repo.setPillPack(null)
            repo.clearPillMarks()
        }
    }

    /** Marks today's pill as taken or skipped. Tapping the same mark again clears it. */
    fun markPill(date: LocalDate, mark: PillMark) {
        val current = state.value.pillMarks[date]
        viewModelScope.launch { repo.setPillMark(date, if (current == mark) null else mark) }
    }

    fun addContraception(kind: ContraceptionKind, inUseSince: LocalDate, renewalDue: LocalDate) {
        if (renewalDue.isBefore(inUseSince)) return
        viewModelScope.launch {
            val current = state.value.contraception
            val id = (current.maxOfOrNull { it.id } ?: 0L) + 1L
            repo.setContraception(current + ContraceptionMethod(id, kind, inUseSince, renewalDue))
            Reminders.syncBeyond(app)
        }
    }

    fun removeContraception(method: ContraceptionMethod) {
        viewModelScope.launch {
            repo.setContraception(state.value.contraception.filterNot { it.id == method.id })
            Reminders.syncBeyond(app)
        }
    }

    fun setHygieneEnabled(product: HygieneProduct, enabled: Boolean) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val next = state.value.hygiene.map { reminder ->
                if (reminder.product != product) reminder
                else reminder.copy(
                    enabled = enabled,
                    lastChangedMillis = if (enabled && reminder.lastChangedMillis == null) now else reminder.lastChangedMillis
                )
            }
            repo.setHygiene(next)
            Reminders.syncBeyond(app)
        }
    }

    fun setHygieneInterval(product: HygieneProduct, hours: Int) {
        val clean = hours.coerceIn(HygieneReminder.MIN_HOURS, HygieneReminder.MAX_HOURS)
        viewModelScope.launch {
            val next = state.value.hygiene.map { reminder ->
                if (reminder.product != product) reminder else reminder.copy(intervalHours = clean)
            }
            repo.setHygiene(next)
            Reminders.syncBeyond(app)
        }
    }

    fun markHygieneChanged(product: HygieneProduct) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val next = state.value.hygiene.map { reminder ->
                if (reminder.product != product) reminder else reminder.copy(lastChangedMillis = now)
            }
            repo.setHygiene(next)
            Reminders.syncBeyond(app)
        }
    }

    fun setNeutralNotifications(enabled: Boolean) {
        privacyFlow.update { it.copy(neutralNotifications = enabled) }
        viewModelScope.launch {
            repo.updatePrivacy { it.copy(neutralNotifications = enabled) }
            CalendarWidgetProvider.updateAll(app)
        }
    }

    fun setHideNotificationContentOnLockScreen(hide: Boolean) {
        privacyFlow.update { it.copy(hideNotificationContentOnLockScreen = hide) }
        viewModelScope.launch { repo.updatePrivacy { it.copy(hideNotificationContentOnLockScreen = hide) } }
    }

    /**
     * Restores the days in [before] to their earlier state (null means the day had no log).
     * Used by the Undo action after a one-tap flow save. Safe: errors are logged, not thrown.
     */
    fun restoreLogs(before: Map<LocalDate, DayLog?>) {
        if (before.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                val current = state.value
                for ((date, log) in before) {
                    if (log == null || !log.hasAnything) dao.delete(date.toEpochDay()) else dao.upsert(log.toEntity())
                }
                val after = current.logs.toMutableMap()
                for ((date, log) in before) {
                    if (log == null || !log.hasAnything) after.remove(date) else after[date] = log
                }
                syncLastPeriodStart(after)
                if (healthFlow.value.connected) health.pushAll(after.values)
                runAutoBackupIfDue()
            }.onFailure { error ->
                ErrorLog.record(app, "Undo failed: ${error.javaClass.simpleName}: ${error.message.orEmpty()}")
            }
        }
    }

    // ---------------------------------------------------------------- Privacy: app lock

    /** Remembers when the app went to the background so the idle lock can be checked. */
    fun onAppBackground() {
        backgroundAt = System.currentTimeMillis()
    }

    /** Locks again when the app was in the background for at least the chosen idle time. */
    fun onAppForeground() {
        val privacy = privacyFlow.value
        val stoppedAt = backgroundAt
        backgroundAt = null
        if (privacy.lockEnabled && stoppedAt != null &&
            System.currentTimeMillis() - stoppedAt >= privacy.lockAfterMinutes * 60_000L
        ) {
            lockSession(lockApp = true)
        }
        refreshToday()
    }

    /** Turns the app lock on and saves a new salted PIN hash. False when the PIN is not allowed. */
    fun setAppLock(pin: String, biometric: Boolean, idleMinutes: Int): Boolean {
        if (!PinLock.isValidPinFormat(pin)) return false
        val salt = PinLock.newSalt()
        val hash = PinLock.hash(pin, salt)
        val idle = idleMinutes.coerceIn(1, 15)
        val biometricOn = biometric && biometricHardwareAvailable()
        privacyFlow.update {
            it.copy(
                lockEnabled = true,
                pinSalt = salt,
                pinHash = hash,
                biometricEnabled = biometricOn,
                lockAfterMinutes = idle
            )
        }
        viewModelScope.launch {
            repo.updatePrivacy {
                it.copy(
                    lockEnabled = true,
                    pinSalt = salt,
                    pinHash = hash,
                    biometricEnabled = biometricOn,
                    lockAfterMinutes = idle
                )
            }
        }
        return true
    }

    /** True when the PIN matches. Unlocks the app on success. */
    fun verifyPin(pin: String): Boolean {
        val privacy = privacyFlow.value
        val ok = PinLock.verify(pin, privacy.pinSalt, privacy.pinHash)
        if (ok) {
            lockFlow.update { it.copy(locked = false) }
            openDatabaseForSession()
        }
        return ok
    }

    /** Called only after Android's own fingerprint or face prompt has succeeded. */
    fun unlockWithBiometric() {
        if (privacyFlow.value.biometricEnabled) {
            lockFlow.update { it.copy(locked = false) }
            openDatabaseForSession()
        }
    }

    fun lockNow() {
        if (privacyFlow.value.lockEnabled) lockSession(lockApp = true)
    }

    fun disableAppLock() {
        privacyFlow.update { it.copy(lockEnabled = false, pinSalt = null, pinHash = null, biometricEnabled = false) }
        lockFlow.update { it.copy(locked = false) }
        openDatabaseForSession()
        viewModelScope.launch {
            repo.updatePrivacy { it.copy(lockEnabled = false, pinSalt = null, pinHash = null, biometricEnabled = false) }
        }
    }

    /** True when this phone has a fingerprint or face sensor Willow can use. */
    fun biometricHardwareAvailable(): Boolean = runCatching {
        BiometricManager.from(app).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }.getOrDefault(false)

    /** Chooses what reminders show in the notification shade and on the lock screen. */
    fun setNotificationStyle(style: NotificationStyle) {
        privacyFlow.update { it.copy(notificationStyle = style) }
        viewModelScope.launch {
            repo.updatePrivacy { it.copy(notificationStyle = style) }
            CalendarWidgetProvider.updateAll(app)
        }
    }

    // ---------------------------------------------------------------- Privacy: encrypted local backup

    private fun autoBackupDir(): File = File(app.filesDir, AutoBackup.DIR)

    /** The newest encrypted automatic backup on this phone, or null when none exists yet. */
    fun latestAutoBackupFile(): File? =
        autoBackupDir().listFiles()
            ?.filter { it.isFile && it.name.startsWith("willow-auto-") && it.name.endsWith(".willowbackup") }
            ?.maxByOrNull { it.name }

    /**
     * Turns on the scheduled encrypted backup. The passphrase is sealed in the Android keystore
     * on this phone so the schedule can run without asking again. The backup files need the
     * passphrase to open anywhere else. False when the passphrase is too short or cannot be sealed.
     * The first encrypted backup is written off the main thread; any failure becomes a message
     * in [WillowUiState.backupError] and a line in the phone-only error log, never a crash.
     */
    fun enableAutoBackup(passphrase: String, intervalDays: Int): Boolean {
        if (passphrase.length < EncryptedBackup.MIN_PASSPHRASE_LENGTH) return false
        backupErrorFlow.value = null
        if (!PassphraseVault.wrap(app, passphrase)) return false
        val interval = intervalDays.coerceAtLeast(1)
        privacyFlow.update { it.copy(autoBackupEnabled = true, autoBackupIntervalDays = interval) }
        viewModelScope.launch {
            runCatching {
                repo.updatePrivacy { it.copy(autoBackupEnabled = true, autoBackupIntervalDays = interval) }
                val today = LocalDate.now()
                backupNow(passphrase, today)?.let { message -> backupErrorFlow.value = message }
            }.onFailure { error ->
                ErrorLog.record(app, "Auto backup enable failed: ${error.javaClass.simpleName}: ${error.message.orEmpty()}")
                backupErrorFlow.value = AppStrings.get(R.string.backup_save_failed_reason, AppStrings.get(R.string.backup_error_unknown))
            }
        }
        return true
    }

    fun disableAutoBackup() {
        backupErrorFlow.value = null
        PassphraseVault.clear(app)
        privacyFlow.update { it.copy(autoBackupEnabled = false, autoBackupLastDay = null) }
        viewModelScope.launch {
            runCatching {
                repo.updatePrivacy { it.copy(autoBackupEnabled = false, autoBackupLastDay = null) }
            }.onFailure { error ->
                ErrorLog.record(app, "Auto backup disable failed: ${error.javaClass.simpleName}: ${error.message.orEmpty()}")
            }
        }
    }

    fun setAutoBackupInterval(days: Int) {
        val interval = days.coerceAtLeast(1)
        privacyFlow.update { it.copy(autoBackupIntervalDays = interval) }
        viewModelScope.launch {
            runCatching { repo.updatePrivacy { it.copy(autoBackupIntervalDays = interval) } }
        }
    }

    /**
     * Writes one encrypted automatic backup through BackupService (IO thread, all errors caught).
     * Returns an error message on failure, or null on success (and records the last day).
     */
    private suspend fun backupNow(passphrase: String, today: LocalDate): String? {
        val current = state.value
        val json = runCatching {
            BackupCodec.encode(current.profile, current.reminders, current.logs.values.toList(), current.pregnantRanges)
        }.getOrElse { error ->
            val message = AppStrings.get(R.string.backup_save_failed_reason, AppStrings.get(R.string.backup_error_unknown))
            ErrorLog.record(app, "Auto backup encode failed: ${error.javaClass.simpleName}: ${error.message.orEmpty()}")
            return message
        }
        val result = BackupService.saveEncryptedAutoBackup(app, json, passphrase, today)
        return when (result) {
            is BackupSaveResult.Ok -> {
                val day = today.toEpochDay()
                privacyFlow.update { it.copy(autoBackupLastDay = day) }
                runCatching { repo.updatePrivacy { it.copy(autoBackupLastDay = day) } }
                null
            }
            is BackupSaveResult.Error -> result.message
        }
    }

    /** Runs the scheduled encrypted backup when it is due. Silent: a failed backup never crashes. */
    private suspend fun runAutoBackupIfDue() {
        val privacy = privacyFlow.value
        if (!privacy.autoBackupEnabled) return
        if (!state.value.loaded) return
        val today = LocalDate.now()
        if (!AutoBackup.isDue(privacy.autoBackupLastDay, today.toEpochDay(), privacy.autoBackupIntervalDays)) return
        val passphrase = PassphraseVault.unwrap(app) ?: return
        runCatching { backupNow(passphrase, today) }.onFailure { error ->
            ErrorLog.record(app, "Auto backup failed: ${error.javaClass.simpleName}: ${error.message.orEmpty()}")
        }
    }

    // ---------------------------------------------------------------- Import and clinic summary

    /** Merges days imported from another tracker into the existing logs. Existing details win. */
    fun importLogs(imported: List<DayLog>) {
        viewModelScope.launch {
            val current = state.value
            val today = LocalDate.now()
            val clean = imported.filter { !it.date.isAfter(today) && it.hasAnything }
            if (clean.isEmpty()) return@launch
            val merged = TrackerImport.merge(current.logs, clean)
            if (merged.isEmpty()) return@launch
            dao.upsertAll(merged.map { it.toEntity() })
            val allLogs = current.logs + merged.associateBy { it.date }
            syncLastPeriodStart(allLogs)
            if (healthFlow.value.connected) health.pushAll(allLogs.values)
            runAutoBackupIfDue()
        }
    }

    /** Saves or removes a Learn article. The list is stored in settings, only the ids. */
    fun toggleSavedArticle(id: String) {
        viewModelScope.launch {
            val available = HealthLibrary.articles.map { it.id }.toSet()
            repo.updateSavedArticles { ids -> LearnBookmarks.toggle(ids, id, available) }
        }
    }

    /** Builds a doctor report for the chosen date range and sections. Choices are not stored. */
    fun doctorReport(options: DoctorReportOptions): DoctorReportResult? {
        val current = state.value
        val prediction = current.prediction ?: return null
        return DoctorReportBuilder.build(
            goal = current.profile.goal,
            prediction = prediction,
            logs = current.logs.values.toList(),
            today = LocalDate.now(),
            plans = current.profile.plans,
            options = options
        )
    }

    /** Records a reminder as done or missed in the local history. */
    fun recordReminderOutcome(kind: ReminderKind, atMillis: Long, done: Boolean) {
        viewModelScope.launch {
            repo.updateReminderHistory { records ->
                if (done) ReminderHistory.markDone(records, kind, atMillis)
                else ReminderHistory.markMissed(records, kind, atMillis)
            }
        }
    }

    /** Turns on one quick reminder preset. */
    fun applyReminderPreset(preset: ReminderPreset) = updateReminders { ReminderPresets.apply(it, preset) }

    /** Deletes imported Health Connect records only. Willow's own data stays. */
    fun deleteImportedHealthConnectRecords() {
        viewModelScope.launch {
            healthFlow.update { it.copy(busy = true, message = null) }
            val granted = health.grantedPermissions()
            if (!granted.containsAll(HealthConnectManager.permissions)) {
                refreshHealthConnect(enabled = true)
                healthFlow.update { it.copy(busy = false, message = AppStrings.get(R.string.vm_hc_needs_permission)) }
                return@launch
            }
            val deleted = health.deleteImportedRecords()
            healthFlow.update {
                it.copy(busy = false, message = AppStrings.get(R.string.vm_hc_deleted_imported, deleted))
            }
        }
    }

    /** Builds the one-page clinic summary from the current data. */
    fun clinicReport(): ClinicReport? {
        val current = state.value
        val prediction = current.prediction ?: return null
        return ClinicSummary.build(current.profile.goal, prediction, current.logs.values.toList(), LocalDate.now(), current.profile.plans)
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
                            it.copy(
                                checking = false,
                                info = info,
                                message = AppStrings.get(R.string.vm_update_ready_build, info.versionName, info.buildNumber)
                            )
                        }
                    } else {
                        updateFlow.update {
                            it.copy(
                                checking = false,
                                info = null,
                                message = AppStrings.get(R.string.vm_update_up_to_date)
                            )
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
            updateFlow.update {
                it.copy(downloading = true, message = AppStrings.get(R.string.vm_update_downloading))
            }
            when (val result = updates.downloadApk(UpdateCheck.selectApkUrl(info, android.os.Build.SUPPORTED_ABIS.toList()))) {
                is UpdateResult.Ok -> {
                    // Check the signature and version before the Install button is offered.
                    when (val check = updates.installCheck(result.value)) {
                        is UpdateResult.Ok -> updateFlow.update {
                            it.copy(
                                downloading = false,
                                downloadedPath = result.value.absolutePath,
                                message = AppStrings.get(R.string.vm_update_downloaded)
                            )
                        }
                        is UpdateResult.Error -> {
                            runCatching { result.value.delete() }
                            updateFlow.update {
                                it.copy(downloading = false, downloadedPath = null, message = check.message)
                            }
                        }
                    }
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
                it.copy(message = AppStrings.get(R.string.vm_update_follow_installer))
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
                    granted && it.downloadedPath != null -> AppStrings.get(R.string.vm_install_permission_ready)
                    granted -> AppStrings.get(R.string.vm_install_permission_on)
                    else -> AppStrings.get(R.string.vm_install_permission_off)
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
            val revoked = enabled && current.connected && !connected
            current.copy(
                enabled = enabled,
                connected = connected,
                needsPermission = enabled && availability == HealthConnectAvailability.AVAILABLE && !connected,
                message = if (revoked) AppStrings.get(R.string.vm_hc_permission_revoked) else current.message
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
                        message = AppStrings.get(R.string.vm_hc_not_connected)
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
                        message = AppStrings.get(R.string.vm_hc_needs_permission)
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
                    message = AppStrings.get(R.string.vm_hc_off)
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
            !pushed -> AppStrings.get(R.string.vm_hc_imported_not_pushed, dayPhrase(imported))
            imported == 0 -> AppStrings.get(R.string.vm_hc_connected_no_new, dayPhrase(shared))
            else -> AppStrings.get(R.string.vm_hc_connected_both, dayPhrase(imported), dayPhrase(shared))
        }
    }

    private suspend fun dbWrite(logs: List<DayLog>) {
        dao.upsertAll(logs.map { it.toEntity() })
    }

    private fun dayPhrase(count: Int): String = AppStrings.plural(R.plurals.vm_hc_days, count, count)

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { MainViewModel(application) }
        }
    }
}
