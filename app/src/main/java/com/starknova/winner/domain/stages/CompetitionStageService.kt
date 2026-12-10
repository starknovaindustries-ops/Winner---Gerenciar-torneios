package com.starknova.winner.domain.stages

import androidx.room.withTransaction
import com.starknova.winner.data.Competition
import com.starknova.winner.data.CompetitionStage
import com.starknova.winner.data.Match
import com.starknova.winner.data.Season
import com.starknova.winner.data.WinnerDatabase
import com.starknova.winner.domain.StandingRow
import com.starknova.winner.domain.StandingsCalculator
import kotlin.random.Random

/**
 * Avança uma temporada pelas fases configuradas da competição (grupos, liga, mata-mata).
 * Cada chamada de [advance] faz no máximo um passo: gera a próxima fase ou a próxima rodada
 * do mata-mata, quando tudo o que veio antes já está finalizado.
 *
 * Os participantes iniciais são as inscrições da temporada, da mais antiga para a mais recente;
 * essa ordem é usada como cabeça de chave (potes dos grupos e chaveamento do mata-mata).
 */
object CompetitionStageService {
    const val STAGE_GROUP = "GROUP"
    const val STAGE_LEAGUE = "REGULAR"
    const val STATUS_BYE = "BYE_PASSE"
    private const val KO_PREFIX = "KO_"

    data class AdvanceResult(
        val message: String,
        val createdMatches: Int = 0,
        val finished: Boolean = false,
        val championId: Long? = null
    )

    private data class Resolved(val teamIds: List<Long>, val crossPairs: List<Pair<Long, Long>>?)

    suspend fun advance(database: WinnerDatabase, seasonId: Long, random: Random = Random.Default): AdvanceResult =
        database.withTransaction {
            val season = database.seasonDao().getById(seasonId) ?: error("Temporada não encontrada.")
            val competition = database.competitionDao().getById(season.competitionId) ?: error("Competição não encontrada.")
            val stages = database.competitionStageDao().getForCompetition(competition.id)
            require(stages.isNotEmpty()) { "${competition.name} não tem fases configuradas." }
            val entries = database.competitionEntryDao().getForSeason(seasonId).map { it.teamId }.distinct()
            require(entries.size >= 2) { "Inscreva pelo menos duas equipes na temporada." }

            var current = Resolved(entries, null)
            for (stage in stages) {
                val matches = database.matchDao().getForStage(seasonId, stage.id)
                if (matches.isEmpty()) {
                    return@withTransaction generateStage(database, season, competition, stage, current, random)
                }
                if (stage.type == StageEngine.TYPE_KNOCKOUT) {
                    val round = currentRound(matches)
                    if (!round.complete) return@withTransaction AdvanceResult(round.pendingMessage)
                    if (round.teamsInRound > 2) {
                        return@withTransaction generateNextKnockoutRound(database, season, stage, round)
                    }
                    current = Resolved(listOf(round.winners.first()), null)
                } else {
                    if (matches.any { it.status != "FINALIZADA" }) {
                        return@withTransaction AdvanceResult("Registre todos os resultados da fase \"${stage.name}\" para continuar.")
                    }
                    current = qualified(stage, matches, competition)
                }
            }
            val lastType = stages.last().type
            val champion = if (lastType == StageEngine.TYPE_GROUPS) null else current.teamIds.firstOrNull()
            AdvanceResult("Competição encerrada.", finished = true, championId = champion)
        }

    // ---------------------------------------------------------------- pênaltis

    /**
     * Se o confronto da partida [matchId] já terminou empatado no agregado, sorteia a disputa de
     * pênaltis e grava na última partida do confronto. Devolve true quando decidiu um confronto.
     */
    suspend fun settleTie(database: WinnerDatabase, matchId: Long, random: Random = Random.Default): Boolean {
        val match = database.matchDao().getById(matchId) ?: return false
        val stageId = match.stageId ?: return false
        if (!match.stage.startsWith(KO_PREFIX)) return false
        val legs = database.matchDao().getForStage(match.seasonId, stageId)
            .filter { it.stage == match.stage && it.tieNumber == match.tieNumber && it.status != STATUS_BYE }
            .sortedBy { it.leg }
        if (legs.isEmpty() || legs.any { it.status != "FINALIZADA" || it.homeScore == null || it.awayScore == null }) return false
        val last = legs.last()
        val outcome = StageEngine.resolveTie(
            legs.first().homeTeamId, legs.first().awayTeamId,
            legs.map { LegResult(it.homeTeamId, it.awayTeamId, it.homeScore ?: 0, it.awayScore ?: 0, it.homePenalties, it.awayPenalties) }
        )
        if (!outcome.needsPenalties) return false
        var homePens: Int
        var awayPens: Int
        do {
            homePens = random.nextInt(3, 7)
            awayPens = random.nextInt(3, 7)
        } while (homePens == awayPens)
        database.matchDao().recordResultWithPenalties(last.id, last.homeScore ?: 0, last.awayScore ?: 0, homePens, awayPens)
        return true
    }

    /** Decide por pênaltis (sorteio) todos os confrontos empatados da temporada. */
    suspend fun settleAllTies(database: WinnerDatabase, seasonId: Long, random: Random = Random.Default): Int =
        database.withTransaction {
            val stages = database.competitionStageDao().getForCompetition(
                database.seasonDao().getById(seasonId)?.competitionId ?: return@withTransaction 0
            )
            var decided = 0
            for (stage in stages.filter { it.type == StageEngine.TYPE_KNOCKOUT }) {
                val ms = database.matchDao().getForStage(seasonId, stage.id).filter { it.stage.startsWith(KO_PREFIX) && it.status == "FINALIZADA" }
                for (m in ms.groupBy { it.stage to it.tieNumber }.values.map { legs -> legs.maxBy { it.leg } }) {
                    if (settleTie(database, m.id, random)) decided++
                }
            }
            decided
        }

    // ---------------------------------------------------------------- geração

    private suspend fun generateStage(
        database: WinnerDatabase,
        season: Season,
        competition: Competition,
        stage: CompetitionStage,
        participants: Resolved,
        random: Random
    ): AdvanceResult {
        val baseRound = (database.matchDao().maxRound(season.id) ?: 0) + 1
        val teams = participants.teamIds
        require(teams.size >= 2) { "A fase \"${stage.name}\" precisa de pelo menos duas equipes." }
        val matches: List<Match> = when (stage.type) {
            StageEngine.TYPE_GROUPS -> {
                val draw = StageEngine.drawGroups(teams, stage.groupCount, random)
                draw.flatMap { (groupName, groupTeams) ->
                    StageEngine.roundRobin(groupTeams, stage.homeAway).map {
                        Match(
                            seasonId = season.id, homeTeamId = it.homeTeamId, awayTeamId = it.awayTeamId,
                            round = baseRound + it.round - 1, stage = STAGE_GROUP, stageId = stage.id, groupName = groupName
                        )
                    }
                }
            }
            StageEngine.TYPE_LEAGUE -> StageEngine.roundRobin(teams, stage.homeAway).map {
                Match(
                    seasonId = season.id, homeTeamId = it.homeTeamId, awayTeamId = it.awayTeamId,
                    round = baseRound + it.round - 1, stage = STAGE_LEAGUE, stageId = stage.id
                )
            }
            StageEngine.TYPE_KNOCKOUT -> {
                val pairs = participants.crossPairs
                val ties = if (pairs != null && pairs.size * 2 == teams.size && pairs.size >= 2) {
                    StageEngine.firstRoundFromPairs(pairs)
                } else {
                    StageEngine.firstRoundFromSeeds(teams)
                }
                knockoutMatches(season.id, stage, ties, ties.size * 2, baseRound)
            }
            else -> error("Tipo de fase desconhecido: ${stage.type}")
        }
        database.matchDao().insertAll(matches)
        val played = matches.count { it.status != STATUS_BYE }
        return AdvanceResult("Fase \"${stage.name}\" gerada: $played partidas.", createdMatches = played)
    }

    private suspend fun generateNextKnockoutRound(
        database: WinnerDatabase,
        season: Season,
        stage: CompetitionStage,
        round: KnockoutRound
    ): AdvanceResult {
        val ties = StageEngine.nextRound(round.winners)
        val baseRound = (database.matchDao().maxRound(season.id) ?: 0) + 1
        val matches = knockoutMatches(season.id, stage, ties, ties.size * 2, baseRound)
        database.matchDao().insertAll(matches)
        val label = StageEngine.roundLabel(ties.size * 2)
        return AdvanceResult("$label gerada: ${matches.size} partidas.", createdMatches = matches.size)
    }

    private fun knockoutMatches(seasonId: Long, stage: CompetitionStage, ties: List<TieDraw>, teamsInRound: Int, baseRound: Int): List<Match> {
        val key = "$KO_PREFIX$teamsInRound"
        val twoLegs = stage.homeAway && !(teamsInRound == 2 && stage.singleFinal)
        return ties.flatMap { tie ->
            val b = tie.teamB
            when {
                b == null -> listOf(
                    Match(seasonId = seasonId, homeTeamId = tie.teamA, awayTeamId = tie.teamA, round = baseRound, status = STATUS_BYE, stage = key, stageId = stage.id, tieNumber = tie.tieNumber)
                )
                twoLegs -> listOf(
                    Match(seasonId = seasonId, homeTeamId = tie.teamA, awayTeamId = b, round = baseRound, stage = key, stageId = stage.id, tieNumber = tie.tieNumber, leg = 1),
                    Match(seasonId = seasonId, homeTeamId = b, awayTeamId = tie.teamA, round = baseRound + 1, stage = key, stageId = stage.id, tieNumber = tie.tieNumber, leg = 2)
                )
                else -> listOf(
                    Match(seasonId = seasonId, homeTeamId = tie.teamA, awayTeamId = b, round = baseRound, stage = key, stageId = stage.id, tieNumber = tie.tieNumber, leg = 1)
                )
            }
        }
    }

    // ---------------------------------------------------------------- leitura de resultados

    private data class KnockoutRound(
        val teamsInRound: Int,
        val complete: Boolean,
        val winners: List<Long>,
        val pendingMessage: String
    )

    /** A rodada atual é a de menor número de equipes que já tem jogos gerados. */
    private fun currentRound(matches: List<Match>): KnockoutRound {
        val byRound = matches.groupBy { it.stage }
        val key = byRound.keys.minByOrNull { teamsOf(it) } ?: error("Mata-mata sem partidas.")
        val teamsInRound = teamsOf(key)
        val ties = byRound.getValue(key).groupBy { it.tieNumber }.toSortedMap()
        val winners = mutableListOf<Long>()
        var pending: String? = null
        for ((tieNumber, legs) in ties) {
            val bye = legs.firstOrNull { it.status == STATUS_BYE }
            if (bye != null) { winners += bye.homeTeamId; continue }
            val ordered = legs.sortedBy { it.leg }
            if (ordered.any { it.status != "FINALIZADA" || it.homeScore == null || it.awayScore == null }) {
                pending = "Registre os resultados de todos os jogos da fase ${StageEngine.roundLabel(teamsInRound)}."
                break
            }
            val teamA = ordered.first().homeTeamId
            val teamB = ordered.first().awayTeamId
            val outcome = StageEngine.resolveTie(
                teamA, teamB,
                ordered.map { LegResult(it.homeTeamId, it.awayTeamId, it.homeScore ?: 0, it.awayScore ?: 0, it.homePenalties, it.awayPenalties) }
            )
            val winner = outcome.winnerId
            if (winner == null) {
                pending = "Confronto $tieNumber (${StageEngine.roundLabel(teamsInRound)}) empatado: informe os pênaltis na última partida."
                break
            }
            winners += winner
        }
        return KnockoutRound(teamsInRound, pending == null, winners, pending ?: "")
    }

    private fun teamsOf(stageKey: String): Int = stageKey.removePrefix(KO_PREFIX).toIntOrNull() ?: Int.MAX_VALUE

    private fun qualified(stage: CompetitionStage, matches: List<Match>, competition: Competition): Resolved {
        fun table(ms: List<Match>): List<StandingRow> = StandingsCalculator.calculate(
            ms.flatMap { listOf(it.homeTeamId, it.awayTeamId) }.distinct(), ms,
            competition.pointsWin, competition.pointsDraw, competition.pointsLoss
        )
        return when (stage.type) {
            StageEngine.TYPE_GROUPS -> {
                val tables = matches.groupBy { it.groupName ?: "?" }.toSortedMap().mapValues { table(it.value) }
                val advance = if (stage.advance > 0) stage.advance else 1
                val q = StageEngine.qualifyFromGroups(tables, advance)
                Resolved(q.seeded, q.crossPairs)
            }
            else -> {
                val rows = table(matches)
                val limited = if (stage.advance > 0) rows.take(stage.advance) else rows
                Resolved(limited.map { it.teamId }, null)
            }
        }
    }
}
