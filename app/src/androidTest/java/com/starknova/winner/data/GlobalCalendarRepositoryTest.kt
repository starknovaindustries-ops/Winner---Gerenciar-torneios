package com.starknova.winner.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GlobalCalendarRepositoryTest {
    private lateinit var database: WinnerDatabase
    private lateinit var repository: GlobalCalendarRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WinnerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = GlobalCalendarRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun rebuildIndexesClubAndNationalMatchesExactlyOnce() = runBlocking {
        val homeId = 1L
        val awayId = 2L
        database.teamDao().insert(Team(id = homeId, name = "Clube A", type = "CLUB"))
        database.teamDao().insert(Team(id = awayId, name = "Clube B", type = "CLUB"))
        database.matchDao().insert(
            Match(id = 10, seasonId = 4, homeTeamId = homeId, awayTeamId = awayId, kickoff = 1_000, status = "AGENDADA")
        )

        val nationalTeamId = database.nationalTeamDao().insertNationalTeam(
            NationalTeam(name = "Brasil", countryCode = "BRA", teamCategory = "MEN", confederationCode = "CONMEBOL")
        )
        val campaignId = database.nationalTeamDao().insertCampaign(
            NationalTeamCampaign(
                nationalTeamId = nationalTeamId,
                name = "Eliminatórias",
                campaignType = "QUALIFIERS",
                competitionId = 8,
                seasonId = 9,
                createdAtEpochMillis = 100
            )
        )
        database.nationalTeamDao().insertFixture(
            NationalTeamFixture(
                campaignId = campaignId,
                nationalTeamId = nationalTeamId,
                opponentName = "Argentina",
                kickoffEpochMillis = 2_000,
                isHome = true,
                fixtureType = "COMPETITIVE"
            )
        )

        assertEquals(2, repository.rebuildIndex())
        val events = database.calendarEventDao().observeAll().first()
        assertEquals(2, events.size)
        assertEquals(listOf("Clube A x Clube B", "Brasil x Argentina"), events.map { it.title })
        assertEquals(setOf("CLUB_MATCH", "INTERNATIONAL_MATCH"), events.map { it.eventType }.toSet())
        assertEquals(8L, events.first { it.eventType == "INTERNATIONAL_MATCH" }.competitionId)

        // Rebuilding the read index must not duplicate either source event.
        assertEquals(2, repository.rebuildIndex())
        assertEquals(2, database.calendarEventDao().observeAll().first().size)
        assertTrue(database.matchDao().getAllMatches().single().id == 10L)
        assertEquals(1, database.nationalTeamDao().getAllFixtures().size)
    }
}
