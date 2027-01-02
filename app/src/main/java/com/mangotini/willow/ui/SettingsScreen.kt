package com.mangotini.willow.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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
import com.mangotini.willow.R
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.data.AutoBackup
import com.mangotini.willow.data.BackupCodec
import com.mangotini.willow.data.BackupData
import com.mangotini.willow.data.BackupParseResult
import com.mangotini.willow.data.BackupSaveResult
import com.mangotini.willow.data.BackupService
import com.mangotini.willow.data.EncryptedBackup
import com.mangotini.willow.domain.CsvExport
import com.mangotini.willow.domain.CycleContext
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.LogGroup
import com.mangotini.willow.domain.NotificationStyle
import com.mangotini.willow.domain.Pregnancy
import com.mangotini.willow.health.HealthConnectAvailability
import com.mangotini.willow.health.HealthConnectManager
import com.mangotini.willow.security.PinLock
import com.mangotini.willow.text.AppLanguage
import com.mangotini.willow.text.AppStrings
import com.mangotini.willow.ui.components.WillowSwitch
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.LogoMark
import com.mangotini.willow.ui.components.PickerCalendar
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.Stepper
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.components.WillowRow
import com.mangotini.willow.ui.theme.WillowColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** Top-level groups of the Settings tab. Each one opens its own sub-page. */
enum class SettingsGroup(val titleRes: Int) {
    LOGGING(R.string.settings_group_logging),
    REMINDERS(R.string.settings_group_reminders),
    PRIVACY_LOCK(R.string.settings_group_privacy_lock),
    BEYOND_PERIODS(R.string.beyond_group_title),
    DATA_BACKUP(R.string.settings_group_data_backup),
    LANGUAGE_IDENTITY(R.string.settings_group_language_identity),
    ABOUT_DIAG(R.string.settings_group_about_diag)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: WillowUiState,
    viewModel: MainViewModel,
    onOpenPrivacy: () -> Unit = {},
    onOpenImport: () -> Unit = {},
    onOpenLearn: () -> Unit = {},
    onOpenPatterns: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
    onOpenWhatsNew: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    onOpenCustomSymptoms: () -> Unit = {},
    onOpenCustomMoods: () -> Unit = {},
    onOpenPerimenopause: () -> Unit = {},
    onOpenPregnancy: () -> Unit = {},
    onOpenWeekGuide: () -> Unit = {},
    onOpenPlans: () -> Unit = {},
    onOpenPeople: () -> Unit = {},
    initialGroup: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var openGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var showLogGroups by rememberSaveable { mutableStateOf(false) }
    var showPrediction by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialGroup) {
        if (initialGroup != null) openGroup = initialGroup
    }
    BackHandler(enabled = openGroup != null || showLogGroups) {
        if (showLogGroups) showLogGroups = false else openGroup = null
    }
    val currentLanguageTag = AppLanguage.savedTag(context)
    val languageOptions = listOf(
        "" to R.string.set_language_system,
        "es" to R.string.set_language_name_es,
        "fr" to R.string.set_language_name_fr,
        "de" to R.string.set_language_name_de,
        "pt-BR" to R.string.set_language_name_pt_br,
        "hi" to R.string.set_language_name_hi,
        "ar" to R.string.set_language_name_ar,
        "in" to R.string.set_language_name_in,
        "zh-CN" to R.string.set_language_name_zh_cn,
        "ja" to R.string.set_language_name_ja,
        "ru" to R.string.set_language_name_ru,
        "tr" to R.string.set_language_name_tr,
        "it" to R.string.set_language_name_it
    )
    val currentLanguageName = stringResource(languageOptions.firstOrNull { it.first == currentLanguageTag }?.second ?: R.string.set_language_system)

    val profile = state.profile
    val reminders = state.reminders
    val prediction = state.prediction
    val today = prediction?.today ?: LocalDate.now()
    val shownLastStart = prediction?.cycleStart ?: profile.lastPeriodStart

    var showDateDialog by remember { mutableStateOf(false) }
    var draftDate by remember { mutableStateOf(shownLastStart) }
    var pickerMonthText by remember { mutableStateOf(YearMonth.from(shownLastStart).toString()) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var showDoctorReport by remember { mutableStateOf(false) }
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
    var showEncryptedBackupDialog by remember { mutableStateOf(false) }
    var encPass1 by remember { mutableStateOf("") }
    var encPass2 by remember { mutableStateOf("") }
    var encError by remember { mutableStateOf<String?>(null) }
    var encPassToSave by remember { mutableStateOf("") }
    var showDueDialog by remember { mutableStateOf(false) }
    var dueDraft by remember { mutableStateOf(LocalDate.now()) }
    var dueMonthText by remember { mutableStateOf(YearMonth.now().toString()) }
    val shownDueDate = profile.pregnancyDueDate ?: Pregnancy.dueDateFor(shownLastStart)
    val hc = state.healthConnect
    val update = state.update

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    // Save backup: the JSON is built and written off the main thread through BackupService.
    // Every failure becomes a clear message; nothing here can close the app.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val appContext = context.applicationContext
                val result = withContext(Dispatchers.Default) {
                    val json = runCatching { viewModel.backupJson() }.getOrNull()
                    if (json == null) {
                        BackupSaveResult.Error(
                            AppStrings.get(
                                R.string.backup_save_failed_reason,
                                AppStrings.get(R.string.backup_error_unknown)
                            )
                        )
                    } else {
                        BackupService.savePlainBackup(appContext, json, uri)
                    }
                }
                val text = when (result) {
                    is BackupSaveResult.Ok -> context.getString(R.string.set_backup_saved)
                    is BackupSaveResult.Error -> result.message
                }
                Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            }
        }
    }

    // Save encrypted backup: the user sets a passphrase, then chooses where the
    // .willowbackup file goes through the system file picker (a cloud drive, card or
    // folder outside the app). Encryption and the write run off the main thread.
    val encryptedExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val pass = encPassToSave
        encPassToSave = ""
        if (uri != null && pass.isNotEmpty()) {
            scope.launch {
                val appContext = context.applicationContext
                val result = withContext(Dispatchers.Default) {
                    val json = runCatching { viewModel.backupJson() }.getOrNull()
                    if (json == null) {
                        BackupSaveResult.Error(
                            AppStrings.get(
                                R.string.backup_save_failed_reason,
                                AppStrings.get(R.string.backup_error_unknown)
                            )
                        )
                    } else {
                        BackupService.saveEncryptedBackup(appContext, json, pass, uri)
                    }
                }
                val text = when (result) {
                    is BackupSaveResult.Ok -> context.getString(R.string.backup_enc_saved)
                    is BackupSaveResult.Error -> result.message
                }
                Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            }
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
        val ok = BackupService.shareFile(context, file, mime, title)
        if (!ok) Toast.makeText(context, context.getString(R.string.set_share_failed), Toast.LENGTH_SHORT).show()
    }

    fun shareLatestAutoBackup() {
        val file = viewModel.latestAutoBackupFile()
        if (file == null) {
            Toast.makeText(
                context,
                context.getString(R.string.set_no_auto_backup),
                Toast.LENGTH_LONG
            ).show()
        } else {
            shareFile(file, "application/octet-stream", context.getString(R.string.set_share_encrypted_backup_title))
        }
    }

    fun shareClinicPdf() {
        val report = viewModel.clinicReport()
        val file = report?.let { ClinicPdf.write(context, it, today) }
        if (file == null) {
            Toast.makeText(context, context.getString(R.string.set_clinic_pdf_failed), Toast.LENGTH_SHORT).show()
        } else {
            shareFile(file, "application/pdf", context.getString(R.string.set_share_clinic_summary_title))
        }
    }

    fun shareCsv(fileName: String, content: String) {
        scope.launch {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, fileName)
            when (val saved = BackupService.savePlainBackupToFile(file, content, context.applicationContext)) {
                is BackupSaveResult.Error -> Toast.makeText(context, saved.message, Toast.LENGTH_LONG).show()
                is BackupSaveResult.Ok -> shareFile(file, "text/csv", context.getString(R.string.set_export_title, fileName))
            }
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
                if (openGroup == null) {
                    Text(
                        text = stringResource(R.string.set_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = stringResource(R.string.set_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (showLogGroups) showLogGroups = false else openGroup = null
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = WillowColors.Ink
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showLogGroups) {
                                stringResource(R.string.set_log_groups_row)
                            } else {
                                stringResource(
                                    SettingsGroup.entries.firstOrNull { it.name == openGroup }?.titleRes ?: R.string.set_title
                                )
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = WillowColors.Ink
                        )
                    }
                }
            }
        }
        if (openGroup == null) {
            SettingsGroup.entries.forEach { group ->
                item(key = "settings_group_${group.name}") {
                    val summary = when (group) {
                        SettingsGroup.LOGGING -> {
                            val cycleLength = prediction?.effectiveCycleLength ?: profile.averageCycleLength
                            profile.goal.title + " · " + pluralStringResource(R.plurals.set_days, cycleLength, cycleLength)
                        }
                        SettingsGroup.REMINDERS -> {
                            val count = listOf(
                                reminders.periodEnabled,
                                reminders.dailyLogEnabled,
                                reminders.pillEnabled,
                                reminders.pillTakenEnabled,
                                reminders.packChangeEnabled,
                                reminders.weeklyCheckInEnabled,
                                reminders.appointmentEnabled,
                                reminders.backupEnabled
                            ).count { it }
                            if (count == 0) stringResource(R.string.settings_summary_reminders_none)
                            else stringResource(R.string.settings_summary_reminders_on, count)
                        }
                        SettingsGroup.PRIVACY_LOCK ->
                            stringResource(if (state.privacy.lockEnabled) R.string.settings_summary_lock_on else R.string.settings_summary_lock_off) +
                                " · " +
                                stringResource(if (hc.enabled) R.string.settings_summary_hc_on else R.string.settings_summary_hc_off)
                        SettingsGroup.BEYOND_PERIODS ->
                            stringResource(R.string.beyond_group_summary)
                        SettingsGroup.DATA_BACKUP ->
                            stringResource(if (state.privacy.autoBackupEnabled) R.string.settings_summary_backup_on else R.string.settings_summary_backup_off)
                        SettingsGroup.LANGUAGE_IDENTITY ->
                            currentLanguageName + " · " + state.privacy.pronouns.label
                        SettingsGroup.ABOUT_DIAG ->
                            if (BuildConfig.BUILD_NUMBER > 0) {
                                stringResource(R.string.settail_version_build, BuildConfig.VERSION_NAME, BuildConfig.BUILD_NUMBER)
                            } else {
                                stringResource(R.string.settail_version, BuildConfig.VERSION_NAME)
                            }
                    }
                    WillowCard(
                        modifier = Modifier.clickable { openGroup = group.name },
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(group.titleRes),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WillowColors.Ink
                                )
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WillowColors.Muted,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = WillowColors.Plum
                            )
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------------ Goal-mode depth
        if (openGroup == SettingsGroup.BEYOND_PERIODS.name) {
            listOf(
                Triple(R.string.set_open_perimenopause, R.string.set_open_perimenopause_sub, onOpenPerimenopause),
                Triple(R.string.set_open_pregnancy, R.string.set_open_pregnancy_sub, onOpenPregnancy),
                Triple(R.string.set_open_week_guide, R.string.set_open_week_guide_sub, onOpenWeekGuide),
                Triple(R.string.set_open_plans, R.string.set_open_plans_sub, onOpenPlans),
                Triple(R.string.set_open_people, R.string.set_open_people_sub, onOpenPeople)
            ).forEach { (title, sub, action) ->
                item(key = "goal_mode_$title") {
                    WillowCard(
                        modifier = Modifier.clickable { action() },
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = stringResource(title), style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
                                Text(text = stringResource(sub), style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = WillowColors.Muted
                            )
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------------ Language
        if (openGroup == SettingsGroup.LANGUAGE_IDENTITY.name) item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.set_language_label), color = WillowColors.Plum)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .heightIn(min = 56.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showLanguageDialog = true },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.set_language_row),
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink
                        )
                        Text(
                            text = currentLanguageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Plum
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = WillowColors.Muted
                    )
                }
                Text(
                    text = stringResource(R.string.set_language_explainer),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Cycle info
        if (openGroup == SettingsGroup.LOGGING.name && !showLogGroups) item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.set_cycle_goal_label), color = WillowColors.Plum)
                Text(
                    text = stringResource(R.string.set_your_goal),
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable {
                            draftDate = shownLastStart
                            pickerMonthText = YearMonth.from(shownLastStart).toString()
                            showDateDialog = true
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.set_last_period_started),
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
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.set_cd_change_date), tint = WillowColors.Plum)
                }

                SettingDivider()

                SettingStepper(
                    title = stringResource(R.string.set_cycle_length_title),
                    subtitle = stringResource(R.string.set_cycle_length_subtitle),
                    value = pluralStringResource(R.plurals.set_days, profile.averageCycleLength, profile.averageCycleLength),
                    onDecrease = { viewModel.setCycleLength(profile.averageCycleLength - 1) },
                    onIncrease = { viewModel.setCycleLength(profile.averageCycleLength + 1) },
                    canDecrease = profile.averageCycleLength > CyclePredictor.MIN_CYCLE_LENGTH,
                    canIncrease = profile.averageCycleLength < CyclePredictor.MAX_CYCLE_LENGTH
                )

                SettingDivider()

                SettingStepper(
                    title = stringResource(R.string.set_period_length_title),
                    subtitle = stringResource(R.string.set_period_length_subtitle),
                    value = pluralStringResource(R.plurals.set_days, profile.periodLength, profile.periodLength),
                    onDecrease = { viewModel.setPeriodLength(profile.periodLength - 1) },
                    onIncrease = { viewModel.setPeriodLength(profile.periodLength + 1) },
                    canDecrease = profile.periodLength > CyclePredictor.MIN_PERIOD_LENGTH,
                    canIncrease = profile.periodLength < CyclePredictor.MAX_PERIOD_LENGTH
                )

                SettingDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showPrediction = !showPrediction }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.set_prediction_advanced),
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (showPrediction) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = WillowColors.Plum
                    )
                }

                if (showPrediction) {
                    SettingDivider()

                    SwitchRow(
                        title = stringResource(R.string.set_learn_history_title),
                        subtitle = stringResource(R.string.set_learn_history_subtitle),
                        checked = profile.learnFromHistory,
                        onCheckedChange = { viewModel.setLearnFromHistory(it) }
                    )

                    SettingDivider()

                    Text(
                        text = stringResource(R.string.set_cycle_context_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Text(
                        text = stringResource(R.string.set_cycle_context_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CycleContext.entries.forEach { context ->
                            ChoiceChip(
                                label = stringResource(
                                    when (context) {
                                        CycleContext.NONE -> R.string.set_cycle_context_none
                                        CycleContext.IRREGULAR -> R.string.set_cycle_context_irregular
                                        CycleContext.PCOS -> R.string.set_cycle_context_pcos
                                        CycleContext.PERIMENOPAUSE -> R.string.set_cycle_context_perimenopause
                                    }
                                ),
                                selected = profile.cycleContext == context,
                                onClick = { viewModel.setCycleContext(context) }
                            )
                        }
                    }

                    SettingDivider()

                    SettingStepper(
                        title = stringResource(R.string.set_luteal_title),
                        subtitle = stringResource(R.string.set_luteal_subtitle),
                        value = pluralStringResource(R.plurals.set_days, profile.lutealPhase, profile.lutealPhase),
                        onDecrease = { viewModel.setLutealPhase(profile.lutealPhase - 1) },
                        onIncrease = { viewModel.setLutealPhase(profile.lutealPhase + 1) },
                        canDecrease = profile.lutealPhase > CyclePredictor.MIN_LUTEAL_PHASE,
                        canIncrease = profile.lutealPhase < CyclePredictor.MAX_LUTEAL_PHASE
                    )
                }

                if (profile.goal == Goal.PREGNANCY) {
                    SettingDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .heightIn(min = 56.dp)
                            .clickable {
                                dueDraft = shownDueDate
                                dueMonthText = YearMonth.from(shownDueDate).toString()
                                showDueDialog = true
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.set_due_date),
                                style = MaterialTheme.typography.titleMedium,
                                color = WillowColors.Ink
                            )
                            Text(
                                text = if (profile.pregnancyDueDate == null) {
                                    stringResource(R.string.set_due_date_from_last_period, DateMath.formatFull(shownDueDate))
                                } else {
                                    DateMath.formatFull(shownDueDate)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = WillowColors.Plum,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.set_cd_change_due_date), tint = WillowColors.Plum)
                    }
                    Text(
                        text = stringResource(R.string.set_pregnancy_mode_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.set_mode_logs_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        settingsTailItems(
            section = openGroup,
            state = state,
            viewModel = viewModel,
            reminders = reminders,
            prediction = prediction,
            today = today,
            hc = hc,
            update = update,
            context = context,
            exportLauncher = exportLauncher,
            restoreLauncher = restoreLauncher,
            doShareCsv = { fileName, content -> shareCsv(fileName, content) },
            doShareClinicPdf = { showDoctorReport = true },
            doShareLatestAutoBackup = { shareLatestAutoBackup() },
            doSaveEncryptedBackup = {
                encPass1 = ""
                encPass2 = ""
                encError = null
                showEncryptedBackupDialog = true
            },
            doAskNotificationPermission = { askNotificationPermissionIfNeeded() },
            onOpenImport = onOpenImport,
            onOpenLearn = onOpenLearn,
            onOpenPrivacy = onOpenPrivacy,
            onShowTimeDialog = { showTimeDialog = true },
            onShowHealthRationale = { showHealthRationale = true },
            onShowHealthDialog = { showHealthDialog = true },
            onShowBackupDialog = { showBackupDialog = true },
            onShowInstallPermission = { showInstallPermissionDialog = true },
            onEnableLock = {
                lockPin1 = ""
                lockPin2 = ""
                lockIdle = state.privacy.lockAfterMinutes
                lockBiometric = false
                lockError = null
                showLockDialog = true
            },
            onChangePin = {
                lockPin1 = ""
                lockPin2 = ""
                lockIdle = state.privacy.lockAfterMinutes
                lockBiometric = state.privacy.biometricEnabled
                lockError = null
                showLockDialog = true
            },
            onEnableBackup = {
                backupPass1 = ""
                backupPass2 = ""
                backupInterval = state.privacy.autoBackupIntervalDays
                backupError = null
                showBackupDialog = true
            },
            showLogGroups = showLogGroups,
            onOpenLogGroups = { showLogGroups = true },
            onOpenCustomSymptoms = onOpenCustomSymptoms,
            onOpenCustomMoods = onOpenCustomMoods
        )

        if (!showLogGroups) {
            beyondPeriodsSettingsItems(
                section = openGroup,
                state = state,
                viewModel = viewModel
            )
            settingsBatch3Items(
                section = openGroup,
                state = state,
                viewModel = viewModel,
                onOpenHelp = onOpenHelp,
                onOpenWhatsNew = onOpenWhatsNew,
                onOpenDiagnostics = onOpenDiagnostics,
                onOpenLearn = onOpenLearn
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp).navigationBarsPadding())
        }
    }

    if (showDoctorReport) {
        DoctorReportScreen(viewModel = viewModel, onClose = { showDoctorReport = false })
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.set_language_row)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    languageOptions.forEach { (tag, labelRes) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable {
                                    AppLanguage.setTag(context, tag)
                                    AppLanguage.applyDefaultLocale(tag)
                                    AppStrings.useAndroid(context)
                                    showLanguageDialog = false
                                    context.findActivity()?.recreate()
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentLanguageTag == tag,
                                onClick = null,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.bodyLarge,
                                color = WillowColors.Ink
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showDateDialog) {
        Dialog(onDismissRequest = { showDateDialog = false }) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = androidx.compose.ui.graphics.Color.White) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.set_pick_last_period_title),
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
                        TextButton(onClick = { showDateDialog = false }) { Text(stringResource(R.string.action_cancel)) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.setLastPeriodStart(draftDate)
                                showDateDialog = false
                            },
                            shape = CircleShape
                        ) { Text(stringResource(R.string.action_save)) }
                    }
                }
            }
        }
    }

    if (showDueDialog) {
        Dialog(onDismissRequest = { showDueDialog = false }) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = androidx.compose.ui.graphics.Color.White) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.set_pick_due_date_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = WillowColors.Ink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PickerCalendar(
                        month = YearMonth.parse(dueMonthText),
                        onMonthChange = { dueMonthText = it.toString() },
                        selected = dueDraft,
                        onSelect = { dueDraft = it }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showDueDialog = false }) { Text(stringResource(R.string.action_cancel)) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.setPregnancyDueDate(dueDraft)
                                showDueDialog = false
                            },
                            shape = CircleShape
                        ) { Text(stringResource(R.string.action_save)) }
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
                        text = stringResource(R.string.set_daily_reminder_time_title),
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
                        TextButton(onClick = { showTimeDialog = false }) { Text(stringResource(R.string.action_cancel)) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.setDailyLogMinutes(timeState.hour * 60 + timeState.minute)
                                showTimeDialog = false
                            },
                            shape = CircleShape
                        ) { Text(stringResource(R.string.action_set_time)) }
                    }
                }
            }
        }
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
                        text = stringResource(R.string.set_health_before_connect),
                        style = MaterialTheme.typography.titleLarge,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = stringResource(R.string.set_health_before_connect_text),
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
                        TextButton(onClick = { showHealthRationale = false }) { Text(stringResource(R.string.action_not_now)) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                showHealthRationale = false
                                healthPermissionLauncher.launch(HealthConnectManager.permissions)
                            },
                            shape = CircleShape
                        ) {
                            Text(stringResource(R.string.action_continue))
                        }
                    }
                }
            }
        }
    }

    if (showInstallPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showInstallPermissionDialog = false },
            title = { Text(stringResource(R.string.set_install_title)) },
            text = {
                Text(stringResource(R.string.set_install_text))
            },
            confirmButton = {
                TextButton(onClick = {
                    showInstallPermissionDialog = false
                    runCatching { installPermissionLauncher.launch(viewModel.installPermissionSettingsIntent()) }
                }) { Text(stringResource(R.string.action_open_settings)) }
            },
            dismissButton = {
                TextButton(onClick = { showInstallPermissionDialog = false }) { Text(stringResource(R.string.action_not_now)) }
            }
        )
    }

    if (showHealthDialog) {
        val updateNeeded = viewModel.healthConnectAvailability() == HealthConnectAvailability.UPDATE_REQUIRED
        AlertDialog(
            onDismissRequest = { showHealthDialog = false },
            title = { Text(stringResource(if (updateNeeded) R.string.set_hc_update_title else R.string.set_hc_missing_title)) },
            text = {
                Text(stringResource(if (updateNeeded) R.string.set_hc_update_text else R.string.set_hc_missing_text))
            },
            confirmButton = {
                TextButton(onClick = {
                    showHealthDialog = false
                    openHealthConnectStore(context)
                }) { Text(stringResource(R.string.set_hc_open_store)) }
            },
            dismissButton = {
                TextButton(onClick = { showHealthDialog = false }) { Text(stringResource(R.string.action_close)) }
            }
        )
    }

    if (showEncryptedBackupDialog) {
        AlertDialog(
            onDismissRequest = { showEncryptedBackupDialog = false },
            title = { Text(stringResource(R.string.backup_enc_dialog_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.backup_enc_dialog_text))
                    OutlinedTextField(
                        value = encPass1,
                        onValueChange = {
                            encPass1 = it
                            encError = null
                        },
                        label = { Text(stringResource(R.string.set_passphrase_min_label, EncryptedBackup.MIN_PASSPHRASE_LENGTH)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = encError != null,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                    )
                    OutlinedTextField(
                        value = encPass2,
                        onValueChange = {
                            encPass2 = it
                            encError = null
                        },
                        label = { Text(stringResource(R.string.set_repeat_passphrase)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = encError != null,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                    encError?.let { message ->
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
                    when {
                        encPass1.length < EncryptedBackup.MIN_PASSPHRASE_LENGTH ->
                            encError = context.getString(R.string.set_passphrase_error_short, EncryptedBackup.MIN_PASSPHRASE_LENGTH)
                        encPass1 != encPass2 ->
                            encError = context.getString(R.string.set_passphrase_error_mismatch)
                        else -> {
                            encPassToSave = encPass1
                            encPass1 = ""
                            encPass2 = ""
                            encError = null
                            showEncryptedBackupDialog = false
                            encryptedExportLauncher.launch(EncryptedBackup.backupFileName(today))
                        }
                    }
                }) { Text(stringResource(R.string.backup_enc_save_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showEncryptedBackupDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (pendingEncryptedText != null) {
        AlertDialog(
            onDismissRequest = { pendingEncryptedText = null },
            title = { Text(stringResource(R.string.set_enter_passphrase_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.set_enter_passphrase_text))
                    OutlinedTextField(
                        value = passphraseInput,
                        onValueChange = {
                            passphraseInput = it
                            passphraseError = null
                        },
                        label = { Text(stringResource(R.string.set_passphrase_label)) },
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
                }) { Text(stringResource(R.string.set_open_backup)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingEncryptedText = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (showLockDialog) {
        AlertDialog(
            onDismissRequest = { showLockDialog = false },
            title = { Text(stringResource(if (state.privacy.lockEnabled) R.string.set_change_pin_title else R.string.set_set_pin_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.set_pin_hint))
                    OutlinedTextField(
                        value = lockPin1,
                        onValueChange = {
                            lockPin1 = it.filter { ch -> ch.isDigit() }.take(PinLock.MAX_PIN_LENGTH)
                            lockError = null
                        },
                        label = { Text(stringResource(R.string.set_new_pin)) },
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
                        label = { Text(stringResource(R.string.set_repeat_pin)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                    Text(
                        text = stringResource(R.string.set_lock_again_after),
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
                                label = pluralStringResource(R.plurals.set_minutes_away, minutes, minutes),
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
                                Text(stringResource(R.string.set_biometric_title), style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
                                Text(stringResource(R.string.set_biometric_subtitle), style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
                            }
                            WillowSwitch(checked = lockBiometric, onCheckedChange = { lockBiometric = it })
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
                        text = stringResource(R.string.set_pin_forget_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        !PinLock.isValidPinFormat(lockPin1) -> lockError = context.getString(R.string.set_pin_error_format)
                        lockPin1 != lockPin2 -> lockError = context.getString(R.string.set_pin_error_mismatch)
                        else -> {
                            if (viewModel.setAppLock(lockPin1, lockBiometric, lockIdle)) {
                                lockPin1 = ""
                                lockPin2 = ""
                                lockError = null
                                showLockDialog = false
                            } else {
                                lockError = context.getString(R.string.set_pin_error_save)
                            }
                        }
                    }
                }) { Text(stringResource(R.string.set_save_pin)) }
            },
            dismissButton = {
                TextButton(onClick = { showLockDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text(stringResource(R.string.set_set_passphrase_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.set_set_passphrase_text))
                    OutlinedTextField(
                        value = backupPass1,
                        onValueChange = {
                            backupPass1 = it
                            backupError = null
                        },
                        label = { Text(stringResource(R.string.set_passphrase_min_label, EncryptedBackup.MIN_PASSPHRASE_LENGTH)) },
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
                        label = { Text(stringResource(R.string.set_repeat_passphrase)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                    Text(
                        text = stringResource(R.string.set_how_often),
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
                                label = pluralStringResource(R.plurals.set_every_days, days, days),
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
                        text = stringResource(R.string.settail_backup_note_sealed),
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
                            backupError = context.getString(R.string.set_passphrase_error_short, EncryptedBackup.MIN_PASSPHRASE_LENGTH)
                        backupPass1 != backupPass2 -> backupError = context.getString(R.string.set_passphrase_error_mismatch)
                        !viewModel.enableAutoBackup(backupPass1, backupInterval) ->
                            backupError = context.getString(R.string.set_passphrase_error_secure)
                        else -> {
                            backupPass1 = ""
                            backupPass2 = ""
                            backupError = null
                            showBackupDialog = false
                        }
                    }
                }) { Text(stringResource(R.string.set_turn_on_backup)) }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    pendingBackup?.let { backup ->
        val currentCount = state.logs.size
        val first = backup.logs.firstOrNull()?.date
        val last = backup.logs.lastOrNull()?.date
        val range = if (first != null && last != null) {
            if (first == last) context.getString(R.string.set_restore_date_single, DateMath.formatShort(first))
            else context.getString(R.string.set_restore_date_range, DateMath.formatShort(first), DateMath.formatShort(last))
        } else {
            ""
        }
        val fileLogs = pluralStringResource(R.plurals.set_daily_logs_count, backup.logs.size, backup.logs.size)
        val currentLogs = pluralStringResource(R.plurals.set_daily_logs_count, currentCount, currentCount)
        AlertDialog(
            onDismissRequest = { pendingBackup = null },
            title = { Text(stringResource(R.string.set_restore_title)) },
            text = {
                Text(stringResource(R.string.set_restore_text, fileLogs + range, currentLogs))
            },
            confirmButton = {
                TextButton(onClick = {
                    val data = backup
                    pendingBackup = null
                    viewModel.restoreBackup(data)
                    Toast.makeText(context, context.getString(R.string.set_backup_restored), Toast.LENGTH_SHORT).show()
                }) {
                    Text(stringResource(R.string.set_replace_data), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBackup = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

/** Finds the Activity behind a wrapped Compose context, so the screen can restart on a language change. */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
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
internal fun SettingDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .height(1.dp)
            .background(WillowColors.Line)
    )
}

@Composable
internal fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
        }
        Spacer(modifier = Modifier.width(10.dp))
        WillowSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun SettingStepper(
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
            decreaseDescription = stringResource(R.string.set_cd_decrease_item, title),
            increaseDescription = stringResource(R.string.set_cd_increase_item, title)
        )
    }
}
