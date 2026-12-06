package com.starknova.winner.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.first

class FootballRepository(private val database: WinnerDatabase) {
    private val calendarRepository = GlobalCalendarRepository(database)

    /** Creates a club match and its calendar index entry in one Room transaction. */
    suspend fun createMatch(match: Match): Long = database.withTransaction {
        val id = database.matchDao().insert(match)
        calendarRepository.onClubMatchSaved(match.copy(id = id))
        id
    }

    /** Rescheduling updates the source match and calendar index atomically. */
    suspend fun rescheduleMatch(matchId: Long, kickoffEpochMillis: Long?): Boolean = database.withTransaction {
        val current = database.matchDao().getById(matchId) ?: return@withTransaction false
        if (kickoffEpochMillis == null) {
            database.matchDao().setKickoff(matchId, null)
            calendarRepository.onSourceRemoved(GlobalCalendarRepository.SOURCE_CLUB_MATCH, matchId)
        } else {
            database.matchDao().setKickoff(matchId, kickoffEpochMillis)
            calendarRepository.onClubMatchSaved(current.copy(kickoff = kickoffEpochMillis))
        }
        true
    }

    /** Stores the result without changing the calendar source identity. */
    suspend fun recordMatchResult(matchId: Long, homeScore: Int, awayScore: Int): Boolean = database.withTransaction {
        require(homeScore >= 0 && awayScore >= 0)
        val current = database.matchDao().getById(matchId) ?: return@withTransaction false
        database.matchDao().recordResult(matchId, homeScore, awayScore)
        calendarRepository.onClubMatchSaved(current.copy(homeScore = homeScore, awayScore = awayScore, status = "FINALIZADA"))
        true
    }

    suspend fun deleteMatch(matchId: Long): Boolean = database.withTransaction {
        val deleted = database.matchDao().deleteById(matchId)
        if (deleted > 0) calendarRepository.onSourceRemoved(GlobalCalendarRepository.SOURCE_CLUB_MATCH, matchId)
        deleted > 0
    }

    suspend fun registerPlayer(name: String, position: String, nationality: String): Long =
        database.playerDao().insert(Player(name = name.trim(), position = position.trim(), nationality = nationality.trim()))

    suspend fun registerTransfer(playerId: Long, fromTeamId: Long?, toTeamId: Long, type: String, date: Long, notes: String = "", feeEur: Long = 0) =
        database.withTransaction {
            if (fromTeamId == toTeamId) return@withTransaction
            require(database.playerDao().observeAll().first().any { it.id == playerId }) { "Jogador não encontrado." }
            if (fromTeamId != null) database.registrationDao().closeCurrentRegistration(playerId, date)
            database.transferDao().insert(PlayerTransfer(playerId = playerId, fromTeamId = fromTeamId, toTeamId = toTeamId, transferType = type, transferDate = date, notes = notes, feeEur = feeEur))
            database.registrationDao().insert(PlayerRegistration(playerId = playerId, teamId = toTeamId, startDate = date, registrationType = type))
        }
}
