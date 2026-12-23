package com.mangotini.willow.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DayLogDao {
    @Query("SELECT * FROM day_logs ORDER BY epochDay")
    fun observeAll(): Flow<List<DayLogEntity>>

    @Query("SELECT * FROM day_logs ORDER BY epochDay")
    suspend fun getAll(): List<DayLogEntity>

    @Upsert
    suspend fun upsert(log: DayLogEntity)

    @Query("DELETE FROM day_logs")
    suspend fun clear()
}

@Database(entities = [DayLogEntity::class], version = 1, exportSchema = false)
abstract class WillowDatabase : RoomDatabase() {
    abstract fun logDao(): DayLogDao

    companion object {
        fun build(context: Context): WillowDatabase =
            Room.databaseBuilder(context.applicationContext, WillowDatabase::class.java, "willow.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
