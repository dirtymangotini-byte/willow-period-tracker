package com.mangotini.willow.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.data.UserProfile
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.ui.CalendarScreen
import com.mangotini.willow.ui.CyclesScreen
import com.mangotini.willow.ui.LogScreen
import com.mangotini.willow.ui.OnboardingScreen
import com.mangotini.willow.ui.SettingsScreen
import com.mangotini.willow.ui.TodayScreen
import com.mangotini.willow.ui.theme.WillowTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * Renders the main screens on the JVM with Robolectric and saves PNG files into
 * docs/screenshots. These are excluded from normal test runs; see app/build.gradle.kts.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 23)

    private fun day(text: String): LocalDate = LocalDate.parse(text)

    private fun run(start: String, length: Int): List<LocalDate> =
        (0 until length).map { day(start).plusDays(it.toLong()) }

    private fun sampleState(): WillowUiState {
        // Four steady period starts (3 complete cycles) so the honest forecast rule allows a date.
        val periodDays = (run("2026-09-05", 5) + run("2026-10-03", 5) + run("2026-10-31", 5) + run("2026-11-28", 5))
            .filter { !it.isAfter(today) }
            .toSet()
        val logs = periodDays.associateWith { DayLog(date = it, flow = FlowLevel.MEDIUM) }.toMutableMap()
        logs[day("2026-12-08")] = DayLog(
            date = day("2026-12-08"),
            discharge = "Egg white",
            sex = "Protected",
            note = "Felt a twinge on the right side."
        )
        logs[day("2026-12-19")] = DayLog(
            date = day("2026-12-19"),
            moods = setOf("Calm"),
            waterMl = 2000
        )
        logs[today] = DayLog(
            date = today,
            symptoms = setOf("Cramps", "Bloating", "Cravings"),
            moods = setOf("Low energy", "Irritable"),
            waterMl = 1500,
            temperatureC = 36.6,
            weightKg = 61.8,
            note = "Felt tired after lunch. Early night."
        )

        val profile = UserProfile(
            onboarded = true,
            goal = Goal.TRYING_TO_CONCEIVE,
            lastPeriodStart = day("2026-11-28"),
            averageCycleLength = 28,
            periodLength = 5,
            lutealPhase = 14
        )
        val reminders = ReminderSettings(
            dailyLogEnabled = true,
            dailyLogMinutes = 20 * 60,
            periodEnabled = true,
            periodDaysBefore = 2
        )
        val prediction = CyclePredictor.predict(profile.toCycleProfile(), periodDays, today)
        return WillowUiState(
            loaded = true,
            profile = profile,
            reminders = reminders,
            logs = logs,
            prediction = prediction
        )
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * 0.6f).toInt(),
            (bitmap.height * 0.6f).toInt(),
            true
        )
        val dir = File("../docs/screenshots")
        dir.mkdirs()
        FileOutputStream(File(dir, "$name.png")).use { out ->
            scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun todayScreen() {
        val state = sampleState()
        compose.setContent {
            WillowTheme {
                TodayScreen(
                    state = state,
                    onOpenLog = {},
                    onOpenCycles = {},
                    onOpenSettingsLogging = {},
                    onOpenSettingsUpdates = {},
                    onDismissUpdate = {},
                    onOpenPatterns = {}
                )
            }
        }
        capture("01-today")
    }

    @Test
    fun calendarScreen() {
        val state = sampleState()
        compose.setContent {
            WillowTheme {
                CalendarScreen(logs = state.logs, prediction = state.prediction!!, onOpenLog = {})
            }
        }
        capture("02-calendar")
    }

    @Test
    fun dailyLogScreen() {
        val state = sampleState()
        compose.setContent {
            WillowTheme {
                LogScreen(state = state, date = today, onBack = {}, onSave = {})
            }
        }
        capture("03-daily-log")
    }

    @Test
    fun cyclesScreen() {
        val state = sampleState()
        compose.setContent {
            WillowTheme {
                CyclesScreen(prediction = state.prediction!!)
            }
        }
        capture("04-cycles")
    }

    @Test
    fun settingsScreen() {
        val state = sampleState()
        val viewModel = MainViewModel(ApplicationProvider.getApplicationContext())
        compose.setContent {
            WillowTheme {
                SettingsScreen(state = state, viewModel = viewModel)
            }
        }
        capture("05-settings")
    }

    @Test
    @Config(qualifiers = "w412dp-h2300dp-xhdpi")
    fun settingsHealthConnectAndDataScreenshot() {
        val state = sampleState()
        val viewModel = MainViewModel(ApplicationProvider.getApplicationContext())
        compose.setContent {
            WillowTheme {
                SettingsScreen(state = state, viewModel = viewModel)
            }
        }
        capture("09-settings-health-connect")
    }

    @Test
    fun onboardingGoal() {
        compose.setContent {
            WillowTheme {
                OnboardingScreen(onFinish = { _, _, _, _ -> })
            }
        }
        capture("06-onboarding-goal")
    }

    @Test
    fun onboardingDate() {
        compose.setContent {
            WillowTheme {
                OnboardingScreen(onFinish = { _, _, _, _ -> })
            }
        }
        compose.onNodeWithText("Get started").performClick()
        capture("07-onboarding-date")
    }

    @Test
    fun onboardingSummary() {
        compose.setContent {
            WillowTheme {
                OnboardingScreen(onFinish = { _, _, _, _ -> })
            }
        }
        compose.onNodeWithText("Get started").performClick()
        compose.onNodeWithText("Continue").performClick()
        compose.onNodeWithText("Continue").performClick()
        capture("08-onboarding-summary")
    }
}
