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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.CycleRecord
import com.mangotini.willow.domain.DateMath
import java.time.LocalDate
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors

@Composable
fun CyclesScreen(
    prediction: CyclePrediction,
    onLogPastPeriod: (LocalDate) -> Unit = {},
    onDeleteCycle: (LocalDate) -> Unit = {},
    onOpenLog: (LocalDate) -> Unit = {},
    onSetLearnFromHistory: (Boolean) -> Unit = {},
    onOpenPatterns: () -> Unit = {}
) {
    val insights = prediction.insights
    val today = prediction.today
    var showPastDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CycleRecord?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 14.dp)) {
                Text(
                    text = "Your cycles",
                    style = MaterialTheme.typography.headlineMedium,
                    color = WillowColors.Ink
                )
                Text(
                    text = "Statistics and history from the period days you log.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showPastDialog = true },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Log past period")
                }
                androidx.compose.material3.FilledTonalButton(
                    onClick = onOpenPatterns,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Patterns")
                }
            }
        }

        item {
            CycleLengthSourceCard(
                prediction = prediction,
                onSetLearnFromHistory = onSetLearnFromHistory
            )
        }

        item { PredictionBasisCard(prediction) }

        item {
            WillowCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InsightStat(
                        value = "${prediction.effectiveCycleLength} d",
                        label = "Average cycle",
                        caption = if (prediction.usingHistory) "last ${minOf(insights.cycleCount - 1, CyclePredictor.HISTORY_WINDOW).coerceAtLeast(1)} cycles" else "your setting"
                    )
                    InsightStat(
                        value = "${prediction.effectivePeriodLength} d",
                        label = "Average period",
                        caption = if (prediction.usingHistory) "from logs" else "your setting"
                    )
                    InsightStat(
                        value = insights.variationDays?.let { "±$it d" } ?: "–",
                        label = "Variation",
                        caption = if (insights.variationDays != null) "longest − shortest" else "needs 2 cycles"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = WillowColors.Muted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Typical cycle: 21–35 days. Typical period: 2–7 days. Regular usually means a variation of 7 days or less.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }

        item {
            val (title, body, tint, background) = when (insights.isRegular) {
                true -> Quad(
                    "Your cycles look regular",
                    "Your last cycles vary by ${insights.variationDays} ${if (insights.variationDays == 1) "day" else "days"}. A variation of 7 days or less is usually called regular.",
                    WillowColors.Sage,
                    WillowColors.SageSoft
                )
                false -> Quad(
                    "Your cycles vary more than usual",
                    "Your recent cycles vary by ${insights.variationDays} days. Logging every period makes predictions better. Talk to a doctor if cycles are often shorter than 21 days, longer than 35 days, or very irregular.",
                    WillowColors.Amber,
                    WillowColors.AmberSoft
                )
                null -> Quad(
                    "Keep logging to see your pattern",
                    "After two recorded periods, Willow shows your average cycle, average period and how much your cycle length varies.",
                    WillowColors.Plum,
                    WillowColors.PlumSoft
                )
            }
            Surface(color = background, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(text = title, style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
            }
        }

        item { CycleLengthChart(cycles = prediction.cycles) }

        item {
            WillowCard {
                SectionLabel(text = "Cycle history")
                Text(
                    text = if (prediction.cycles.isEmpty()) "No periods logged yet" else "${prediction.cycles.size} ${if (prediction.cycles.size == 1) "cycle" else "cycles"} recorded",
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (prediction.cycles.isEmpty()) {
                    Text(
                        text = "When your period starts, open the day in the calendar and set your flow. That first day becomes the start of a new cycle.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                } else {
                    prediction.cycles.forEachIndexed { index, cycle ->
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                                    .height(1.dp)
                                    .background(WillowColors.Line)
                            )
                        }
                        CycleHistoryRow(
                            cycle = cycle,
                            isCurrent = index == 0,
                            onOpenLog = { onOpenLog(cycle.start) },
                            onDelete = { pendingDelete = cycle }
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Cycle history is built from your logged period days only. Predictions are estimates and are not medical advice.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }

    if (showPastDialog) {
        LogPastPeriodDialog(
            today = today,
            onDismiss = { showPastDialog = false },
            onConfirm = { date ->
                showPastDialog = false
                onLogPastPeriod(date)
            }
        )
    }

    pendingDelete?.let { cycle ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this period?") },
            text = {
                Text(
                    "This removes the period that started on ${DateMath.formatFull(cycle.start)} from your logs. " +
                        "Predictions update straight away. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    onDeleteCycle(cycle.start)
                }) {
                    Text("Delete period", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

private data class Quad(val title: String, val body: String, val tint: androidx.compose.ui.graphics.Color, val background: androidx.compose.ui.graphics.Color)

@Composable
private fun InsightStat(value: String, label: String, caption: String) {
    Column(modifier = Modifier.width(104.dp)) {
        Text(text = value, style = MaterialTheme.typography.headlineSmall, color = WillowColors.Plum)
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = WillowColors.Ink)
        Text(text = caption, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
    }
}

@Composable
private fun CycleLengthChart(cycles: List<CycleRecord>) {
    val lengths = cycles.mapNotNull { it.cycleLengthDays }.take(CyclePredictor.HISTORY_WINDOW).reversed()
    val starts = cycles.filter { it.cycleLengthDays != null }.take(CyclePredictor.HISTORY_WINDOW).reversed()
    WillowCard {
        SectionLabel(text = "Cycle length")
        Text(
            text = "Your last ${lengths.size.coerceAtLeast(1)} ${if (lengths.size == 1) "cycle" else "cycles"}",
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 2.dp)
        )
        if (lengths.isEmpty()) {
            Text(
                text = "A small chart appears here once you have logged two period starts.",
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().height(140.dp).padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                lengths.forEachIndexed { index, length ->
                    val fraction = ((length - 15).toFloat() / 30f).coerceIn(0.12f, 1f)
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = "$length",
                            style = MaterialTheme.typography.labelMedium,
                            color = WillowColors.Ink
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .fillMaxHeight(fraction * 0.82f)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(
                                    when {
                                        length < CyclePredictor.MIN_CYCLE_LENGTH || length > 35 -> WillowColors.Amber
                                        index == lengths.lastIndex -> WillowColors.Plum
                                        else -> WillowColors.Rose
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = DateMath.formatDayMonth(starts.getOrNull(index)?.start ?: cycles.first().start),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                }
            }
            Text(
                text = "Amber bars are outside the typical 21–35 day range.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun CycleHistoryRow(
    cycle: CycleRecord,
    isCurrent: Boolean,
    onOpenLog: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .height(38.dp)
                .clip(CircleShape)
                .background(if (isCurrent) WillowColors.Plum else WillowColors.Rose)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Started ${DateMath.formatFull(cycle.start)}",
                style = MaterialTheme.typography.titleSmall,
                color = WillowColors.Ink
            )
            Text(
                text = if (cycle.cycleLengthDays != null) {
                    "Cycle ${cycle.cycleLengthDays} days · Period ${cycle.periodLengthDays} days"
                } else {
                    "Current cycle · Period ${cycle.periodLengthDays} ${if (cycle.periodLengthDays == 1) "day" else "days"} so far"
                },
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted
            )
        }
        if (isCurrent) {
            Surface(color = WillowColors.PlumSoft, shape = CircleShape) {
                Text(
                    text = "Now",
                    style = MaterialTheme.typography.labelMedium,
                    color = WillowColors.Plum,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
        TextButton(onClick = onDelete) {
            Text("Delete", color = MaterialTheme.colorScheme.error)
        }
    }
}
