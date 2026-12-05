package com.starknova.winner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY startEpochMillis, id")
    fun observeAll(): Flow<List<CalendarEvent>>

    @Query("SELECT * FROM calendar_events WHERE startEpochMillis >= :fromEpochMillis AND startEpochMillis < :untilEpochMillis ORDER BY startEpochMillis, id")
    fun observeRange(fromEpochMillis: Long, untilEpochMillis: Long): Flow<List<CalendarEvent>>

    @Query("SELECT * FROM calendar_events WHERE sourceType = :sourceType AND sourceId = :sourceId LIMIT 1")
    suspend fun getBySource(sourceType: String, sourceId: Long): CalendarEvent?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<CalendarEvent>)

    @Query("DELETE FROM calendar_events")
    suspend fun deleteAll()
}
