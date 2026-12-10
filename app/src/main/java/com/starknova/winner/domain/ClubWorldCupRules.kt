package com.starknova.winner.domain

/**
 * Regras confirmadas no documento mestre. Não sorteia potes nem desempata terceiros:
 * esses critérios estão marcados como A DEFINIR.
 */
object ClubWorldCupRules {
    const val WORLD_CUP_CLUBS = 48
    const val SLOTS_PER_CONFEDERATION = 8
    const val WORLD_CUP_GROUPS = 12
    const val WORLD_CUP_PER_GROUP = 4
    const val WORLD_CUP_KNOCKOUT = 32

    const val CONMEBOL_QUALIFIER_CLUBS = 80
    const val CONMEBOL_PER_LEAGUE = 8
    const val CONMEBOL_GROUPS = 8
    const val CONMEBOL_PER_GROUP = 10

    val confederations = listOf("CONMEBOL", "UEFA", "CONCACAF", "CAF", "AFC", "OFC")

    val conmebolLeagues = listOf(
        "Brasil", "Argentina", "Uruguai", "Venezuela", "Colômbia",
        "Peru", "Bolívia", "Equador", "Paraguai", "Chile"
    )

    data class Issue(val code: String, val message: String)

    fun validateWorldCupField(confederationByClub: Map<Long, String>): List<Issue> {
        val issues = mutableListOf<Issue>()
        if (confederationByClub.size != WORLD_CUP_CLUBS) {
            issues += Issue("CWC_COUNT", "O Mundial exige 48 clubes; recebeu ${confederationByClub.size}.")
        }
        val unknown = confederationByClub.values.filter { it !in confederations }.distinct()
        if (unknown.isNotEmpty()) {
            issues += Issue("CWC_CONFED", "Confederação não prevista: ${unknown.joinToString()}.")
        }
        confederations.forEach { code ->
            val count = confederationByClub.values.count { it == code }
            if (count != SLOTS_PER_CONFEDERATION) {
                issues += Issue("CWC_SLOTS", "$code deve ter 8 vagas; tem $count.")
            }
        }
        return issues
    }

    fun validateWorldCupGroups(groups: Map<String, List<Long>>, clubIds: Set<Long>): List<Issue> {
        val issues = mutableListOf<Issue>()
        if (groups.size != WORLD_CUP_GROUPS) {
            issues += Issue("CWC_GROUPS", "São 12 grupos (A–L); recebeu ${groups.size}.")
        }
        val seen = mutableSetOf<Long>()
        groups.forEach { (name, teams) ->
            if (teams.size != WORLD_CUP_PER_GROUP) {
                issues += Issue("CWC_GROUP_SIZE", "Grupo $name deve ter 4 clubes; tem ${teams.size}.")
            }
            teams.forEach { id ->
                if (!seen.add(id)) issues += Issue("CWC_DUP", "Clube $id aparece em mais de um grupo.")
                if (id !in clubIds) issues += Issue("CWC_UNKNOWN", "Clube $id não está entre os 48.")
            }
        }
        if (seen != clubIds) {
            issues += Issue("CWC_MISSING", "Algum clube classificado ficou de fora dos grupos.")
        }
        return issues
    }

    /** Só confere a contagem. O critério dos 8 melhores terceiros continua A DEFINIR. */
    fun validateKnockoutSize(qualifiedCount: Int): List<Issue> =
        if (qualifiedCount == WORLD_CUP_KNOCKOUT) emptyList()
        else listOf(Issue("CWC_R32", "O mata-mata começa com 32 clubes; recebeu $qualifiedCount."))

    fun validateConmebolQualifiers(leagueByClub: Map<Long, String>): List<Issue> {
        val issues = mutableListOf<Issue>()
        if (leagueByClub.size != CONMEBOL_QUALIFIER_CLUBS) {
            issues += Issue("CONMEBOL_COUNT", "A Qualifiers da CONMEBOL tem 80 clubes; recebeu ${leagueByClub.size}.")
        }
        val unknown = leagueByClub.values.filter { it !in conmebolLeagues }.distinct()
        if (unknown.isNotEmpty()) {
            issues += Issue("CONMEBOL_LEAGUE", "Liga fora das dez definidas: ${unknown.joinToString()}.")
        }
        conmebolLeagues.forEach { league ->
            val count = leagueByClub.values.count { it == league }
            if (count != CONMEBOL_PER_LEAGUE) {
                issues += Issue("CONMEBOL_SLOTS", "$league deve enviar 8 clubes; enviou $count.")
            }
        }
        return issues
    }

    fun validateConmebolGroups(groups: Map<String, List<Long>>, clubIds: Set<Long>): List<Issue> {
        val issues = mutableListOf<Issue>()
        if (groups.size != CONMEBOL_GROUPS) {
            issues += Issue("CONMEBOL_GROUPS", "São 8 grupos; recebeu ${groups.size}.")
        }
        val seen = mutableSetOf<Long>()
        groups.forEach { (name, teams) ->
            if (teams.size != CONMEBOL_PER_GROUP) {
                issues += Issue("CONMEBOL_GROUP_SIZE", "Grupo $name deve ter 10 clubes; tem ${teams.size}.")
            }
            teams.forEach { id ->
                if (!seen.add(id)) issues += Issue("CONMEBOL_DUP", "Clube $id repetido nos grupos.")
                if (id !in clubIds) issues += Issue("CONMEBOL_UNKNOWN", "Clube $id não está entre os 80.")
            }
        }
        if (clubIds.isNotEmpty() && seen != clubIds) {
            issues += Issue("CONMEBOL_MISSING", "Algum clube ficou de fora dos grupos.")
        }
        return issues
    }
}
