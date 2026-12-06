package com.starknova.winner.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.starknova.winner.domain.transfer.TransferMarketRepository
import com.starknova.winner.domain.selection.NationalTeamManagementRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FootballInternationalLifecycleIntegrationTest {
    private lateinit var database: WinnerDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WinnerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun transferCallupInternationalMatchConflictResultAndCareerStatsWorkTogether() = runBlocking {
        // 1. Two clubs and a player initially registered at the selling club.
        database.teamDao().insert(Team(id = 10, name = "Clube Origem", type = "CLUB"))
        database.teamDao().insert(Team(id = 20, name = "Clube Destino", type = "CLUB"))
        database.playerDao().insert(Player(id = 100, name = "Jogador Integrado", nationality = "BRA"))
        database.registrationDao().insert(
            PlayerRegistration(playerId = 100, teamId = 10, startDate = 100)
        )

        // 2. Complete a permanent transfer using the real transactional market repository.
        val transferRepository = TransferMarketRepository(database)
        val offerId = transferRepository.createOffer(
            TransferOffer(
                playerId = 100,
                fromTeamId = 10,
                toTeamId = 20,
                transferType = "PERMANENT",
                feeAmountMinor = 2_500_000,
                currencyCode = "EUR",
                createdAt = 200,
                updatedAt = 200
            ),
            TransferOfferRevision(
                offerId = 0,
                revisionNumber = 1,
                actorTeamId = 20,
                feeAmountMinor = 2_500_000,
                currencyCode = "EUR",
                status = "SUBMITTED",
                createdAt = 200
            )
        )
        database.transferMarketDao().updateOfferStatus(offerId, "PENDING_REGISTRATION", 300)
        transferRepository.completeTransfer(
            offerId = offerId,
            completedAt = 400,
            contract = PlayerContract(
                playerId = 100,
                teamId = 20,
                startDate = 400,
                endDate = 900_000,
                salaryAmountMinor = 300_000,
                currencyCode = "EUR",
                salaryPeriod = "MONTHLY",
                createdAt = 0
            )
        )
        assertEquals(20L, database.registrationDao().currentForPlayer(100)?.teamId)

        // 3. Register two national teams and create a competition with generated fixtures.
        val brazilId = database.nationalTeamDao().insertNationalTeam(
            NationalTeam(name = "Brasil", countryCode = "BRA", confederationCode = "CONMEBOL")
        )
        val argentinaId = database.nationalTeamDao().insertNationalTeam(
            NationalTeam(name = "Argentina", countryCode = "ARG", confederationCode = "CONMEBOL")
        )
        val competitionRepository = InternationalCompetitionRepository(database)
        val competitionId = competitionRepository.createCompetition(
            InternationalCompetition(
                name = "Copa Integração",
                confederationCode = "CONMEBOL",
                competitionType = "TOURNAMENT",
                seasonLabel = "2027",
                doubleRoundGroupStage = true
            ),
            mapOf("A" to listOf(brazilId, argentinaId))
        )
        assertEquals(2, competitionRepository.generateGroupStage(competitionId))
        val generatedMatch = database.internationalCompetitionDao().getMatches(competitionId).first()
        assertEquals(
            1,
            database.internationalCompetitionDao().recordResult(
                generatedMatch.id, 2, 1, null, null
            )
        )

        // 4. Link a national-team campaign to the competition and call up the transferred player.
        val nationalManagement = NationalTeamManagementRepository(database)
        val campaignId = nationalManagement.createCampaign(
            NationalTeamCampaign(
                nationalTeamId = brazilId,
                name = "Copa Integração 2027",
                campaignType = "TOURNAMENT",
                competitionId = competitionId,
                createdAtEpochMillis = 500
            )
        )
        database.nationalTeamDao().insertCallup(
            NationalTeamCallup(
                campaignId = campaignId,
                playerId = 100,
                status = "SHORTLISTED",
                squadStage = "LONG_LIST",
                calledAtEpochMillis = 600
            )
        )
        nationalManagement.transitionCallup(campaignId, 100, "PRE_SELECTED", "Pré-selecionado", 610)
        nationalManagement.transitionCallup(campaignId, 100, "CALLED_UP", "Convocação oficial", 620)
        nationalManagement.transitionCallup(campaignId, 100, "ACCEPTED", "Convocação aceita", 630)

        // 5. Save both fixtures through calendar-aware repositories at overlapping times.
        val nationalFixtureRepository = NationalTeamFixtureRepository(database)
        val nationalFixtureId = nationalFixtureRepository.createFixture(
            NationalTeamFixture(
                campaignId = campaignId,
                nationalTeamId = brazilId,
                opponentName = "Argentina",
                kickoffEpochMillis = 10_000,
                isHome = true,
                fixtureType = "COMPETITIVE"
            )
        )
        val footballRepository = FootballRepository(database)
        val clubMatchId = footballRepository.createMatch(
            Match(
                seasonId = 1,
                homeTeamId = 20,
                awayTeamId = 10,
                kickoff = 10_500,
                round = 1
            )
        )

        // 6. The conflict engine derives player membership from active registration + callup.
        val conflicts = CalendarConflictRepository(database).findConflicts()
        assertEquals(1, conflicts.size)
        assertEquals(setOf(100L), conflicts.single().playerIds)
        assertEquals(20L, database.registrationDao().currentForPlayer(100)?.teamId)

        // 7. Record the national fixture result and the player's actual appearance.
        assertTrue(nationalFixtureRepository.recordResult(nationalFixtureId, 2, 1))
        database.nationalTeamDao().insertAppearance(
            NationalTeamAppearance(
                fixtureId = nationalFixtureId,
                playerId = 100,
                started = true,
                minutesPlayed = 90,
                goals = 2,
                assists = 1,
                yellowCards = 1,
                rating = 8.5
            )
        )
        val career = InternationalCareerStatsRepository(database)
            .observeCareerByNationalTeam(100).first().single()
        assertEquals(brazilId, career.nationalTeamId)
        assertEquals(1L, career.appearances)
        assertEquals(1L, career.starts)
        assertEquals(90L, career.minutesPlayed)
        assertEquals(2L, career.goals)
        assertEquals(1L, career.assists)

        // 8. The club result updates the source and index; rescheduling removes the collision.
        assertTrue(footballRepository.recordMatchResult(clubMatchId, 1, 0))
        val clubEvent = database.calendarEventDao().getAll().single { it.sourceType == GlobalCalendarRepository.SOURCE_CLUB_MATCH && it.sourceId == clubMatchId }
        assertEquals("FINALIZADA", clubEvent.status)
        assertTrue(footballRepository.rescheduleMatch(clubMatchId, 50_000_000))
        assertFalse(CalendarConflictRepository(database).findConflicts().isNotEmpty())
        assertEquals(1, database.transferDao().countByOfferId(offerId))
    }
}
