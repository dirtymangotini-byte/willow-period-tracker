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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.mangotini.willow.ui.components.WillowSwitch
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.LogoMark
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate

/**
 * Second half of the Settings list: reminders, Health Connect, data tools, app lock, encrypted
 * backup, detailed log groups, Learn, privacy, updates and about. Kept in its own file so the
 * settings screen stays easy to read.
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
    doAskNotificationPermission: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenLearn: () -> Unit,
    onOpenPatterns: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onShowTimeDialog: () -> Unit,
    onShowHealthRationale: () -> Unit,
    onShowHealthDialog: () -> Unit,
    onShowResetDialog: () -> Unit,
    onShowBackupDialog: () -> Unit,
    onShowInstallPermission: () -> Unit,
    onEnableLock: () -> Unit,
    onChangePin: () -> Unit,
    onEnableBackup: () -> Unit
) {
        // ------------------------------------------------------------------ Reminders
        if (section == "REMINDERS") item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.settings_reminders_label), color = WillowColors.Plum)

                SwitchRow(
                    title = stringResource(R.string.settail_daily_log_title),
                    subtitle = stringResource(R.string.settail_daily_log_sub),
                    checked = reminders.dailyLogEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setDailyLogEnabled(enabled)
                        if (enabled) doAskNotificationPermission()
                    }
                )
                if (reminders.dailyLogEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(WillowColors.Sand)
                            .clickable { onShowTimeDialog() }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settail_remind_me_at),
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted
                            )
                            Text(
                                text = DateMath.formatTime(reminders.dailyLogMinutes),
                                style = MaterialTheme.typography.titleMedium,
                                color = WillowColors.Ink
                            )
                        }
                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.settail_cd_change_time), tint = WillowColors.Plum)
                    }
                }

                SettingDivider()

                SwitchRow(
                    title = stringResource(R.string.settail_period_soon_title),
                    subtitle = stringResource(R.string.settail_period_soon_sub),
                    checked = reminders.periodEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setPeriodReminderEnabled(enabled)
                        if (enabled) doAskNotificationPermission()
                    }
                )
                if (reminders.periodEnabled) {
                    SettingStepper(
                        title = stringResource(R.string.settail_days_before),
                        subtitle = stringResource(R.string.settail_days_before_sub),
                        value = pluralStringResource(R.plurals.settail_days_count, reminders.periodDaysBefore, reminders.periodDaysBefore),
                        onDecrease = { viewModel.setPeriodReminderDays(reminders.periodDaysBefore - 1) },
                        onIncrease = { viewModel.setPeriodReminderDays(reminders.periodDaysBefore + 1) },
                        canDecrease = reminders.periodDaysBefore > 1,
                        canIncrease = reminders.periodDaysBefore < 7,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                SettingDivider()

                Text(
                    text = stringResource(R.string.settail_notification_detail),
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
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
                            text = stringResource(R.string.settail_hc_permission_needed),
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
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(44.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settail_hc_sync_now))
                    }
                }
                Text(
                    text = stringResource(R.string.settail_hc_shared_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(
                    text = stringResource(R.string.settail_hc_off_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Data
        if (section == "DATA_BACKUP") item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.settail_your_data_label), color = WillowColors.Plum)
                Text(
                    text = stringResource(R.string.settail_your_data_text),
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
                                putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.settail_summary_subject))
                                putExtra(Intent.EXTRA_TEXT, viewModel.summaryText())
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(intent, context.getString(R.string.settail_share_summary)))
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settail_share_summary), maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { exportLauncher.launch(BackupCodec.backupFileName(today)) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settail_save_backup), maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { doShareCsv(CsvExport.logsFileName(today), CsvExport.logsCsv(state.logs.values)) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settail_logs_csv), maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { doShareCsv(CsvExport.cyclesFileName(today), CsvExport.cyclesCsv(prediction?.cycles ?: emptyList())) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settail_cycles_csv), maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(46.dp)
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settail_restore_backup))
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
                        Text(stringResource(R.string.settail_import), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { doShareClinicPdf() },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text(stringResource(R.string.settail_clinic_pdf), maxLines = 1)
                    }
                }
                Text(
                    text = stringResource(R.string.settail_data_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
                TextButton(
                    onClick = { onShowResetDialog() },
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(stringResource(R.string.settail_erase_all), color = MaterialTheme.colorScheme.error)
                }
            }
        }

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
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text(stringResource(R.string.settail_lock_now))
                        }
                        FilledTonalButton(
                            onClick = onChangePin,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(44.dp)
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

        // ------------------------------------------------------------------ Encrypted backup
        if (section == "DATA_BACKUP") item {
            val privacy = state.privacy
            WillowCard {
                SectionLabel(text = stringResource(R.string.settail_encrypted_backup_label), color = WillowColors.Plum)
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
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(44.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settail_share_latest_backup))
                    }
                }
                state.backupError?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.settail_backup_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Log groups
        if (section == "LOGGING") item {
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

        // ------------------------------------------------------------------ Learn
        if (section == "ABOUT_DIAG") item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.settail_learn_label), color = WillowColors.Plum)
                Text(
                    text = stringResource(R.string.settail_learn_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenLearn,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text(stringResource(R.string.settail_open_learn))
                    }
                    FilledTonalButton(
                        onClick = onOpenPatterns,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text(stringResource(R.string.settail_patterns))
                    }
                }
            }
        }

        // ------------------------------------------------------------------ Privacy
        if (section == "PRIVACY_LOCK") item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.settail_privacy_label), color = WillowColors.Plum)
                Text(
                    text = stringResource(R.string.settail_privacy_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Button(
                    onClick = onOpenPrivacy,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(44.dp)
                ) {
                    Text(stringResource(R.string.settail_open_privacy))
                }
            }
        }

        // ------------------------------------------------------------------ Updates
        if (section == "ABOUT_DIAG") item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.settail_updates_label), color = WillowColors.Plum)
                Text(
                    text = if (BuildConfig.BUILD_NUMBER > 0) {
                        stringResource(R.string.settail_version_build, BuildConfig.VERSION_NAME, BuildConfig.BUILD_NUMBER)
                    } else {
                        stringResource(R.string.settail_version, BuildConfig.VERSION_NAME)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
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
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(44.dp)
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
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(44.dp)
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
                            text = stringResource(R.string.settail_version_plain, BuildConfig.VERSION_NAME),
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

}
