package com.starknova.winner.domain

import com.starknova.winner.data.CalendarEvent

/**
 * Finds scheduling collisions for players registered at a club and called up
 * by a national team. Participant maps are supplied by the repository layer,
 * keeping this rule engine deterministic and independent from Room.
 */
object CalendarConflictService {
    const val DEFAULT_MATCH_DURATION_MILLIS = 2L * 60L * 60L * 1000L

    data class Conflict(
        val playerIds: Set<Long>,
        val clubEvent: CalendarEvent,
        val nationalEvent: CalendarEvent,
        val overlapStartEpochMillis: Long,
        val overlapEndEpochMillis: Long
    )

    fun findConflicts(
        events: List<CalendarEvent>,
        playersByClubId: Map<Long, Set<Long>>,
        playersByNationalTeamId: Map<Long, Set<Long>>,
        defaultDurationMillis: Long = DEFAULT_MATCH_DURATION_MILLIS
    ): List<Conflict> {
        require(defaultDurationMillis > 0) { "A duração padrão precisa ser positiva." }
        val clubEvents = events.filter {
            it.eventType == "CLUB_MATCH" && !it.isCancelled() &&
                (it.clubHomeTeamId != null || it.clubAwayTeamId != null)
        }
        val nationalEvents = events.filter {
            it.eventType == "INTERNATIONAL_MATCH" && !it.isCancelled() && it.nationalTeamId != null
        }

        return buildList {
            clubEvents.forEach { club ->
                nationalEvents.forEach { national ->
                    val clubPlayers = buildSet {
                        club.clubHomeTeamId?.let { addAll(playersByClubId[it].orEmpty()) }
                        club.clubAwayTeamId?.let { addAll(playersByClubId[it].orEmpty()) }
                    }
                    val nationalPlayers = playersByNationalTeamId[national.nationalTeamId].orEmpty()
                    val sharedPlayers = clubPlayers.intersect(nationalPlayers)
                    if (sharedPlayers.isEmpty()) return@forEach

                    val clubStart = club.startEpochMillis
                    val nationalStart = national.startEpochMillis
                    val clubEnd = club.endEpochMillis ?: safeEnd(clubStart, defaultDurationMillis)
                    val nationalEnd = national.endEpochMillis ?: safeEnd(nationalStart, defaultDurationMillis)
                    val overlapStart = maxOf(clubStart, nationalStart)
                    val overlapEnd = minOf(clubEnd, nationalEnd)
                    if (overlapStart < overlapEnd) {
                        add(Conflict(sharedPlayers, club, national, overlapStart, overlapEnd))
                    }
                }
            }
        }
    }

    private fun CalendarEvent.isCancelled(): Boolean =
        status.uppercase() in setOf("CANCELLED", "CANCELED", "CANCELADA", "ANULADA", "VOID")

    private fun safeEnd(start: Long, duration: Long): Long =
        if (Long.MAX_VALUE - start < duration) Long.MAX_VALUE else start + duration
}
