package com.mangotini.willow.data

import org.json.JSONObject
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import java.time.LocalDate

/**
 * Encrypts a Willow backup with a passphrase the user chooses. The backup is plain JSON
 * wrapped in an envelope:
 *
 *     { "format": "willow-backup-encrypted", "version": 1, "iterations": ..., "salt": ..., "iv": ..., "data": ... }
 *
 * The key comes from PBKDF2-HMAC-SHA256 with a random salt. The data is sealed with
 * AES-256-GCM, so a wrong passphrase or a changed file fails to open. Nothing is stored
 * beside the file: if the passphrase is lost, the backup cannot be opened.
 */
object EncryptedBackup {

    const val FORMAT = "willow-backup-encrypted"
    const val VERSION = 1
    const val ITERATIONS = 120_000
    const val MIN_PASSPHRASE_LENGTH = 8
    const val MAX_CHARS = 2_500_000

    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    sealed interface OpenResult {
        data class Success(val plainJson: String) : OpenResult
        data class Error(val message: String) : OpenResult
    }

    /** True when the text looks like an encrypted Willow backup envelope. */
    fun isEncrypted(text: String): Boolean {
        val trimmed = text.trim()
        if (!trimmed.startsWith("{")) return false
        return runCatching { JSONObject(trimmed).optString("format") == FORMAT }.getOrDefault(false)
    }

    /** Encrypts [plainJson] with [passphrase]. Throws only if the device has no AES-GCM. */
    fun encrypt(plainJson: String, passphrase: String): String {
        require(passphrase.length >= MIN_PASSPHRASE_LENGTH) {
            "The passphrase needs at least $MIN_PASSPHRASE_LENGTH characters."
        }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val key = deriveKey(passphrase, salt, ITERATIONS)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val sealed = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
        val encoder = Base64.getEncoder()
        return JSONObject().apply {
            put("format", FORMAT)
            put("version", VERSION)
            put("iterations", ITERATIONS)
            put("salt", encoder.encodeToString(salt))
            put("iv", encoder.encodeToString(iv))
            put("data", encoder.encodeToString(sealed))
        }.toString(2)
    }

    /**
     * Opens an encrypted backup with [passphrase]. A wrong passphrase, a changed file or a
     * file that is not an encrypted Willow backup gives a plain-English error.
     */
    fun decrypt(envelopeText: String, passphrase: String): OpenResult {
        val trimmed = envelopeText.trim()
        if (trimmed.length > MAX_CHARS) {
            return OpenResult.Error("This file is too large to be a Willow backup.")
        }
        if (passphrase.isEmpty()) {
            return OpenResult.Error("Enter the passphrase for this backup.")
        }
        val root = runCatching { JSONObject(trimmed) }.getOrNull()
            ?: return OpenResult.Error("This file is not an encrypted Willow backup.")
        if (root.optString("format") != FORMAT) {
            return OpenResult.Error("This file is not an encrypted Willow backup.")
        }
        val version = root.optInt("version", 0)
        if (version < 1) return OpenResult.Error("This backup file has no valid version number.")
        if (version > VERSION) {
            return OpenResult.Error("This backup was made by a newer version of Willow. Update the app, then try again.")
        }
        val iterations = root.optInt("iterations", 0)
        if (iterations !in 10_000..2_000_000) {
            return OpenResult.Error("This backup file is damaged and cannot be opened.")
        }
        return try {
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(root.getString("salt"))
            val iv = decoder.decode(root.getString("iv"))
            val sealed = decoder.decode(root.getString("data"))
            if (salt.size < 8 || iv.size != IV_BYTES) {
                return OpenResult.Error("This backup file is damaged and cannot be opened.")
            }
            val key = deriveKey(passphrase, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            val plain = cipher.doFinal(sealed)
            OpenResult.Success(String(plain, Charsets.UTF_8))
        } catch (_: Exception) {
            OpenResult.Error("That passphrase did not open the backup, or the file was changed. Check the passphrase and try again.")
        }
    }

    /** File name for an encrypted backup. The same date can be backed up again safely. */
    fun backupFileName(today: LocalDate): String = "willow-backup-$today.willowbackup"

    internal fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}

/** Rules for the automatic local encrypted backup: when it is due, what it is called and pruning. */
object AutoBackup {

    const val DIR = "auto-backups"
    const val KEEP = 3
    const val DEFAULT_INTERVAL_DAYS = 7
    val INTERVAL_CHOICES = listOf(1, 3, 7, 30)

    /** True when no backup has run yet, the day went backwards, or the interval has passed. */
    fun isDue(lastBackupEpochDay: Long?, todayEpochDay: Long, intervalDays: Int): Boolean {
        if (lastBackupEpochDay == null) return true
        val interval = intervalDays.coerceAtLeast(1)
        return todayEpochDay - lastBackupEpochDay >= interval
    }

    fun fileName(date: LocalDate): String = "willow-auto-$date.willowbackup"

    /** Oldest backup file names to delete so that only [keep] newest stay on the phone. */
    fun filesToDelete(existingNames: List<String>, keep: Int = KEEP): List<String> {
        val ours = existingNames
            .filter { it.startsWith("willow-auto-") && it.endsWith(".willowbackup") }
            .sorted()
        return if (ours.size <= keep) emptyList() else ours.dropLast(keep)
    }
}
