package com.starknova.winner.domain

import androidx.room.withTransaction
import com.starknova.winner.data.*
import kotlinx.coroutines.flow.first

object LeagueCompetitionService {
    suspend fun generateRegularFixtures(database: WinnerDatabase, seasonId: Long): Int {
        return database.withTransaction {
            val season = database.seasonDao().getById(seasonId) ?: error("Temporada não encontrada.")
            val divisionId = season.divisionId ?: error("Esta temporada não está vinculada a uma divisão.")
            val division = database.leagueDivisionDao().getById(divisionId) ?: error("Divisão não encontrada.")
            val teamIds = database.competitionEntryDao().getForSeason(seasonId).map { it.teamId }.distinct()
            require(teamIds.size == division.clubsCount) {
                "A divisão exige exatamente ${division.clubsCount} clubes; esta temporada tem ${teamIds.size}."
            }
            require(database.matchDao().getByStage(seasonId, REGULAR).isEmpty()) {
                "O calendário desta temporada já foi gerado."
            }
            val fixtures = doubleRoundRobin(teamIds).map { (round, home, away) ->
                Match(seasonId = seasonId, homeTeamId = home, awayTeamId = away, round = round, stage = REGULAR)
            }
            val insertedIds = database.matchDao().insertAll(fixtures)
            val calendar = GlobalCalendarRepository(database)
            fixtures.zip(insertedIds).forEach { (fixture, id) ->
                calendar.onClubMatchSaved(fixture.copy(id = id))
            }
            fixtures.size
        }
    }

    suspend fun generatePlayoffSemifinals(database: WinnerDatabase, seasonId: Long): Int {
        return database.withTransaction {
            val season = database.seasonDao().getById(seasonId) ?: error("Temporada não encontrada.")
            val divisionId = season.divisionId ?: error("Temporada sem divisão vinculada.")
            val division = database.leagueDivisionDao().getById(divisionId) ?: error("Divisão não encontrada.")
            val regular = database.matchDao().regularForSeason(seasonId)
            val expectedRegularMatches = division.clubsCount * (division.clubsCount - 1)
            require(regular.size == expectedRegularMatches && regular.all { it.status == "FINALIZADA" }) {
                "Finalize todas as ${division.regularRounds} rodadas (${expectedRegularMatches} partidas) antes dos playoffs."
            }
            require(database.matchDao().getByStage(seasonId, SEMIFINAL).isEmpty()) { "As semifinais já foram geradas." }
            require(division.titlePlayoffSpots == 4) { "O formato atual exige quatro classificados para os playoffs." }
            val entries = database.competitionEntryDao().getForSeason(seasonId).map { it.teamId }
            val competition = database.competitionDao().observeAll().first().firstOrNull { it.id == season.competitionId }
            val table = StandingsCalculator.calculate(entries, regular, competition?.pointsWin ?: 3, competition?.pointsDraw ?: 1, competition?.pointsLoss ?: 0)
            require(table.size >= 4) { "São necessárias pelo menos quatro equipes." }
            val top = table.take(4)
            val round = division.regularRounds + 1
            val semis = listOf(
                Match(seasonId = seasonId, homeTeamId = top[0].teamId, awayTeamId = top[3].teamId, round = round, stage = SEMIFINAL),
                Match(seasonId = seasonId, homeTeamId = top[1].teamId, awayTeamId = top[2].teamId, round = round, stage = SEMIFINAL)
            )
            val insertedIds = database.matchDao().insertAll(semis)
            val calendar = GlobalCalendarRepository(database)
            semis.zip(insertedIds).forEach { (match, id) ->
                calendar.onClubMatchSaved(match.copy(id = id))
            }
            semis.size
        }
    }

    suspend fun generatePlayoffFinal(database: WinnerDatabase, seasonId: Long): Long {
        return database.withTransaction {
            val semis = database.matchDao().getByStage(seasonId, SEMIFINAL)
            require(semis.size == 2 && semis.all { it.status == "FINALIZADA" && it.homeScore != null && it.awayScore != null }) {
                "Registre os resultados das duas semifinais primeiro."
            }
            require(database.matchDao().getByStage(seasonId, FINAL).isEmpty()) { "A final já foi gerada." }
            fun winner(match: Match): Long = if (match.homeScore!! >= match.awayScore!!) match.homeTeamId else match.awayTeamId
            val finalMatch = Match(
                seasonId = seasonId,
                homeTeamId = winner(semis[0]),
                awayTeamId = winner(semis[1]),
                round = (semis.maxOfOrNull { it.round } ?: 19) + 1,
                stage = FINAL
            )
            val matchId = database.matchDao().insert(finalMatch)
            GlobalCalendarRepository(database).onClubMatchSaved(finalMatch.copy(id = matchId))
            matchId
        }
    }

    suspend fun applyPromotionRelegation(
        database: WinnerDatabase,
        federationId: Long,
        competitionId: Long,
        currentSeasonName: String,
        nextSeasonName: String
    ): Int {
        return database.withTransaction {
            require(currentSeasonName.isNotBlank() && nextSeasonName.isNotBlank() && currentSeasonName != nextSeasonName) {
                "Informe nomes diferentes para a temporada atual e a próxima."
            }
            val divisions = database.leagueDivisionDao().getForFederation(federationId).sortedBy { it.tier }
            require(divisions.size >= 2) { "A federação precisa ter pelo menos duas divisões." }
            val currentSeasons = divisions.associate { division ->
                val season = database.seasonDao().findDivisionSeason(competitionId, division.id, currentSeasonName)
                    ?: error("Falta criar a temporada $currentSeasonName para ${division.name}.")
                division.id to season
            }
            val tables = divisions.associate { division ->
                val season = currentSeasons.getValue(division.id)
                val entries = database.competitionEntryDao().getForSeason(season.id).map { it.teamId }
                require(entries.size == division.clubsCount) { "${division.name}: quantidade de clubes diferente do formato." }
                val regular = database.matchDao().regularForSeason(season.id)
                require(regular.size == division.clubsCount * (division.clubsCount - 1) && regular.all { it.status == "FINALIZADA" }) {
                    "${division.name}: finalize todas as partidas do campeonato antes de aplicar o acesso/rebaixamento."
                }
                val competition = database.competitionDao().observeAll().first().firstOrNull { it.id == competitionId }
                division.id to StandingsCalculator.calculate(entries, regular, competition?.pointsWin ?: 3, competition?.pointsDraw ?: 1, competition?.pointsLoss ?: 0)
            }
            divisions.forEach { division ->
                require(database.seasonDao().findDivisionSeason(competitionId, division.id, nextSeasonName) == null) {
                    "A próxima temporada já existe para ${division.name}."
                }
            }
            val newSeasonIds = mutableMapOf<Long, Long>()
            divisions.forEach { division ->
                val id = database.seasonDao().insert(
                    Season(competitionId = competitionId, name = nextSeasonName, divisionId = division.id)
                )
                newSeasonIds[division.id] = id
            }
            divisions.forEachIndexed { index, division ->
                val currentTable = tables.getValue(division.id)
                val currentIds = currentTable.map { it.teamId }.toMutableSet()
                val relegated = currentTable.takeLast(division.relegationSpots).map { it.teamId }.toSet()
                currentIds.removeAll(relegated)
                if (index < divisions.lastIndex) {
                    val lowerDivision = divisions[index + 1]
                    val promoted = tables.getValue(lowerDivision.id).take(lowerDivision.promotionSpots).map { it.teamId }
                    currentIds.addAll(promoted)
                }
                require(currentIds.size == division.clubsCount) {
                    "Movimentação inconsistente em ${division.name}: esperado ${division.clubsCount} clubes, calculado ${currentIds.size}."
                }
                database.competitionEntryDao().insertAll(
                    currentIds.map { CompetitionEntry(seasonId = newSeasonIds.getValue(division.id), teamId = it) }
                )
            }
            divisions.size
        }
    }

    private fun doubleRoundRobin(teamIds: List<Long>): List<Triple<Int, Long, Long>> {
        require(teamIds.size >= 2 && teamIds.size % 2 == 0) { "O número de clubes deve ser par e maior que um." }
        var rotation = teamIds
        val firstLeg = mutableListOf<Triple<Int, Long, Long>>()
        val rounds = teamIds.size - 1
        repeat(rounds) { roundIndex ->
            for (i in 0 until teamIds.size / 2) {
                val first = rotation[i]
                val second = rotation[teamIds.size - 1 - i]
                val (home, away) = if ((roundIndex + i) % 2 == 0) first to second else second to first
                firstLeg += Triple(roundIndex + 1, home, away)
            }
            rotation = listOf(rotation.first(), rotation.last()) + rotation.subList(1, rotation.lastIndex)
        }
        val secondLeg = firstLeg.map { (round, home, away) -> Triple(round + rounds, away, home) }
        return firstLeg + secondLeg
    }

    const val REGULAR = "REGULAR"
    const val SEMIFINAL = "PLAYOFF_SEMI"
    const val FINAL = "PLAYOFF_FINAL"
}
