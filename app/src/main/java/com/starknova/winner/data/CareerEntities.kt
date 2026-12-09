package com.starknova.winner.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "career_saves")
data class CareerSave(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startType: String,
    val currentDateMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val status: String = "ACTIVE"
)

@Entity(
    tableName = "career_manager_profiles",
    indices = [Index(value = ["careerSaveId"], unique = true)]
)
data class CareerManagerProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val careerSaveId: Long,
    val displayName: String,
    val nationality: String = "",
    val role: String,
    val tacticalKnowledge: Int = 50,
    val leadership: Int = 50,
    val motivation: Int = 50,
    val playerDevelopment: Int = 50,
    val adaptability: Int = 50,
    val reputation: Int = 10
)

@Entity(
    tableName = "career_employments",
    indices = [Index(value = ["careerSaveId", "teamId", "startedAtMillis"])]
)
data class CareerEmployment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val careerSaveId: Long,
    val teamId: Long,
    val role: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long? = null,
    val status: String = "ACTIVE",
    val boardConfidence: Int = 50,
    val reasonForDeparture: String? = null
)
