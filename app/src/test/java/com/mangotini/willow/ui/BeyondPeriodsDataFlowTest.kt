package com.mangotini.willow.ui

import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.R
import com.mangotini.willow.WillowApp
import com.mangotini.willow.domain.CalendarWidgetModel
import com.mangotini.willow.domain.ContraceptionKind
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.CycleProfile
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.HygieneProduct
import com.mangotini.willow.domain.PillMark
import com.mangotini.willow.domain.PillPack
import com.mangotini.willow.domain.NotificationStyle
import com.mangotini.willow.widget.CalendarWidgetProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Widget views smoke test for 1.8.0. The ViewModel and DataStore path is covered in CalendarDataFlowTest. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BeyondPeriodsDataFlowTest {

    private fun waitFor(what: String, timeoutMs: Long = 10_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(50)
        }
        throw AssertionError("Timeout waiting for $what")
    }

    @Test
    fun widgetViews_buildAndShowRecordedAndEstimatedMarks() {
        val app = ApplicationProvider.getApplicationContext<WillowApp>()
        val today = LocalDate.now()
        // Five complete cycles ending with a period that includes today.
        val logs = mutableMapOf<LocalDate, DayLog>()
        val starts = listOf(140L, 112L, 84L, 56L, 28L, 0L).map { today.minusDays(it) }
        for (start in starts) {
            for (i in 0L..4L) logs[start.plusDays(i)] = DayLog(date = start.plusDays(i), flow = FlowLevel.MEDIUM)
        }
        val prediction = CyclePredictor.predict(
            CycleProfile(lastPeriodStart = starts.last()),
            logs.values.filter { it.isPeriodDay }.map { it.date },
            today
        )
        val model = CalendarWidgetModel.build(today, logs, prediction, showFertility = true, discreet = false)
        val views = CalendarWidgetProvider.buildRemoteViews(app, model, 1)
        val parent = FrameLayout(app)
        val view = views.apply(app, parent)
        assertNotNull(view)
        val title = view.findViewById<TextView>(R.id.widget_title)
        assertTrue(title.text.toString().contains("Willow calendar"))
        // Today is a recorded period day in this history.
        assertTrue(model.days.first { it.date == today }.mark == com.mangotini.willow.domain.WidgetMark.RECORDED)

        // Discreet mode: no period or fertile words in the inflated widget.
        val discreet = CalendarWidgetModel.build(today, logs, prediction, showFertility = true, discreet = true)
        val discreetView = CalendarWidgetProvider.buildRemoteViews(app, discreet, 1).apply(app, FrameLayout(app))
        val discreetTitle = discreetView.findViewById<TextView>(R.id.widget_title).text.toString()
        val discreetLegend = discreetView.findViewById<TextView>(R.id.widget_legend)
        assertEquals("Willow", discreetTitle)
        assertEquals(android.view.View.GONE, discreetLegend.visibility)

        // Refused forecast: no estimated marks are drawn.
        val refusedLogs = mapOf(today.minusDays(3) to DayLog(date = today.minusDays(3), flow = FlowLevel.MEDIUM))
        val refused = CyclePredictor.predict(
            CycleProfile(lastPeriodStart = today.minusDays(3)),
            listOf(today.minusDays(3)),
            today
        )
        val refusedModel = CalendarWidgetModel.build(today, refusedLogs, refused, showFertility = true, discreet = false)
        assertTrue(refusedModel.days.none {
            it.mark == com.mangotini.willow.domain.WidgetMark.ESTIMATED_PERIOD ||
                it.mark == com.mangotini.willow.domain.WidgetMark.ESTIMATED_FERTILE
        })
    }
}
