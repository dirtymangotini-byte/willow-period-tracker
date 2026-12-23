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

@Database(entities = [DayLogEntity::class], version = 3, exportSchema = false)
abstract class WillowDatabase : RoomDatabase() {
    abstract fun logDao(): DayLogDao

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

        fun build(context: Context): WillowDatabase =
            Room.databaseBuilder(context.applicationContext, WillowDatabase::class.java, "willow.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()
    }
}
