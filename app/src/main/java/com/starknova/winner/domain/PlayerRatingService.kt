package com.starknova.winner.domain

import com.starknova.winner.data.WinnerDatabase

/**
 * WINNER player rating calculator.
 * Imported OVR is kept untouched; calculated OVR is stored separately.
 * Current neutral formula: arithmetic mean of PAC, SHO, PAS, DRI, DEF and PHY.
 * Position-specific weights can be introduced as a versioned formula later.
 */
object PlayerRatingService {
    data class Attributes(
        val pace: Int,
        val shooting: Int,
        val passing: Int,
        val dribbling: Int,
        val defending: Int,
        val physical: Int
    ) {
        fun validate() {
            listOf(pace, shooting, passing, dribbling, defending, physical)
                .forEach { require(it in 1..99) { "Todos os atributos devem estar entre 1 e 99." } }
        }

        fun calculateOverall(): Int {
            validate()
            return ((pace + shooting + passing + dribbling + defending + physical) / 6.0)
                .let { kotlin.math.round(it).toInt() }
                .coerceIn(1, 99)
        }
    }

    suspend fun recalculate(database: WinnerDatabase, playerId: Long): Int {
        val player = database.playerDao().getById(playerId)
            ?: error("Jogador não encontrado.")
        val attributes = Attributes(
            player.pace, player.shooting, player.passing,
            player.dribbling, player.defending, player.physical
        )
        val calculated = attributes.calculateOverall()
        database.playerDao().updateAttributes(
            playerId, attributes.pace, attributes.shooting, attributes.passing,
            attributes.dribbling, attributes.defending, attributes.physical, calculated
        )
        return calculated
    }

    suspend fun saveAttributesAndRecalculate(
        database: WinnerDatabase,
        playerId: Long,
        attributes: Attributes
    ): Int {
        attributes.validate()
        database.playerDao().updateAttributes(
            playerId, attributes.pace, attributes.shooting, attributes.passing,
            attributes.dribbling, attributes.defending, attributes.physical,
            attributes.calculateOverall()
        )
        return attributes.calculateOverall()
    }
}
