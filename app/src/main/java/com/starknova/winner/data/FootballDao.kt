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
}
@Dao
interface PlayerDao {
    @Query("SELECT * FROM players ORDER BY name COLLATE NOCASE") fun observeAll(): Flow<List<Player>>
    @Insert suspend fun insert(player: Player): Long
}
@Dao
interface RegistrationDao {
    @Query("SELECT * FROM player_registrations WHERE playerId = :playerId ORDER BY startDate DESC") fun observeHistory(playerId: Long): Flow<List<PlayerRegistration>>
    @Query("UPDATE player_registrations SET endDate = :endDate WHERE playerId = :playerId AND endDate IS NULL") suspend fun closeCurrentRegistration(playerId: Long, endDate: Long)
    @Insert suspend fun insert(registration: PlayerRegistration)
}
@Dao
interface TransferDao {
    @Query("SELECT * FROM player_transfers ORDER BY transferDate DESC") fun observeAll(): Flow<List<PlayerTransfer>>
    @Insert suspend fun insert(transfer: PlayerTransfer)
}
@Dao
interface CompetitionDao {
    @Query("SELECT * FROM competitions ORDER BY name COLLATE NOCASE") fun observeAll(): Flow<List<Competition>>
    @Insert suspend fun insert(competition: Competition): Long
}
@Dao
interface SeasonDao {
    @Query("SELECT * FROM seasons ORDER BY id DESC") fun observeAll(): Flow<List<Season>>
    @Insert suspend fun insert(season: Season): Long
}
@Dao
interface CompetitionEntryDao {
    @Query("SELECT * FROM competition_entries WHERE seasonId = :seasonId") fun observeForSeason(seasonId: Long): Flow<List<CompetitionEntry>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(entry: CompetitionEntry)
}
@Dao
interface MatchDao {
    @Query("SELECT * FROM matches WHERE seasonId = :seasonId ORDER BY round, kickoff") fun observeForSeason(seasonId: Long): Flow<List<Match>>
    @Query("SELECT * FROM matches WHERE seasonId = :seasonId AND status = 'FINALIZADA'") suspend fun completedForSeason(seasonId: Long): List<Match>
    @Insert suspend fun insert(match: Match): Long
    @Query("UPDATE matches SET homeScore = :homeScore, awayScore = :awayScore, status = 'FINALIZADA' WHERE id = :matchId")
    suspend fun recordResult(matchId: Long, homeScore: Int, awayScore: Int)
}
