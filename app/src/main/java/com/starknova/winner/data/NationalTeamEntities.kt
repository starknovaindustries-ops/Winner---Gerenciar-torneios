package com.starknova.winner.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "national_teams", indices = [Index(value = ["countryCode", "teamCategory"], unique = true)])
data class NationalTeam(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val countryCode: String,
    val teamCategory: String = "MEN",
    val confederationCode: String,
    val logoUri: String? = null,
    val headCoachName: String? = null,
    val associationName: String? = null,
    val isPlayable: Boolean = true
)

@Entity(
    tableName = "player_nationalities",
    indices = [Index(value = ["playerId", "countryCode"], unique = true), Index(value = ["countryCode"])]
)
data class PlayerNationality(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playerId: Long,
    val countryCode: String,
    val eligibilityStatus: String = "PENDING",
    val eligibilityBasis: String = "UNVERIFIED",
    val sportingSwitchStatus: String = "NOT_REQUIRED",
    val acquiredAtEpochMillis: Long? = null,
    val isPrimary: Boolean = false,
    val sourceNote: String = ""
)

@Entity(tableName = "national_team_campaigns", indices = [Index(value = ["nationalTeamId"])])
data class NationalTeamCampaign(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nationalTeamId: Long,
    val name: String,
    val squadLevel: String = "SENIOR",
    val campaignType: String,
    val competitionId: Long? = null,
    val seasonId: Long? = null,
    val windowStartEpochMillis: Long? = null,
    val windowEndEpochMillis: Long? = null,
    val selectionDeadlineEpochMillis: Long? = null,
    val rosterLimit: Int = 23,
    val goalkeeperLimit: Int = 3,
    val status: String = "DRAFT",
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "national_team_callups",
    indices = [Index(value = ["campaignId", "playerId"], unique = true), Index(value = ["playerId"])]
)
data class NationalTeamCallup(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val campaignId: Long,
    val playerId: Long,
    val status: String = "SHORTLISTED",
    val squadStage: String = "LONG_LIST",
    val shirtNumber: Int? = null,
    val squadRole: String = "PLAYER",
    val calledAtEpochMillis: Long,
    val decisionAtEpochMillis: Long? = null,
    val replacedByCallupId: Long? = null
)

@Entity(tableName = "national_team_callup_events", indices = [Index(value = ["callupId"])])
data class NationalTeamCallupEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val callupId: Long,
    val eventType: String,
    val previousStatus: String? = null,
    val newStatus: String,
    val reason: String = "",
    val actor: String = "MANAGER",
    val occurredAtEpochMillis: Long
)

@Entity(tableName = "player_availability", indices = [Index(value = ["playerId"])])
data class PlayerAvailability(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playerId: Long,
    val availabilityType: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long? = null,
    val note: String = "",
    val source: String = "MANUAL"
)

@Entity(tableName = "national_team_staff", indices = [Index(value = ["nationalTeamId"])])
data class NationalTeamStaff(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nationalTeamId: Long,
    val staffName: String,
    val role: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long? = null,
    val isActive: Boolean = true
)

@Entity(tableName = "national_team_fixtures", indices = [Index(value = ["campaignId"])])
data class NationalTeamFixture(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val campaignId: Long,
    val nationalTeamId: Long,
    val opponentCountryCode: String? = null,
    val opponentName: String,
    val kickoffEpochMillis: Long,
    val venue: String? = null,
    val isHome: Boolean,
    val fixtureType: String,
    val status: String = "SCHEDULED",
    val goalsFor: Int? = null,
    val goalsAgainst: Int? = null
)

@Entity(
    tableName = "national_team_appearances",
    indices = [Index(value = ["fixtureId", "playerId"], unique = true), Index(value = ["playerId"])]
)
data class NationalTeamAppearance(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fixtureId: Long,
    val playerId: Long,
    val started: Boolean,
    val minutesPlayed: Int = 0,
    val goals: Int = 0,
    val assists: Int = 0,
    val yellowCards: Int = 0,
    val redCard: Boolean = false,
    val rating: Double? = null
)
