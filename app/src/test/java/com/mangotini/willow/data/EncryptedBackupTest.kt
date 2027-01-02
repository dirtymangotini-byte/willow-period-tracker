package com.mangotini.willow.data

import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for the passphrase-encrypted backup and the automatic backup rules. */
class EncryptedBackupTest {

    private val passphrase = "willow-tree-2026"

    private val plainJson = BackupCodec.encode(
        UserProfile(onboarded = true, lastPeriodStart = LocalDate.parse("2026-11-28")),
        ReminderSettings(dailyLogEnabled = true),
        listOf(DayLog(date = LocalDate.parse("2026-11-28"), flow = FlowLevel.HEAVY, note = "Private note"))
    )

    @Test
    fun encrypt_thenDecrypt_returnsTheSameBackup() {
        val envelope = EncryptedBackup.encrypt(plainJson, passphrase)
        assertTrue(EncryptedBackup.isEncrypted(envelope))
        // The readable backup text must not appear in the encrypted file.
        assertFalse(envelope.contains("Private note"))
        assertFalse(envelope.contains("willow-backup\""))

        val opened = EncryptedBackup.decrypt(envelope, passphrase)
        assertTrue(opened is EncryptedBackup.OpenResult.Success)
        assertEquals(plainJson, (opened as EncryptedBackup.OpenResult.Success).plainJson)
        // And the decrypted text still decodes as a normal Willow backup.
        assertTrue(BackupCodec.decode(opened.plainJson) is BackupParseResult.Success)
    }

    @Test
    fun twoEncryptionsOfTheSameText_differBecauseOfRandomSaltAndIv() {
        val first = EncryptedBackup.encrypt(plainJson, passphrase)
        val second = EncryptedBackup.encrypt(plainJson, passphrase)
        assertFalse(first == second)
        val a = JSONObject(first)
        val b = JSONObject(second)
        assertFalse(a.getString("salt") == b.getString("salt"))
        assertFalse(a.getString("iv") == b.getString("iv"))
        assertFalse(a.getString("data") == b.getString("data"))
    }

    @Test
    fun wrongPassphrase_givesAPlainError() {
        val envelope = EncryptedBackup.encrypt(plainJson, passphrase)
        val result = EncryptedBackup.decrypt(envelope, "wrong-passphrase")
        assertTrue(result is EncryptedBackup.OpenResult.Error)
        val message = (result as EncryptedBackup.OpenResult.Error).message
        assertTrue(message.contains("passphrase"))
        assertTrue(message.contains("did not open"))
    }

    @Test
    fun tamperedFile_givesAPlainError() {
        val envelope = EncryptedBackup.encrypt(plainJson, passphrase)
        val root = JSONObject(envelope)
        val data = root.getString("data")
        val changed = if (data.first() == 'A') "B" + data.drop(1) else "A" + data.drop(1)
        root.put("data", changed)
        val result = EncryptedBackup.decrypt(root.toString(), passphrase)
        assertTrue(result is EncryptedBackup.OpenResult.Error)
    }

    @Test
    fun plainBackup_isNotTreatedAsEncryptedAndGetsAnError() {
        assertFalse(EncryptedBackup.isEncrypted(plainJson))
        val result = EncryptedBackup.decrypt(plainJson, passphrase)
        assertTrue(result is EncryptedBackup.OpenResult.Error)
        assertTrue((result as EncryptedBackup.OpenResult.Error).message.contains("not an encrypted Willow backup"))
    }

    @Test
    fun emptyPassphrase_isRejected() {
        val envelope = EncryptedBackup.encrypt(plainJson, passphrase)
        val result = EncryptedBackup.decrypt(envelope, "")
        assertTrue(result is EncryptedBackup.OpenResult.Error)
        assertTrue((result as EncryptedBackup.OpenResult.Error).message.contains("Enter the passphrase"))
    }

    @Test
    fun shortPassphrase_isNotAllowedForEncryption() {
        var threw = false
        try {
            EncryptedBackup.encrypt(plainJson, "short")
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun encryptedFileName_hasBackupExtension() {
        assertEquals("willow-backup-2026-12-23.willowbackup", EncryptedBackup.backupFileName(LocalDate.parse("2026-12-23")))
    }

    // ---------------------------------------------------------------- key stretching strength

    @Test
    fun newBackups_use600kIterations() {
        assertEquals(600_000, EncryptedBackup.ITERATIONS)
        val envelope = EncryptedBackup.encrypt(plainJson, passphrase)
        assertEquals(600_000, JSONObject(envelope).getInt("iterations"))
    }

    @Test
    fun oldBackupWith120kIterations_stillOpens() {
        // Build an envelope the way 2.0.2 wrote it: PBKDF2-SHA256 with 120,000 iterations.
        val random = java.security.SecureRandom()
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val key = EncryptedBackup.deriveKey(passphrase, salt, 120_000)
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            javax.crypto.Cipher.ENCRYPT_MODE,
            key,
            javax.crypto.spec.GCMParameterSpec(128, iv)
        )
        val sealed = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
        val encoder = java.util.Base64.getEncoder()
        val oldEnvelope = JSONObject().apply {
            put("format", EncryptedBackup.FORMAT)
            put("version", 1)
            put("iterations", 120_000)
            put("salt", encoder.encodeToString(salt))
            put("iv", encoder.encodeToString(iv))
            put("data", encoder.encodeToString(sealed))
        }.toString()

        val opened = EncryptedBackup.decrypt(oldEnvelope, passphrase)
        assertTrue(opened is EncryptedBackup.OpenResult.Success)
        assertEquals(plainJson, (opened as EncryptedBackup.OpenResult.Success).plainJson)
    }

    // ---------------------------------------------------------------- automatic backup rules

    @Test
    fun autoBackup_isDueWhenNeverRunOrIntervalPassed() {
        assertTrue(AutoBackup.isDue(null, 100L, 7))
        assertFalse(AutoBackup.isDue(100L, 106L, 7))
        assertTrue(AutoBackup.isDue(100L, 107L, 7))
        assertFalse(AutoBackup.isDue(100L, 100L, 1))
        assertTrue(AutoBackup.isDue(100L, 101L, 1))
        // A clock set back does not make the backup run every time.
        assertFalse(AutoBackup.isDue(100L, 90L, 7))
    }

    @Test
    fun autoBackupFileName_containsDate() {
        assertEquals("willow-auto-2026-12-23.willowbackup", AutoBackup.fileName(LocalDate.parse("2026-12-23")))
    }

    @Test
    fun autoBackup_keepsOnlyTheNewestThreeFiles() {
        val names = listOf(
            "willow-auto-2026-12-01.willowbackup",
            "willow-auto-2026-12-05.willowbackup",
            "willow-auto-2026-12-10.willowbackup",
            "willow-auto-2026-12-15.willowbackup",
            "other-file.txt"
        )
        // Four automatic backups exist, so the oldest one is deleted and the newest three stay.
        assertEquals(
            listOf("willow-auto-2026-12-01.willowbackup"),
            AutoBackup.filesToDelete(names)
        )
        assertEquals(emptyList<String>(), AutoBackup.filesToDelete(names.take(3)))
    }
}
