package com.starknova.winner.domain.selection

object NationalTeamCallupPolicy {
    private val transitions = mapOf(
        "SHORTLISTED" to setOf("PRE_SELECTED", "REMOVED"),
        "PRE_SELECTED" to setOf("CALLED_UP", "REMOVED"),
        "CALLED_UP" to setOf("ACCEPTED", "DECLINED", "INJURED", "SUSPENDED", "RELEASED", "REPLACED"),
        "ACCEPTED" to setOf("INJURED", "SUSPENDED", "RELEASED", "REPLACED"),
        "INJURED" to setOf("RELEASED", "REPLACED"),
        "SUSPENDED" to setOf("RELEASED", "REPLACED"),
        "DECLINED" to setOf("REPLACED"),
        "RELEASED" to emptySet(),
        "REPLACED" to emptySet(),
        "REMOVED" to emptySet()
    )

    fun canTransition(from: String, to: String): Boolean = to in transitions[from].orEmpty()

    fun requireTransition(from: String, to: String) {
        require(canTransition(from, to)) { "Transição de convocação inválida: $from -> $to." }
    }
}
