package com.mangotini.willow.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
        SectionLabel(text = "Cycle lengths", color = WillowColors.Plum)
        if (prediction.usingHistory) {
            Text(
                text = "Using your history: ${prediction.effectiveCycleLength} day cycle, " +
                    "${prediction.effectivePeriodLength} day period",
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = "Learned from your last complete logged periods. Gaps that look like missed logs are ignored.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 4.dp)
            )
            TextButton(
                onClick = { onSetLearnFromHistory(false) },
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text("Use my settings instead", color = WillowColors.Plum)
            }
        } else {
            Text(
                text = "Using your settings: ${prediction.effectiveCycleLength} day cycle, " +
                    "${prediction.effectivePeriodLength} day period",
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (learnedCycle != null && learnedPeriod != null) {
                Text(
                    text = "Your logs average a $learnedCycle day cycle and a $learnedPeriod day period.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                TextButton(
                    onClick = { onSetLearnFromHistory(true) },
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text("Use my history", color = WillowColors.Plum)
                }
            } else {
                Text(
                    text = "After 2 complete logged cycles, Willow will learn your cycle and period lengths here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
