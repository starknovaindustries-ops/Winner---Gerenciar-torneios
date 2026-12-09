package com.starknova.winner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CareerDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun createSave(save: CareerSave): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun createManagerProfile(profile: CareerManagerProfile): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun addEmployment(employment: CareerEmployment): Long

    @Query("SELECT * FROM career_saves WHERE id = :saveId LIMIT 1")
    suspend fun getSave(saveId: Long): CareerSave?

    @Query("SELECT * FROM career_saves ORDER BY createdAtMillis DESC")
    fun observeSaves(): Flow<List<CareerSave>>

    @Query("SELECT * FROM career_manager_profiles WHERE careerSaveId = :saveId LIMIT 1")
    suspend fun getManagerProfile(saveId: Long): CareerManagerProfile?

    @Query("SELECT * FROM career_employments WHERE careerSaveId = :saveId ORDER BY startedAtMillis DESC")
    fun observeEmploymentHistory(saveId: Long): Flow<List<CareerEmployment>>

    @Query("UPDATE career_employments SET status = :status, endedAtMillis = :endedAtMillis, reasonForDeparture = :reason WHERE id = :employmentId")
    suspend fun closeEmployment(employmentId: Long, status: String, endedAtMillis: Long, reason: String?)

    @Query("UPDATE career_employments SET boardConfidence = :confidence WHERE id = :employmentId")
    suspend fun updateBoardConfidence(employmentId: Long, confidence: Int)
}
