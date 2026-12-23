package com.mangotini.willow.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.PredictionCertainty
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors

/**
 * Explains a prediction in plain English: where the numbers come from, how sure Willow is,
 * the range around the estimate, and a clear note when the history is too irregular.
 * Shown on Today and Cycles.
 */
@Composable
fun PredictionBasisCard(prediction: CyclePrediction, modifier: Modifier = Modifier) {
    WillowCard(modifier = modifier) {
        SectionLabel(text = "How this is predicted", color = WillowColors.Plum)
        Text(
            text = prediction.explanation,
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 4.dp)
        )
        val (badgeColor, badgeText) = when (prediction.certainty) {
            PredictionCertainty.STEADY -> WillowColors.SageSoft to WillowColors.Sage
            PredictionCertainty.VARIABLE -> WillowColors.AmberSoft to WillowColors.Amber
            PredictionCertainty.IRREGULAR -> WillowColors.AmberSoft to WillowColors.Amber
            PredictionCertainty.SETTINGS -> WillowColors.Sand to WillowColors.Plum
        }
        Surface(
            color = badgeColor,
            shape = CircleShape,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text(
                text = prediction.certainty.label,
                style = MaterialTheme.typography.labelMedium,
                color = badgeText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        Text(
            text = "Next period estimate: ${DateMath.formatRange(prediction.nextPeriodEarliest, prediction.nextPeriodLatest)}. " +
                "Fertile window estimate: ${DateMath.formatRange(prediction.fertileEarliest, prediction.fertileLatest)}.",
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (prediction.isLate) {
            Text(
                text = "Today is past the middle estimate. That is common when cycles vary. A new period starts when you log it.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        prediction.irregularNote?.let { note ->
            Surface(
                color = WillowColors.AmberSoft,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            ) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
        Text(
            text = "These dates are estimates, not facts. Willow is not contraception.",
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
