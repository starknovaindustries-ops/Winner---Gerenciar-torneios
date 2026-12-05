package com.starknova.winner.domain.selection

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.starknova.winner.data.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class NationalTeamManagementRepositoryTest {
    private lateinit var database: WinnerDatabase
    private lateinit var repository: NationalTeamManagementRepository

    private fun millis(date: String) =
        LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WinnerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = NationalTeamManagementRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun shortlistUsesStoredEligibilityAndAvailabilityAndFinalizesWithAuditTrail() = runBlocking {
        val dao = database.nationalTeamDao()
        val teamId = dao.insertNationalTeam(
            NationalTeam(name = "Brasil", countryCode = "BRA", teamCategory = "MEN", confederationCode = "CONMEBOL")
        )
        val campaignId = repository.createCampaign(
            NationalTeamCampaign(
                nationalTeamId = teamId,
                name = "Eliminatórias 2026",
                campaignType = "QUALIFIERS",
                rosterLimit = 3,
                goalkeeperLimit = 1,
                createdAtEpochMillis = 1_000
            )
        )

        val keeperId = database.playerDao().insert(
            Player(name = "Goleiro", position = "GK", nationality = "BRA", overall = 88, birthDateEpochMillis = millis("2000-01-01"), gender = "M")
        )
        val defenderId = database.playerDao().insert(
            Player(name = "Defensor", position = "DEF", nationality = "BRA", overall = 86, birthDateEpochMillis = millis("2000-01-01"), gender = "M")
        )
        val injuredId = database.playerDao().insert(
            Player(name = "Atacante lesionado", position = "FWD", nationality = "BRA", overall = 95, birthDateEpochMillis = millis("2000-01-01"), gender = "M")
        )

        listOf(keeperId, defenderId, injuredId).forEach { playerId ->
            dao.insertNationality(
                PlayerNationality(
                    playerId = playerId,
                    countryCode = "BRA",
                    eligibilityStatus = "CONFIRMED",
                    eligibilityBasis = "BIRTHPLACE",
                    sportingSwitchStatus = "NOT_REQUIRED"
                )
            )
        }
        dao.insertAvailability(
            PlayerAvailability(
                playerId = injuredId,
                availabilityType = "INJURED",
                startEpochMillis = 2_000,
                endEpochMillis = 9_000,
                note = "Lesão muscular"
            )
        )

        val recommendation = repository.generateShortlist(
            campaignId = campaignId,
            playerIds = listOf(keeperId, defenderId, injuredId),
            rules = NationalTeamSelectionRules(
                countryCode = "BRA",
                referenceDateEpochMillis = 3_000,
                rosterLimit = 3,
                goalkeeperLimit = 1,
                requiredGender = "M"
            ),
            createdAtEpochMillis = 3_000
        )

        assertEquals(setOf(keeperId, defenderId), recommendation.selectedPlayerIds.toSet())
        assertEquals("UNAVAILABLE", recommendation.excludedReasons[injuredId])
        assertEquals("SHORTLIST", dao.getCampaign(campaignId)?.status)

        repository.confirmFinalSquad(campaignId, recommendation.selectedPlayerIds, 4_000)

        val callups = dao.getCallups(campaignId)
        assertEquals(2, callups.size)
        assertTrue(callups.all { it.status == "CALLED_UP" && it.squadStage == "FINAL" })
        assertEquals("FINAL_SQUAD", dao.getCampaign(campaignId)?.status)
        assertTrue(callups.all { dao.countCallupEvents(it.id) >= 3 })
        assertEquals(2, dao.countFinalSquad(campaignId))
    }
    @Test
    fun injuredStarterCanBeReplacedByEligibleReserveWithFullAuditTrail() = runBlocking {
        val dao = database.nationalTeamDao()
        val teamId = dao.insertNationalTeam(
            NationalTeam(name = "Brasil", countryCode = "BRA", teamCategory = "MEN", confederationCode = "CONMEBOL")
        )
        val campaignId = repository.createCampaign(
            NationalTeamCampaign(
                nationalTeamId = teamId,
                name = "Copa",
                campaignType = "TOURNAMENT",
                rosterLimit = 2,
                goalkeeperLimit = 1,
                createdAtEpochMillis = 1_000
            )
        )
        val keeper = database.playerDao().insert(Player(name = "GK", position = "GK", nationality = "BRA", overall = 90, gender = "M"))
        val starter = database.playerDao().insert(Player(name = "DEF titular", position = "DEF", nationality = "BRA", overall = 88, gender = "M"))
        val reserve = database.playerDao().insert(Player(name = "DEF reserva", position = "DEF", nationality = "BRA", overall = 87, gender = "M"))
        listOf(keeper, starter, reserve).forEach { id ->
            dao.insertNationality(PlayerNationality(
                playerId = id,
                countryCode = "BRA",
                eligibilityStatus = "CONFIRMED",
                eligibilityBasis = "BIRTHPLACE",
                sportingSwitchStatus = "NOT_REQUIRED"
            ))
        }
        val recommendation = repository.generateShortlist(
            campaignId,
            listOf(keeper, starter, reserve),
            NationalTeamSelectionRules(
                countryCode = "BRA",
                referenceDateEpochMillis = 3_000,
                rosterLimit = 2,
                goalkeeperLimit = 1,
                reserveLimit = 1,
                requiredGender = "M"
            ),
            3_000
        )
        assertEquals(listOf(reserve), recommendation.reservePlayerIds)
        repository.confirmFinalSquad(campaignId, recommendation.selectedPlayerIds, 4_000)
        repository.transitionCallup(campaignId, starter, "INJURED", "Lesão", 5_000)
        repository.replaceFinalCallup(campaignId, starter, reserve, "Substituição por lesão", 6_000)

        val outgoing = requireNotNull(dao.getCallup(campaignId, starter))
        val incoming = requireNotNull(dao.getCallup(campaignId, reserve))
        assertEquals("REPLACED", outgoing.status)
        assertEquals(incoming.id, outgoing.replacedByCallupId)
        assertEquals("CALLED_UP", incoming.status)
        assertEquals("FINAL", incoming.squadStage)
        assertEquals(2, dao.countFinalSquad(campaignId))
    }

}
