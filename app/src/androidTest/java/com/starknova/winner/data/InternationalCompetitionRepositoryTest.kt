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
        val competitionId = repository.createCompetition(
            InternationalCompetition(
                name = "Copa de Teste", confederationCode = "CONMEBOL",
                competitionType = "TOURNAMENT", seasonLabel = "2027",
                doubleRoundGroupStage = true
            ),
            mapOf("A" to listOf(1L, 2L, 3L, 4L), "B" to listOf(5L, 6L, 7L, 8L))
        )
        assertEquals(24, repository.generateGroupStage(competitionId))
        assertEquals(24, repository.generateGroupStage(competitionId))
        assertEquals(24, repository.observeMatches(competitionId).first().size)
        assertEquals(8, database.internationalCompetitionDao().getEntries(competitionId).size)
    }
}
