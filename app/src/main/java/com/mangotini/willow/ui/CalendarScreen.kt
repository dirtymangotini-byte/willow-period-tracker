package com.mangotini.willow.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.DayStatus
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.PregnantRange
import com.mangotini.willow.ui.components.MonthHeader
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    logs: Map<LocalDate, DayLog>,
    prediction: CyclePrediction,
    onOpenLog: (LocalDate) -> Unit,
    showFertility: Boolean = true,
    pregnantRanges: List<PregnantRange> = emptyList(),
    onSavePregnantRange: (PregnantRange?, LocalDate, LocalDate?) -> Unit = { _, _, _ -> },
    onRemovePregnantRange: (PregnantRange) -> Unit = {}
) {
    val today = prediction.today
    var monthText by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val month = remember(monthText) { YearMonth.parse(monthText) }
    var showPregnantDialog by rememberSaveable { mutableStateOf(false) }
    var editingStartDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var editingRangeKey by rememberSaveable { mutableStateOf<String?>(null) }
    val editingRange = editingRangeKey?.let { key -> pregnantRanges.firstOrNull { it.key == key } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.calendar_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.calendar_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
                TextButton(
                    onClick = { monthText = YearMonth.from(today).toString() },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(R.string.action_today), color = WillowColors.Plum)
                }
            }
        }
        item {
            OutlinedButton(
                onClick = {
                    editingStartDay = today.toEpochDay()
                    editingRangeKey = null
                    showPregnantDialog = true
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text(stringResource(R.string.pregnant_button), color = WillowColors.Pregnancy)
            }
        }
        item {
            WillowCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)) {
                MonthHeader(
                    month = month,
                    onMonthChange = { monthText = it.toString() },
                    modifier = Modifier.padding(start = 6.dp)
                )
                Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp)) {
                    DateMath.weekdayInitials.forEach { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = WillowColors.Muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                val cells = DateMath.monthGrid(month)
                cells.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { date ->
                            if (date == null) {
                                Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val log = logs[date]
                                val rawStatus = CyclePredictor.statusFor(prediction, date)
                                val status = if (showFertility) rawStatus else rawStatus.copy(
                                    isFertile = false,
                                    isFertileRange = false,
                                    isPredictedOvulation = false
                                )
                                DayCell(
                                    date = date,
                                    today = today,
                                    log = log,
                                    status = status,
                                    onClick = { onOpenLog(date) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                CalendarLegend(
                    modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 4.dp),
                    showFertility = showFertility
                )
            }
        }
        if (pregnantRanges.isNotEmpty()) {
            item {
                PregnantRangesCard(
                    ranges = pregnantRanges,
                    onEdit = { range ->
                        editingStartDay = range.start.toEpochDay()
                        editingRangeKey = range.key
                        showPregnantDialog = true
                    },
                    onRemove = { range -> onRemovePregnantRange(range) }
                )
            }
        }
        item { MonthNoteCard(month = month, logs = logs, prediction = prediction, showFertility = showFertility) }
        item { ComingUpCard(prediction, showFertility = showFertility) }
    }

    if (showPregnantDialog) {
        PregnantRangeDialog(
            initialStart = LocalDate.ofEpochDay(editingStartDay),
            initialEnd = editingRange?.end,
            existing = editingRange,
            onDismiss = { showPregnantDialog = false },
            onSave = { original, start, end ->
                onSavePregnantRange(original, start, end)
                showPregnantDialog = false
            },
            onRemove = { range ->
                onRemovePregnantRange(range)
                showPregnantDialog = false
            }
        )
    }
}

/** Stable key for a pregnant range, used to find it again while editing. */
private val PregnantRange.key: String get() = "$start|$end"

@Composable
private fun DayCell(
    date: LocalDate,
    today: LocalDate,
    log: DayLog?,
    status: DayStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val loggedPeriod = log?.isPeriodDay == true
    val spotting = log?.flow == FlowLevel.SPOTTING
    val isToday = date == today
    val pregnant = status.isPregnant
    val statusText = when {
        pregnant -> stringResource(R.string.calendar_day_status_pregnant)
        loggedPeriod -> stringResource(R.string.calendar_day_status_period)
        status.isPredictedPeriod -> stringResource(R.string.calendar_day_status_predicted)
        status.isFertile -> stringResource(R.string.calendar_day_status_fertile)
        status.isPredictedOvulation -> stringResource(R.string.calendar_day_status_ovulation)
        log?.hasAnything == true -> stringResource(R.string.calendar_day_status_logged)
        isToday -> stringResource(R.string.calendar_day_status_today)
        else -> ""
    }
    val dayDescription = if (statusText.isBlank()) {
        DateMath.formatLong(date)
    } else {
        stringResource(R.string.calendar_day_description, DateMath.formatLong(date), statusText)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(3.dp)
            .clip(CircleShape)
            .semantics { contentDescription = dayDescription }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension / 2) - 2.dp.toPx()
            val center = Offset(size.width / 2, size.height / 2)

            when {
                pregnant -> drawCircle(WillowColors.PregnancySoft, radius = radius, center = center)
                loggedPeriod -> drawCircle(WillowColors.Rose, radius = radius, center = center)
                status.isPredictedPeriod -> drawCircle(WillowColors.RoseSoft, radius = radius, center = center)
                status.isPeriodRange -> drawCircle(WillowColors.RoseSoft.copy(alpha = 0.45f), radius = radius, center = center)
                status.isFertile -> drawCircle(WillowColors.SageSoft, radius = radius, center = center)
                status.isFertileRange -> drawCircle(Color(0xFFE6F6F1), radius = radius, center = center)
                isToday -> drawCircle(WillowColors.PlumSoft, radius = radius, center = center)
            }

            if (pregnant) {
                drawCircle(
                    color = WillowColors.Pregnancy,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            if (spotting && !loggedPeriod && !pregnant) {
                drawCircle(
                    color = WillowColors.Rose,
                    radius = radius,
                    center = center,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx()))
                    )
                )
            }

            if (status.isPredictedPeriod && !loggedPeriod) {
                drawCircle(
                    color = WillowColors.Rose,
                    radius = radius,
                    center = center,
                    style = Stroke(
                        width = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
                    )
                )
            }

            if (status.isPredictedOvulation && !loggedPeriod) {
                drawCircle(
                    color = WillowColors.Sage,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday || loggedPeriod) FontWeight.Bold else FontWeight.Normal,
            color = when {
                pregnant -> WillowColors.Pregnancy
                loggedPeriod -> Color.White
                status.isPredictedPeriod -> WillowColors.Rose
                isToday -> WillowColors.Plum
                else -> WillowColors.Ink
            }
        )
        if (log?.hasAnything == true && !loggedPeriod) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(WillowColors.Plum)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarLegend(modifier: Modifier = Modifier, showFertility: Boolean = true) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LegendSwatch(fill = WillowColors.Rose, ring = WillowColors.Rose, dashed = false, label = stringResource(R.string.legend_period))
        LegendSwatch(fill = WillowColors.RoseSoft, ring = WillowColors.Rose, dashed = true, label = stringResource(R.string.legend_predicted))
        if (showFertility) {
            LegendSwatch(fill = WillowColors.SageSoft, ring = WillowColors.SageSoft, dashed = false, label = stringResource(R.string.legend_fertile))
        }
        LegendSwatch(fill = WillowColors.RoseSoft.copy(alpha = 0.45f), ring = WillowColors.RoseSoft, dashed = false, label = stringResource(R.string.legend_range))
        if (showFertility) {
            LegendSwatch(fill = Color.White, ring = WillowColors.Sage, dashed = false, label = stringResource(R.string.legend_ovulation))
        }
        LegendSwatch(fill = WillowColors.PlumSoft, ring = WillowColors.PlumSoft, dashed = false, label = stringResource(R.string.action_today))
        LegendSwatch(fill = WillowColors.PregnancySoft, ring = WillowColors.Pregnancy, dashed = false, label = stringResource(R.string.legend_pregnant))
    }
}

@Composable
private fun LegendSwatch(fill: Color, ring: Color, dashed: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(14.dp)) {
            val radius = size.minDimension / 2 - 1.dp.toPx()
            val center = Offset(size.width / 2, size.height / 2)
            drawCircle(color = fill, radius = radius, center = center)
            drawCircle(
                color = ring,
                radius = radius,
                center = center,
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()), 0f) else null
                )
            )
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
    }
}

@Composable
private fun MonthNoteCard(month: YearMonth, logs: Map<LocalDate, DayLog>, prediction: CyclePrediction, showFertility: Boolean = true) {
    // Small summary of how many days in the visible month are predicted period or fertile days.
    // Days already logged as period days are not counted as predicted.
    val statuses = remember(month, prediction) {
        DateMath.monthGrid(month).filterNotNull().map { it to CyclePredictor.statusFor(prediction, it) }
    }
    val periodDays = statuses.count { (date, status) -> status.isPredictedPeriod && logs[date]?.isPeriodDay != true }
    val fertileDays = if (showFertility) statuses.count { it.second.isFertile } else 0

    WillowCard(containerColor = WillowColors.PlumSoft, contentPadding = PaddingValues(16.dp)) {
        SectionLabel(
            text = stringResource(R.string.calendar_this_month),
            color = WillowColors.Plum,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = if (periodDays > 0 || fertileDays > 0) {
                stringResource(R.string.calendar_month_summary, periodDays, fertileDays, DateMath.formatMonthYear(month))
            } else {
                stringResource(R.string.calendar_month_empty, DateMath.formatMonthYear(month))
            },
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.PlumDark,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun ComingUpCard(prediction: CyclePrediction, showFertility: Boolean = true) {
    WillowCard {
        SectionLabel(
            text = stringResource(R.string.calendar_coming_up),
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(R.string.calendar_next_periods),
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 2.dp)
        )
        val cycleLength = prediction.effectiveCycleLength.toLong()
        val periodLength = prediction.effectivePeriodLength.toLong()
        val luteal = java.time.temporal.ChronoUnit.DAYS.between(prediction.ovulation, prediction.nextPeriodStart)
        val start = prediction.cycleStart
        var shown = 0
        for (k in 1..6) {
            if (shown >= 3) break
            val cycleStart = start.plusDays(cycleLength * k)
            val cycleEnd = cycleStart.plusDays(periodLength - 1)
            val rangeStart = start.plusDays(prediction.cycleLengthEarliest.toLong() * k)
            val rangeEnd = start.plusDays(prediction.cycleLengthLatest.toLong() * k).plusDays(periodLength - 1)
            val ovulation = cycleStart.plusDays(cycleLength - luteal)
            // Never offer a predicted period or fertile window inside pregnant dates.
            val overlapsPregnancy = prediction.pregnantRanges.any { range ->
                !cycleEnd.isBefore(range.start) && (range.end == null || !cycleStart.isAfter(range.end)) ||
                    !rangeEnd.isBefore(range.start) && (range.end == null || !rangeStart.isAfter(range.end)) ||
                    !ovulation.isBefore(range.start) && (range.end == null || !ovulation.isAfter(range.end))
            }
            if (overlapsPregnancy) continue
            shown++
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(10.dp).clip(CircleShape).background(WillowColors.Rose)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DateMath.formatRange(cycleStart, cycleEnd),
                        style = MaterialTheme.typography.titleSmall,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = if (showFertility) {
                            stringResource(
                                R.string.calendar_estimate_fertility,
                                DateMath.formatRange(rangeStart, rangeEnd),
                                DateMath.formatShort(ovulation)
                            )
                        } else {
                            stringResource(R.string.calendar_estimate, DateMath.formatRange(rangeStart, rangeEnd))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }
    }
}
