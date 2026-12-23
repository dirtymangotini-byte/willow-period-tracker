package com.mangotini.willow.data

import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DayLogEntityTest {

    @Test
    fun toEntityKeepsEveryField() {
        val log = DayLog(
            date = LocalDate.of(2026, 3, 1),
            flow = FlowLevel.SPOTTING,
            symptoms = setOf("Cramps"),
            moods = setOf("Calm"),
            discharge = "Creamy",
            sex = "Solo",
            ovulationTest = "Positive",
            waterMl = 1200,
            temperatureC = 36.5,
            weightKg = 62.0,
            note = "A note"
        )
        assertEquals(log, log.toEntity().toDomain())
    }

    @Test
    fun toDomainKeepsOvulationTest() {
        val entity = DayLogEntity(
            date = LocalDate.of(2026, 3, 1),
            ovulationTest = "Negative"
        )
        assertEquals("Negative", entity.toDomain().ovulationTest)
    }
}
