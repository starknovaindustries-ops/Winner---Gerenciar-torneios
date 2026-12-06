package com.starknova.winner.data

import com.starknova.winner.domain.CalendarConflictService

/** Builds participant maps from canonical club registrations and national-team callups. */
class CalendarConflictRepository(private val database: WinnerDatabase) {
    suspend fun findConflicts(): List<CalendarConflictService.Conflict> {
        val events = database.calendarEventDao().getAll()
        val currentRegistrations = database.registrationDao().getAllCurrent()
        val playersByClub = currentRegistrations
            .groupBy { it.teamId }
            .mapValues { (_, rows) -> rows.map { it.playerId }.toSet() }

        val campaignsById = database.nationalTeamDao().getAllCampaigns().associateBy { it.id }
        val playersByNationalTeam = database.nationalTeamDao().getAllCallups()
            .asSequence()
            .filter { it.status in ACTIVE_CALLUP_STATUSES }
            .mapNotNull { callup ->
                val nationalTeamId = campaignsById[callup.campaignId]?.nationalTeamId ?: return@mapNotNull null
                nationalTeamId to callup.playerId
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, playerIds) -> playerIds.toSet() }

        return CalendarConflictService.findConflicts(
            events = events,
            playersByClubId = playersByClub,
            playersByNationalTeamId = playersByNationalTeam
        )
    }

    private companion object {
        val ACTIVE_CALLUP_STATUSES = setOf("CALLED_UP", "ACCEPTED")
    }
}
