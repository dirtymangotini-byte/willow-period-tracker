package com.mangotini.willow

import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.KeyEvent
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On-device journey through Willow, run on the KVM emulator in GitHub Actions.
 * Covers: onboarding, one-tap quick flow with Undo, a pregnant date range, the Charts tab and
 * its Cycles sub-page, every Settings group, saving an encrypted backup with a passphrase and
 * the Diagnostics screen. Screenshots go to Pictures/Willow on the emulator and are pulled
 * by the workflow as the emulator-screenshots artifact.
 */
@RunWith(AndroidJUnit4::class)
class AppFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    // Screenshots go to shared storage (Pictures/Willow) through MediaStore so the workflow can
    // pull them with adb after the instrumentation run, which uninstalls the app.
    private fun shot(name: String) {
        rule.waitForIdle()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        // Give the surface one frame to show the latest composition before the capture.
        Thread.sleep(350)
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Willow")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri: Uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        bitmap.recycle()
    }

    /** Waits for text, scrolling lazy lists when it is below the visible part of the screen. */
    private fun waitForText(text: String, substring: Boolean = false, timeout: Long = 20_000) {
        val deadline = System.currentTimeMillis() + timeout
        while (System.currentTimeMillis() < deadline) {
            if (rule.onAllNodesWithText(text, substring = substring, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) return
            runCatching {
                rule.onAllNodes(hasScrollToNodeAction()).onFirst()
                    .performScrollToNode(hasText(text, substring = substring, ignoreCase = true))
            }
            rule.waitForIdle()
            Thread.sleep(250)
        }
        val dump = runCatching {
            rule.onRoot().printToString(maxDepth = 100).lines()
                .filter { "Text =" in it || "ContentDescription" in it }
                .joinToString("\n") { it.trim() }
                .take(2500)
        }.getOrDefault("")
        throw AssertionError("Text not found: '$text'. Screen:\n$dump")
    }

    /** Waits for a node with the given content description, scrolling lazy lists when needed. */
    private fun waitForContentDescription(part: String, timeout: Long = 20_000) {
        val deadline = System.currentTimeMillis() + timeout
        while (System.currentTimeMillis() < deadline) {
            if (rule.onAllNodesWithContentDescription(part, substring = true).fetchSemanticsNodes().isNotEmpty()) return
            runCatching {
                rule.onAllNodes(hasScrollToNodeAction()).onFirst()
                    .performScrollToNode(androidx.compose.ui.test.hasContentDescription(part, substring = true))
            }
            rule.waitForIdle()
            Thread.sleep(250)
        }
        val dump = runCatching {
            rule.onRoot().printToString(maxDepth = 100).lines()
                .filter { "ContentDescription" in it }
                .joinToString("\n") { it.trim() }
                .take(2500)
        }.getOrDefault("")
        throw AssertionError("Content description not found: '$part'. Screen:\n$dump")
    }

    /** Reads the version name from the installed APK so the journey follows every version bump. */
    private fun appVersionName(): String {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        @Suppress("DEPRECATION")
        return context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    }

    /** Fails when any of the given texts is on screen. Used to keep Settings top level clean. */
    private fun assertTextAbsent(text: String, substring: Boolean = false) {
        rule.waitForIdle()
        val nodes = rule.onAllNodesWithText(text, substring = substring, ignoreCase = true).fetchSemanticsNodes()
        if (nodes.isNotEmpty()) {
            throw AssertionError("Text must not be on the Settings top level: '$text'")
        }
    }

    private fun scrollToText(text: String, substring: Boolean = false) {
        runCatching {
            rule.onAllNodes(hasScrollToNodeAction()).onFirst()
                .performScrollToNode(hasText(text, substring = substring, ignoreCase = true))
        }
        rule.waitForIdle()
    }

    private fun tapText(text: String, substring: Boolean = false) {
        scrollToText(text, substring)
        rule.onAllNodesWithText(text, substring = substring, ignoreCase = true).onFirst().performClick()
        rule.waitForIdle()
    }

    /**
     * Taps the in-app Back arrow. This is more reliable than the system Back key, which can
     * go to an emulator system dialog (for example "Pixel Launcher isn't responding") when one
     * is on screen. The arrow can scroll off the top, so scroll the list back to it first.
     */
    private fun pressBack() {
        runCatching {
            rule.onAllNodes(hasScrollToNodeAction()).onFirst()
                .performScrollToNode(androidx.compose.ui.test.hasContentDescription("Back"))
        }
        rule.waitForIdle()
        rule.onAllNodesWithContentDescription("Back").onFirst().performClick()
        rule.waitForIdle()
    }

    // Bottom navigation items expose their label as text (the icon description is merged away).
    private fun tapTab(label: String) {
        rule.waitUntil(20_000) {
            rule.onAllNodesWithText(label, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodesWithText(label, ignoreCase = true).onLast().performClick()
        rule.waitForIdle()
    }

    private fun countText(text: String, substring: Boolean = false): Int =
        rule.onAllNodesWithText(text, substring = substring, ignoreCase = true).fetchSemanticsNodes().size

    @Test
    fun fullJourney() {
        // ------------------------------------------------------------ Onboarding
        waitForText("Get started")
        shot("01-onboarding-start")
        tapText("Yes, I am 18 or older")
        tapText("Get started")
        waitForText("Continue")
        shot("02-onboarding-goal")
        tapText("Continue")
        waitForText("Continue")
        shot("03-onboarding-date")
        tapText("Continue")
        waitForText("Continue")
        tapText("Continue")
        waitForText("Continue")
        tapText("Continue")
        waitForText("Continue")
        tapText("Continue")
        waitForText("Start using Willow")
        shot("04-onboarding-summary")
        tapText("Start using Willow")

        // ------------------------------------------------------------ Today: one job, one primary action
        waitForText("Log today")
        shot("05-today")
        // Honest forecast: with no logged cycles Today refuses to invent a date.
        waitForText("Willow cannot predict your next period yet.", substring = true)
        waitForText("How this is predicted")
        assertTextAbsent("Log period")
        assertTextAbsent("Log a past period")
        assertTextAbsent("View cycle history")
        tapText("How this is predicted")
        waitForText("Not enough to predict yet")
        waitForText("Willow cannot predict your next period yet.", substring = true)
        shot("05b-today-prediction")
        // Collapse the prediction card again (its title also stays on the Today refusal card).
        tapText("How this is predicted")
        rule.waitForIdle()

        // ------------------------------------------------------------ Quick log: one-tap flow, Undo below, Done, overflow menu
        tapText("Log today")
        waitForText("Add more details")
        waitForText("Done")
        assertTextAbsent("Save log")
        shot("06-quick-log")
        tapText("Medium")
        waitForText("Undo")
        shot("07-quick-log-saved")
        tapText("Undo")
        rule.waitUntil(10_000) {
            rule.onAllNodesWithText("Undo", ignoreCase = true).fetchSemanticsNodes().isEmpty()
        }
        shot("08-quick-log-undone")
        // Save a flow again so the day has data for the later screens.
        tapText("Light")
        waitForText("Undo")
        shot("09-quick-log-light-saved")
        // The overflow menu holds Mark pregnant dates and Delete this period.
        rule.onAllNodesWithContentDescription("More").onFirst().performClick()
        rule.waitForIdle()
        waitForText("Mark pregnant dates")
        shot("09b-quick-log-menu")
        tapText("Mark pregnant dates")
        waitForText("Pregnant dates")
        tapText("Cancel")
        waitForText("Done")
        tapText("Done")
        waitForText("How this is predicted")

        // ------------------------------------------------------------ Calendar: period auto-fill
        // Logging today as a period day fills the following days up to the average period length,
        // including tomorrow and later days. Those days show as recorded period days.
        val fillToday = LocalDate.now()
        val fillTomorrow = fillToday.plusDays(1)
        val fillDayAfter = fillToday.plusDays(2)
        val fillMonthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
        val fillDayFormat = DateTimeFormatter.ofPattern("d MMMM", Locale.US)
        val fillMonthFormatShort = DateTimeFormatter.ofPattern("MMMM", Locale.US)
        tapTab("Calendar")
        waitForText("Edit period dates")
        waitForText(YearMonth.from(fillToday).format(fillMonthFormat))
        waitForContentDescription("${fillTomorrow.format(fillDayFormat)}, Recorded: period day")
        shot("09b-calendar-auto-filled-period-today")
        // The day after tomorrow is also a recorded period day, even across a month border.
        if (YearMonth.from(fillDayAfter) != YearMonth.from(fillToday)) {
            rule.onNodeWithTag("calendar_list").performScrollToNode(
                androidx.compose.ui.test.hasContentDescription(
                    "${fillDayAfter.dayOfMonth} ${fillDayAfter.format(fillMonthFormatShort)}, Recorded: period day",
                    substring = true
                )
            )
            rule.waitForIdle()
            shot("09c-calendar-auto-filled-period-next-month")
            rule.onNodeWithTag("calendar_today_button").performClick()
            rule.waitForIdle()
        } else {
            waitForContentDescription("${fillDayAfter.format(fillDayFormat)}, Recorded: period day")
            shot("09c-calendar-auto-filled-period-future")
        }

        // ------------------------------------------------------------ Charts tab with Your cycles inside
        tapTab("Charts")
        waitForText("Your cycles")
        waitForText("Charts from your logged days.")
        shot("13-charts-top")
        scrollToText("Patterns — trends and insights")
        waitForText("Patterns — trends and insights")
        shot("14-charts-lower")

        // ------------------------------------------------------------ Patterns findings
        tapText("Patterns — trends and insights")
        waitForText("What Willow noticed")
        waitForText("What needs more data")
        waitForText("Cycle length trend needs", substring = true)
        assertTextAbsent("Clinician summary")
        shot("22-patterns-top")
        pressBack()
        waitForText("Charts from your logged days.")

        tapText("Your cycles")
        waitForText("How this is predicted")
        waitForText("Statistics and history from the period days you log.")
        shot("15-cycles-list")

        // ------------------------------------------------------------ Past period and earlier calendar month
        // Log a period two months back, then move the calendar to that month and find its marks.
        val today = LocalDate.now()
        // Keep the past month in the same calendar year so the year view can find it in January and February.
        val pastStart = if (today.monthValue >= 3) today.minusMonths(2).withDayOfMonth(10) else java.time.LocalDate.of(today.year, 1, 1)
        val pastMonthName = pastStart.format(DateTimeFormatter.ofPattern("MMMM", Locale.US))
        val pastDay = pastStart.dayOfMonth
        tapText("Log past period")
        waitForText("Log a past period")
        // The picker opens on the month of today minus 7 days. Move forward first when the chosen month is the current one.
        if (YearMonth.from(pastStart).isAfter(YearMonth.from(today.minusDays(7)))) {
            rule.onAllNodesWithContentDescription("Next month").onFirst().performClick()
            rule.waitForIdle()
        }
        var sawDay = false
        for (i in 0 until 6) {
            rule.waitForIdle()
            if (rule.onAllNodesWithContentDescription("$pastDay $pastMonthName", substring = true).fetchSemanticsNodes().isNotEmpty()) {
                sawDay = true
                break
            }
            rule.onAllNodesWithContentDescription("Previous month").onFirst().performClick()
            rule.waitForIdle()
        }
        if (!sawDay) throw AssertionError("Could not find $pastDay $pastMonthName in the past period picker")
        rule.onAllNodesWithContentDescription("$pastDay $pastMonthName", substring = true).onFirst().performClick()
        rule.waitForIdle()
        shot("15b-past-period-picker")
        tapText("Log period")
        rule.waitForIdle()

        // The continuous calendar opens on the current month. Switch to the year view, open
        // the past month, then come back to today.
        tapTab("Calendar")
        waitForText("Edit period dates")
        waitForText("Mark pregnant dates")
        val todayMonthLabel = YearMonth.from(today).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
        val pastMonthLabel = YearMonth.from(pastStart).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
        waitForText(todayMonthLabel)
        shot("12a-calendar-current-month")
        rule.onNodeWithTag("calendar_view_year").performClick()
        rule.waitForIdle()
        // The year card holds all 12 months in one tall card, so scroll it with swipes until the
        // past month label is on screen.
        var sawPastLabel = rule.onAllNodesWithText(pastMonthLabel, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()
        var swipes = 0
        while (!sawPastLabel && swipes < 8) {
            rule.onNodeWithTag("calendar_year_list").performTouchInput { swipeUp() }
            rule.waitForIdle()
            sawPastLabel = rule.onAllNodesWithText(pastMonthLabel, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()
            swipes++
        }
        waitForText(pastMonthLabel)
        shot("12b-calendar-year-view")
        rule.onNodeWithTag("calendar_year_month_${YearMonth.from(pastStart)}")
            .performScrollTo()
            .performClick()
        rule.waitForIdle()
        waitForText(pastMonthLabel)
        waitForContentDescription("$pastDay $pastMonthName, Recorded: period day")
        shot("15c-calendar-earlier-month")
        rule.onNodeWithTag("calendar_today_button").performClick()
        rule.waitForIdle()
        waitForText(todayMonthLabel)
        waitForText("Mark pregnant dates")

        // ------------------------------------------------------------ Calendar: pregnant range (current month)
        // The calendar is an infinite month list, so its fixed controls are tapped directly
        // (not through the scroll-to-text helper, which searches scrollable lists).
        rule.onAllNodesWithText("Mark pregnant dates").onFirst().performClick()
        rule.waitForIdle()
        waitForText("Pregnant dates")
        shot("11-pregnant-dialog")
        rule.onAllNodesWithText("Save", ignoreCase = true).onFirst().performScrollTo().performClick()
        rule.waitForIdle()
        // The pregnant dates card and Coming up details are in a panel outside the month list,
        // so the calendar months scroll as one continuous flow. Open the panel with its button.
        rule.onNodeWithTag("calendar_coming_up_button").performClick()
        rule.waitForIdle()
        waitForText("Pregnant dates")
        shot("12-calendar-pregnant-range")
        closeComingUp()

        // ------------------------------------------------------------ Settings groups
        tapTab("Settings")
        waitForText("Private by design.", substring = true)

        // The top level shows only the 6 groups, with a one-line summary each.
        val groupTitles = listOf(
            "Logging",
            "Reminders",
            "Privacy and lock",
            "Beyond periods",
            "Data and backup",
            "Language and identity",
            "About and diagnostics"
        )
        for (title in groupTitles) waitForText(title)
        waitForText(" · 28 days", substring = true)
        waitForText("App lock off · Health Connect off")
        waitForText("Automatic backup off")
        waitForText("Pill pack, renewals, hygiene, widget")
        waitForText("Willow version ${appVersionName()} (build ", substring = true)
        assertTextAbsent("Choose a group to open its settings.")
        assertTextAbsent("Open privacy screen")
        assertTextAbsent("Check for updates")
        assertTextAbsent("Update")
        assertTextAbsent("Open Learn")
        assertTextAbsent("Patterns")
        assertTextAbsent("Willow Period Tracker")
        assertTextAbsent("App updates")
        shot("16-settings-groups")

        val groups = listOf(
            "Logging" to "Your goal",
            "Reminders" to "No reminders on",
            "Privacy and lock" to "Open privacy screen",
            "Beyond periods" to "Set up a pill pack",
            "Data and backup" to "Your data",
            "Language and identity" to "App language",
            "About and diagnostics" to "Check for updates"
        )
        for ((group, expected) in groups) {
            tapText(group)
            waitForText(expected)
            shot("17-settings-" + group.lowercase().replace(' ', '-'))
            if (group == "Reminders") {
                assertTextAbsent("Notification detail")
                shot("17b-settings-reminders-card")
            }
            if (group == "Privacy and lock") {
                waitForText("Notification detail")
                waitForText("App lock")
                scrollToText("What is shared?")
                waitForText("What is shared?")
                tapText("What is shared?")
                rule.waitForIdle()
                shot("17b-settings-privacy-shared")
                tapText("What is shared?")
                rule.waitForIdle()
                scrollToText("Open privacy screen")
                tapText("Open privacy screen")
                waitForText("Privacy")
                waitForText("Open app updates")
                if (countText("Open app updates") != 1) {
                    throw AssertionError("Expected exactly one Open app updates link on Privacy")
                }
                assertTextAbsent("Back to settings")
                shot("26-privacy")
                scrollToText("Hide Willow in the app switcher and block screenshots")
                waitForText("Hide Willow in the app switcher and block screenshots")
                waitForText("This does not cover a rooted phone", substring = true)
                scrollToText("Encrypted database")
                waitForText("Encrypted database")
                shot("26b-privacy-screenshots")
                pressBack()
                scrollToText("Notification detail")
                waitForText("Notification detail")
                // Discreet notifications: neutral wording and hide on the lock screen.
                scrollToText("Neutral notification wording")
                waitForText("Neutral notification wording")
                rule.onNodeWithTag("settings_hide_lock_screen").performScrollTo().assertIsOn()
                rule.onNodeWithTag("settings_neutral_notifications").performScrollTo().performClick()
                rule.waitForIdle()
                rule.onNodeWithTag("settings_neutral_notifications").performScrollTo().assertIsOn()
                shot("17b2-settings-discreet-notifications")
            }
            if (group == "Beyond periods") {
                // Pill pack: set up with today's date, mark today as taken, check the honest summary.
                waitForText("Set up a pill pack")
                rule.onNodeWithTag("beyond_pill_save").performScrollTo().performClick()
                rule.waitForIdle()
                waitForText("Day 1 of pack 1")
                rule.onNodeWithTag("beyond_pill_took").performScrollTo().performClick()
                rule.waitForIdle()
                waitForText("Taken today")
                waitForText("Taken: 1 · Skipped: 0 · Not marked: 0", substring = true)
                waitForText("Current streak: 1 day", substring = true)
                shot("17f0-settings-pill-pack")

                // Contraception renewal: add an IUD with a date the user picks.
                scrollToText("Add a method")
                tapText("Add a method")
                waitForText("Renewal or replacement date")
                rule.waitForIdle()
                // Scroll the dialog by swiping on its own text, so the page behind it is not touched.
                repeat(3) {
                    if (rule.onAllNodesWithText("In 6 months", ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) return@repeat
                    rule.onAllNodesWithText("Renewal or replacement date").onFirst().performTouchInput { swipeUp() }
                    rule.waitForIdle()
                }
                rule.onAllNodesWithText("In 6 months", ignoreCase = true).onFirst().performClick()
                rule.waitForIdle()
                rule.onNodeWithTag("beyond_contra_save").performScrollTo().performClick()
                rule.waitForIdle()
                waitForText("IUD or coil", substring = true)
                waitForText("Next renewal in", substring = true)
                shot("17f1-settings-renewal")

                // Hygiene reminders: turn on the pad reminder, check the tampon safety line and source link.
                scrollToText("Tampon")
                waitForText("NHS: Toxic shock syndrome")
                waitForText("Toxic shock syndrome", substring = true)
                rule.onNodeWithTag("beyond_hygiene_PAD_switch").performScrollTo().performClick()
                rule.waitForIdle()
                waitForText("Next reminder", substring = true)
                rule.onNodeWithTag("beyond_hygiene_PAD_changed").performScrollTo().performClick()
                rule.waitForIdle()
                waitForText("Last changed", substring = true)
                shot("17f2-settings-hygiene")
            }
            if (group == "Language and identity") {
                if (countText("How Willow refers to you") != 1) {
                    throw AssertionError("Expected one How Willow refers to you heading")
                }
                tapText("App language")
                waitForText("Deutsch")
                shot("17c-settings-language-dialog")
                tapText("Cancel")
                rule.waitForIdle()
            }
            if (group == "Logging") {
                // Everyday numbers first; prediction controls and log groups stay folded.
                assertTextAbsent("Luteal phase")
                tapText("Manage custom symptoms")
                waitForText("Add a symptom")
                shot("17c0-custom-symptoms-empty")
                tapText("Add a symptom")
                rule.waitUntil(10_000) {
                    rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
                }
                waitForText("Save")
                rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Pelvic ache")
                shot("17c0b-custom-symptom-form")
                tapText("Save")
                waitForText("Pelvic ache")
                shot("17c0c-custom-symptom-added")
                pressBack()
                waitForText("Your goal")
                tapText("Prediction settings")
                waitForText("Luteal phase")
                waitForText("Learn from my history")
                shot("17c-settings-logging-prediction")
                tapText("Prediction settings")
                tapText("Log groups")
                waitForText("Log groups")
                waitForText("Sleep", substring = true)
                shot("17d-settings-log-groups")
                pressBack()
                waitForText("Your goal")
            }
            pressBack()
            waitForText("Private by design.", substring = true)
        }

        // ------------------------------------------------------------ Custom symptom shows in the daily log
        tapTab("Today")
        waitForText("How this is predicted")
        tapText("Edit today's log")
        rule.waitForIdle()
        if (rule.onAllNodesWithText("Add more details", ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) {
            tapText("Add more details")
        }
        scrollToText("Pelvic ache")
        waitForText("Pelvic ache")
        shot("17c1-quick-log-custom-symptom")
        // Intimacy log: the Intimacy card is shown in every mode. Pick Protected sex, add the
        // free note, then switch the goal back to Track my cycle.
        tapText("Save changes")
        waitForText("How this is predicted")
        tapTab("Settings")
        waitForText("Private by design.", substring = true)
        tapText("Logging")
        tapText("Trying to conceive")
        pressBack()
        waitForText("Private by design.", substring = true)
        tapTab("Today")
        waitForText("How this is predicted")
        tapText("Edit today's log")
        rule.waitForIdle()
        if (rule.onAllNodesWithText("Add more details", ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) {
            tapText("Add more details")
        }
        scrollToText("Intimacy")
        tapText("Protected sex")
        waitForText("Sex note (optional)")
        rule.onNodeWithTag("log_sex_note").performScrollTo().performTextInput("Felt relaxed")
        shot("17c2-quick-log-sex-note")
        tapText("Save changes")
        waitForText("How this is predicted")
        tapTab("Settings")
        waitForText("Private by design.", substring = true)
        tapText("Logging")
        tapText("Track my cycle")
        pressBack()
        waitForText("Private by design.", substring = true)

        // ------------------------------------------------------------ Data and backup: one erase entry
        tapText("Data and backup")
        waitForText("Your data")
        waitForText("Save backup")
        waitForText("Save encrypted backup")
        waitForText("Clinic PDF")
        // Off-phone encrypted backup asks for a passphrase first, then opens the file picker.
        tapText("Save encrypted backup")
        waitForText("Set a passphrase for this file")
        shot("17d-encrypted-backup-passphrase")
        tapText("Cancel")
        waitForText("Save backup")
        scrollToText("Erase all data and start over")
        waitForText("Erase all data and start over")
        if (countText("Erase all data and start over") != 1) {
            throw AssertionError("Expected exactly one erase entry on Data and backup")
        }
        shot("17e-settings-data-erase")

        // ------------------------------------------------------------ Encrypted backup with passphrase
        scrollToText("Automatic encrypted backup")
        rule.onAllNodes(isToggleable()).onFirst().performClick()
        rule.waitForIdle()
        waitForText("Set a backup passphrase")
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("willowtest123")
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("willowtest123")
        shot("18-backup-passphrase-dialog")
        tapText("Turn on backup")
        waitForText("Last automatic backup", substring = true, timeout = 30_000)
        shot("19-backup-enabled")
        pressBack()
        waitForText("Private by design.", substring = true)

        // ------------------------------------------------------------ Diagnostics (no second erase here)
        tapText("About and diagnostics")
        waitForText("App updates")
        waitForText("Willow version ${appVersionName()} (build ", substring = true)
        waitForText("GPL-3.0", substring = true)
        assertTextAbsent("Patterns")
        assertTextAbsent("Clinician summary")
        scrollToText("Open Help")
        waitForText("Open Help")
        tapText("Open Help")
        waitForText("Help")
        shot("27-help")
        pressBack()
        scrollToText("What's new")
        waitForText("What's new")
        tapText("What's new")
        waitForText("Version ${appVersionName()}")
        waitForText("Current version")
        shot("27b-whats-new")
        scrollToText("Version 1.5.1")
        waitForText("Version 1.5.1")
        pressBack()
        scrollToText("App updates")
        waitForText("App updates")
        scrollToText("Open diagnostics")
        waitForText("Open diagnostics")
        tapText("Open diagnostics")
        waitForText("Diagnostics")
        waitForText("Recent errors", substring = true)
        shot("20-diagnostics")
        waitForText("Clear error log")
        assertTextAbsent("Erase all data and start over")
        shot("21-diagnostics-errors")
        pressBack()
        scrollToText("App updates")
        waitForText("App updates")
        scrollToText("Learn")
        waitForText("Learn")
        tapText("Health articles and the simple guide", substring = true)
        waitForText("Health library")
        shot("24-learn-home")
        pressBack()
        scrollToText("App updates")
        waitForText("App updates")

        // ------------------------------------------------------------ Calendar: continuous scroll and Coming up panel
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val density = context.resources.displayMetrics.density
        val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
        val currentMonth = YearMonth.from(LocalDate.now())
        tapTab("Calendar")
        waitForText("Edit period dates")
        waitForText(currentMonth.format(monthFormat))

        // The Coming up button has a 48dp touch target and a clear accessible name.
        val comingUpName = context.getString(R.string.calendar_coming_up)
        waitForContentDescription(comingUpName)
        fun assertComingUpTarget(label: String) {
            val node = rule.onNodeWithTag("calendar_coming_up_button").fetchSemanticsNode()
            val widthDp = node.boundsInRoot.width / density
            val heightDp = node.boundsInRoot.height / density
            if (widthDp < 47.5f || heightDp < 47.5f) {
                throw AssertionError("$label touch target is ${widthDp}dp x ${heightDp}dp, smaller than 48dp")
            }
            rule.onNodeWithTag("calendar_coming_up_button").assertContentDescriptionEquals(comingUpName)
        }
        assertComingUpTarget("Coming up button")

        // No Coming up, Next predicted periods or Pregnant dates cards sit between calendar months.
        // The THIS MONTH badge in the current month header is not a card.
        if (countText("Next predicted periods") > 0 || countText("Coming up") > 0 || countText("Pregnant dates") > 0) {
            throw AssertionError("Calendar cards must not sit between months")
        }
        shot("28-calendar-continuous-today")

        // Scroll back to the past month, then forward to the future month, in the same list.
        fun monthListHeaderIndex(month: YearMonth): Int =
            java.time.temporal.ChronoUnit.MONTHS.between(YearMonth.of(1900, 1), month).toInt() * 2
        rule.onNodeWithTag("calendar_list")
            .performScrollToIndex(monthListHeaderIndex(currentMonth.minusMonths(1)))
        rule.waitForIdle()
        waitForText(currentMonth.minusMonths(1).format(monthFormat))
        shot("28a-calendar-continuous-past")
        rule.onNodeWithTag("calendar_today_button").performClick()
        rule.waitForIdle()
        waitForText(currentMonth.format(monthFormat))
        rule.onNodeWithTag("calendar_list")
            .performScrollToIndex(monthListHeaderIndex(currentMonth.plusMonths(1)))
        rule.waitForIdle()
        waitForText(currentMonth.plusMonths(1).format(monthFormat))
        shot("28b-calendar-continuous-future")

        // The Coming up panel opens from the button.
        rule.onNodeWithTag("calendar_coming_up_button").performClick()
        rule.waitForIdle()
        waitForText("Coming up")
        waitForText("This month")
        shot("29-calendar-coming-up-panel")
        closeComingUp()
    }

    /** Closes the Coming up panel by its own button, without scrolling the month list behind it. */
    private fun closeComingUp() {
        rule.onNodeWithTag("calendar_coming_up_close").performScrollTo().performClick()
        rule.waitForIdle()
    }

}
