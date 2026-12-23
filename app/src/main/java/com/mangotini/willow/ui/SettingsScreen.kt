package com.mangotini.willow.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.mangotini.willow.BuildConfig
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.data.BackupCodec
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.LogoMark
import com.mangotini.willow.ui.components.PickerCalendar
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.Stepper
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(state: WillowUiState, viewModel: MainViewModel) {
    val context = LocalContext.current
    val profile = state.profile
    val reminders = state.reminders
    val prediction = state.prediction
    val today = prediction?.today ?: LocalDate.now()
    val shownLastStart = prediction?.cycleStart ?: profile.lastPeriodStart

    var showDateDialog by remember { mutableStateOf(false) }
    var draftDate by remember { mutableStateOf(shownLastStart) }
    var pickerMonthText by remember { mutableStateOf(YearMonth.from(shownLastStart).toString()) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                val stream = context.contentResolver.openOutputStream(uri) ?: error("No output stream")
                stream.use { it.write(viewModel.backupJson().toByteArray(Charsets.UTF_8)) }
            }.isSuccess
            Toast.makeText(
                context,
                if (ok) "Backup saved" else "Could not save the backup",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun askNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 14.dp)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = WillowColors.Ink
                )
                Text(
                    text = "Private by design. Everything stays on this phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
            }
        }

        // ------------------------------------------------------------------ Cycle info
        item {
            WillowCard {
                SectionLabel(text = "Cycle & goal", color = WillowColors.Plum)
                Text(
                    text = "Your goal",
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 8.dp)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Goal.entries.forEach { option ->
                        ChoiceChip(
                            label = option.title,
                            selected = profile.goal == option,
                            onClick = { viewModel.setGoal(option) }
                        )
                    }
                }
                Text(
                    text = profile.goal.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )

                SettingDivider()

                SettingStepper(
                    title = "Cycle length",
                    subtitle = "First day of a period to the first day of the next.",
                    value = "${profile.averageCycleLength} days",
                    onDecrease = { viewModel.setCycleLength(profile.averageCycleLength - 1) },
                    onIncrease = { viewModel.setCycleLength(profile.averageCycleLength + 1) },
                    canDecrease = profile.averageCycleLength > CyclePredictor.MIN_CYCLE_LENGTH,
                    canIncrease = profile.averageCycleLength < CyclePredictor.MAX_CYCLE_LENGTH
                )

                SettingDivider()

                SettingStepper(
                    title = "Period length",
                    subtitle = "How many days your period usually lasts.",
                    value = "${profile.periodLength} days",
                    onDecrease = { viewModel.setPeriodLength(profile.periodLength - 1) },
                    onIncrease = { viewModel.setPeriodLength(profile.periodLength + 1) },
                    canDecrease = profile.periodLength > CyclePredictor.MIN_PERIOD_LENGTH,
                    canIncrease = profile.periodLength < CyclePredictor.MAX_PERIOD_LENGTH
                )

                SettingDivider()

                SettingStepper(
                    title = "Luteal phase",
                    subtitle = "Days from ovulation to your next period. Usually 14.",
                    value = "${profile.lutealPhase} days",
                    onDecrease = { viewModel.setLutealPhase(profile.lutealPhase - 1) },
                    onIncrease = { viewModel.setLutealPhase(profile.lutealPhase + 1) },
                    canDecrease = profile.lutealPhase > CyclePredictor.MIN_LUTEAL_PHASE,
                    canIncrease = profile.lutealPhase < CyclePredictor.MAX_LUTEAL_PHASE
                )

                SettingDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable {
                            draftDate = shownLastStart
                            pickerMonthText = YearMonth.from(shownLastStart).toString()
                            showDateDialog = true
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Last period started",
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink
                        )
                        Text(
                            text = DateMath.formatFull(shownLastStart),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Plum,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(Icons.Rounded.Edit, contentDescription = "Change date", tint = WillowColors.Plum)
                }

                Text(
                    text = "Predictions use your logged cycles when two or more are available. Otherwise they use these numbers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Reminders
        item {
            WillowCard {
                SectionLabel(text = "Reminders", color = WillowColors.Plum)

                SwitchRow(
                    title = "Daily log reminder",
                    subtitle = "A gentle nudge to log how you feel.",
                    checked = reminders.dailyLogEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setDailyLogEnabled(enabled)
                        if (enabled) askNotificationPermissionIfNeeded()
                    }
                )
                if (reminders.dailyLogEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(WillowColors.Sand)
                            .clickable { showTimeDialog = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Remind me at",
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted
                            )
                            Text(
                                text = DateMath.formatTime(reminders.dailyLogMinutes),
                                style = MaterialTheme.typography.titleMedium,
                                color = WillowColors.Ink
                            )
                        }
                        Icon(Icons.Rounded.Edit, contentDescription = "Change time", tint = WillowColors.Plum)
                    }
                }

                SettingDivider()

                SwitchRow(
                    title = "Period coming soon",
                    subtitle = "A heads-up before your predicted period.",
                    checked = reminders.periodEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setPeriodReminderEnabled(enabled)
                        if (enabled) askNotificationPermissionIfNeeded()
                    }
                )
                if (reminders.periodEnabled) {
                    SettingStepper(
                        title = "Days before",
                        subtitle = "How early the reminder arrives.",
                        value = if (reminders.periodDaysBefore == 1) "1 day" else "${reminders.periodDaysBefore} days",
                        onDecrease = { viewModel.setPeriodReminderDays(reminders.periodDaysBefore - 1) },
                        onIncrease = { viewModel.setPeriodReminderDays(reminders.periodDaysBefore + 1) },
                        canDecrease = reminders.periodDaysBefore > 1,
                        canIncrease = reminders.periodDaysBefore < 7,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Text(
                    text = "Reminders are local notifications on this phone. If nothing appears, allow notifications for Willow in your phone settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Data
        item {
            WillowCard {
                SectionLabel(text = "Your data", color = WillowColors.Plum)
                Text(
                    text = "Share a plain-text summary of your cycle and logs, or save a JSON backup file that you can keep somewhere safe.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Willow data summary")
                                putExtra(Intent.EXTRA_TEXT, viewModel.summaryText())
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(intent, "Share summary"))
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share summary", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { exportLauncher.launch(BackupCodec.backupFileName(today)) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save backup", maxLines = 1)
                    }
                }
                TextButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text("Erase all data and start over", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // ------------------------------------------------------------------ About
        item {
            WillowCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LogoMark(modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Willow Period Tracker",
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                }
                Text(
                    text = "Willow is a simple, offline period and cycle tracker. Log your period, flow, symptoms and mood. Willow predicts your next period, fertile window and ovulation from the dates you log.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Surface(
                    color = WillowColors.AmberSoft,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Important",
                            style = MaterialTheme.typography.titleSmall,
                            color = WillowColors.Ink
                        )
                        Text(
                            text = "Predictions are estimates based on the dates you log. Willow is not medical advice, and it must not be used as contraception. Talk to a healthcare professional about your health or family planning.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                Text(
                    text = "No account. No ads. No tracking. Your data stays on this device and is never sent anywhere.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp).navigationBarsPadding())
        }
    }

    if (showDateDialog) {
        Dialog(onDismissRequest = { showDateDialog = false }) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = androidx.compose.ui.graphics.Color.White) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "When did your last period start?",
                        style = MaterialTheme.typography.titleLarge,
                        color = WillowColors.Ink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PickerCalendar(
                        month = YearMonth.parse(pickerMonthText),
                        onMonthChange = { pickerMonthText = it.toString() },
                        selected = draftDate,
                        onSelect = { draftDate = it },
                        maxDate = today
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showDateDialog = false }) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.setLastPeriodStart(draftDate)
                                showDateDialog = false
                            },
                            shape = CircleShape
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }

    if (showTimeDialog) {
        val timeState = rememberTimePickerState(
            initialHour = reminders.dailyLogMinutes / 60,
            initialMinute = reminders.dailyLogMinutes % 60,
            is24Hour = true
        )
        Dialog(onDismissRequest = { showTimeDialog = false }) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = androidx.compose.ui.graphics.Color.White) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Daily reminder time",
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
                        TextButton(onClick = { showTimeDialog = false }) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.setDailyLogMinutes(timeState.hour * 60 + timeState.minute)
                                showTimeDialog = false
                            },
                            shape = CircleShape
                        ) {
                            Text("Set time")
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Erase all data?") },
            text = { Text("This deletes every log, cycle record and setting on this phone. It cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    viewModel.resetAllData()
                }) {
                    Text("Erase everything", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .height(1.dp)
            .background(WillowColors.Line)
    )
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingStepper(
    title: String,
    subtitle: String,
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    canDecrease: Boolean,
    canIncrease: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Stepper(
            value = value,
            onDecrease = onDecrease,
            onIncrease = onIncrease,
            canDecrease = canDecrease,
            canIncrease = canIncrease,
            decreaseDescription = "Decrease $title",
            increaseDescription = "Increase $title"
        )
    }
}
