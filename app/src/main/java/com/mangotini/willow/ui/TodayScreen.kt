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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.LogOptions
import com.mangotini.willow.domain.Phase
import com.mangotini.willow.domain.PregnancyChance
import com.mangotini.willow.domain.Tips
import com.mangotini.willow.ui.components.CycleRing
import com.mangotini.willow.ui.components.LegendDot
import com.mangotini.willow.ui.components.LogoMark
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun TodayScreen(
    state: WillowUiState,
    onOpenLog: (LocalDate) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenCycles: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onLogPastPeriod: (LocalDate) -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    onSetLearnFromHistory: (Boolean) -> Unit = {},
    onOpenPatterns: () -> Unit = {},
    simpleMode: Boolean = false,
    onOpenMore: () -> Unit = {}
) {
    val prediction = state.prediction ?: return
    val today = prediction.today
    val todayLog = state.logs[today]
    val goal = state.profile.goal
    val allLogs = state.logs.values.toList()
    var showPastDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { TodayHeader(today) }
        if (simpleMode) {
            item { SimpleMoreCard(onOpenMore) }
        }
        val trackingNote = state.privacy.trackingFor.todayNote
        if (trackingNote.isNotBlank()) {
            item { TrackingNoteCard(trackingNote) }
        }
        state.update.info?.let { info ->
            item {
                UpdateBanner(
                    versionName = info.versionName,
                    onUpdate = onOpenSettings,
                    onDismiss = onDismissUpdate
                )
            }
        }
        if (goal == Goal.PREGNANCY) {
            item {
                PregnancyCard(
                    profile = state.profile,
                    prediction = prediction,
                    logs = allLogs,
                    onOpenSettings = onOpenSettings
                )
            }
            item {
                DailyLogPromptCard(
                    todayLog = todayLog,
                    onOpenLog = { onOpenLog(today) },
                    onLogPastPeriod = { showPastDialog = true }
                )
            }
            if (!simpleMode) {
                item { PredictionBasisCard(prediction) }
            }
        } else {
            item {
                HeroCard(
                    prediction = prediction,
                    goal = goal
                )
            }
            if (!simpleMode) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CountdownCard(
                            label = "Next period",
                            headline = if (prediction.isLate) DateMath.formatDays(prediction.lateDays) + " late" else DateMath.formatCountdown(prediction.daysUntilNextPeriod),
                            dateText = "Estimate " + DateMath.formatDayMonth(prediction.nextPeriodEarliest) + " – " +
                                DateMath.formatDayMonth(prediction.nextPeriodLatest),
                            accent = WillowColors.Rose,
                            modifier = Modifier.weight(1f)
                        )
                        if (goal.showsFertility) {
                            val ovulationHeadline = when {
                                prediction.daysUntilOvulation > 1L -> "in ${prediction.daysUntilOvulation} days"
                                prediction.daysUntilOvulation == 1L -> "tomorrow"
                                prediction.daysUntilOvulation == 0L -> "today"
                                else -> "${-prediction.daysUntilOvulation} days ago"
                            }
                            CountdownCard(
                                label = "Ovulation",
                                headline = ovulationHeadline,
                                dateText = "Estimate " + DateMath.formatDayMonth(prediction.ovulationEarliest) + " – " +
                                    DateMath.formatDayMonth(prediction.ovulationLatest),
                                accent = WillowColors.Sage,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (goal.showsFertility) {
                    item { FertileWindowCard(prediction, goal) }
                }
                if (goal == Goal.CONTRACEPTION_ONLY) {
                    item { ContraceptionNoteCard() }
                }
            }
            item {
                DailyLogPromptCard(
                    todayLog = todayLog,
                    onOpenLog = { onOpenLog(today) },
                    onLogPastPeriod = { showPastDialog = true }
                )
            }
            if (!simpleMode) {
                if (goal == Goal.PERIMENOPAUSE) {
                    item { PerimenopauseCard(prediction, allLogs, onOpenPatterns = onOpenPatterns) }
                } else {
                    item { TipCard(prediction) }
                }
                item { PredictionBasisCard(prediction) }
                item {
                    CycleLengthSourceCard(
                        prediction = prediction,
                        onSetLearnFromHistory = onSetLearnFromHistory
                    )
                }
                item { MyCyclesCard(prediction, onOpenCalendar = onOpenCalendar, onOpenCycles = onOpenCycles) }
            }
        }
        item {
            Text(
                text = "Willow predictions are estimates based on the dates you log. They are not medical advice, and Willow is not contraception.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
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
}

@Composable
private fun UpdateBanner(
    versionName: String,
    onUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    WillowCard(containerColor = WillowColors.PlumSoft, contentPadding = PaddingValues(16.dp)) {
        SectionLabel(text = "Update available", color = WillowColors.Plum)
        Text(
            text = "Willow $versionName is ready.",
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            text = "Open Settings and tap Check for updates to download and install it.",
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 2.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) { Text("Not now") }
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = onUpdate, shape = CircleShape) { Text("Update") }
        }
    }
}

@Composable
private fun TodayHeader(today: LocalDate) {
    val hour = LocalTime.now().hour
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LogoMark(modifier = Modifier.size(38.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Willow",
            style = MaterialTheme.typography.headlineSmall,
            color = WillowColors.Ink,
            modifier = Modifier.weight(1f)
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(text = greeting, style = MaterialTheme.typography.labelLarge, color = WillowColors.Plum)
            Text(
                text = "${DateMath.formatLong(today)} ${today.year}",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted
            )
        }
    }
}

@Composable
private fun HeroCard(prediction: CyclePrediction, goal: Goal) {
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
            Spacer(modifier = Modifier.weight(1f))
            if (goal.showsFertility) {
                Text(
                    text = "Chance of pregnancy: ${prediction.chance.label}",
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
            RingLegendItem(WillowColors.Rose, filled = true, label = "Period")
            if (goal.showsFertility) {
                RingLegendItem(WillowColors.SageSoft, filled = true, label = "Fertile")
                RingLegendItem(WillowColors.Sage, filled = false, label = "Ovulation")
            }
        }
        if (goal == Goal.TRYING_TO_CONCEIVE) {
            val message = if (prediction.chance == PregnancyChance.HIGH) {
                "Today is inside your estimated fertile window. Trying every 1–2 days gives the best chance."
            } else {
                "Your fertile window is estimated as ${DateMath.formatRange(prediction.fertileEarliest, prediction.fertileLatest)}."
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
        }
    }
}

@Composable
private fun PhasePill(phase: Phase) {
    val (background, foreground) = when (phase) {
        Phase.PERIOD -> WillowColors.RoseSoft to WillowColors.Rose
        Phase.FOLLICULAR -> WillowColors.Sand to WillowColors.Plum
        Phase.OVULATION -> WillowColors.SageSoft to WillowColors.Sage
        Phase.LUTEAL -> WillowColors.AmberSoft to WillowColors.Amber
    }
    Surface(color = background, shape = CircleShape) {
        Text(
            text = "${phase.label} phase",
            style = MaterialTheme.typography.labelLarge,
            color = foreground,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun RingLegendItem(color: Color, filled: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LegendDot(color = color, filled = filled)
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
    }
}

@Composable
private fun CountdownCard(
    label: String,
    headline: String,
    dateText: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    WillowCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        SectionLabel(text = label, color = accent)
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

@Composable
private fun FertileWindowCard(prediction: CyclePrediction, goal: Goal) {
    WillowCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(WillowColors.SageSoft),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(WillowColors.Sage))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel(text = "Fertile window · estimate", color = WillowColors.Sage)
                Text(
                    text = DateMath.formatRange(prediction.fertileEarliest, prediction.fertileLatest),
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink
                )
                Text(
                    text = "Most likely ${DateMath.formatRange(prediction.fertileStart, prediction.fertileEnd)} · " +
                        "ovulation estimated around ${DateMath.formatLong(prediction.ovulation)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
            }
            Surface(color = WillowColors.Sand, shape = CircleShape) {
                Text(
                    text = "${prediction.chance.label} chance (est.)",
                    style = MaterialTheme.typography.labelMedium,
                    color = WillowColors.Plum,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        Text(
            text = if (goal == Goal.TRYING_TO_CONCEIVE) {
                "Most fertile days are the three days before ovulation and ovulation day itself. " +
                    "This is an estimate, not contraception."
            } else {
                "Fertile days are an estimate from your logged dates. They are never certain, and Willow is not contraception."
            },
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyLogPromptCard(todayLog: DayLog?, onOpenLog: () -> Unit, onLogPastPeriod: () -> Unit) {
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
                SectionLabel(text = "Daily log")
                Text(
                    text = if (logged) "Today's log" else "How are you today?",
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink
                )
                Text(
                    text = if (logged) "Tap to change anything you logged." else "Log your flow, mood and symptoms in under a minute.",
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
                val chips = buildList {
                    todayLog.flow?.let { add(it.label + " flow") }
                    todayLog.symptoms.forEach { add(it) }
                    todayLog.moods.forEach { add(it) }
                    todayLog.discharge?.let { add("$it discharge") }
                    todayLog.sex?.let { add("Sex: $it") }
                    (todayLog.waterMl ?: 0).takeIf { it > 0 }?.let { add(LogOptions.waterLitres(it)) }
                    todayLog.temperatureC?.let { add("$it °C") }
                    todayLog.weightKg?.let { add("$it kg") }
                    if (todayLog.note.isNotBlank()) add("Note added")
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
                            text = "+${chips.size - 8} more",
                            style = MaterialTheme.typography.labelMedium,
                            color = WillowColors.Muted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onOpenLog,
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Text(if (logged) "Edit today's log" else "Log today")
            }
            FilledTonalButton(
                onClick = onOpenLog,
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Text("Log period")
            }
        }
        TextButton(
            onClick = onLogPastPeriod,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
        ) {
            Text("Log past period")
        }
    }
}

@Composable
private fun TipCard(prediction: CyclePrediction) {
    val tip = Tips.forPhase(prediction.phase, prediction.today)
    val (background, foreground) = when (prediction.phase) {
        Phase.PERIOD -> WillowColors.RoseSoft to WillowColors.Rose
        Phase.FOLLICULAR -> WillowColors.Sand to WillowColors.Plum
        Phase.OVULATION -> WillowColors.SageSoft to WillowColors.Sage
        Phase.LUTEAL -> WillowColors.AmberSoft to WillowColors.Amber
    }
    WillowCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(background),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = foreground)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel(text = "Daily tip · ${prediction.phase.label} phase")
                Text(
                    text = tip.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink
                )
            }
        }
        Text(
            text = tip.body,
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

@Composable
private fun MyCyclesCard(
    prediction: CyclePrediction,
    onOpenCalendar: () -> Unit,
    onOpenCycles: () -> Unit
) {
    val insights = prediction.insights
    WillowCard(modifier = Modifier.clickable(onClick = onOpenCycles)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "My cycles",
                style = MaterialTheme.typography.titleLarge,
                color = WillowColors.Ink,
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = when (insights.isRegular) {
                    true -> WillowColors.SageSoft
                    false -> WillowColors.AmberSoft
                    null -> WillowColors.Sand
                },
                shape = CircleShape
            ) {
                Text(
                    text = when (insights.isRegular) {
                        true -> "Regular"
                        false -> "Varies"
                        null -> "Getting started"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = when (insights.isRegular) {
                        true -> WillowColors.Sage
                        false -> WillowColors.Amber
                        null -> WillowColors.Plum
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CycleStat(
                value = "${prediction.effectiveCycleLength} d",
                label = "Avg cycle",
                caption = if (prediction.usingHistory) "from logs" else "your setting"
            )
            CycleStat(
                value = "${prediction.effectivePeriodLength} d",
                label = "Avg period",
                caption = if (prediction.usingHistory) "from logs" else "your setting"
            )
            CycleStat(
                value = insights.variationDays?.let { "±$it d" } ?: "–",
                label = "Variation",
                caption = if (insights.variationDays != null) "max − min" else "needs 2 cycles"
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onOpenCalendar) { Text("Open calendar") }
            TextButton(onClick = onOpenCycles) { Text("View cycle history") }
        }
    }
}

@Composable
private fun CycleStat(value: String, label: String, caption: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = WillowColors.Plum
        )
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = WillowColors.Ink, fontWeight = FontWeight.SemiBold)
        Text(text = caption, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
    }
}

/** Simple mode: every extra screen sits behind this one button. */
@Composable
private fun SimpleMoreCard(onOpenMore: () -> Unit) {
    WillowCard(containerColor = WillowColors.PlumSoft, contentPadding = PaddingValues(16.dp)) {
        Text("More screens", style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
        Text(
            text = "Calendar, Cycles, Patterns, Learn, Help and Diagnostics are here.",
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 2.dp)
        )
        Button(
            onClick = onOpenMore,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
        ) {
            Text("Open More")
        }
    }
}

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
