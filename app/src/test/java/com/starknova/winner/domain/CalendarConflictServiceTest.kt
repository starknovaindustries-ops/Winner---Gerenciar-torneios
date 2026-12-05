package com.starknova.winner.domain

import com.starknova.winner.data.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarConflictServiceTest {
    private fun event(
        source: String,
        id: Long,
        type: String,
        start: Long,
        status: String = "SCHEDULED",
        home: Long? = null,
        away: Long? = null,
        national: Long? = null,
        end: Long? = null
    ) = CalendarEvent(
        sourceType = source, sourceId = id, eventType = type, title = "fixture",
        startEpochMillis = start, endEpochMillis = end, status = status,
        clubHomeTeamId = home, clubAwayTeamId = away, nationalTeamId = national
    )

    @Test fun overlappingClubAndNationalFixturesForSamePlayerAreDetected() {
        val club = event("CLUB_MATCH", 1, "CLUB_MATCH", 10_000, home = 10, away = 20)
        val national = event("NATIONAL_FIXTURE", 2, "INTERNATIONAL_MATCH", 11_000, national = 30)
        val result = CalendarConflictService.findConflicts(
            listOf(club, national), mapOf(10L to setOf(7L), 20L to emptySet()),
            mapOf(30L to setOf(7L))
        )
        assertEquals(1, result.size)
        assertEquals(setOf(7L), result.single().playerIds)
    }

    @Test fun adjacentFixturesDoNotConflict() {
        val duration = CalendarConflictService.DEFAULT_MATCH_DURATION_MILLIS
        val club = event("CLUB_MATCH", 1, "CLUB_MATCH", 0, home = 10, end = duration)
        val national = event("NATIONAL_FIXTURE", 2, "INTERNATIONAL_MATCH", duration, national = 30)
        val result = CalendarConflictService.findConflicts(
            listOf(club, national), mapOf(10L to setOf(7L)), mapOf(30L to setOf(7L))
        )
        assertTrue(result.isEmpty())
    }

    @Test fun cancelledFixtureIsIgnored() {
        val club = event("CLUB_MATCH", 1, "CLUB_MATCH", 0, home = 10)
        val national = event("NATIONAL_FIXTURE", 2, "INTERNATIONAL_MATCH", 1, status = "CANCELLED", national = 30)
        val result = CalendarConflictService.findConflicts(
            listOf(club, national), mapOf(10L to setOf(7L)), mapOf(30L to setOf(7L))
        )
        assertTrue(result.isEmpty())
    }
}
