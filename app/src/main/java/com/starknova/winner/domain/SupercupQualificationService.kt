package com.starknova.winner.domain

import androidx.room.withTransaction
import com.starknova.winner.data.SupercupQualification
import com.starknova.winner.data.WinnerDatabase

/**
 * The Supercopa has exactly two qualification slots:
 * one champion selected from a league and one champion selected from a cup.
 */
object SupercupQualificationRules {
    const val LEAGUE_SLOT = "LIGAS"
    const val CUP_SLOT = "COPAS"
    const val REQUIRED_SLOTS_PER_CATEGORY = 1

    fun slotForCategory(category: String): String? = when (category.uppercase()) {
        "LIGA" -> LEAGUE_SLOT
        "COPA" -> CUP_SLOT
        else -> null
    }
}

class SupercupQualificationService(private val database: WinnerDatabase) {
    suspend fun registerChampion(sourceCompetitionId: Long, sourceSeasonId: Long, championTeamId: Long): String {
        return database.withTransaction {
            val source = database.competitionDao().getById(sourceCompetitionId)
                ?: error("Competição de origem não encontrada.")
            val slot = SupercupQualificationRules.slotForCategory(source.competitionCategory)
                ?: error("A Supercopa não pode classificar a si própria.")
            val season = database.seasonDao().getById(sourceSeasonId)
                ?: error("Temporada de origem não encontrada.")
            require(season.competitionId == source.id) { "A temporada não pertence à competição selecionada." }
            require(database.competitionEntryDao().getForSeason(sourceSeasonId).any { it.teamId == championTeamId }) {
                "O campeão precisa estar inscrito na temporada de origem."
            }
            val supercup = database.competitionDao().getByCategory("SUPERCOPA")
                ?: error("Supercopa dos Campeões não cadastrada.")
            database.supercupQualificationDao().replace(
                SupercupQualification(
                    slotType = slot,
                    sourceCompetitionId = source.id,
                    sourceSeasonId = sourceSeasonId,
                    teamId = championTeamId,
                    supercupCompetitionId = supercup.id
                )
            )
            slot
        }
    }
}
