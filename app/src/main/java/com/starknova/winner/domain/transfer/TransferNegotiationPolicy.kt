package com.starknova.winner.domain.transfer

/**
 * Explicit state machine for club-to-club and player-contract negotiations.
 * The caller is responsible for persisting the returned state transactionally.
 */
object TransferNegotiationPolicy {

    private val allowedTransitions = mapOf(
        NegotiationStatus.DRAFT to setOf(
            NegotiationStatus.SUBMITTED,
            NegotiationStatus.WITHDRAWN,
            NegotiationStatus.CANCELLED
        ),
        NegotiationStatus.SUBMITTED to setOf(
            NegotiationStatus.UNDER_REVIEW,
            NegotiationStatus.COUNTER_OFFERED,
            NegotiationStatus.REJECTED,
            NegotiationStatus.WITHDRAWN,
            NegotiationStatus.EXPIRED
        ),
        NegotiationStatus.UNDER_REVIEW to setOf(
            NegotiationStatus.COUNTER_OFFERED,
            NegotiationStatus.CLUBS_AGREED,
            NegotiationStatus.REJECTED,
            NegotiationStatus.WITHDRAWN,
            NegotiationStatus.EXPIRED
        ),
        NegotiationStatus.COUNTER_OFFERED to setOf(
            NegotiationStatus.UNDER_REVIEW,
            NegotiationStatus.CLUBS_AGREED,
            NegotiationStatus.REJECTED,
            NegotiationStatus.WITHDRAWN,
            NegotiationStatus.EXPIRED
        ),
        NegotiationStatus.CLUBS_AGREED to setOf(
            NegotiationStatus.PLAYER_NEGOTIATION,
            NegotiationStatus.CANCELLED,
            NegotiationStatus.EXPIRED
        ),
        NegotiationStatus.PLAYER_NEGOTIATION to setOf(
            NegotiationStatus.PENDING_REGISTRATION,
            NegotiationStatus.REJECTED,
            NegotiationStatus.WITHDRAWN,
            NegotiationStatus.EXPIRED
        ),
        NegotiationStatus.PENDING_REGISTRATION to setOf(
            NegotiationStatus.COMPLETED,
            NegotiationStatus.CANCELLED
        )
    )

    fun canTransition(
        current: NegotiationStatus,
        next: NegotiationStatus
    ): Boolean = next in allowedTransitions[current].orEmpty()

    fun transition(
        current: NegotiationStatus,
        next: NegotiationStatus
    ): NegotiationStatus {
        require(canTransition(current, next)) {
            "Transição de negociação inválida: $current -> $next."
        }
        return next
    }

    fun allowedNextStatuses(current: NegotiationStatus): Set<NegotiationStatus> =
        allowedTransitions[current].orEmpty()
}
