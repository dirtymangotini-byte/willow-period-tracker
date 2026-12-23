package com.mangotini.willow.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors

/**
 * Shows whether predictions use the learned history averages or the manual settings, with a
 * one-tap switch between the two. Shown on Today and Cycles.
 */
@Composable
fun CycleLengthSourceCard(
    prediction: CyclePrediction,
    onSetLearnFromHistory: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val insights = prediction.insights
    val learnedCycle = insights.averageCycleLength
    val learnedPeriod = insights.averagePeriodLength
    WillowCard(modifier = modifier) {
        SectionLabel(
            text = stringResource(R.string.cycle_lengths_label),
            color = WillowColors.Plum,
            modifier = Modifier.semantics { heading() }
        )
        if (prediction.usingHistory) {
            Text(
                text = stringResource(
                    R.string.cycle_source_history,
                    prediction.effectiveCycleLength,
                    prediction.effectivePeriodLength
                ),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = stringResource(R.string.cycle_source_history_note),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 4.dp)
            )
            TextButton(
                onClick = { onSetLearnFromHistory(false) },
                modifier = Modifier.padding(top = 2.dp).height(48.dp)
            ) {
                Text(stringResource(R.string.cycle_source_use_settings), color = WillowColors.Plum)
            }
        } else {
            Text(
                text = stringResource(
                    R.string.cycle_source_settings,
                    prediction.effectiveCycleLength,
                    prediction.effectivePeriodLength
                ),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (learnedCycle != null && learnedPeriod != null) {
                Text(
                    text = stringResource(R.string.cycle_source_logs_average, learnedCycle, learnedPeriod),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                TextButton(
                    onClick = { onSetLearnFromHistory(true) },
                    modifier = Modifier.padding(top = 2.dp).height(48.dp)
                ) {
                    Text(stringResource(R.string.cycle_source_use_history), color = WillowColors.Plum)
                }
            } else {
                Text(
                    text = stringResource(R.string.cycle_source_needs_two),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
