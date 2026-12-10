package com.starknova.winner

import com.starknova.winner.domain.StandingRow
import com.starknova.winner.domain.stages.LegResult
import com.starknova.winner.domain.stages.StageEngine
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StageEngineTest {
    @Test
    fun doubleRoundRobinOfTenTeamsHasNinetyUniqueGames() {
        val games = StageEngine.roundRobin((1L..10L).toList(), doubleLeg = true)
        assertEquals(90, games.size)
        assertEquals(90, games.map { it.homeTeamId to it.awayTeamId }.toSet().size)
        assertEquals(18, games.maxOf { it.round })
    }

    @Test
    fun oddNumberOfTeamsGetsByesInsteadOfFailing() {
        assertEquals(10, StageEngine.roundRobin((1L..5L).toList(), doubleLeg = false).size)
    }

    @Test
    fun groupDrawPutsOneTeamPerPotInEachGroupAndIsRepeatable() {
        val teams = (1L..32L).toList()
        val draw = StageEngine.drawGroups(teams, 8, Random(1))
        assertEquals(8, draw.size)
        assertTrue(draw.values.all { group -> group.size == 4 && group.map { (it - 1) / 8 }.toSet().size == 4 })
        assertEquals(draw, StageEngine.drawGroups(teams, 8, Random(1)))
    }

    @Test
    fun unevenGroupsAreAllowed() {
        val draw = StageEngine.drawGroups((1L..10L).toList(), 3, Random(2))
        assertEquals(10, draw.values.sumOf { it.size })
        assertTrue(draw.values.all { it.size in 3..4 })
    }

    @Test
    fun bracketKeepsTopSeedsApartUntilTheEnd() {
        assertEquals(listOf(1, 8, 4, 5, 2, 7, 3, 6), StageEngine.bracketOrder(8))
    }

    @Test
    fun sixTeamsGiveByesToTheTwoTopSeeds() {
        val ties = StageEngine.firstRoundFromSeeds((1L..6L).toList())
        assertEquals(4, ties.size)
        assertEquals(setOf(1L, 2L), ties.filter { it.teamB == null }.map { it.teamA }.toSet())
    }

    @Test
    fun aggregateDecidesTheTieAndPenaltiesBreakEqualAggregates() {
        assertEquals(2L, StageEngine.resolveTie(1, 2, listOf(LegResult(1, 2, 1, 0), LegResult(2, 1, 2, 0))).winnerId)
        val open = StageEngine.resolveTie(1, 2, listOf(LegResult(1, 2, 1, 0), LegResult(2, 1, 1, 0)))
        assertTrue(open.needsPenalties)
        val shootout = StageEngine.resolveTie(1, 2, listOf(LegResult(1, 2, 1, 0), LegResult(2, 1, 1, 0, 4, 5)))
        assertEquals(1L, shootout.winnerId)
        assertTrue(shootout.decidedByPenalties)
    }

    @Test
    fun twoGroupsCrossWinnersAndRunnersUp() {
        fun row(id: Long, pts: Int) = StandingRow(id, points = pts)
        val tables = linkedMapOf(
            "A" to listOf(row(1, 9), row(2, 6), row(3, 3)),
            "B" to listOf(row(4, 7), row(5, 5), row(6, 1))
        )
        val q = StageEngine.qualifyFromGroups(tables, 2)
        assertEquals(listOf(1L to 5L, 4L to 2L), q.crossPairs)
        assertEquals(listOf(1L, 4L, 2L, 5L), q.seeded)
        tables["C"] = listOf(row(7, 4), row(8, 2))
        assertNull(StageEngine.qualifyFromGroups(tables, 2).crossPairs)
        assertFalse(StageEngine.isPowerOfTwo(3))
    }
}
