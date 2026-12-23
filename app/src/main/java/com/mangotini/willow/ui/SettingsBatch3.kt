package com.mangotini.willow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.R
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.Pronouns
import com.mangotini.willow.domain.ReminderPlan
import com.mangotini.willow.domain.TrackingFor
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.DayOfWeek

/**
 * Settings cards added in batch 3: flexible reminders, identity and wording, simple mode,
 * help and diagnostics. Each card has 48dp or larger touch targets and a heading for screen
 * readers.
 */
@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.settingsBatch3Items(
    state: WillowUiState,
    viewModel: MainViewModel,
    onOpenHelp: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenClinician: () -> Unit
) {
    // ------------------------------------------------------------------ Flexible reminders
    item(key = "batch3_reminders") {
        FlexibleRemindersCard(state = state, viewModel = viewModel)
    }

    // ------------------------------------------------------------------ Identity and wording
    item(key = "batch3_identity") {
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
            Text(
                text = "How Willow refers to you",
                style = MaterialTheme.typography.titleSmall,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 12.dp)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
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
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hide gendered words", style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
                    Text(
                        text = "Uses \"person\" and \"people\" instead of woman, women or female.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = state.privacy.hideGenderedWords,
                    onCheckedChange = { viewModel.setHideGenderedWords(it) }
                )
            }
            Text(
                text = "Example: ${state.privacy.pronouns.sample}",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
            SettingDivider()
            Text(
                text = "Who is tracking",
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
                text = "The wording changes on Today, in Learn and in the clinic summary. Nothing you logged changes.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }

    // ------------------------------------------------------------------ Simple mode
    item(key = "batch3_simple") {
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
                Switch(
                    checked = state.privacy.simpleMode,
                    onCheckedChange = { viewModel.setSimpleMode(it) }
                )
            }
            Text(
                text = "Text sizes follow your phone's font size setting in both modes, up to the largest size.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }

    // ------------------------------------------------------------------ Help and diagnostics
    item(key = "batch3_help") {
        WillowCard {
            SectionLabel(text = stringResource(R.string.settings_help_label), color = WillowColors.Plum)
            Text(
                text = stringResource(R.string.settings_help_title),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() }
            )
            Text(
                text = "Help answers common questions offline. Diagnostics shows app facts and a short error log kept on this phone only.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 2.dp)
            )
            Button(
                onClick = onOpenHelp,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
            ) { Text("Open Help") }
            FilledTonalButton(
                onClick = onOpenClinician,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp)
            ) { Text("Clinician summary") }
            OutlinedButton(
                onClick = onOpenDiagnostics,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp)
            ) { Text("Open diagnostics") }
        }
    }
}

// ====================================================================== Flexible reminders card

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlexibleRemindersCard(state: WillowUiState, viewModel: MainViewModel) {
    val settings = state.reminders
    // Which time is being edited: "daily", "pill", "appointment", "backup", "quietStart", "quietEnd".
    var timeTarget by remember { mutableStateOf<String?>(null) }
    val now = remember(settings) { java.time.LocalDateTime.now() }
    val lines = remember(settings) { ReminderPlan.describe(settings, now) }
    val anyOn = settings.periodEnabled || settings.dailyLogEnabled || settings.pillEnabled ||
        settings.appointmentEnabled || settings.backupEnabled

    WillowCard {
        SectionLabel(text = stringResource(R.string.settings_reminders_label), color = WillowColors.Plum)
        Text(
            text = stringResource(R.string.settings_reminders_title),
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() }
        )
        Text(
            text = "All reminders are off until you turn them on. Notifications show no cycle details on the lock screen by default.",
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 2.dp)
        )

        // ------------------------------------------------ What is set, and one-tap silence
        Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
            lines.forEach { line ->
                Text(
                    text = "\u2022 $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
        }
        if (settings.silencedAll) {
            Button(
                onClick = { viewModel.setSilencedAll(false) },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
            ) { Text("Turn reminders back on") }
        } else if (anyOn) {
            OutlinedButton(
                onClick = { viewModel.setSilencedAll(true) },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
            ) { Text("Silence all reminders") }
        }

        SettingDivider()

        // ------------------------------------------------ Period expected
        ReminderRow(
            title = "Period expected",
            subtitle = "Checked each morning. Says the period is coming soon. An estimate only.",
            checked = settings.periodEnabled,
            onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(periodEnabled = it) } },
            minutes = settings.periodMinutes,
            onTimeClick = { timeTarget = "period" },
            days = settings.periodDays,
            onDaysChange = { days -> viewModel.updateReminderSettings { it.copy(periodDays = days) } }
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(1, 2, 3).forEach { daysBefore ->
                ChoiceChip(
                    label = if (daysBefore == 1) "1 day before" else "$daysBefore days before",
                    selected = settings.periodDaysBefore == daysBefore,
                    onClick = { viewModel.setPeriodReminderDays(daysBefore) }
                )
            }
        }

        SettingDivider()

        // ------------------------------------------------ Daily log nudge
        ReminderRow(
            title = "Daily log nudge",
            subtitle = "A gentle reminder to log how you feel.",
            checked = settings.dailyLogEnabled,
            onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(dailyLogEnabled = it) } },
            minutes = settings.dailyLogMinutes,
            onTimeClick = { timeTarget = "daily" },
            days = settings.dailyLogDays,
            onDaysChange = { days -> viewModel.updateReminderSettings { it.copy(dailyLogDays = days) } }
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Skip when I already logged", style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
                Text(
                    text = "No nudge on a day that already has a log.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = settings.skipDailyWhenLogged,
                onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(skipDailyWhenLogged = it) } }
            )
        }

        SettingDivider()

        // ------------------------------------------------ Pill or contraception
        ReminderRow(
            title = "Pill or contraception",
            subtitle = "A reminder at the time you set. Willow is a reminder only, not contraception.",
            checked = settings.pillEnabled,
            onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(pillEnabled = it) } },
            minutes = settings.pillMinutes,
            onTimeClick = { timeTarget = "pill" },
            days = settings.pillDays,
            onDaysChange = { days -> viewModel.updateReminderSettings { it.copy(pillDays = days) } }
        )

        SettingDivider()

        // ------------------------------------------------ Appointment
        ReminderRow(
            title = "Appointment",
            subtitle = "Rings the day before and on the day of an appointment you logged.",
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
            title = "Backup reminder",
            subtitle = "Rings when your automatic encrypted backup is due. Needs Encrypted local backup turned on.",
            checked = settings.backupEnabled,
            onCheckedChange = { viewModel.updateReminderSettings { current -> current.copy(backupEnabled = it) } },
            minutes = settings.backupMinutes,
            onTimeClick = { timeTarget = "backup" },
            days = settings.backupDays,
            onDaysChange = { days -> viewModel.updateReminderSettings { it.copy(backupDays = days) } }
        )

        SettingDivider()

        // ------------------------------------------------ Quiet hours
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Quiet hours", style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
                Text(
                    text = "A reminder inside quiet hours moves to the end of the window.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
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
                ) { Text("From ${DateMath.formatTime(settings.quietStartMinutes)}") }
                OutlinedButton(
                    onClick = { timeTarget = "quietEnd" },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("To ${DateMath.formatTime(settings.quietEndMinutes)}") }
            }
        }
    }

    val target = timeTarget
    if (target != null) {
        val initial = when (target) {
            "period" -> settings.periodMinutes
            "daily" -> settings.dailyLogMinutes
            "pill" -> settings.pillMinutes
            "appointment" -> settings.appointmentMinutes
            "backup" -> settings.backupMinutes
            "quietStart" -> settings.quietStartMinutes
            else -> settings.quietEndMinutes
        }
        val title = when (target) {
            "period" -> "Period reminder time"
            "daily" -> "Daily log nudge time"
            "pill" -> "Pill reminder time"
            "appointment" -> "Appointment reminder time"
            "backup" -> "Backup reminder time"
            "quietStart" -> "Quiet hours start"
            else -> "Quiet hours end"
        }
        ReminderTimeDialog(
            title = title,
            initialMinutes = initial,
            onDismiss = { timeTarget = null },
            onSave = { minutes ->
                viewModel.updateReminderSettings { current ->
                    when (target) {
                        "period" -> current.copy(periodMinutes = minutes)
                        "daily" -> current.copy(dailyLogMinutes = minutes)
                        "pill" -> current.copy(pillMinutes = minutes)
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

private val DAY_LABELS: List<Pair<DayOfWeek, String>> = listOf(
    DayOfWeek.MONDAY to "M",
    DayOfWeek.TUESDAY to "T",
    DayOfWeek.WEDNESDAY to "W",
    DayOfWeek.THURSDAY to "T",
    DayOfWeek.FRIDAY to "F",
    DayOfWeek.SATURDAY to "S",
    DayOfWeek.SUNDAY to "S"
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
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
            ) { Text("Time: ${DateMath.formatTime(minutes)}") }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (days.isEmpty()) "No days chosen" else if (days.size == 7) "Every day" else "${days.size} days",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DAY_LABELS.forEach { (day, label) ->
                val on = day in days
                ChoiceChip(
                    label = label,
                    selected = on,
                    onClick = { onDaysChange(if (on) days - day else days + day) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    title: String,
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
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = WillowColors.Ink,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                TimePicker(state = timeState)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(timeState.hour * 60 + timeState.minute) },
                        shape = CircleShape
                    ) { Text("Set time") }
                }
            }
        }
    }
}
