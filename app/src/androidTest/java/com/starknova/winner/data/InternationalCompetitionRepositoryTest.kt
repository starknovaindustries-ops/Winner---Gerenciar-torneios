package com.starknova.winner.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InternationalCompetitionRepositoryTest {
    private lateinit var database: WinnerDatabase
    private lateinit var repository: InternationalCompetitionRepository

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WinnerDatabase::class.java)
            .allowMainThreadQueries().build()
        repository = InternationalCompetitionRepository(database)
    }

    @After fun tearDown() { database.close() }

    @Test fun createsGroupsAndPersistsDoubleRoundFixturesWithoutDuplicating() = runBlocking {
        val teamIds = (1..8).map { index ->
            database.nationalTeamDao().insertNationalTeam(
                NationalTeam(name = "Seleção " + index, countryCode = "T" + index, confederationCode = "TEST")
            )
        }
        val competitionId = repository.createCompetition(
            InternationalCompetition(
                name = "Copa de Teste", confederationCode = "CONMEBOL",
                competitionType = "TOURNAMENT", seasonLabel = "2027",
                doubleRoundGroupStage = true
            ),
            mapOf("A" to teamIds.take(4), "B" to teamIds.drop(4))
        )
        assertEquals(24, repository.generateGroupStage(competitionId))
        assertEquals(24, repository.generateGroupStage(competitionId))
        assertEquals(24, repository.observeMatches(competitionId).first().size)
        assertEquals(8, database.internationalCompetitionDao().getEntries(competitionId).size)
    }
    @Test fun careerStatsCountAppearancesButNotCallups() = runBlocking {
        val playerId = database.playerDao().insert(Player(name = "Atleta Teste"))
        val teamId = database.nationalTeamDao().insertNationalTeam(
            NationalTeam(name = "Brasil", countryCode = "BRA", confederationCode = "CONMEBOL")
        )
        val campaignId = database.nationalTeamDao().insertCampaign(
            NationalTeamCampaign(
                nationalTeamId = teamId, name = "Eliminatórias", campaignType = "QUALIFIERS",
                createdAtEpochMillis = 1
            )
        )
        val fixtureId = database.nationalTeamDao().insertFixture(
            NationalTeamFixture(
                campaignId = campaignId, nationalTeamId = teamId, opponentName = "Argentina",
                kickoffEpochMillis = 10, isHome = true, fixtureType = "COMPETITIVE"
            )
        )
        database.nationalTeamDao().insertCallup(
            NationalTeamCallup(campaignId = campaignId, playerId = playerId, calledAtEpochMillis = 1)
        )
        database.nationalTeamDao().insertAppearance(
            NationalTeamAppearance(
                fixtureId = fixtureId, playerId = playerId, started = true,
                minutesPlayed = 90, goals = 2, assists = 1, yellowCards = 1
            )
        )

        val stats = InternationalCareerStatsRepository(database)
            .observeCareerByNationalTeam(playerId).first().single()
        assertEquals(teamId, stats.nationalTeamId)
        assertEquals(1L, stats.appearances)
        assertEquals(1L, stats.starts)
        assertEquals(90L, stats.minutesPlayed)
        assertEquals(2L, stats.goals)
        assertEquals(1L, stats.assists)
    }

}
