package com.starknova.winner.domain.selection

import androidx.room.withTransaction
import com.starknova.winner.data.NationalTeamCallup
import com.starknova.winner.data.NationalTeamCallupEvent
import com.starknova.winner.data.NationalTeamCampaign
import com.starknova.winner.data.WinnerDatabase

class NationalTeamManagementRepository(private val database: WinnerDatabase) {
    suspend fun createCampaign(campaign: NationalTeamCampaign): Long = database.withTransaction {
        requireNotNull(database.nationalTeamDao().getNationalTeam(campaign.nationalTeamId)) {
            "Seleção não encontrada."
        }
        require(campaign.name.isNotBlank())
        require(campaign.rosterLimit in 1..60)
        require(campaign.goalkeeperLimit in 0..campaign.rosterLimit)
        require(
            campaign.windowStartEpochMillis == null ||
                campaign.windowEndEpochMillis == null ||
                campaign.windowStartEpochMillis <= campaign.windowEndEpochMillis
        )
        database.nationalTeamDao().insertCampaign(campaign)
    }

    suspend fun generateShortlist(
        campaignId: Long,
        playerIds: List<Long>,
        rules: NationalTeamSelectionRules,
        createdAtEpochMillis: Long
    ): SelectionRecommendation = database.withTransaction {
        require(playerIds.distinct().size == playerIds.size) { "A lista de observação contém jogadores duplicados." }
        val dao = database.nationalTeamDao()
        val campaign = requireNotNull(dao.getCampaign(campaignId)) { "Campanha de seleção não encontrada." }
        val nationalTeam = requireNotNull(dao.getNationalTeam(campaign.nationalTeamId)) { "Seleção não encontrada." }
        require(campaign.status == "DRAFT")
        require(dao.countCallups(campaignId) == 0) { "A campanha já possui uma pré-lista." }
        require(rules.countryCode == nationalTeam.countryCode)
        require(rules.rosterLimit == campaign.rosterLimit)
        require(rules.goalkeeperLimit == campaign.goalkeeperLimit)
        val requiredGender = when (nationalTeam.teamCategory) {
            "MEN" -> "M"
            "WOMEN" -> "F"
            else -> null
        }
        require(rules.requiredGender == requiredGender) { "A regra de gênero precisa corresponder à categoria da seleção." }

        val candidates = playerIds.map { playerId ->
            val player = requireNotNull(database.playerDao().getById(playerId)) {
                "Jogador $playerId não encontrado."
            }
            val nationalities = dao.getPlayerNationalities(playerId).map {
                NationalEligibility(it.countryCode, it.eligibilityStatus, it.sportingSwitchStatus)
            }
            val unavailable = dao.getAvailability(playerId, rules.referenceDateEpochMillis)
                .map { it.availabilityType }.toSet()
            SelectionCandidate(
                playerId = player.id,
                name = player.name,
                position = player.position,
                overall = player.overallCalculated ?: player.overall,
                birthDateEpochMillis = player.birthDateEpochMillis,
                nationalities = nationalities,
                gender = player.gender,
                activeUnavailability = unavailable
            )
        }

        val recommendation = NationalTeamSelectionEngine.recommend(candidates, rules)
        recommendation.selectedPlayerIds.forEach { playerId ->
            val callupId = dao.insertCallup(
                NationalTeamCallup(
                    campaignId = campaignId,
                    playerId = playerId,
                    status = "SHORTLISTED",
                    squadStage = "LONG_LIST",
                    calledAtEpochMillis = createdAtEpochMillis
                )
            )
            dao.insertCallupEvent(
                NationalTeamCallupEvent(
                    callupId = callupId,
                    eventType = "RECOMMENDED",
                    newStatus = "SHORTLISTED",
                    reason = "Recomendação automática; decisão final permanece com a comissão técnica.",
                    actor = "SELECTION_ENGINE",
                    occurredAtEpochMillis = createdAtEpochMillis
                )
            )
        }
        check(dao.updateCampaignStatus(campaignId, "SHORTLIST") == 1)
        recommendation
    }

    suspend fun transitionCallup(
        campaignId: Long,
        playerId: Long,
        newStatus: String,
        reason: String,
        occurredAtEpochMillis: Long,
        actor: String = "MANAGER"
    ) = database.withTransaction {
        val dao = database.nationalTeamDao()
        val callup = requireNotNull(dao.getCallup(campaignId, playerId)) { "Jogador não está nesta pré-lista." }
        NationalTeamCallupPolicy.requireTransition(callup.status, newStatus)
        check(dao.updateCallupStatus(callup.id, newStatus, occurredAtEpochMillis) == 1)
        dao.insertCallupEvent(
            NationalTeamCallupEvent(
                callupId = callup.id,
                eventType = "STATUS_CHANGED",
                previousStatus = callup.status,
                newStatus = newStatus,
                reason = reason,
                actor = actor,
                occurredAtEpochMillis = occurredAtEpochMillis
            )
        )
    }

    suspend fun confirmFinalSquad(
        campaignId: Long,
        playerIds: List<Long>,
        confirmedAtEpochMillis: Long
    ) = database.withTransaction {
        require(playerIds.distinct().size == playerIds.size) { "A convocação contém jogadores duplicados." }
        val dao = database.nationalTeamDao()
        val campaign = requireNotNull(dao.getCampaign(campaignId)) { "Campanha não encontrada." }
        require(campaign.status in setOf("SHORTLIST", "PRE_LIST_PUBLISHED"))
        require(playerIds.isNotEmpty() && playerIds.size <= campaign.rosterLimit) {
            "Quantidade de jogadores fora do limite da convocação."
        }
        val selectedPlayers = playerIds.map { id ->
            requireNotNull(database.playerDao().getById(id)) { "Jogador $id não encontrado." }
        }
        val goalkeeperCount = selectedPlayers.count {
            it.position.uppercase() in setOf("GK", "GOL", "GOLEIRO", "GOALKEEPER")
        }
        require(goalkeeperCount <= campaign.goalkeeperLimit) { "Limite de goleiros excedido." }
        require(campaign.goalkeeperLimit == 0 || goalkeeperCount > 0) { "A convocação final precisa incluir goleiro." }

        playerIds.forEach { playerId ->
            val callup = requireNotNull(dao.getCallup(campaignId, playerId)) {
                "Todos os jogadores precisam estar na pré-lista antes da convocação final."
            }
            var currentStatus = callup.status
            if (currentStatus == "SHORTLISTED") {
                NationalTeamCallupPolicy.requireTransition(currentStatus, "PRE_SELECTED")
                check(dao.updateCallupStatus(callup.id, "PRE_SELECTED", confirmedAtEpochMillis) == 1)
                dao.insertCallupEvent(
                    NationalTeamCallupEvent(
                        callupId = callup.id,
                        eventType = "PRE_SELECTED",
                        previousStatus = currentStatus,
                        newStatus = "PRE_SELECTED",
                        actor = "MANAGER",
                        occurredAtEpochMillis = confirmedAtEpochMillis
                    )
                )
                currentStatus = "PRE_SELECTED"
            }
            if (currentStatus == "PRE_SELECTED") {
                NationalTeamCallupPolicy.requireTransition(currentStatus, "CALLED_UP")
                check(dao.updateCallupStatus(callup.id, "CALLED_UP", confirmedAtEpochMillis) == 1)
                dao.insertCallupEvent(
                    NationalTeamCallupEvent(
                        callupId = callup.id,
                        eventType = "OFFICIAL_CALLUP",
                        previousStatus = currentStatus,
                        newStatus = "CALLED_UP",
                        actor = "MANAGER",
                        occurredAtEpochMillis = confirmedAtEpochMillis
                    )
                )
            } else {
                require(currentStatus == "CALLED_UP") { "Jogador não pode integrar a convocação final no estado $currentStatus." }
            }
            check(dao.updateCallupStage(callup.id, "FINAL") == 1)
        }
        check(dao.updateCampaignStatus(campaignId, "FINAL_SQUAD") == 1)
    }
}
