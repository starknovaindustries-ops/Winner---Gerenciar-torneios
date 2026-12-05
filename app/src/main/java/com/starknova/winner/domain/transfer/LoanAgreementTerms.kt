package com.starknova.winner.domain.transfer

enum class LoanPurchaseClauseType {
    NONE,
    OPTION,
    OBLIGATION_ON_CONDITION
}

/**
 * Commercial terms for a temporary move.
 * Wage shares are expressed in basis points (10,000 = 100%).
 */
data class LoanAgreementTerms(
    val loanFee: TransferMoney,
    val loanStartEpochMillis: Long,
    val loanEndEpochMillis: Long,
    val parentClubWageShareBasisPoints: Int,
    val borrowingClubWageShareBasisPoints: Int,
    val purchaseClauseType: LoanPurchaseClauseType = LoanPurchaseClauseType.NONE,
    val purchaseFee: TransferMoney? = null,
    val purchaseConditionKey: String? = null
) {
    init {
        require(loanStartEpochMillis > 0) { "O início do empréstimo é obrigatório." }
        require(loanEndEpochMillis > loanStartEpochMillis) {
            "O fim do empréstimo deve ser posterior ao início."
        }
        require(parentClubWageShareBasisPoints in 0..10_000) {
            "A participação salarial do clube de origem deve estar entre 0% e 100%."
        }
        require(borrowingClubWageShareBasisPoints in 0..10_000) {
            "A participação salarial do clube de destino deve estar entre 0% e 100%."
        }
        require(
            parentClubWageShareBasisPoints + borrowingClubWageShareBasisPoints == 10_000
        ) {
            "A divisão do salário entre os clubes deve totalizar 100%."
        }
        when (purchaseClauseType) {
            LoanPurchaseClauseType.NONE -> {
                require(purchaseFee == null && purchaseConditionKey == null) {
                    "Empréstimo sem cláusula de compra não pode ter preço ou condição."
                }
            }
            LoanPurchaseClauseType.OPTION -> {
                require(purchaseFee != null && purchaseFee.amountMinor > 0) {
                    "A opção de compra exige um preço maior que zero."
                }
                require(purchaseConditionKey == null) {
                    "Opção de compra não deve possuir condição obrigatória."
                }
            }
            LoanPurchaseClauseType.OBLIGATION_ON_CONDITION -> {
                require(purchaseFee != null && purchaseFee.amountMinor > 0) {
                    "A obrigação de compra exige um preço maior que zero."
                }
                require(!purchaseConditionKey.isNullOrBlank()) {
                    "A condição da obrigação de compra é obrigatória."
                }
            }
        }
        require(purchaseFee == null || purchaseFee.currencyCode == loanFee.currencyCode) {
            "A taxa de compra deve usar a mesma moeda da taxa de empréstimo."
        }
    }
}
