package com.mangotini.willow.domain

import com.mangotini.willow.data.TransferCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TransferTest {

    private val d1 = LocalDate.of(2026, 3, 1)
    private val d2 = LocalDate.of(2026, 3, 2)
    private val d3 = LocalDate.of(2026, 3, 3)

    @Test
    fun mergeAddsBothWaysAndKeepsAuthor() {
        val alex = DayLog(date = d1, symptoms = setOf("Headache"), author = "Alex")
        val sam = DayLog(date = d2, flow = FlowLevel.MEDIUM, author = "Sam")
        val forward = TransferMerge.merge(listOf(alex), listOf(sam))
        assertEquals(listOf(d1, d2), forward.logs.map { it.date })
        assertEquals(1, forward.added)
        assertEquals(0, forward.keptLocal)
        assertEquals("Alex", forward.logs[0].author)
        assertEquals("Sam", forward.logs[1].author)
        val backward = TransferMerge.merge(listOf(sam), listOf(alex))
        assertEquals(listOf(d1, d2), backward.logs.map { it.date })
        assertEquals("Alex", backward.logs[0].author)
        assertEquals("Sam", backward.logs[1].author)
    }

    @Test
    fun sameDayDifferentAuthorKeepsLocalAndCountsIt() {
        val local = DayLog(date = d1, symptoms = setOf("Headache"), author = "Alex")
        val incoming = DayLog(date = d1, symptoms = setOf("Cramps"), author = "Sam")
        val outcome = TransferMerge.merge(listOf(local), listOf(incoming))
        assertEquals(0, outcome.added)
        assertEquals(1, outcome.keptLocal)
        assertEquals(setOf("Headache"), outcome.logs.single().symptoms)
        assertEquals("Alex", outcome.logs.single().author)
    }

    @Test
    fun sameAuthorSameDayCombinesWithoutReplacing() {
        val local = DayLog(date = d1, flow = FlowLevel.LIGHT, symptoms = setOf("Headache"), moods = setOf("Calm"), author = "Alex")
        val incoming = DayLog(date = d1, flow = FlowLevel.HEAVY, symptoms = setOf("Cramps"), moods = setOf("Sad"), note = "from other phone", author = "alex")
        val outcome = TransferMerge.merge(listOf(local), listOf(incoming))
        assertEquals(0, outcome.keptLocal)
        val merged = outcome.logs.single()
        assertEquals(FlowLevel.LIGHT, merged.flow)
        assertEquals(setOf("Headache", "Cramps"), merged.symptoms)
        assertEquals(setOf("Calm", "Sad"), merged.moods)
        assertEquals("from other phone", merged.note)
        assertEquals("Alex", merged.author)
    }

    @Test
    fun blankAuthorLogsMergeByDate() {
        val local = DayLog(date = d1, symptoms = setOf("Headache"))
        val incoming = DayLog(date = d1, symptoms = setOf("Cramps"))
        val outcome = TransferMerge.merge(listOf(local), listOf(incoming))
        assertEquals(setOf("Headache", "Cramps"), outcome.logs.single().symptoms)
        assertEquals(0, outcome.keptLocal)
    }

    @Test
    fun emptyIncomingLeavesLocalUntouched() {
        val local = DayLog(date = d1, flow = FlowLevel.MEDIUM, author = "Alex")
        val outcome = TransferMerge.merge(listOf(local), emptyList())
        assertEquals(listOf(local), outcome.logs)
        assertEquals(0, outcome.added)
        assertEquals(0, outcome.keptLocal)
    }

    @Test
    fun codeRoundTripKeepsDatesAndAuthor() {
        val logs = listOf(
            DayLog(date = d1, flow = FlowLevel.MEDIUM, symptoms = setOf("Headache")),
            DayLog(date = d2, note = "hello", author = "Sam")
        )
        val code = TransferCodec.encode("Alex", logs)
        assertTrue(code.startsWith(TransferCodec.PREFIX))
        val decoded = TransferCodec.decode(code)!!
        assertEquals(logs.map { it.date }, decoded.map { it.date })
        assertEquals("Alex", decoded[0].author)
        assertEquals("Sam", decoded[1].author)
        assertEquals(setOf("Headache"), decoded[0].symptoms)
        assertEquals(FlowLevel.MEDIUM, decoded[0].flow)
        assertEquals("hello", decoded[1].note)
    }

    @Test
    fun codeMergeIntoLocalKeepsBothAuthors() {
        val local = listOf(DayLog(date = d1, symptoms = setOf("Headache"), author = "Alex"))
        val code = TransferCodec.encode("Sam", listOf(DayLog(date = d2, symptoms = setOf("Cramps"))))
        val incoming = TransferCodec.decode(code)!!
        val outcome = TransferMerge.merge(local, incoming)
        assertEquals(listOf("Alex", "Sam"), outcome.logs.map { it.author })
        assertEquals(1, outcome.added)
    }

    @Test
    fun invalidTransferCodesDecodeToNull() {
        assertNull(TransferCodec.decode(null))
        assertNull(TransferCodec.decode(""))
        assertNull(TransferCodec.decode("not a code"))
        assertNull(TransferCodec.decode(TransferCodec.PREFIX + "!!!notbase64"))
        assertNull(TransferCodec.decode(TransferCodec.PREFIX + "aGVsbG8="))
    }

    @Test
    fun personNamesAreTrimmedAndNeverBlank() {
        assertEquals("Alex", Person.create("  Alex  ").name)
        assertEquals("Me", Person.create("   ").name)
        val long = Person.create("x".repeat(80)).name
        assertEquals(40, long.length)
        assertTrue(Person.create("Sam").id.isNotBlank())
        assertTrue(Person.create("Sam").id != Person.create("Sam").id)
    }
}
