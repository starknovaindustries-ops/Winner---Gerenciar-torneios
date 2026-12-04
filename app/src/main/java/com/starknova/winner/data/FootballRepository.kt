package com.starknova.winner.data

import androidx.room.withTransaction

class FootballRepository(private val database: WinnerDatabase) {
    suspend fun registerPlayer(name: String, position: String, nationality: String): Long =
        database.playerDao().insert(Player(name = name.trim(), position = position.trim(), nationality = nationality.trim()))

    suspend fun registerTransfer(playerId: Long, fromTeamId: Long?, toTeamId: Long, type: String, date: Long, notes: String = "", feeEur: Long = 0) =
        database.withTransaction {
            if (fromTeamId != null) database.registrationDao().closeCurrentRegistration(playerId, date)
            database.transferDao().insert(PlayerTransfer(playerId = playerId, fromTeamId = fromTeamId, toTeamId = toTeamId, transferType = type, transferDate = date, notes = notes, feeEur = feeEur))
            database.registrationDao().insert(PlayerRegistration(playerId = playerId, teamId = toTeamId, startDate = date, registrationType = type))
        }
}
