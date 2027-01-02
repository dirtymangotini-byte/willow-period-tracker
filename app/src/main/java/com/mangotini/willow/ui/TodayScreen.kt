package com.mangotini.willow.ui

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.ForecastWording
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.LogOptions
import com.mangotini.willow.domain.Phase
import com.mangotini.willow.domain.FertilityBand
import com.mangotini.willow.ui.components.CycleRing
import com.mangotini.willow.ui.components.LegendDot
import com.mangotini.willow.ui.components.LogoMark
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

@Composable
fun TodayScreen(
    state: WillowUiState,
    onOpenLog: (LocalDate) -> Unit,
    onOpenCycles: () -> Unit,
    onOpenSettingsLogging: () -> Unit,
    onOpenSettingsUpdates: () -> Unit,
    onDismissUpdate: () -> Unit,
    onOpenPatterns: () -> Unit,
    simpleMode: Boolean = false,
    onOpenMore: () -> Unit = {},
    onOpenBeyond: () -> Unit = {},
    onOpenTtc: () -> Unit = {},
    onOpenPregnancy: () -> Unit = {},
    onOpenWeekGuide: () -> Unit = {},
    onQuickAction: (String) -> Unit = {},
    viewModel: com.mangotini.willow.MainViewModel? = null
) {
    val prediction = state.prediction ?: return
    val today = prediction.today
    val todayLog = state.logs[today]
    val goal = state.profile.goal
    val allLogs = state.logs.values.toList()
    var showBasis by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { TodayHeader(today) }
        if (simpleMode) {
            item { SimpleMoreCard(onOpenMore) }
        }
        state.update.info?.let { info ->
            item {
                UpdateBar(
                    versionName = info.versionName,
                    buildNumber = info.buildNumber,
                    onUpdate = onOpenSettingsUpdates,
                    onDismiss = onDismissUpdate
                )
            }
        }
        val trackingNote = state.privacy.trackingFor.todayNote
        if (trackingNote.isNotBlank()) {
            item { TrackingNoteCard(trackingNote) }
        }
        if (goal == Goal.PREGNANCY) {
            item {
                PregnancyCard(
                    profile = state.profile,
                    prediction = prediction,
                    logs = allLogs,
                    onOpenSettings = onOpenSettingsLogging,
                    onOpenPregnancy = onOpenPregnancy,
                    onOpenWeekGuide = onOpenWeekGuide
                )
            }
            item {
                DailyLogPromptCard(
                    todayLog = todayLog,
                    onOpenLog = { onOpenLog(today) }
                )
            }
            item { TodayQuickActions(onQuickAction = onQuickAction) }
            if (!simpleMode) {
                item {
                    Column {
                        PredictionDisclosureRow(
                            prediction = prediction,
                            expanded = showBasis,
                            onToggle = { showBasis = !showBasis }
                        )
                        if (showBasis) {
                            PredictionBasisCard(
                                prediction = prediction,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        } else {
            item {
                HeroCard(
                    prediction = prediction,
                    goal = goal,
                    periodStartRecorded = state.logs[prediction.cycleStart]?.isPeriodDay == true,
                    onOpenTtc = onOpenTtc
                )
            }
            item {
                DailyLogPromptCard(
                    todayLog = todayLog,
                    onOpenLog = { onOpenLog(today) }
                )
            }
            item { TodayQuickActions(onQuickAction = onQuickAction) }
            if (viewModel != null && !simpleMode) {
                item {
                    TodayPillCard(state = state, viewModel = viewModel, onOpenBeyond = onOpenBeyond)
                }
            }
            if (!prediction.forecastable) {
                // Honest forecast: no date is invented. Say why and what will help instead.
                item { ForecastRefusalCard(prediction) }
            }
            if (!simpleMode) {
                if (prediction.forecastable) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val nextPeriodCountdown = if (prediction.isLate) {
                                stringResource(R.string.today_days_late, DateMath.formatDays(prediction.lateDays))
                            } else {
                                DateMath.formatCountdown(prediction.daysUntilNextPeriod)
                            }
                            // A late estimate is a late estimate, never a diagnosis.
                            val lateCaution = if (prediction.isLate) {
                                "\n" + stringResource(R.string.caution_late_not_diagnosis)
                            } else {
                                ""
                            }
                            CountdownCard(
                                label = stringResource(R.string.today_next_period),
                                headline = ForecastWording.periodRangeLine(prediction),
                                dateText = ForecastWording.mostLikelyLine(prediction) + "\n" + nextPeriodCountdown + lateCaution,
                                accent = WillowColors.RoseText,
                                estimated = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (goal.showsFertility) {
                                val daysAgo = (-prediction.daysUntilOvulation).toInt()
                                val ovulationHeadline = when {
                                    prediction.daysUntilOvulation > 1L -> stringResource(R.string.today_in_days, prediction.daysUntilOvulation.toInt())
                                    prediction.daysUntilOvulation == 1L -> stringResource(R.string.today_tomorrow)
                                    prediction.daysUntilOvulation == 0L -> stringResource(R.string.today_today)
                                    else -> pluralStringResource(R.plurals.today_days_ago, daysAgo, daysAgo)
                                }
                                CountdownCard(
                                    label = stringResource(R.string.legend_ovulation),
                                    headline = ovulationHeadline,
                                    dateText = stringResource(
                                        R.string.today_fertile_estimated,
                                        DateMath.formatRange(prediction.fertileStart, prediction.fertileEnd)
                                    ) + "\n" + stringResource(
                                        R.string.today_ovulation_estimated,
                                        DateMath.formatLong(prediction.ovulation)
                                    ),
                                    accent = WillowColors.SageText,
                                    estimated = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                if (goal == Goal.PERIMENOPAUSE) {
                    item { PerimenopauseCard(prediction, allLogs, onOpenPatterns = onOpenPatterns) }
                }
                item {
                    Column {
                        PredictionDisclosureRow(
                            prediction = prediction,
                            expanded = showBasis,
                            onToggle = { showBasis = !showBasis }
                        )
                        if (showBasis) {
                            PredictionBasisCard(
                                prediction = prediction,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }
        item {
            Text(
                text = stringResource(R.string.today_footer),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

/** One-line slim bar that tells the user an update is ready and opens the updates card. */
@Composable
private fun UpdateBar(
    versionName: String,
    buildNumber: Int,
    onUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = WillowColors.PlumSoft,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.today_update_bar, versionName, buildNumber),
                style = MaterialTheme.typography.titleSmall,
                color = WillowColors.Ink,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onUpdate,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier.height(40.dp)
            ) {
                Text(stringResource(R.string.today_action_update), style = MaterialTheme.typography.labelLarge)
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = WillowColors.Plum
                )
            }
        }
    }
}

/** Collapsed "How this is predicted" row; tapping opens the full basis card in place. */
@Composable
private fun PredictionDisclosureRow(
    prediction: CyclePrediction,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    WillowCard(
        modifier = Modifier.clickable(role = Role.Button, onClick = onToggle),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 30.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.prediction_basis_label),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.weight(1f)
            )
            if (prediction.forecastable) {
                Text(
                    text = prediction.certainty.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
            Icon(
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = WillowColors.Muted
            )
        }
    }
}

@Composable
private fun TodayHeader(today: LocalDate) {
    val hour = LocalTime.now().hour
    val greeting = when {
        hour < 12 -> stringResource(R.string.today_greeting_morning)
        hour < 18 -> stringResource(R.string.today_greeting_afternoon)
        else -> stringResource(R.string.today_greeting_evening)
    }
    Column(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoMark(modifier = Modifier.size(38.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = WillowColors.Ink
            )
        }
        Text(
            text = stringResource(R.string.today_header_line, greeting, DateMath.formatDayMonth(today)),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun HeroCard(
    prediction: CyclePrediction,
    goal: Goal,
    periodStartRecorded: Boolean = false,
    onOpenTtc: () -> Unit = {}
) {
    val shape = MaterialTheme.shapes.extraLarge
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFBE4EE), Color(0xFFFFFFFF))
                )
            )
            .border(1.dp, WillowColors.Line, shape)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PhasePill(prediction.phase)
            if (periodStartRecorded && prediction.phase == Phase.PERIOD) {
                Spacer(modifier = Modifier.width(8.dp))
                RecordedTag()
            }
            Spacer(modifier = Modifier.weight(1f))
            if (goal.showsFertility && prediction.forecastable) {
                Text(
                    text = stringResource(R.string.today_fertility_band, prediction.fertilityBand.label),
                    style = MaterialTheme.typography.labelMedium,
                    color = WillowColors.Muted
                )
            }
        }
        CycleRing(
            prediction = prediction,
            modifier = Modifier.padding(vertical = 6.dp),
            showFertility = goal.showsFertility
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RingLegendItem(WillowColors.Rose, filled = true, label = stringResource(R.string.legend_period))
            if (goal.showsFertility && prediction.forecastable) {
                RingLegendItem(WillowColors.SageSoft, filled = true, dashed = true, label = stringResource(R.string.today_fertile))
                RingLegendItem(WillowColors.Sage, filled = false, dashed = true, label = stringResource(R.string.legend_ovulation))
            }
            if (prediction.forecastable) {
                RingLegendItem(WillowColors.Sage, filled = false, dashed = true, label = stringResource(R.string.label_estimated))
            }
        }
        if (prediction.forecastable) {
            // Range first, then the single most likely date, both labelled Estimated.
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(text = stringResource(R.string.today_next_period), color = WillowColors.RoseText)
                    Spacer(modifier = Modifier.width(8.dp))
                    EstimatedTag()
                }
                Text(
                    text = ForecastWording.periodRangeLine(prediction),
                    style = MaterialTheme.typography.titleLarge,
                    color = WillowColors.Ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = ForecastWording.mostLikelyLine(prediction),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (goal == Goal.TRYING_TO_CONCEIVE && prediction.forecastable) {
            val message = if (prediction.fertilityBand == FertilityBand.HIGHER_ESTIMATE) {
                stringResource(R.string.today_ttc_fertile_now)
            } else {
                stringResource(R.string.today_ttc_window, DateMath.formatRange(prediction.fertileEarliest, prediction.fertileLatest))
            }
            Surface(
                color = WillowColors.SageSoft,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF0E3B31),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
            Button(
                onClick = onOpenTtc,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.ttc_overview_open))
            }
        }
    }
}

@Composable
private fun PhasePill(phase: Phase) {
    val (background, foreground) = when (phase) {
        Phase.PERIOD -> WillowColors.RoseSoft to WillowColors.RoseText
        Phase.FOLLICULAR -> WillowColors.Sand to WillowColors.Plum
        Phase.OVULATION -> WillowColors.SageSoft to WillowColors.SageText
        Phase.LUTEAL -> WillowColors.AmberSoft to WillowColors.AmberText
    }
    Surface(color = background, shape = CircleShape) {
        Text(
            text = stringResource(R.string.today_phase_pill, phase.label),
            style = MaterialTheme.typography.labelLarge,
            color = foreground,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun RingLegendItem(color: Color, filled: Boolean, label: String, dashed: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (dashed) {
            LegendDashedDot(color = color)
        } else {
            LegendDot(color = color, filled = filled)
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
    }
}

/** Small dashed ring for estimated items in the ring legend. Same palette, dashed = estimated. */
@Composable
private fun LegendDashedDot(color: Color) {
    androidx.compose.foundation.Canvas(modifier = Modifier.size(14.dp)) {
        val stroke = 2.dp.toPx()
        drawCircle(
            color = color,
            radius = size.minDimension / 2 - stroke / 2,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = stroke,
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                    floatArrayOf(3.dp.toPx(), 2.5.dp.toPx()),
                    0f
                )
            )
        )
    }
}

/** Small pill that marks where a value came from. */
@Composable
private fun SourceTag(text: String, foreground: Color) {
    Surface(color = WillowColors.Sand, shape = CircleShape) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun RecordedTag() {
    SourceTag(text = stringResource(R.string.label_recorded), foreground = WillowColors.Ink)
}

@Composable
private fun EstimatedTag() {
    SourceTag(text = stringResource(R.string.label_estimated), foreground = WillowColors.AmberText)
}

/** Honest forecast refusal: plain sentence naming the history, then what will help. No date. */
@Composable
private fun ForecastRefusalCard(prediction: CyclePrediction) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.forecast_refused_title), color = WillowColors.AmberText)
        Text(
            text = ForecastWording.refusalReason(prediction).orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 6.dp)
        )
        ForecastWording.refusalHelp(prediction)?.let { help ->
            Text(
                text = help,
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        Text(
            text = stringResource(R.string.forecast_refused_calendar_note),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun CountdownCard(
    label: String,
    headline: String,
    dateText: String,
    accent: Color,
    estimated: Boolean = false,
    modifier: Modifier = Modifier
) {
    WillowCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(text = label, color = accent, modifier = Modifier.weight(1f))
            if (estimated) EstimatedTag()
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = headline,
            style = MaterialTheme.typography.titleLarge,
            color = WillowColors.Ink
        )
        Text(
            text = dateText,
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyLogPromptCard(todayLog: DayLog?, onOpenLog: () -> Unit) {
    val logged = todayLog?.hasAnything == true
    WillowCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(WillowColors.PlumSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, tint = WillowColors.Plum)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(text = stringResource(R.string.today_daily_log_label))
                    if (logged) {
                        Spacer(modifier = Modifier.width(6.dp))
                        RecordedTag()
                    }
                }
                Text(
                    text = if (logged) stringResource(R.string.today_todays_log) else stringResource(R.string.today_how_are_you),
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink
                )
                Text(
                    text = if (logged) stringResource(R.string.today_tap_to_change) else stringResource(R.string.today_log_prompt_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
            }
        }
        if (logged && todayLog != null) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val flowText = todayLog.flow?.let { stringResource(R.string.today_flow_chip, it.label) }
                val dischargeText = todayLog.discharge?.let { stringResource(R.string.today_discharge_chip, LogOptions.dischargeLabel(it)) }
                val sexText = todayLog.sex?.let { stringResource(R.string.today_sex_chip, LogOptions.sexLabel(it)) }
                val temperatureText = todayLog.temperatureC?.let { stringResource(R.string.today_temperature, formatNumber(it)) }
                val weightText = todayLog.weightKg?.let { stringResource(R.string.today_weight, formatNumber(it)) }
                val noteText = stringResource(R.string.today_note_added)
                val chips = buildList {
                    flowText?.let { add(it) }
                    todayLog.symptoms.forEach { add(LogOptions.symptomLabel(it)) }
                    todayLog.moods.forEach { add(LogOptions.moodLabel(it)) }
                    dischargeText?.let { add(it) }
                    sexText?.let { add(it) }
                    (todayLog.waterMl ?: 0).takeIf { it > 0 }?.let { add(LogOptions.waterLitres(it)) }
                    temperatureText?.let { add(it) }
                    weightText?.let { add(it) }
                    if (todayLog.note.isNotBlank()) add(noteText)
                }
                chips.take(8).forEach { chip ->
                    Surface(color = WillowColors.Sand, shape = CircleShape) {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.labelMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                if (chips.size > 8) {
                    Surface(color = WillowColors.Sand, shape = CircleShape) {
                        Text(
                            text = stringResource(R.string.today_more_chips, chips.size - 8),
                            style = MaterialTheme.typography.labelMedium,
                            color = WillowColors.Muted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        Button(
            onClick = onOpenLog,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(48.dp),
            colors = ButtonDefaults.buttonColors()
        ) {
            Text(if (logged) stringResource(R.string.today_edit_todays_log) else stringResource(R.string.today_log_today))
        }
    }
}

/** Simple mode: every extra screen sits behind this one button. */
@Composable
private fun SimpleMoreCard(onOpenMore: () -> Unit) {
    WillowCard(containerColor = WillowColors.PlumSoft, contentPadding = PaddingValues(16.dp)) {
        Text(stringResource(R.string.today_more_screens), style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
        Text(
            text = stringResource(R.string.today_more_sub),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 2.dp)
        )
        Button(
            onClick = onOpenMore,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
        ) {
            Text(stringResource(R.string.today_open_more))
        }
    }
}

private fun formatNumber(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)

/** Sober note about who is tracking or what changed (hormones, surgery, menopause). */
@Composable
private fun TrackingNoteCard(note: String) {
    Surface(color = WillowColors.Sand, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Ink,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}


/** Quick actions on Today: How I feel, Period and Intimacy. The main Log today button stays. */
@Composable
private fun TodayQuickActions(onQuickAction: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(
            text = stringResource(R.string.today_quick_actions_title),
            color = WillowColors.Plum
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "feel" to R.string.today_quick_feel,
                "period" to R.string.today_quick_period,
                "intimacy" to R.string.today_quick_intimacy
            ).forEach { (key, label) ->
                Surface(
                    onClick = { onQuickAction(key) },
                    shape = CircleShape,
                    color = WillowColors.PlumSoft,
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(label),
                            style = MaterialTheme.typography.labelLarge,
                            color = WillowColors.PlumDark,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
