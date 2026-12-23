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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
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
                    text = stringResource(R.string.cycles_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = WillowColors.Ink
                )
                Text(
                    text = stringResource(R.string.cycles_subtitle),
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
                    Text(stringResource(R.string.cycles_log_past_period))
                }
                androidx.compose.material3.FilledTonalButton(
                    onClick = onOpenPatterns,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(stringResource(R.string.cycles_patterns))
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
                        value = stringResource(R.string.cycles_value_days, prediction.effectiveCycleLength),
                        label = stringResource(R.string.cycles_average_cycle),
                        caption = if (prediction.usingHistory) {
                            pluralStringResource(
                                R.plurals.cycles_caption_last_cycles,
                                minOf(insights.cycleCount - 1, CyclePredictor.HISTORY_WINDOW).coerceAtLeast(1),
                                minOf(insights.cycleCount - 1, CyclePredictor.HISTORY_WINDOW).coerceAtLeast(1)
                            )
                        } else {
                            stringResource(R.string.cycles_caption_your_setting)
                        }
                    )
                    InsightStat(
                        value = stringResource(R.string.cycles_value_days, prediction.effectivePeriodLength),
                        label = stringResource(R.string.cycles_average_period),
                        caption = if (prediction.usingHistory) stringResource(R.string.cycles_caption_from_logs) else stringResource(R.string.cycles_caption_your_setting)
                    )
                    InsightStat(
                        value = insights.variationDays?.let { stringResource(R.string.cycles_value_variation, it) } ?: stringResource(R.string.cycles_value_none),
                        label = stringResource(R.string.cycles_variation),
                        caption = if (insights.variationDays != null) stringResource(R.string.cycles_caption_longest_shortest) else stringResource(R.string.cycles_caption_needs_two)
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
                        text = stringResource(R.string.cycles_typical_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }

        item {
            val (title, body, tint, background) = when (insights.isRegular) {
                true -> Quad(
                    stringResource(R.string.cycles_regular_title),
                    pluralStringResource(R.plurals.cycles_regular_body, insights.variationDays ?: 0, insights.variationDays ?: 0),
                    WillowColors.Sage,
                    WillowColors.SageSoft
                )
                false -> Quad(
                    stringResource(R.string.cycles_vary_title),
                    stringResource(R.string.cycles_vary_body, insights.variationDays ?: 0),
                    WillowColors.Amber,
                    WillowColors.AmberSoft
                )
                null -> Quad(
                    stringResource(R.string.cycles_keep_logging_title),
                    stringResource(R.string.cycles_keep_logging_body),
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
                SectionLabel(text = stringResource(R.string.cycles_history_label))
                Text(
                    text = if (prediction.cycles.isEmpty()) {
                        stringResource(R.string.cycles_none_logged)
                    } else {
                        pluralStringResource(R.plurals.cycles_count_recorded, prediction.cycles.size, prediction.cycles.size)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (prediction.cycles.isEmpty()) {
                    Text(
                        text = stringResource(R.string.cycles_none_logged_hint),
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
                text = stringResource(R.string.cycles_footer),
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
            title = { Text(stringResource(R.string.cycles_delete_title)) },
            text = {
                Text(stringResource(R.string.cycles_delete_body, DateMath.formatFull(cycle.start)))
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    onDeleteCycle(cycle.start)
                }) {
                    Text(stringResource(R.string.cycles_delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.action_cancel)) }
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
        SectionLabel(text = stringResource(R.string.cycles_chart_label))
        Text(
            text = pluralStringResource(R.plurals.cycles_last_cycles, lengths.size.coerceAtLeast(1), lengths.size.coerceAtLeast(1)),
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 2.dp)
        )
        if (lengths.isEmpty()) {
            Text(
                text = stringResource(R.string.cycles_chart_empty),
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
                            text = length.toString(),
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
                text = stringResource(R.string.cycles_chart_amber_note),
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
                text = stringResource(R.string.cycles_started, DateMath.formatFull(cycle.start)),
                style = MaterialTheme.typography.titleSmall,
                color = WillowColors.Ink
            )
            Text(
                text = if (cycle.cycleLengthDays != null) {
                    stringResource(R.string.cycles_length_summary, cycle.cycleLengthDays, cycle.periodLengthDays)
                } else {
                    pluralStringResource(R.plurals.cycles_current_summary, cycle.periodLengthDays, cycle.periodLengthDays)
                },
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted
            )
        }
        if (isCurrent) {
            Surface(color = WillowColors.PlumSoft, shape = CircleShape) {
                Text(
                    text = stringResource(R.string.cycles_now),
                    style = MaterialTheme.typography.labelMedium,
                    color = WillowColors.Plum,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
        TextButton(onClick = onDelete) {
            Text(stringResource(R.string.cycles_delete), color = MaterialTheme.colorScheme.error)
        }
    }
}
