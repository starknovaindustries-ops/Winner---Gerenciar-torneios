package com.starknova.winner.domain

import com.starknova.winner.data.Match
import com.starknova.winner.data.WinnerDatabase
import java.util.Calendar
import kotlin.math.max
import kotlin.random.Random
import kotlinx.coroutines.flow.first

/**
 * Offline match engine: active squad average OVR drives team strength.
 * Clubs and national teams use the same squad registration model.
 */
object MatchSimulationService {
    data class Result(val homeGoals: Int, val awayGoals: Int, val homeOverall: Int, val awayOverall: Int)

    suspend fun teamOverall(database: WinnerDatabase, teamId: Long): Int =
        (database.registrationDao().averageOverall(teamId) ?: 60.0).toInt().coerceIn(1, 99)

    suspend fun simulate(database: WinnerDatabase, matchId: Long): Result {
        val match = database.matchDao().getById(matchId) ?: error("Partida não encontrada.")
        require(match.status != "FINALIZADA") { "Esta partida já tem resultado final." }
        val home = teamOverall(database, match.homeTeamId)
        val away = teamOverall(database, match.awayTeamId)
        val random = Random(match.id xor match.seasonId)
        val homeAdvantage = 1.10
        val relative = (home.toDouble() / max(1, away).toDouble()).coerceIn(0.65, 1.45)
        val homeExpected = (1.35 * relative * homeAdvantage).coerceIn(0.25, 3.4)
        val awayExpected = (1.25 / relative).coerceIn(0.20, 3.0)
        val result = Result(poisson(homeExpected, random), poisson(awayExpected, random), home, away)
        database.matchDao().recordResult(match.id, result.homeGoals, result.awayGoals)
        // Mata-mata: se o agregado terminou empatado, decide nos pênaltis.
        com.starknova.winner.domain.stages.CompetitionStageService.settleTie(database, match.id, random)
        return result
    }

    suspend fun scheduleSeason(database: WinnerDatabase, seasonId: Long, startDateMillis: Long, daysBetweenRounds: Int = 7): Int {
        require(daysBetweenRounds >= 1) { "O intervalo entre rodadas deve ser de pelo menos um dia." }
        val matches = database.matchDao().observeForSeason(seasonId)
        val snapshot = matches // flow is collected once below via first()
        val all = snapshot.first()
        val calendar = Calendar.getInstance()
        all.filter { it.kickoff == null }.groupBy { it.round }.forEach { (round, roundMatches) ->
            roundMatches.forEachIndexed { index, match ->
                calendar.timeInMillis = startDateMillis
                calendar.add(Calendar.DAY_OF_YEAR, (round - 1) * daysBetweenRounds + (index % 3))
                // Assign two kickoff slots while distributing games across the round window.
                calendar.set(Calendar.HOUR_OF_DAY, if (index % 2 == 0) 16 else 18)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
                database.matchDao().setKickoff(match.id, calendar.timeInMillis)
            }
        }
        return all.count { it.kickoff == null }
    }

    private fun poisson(lambda: Double, random: Random): Int {
        val limit = kotlin.math.exp(-lambda)
        var product = 1.0
        var count = 0
        do {
            count++
            product *= random.nextDouble()
        } while (product > limit && count < 12)
        return (count - 1).coerceIn(0, 8)
    }
}
