package com.starknova.winner.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "international_competitions", indices = [Index(value = ["confederationCode"]), Index(value = ["status"])])
data class InternationalCompetition(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val confederationCode: String,
    val competitionType: String,
    val gender: String = "MEN",
    val ageCategory: String = "SENIOR",
    val seasonLabel: String,
    val teamsPerGroup: Int = 4,
    val qualifiersPerGroup: Int = 2,
    val doubleRoundGroupStage: Boolean = true,
    val knockoutLegs: Int = 1,
    val hasThirdPlacePlayoff: Boolean = false,
    val status: String = "DRAFT",
    val adminOrganizationId: Long? = null
)

@Entity(
    tableName = "international_competition_entries",
    indices = [Index(value = ["competitionId", "nationalTeamId"], unique = true), Index(value = ["competitionId", "groupCode"])]
)
data class InternationalCompetitionEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val competitionId: Long,
    val nationalTeamId: Long,
    val groupCode: String,
    val seed: Int? = null,
    val status: String = "REGISTERED"
)

@Entity(
    tableName = "international_competition_matches",
    indices = [
        Index(value = ["competitionId", "stage", "groupCode", "matchday"]),
        Index(value = ["homeNationalTeamId"]),
        Index(value = ["awayNationalTeamId"]),
        Index(value = ["competitionId", "tieId", "legNumber"], unique = true)
    ]
)
data class InternationalCompetitionMatch(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val competitionId: Long,
    val stage: String,
    val groupCode: String? = null,
    val matchday: Int? = null,
    val homeNationalTeamId: Long,
    val awayNationalTeamId: Long,
    val kickoffEpochMillis: Long? = null,
    val status: String = "SCHEDULED",
    val homeGoals: Int? = null,
    val awayGoals: Int? = null,
    val homePenalties: Int? = null,
    val awayPenalties: Int? = null,
    val tieId: String,
    val legNumber: Int = 1
)
