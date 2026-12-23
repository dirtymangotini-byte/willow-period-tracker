package com.mangotini.willow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.domain.CycleInsightEngine
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.TrendCount
import com.mangotini.willow.domain.TrendPoint
import com.mangotini.willow.domain.Trends
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.util.Locale

/**
 * Simple offline trend charts for the newer optional log fields: sleep, exercise, pain severity,
 * cravings, skin, digestion, libido and perimenopause signs. Nothing here uses the network.
 */
@Composable
fun PatternsScreen(
    logs: List<DayLog>,
    prediction: CyclePrediction,
    onBack: () -> Unit,
    onOpenClinicianSummary: () -> Unit = {}
) {
    val insightCards = remember(logs, prediction) { CycleInsightEngine.build(prediction, logs) }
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
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WillowColors.Ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        "Patterns",
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        "Trends from the days you log. Made on this phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }

        if (!Trends.hasData(logs)) {
            item {
                WillowCard {
                    Text(
                        text = "No trend data yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = "Open a day's log and tap Add more details. Log sleep, exercise, pain, cravings or other fields, and simple charts appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        // ------------------------------------------------------------------ Cycle insight cards
        item {
            OutlinedButton(
                onClick = onOpenClinicianSummary,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(stringResource(R.string.patterns_clinician_button))
            }
        }
        item {
            Text(
                text = "Cycle insights",
                style = MaterialTheme.typography.titleLarge,
                color = WillowColors.Ink,
                modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() }
            )
            Text(
                text = "Plain-English cards from your logged cycles. Each card says how many cycles it is based on.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
        items(insightCards, key = { it.id }) { card ->
            InsightCardItem(card = card)
        }

        // ------------------------------------------------------------------ Cycle variation
        item {
            val insights = prediction.insights
            WillowCard {
                SectionLabel(text = "Cycle variation", color = WillowColors.Plum)
                Text(
                    text = when {
                        insights.variationDays != null -> "Your recent cycles vary by ${insights.variationDays} ${if (insights.variationDays == 1) "day" else "days"}."
                        else -> "Log two complete cycles to see your variation."
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
                predictionsTip(prediction)?.let { tip ->
                    Text(
                        text = tip,
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // ------------------------------------------------------------------ Sleep
        val sleepPoints = Trends.sleepPoints(logs)
        item {
            WillowCard {
                SectionLabel(text = "Sleep hours", color = WillowColors.Plum)
                Text(
                    text = Trends.averageSleep(logs)?.let { "Average ${formatOne(it)} hours on logged days" } ?: "No sleep logged yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
                if (sleepPoints.isNotEmpty()) {
                    BarChart(points = sleepPoints, maxValue = 12f, color = WillowColors.Plum, valueLabel = { formatOne(it.toDouble()) })
                } else {
                    Text(
                        "Add sleep hours in the detailed log to see this chart.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        // ------------------------------------------------------------------ Exercise
        val exercisePoints = Trends.exercisePoints(logs)
        item {
            WillowCard {
                SectionLabel(text = "Exercise minutes", color = WillowColors.Plum)
                Text(
                    text = Trends.averageExercise(logs)?.let { "Average $it minutes on logged days" } ?: "No exercise logged yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
                if (exercisePoints.isNotEmpty()) {
                    BarChart(points = exercisePoints, maxValue = 120f, color = WillowColors.Sage, valueLabel = { it.toInt().toString() })
                } else {
                    Text(
                        "Log exercise in the detailed log to see this chart.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        // ------------------------------------------------------------------ Pain severity
        val headache = Trends.severityCounts(logs) { it.headache }
        val backPain = Trends.severityCounts(logs) { it.backPain }
        val tenderness = Trends.severityCounts(logs) { it.breastTenderness }
        item {
            WillowCard {
                SectionLabel(text = "Pain and tenderness", color = WillowColors.Plum)
                Text(
                    text = "Days logged by severity",
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
                SeverityBlock("Headache", headache, Trends.severityDays(logs) { it.headache })
                SeverityBlock("Back pain", backPain, Trends.severityDays(logs) { it.backPain })
                SeverityBlock("Breast tenderness", tenderness, Trends.severityDays(logs) { it.breastTenderness })
            }
        }

        // ------------------------------------------------------------------ Cravings and appetite
        val cravings = Trends.countOptions(logs) { it.cravings }
        val appetite = Trends.countOptions(logs) { it.appetite }
        item {
            WillowCard {
                SectionLabel(text = "Cravings and appetite", color = WillowColors.Plum)
                CountBlock(title = "Cravings", items = cravings, emptyText = "No cravings logged yet.")
                CountBlock(title = "Appetite", items = appetite, emptyText = "No appetite logged yet.", modifier = Modifier.padding(top = 12.dp))
            }
        }

        // ------------------------------------------------------------------ Body
        val skin = Trends.countOptions(logs) { it.skin }
        val digestion = Trends.countOptions(logs) { it.digestion }
        val libido = Trends.countOptions(logs) { it.libido }
        item {
            WillowCard {
                SectionLabel(text = "Skin, digestion and libido", color = WillowColors.Plum)
                CountBlock(title = "Skin", items = skin, emptyText = "No skin notes logged yet.")
                CountBlock(title = "Digestion", items = digestion, emptyText = "No digestion notes logged yet.", modifier = Modifier.padding(top = 12.dp))
                CountBlock(title = "Libido", items = libido, emptyText = "No libido logged yet.", modifier = Modifier.padding(top = 12.dp))
            }
        }

        // ------------------------------------------------------------------ Perimenopause signs
        val signs = Trends.menopauseSignCounts(logs)
        item {
            WillowCard {
                SectionLabel(text = "Perimenopause signs", color = WillowColors.Plum)
                CountBlock(title = "Days each sign was logged", items = signs, emptyText = "No perimenopause signs logged yet.")
            }
        }

        item {
            Text(
                text = "These charts show what you logged. They are not a diagnosis and not medical advice.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

private fun predictionsTip(prediction: CyclePrediction): String? {
    prediction.irregularNote?.let { return it }
    return when {
        prediction.certainty.label.isNotBlank() -> "Prediction confidence: ${prediction.certainty.label.lowercase()}."
        else -> null
    }
}

private fun formatOne(value: Double): String = String.format(Locale.UK, "%.1f", value)

@Composable
private fun BarChart(
    points: List<TrendPoint>,
    maxValue: Float,
    color: Color,
    valueLabel: (Float) -> String
) {
    val shown = points.takeLast(14)
    val top = maxOf(maxValue, shown.maxOfOrNull { it.value } ?: 1f)
    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(110.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            shown.forEach { point ->
                val fraction = (point.value / top).coerceIn(0.04f, 1f)
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = valueLabel(point.value),
                        style = MaterialTheme.typography.labelSmall,
                        color = WillowColors.Ink,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .fillMaxHeight(fraction * 0.78f)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(color)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = DateMath.formatDayMonth(shown.first().date),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted
            )
            Text(
                text = DateMath.formatDayMonth(shown.last().date),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted
            )
        }
        if (points.size > shown.size) {
            Text(
                text = "Showing the last ${shown.size} of ${points.size} logged days.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun SeverityBlock(title: String, counts: List<TrendCount>, days: Int) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(
            text = if (days == 0) "$title · none logged" else "$title · logged on $days ${if (days == 1) "day" else "days"}",
            style = MaterialTheme.typography.titleSmall,
            color = WillowColors.Ink
        )
        counts.forEachIndexed { index, item ->
            CountRow(
                label = item.label,
                count = item.count,
                maxCount = counts.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1,
                color = when (index) {
                    0 -> WillowColors.Sage
                    1 -> WillowColors.Amber
                    else -> WillowColors.Rose
                }
            )
        }
    }
}

@Composable
private fun CountBlock(
    title: String,
    items: List<TrendCount>,
    emptyText: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink)
        if (items.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 2.dp)
            )
        } else {
            val max = items.maxOf { it.count }.coerceAtLeast(1)
            items.take(8).forEach { item ->
                CountRow(label = item.label, count = item.count, maxCount = max, color = WillowColors.Plum)
            }
        }
    }
}

@Composable
private fun CountRow(label: String, count: Int, maxCount: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Ink,
            modifier = Modifier.width(110.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(CircleShape)
                .background(WillowColors.Sand)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((count.toFloat() / maxCount).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(
            text = "$count",
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(start = 8.dp).width(24.dp)
        )
    }
}
