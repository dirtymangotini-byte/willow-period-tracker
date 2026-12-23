package com.mangotini.willow.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import com.mangotini.willow.domain.CustomEntry
import com.mangotini.willow.domain.CustomKind
import kotlinx.coroutines.flow.Flow

/**
 * A user-defined symptom or mood. Kept in its own table (not in day_logs) so a future import
 * can map names to these entries. The day log stores the name string itself.
 */
@Entity(tableName = "custom_entries")
data class CustomEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val name: String,
    val colorHex: String,
    val icon: String,
    val position: Int,
    val hidden: Boolean = false
)

fun CustomEntryEntity.toDomain(): CustomEntry = CustomEntry(
    id = id,
    kind = CustomKind.fromName(kind),
    name = name,
    colorHex = colorHex,
    icon = icon,
    position = position,
    hidden = hidden
)

fun CustomEntry.toEntity(): CustomEntryEntity = CustomEntryEntity(
    id = id,
    kind = kind.name,
    name = name,
    colorHex = colorHex,
    icon = icon,
    position = position,
    hidden = hidden
)

@Dao
interface CustomEntryDao {
    @Query("SELECT * FROM custom_entries ORDER BY kind, position, id")
    fun observeAll(): Flow<List<CustomEntryEntity>>

    @Query("SELECT * FROM custom_entries ORDER BY kind, position, id")
    suspend fun getAll(): List<CustomEntryEntity>

    @Upsert
    suspend fun upsert(entry: CustomEntryEntity): Long

    @Upsert
    suspend fun upsertAll(entries: List<CustomEntryEntity>)

    @Query("DELETE FROM custom_entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM custom_entries")
    suspend fun clear()

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM custom_entries WHERE kind = :kind")
    suspend fun nextPosition(kind: String): Int
}
