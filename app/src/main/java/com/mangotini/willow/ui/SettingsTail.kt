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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mangotini.willow.BuildConfig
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
        item {
            WillowCard {
                SectionLabel(text = "Reminders", color = WillowColors.Plum)

                SwitchRow(
                    title = "Daily log reminder",
                    subtitle = "A gentle nudge to log how you feel.",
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
                        if (enabled) doAskNotificationPermission()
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
                        onClick = { doShareCsv(CsvExport.logsFileName(today), CsvExport.logsCsv(state.logs.values)) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Logs CSV", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { doShareCsv(CsvExport.cyclesFileName(today), CsvExport.cyclesCsv(prediction?.cycles ?: emptyList())) },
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
                        onClick = { doShareClinicPdf() },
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
                    onClick = { onShowResetDialog() },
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
                        if (enabled) onEnableLock() else viewModel.disableAppLock()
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
                            onClick = onChangePin,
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
                        if (enabled) onEnableBackup() else viewModel.disableAutoBackup()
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
                        onClick = { doShareLatestAutoBackup() },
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

        // ------------------------------------------------------------------ Log groups
        item {
            val privacy = state.privacy
            WillowCard {
                SectionLabel(text = "Detailed log groups", color = WillowColors.Plum)
                Text(
                    text = "Pick which optional groups show in the detailed log. Favourites show first. The quick log stays short.",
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
                                contentDescription = if (favourite) "Remove favourite: ${group.label}" else "Make favourite: ${group.label}",
                                tint = if (favourite) WillowColors.Amber else WillowColors.Muted
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.label, style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
                            Text(group.description, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
                            if (group == LogGroup.PERIMENOPAUSE && state.profile.goal != Goal.PERIMENOPAUSE) {
                                Text(
                                    "Shows in the log when Perimenopause & menopause mode is on.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WillowColors.Muted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = group in privacy.logGroups,
                            onCheckedChange = { viewModel.setLogGroupVisible(group, it) }
                        )
                    }
                }
                Text(
                    text = "Turning a group off hides it from the log but keeps anything already logged.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Learn
        item {
            WillowCard {
                SectionLabel(text = "Learn", color = WillowColors.Plum)
                Text(
                    text = "Short health articles and a simple rule-based guide. Works offline. Links to NHS, WHO, ACOG and NICE open in your browser only when you tap them.",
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
                        Text("Open Learn")
                    }
                    FilledTonalButton(
                        onClick = onOpenPatterns,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text("Patterns")
                    }
                }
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

}
