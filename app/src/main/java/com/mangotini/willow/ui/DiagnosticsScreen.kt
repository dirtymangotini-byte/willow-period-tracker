package com.mangotini.willow.ui

import android.content.Intent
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.R
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.domain.HelpContent
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors

/**
 * Diagnostics for the user: app version, Android version, database version and row counts,
 * Health Connect state, reminder state and a short recent error log kept on this phone only.
 * The text can be shared. Start fresh wipes local data after a typed confirmation.
 */
@Composable
fun DiagnosticsScreen(
    state: WillowUiState,
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val shareSubject = stringResource(R.string.diagui_subject)
    val shareChooserTitle = stringResource(R.string.diagnostics_share)
    // Recompute when the visible state changes or when the screen is opened again.
    var refreshKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { refreshKey++ }
    val text = remember(
        refreshKey, state.logs.size, state.reminders, state.healthConnect, state.privacy.simpleMode,
        state.privacy.lockEnabled, state.privacy.autoBackupEnabled
    ) { viewModel.diagnosticsText() }
    var showFreshDialog by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.width(48.dp).height(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = WillowColors.Ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = stringResource(R.string.diagnostics_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.diagnostics_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }
        item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.diagnostics_report_label), color = WillowColors.Plum)
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
        item {
            Column {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, shareChooserTitle)) }
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(stringResource(R.string.diagnostics_share))
                }
                TextButton(
                    onClick = {
                        viewModel.clearErrorLog()
                        refreshKey++
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(stringResource(R.string.diag_clear_errors), color = WillowColors.Plum)
                }
            }
        }
        item {
            WillowCard(containerColor = WillowColors.SageSoft) {
                SectionLabel(text = stringResource(R.string.help_storage_label), color = WillowColors.Sage)
                Text(
                    text = HelpContent.STORAGE_STATEMENT,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.start_fresh_label), color = WillowColors.Muted)
                Text(
                    text = stringResource(R.string.start_fresh_explainer),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                TextButton(
                    onClick = {
                        typed = ""
                        showFreshDialog = true
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(stringResource(R.string.start_fresh_button), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showFreshDialog) {
        AlertDialog(
            onDismissRequest = { showFreshDialog = false },
            title = { Text(stringResource(R.string.start_fresh_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.start_fresh_dialog_text, HelpContent.START_FRESH_WORD))
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        label = { Text(HelpContent.START_FRESH_WORD) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFreshDialog = false
                        viewModel.startFresh()
                        onBack()
                    },
                    enabled = typed.trim() == HelpContent.START_FRESH_WORD
                ) {
                    Text(stringResource(R.string.start_fresh_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFreshDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}
