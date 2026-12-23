package com.mangotini.willow

import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.KeyEvent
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
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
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

    @Test
    fun fullJourney() {
        // ------------------------------------------------------------ Onboarding
        waitForText("Get started")
        shot("01-onboarding-start")
        tapText("Get started")
        waitForText("Continue")
        shot("02-onboarding-goal")
        tapText("Continue")
        waitForText("Continue")
        shot("03-onboarding-date")
        tapText("Continue")
        waitForText("Start using Willow")
        shot("04-onboarding-summary")
        tapText("Start using Willow")

        // ------------------------------------------------------------ Today and one-tap quick log
        tapText("Log today")
        waitForText("Quick log")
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
        rule.onAllNodesWithContentDescription("Back").onFirst().performClick()
        rule.waitForIdle()

        // ------------------------------------------------------------ Charts tab
        tapTab("Cycles")
        waitForText("Charts")
        waitForText("Cycle length over time")
        shot("13-charts-top")
        scrollToText("Weight")
        waitForText("Weight")
        shot("14-charts-lower")
        scrollToText("Charts")
        rule.onNodeWithTag("charts_cycles_button").performClick()
        rule.waitForIdle()
        waitForText("Your cycles")
        shot("15-cycles-list")

        // ------------------------------------------------------------ Past period and earlier calendar month
        // Log a period two months back, then move the calendar to that month and find its marks.
        val today = LocalDate.now()
        val pastStart = today.minusMonths(2).withDayOfMonth(10)
        val pastMonthName = pastStart.format(DateTimeFormatter.ofPattern("MMMM", Locale.US))
        tapText("Log past period")
        waitForText("Log a past period")
        var sawDay = false
        for (i in 0 until 6) {
            rule.waitForIdle()
            if (rule.onAllNodesWithContentDescription("10 $pastMonthName", substring = true).fetchSemanticsNodes().isNotEmpty()) {
                sawDay = true
                break
            }
            rule.onAllNodesWithContentDescription("Previous month").onFirst().performClick()
            rule.waitForIdle()
        }
        if (!sawDay) throw AssertionError("Could not find 10 $pastMonthName in the past period picker")
        rule.onAllNodesWithContentDescription("10 $pastMonthName", substring = true).onFirst().performClick()
        rule.waitForIdle()
        shot("15b-past-period-picker")
        tapText("Log period")
        rule.waitForIdle()

        tapTab("Calendar")
        val monthsBack = ChronoUnit.MONTHS.between(YearMonth.from(pastStart), YearMonth.from(today)).toInt()
        repeat(monthsBack) {
            rule.onAllNodesWithContentDescription("Previous month").onFirst().performClick()
            rule.waitForIdle()
        }
        waitForContentDescription("10 $pastMonthName, period day")
        shot("15c-calendar-earlier-month")
        repeat(monthsBack) {
            rule.onAllNodesWithContentDescription("Next month").onFirst().performClick()
            rule.waitForIdle()
        }
        waitForText("Mark pregnant dates")

        // ------------------------------------------------------------ Calendar: pregnant range (current month)
        tapText("Mark pregnant dates")
        waitForText("Pregnant dates")
        shot("11-pregnant-dialog")
        tapText("Save")
        waitForText("Pregnant dates")
        shot("12-calendar-pregnant-range")

        // ------------------------------------------------------------ Settings groups
        tapTab("Settings")
        waitForText("Choose a group to open its settings.")

        // The top level shows only the 6 groups, with no other buttons, cards or version footer.
        val groupTitles = listOf(
            "Logging",
            "Reminders",
            "Privacy and lock",
            "Data and backup",
            "Language and identity",
            "About and diagnostics"
        )
        for (title in groupTitles) waitForText(title)
        assertTextAbsent("Open privacy screen")
        assertTextAbsent("Check for updates")
        assertTextAbsent("Update")
        assertTextAbsent("Open Learn")
        assertTextAbsent("Patterns")
        assertTextAbsent("Willow Period Tracker")
        assertTextAbsent("Willow version", substring = true)
        assertTextAbsent("App updates")
        shot("16-settings-groups")

        val groups = listOf(
            "Logging" to "Your goal",
            "Reminders" to "Notification detail",
            "Privacy and lock" to "Open privacy screen",
            "Language and identity" to "App language",
            "About and diagnostics" to "Check for updates",
            "Data and backup" to "Your data"
        )
        for ((group, expected) in groups) {
            tapText(group)
            waitForText(expected)
            shot("17-settings-" + group.lowercase().replace(' ', '-'))
            // The back arrow is the first list item and can scroll off screen, so use the Back key.
            pressBack()
            waitForText("Choose a group to open its settings.")
        }

        // ------------------------------------------------------------ Encrypted backup with passphrase
        tapText("Data and backup")
        waitForText("Your data")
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
        waitForText("Choose a group to open its settings.")

        // ------------------------------------------------------------ Diagnostics
        tapText("About and diagnostics")
        waitForText("App updates")
        tapText("Open diagnostics")
        waitForText("Diagnostics")
        waitForText("Recent errors", substring = true)
        shot("20-diagnostics")
        waitForText("Clear error log")
        shot("21-diagnostics-errors")
    }
}
