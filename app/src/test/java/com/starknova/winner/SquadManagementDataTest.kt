package com.starknova.winner

import androidx.test.core.app.ApplicationProvider
import com.starknova.winner.data.Player
import com.starknova.winner.data.SquadAssignment
import com.starknova.winner.data.Team
import com.starknova.winner.data.TeamTactic
import com.starknova.winner.data.WinnerDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SquadManagementDataTest {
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
    fun savesFormationAndStartingAndBenchAssignments() = runBlocking {
        val teamId = database.teamDao().insert(Team(name = "WINNER FC", type = "Clube", country = "BR"))
        val starterId = database.playerDao().insert(Player(name = "Atacante", position = "ATA", overall = 84))
        val reserveId = database.playerDao().insert(Player(name = "Goleiro", position = "GOL", overall = 78))

        database.teamTacticDao().save(TeamTactic(teamId = teamId, formation = "4-2-3-1", tacticalStyle = "OFENSIVO"))
        database.squadDao().saveAssignment(SquadAssignment(teamId = teamId, playerId = starterId, slotIndex = 9, role = "TITULAR", position = "ATA"))
        database.squadDao().saveAssignment(SquadAssignment(teamId = teamId, playerId = reserveId, slotIndex = 11, role = "RESERVA", position = "GOL"))

        assertEquals("4-2-3-1", database.teamTacticDao().getForTeam(teamId)?.formation)
        assertEquals("OFENSIVO", database.teamTacticDao().getForTeam(teamId)?.tacticalStyle)
        val saved = database.squadDao().observeForTeam(teamId).first()
        assertEquals(2, saved.size)
        assertEquals("TITULAR", saved.first { it.playerId == starterId }.role)
        assertEquals("RESERVA", saved.first { it.playerId == reserveId }.role)
    }

    @Test
    fun clearingSlotDoesNotRemoveOtherSquadPlayers() = runBlocking {
        val teamId = database.teamDao().insert(Team(name = "WINNER FC", type = "Clube"))
        val first = database.playerDao().insert(Player(name = "Jogador 1"))
        val second = database.playerDao().insert(Player(name = "Jogador 2"))
        database.squadDao().saveAssignment(SquadAssignment(teamId = teamId, playerId = first, slotIndex = 0, role = "TITULAR", position = "GOL"))
        database.squadDao().saveAssignment(SquadAssignment(teamId = teamId, playerId = second, slotIndex = 11, role = "RESERVA", position = "GOL"))

        database.squadDao().clearSlot(teamId, 0)
        val saved = database.squadDao().observeForTeam(teamId).first()
        assertEquals(1, saved.size)
        assertEquals(second, saved.single().playerId)
    }
}
