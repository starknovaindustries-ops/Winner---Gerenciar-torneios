package com.starknova.winner.data
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TeamDao {
    @Query("SELECT * FROM teams ORDER BY name COLLATE NOCASE ASC")
    fun observeTeams(): Flow<List<Team>>
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(team: Team): Long
    @Delete
    suspend fun delete(team: Team)
}
