package com.mangotini.willow.data

import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DayLogEntityTest {

    @Test
    fun toEntity_thenToDomain_keepsEveryField() {
        val log = DayLog(
            date = LocalDate.parse("2026-12-23"),
            flow = FlowLevel.MEDIUM,
            symptoms = setOf("Cramps", "Bloating"),
            moods = setOf("Calm", "Low energy"),
            discharge = "Egg white",
            sex = "Protected",
            sexNote = "Felt relaxed",
            ovulationTest = "Positive",
            waterMl = 1500,
            temperatureC = 36.6,
            weightKg = 61.8,
            note = "Felt tired after lunch."
        )

        val back = log.toEntity().toDomain()

        assertEquals(log, back)
    }

    @Test
    fun toEntity_thenToDomain_keepsTheOptionalRichFields() {
        val log = DayLog(
            date = LocalDate.parse("2026-12-23"),
            sleepHours = 7.5,
            exerciseMinutes = 30,
            cravings = "Sweet",
            appetite = "High",
            headache = 2,
            backPain = 1,
            breastTenderness = 3,
            skin = "Spots",
            digestion = "Bloated",
            libido = "Low",
            medication = "Ibuprofen 200 mg",
            temperatureEveningC = 36.9,
            menopauseSigns = setOf("Hot flushes", "Night sweats"),
            appointment = "Midwife, 10:30"
        )

        val back = log.toEntity().toDomain()

        assertEquals(log, back)
    }

    @Test
    fun toEntity_thenToDomain_keepsAnEmptyLog() {
        val log = DayLog(date = LocalDate.parse("2026-12-01"))
        val back = log.toEntity().toDomain()
        assertEquals(log, back)
        assertEquals(null, back.ovulationTest)
    }
}
