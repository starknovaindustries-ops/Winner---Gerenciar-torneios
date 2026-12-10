package com.starknova.winner

import androidx.test.core.app.ApplicationProvider
import com.starknova.winner.data.Competition
import com.starknova.winner.data.CompetitionEntry
import com.starknova.winner.data.CompetitionStage
import com.starknova.winner.data.Season
import com.starknova.winner.data.Team
import com.starknova.winner.data.WinnerDatabase
import com.starknova.winner.domain.stages.CompetitionStageService
import kotlin.random.Random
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
class CompetitionStageServiceTest {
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
    fun catalogSeedCreatesContinentalAndNationalCompetitionsWithStages() = runBlocking {
        val competitions = database.competitionDao().observeAll().first()
        val libertadores = competitions.first { it.name == "Conmebol Libertadores da América" }
        val stages = database.competitionStageDao().getForCompetition(libertadores.id)
        assertEquals(listOf("GROUPS", "KNOCKOUT"), stages.map { it.type })
        assertEquals(8, stages.first().groupCount)
        assertNotNull(competitions.firstOrNull { it.name == "Copa Do Brasil" })
        assertNotNull(competitions.firstOrNull { it.name == "League 1" })
        // as 9 competições originais continuam intactas
        assertEquals("SUPERCOPA", competitions.first { it.name == "Supercopa dos Campeões" }.competitionCategory)
        assertNotNull(database.competitionDao().getByCategory("SUPERCOPA"))
    }

    @Test
    fun groupsThenKnockoutRunUntilThereIsAChampion() = runBlocking {
        val competitionId = database.competitionDao().insert(Competition(name = "Copa de Teste", format = "COPA"))
        database.competitionStageDao().insertAll(
            listOf(
                CompetitionStage(competitionId = competitionId, orderIndex = 1, name = "Grupos", type = "GROUPS", groupCount = 2, teamsPerGroup = 4, advance = 2),
                CompetitionStage(competitionId = competitionId, orderIndex = 2, name = "Mata-mata", type = "KNOCKOUT")
            )
        )
        val seasonId = database.seasonDao().insert(Season(competitionId = competitionId, name = "2026"))
        repeat(8) { i ->
            val teamId = database.teamDao().insert(Team(name = "Time ${i + 1}", type = "Clube", country = "BR"))
            database.competitionEntryDao().insert(CompetitionEntry(seasonId = seasonId, teamId = teamId))
        }

        var champion: Long? = null
        repeat(10) {
            if (champion != null) return@repeat
            val result = CompetitionStageService.advance(database, seasonId, Random(7))
            if (result.finished) {
                champion = result.championId
            } else {
                val open = database.matchDao().getByStage(seasonId, "GROUP") +
                    listOf("KO_4", "KO_2").flatMap { database.matchDao().getByStage(seasonId, it) }
                open.filter { it.status == "AGENDADA" }.forEach { database.matchDao().recordResult(it.id, 2, 0) }
            }
        }
        assertNotNull(champion)
        val groupGames = database.matchDao().getByStage(seasonId, "GROUP")
        assertEquals(12, groupGames.size)
        assertTrue(groupGames.all { it.groupName == "A" || it.groupName == "B" })
        assertEquals(2, database.matchDao().getByStage(seasonId, "KO_4").size)
        assertEquals(1, database.matchDao().getByStage(seasonId, "KO_2").size)
    }

    @Test
    fun drawnTieIsDecidedOnPenaltiesAndThenFinishesTheCompetition() = runBlocking {
        val competitionId = database.competitionDao().insert(Competition(name = "Final em dois jogos", format = "COPA"))
        database.competitionStageDao().insertAll(
            listOf(CompetitionStage(competitionId = competitionId, orderIndex = 1, name = "Final", type = "KNOCKOUT", homeAway = true, singleFinal = false))
        )
        val seasonId = database.seasonDao().insert(Season(competitionId = competitionId, name = "2026"))
        repeat(2) { i ->
            val teamId = database.teamDao().insert(Team(name = "Finalista ${i + 1}", type = "Clube", country = "BR"))
            database.competitionEntryDao().insert(CompetitionEntry(seasonId = seasonId, teamId = teamId))
        }
        CompetitionStageService.advance(database, seasonId)
        val legs = database.matchDao().getByStage(seasonId, "KO_2")
        assertEquals(2, legs.size)
        legs.forEach { database.matchDao().recordResult(it.id, 1, 1) }

        val pending = CompetitionStageService.advance(database, seasonId)
        assertTrue(!pending.finished)
        assertEquals(1, CompetitionStageService.settleAllTies(database, seasonId, Random(3)))
        val last = database.matchDao().getByStage(seasonId, "KO_2").maxBy { it.leg }
        assertNotNull(last.homePenalties)
        assertTrue(last.homePenalties != last.awayPenalties)

        val done = CompetitionStageService.advance(database, seasonId)
        assertTrue(done.finished)
        assertNotNull(done.championId)
    }
}
