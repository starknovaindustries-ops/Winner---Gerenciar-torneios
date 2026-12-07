package com.starknova.winner.data

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Canonical FIFL affiliation tree and the nine competitions managed by FFB/FFN/FFS.
 * IDs 2..6 are reserved for these organizations; the legacy default federation (ID 1)
 * is intentionally preserved.
 */
object FiflDatabaseSeed {
    data class CompetitionSeed(val name: String, val format: String, val category: String, val federationId: Long)

    val competitions = listOf(
        CompetitionSeed("Supercopa dos Campeões", "COPA", "SUPERCOPA", 4),
        CompetitionSeed("Liga Nordeste", "LIGA", "LIGA", 5),
        CompetitionSeed("Copa do Nordeste", "COPA", "COPA", 5),
        CompetitionSeed("Liga Norte", "LIGA", "LIGA", 5),
        CompetitionSeed("Copa Norte", "COPA", "COPA", 5),
        CompetitionSeed("Liga Sudeste", "LIGA", "LIGA", 6),
        CompetitionSeed("Copa Sudeste", "COPA", "COPA", 6),
        CompetitionSeed("Liga Sul", "LIGA", "LIGA", 6),
        CompetitionSeed("Copa Sul", "COPA", "COPA", 6)
    )

    fun seed(db: SupportSQLiteDatabase) {
        db.execSQL("INSERT OR IGNORE INTO federations (id, name, country, logoUri, isDefault, code, parentFederationId, organizationLevel) VALUES (2, 'Federação Internacional Futebol League', 'INT', NULL, 0, 'FIFL', NULL, 0)")
        db.execSQL("INSERT OR IGNORE INTO federations (id, name, country, logoUri, isDefault, code, parentFederationId, organizationLevel) VALUES (3, 'Federação Futebol Sul-americana', 'SAM', NULL, 0, 'FFSA', 2, 1)")
        db.execSQL("INSERT OR IGNORE INTO federations (id, name, country, logoUri, isDefault, code, parentFederationId, organizationLevel) VALUES (4, 'Federação Futebol Brasileiro', 'BR', NULL, 0, 'FFB', 3, 2)")
        db.execSQL("INSERT OR IGNORE INTO federations (id, name, country, logoUri, isDefault, code, parentFederationId, organizationLevel) VALUES (5, 'Federação Futebol Nordeste', 'BR', NULL, 0, 'FFN', 4, 3)")
        db.execSQL("INSERT OR IGNORE INTO federations (id, name, country, logoUri, isDefault, code, parentFederationId, organizationLevel) VALUES (6, 'Federação Futebol Sudeste', 'BR', NULL, 0, 'FFS', 4, 3)")

        competitions.forEach { item ->
            db.execSQL(
                """INSERT INTO competitions (name, format, pointsWin, pointsDraw, pointsLoss, federationId, logoUri, competitionCategory)
                   SELECT ?, ?, 3, 1, 0, ?, NULL, ?
                   WHERE NOT EXISTS (SELECT 1 FROM competitions WHERE name = ?)""",
                arrayOf(item.name, item.format, item.federationId, item.category, item.name)
            )
        }

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS supercup_qualifications (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, slotType TEXT NOT NULL, sourceCompetitionId INTEGER NOT NULL, sourceSeasonId INTEGER NOT NULL, teamId INTEGER NOT NULL, supercupCompetitionId INTEGER NOT NULL)"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_supercup_qualifications_slotType ON supercup_qualifications(slotType)")
    }
}
