package com.starknova.winner.domain

import com.starknova.winner.data.Match

data class StandingRow(val teamId: Long, val played: Int = 0, val wins: Int = 0, val draws: Int = 0, val losses: Int = 0, val goalsFor: Int = 0, val goalsAgainst: Int = 0, val points: Int = 0) {
    val goalDifference: Int get() = goalsFor - goalsAgainst
}

object StandingsCalculator {
    fun calculate(teamIds: List<Long>, matches: List<Match>, pointsWin: Int = 3, pointsDraw: Int = 1, pointsLoss: Int = 0): List<StandingRow> {
        val table = teamIds.distinct().associateWith { StandingRow(it) }.toMutableMap()
        matches.filter { it.status == "FINALIZADA" && it.homeScore != null && it.awayScore != null }.forEach { match ->
            val hg = match.homeScore ?: return@forEach
            val ag = match.awayScore ?: return@forEach
            val home = table[match.homeTeamId] ?: StandingRow(match.homeTeamId)
            val away = table[match.awayTeamId] ?: StandingRow(match.awayTeamId)
            val homeWin = if (hg > ag) 1 else 0
            val awayWin = if (ag > hg) 1 else 0
            val draw = if (hg == ag) 1 else 0
            val hp = when { homeWin == 1 -> pointsWin; draw == 1 -> pointsDraw; else -> pointsLoss }
            val ap = when { awayWin == 1 -> pointsWin; draw == 1 -> pointsDraw; else -> pointsLoss }
            table[match.homeTeamId] = home.copy(played = home.played + 1, wins = home.wins + homeWin, draws = home.draws + draw, losses = home.losses + awayWin, goalsFor = home.goalsFor + hg, goalsAgainst = home.goalsAgainst + ag, points = home.points + hp)
            table[match.awayTeamId] = away.copy(played = away.played + 1, wins = away.wins + awayWin, draws = away.draws + draw, losses = away.losses + homeWin, goalsFor = away.goalsFor + ag, goalsAgainst = away.goalsAgainst + hg, points = away.points + ap)
        }
        return table.values.sortedWith(compareByDescending<StandingRow> { it.points }.thenByDescending { it.goalDifference }.thenByDescending { it.goalsFor }.thenBy { it.teamId })
    }
}
