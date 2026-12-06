package com.starknova.winner.domain

data class GroupTeamStanding(
    val groupCode: String,
    val nationalTeamId: Long,
    val position: Int
)

data class InternationalMatchPlan(
    val stage: String,
    val groupCode: String?,
    val matchday: Int?,
    val homeNationalTeamId: Long,
    val awayNationalTeamId: Long,
    val tieId: String,
    val legNumber: Int = 1
)

/** Deterministic fixture generation; persistence is handled by the repository. */
object InternationalCompetitionEngine {
    fun generateGroupStage(
        groups: Map<String, List<Long>>,
        doubleRound: Boolean
    ): List<InternationalMatchPlan> = generateRoundRobinStage(groups, "GROUP", doubleRound)

    fun generateQualifyingStage(
        pools: Map<String, List<Long>>,
        doubleRound: Boolean
    ): List<InternationalMatchPlan> = generateRoundRobinStage(pools, "QUALIFYING", doubleRound)

    fun generateRoundRobinStage(
        groups: Map<String, List<Long>>,
        stage: String,
        doubleRound: Boolean
    ): List<InternationalMatchPlan> {
        require(stage == "GROUP" || stage == "QUALIFYING")
        require(groups.isNotEmpty()) { "A competição precisa ter ao menos um grupo." }
        val result = mutableListOf<InternationalMatchPlan>()
        groups.toSortedMap().forEach { (groupCode, originalTeams) ->
            require(groupCode.isNotBlank())
            require(originalTeams.size >= 2 && originalTeams.distinct().size == originalTeams.size) {
                "Cada grupo precisa ter ao menos duas seleções diferentes."
            }
            val teams: MutableList<Long?> = originalTeams.map { it as Long? }.toMutableList()
            if (teams.size % 2 != 0) teams.add(null)
            val rounds = teams.size - 1
            val half = teams.size / 2
            var rotation = teams.toList()
            for (round in 0 until rounds) {
                for (i in 0 until half) {
                    val first = rotation[i]
                    val second = rotation[rotation.lastIndex - i]
                    if (first != null && second != null) {
                        val home = if ((round + i) % 2 == 0) first else second
                        val away = if (home == first) second else first
                        val tie = groupCode + "-G" + (round + 1) + "-M" + (i + 1)
                        result += InternationalMatchPlan(stage, groupCode, round + 1, home, away, tie)
                        if (doubleRound) {
                            result += InternationalMatchPlan(stage, groupCode, round + rounds + 1, away, home, tie, 2)
                        }
                    }
                }
                rotation = listOf(rotation.first()) + listOf(rotation.last()) + rotation.subList(1, rotation.lastIndex)
            }
        }
        return result
    }

    /** Creates the opening knockout round from two qualifiers per group. */
    fun generateKnockoutOpeningRound(
        standings: List<GroupTeamStanding>,
        stage: String
    ): List<InternationalMatchPlan> {
        require(stage in setOf("ROUND_OF_16", "QUARTER_FINAL", "SEMI_FINAL"))
        val groups = standings.groupBy { it.groupCode }.toSortedMap()
        require(groups.size >= 2 && groups.size % 2 == 0) {
            "A fase eliminatória exige quantidade par de grupos."
        }
        val winners = groups.mapValues { (_, rows) -> rows.singleOrNull { it.position == 1 } }
        val runnersUp = groups.mapValues { (_, rows) -> rows.singleOrNull { it.position == 2 } }
        require(winners.values.all { it != null } && runnersUp.values.all { it != null }) {
            "Cada grupo precisa informar primeiro e segundo colocados."
        }
        val codes = groups.keys.toList()
        val matches = mutableListOf<InternationalMatchPlan>()
        for (index in codes.indices step 2) {
            val firstGroup = codes[index]
            val secondGroup = codes[index + 1]
            val firstWinner = winners.getValue(firstGroup)!!.nationalTeamId
            val secondRunner = runnersUp.getValue(secondGroup)!!.nationalTeamId
            val secondWinner = winners.getValue(secondGroup)!!.nationalTeamId
            val firstRunner = runnersUp.getValue(firstGroup)!!.nationalTeamId
            matches += InternationalMatchPlan(stage, null, null, firstWinner, secondRunner, stage + "-" + firstGroup + "1-" + secondGroup + "2")
            matches += InternationalMatchPlan(stage, null, null, secondWinner, firstRunner, stage + "-" + secondGroup + "1-" + firstGroup + "2")
        }
        return matches
    }
}
