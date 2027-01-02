package com.mangotini.willow.data

import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.LogOptions
import com.mangotini.willow.domain.SymptomDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for v2.3.0 logging breadth: counts, optional symptom detail, new groups and persistence. */
class LoggingBreadthTest {

    private val date = LocalDate.parse("2026-12-08")

    @Test
    fun optionCounts_matchTheBreadthPromise() {
        assertEquals(32, LogOptions.symptoms.size)
        assertEquals(32, LogOptions.symptoms.toSet().size)
        assertEquals(14, LogOptions.moods.size)
        assertEquals(14, LogOptions.moods.toSet().size)
        assertEquals(9, LogOptions.discharge.size)
        assertEquals(9, LogOptions.discharge.toSet().size)
        assertEquals(12, LogOptions.intimacyEvents.size)
        assertEquals(12, LogOptions.intimacyEvents.toSet().size)
        assertEquals(listOf("None", "Small", "Medium", "Large", "With clots"), LogOptions.clots)
        assertTrue(LogOptions.intimacyEvents.containsAll(listOf("High drive", "Medium drive", "Low drive", "No drive")))
    }

    @Test
    fun everyOptionHasALabelInEveryMode() {
        // Discharge and intimacy events are offered in every mode, not only trying to conceive.
        for (goal in Goal.entries) {
            assertTrue(LogOptions.discharge.all { LogOptions.dischargeLabel(it).isNotBlank() })
            assertTrue(LogOptions.intimacyEvents.all { LogOptions.intimacyLabel(it).isNotBlank() })
            assertFalse(goal == Goal.TRYING_TO_CONCEIVE && LogOptions.discharge.isEmpty())
        }
        assertTrue(LogOptions.symptoms.all { LogOptions.symptomLabel(it).isNotBlank() })
        assertTrue(LogOptions.moods.all { LogOptions.moodLabel(it).isNotBlank() })
    }

    @Test
    fun symptomSelectionStaysValidWithNoRating() {
        val (symptoms, details) = LogOptions.toggleSymptom(emptySet(), emptyMap(), "Cramps")
        assertEquals(setOf("Cramps"), symptoms)
        assertTrue(details.isEmpty())
        val log = DayLog(date = date, symptoms = symptoms, symptomDetails = details)
        assertTrue(log.hasAnything)
        // Removing the symptom drops any optional detail row too.
        val (removed, afterRemove) = LogOptions.toggleSymptom(
            setOf("Cramps"),
            mapOf("Cramps" to SymptomDetail(severity = 2, limitedRoutine = true)),
            "Cramps"
        )
        assertTrue(removed.isEmpty())
        assertTrue(afterRemove.isEmpty())
    }

    @Test
    fun symptomDetail_isOptionalAndIndependent() {
        assertTrue(SymptomDetail().isEmpty)
        assertFalse(SymptomDetail(severity = 1).isEmpty)
        assertFalse(SymptomDetail(limitedRoutine = true).isEmpty)
        assertFalse(SymptomDetail(severity = 3, limitedRoutine = true).isEmpty)
        assertNull(SymptomDetail().severity)
    }

    @Test
    fun intimacyEventsSyncLegacySexForTtcEvidence() {
        assertEquals("Unprotected", LogOptions.sexFromIntimacy(setOf("Unprotected sex", "Orgasm")))
        assertEquals("Protected", LogOptions.sexFromIntimacy(setOf("Protected sex")))
        assertEquals("Solo", LogOptions.sexFromIntimacy(setOf("Solo")))
        assertNull(LogOptions.sexFromIntimacy(setOf("High drive", "Toys")))
        assertEquals(setOf("Unprotected sex"), LogOptions.intimacyFromSex("Unprotected", emptySet()))
        assertEquals(setOf("High drive"), LogOptions.intimacyFromSex("Unprotected", setOf("High drive")))
        assertTrue(LogOptions.sexLikeIntimacy.contains("Unprotected sex"))
        assertFalse(LogOptions.sexLikeIntimacy.contains("High drive"))
    }

    @Test
    fun newLogGroupsExist() {
        val names = com.mangotini.willow.domain.LogGroup.entries.map { it.name }.toSet()
        assertTrue(
            names.containsAll(
                setOf("DIGESTION", "MOVEMENT", "LIFESTYLE", "SLEEP", "CONTRACEPTION", "CARE", "MEDICATION")
            )
        )
    }

    @Test
    fun fullLogWithNewFieldsRoundTripsThroughEntity() {
        val log = fullLog()
        val restored = log.toEntity().toDomain()
        assertEquals(log.clots, restored.clots)
        assertEquals(log.symptomDetails.filterValues { !it.isEmpty }, restored.symptomDetails)
        assertEquals(log.intimacyEvents, restored.intimacyEvents)
        assertEquals(log.movementTypes, restored.movementTypes)
        assertEquals(log.lifestyle, restored.lifestyle)
        assertEquals(log.sleepQuality, restored.sleepQuality)
        assertEquals(log.contraception, restored.contraception)
        assertEquals(log.care, restored.care)
        assertEquals(log.completeCheckIn, restored.completeCheckIn)
    }

    @Test
    fun fullLogWithNewFieldsRoundTripsThroughBackupCodec() {
        val log = fullLog()
        val profile = UserProfile(onboarded = true, lastPeriodStart = date)
        val reminders = ReminderSettings()
        val encoded = BackupCodec.encode(profile, reminders, listOf(log))
        val decoded = BackupCodec.decode(encoded)
        assertTrue(decoded is BackupParseResult.Success)
        val restored = (decoded as BackupParseResult.Success).data.logs.single()
        assertEquals(log.clots, restored.clots)
        assertEquals(log.symptomDetails.filterValues { !it.isEmpty }, restored.symptomDetails)
        assertEquals(log.intimacyEvents, restored.intimacyEvents)
        assertEquals(log.movementTypes, restored.movementTypes)
        assertEquals(log.lifestyle, restored.lifestyle)
        assertEquals(log.sleepQuality, restored.sleepQuality)
        assertEquals(log.contraception, restored.contraception)
        assertEquals(log.care, restored.care)
        assertEquals(log.completeCheckIn, restored.completeCheckIn)
    }

    @Test
    fun completeCheckInMarkerIsStoredAndDistinguishesPartialDays() {
        val partial = DayLog(date = date, symptoms = setOf("Cramps"))
        val complete = partial.copy(completeCheckIn = true)
        assertFalse(partial.completeCheckIn)
        assertTrue(complete.completeCheckIn)
        assertTrue(partial.toEntity().toDomain().hasAnything)
        assertFalse(partial.toEntity().toDomain().completeCheckIn)
        assertTrue(complete.toEntity().toDomain().completeCheckIn)
        // Complete and partial days both stay logged; only the marker differs.
        assertEquals(partial.symptoms, complete.symptoms)
    }

    private fun fullLog() = DayLog(
        date = date,
        flow = FlowLevel.MEDIUM,
        clots = "Large",
        symptoms = setOf("Cramps", "Brain fog", "Hot flushes"),
        symptomDetails = mapOf(
            "Cramps" to SymptomDetail(severity = 3, limitedRoutine = true),
            "Brain fog" to SymptomDetail(severity = 2),
            "Hot flushes" to SymptomDetail()
        ),
        moods = setOf("Hopeful", "Overwhelmed"),
        discharge = "Egg white",
        intimacyEvents = setOf("Unprotected sex", "High drive", "Orgasm"),
        movementTypes = setOf("Walking", "Yoga"),
        lifestyle = setOf("Caffeine", "Stress"),
        sleepQuality = "Restful",
        contraception = setOf("Condom"),
        care = setOf("Pain reliever", "Supplement"),
        completeCheckIn = true
    )
}
