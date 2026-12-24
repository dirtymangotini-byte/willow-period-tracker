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

        // Beyond periods (1.8.0): pill pack, renewal date, hygiene reminder and discreet settings
        // travel through the same view model, data store and codecs.
        vm.setPillPack(today.minusDays(2), 21)
        waitFor("pill pack saved") { vm.state.value.pillPack == com.mangotini.willow.domain.PillPack(today.minusDays(2), 21) }
        vm.markPill(today, com.mangotini.willow.domain.PillMark.TAKEN)
        waitFor("pill taken") { vm.state.value.pillMarks[today] == com.mangotini.willow.domain.PillMark.TAKEN }
        vm.markPill(today, com.mangotini.willow.domain.PillMark.SKIPPED)
        waitFor("pill skipped") { vm.state.value.pillMarks[today] == com.mangotini.willow.domain.PillMark.SKIPPED }
        vm.markPill(today, com.mangotini.willow.domain.PillMark.SKIPPED)
        waitFor("pill mark cleared by a second tap") { vm.state.value.pillMarks[today] == null }
        vm.removePillPack()
        waitFor("pill pack removed") { vm.state.value.pillPack == null && vm.state.value.pillMarks.isEmpty() }

        vm.addContraception(com.mangotini.willow.domain.ContraceptionKind.IUD, today.minusDays(30), today.plusDays(4))
        waitFor("contraception added") { vm.state.value.contraception.size == 1 }
        val method = vm.state.value.contraception.single()
        assertEquals(com.mangotini.willow.domain.ContraceptionKind.IUD, method.kind)
        assertEquals(today.plusDays(4), method.renewalDue)
        assertTrue(method.isDueSoon(today))
        vm.addContraception(com.mangotini.willow.domain.ContraceptionKind.PATCH, today, today.minusDays(1))
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        Thread.sleep(150)
        assertEquals(1, vm.state.value.contraception.size)
        vm.removeContraception(method)
        waitFor("contraception removed") { vm.state.value.contraception.isEmpty() }

        vm.setHygieneEnabled(com.mangotini.willow.domain.HygieneProduct.PAD, true)
        waitFor("pad hygiene on") { vm.state.value.hygiene.first { it.product == com.mangotini.willow.domain.HygieneProduct.PAD }.enabled }
        vm.setHygieneInterval(com.mangotini.willow.domain.HygieneProduct.PAD, 5)
        waitFor("pad interval 5") { vm.state.value.hygiene.first { it.product == com.mangotini.willow.domain.HygieneProduct.PAD }.intervalHours == 5 }
        vm.markHygieneChanged(com.mangotini.willow.domain.HygieneProduct.PAD)
        waitFor("pad changed") { vm.state.value.hygiene.first { it.product == com.mangotini.willow.domain.HygieneProduct.PAD }.lastChangedMillis != null }
        assertTrue(vm.state.value.hygiene.first { it.product == com.mangotini.willow.domain.HygieneProduct.TAMPON }.lastChangedMillis == null)

        assertEquals(com.mangotini.willow.domain.NotificationStyle.HIDDEN, vm.state.value.privacy.notificationStyle)
        assertTrue(vm.state.value.privacy.hideNotificationContentOnLockScreen)
        vm.setNeutralNotifications(true)
        waitFor("neutral wording on") { vm.state.value.privacy.neutralNotifications }
        vm.setHideNotificationContentOnLockScreen(false)
        waitFor("lock screen hiding off") { !vm.state.value.privacy.hideNotificationContentOnLockScreen }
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
