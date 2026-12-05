package com.starknova.winner.domain.transfer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferNegotiationPolicyTest {

    @Test
    fun draftCanBeSubmitted() {
        assertTrue(
            TransferNegotiationPolicy.canTransition(
                NegotiationStatus.DRAFT,
                NegotiationStatus.SUBMITTED
            )
        )
    }

    @Test
    fun completedNegotiationIsTerminal() {
        assertTrue(
            TransferNegotiationPolicy.allowedNextStatuses(NegotiationStatus.COMPLETED).isEmpty()
        )
        assertFalse(
            TransferNegotiationPolicy.canTransition(
                NegotiationStatus.COMPLETED,
                NegotiationStatus.DRAFT
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidTransitionIsRejected() {
        TransferNegotiationPolicy.transition(
            NegotiationStatus.DRAFT,
            NegotiationStatus.COMPLETED
        )
    }

    @Test
    fun validTransitionReturnsNewStatus() {
        assertEquals(
            NegotiationStatus.UNDER_REVIEW,
            TransferNegotiationPolicy.transition(
                NegotiationStatus.SUBMITTED,
                NegotiationStatus.UNDER_REVIEW
            )
        )
    }

    @Test
    fun installmentPlanMustMatchFixedFee() {
        val terms = TransferFeeTerms(
            fixedFee = TransferMoney(10_000, "EUR"),
            installments = listOf(
                TransferInstallment(TransferMoney(4_000, "EUR"), 1_800_000_000_000),
                TransferInstallment(TransferMoney(6_000, "EUR"), 1_802_000_000_000)
            )
        )
        assertEquals(10_000, terms.installments.sumOf { it.amount.amountMinor })
    }

    @Test(expected = IllegalArgumentException::class)
    fun installmentPlanCannotExceedFixedFee() {
        TransferFeeTerms(
            fixedFee = TransferMoney(10_000, "EUR"),
            installments = listOf(
                TransferInstallment(TransferMoney(11_000, "EUR"), 1_800_000_000_000)
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun freeAgentMustNotHaveOriginClub() {
        TransferOfferDraft(
            playerId = 1,
            fromTeamId = 12,
            toTeamId = 20,
            transferType = TransferType.FREE_AGENT,
            feeTerms = TransferFeeTerms(TransferMoney(0, "EUR"))
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun contractMustEndAfterItStarts() {
        ContractOfferTerms(
            salary = TransferMoney(100_000, "EUR"),
            salaryPeriod = SalaryPeriod.MONTHLY,
            contractStartEpochMillis = 2_000,
            contractEndEpochMillis = 2_000,
            signingBonus = TransferMoney(0, "EUR")
        )
    }
}
