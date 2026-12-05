package com.starknova.winner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NationalTeamDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNationalTeam(team: NationalTeam): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNationality(nationality: PlayerNationality): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCampaign(campaign: NationalTeamCampaign): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCallup(callup: NationalTeamCallup): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCallupEvent(event: NationalTeamCallupEvent): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAvailability(availability: PlayerAvailability): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStaff(staff: NationalTeamStaff): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFixture(fixture: NationalTeamFixture): Long

    @Update
    suspend fun updateFixture(fixture: NationalTeamFixture): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAppearance(appearance: NationalTeamAppearance): Long

    @Query("SELECT * FROM national_teams ORDER BY name COLLATE NOCASE")
    fun observeNationalTeams(): Flow<List<NationalTeam>>

    @Query("SELECT * FROM national_teams")
    suspend fun getAllNationalTeams(): List<NationalTeam>

    @Query("SELECT * FROM national_team_campaigns")
    suspend fun getAllCampaigns(): List<NationalTeamCampaign>

    @Query("SELECT * FROM national_team_fixtures")
    suspend fun getAllFixtures(): List<NationalTeamFixture>

    @Query("SELECT * FROM national_team_fixtures WHERE id = :fixtureId LIMIT 1")
    suspend fun getFixture(fixtureId: Long): NationalTeamFixture?

    @Query("SELECT * FROM national_team_callups")
    suspend fun getAllCallups(): List<NationalTeamCallup>

    @Query("SELECT * FROM national_teams WHERE id = :teamId LIMIT 1")
    suspend fun getNationalTeam(teamId: Long): NationalTeam?

    @Query("SELECT * FROM national_team_campaigns WHERE nationalTeamId = :teamId ORDER BY createdAtEpochMillis DESC")
    fun observeCampaigns(teamId: Long): Flow<List<NationalTeamCampaign>>

    @Query("SELECT * FROM national_team_campaigns WHERE id = :campaignId LIMIT 1")
    suspend fun getCampaign(campaignId: Long): NationalTeamCampaign?

    @Query("SELECT COUNT(*) FROM national_team_callups WHERE campaignId = :campaignId")
    suspend fun countCallups(campaignId: Long): Int

    @Query("SELECT * FROM national_team_callups WHERE campaignId = :campaignId ORDER BY squadStage, id")
    fun observeCallups(campaignId: Long): Flow<List<NationalTeamCallup>>

    @Query("SELECT * FROM national_team_callups WHERE campaignId = :campaignId ORDER BY squadStage, id")
    suspend fun getCallups(campaignId: Long): List<NationalTeamCallup>

    @Query("SELECT COUNT(*) FROM national_team_callup_events WHERE callupId = :callupId")
    suspend fun countCallupEvents(callupId: Long): Int

    @Query("SELECT * FROM national_team_callups WHERE campaignId = :campaignId AND playerId = :playerId LIMIT 1")
    suspend fun getCallup(campaignId: Long, playerId: Long): NationalTeamCallup?

    @Query("SELECT * FROM player_nationalities WHERE playerId = :playerId")
    suspend fun getPlayerNationalities(playerId: Long): List<PlayerNationality>

    @Query("SELECT * FROM player_availability WHERE playerId = :playerId AND startEpochMillis <= :atEpochMillis AND (endEpochMillis IS NULL OR endEpochMillis >= :atEpochMillis)")
    suspend fun getAvailability(playerId: Long, atEpochMillis: Long): List<PlayerAvailability>

    @Query("SELECT * FROM national_team_staff WHERE nationalTeamId = :teamId AND isActive = 1 ORDER BY role")
    fun observeStaff(teamId: Long): Flow<List<NationalTeamStaff>>

    @Query("SELECT * FROM national_team_fixtures WHERE campaignId = :campaignId ORDER BY kickoffEpochMillis")
    fun observeFixtures(campaignId: Long): Flow<List<NationalTeamFixture>>

    @Query("SELECT * FROM national_team_appearances WHERE playerId = :playerId ORDER BY id DESC")
    fun observePlayerAppearances(playerId: Long): Flow<List<NationalTeamAppearance>>

    @Query("UPDATE national_team_campaigns SET status = :status WHERE id = :campaignId")
    suspend fun updateCampaignStatus(campaignId: Long, status: String): Int

    @Query("UPDATE national_team_callups SET status = :status, decisionAtEpochMillis = :decisionAt WHERE id = :callupId")
    suspend fun updateCallupStatus(callupId: Long, status: String, decisionAt: Long): Int

    @Query("UPDATE national_team_callups SET squadStage = :stage WHERE id = :callupId")
    suspend fun updateCallupStage(callupId: Long, stage: String): Int

    @Query("UPDATE national_team_callups SET status = 'REPLACED', decisionAtEpochMillis = :atEpochMillis, replacedByCallupId = :replacementCallupId, squadStage = 'REPLACED' WHERE id = :callupId")
    suspend fun markCallupReplaced(callupId: Long, replacementCallupId: Long, atEpochMillis: Long): Int

    @Query("SELECT COUNT(*) FROM national_team_callups WHERE campaignId = :campaignId AND squadStage = 'FINAL'")
    suspend fun countFinalSquad(campaignId: Long): Int
}
