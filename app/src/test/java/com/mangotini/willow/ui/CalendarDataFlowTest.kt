package com.mangotini.willow.ui

import androidx.test.core.app.ApplicationProvider
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.WillowApp
import com.mangotini.willow.domain.FlowLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Checks the real data path: past periods logged through the view model reach the calendar. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CalendarDataFlowTest {

    @Test
    fun loggedPastPeriodsStayInStateLogs() {
        val app = ApplicationProvider.getApplicationContext<WillowApp>()
        kotlinx.coroutines.runBlocking { app.container.logDao.clear() }
        val vm = MainViewModel(app)
        waitFor("loaded") { vm.state.value.loaded }
        val today = LocalDate.now()
        val oldStart = today.minusMonths(6).withDayOfMonth(10)
        val otherStart = today.minusMonths(2).withDayOfMonth(5)
        vm.completeOnboarding(com.mangotini.willow.domain.Goal.TRACK_CYCLE, today.withDayOfMonth(1), 28, 5)
        waitFor("onboarded") { vm.state.value.profile.onboarded }
        vm.logPeriod(oldStart)
        waitFor("first past period") { vm.state.value.logs[oldStart]?.isPeriodDay == true }
        vm.logPeriod(otherStart)
        waitFor("second past period") { vm.state.value.logs[otherStart]?.isPeriodDay == true }
        vm.saveLog(
            com.mangotini.willow.domain.DayLog(
                date = today.minusMonths(4).withDayOfMonth(3),
                flow = FlowLevel.SPOTTING,
                symptoms = setOf("Cramps"),
                moods = setOf("Calm")
            )
        )
        waitFor("spotting day") { vm.state.value.logs.keys.any { it.monthValue == today.minusMonths(4).monthValue && it.dayOfMonth == 3 } }

        val logs = vm.state.value.logs
        val oldDays = (0L..4L).map { oldStart.plusDays(it) }
        val otherDays = (0L..4L).map { otherStart.plusDays(it) }
        assertEquals(5, oldDays.count { logs[it]?.isPeriodDay == true })
        assertEquals(5, otherDays.count { logs[it]?.isPeriodDay == true })
        assertEquals(FlowLevel.SPOTTING, logs[today.minusMonths(4).withDayOfMonth(3)]?.flow)
        assertTrue(logs[today.minusMonths(4).withDayOfMonth(3)]?.symptoms?.contains("Cramps") == true)
        println("LOGS=" + logs.keys.sorted())
    }

    private fun waitFor(what: String, timeoutMs: Long = 10_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(50)
        }
        throw AssertionError("Timeout waiting for $what")
    }
}
