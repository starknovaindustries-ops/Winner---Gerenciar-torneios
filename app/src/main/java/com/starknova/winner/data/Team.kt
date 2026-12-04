package com.starknova.winner.data
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "teams")
data class Team(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val country: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val logoUri: String? = null
)
