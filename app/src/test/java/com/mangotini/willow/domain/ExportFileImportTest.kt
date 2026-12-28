package com.mangotini.willow.domain

import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Tests for reading the real Flo JSON and Clue ZIP/JSON export files picked on the phone. */
class ExportFileImportTest {

    @get:Rule
    val temp = TemporaryFolder()

    private fun resource(name: String): File {
        val stream = javaClass.getResourceAsStream("/import/$name")
            ?: throw AssertionError("Missing test resource import/$name")
        val target = temp.newFile(name)
        stream.use { input -> target.outputStream().use { out -> input.copyTo(out) } }
        return target
    }

    private fun sampleZip(name: String = "clue-export.zip"): File = resource(name)

    private fun assertFlows(table: ImportTable, expected: Map<String, FlowLevel>) {
        val preview = TrackerImport.buildLogs(table, 0, 1, null, java.time.LocalDate.parse("2026-12-28"))
        val actual = preview.logs.associate { it.date.toString() to it.flow }
        assertEquals(expected, actual)
    }

    @Test
    fun readsFloJsonExportSample() {
        val result = TrackerImport.readExportFile(resource("flo-export.json"))
        assertTrue("Expected Flo JSON to be read, got $result", result is ImportFileResult.Ok)
        val data = (result as ImportFileResult.Ok).data
        assertEquals(ExportKind.FLO_JSON, data.kind)
        assertEquals(ImportSource.FLO, data.source)
        assertFlows(
            data.table,
            mapOf(
                "2026-09-06" to FlowLevel.MEDIUM,
                "2026-09-07" to FlowLevel.MEDIUM,
                "2026-09-08" to FlowLevel.MEDIUM,
                "2026-10-04" to FlowLevel.LIGHT,
                "2026-10-05" to FlowLevel.MEDIUM,
                "2026-10-06" to FlowLevel.MEDIUM,
                "2026-11-01" to FlowLevel.HEAVY,
                "2026-11-02" to FlowLevel.MEDIUM,
                "2026-11-03" to FlowLevel.LIGHT,
                "2026-11-04" to FlowLevel.SPOTTING
            )
        )
    }

    @Test
    fun floJsonCycleWithoutIntensityDefaultsToMedium() {
        val text = """{"operationalData":{"cycles":[{"period_start_date":"2026-05-01","period_end_date":"2026-05-02"}]}}"""
        val table = TrackerImport.parseFloJson(text)!!
        assertFlows(
            table,
            mapOf("2026-05-01" to FlowLevel.MEDIUM, "2026-05-02" to FlowLevel.MEDIUM)
        )
    }

    @Test
    fun readsClueZipExportSampleAndUnpacksOnDevice() {
        val zip = sampleZip()
        assertTrue("Sample Clue export should be a ZIP", TrackerImport.isZipFile(zip))
        val result = TrackerImport.readExportFile(zip)
        assertTrue("Expected Clue ZIP to be read, got $result", result is ImportFileResult.Ok)
        val data = (result as ImportFileResult.Ok).data
        assertEquals(ExportKind.CLUE_ZIP, data.kind)
        assertEquals(ImportSource.CLUE, data.source)
        assertTrue("Should name the entry inside the ZIP", data.detail.orEmpty().endsWith("measurements.json"))
        assertFlows(
            data.table,
            mapOf(
                "2026-10-05" to FlowLevel.LIGHT,
                "2026-11-01" to FlowLevel.HEAVY,
                "2026-11-02" to FlowLevel.MEDIUM,
                "2026-11-03" to FlowLevel.HEAVY,
                "2026-11-04" to FlowLevel.SPOTTING
            )
        )
    }

    @Test
    fun readsClueMeasurementsJsonDirectly() {
        val result = TrackerImport.readExportFile(resource("clue-measurements.json"))
        assertTrue(result is ImportFileResult.Ok)
        val data = (result as ImportFileResult.Ok).data
        assertEquals(ImportSource.CLUE, data.source)
        assertEquals(ExportKind.CLUE_JSON, data.kind)
        assertFlows(
            data.table,
            mapOf(
                "2026-10-05" to FlowLevel.LIGHT,
                "2026-11-01" to FlowLevel.HEAVY,
                "2026-11-02" to FlowLevel.MEDIUM,
                "2026-11-03" to FlowLevel.HEAVY,
                "2026-11-04" to FlowLevel.SPOTTING
            )
        )
    }

    @Test
    fun passwordProtectedClueZipAsksForPasswordAndOpensWithTheRightOne() {
        val source = resource("clue-measurements.json")
        val encrypted = File(temp.root, "clue-protected.zip")
        val params = ZipParameters().apply {
            fileNameInZip = "clue-data/measurements.json"
            isEncryptFiles = true
            encryptionMethod = EncryptionMethod.AES
        }
        ZipFile(encrypted, "clue-pass".toCharArray()).addStream(source.inputStream(), params)

        val noPassword = TrackerImport.readExportFile(encrypted)
        assertEquals(ImportFileResult.Error(ImportFileError.NEEDS_PASSWORD), noPassword)

        val wrongPassword = TrackerImport.readExportFile(encrypted, "wrong-pass")
        assertEquals(ImportFileResult.Error(ImportFileError.WRONG_PASSWORD), wrongPassword)

        val rightPassword = TrackerImport.readExportFile(encrypted, "clue-pass")
        assertTrue("Expected the ZIP to open with its password", rightPassword is ImportFileResult.Ok)
        val data = (rightPassword as ImportFileResult.Ok).data
        assertEquals(ExportKind.CLUE_ZIP, data.kind)
        assertEquals(ImportSource.CLUE, data.source)
        assertFlows(
            data.table,
            mapOf(
                "2026-10-05" to FlowLevel.LIGHT,
                "2026-11-01" to FlowLevel.HEAVY,
                "2026-11-02" to FlowLevel.MEDIUM,
                "2026-11-03" to FlowLevel.HEAVY,
                "2026-11-04" to FlowLevel.SPOTTING
            )
        )
    }

    @Test
    fun readsCsvFileAndDetectsSource() {
        val file = temp.newFile("flo-export.csv")
        file.writeText("Flo date,Flow,Note\n2026-11-01,Heavy,First day\n2026-11-02,Light,\n")
        val result = TrackerImport.readExportFile(file)
        assertTrue(result is ImportFileResult.Ok)
        val data = (result as ImportFileResult.Ok).data
        assertEquals(ExportKind.CSV, data.kind)
        assertEquals(ImportSource.FLO, data.source)
        assertEquals(2, data.table.rows.size)
    }

    @Test
    fun unknownOrEmptyFileIsNotRecognised() {
        val junk = temp.newFile("notes.txt")
        junk.writeText("This is not an export from a tracker.")
        assertEquals(ImportFileResult.Error(ImportFileError.NOT_RECOGNISED), TrackerImport.readExportFile(junk))

        val empty = temp.newFile("empty.zip")
        empty.writeBytes(ByteArray(0))
        assertEquals(ImportFileResult.Error(ImportFileError.NOT_RECOGNISED), TrackerImport.readExportFile(empty))

        val badZip = temp.newFile("broken.zip")
        badZip.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00, 0x00, 0x00, 0x00))
        assertTrue(TrackerImport.readExportFile(badZip) is ImportFileResult.Error)
    }

    @Test
    fun isZipFileReadsTheHeader() {
        assertTrue(TrackerImport.isZipFile(sampleZip()))
        val csv = temp.newFile("sample.csv")
        csv.writeText("Date,Flow\n2026-11-01,Light\n")
        assertFalse(TrackerImport.isZipFile(csv))
    }
}
