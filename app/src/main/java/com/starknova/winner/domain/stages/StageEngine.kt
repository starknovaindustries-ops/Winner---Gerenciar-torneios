package com.starknova.winner.domain.stages

import com.starknova.winner.domain.StandingRow
import kotlin.random.Random

/** Jogo gerado por um sorteio de pontos corridos ou de grupo. */
data class Fixture(val round: Int, val homeTeamId: Long, val awayTeamId: Long)

/** Confronto de mata-mata. [teamB] nulo significa que [teamA] avança direto (bye). */
data class TieDraw(val tieNumber: Int, val teamA: Long, val teamB: Long?)

/** Resultado de uma partida (ida ou volta) de um confronto. */
data class LegResult(
    val homeTeamId: Long,
    val awayTeamId: Long,
    val homeScore: Int,
    val awayScore: Int,
    val homePenalties: Int? = null,
    val awayPenalties: Int? = null
)

data class TieOutcome(val winnerId: Long?, val goalsA: Int, val goalsB: Int, val decidedByPenalties: Boolean) {
    /** Empate no agregado e sem pênaltis válidos: o organizador precisa informar a disputa. */
    val needsPenalties: Boolean get() = winnerId == null
}

/** Classificados de uma fase de grupos/liga. [crossPairs] só existe quando dá para cruzar os grupos. */
data class Qualified(val seeded: List<Long>, val crossPairs: List<Pair<Long, Long>>?)

/**
 * Regras puras (sem Room/Android) para gerar tabelas, sorteios e chaves.
 * Tudo aqui é determinístico para o mesmo [Random], o que facilita testar.
 */
object StageEngine {
    const val TYPE_GROUPS = "GROUPS"
    const val TYPE_LEAGUE = "LEAGUE"
    const val TYPE_KNOCKOUT = "KNOCKOUT"

    private val rankComparator = compareByDescending<StandingRow> { it.points }
        .thenByDescending { it.goalDifference }
        .thenByDescending { it.goalsFor }
        .thenBy { it.teamId }

    /** Todos contra todos (método do círculo). Aceita número ímpar de times (folga na rodada). */
    fun roundRobin(teamIds: List<Long>, doubleLeg: Boolean): List<Fixture> {
        val teams = teamIds.distinct()
        require(teams.size >= 2) { "São necessárias pelo menos duas equipes." }
        val slots: MutableList<Long?> = teams.toMutableList()
        if (slots.size % 2 == 1) slots.add(null)
        val n = slots.size
        val rounds = n - 1
        val firstLeg = mutableListOf<Fixture>()
        var rotation: List<Long?> = slots
        repeat(rounds) { r ->
            for (i in 0 until n / 2) {
                val a = rotation[i]
                val b = rotation[n - 1 - i]
                if (a == null || b == null) continue
                val (home, away) = if ((r + i) % 2 == 0) a to b else b to a
                firstLeg += Fixture(r + 1, home, away)
            }
            rotation = listOf(rotation.first(), rotation.last()) + rotation.subList(1, rotation.lastIndex)
        }
        if (!doubleLeg) return firstLeg
        return firstLeg + firstLeg.map { Fixture(it.round + rounds, it.awayTeamId, it.homeTeamId) }
    }

    fun groupNames(count: Int): List<String> =
        (0 until count).map { if (it < 26) ('A' + it).toString() else "G${it + 1}" }

    /**
     * Sorteio por potes: [seededTeamIds] vem do mais forte ao mais fraco; cada bloco de [groupCount]
     * equipes forma um pote e é distribuído em grupos distintos, em ordem aleatória.
     */
    fun drawGroups(seededTeamIds: List<Long>, groupCount: Int, random: Random): Map<String, List<Long>> {
        val teams = seededTeamIds.distinct()
        require(groupCount >= 1) { "Informe pelo menos um grupo." }
        require(teams.size >= groupCount * 2) { "São necessárias pelo menos ${groupCount * 2} equipes para $groupCount grupos." }
        val names = groupNames(groupCount)
        val groups = LinkedHashMap<String, MutableList<Long>>()
        names.forEach { groups[it] = mutableListOf() }
        teams.chunked(groupCount).forEach { pot ->
            val slots = names.indices.shuffled(random).take(pot.size)
            pot.forEachIndexed { i, teamId -> groups.getValue(names[slots[i]]).add(teamId) }
        }
        return groups
    }

    /** Posições de chave padrão: 1 x N, e os melhores só se cruzam nas fases finais. */
    fun bracketOrder(size: Int): List<Int> {
        require(size >= 2 && isPowerOfTwo(size)) { "O tamanho da chave deve ser potência de 2." }
        var order = listOf(1)
        while (order.size < size) {
            val n = order.size * 2
            order = order.flatMap { listOf(it, n + 1 - it) }
        }
        return order
    }

    /** Primeira rodada de uma chave com cabeças de chave; completa com byes para o melhor colocado. */
    fun firstRoundFromSeeds(seeded: List<Long>): List<TieDraw> {
        val teams = seeded.distinct()
        require(teams.size >= 2) { "O mata-mata precisa de pelo menos duas equipes." }
        val size = nextPowerOfTwo(teams.size)
        return bracketOrder(size).chunked(2).mapIndexed { index, pair ->
            TieDraw(index + 1, teams[pair[0] - 1], teams.getOrNull(pair[1] - 1))
        }
    }

    fun firstRoundFromPairs(pairs: List<Pair<Long, Long>>): List<TieDraw> =
        pairs.mapIndexed { index, (a, b) -> TieDraw(index + 1, a, b) }

    /** Vencedores (na ordem dos confrontos) viram os confrontos da rodada seguinte. */
    fun nextRound(winnersInTieOrder: List<Long>): List<TieDraw> {
        require(winnersInTieOrder.size >= 2 && winnersInTieOrder.size % 2 == 0) { "Quantidade inválida de vencedores." }
        return winnersInTieOrder.chunked(2).mapIndexed { index, pair -> TieDraw(index + 1, pair[0], pair[1]) }
    }

    /** Agregado das partidas; se empatar, vale a disputa de pênaltis registrada. */
    fun resolveTie(teamA: Long, teamB: Long, legs: List<LegResult>): TieOutcome {
        var goalsA = 0
        var goalsB = 0
        legs.forEach { leg ->
            if (leg.homeTeamId == teamA) { goalsA += leg.homeScore; goalsB += leg.awayScore }
            else { goalsB += leg.homeScore; goalsA += leg.awayScore }
        }
        if (goalsA != goalsB) return TieOutcome(if (goalsA > goalsB) teamA else teamB, goalsA, goalsB, false)
        val shootout = legs.lastOrNull { it.homePenalties != null && it.awayPenalties != null }
            ?: return TieOutcome(null, goalsA, goalsB, false)
        val homePens = shootout.homePenalties ?: 0
        val awayPens = shootout.awayPenalties ?: 0
        if (homePens == awayPens) return TieOutcome(null, goalsA, goalsB, false)
        val homeWins = homePens > awayPens
        val winner = if (homeWins) shootout.homeTeamId else shootout.awayTeamId
        return TieOutcome(winner, goalsA, goalsB, true)
    }

    /**
     * [tables] deve estar ordenado pelos grupos (A, B, C...). Com 2 classificados e um número de
     * grupos potência de 2, gera o cruzamento 1ºA x 2ºB / 1ºB x 2ºA; caso contrário só devolve os
     * cabeças de chave (1ºs por campanha, depois 2ºs etc.).
     */
    fun qualifyFromGroups(tables: Map<String, List<StandingRow>>, advance: Int): Qualified {
        require(advance >= 1) { "Informe quantos classificam por grupo." }
        val taken = tables.values.map { it.take(advance) }
        val seeded = (0 until advance).flatMap { position ->
            taken.mapNotNull { it.getOrNull(position) }.sortedWith(rankComparator)
        }.map { it.teamId }
        val groupCount = taken.size
        if (advance != 2 || groupCount < 2 || !isPowerOfTwo(groupCount) || taken.any { it.size < 2 }) {
            return Qualified(seeded, null)
        }
        val firstHalf = mutableListOf<Pair<Long, Long>>()
        val secondHalf = mutableListOf<Pair<Long, Long>>()
        for (g in 0 until groupCount step 2) {
            val a = taken[g]
            val b = taken[g + 1]
            firstHalf += a[0].teamId to b[1].teamId
            secondHalf += b[0].teamId to a[1].teamId
        }
        return Qualified(seeded, firstHalf + secondHalf)
    }

    fun roundLabel(teamsInRound: Int): String = when (teamsInRound) {
        2 -> "Final"
        4 -> "Semifinal"
        8 -> "Quartas de final"
        16 -> "Oitavas de final"
        else -> "Fase de $teamsInRound"
    }

    fun isPowerOfTwo(n: Int): Boolean = n >= 1 && (n and (n - 1)) == 0

    fun nextPowerOfTwo(n: Int): Int {
        var size = 1
        while (size < n) size *= 2
        return size
    }
}
