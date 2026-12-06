package com.starknova.winner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FederationDao {
    @Query("SELECT * FROM federations ORDER BY isDefault DESC, name COLLATE NOCASE") fun observeAll(): Flow<List<Federation>>
    @Insert suspend fun insert(federation: Federation): Long
}
@Dao
interface LeagueDivisionDao {
    @Query("SELECT * FROM league_divisions WHERE federationId = :federationId ORDER BY tier") fun observeForFederation(federationId: Long): Flow<List<LeagueDivision>>
    @Query("SELECT * FROM league_divisions WHERE federationId = :federationId ORDER BY tier") suspend fun getForFederation(federationId: Long): List<LeagueDivision>
    @Query("SELECT * FROM league_divisions WHERE id = :id LIMIT 1") suspend fun getById(id: Long): LeagueDivision?
}
@Dao
interface PlayerDao {
    @Query("SELECT * FROM players ORDER BY name COLLATE NOCASE") fun observeAll(): Flow<List<Player>>
    @Insert suspend fun insert(player: Player): Long
    @Query("SELECT * FROM players WHERE id = :playerId LIMIT 1") suspend fun getById(playerId: Long): Player?
    @Query("UPDATE players SET pace = :pace, shooting = :shooting, passing = :passing, dribbling = :dribbling, defending = :defending, physical = :physical, overallCalculated = :overallCalculated WHERE id = :playerId") suspend fun updateAttributes(playerId: Long, pace: Int, shooting: Int, passing: Int, dribbling: Int, defending: Int, physical: Int, overallCalculated: Int)
}
@Dao
interface RegistrationDao {
    @Query("SELECT * FROM player_registrations WHERE playerId = :playerId ORDER BY startDate DESC") fun observeHistory(playerId: Long): Flow<List<PlayerRegistration>>
    @Query("SELECT AVG(COALESCE(p.overallCalculated, p.overall)) FROM player_registrations r INNER JOIN players p ON p.id = r.playerId WHERE r.teamId = :teamId AND r.endDate IS NULL") suspend fun averageOverall(teamId: Long): Double?
    @Query("SELECT * FROM player_registrations WHERE playerId = :playerId AND endDate IS NULL ORDER BY startDate DESC LIMIT 1") suspend fun currentForPlayer(playerId: Long): PlayerRegistration?
    @Query("SELECT * FROM player_registrations WHERE endDate IS NULL") suspend fun getAllCurrent(): List<PlayerRegistration>
    @Query("SELECT COUNT(*) FROM player_registrations WHERE playerId = :playerId AND endDate IS NULL") suspend fun countCurrentForPlayer(playerId: Long): Int
    @Query("UPDATE player_registrations SET endDate = :endDate WHERE playerId = :playerId AND endDate IS NULL") suspend fun closeCurrentRegistration(playerId: Long, endDate: Long)
    @Insert suspend fun insert(registration: PlayerRegistration)
}
@Dao
interface TransferDao {
    @Query("SELECT * FROM player_transfers ORDER BY transferDate DESC") fun observeAll(): Flow<List<PlayerTransfer>>
    @Query("SELECT * FROM player_transfers WHERE transferOfferId = :offerId LIMIT 1") suspend fun getByOfferId(offerId: Long): PlayerTransfer?
    @Query("SELECT COUNT(*) FROM player_transfers WHERE transferOfferId = :offerId") suspend fun countByOfferId(offerId: Long): Int
    @Insert suspend fun insert(transfer: PlayerTransfer): Long
}
@Dao
interface CompetitionDao {
    @Query("SELECT * FROM competitions ORDER BY name COLLATE NOCASE") fun observeAll(): Flow<List<Competition>>
    @Insert suspend fun insert(competition: Competition): Long
}
@Dao
interface SeasonDao {
    @Query("SELECT * FROM seasons ORDER BY id DESC") fun observeAll(): Flow<List<Season>>
    @Query("SELECT * FROM seasons WHERE id = :id LIMIT 1") suspend fun getById(id: Long): Season?
    @Query("SELECT * FROM seasons WHERE competitionId = :competitionId AND divisionId = :divisionId AND name = :name LIMIT 1") suspend fun findDivisionSeason(competitionId: Long, divisionId: Long, name: String): Season?
    @Insert suspend fun insert(season: Season): Long
}
@Dao
interface CompetitionEntryDao {
    @Query("SELECT * FROM competition_entries WHERE seasonId = :seasonId") fun observeForSeason(seasonId: Long): Flow<List<CompetitionEntry>>
    @Query("SELECT * FROM competition_entries WHERE seasonId = :seasonId") suspend fun getForSeason(seasonId: Long): List<CompetitionEntry>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(entry: CompetitionEntry)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(entries: List<CompetitionEntry>)
}
@Dao
interface MatchDao {
    @Query("SELECT * FROM matches WHERE seasonId = :seasonId ORDER BY round, kickoff") fun observeForSeason(seasonId: Long): Flow<List<Match>>
    @Query("SELECT * FROM matches WHERE seasonId = :seasonId AND status = 'FINALIZADA'") suspend fun completedForSeason(seasonId: Long): List<Match>
    @Query("SELECT * FROM matches") suspend fun getAllMatches(): List<Match>
    @Query("SELECT * FROM matches WHERE id = :matchId LIMIT 1") suspend fun getById(matchId: Long): Match?
    @Query("DELETE FROM matches WHERE id = :matchId") suspend fun deleteById(matchId: Long): Int
    @Query("SELECT * FROM matches WHERE seasonId = :seasonId AND stage = :stage") suspend fun getByStage(seasonId: Long, stage: String): List<Match>
    @Query("SELECT * FROM matches WHERE seasonId = :seasonId AND stage = 'REGULAR'") suspend fun regularForSeason(seasonId: Long): List<Match>
    @Insert suspend fun insert(match: Match): Long
    @Insert suspend fun insertAll(matches: List<Match>): List<Long>
    @Query("UPDATE matches SET kickoff = :kickoff WHERE id = :matchId") suspend fun setKickoff(matchId: Long, kickoff: Long?)
    @Query("UPDATE matches SET homeScore = :homeScore, awayScore = :awayScore, status = 'FINALIZADA' WHERE id = :matchId")
    suspend fun recordResult(matchId: Long, homeScore: Int, awayScore: Int)
}
