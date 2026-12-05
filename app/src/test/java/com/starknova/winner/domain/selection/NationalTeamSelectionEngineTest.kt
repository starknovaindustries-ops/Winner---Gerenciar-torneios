package com.starknova.winner.domain.selection

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class NationalTeamSelectionEngineTest {
    private fun millis(date: String) = LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    private fun candidate(id: Long, position: String, overall: Int, birth: String = "2000-01-01",
                          status: String = "CONFIRMED", availability: Set<String> = emptySet()) =
        SelectionCandidate(
            playerId = id,
            name = "Player $id",
            position = position,
            overall = overall,
            birthDateEpochMillis = millis(birth),
            nationalities = listOf(NationalEligibility("BRA", status)),
            gender = "M",
            activeUnavailability = availability
        )

    @Test
    fun recommendationRespectsEligibilityAvailabilityAndRosterBalance() {
        val pool = listOf(
            candidate(1, "GK", 90),
            candidate(2, "GK", 85),
            candidate(3, "DEF", 88),
            candidate(4, "MID", 87),
            candidate(5, "FWD", 86),
            candidate(6, "FWD", 99, status = "PENDING"),
            candidate(7, "MID", 95, availability = setOf("INJURED"))
        )
        val result = NationalTeamSelectionEngine.recommend(
            pool,
            NationalTeamSelectionRules(
                countryCode = "BRA",
                referenceDateEpochMillis = millis("2026-01-01"),
                rosterLimit = 5,
                goalkeeperLimit = 2,
                minimumByPosition = mapOf("DEF" to 1, "MID" to 1, "FWD" to 1)
            )
        )
        assertEquals(5, result.selectedPlayerIds.size)
        assertTrue(result.selectedPlayerIds.containsAll(listOf(1L, 2L, 3L, 4L, 5L)))
        assertEquals("ELIGIBILITY_NOT_CONFIRMED", result.excludedReasons[6L])
        assertEquals("UNAVAILABLE", result.excludedReasons[7L])
        assertEquals(0, result.unfilledGoalkeeperSlots)
    }

    @Test
    fun youthRulesCalculateAgeOnReferenceDateAndRequireBirthDate() {
        val pool = listOf(
            candidate(1, "GK", 80, birth = "2006-01-01"),
            candidate(2, "DEF", 90, birth = "2004-12-31"),
            SelectionCandidate(3, "Missing DOB", "MID", 90, null,
                listOf(NationalEligibility("BRA", "CONFIRMED")))
        )
        val result = NationalTeamSelectionEngine.recommend(
            pool,
            NationalTeamSelectionRules(
                countryCode = "BRA",
                referenceDateEpochMillis = millis("2026-01-01"),
                rosterLimit = 10,
                goalkeeperLimit = 0,
                minimumAge = 20,
                maximumAge = 20
            )
        )
        assertEquals(listOf(1L), result.selectedPlayerIds)
        assertEquals("ABOVE_MAXIMUM_AGE", result.excludedReasons[2L])
        assertEquals("BIRTH_DATE_MISSING", result.excludedReasons[3L])
    }

    @Test
    fun unfilledPositionRequirementsAreReported() {
        val result = NationalTeamSelectionEngine.recommend(
            listOf(candidate(1, "GK", 80)),
            NationalTeamSelectionRules(
                countryCode = "BRA",
                referenceDateEpochMillis = millis("2026-01-01"),
                rosterLimit = 4,
                goalkeeperLimit = 2,
                minimumByPosition = mapOf("DEF" to 1)
            )
        )
        assertEquals(1, result.unfilledGoalkeeperSlots)
        assertEquals(1, result.unfilledPositionSlots["DEF"])
    }

    @Test
    fun eligibleAlternatesAreReturnedAsLimitedReserveList() {
        val pool = (1L..8L).map { candidate(it, if (it == 1L) "GK" else "DEF", 90 - it.toInt()) }
        val result = NationalTeamSelectionEngine.recommend(
            pool,
            NationalTeamSelectionRules(
                countryCode = "BRA",
                referenceDateEpochMillis = millis("2026-01-01"),
                rosterLimit = 3,
                goalkeeperLimit = 1,
                reserveLimit = 2
            )
        )
        assertEquals(3, result.selectedPlayerIds.size)
        assertEquals(2, result.reservePlayerIds.size)
        assertTrue(result.selectedPlayerIds.intersect(result.reservePlayerIds.toSet()).isEmpty())
    }

    @Test
    fun womensSelectionRejectsPlayersFromAnotherGenderCategory() {
        val male = candidate(1, "GK", 90)
        val female = SelectionCandidate(
            playerId = 2,
            name = "Player 2",
            position = "GK",
            overall = 88,
            birthDateEpochMillis = millis("2000-01-01"),
            nationalities = listOf(NationalEligibility("BRA", "CONFIRMED")),
            gender = "F"
        )
        val result = NationalTeamSelectionEngine.recommend(
            listOf(male, female),
            NationalTeamSelectionRules(
                countryCode = "BRA",
                referenceDateEpochMillis = millis("2026-01-01"),
                rosterLimit = 2,
                goalkeeperLimit = 1,
                requiredGender = "F"
            )
        )
        assertEquals(listOf(2L), result.selectedPlayerIds)
        assertEquals("GENDER_MISMATCH_OR_MISSING", result.excludedReasons[1L])
    }

    @Test
    fun callupStateMachineRejectsImpossibleTransitions() {
        assertTrue(NationalTeamCallupPolicy.canTransition("CALLED_UP", "ACCEPTED"))
        assertFalse(NationalTeamCallupPolicy.canTransition("DECLINED", "ACCEPTED"))
        assertFalse(NationalTeamCallupPolicy.canTransition("RELEASED", "CALLED_UP"))
    }
}
