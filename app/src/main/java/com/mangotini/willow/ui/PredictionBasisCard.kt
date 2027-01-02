package com.mangotini.willow.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.ForecastWording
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
        SectionLabel(
            text = stringResource(R.string.prediction_basis_label),
            color = WillowColors.Plum,
            modifier = Modifier.semantics { heading() }
        )
        if (prediction.forecastable) {
            // Range first, then the single most likely date, both labelled Estimated.
            Text(
                text = prediction.explanation,
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 4.dp)
            )
            val (badgeColor, badgeText) = when (prediction.certainty) {
                PredictionCertainty.STEADY -> WillowColors.SageSoft to WillowColors.SageText
                PredictionCertainty.VARIABLE -> WillowColors.AmberSoft to WillowColors.AmberText
                PredictionCertainty.IRREGULAR -> WillowColors.AmberSoft to WillowColors.AmberText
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
                text = stringResource(
                    R.string.prediction_basis_ranges,
                    ForecastWording.periodRangeLine(prediction),
                    stringResource(
                        R.string.today_fertile_estimated,
                        DateMath.formatRange(prediction.fertileEarliest, prediction.fertileLatest)
                    )
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = ForecastWording.mostLikelyLine(prediction),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (prediction.isLate) {
                Text(
                    text = stringResource(R.string.prediction_basis_late),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = stringResource(R.string.caution_late_not_diagnosis),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 2.dp)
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
        } else {
            // Honest forecast: no date is shown. Say why and what will help instead.
            Text(
                text = stringResource(R.string.forecast_refused_title),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = ForecastWording.refusalReason(prediction).orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 6.dp)
            )
            ForecastWording.refusalHelp(prediction)?.let { help ->
                Text(
                    text = help,
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        Text(
            text = stringResource(R.string.prediction_basis_footer),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
