package com.mangotini.willow.data

import android.os.Build
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File
import java.io.FileInputStream

/**
 * On-disk encryption helpers for the Room database.
 *
 * The database is a SQLCipher database keyed with a random passphrase that is sealed in the
 * Android keystore (see [com.mangotini.willow.security.DatabaseKeyVault]). Installs from 1.5.4
 * and earlier have a plain SQLite file. On the first start after the update, [encryptPlainIfNeeded]
 * exports every row into a new encrypted file and replaces the plain one, so no row is lost.
 *
 * Unit tests run on the JVM under Robolectric, where the SQLCipher native library cannot load.
 * [isTestRuntime] keeps that test path on plain Room only; it is never true on a phone.
 */
object DatabaseEncryption {

    const val DB_NAME = "willow.db"
    const val PLAIN_HEADER = "SQLite format 3\u0000"
    private const val HEADER_BYTES = 16

    /** True only inside Robolectric JVM unit tests. Never true on Android. */
    fun isTestRuntime(): Boolean =
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.FINGERPRINT == "robolectric"

    fun loadLibrary() {
        System.loadLibrary("sqlcipher")
    }

    /** True when [file] starts with the plain SQLite header. */
    fun hasPlainHeader(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < HEADER_BYTES) return false
        val buffer = ByteArray(HEADER_BYTES)
        FileInputStream(file).use { stream ->
            var read = 0
            while (read < HEADER_BYTES) {
                val count = stream.read(buffer, read, HEADER_BYTES - read)
                if (count < 0) break
                read += count
            }
            if (read < HEADER_BYTES) return false
        }
        return buffer.contentEquals(PLAIN_HEADER.toByteArray(Charsets.US_ASCII))
    }

    /**
     * If [file] is an existing plain SQLite database, encrypts it in place with [passphrase]
     * and keeps every row. Does nothing when the file is missing or already encrypted.
     */
    fun encryptPlainIfNeeded(file: File, passphrase: String) {
        if (!hasPlainHeader(file)) return
        loadLibrary()
        val parent = file.parentFile ?: error("Database folder is missing")
        val encrypted = File(parent, "${file.name}.enc")
        deleteWithSuffixes(encrypted)
        // CREATE_IF_NECESSARY is required so the later ATTACH can create the new encrypted
        // file: SQLCipher applies the main connection's open flags to attached databases.
        val plain = SQLiteDatabase.openDatabase(
            file.path,
            "",
            null,
            SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.CREATE_IF_NECESSARY,
            null
        )
        val schemaVersion = plain.version
        try {
            // Base64 passphrases have no quotes; still escape defensively for the SQL literal.
            val key = passphrase.replace("'", "''")
            val target = encrypted.path.replace("'", "''")
            plain.rawExecSQL("ATTACH DATABASE '$target' AS encrypted KEY '$key';")
            plain.rawQuery("SELECT sqlcipher_export('encrypted');", null).use { cursor ->
                cursor.moveToFirst()
            }
            plain.rawExecSQL("DETACH DATABASE encrypted;")
        } catch (error: Throwable) {
            deleteWithSuffixes(encrypted)
            throw error
        } finally {
            runCatching { plain.close() }
        }
        if (!encrypted.exists() || encrypted.length() == 0L || hasPlainHeader(encrypted)) {
            deleteWithSuffixes(encrypted)
            error("Could not encrypt the database")
        }
        // sqlcipher_export copies tables and rows but not the user_version pragma. Set it on
        // the encrypted file so Room runs the real migrations instead of creating tables.
        val keyed = SQLiteDatabase.openDatabase(
            encrypted.path,
            passphrase,
            null,
            SQLiteDatabase.OPEN_READWRITE,
            null
        )
        try {
            keyed.version = schemaVersion
            // Export and key setup can leave pages in a -wal side file beside the temporary
            // name. Copying them into the main file before the rename keeps every row when
            // the file becomes willow.db.
            keyed.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { cursor ->
                cursor.moveToFirst()
            }
            keyed.rawQuery("PRAGMA journal_mode=DELETE", null).use { cursor ->
                cursor.moveToFirst()
            }
        } catch (error: Throwable) {
            deleteWithSuffixes(encrypted)
            throw error
        } finally {
            runCatching { keyed.close() }
        }
        deleteWithSuffixes(file)
        if (!encrypted.renameTo(file)) {
            encrypted.copyTo(file, overwrite = true)
            deleteWithSuffixes(encrypted)
        }
        // Drop any side files left beside the temporary encrypted name.
        for (suffix in listOf("-wal", "-shm", "-journal")) {
            runCatching { File(encrypted.path + suffix).delete() }
        }
    }

    /** Deletes a database file together with its SQLite side files. */
    fun deleteWithSuffixes(file: File) {
        runCatching { file.delete() }
        runCatching { File(file.path + "-wal").delete() }
        runCatching { File(file.path + "-shm").delete() }
        runCatching { File(file.path + "-journal").delete() }
    }
}
