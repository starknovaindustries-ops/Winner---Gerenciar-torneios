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
    @Query("SELECT * FROM teams")
    suspend fun getAllTeams(): List<Team>

    @Query("SELECT * FROM teams WHERE id = :teamId LIMIT 1")
    suspend fun getById(teamId: Long): Team?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(team: Team)
    @Delete
    suspend fun delete(team: Team)
}
