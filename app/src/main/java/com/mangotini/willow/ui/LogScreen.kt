package com.mangotini.willow.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.LogOptions
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogScreen(
    state: WillowUiState,
    date: LocalDate,
    onBack: () -> Unit,
    onSave: (DayLog) -> Unit
) {
    val prediction = state.prediction ?: return
    val today = prediction.today
    val existing = state.logs[date]
    val isFuture = date.isAfter(today)
    val status = CyclePredictor.statusFor(prediction, date)

    var flow by remember(date) { mutableStateOf(existing?.flow) }
    var symptoms by remember(date) { mutableStateOf(existing?.symptoms ?: emptySet()) }
    var moods by remember(date) { mutableStateOf(existing?.moods ?: emptySet()) }
    var discharge by remember(date) { mutableStateOf(existing?.discharge) }
    var sex by remember(date) { mutableStateOf(existing?.sex) }
    var ovulationTest by remember(date) { mutableStateOf(existing?.ovulationTest) }
    var waterMl by remember(date) { mutableStateOf(existing?.waterMl ?: 0) }
    var tempText by remember(date) { mutableStateOf(existing?.temperatureC?.let { formatNumber(it) } ?: "") }
    var weightText by remember(date) { mutableStateOf(existing?.weightKg?.let { formatNumber(it) } ?: "") }
    var note by remember(date) { mutableStateOf(existing?.note ?: "") }

    val subtitle = buildString {
        status.cycleDay?.let { append("Cycle day $it") }
        status.phase?.let {
            if (isNotEmpty()) append(" · ")
            append("${it.label} phase")
        }
        if (existing?.isPeriodDay == true) append(" · Period day")
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        containerColor = WillowColors.Cream,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = DateMath.formatRelative(date, today),
                            style = MaterialTheme.typography.titleLarge,
                            color = WillowColors.Ink
                        )
                        if (subtitle.isNotEmpty()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = WillowColors.Ink
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WillowColors.Cream)
            )
        },
        bottomBar = {
            Surface(color = WillowColors.Cream) {
                Button(
                    onClick = {
                        onSave(
                            DayLog(
                                date = date,
                                flow = flow,
                                symptoms = symptoms,
                                moods = moods,
                                discharge = discharge,
                                sex = sex,
                                ovulationTest = ovulationTest,
                                waterMl = waterMl.takeIf { it > 0 },
                                temperatureC = tempText.toDoubleOrNull(),
                                weightKg = weightText.toDoubleOrNull(),
                                note = note.trim()
                            )
                        )
                    },
                    enabled = !isFuture,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .height(54.dp)
                ) {
                    Text(if (existing?.hasAnything == true) "Save changes" else "Save log")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isFuture) {
                item {
                    WillowCard(containerColor = WillowColors.AmberSoft) {
                        Text(
                            text = "This day is in the future",
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink
                        )
                        val extra = when {
                            status.isPredictedOvulation -> "Ovulation is predicted for this day."
                            status.isFertile -> "This day falls in your predicted fertile window."
                            status.isPredictedPeriod -> "This day falls in your predicted period."
                            else -> "You can log this day when it arrives."
                        }
                        Text(
                            text = extra,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            item {
                WillowCard {
                    SectionLabel(text = "Period", color = WillowColors.Rose)
                    Text(
                        text = "Flow",
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlowLevel.entries.forEach { level ->
                            ChoiceChip(
                                label = level.label,
                                selected = flow == level,
                                onClick = { flow = if (flow == level) null else level }
                            )
                        }
                    }
                    Text(
                        text = "Light, medium and heavy days count as period days and shape your cycle history. Spotting does not.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            item {
                WillowCard {
                    SectionLabel(text = "Symptoms")
                    Text(
                        text = "What are you feeling?",
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LogOptions.symptoms.forEach { symptom ->
                            ChoiceChip(
                                label = symptom,
                                selected = symptom in symptoms,
                                onClick = { symptoms = toggle(symptoms, symptom) }
                            )
                        }
                    }
                }
            }

            item {
                WillowCard {
                    SectionLabel(text = "Mood")
                    Text(
                        text = "How do you feel emotionally?",
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LogOptions.moods.forEach { mood ->
                            ChoiceChip(
                                label = mood,
                                selected = mood in moods,
                                onClick = { moods = toggle(moods, mood) }
                            )
                        }
                    }
                }
            }

            item {
                WillowCard {
                    SectionLabel(text = "Discharge")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LogOptions.discharge.forEach { option ->
                            ChoiceChip(
                                label = option,
                                selected = discharge == option,
                                onClick = { discharge = if (discharge == option) null else option }
                            )
                        }
                    }
                    Text(
                        text = "Clear, slippery discharge like raw egg white often appears near ovulation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            item {
                WillowCard {
                    SectionLabel(text = "Ovulation test")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LogOptions.ovulationTest.forEach { option ->
                            ChoiceChip(
                                label = option,
                                selected = ovulationTest == option,
                                onClick = { ovulationTest = if (ovulationTest == option) null else option }
                            )
                        }
                    }
                    Text(
                        text = "An LH test turns positive about 1 to 2 days before ovulation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            item {
                WillowCard {
                    SectionLabel(text = "Sex")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LogOptions.sex.forEach { option ->
                            ChoiceChip(
                                label = option,
                                selected = sex == option,
                                onClick = { sex = if (sex == option) null else option }
                            )
                        }
                    }
                }
            }

            item {
                WillowCard {
                    SectionLabel(text = "Water")
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = LogOptions.waterLitres(waterMl),
                                style = MaterialTheme.typography.titleLarge,
                                color = WillowColors.Ink
                            )
                            Text(
                                text = "${waterMl / LogOptions.WATER_STEP_ML} glasses · ${LogOptions.WATER_STEP_ML} ml each",
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { waterMl = (waterMl - LogOptions.WATER_STEP_ML).coerceAtLeast(0) },
                                enabled = waterMl > 0,
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(WillowColors.Sand)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Remove a glass", tint = WillowColors.Plum)
                            }
                            Spacer(modifier = Modifier.size(10.dp))
                            IconButton(
                                onClick = { waterMl = (waterMl + LogOptions.WATER_STEP_ML).coerceAtMost(LogOptions.WATER_MAX_ML) },
                                enabled = waterMl < LogOptions.WATER_MAX_ML,
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(WillowColors.Sand)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add a glass", tint = WillowColors.Plum)
                            }
                        }
                    }
                }
            }

            item {
                WillowCard {
                    SectionLabel(text = "Body")
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = tempText,
                            onValueChange = { input -> if (isDecimalInput(input)) tempText = input.replace(',', '.') },
                            label = { Text("Temperature") },
                            suffix = { Text("°C") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { input -> if (isDecimalInput(input)) weightText = input.replace(',', '.') },
                            label = { Text("Weight") },
                            suffix = { Text("kg") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                WillowCard {
                    SectionLabel(text = "Note")
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 1000) note = it },
                        placeholder = { Text("Anything you want to remember about today") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(WillowColors.Cream)
                )
            }
        }
    }
}

private fun toggle(set: Set<String>, value: String): Set<String> =
    if (value in set) set - value else set + value

private fun isDecimalInput(input: String): Boolean =
    input.length <= 6 &&
        input.all { it.isDigit() || it == '.' || it == ',' } &&
        input.count { it == '.' || it == ',' } <= 1

private fun formatNumber(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()

@Suppress("unused")
private fun formatForDisplay(value: Double): String = String.format(Locale.UK, "%.1f", value)
