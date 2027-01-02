package com.mangotini.willow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.domain.CustomKind
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.LogGroup
import com.mangotini.willow.domain.LogOptions
import com.mangotini.willow.domain.SymptomDetail
import com.mangotini.willow.domain.UrgentInput
import com.mangotini.willow.domain.UrgentRouting
import com.mangotini.willow.text.AppStrings
import com.mangotini.willow.domain.PregnantRange
import com.mangotini.willow.ui.components.WillowSwitch
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogScreen(
    state: WillowUiState,
    date: LocalDate,
    onBack: () -> Unit,
    onSave: (DayLog) -> Unit,
    onDeletePeriod: (LocalDate) -> Unit = {},
    onQuickFlow: (DayLog) -> Unit = {},
    onRestoreLogs: (Map<LocalDate, DayLog?>) -> Unit = {},
    pregnantRanges: List<PregnantRange> = emptyList(),
    onSavePregnantRange: (PregnantRange?, LocalDate, LocalDate?) -> Unit = { _, _, _ -> },
    onRemovePregnantRange: (PregnantRange) -> Unit = {},
    onManageCustomSymptoms: () -> Unit = {},
    onManageCustomMoods: () -> Unit = {},
    focus: String? = null
) {
    val prediction = state.prediction ?: return
    val today = prediction.today
    val existing = state.logs[date]
    val isFuture = date.isAfter(today)
    // A future day can be edited when it already has a log, for example a period day that
    // Willow filled in automatically after the user logged the first day.
    val canEdit = !isFuture || existing?.hasAnything == true
    val status = CyclePredictor.statusFor(prediction, date)
    val goal = state.profile.goal
    val visibleGroups = state.privacy.logGroups
    val favouriteGroups = state.privacy.favouriteLogGroups
    // Favourites first, then the other visible groups. Perimenopause signs show in that mode.
    val shownGroups = remember(visibleGroups, favouriteGroups, goal) {
        val groups = LogGroup.entries.filter { group ->
            group in visibleGroups && (group != LogGroup.PERIMENOPAUSE || goal == Goal.PERIMENOPAUSE)
        }
        groups.filter { it in favouriteGroups } + groups.filterNot { it in favouriteGroups }
    }

    // The log opens as a quick view. The detailed view holds the extra fields.
    var detailed by remember(date, focus) { mutableStateOf(focus != null && focus != "period") }
    var flow by remember(date) { mutableStateOf(existing?.flow) }
    var lastPeriodFlow by remember(date) {
        mutableStateOf(existing?.flow?.takeIf { it.isPeriod } ?: FlowLevel.MEDIUM)
    }
    var symptoms by remember(date) { mutableStateOf(existing?.symptoms ?: emptySet()) }
    var moods by remember(date) { mutableStateOf(existing?.moods ?: emptySet()) }
    var discharge by remember(date) { mutableStateOf(existing?.discharge) }
    var sexNote by remember(date) { mutableStateOf(existing?.sexNote ?: "") }
    var clots by remember(date) { mutableStateOf(existing?.clots) }
    var symptomDetails by remember(date) { mutableStateOf(existing?.symptomDetails ?: emptyMap()) }
    var intimacyEvents by remember(date) {
        mutableStateOf(LogOptions.intimacyFromSex(existing?.sex, existing?.intimacyEvents ?: emptySet()))
    }
    var movementTypes by remember(date) { mutableStateOf(existing?.movementTypes ?: emptySet()) }
    var lifestyle by remember(date) { mutableStateOf(existing?.lifestyle ?: emptySet()) }
    var sleepQuality by remember(date) { mutableStateOf(existing?.sleepQuality) }
    var contraception by remember(date) { mutableStateOf(existing?.contraception ?: emptySet()) }
    var care by remember(date) { mutableStateOf(existing?.care ?: emptySet()) }
    var completeCheckIn by remember(date) { mutableStateOf(existing?.completeCheckIn ?: false) }
    var ovulationTest by remember(date) { mutableStateOf(existing?.ovulationTest) }
    var waterMl by remember(date) { mutableStateOf(existing?.waterMl ?: 0) }
    var tempText by remember(date) { mutableStateOf(existing?.temperatureC?.let { formatNumber(it) } ?: "") }
    var weightText by remember(date) { mutableStateOf(existing?.weightKg?.let { formatNumber(it) } ?: "") }
    var note by remember(date) { mutableStateOf(existing?.note ?: "") }
    // Optional rich-log fields. All are optional and stay empty unless the user fills them.
    var sleepText by remember(date) { mutableStateOf(existing?.sleepHours?.let { formatNumber(it) } ?: "") }
    var exerciseMinutes by remember(date) { mutableStateOf(existing?.exerciseMinutes) }
    var cravings by remember(date) { mutableStateOf(existing?.cravings) }
    var appetite by remember(date) { mutableStateOf(existing?.appetite) }
    var headache by remember(date) { mutableStateOf(existing?.headache) }
    var backPain by remember(date) { mutableStateOf(existing?.backPain) }
    var breastTenderness by remember(date) { mutableStateOf(existing?.breastTenderness) }
    var skin by remember(date) { mutableStateOf(existing?.skin) }
    var digestion by remember(date) { mutableStateOf(existing?.digestion) }
    var libido by remember(date) { mutableStateOf(existing?.libido) }
    var medication by remember(date) { mutableStateOf(existing?.medication ?: "") }
    var tempEveningText by remember(date) { mutableStateOf(existing?.temperatureEveningC?.let { formatNumber(it) } ?: "") }
    var menopauseSigns by remember(date) { mutableStateOf(existing?.menopauseSigns ?: emptySet()) }
    var appointment by remember(date) { mutableStateOf(existing?.appointment ?: "") }
    // Non-favourite optional groups start collapsed in the detailed view.
    var expandedGroups by rememberSaveable(date) { mutableStateOf(arrayListOf<String>()) }
    var showMenu by remember(date) { mutableStateOf(false) }
    var urgentInput by remember(date) { mutableStateOf(UrgentInput()) }
    val urgent = remember(urgentInput) { UrgentRouting.evaluate(urgentInput) }

    var showRemoveStartDialog by remember(date) { mutableStateOf(false) }
    var showDeletePeriodDialog by remember(date) { mutableStateOf(false) }
    var pendingLog by remember(date) { mutableStateOf<DayLog?>(null) }
    // Undo after a one-tap flow save: snapshot of the days the save may touch.
    var undoBefore by remember(date) { mutableStateOf<Map<LocalDate, DayLog?>?>(null) }
    var lastSavedFlow by remember(date) { mutableStateOf<FlowLevel?>(null) }
    var showPregnantDialog by remember(date) { mutableStateOf(false) }
    var editingPregnantRange by remember(date) { mutableStateOf<PregnantRange?>(null) }
    val pregnantRangeHere = remember(pregnantRanges, date) { pregnantRanges.firstOrNull { it.contains(date) } }

    val periodDays = state.logs.values.filter { it.isPeriodDay }.map { it.date }
    val periodRun = remember(periodDays, date) { CyclePredictor.periodRunContaining(periodDays, date) }
    // Built-in options plus the visible custom entries of each kind.
    val symptomChoices = remember(state.customEntries) { LogOptions.symptomChoices(state.customEntries) }
    val moodChoices = remember(state.customEntries) { LogOptions.moodChoices(state.customEntries) }
    val customSymptomsByName = remember(state.customEntries) {
        state.customEntries.filter { it.kind == CustomKind.SYMPTOM }.associateBy { it.name }
    }
    val customMoodsByName = remember(state.customEntries) {
        state.customEntries.filter { it.kind == CustomKind.MOOD }.associateBy { it.name }
    }
    // Selected custom names that are hidden or deleted stay visible so they can be removed.
    val extraSymptomNames = symptoms.filter { name ->
        name !in LogOptions.symptoms && symptomChoices.none { it.value == name }
    }
    val extraMoodNames = moods.filter { name ->
        name !in LogOptions.moods && moodChoices.none { it.value == name }
    }

    val subtitle = buildString {
        append(DateMath.formatFull(date))
        status.cycleDay?.let {
            append(stringResource(R.string.log_subtitle_separator))
            append(stringResource(R.string.log_subtitle_cycle_day, it))
        }
        status.phase?.let {
            append(stringResource(R.string.log_subtitle_separator))
            append(stringResource(R.string.log_subtitle_phase, it.label))
        }
        if (existing?.isPeriodDay == true) {
            append(stringResource(R.string.log_subtitle_separator) + stringResource(R.string.log_subtitle_period_day))
        }
        if (existing?.hasAnything == true) {
            append(
                stringResource(R.string.log_subtitle_separator) +
                    stringResource(
                        if (existing.completeCheckIn) R.string.log_checkin_complete else R.string.log_checkin_partial
                    )
            )
        }
    }

    fun currentLog(): DayLog = DayLog(
        date = date,
        flow = flow,
        symptoms = symptoms,
        moods = moods,
        discharge = discharge,
        sex = LogOptions.sexFromIntimacy(intimacyEvents),
        sexNote = sexNote.trim().take(LogOptions.SEX_NOTE_MAX),
        clots = clots,
        symptomDetails = symptomDetails.filterKeys { it in symptoms }.filterValues { !it.isEmpty },
        intimacyEvents = intimacyEvents,
        movementTypes = movementTypes,
        lifestyle = lifestyle,
        sleepQuality = sleepQuality,
        contraception = contraception,
        care = care,
        completeCheckIn = completeCheckIn,
        ovulationTest = ovulationTest,
        waterMl = waterMl.takeIf { it > 0 },
        temperatureC = tempText.toDoubleOrNull()?.takeIf { it in 30.0..45.0 },
        weightKg = weightText.toDoubleOrNull()?.takeIf { it in 20.0..400.0 },
        sleepHours = sleepText.toDoubleOrNull()?.takeIf { it in 0.0..24.0 },
        exerciseMinutes = exerciseMinutes?.takeIf { it in 0..LogOptions.EXERCISE_MAX_MINUTES },
        cravings = cravings,
        appetite = appetite,
        headache = headache,
        backPain = backPain,
        breastTenderness = breastTenderness,
        skin = skin,
        digestion = digestion,
        libido = libido,
        medication = medication.trim().ifBlank { null },
        temperatureEveningC = tempEveningText.toDoubleOrNull()?.takeIf { it in 30.0..45.0 },
        menopauseSigns = menopauseSigns,
        appointment = appointment.trim().ifBlank { null },
        note = note.trim()
    )

    fun save() {
        val log = currentLog()
        val wasStart = existing?.isPeriodDay == true &&
            state.logs[date.minusDays(1)]?.isPeriodDay != true
        if (wasStart && !log.isPeriodDay) {
            pendingLog = log
            showRemoveStartDialog = true
        } else {
            onSave(log)
        }
    }

    /** One tap on a flow chip: saves that flow now and keeps the screen open for Undo. */
    fun quickFlowTap(level: FlowLevel) {
        if (!canEdit) return
        val log = currentLog().copy(flow = level)
        val before = LinkedHashMap<LocalDate, DayLog?>()
        // Capture the full possible period run, including future days filled in automatically.
        for (offset in 0L..9L) {
            val day = date.plusDays(offset)
            before[day] = state.logs[day]
        }
        undoBefore = before
        lastSavedFlow = level
        flow = level
        if (level.isPeriod) lastPeriodFlow = level
        onQuickFlow(log)
    }

    fun undoQuickFlow() {
        val before = undoBefore ?: return
        undoBefore = null
        lastSavedFlow = null
        flow = before[date]?.flow
        onRestoreLogs(before)
    }

    fun openPregnantDialog() {
        editingPregnantRange = pregnantRangeHere
        showPregnantDialog = true
    }

    /** Number of values set in the log for an optional group, shown in its collapsed row. */
    fun groupCount(group: LogGroup): Int = when (group) {
        LogGroup.SLEEP -> (if (sleepText.isNotBlank()) 1 else 0) + (if (sleepQuality != null) 1 else 0)
        LogGroup.FOOD -> (if (cravings != null) 1 else 0) + (if (appetite != null) 1 else 0)
        LogGroup.PAIN -> listOf(headache, backPain, breastTenderness).count { it != null }
        LogGroup.BODY -> listOf(skin, libido).count { it != null }
        LogGroup.DIGESTION -> if (digestion != null) 1 else 0
        LogGroup.MOVEMENT -> movementTypes.size + (if (exerciseMinutes != null) 1 else 0)
        LogGroup.LIFESTYLE -> lifestyle.size
        LogGroup.CONTRACEPTION -> contraception.size
        LogGroup.CARE -> care.size
        LogGroup.MEDICATION -> (if (medication.isNotBlank()) 1 else 0) + (if (tempEveningText.isNotBlank()) 1 else 0)
        LogGroup.PERIMENOPAUSE -> menopauseSigns.size
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        containerColor = WillowColors.Cream,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = DateMath.formatRelative(date, today),
                            style = MaterialTheme.typography.titleLarge,
                            color = WillowColors.Ink
                        )
                        if (subtitle.isNotEmpty()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = WillowColors.Ink
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.more_title),
                                tint = WillowColors.Ink
                            )
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (pregnantRangeHere != null) {
                                            stringResource(R.string.pregnant_edit)
                                        } else {
                                            stringResource(R.string.pregnant_button)
                                        }
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    openPregnantDialog()
                                }
                            )
                            if (periodRun.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(R.string.log_delete_period_button),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        showDeletePeriodDialog = true
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WillowColors.Cream)
            )
        },
        bottomBar = {
            Surface(color = WillowColors.Cream) {
                if (detailed) {
                    Button(
                        onClick = { save() },
                        enabled = canEdit,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .height(54.dp)
                    ) {
                        Text(if (existing?.hasAnything == true) stringResource(R.string.log_save_changes) else stringResource(R.string.log_save_log))
                    }
                } else {
                    FilledTonalButton(
                        onClick = onBack,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .height(54.dp)
                    ) {
                        Text(stringResource(R.string.action_done))
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (urgent.hasMatch) {
                item {
                    Surface(color = WillowColors.AmberSoft, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            SectionLabel(text = stringResource(R.string.urgent_banner_title), color = WillowColors.Plum)
                            urgent.matches.forEach { match ->
                                Text(match.title, style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink, modifier = Modifier.padding(top = 6.dp))
                                Text(match.advice, style = MaterialTheme.typography.bodyMedium, color = WillowColors.Ink, modifier = Modifier.padding(top = 2.dp))
                                Text(stringResource(R.string.urgent_source_line, match.sourceName), style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted, modifier = Modifier.padding(top = 2.dp))
                            }
                            Text(urgent.caveat, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }
            if (isFuture && existing?.isPeriodDay != true) {
                item {
                    WillowCard(containerColor = WillowColors.AmberSoft) {
                        Text(
                            text = stringResource(R.string.log_future_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink
                        )
                        val extra = when {
                            status.isPredictedOvulation -> stringResource(R.string.log_future_ovulation)
                            status.isFertile -> stringResource(R.string.log_future_fertile)
                            status.isPredictedPeriod -> stringResource(R.string.log_future_period)
                            else -> stringResource(R.string.log_future_other)
                        }
                        Text(
                            text = extra,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            if (!detailed) {
                item {
                    PeriodFlowCard(
                        flow = flow,
                        onFlowChange = { level -> flow = level; if (level != null && level.isPeriod) lastPeriodFlow = level },
                        quick = true,
                        onQuickTap = { level -> quickFlowTap(level) }
                    )
                }
                item {
                    CompleteCheckInCard(
                        complete = completeCheckIn,
                        onToggle = { checked ->
                            completeCheckIn = checked
                            onSave(currentLog().copy(completeCheckIn = checked))
                        }
                    )
                }
                // Saved/Undo row sits below the flow chips so the chips never move on a tap.
                item {
                    val saved = lastSavedFlow
                    if (undoBefore != null && saved != null) {
                        WillowCard(
                            containerColor = WillowColors.SageSoft,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.log_flow_saved, saved.label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WillowColors.Ink,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { undoQuickFlow() }) {
                                    Text(stringResource(R.string.log_undo), color = WillowColors.Plum)
                                }
                            }
                        }
                    }
                }
                item {
                    WillowCard {
                        Text(
                            text = stringResource(R.string.log_add_details_short),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                        FilledTonalButton(
                            onClick = { detailed = true },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
                        ) {
                            Text(stringResource(R.string.log_add_details))
                        }
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            SectionLabel(text = stringResource(R.string.log_detailed_title), color = WillowColors.Plum)
                            Text(
                                text = DateMath.formatFull(date),
                                style = MaterialTheme.typography.titleMedium,
                                color = WillowColors.Ink
                            )
                        }
                        TextButton(onClick = { detailed = false }) {
                            Text(stringResource(R.string.log_quick_view), color = WillowColors.Plum)
                        }
                    }
                }
                item {
                    CompleteCheckInCard(
                        complete = completeCheckIn,
                        onToggle = { checked -> completeCheckIn = checked }
                    )
                }
                item {
                    WillowCard {
                        SectionLabel(text = stringResource(R.string.urgent_check_title), color = WillowColors.Plum)
                        Text(stringResource(R.string.urgent_check_hint), style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted, modifier = Modifier.padding(top = 4.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UrgentFlagChip(R.string.urgent_flag_heavy, urgentInput.veryHeavyBleeding) { urgentInput = urgentInput.copy(veryHeavyBleeding = it) }
                            UrgentFlagChip(R.string.urgent_flag_dizzy, urgentInput.dizziness) { urgentInput = urgentInput.copy(dizziness = it) }
                            UrgentFlagChip(R.string.urgent_flag_chest, urgentInput.chestPain) { urgentInput = urgentInput.copy(chestPain = it) }
                            UrgentFlagChip(R.string.urgent_flag_breath, urgentInput.breathlessness) { urgentInput = urgentInput.copy(breathlessness = it) }
                            UrgentFlagChip(R.string.urgent_flag_preg, urgentInput.possiblePregnancy) { urgentInput = urgentInput.copy(possiblePregnancy = it) }
                            UrgentFlagChip(R.string.urgent_flag_preg_bleed, urgentInput.pregnancyBleedingOrPain) { urgentInput = urgentInput.copy(pregnancyBleedingOrPain = it) }
                            UrgentFlagChip(R.string.urgent_flag_faint, urgentInput.fainting) { urgentInput = urgentInput.copy(fainting = it) }
                            UrgentFlagChip(R.string.urgent_flag_shoulder, urgentInput.shoulderPain) { urgentInput = urgentInput.copy(shoulderPain = it) }
                            UrgentFlagChip(R.string.urgent_flag_severe, urgentInput.suddenSeverePain) { urgentInput = urgentInput.copy(suddenSeverePain = it) }
                            UrgentFlagChip(R.string.urgent_flag_self_harm, urgentInput.selfHarmThoughts) { urgentInput = urgentInput.copy(selfHarmThoughts = it) }
                        }
                        Text(UrgentRouting.noMatchNote(), style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted, modifier = Modifier.padding(top = 10.dp))
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PeriodFlowCard(flow = flow, clots = clots, onClots = { clots = if (clots == it) null else it }, onFlowChange = { level -> flow = level; if (level != null && level.isPeriod) lastPeriodFlow = level })
                        ProvenanceCaption("flow", existing?.provenance)
                    }
                }
                item {
                    WillowCard {
                        SectionLabel(text = stringResource(R.string.log_symptoms))
                        Text(
                            text = stringResource(R.string.log_symptoms_question),
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            symptomChoices.forEach { option ->
                                val selected = option.value in symptoms
                                if (option.custom) {
                                    CustomLogChip(
                                        label = option.label,
                                        icon = option.icon,
                                        colorHex = option.colorHex,
                                        selected = selected,
                                        onClick = { symptoms = toggle(symptoms, option.value) }
                                    )
                                } else {
                                    ChoiceChip(
                                        label = option.label,
                                        selected = selected,
                                        onClick = { symptoms = toggle(symptoms, option.value) }
                                    )
                                }
                            }
                            extraSymptomNames.forEach { name ->
                                val entry = customSymptomsByName[name]
                                CustomLogChip(
                                    label = name,
                                    icon = entry?.icon,
                                    colorHex = entry?.colorHex,
                                    selected = true,
                                    onClick = { symptoms = toggle(symptoms, name) }
                                )
                            }
                        }
                        symptoms.filter { it in LogOptions.symptoms || symptomChoices.any { c -> c.value == it } }.forEach { name ->
                            val detail = symptomDetails[name] ?: SymptomDetail()
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                                Text(
                                    text = LogOptions.symptomLabel(name),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WillowColors.Ink
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LogOptions.severity.forEachIndexed { index, _ ->
                                        val level = index + 1
                                        ChoiceChip(
                                            label = LogOptions.severityLabel(level),
                                            selected = detail.severity == level,
                                            onClick = {
                                                val next = if (detail.severity == level) detail.copy(severity = null) else detail.copy(severity = level)
                                                symptomDetails = if (next.isEmpty) symptomDetails - name else symptomDetails + (name to next)
                                            }
                                        )
                                    }
                                    ChoiceChip(
                                        label = stringResource(R.string.log_symptom_limited),
                                        selected = detail.limitedRoutine,
                                        onClick = {
                                            val next = detail.copy(limitedRoutine = !detail.limitedRoutine)
                                            symptomDetails = if (next.isEmpty) symptomDetails - name else symptomDetails + (name to next)
                                        }
                                    )
                                }
                            }
                        }
                        TextButton(
                            onClick = onManageCustomSymptoms,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.custom_manage), color = WillowColors.Plum)
                        }
                    }
                }
                item {
                    WillowCard {
                        SectionLabel(text = stringResource(R.string.log_mood))
                        Text(
                            text = stringResource(R.string.log_mood_question),
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            moodChoices.forEach { option ->
                                val selected = option.value in moods
                                if (option.custom) {
                                    CustomLogChip(
                                        label = option.label,
                                        icon = option.icon,
                                        colorHex = option.colorHex,
                                        selected = selected,
                                        onClick = { moods = toggle(moods, option.value) }
                                    )
                                } else {
                                    ChoiceChip(
                                        label = option.label,
                                        selected = selected,
                                        onClick = { moods = toggle(moods, option.value) }
                                    )
                                }
                            }
                            extraMoodNames.forEach { name ->
                                val entry = customMoodsByName[name]
                                CustomLogChip(
                                    label = name,
                                    icon = entry?.icon,
                                    colorHex = entry?.colorHex,
                                    selected = true,
                                    onClick = { moods = toggle(moods, name) }
                                )
                            }
                        }
                        TextButton(
                            onClick = onManageCustomMoods,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.custom_manage), color = WillowColors.Plum)
                        }
                    }
                }
                item {
                    WillowCard {
                        SectionLabel(text = stringResource(R.string.log_discharge))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LogOptions.discharge.forEach { option ->
                                ChoiceChip(
                                    label = LogOptions.dischargeLabel(option),
                                    selected = discharge == option,
                                    onClick = { discharge = if (discharge == option) null else option }
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.log_discharge_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                    ProvenanceCaption("discharge", existing?.provenance)
                }
                if (goal.showsFertilityLog) {
                    item {
                        WillowCard {
                            SectionLabel(text = stringResource(R.string.log_ovulation_test))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LogOptions.ovulationTest.forEach { option ->
                                    ChoiceChip(
                                        label = LogOptions.ovulationTestLabel(option),
                                        selected = ovulationTest == option,
                                        onClick = { ovulationTest = if (ovulationTest == option) null else option }
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.log_ovulation_test_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                }
                if (goal.showsFertilityLog) {
                    item { ProvenanceCaption("ovulationTest", existing?.provenance) }
                }
                item {
                    WillowCard {
                        SectionLabel(text = stringResource(R.string.log_intimacy))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LogOptions.intimacyEvents.forEach { option ->
                                ChoiceChip(
                                    label = LogOptions.intimacyLabel(option),
                                    selected = option in intimacyEvents,
                                    onClick = { intimacyEvents = toggle(intimacyEvents, option) }
                                )
                            }
                        }
                        if (intimacyEvents.isNotEmpty() || sexNote.isNotBlank()) {
                            OutlinedTextField(
                                value = sexNote,
                                onValueChange = { input -> sexNote = input.take(LogOptions.SEX_NOTE_MAX) },
                                label = { Text(stringResource(R.string.log_sex_note)) },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("log_sex_note")
                            )
                        }
                    }
                    ProvenanceCaption("sex", existing?.provenance)
                }
                item {
                    WillowCard {
                        SectionLabel(text = stringResource(R.string.log_water))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = LogOptions.waterLitres(waterMl),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = WillowColors.Ink
                                )
                                val glasses = waterMl / LogOptions.WATER_STEP_ML
                                Text(
                                    text = pluralStringResource(R.plurals.log_water_glasses, glasses, glasses, LogOptions.WATER_STEP_ML),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WillowColors.Muted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { waterMl = (waterMl - LogOptions.WATER_STEP_ML).coerceAtLeast(0) },
                                    enabled = waterMl > 0,
                                    modifier = Modifier.size(48.dp).clip(CircleShape).background(WillowColors.Sand)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.log_cd_remove_glass), tint = WillowColors.Plum)
                                }
                                Spacer(modifier = Modifier.size(10.dp))
                                IconButton(
                                    onClick = { waterMl = (waterMl + LogOptions.WATER_STEP_ML).coerceAtMost(LogOptions.WATER_MAX_ML) },
                                    enabled = waterMl < LogOptions.WATER_MAX_ML,
                                    modifier = Modifier.size(48.dp).clip(CircleShape).background(WillowColors.Sand)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.log_cd_add_glass), tint = WillowColors.Plum)
                                }
                            }
                        }
                    }
                    ProvenanceCaption("waterMl", existing?.provenance)
                }
                item {
                    WillowCard {
                        SectionLabel(text = stringResource(R.string.log_body))
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = tempText,
                                onValueChange = { input -> if (isDecimalInput(input)) tempText = input.replace(',', '.') },
                                label = { Text(stringResource(R.string.log_temperature)) },
                                suffix = { Text(stringResource(R.string.log_unit_celsius)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = weightText,
                                onValueChange = { input -> if (isDecimalInput(input)) weightText = input.replace(',', '.') },
                                label = { Text(stringResource(R.string.log_weight)) },
                                suffix = { Text(stringResource(R.string.log_unit_kg)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    ProvenanceCaption("temperatureC", existing?.provenance)
                    ProvenanceCaption("weightKg", existing?.provenance)
                }
                shownGroups.forEach { group ->
                    val isFavourite = group in favouriteGroups
                    val expanded = isFavourite || group.name in expandedGroups
                    item(key = "group-${group.name}") {
                        val count = groupCount(group)
                        val summary = if (count > 0) {
                            stringResource(R.string.log_group_added, count)
                        } else {
                            stringResource(R.string.log_group_none)
                        }
                        if (expanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!isFavourite) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { expandedGroups = ArrayList(expandedGroups).apply { remove(group.name) } },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = group.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = WillowColors.Ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WillowColors.Muted,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = WillowColors.Muted,
                                        modifier = Modifier.rotate(90f)
                                    )
                                }
                            }
                            LogGroupBody(
                                group = group,
                                sleepText = sleepText,
                                onSleepChange = { input -> if (isDecimalInput(input)) sleepText = input.replace(',', '.') },
                                exerciseMinutes = exerciseMinutes,
                                onExercise = { exerciseMinutes = it },
                                cravings = cravings,
                                onCravings = { cravings = if (cravings == it) null else it },
                                appetite = appetite,
                                onAppetite = { appetite = if (appetite == it) null else it },
                                headache = headache,
                                onHeadache = { headache = it },
                                backPain = backPain,
                                onBackPain = { backPain = it },
                                breastTenderness = breastTenderness,
                                onBreastTenderness = { breastTenderness = it },
                                skin = skin,
                                onSkin = { skin = if (skin == it) null else it },
                                digestion = digestion,
                                onDigestion = { digestion = if (digestion == it) null else it },
                                libido = libido,
                                onLibido = { libido = if (libido == it) null else it },
                                medication = medication,
                                onMedicationChange = { if (it.length <= 200) medication = it },
                                tempEveningText = tempEveningText,
                                onTempEveningChange = { input -> if (isDecimalInput(input)) tempEveningText = input.replace(',', '.') },
                                menopauseSigns = menopauseSigns,
                                onToggleSign = { sign -> menopauseSigns = toggle(menopauseSigns, sign) },
                                movementTypes = movementTypes,
                                onToggleMovement = { option -> movementTypes = toggle(movementTypes, option) },
                                lifestyle = lifestyle,
                                onToggleLifestyle = { option -> lifestyle = toggle(lifestyle, option) },
                                sleepQuality = sleepQuality,
                                onSleepQuality = { option -> sleepQuality = if (sleepQuality == option) null else option },
                                contraception = contraception,
                                onToggleContraception = { option -> contraception = toggle(contraception, option) },
                                care = care,
                                onToggleCare = { option -> care = toggle(care, option) }
                            )
                            if (group == LogGroup.SLEEP) ProvenanceCaption("sleepHours", existing?.provenance)
                            if (group == LogGroup.MOVEMENT) ProvenanceCaption("exerciseMinutes", existing?.provenance)
                            }
                        } else {
                            WillowCard(
                                modifier = Modifier.clickable { expandedGroups = ArrayList(expandedGroups).apply { add(group.name) } },
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = group.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = WillowColors.Ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WillowColors.Muted,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = WillowColors.Muted
                                    )
                                }
                            }
                        }
                    }
                }
                if (goal == Goal.PREGNANCY) {
                    item {
                        WillowCard {
                            SectionLabel(text = stringResource(R.string.log_pregnancy_appointment))
                            OutlinedTextField(
                                value = appointment,
                                onValueChange = { if (it.length <= 200) appointment = it },
                                placeholder = { Text(stringResource(R.string.log_appointment_placeholder)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            )
                            Text(
                                text = stringResource(R.string.log_appointment_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
                item {
                    WillowCard {
                        SectionLabel(text = stringResource(R.string.log_note))
                        OutlinedTextField(
                            value = note,
                            onValueChange = { if (it.length <= 1000) note = it },
                            placeholder = { Text(stringResource(R.string.log_note_placeholder)) },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        )
                    }
                }
                item {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(WillowColors.Cream)
                    )
                }
            }
        }
    }

    if (showRemoveStartDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveStartDialog = false; pendingLog = null },
            title = { Text(stringResource(R.string.log_remove_period_title)) },
            text = {
                Text(stringResource(R.string.log_remove_period_text))
            },
            confirmButton = {
                Row {
                    TextButton(onClick = { showRemoveStartDialog = false; pendingLog = null }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    TextButton(onClick = {
                        showRemoveStartDialog = false
                        pendingLog = null
                        onDeletePeriod(date)
                        onBack()
                    }) {
                        Text(stringResource(R.string.log_remove_whole_period), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    val log = pendingLog
                    showRemoveStartDialog = false
                    pendingLog = null
                    if (log != null) onSave(log)
                }) {
                    Text(stringResource(R.string.log_delete_day_only))
                }
            }
        )
    }

    if (showPregnantDialog) {
        PregnantRangeDialog(
            initialStart = editingPregnantRange?.start ?: date,
            initialEnd = editingPregnantRange?.end,
            existing = editingPregnantRange,
            onDismiss = { showPregnantDialog = false },
            onSave = { original, start, end ->
                onSavePregnantRange(original, start, end)
                showPregnantDialog = false
            },
            onRemove = { range ->
                onRemovePregnantRange(range)
                showPregnantDialog = false
            }
        )
    }

    if (showDeletePeriodDialog) {
        val count = periodRun.size
        AlertDialog(
            onDismissRequest = { showDeletePeriodDialog = false },
            title = { Text(stringResource(R.string.log_delete_period_title)) },
            text = {
                Text(
                    if (count > 0) {
                        pluralStringResource(
                            R.plurals.log_delete_period_text,
                            count,
                            count,
                            DateMath.formatRange(periodRun.first(), periodRun.last())
                        )
                    } else {
                        stringResource(R.string.log_delete_period_text_empty)
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeletePeriodDialog = false
                    onDeletePeriod(date)
                    onBack()
                }) {
                    Text(stringResource(R.string.log_delete_period_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePeriodDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

/**
 * Flow choices. In the quick view there is no Period day switch: one tap on a flow chip saves
 * that flow at once (Light, Medium and Heavy set a period day; Spotting is its own tap).
 * The detailed view keeps the Period day switch.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodFlowCard(
    flow: FlowLevel?,
    onFlowChange: (FlowLevel?) -> Unit,
    quick: Boolean = false,
    onQuickTap: ((FlowLevel) -> Unit)? = null,
    clots: String? = null,
    onClots: ((String) -> Unit)? = null
) {
    var lastPeriodFlow by remember { mutableStateOf(flow?.takeIf { it.isPeriod } ?: FlowLevel.MEDIUM) }
    WillowCard {
        SectionLabel(text = stringResource(R.string.log_period), color = WillowColors.RoseText)
        if (!quick) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.log_period_day),
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = if (flow?.isPeriod == true) {
                            stringResource(R.string.log_period_day_on)
                        } else {
                            stringResource(R.string.log_period_day_off)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
                Spacer(modifier = Modifier.size(10.dp))
                WillowSwitch(
                    checked = flow?.isPeriod == true,
                    onCheckedChange = { checked ->
                        if (checked) {
                            onFlowChange(lastPeriodFlow)
                        } else if (flow?.isPeriod == true) {
                            onFlowChange(null)
                        }
                    }
                )
            }
            Text(
                text = stringResource(R.string.log_flow),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowLevel.entries.forEach { level ->
                ChoiceChip(
                    label = level.label,
                    selected = flow == level,
                    onClick = {
                        if (quick && onQuickTap != null) {
                            onQuickTap(level)
                        } else {
                            val next = if (flow == level) null else level
                            if (next != null && next.isPeriod) lastPeriodFlow = next
                            onFlowChange(next)
                        }
                    }
                )
            }
        }
        if (!quick && onClots != null) {
            Text(
                text = stringResource(R.string.log_clots),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 10.dp)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LogOptions.clots.forEach { option ->
                    ChoiceChip(
                        label = LogOptions.clotsLabel(option),
                        selected = clots == option,
                        onClick = { onClots(option) }
                    )
                }
            }
        }
        Text(
            text = if (quick) stringResource(R.string.log_flow_one_tap_short) else stringResource(R.string.log_flow_note),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

/** Renders the card for one optional rich-log group. Used expanded (favourites and open rows). */
@Composable
private fun LogGroupBody(
    group: LogGroup,
    sleepText: String,
    onSleepChange: (String) -> Unit,
    exerciseMinutes: Int?,
    onExercise: (Int?) -> Unit,
    cravings: String?,
    onCravings: (String) -> Unit,
    appetite: String?,
    onAppetite: (String) -> Unit,
    headache: Int?,
    onHeadache: (Int?) -> Unit,
    backPain: Int?,
    onBackPain: (Int?) -> Unit,
    breastTenderness: Int?,
    onBreastTenderness: (Int?) -> Unit,
    skin: String?,
    onSkin: (String) -> Unit,
    digestion: String?,
    onDigestion: (String) -> Unit,
    libido: String?,
    onLibido: (String) -> Unit,
    medication: String,
    onMedicationChange: (String) -> Unit,
    tempEveningText: String,
    onTempEveningChange: (String) -> Unit,
    menopauseSigns: Set<String>,
    onToggleSign: (String) -> Unit,
    movementTypes: Set<String>,
    onToggleMovement: (String) -> Unit,
    lifestyle: Set<String>,
    onToggleLifestyle: (String) -> Unit,
    sleepQuality: String?,
    onSleepQuality: (String) -> Unit,
    contraception: Set<String>,
    onToggleContraception: (String) -> Unit,
    care: Set<String>,
    onToggleCare: (String) -> Unit
) {
    when (group) {
        LogGroup.SLEEP -> SleepCard(
            sleepText = sleepText,
            onSleepChange = onSleepChange,
            sleepQuality = sleepQuality,
            onSleepQuality = onSleepQuality
        )
        LogGroup.DIGESTION -> DigestionCard(
            digestion = digestion,
            onDigestion = onDigestion
        )
        LogGroup.MOVEMENT -> MovementCard(
            movementTypes = movementTypes,
            onToggleMovement = onToggleMovement,
            exerciseMinutes = exerciseMinutes,
            onExercise = onExercise
        )
        LogGroup.LIFESTYLE -> LifestyleCard(
            lifestyle = lifestyle,
            onToggleLifestyle = onToggleLifestyle
        )
        LogGroup.CONTRACEPTION -> ContraceptionCard(
            contraception = contraception,
            onToggleContraception = onToggleContraception
        )
        LogGroup.CARE -> CareCard(
            care = care,
            onToggleCare = onToggleCare
        )
        LogGroup.FOOD -> FoodCard(
            cravings = cravings,
            onCravings = onCravings,
            appetite = appetite,
            onAppetite = onAppetite
        )
        LogGroup.PAIN -> PainCard(
            headache = headache,
            onHeadache = onHeadache,
            backPain = backPain,
            onBackPain = onBackPain,
            breastTenderness = breastTenderness,
            onBreastTenderness = onBreastTenderness
        )
        LogGroup.BODY -> BodyDetailsCard(
            skin = skin,
            onSkin = onSkin,
            libido = libido,
            onLibido = onLibido
        )
        LogGroup.MEDICATION -> MedicationCard(
            medication = medication,
            onMedicationChange = onMedicationChange,
            tempEveningText = tempEveningText,
            onTempEveningChange = onTempEveningChange
        )
        LogGroup.PERIMENOPAUSE -> MenopauseSignsCard(
            signs = menopauseSigns,
            onToggle = onToggleSign
        )
    }
}

private fun toggle(set: Set<String>, value: String): Set<String> =
    if (value in set) set - value else set + value

private fun isDecimalInput(input: String): Boolean =
    input.length <= 6 &&
        input.all { it.isDigit() || it == '.' || it == ',' } &&
        input.count { it == '.' || it == ',' } <= 1

private fun formatNumber(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()

@Suppress("unused")
private fun formatForDisplay(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)

// ---------------------------------------------------------------- Optional rich-log cards

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SleepCard(
    sleepText: String,
    onSleepChange: (String) -> Unit,
    sleepQuality: String?,
    onSleepQuality: (String) -> Unit
) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.log_sleep_section))
        OutlinedTextField(
            value = sleepText,
            onValueChange = onSleepChange,
            label = { Text(stringResource(R.string.log_sleep)) },
            suffix = { Text(stringResource(R.string.log_unit_hours)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        Text(
            text = stringResource(R.string.log_sleep_quality),
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 10.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogOptions.sleepQuality.forEach { option ->
                ChoiceChip(label = LogOptions.sleepQualityLabel(option), selected = sleepQuality == option, onClick = { onSleepQuality(option) })
            }
        }
    }
}

@Composable
private fun CompleteCheckInCard(complete: Boolean, onToggle: (Boolean) -> Unit) {
    WillowCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.log_checkin_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink
                )
                Text(
                    text = stringResource(if (complete) R.string.log_checkin_on else R.string.log_checkin_off),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
            }
            Spacer(modifier = Modifier.size(10.dp))
            WillowSwitch(checked = complete, onCheckedChange = onToggle)
        }
        Text(
            text = stringResource(R.string.log_checkin_note),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DigestionCard(digestion: String?, onDigestion: (String) -> Unit) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.log_digestion_section))
        PickRow(
            title = stringResource(R.string.log_digestion),
            options = LogOptions.digestion,
            value = digestion,
            onPick = onDigestion,
            display = LogOptions::digestionLabel
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MovementCard(
    movementTypes: Set<String>,
    onToggleMovement: (String) -> Unit,
    exerciseMinutes: Int?,
    onExercise: (Int?) -> Unit
) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.log_movement_section))
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogOptions.movementTypes.forEach { option ->
                ChoiceChip(label = LogOptions.movementLabel(option), selected = option in movementTypes, onClick = { onToggleMovement(option) })
            }
        }
        Text(
            text = stringResource(R.string.log_exercise),
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 10.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChoiceChip(
                label = stringResource(R.string.log_exercise_none),
                selected = exerciseMinutes == 0,
                onClick = { onExercise(if (exerciseMinutes == 0) null else 0) }
            )
            listOf(15, 30, 45, 60, 90).forEach { minutes ->
                ChoiceChip(
                    label = if (minutes >= 90) stringResource(R.string.log_exercise_90) else stringResource(R.string.log_exercise_minutes, minutes),
                    selected = exerciseMinutes == minutes,
                    onClick = { onExercise(if (exerciseMinutes == minutes) null else minutes) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LifestyleCard(lifestyle: Set<String>, onToggleLifestyle: (String) -> Unit) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.log_lifestyle_section))
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogOptions.lifestyle.forEach { option ->
                ChoiceChip(label = LogOptions.lifestyleLabel(option), selected = option in lifestyle, onClick = { onToggleLifestyle(option) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContraceptionCard(contraception: Set<String>, onToggleContraception: (String) -> Unit) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.log_contraception_section))
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogOptions.contraception.forEach { option ->
                ChoiceChip(label = LogOptions.contraceptionLabel(option), selected = option in contraception, onClick = { onToggleContraception(option) })
            }
        }
        Text(
            text = stringResource(R.string.log_contraception_note),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CareCard(care: Set<String>, onToggleCare: (String) -> Unit) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.log_care_section))
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogOptions.care.forEach { option ->
                ChoiceChip(label = LogOptions.careLabel(option), selected = option in care, onClick = { onToggleCare(option) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoodCard(
    cravings: String?,
    onCravings: (String) -> Unit,
    appetite: String?,
    onAppetite: (String) -> Unit
) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.log_food_section))
        Text(
            text = stringResource(R.string.log_cravings),
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 8.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogOptions.cravings.forEach { option ->
                ChoiceChip(label = LogOptions.cravingsLabel(option), selected = cravings == option, onClick = { onCravings(option) })
            }
        }
        Text(
            text = stringResource(R.string.log_appetite),
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 10.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogOptions.appetite.forEach { option ->
                ChoiceChip(label = LogOptions.appetiteLabel(option), selected = appetite == option, onClick = { onAppetite(option) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PainCard(
    headache: Int?,
    onHeadache: (Int?) -> Unit,
    backPain: Int?,
    onBackPain: (Int?) -> Unit,
    breastTenderness: Int?,
    onBreastTenderness: (Int?) -> Unit
) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.log_pain_section))
        SeverityPicker(label = stringResource(R.string.log_headache), value = headache, onChange = onHeadache)
        SeverityPicker(label = stringResource(R.string.log_back_pain), value = backPain, onChange = onBackPain)
        SeverityPicker(label = stringResource(R.string.log_breast_tenderness), value = breastTenderness, onChange = onBreastTenderness)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeverityPicker(label: String, value: Int?, onChange: (Int?) -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.titleMedium,
        color = WillowColors.Ink,
        modifier = Modifier.padding(top = 10.dp)
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LogOptions.severity.forEachIndexed { index, _ ->
            val level = index + 1
            ChoiceChip(
                label = LogOptions.severityLabel(level),
                selected = value == level,
                onClick = { onChange(if (value == level) null else level) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BodyDetailsCard(
    skin: String?,
    onSkin: (String) -> Unit,
    libido: String?,
    onLibido: (String) -> Unit
) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.log_body_section))
        PickRow(title = stringResource(R.string.log_skin), options = LogOptions.skin, value = skin, onPick = onSkin, display = LogOptions::skinLabel)
        PickRow(title = stringResource(R.string.log_libido), options = LogOptions.libido, value = libido, onPick = onLibido, display = LogOptions::libidoLabel)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickRow(
    title: String,
    options: List<String>,
    value: String?,
    onPick: (String) -> Unit,
    display: (String) -> String = { it }
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = WillowColors.Ink,
        modifier = Modifier.padding(top = 10.dp)
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            ChoiceChip(label = display(option), selected = value == option, onClick = { onPick(option) })
        }
    }
}

@Composable
private fun MedicationCard(
    medication: String,
    onMedicationChange: (String) -> Unit,
    tempEveningText: String,
    onTempEveningChange: (String) -> Unit
) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.log_medication_section))
        OutlinedTextField(
            value = medication,
            onValueChange = onMedicationChange,
            label = { Text(stringResource(R.string.log_medication_taken)) },
            placeholder = { Text(stringResource(R.string.log_medication_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        OutlinedTextField(
            value = tempEveningText,
            onValueChange = onTempEveningChange,
            label = { Text(stringResource(R.string.log_second_temperature)) },
            suffix = { Text(stringResource(R.string.log_unit_celsius)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        Text(
            text = stringResource(R.string.log_second_temperature_note),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MenopauseSignsCard(signs: Set<String>, onToggle: (String) -> Unit) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.log_menopause_section))
        Text(
            text = stringResource(R.string.log_menopause_question),
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 2.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogOptions.menopauseSigns.forEach { sign ->
                ChoiceChip(label = LogOptions.menopauseSignLabel(sign), selected = sign in signs, onClick = { onToggle(sign) })
            }
        }
    }
}

@Composable
private fun UrgentFlagChip(labelRes: Int, selected: Boolean, onChange: (Boolean) -> Unit) {
    ChoiceChip(label = stringResource(labelRes), selected = selected, onClick = { onChange(!selected) })
}

@Composable
private fun ProvenanceCaption(field: String, provenance: Map<String, com.mangotini.willow.domain.FieldProvenance>?) {
    provenance?.get(field)?.let { p ->
        val importedTime = java.time.Instant.ofEpochMilli(p.importedAtMillis)
            .atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
        Text(
            text = com.mangotini.willow.domain.ProvenanceRules.describe(
                fieldLabel = provenanceFieldLabel(field),
                provenance = p,
                importedTime = DateMath.formatShort(importedTime.toLocalDate()) + " " + DateMath.formatTime(importedTime.hour * 60 + importedTime.minute)
            ),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

private fun provenanceFieldLabel(field: String): String = when (field) {
    "flow" -> AppStrings.get(R.string.prov_field_flow)
    "discharge" -> AppStrings.get(R.string.prov_field_discharge)
    "ovulationTest" -> AppStrings.get(R.string.prov_field_ovulation)
    "sex" -> AppStrings.get(R.string.prov_field_sex)
    "temperatureC" -> AppStrings.get(R.string.prov_field_temperature)
    "weightKg" -> AppStrings.get(R.string.prov_field_weight)
    "waterMl" -> AppStrings.get(R.string.prov_field_water)
    "sleepHours" -> AppStrings.get(R.string.prov_field_sleep)
    "exerciseMinutes" -> AppStrings.get(R.string.prov_field_exercise)
    else -> field
}
