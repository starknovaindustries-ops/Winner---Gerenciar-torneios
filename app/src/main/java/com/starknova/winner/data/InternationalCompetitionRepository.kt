package com.starknova.winner.data

import androidx.room.withTransaction
import com.starknova.winner.domain.GroupTeamStanding
import com.starknova.winner.domain.InternationalCompetitionEngine
import com.starknova.winner.domain.InternationalMatchPlan
import kotlinx.coroutines.flow.Flow

class InternationalCompetitionRepository(private val database: WinnerDatabase) {
    suspend fun createCompetition(
        competition: InternationalCompetition,
        groups: Map<String, List<Long>>
    ): Long = database.withTransaction {
        require(groups.isNotEmpty())
        require(competition.teamsPerGroup >= 2)
        require(competition.qualifiersPerGroup == 2) { "Esta versão gera dois classificados por grupo." }
        require(competition.knockoutLegs in 1..2)
        val allTeams = groups.values.flatten()
        require(allTeams.size == allTeams.distinct().size) { "Uma seleção não pode estar em dois grupos." }
        allTeams.forEach { teamId -> require(database.nationalTeamDao().getNationalTeam(teamId) != null) { "Seleção não encontrada: " + teamId } }
        require(groups.values.all { it.size in 2..competition.teamsPerGroup }) {
            "Quantidade de seleções inválida para o tamanho dos grupos."
        }
        val competitionId = database.internationalCompetitionDao().insertCompetition(competition)
        val entries = groups.flatMap { (groupCode, teamIds) ->
            require(groupCode.isNotBlank())
            teamIds.mapIndexed { index, teamId ->
                InternationalCompetitionEntry(
                    competitionId = competitionId,
                    nationalTeamId = teamId,
                    groupCode = groupCode,
                    seed = index + 1
                )
            }
        }
        database.internationalCompetitionDao().insertEntries(entries)
        competitionId
    }

    fun observeMatches(competitionId: Long): Flow<List<InternationalCompetitionMatch>> =
        database.internationalCompetitionDao().observeMatches(competitionId)

    suspend fun generateQualifyingStage(competitionId: Long, pools: Map<String, List<Long>>): Int =
        database.withTransaction {
            val competition = requireNotNull(database.internationalCompetitionDao().getCompetition(competitionId)) {
                "Competição internacional não encontrada."
            }
            val plans = InternationalCompetitionEngine.generateQualifyingStage(
                pools, competition.doubleRoundGroupStage
            )
            persistStage(competitionId, "QUALIFYING", plans)
            plans.size
        }

    suspend fun generateGroupStage(competitionId: Long): Int = database.withTransaction {
        val competition = requireNotNull(database.internationalCompetitionDao().getCompetition(competitionId)) {
            "Competição internacional não encontrada."
        }
        val groups = database.internationalCompetitionDao().getEntries(competitionId)
            .groupBy { it.groupCode }
            .mapValues { (_, entries) -> entries.map { it.nationalTeamId } }
        val plans = InternationalCompetitionEngine.generateGroupStage(groups, competition.doubleRoundGroupStage)
        persistStage(competitionId, "GROUP", plans)
        plans.size
    }

    suspend fun generateKnockoutOpeningRound(
        competitionId: Long,
        standings: List<GroupTeamStanding>,
        stage: String
    ): Int = database.withTransaction {
        requireNotNull(database.internationalCompetitionDao().getCompetition(competitionId)) {
            "Competição internacional não encontrada."
        }
        val plans = InternationalCompetitionEngine.generateKnockoutOpeningRound(standings, stage)
        persistStage(competitionId, stage, plans)
        plans.size
    }

    private suspend fun persistStage(
        competitionId: Long,
        stage: String,
        plans: List<InternationalMatchPlan>
    ) {
        val dao = database.internationalCompetitionDao()
        dao.deleteStage(competitionId, stage)
        dao.insertMatches(plans.map { plan ->
            InternationalCompetitionMatch(
                competitionId = competitionId,
                stage = plan.stage,
                groupCode = plan.groupCode,
                matchday = plan.matchday,
                homeNationalTeamId = plan.homeNationalTeamId,
                awayNationalTeamId = plan.awayNationalTeamId,
                tieId = plan.tieId,
                legNumber = plan.legNumber
            )
        })
    }
}

class InternationalCareerStatsRepository(private val database: WinnerDatabase) {
    /** Counts only recorded appearances; callups without an appearance add no statistics. */
    fun observeCareerByNationalTeam(playerId: Long): Flow<List<InternationalCareerStats>> =
        database.internationalCareerStatsDao().observeByNationalTeam(playerId)
}
