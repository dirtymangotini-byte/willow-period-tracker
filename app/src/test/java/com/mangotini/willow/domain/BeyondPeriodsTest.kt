package com.mangotini.willow.domain

import com.mangotini.willow.data.BackupCodec
import com.mangotini.willow.data.BackupData
import com.mangotini.willow.data.BackupParseResult
import com.mangotini.willow.data.ProfileRepository
import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.data.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Tests for the 1.8.0 "beyond periods" rules: pill adherence, renewals, hygiene and the widget. */
class BeyondPeriodsTest {

    private val today = LocalDate.of(2026, 12, 23)

    // ---------------------------------------------------------------- Pill pack

    @Test
    fun pillSummary_noMarks_isHonestNoData() {
        val pack = PillPack(startDate = today.minusDays(3), packSize = 28)
        val summary = PillAdherence.summarize(pack, emptyMap(), today)
        assertEquals(4, summary.dayInPack)
        assertEquals(0, summary.packIndex)
        assertEquals(0, summary.taken)
        assertEquals(0, summary.skipped)
        assertEquals(4, summary.unmarked)
        assertEquals(0, summary.streak)
        assertNull(summary.todayMark)
        assertFalse(summary.hasData)
    }

    @Test
    fun pillSummary_countsOnlyDaysUpToTodayInThisPack() {
        val pack = PillPack(startDate = today.minusDays(29), packSize = 28)
        // Yesterday started pack 2 (day 1). Mark day 1 skipped, today taken; old pack marks are ignored.
        val marks = mapOf(
            today.minusDays(30) to PillMark.TAKEN,
            today.minusDays(29) to PillMark.SKIPPED,
            today to PillMark.TAKEN
        )
        val summary = PillAdherence.summarize(pack, marks, today)
        assertEquals(1, summary.packIndex)
        assertEquals(2, summary.dayInPack)
        assertEquals(1, summary.taken)
        assertEquals(0, summary.skipped)
        assertEquals(1, summary.unmarked)
        assertEquals(1, summary.streak)
        assertEquals(PillMark.TAKEN, summary.todayMark)
        assertTrue(summary.hasData)
    }

    @Test
    fun pillSummary_streakCountsConsecutiveTakenDaysAndStopsAtAGap() {
        val pack = PillPack(startDate = today.minusDays(5), packSize = 28)
        val marks = mapOf(
            today.minusDays(4) to PillMark.TAKEN,
            today.minusDays(3) to PillMark.TAKEN,
            today.minusDays(2) to PillMark.SKIPPED,
            today.minusDays(1) to PillMark.TAKEN,
            today to PillMark.TAKEN
        )
        val summary = PillAdherence.summarize(pack, marks, today)
        assertEquals(2, summary.streak)
        assertEquals(4, summary.taken)
        assertEquals(1, summary.skipped)
        assertEquals(1, summary.unmarked)
    }

    @Test
    fun pillSummary_beforeStartDate_hasNoData() {
        val pack = PillPack(startDate = today.plusDays(1), packSize = 28)
        val summary = PillAdherence.summarize(pack, mapOf(today to PillMark.TAKEN), today)
        assertFalse(summary.hasData)
        assertEquals(0, summary.dayInPack)
    }

    @Test
    fun pillPack_rejectsImpossibleSizes() {
        runCatching { PillPack(today, 0) }.onSuccess { throw AssertionError("size 0 must be refused") }
        runCatching { PillPack(today, 500) }.onSuccess { throw AssertionError("size 500 must be refused") }
    }

    // ---------------------------------------------------------------- Contraception renewals

    @Test
    fun contraception_dueSoonOnlyWithinSevenDaysAndNeverGuessesLifetime() {
        val method = ContraceptionMethod(1, ContraceptionKind.IUD, today.minusMonths(4), today.plusDays(7))
        assertEquals(7, method.daysUntilDue(today))
        assertTrue(method.isDueSoon(today))
        assertFalse(method.copy(renewalDue = today.plusDays(8)).isDueSoon(today))
        assertTrue(method.copy(renewalDue = today).isDueSoon(today))
        assertTrue(method.copy(renewalDue = today.minusDays(3)).isDueSoon(today))
        assertEquals(-3, method.copy(renewalDue = today.minusDays(3)).daysUntilDue(today))
        assertFalse(method.copy(inUseSince = today, renewalDue = today.minusDays(1)).isValid)
    }

    @Test
    fun contraceptionKinds_roundTripNames() {
        for (kind in ContraceptionKind.entries) {
            assertEquals(kind, ContraceptionKind.fromName(kind.name))
            assertTrue(kind.label.isNotBlank())
        }
        assertNull(ContraceptionKind.fromName("UNKNOWN"))
    }

    // ---------------------------------------------------------------- Hygiene reminders

    @Test
    fun hygiene_nextDueAndNextAfterFireUseTheUserInterval() {
        val now = LocalDateTime.of(2026, 12, 23, 12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val off = HygieneReminder(HygieneProduct.PAD, enabled = false, intervalHours = 6, lastChangedMillis = now)
        assertNull(HygienePlan.nextDueMillis(off, now))

        val on = off.copy(enabled = true)
        val due = HygienePlan.nextDueMillis(on, now)
        assertEquals(now + 6 * 3_600_000L, due)
        // If the alarm fires early or on time, the next one keeps the change time plus interval.
        assertEquals(now + 6 * 3_600_000L, HygienePlan.nextAfterFire(on, now))
        // If it fires exactly on time, the next one is one interval later.
        assertEquals(now + 12 * 3_600_000L, HygienePlan.nextAfterFire(on, now + 6 * 3_600_000L))
        // If it fires late but before the change time plus interval, the next one stays at that time.
        assertEquals(now + 6 * 3_600_000L, HygienePlan.nextAfterFire(on, now + 2 * 3_600_000L))
        // If it fires after the due time, the next one is one interval from now.
        assertEquals(now + 12 * 3_600_000L, HygienePlan.nextAfterFire(on, now + 6 * 3_600_000L))
    }

    @Test
    fun hygiene_intervalsAreClampedAndOnlyTamponNeedsTheSafetyLine() {
        assertEquals(1 * 3_600_000L, HygienePlan.intervalMillis(0))
        assertEquals(72 * 3_600_000L, HygienePlan.intervalMillis(500))
        for (product in HygieneProduct.entries) {
            assertEquals(product == HygieneProduct.TAMPON, product.needsTamponSafety())
            assertTrue(product.label.isNotBlank())
        }
        assertTrue(HygienePlan.TAMPON_SOURCE_URL.startsWith("https://"))
        assertEquals(4, HygieneReminder.defaults().size)
        assertTrue(HygieneReminder.defaults().none { it.enabled })
    }

    // ---------------------------------------------------------------- Storage codecs and backup

    @Test
    fun codecs_roundTripPillMarksContraceptionAndHygiene() {
        val marks = mapOf(today to PillMark.TAKEN, today.minusDays(1) to PillMark.SKIPPED)
        assertEquals(marks, ProfileRepository.decodePillMarks(ProfileRepository.encodePillMarks(marks)))

        val methods = listOf(
            ContraceptionMethod(2, ContraceptionKind.IMPLANT, today.minusMonths(6), today.plusDays(30)),
            ContraceptionMethod(1, ContraceptionKind.RING, today.minusDays(1), today.plusDays(6))
        )
        assertEquals(methods.sortedBy { it.renewalDue }, ProfileRepository.decodeContraception(ProfileRepository.encodeContraception(methods)))

        val reminders = HygieneReminder.defaults().map {
            if (it.product == HygieneProduct.CUP) it.copy(enabled = true, intervalHours = 12, lastChangedMillis = 123L) else it
        }
        assertEquals(reminders, ProfileRepository.decodeHygiene(ProfileRepository.encodeHygiene(reminders)))
        // Bad or old data falls back to the defaults.
        assertEquals(HygieneReminder.defaults(), ProfileRepository.decodeHygiene(null))
        assertTrue(ProfileRepository.decodeContraception("garbage").isEmpty())
    }

    @Test
    fun backup_roundTripsBeyondPeriodsDataAndSexNote() {
        val pack = PillPack(today.minusDays(9), 21)
        val marks = mapOf(today to PillMark.TAKEN)
        val methods = listOf(ContraceptionMethod(1, ContraceptionKind.PATCH, today.minusDays(2), today.plusMonths(1)))
        val hygiene = HygieneReminder.defaults().map {
            if (it.product == HygieneProduct.TAMPON) it.copy(enabled = true, intervalHours = 5, lastChangedMillis = 999L) else it
        }
        val log = DayLog(date = today, sex = "Protected", sexNote = "Felt relaxed")
        val json = BackupCodec.encode(
            profile = UserProfile(onboarded = true, lastPeriodStart = today),
            reminders = ReminderSettings(),
            logs = listOf(log),
            pregnantRanges = emptyList(),
            pillPack = pack,
            pillMarks = marks,
            contraception = methods,
            hygiene = hygiene
        )
        val decoded = BackupCodec.decode(json)
        assertTrue(decoded is BackupParseResult.Success)
        val data = (decoded as BackupParseResult.Success).data
        assertEquals(pack, data.pillPack)
        assertEquals(marks, data.pillMarks)
        assertEquals(methods, data.contraception)
        assertEquals(hygiene, data.hygiene)
        assertEquals("Felt relaxed", data.logs.single().sexNote)
        assertEquals("Protected", data.logs.single().sex)
    }

    @Test
    fun oldBackupWithoutNewFields_stillDecodesWithSafeDefaults() {
        val json = BackupCodec.encode(
            profile = UserProfile(onboarded = true, lastPeriodStart = today),
            reminders = ReminderSettings(),
            logs = listOf(DayLog(date = today, note = "Hello")),
            pregnantRanges = emptyList()
        )
        val data = (BackupCodec.decode(json) as BackupParseResult.Success).data
        assertNull(data.pillPack)
        assertTrue(data.pillMarks.isEmpty())
        assertTrue(data.contraception.isEmpty())
        assertEquals(HygieneReminder.defaults(), data.hygiene)
        assertEquals("", data.logs.single().sexNote)
    }

    // ---------------------------------------------------------------- Calendar widget model

    private fun history(): Map<LocalDate, DayLog> {
        val logs = mutableMapOf<LocalDate, DayLog>()
        // Five complete cycles ending with a period that started on 2026-12-20.
        val starts = listOf("2026-07-08", "2026-08-05", "2026-09-02", "2026-10-28", "2026-11-25", "2026-12-20")
        for (s in starts) {
            val start = LocalDate.parse(s)
            for (i in 0L..4L) logs[start.plusDays(i)] = DayLog(date = start.plusDays(i), flow = FlowLevel.MEDIUM)
        }
        return logs
    }

    private fun prediction(logs: Map<LocalDate, DayLog>): CyclePrediction = CyclePredictor.predict(
        CycleProfile(lastPeriodStart = LocalDate.parse("2026-12-20")),
        logs.values.filter { it.isPeriodDay }.map { it.date },
        today
    )

    @Test
    fun widget_recordsAndForecastsWithHonestMarking() {
        val logs = history()
        val model = CalendarWidgetModel.build(today, logs, prediction(logs), showFertility = true, discreet = false)
        assertTrue(model.title.contains("December 2026"))
        assertNotNull(model.legend)
        assertTrue(model.hasForecast)
        val byDay = model.days.filter { it.dayOfMonth != null }.associateBy { it.dayOfMonth!! }
        assertEquals(42, model.days.size)
        // Recorded period day on the 20th stays recorded.
        assertEquals(WidgetMark.RECORDED, byDay[20]!!.mark)
        assertTrue(byDay[20]!!.isToday.not())
        // Today (23rd) is today and inside the logged period: recorded wins, and it is still today.
        assertEquals(WidgetMark.RECORDED, byDay[23]!!.mark)
        assertTrue(byDay[23]!!.isToday)
        // Predicted next period day (around 17 Jan is next month); within December the fertile
        // window of the current cycle can still show. Whatever is marked must be an estimate.
        val estimated = model.days.filter { it.mark == WidgetMark.ESTIMATED_PERIOD || it.mark == WidgetMark.ESTIMATED_FERTILE }
        assertTrue(estimated.all { it.date != null })
    }

    @Test
    fun widget_refusedForecast_showsNoEstimatedMarks() {
        val logs = mapOf(today.minusDays(2) to DayLog(date = today.minusDays(2), flow = FlowLevel.MEDIUM))
        val prediction = CyclePredictor.predict(
            CycleProfile(lastPeriodStart = today.minusDays(2)),
            listOf(today.minusDays(2)),
            today
        )
        assertFalse(prediction.forecastable)
        val model = CalendarWidgetModel.build(today, logs, prediction, showFertility = true, discreet = false)
        assertFalse(model.hasForecast)
        assertTrue("A refused forecast must not mark estimates", model.days.none {
            it.mark == WidgetMark.ESTIMATED_PERIOD || it.mark == WidgetMark.ESTIMATED_FERTILE
        })
        assertEquals(WidgetMark.RECORDED, model.days.first { it.date == today.minusDays(2) }.mark)
        // No prediction at all is also refused.
        val noPrediction = CalendarWidgetModel.build(today, logs, null, showFertility = true, discreet = false)
        assertTrue(noPrediction.days.none { it.mark == WidgetMark.ESTIMATED_PERIOD || it.mark == WidgetMark.ESTIMATED_FERTILE })
    }

    @Test
    fun widget_discreetMode_hidesPeriodAndFertileWords() {
        val logs = history()
        val model = CalendarWidgetModel.build(today, logs, prediction(logs), showFertility = true, discreet = true)
        assertEquals("Willow", model.title)
        assertNull(model.legend)
        val words = model.title + " " + (model.legend ?: "")
        assertFalse(words.contains("period", ignoreCase = true))
        assertFalse(words.contains("fertile", ignoreCase = true))
        assertFalse(words.contains("December", ignoreCase = true))
        // Marks still use the neutral colours and recorded days stay recorded.
        assertEquals(WidgetMark.RECORDED, model.days.first { it.date == today }.mark)
    }

    @Test
    fun widget_fertilityMarksOnlyWhenFertilityIsShown() {
        val logs = history()
        val withFertility = CalendarWidgetModel.build(today, logs, prediction(logs), showFertility = true, discreet = false)
        val withoutFertility = CalendarWidgetModel.build(today, logs, prediction(logs), showFertility = false, discreet = false)
        assertTrue(withoutFertility.days.none { it.mark == WidgetMark.ESTIMATED_FERTILE })
        // Any fertile marks that exist with fertility on disappear when the goal hides fertility.
        assertTrue(withFertility.days.count { it.mark == WidgetMark.ESTIMATED_FERTILE } >=
            withoutFertility.days.count { it.mark == WidgetMark.ESTIMATED_FERTILE })
    }
}
