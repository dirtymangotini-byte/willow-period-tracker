package com.mangotini.willow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.data.UserProfile
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.LogOptions
import com.mangotini.willow.domain.Pregnancy
import com.mangotini.willow.domain.Trends
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors

/**
 * Pregnancy mode card: current week, due date and the next logged antenatal appointment.
 * General information only, not medical advice.
 */
@Composable
fun PregnancyCard(
    profile: UserProfile,
    prediction: CyclePrediction,
    logs: List<DayLog>,
    onOpenSettings: () -> Unit,
    onOpenPregnancy: () -> Unit = onOpenSettings,
    onOpenWeekGuide: () -> Unit = onOpenSettings
) {
    val today = prediction.today
    // Use the saved due date, or work one out from the last logged period start.
    val dueDate = profile.pregnancyDueDate ?: Pregnancy.dueDateFor(prediction.cycleStart)
    val progress = Pregnancy.progress(dueDate, today) ?: return
    val appointment = Pregnancy.nextAppointment(logs, today)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WillowCard(contentPadding = PaddingValues(18.dp), containerColor = WillowColors.SageSoft) {
            SectionLabel(
                text = stringResource(R.string.pregnancy_label, progress.trimester),
                color = WillowColors.SageText,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = Pregnancy.weekLabel(progress),
                style = MaterialTheme.typography.headlineMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 4.dp)
            )
            val weekLabel = Pregnancy.weekLabel(progress)
            Text(
                text = stringResource(R.string.pregnancy_due, DateMath.formatFull(progress.dueDate), Pregnancy.dueText(progress)),
                style = MaterialTheme.typography.titleSmall,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 2.dp)
            )
            val weekFraction = (progress.week.toFloat() / 40f).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { weekFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .semantics { contentDescription = weekLabel },
                color = WillowColors.Sage,
                trackColor = Color.White
            )
            Text(
                text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_current_week_line, progress.week, com.mangotini.willow.domain.PregnancyWeeks.lineFor(progress.week)),
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 10.dp)
            )
            if (profile.pregnancyDueDate == null) {
                Text(
                    text = stringResource(R.string.pregnancy_due_from_period, DateMath.formatFull(prediction.cycleStart)),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            Text(
                text = stringResource(R.string.pregnancy_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        WillowCard {
            SectionLabel(
                text = stringResource(R.string.appointments_label),
                color = WillowColors.Plum,
                modifier = Modifier.semantics { heading() }
            )
            if (appointment != null) {
                Text(
                    text = stringResource(R.string.appointment_entry, DateMath.formatFull(appointment.date), appointment.appointment.orEmpty()),
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = stringResource(R.string.appointment_edit_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else {
                Text(
                    text = stringResource(R.string.appointment_none),
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = stringResource(R.string.appointment_add_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Button(
                onClick = onOpenPregnancy,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp)
            ) {
                Text(com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_details_open))
            }
            androidx.compose.material3.TextButton(
                onClick = onOpenWeekGuide,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
            ) {
                Text(com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_week_guide_open))
            }
            androidx.compose.material3.TextButton(
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.action_open_settings))
            }
        }
    }
}

/**
 * Perimenopause mode card: how steady the cycles are and which signs were logged most often.
 * Links to the Patterns screen for the full trends.
 */
@Composable
fun PerimenopauseCard(
    prediction: CyclePrediction,
    logs: List<DayLog>,
    onOpenPatterns: () -> Unit
) {
    val insights = prediction.insights
    val signs = Trends.menopauseSignCounts(logs).take(4)
    WillowCard {
        SectionLabel(
            text = stringResource(R.string.perimenopause_label),
            color = WillowColors.Plum,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = when {
                insights.variationDays != null && insights.variationDays > 7 ->
                    stringResource(R.string.perimenopause_vary_many, insights.variationDays)
                insights.variationDays != null ->
                    pluralStringResource(R.plurals.perimenopause_vary, insights.variationDays, insights.variationDays)
                else -> stringResource(R.string.perimenopause_vary_none)
            },
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 4.dp)
        )
        prediction.irregularNote?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        val signParts = signs.map { sign ->
            pluralStringResource(R.plurals.perimenopause_sign_days, sign.count, LogOptions.menopauseSignLabel(sign.label), sign.count)
        }
        Text(
            text = if (signs.isEmpty()) {
                stringResource(R.string.perimenopause_no_signs)
            } else {
                stringResource(R.string.perimenopause_most_signs, signParts.joinToString(", "))
            },
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (insights.variationDays != null && insights.variationDays > 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(WillowColors.Amber))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.perimenopause_steady_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
            }
        }
        Button(
            onClick = onOpenPatterns,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(48.dp)
        ) {
            Text(stringResource(R.string.action_see_patterns))
        }
    }
}

/** Small card shown in contraception-only mode so the missing fertile window is explained. */
@Composable
fun ContraceptionNoteCard() {
    Surface(color = WillowColors.AmberSoft, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            SectionLabel(
                text = stringResource(R.string.contraception_label),
                color = WillowColors.Plum,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(R.string.contraception_body),
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = stringResource(R.string.contraception_note),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
