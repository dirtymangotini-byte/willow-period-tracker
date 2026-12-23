package com.mangotini.willow.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.CycleRecord
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The Charts tab. The main view is a stack of charts built from the logged days. The cycle
 * list, averages and cycle insights sit in the Cycles sub-page behind the "Cycles" button.
 * All charts use Compose rows, so they mirror cleanly in right-to-left languages.
 */
@Composable
fun CyclesScreen(
    prediction: CyclePrediction,
    logs: Map<LocalDate, DayLog> = emptyMap(),
    onLogPastPeriod: (LocalDate) -> Unit = {},
    onDeleteCycle: (LocalDate) -> Unit = {},
    onOpenLog: (LocalDate) -> Unit = {},
    onSetLearnFromHistory: (Boolean) -> Unit = {},
    onOpenPatterns: () -> Unit = {}
) {
    val today = prediction.today
    var showCycles by rememberSaveable { mutableStateOf(false) }
    var showPastDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CycleRecord?>(null) }
    BackHandler(enabled = showCycles) { showCycles = false }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!showCycles) {
            item {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 14.dp)) {
                    Text(
                        text = stringResource(R.string.charts_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.charts_subtitle),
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
                        onClick = { showCycles = true },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("charts_cycles_button")
                    ) {
                        Text(stringResource(R.string.charts_cycles_button))
                    }
                    FilledTonalButton(
                        onClick = onOpenPatterns,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(stringResource(R.string.cycles_patterns))
                    }
                }
            }
            item { CycleLengthChart(cycles = prediction.cycles) }
            item { PeriodLengthChart(cycles = prediction.cycles) }
            item { FlowMixChart(logs = logs.values) }
            item { SymptomByCycleDayChart(logs = logs.values, prediction = prediction) }
            item { SleepChart(logs = logs.values) }
            item { TemperatureChart(logs = logs.values) }
            item { WeightChart(logs = logs.values) }
            item { PainChart(logs = logs.values) }
            item {
                Text(
                    text = stringResource(R.string.cycles_footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showCycles = false }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.charts_back_to_charts),
                            tint = WillowColors.Ink
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.cycles_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(R.string.cycles_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                }
            }
            item {
                Button(
                    onClick = { showPastDialog = true },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(stringResource(R.string.cycles_log_past_period))
                }
            }
            item {
                CycleLengthSourceCard(
                    prediction = prediction,
                    onSetLearnFromHistory = onSetLearnFromHistory
                )
            }
            item { PredictionBasisCard(prediction) }
            item { CycleSummaryCard(prediction) }
            item { RegularityCard(prediction) }
            item { CycleHistoryCard(prediction, onOpenLog = onOpenLog, onDelete = { pendingDelete = it }) }
            item {
                Text(
                    text = stringResource(R.string.cycles_footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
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

// ====================================================================== Cycles sub-page cards

@Composable
private fun CycleSummaryCard(prediction: CyclePrediction) {
    val insights = prediction.insights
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

private data class Quad(val title: String, val body: String, val tint: Color, val background: Color)

@Composable
private fun RegularityCard(prediction: CyclePrediction) {
    val insights = prediction.insights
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

@Composable
private fun CycleHistoryCard(
    prediction: CyclePrediction,
    onOpenLog: (LocalDate) -> Unit,
    onDelete: (CycleRecord) -> Unit
) {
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
                    onDelete = { onDelete(cycle) }
                )
            }
        }
    }
}

@Composable
private fun InsightStat(value: String, label: String, caption: String) {
    Column(modifier = Modifier.width(104.dp)) {
        Text(text = value, style = MaterialTheme.typography.headlineSmall, color = WillowColors.Plum)
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = WillowColors.Ink)
        Text(text = caption, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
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

// ====================================================================== Charts

/** One bar: short label under it, optional value above it, colour and height fraction 0..1. */
private data class ChartBar(val label: String, val valueText: String, val fraction: Float, val color: Color)

private fun fmt(value: Float, decimals: Int = 0): String =
    String.format(Locale.getDefault(), if (decimals <= 0) "%.0f" else "%.${decimals}f", value)

/**
 * A chart card with a title, bars, and a list of summary numbers under the chart.
 * Bars are laid out with Compose rows so they mirror in right-to-left languages.
 */
@Composable
private fun BarChartCard(
    title: String,
    bars: List<ChartBar>,
    stats: List<String>,
    emptyText: String? = null
) {
    WillowCard {
        SectionLabel(text = title)
        if (bars.isEmpty()) {
            Text(
                text = emptyText ?: stringResource(R.string.charts_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().height(150.dp).padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEach { bar ->
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = bar.valueText,
                            style = MaterialTheme.typography.labelMedium,
                            color = WillowColors.Ink,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .fillMaxHeight(bar.fraction.coerceIn(0.06f, 1f) * 0.78f)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(bar.color)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = bar.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted,
                            maxLines = 2
                        )
                    }
                }
            }
        }
        if (stats.isNotEmpty()) {
            Text(
                text = stats.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
private fun CycleLengthChart(cycles: List<CycleRecord>) {
    val withLength = cycles.filter { it.cycleLengthDays != null }.take(CyclePredictor.HISTORY_WINDOW).reversed()
    val lengths = withLength.mapNotNull { it.cycleLengthDays }
    val bars = withLength.mapIndexed { index, cycle ->
        val length = cycle.cycleLengthDays ?: 0
        val color = when {
            length < CyclePredictor.MIN_CYCLE_LENGTH || length > 35 -> WillowColors.Amber
            index == withLength.lastIndex -> WillowColors.Plum
            else -> WillowColors.Rose
        }
        ChartBar(
            label = DateMath.formatDayMonth(cycle.start),
            valueText = fmt(length.toFloat()),
            fraction = (length - 15).toFloat() / 30f,
            color = color
        )
    }
    val stats = if (lengths.isEmpty()) emptyList() else listOf(
        stringResource(R.string.charts_stat_average, fmt(lengths.average().toFloat())),
        stringResource(R.string.charts_stat_latest, fmt(lengths.last().toFloat())),
        stringResource(R.string.charts_stat_count, lengths.size)
    )
    BarChartCard(
        title = stringResource(R.string.charts_cycle_length_title),
        bars = bars,
        stats = stats
    )
    if (lengths.isNotEmpty()) {
        Text(
            text = stringResource(R.string.cycles_chart_amber_note),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun PeriodLengthChart(cycles: List<CycleRecord>) {
    val recent = cycles.take(CyclePredictor.HISTORY_WINDOW).reversed()
    val bars = recent.mapIndexed { index, cycle ->
        ChartBar(
            label = DateMath.formatDayMonth(cycle.start),
            valueText = fmt(cycle.periodLengthDays.toFloat()),
            fraction = cycle.periodLengthDays.toFloat() / 10f,
            color = if (index == recent.lastIndex) WillowColors.Plum else WillowColors.Rose
        )
    }
    val lengths = recent.map { it.periodLengthDays }
    val stats = if (lengths.isEmpty()) emptyList() else listOf(
        stringResource(R.string.charts_stat_average, fmt(lengths.average().toFloat(), 1)),
        stringResource(R.string.charts_stat_latest, fmt(lengths.last().toFloat())),
        stringResource(R.string.charts_stat_count, lengths.size)
    )
    BarChartCard(
        title = stringResource(R.string.charts_period_length_title),
        bars = bars,
        stats = stats
    )
}

@Composable
private fun FlowMixChart(logs: Collection<DayLog>) {
    val counts = FlowLevel.entries.associateWith { level -> logs.count { it.flow == level } }
    val max = counts.values.maxOrNull() ?: 0
    val bars = FlowLevel.entries.map { level ->
        val count = counts[level] ?: 0
        ChartBar(
            label = level.label,
            valueText = fmt(count.toFloat()),
            fraction = if (max > 0) count.toFloat() / max.toFloat() else 0f,
            color = when (level) {
                FlowLevel.SPOTTING -> WillowColors.Amber
                FlowLevel.LIGHT -> WillowColors.RoseSoft
                FlowLevel.MEDIUM -> WillowColors.Rose
                FlowLevel.HEAVY -> WillowColors.Plum
            }
        )
    }
    val total = counts.values.sum()
    val most = counts.entries.filter { it.value > 0 }.maxByOrNull { it.value }
    val stats = if (total == 0) emptyList() else buildList {
        add(stringResource(R.string.charts_stat_days, total))
        most?.let { add(stringResource(R.string.charts_most_common, it.key.label, it.value)) }
    }
    BarChartCard(
        title = stringResource(R.string.charts_flow_mix_title),
        bars = if (total == 0) emptyList() else bars,
        stats = stats
    )
}

/** Maps each logged day to its cycle day (1-based from the latest logged cycle start). */
private fun cycleDayFor(date: LocalDate, prediction: CyclePrediction): Int? {
    val starts = (prediction.cycles.map { it.start } + prediction.cycleStart).filter { !it.isAfter(date) }
    val start = starts.maxOrNull() ?: return null
    val day = ChronoUnit.DAYS.between(start, date).toInt() + 1
    return day.takeIf { it in 1..45 }
}

@Composable
private fun SymptomByCycleDayChart(logs: Collection<DayLog>, prediction: CyclePrediction) {
    val counts = LinkedHashMap<Int, Int>()
    for (log in logs) {
        if (log.symptoms.isEmpty() && log.moods.isEmpty()) continue
        val day = cycleDayFor(log.date, prediction) ?: continue
        counts[day] = (counts[day] ?: 0) + log.symptoms.size + log.moods.size
    }
    val shown = counts.entries.sortedBy { it.key }.takeLast(14)
    val max = shown.maxOfOrNull { it.value } ?: 0
    val bars = shown.map { (day, count) ->
        ChartBar(
            label = stringResource(R.string.charts_cycle_day_axis, day),
            valueText = fmt(count.toFloat()),
            fraction = if (max > 0) count.toFloat() / max.toFloat() else 0f,
            color = WillowColors.Plum
        )
    }
    val daysWith = logs.count { it.symptoms.isNotEmpty() || it.moods.isNotEmpty() }
    val stats = if (shown.isEmpty()) emptyList() else listOf(
        stringResource(R.string.charts_stat_days, daysWith),
        stringResource(R.string.charts_stat_count, counts.values.sum())
    )
    BarChartCard(
        title = stringResource(R.string.charts_symptom_title),
        bars = bars,
        stats = stats
    )
}

@Composable
private fun SleepChart(logs: Collection<DayLog>) {
    val points = logs.filter { it.sleepHours != null && it.sleepHours in 0.0..24.0 }
        .sortedBy { it.date }.takeLast(14)
    val bars = points.mapIndexed { index, log ->
        val value = log.sleepHours?.toFloat() ?: 0f
        ChartBar(
            label = DateMath.formatDayMonth(log.date),
            valueText = fmt(value, 1),
            fraction = value / 12f,
            color = if (index == points.lastIndex) WillowColors.Plum else WillowColors.Sage
        )
    }
    val values = points.mapNotNull { it.sleepHours?.toFloat() }
    val stats = if (values.isEmpty()) emptyList() else listOf(
        stringResource(R.string.charts_stat_average, fmt(values.average().toFloat(), 1)),
        stringResource(R.string.charts_stat_latest, fmt(values.last(), 1)),
        stringResource(R.string.charts_stat_count, values.size)
    )
    BarChartCard(
        title = stringResource(R.string.charts_sleep_title),
        bars = bars,
        stats = stats
    )
}

@Composable
private fun TemperatureChart(logs: Collection<DayLog>) {
    data class Reading(val date: LocalDate, val value: Double)
    val readings = logs.mapNotNull { log ->
        val value = log.temperatureC ?: log.temperatureEveningC
        if (value != null && value > 0) Reading(log.date, value) else null
    }.sortedBy { it.date }.takeLast(14)
    val bars = readings.mapIndexed { index, reading ->
        ChartBar(
            label = DateMath.formatDayMonth(reading.date),
            valueText = fmt(reading.value.toFloat(), 1),
            fraction = ((reading.value - 35.0).toFloat() / 5f).coerceIn(0.06f, 1f),
            color = if (index == readings.lastIndex) WillowColors.Plum else WillowColors.Rose
        )
    }
    val values = readings.map { it.value.toFloat() }
    val stats = if (values.isEmpty()) emptyList() else listOf(
        stringResource(R.string.charts_stat_average, fmt(values.average().toFloat(), 1)),
        stringResource(R.string.charts_stat_latest, fmt(values.last(), 1)),
        stringResource(R.string.charts_stat_count, values.size)
    )
    BarChartCard(
        title = stringResource(R.string.charts_temperature_title),
        bars = bars,
        stats = stats
    )
}

@Composable
private fun WeightChart(logs: Collection<DayLog>) {
    val points = logs.filter { it.weightKg != null && it.weightKg > 0.0 }
        .sortedBy { it.date }.takeLast(14)
    val values = points.mapNotNull { it.weightKg?.toFloat() }
    val low = values.minOrNull() ?: 0f
    val high = values.maxOrNull() ?: 1f
    val span = (high - low).takeIf { it > 0.1f } ?: 1f
    val bars = points.mapIndexed { index, log ->
        val value = log.weightKg?.toFloat() ?: 0f
        ChartBar(
            label = DateMath.formatDayMonth(log.date),
            valueText = fmt(value, 1),
            fraction = 0.25f + 0.7f * ((value - low) / span),
            color = if (index == points.lastIndex) WillowColors.Plum else WillowColors.Amber
        )
    }
    val stats = if (values.isEmpty()) emptyList() else listOf(
        stringResource(R.string.charts_stat_latest, fmt(values.last(), 1)),
        stringResource(R.string.charts_stat_average, fmt(values.average().toFloat(), 1)),
        stringResource(R.string.charts_stat_count, values.size)
    )
    BarChartCard(
        title = stringResource(R.string.charts_weight_title),
        bars = bars,
        stats = stats
    )
}

@Composable
private fun PainChart(logs: Collection<DayLog>) {
    val headache = logs.count { it.headache != null }
    val back = logs.count { it.backPain != null }
    val breast = logs.count { it.breastTenderness != null }
    val total = logs.count { it.headache != null || it.backPain != null || it.breastTenderness != null }
    val max = maxOf(headache, back, breast, 1)
    val bars = listOf(
        ChartBar(stringResource(R.string.log_headache), fmt(headache.toFloat()), headache.toFloat() / max, WillowColors.Plum),
        ChartBar(stringResource(R.string.log_back_pain), fmt(back.toFloat()), back.toFloat() / max, WillowColors.Rose),
        ChartBar(stringResource(R.string.log_breast_tenderness), fmt(breast.toFloat()), breast.toFloat() / max, WillowColors.Amber)
    )
    val stats = if (total == 0) emptyList() else listOf(
        stringResource(R.string.charts_stat_days, total),
        stringResource(R.string.charts_stat_count, headache + back + breast)
    )
    BarChartCard(
        title = stringResource(R.string.charts_pain_title),
        bars = if (total == 0) emptyList() else bars,
        stats = stats
    )
}
