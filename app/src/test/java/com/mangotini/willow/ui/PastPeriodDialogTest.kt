package com.mangotini.willow.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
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
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Drives the "Log a past period" dialog the same way the emulator test does. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class PastPeriodDialogTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun dialogConfirmReturnsSelectedDate() {
        val today = LocalDate.of(2026, 12, 23)
        val target = today.minusMonths(2).withDayOfMonth(10)
        val monthName = target.format(DateTimeFormatter.ofPattern("MMMM", Locale.US))
        var picked: LocalDate? = null
        compose.setContent {
            WillowTheme {
                LogPastPeriodDialog(today = today, onDismiss = {}, onConfirm = { picked = it })
            }
        }
        compose.waitForIdle()
        var sawDay = false
        for (i in 0 until 6) {
            compose.waitForIdle()
            if (compose.onAllNodesWithContentDescription("10 $monthName", substring = true).fetchSemanticsNodes().isNotEmpty()) {
                sawDay = true
                break
            }
            compose.onAllNodesWithContentDescription("Previous month").onFirst().performClick()
            compose.waitForIdle()
        }
        assertTrue("Pick day 10 of $monthName in the picker", sawDay)
        compose.onAllNodesWithContentDescription("10 $monthName", substring = true).onFirst().performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("Log period").onFirst().performClick()
        compose.waitForIdle()
        assertEquals(target, picked)
    }
}
