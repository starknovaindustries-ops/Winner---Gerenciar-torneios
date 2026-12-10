package com.starknova.winner.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "federations")
data class Federation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val country: String = "",
    val logoUri: String? = null,
    val isDefault: Boolean = false,
    val code: String? = null,
    val parentFederationId: Long? = null,
    @ColumnInfo(defaultValue = "0") val organizationLevel: Int = 0
)

@Entity(tableName = "league_divisions")
data class LeagueDivision(@PrimaryKey(autoGenerate = true) val id: Long = 0, val federationId: Long, val tier: Int, val name: String, val clubsCount: Int = 10, val regularRounds: Int = 18, val promotionSpots: Int = 0, val titlePlayoffSpots: Int = 4, val relegationSpots: Int = 4, val promotionTargetTier: Int? = null, val relegationTargetTier: Int? = null, val seasonFormat: String = "double_round_robin")

@Entity(tableName = "players")
data class Player(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val position: String = "", val nationality: String = "", @ColumnInfo(defaultValue = "60") val overall: Int = 60, @ColumnInfo(defaultValue = "0") val marketValueEur: Long = 0, val pace: Int = 50, val shooting: Int = 50, val passing: Int = 50, val dribbling: Int = 50, val defending: Int = 50, val physical: Int = 50, val overallCalculated: Int? = null)

@Entity(tableName = "player_registrations")
data class PlayerRegistration(@PrimaryKey(autoGenerate = true) val id: Long = 0, val playerId: Long, val teamId: Long, val startDate: Long, val endDate: Long? = null, val registrationType: String = "CONTRATO")

@Entity(tableName = "player_transfers")
data class PlayerTransfer(@PrimaryKey(autoGenerate = true) val id: Long = 0, val playerId: Long, val fromTeamId: Long?, val toTeamId: Long, val transferType: String, val transferDate: Long, val notes: String = "", @ColumnInfo(defaultValue = "0") val feeEur: Long = 0)

@Entity(tableName = "competitions")
data class Competition(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val format: String = "LIGA",
    val pointsWin: Int = 3,
    val pointsDraw: Int = 1,
    val pointsLoss: Int = 0,
    val federationId: Long? = null,
    val logoUri: String? = null,
    @ColumnInfo(defaultValue = "'LIGA'") val competitionCategory: String = if (format == "COPA") "COPA" else "LIGA"
)

@Entity(tableName = "seasons")
data class Season(@PrimaryKey(autoGenerate = true) val id: Long = 0, val competitionId: Long, val name: String, val startDate: Long? = null, val endDate: Long? = null, val status: String = "PLANEJADA", val divisionId: Long? = null)

@Entity(tableName = "competition_entries")
data class CompetitionEntry(@PrimaryKey(autoGenerate = true) val id: Long = 0, val seasonId: Long, val teamId: Long)

@Entity(tableName = "matches")
data class Match(@PrimaryKey(autoGenerate = true) val id: Long = 0, val seasonId: Long, val homeTeamId: Long, val awayTeamId: Long, val kickoff: Long? = null, val round: Int = 1, val status: String = "AGENDADA", val homeScore: Int? = null, val awayScore: Int? = null, @ColumnInfo(defaultValue = "'REGULAR'") val stage: String = "REGULAR",
    val stageId: Long? = null,
    val groupName: String? = null,
    @ColumnInfo(defaultValue = "1") val leg: Int = 1,
    @ColumnInfo(defaultValue = "0") val tieNumber: Int = 0,
    val homePenalties: Int? = null,
    val awayPenalties: Int? = null
)

@Entity(
    tableName = "supercup_qualifications",
    indices = [Index(value = ["slotType"], unique = true)]
)
data class SupercupQualification(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slotType: String,
    val sourceCompetitionId: Long,
    val sourceSeasonId: Long,
    val teamId: Long,
    val supercupCompetitionId: Long
)


@Entity(
    tableName = "squad_assignments",
    indices = [Index(value = ["teamId", "slotIndex"], unique = true), Index(value = ["playerId"], unique = true)]
)
data class SquadAssignment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teamId: Long,
    val playerId: Long,
    val slotIndex: Int,
    val role: String,
    val position: String
)

@Entity(tableName = "team_tactics")
data class TeamTactic(
    @PrimaryKey val teamId: Long,
    val formation: String = "4-3-3",
    val tacticalStyle: String = "EQUILIBRADO"
)

/**
 * Uma fase da competição, na ordem em que acontece (orderIndex). type: GROUPS, LEAGUE ou KNOCKOUT.
 * homeAway: jogos de ida e volta (em GROUPS/LEAGUE = turno e returno).
 * singleFinal: no mata-mata, a final é jogo único mesmo com homeAway = true.
 */
@Entity(
    tableName = "competition_stages",
    indices = [Index(value = ["competitionId", "orderIndex"], unique = true)]
)
data class CompetitionStage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val competitionId: Long,
    val orderIndex: Int,
    val name: String,
    val type: String,
    val groupCount: Int = 0,
    val teamsPerGroup: Int = 0,
    val advance: Int = 0,
    val homeAway: Boolean = false,
    val singleFinal: Boolean = true
)
