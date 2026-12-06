package com.starknova.winner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InternationalCompetitionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCompetition(competition: InternationalCompetition): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEntries(entries: List<InternationalCompetitionEntry>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMatches(matches: List<InternationalCompetitionMatch>)

    @Query("SELECT * FROM international_competitions ORDER BY name COLLATE NOCASE")
    fun observeCompetitions(): Flow<List<InternationalCompetition>>

    @Query("SELECT * FROM international_competitions WHERE id = :competitionId LIMIT 1")
    suspend fun getCompetition(competitionId: Long): InternationalCompetition?

    @Query("UPDATE international_competitions SET adminOrganizationId = :organizationId WHERE id = :competitionId")
    suspend fun setAdministrator(competitionId: Long, organizationId: Long): Int

    @Query("SELECT * FROM international_competition_entries WHERE competitionId = :competitionId ORDER BY groupCode, seed, nationalTeamId")
    suspend fun getEntries(competitionId: Long): List<InternationalCompetitionEntry>

    @Query("SELECT * FROM international_competition_matches WHERE competitionId = :competitionId ORDER BY stage, groupCode, matchday, id")
    suspend fun getMatches(competitionId: Long): List<InternationalCompetitionMatch>

    @Query("SELECT * FROM international_competition_matches WHERE competitionId = :competitionId ORDER BY stage, groupCode, matchday, id")
    fun observeMatches(competitionId: Long): Flow<List<InternationalCompetitionMatch>>

    @Query("DELETE FROM international_competition_matches WHERE competitionId = :competitionId AND stage = :stage")
    suspend fun deleteStage(competitionId: Long, stage: String): Int

    @Query("UPDATE international_competition_matches SET homeGoals = :homeGoals, awayGoals = :awayGoals, homePenalties = :homePenalties, awayPenalties = :awayPenalties, status = 'FINISHED' WHERE id = :matchId")
    suspend fun recordResult(matchId: Long, homeGoals: Int, awayGoals: Int, homePenalties: Int?, awayPenalties: Int?): Int
}

@Dao
interface InternationalCareerStatsDao {
    @Query("""
        SELECT f.nationalTeamId AS nationalTeamId,
               t.name AS nationalTeamName,
               COUNT(a.id) AS appearances,
               SUM(CASE WHEN a.started = 1 THEN 1 ELSE 0 END) AS starts,
               SUM(a.minutesPlayed) AS minutesPlayed,
               SUM(a.goals) AS goals,
               SUM(a.assists) AS assists,
               SUM(a.yellowCards) AS yellowCards,
               SUM(CASE WHEN a.redCard = 1 THEN 1 ELSE 0 END) AS redCards,
               AVG(a.rating) AS averageRating
        FROM national_team_appearances a
        INNER JOIN national_team_fixtures f ON f.id = a.fixtureId
        INNER JOIN national_teams t ON t.id = f.nationalTeamId
        WHERE a.playerId = :playerId
        GROUP BY f.nationalTeamId, t.name
        ORDER BY appearances DESC, t.name COLLATE NOCASE
    """)
    fun observeByNationalTeam(playerId: Long): Flow<List<InternationalCareerStats>>
}
