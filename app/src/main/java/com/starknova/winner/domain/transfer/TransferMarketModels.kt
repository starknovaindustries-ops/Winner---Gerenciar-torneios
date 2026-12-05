package com.starknova.winner.domain.transfer

/**
 * Domain-only models for the transfer market.
 *
 * These types deliberately do not depend on Room or Compose. Persistence adapters
 * can be added after the current database relationships and migration plan are reviewed.
 */
enum class TransferType {
    PERMANENT,
    LOAN,
    FREE_AGENT,
    PRE_CONTRACT,
    PLAYER_EXCHANGE,
    LOAN_RETURN
}

enum class NegotiationStatus {
    DRAFT,
    SUBMITTED,
    UNDER_REVIEW,
    COUNTER_OFFERED,
    CLUBS_AGREED,
    PLAYER_NEGOTIATION,
    PENDING_REGISTRATION,
    COMPLETED,
    REJECTED,
    WITHDRAWN,
    EXPIRED,
    CANCELLED
}

enum class SalaryPeriod {
    WEEKLY,
    MONTHLY,
    YEARLY
}

/** Monetary amounts are stored in minor units (for example, cents), never floating point. */
data class TransferMoney(
    val amountMinor: Long,
    val currencyCode: String
) {
    init {
        require(amountMinor >= 0) { "O valor monetário não pode ser negativo." }
        require(currencyCode.matches(Regex("[A-Z]{3}"))) {
            "A moeda deve usar um código de três letras maiúsculas."
        }
    }
}

data class TransferInstallment(
    val amount: TransferMoney,
    val dueAtEpochMillis: Long
) {
    init {
        require(dueAtEpochMillis > 0) { "A data de vencimento da parcela é obrigatória." }
    }
}

data class ConditionalTransferBonus(
    val triggerKey: String,
    val amount: TransferMoney,
    val description: String = ""
) {
    init {
        require(triggerKey.isNotBlank()) { "O evento que ativa o bônus é obrigatório." }
    }
}

/**
 * Financial terms offered between clubs.
 * Installments, when supplied, must account for the complete fixed fee.
 * Conditional bonuses and sell-on clauses are additional to that fixed fee.
 */
data class TransferFeeTerms(
    val fixedFee: TransferMoney,
    val installments: List<TransferInstallment> = emptyList(),
    val conditionalBonuses: List<ConditionalTransferBonus> = emptyList(),
    val sellOnPercentageBasisPoints: Int = 0
) {
    init {
        require(sellOnPercentageBasisPoints in 0..10_000) {
            "O percentual de venda futura deve estar entre 0% e 100%."
        }
        installments.forEach {
            require(it.amount.currencyCode == fixedFee.currencyCode) {
                "Todas as parcelas devem usar a moeda da taxa fixa."
            }
        }
        conditionalBonuses.forEach {
            require(it.amount.currencyCode == fixedFee.currencyCode) {
                "Todos os bônus devem usar a moeda da taxa fixa."
            }
        }
        if (installments.isNotEmpty()) {
            val installmentTotal = installments.fold(0L) { total, installment ->
                Math.addExact(total, installment.amount.amountMinor)
            }
            require(installmentTotal == fixedFee.amountMinor) {
                "A soma das parcelas deve corresponder exatamente à taxa fixa."
            }
        }
    }
}

data class ContractOfferTerms(
    val salary: TransferMoney,
    val salaryPeriod: SalaryPeriod,
    val contractStartEpochMillis: Long,
    val contractEndEpochMillis: Long,
    val signingBonus: TransferMoney,
    val agentCommissionBasisPoints: Int = 0,
    val releaseClause: TransferMoney? = null,
    val promisedSquadRole: String? = null
) {
    init {
        require(salary.amountMinor > 0) { "O salário oferecido deve ser maior que zero." }
        require(contractStartEpochMillis > 0) { "A data inicial do contrato é obrigatória." }
        require(contractEndEpochMillis > contractStartEpochMillis) {
            "O término do contrato deve ser posterior ao início."
        }
        require(signingBonus.currencyCode == salary.currencyCode) {
            "Luvas e salário devem usar a mesma moeda nesta versão."
        }
        require(releaseClause == null || releaseClause.currencyCode == salary.currencyCode) {
            "A cláusula de rescisão deve usar a mesma moeda do salário."
        }
        require(agentCommissionBasisPoints in 0..10_000) {
            "A comissão do agente deve estar entre 0% e 100%."
        }
        require(promisedSquadRole == null || promisedSquadRole.isNotBlank()) {
            "O papel prometido no elenco não pode ficar vazio."
        }
    }
}

data class TransferOfferDraft(
    val playerId: Long,
    val fromTeamId: Long?,
    val toTeamId: Long,
    val transferType: TransferType,
    val feeTerms: TransferFeeTerms
) {
    init {
        require(playerId > 0) { "Jogador inválido." }
        require(toTeamId > 0) { "Clube de destino inválido." }
        require(fromTeamId == null || fromTeamId > 0) { "Clube de origem inválido." }
        require(fromTeamId == null || fromTeamId != toTeamId) {
            "O clube de origem e o destino não podem ser iguais."
        }
        require(
            (transferType == TransferType.FREE_AGENT && fromTeamId == null) ||
                (transferType != TransferType.FREE_AGENT && fromTeamId != null)
        ) {
            "Jogador livre deve não possuir clube de origem; os demais tipos exigem origem."
        }
    }
}
