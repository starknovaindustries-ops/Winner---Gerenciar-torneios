package com.starknova.winner.domain.transfer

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

@RunWith(AndroidJUnit4::class)
class TransferMarketRepositoryTest {
    private lateinit var database: WinnerDatabase
    private lateinit var repository: TransferMarketRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WinnerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TransferMarketRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun prepareOffer(): Long {
        database.teamDao().insert(Team(id = 10, name = "Origem", type = "CLUBE"))
        database.teamDao().insert(Team(id = 20, name = "Destino", type = "CLUBE"))
        database.playerDao().insert(Player(id = 100, name = "Jogador Teste", nationality = "BRA"))
        database.registrationDao().insert(PlayerRegistration(playerId = 100, teamId = 10, startDate = 100))
        val offerId = repository.createOffer(
            TransferOffer(
                playerId = 100,
                fromTeamId = 10,
                toTeamId = 20,
                transferType = "PERMANENT",
                feeAmountMinor = 1_000_000,
                currencyCode = "EUR",
                createdAt = 200,
                updatedAt = 200
            ),
            TransferOfferRevision(
                offerId = 0,
                revisionNumber = 1,
                actorTeamId = 20,
                feeAmountMinor = 1_000_000,
                currencyCode = "EUR",
                status = "SUBMITTED",
                createdAt = 200
            )
        )
        database.transferMarketDao().updateOfferStatus(offerId, "PENDING_REGISTRATION", 300)
        return offerId
    }

    private fun validContract() = PlayerContract(
        playerId = 100,
        teamId = 20,
        startDate = 300,
        endDate = 900_000,
        salaryAmountMinor = 250_000,
        currencyCode = "EUR",
        salaryPeriod = "MONTHLY",
        createdAt = 0
    )

    @Test
    fun successfulCompletionAndRetryDoNotDuplicateTransfer() = runBlocking {
        val offerId = prepareOffer()
        val firstId = repository.completeTransfer(offerId, 400, contract = validContract())
        val retryId = repository.completeTransfer(offerId, 500, contract = validContract())

        assertEquals(firstId, retryId)
        assertEquals(1, database.transferDao().countByOfferId(offerId))
        assertEquals(1, database.transferMarketDao().countContracts(100))
        assertEquals(1, database.registrationDao().countCurrentForPlayer(100))
        assertEquals(20L, database.registrationDao().currentForPlayer(100)?.teamId)
        assertEquals("COMPLETED", database.transferMarketDao().getOffer(offerId)?.status)
    }

    @Test
    fun lateDatabaseFailureRollsBackContractRegistrationAndOfferStatus() = runBlocking {
        val offerId = prepareOffer()
        // A duplicate unique transferOfferId forces failure after earlier writes have occurred.
        database.transferDao().insert(
            PlayerTransfer(
                playerId = 100,
                fromTeamId = 10,
                toTeamId = 20,
                transferType = "PERMANENT",
                transferDate = 350,
                transferOfferId = offerId
            )
        )

        try {
            repository.completeTransfer(offerId, 400, contract = validContract())
            fail("The duplicate history row should abort completion.")
        } catch (_: Exception) {
            // Expected database constraint violation; Room must roll back the transaction.
        }

        assertEquals("PENDING_REGISTRATION", database.transferMarketDao().getOffer(offerId)?.status)
        assertEquals(0, database.transferMarketDao().countContracts(100))
        assertEquals(1, database.registrationDao().countCurrentForPlayer(100))
        assertEquals(10L, database.registrationDao().currentForPlayer(100)?.teamId)
        assertEquals(1, database.transferDao().countByOfferId(offerId))
    }

    @Test
    fun counterOfferIsStoredAsNextRevisionAndChangesOfferState() = runBlocking {
        val offerId = prepareOffer()
        database.transferMarketDao().updateOfferStatus(offerId, "SUBMITTED", 350)
        repository.addCounterOffer(
            TransferOfferRevision(
                offerId = offerId,
                revisionNumber = 2,
                actorTeamId = 10,
                feeAmountMinor = 1_250_000,
                currencyCode = "EUR",
                status = "COUNTER_OFFERED",
                message = "Contraproposta",
                createdAt = 400
            )
        )

        assertEquals(2, database.transferMarketDao().latestRevisionNumber(offerId))
        assertEquals("COUNTER_OFFERED", database.transferMarketDao().getOffer(offerId)?.status)
    }
}
