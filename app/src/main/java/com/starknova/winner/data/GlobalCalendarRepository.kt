package com.starknova.winner.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

/**
 * Rebuilds the calendar read index from authoritative match tables.
 * It never writes scores or match state back to the source tables.
 */
class GlobalCalendarRepository(
    private val database: WinnerDatabase
) {
    fun observeAll(): Flow<List<CalendarEvent>> = database.calendarEventDao().observeAll()

    fun observeRange(fromEpochMillis: Long, untilEpochMillis: Long): Flow<List<CalendarEvent>> =
        database.calendarEventDao().observeRange(fromEpochMillis, untilEpochMillis)

    /**
     * Call from the source write flow after creating, editing, rescheduling or
     * changing the status of a club match. Repeated calls are idempotent.
     */
    suspend fun onClubMatchSaved(match: Match): Unit = database.withTransaction {
        val kickoff = match.kickoff
        if (kickoff == null) {
            database.calendarEventDao().deleteBySource(SOURCE_CLUB_MATCH, match.id)
            return@withTransaction
        }
        val home = database.teamDao().getById(match.homeTeamId)?.name ?: "Clube " + match.homeTeamId
        val away = database.teamDao().getById(match.awayTeamId)?.name ?: "Clube " + match.awayTeamId
        database.calendarEventDao().upsert(CalendarEvent(
            sourceType = SOURCE_CLUB_MATCH, sourceId = match.id, eventType = EVENT_CLUB_MATCH,
            title = "$" + "{home} x $" + "{away}", startEpochMillis = kickoff, status = match.status,
            seasonId = match.seasonId, clubHomeTeamId = match.homeTeamId, clubAwayTeamId = match.awayTeamId
        ))
    }

    /** Keeps national-team fixture changes synchronized with the same source key. */
    suspend fun onNationalFixtureSaved(fixture: NationalTeamFixture): Unit = database.withTransaction {
        val nationalTeam = database.nationalTeamDao().getNationalTeam(fixture.nationalTeamId)
        val campaign = database.nationalTeamDao().getCampaign(fixture.campaignId)
        val nationalName = nationalTeam?.name ?: "Seleção " + fixture.nationalTeamId
        val home = if (fixture.isHome) nationalName else fixture.opponentName
        val away = if (fixture.isHome) fixture.opponentName else nationalName
        database.calendarEventDao().upsert(CalendarEvent(
            sourceType = SOURCE_NATIONAL_FIXTURE, sourceId = fixture.id, eventType = EVENT_INTERNATIONAL_MATCH,
            title = "$" + "{home} x $" + "{away}", startEpochMillis = fixture.kickoffEpochMillis,
            venue = fixture.venue, status = fixture.status, competitionId = campaign?.competitionId,
            seasonId = campaign?.seasonId, campaignId = fixture.campaignId, nationalTeamId = fixture.nationalTeamId
        ))
    }

    suspend fun onSourceRemoved(sourceType: String, sourceId: Long) = database.withTransaction {
        require(sourceType == SOURCE_CLUB_MATCH || sourceType == SOURCE_NATIONAL_FIXTURE) {
            "Tipo de origem do calendário inválido."
        }
        database.calendarEventDao().deleteBySource(sourceType, sourceId)
    }
    suspend fun rebuildIndex(): Int = database.withTransaction {
        val teamsById = database.teamDao().getAllTeams().associateBy { it.id }
        val nationalTeamsById = database.nationalTeamDao().getAllNationalTeams().associateBy { it.id }
        val campaignsById = database.nationalTeamDao().getAllCampaigns().associateBy { it.id }

        val clubEvents = database.matchDao().getAllMatches().mapNotNull { match ->
            val kickoff = match.kickoff ?: return@mapNotNull null
            val home = teamsById[match.homeTeamId]?.name ?: "Clube ${match.homeTeamId}"
            val away = teamsById[match.awayTeamId]?.name ?: "Clube ${match.awayTeamId}"
            CalendarEvent(
                sourceType = SOURCE_CLUB_MATCH,
                sourceId = match.id,
                eventType = EVENT_CLUB_MATCH,
                title = "$home x $away",
                startEpochMillis = kickoff,
                status = match.status,
                seasonId = match.seasonId,
                clubHomeTeamId = match.homeTeamId,
                clubAwayTeamId = match.awayTeamId
            )
        }

        val internationalEvents = database.nationalTeamDao().getAllFixtures().map { fixture ->
            val nationalTeam = nationalTeamsById[fixture.nationalTeamId]
            val campaign = campaignsById[fixture.campaignId]
            val home = if (fixture.isHome) nationalTeam?.name ?: "Seleção ${fixture.nationalTeamId}" else fixture.opponentName
            val away = if (fixture.isHome) fixture.opponentName else nationalTeam?.name ?: "Seleção ${fixture.nationalTeamId}"
            CalendarEvent(
                sourceType = SOURCE_NATIONAL_FIXTURE,
                sourceId = fixture.id,
                eventType = EVENT_INTERNATIONAL_MATCH,
                title = "$home x $away",
                startEpochMillis = fixture.kickoffEpochMillis,
                venue = fixture.venue,
                status = fixture.status,
                competitionId = campaign?.competitionId,
                seasonId = campaign?.seasonId,
                campaignId = fixture.campaignId,
                nationalTeamId = fixture.nationalTeamId
            )
        }

        val allEvents = clubEvents + internationalEvents
        database.calendarEventDao().deleteAll()
        database.calendarEventDao().insertAll(allEvents)
        allEvents.size
    }

    companion object {
        const val SOURCE_CLUB_MATCH = "CLUB_MATCH"
        const val SOURCE_NATIONAL_FIXTURE = "NATIONAL_FIXTURE"
        const val EVENT_CLUB_MATCH = "CLUB_MATCH"
        const val EVENT_INTERNATIONAL_MATCH = "INTERNATIONAL_MATCH"
    }
}
