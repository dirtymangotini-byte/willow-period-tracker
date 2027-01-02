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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FertilityBand
import com.mangotini.willow.domain.TtcEvidence
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.util.Locale

/**
 * TTC overview: today's qualitative fertility band, the test-plan date, and the evidence lines
 * for temperature, OPK tests, sex days in the estimated fertile window and prenatal vitamins.
 * Evidence never confirms ovulation and the band is never contraception.
 */
@Composable
fun TtcOverviewScreen(
    prediction: CyclePrediction,
    logs: Map<LocalDate, DayLog>,
    onBack: () -> Unit,
    onOpenPartnerShare: () -> Unit = {}
) {
    val today = prediction.today
    val data = TtcEvidence.compute(prediction, logs.values, today)
    val bandText = when (data.fertilityBand) {
        FertilityBand.HIGHER_ESTIMATE -> stringResource(R.string.ttc_band_higher)
        FertilityBand.POSSIBLE -> stringResource(R.string.ttc_band_possible)
        FertilityBand.OUTSIDE_WINDOW -> stringResource(R.string.ttc_band_outside)
    }
    val bandNote = when (data.fertilityBand) {
        FertilityBand.HIGHER_ESTIMATE -> stringResource(R.string.ttc_band_higher_note)
        FertilityBand.POSSIBLE -> stringResource(R.string.ttc_band_possible_note)
        FertilityBand.OUTSIDE_WINDOW -> stringResource(R.string.ttc_band_outside_note)
    }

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
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = WillowColors.Ink
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = stringResource(R.string.ttc_overview_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.ttc_overview_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }

        if (!data.forecastable) {
            item {
                TtcCard(title = stringResource(R.string.ttc_band_label)) {
                    Text(
                        text = stringResource(R.string.ttc_refusal_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink
                    )
                }
            }
        } else {
            item {
                TtcCard(title = stringResource(R.string.ttc_band_label)) {
                    Text(
                        text = bandText,
                        style = MaterialTheme.typography.titleLarge,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = bandNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            item {
                TtcCard(title = stringResource(R.string.ttc_test_plan_label)) {
                    val testText = if (data.testAnchoredToOvulation) {
                        stringResource(
                            R.string.ttc_test_plan_ovulation,
                            DateMath.formatLong(data.testDate),
                            TtcEvidence.TEST_DAYS_AFTER_OVULATION
                        )
                    } else {
                        stringResource(R.string.ttc_test_plan_period, DateMath.formatLong(data.testDate))
                    }
                    Text(
                        text = testText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = stringResource(R.string.ttc_test_plan_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        item {
            TtcCard(title = stringResource(R.string.ttc_bbt_label)) {
                if (data.bbtReadings >= TtcEvidence.MIN_BBT_READINGS && data.bbtPoints.isNotEmpty()) {
                    BbtChart(
                        points = data.bbtPoints,
                        shift = data.bbtShift
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                val shift = data.bbtShift
                when {
                    data.bbtReadings < TtcEvidence.MIN_BBT_READINGS -> Text(
                        text = stringResource(
                            R.string.ttc_bbt_need_more,
                            data.bbtReadings,
                            TtcEvidence.MIN_BBT_READINGS
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink
                    )
                    shift != null -> {
                        Text(
                            text = stringResource(
                                R.string.ttc_bbt_shift,
                                DateMath.formatLong(shift.start),
                                String.format(Locale.US, "%.1f", shift.elevatedMeanC - shift.baselineC)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Ink
                        )
                        val medianLuteal = data.medianLutealDays
                        if (medianLuteal != null) {
                            val anchor = shift.start.minusDays(1).plusDays(medianLuteal.toLong())
                            Text(
                                text = stringResource(
                                    R.string.ttc_bbt_anchor,
                                    medianLuteal,
                                    data.lutealBasis,
                                    DateMath.formatLong(anchor)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                    else -> Text(
                        text = stringResource(R.string.ttc_bbt_no_shift, data.bbtReadings),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink
                    )
                }
            }
        }

        item {
            TtcCard(title = stringResource(R.string.ttc_opk_label)) {
                val positive = data.latestPositiveOpk
                if (positive != null) {
                    Text(
                        text = stringResource(R.string.ttc_opk_positive, DateMath.formatLong(positive)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink
                    )
                } else {
                    Text(
                        text = stringResource(R.string.ttc_opk_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink
                    )
                }
                Text(
                    text = stringResource(
                        R.string.ttc_opk_counts,
                        data.positiveOpkCount,
                        data.negativeOpkCount
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        item {
            TtcCard(title = stringResource(R.string.ttc_sex_label)) {
                val sexDays = data.sexDaysInFertileWindow
                val text = if (sexDays.isEmpty()) {
                    stringResource(R.string.ttc_sex_none)
                } else {
                    stringResource(
                        R.string.ttc_sex_days,
                        sexDays.size,
                        DateMath.formatRange(sexDays.first(), sexDays.last())
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink
                )
                if (sexDays.size > 2) {
                    Text(
                        text = sexDays.joinToString(", ") { DateMath.formatLong(it) },
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        item {
            TtcCard(title = stringResource(R.string.ttc_vitamin_label)) {
                Text(
                    text = stringResource(R.string.ttc_vitamin_days, data.vitaminDaysLast14),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink
                )
                Text(
                    text = stringResource(R.string.ttc_vitamin_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        item {
            Button(onClick = onOpenPartnerShare, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.partner_share_title))
            }
        }

        item {
            Text(
                text = stringResource(R.string.ttc_evidence_note),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun BbtChart(
    points: List<Pair<java.time.LocalDate, Double>>,
    shift: com.mangotini.willow.domain.BbtShift?
) {
    val sorted = points.sortedBy { it.first }
    if (sorted.isEmpty()) return
    val values = sorted.map { it.second }
    val minV = (values.minOrNull() ?: 0.0) - 0.1
    val maxV = (values.maxOrNull() ?: 1.0) + 0.1
    val span = (maxV - minV).takeIf { it > 0.01 } ?: 1.0
    val baseline = shift?.baselineC
    val threshold = baseline?.let { it + TtcEvidence.SHIFT_RISE_C }
    val shiftedDates = shift?.let { setOf(it.start, it.start.plusDays(1), it.end) } ?: emptySet()
    val description = buildString {
        append("BBT chart, ${sorted.size} readings. ")
        if (baseline != null) append("Baseline mean %.2f C. Threshold %.2f C. ".format(baseline, threshold))
        if (shift != null) append("Shift from ${shift.start} to ${shift.end}.")
        else append("No shift detected.")
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .semantics { contentDescription = description }
    ) {
        val w = size.width
        val h = size.height
        val n = sorted.size
        val stepX = if (n > 1) w / (n - 1) else w
        // bars as circles
        sorted.forEachIndexed { i, (date, value) ->
            val x = if (n > 1) i * stepX else w / 2f
            val y = h - ((value - minV) / span * h).toFloat()
            val color = if (date in shiftedDates) Color(0xFF6B4C9A) else Color(0xFFB85C7A)
            drawCircle(color = color, radius = 4f, center = Offset(x, y))
            if (i > 0) {
                val prev = sorted[i - 1]
                val prevX = (i - 1) * stepX
                val prevY = h - ((prev.second - minV) / span * h).toFloat()
                drawLine(color = Color(0xFFB85C7A).copy(alpha = 0.4f), start = Offset(prevX, prevY), end = Offset(x, y), strokeWidth = 2f)
            }
        }
        // baseline line
        if (baseline != null) {
            val yb = h - ((baseline - minV) / span * h).toFloat()
            drawLine(color = Color(0xFF7A7A7A), start = Offset(0f, yb), end = Offset(w, yb), strokeWidth = 2f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
            val yt = h - ((threshold!! - minV) / span * h).toFloat()
            drawLine(color = Color(0xFF7A7A7A), start = Offset(0f, yt), end = Offset(w, yt), strokeWidth = 2f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
        }
    }
    // text summary
    if (baseline != null) {
        Text(
            text = stringResource(R.string.ttc_bbt_chart_summary, String.format(java.util.Locale.US, "%.2f", baseline), String.format(java.util.Locale.US, "%.2f", threshold)),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun TtcCard(title: String, content: @Composable () -> Unit) {
    WillowCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(text = title, color = WillowColors.Plum)
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}
