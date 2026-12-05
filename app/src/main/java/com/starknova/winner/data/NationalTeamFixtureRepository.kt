package com.starknova.winner.data

import androidx.room.withTransaction

/** Source-of-truth write boundary for national-team fixtures and calendar synchronization. */
class NationalTeamFixtureRepository(private val database: WinnerDatabase) {
    private val calendarRepository = GlobalCalendarRepository(database)

    suspend fun createFixture(fixture: NationalTeamFixture): Long = database.withTransaction {
        val id = database.nationalTeamDao().insertFixture(fixture)
        calendarRepository.onNationalFixtureSaved(fixture.copy(id = id))
        id
    }

    suspend fun updateFixture(fixture: NationalTeamFixture): Boolean = database.withTransaction {
        val updated = database.nationalTeamDao().updateFixture(fixture)
        if (updated == 0) return@withTransaction false
        calendarRepository.onNationalFixtureSaved(fixture)
        true
    }

    suspend fun deleteFixture(fixtureId: Long): Boolean = database.withTransaction {
        val fixture = database.nationalTeamDao().getFixture(fixtureId) ?: return@withTransaction false
        database.nationalTeamDao().updateFixture(fixture.copy(status = "CANCELLED"))
        calendarRepository.onNationalFixtureSaved(fixture.copy(status = "CANCELLED"))
        true
    }

    suspend fun recordResult(
        fixtureId: Long,
        goalsFor: Int,
        goalsAgainst: Int
    ): Boolean = database.withTransaction {
        require(goalsFor >= 0 && goalsAgainst >= 0)
        val fixture = database.nationalTeamDao().getFixture(fixtureId) ?: return@withTransaction false
        val updated = fixture.copy(
            goalsFor = goalsFor,
            goalsAgainst = goalsAgainst,
            status = "FINISHED"
        )
        check(database.nationalTeamDao().updateFixture(updated) == 1)
        calendarRepository.onNationalFixtureSaved(updated)
        true
    }
}
