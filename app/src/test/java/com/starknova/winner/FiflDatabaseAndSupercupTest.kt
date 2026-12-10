package com.starknova.winner

import androidx.test.core.app.ApplicationProvider
import com.starknova.winner.data.CompetitionEntry
import com.starknova.winner.data.Season
import com.starknova.winner.data.Team
import com.starknova.winner.data.WinnerDatabase
import com.starknova.winner.domain.SupercupQualificationService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FiflDatabaseAndSupercupTest {
    private lateinit var database: WinnerDatabase

    @Before
    fun setUp() {
        database = WinnerDatabase.createInMemoryForTests(ApplicationProvider.getApplicationContext())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun freshDatabaseSeedsAffiliationTreeAndNineCompetitions() = runBlocking {
        val federations = database.federationDao().observeAll().first()
        val byCode = federations.filter { it.code != null }.associateBy { it.code }

        assertTrue(byCode.keys.containsAll(listOf("FIFL", "FFSA", "FFB", "FFN", "FFS")))
        assertEquals("FIFL", byCode["FIFL"]?.code)
        assertEquals(byCode["FIFL"]?.id, byCode["FFSA"]?.parentFederationId)
        assertEquals(byCode["FFSA"]?.id, byCode["FFB"]?.parentFederationId)
        assertEquals(byCode["FFB"]?.id, byCode["FFN"]?.parentFederationId)
        assertEquals(byCode["FFB"]?.id, byCode["FFS"]?.parentFederationId)

        val allCompetitions = database.competitionDao().observeAll().first()
        val originalNames = setOf(
            "Supercopa dos Campeões", "Liga Nordeste", "Copa do Nordeste", "Liga Norte", "Copa Norte",
            "Liga Sudeste", "Copa Sudeste", "Liga Sul", "Copa Sul"
        )
        val competitions = allCompetitions.filter { it.name in originalNames }
        assertEquals(9, competitions.size)
        assertTrue(allCompetitions.size > 9)
        assertEquals("FFB", federations.first { it.id == competitions.first { c -> c.competitionCategory == "SUPERCOPA" }.federationId }.code)
        assertEquals(4, competitions.count { it.competitionCategory == "LIGA" })
        assertEquals(4, competitions.count { it.competitionCategory == "COPA" })
        assertNotNull(database.competitionDao().getByCategory("SUPERCOPA"))
    }

    @Test
    fun leagueAndCupChampionsFillTheTwoSupercupSlots() = runBlocking {
        val competitions = database.competitionDao().observeAll().first()
        val league = competitions.first { it.competitionCategory == "LIGA" }
        val cup = competitions.first { it.competitionCategory == "COPA" }
        val supercup = database.competitionDao().getByCategory("SUPERCOPA")!!

        val leagueSeason = database.seasonDao().insert(Season(competitionId = league.id, name = "2026"))
        val cupSeason = database.seasonDao().insert(Season(competitionId = cup.id, name = "2026"))
        val leagueChampion = database.teamDao().insert(Team(name = "Campeão da Liga", type = "Clube", country = "BR"))
        val cupChampion = database.teamDao().insert(Team(name = "Campeão da Copa", type = "Clube", country = "BR"))
        database.competitionEntryDao().insert(CompetitionEntry(seasonId = leagueSeason, teamId = leagueChampion))
        database.competitionEntryDao().insert(CompetitionEntry(seasonId = cupSeason, teamId = cupChampion))

        val service = SupercupQualificationService(database)
        assertEquals("LIGAS", service.registerChampion(league.id, leagueSeason, leagueChampion))
        assertEquals("COPAS", service.registerChampion(cup.id, cupSeason, cupChampion))

        val slots = database.supercupQualificationDao().getAll()
        assertEquals(2, slots.size)
        assertTrue(slots.any { it.slotType == "LIGAS" && it.teamId == leagueChampion && it.supercupCompetitionId == supercup.id })
        assertTrue(slots.any { it.slotType == "COPAS" && it.teamId == cupChampion && it.supercupCompetitionId == supercup.id })
    }
}
