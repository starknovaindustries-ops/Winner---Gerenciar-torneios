package com.starknova.winner

import androidx.test.core.app.ApplicationProvider
import com.starknova.winner.data.CareerEmployment
import com.starknova.winner.data.CareerManagerProfile
import com.starknova.winner.data.CareerSave
import com.starknova.winner.data.Team
import com.starknova.winner.data.WinnerDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CareerPersistenceTest {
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
    fun createsCareerSaveManagerAndEmploymentHistory() = runBlocking {
        val teamId = database.teamDao().insert(Team(name = "Clube de Teste", type = "Clube", country = "BR"))
        val saveId = database.careerDao().createSave(
            CareerSave(name = "Minha carreira", startType = "NORMAL", currentDateMillis = 1_800_000_000_000)
        )
        database.careerDao().createManagerProfile(
            CareerManagerProfile(careerSaveId = saveId, displayName = "Treinador", role = "MANAGER")
        )
        val employmentId = database.careerDao().addEmployment(
            CareerEmployment(careerSaveId = saveId, teamId = teamId, role = "MANAGER", startedAtMillis = 1_800_000_000_000)
        )

        assertNotNull(database.careerDao().getSave(saveId))
        assertEquals("Treinador", database.careerDao().getManagerProfile(saveId)?.displayName)
        assertEquals(employmentId, database.careerDao().observeEmploymentHistory(saveId).first().single().id)
    }

    @Test
    fun closesEmploymentWithoutDeletingCareerHistory() = runBlocking {
        val teamId = database.teamDao().insert(Team(name = "Clube de Teste", type = "Clube"))
        val saveId = database.careerDao().createSave(
            CareerSave(name = "Carreira", startType = "CUSTOM", currentDateMillis = 1_800_000_000_000)
        )
        val employmentId = database.careerDao().addEmployment(
            CareerEmployment(careerSaveId = saveId, teamId = teamId, role = "FULL_CONTROL", startedAtMillis = 1_800_000_000_000)
        )

        database.careerDao().closeEmployment(employmentId, "DISMISSED", 1_800_086_400_000, "Resultados abaixo da meta")
        val history = database.careerDao().observeEmploymentHistory(saveId).first()

        assertEquals(1, history.size)
        assertEquals("DISMISSED", history.single().status)
        assertEquals("Resultados abaixo da meta", history.single().reasonForDeparture)
    }
}
