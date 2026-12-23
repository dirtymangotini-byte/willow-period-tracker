package com.mangotini.willow.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.health.connect.client.PermissionController
import com.mangotini.willow.BuildConfig
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.data.AutoBackup
import com.mangotini.willow.data.BackupCodec
import com.mangotini.willow.data.BackupData
import com.mangotini.willow.data.BackupParseResult
import com.mangotini.willow.data.EncryptedBackup
import com.mangotini.willow.domain.CsvExport
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.NotificationStyle
import com.mangotini.willow.health.HealthConnectAvailability
import com.mangotini.willow.health.HealthConnectManager
import com.mangotini.willow.security.PinLock
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.LogoMark
import com.mangotini.willow.ui.components.PickerCalendar
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.Stepper
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: WillowUiState,
    viewModel: MainViewModel,
    onOpenPrivacy: () -> Unit = {},
    onOpenImport: () -> Unit = {}
) {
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
    var showHealthDialog by remember { mutableStateOf(false) }
    var showHealthRationale by remember { mutableStateOf(false) }
    var showInstallPermissionDialog by remember { mutableStateOf(false) }
    var pendingBackup by remember { mutableStateOf<BackupData?>(null) }
    var pendingEncryptedText by remember { mutableStateOf<String?>(null) }
    var passphraseInput by remember { mutableStateOf("") }
    var passphraseError by remember { mutableStateOf<String?>(null) }
    var showLockDialog by remember { mutableStateOf(false) }
    var lockPin1 by remember { mutableStateOf("") }
    var lockPin2 by remember { mutableStateOf("") }
    var lockIdle by remember { mutableStateOf(1) }
    var lockBiometric by remember { mutableStateOf(false) }
    var lockError by remember { mutableStateOf<String?>(null) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupPass1 by remember { mutableStateOf("") }
    var backupPass2 by remember { mutableStateOf("") }
    var backupInterval by remember { mutableStateOf(AutoBackup.DEFAULT_INTERVAL_DAYS) }
    var backupError by remember { mutableStateOf<String?>(null) }
    val hc = state.healthConnect
    val update = state.update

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

    // Health Connect permission screen. Willow asks only after the user turns the switch on.
    val healthPermissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted -> viewModel.onHealthConnectPermissionsResult(granted) }

    // Returns from Android's "allow installs from this app" settings page.
    val installPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { _ -> viewModel.onInstallPermissionResult(viewModel.canInstallUpdates()) }

    // Reads a backup file chosen by the user. Nothing is replaced until the user confirms.
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                    val builder = StringBuilder()
                    val buffer = CharArray(8192)
                    var read = reader.read(buffer)
                    while (read >= 0 && builder.length <= BackupCodec.MAX_CHARS + 1) {
                        builder.append(buffer, 0, read)
                        read = reader.read(buffer)
                    }
                    builder.toString()
                } ?: ""
            }.getOrDefault("")
            if (EncryptedBackup.isEncrypted(text)) {
                // Encrypted backup: ask for the passphrase first, then decode the opened JSON.
                pendingEncryptedText = text
                passphraseInput = ""
                passphraseError = null
            } else when (val result = BackupCodec.decode(text)) {
                is BackupParseResult.Success -> pendingBackup = result.data
                is BackupParseResult.Error -> Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun shareFile(file: File, mime: String, title: String) {
        val ok = runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        }.isSuccess
        if (!ok) Toast.makeText(context, "Could not share the file", Toast.LENGTH_SHORT).show()
    }

    fun shareLatestAutoBackup() {
        val file = viewModel.latestAutoBackupFile()
        if (file == null) {
            Toast.makeText(
                context,
                "No automatic backup exists yet. Turn the backup on, or wait for the next scheduled one.",
                Toast.LENGTH_LONG
            ).show()
        } else {
            shareFile(file, "application/octet-stream", "Save encrypted backup")
        }
    }

    fun shareClinicPdf() {
        val report = viewModel.clinicReport()
        val file = report?.let { ClinicPdf.write(context, it, today) }
        if (file == null) {
            Toast.makeText(context, "Could not make the clinic summary", Toast.LENGTH_SHORT).show()
        } else {
            shareFile(file, "application/pdf", "Share clinic summary")
        }
    }

    fun shareCsv(fileName: String, content: String) {
        val ok = runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeText(content, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, fileName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Export $fileName"))
        }.isSuccess
        if (!ok) Toast.makeText(context, "Could not share the file", Toast.LENGTH_SHORT).show()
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

                SwitchRow(
                    title = "Learn from my history",
                    subtitle = "Once you have 2 complete logged cycles, use your own average cycle and period length for predictions.",
                    checked = profile.learnFromHistory,
                    onCheckedChange = { viewModel.setLearnFromHistory(it) }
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

                SettingDivider()

                Text(
                    text = "Notification detail",
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = "What reminders show on the lock screen. \"No details\" is the default.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotificationStyle.entries.forEach { style ->
                        ChoiceChip(
                            label = style.label,
                            selected = state.privacy.notificationStyle == style,
                            onClick = { viewModel.setNotificationStyle(style) }
                        )
                    }
                }
                Text(
                    text = state.privacy.notificationStyle.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )

                Text(
                    text = "Reminders are local notifications on this phone. If nothing appears, allow notifications for Willow in your phone settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Health Connect
        item {
            WillowCard {
                SectionLabel(text = "Health Connect", color = WillowColors.Plum)
                SwitchRow(
                    title = "Sync with Health Connect",
                    subtitle = "Share your logs with Health Connect on this phone, and bring in records that are already there. Off until you turn it on.",
                    checked = hc.enabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (viewModel.healthConnectAvailability() == HealthConnectAvailability.AVAILABLE) {
                                // Explain what is shared first. The permission screen opens after Continue.
                                showHealthRationale = true
                            } else {
                                showHealthDialog = true
                            }
                        } else {
                            viewModel.disableHealthConnect()
                        }
                    }
                )
                when {
                    hc.connected -> Row(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = WillowColors.Sage,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Health Connect connected",
                            style = MaterialTheme.typography.titleSmall,
                            color = WillowColors.Sage
                        )
                    }
                    hc.needsPermission -> Row(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = WillowColors.Amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Permission needed. Turn the switch off and on to allow it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Amber
                        )
                    }
                }
                if (hc.busy) {
                    Row(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = WillowColors.Plum,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Talking to Health Connect…",
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                }
                hc.message?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (hc.connected) {
                    FilledTonalButton(
                        onClick = { viewModel.syncHealthConnect() },
                        enabled = !hc.busy,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(44.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sync now")
                    }
                }
                Text(
                    text = "What is shared: period flow and period days, spotting, discharge, ovulation tests, sex, temperature, weight and water. " +
                        "Health Connect has no symptom type that fits Willow, so symptoms, moods and notes stay in Willow only. " +
                        "Health Connect is a health store on this phone. Health Connect sends nothing to a server. Willow's only internet use is the update check (Settings → App updates).",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(
                    text = "Turn the switch off to stop syncing and remove Willow's access in Health Connect. Records that were already shared stay in Health Connect until you delete them there.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Data
        item {
            WillowCard {
                SectionLabel(text = "Your data", color = WillowColors.Plum)
                Text(
                    text = "Share a plain-text summary, export CSV files for spreadsheets, or save a JSON backup file. You can restore a backup on this phone.",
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
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { shareCsv(CsvExport.logsFileName(today), CsvExport.logsCsv(state.logs.values)) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Logs CSV", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { shareCsv(CsvExport.cyclesFileName(today), CsvExport.cyclesCsv(prediction?.cycles ?: emptyList())) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cycles CSV", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(46.dp)
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore from backup")
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenImport,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Import", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { shareClinicPdf() },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Clinic PDF", maxLines = 1)
                    }
                }
                Text(
                    text = "Import: paste a CSV from Flo, Clue, Apple Health or Google Health History and map the columns on this phone. Clinic PDF: a one-page summary of your cycles, averages, symptoms and notes to share with a GP or gynaecologist. CSV files open in any spreadsheet app. A JSON backup holds every log, your cycle settings and reminder settings. Restoring a backup replaces everything on this phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
                TextButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text("Erase all data and start over", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // ------------------------------------------------------------------ App lock
        item {
            WillowCard {
                SectionLabel(text = "App lock", color = WillowColors.Plum)
                SwitchRow(
                    title = "Lock Willow with a PIN",
                    subtitle = "Ask for a PIN when Willow opens and after it has been in the background.",
                    checked = state.privacy.lockEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            lockPin1 = ""
                            lockPin2 = ""
                            lockIdle = state.privacy.lockAfterMinutes
                            lockBiometric = false
                            lockError = null
                            showLockDialog = true
                        } else {
                            viewModel.disableAppLock()
                        }
                    }
                )
                if (state.privacy.lockEnabled) {
                    Text(
                        text = "Locks after ${DateMath.formatDays(state.privacy.lockAfterMinutes)} away" +
                            if (state.privacy.biometricEnabled) " · fingerprint or face on" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { viewModel.lockNow() },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text("Lock now")
                        }
                        FilledTonalButton(
                            onClick = {
                                lockPin1 = ""
                                lockPin2 = ""
                                lockIdle = state.privacy.lockAfterMinutes
                                lockBiometric = state.privacy.biometricEnabled
                                lockError = null
                                showLockDialog = true
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text("Change PIN")
                        }
                    }
                }
                Text(
                    text = "Willow saves only a salted hash of the PIN. If you forget it, Willow cannot recover it. Erase the app data in Android settings to start over.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Encrypted backup
        item {
            val privacy = state.privacy
            WillowCard {
                SectionLabel(text = "Encrypted local backup", color = WillowColors.Plum)
                SwitchRow(
                    title = "Automatic encrypted backup",
                    subtitle = "Saves an encrypted backup in Willow's private storage on this phone on a schedule. Copy or share it to another place yourself.",
                    checked = privacy.autoBackupEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            backupPass1 = ""
                            backupPass2 = ""
                            backupInterval = privacy.autoBackupIntervalDays
                            backupError = null
                            showBackupDialog = true
                        } else {
                            viewModel.disableAutoBackup()
                        }
                    }
                )
                if (privacy.autoBackupEnabled) {
                    Text(
                        text = "How often",
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AutoBackup.INTERVAL_CHOICES.forEach { days ->
                            ChoiceChip(
                                label = if (days == 1) "Every day" else "Every $days days",
                                selected = privacy.autoBackupIntervalDays == days,
                                onClick = { viewModel.setAutoBackupInterval(days) }
                            )
                        }
                    }
                    Text(
                        text = privacy.autoBackupLastDay?.let {
                            "Last automatic backup: ${DateMath.formatFull(LocalDate.ofEpochDay(it))}"
                        } ?: "No automatic backup has run yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    FilledTonalButton(
                        onClick = { shareLatestAutoBackup() },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(44.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share latest encrypted backup")
                    }
                }
                Text(
                    text = "The backup is locked with your passphrase (PBKDF2 and AES-256-GCM). Willow keeps the passphrase sealed on this phone so the schedule can run. If you lose the passphrase, the backup cannot be opened. Restore from backup above asks for the passphrase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Privacy
        item {
            WillowCard {
                SectionLabel(text = "Privacy", color = WillowColors.Plum)
                Text(
                    text = "See exactly what stays on this phone, the only thing that uses the internet (the update check), and what Health Connect shares when it is on.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Button(
                    onClick = onOpenPrivacy,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(44.dp)
                ) {
                    Text("Open privacy screen")
                }
            }
        }

        // ------------------------------------------------------------------ Updates
        item {
            WillowCard {
                SectionLabel(text = "App updates", color = WillowColors.Plum)
                Text(
                    text = "Willow version ${BuildConfig.VERSION_NAME}" +
                        if (BuildConfig.BUILD_NUMBER > 0) " (build ${BuildConfig.BUILD_NUMBER})" else "",
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = "Updates come from GitHub Releases. Willow uses the internet only to check GitHub and download an update. Every other feature works offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                OutlinedButton(
                    onClick = { viewModel.checkForUpdates() },
                    enabled = !update.checking && !update.downloading,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(44.dp)
                ) {
                    if (update.checking) {
                        CircularProgressIndicator(
                            color = WillowColors.Plum,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Checking GitHub…")
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check for updates")
                    }
                }
                update.info?.let { info ->
                    Text(
                        text = "Version ${info.versionName} is available",
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Text(
                        text = info.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Button(
                        onClick = {
                            val downloaded = update.downloadedPath != null
                            when {
                                update.downloading -> Unit
                                !downloaded -> viewModel.downloadUpdate()
                                viewModel.canInstallUpdates() -> viewModel.installDownloadedUpdate()
                                else -> showInstallPermissionDialog = true
                            }
                        },
                        enabled = !update.downloading,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(44.dp)
                    ) {
                        if (update.downloading) {
                            CircularProgressIndicator(
                                color = androidx.compose.ui.graphics.Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Downloading…")
                        } else {
                            Text(if (update.downloadedPath == null) "Update" else "Install update")
                        }
                    }
                    Text(
                        text = "Android will open the installer. Willow never installs anything unless you tap the button. Android may ask you to allow installs from Willow.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                update.message?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 8.dp)
                    )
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

    if (showHealthRationale) {
        Dialog(onDismissRequest = { showHealthRationale = false }) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Before you connect Health Connect",
                        style = MaterialTheme.typography.titleLarge,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = "Willow will ask for read and write access to these Health Connect data types. It uses each one only for the purpose below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                    )
                    HealthRationaleList()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showHealthRationale = false }) { Text("Not now") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                showHealthRationale = false
                                healthPermissionLauncher.launch(HealthConnectManager.permissions)
                            },
                            shape = CircleShape
                        ) {
                            Text("Continue")
                        }
                    }
                }
            }
        }
    }

    if (showInstallPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showInstallPermissionDialog = false },
            title = { Text("Allow Willow to install updates") },
            text = {
                Text(
                    "Android needs your permission before Willow can open the update installer. " +
                        "This lets Willow install its own updates only. Willow never installs anything unless you tap Install update. " +
                        "You can turn this off again later in Android settings."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showInstallPermissionDialog = false
                    runCatching { installPermissionLauncher.launch(viewModel.installPermissionSettingsIntent()) }
                }) { Text("Open settings") }
            },
            dismissButton = {
                TextButton(onClick = { showInstallPermissionDialog = false }) { Text("Not now") }
            }
        )
    }

    if (showHealthDialog) {
        val updateNeeded = viewModel.healthConnectAvailability() == HealthConnectAvailability.UPDATE_REQUIRED
        AlertDialog(
            onDismissRequest = { showHealthDialog = false },
            title = { Text(if (updateNeeded) "Update Health Connect" else "Health Connect is not installed") },
            text = {
                Text(
                    if (updateNeeded) {
                        "The Health Connect app on this phone needs an update before Willow can use it. Update it from the Play Store, then turn the switch on again. Willow keeps working without it."
                    } else {
                        "Health Connect is built in on Android 14 and newer. On Android 8 to 13, install Health Connect from the Play Store, then turn the switch on again. Willow keeps working without it."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showHealthDialog = false
                    openHealthConnectStore(context)
                }) { Text("Open Play Store") }
            },
            dismissButton = {
                TextButton(onClick = { showHealthDialog = false }) { Text("Close") }
            }
        )
    }

    if (pendingEncryptedText != null) {
        AlertDialog(
            onDismissRequest = { pendingEncryptedText = null },
            title = { Text("Enter the backup passphrase") },
            text = {
                Column {
                    Text("This is an encrypted Willow backup. Enter the passphrase you set when you turned on the encrypted backup.")
                    OutlinedTextField(
                        value = passphraseInput,
                        onValueChange = {
                            passphraseInput = it
                            passphraseError = null
                        },
                        label = { Text("Passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = passphraseError != null,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                    )
                    passphraseError?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val text = pendingEncryptedText
                    if (text != null) {
                        when (val opened = EncryptedBackup.decrypt(text, passphraseInput)) {
                            is EncryptedBackup.OpenResult.Success -> {
                                when (val result = BackupCodec.decode(opened.plainJson)) {
                                    is BackupParseResult.Success -> {
                                        pendingEncryptedText = null
                                        passphraseInput = ""
                                        pendingBackup = result.data
                                    }
                                    is BackupParseResult.Error -> passphraseError = result.message
                                }
                            }
                            is EncryptedBackup.OpenResult.Error -> passphraseError = opened.message
                        }
                    }
                }) { Text("Open backup") }
            },
            dismissButton = {
                TextButton(onClick = { pendingEncryptedText = null }) { Text("Cancel") }
            }
        )
    }

    if (showLockDialog) {
        AlertDialog(
            onDismissRequest = { showLockDialog = false },
            title = { Text(if (state.privacy.lockEnabled) "Change app-lock PIN" else "Set app-lock PIN") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Use 4 to 8 digits. You will type it when Willow opens.")
                    OutlinedTextField(
                        value = lockPin1,
                        onValueChange = {
                            lockPin1 = it.filter { ch -> ch.isDigit() }.take(PinLock.MAX_PIN_LENGTH)
                            lockError = null
                        },
                        label = { Text("New PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                    )
                    OutlinedTextField(
                        value = lockPin2,
                        onValueChange = {
                            lockPin2 = it.filter { ch -> ch.isDigit() }.take(PinLock.MAX_PIN_LENGTH)
                            lockError = null
                        },
                        label = { Text("Repeat PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                    Text(
                        text = "Lock again after",
                        style = MaterialTheme.typography.titleSmall,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PinLock.IDLE_CHOICES.forEach { minutes ->
                            ChoiceChip(
                                label = if (minutes == 1) "1 min away" else "$minutes min away",
                                selected = lockIdle == minutes,
                                onClick = { lockIdle = minutes }
                            )
                        }
                    }
                    if (viewModel.biometricHardwareAvailable()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Fingerprint or face", style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
                                Text("Use the phone's own biometric prompt to unlock.", style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
                            }
                            Switch(checked = lockBiometric, onCheckedChange = { lockBiometric = it })
                        }
                    }
                    lockError?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    Text(
                        text = "If you forget the PIN, Willow cannot recover it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        !PinLock.isValidPinFormat(lockPin1) -> lockError = "Use 4 to 8 digits."
                        lockPin1 != lockPin2 -> lockError = "The two PINs do not match."
                        else -> {
                            if (viewModel.setAppLock(lockPin1, lockBiometric, lockIdle)) {
                                lockPin1 = ""
                                lockPin2 = ""
                                lockError = null
                                showLockDialog = false
                            } else {
                                lockError = "Could not save the PIN. Try again."
                            }
                        }
                    }
                }) { Text("Save PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showLockDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("Set a backup passphrase") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("The backup file is locked with this passphrase. If you lose the passphrase, the backup cannot be opened. Willow cannot recover it.")
                    OutlinedTextField(
                        value = backupPass1,
                        onValueChange = {
                            backupPass1 = it
                            backupError = null
                        },
                        label = { Text("Passphrase (at least ${EncryptedBackup.MIN_PASSPHRASE_LENGTH} characters)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = backupError != null,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                    )
                    OutlinedTextField(
                        value = backupPass2,
                        onValueChange = {
                            backupPass2 = it
                            backupError = null
                        },
                        label = { Text("Repeat passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                    Text(
                        text = "How often",
                        style = MaterialTheme.typography.titleSmall,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AutoBackup.INTERVAL_CHOICES.forEach { days ->
                            ChoiceChip(
                                label = if (days == 1) "Every day" else "Every $days days",
                                selected = backupInterval == days,
                                onClick = { backupInterval = days }
                            )
                        }
                    }
                    backupError?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    Text(
                        text = "Willow keeps the passphrase sealed on this phone so the automatic backup can run. On another phone you must type it to restore. Write it down somewhere safe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        backupPass1.length < EncryptedBackup.MIN_PASSPHRASE_LENGTH ->
                            backupError = "Use at least ${EncryptedBackup.MIN_PASSPHRASE_LENGTH} characters."
                        backupPass1 != backupPass2 -> backupError = "The two passphrases do not match."
                        !viewModel.enableAutoBackup(backupPass1, backupInterval) ->
                            backupError = "Could not secure the passphrase on this phone."
                        else -> {
                            backupPass1 = ""
                            backupPass2 = ""
                            backupError = null
                            showBackupDialog = false
                        }
                    }
                }) { Text("Turn on backup") }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) { Text("Cancel") }
            }
        )
    }

    pendingBackup?.let { backup ->
        val currentCount = state.logs.size
        val first = backup.logs.firstOrNull()?.date
        val last = backup.logs.lastOrNull()?.date
        val range = if (first != null && last != null) {
            if (first == last) " (${DateMath.formatShort(first)})" else " (${DateMath.formatShort(first)} – ${DateMath.formatShort(last)})"
        } else {
            ""
        }
        AlertDialog(
            onDismissRequest = { pendingBackup = null },
            title = { Text("Restore this backup?") },
            text = {
                Text(
                    "The file holds ${backup.logs.size} daily ${if (backup.logs.size == 1) "log" else "logs"}$range, plus your cycle settings and reminder settings.\n\n" +
                        "Restoring replaces ALL data on this phone: the $currentCount daily ${if (currentCount == 1) "log" else "logs"} saved now, " +
                        "your goal, cycle and period settings, and your reminder settings. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val data = backup
                    pendingBackup = null
                    viewModel.restoreBackup(data)
                    Toast.makeText(context, "Backup restored", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Replace my data", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBackup = null }) { Text("Cancel") }
            }
        )
    }
}

/** Opens the Health Connect listing in the Play Store, with a web fallback. */
private fun openHealthConnectStore(context: Context) {
    val pkg = HealthConnectManager.PLAY_STORE_PACKAGE
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
    val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
    runCatching { context.startActivity(market) }.onFailure {
        runCatching { context.startActivity(web) }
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
