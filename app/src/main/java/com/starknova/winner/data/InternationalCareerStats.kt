package com.starknova.winner.data

data class InternationalCareerStats(
    val nationalTeamId: Long,
    val nationalTeamName: String,
    val appearances: Long,
    val starts: Long,
    val minutesPlayed: Long,
    val goals: Long,
    val assists: Long,
    val yellowCards: Long,
    val redCards: Long,
    val averageRating: Double?
)
