package com.mangotini.willow.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.CycleProfile
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.PregnantRange
import com.mangotini.willow.ui.theme.WillowTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Calendar checks for 1.7.0. The calendar is one continuous vertical list of months with sticky
 * month headers and a Month/Year switch. It opens on the current month, scrolls back to old
 * months and forward to future months, and shows all logged history for each month. Past months
 * with no recorded period show the predicted period days and the estimated fertile window and
 * ovulation day from the logged history, marked as Estimated. Recorded days always stay solid.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class CalendarHistoryTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 23)

    private fun day(text: String): LocalDate = LocalDate.parse(text)

    private fun period(start: String, length: Int = 5): List<LocalDate> =
        (0 until length).map { day(start).plusDays(it.toLong()) }

    /**
     * History with one missed October start (Sep 2 to Oct 28 is a 56 day gap). The plausible
     * cycles are 28, 28, 28, 28 and 25 days, so the forecast is allowed and the learned cycle
     * length is 27 days. The older period in March and the symptom/mood days in May and July
     * keep their marks in their own months.
     */
    private fun legacyLogs(): Map<LocalDate, DayLog> {
        val logs = mutableMapOf<LocalDate, DayLog>()
        // Even older period, the first month of data: one heavy day.
        logs[day("2026-03-04")] = DayLog(date = day("2026-03-04"), flow = FlowLevel.HEAVY)
        // Symptom-only day in May.
        logs[day("2026-05-09")] = DayLog(date = day("2026-05-09"), symptoms = setOf("Cramps"))
        // Older period six months before the latest one.
        for (date in period("2026-06-10")) logs[date] = DayLog(date = date, flow = FlowLevel.MEDIUM)
        // Spotting day with a symptom, and a mood-only day, in July.
        logs[day("2026-07-05")] = DayLog(date = day("2026-07-05"), flow = FlowLevel.SPOTTING, symptoms = setOf("Cramps"))
        logs[day("2026-07-06")] = DayLog(date = day("2026-07-06"), moods = setOf("Calm"))
        // Periods from July to November; August starts with a light flow day.
        logs[day("2026-08-05")] = DayLog(date = day("2026-08-05"), flow = FlowLevel.LIGHT)
        for (date in period("2026-08-05").drop(1)) logs[date] = DayLog(date = date, flow = FlowLevel.MEDIUM)
        for (start in listOf("2026-07-08", "2026-09-02", "2026-10-28", "2026-11-25")) {
            for (date in period(start)) logs[date] = DayLog(date = date, flow = FlowLevel.MEDIUM)
        }
        // Latest period, ending today.
        for (date in period("2026-12-20", 4)) logs[date] = DayLog(date = date, flow = FlowLevel.MEDIUM)
        return logs
    }

    private val pregnantRanges = listOf(PregnantRange(day("2026-04-01"), day("2026-04-10")))

    private fun predictionFor(logs: Map<LocalDate, DayLog>, ranges: List<PregnantRange> = pregnantRanges): CyclePrediction =
        CyclePredictor.predict(
            CycleProfile(lastPeriodStart = day("2026-12-20")),
            logs.values.filter { it.isPeriodDay }.map { it.date },
            today,
            ranges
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

    private fun scrollToDescription(part: String) {
        compose.onNodeWithTag("calendar_list")
            .performScrollToNode(hasContentDescription(part, substring = true))
        compose.waitForIdle()
    }

    private val firstMonth = YearMonth.of(1900, 1)
    private val currentMonth = YearMonth.of(2026, 12)

    /** Index of a month's sticky header in the month list, as used by the screen. */
    private fun monthHeaderIndex(month: YearMonth): Int =
        ChronoUnit.MONTHS.between(firstMonth, month).toInt() * 2

    private fun scrollToMonth(month: YearMonth) {
        compose.onNodeWithTag("calendar_list")
            .performScrollToIndex(monthHeaderIndex(month))
        compose.waitForIdle()
    }

    private fun openComingUp() {
        compose.onNodeWithTag("calendar_coming_up_button").performClick()
        compose.waitForIdle()
    }

    @Test
    fun opensOnCurrentMonth_withControlsLegendAndCurrentMarks() {
        val logs = legacyLogs()
        val opened = mutableListOf<LocalDate>()
        compose.setContent {
            WillowTheme {
                CalendarScreen(
                    logs = logs,
                    prediction = predictionFor(logs),
                    onOpenLog = { opened.add(it) },
                    showFertility = true,
                    pregnantRanges = pregnantRanges
                )
            }
        }
        compose.waitForIdle()

        // Opening lands on the current month with the fixed controls and the legend.
        assertText("December 2026", "Calendar must open on the current month")
        compose.onNodeWithTag("calendar_today_button").assertIsDisplayed()
        compose.onNodeWithTag("calendar_view_month").assertIsDisplayed()
        compose.onNodeWithTag("calendar_view_year").assertIsDisplayed()
        compose.onNodeWithTag("calendar_edit_period_dates").assertIsDisplayed()
        compose.onNodeWithTag("calendar_legend_toggle").assertIsDisplayed()
        assertText("Mark pregnant dates", "Mark pregnant dates control missing")
        assertText("Hide legend", "Legend is shown by default and can be hidden")
        assertText("Fertile (estimate)", "Legend must be kept")
        assertText("Recorded", "Legend must show Recorded")
        assertText("Estimated", "Legend must show Estimated")
        compose.onNodeWithTag("calendar_today").assertIsDisplayed()

        // The latest month works as before: logged period days are Recorded, predicted days
        // are Estimated.
        assertDescription("21 December, Recorded: period day, Medium flow", "December period mark missing")
        assertDescription("24 December, Estimated: predicted period", "December predicted mark missing")

        // Tapping a past or present day opens its log, and the pinned button opens today's log.
        compose.onAllNodesWithContentDescription("21 December, Recorded: period day, Medium flow", substring = true)
            .onFirst().performClick()
        compose.waitForIdle()
        assertEquals(listOf(day("2026-12-21")), opened)
        compose.onNodeWithTag("calendar_edit_period_dates").performClick()
        compose.waitForIdle()
        assertEquals(listOf(day("2026-12-21"), today), opened)
    }

    @Test
    fun pastMonths_showRecordedHistoryAndEstimatedPredictions() {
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

        // October has no recorded period at its start. The September cycle expected the next
        // period from Sep 29, so Oct 1 to Oct 3 show as estimated period days, next to the
        // recorded period that started on Oct 28.
        scrollToMonth(YearMonth.of(2026, 10))
        assertText("October 2026", "Sticky month header missing for October")
        assertDescription("1 October, Estimated: predicted period", "Past month estimated period missing")
        assertDescription("3 October, Estimated: predicted period", "Last estimated period day missing")
        compose.onAllNodesWithContentDescription("28 October, Recorded: period day, Medium flow", substring = true)
            .onFirst().performClick()
        compose.waitForIdle()
        assertDescription("28 October, Recorded: period day, Medium flow", "Recorded period in October missing")

        // June: the logged period stays recorded and the fertile window and ovulation day are
        // estimated from the logged cycle start.
        scrollToMonth(YearMonth.of(2026, 6))
        assertText("June 2026", "Sticky month header missing for June")
        assertDescription("10 June, Recorded: period day, Medium flow", "Older period missing in June")
        assertDescription("14 June, Recorded: period day, Medium flow", "Last day of the older period missing in June")
        assertDescription("18 June, Estimated: fertile day, estimate", "Estimated fertile window missing in June")
        assertDescription("23 June, Estimated: fertile day, estimate", "Estimated ovulation day missing in June")

        // April keeps the pregnant band, March the first month of data, May the symptom day.
        scrollToMonth(YearMonth.of(2026, 4))
        assertDescription("3 April, pregnant day", "Pregnant band missing in April")
        assertDescription("10 April, pregnant day", "Pregnant band missing at the end of the range")
        scrollToMonth(YearMonth.of(2026, 3))
        assertText("March 2026", "Sticky month header missing for March")
        assertDescription("4 March, Recorded: period day, Heavy flow", "First month of data must show its period day")
        scrollToMonth(YearMonth.of(2026, 5))
        assertDescription("9 May, Recorded: Symptoms: Cramps", "Symptom day missing in May")

        // July keeps spotting and mood marks; August keeps its light flow day.
        scrollToMonth(YearMonth.of(2026, 7))
        assertDescription("5 July, Recorded: Spotting, Symptoms: Cramps", "Spotting and symptom mark missing in July")
        assertDescription("6 July, Recorded: Mood: Calm", "Mood mark missing in July")
        scrollToMonth(YearMonth.of(2026, 8))
        assertDescription("5 August, Recorded: period day, Light flow", "Light flow day missing in August")

        // Future months scroll without a limit and show the rolling forecast as estimated.
        scrollToMonth(YearMonth.of(2027, 1))
        assertText("January 2027", "Future month header missing")
        assertTrue(
            "Future months must show estimated marks:\n${dumpDescriptions()}",
            hasDescription("Estimated: predicted period") || hasDescription("Estimated: fertile day")
        )
        scrollToMonth(YearMonth.of(2027, 12))
        assertText("December 2027", "Future months must keep scrolling without a limit")
        scrollToMonth(YearMonth.of(2024, 3))
        assertText("March 2024", "Past months must keep scrolling without a limit")
    }

    @Test
    fun newPeriodOn30December_removes29DecemberPrediction_andMovesNextPeriod() {
        val logs = mutableMapOf<LocalDate, DayLog>()
        val starts = listOf(
            "2026-04-21", "2026-05-19", "2026-06-16", "2026-07-14",
            "2026-08-11", "2026-09-08", "2026-10-06", "2026-11-03", "2026-12-01"
        )
        for (start in starts) {
            for (date in period(start)) logs[date] = DayLog(date = date, flow = FlowLevel.MEDIUM)
        }
        // The new period was logged on 30 December; the following days were auto-filled.
        for (start in listOf("2026-12-30", "2026-12-31", "2027-01-01", "2027-01-02", "2027-01-03")) {
            logs[day(start)] = DayLog(date = day(start), flow = FlowLevel.MEDIUM)
        }
        val today = day("2026-12-30")
        val prediction = CyclePredictor.predict(
            CycleProfile(lastPeriodStart = day("2026-12-01")),
            logs.values.filter { it.isPeriodDay }.map { it.date },
            today
        )
        compose.setContent {
            WillowTheme {
                CalendarScreen(
                    logs = logs,
                    prediction = prediction,
                    onOpenLog = {},
                    showFertility = true
                )
            }
        }
        compose.waitForIdle()

        assertDescription("30 December, Recorded: period day, Medium flow", "New period day missing")
        // 29 December was the old prediction. It must not stay predicted after the new period.
        assertTrue(
            "29 December must not stay predicted:\n${dumpDescriptions()}",
            !hasDescription("29 December, Estimated: predicted period") &&
                !hasDescription("28 December, Estimated: predicted period")
        )

        // The next predicted period and fertile window move to the new cycle in January.
        scrollToMonth(YearMonth.of(2027, 1))
        assertText("January 2027", "January header missing")
        assertDescription("27 January, Estimated: predicted period", "Next predicted period did not move to Jan 27")
        assertDescription("8 January, Estimated: fertile day, estimate", "Fertile window did not move to Jan 8")
    }

    @Test
    fun refusedForecast_showsNoEstimatedMarksInPastMonths() {
        // Two logged runs only: too little history, so the honest rule refuses every prediction.
        val logs = mutableMapOf<LocalDate, DayLog>()
        for (start in listOf("2026-10-28", "2026-11-25")) {
            for (date in period(start)) logs[date] = DayLog(date = date, flow = FlowLevel.MEDIUM)
        }
        compose.setContent {
            WillowTheme {
                CalendarScreen(
                    logs = logs,
                    prediction = predictionFor(logs),
                    onOpenLog = {},
                    showFertility = true
                )
            }
        }
        compose.waitForIdle()
        scrollToMonth(YearMonth.of(2026, 11))
        assertText("November 2026", "November header missing")
        assertDescription("25 November, Recorded: period day, Medium flow", "November period missing")
        // The November cycle's fertile window would fall around Nov 28 to Dec 3; those days
        // must not be marked as estimated. Look at the whole November section text.
        compose.waitForIdle()
        assertTrue(
            "A refused forecast must not show Estimated marks in past months:\n${dumpDescriptions()}",
            !hasDescription("Estimated: fertile") && !hasDescription("Estimated: predicted period") &&
                !hasDescription("Estimated: estimated ovulation")
        )
        // The refusal wording is still in the Coming up panel.
        openComingUp()
        val refusal = compose.onAllNodesWithText("Willow cannot predict your next period yet.", substring = true)
            .fetchSemanticsNodes()
        assertTrue("Refusal wording missing from the Coming up panel", refusal.isNotEmpty())
    }

    @Test
    fun calendarScrollsAsOneFlow_withNoCardsBetweenPastAndFuture() {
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

        // December is the current month. January 2027 is the very next item in the list, with
        // no Coming up, This month or pregnant card in between.
        val januaryHeader = monthHeaderIndex(YearMonth.of(2027, 1))
        scrollToMonth(YearMonth.of(2026, 12))
        assertTrue(
            "The last item of December must be its grid",
            compose.onAllNodesWithTag("calendar_list").fetchSemanticsNodes().isNotEmpty()
        )
        compose.onNodeWithTag("calendar_list").performScrollToIndex(januaryHeader)
        compose.waitForIdle()
        assertText("January 2027", "January 2027 header must follow December directly")
        assertTrue(
            "Coming up, This month and Pregnant dates cards must not sit between months",
            compose.onAllNodesWithText("Next predicted periods").fetchSemanticsNodes().isEmpty() &&
                compose.onAllNodesWithText("Pregnant dates").fetchSemanticsNodes().isEmpty()
        )
        assertDescription("Estimated: predicted period", "Future prediction marks must keep working")

        // Past months still scroll directly into the current month with no cards between them.
        scrollToMonth(YearMonth.of(2026, 11))
        assertText("November 2026", "November header missing")
        assertDescription("25 November, Recorded: period day, Medium flow", "Past period marks must keep working")
    }

    @Test
    fun yearView_showsSummaries_jumpsToMonth_andTodayReturns() {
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

        compose.onNodeWithTag("calendar_view_year").performClick()
        compose.waitForIdle()
        assertText("2026", "Year header missing in year view")
        assertText("September 2026", "Month row missing in year view")
        val summaries = compose.onAllNodesWithText("Recorded period days", substring = true)
            .fetchSemanticsNodes().joinToString("\n") { it.config.toString() }
        // September has 5 recorded days and 2 estimated period days (29 and 30 September).
        // 1 September is no longer estimated: the recorded period started on 2 September,
        // and a stale prediction must not stay before the recorded period start.
        assertTrue(
            "Year view summary for September is wrong. Summaries:\n$summaries",
            compose.onAllNodesWithText("Recorded period days: 5 · Estimated period days: 2 · Estimated fertile days: 6")
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertText("No period or fertile days", "Year view must say when a month has no marks")
        compose.onNodeWithTag("calendar_year_month_${YearMonth.of(2026, 9)}")
            .performScrollTo()
            .performClick()
        compose.waitForIdle()

        // Tapping a month in the year view opens that month in the month view.
        assertText("September 2026", "Month view must show the chosen month")
        assertDescription("29 September, Estimated: predicted period", "Chosen month must show its estimated marks")
        assertDescription("2 September, Recorded: period day, Medium flow", "Chosen month must show recorded days")

        // Today jumps back to the current month.
        compose.onNodeWithTag("calendar_today_button").performClick()
        compose.waitForIdle()
        assertText("December 2026", "Today must return to the current month")
        assertDescription("21 December, Recorded: period day, Medium flow", "Current month marks missing after Today")
    }

    @Test
    fun pregnantDatesCard_andMarkControl_areAvailable() {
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

        // The pregnant dates card is in the Coming up panel, out of the month scroll.
        openComingUp()
        assertText("1 April 2026 to 10 April 2026", "Pregnant range summary missing")
        assertText("Next predicted periods", "Coming up details missing")
        assertText("THIS MONTH", "Month summary missing from Coming up details")
        compose.onAllNodesWithText("Close").onFirst().performClick()
        compose.waitForIdle()

        // The Mark pregnant dates control is fixed at the top and opens the dialog.
        compose.onAllNodesWithText("Mark pregnant dates").onFirst().performClick()
        compose.waitForIdle()
        assertText("Pregnant dates", "Pregnant dialog did not open")
        assertText("Start date", "Pregnant dialog start date missing")
        assertText("Still pregnant", "Pregnant dialog ongoing switch missing")
    }

    @Test
    @Config(qualifiers = "w390dp-h800dp-xhdpi", fontScale = 2.0f)
    fun smallScreenAndLargeFont_keepsControlsVisible() {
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

        compose.onNodeWithTag("calendar_today_button").assertIsDisplayed()
        compose.onNodeWithTag("calendar_view_month").assertIsDisplayed()
        compose.onNodeWithTag("calendar_view_year").assertIsDisplayed()
        compose.onNodeWithTag("calendar_edit_period_dates").assertIsDisplayed()
        assertText("Mark pregnant dates", "Mark pregnant dates control missing at 390dp and 200% font")
        assertText("December 2026", "Current month header missing at 390dp and 200% font")
        assertDescription("21 December, Recorded: period day, Medium flow", "Day cell missing at 390dp and 200% font")
    }
}
