package com.mangotini.willow.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.BuildConfig
import com.mangotini.willow.R
import com.mangotini.willow.HealthConnectState
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.UpdateUiState
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.data.AutoBackup
import com.mangotini.willow.data.BackupCodec
import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.domain.CsvExport
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.LogGroup
import com.mangotini.willow.domain.NotificationStyle
import com.mangotini.willow.health.HealthConnectAvailability
import com.mangotini.willow.ui.components.WillowRow
import com.mangotini.willow.ui.components.WillowSwitch
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.LogoMark
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate

/**
 * Second half of the Settings list: Privacy and lock, data and backup, detailed log groups,
 * Learn, updates and about. Kept in its own file so the settings screen stays easy to read.
 */
@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.settingsTailItems(
    section: String? = null,
    state: WillowUiState,
    viewModel: MainViewModel,
    reminders: ReminderSettings,
    prediction: CyclePrediction?,
    today: LocalDate,
    hc: HealthConnectState,
    update: UpdateUiState,
    context: Context,
    exportLauncher: ManagedActivityResultLauncher<String, Uri?>,
    restoreLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
    doShareCsv: (String, String) -> Unit,
    doShareClinicPdf: () -> Unit,
    doShareLatestAutoBackup: () -> Unit,
    doSaveEncryptedBackup: () -> Unit,
    doAskNotificationPermission: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenLearn: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onShowTimeDialog: () -> Unit,
    onShowHealthRationale: () -> Unit,
    onShowHealthDialog: () -> Unit,
    onShowBackupDialog: () -> Unit,
    onShowInstallPermission: () -> Unit,
    onEnableLock: () -> Unit,
    onChangePin: () -> Unit,
    onEnableBackup: () -> Unit,
    showLogGroups: Boolean = false,
    onOpenLogGroups: () -> Unit = {},
    onOpenCustomSymptoms: () -> Unit = {},
    onOpenCustomMoods: () -> Unit = {}
) {
        // ------------------------------------------------------------------ App lock
        if (section == "PRIVACY_LOCK") item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.settail_app_lock_label), color = WillowColors.Plum)
                SwitchRow(
                    title = stringResource(R.string.settail_lock_title),
                    subtitle = stringResource(R.string.settail_lock_sub),
                    checked = state.privacy.lockEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) onEnableLock() else viewModel.disableAppLock()
                    }
                )
                if (state.privacy.lockEnabled) {
                    Text(
                        text = if (state.privacy.biometricEnabled) {
                            stringResource(R.string.settail_locks_after_biometric, DateMath.formatDays(state.privacy.lockAfterMinutes))
                        } else {
                            stringResource(R.string.settail_locks_after, DateMath.formatDays(state.privacy.lockAfterMinutes))
                        },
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
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(stringResource(R.string.settail_lock_now))
                        }
                        FilledTonalButton(
                            onClick = onChangePin,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(stringResource(R.string.settail_change_pin))
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.settail_pin_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Lock screen notifications
        if (section == "PRIVACY_LOCK") item(key = "settings_notification_detail") {
            WillowCard {
                Text(
                    text = stringResource(R.string.settail_notification_detail),
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stringResource(R.string.settail_notification_detail_sub),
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
                SettingDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.set_neutral_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink
                        )
                        Text(
                            text = stringResource(R.string.set_neutral_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    WillowSwitch(
                        checked = state.privacy.neutralNotifications,
                        onCheckedChange = { enabled -> viewModel.setNeutralNotifications(enabled) },
                        modifier = Modifier.testTag("settings_neutral_notifications")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.set_hide_lock_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink
                        )
                        Text(
                            text = stringResource(R.string.set_hide_lock_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    WillowSwitch(
                        checked = state.privacy.hideNotificationContentOnLockScreen,
                        onCheckedChange = { hide -> viewModel.setHideNotificationContentOnLockScreen(hide) },
                        modifier = Modifier.testTag("settings_hide_lock_screen")
                    )
                }
                Text(
                    text = stringResource(R.string.settail_reminders_local_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Health Connect
        if (section == "PRIVACY_LOCK") item {
            var showHcShared by rememberSaveable { mutableStateOf(false) }
            WillowCard {
                SectionLabel(text = stringResource(R.string.settail_hc_label), color = WillowColors.Plum)
                SwitchRow(
                    title = stringResource(R.string.settail_hc_sync_title),
                    subtitle = stringResource(R.string.settail_hc_sync_sub),
                    checked = hc.enabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (viewModel.healthConnectAvailability() == HealthConnectAvailability.AVAILABLE) {
                                // Explain what is shared first. The permission screen opens after Continue.
                                onShowHealthRationale()
                            } else {
                                onShowHealthDialog()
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
                            text = stringResource(R.string.settail_hc_connected),
                            style = MaterialTheme.typography.titleSmall,
                            color = WillowColors.SageText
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
                            text = stringResource(R.string.settail_hc_permission_needed),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.AmberText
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
                            text = stringResource(R.string.settail_hc_talking),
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
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settail_hc_sync_now))
                    }
                    TextButton(
                        onClick = { viewModel.deleteImportedHealthConnectRecords() },
                        enabled = !hc.busy,
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                    ) {
                        Text(stringResource(R.string.settail_hc_delete_imported), color = WillowColors.Plum)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .heightIn(min = 56.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showHcShared = !showHcShared },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settail_hc_what_shared),
                        style = MaterialTheme.typography.titleSmall,
                        color = WillowColors.Plum,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (showHcShared) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = WillowColors.Plum
                    )
                }
                if (showHcShared) {
                    Text(
                        text = stringResource(R.string.settail_hc_shared_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        text = stringResource(R.string.settail_hc_off_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    TextButton(
                        onClick = onOpenPrivacy,
                        modifier = Modifier.padding(top = 4.dp).heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.settail_open_privacy), color = WillowColors.Plum)
                    }
                }
            }
        }

        // ------------------------------------------------------------------ Privacy
        if (section == "PRIVACY_LOCK") item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.settail_privacy_label), color = WillowColors.Plum)
                WillowRow(
                    title = stringResource(R.string.settail_open_privacy),
                    subtitle = stringResource(R.string.settail_privacy_row_sub),
                    onClick = onOpenPrivacy,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Backup
        if (section == "DATA_BACKUP") item(key = "settings_backup_card") {
            val privacy = state.privacy
            WillowCard {
                SectionLabel(text = stringResource(R.string.settail_your_data_label), color = WillowColors.Plum)
                Button(
                    onClick = { exportLauncher.launch(BackupCodec.backupFileName(today)) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settail_save_backup))
                }
                OutlinedButton(
                    onClick = { doSaveEncryptedBackup() },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.backup_enc_save_button))
                }
                OutlinedButton(
                    onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settail_restore_backup))
                }
                Text(
                    text = stringResource(R.string.settail_backup_short),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    text = stringResource(R.string.backup_enc_save_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    text = stringResource(R.string.backup_kdf_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )

                SettingDivider()

                SwitchRow(
                    title = stringResource(R.string.settail_auto_backup_title),
                    subtitle = stringResource(R.string.settail_auto_backup_sub),
                    checked = privacy.autoBackupEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) onEnableBackup() else viewModel.disableAutoBackup()
                    }
                )
                if (privacy.autoBackupEnabled) {
                    Text(
                        text = stringResource(R.string.set_how_often),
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
                                label = pluralStringResource(R.plurals.set_every_days, days, days),
                                selected = privacy.autoBackupIntervalDays == days,
                                onClick = { viewModel.setAutoBackupInterval(days) }
                            )
                        }
                    }
                    Text(
                        text = privacy.autoBackupLastDay?.let {
                            stringResource(R.string.settail_last_auto_backup, DateMath.formatFull(LocalDate.ofEpochDay(it)))
                        } ?: stringResource(R.string.settail_no_auto_backup_yet),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    FilledTonalButton(
                        onClick = { doShareLatestAutoBackup() },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settail_share_latest_backup))
                    }
                    Text(
                        text = stringResource(R.string.settail_backup_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                state.backupError?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        // ------------------------------------------------------------------ Share and export
        if (section == "DATA_BACKUP") item(key = "settings_share_export_card") {
            WillowCard {
                Text(
                    text = stringResource(R.string.settail_share_short),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
                WillowRow(
                    title = stringResource(R.string.settail_share_summary),
                    leading = {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = WillowColors.Plum, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                    },
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.settail_summary_subject))
                            putExtra(Intent.EXTRA_TEXT, viewModel.summaryText())
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(intent, context.getString(R.string.settail_share_summary)))
                        }
                    },
                    modifier = Modifier.padding(top = 6.dp)
                )
                WillowRow(
                    title = stringResource(R.string.settail_logs_csv),
                    leading = {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = WillowColors.Plum, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                    },
                    onClick = { doShareCsv(CsvExport.logsFileName(today), CsvExport.logsCsv(state.logs.values)) }
                )
                WillowRow(
                    title = stringResource(R.string.settail_cycles_csv),
                    leading = {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = WillowColors.Plum, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                    },
                    onClick = { doShareCsv(CsvExport.cyclesFileName(today), CsvExport.cyclesCsv(prediction?.cycles ?: emptyList())) }
                )
                WillowRow(
                    title = stringResource(R.string.settail_clinic_pdf),
                    leading = {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = WillowColors.Plum, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                    },
                    onClick = { doShareClinicPdf() }
                )
                WillowRow(
                    title = stringResource(R.string.settail_import),
                    leading = {
                        Icon(Icons.Rounded.Upload, contentDescription = null, tint = WillowColors.Plum, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                    },
                    onClick = onOpenImport
                )
            }
        }

        // ------------------------------------------------------------------ Custom symptoms and moods
        if (section == "LOGGING" && !showLogGroups) item(key = "settings_custom_entries_card") {
            WillowCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
                WillowRow(
                    title = stringResource(R.string.custom_open_symptoms),
                    subtitle = stringResource(R.string.custom_open_sub),
                    onClick = onOpenCustomSymptoms
                )
                WillowRow(
                    title = stringResource(R.string.custom_open_moods),
                    subtitle = stringResource(R.string.custom_open_sub),
                    onClick = onOpenCustomMoods
                )
            }
        }

        // ------------------------------------------------------------------ Log groups
        if (section == "LOGGING" && !showLogGroups) item(key = "settings_log_groups_row") {
            val privacy = state.privacy
            WillowCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)) {
                WillowRow(
                    title = stringResource(R.string.set_log_groups_row),
                    subtitle = stringResource(
                        R.string.set_log_groups_count,
                        LogGroup.entries.count { it in privacy.logGroups },
                        LogGroup.entries.size
                    ),
                    onClick = onOpenLogGroups
                )
            }
        }
        if (section == "LOGGING" && showLogGroups) item(key = "settings_log_groups_page") {
            val privacy = state.privacy
            WillowCard {
                SectionLabel(text = stringResource(R.string.settail_log_groups_label), color = WillowColors.Plum)
                Text(
                    text = stringResource(R.string.settail_log_groups_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                LogGroup.entries.forEach { group ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.toggleFavouriteLogGroup(group) }) {
                            val favourite = group in privacy.favouriteLogGroups
                            Icon(
                                imageVector = if (favourite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = if (favourite) stringResource(R.string.settail_cd_unfavourite, group.label) else stringResource(R.string.settail_cd_favourite, group.label),
                                tint = if (favourite) WillowColors.Amber else WillowColors.Muted
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.label, style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
                            Text(group.description, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
                            if (group == LogGroup.PERIMENOPAUSE && state.profile.goal != Goal.PERIMENOPAUSE) {
                                Text(
                                    stringResource(R.string.settail_perimenopause_log_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WillowColors.Muted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        WillowSwitch(
                            checked = group in privacy.logGroups,
                            onCheckedChange = { viewModel.setLogGroupVisible(group, it) }
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settail_log_groups_footnote),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        // ------------------------------------------------------------------ About
        if (section == "ABOUT_DIAG") item {
            WillowCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LogoMark(modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settail_app_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink
                        )
                        Text(
                            text = if (BuildConfig.BUILD_NUMBER > 0) {
                                stringResource(R.string.settail_version_build, BuildConfig.VERSION_NAME, BuildConfig.BUILD_NUMBER)
                            } else {
                                stringResource(R.string.settail_version, BuildConfig.VERSION_NAME)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settail_about_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Text(
                    text = stringResource(R.string.settail_license),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Surface(
                    color = WillowColors.AmberSoft,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.settail_important),
                            style = MaterialTheme.typography.titleSmall,
                            color = WillowColors.Ink
                        )
                        Text(
                            text = stringResource(R.string.settail_important_text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settail_no_account_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }


        // ------------------------------------------------------------------ Updates
        if (section == "ABOUT_DIAG") item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.settail_updates_label), color = WillowColors.Plum)
                Text(
                    text = stringResource(R.string.settail_updates_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                OutlinedButton(
                    onClick = { viewModel.checkForUpdates() },
                    enabled = !update.checking && !update.downloading,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
                ) {
                    if (update.checking) {
                        CircularProgressIndicator(
                            color = WillowColors.Plum,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settail_checking_github))
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settail_check_updates))
                    }
                }
                update.info?.let { info ->
                    Text(
                        text = stringResource(R.string.settail_version_available_build, info.versionName, info.buildNumber),
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Text(
                        text = if (BuildConfig.BUILD_NUMBER > 0) {
                            stringResource(R.string.settail_version_installed, BuildConfig.VERSION_NAME, BuildConfig.BUILD_NUMBER)
                        } else {
                            stringResource(R.string.settail_version_plain, BuildConfig.VERSION_NAME)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 2.dp)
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
                                else -> onShowInstallPermission()
                            }
                        },
                        enabled = !update.downloading,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
                    ) {
                        if (update.downloading) {
                            CircularProgressIndicator(
                                color = androidx.compose.ui.graphics.Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settail_downloading))
                        } else {
                            Text(stringResource(if (update.downloadedPath == null) R.string.settail_update else R.string.settail_install_update))
                        }
                    }
                    Text(
                        text = stringResource(R.string.settail_update_note),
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

}
