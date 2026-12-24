package com.mangotini.willow.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * Saves a backup with real data (250 period days) through the same service the Save backup
 * button and the automatic encrypted backup call. A failed save must return an error and
 * record one short line, never throw.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BackupServiceTest {

    private lateinit var context: Context
    private lateinit var logs: List<DayLog>
    private lateinit var json: String

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ErrorLog.clear(context)
        logs = periodDays(250)
        json = BackupCodec.encode(
            UserProfile(onboarded = true, lastPeriodStart = logs.last().date.minusDays(4)),
            ReminderSettings(dailyLogEnabled = true, periodEnabled = true),
            logs
        )
    }

    /** 250 period days: 50 runs of 5 days, one run every 30 days. */
    private fun periodDays(count: Int): List<DayLog> {
        val out = ArrayList<DayLog>()
        var start = LocalDate.of(2024, 1, 1)
        var logged = 0
        var run = 0
        while (logged < count) {
            for (i in 0 until 5) {
                if (logged >= count) break
                val date = start.plusDays(i.toLong())
                out += DayLog(
                    date = date,
                    flow = if (i == 0) FlowLevel.HEAVY else FlowLevel.MEDIUM,
                    symptoms = if (i == 0) setOf("Cramps") else emptySet(),
                    note = if (run == 0 && i == 0) "First logged day" else ""
                )
                logged++
            }
            start = start.plusDays(30)
            run++
        }
        return out
    }

    @Test
    fun plainBackupToFile_writesRealDataThatDecodesAgain() = runBlocking {
        val file = File(context.cacheDir, "exports/willow-backup-test.json")
        val result = BackupService.savePlainBackupToFile(file, json)
        assertTrue("Expected Ok, got $result", result is BackupSaveResult.Ok)
        assertEquals(json, file.readText(Charsets.UTF_8))
        val decoded = BackupCodec.decode(file.readText(Charsets.UTF_8))
        assertTrue(decoded is BackupParseResult.Success)
        assertEquals(250, (decoded as BackupParseResult.Success).data.logs.size)
    }

    @Test
    fun plainBackupThroughUri_writesTheChosenDocument() = runBlocking {
        val target = File(context.cacheDir, "picked-backup.json")
        val uri = Uri.parse("content://com.mangotini.willow.test/backup.json")
        val out = FileOutputStream(target)
        Shadows.shadowOf(context.contentResolver).registerOutputStream(uri, out)

        val result = BackupService.savePlainBackup(context, json, uri)

        assertTrue("Expected Ok, got $result", result is BackupSaveResult.Ok)
        assertEquals(json, target.readText(Charsets.UTF_8))
        assertTrue(BackupCodec.decode(target.readText(Charsets.UTF_8)) is BackupParseResult.Success)
        assertTrue(ErrorLog.recent(context).isEmpty())
    }

    @Test
    fun encryptedBackupThroughUri_writesALockedFileThatOpensWithThePassphrase() = runBlocking {
        val target = File(context.cacheDir, "picked-backup.willowbackup")
        val uri = Uri.parse("content://com.mangotini.willow.test/backup.willowbackup")
        val out = FileOutputStream(target)
        Shadows.shadowOf(context.contentResolver).registerOutputStream(uri, out)

        val result = BackupService.saveEncryptedBackup(context, json, "willow-tree-2026", uri)

        assertTrue("Expected Ok, got $result", result is BackupSaveResult.Ok)
        val envelope = target.readText(Charsets.UTF_8)
        assertTrue(EncryptedBackup.isEncrypted(envelope))
        assertFalse("The encrypted file must not hold readable notes", envelope.contains("First logged day"))
        val opened = EncryptedBackup.decrypt(envelope, "willow-tree-2026")
        assertTrue(opened is EncryptedBackup.OpenResult.Success)
        val decoded = BackupCodec.decode((opened as EncryptedBackup.OpenResult.Success).plainJson)
        assertTrue(decoded is BackupParseResult.Success)
        assertEquals(250, (decoded as BackupParseResult.Success).data.logs.size)
        assertTrue(EncryptedBackup.decrypt(envelope, "wrong-passphrase") is EncryptedBackup.OpenResult.Error)
        assertTrue(ErrorLog.recent(context).isEmpty())
    }

    @Test
    fun encryptedBackupWithShortPassphrase_returnsErrorAndNeverThrows() = runBlocking {
        val uri = Uri.parse("content://com.mangotini.willow.test/short.willowbackup")
        val result = BackupService.saveEncryptedBackup(context, json, "short", uri)
        assertTrue("Expected Error, got $result", result is BackupSaveResult.Error)
        val message = (result as BackupSaveResult.Error).message
        assertTrue(message.contains("not saved"))
        assertTrue(message.contains("passphrase"))
        assertTrue(ErrorLog.recent(context).isNotEmpty())
    }

    @Test
    fun plainBackupToMissingUri_returnsErrorAndRecordsOneLineWithoutThrowing() = runBlocking {
        val uri = Uri.parse("content://com.mangotini.willow.test/missing.json")
        // A stream that fails on write, like a full disk or a revoked document.
        val failing = object : java.io.OutputStream() {
            override fun write(b: Int) {
                throw java.io.IOException("disk full")
            }
        }
        Shadows.shadowOf(context.contentResolver).registerOutputStream(uri, failing)
        val result = BackupService.savePlainBackup(context, json, uri)
        assertTrue("Expected Error, got $result", result is BackupSaveResult.Error)
        val message = (result as BackupSaveResult.Error).message
        assertTrue("Message should explain that the backup was not saved: $message", message.contains("not saved"))
        val lines = ErrorLog.recent(context)
        assertEquals(1, lines.size)
        assertTrue(lines.first().contains("Backup save failed"))
    }

    @Test
    fun encryptedAutoBackup_roundTripsAndPrunesOldFiles() = runBlocking {
        val today = LocalDate.of(2026, 12, 23)
        val dir = File(context.filesDir, AutoBackup.DIR).apply { mkdirs() }
        for (offset in 1..4) {
            File(dir, AutoBackup.fileName(today.minusDays(offset.toLong()))).writeText("old-$offset")
        }

        val result = BackupService.saveEncryptedAutoBackup(context, json, "willow-tree-2026", today)

        assertTrue("Expected Ok, got $result", result is BackupSaveResult.Ok)
        val saved = (result as BackupSaveResult.Ok).file
        assertTrue(saved != null && saved.isFile)
        assertEquals(AutoBackup.fileName(today), saved!!.name)
        val envelope = saved.readText(Charsets.UTF_8)
        assertTrue(EncryptedBackup.isEncrypted(envelope))
        assertFalse("The encrypted file must not hold readable notes", envelope.contains("First logged day"))
        val opened = EncryptedBackup.decrypt(envelope, "willow-tree-2026")
        assertTrue(opened is EncryptedBackup.OpenResult.Success)
        val decoded = BackupCodec.decode((opened as EncryptedBackup.OpenResult.Success).plainJson)
        assertTrue(decoded is BackupParseResult.Success)
        assertEquals(250, (decoded as BackupParseResult.Success).data.logs.size)

        val remaining = dir.list()?.filter { it.startsWith("willow-auto-") && it.endsWith(".willowbackup") }.orEmpty()
        assertTrue("Old automatic backups should be pruned, found $remaining", remaining.size <= AutoBackup.KEEP)
        assertTrue(remaining.contains(AutoBackup.fileName(today)))
        assertTrue(ErrorLog.recent(context).isEmpty())
    }

    @Test
    fun encryptedAutoBackup_withBadPassphrase_returnsErrorAndNeverThrows() = runBlocking {
        val result = BackupService.saveEncryptedAutoBackup(context, json, "short", LocalDate.of(2026, 12, 23))
        assertTrue("Expected Error, got $result", result is BackupSaveResult.Error)
        val message = (result as BackupSaveResult.Error).message
        assertTrue(message.contains("not saved"))
        assertTrue(message.contains("passphrase"))
        assertTrue(ErrorLog.recent(context).isNotEmpty())
    }

    @Test
    fun shareFile_withFileOutsideProvider_returnsFalseWithoutThrowing() {
        val outside = File(context.cacheDir.parentFile ?: context.cacheDir, "not-in-provider.txt")
        val result = BackupService.shareFile(context, outside, "text/plain", "Share")
        assertFalse(result)
    }
}
