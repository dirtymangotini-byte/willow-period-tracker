package com.mangotini.willow

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mangotini.willow.data.DatabaseEncryption
import com.mangotini.willow.data.DayLogEntity
import com.mangotini.willow.data.WillowDatabase
import com.mangotini.willow.data.toDomain
import com.mangotini.willow.data.toEntity
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.security.DatabaseKeyVault
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On-device proof for the encrypted database (1.6.0):
 *  - a fresh database file is SQLCipher, its header is not "SQLite format 3", and rows can be
 *    read back after closing and reopening with the keystore-sealed key;
 *  - a pre-seeded plain 1.5.4 database (schema version 3, plain SQLite header) is encrypted in
 *    place, every row is kept, the schema moves to version 4 and the custom_entries table exists.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseEncryptionTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val dbFile: File get() = context.getDatabasePath(DatabaseEncryption.DB_NAME)

    @Before
    fun cleanBefore() {
        DatabaseEncryption.deleteWithSuffixes(dbFile)
    }

    @After
    fun cleanAfter() {
        DatabaseEncryption.deleteWithSuffixes(dbFile)
    }

    @Test
    fun freshDatabaseIsEncryptedAndReopens() = runBlocking {
        val passphrase = DatabaseKeyVault.getOrCreatePassphrase(context)
        assertTrue("Passphrase should be stored sealed in the key vault", DatabaseKeyVault.hasPassphrase(context))

        val db = WillowDatabase.buildEncrypted(context, passphrase)
        val today = LocalDate.now()
        db.logDao().upsert(
            DayLog(
                date = today,
                flow = FlowLevel.MEDIUM,
                symptoms = setOf("Cramps", "Pelvic ache"),
                moods = setOf("Calm"),
                note = "encrypted row"
            ).toEntity()
        )
        db.close()

        assertTrue("Database file should exist", dbFile.exists() && dbFile.length() > 0)
        assertFalse("Encrypted database must not start with the plain SQLite header", DatabaseEncryption.hasPlainHeader(dbFile))
        val header = ByteArray(16).also { buffer ->
            dbFile.inputStream().use { it.read(buffer) }
        }
        assertNotEquals(
            "SQLite format 3",
            String(header, Charsets.US_ASCII).take(15)
        )
        val raw = dbFile.readBytes()
        assertFalse(
            "Plain text row data must not be readable in the encrypted file",
            String(raw, Charsets.ISO_8859_1).contains("encrypted row")
        )

        // Reopen with the same sealed key: the row is still there.
        val reopened = WillowDatabase.buildEncrypted(context, DatabaseKeyVault.getOrCreatePassphrase(context))
        val row = reopened.logDao().getAll().single()
        assertEquals(today.toEpochDay(), row.epochDay)
        assertEquals("MEDIUM", row.flow)
        assertEquals("encrypted row", row.note)
        val logs = reopened.logDao().observeAll().first()
        assertEquals(1, logs.size)
        reopened.close()
    }

    @Test
    fun plain154DatabaseIsEncryptedInPlaceAndKeepsRows() = runBlocking {
        // Build a plain SQLite database with the 1.5.4 schema (version 3), as an existing install has.
        dbFile.parentFile?.mkdirs()
        DatabaseEncryption.deleteWithSuffixes(dbFile)
        val plain = FrameworkSQLiteDatabase.openOrCreateDatabase(dbFile, null)
        plain.execSQL(
            "CREATE TABLE IF NOT EXISTS `day_logs` (" +
                "`epochDay` INTEGER NOT NULL, `flow` TEXT, `symptoms` TEXT NOT NULL, " +
                "`moods` TEXT NOT NULL, `discharge` TEXT, `sex` TEXT, `ovulationTest` TEXT, " +
                "`waterMl` INTEGER, `temperatureC` REAL, `weightKg` REAL, `note` TEXT NOT NULL, " +
                "`sleepHours` REAL, `exerciseMinutes` INTEGER, `cravings` TEXT, `appetite` TEXT, " +
                "`headache` INTEGER, `backPain` INTEGER, `breastTenderness` INTEGER, `skin` TEXT, " +
                "`digestion` TEXT, `libido` TEXT, `medication` TEXT, `temperatureEveningC` REAL, " +
                "`menopauseSigns` TEXT NOT NULL DEFAULT '', `appointment` TEXT, " +
                "PRIMARY KEY(`epochDay`))"
        )
        plain.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
        val dayOne = LocalDate.now().minusDays(30)
        val dayTwo = LocalDate.now().minusDays(29)
        val separator = "\u001F"
        plain.insert(
            "day_logs", null,
            ContentValues().apply {
                put("epochDay", dayOne.toEpochDay())
                put("flow", "MEDIUM")
                put("symptoms", "Cramps${separator}Pelvic ache")
                put("moods", "Calm")
                put("note", "kept from 1.5.4")
                put("menopauseSigns", "")
            }
        )
        plain.insert(
            "day_logs", null,
            ContentValues().apply {
                put("epochDay", dayTwo.toEpochDay())
                put("flow", "LIGHT")
                put("symptoms", "")
                put("moods", "")
                put("note", "second row")
                put("menopauseSigns", "")
            }
        )
        plain.version = 3
        assertEquals(
            "The seeded plain database must hold both rows before encryption",
            2,
            plain.rawQuery("SELECT COUNT(*) FROM day_logs", null).use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }
        )
        plain.close()
        assertTrue("Pre-seeded database must be plain SQLite", DatabaseEncryption.hasPlainHeader(dbFile))

        val passphrase = DatabaseKeyVault.getOrCreatePassphrase(context)
        // Encrypting the plain file keeps the rows and the schema version (3).
        DatabaseEncryption.encryptPlainIfNeeded(dbFile, passphrase)
        assertFalse("Database must be encrypted after export", DatabaseEncryption.hasPlainHeader(dbFile))
        net.zetetic.database.sqlcipher.SQLiteDatabase.openDatabase(
            dbFile.path,
            passphrase,
            null,
            net.zetetic.database.sqlcipher.SQLiteDatabase.OPEN_READONLY,
            null
        ).use { keyed ->
            assertEquals("Encrypted copy must keep schema version 3", 3, keyed.version)
            val count = keyed.rawQuery("SELECT COUNT(*) FROM day_logs", null).use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }
            assertEquals("Encrypted copy must keep both rows", 2, count)
        }

        val beforeFiles = dbFile.parentFile?.listFiles()?.filter { it.name.startsWith("willow.db") }
            ?.joinToString { it.name + ":" + it.length() } ?: ""
        val bytesKey = net.zetetic.database.sqlcipher.SQLiteDatabase.openDatabase(
            dbFile.path,
            passphrase.toByteArray(Charsets.UTF_8),
            null,
            net.zetetic.database.sqlcipher.SQLiteDatabase.OPEN_READONLY,
            null
        )
        val bytesCount = bytesKey.rawQuery("SELECT COUNT(*) FROM day_logs", null).use { c ->
            c.moveToFirst()
            c.getInt(0)
        }
        bytesKey.close()

        // Opening through the encrypted builder runs 3→4→5.
        val db = WillowDatabase.buildEncrypted(context, passphrase)
        val rawDb = db.openHelper.readableDatabase
        assertEquals("Migrated database must report schema version 5", 5, rawDb.version)
        val rawCount = rawDb.query("SELECT COUNT(*) FROM day_logs").use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        if (rawCount != 2) {
            val tables = mutableListOf<String>()
            rawDb.query("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name").use { c ->
                while (c.moveToNext()) tables.add(c.getString(0))
            }
            val cols = mutableListOf<String>()
            rawDb.query("PRAGMA table_info(day_logs)").use { c ->
                while (c.moveToNext()) cols.add(c.getString(1))
            }
            val master = mutableListOf<String>()
            rawDb.query("SELECT identity_hash FROM room_master_table").use { c ->
                while (c.moveToNext()) master.add(c.getString(0))
            }
            val files = dbFile.parentFile?.listFiles()?.filter { it.name.startsWith("willow.db") }
                ?.joinToString { it.name + ":" + it.length() } ?: ""
            val direct = net.zetetic.database.sqlcipher.SQLiteDatabase.openDatabase(
                dbFile.path, passphrase, null, net.zetetic.database.sqlcipher.SQLiteDatabase.OPEN_READONLY, null
            )
            val directCount = direct.rawQuery("SELECT COUNT(*) FROM day_logs", null).use { c ->
                c.moveToFirst()
                c.getInt(0)
            }
            direct.close()
            throw AssertionError("DEBUG roomCount=$rawCount directCount=$directCount bytesCount=$bytesCount beforeFiles=$beforeFiles version=${rawDb.version} tables=$tables cols=$cols master=$master files=$files")
        }
        assertEquals("Rows must still exist in day_logs right after Room opens", 2, rawCount)
        val rows = db.logDao().getAll().sortedBy { it.epochDay }
        assertEquals("Every 1.5.4 row must be kept after migration", 2, rows.size)
        assertEquals(dayOne.toEpochDay(), rows[0].epochDay)
        assertEquals("MEDIUM", rows[0].flow)
        assertEquals("kept from 1.5.4", rows[0].note)
        assertEquals("Calm", rows[0].moods)
        assertEquals(dayTwo.toEpochDay(), rows[1].epochDay)
        assertEquals("second row", rows[1].note)
        val first = rows[0].toDomain()
        assertEquals(setOf("Cramps", "Pelvic ache"), first.symptoms)
        assertEquals("", first.sexNote)
        assertEquals("", rows[0].sexNote)

        // The new custom_entries table exists and accepts a row.
        val entry = com.mangotini.willow.data.CustomEntryEntity(
            kind = "SYMPTOM", name = "Pelvic ache", colorHex = "#D94A78", icon = "✨", position = 0
        )
        db.customDao().upsert(entry)
        assertEquals(1, db.customDao().getAll().size)
        db.close()

        assertFalse("Database must be encrypted after migration", DatabaseEncryption.hasPlainHeader(dbFile))
        val raw = dbFile.readBytes()
        assertFalse(
            "Plain row text must be gone from the on-disk file",
            String(raw, Charsets.ISO_8859_1).contains("kept from 1.5.4")
        )

        // Reopening with the sealed key still reads every row; version is 5.
        val reopened = WillowDatabase.buildEncrypted(context, DatabaseKeyVault.getOrCreatePassphrase(context))
        assertEquals(2, reopened.logDao().getAll().size)
        assertEquals(1, reopened.customDao().getAll().size)
        reopened.close()
    }
}
