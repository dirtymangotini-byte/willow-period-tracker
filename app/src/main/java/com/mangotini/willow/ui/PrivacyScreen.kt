package com.mangotini.willow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mangotini.willow.ui.components.LogoMark
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors

/**
 * Plain-language privacy screen. Says what stays on the phone, the one thing that uses the
 * internet (the update check), and what Health Connect shares when it is turned on.
 */
@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    onOpenUpdates: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = WillowColors.Ink
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "Privacy",
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = "What stays on your phone, and the one thing that uses the internet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }

        item {
            Surface(color = WillowColors.SageSoft, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    LogoMark(modifier = Modifier.width(36.dp).height(36.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Willow has no account, no ads, no tracking and no analytics. Your logs are stored only in this app on this phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink
                    )
                }
            }
        }

        item {
            PrivacyCard(
                heading = "What stays on the phone",
                lines = listOf(
                    "Every daily log: flow, symptoms, moods, discharge, sex, water, temperature, weight, ovulation tests and notes.",
                    "Your cycle settings, reminders, app-lock PIN hash and backup settings.",
                    "Your cycle history and predictions, which are worked out on the phone.",
                    "A short recent error log kept on this phone only. It holds version and error lines and no cycle details.",
                    "Nothing here is uploaded, sold or shared. There is no server for Willow."
                )
            )
        }

        item {
            PrivacyCard(
                heading = "The only thing that uses the internet",
                lines = listOf(
                    "The update check. Willow asks GitHub Releases for the latest Willow version once a day when the app opens, and when you tap Check for updates.",
                    "It sends nothing about you or your cycle. GitHub sees a normal app request, like a web page visit.",
                    "If you tap Update, Willow downloads the new APK from GitHub. Nothing is installed unless you tap Install update.",
                    "No other feature uses the internet. Logging, predictions, reminders, backups, imports, the clinic PDF and Health Connect all work with no network."
                ),
                actionLabel = "Open app updates",
                onAction = onOpenUpdates
            )
        }

        item {
            PrivacyCard(
                heading = "Health Connect (off by default)",
                lines = listOf(
                    "When you turn Health Connect on and allow it, Willow reads and writes only these types in Health Connect on this phone: period flow and period days, spotting, discharge, ovulation tests, sex, basal body temperature (both temperature readings of the day), weight, water, sleep and exercise sessions.",
                    "In: period flow and periods, spotting, discharge, ovulation tests, sex, temperature, weight, water, sleep and exercise sessions that other apps saved in Health Connect.",
                    "Out: the same types from your Willow logs. Each day and type is replaced, not added twice, so a re-sync never makes duplicates.",
                    "Symptoms, moods and notes stay in Willow only.",
                    "Health Connect is a health store on this phone, not a server. Willow sends nothing to the internet through it.",
                    "Turn the switch off in Settings to stop sharing and remove Willow's access in Health Connect."
                )
            )
        }

        item {
            PrivacyCard(
                heading = "Notifications",
                lines = listOf(
                    "Reminders show no cycle details on the lock screen by default. They say only that there is a Willow reminder.",
                    "You can change what shows in Settings → Reminders → Notification detail.",
                    "Reminders are local notifications from this phone. No push server is involved."
                )
            )
        }

        item {
            PrivacyCard(
                heading = "App lock",
                lines = listOf(
                    "The app lock is optional. When it is on, Willow asks for a PIN, or your fingerprint or face if you turn that on.",
                    "Willow saves only a salted hash of the PIN, never the PIN itself. Fingerprint and face checks are done by Android.",
                    "If you forget the PIN, Willow cannot recover it. You can erase the app data in Android settings to start over."
                )
            )
        }

        item {
            PrivacyCard(
                heading = "Backups and exports",
                lines = listOf(
                    "A plain JSON backup or CSV file is only created when you tap the button. It goes only where you send it through the share sheet.",
                    "An encrypted backup is locked with your passphrase. Willow keeps the passphrase sealed on this phone so the scheduled backup can run. If you lose the passphrase, the backup cannot be opened.",
                    "The clinic summary PDF is made on the phone and is only shared when you tap the share button.",
                    "Imports from other trackers are pasted or opened by you and are read on the phone. Nothing is uploaded."
                )
            )
        }

        item {
            WillowCard {
                SectionLabel(text = "Updates in one line", color = WillowColors.Plum)
                Text(
                    text = "The internet is used only to check GitHub Releases for a new Willow version and to download the update when you ask.",
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Button(
                    onClick = onOpenUpdates,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(44.dp)
                ) {
                    Text("Open app updates")
                }
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                ) {
                    Text("Back to settings", color = WillowColors.Plum)
                }
            }
        }
    }
}

@Composable
private fun PrivacyCard(
    heading: String,
    lines: List<String>,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    WillowCard {
        SectionLabel(text = heading, color = WillowColors.Plum)
        lines.forEach { line ->
            Text(
                text = "• $line",
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, modifier = Modifier.padding(top = 6.dp)) {
                Text(actionLabel, color = WillowColors.Plum)
            }
        }
    }
}
