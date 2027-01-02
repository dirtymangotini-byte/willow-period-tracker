package com.mangotini.willow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.R
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.HelpContent
import com.mangotini.willow.domain.Pronouns
import com.mangotini.willow.domain.ReminderHistory
import com.mangotini.willow.domain.ReminderKind
import com.mangotini.willow.domain.ReminderPlan
import com.mangotini.willow.domain.TrackingFor
import com.mangotini.willow.ui.components.WillowRow
import com.mangotini.willow.ui.components.WillowSwitch
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.DayOfWeek

/**
 * Settings cards added in batch 3: flexible reminders, identity and wording, simple mode,
 * help and diagnostics, and start fresh. Each card has 48dp or larger touch targets and a
 * heading for screen readers. All text comes from string resources.
 */
@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.settingsBatch3Items(
    section: String? = null,
    state: WillowUiState,
    viewModel: MainViewModel,
    onOpenHelp: () -> Unit,
    onOpenWhatsNew: () -> Unit = {},
    onOpenDiagnostics: () -> Unit,
    onOpenLearn: () -> Unit = {}
) {
    // ------------------------------------------------------------------ Flexible reminders
    if (section == "REMINDERS") item(key = "batch3_reminders") {
        FlexibleRemindersCard(state = state, viewModel = viewModel)
    }

    // ------------------------------------------------------------------ Identity and wording
    if (section == "LANGUAGE_IDENTITY") item(key = "batch3_identity") {
        WillowCard {
            SectionLabel(text = stringResource(R.string.settings_identity_label), color = WillowColors.Plum)
            Text(
                text = stringResource(R.string.settings_identity_title),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() }
            )
            Text(
                text = stringResource(R.string.settings_identity_explainer),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 2.dp)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Pronouns.entries.forEach { option ->
                    ChoiceChip(
                        label = option.label,
                        selected = state.privacy.pronouns == option,
                        onClick = { viewModel.setPronouns(option) }
                    )
                }
            }
            val hideTitle = stringResource(R.string.settings_identity_hide_title)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(hideTitle, style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
                    Text(
                        text = stringResource(R.string.settings_identity_hide_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                WillowSwitch(
                    checked = state.privacy.hideGenderedWords,
                    onCheckedChange = { viewModel.setHideGenderedWords(it) },
                    modifier = Modifier.semantics {
                        contentDescription = hideTitle
                    }
                )
            }
            Text(
                text = stringResource(R.string.settings_identity_example, state.privacy.pronouns.sample),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
            SettingDivider()
            Text(
                text = stringResource(R.string.settings_identity_who),
                style = MaterialTheme.typography.titleSmall,
                color = WillowColors.Ink
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrackingFor.entries.forEach { option ->
                    ChoiceChip(
                        label = option.label,
                        selected = state.privacy.trackingFor == option,
                        onClick = { viewModel.setTrackingFor(option) }
                    )
                }
            }
            Text(
                text = state.privacy.trackingFor.description,
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = stringResource(R.string.settings_identity_note),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }

    // ------------------------------------------------------------------ Simple mode
    if (section == "LOGGING") item(key = "batch3_simple") {
        WillowCard {
            SectionLabel(text = stringResource(R.string.settings_simple_label), color = WillowColors.Plum)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_simple_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.settings_simple_explainer),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                WillowSwitch(
                    checked = state.privacy.simpleMode,
                    onCheckedChange = { viewModel.setSimpleMode(it) }
                )
            }
            Text(
                text = stringResource(R.string.settings_simple_note),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
            SettingDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_reduced_motion_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = stringResource(R.string.settings_reduced_motion_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                WillowSwitch(
                    checked = state.privacy.reducedMotion,
                    onCheckedChange = { viewModel.setReducedMotion(it) }
                )
            }
        }
    }

    // ------------------------------------------------------------------ Help and diagnostics
    if (section == "ABOUT_DIAG") item(key = "batch3_help") {
        WillowCard {
            SectionLabel(text = stringResource(R.string.settings_help_label), color = WillowColors.Plum)
            Text(
                text = stringResource(R.string.settings_help_title),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() }
            )
            Text(
                text = stringResource(R.string.settings_help_note),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 2.dp)
            )
            WillowRow(
                title = stringResource(R.string.action_open_help),
                onClick = onOpenHelp,
                modifier = Modifier.padding(top = 6.dp)
            )
            WillowRow(
                title = stringResource(R.string.action_open_diagnostics),
                onClick = onOpenDiagnostics
            )
            WillowRow(
                title = stringResource(R.string.whats_new_title),
                subtitle = stringResource(R.string.whats_new_subtitle),
                onClick = onOpenWhatsNew
            )
        }
    }

    // ------------------------------------------------------------------ Learn
    if (section == "ABOUT_DIAG") item(key = "batch3_learn") {
        WillowCard {
            SectionLabel(text = stringResource(R.string.settail_learn_label), color = WillowColors.Plum)
            WillowRow(
                title = stringResource(R.string.settail_learn_label),
                subtitle = stringResource(R.string.set_learn_row_sub),
                onClick = onOpenLearn,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }

    // ------------------------------------------------------------------ Start fresh
    if (section == "DATA_BACKUP") item(key = "batch3_start_fresh") {
        StartFreshCard(viewModel = viewModel)
    }
}

// ====================================================================== Start fresh card

@Composable
private fun StartFreshCard(viewModel: MainViewModel) {
    var showDialog by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    WillowCard {
        SectionLabel(text = stringResource(R.string.start_fresh_label), color = WillowColors.Plum)
        Text(
            text = stringResource(R.string.start_fresh_explainer),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 6.dp)
        )
        WillowRow(
            title = stringResource(R.string.settail_erase_all),
            titleColor = MaterialTheme.colorScheme.error,
            showChevron = false,
            onClick = {
                typed = ""
                showDialog = true
            },
            modifier = Modifier.padding(top = 6.dp)
        )
    }
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(stringResource(R.string.start_fresh_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.start_fresh_dialog_text, HelpContent.START_FRESH_WORD))
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        singleLine = true,
                        label = { Text(HelpContent.START_FRESH_WORD) },
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = typed.trim() == HelpContent.START_FRESH_WORD,
                    onClick = {
                        showDialog = false
                        typed = ""
                        viewModel.startFresh()
                    }
                ) {
                    Text(stringResource(R.string.start_fresh_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

// ====================================================================== Flexible reminders card

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlexibleRemindersCard(state: WillowUiState, viewModel: MainViewModel) {
    val settings = state.reminders
    // Which time is being edited: "period", "daily", "pill", "appointment", "backup", "quietStart", "quietEnd".
    var timeTarget by remember { mutableStateOf<String?>(null) }
    val anyOn = settings.periodEnabled || settings.dailyLogEnabled || settings.pillEnabled ||
        settings.pillTakenEnabled || settings.packChangeEnabled || settings.weeklyCheckInEnabled ||
        settings.appointmentEnabled || settings.backupEnabled
    val enabledCount = listOf(
        settings.periodEnabled,
        settings.dailyLogEnabled,
        settings.pillEnabled,
        settings.pillTakenEnabled,
        settings.packChangeEnabled,
        settings.weeklyCheckInEnabled,
        settings.appointmentEnabled,
        settings.backupEnabled
    ).count { it }

    WillowCard {
        SectionLabel(text = stringResource(R.string.settings_reminders_label), color = WillowColors.Plum)
        Text(
            text = if (enabledCount > 0) {
                stringResource(R.string.reminders_status_on, enabledCount)
            } else {
                stringResource(R.string.reminders_status_none)
            },
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() }
        )

        // ------------------------------------------------ One-tap silence
        if (settings.silencedAll) {
            Button(
                onClick = { viewModel.setSilencedAll(false) },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
            ) { Text(stringResource(R.string.reminders_turn_on)) }
        } else if (anyOn) {
            OutlinedButton(
                onClick = { viewModel.setSilencedAll(true) },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
            ) { Text(stringResource(R.string.reminders_silence_all)) }
        }

        SettingDivider()

        // ------------------------------------------------ Period expected
        ReminderRow(
            title = stringResource(R.string.reminder_period_title),
            subtitle = stringResource(R.string.reminder_period_sub),
            checked = settings.periodEnabled,
            onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(periodEnabled = it) } },
            minutes = settings.periodMinutes,
            onTimeClick = { timeTarget = "period" },
            days = settings.periodDays,
            onDaysChange = { days -> viewModel.updateReminderSettings { it.copy(periodDays = days) } }
        )
        if (settings.periodEnabled) {
            SettingStepper(
                title = stringResource(R.string.settail_days_before),
                subtitle = stringResource(R.string.settail_days_before_sub),
                value = pluralStringResource(R.plurals.settail_days_count, settings.periodDaysBefore, settings.periodDaysBefore),
                onDecrease = { viewModel.setPeriodReminderDays(settings.periodDaysBefore - 1) },
                onIncrease = { viewModel.setPeriodReminderDays(settings.periodDaysBefore + 1) },
                canDecrease = settings.periodDaysBefore > 1,
                canIncrease = settings.periodDaysBefore < 7,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        SettingDivider()

        // ------------------------------------------------ Daily log nudge
        ReminderRow(
            title = stringResource(R.string.reminder_daily_title),
            subtitle = stringResource(R.string.reminder_daily_sub),
            checked = settings.dailyLogEnabled,
            onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(dailyLogEnabled = it) } },
            minutes = settings.dailyLogMinutes,
            onTimeClick = { timeTarget = "daily" },
            days = settings.dailyLogDays,
            onDaysChange = { days -> viewModel.updateReminderSettings { it.copy(dailyLogDays = days) } }
        )
        if (settings.dailyLogEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .heightIn(min = 56.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable {
                        viewModel.updateReminderSettings { current -> current.copy(skipDailyWhenLogged = !current.skipDailyWhenLogged) }
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.reminder_skip_title), style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
                    Text(
                        text = stringResource(R.string.reminder_skip_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                WillowSwitch(
                    checked = settings.skipDailyWhenLogged,
                    onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(skipDailyWhenLogged = it) } }
                )
            }
        }

        SettingDivider()

        // ------------------------------------------------ Pill or contraception
        ReminderRow(
            title = stringResource(R.string.reminder_pill_title),
            subtitle = stringResource(R.string.reminder_pill_sub),
            checked = settings.pillEnabled,
            onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(pillEnabled = it) } },
            minutes = settings.pillMinutes,
            onTimeClick = { timeTarget = "pill" },
            days = settings.pillDays,
            onDaysChange = { days -> viewModel.updateReminderSettings { it.copy(pillDays = days) } }
        )

        SettingDivider()

        // ------------------------------------------------ Quick presets and more reminder kinds
        Text(
            text = stringResource(R.string.reminder_preset_label),
            style = MaterialTheme.typography.titleSmall,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 8.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.mangotini.willow.domain.ReminderPreset.entries.forEach { preset ->
                ChoiceChip(label = preset.label, selected = false, onClick = { viewModel.applyReminderPreset(preset) })
            }
        }
        ReminderRow(
            title = stringResource(R.string.reminder_pill_taken_title),
            subtitle = stringResource(R.string.reminder_pill_taken_sub),
            checked = settings.pillTakenEnabled,
            onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(pillTakenEnabled = it) } },
            minutes = settings.pillTakenMinutes,
            onTimeClick = { timeTarget = "pillTaken" },
            days = settings.pillTakenDays,
            onDaysChange = { days -> viewModel.updateReminderSettings { it.copy(pillTakenDays = days) } }
        )
        ReminderRow(
            title = stringResource(R.string.reminder_pack_title),
            subtitle = stringResource(R.string.reminder_pack_sub),
            checked = settings.packChangeEnabled,
            onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(packChangeEnabled = it) } },
            minutes = settings.packChangeMinutes,
            onTimeClick = { timeTarget = "packChange" },
            days = settings.packChangeDays,
            onDaysChange = { days -> viewModel.updateReminderSettings { it.copy(packChangeDays = days) } }
        )
        ReminderRow(
            title = stringResource(R.string.reminder_weekly_title),
            subtitle = stringResource(R.string.reminder_weekly_sub),
            checked = settings.weeklyCheckInEnabled,
            onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(weeklyCheckInEnabled = it) } },
            minutes = settings.weeklyCheckInMinutes,
            onTimeClick = { timeTarget = "weekly" },
            days = settings.weeklyCheckInDays,
            onDaysChange = { days -> viewModel.updateReminderSettings { it.copy(weeklyCheckInDays = days) } }
        )

        SettingDivider()

        // ------------------------------------------------ Appointment
        ReminderRow(
            title = stringResource(R.string.reminder_appointment_title),
            subtitle = stringResource(R.string.reminder_appointment_sub),
            checked = settings.appointmentEnabled,
            onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(appointmentEnabled = it) } },
            minutes = settings.appointmentMinutes,
            onTimeClick = { timeTarget = "appointment" },
            days = settings.appointmentDays,
            onDaysChange = { days -> viewModel.updateReminderSettings { it.copy(appointmentDays = days) } }
        )

        SettingDivider()

        // ------------------------------------------------ Backup reminder
        ReminderRow(
            title = stringResource(R.string.reminder_backup_title),
            subtitle = stringResource(R.string.reminder_backup_sub),
            checked = settings.backupEnabled,
            onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(backupEnabled = it) } },
            minutes = settings.backupMinutes,
            onTimeClick = { timeTarget = "backup" },
            days = settings.backupDays,
            onDaysChange = { days -> viewModel.updateReminderSettings { it.copy(backupDays = days) } }
        )

        SettingDivider()

        // ------------------------------------------------ Reminder outcomes
        Text(
            text = stringResource(R.string.reminder_history_title),
            style = MaterialTheme.typography.titleSmall,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 4.dp)
        )
        com.mangotini.willow.domain.ReminderKind.entries.forEach { kind ->
            val (done, missed) = com.mangotini.willow.domain.ReminderHistory.counts(state.reminderHistory, kind)
            Text(
                text = "${kind.label}: $done done, $missed missed",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        SettingDivider()

        // ------------------------------------------------ Quiet hours
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.reminder_quiet_title), style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
                Text(
                    text = stringResource(R.string.reminder_quiet_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            WillowSwitch(
                checked = settings.quietEnabled,
                onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(quietEnabled = it) } }
            )
        }
        if (settings.quietEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { timeTarget = "quietStart" },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(stringResource(R.string.reminder_from, DateMath.formatTime(settings.quietStartMinutes))) }
                OutlinedButton(
                    onClick = { timeTarget = "quietEnd" },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(stringResource(R.string.reminder_to, DateMath.formatTime(settings.quietEndMinutes))) }
            }
        }
    }

    val target = timeTarget
    if (target != null) {
        val initial = when (target) {
            "period" -> settings.periodMinutes
            "daily" -> settings.dailyLogMinutes
            "pill" -> settings.pillMinutes
            "pillTaken" -> settings.pillTakenMinutes
            "packChange" -> settings.packChangeMinutes
            "weekly" -> settings.weeklyCheckInMinutes
            "appointment" -> settings.appointmentMinutes
            "backup" -> settings.backupMinutes
            "quietStart" -> settings.quietStartMinutes
            else -> settings.quietEndMinutes
        }
        val titleRes = when (target) {
            "period" -> R.string.reminder_time_period
            "daily" -> R.string.reminder_time_daily
            "pill" -> R.string.reminder_time_pill
            "pillTaken" -> R.string.reminder_time_pill_taken
            "packChange" -> R.string.reminder_time_pack
            "weekly" -> R.string.reminder_time_weekly
            "appointment" -> R.string.reminder_time_appointment
            "backup" -> R.string.reminder_time_backup
            "quietStart" -> R.string.reminder_time_quiet_start
            else -> R.string.reminder_time_quiet_end
        }
        ReminderTimeDialog(
            titleRes = titleRes,
            initialMinutes = initial,
            onDismiss = { timeTarget = null },
            onSave = { minutes ->
                viewModel.updateReminderSettings { current ->
                    when (target) {
                        "period" -> current.copy(periodMinutes = minutes)
                        "daily" -> current.copy(dailyLogMinutes = minutes)
                        "pill" -> current.copy(pillMinutes = minutes)
                        "pillTaken" -> current.copy(pillTakenMinutes = minutes)
                        "packChange" -> current.copy(packChangeMinutes = minutes)
                        "weekly" -> current.copy(weeklyCheckInMinutes = minutes)
                        "appointment" -> current.copy(appointmentMinutes = minutes)
                        "backup" -> current.copy(backupMinutes = minutes)
                        "quietStart" -> current.copy(quietStartMinutes = minutes)
                        else -> current.copy(quietEndMinutes = minutes)
                    }
                }
                timeTarget = null
            }
        )
    }
}

private data class DayLabel(val day: DayOfWeek, val labelRes: Int)

private val DAY_LABELS: List<DayLabel> = listOf(
    DayLabel(DayOfWeek.MONDAY, R.string.reminder_day_mon),
    DayLabel(DayOfWeek.TUESDAY, R.string.reminder_day_tue),
    DayLabel(DayOfWeek.WEDNESDAY, R.string.reminder_day_wed),
    DayLabel(DayOfWeek.THURSDAY, R.string.reminder_day_thu),
    DayLabel(DayOfWeek.FRIDAY, R.string.reminder_day_fri),
    DayLabel(DayOfWeek.SATURDAY, R.string.reminder_day_sat),
    DayLabel(DayOfWeek.SUNDAY, R.string.reminder_day_sun)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    minutes: Int,
    onTimeClick: () -> Unit,
    days: Set<DayOfWeek>,
    onDaysChange: (Set<DayOfWeek>) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
        }
        Spacer(modifier = Modifier.width(10.dp))
        WillowSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
    if (checked) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onTimeClick,
                shape = CircleShape,
                modifier = Modifier.height(48.dp)
            ) { Text(stringResource(R.string.reminder_time_button, DateMath.formatTime(minutes))) }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    days.isEmpty() -> stringResource(R.string.reminder_no_days)
                    days.size == 7 -> stringResource(R.string.reminder_every_day)
                    else -> pluralStringResource(R.plurals.reminder_days_count, days.size, days.size)
                },
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DAY_LABELS.forEach { entry ->
                val on = entry.day in days
                val dayName = DateMath.formatWeekdayFull(entry.day)
                ChoiceChip(
                    label = stringResource(entry.labelRes),
                    selected = on,
                    onClick = { onDaysChange(if (on) days - entry.day else days + entry.day) },
                    modifier = Modifier.semantics { contentDescription = dayName }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    titleRes: Int,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    val timeState = rememberTimePickerState(
        initialHour = (initialMinutes / 60).coerceIn(0, 23),
        initialMinute = (initialMinutes % 60).coerceIn(0, 59),
        is24Hour = true
    )
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = androidx.compose.ui.graphics.Color.White) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    color = WillowColors.Ink,
                    modifier = Modifier.fillMaxWidth().semantics { heading() }
                )
                Spacer(modifier = Modifier.height(12.dp))
                TimePicker(state = timeState)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text(stringResource(R.string.action_cancel)) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(timeState.hour * 60 + timeState.minute) },
                        shape = CircleShape,
                        modifier = Modifier.height(48.dp)
                    ) { Text(stringResource(R.string.action_set_time)) }
                }
            }
        }
    }
}
