package com.mangotini.willow.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import kotlinx.coroutines.flow.Flow

@Dao
interface DayLogDao {
    @Query("SELECT * FROM day_logs ORDER BY epochDay")
    fun observeAll(): Flow<List<DayLogEntity>>

    @Query("SELECT * FROM day_logs ORDER BY epochDay")
    suspend fun getAll(): List<DayLogEntity>

    @Upsert
    suspend fun upsert(log: DayLogEntity)

    @Upsert
    suspend fun upsertAll(logs: List<DayLogEntity>)

    @Query("DELETE FROM day_logs WHERE epochDay = :epochDay")
    suspend fun delete(epochDay: Long)

    @Query("DELETE FROM day_logs")
    suspend fun clear()
}

@Database(
    entities = [DayLogEntity::class, CustomEntryEntity::class],
    version = 8,
    exportSchema = false
)
abstract class WillowDatabase : RoomDatabase() {
    abstract fun logDao(): DayLogDao
    abstract fun customDao(): CustomEntryDao

    companion object {
        /** Version 2 adds the ovulation test column. Existing logs stay in place. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE day_logs ADD COLUMN ovulationTest TEXT")
            }
        }

        /** Version 3 adds the optional rich log fields. Existing logs stay in place. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE day_logs ADD COLUMN sleepHours REAL")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN exerciseMinutes INTEGER")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN cravings TEXT")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN appetite TEXT")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN headache INTEGER")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN backPain INTEGER")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN breastTenderness INTEGER")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN skin TEXT")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN digestion TEXT")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN libido TEXT")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN medication TEXT")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN temperatureEveningC REAL")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN menopauseSigns TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN appointment TEXT")
            }
        }

        /** Version 4 (1.6.0) adds the custom symptoms and moods table. Existing logs stay. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `custom_entries` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`kind` TEXT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`colorHex` TEXT NOT NULL, " +
                        "`icon` TEXT NOT NULL, " +
                        "`position` INTEGER NOT NULL, " +
                        "`hidden` INTEGER NOT NULL)"
                )
            }
        }

        /** Version 5 (1.8.0) adds the optional sex note to the daily log. Existing logs stay. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE day_logs ADD COLUMN sexNote TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Version 6 (2.3.0) adds logging breadth and the complete check-in marker. Old logs stay. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE day_logs ADD COLUMN clots TEXT")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN symptomDetails TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN intimacyEvents TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN movementTypes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN lifestyle TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN sleepQuality TEXT")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN contraception TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN care TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE day_logs ADD COLUMN completeCheckIn INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Version 7 (2.4.0) adds the author of each log entry so merged logs keep who wrote it. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE day_logs ADD COLUMN author TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Version 8 (2.5.0) adds per-field Health Connect provenance. Existing logs stay. */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE day_logs ADD COLUMN provenance TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)

        /**
         * Opens the encrypted database with [passphrase]. A plain 1.5.4 database is encrypted in
         * place first, so existing rows stay. The SQLCipher native library must be loaded.
         */
        fun buildEncrypted(context: Context, passphrase: String): WillowDatabase {
            val app = context.applicationContext
            DatabaseEncryption.loadLibrary()
            DatabaseEncryption.encryptPlainIfNeeded(app.getDatabasePath(DatabaseEncryption.DB_NAME), passphrase)
            return Room.databaseBuilder(app, WillowDatabase::class.java, DatabaseEncryption.DB_NAME)
                // The 4-argument factory treats callback.version as the minimum supported version
                // and deletes any older database. Pass 0 so existing rows are migrated, not wiped.
                .openHelperFactory(
                    SupportOpenHelperFactory(passphrase.toByteArray(Charsets.UTF_8), null, false, 0)
                )
                .addMigrations(*MIGRATIONS)
                .build()
        }

        /**
         * Plain Room database for Robolectric unit tests only. Production always uses
         * [buildEncrypted]. The JVM test runner cannot load the SQLCipher native library.
         */
        fun buildForTests(context: Context): WillowDatabase =
            Room.databaseBuilder(context.applicationContext, WillowDatabase::class.java, DatabaseEncryption.DB_NAME)
                .addMigrations(*MIGRATIONS)
                .fallbackToDestructiveMigration()
                .build()
    }
}
