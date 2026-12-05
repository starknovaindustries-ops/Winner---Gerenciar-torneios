package com.starknova.winner.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Read-optimized calendar index. Match and NationalTeamFixture remain the
 * authoritative sources for scores and sporting state.
 */
@Entity(
    tableName = "calendar_events",
    indices = [
        Index(value = ["sourceType", "sourceId"], unique = true),
        Index(value = ["startEpochMillis"]),
        Index(value = ["eventType"]),
        Index(value = ["competitionId"]),
        Index(value = ["nationalTeamId"]),
        Index(value = ["clubHomeTeamId"]),
        Index(value = ["clubAwayTeamId"])
    ]
)
data class CalendarEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceType: String,
    val sourceId: Long,
    val eventType: String,
    val title: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long? = null,
    val timeZoneId: String? = null,
    val venue: String? = null,
    val status: String,
    val competitionId: Long? = null,
    val seasonId: Long? = null,
    val campaignId: Long? = null,
    val clubHomeTeamId: Long? = null,
    val clubAwayTeamId: Long? = null,
    val nationalTeamId: Long? = null
)
