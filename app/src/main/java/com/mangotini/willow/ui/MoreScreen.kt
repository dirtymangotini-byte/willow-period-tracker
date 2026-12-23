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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.ui.theme.WillowColors

/** Simple-mode hub: every extra screen sits behind this one button. Touch targets are 48dp or more. */
@Composable
fun MoreScreen(
    onBack: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenCycles: () -> Unit,
    onOpenPatterns: () -> Unit,
    onOpenLearn: () -> Unit,
    onOpenClinician: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.width(48.dp).height(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = WillowColors.Ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = stringResource(R.string.more_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.more_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }
        item { MoreButton(stringResource(R.string.more_calendar_title), stringResource(R.string.more_calendar_sub), onOpenCalendar) }
        item { MoreButton(stringResource(R.string.more_cycles_title), stringResource(R.string.more_cycles_sub), onOpenCycles) }
        item { MoreButton(stringResource(R.string.more_patterns_title), stringResource(R.string.more_patterns_sub), onOpenPatterns) }
        item { MoreButton(stringResource(R.string.patterns_clinician_button), stringResource(R.string.more_clinician_sub), onOpenClinician) }
        item { MoreButton(stringResource(R.string.more_learn_title), stringResource(R.string.more_learn_sub), onOpenLearn) }
        item { MoreButton(stringResource(R.string.help_title), stringResource(R.string.more_help_sub), onOpenHelp) }
        item { MoreButton(stringResource(R.string.diagnostics_title), stringResource(R.string.more_diagnostics_sub), onOpenDiagnostics) }
    }
}

@Composable
private fun MoreButton(title: String, subtitle: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        modifier = Modifier.fillMaxWidth().height(64.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.PlumSoft
            )
        }
    }
}
