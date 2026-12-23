package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for the Patterns trend helpers. */
class TrendsTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private fun log(
        day: String,
        sleep: Double? = null,
        exercise: Int? = null,
        headache: Int? = null,
        backPain: Int? = null,
        cravings: String? = null,
        skin: String? = null,
        signs: Set<String> = emptySet()
    ) = DayLog(
        date = date(day),
        sleepHours = sleep,
        exerciseMinutes = exercise,
        headache = headache,
        backPain = backPain,
        cravings = cravings,
        skin = skin,
        menopauseSigns = signs
    )

    @Test
    fun sleepPoints_keepOnlyValidValuesOldestFirstAndLimit() {
        val logs = listOf(
            log("2026-12-03", sleep = 7.5),
            log("2026-12-01", sleep = 6.0),
            log("2026-12-02", sleep = 30.0),   // not a possible night: dropped
            log("2026-12-04"),                  // not logged: dropped
            log("2026-12-05", sleep = 8.0)
        )
        val points = Trends.sleepPoints(logs)
        assertEquals(listOf(date("2026-12-01"), date("2026-12-03"), date("2026-12-05")), points.map { it.date })
        assertEquals(listOf(6.0f, 7.5f, 8.0f), points.map { it.value })

        val limited = Trends.sleepPoints(logs, limit = 2)
        assertEquals(listOf(7.5f, 8.0f), limited.map { it.value })
    }

    @Test
    fun averageSleep_andAverageExercise_areRoundedSensibly() {
        val logs = listOf(
            log("2026-12-01", sleep = 6.0, exercise = 30),
            log("2026-12-02", sleep = 7.0, exercise = 45),
            log("2026-12-03", sleep = 8.0, exercise = 15),
            log("2026-12-04", sleep = 99.0)     // outside 0..24: ignored
        )
        assertEquals(7.0, Trends.averageSleep(logs)!!, 0.001)
        assertEquals(30, Trends.averageExercise(logs))
        assertNull(Trends.averageSleep(listOf(log("2026-12-01"))))
        assertNull(Trends.averageExercise(listOf(log("2026-12-01"))))
    }

    @Test
    fun exercisePoints_includeZeroDaysAndDropOutOfRangeValues() {
        val logs = listOf(
            log("2026-12-01", exercise = 0),
            log("2026-12-02", exercise = 60),
            log("2026-12-03", exercise = 900), // too high: dropped
            log("2026-12-04")
        )
        val points = Trends.exercisePoints(logs)
        assertEquals(listOf(0f, 60f), points.map { it.value })
    }

    @Test
    fun severityCounts_countMildModerateAndSevere() {
        val logs = listOf(
            log("2026-12-01", headache = 1),
            log("2026-12-02", headache = 2),
            log("2026-12-03", headache = 2),
            log("2026-12-04", headache = 3),
            log("2026-12-05")
        )
        val counts = Trends.severityCounts(logs) { it.headache }
        assertEquals(listOf(TrendCount("Mild", 1), TrendCount("Moderate", 2), TrendCount("Severe", 1)), counts)
        assertEquals(4, Trends.severityDays(logs) { it.headache })
        assertTrue(Trends.severityCounts(logs) { it.backPain }.all { it.count == 0 })
        assertEquals(0, Trends.severityDays(logs) { it.backPain })
    }

    @Test
    fun countOptions_areSortedByCountThenName() {
        val logs = listOf(
            log("2026-12-01", cravings = "Sweet"),
            log("2026-12-02", cravings = "Sweet"),
            log("2026-12-03", cravings = "Salty"),
            log("2026-12-04", cravings = "Chocolate"),
            log("2026-12-05", skin = "Spots"),
            log("2026-12-06")
        )
        assertEquals(
            listOf(TrendCount("Sweet", 2), TrendCount("Chocolate", 1), TrendCount("Salty", 1)),
            Trends.countOptions(logs) { it.cravings }
        )
        assertEquals(listOf(TrendCount("Spots", 1)), Trends.countOptions(logs) { it.skin })
    }

    @Test
    fun menopauseSignCounts_countEachSignAcrossDays() {
        val logs = listOf(
            log("2026-12-01", signs = setOf("Hot flushes", "Night sweats")),
            log("2026-12-02", signs = setOf("Hot flushes")),
            log("2026-12-03", signs = setOf("Brain fog"))
        )
        val counts = Trends.menopauseSignCounts(logs)
        assertEquals(TrendCount("Hot flushes", 2), counts[0])
        assertEquals(3, counts.size)
    }

    @Test
    fun hasData_isTrueOnlyWhenANewOptionalFieldIsLogged() {
        assertFalse(Trends.hasData(listOf(DayLog(date = date("2026-12-01"), flow = FlowLevel.LIGHT))))
        assertFalse(Trends.hasData(emptyList()))
        assertTrue(Trends.hasData(listOf(log("2026-12-01", sleep = 7.0))))
        assertTrue(Trends.hasData(listOf(log("2026-12-01", signs = setOf("Hot flushes")))))
        assertTrue(Trends.hasData(listOf(log("2026-12-01", headache = 1))))
    }
}
