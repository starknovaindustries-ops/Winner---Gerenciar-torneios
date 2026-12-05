package com.starknova.winner.domain.transfer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferMarketRulesTest {

    @Test
    fun loanWageSharesMustCoverTheWholeSalary() {
        val terms = LoanAgreementTerms(
            loanFee = TransferMoney(0, "EUR"),
            loanStartEpochMillis = 1_800_000_000_000,
            loanEndEpochMillis = 1_810_000_000_000,
            parentClubWageShareBasisPoints = 2_500,
            borrowingClubWageShareBasisPoints = 7_500
        )
        assertTrue(terms.borrowingClubWageShareBasisPoints == 7_500)
    }

    @Test(expected = IllegalArgumentException::class)
    fun loanWageSharesCannotLeaveAnUnassignedPercentage() {
        LoanAgreementTerms(
            loanFee = TransferMoney(0, "EUR"),
            loanStartEpochMillis = 1_800_000_000_000,
            loanEndEpochMillis = 1_810_000_000_000,
            parentClubWageShareBasisPoints = 2_500,
            borrowingClubWageShareBasisPoints = 2_500
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun conditionalPurchaseObligationRequiresACondition() {
        LoanAgreementTerms(
            loanFee = TransferMoney(0, "EUR"),
            loanStartEpochMillis = 1_800_000_000_000,
            loanEndEpochMillis = 1_810_000_000_000,
            parentClubWageShareBasisPoints = 0,
            borrowingClubWageShareBasisPoints = 10_000,
            purchaseClauseType = LoanPurchaseClauseType.OBLIGATION_ON_CONDITION,
            purchaseFee = TransferMoney(5_000_000, "EUR")
        )
    }

    @Test
    fun transferWindowIncludesBothBoundaryInstants() {
        val window = TransferWindow(1_800_000, 1_900_000)
        assertTrue(TransferWindowPolicy.isOpen(window, 1_800_000))
        assertTrue(TransferWindowPolicy.isOpen(window, 1_900_000))
        assertFalse(TransferWindowPolicy.isOpen(window, 1_900_001))
    }

    @Test(expected = IllegalArgumentException::class)
    fun registrationOutsideWindowIsRejected() {
        TransferWindowPolicy.requireOpen(
            TransferWindow(1_800_000, 1_900_000),
            1_900_001
        )
    }
}
