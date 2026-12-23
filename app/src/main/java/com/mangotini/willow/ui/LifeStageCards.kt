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
import androidx.compose.ui.unit.dp
import com.mangotini.willow.data.UserProfile
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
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
    onOpenSettings: () -> Unit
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
            SectionLabel(text = "Pregnancy · trimester ${progress.trimester}", color = WillowColors.Sage)
            Text(
                text = Pregnancy.weekLabel(progress),
                style = MaterialTheme.typography.headlineMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = "Due ${DateMath.formatFull(progress.dueDate)} · ${Pregnancy.dueText(progress)}",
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
                    .clip(CircleShape),
                color = WillowColors.Sage,
                trackColor = Color.White
            )
            Text(
                text = progress.weekNote,
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 10.dp)
            )
            if (profile.pregnancyDueDate == null) {
                Text(
                    text = "This due date is worked out from your last period start (${DateMath.formatFull(prediction.cycleStart)}). You can set or change it in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            Text(
                text = "General information, not medical advice. Your midwife or GP is the best source for your care.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        WillowCard {
            SectionLabel(text = "Appointments", color = WillowColors.Plum)
            if (appointment != null) {
                Text(
                    text = "${DateMath.formatFull(appointment.date)} · ${appointment.appointment}",
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = "To add or change an appointment, open that day in the calendar and use the Appointment field in the detailed log.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else {
                Text(
                    text = "No appointment logged yet.",
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = "Log a future day, open its detailed log and add an appointment note (for example \"Midwife, 10:30\"). It will show here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Button(
                onClick = onOpenSettings,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(44.dp)
            ) {
                Text("Open settings")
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
        SectionLabel(text = "Perimenopause", color = WillowColors.Plum)
        Text(
            text = when {
                insights.variationDays != null && insights.variationDays > 7 ->
                    "Your cycles vary by ${insights.variationDays} days. Changing cycle length is common in perimenopause."
                insights.variationDays != null ->
                    "Your recent cycles vary by ${insights.variationDays} ${if (insights.variationDays == 1) "day" else "days"}."
                else -> "Log two complete cycles to see how much your cycle changes."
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
        Text(
            text = if (signs.isEmpty()) {
                "No perimenopause signs logged yet. Add them in the detailed log on a day: hot flushes, night sweats, sleep, mood and more."
            } else {
                "Most logged signs: " + signs.joinToString(", ") { "${it.label} (${it.count} ${if (it.count == 1) "day" else "days"})" }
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
                    text = "Predictions use your logged dates and are less steady when cycles change. That is expected, not a mistake.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
            }
        }
        Button(
            onClick = onOpenPatterns,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(44.dp)
        ) {
            Text("See patterns")
        }
    }
}

/** Small card shown in contraception-only mode so the missing fertile window is explained. */
@Composable
fun ContraceptionNoteCard() {
    Surface(color = WillowColors.AmberSoft, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            SectionLabel(text = "Contraception mode", color = WillowColors.Plum)
            Text(
                text = "This mode tracks your periods and reminders only. It shows no fertile window and no chance-of-pregnancy estimate.",
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = "Willow is not contraception. Talk to a GP, sexual health clinic or pharmacy about birth control that suits you.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
