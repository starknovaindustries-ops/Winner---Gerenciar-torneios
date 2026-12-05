package com.starknova.winner.domain.transfer

import androidx.room.withTransaction
import com.starknova.winner.data.LoanAgreement
import com.starknova.winner.data.PlayerContract
import com.starknova.winner.data.PlayerRegistration
import com.starknova.winner.data.PlayerTransfer
import com.starknova.winner.data.TransferOffer
import com.starknova.winner.data.TransferOfferRevision
import com.starknova.winner.data.WinnerDatabase

/**
 * Transactional persistence boundary. The active club remains represented only by PlayerRegistration.
 */
class TransferMarketRepository(private val database: WinnerDatabase) {
    suspend fun createOffer(offer: TransferOffer, initialRevision: TransferOfferRevision): Long =
        database.withTransaction {
            require(offer.playerId > 0 && offer.toTeamId > 0)
            require(offer.feeAmountMinor >= 0 && offer.currencyCode.matches(Regex("[A-Z]{3}")))
            require(offer.fromTeamId == null || offer.fromTeamId != offer.toTeamId)
            require((offer.transferType == "FREE_AGENT") == (offer.fromTeamId == null))
            require(initialRevision.revisionNumber == 1)
            require(initialRevision.feeAmountMinor == offer.feeAmountMinor && initialRevision.currencyCode == offer.currencyCode)
            val offerId = database.transferMarketDao().insertOffer(offer)
            database.transferMarketDao().insertRevision(initialRevision.copy(offerId = offerId))
            offerId
        }

    suspend fun addCounterOffer(revision: TransferOfferRevision): Long = database.withTransaction {
        require(revision.offerId > 0 && revision.revisionNumber > 1)
        val offer = requireNotNull(database.transferMarketDao().getOffer(revision.offerId)) {
            "Proposta não encontrada."
        }
        require(offer.status in setOf("SUBMITTED", "UNDER_REVIEW", "COUNTER_OFFERED"))
        require(revision.revisionNumber == marketRevisionNext(revision.offerId))
        require(revision.feeAmountMinor >= 0 && revision.currencyCode == offer.currencyCode)
        database.transferMarketDao().insertRevision(revision).also {
            check(database.transferMarketDao().updateOfferStatus(revision.offerId, "COUNTER_OFFERED", revision.createdAt) == 1)
        }
    }

    private suspend fun marketRevisionNext(offerId: Long): Int =
        database.transferMarketDao().latestRevisionNumber(offerId) + 1

    /**
     * Completes a transfer once. A retry returns the existing PlayerTransfer id.
     * All writes roll back together if any validation or insert fails.
     */
    suspend fun completeTransfer(
        offerId: Long,
        completedAt: Long,
        contract: PlayerContract? = null,
        loan: LoanAgreement? = null
    ): Long = database.withTransaction {
        val marketDao = database.transferMarketDao()
        val transferDao = database.transferDao()
        val offer = requireNotNull(marketDao.getOffer(offerId)) { "Proposta não encontrada." }

        if (offer.status == "COMPLETED") {
            return@withTransaction requireNotNull(transferDao.getByOfferId(offerId)) {
                "Proposta marcada como concluída sem histórico correspondente."
            }.id
        }
        require(offer.feeAmountMinor >= 0 && offer.currencyCode.matches(Regex("[A-Z]{3}")))
        require(offer.status == "PENDING_REGISTRATION") {
            "A proposta precisa estar aguardando registro para ser concluída."
        }
        require(completedAt > 0)
        require((offer.transferType == "LOAN") == (loan != null)) {
            "Acordo de empréstimo é obrigatório somente para propostas do tipo LOAN."
        }
        require((offer.transferType == "LOAN") == (contract == null)) {
            "Empréstimos mantêm o contrato no clube de origem; transferências definitivas exigem novo contrato."
        }
        require(contract == null || (contract.playerId == offer.playerId && contract.teamId == offer.toTeamId))

        val player = requireNotNull(database.playerDao().getById(offer.playerId)) { "Jogador não encontrado." }
        val current = database.registrationDao().currentForPlayer(offer.playerId)
        if (offer.fromTeamId == null) {
            require(current == null) { "O jogador foi marcado como livre, mas possui inscrição ativa." }
        } else {
            require(current?.teamId == offer.fromTeamId) { "O clube atual do jogador não corresponde à origem da proposta." }
        }

        if (loan != null) {
            require(loan.offerId == offerId && loan.playerId == offer.playerId)
            require(loan.parentClubId == offer.fromTeamId && loan.borrowingClubId == offer.toTeamId)
            require(loan.loanStartDate <= completedAt && loan.loanEndDate > completedAt)
            require(loan.currencyCode == offer.currencyCode && loan.loanFeeAmountMinor >= 0)
            require(loan.parentClubWageShareBasisPoints in 0..10_000)
            require(loan.borrowingClubWageShareBasisPoints in 0..10_000)
            require(loan.parentClubWageShareBasisPoints + loan.borrowingClubWageShareBasisPoints == 10_000)
            require(loan.purchaseFeeAmountMinor == null || loan.purchaseFeeAmountMinor > 0)
            marketDao.insertLoanAgreement(loan.copy(status = "ACTIVE", createdAt = completedAt))
        }
        if (contract != null) {
            require(contract.startDate <= contract.endDate && contract.startDate > 0)
            require(contract.salaryAmountMinor > 0 && contract.signingBonusMinor >= 0)
            require(contract.currencyCode.matches(Regex("[A-Z]{3}")) && contract.currencyCode == offer.currencyCode)
            require(contract.agentCommissionBasisPoints in 0..10_000)
            require(contract.releaseClauseAmountMinor == null || contract.releaseClauseAmountMinor > 0)
            marketDao.insertContract(contract.copy(status = "ACTIVE", createdAt = completedAt))
        }

        if (current != null) {
            database.registrationDao().closeCurrentRegistration(offer.playerId, completedAt)
        }
        database.registrationDao().insert(
            PlayerRegistration(
                playerId = offer.playerId,
                teamId = offer.toTeamId,
                startDate = completedAt,
                registrationType = if (loan != null) "EMPRESTIMO" else "CONTRATO"
            )
        )
        val legacyFeeEur = if (offer.currencyCode == "EUR") offer.feeAmountMinor / 100 else 0L
        val transferId = transferDao.insert(
            PlayerTransfer(
                playerId = player.id,
                fromTeamId = offer.fromTeamId,
                toTeamId = offer.toTeamId,
                transferType = offer.transferType,
                transferDate = completedAt,
                notes = "Operação WINNER #$offerId",
                feeEur = legacyFeeEur,
                transferOfferId = offerId
            )
        )
        check(marketDao.updateOfferStatus(offerId, "COMPLETED", completedAt) == 1) {
            "Não foi possível atualizar o estado da proposta."
        }
        transferId
    }
}
