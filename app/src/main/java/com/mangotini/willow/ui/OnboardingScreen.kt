package com.mangotini.willow.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.CycleProfile
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.CycleRegularity
import com.mangotini.willow.domain.LogOptions
import com.mangotini.willow.domain.OnboardingAnswers
import com.mangotini.willow.domain.OnboardingCondition
import com.mangotini.willow.domain.OnboardingContraception
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.LogoMark
import com.mangotini.willow.ui.components.PickerCalendar
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.Stepper
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.time.YearMonth

private const val PAGE_COUNT = 7

@Composable
fun OnboardingScreen(
    onFinish: (Goal, LocalDate, Int, Int) -> Unit,
    onFinishWithAnswers: ((OnboardingAnswers) -> Unit)? = null
) {
    val today = remember { LocalDate.now() }
    var page by rememberSaveable { mutableStateOf(0) }
    var goalName by rememberSaveable { mutableStateOf(Goal.TRACK_CYCLE.name) }
    var lastStartText by rememberSaveable { mutableStateOf(today.minusDays(9).toString()) }
    var cycleLength by rememberSaveable { mutableStateOf(28) }
    var periodLength by rememberSaveable { mutableStateOf(5) }
    var ageConfirmed by rememberSaveable { mutableStateOf(false) }
    var regularityName by rememberSaveable { mutableStateOf(CycleRegularity.UNSURE.name) }
    var contraceptionName by rememberSaveable { mutableStateOf(OnboardingContraception.PREFER_NOT_TO_SAY.name) }
    var conditionIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var baselineIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var pickerMonthText by rememberSaveable {
        mutableStateOf(YearMonth.from(LocalDate.parse(lastStartText)).toString())
    }

    val goal = Goal.fromName(goalName)
    val lastStart = LocalDate.parse(lastStartText)
    val pickerMonth = YearMonth.parse(pickerMonthText)
    val preview = remember(lastStart, cycleLength, periodLength, today) {
        CyclePredictor.predict(
            CycleProfile(lastStart, cycleLength, periodLength),
            emptyList(),
            today
        )
    }

    BackHandler(enabled = page > 0) { page-- }

    Scaffold(
        containerColor = WillowColors.Cream,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 20.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (page > 0) {
                    IconButton(onClick = { page-- }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = WillowColors.Ink
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.onboard_step_of, page + 1, PAGE_COUNT),
                    style = MaterialTheme.typography.labelLarge,
                    color = WillowColors.Muted
                )
            }
            LinearProgressIndicator(
                progress = { (page + 1) / PAGE_COUNT.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .height(5.dp)
                    .clip(CircleShape),
                color = WillowColors.Plum,
                trackColor = WillowColors.PlumSoft
            )

            Box(modifier = Modifier.weight(1f)) {
                when (page) {
                    0 -> AgeGatePage(confirmed = ageConfirmed, onConfirm = { ageConfirmed = it })
                    1 -> GoalPage(goal = goal, onGoal = { goalName = it.name })
                    2 -> DatePage(
                        today = today,
                        month = pickerMonth,
                        onMonthChange = { pickerMonthText = it.toString() },
                        selected = lastStart,
                        onSelect = { lastStartText = it.toString() }
                    )
                    3 -> LengthPage(
                        cycleLength = cycleLength,
                        periodLength = periodLength,
                        onCycleLength = { cycleLength = it },
                        onPeriodLength = { periodLength = it },
                        nextPeriod = preview.nextPeriodStart
                    )
                    4 -> AboutYouPage(
                        regularityName = regularityName,
                        onRegularity = { regularityName = it.name },
                        contraceptionName = contraceptionName,
                        onContraception = { contraceptionName = it.name },
                        conditionIds = conditionIds,
                        onToggleCondition = { id ->
                            conditionIds = if (id in conditionIds) conditionIds - id else conditionIds + id
                        }
                    )
                    5 -> BaselineSymptomsPage(
                        selected = baselineIds,
                        onToggle = { name ->
                            baselineIds = if (name in baselineIds) baselineIds - name else baselineIds + name
                        }
                    )
                    else -> SummaryPage(goal = goal, preview = preview, lastStart = lastStart)
                }
            }

            Button(
                onClick = {
                    if (page < PAGE_COUNT - 1) {
                        page++
                    } else if (onFinishWithAnswers != null) {
                        onFinishWithAnswers(
                            OnboardingAnswers(
                                goal = goal,
                                lastPeriodStart = lastStart,
                                cycleLength = cycleLength,
                                periodLength = periodLength,
                                ageConfirmed = ageConfirmed,
                                regularity = CycleRegularity.entries.firstOrNull { it.name == regularityName } ?: CycleRegularity.UNSURE,
                                contraception = OnboardingContraception.fromName(contraceptionName),
                                conditions = conditionIds.mapNotNull { id -> OnboardingCondition.entries.firstOrNull { it.id == id } }.toSet(),
                                baselineSymptoms = baselineIds.toSet()
                            )
                        )
                    } else {
                        onFinish(goal, lastStart, cycleLength, periodLength)
                    }
                },
                enabled = page != 0 || ageConfirmed,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .height(54.dp)
            ) {
                Text(
                    when (page) {
                        0 -> stringResource(R.string.onboard_get_started)
                        6 -> stringResource(R.string.onboard_start_using)
                        else -> stringResource(R.string.action_continue)
                    }
                )
            }
        }
    }
}

@Composable
private fun GoalPage(goal: Goal, onGoal: (Goal) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        LogoMark(modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge,
            color = WillowColors.Plum
        )
        Text(
            text = stringResource(R.string.onboard_tagline),
            style = MaterialTheme.typography.headlineSmall,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            text = stringResource(R.string.onboard_intro),
            style = MaterialTheme.typography.bodyLarge,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 10.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PromiseChip(stringResource(R.string.onboard_promise_no_account))
            PromiseChip(stringResource(R.string.onboard_promise_offline))
            PromiseChip(stringResource(R.string.onboard_promise_no_ads))
        }

        SectionLabel(
            text = stringResource(R.string.onboard_goal_question),
            modifier = Modifier.padding(top = 26.dp, bottom = 8.dp),
            color = WillowColors.Plum
        )
        Goal.entries.forEach { option ->
            GoalOption(option = option, selected = goal == option, onClick = { onGoal(option) })
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun PromiseChip(text: String) {
    Surface(color = WillowColors.Sand, shape = CircleShape) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = WillowColors.Plum,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun GoalOption(option: Goal, selected: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.large
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) WillowColors.PlumSoft else Color.White)
            .border(if (selected) 2.dp else 1.dp, if (selected) WillowColors.Plum else WillowColors.Line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = WillowColors.Plum)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(text = option.title, style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
            Text(text = option.description, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
        }
    }
}

@Composable
private fun DatePage(
    today: LocalDate,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(
            text = stringResource(R.string.onboard_last_period_title),
            style = MaterialTheme.typography.headlineMedium,
            color = WillowColors.Ink
        )
        Text(
            text = stringResource(R.string.onboard_last_period_body),
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 6.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        WillowCard(contentPadding = PaddingValues(12.dp)) {
            PickerCalendar(
                month = month,
                onMonthChange = onMonthChange,
                selected = selected,
                onSelect = onSelect,
                maxDate = today
            )
        }
        Surface(
            color = WillowColors.PlumSoft,
            shape = CircleShape,
            modifier = Modifier.padding(top = 14.dp)
        ) {
            Text(
                text = stringResource(R.string.onboard_selected, DateMath.formatFull(selected)),
                style = MaterialTheme.typography.labelLarge,
                color = WillowColors.PlumDark,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun LengthPage(
    cycleLength: Int,
    periodLength: Int,
    onCycleLength: (Int) -> Unit,
    onPeriodLength: (Int) -> Unit,
    nextPeriod: LocalDate
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(
            text = stringResource(R.string.onboard_usual_cycle),
            style = MaterialTheme.typography.headlineMedium,
            color = WillowColors.Ink
        )
        Text(
            text = stringResource(R.string.onboard_usual_cycle_body),
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 6.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        WillowCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.onboard_cycle_length),
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = stringResource(R.string.onboard_cycle_length_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
                Stepper(
                    value = pluralStringResource(R.plurals.onboard_days, cycleLength, cycleLength),
                    onDecrease = { onCycleLength((cycleLength - 1).coerceAtLeast(CyclePredictor.MIN_CYCLE_LENGTH)) },
                    onIncrease = { onCycleLength((cycleLength + 1).coerceAtMost(CyclePredictor.MAX_CYCLE_LENGTH)) },
                    canDecrease = cycleLength > CyclePredictor.MIN_CYCLE_LENGTH,
                    canIncrease = cycleLength < CyclePredictor.MAX_CYCLE_LENGTH
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        WillowCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.onboard_period_length),
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = stringResource(R.string.onboard_period_length_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
                Stepper(
                    value = pluralStringResource(R.plurals.onboard_days, periodLength, periodLength),
                    onDecrease = { onPeriodLength((periodLength - 1).coerceAtLeast(CyclePredictor.MIN_PERIOD_LENGTH)) },
                    onIncrease = { onPeriodLength((periodLength + 1).coerceAtMost(CyclePredictor.MAX_PERIOD_LENGTH)) },
                    canDecrease = periodLength > CyclePredictor.MIN_PERIOD_LENGTH,
                    canIncrease = periodLength < CyclePredictor.MAX_PERIOD_LENGTH
                )
            }
        }
        Surface(
            color = WillowColors.SageSoft,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
        ) {
            Text(
                text = stringResource(R.string.onboard_next_period_note, DateMath.formatFull(nextPeriod)),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF0E3B31),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun SummaryPage(goal: Goal, preview: com.mangotini.willow.domain.CyclePrediction, lastStart: LocalDate) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LogoMark(modifier = Modifier.size(56.dp))
        Text(
            text = stringResource(R.string.onboard_all_set),
            style = MaterialTheme.typography.headlineLarge,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = stringResource(R.string.onboard_all_set_body),
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
        )
        WillowCard {
            SummaryRow(stringResource(R.string.onboard_summary_goal), goal.title)
            SummaryRow(stringResource(R.string.onboard_summary_last_start), DateMath.formatFull(lastStart))
            SummaryRow(
                stringResource(R.string.onboard_summary_cycle_length),
                pluralStringResource(R.plurals.onboard_days, preview.effectiveCycleLength, preview.effectiveCycleLength)
            )
            SummaryRow(
                stringResource(R.string.onboard_summary_period_length),
                pluralStringResource(R.plurals.onboard_days, preview.effectivePeriodLength, preview.effectivePeriodLength)
            )
            SummaryRow(stringResource(R.string.onboard_summary_next_period), DateMath.formatFull(preview.nextPeriodStart))
            SummaryRow(stringResource(R.string.onboard_summary_ovulation), DateMath.formatFull(preview.ovulation))
            SummaryRow(stringResource(R.string.onboard_summary_fertile), DateMath.formatRange(preview.fertileStart, preview.fertileEnd))
        }
        Surface(
            color = WillowColors.AmberSoft,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
        ) {
            Text(
                text = stringResource(R.string.onboard_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Ink,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Muted,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = WillowColors.Ink
        )
    }
}


@Composable
private fun AgeGatePage(confirmed: Boolean, onConfirm: (Boolean) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.onboard_age_title),
            style = MaterialTheme.typography.headlineLarge,
            color = WillowColors.Ink
        )
        Text(
            text = stringResource(R.string.onboard_age_body),
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Muted
        )
        ChoiceChip(
            label = stringResource(R.string.onboard_age_yes),
            selected = confirmed,
            onClick = { onConfirm(true) }
        )
        ChoiceChip(
            label = stringResource(R.string.onboard_age_no),
            selected = !confirmed,
            onClick = { onConfirm(false) }
        )
        if (!confirmed) {
            Text(
                text = stringResource(R.string.onboard_age_under),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutYouPage(
    regularityName: String,
    onRegularity: (CycleRegularity) -> Unit,
    contraceptionName: String,
    onContraception: (OnboardingContraception) -> Unit,
    conditionIds: List<String>,
    onToggleCondition: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.onboard_about_title),
            style = MaterialTheme.typography.headlineLarge,
            color = WillowColors.Ink
        )
        Text(
            text = stringResource(R.string.onboard_about_body),
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Muted
        )
        SectionLabel(text = stringResource(R.string.onboard_regularity_title), color = WillowColors.Plum)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CycleRegularity.entries.forEach { option ->
                ChoiceChip(
                    label = option.label,
                    selected = regularityName == option.name,
                    onClick = { onRegularity(option) }
                )
            }
        }
        SectionLabel(text = stringResource(R.string.onboard_contraception_title), color = WillowColors.Plum)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OnboardingContraception.entries.forEach { option ->
                ChoiceChip(
                    label = option.label,
                    selected = contraceptionName == option.name,
                    onClick = { onContraception(option) }
                )
            }
        }
        SectionLabel(text = stringResource(R.string.onboard_conditions_title), color = WillowColors.Plum)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OnboardingCondition.entries.forEach { option ->
                ChoiceChip(
                    label = option.label,
                    selected = option.id in conditionIds,
                    onClick = { onToggleCondition(option.id) }
                )
            }
        }
        Text(
            text = stringResource(R.string.onboard_prefer_note),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BaselineSymptomsPage(selected: List<String>, onToggle: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.onboard_baseline_title),
            style = MaterialTheme.typography.headlineLarge,
            color = WillowColors.Ink
        )
        Text(
            text = stringResource(R.string.onboard_baseline_body),
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Muted
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LogOptions.symptoms.forEach { symptom ->
                ChoiceChip(
                    label = symptom,
                    selected = symptom in selected,
                    onClick = { onToggle(symptom) }
                )
            }
        }
    }
}
