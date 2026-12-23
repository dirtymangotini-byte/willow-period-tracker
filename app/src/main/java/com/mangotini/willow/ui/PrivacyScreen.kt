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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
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
    onOpenUpdates: () -> Unit = {},
    blockScreenshots: Boolean = true,
    onBlockScreenshotsChange: (Boolean) -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = WillowColors.Ink
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = stringResource(R.string.privacy_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = stringResource(R.string.privacy_subtitle),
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
                        text = stringResource(R.string.privacy_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink
                    )
                }
            }
        }

        item {
            WillowCard {
                SwitchRow(
                    title = stringResource(R.string.privacy_block_screenshots),
                    subtitle = stringResource(R.string.privacy_block_screenshots_sub),
                    checked = blockScreenshots,
                    onCheckedChange = onBlockScreenshotsChange
                )
                Text(
                    text = stringResource(R.string.privacy_bullet, stringResource(R.string.privacy_block_screenshots_limit)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        item {
            PrivacyCard(
                heading = stringResource(R.string.privacy_db_heading),
                lines = listOf(
                    stringResource(R.string.privacy_db_line),
                    stringResource(R.string.privacy_db_limit)
                )
            )
        }

        item {
            PrivacyCard(
                heading = stringResource(R.string.privacy_card_phone_heading),
                lines = listOf(
                    stringResource(R.string.privacy_card_phone_line1),
                    stringResource(R.string.privacy_card_phone_line2),
                    stringResource(R.string.privacy_card_phone_line3),
                    stringResource(R.string.privacy_card_phone_line4),
                    stringResource(R.string.privacy_card_phone_line5)
                )
            )
        }

        item {
            PrivacyCard(
                heading = stringResource(R.string.privacy_card_internet_heading),
                lines = listOf(
                    stringResource(R.string.privacy_card_internet_line1),
                    stringResource(R.string.privacy_card_internet_line2),
                    stringResource(R.string.privacy_card_internet_line3),
                    stringResource(R.string.privacy_card_internet_line4)
                ),
                actionLabel = stringResource(R.string.privacy_open_updates),
                onAction = onOpenUpdates
            )
        }

        item {
            PrivacyCard(
                heading = stringResource(R.string.privacy_card_hc_heading),
                lines = listOf(
                    stringResource(R.string.privacy_card_hc_line1),
                    stringResource(R.string.privacy_card_hc_line2),
                    stringResource(R.string.privacy_card_hc_line3),
                    stringResource(R.string.privacy_card_hc_line4),
                    stringResource(R.string.privacy_card_hc_line5),
                    stringResource(R.string.privacy_card_hc_line6)
                )
            )
        }

        item {
            PrivacyCard(
                heading = stringResource(R.string.privacy_card_notif_heading),
                lines = listOf(
                    stringResource(R.string.privacy_card_notif_line1),
                    stringResource(R.string.privacy_card_notif_line2),
                    stringResource(R.string.privacy_card_notif_line3)
                )
            )
        }

        item {
            PrivacyCard(
                heading = stringResource(R.string.privacy_card_lock_heading),
                lines = listOf(
                    stringResource(R.string.privacy_card_lock_line1),
                    stringResource(R.string.privacy_card_lock_line2),
                    stringResource(R.string.privacy_card_lock_line3)
                )
            )
        }

        item {
            PrivacyCard(
                heading = stringResource(R.string.privacy_card_backup_heading),
                lines = listOf(
                    stringResource(R.string.privacy_card_backup_line1),
                    stringResource(R.string.privacy_card_backup_line2),
                    stringResource(R.string.privacy_card_backup_line3),
                    stringResource(R.string.privacy_card_backup_line4)
                )
            )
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
                text = stringResource(R.string.privacy_bullet, line),
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, modifier = Modifier.padding(top = 6.dp).heightIn(min = 48.dp)) {
                Text(actionLabel, color = WillowColors.Plum)
            }
        }
    }
}
