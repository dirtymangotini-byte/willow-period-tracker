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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.width(48.dp).height(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WillowColors.Ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "More",
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Every extra screen in one place.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }
        item { MoreButton("Calendar", "See your month and tap any day to log.", onOpenCalendar) }
        item { MoreButton("Cycles", "Cycle history, averages and past periods.", onOpenCycles) }
        item { MoreButton("Patterns", "Trend charts and cycle insights.", onOpenPatterns) }
        item { MoreButton("Clinician summary", "A timeline for your GP. Share as text or PDF.", onOpenClinician) }
        item { MoreButton("Learn", "Offline health articles and the guide.", onOpenLearn) }
        item { MoreButton("Help", "Answers to common questions.", onOpenHelp) }
        item { MoreButton("Diagnostics", "App facts and a short error log.", onOpenDiagnostics) }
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
