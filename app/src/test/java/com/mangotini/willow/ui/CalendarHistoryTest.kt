package com.mangotini.willow.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.CycleProfile
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.PregnantRange
import com.mangotini.willow.ui.theme.WillowTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Reproduces Mango's report: a period logged months before the latest one must show its
 * day marks when the calendar moves to that month. Every month shows all logged history:
 * period days with their flow level, spotting, symptoms, moods and pregnant days. Month
 * changes work with the arrows and with swipes, in both directions, down to the first
 * month of data and forward again.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class CalendarHistoryTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 23)

    private fun day(text: String): LocalDate = LocalDate.parse(text)

    private fun legacyLogs(): Map<LocalDate, DayLog> {
        val logs = mutableMapOf<LocalDate, DayLog>()
        // Even older period, the first month of data: one heavy day.
        logs[day("2026-03-04")] = DayLog(date = day("2026-03-04"), flow = FlowLevel.HEAVY)
        // Symptom-only day in May.
        logs[day("2026-05-09")] = DayLog(date = day("2026-05-09"), symptoms = setOf("Cramps"))
        // Older period six months before the latest one.
        for (offset in 0L..4L) {
            val date = day("2026-06-10").plusDays(offset)
            logs[date] = DayLog(date = date, flow = FlowLevel.MEDIUM)
        }
        // Spotting day with a symptom, and a mood-only day, in July.
        logs[day("2026-07-05")] = DayLog(date = day("2026-07-05"), flow = FlowLevel.SPOTTING, symptoms = setOf("Cramps"))
        logs[day("2026-07-06")] = DayLog(date = day("2026-07-06"), moods = setOf("Calm"))
        // Period starting with a light flow day in August (5 days, so the learned period length stays 5).
        logs[day("2026-08-01")] = DayLog(date = day("2026-08-01"), flow = FlowLevel.LIGHT)
        for (offset in 1L..4L) {
            val date = day("2026-08-01").plusDays(offset)
            logs[date] = DayLog(date = date, flow = FlowLevel.MEDIUM)
        }
        // Steady recent periods so the 1.6.0 honest forecast rule allows a predicted date.
        for (start in listOf("2026-08-29", "2026-09-26", "2026-10-24", "2026-11-21")) {
            for (offset in 0L..4L) {
                val date = day(start).plusDays(offset)
                logs[date] = DayLog(date = date, flow = FlowLevel.MEDIUM)
            }
        }
        // Latest period, ending today.
        for (offset in 0L..3L) {
            val date = day("2026-12-20").plusDays(offset)
            logs[date] = DayLog(date = date, flow = FlowLevel.MEDIUM)
        }
        return logs
    }

    private val pregnantRanges = listOf(PregnantRange(day("2026-04-01"), day("2026-04-10")))

    private fun predictionFor(logs: Map<LocalDate, DayLog>) = CyclePredictor.predict(
        CycleProfile(lastPeriodStart = day("2026-12-20")),
        logs.values.filter { it.isPeriodDay }.map { it.date },
        today,
        pregnantRanges
    )

    private fun dumpDescriptions(): String =
        compose.onAllNodesWithContentDescription("", substring = true)
            .fetchSemanticsNodes()
            .joinToString("\n") { it.config.toString() }

    private fun hasDescription(part: String): Boolean =
        compose.onAllNodesWithContentDescription(part, substring = true)
            .fetchSemanticsNodes().isNotEmpty()

    private fun assertText(text: String, message: String) {
        compose.waitForIdle()
        val nodes = compose.onAllNodesWithText(text).fetchSemanticsNodes()
        assertTrue("$message. Missing text '$text' in:\n${dumpDescriptions()}", nodes.isNotEmpty())
    }

    private fun assertDescription(part: String, message: String) {
        compose.waitForIdle()
        assertTrue("$message. Missing '$part' in:\n${dumpDescriptions()}", hasDescription(part))
    }

    private fun goBackAMonth() {
        compose.onAllNodesWithContentDescription("Previous month").onFirst().performClick()
        compose.waitForIdle()
    }

    private fun goForwardAMonth() {
        compose.onAllNodesWithContentDescription("Next month").onFirst().performClick()
        compose.waitForIdle()
    }

    private fun swipeBackAMonth() {
        compose.onNodeWithTag("calendar_month").performTouchInput { swipeRight() }
        compose.waitForIdle()
    }

    private fun swipeForwardAMonth() {
        compose.onNodeWithTag("calendar_month").performTouchInput { swipeLeft() }
        compose.waitForIdle()
    }

    @Test
    fun olderMonthsShowLoggedHistory() {
        val logs = legacyLogs()
        compose.setContent {
            WillowTheme {
                CalendarScreen(
                    logs = logs,
                    prediction = predictionFor(logs),
                    onOpenLog = {},
                    showFertility = true,
                    pregnantRanges = pregnantRanges
                )
            }
        }
        compose.waitForIdle()

        // The latest month still works as before: logged period days (Recorded) and predicted
        // days (Estimated).
        assertDescription("21 December, Recorded: period day, Medium flow", "December period mark missing")
        assertDescription("24 December, Estimated: predicted period", "December predicted mark missing")

        // Swipes move back and forward between months.
        swipeBackAMonth()
        assertText("November 2026", "Swipe right must show the previous month")
        swipeForwardAMonth()
        assertText("December 2026", "Swipe left must show the next month")

        // Move back with the arrow through the pregnant band (April) to the first month of data (March).
        repeat(8) { goBackAMonth() }
        assertDescription("3 April, pregnant day", "Pregnant band missing in April")
        assertDescription("10 April, pregnant day", "Pregnant band missing at the end of the range")
        goBackAMonth()
        assertDescription("4 March, Recorded: period day, Heavy flow", "First month of data must show its period day")

        // Move forward through every month: marks stay in each earlier month.
        goForwardAMonth()
        assertDescription("3 April, pregnant day", "Pregnant band missing after going forward")
        goForwardAMonth()
        assertDescription("9 May, Recorded: Symptoms: Cramps", "Symptom day missing in May")
        goForwardAMonth()
        val june = "10 June, Recorded: period day, Medium flow"
        assertDescription(june, "Older period missing in June")
        assertDescription("14 June, Recorded: period day, Medium flow", "Last day of the older period missing in June")
        goForwardAMonth()
        assertDescription("5 July, Recorded: Spotting, Symptoms: Cramps", "Spotting and symptom mark missing in July")
        assertDescription("6 July, Recorded: Mood: Calm", "Mood mark missing in July")
        goForwardAMonth()
        assertDescription("1 August, Recorded: period day, Light flow", "Light flow day missing in August")
        repeat(4) { goForwardAMonth() }
        assertDescription("21 December, Recorded: period day, Medium flow", "December period missing after going forward")

        // And back again to June with the arrow, then to December with a swipe.
        repeat(6) { goBackAMonth() }
        assertDescription(june, "June period missing after going back again")
        repeat(6) { swipeForwardAMonth() }
        assertDescription("21 December, Recorded: period day, Medium flow", "December period missing after swiping forward again")
    }
}
