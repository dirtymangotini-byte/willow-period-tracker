package com.mangotini.willow.data

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.LocalDate

/** Result of a backup save or share step. [Error] always carries a message the user can read. */
sealed interface BackupSaveResult {
    data class Ok(val file: File?) : BackupSaveResult
    data class Error(val message: String) : BackupSaveResult
}

/**
 * The one place that writes and shares backup files. Every step runs off the main thread and
 * catches every failure (including missing streams, write errors and crypto errors), records a
 * short line in [ErrorLog] and returns [BackupSaveResult.Error] with a clear message. Nothing
 * here can throw, so a failed backup never closes the app.
 */
object BackupService {

    /** Wraps a failure reason in the shared "The backup was not saved. %1$s" message. */
    private fun failure(context: Context, reasonRes: Int, logDetail: String): BackupSaveResult.Error {
        val reason = AppStrings.get(reasonRes)
        runCatching { ErrorLog.record(context.applicationContext, "Backup save failed: $logDetail") }
        return BackupSaveResult.Error(AppStrings.get(R.string.backup_save_failed_reason, reason))
    }

    /**
     * Writes [json] into the file the user chose through the Android document picker (the
     * "Save backup" button). Runs on the IO dispatcher. A null stream or an I/O failure gives a
     * readable error instead of a crash.
     */
    suspend fun savePlainBackup(context: Context, json: String, uri: Uri): BackupSaveResult =
        withContext(Dispatchers.IO) {
            try {
                val stream = context.contentResolver.openOutputStream(uri)
                if (stream == null) {
                    return@withContext failure(context, R.string.backup_error_no_stream, "no output stream for $uri")
                }
                stream.use { output ->
                    output.write(json.toByteArray(Charsets.UTF_8))
                    output.flush()
                }
                BackupSaveResult.Ok(null)
            } catch (e: IOException) {
                failure(context, R.string.backup_error_storage, "write failed: ${e.javaClass.simpleName}")
            } catch (e: SecurityException) {
                failure(context, R.string.backup_error_no_stream, "no permission: ${e.javaClass.simpleName}")
            } catch (t: Throwable) {
                failure(context, R.string.backup_error_unknown, "unexpected: ${t.javaClass.simpleName}")
            }
        }

    /**
     * Locks [json] with [passphrase] and writes the encrypted backup into the file the user
     * chose through the Android document picker. Encryption runs off the main thread and every
     * failure becomes a plain-English error, never a throw.
     */
    suspend fun saveEncryptedBackup(context: Context, json: String, passphrase: String, uri: Uri): BackupSaveResult {
        val encrypted = try {
            withContext(Dispatchers.Default) { EncryptedBackup.encrypt(json, passphrase) }
        } catch (t: Throwable) {
            return failure(context, R.string.backup_error_crypto, "encrypt failed: ${t.javaClass.simpleName}")
        }
        return savePlainBackup(context, encrypted, uri)
    }

    /**
     * Writes [json] into [file] directly. Used by the shared backup test and by callers that
     * already have a private file. Never throws.
     */
    suspend fun savePlainBackupToFile(file: File, json: String, context: Context? = null): BackupSaveResult =
        withContext(Dispatchers.IO) {
            try {
                file.parentFile?.mkdirs()
                file.writeText(json, Charsets.UTF_8)
                BackupSaveResult.Ok(file)
            } catch (e: IOException) {
                val reason = AppStrings.get(R.string.backup_error_storage)
                if (context != null) {
                    runCatching { ErrorLog.record(context.applicationContext, "Backup save failed: write failed: ${e.javaClass.simpleName}") }
                }
                BackupSaveResult.Error(AppStrings.get(R.string.backup_save_failed_reason, reason))
            } catch (t: Throwable) {
                val reason = AppStrings.get(R.string.backup_error_unknown)
                if (context != null) {
                    runCatching { ErrorLog.record(context.applicationContext, "Backup save failed: unexpected: ${t.javaClass.simpleName}") }
                }
                BackupSaveResult.Error(AppStrings.get(R.string.backup_save_failed_reason, reason))
            }
        }

    /**
     * Encrypts [json] with [passphrase] and writes the scheduled automatic backup into the app's
     * private `auto-backups` folder, then prunes the oldest files. Runs on the IO dispatcher so
     * PBKDF2 never blocks the main thread, and never throws.
     */
    suspend fun saveEncryptedAutoBackup(
        context: Context,
        json: String,
        passphrase: String,
        today: LocalDate
    ): BackupSaveResult = withContext(Dispatchers.IO) {
        try {
            val encrypted = try {
                EncryptedBackup.encrypt(json, passphrase)
            } catch (t: Throwable) {
                return@withContext failure(context, R.string.backup_error_crypto, "encrypt failed: ${t.javaClass.simpleName}")
            }
            try {
                val dir = File(context.applicationContext.filesDir, AutoBackup.DIR).apply { mkdirs() }
                val file = File(dir, AutoBackup.fileName(today))
                file.writeText(encrypted, Charsets.UTF_8)
                val names = dir.list()?.toList().orEmpty()
                for (old in AutoBackup.filesToDelete(names)) {
                    runCatching { File(dir, old).delete() }
                }
                BackupSaveResult.Ok(file)
            } catch (e: IOException) {
                failure(context, R.string.backup_error_storage, "auto backup write failed: ${e.javaClass.simpleName}")
            } catch (t: Throwable) {
                failure(context, R.string.backup_error_unknown, "auto backup unexpected: ${t.javaClass.simpleName}")
            }
        } catch (t: Throwable) {
            failure(context, R.string.backup_error_unknown, "auto backup outer: ${t.javaClass.simpleName}")
        }
    }

    /**
     * Opens the Android share sheet for [file] through the app FileProvider. Returns false when
     * the file cannot be shared (bad path, no receiving app, any other failure) and never throws.
     */
    fun shareFile(context: Context, file: File, mime: String, title: String): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, title).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (chooser.resolveActivity(context.packageManager) == null) return false
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
}
