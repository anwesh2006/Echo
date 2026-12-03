package com.echo.accessibility.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sound_events")
data class SoundEvent(
    val categoryKey: String,
    val occurredAtMillis: Long,
    val source: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

@Dao
interface SoundHistory {
    @Query("SELECT * FROM sound_events ORDER BY occurredAtMillis DESC, id DESC")
    fun observe(): Flow<List<SoundEvent>>

    @Insert
    suspend fun add(event: SoundEvent): Long

    @Query("DELETE FROM sound_events WHERE occurredAtMillis < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM sound_events")
    suspend fun clear()
}

@Database(entities = [SoundEvent::class], version = 1)
abstract class HistoryDatabase : RoomDatabase() {
    abstract fun soundHistory(): SoundHistory
}
