package com.starknova.winner.domain.selection

import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneOffset

data class NationalEligibility(
    val countryCode: String,
    val eligibilityStatus: String,
    val sportingSwitchStatus: String = "NOT_REQUIRED"
)

data class SelectionCandidate(
    val playerId: Long,
    val name: String,
    val position: String,
    val overall: Int,
    val birthDateEpochMillis: Long?,
    val nationalities: List<NationalEligibility>,
    val gender: String? = null,
    val activeUnavailability: Set<String> = emptySet()
)

data class NationalTeamSelectionRules(
    val countryCode: String,
    val referenceDateEpochMillis: Long,
    val rosterLimit: Int = 23,
    val goalkeeperLimit: Int = 3,
    val reserveLimit: Int = 5,
    val minimumAge: Int? = null,
    val maximumAge: Int? = null,
    val minimumOverall: Int = 1,
    val requiredGender: String? = null,
    val minimumByPosition: Map<String, Int> = emptyMap()
) {
    fun validate() {
        require(countryCode.matches(Regex("[A-Z]{3}"))) { "Use código de país ISO/FIFA de três letras." }
        require(rosterLimit > 0)
        require(goalkeeperLimit in 0..rosterLimit)
        require(reserveLimit in 0..100)
        require(minimumAge == null || minimumAge >= 0)
        require(maximumAge == null || maximumAge >= 0)
        require(minimumAge == null || maximumAge == null || minimumAge <= maximumAge)
        require(minimumOverall in 1..99)
        require(requiredGender == null || requiredGender in setOf("M", "F"))
        require(minimumByPosition.values.all { it >= 0 })
        require(minimumByPosition.values.sum() + goalkeeperLimit <= rosterLimit) {
            "As vagas mínimas excedem o tamanho da convocação."
        }
    }
}

data class SelectionRecommendation(
    val selectedPlayerIds: List<Long>,
    val reservePlayerIds: List<Long>,
    val excludedReasons: Map<Long, String>,
    val unfilledGoalkeeperSlots: Int,
    val unfilledPositionSlots: Map<String, Int>
)

object NationalTeamSelectionEngine {
    private val blockedAvailability = setOf("INJURED", "SUSPENDED", "UNAVAILABLE", "CLUB_BLOCKED")

    fun recommend(
        candidates: List<SelectionCandidate>,
        rules: NationalTeamSelectionRules
    ): SelectionRecommendation {
        rules.validate()
        require(candidates.map { it.playerId }.distinct().size == candidates.size) {
            "A lista de candidatos contém jogadores duplicados."
        }

        val referenceDate = Instant.ofEpochMilli(rules.referenceDateEpochMillis)
            .atZone(ZoneOffset.UTC).toLocalDate()
        val excluded = linkedMapOf<Long, String>()
        val eligible = candidates.filter { candidate ->
            val reason = exclusionReason(candidate, rules, referenceDate)
            if (reason != null) excluded[candidate.playerId] = reason
            reason == null
        }.sortedWith(compareByDescending<SelectionCandidate> { it.overall }.thenBy { it.name.lowercase() }.thenBy { it.playerId })

        val selected = linkedSetOf<Long>()
        val selectedById = eligible.associateBy { it.playerId }

        val goalkeepers = eligible.filter { positionGroup(it.position) == "GK" }
        goalkeepers.take(rules.goalkeeperLimit).forEach { selected += it.playerId }
        val missingGoalkeepers = (rules.goalkeeperLimit - selected.size).coerceAtLeast(0)

        val missingPositions = linkedMapOf<String, Int>()
        rules.minimumByPosition.toSortedMap().forEach { (rawPosition, required) ->
            val group = normalizeGroup(rawPosition)
            val alreadySelected = selected.count { selectedById[it]?.let { p -> positionGroup(p.position) == group } == true }
            val missing = (required - alreadySelected).coerceAtLeast(0)
            val available = eligible.filter { it.playerId !in selected && positionGroup(it.position) == group }
            available.take(missing).forEach { selected += it.playerId }
            val filled = minOf(missing, available.size)
            if (filled < missing) missingPositions[group] = missing - filled
        }

        eligible.asSequence()
            .filter { it.playerId !in selected }
            .take((rules.rosterLimit - selected.size).coerceAtLeast(0))
            .forEach { selected += it.playerId }

        return SelectionRecommendation(
            selectedPlayerIds = selected.toList(),
            reservePlayerIds = eligible.map { it.playerId }.filter { it !in selected }.take(rules.reserveLimit),
            excludedReasons = excluded,
            unfilledGoalkeeperSlots = missingGoalkeepers,
            unfilledPositionSlots = missingPositions
        )
    }

    private fun exclusionReason(
        candidate: SelectionCandidate,
        rules: NationalTeamSelectionRules,
        referenceDate: LocalDate
    ): String? {
        if (candidate.playerId <= 0) return "INVALID_PLAYER_ID"
        if (candidate.overall !in 1..99) return "INVALID_OVERALL"
        if (candidate.overall < rules.minimumOverall) return "BELOW_MINIMUM_OVERALL"
        if (rules.requiredGender != null && candidate.gender != rules.requiredGender) return "GENDER_MISMATCH_OR_MISSING"
        val nationality = candidate.nationalities.firstOrNull { it.countryCode == rules.countryCode }
            ?: return "NO_NATIONALITY_RECORD"
        if (nationality.eligibilityStatus != "CONFIRMED") return "ELIGIBILITY_NOT_CONFIRMED"
        if (nationality.sportingSwitchStatus !in setOf("NOT_REQUIRED", "APPROVED")) return "SPORTING_SWITCH_NOT_APPROVED"
        if (candidate.activeUnavailability.any { it in blockedAvailability }) return "UNAVAILABLE"

        if (rules.minimumAge != null || rules.maximumAge != null) {
            val birthMillis = candidate.birthDateEpochMillis ?: return "BIRTH_DATE_MISSING"
            val birthDate = Instant.ofEpochMilli(birthMillis).atZone(ZoneOffset.UTC).toLocalDate()
            if (birthDate.isAfter(referenceDate)) return "INVALID_BIRTH_DATE"
            val age = Period.between(birthDate, referenceDate).years
            if (rules.minimumAge != null && age < rules.minimumAge) return "BELOW_MINIMUM_AGE"
            if (rules.maximumAge != null && age > rules.maximumAge) return "ABOVE_MAXIMUM_AGE"
        }
        return null
    }

    private fun normalizeGroup(position: String): String = when (position.uppercase()) {
        "GK", "GOL", "GOLEIRO", "GOALKEEPER" -> "GK"
        "DEF", "DEFENDER", "ZAG", "ZAGUEIRO", "LB", "RB", "CB", "LCB", "RCB", "LWB", "RWB" -> "DEF"
        "MID", "MIDFIELDER", "MEI", "MC", "VOL", "CDM", "CM", "CAM", "LM", "RM" -> "MID"
        "FWD", "FORWARD", "ATT", "ATA", "ATACANTE", "ST", "CF", "LW", "RW", "WINGER" -> "FWD"
        else -> position.uppercase()
    }

    private fun positionGroup(position: String): String = normalizeGroup(position)
}
