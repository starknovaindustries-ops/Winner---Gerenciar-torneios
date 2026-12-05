package com.starknova.winner.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InternationalCompetitionEngineTest {
    @Test fun fourTeamDoubleRoundGroupProducesSixMatchdaysAndTwelveFixtures() {
        val fixtures = InternationalCompetitionEngine.generateGroupStage(
            mapOf("A" to listOf(1L, 2L, 3L, 4L)), doubleRound = true
        )
        assertEquals(12, fixtures.size)
        assertEquals(6, fixtures.mapNotNull { it.matchday }.distinct().size)
        assertTrue(fixtures.all { it.stage == "GROUP" })
    }

    @Test fun oddGroupUsesByeAndSchedulesEveryPairOnce() {
        val fixtures = InternationalCompetitionEngine.generateGroupStage(
            mapOf("A" to listOf(1L, 2L, 3L)), doubleRound = false
        )
        assertEquals(3, fixtures.size)
        assertEquals(3, fixtures.map { setOf(it.homeNationalTeamId, it.awayNationalTeamId) }.distinct().size)
    }

    @Test fun twoGroupsGenerateCrossGroupSemifinals() {
        val fixtures = InternationalCompetitionEngine.generateKnockoutOpeningRound(
            listOf(
                GroupTeamStanding("A", 1, 1), GroupTeamStanding("A", 2, 2),
                GroupTeamStanding("B", 3, 1), GroupTeamStanding("B", 4, 2)
            ),
            "SEMI_FINAL"
        )
        assertEquals(2, fixtures.size)
        assertEquals(setOf(setOf(1L, 4L), setOf(3L, 2L)),
            fixtures.map { setOf(it.homeNationalTeamId, it.awayNationalTeamId) }.toSet())
    }
    @Test fun qualifyingPoolsGenerateHomeAndAwayFixtures() {
        val fixtures = InternationalCompetitionEngine.generateQualifyingStage(
            mapOf("CONMEBOL" to listOf(1L, 2L, 3L, 4L)), doubleRound = true
        )
        assertEquals(12, fixtures.size)
        assertTrue(fixtures.all { it.stage == "QUALIFYING" })
    }

}
