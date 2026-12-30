package com.mangotini.willow.ui

import androidx.test.core.app.ApplicationProvider
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.WillowApp
import com.mangotini.willow.data.toEntity
import com.mangotini.willow.domain.CalendarMonthMarks
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.Goal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Checks the real data path: past periods logged through the view model reach the calendar. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CalendarDataFlowTest {

    /**
     * Robolectric builds a new Application and data directory for each test, but the
     * preferencesDataStore delegate is a process-wide singleton. Drop its cached store so
     * each test opens DataStore for its own application directory.
     */
    @Before
    fun resetDataStoreSingleton() {
        val holder = Class.forName("com.mangotini.willow.data.ProfileRepositoryKt")
        val delegateField = holder.getDeclaredField("willowDataStore\$delegate").apply { isAccessible = true }
        val delegate = delegateField.get(null)
        val instanceField = delegate.javaClass.getDeclaredField("INSTANCE").apply { isAccessible = true }
        instanceField.set(delegate, null)
    }

    @Test
    fun loggedPastPeriodsStayInStateLogs() {
        val app = ApplicationProvider.getApplicationContext<WillowApp>()
        kotlinx.coroutines.runBlocking { app.container.logDao.clear() }
        val vm = MainViewModel(app)
        waitFor("loaded") { vm.state.value.loaded }
        val today = LocalDate.now()
        val oldStart = today.minusMonths(6).withDayOfMonth(10)
        val otherStart = today.minusMonths(2).withDayOfMonth(5)
        vm.completeOnboarding(Goal.TRACK_CYCLE, today.withDayOfMonth(1), 28, 5)
        waitFor("onboarded") { vm.state.value.profile.onboarded }
        vm.logPeriod(oldStart)
        waitFor("first past period") { vm.state.value.logs[oldStart]?.isPeriodDay == true }
        vm.logPeriod(otherStart)
        waitFor("second past period") { vm.state.value.logs[otherStart]?.isPeriodDay == true }
        vm.saveLog(
            DayLog(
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

    @Test
    fun loggingAPeriodDayFillsTheAveragePeriodLengthIncludingFutureDays() {
        val app = ApplicationProvider.getApplicationContext<WillowApp>()
        val today = LocalDate.now()
        kotlinx.coroutines.runBlocking {
            app.container.logDao.clear()
            app.container.repository.completeOnboarding(Goal.TRACK_CYCLE, today.minusDays(10), 28, 6)
        }
        val vm = MainViewModel(app)
        waitFor("loaded") {
            vm.state.value.loaded && vm.state.value.profile.onboarded && vm.state.value.profile.periodLength == 6
        }

        // Log today as the first day of a period. Today and the next days up to the average
        // period length (6 days) must become period days, including tomorrow and later days.
        vm.saveLog(DayLog(date = today, flow = FlowLevel.MEDIUM))
        waitFor("auto-filled period days") { vm.state.value.logs[today.plusDays(5)]?.isPeriodDay == true }
        val expected = (0L..5L).map { today.plusDays(it) }
        for (date in expected) {
            assertEquals("$date must be a period day", true, vm.state.value.logs[date]?.isPeriodDay)
        }
        assertEquals("The day after the average length must not be a period day", false, vm.state.value.logs[today.plusDays(6)]?.isPeriodDay == true)

        // The calendar marks tomorrow as a recorded period day, not as only predicted.
        val prediction = vm.state.value.prediction!!
        val tomorrow = today.plusDays(1)
        val marks = CalendarMonthMarks.forDay(
            tomorrow,
            vm.state.value.logs[tomorrow],
            CyclePredictor.statusFor(prediction, tomorrow)
        )
        assertEquals(true, marks.loggedPeriod)

        // Per-day flow is optional and editable: change tomorrow's flow, then remove it.
        vm.saveLog(DayLog(date = tomorrow, flow = FlowLevel.HEAVY))
        waitFor("flow changed") { vm.state.value.logs[tomorrow]?.flow == FlowLevel.HEAVY }
        vm.saveLog(DayLog(date = tomorrow, flow = null))
        waitFor("period day removed") { vm.state.value.logs[tomorrow]?.isPeriodDay != true }
        assertEquals(false, vm.state.value.logs[tomorrow]?.isPeriodDay == true)
        // The other filled days stay period days.
        assertEquals(true, vm.state.value.logs[today.plusDays(2)]?.isPeriodDay)
    }

    @Test
    fun loggingANewPeriod_clearsStalePredictionAndMovesNextPeriodAndFertileWindow() {
        val app = ApplicationProvider.getApplicationContext<WillowApp>()
        val today = LocalDate.now()
        val previousStart = today.minusDays(29)
        // Steady 28 day history whose last period started on Dec 1, so the old prediction
        // expects the next period on Dec 29.
        val pastDays = (0..6).flatMap { back ->
            val start = today.minusDays(29 + 28L * back)
            (0L..4L).map { offset -> start.plusDays(offset) }
        }
        kotlinx.coroutines.runBlocking {
            app.container.logDao.clear()
            app.container.repository.completeOnboarding(Goal.TRACK_CYCLE, pastDays.first(), 28, 5)
            app.container.logDao.upsertAll(pastDays.map { DayLog(date = it, flow = FlowLevel.MEDIUM).toEntity() })
        }
        val vm = MainViewModel(app)
        waitFor("loaded with history") {
            vm.state.value.loaded && vm.state.value.profile.onboarded && vm.state.value.logs.size >= pastDays.size
        }
        waitFor("old prediction") { vm.state.value.prediction?.cycleStart == previousStart }
        assertEquals(today.minusDays(1), vm.state.value.prediction!!.nextPeriodStart)

        // Log the new period today: it starts one day after the old predicted start.
        vm.saveLog(DayLog(date = today, flow = FlowLevel.MEDIUM))
        waitFor("new period prediction") {
            vm.state.value.prediction?.cycleStart == today && vm.state.value.logs[today.plusDays(4)]?.isPeriodDay == true
        }
        val after = vm.state.value.prediction!!
        assertEquals("Unexpected new prediction: $after", today.plusDays(28), after.nextPeriodStart)
        assertEquals(today.plusDays(9), after.fertileStart)
        assertEquals(today.plusDays(14), after.fertileEnd)

        // No predicted period or period range stays on 29 December or any earlier day.
        var day = previousStart
        while (day.isBefore(today)) {
            val status = CyclePredictor.statusFor(after, day)
            assertFalse("$day must not be a predicted period day", status.isPredictedPeriod)
            assertFalse("$day must not be in a period estimate range", status.isPeriodRange)
            day = day.plusDays(1)
        }
        assertTrue(CyclePredictor.statusFor(after, today.plusDays(28)).isPredictedPeriod)
        assertTrue(CyclePredictor.statusFor(after, today.plusDays(9)).isFertile)
        assertFalse(CyclePredictor.statusFor(after, today.plusDays(8)).isFertile)

        // Removing the newest period moves the prediction back to the old cycle.
        vm.deletePeriod(today)
        waitFor("prediction after delete") {
            vm.state.value.logs[today]?.isPeriodDay != true && vm.state.value.prediction?.cycleStart == previousStart
        }
        val removed = vm.state.value.prediction!!
        assertEquals(today.minusDays(1), removed.nextPeriodStart)
        assertTrue(removed.isLate)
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
