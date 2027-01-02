package com.mangotini.willow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.domain.CustomEntry
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.LogOptions
import com.mangotini.willow.domain.PatternFinding
import com.mangotini.willow.domain.PatternsFindings
import com.mangotini.willow.domain.SymptomsPhaseTable
import com.mangotini.willow.domain.TrendCount
import com.mangotini.willow.domain.TrendPoint
import com.mangotini.willow.domain.Trends
import com.mangotini.willow.text.AppStrings
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.components.WillowRow
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.util.Locale

/**
 * Patterns: specific, data-backed findings from the logged cycles and days (numbers, basis and
 * a plain sentence for each), the findings that need more data, and the simple offline charts
 * folded behind one tap. Nothing here uses the network.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatternsScreen(
    logs: List<DayLog>,
    prediction: CyclePrediction,
    onBack: () -> Unit,
    customEntries: List<CustomEntry> = emptyList()
) {
    val report = remember(logs, prediction) { PatternsFindings.build(prediction, logs) }
    val findings = report.findings
    val needs = report.needs
    var showAllFindings by rememberSaveable { mutableStateOf(false) }
    var showNeeds by rememberSaveable { mutableStateOf(false) }
    var showMoreTrends by rememberSaveable { mutableStateOf(false) }
    var showVitals by rememberSaveable { mutableStateOf(false) }
    val topCount = 3
    val visibleFindings = if (showAllFindings) findings else findings.take(topCount)
    val extraFindings = (findings.size - topCount).coerceAtLeast(0)

    val hasTemperature = logs.any { (it.temperatureC ?: it.temperatureEveningC)?.let { v -> v > 0 } == true }
    val hasWeight = logs.any { it.weightKg != null && it.weightKg > 0.0 }

    val variation = prediction.insights
    val hasVariation = variation.variationDays != null
    val sleepPoints = remember(logs) { Trends.sleepPoints(logs) }
    val exercisePoints = remember(logs) { Trends.exercisePoints(logs) }
    val headache = remember(logs) { Trends.severityCounts(logs) { it.headache } }
    val backPain = remember(logs) { Trends.severityCounts(logs) { it.backPain } }
    val tenderness = remember(logs) { Trends.severityCounts(logs) { it.breastTenderness } }
    val hasPain = Trends.severityDays(logs) { it.headache } + Trends.severityDays(logs) { it.backPain } +
        Trends.severityDays(logs) { it.breastTenderness } > 0
    val cravings = Trends.countOptions(logs) { it.cravings }.map { TrendCount(LogOptions.cravingsLabel(it.label), it.count) }
    val appetite = Trends.countOptions(logs) { it.appetite }.map { TrendCount(LogOptions.appetiteLabel(it.label), it.count) }
    val hasCravings = cravings.isNotEmpty() || appetite.isNotEmpty()
    val skin = Trends.countOptions(logs) { it.skin }.map { TrendCount(LogOptions.skinLabel(it.label), it.count) }
    val digestion = Trends.countOptions(logs) { it.digestion }.map { TrendCount(LogOptions.digestionLabel(it.label), it.count) }
    val libido = Trends.countOptions(logs) { it.libido }.map { TrendCount(LogOptions.libidoLabel(it.label), it.count) }
    val hasBody = skin.isNotEmpty() || digestion.isNotEmpty() || libido.isNotEmpty()
    val signs = Trends.menopauseSignCounts(logs).map { TrendCount(LogOptions.menopauseSignLabel(it.label), it.count) }
    val hasSigns = signs.isNotEmpty()
    // Every logged symptom and mood, built-in and custom, counted by day.
    val symptomCounts = remember(logs, customEntries) { Trends.symptomCounts(logs) }
    val moodCounts = remember(logs, customEntries) { Trends.moodCounts(logs) }
    val hasSymptomsOrMoods = symptomCounts.isNotEmpty() || moodCounts.isNotEmpty()
    val hasMoreTrends = hasVariation || sleepPoints.isNotEmpty() || exercisePoints.isNotEmpty() ||
        hasPain || hasCravings || hasBody || hasSigns || hasSymptomsOrMoods

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = WillowColors.Ink
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        stringResource(R.string.patterns_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        stringResource(R.string.patterns_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }

        // ------------------------------------------------------------------ Findings heading
        item {
            Text(
                text = stringResource(R.string.patterns_findings_title),
                style = MaterialTheme.typography.titleLarge,
                color = WillowColors.Ink,
                modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() }
            )
            Text(
                text = stringResource(R.string.patterns_findings_sub),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        if (findings.isEmpty()) {
            item {
                WillowCard {
                    SectionLabel(text = stringResource(R.string.patterns_needs_toggle), color = WillowColors.Plum)
                    Text(
                        text = stringResource(R.string.patterns_findings_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    if (needs.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.patterns_needs_sub),
                            style = MaterialTheme.typography.titleSmall,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                        needs.forEach { need ->
                            Text(
                                text = "• ${need.text}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        items(visibleFindings, key = { it.id }) { finding ->
            FindingCard(finding = finding)
        }

        if (extraFindings > 0) {
            item {
                TextButton(
                    onClick = { showAllFindings = !showAllFindings },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (showAllFindings) {
                            stringResource(R.string.patterns_fewer_findings)
                        } else {
                            stringResource(R.string.patterns_more_findings, extraFindings)
                        },
                        color = WillowColors.Plum
                    )
                }
            }
        }

        // ------------------------------------------------------------------ Complete check-ins
        item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.patterns_checkin_label), color = WillowColors.Plum)
                Text(
                    text = stringResource(R.string.patterns_checkin_body, report.completeDays, report.partialDays),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    text = stringResource(R.string.patterns_missing_days_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // ------------------------------------------------------------------ Symptoms by phase table
        if (report.phaseTable.rows.isNotEmpty()) {
            item {
                SymptomsPhaseCard(table = report.phaseTable)
            }
        }

        // ------------------------------------------------------------------ Needs more data
        if (findings.isNotEmpty() && needs.isNotEmpty()) {
            item {
                WillowCard(
                    modifier = Modifier.heightIn(min = 56.dp).clickable { showNeeds = !showNeeds },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.patterns_needs_toggle),
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (showNeeds) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = WillowColors.Muted
                        )
                    }
                }
            }
            if (showNeeds) {
                item {
                    WillowCard {
                        Text(
                            text = stringResource(R.string.patterns_needs_sub),
                            style = MaterialTheme.typography.titleSmall,
                            color = WillowColors.Ink
                        )
                        needs.forEach { need ->
                            Text(
                                text = "• ${need.text}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------------ More trends (folded)
        if (hasMoreTrends) {
            item {
                WillowCard(
                    modifier = Modifier.heightIn(min = 56.dp).clickable { showMoreTrends = !showMoreTrends },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.patterns_more_trends),
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (showMoreTrends) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = WillowColors.Muted
                        )
                    }
                }
            }
            if (showMoreTrends) {
                if (hasSymptomsOrMoods) {
                    item(key = "trend_symptoms_moods") {
                        WillowCard {
                            CountBlock(
                                title = stringResource(R.string.patterns_trends_symptoms_title),
                                items = symptomCounts,
                                emptyText = stringResource(R.string.patterns_trends_none)
                            )
                            CountBlock(
                                title = stringResource(R.string.patterns_trends_moods_title),
                                items = moodCounts,
                                emptyText = stringResource(R.string.patterns_trends_none),
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }
                }
                if (hasVariation) {
                    item(key = "trend_variation") {
                        WillowCard {
                            SectionLabel(text = stringResource(R.string.patterns_variation_label), color = WillowColors.Plum)
                            Text(
                                text = pluralStringResource(
                                    R.plurals.patterns_variation_body,
                                    variation.variationDays!!,
                                    variation.variationDays
                                ),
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
                }
                if (sleepPoints.isNotEmpty()) {
                    item(key = "trend_sleep") {
                        WillowCard {
                            SectionLabel(text = stringResource(R.string.patterns_sleep_label), color = WillowColors.Plum)
                            Text(
                                text = Trends.averageSleep(logs)?.let {
                                    stringResource(R.string.patterns_sleep_average, formatOne(it))
                                } ?: stringResource(R.string.patterns_sleep_none),
                                style = MaterialTheme.typography.titleMedium,
                                color = WillowColors.Ink,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            BarChart(points = sleepPoints, maxValue = 12f, color = WillowColors.Plum, valueLabel = { formatOne(it.toDouble()) })
                        }
                    }
                }
                if (exercisePoints.isNotEmpty()) {
                    item(key = "trend_exercise") {
                        WillowCard {
                            SectionLabel(text = stringResource(R.string.patterns_exercise_label), color = WillowColors.Plum)
                            Text(
                                text = Trends.averageExercise(logs)?.let {
                                    stringResource(R.string.patterns_exercise_average, it)
                                } ?: stringResource(R.string.patterns_exercise_none),
                                style = MaterialTheme.typography.titleMedium,
                                color = WillowColors.Ink,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            BarChart(points = exercisePoints, maxValue = 120f, color = WillowColors.Sage, valueLabel = { it.toInt().toString() })
                        }
                    }
                }
                if (hasPain) {
                    item(key = "trend_pain") {
                        WillowCard {
                            SectionLabel(text = stringResource(R.string.patterns_pain_label), color = WillowColors.Plum)
                            Text(
                                text = stringResource(R.string.patterns_pain_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = WillowColors.Ink,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            SeverityBlock(stringResource(R.string.patterns_headache), headache, Trends.severityDays(logs) { it.headache })
                            SeverityBlock(stringResource(R.string.patterns_back_pain), backPain, Trends.severityDays(logs) { it.backPain })
                            SeverityBlock(stringResource(R.string.patterns_breast_tenderness), tenderness, Trends.severityDays(logs) { it.breastTenderness })
                        }
                    }
                }
                if (hasCravings) {
                    item(key = "trend_cravings") {
                        WillowCard {
                            SectionLabel(text = stringResource(R.string.patterns_cravings_appetite_label), color = WillowColors.Plum)
                            CountBlock(
                                title = stringResource(R.string.patterns_cravings),
                                items = cravings,
                                emptyText = stringResource(R.string.patterns_cravings_empty)
                            )
                            CountBlock(
                                title = stringResource(R.string.patterns_appetite),
                                items = appetite,
                                emptyText = stringResource(R.string.patterns_appetite_empty),
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }
                }
                if (hasBody) {
                    item(key = "trend_body") {
                        WillowCard {
                            SectionLabel(text = stringResource(R.string.patterns_body_label), color = WillowColors.Plum)
                            CountBlock(
                                title = stringResource(R.string.patterns_skin),
                                items = skin,
                                emptyText = stringResource(R.string.patterns_skin_empty)
                            )
                            CountBlock(
                                title = stringResource(R.string.patterns_digestion),
                                items = digestion,
                                emptyText = stringResource(R.string.patterns_digestion_empty),
                                modifier = Modifier.padding(top = 12.dp)
                            )
                            CountBlock(
                                title = stringResource(R.string.patterns_libido),
                                items = libido,
                                emptyText = stringResource(R.string.patterns_libido_empty),
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }
                }
                if (hasSigns) {
                    item(key = "trend_signs") {
                        WillowCard {
                            SectionLabel(text = stringResource(R.string.patterns_signs_label), color = WillowColors.Plum)
                            CountBlock(
                                title = stringResource(R.string.patterns_signs_title),
                                items = signs,
                                emptyText = stringResource(R.string.patterns_signs_empty)
                            )
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------------ Vitals (moved from Charts)
        if (hasTemperature || hasWeight) {
            item {
                WillowCard(
                    modifier = Modifier.heightIn(min = 56.dp).clickable { showVitals = !showVitals },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.patterns_vitals),
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (showVitals) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = WillowColors.Muted
                        )
                    }
                }
            }
            if (showVitals) {
                if (hasTemperature) {
                    item { TemperatureChart(logs = logs) }
                }
                if (hasWeight) {
                    item { WeightChart(logs = logs) }
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 6.dp)) {
                Text(
                    text = stringResource(R.string.patterns_footer_findings),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
                Text(
                    text = stringResource(R.string.patterns_missing_days_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FindingCard(finding: PatternFinding) {
    WillowCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel(text = finding.label, color = WillowColors.Plum, modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.patterns_confidence_label, finding.confidence.label),
                style = MaterialTheme.typography.labelMedium,
                color = WillowColors.Plum
            )
        }
        Text(
            text = finding.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            text = finding.meaning,
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 4.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            finding.numbers.forEach { number ->
                Column {
                    Text(
                        text = number.value,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = WillowColors.Plum
                    )
                    Text(
                        text = number.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }
        Text(
            text = finding.basis,
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 10.dp)
        )
        if (finding.why.isNotBlank()) {
            Text(
                text = stringResource(R.string.patterns_why_prefix, finding.why),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun SymptomsPhaseCard(table: SymptomsPhaseTable) {
    WillowCard {
        SectionLabel(text = stringResource(R.string.patterns_table_title), color = WillowColors.Plum)
        Text(
            text = stringResource(R.string.patterns_table_sub, table.completeDays),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Text(
                text = stringResource(R.string.patterns_table_symptom),
                style = MaterialTheme.typography.labelMedium,
                color = WillowColors.Muted,
                modifier = Modifier.weight(1.4f)
            )
            table.phaseLabels.forEachIndexed { index, label ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = WillowColors.Ink,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    val denominator = table.denominators.getOrElse(index) { 0 }
                    Text(
                        text = stringResource(R.string.patterns_table_denominator, denominator),
                        style = MaterialTheme.typography.labelSmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }
        table.rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.symptom,
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.weight(1.4f)
                )
                row.counts.forEach { count ->
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (count > 0) WillowColors.Ink else WillowColors.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun predictionsTip(prediction: CyclePrediction): String? {
    prediction.irregularNote?.let { return it }
    return when {
        prediction.certainty.label.isNotBlank() ->
            AppStrings.get(R.string.patterns_predictions_tip, prediction.certainty.label.lowercase(Locale.getDefault()))
        else -> null
    }
}

private fun formatOne(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)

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
                text = stringResource(R.string.patterns_showing_last, shown.size, points.size),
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
            text = if (days == 0) {
                stringResource(R.string.patterns_severity_none, title)
            } else {
                pluralStringResource(R.plurals.patterns_severity_days, days, title, days)
            },
            style = MaterialTheme.typography.titleSmall,
            color = WillowColors.Ink
        )
        counts.forEachIndexed { index, item ->
            CountRow(
                label = LogOptions.severityLabel(index + 1),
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
            text = count.toString(),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(start = 8.dp).width(24.dp)
        )
    }
}

// ====================================================================== Vitals charts (moved from Charts)

private data class VitalsBar(val label: String, val valueText: String, val fraction: Float, val color: Color)

private fun vitalsFmt(value: Float): String = String.format(Locale.getDefault(), "%.1f", value)

@Composable
private fun VitalsBarCard(title: String, bars: List<VitalsBar>, stats: List<String>) {
    WillowCard {
        SectionLabel(text = title)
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
private fun TemperatureChart(logs: List<DayLog>) {
    data class Reading(val date: LocalDate, val value: Double)
    val readings = logs.mapNotNull { log ->
        val value = log.temperatureC ?: log.temperatureEveningC
        if (value != null && value > 0) Reading(log.date, value) else null
    }.sortedBy { it.date }.takeLast(14)
    val bars = readings.mapIndexed { index, reading ->
        VitalsBar(
            label = DateMath.formatDayMonth(reading.date),
            valueText = vitalsFmt(reading.value.toFloat()),
            fraction = ((reading.value - 35.0).toFloat() / 5f).coerceIn(0.06f, 1f),
            color = if (index == readings.lastIndex) WillowColors.Plum else WillowColors.Rose
        )
    }
    val values = readings.map { it.value.toFloat() }
    val stats = if (values.isEmpty()) emptyList() else listOf(
        stringResource(R.string.charts_stat_average, vitalsFmt(values.average().toFloat())),
        stringResource(R.string.charts_stat_latest, vitalsFmt(values.last())),
        stringResource(R.string.charts_stat_count, values.size)
    )
    VitalsBarCard(
        title = stringResource(R.string.charts_temperature_title),
        bars = bars,
        stats = stats
    )
}

@Composable
private fun WeightChart(logs: List<DayLog>) {
    val points = logs.filter { it.weightKg != null && it.weightKg > 0.0 }
        .sortedBy { it.date }.takeLast(14)
    val values = points.mapNotNull { it.weightKg?.toFloat() }
    val low = values.minOrNull() ?: 0f
    val high = values.maxOrNull() ?: 1f
    val span = (high - low).takeIf { it > 0.1f } ?: 1f
    val bars = points.mapIndexed { index, log ->
        val value = log.weightKg?.toFloat() ?: 0f
        VitalsBar(
            label = DateMath.formatDayMonth(log.date),
            valueText = vitalsFmt(value),
            fraction = 0.25f + 0.7f * ((value - low) / span),
            color = if (index == points.lastIndex) WillowColors.Plum else WillowColors.Amber
        )
    }
    val stats = if (values.isEmpty()) emptyList() else listOf(
        stringResource(R.string.charts_stat_latest, vitalsFmt(values.last())),
        stringResource(R.string.charts_stat_average, vitalsFmt(values.average().toFloat())),
        stringResource(R.string.charts_stat_count, values.size)
    )
    VitalsBarCard(
        title = stringResource(R.string.charts_weight_title),
        bars = bars,
        stats = stats
    )
}
