package com.starknova.winner.data

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Seeds the official FIFL affiliation tree and the nine competitions.
 * Existing federation IDs and records are never reassigned or overwritten.
 */
object FiflDatabaseSeed {
    data class CompetitionSeed(val name: String, val format: String, val category: String, val federationCode: String)

    val competitions = listOf(
        CompetitionSeed("Supercopa dos Campeões", "COPA", "SUPERCOPA", "FFB"),
        CompetitionSeed("Liga Nordeste", "LIGA", "LIGA", "FFN"),
        CompetitionSeed("Copa do Nordeste", "COPA", "COPA", "FFN"),
        CompetitionSeed("Liga Norte", "LIGA", "LIGA", "FFN"),
        CompetitionSeed("Copa Norte", "COPA", "COPA", "FFN"),
        CompetitionSeed("Liga Sudeste", "LIGA", "LIGA", "FFS"),
        CompetitionSeed("Copa Sudeste", "COPA", "COPA", "FFS"),
        CompetitionSeed("Liga Sul", "LIGA", "LIGA", "FFS"),
        CompetitionSeed("Copa Sul", "COPA", "COPA", "FFS")
    )

    fun seed(db: SupportSQLiteDatabase) {
        val fiflId = ensureFederation(db, "FIFL", "Federação Internacional Futebol League", "INT", null, 0)
        val ffsaId = ensureFederation(db, "FFSA", "Federação Futebol Sul-americana", "SAM", fiflId, 1)
        val ffbId = ensureFederation(db, "FFB", "Federação Futebol Brasileiro", "BR", ffsaId, 2)
        val ffnId = ensureFederation(db, "FFN", "Federação Futebol Nordeste", "BR", ffbId, 3)
        val ffsId = ensureFederation(db, "FFS", "Federação Futebol Sudeste", "BR", ffbId, 3)
        val federationIds = mapOf("FIFL" to fiflId, "FFSA" to ffsaId, "FFB" to ffbId, "FFN" to ffnId, "FFS" to ffsId)

        competitions.forEach { item ->
            db.execSQL(
                """INSERT INTO competitions (name, format, pointsWin, pointsDraw, pointsLoss, federationId, logoUri, competitionCategory)
                   SELECT ?, ?, 3, 1, 0, ?, NULL, ?
                   WHERE NOT EXISTS (SELECT 1 FROM competitions WHERE name = ?)""",
                arrayOf(item.name, item.format, federationIds.getValue(item.federationCode), item.category, item.name)
            )
            db.execSQL(
                "UPDATE competitions SET format = ?, federationId = ?, competitionCategory = ? WHERE name = ?",
                arrayOf(item.format, federationIds.getValue(item.federationCode), item.category, item.name)
            )
        }

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS supercup_qualifications (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, slotType TEXT NOT NULL, sourceCompetitionId INTEGER NOT NULL, sourceSeasonId INTEGER NOT NULL, teamId INTEGER NOT NULL, supercupCompetitionId INTEGER NOT NULL)"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_supercup_qualifications_slotType ON supercup_qualifications(slotType)")
    }

    internal fun ensureFederation(
        db: SupportSQLiteDatabase,
        code: String,
        name: String,
        country: String,
        parentId: Long?,
        level: Int
    ): Long {
        db.query("SELECT id FROM federations WHERE code = ?", arrayOf(code)).use { cursor ->
            if (cursor.moveToFirst()) return cursor.getLong(0)
        }
        db.execSQL(
            "INSERT INTO federations (name, country, logoUri, isDefault, code, parentFederationId, organizationLevel) VALUES (?, ?, NULL, 0, ?, ?, ?)",
            arrayOf(name, country, code, parentId, level)
        )
        db.query("SELECT id FROM federations WHERE code = ?", arrayOf(code)).use { cursor ->
            check(cursor.moveToFirst()) { "Falha ao cadastrar a federação $code." }
            return cursor.getLong(0)
        }
    }
}
