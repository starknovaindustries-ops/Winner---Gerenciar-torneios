package com.starknova.winner.data

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Catálogo de competições do arquivo Competições_Clubes_1v.txt.
 * Cada competição já nasce com suas fases (grupos, liga ou mata-mata), editáveis depois.
 * O seed é idempotente: nada existente é renumerado, sobrescrito ou duplicado.
 */
object CompetitionCatalogSeed {
    data class FederationSeed(val code: String, val name: String, val country: String, val parentCode: String, val level: Int)
    data class StageSeed(
        val name: String,
        val type: String,
        val groupCount: Int = 0,
        val teamsPerGroup: Int = 0,
        val advance: Int = 0,
        val homeAway: Boolean = false,
        val singleFinal: Boolean = true
    )
    data class CompetitionSeed(val name: String, val format: String, val category: String, val federationCode: String, val stages: List<StageSeed>)

    const val CATEGORY_CONTINENTAL = "CONTINENTAL"
    const val CATEGORY_SUPERCOPA_CLUBES = "SUPERCOPA_CLUBES"

    private const val GROUPS = "GROUPS"
    private const val LEAGUE = "LEAGUE"
    private const val KNOCKOUT = "KNOCKOUT"

    private fun groups(count: Int, perGroup: Int, advance: Int, homeAway: Boolean = true) =
        StageSeed("Fase de grupos", GROUPS, count, perGroup, advance, homeAway)

    private fun league(name: String = "Fase de liga", homeAway: Boolean = true) =
        StageSeed(name, LEAGUE, homeAway = homeAway)

    private fun knockout(homeAway: Boolean, singleFinal: Boolean = true, name: String = "Mata-mata") =
        StageSeed(name, KNOCKOUT, homeAway = homeAway, singleFinal = singleFinal)

    val federations = listOf(
        FederationSeed("CONMEBOL", "Confederação Sul-Americana de Futebol", "SAM", "FIFL", 1),
        FederationSeed("UEFA", "União das Associações Europeias de Futebol", "EUR", "FIFL", 1),
        FederationSeed("CONCACAF", "Confederação de Futebol da América do Norte, Central e Caribe", "NCA", "FIFL", 1),
        FederationSeed("AFC", "Confederação Asiática de Futebol", "ASI", "FIFL", 1),
        FederationSeed("CAF", "Confederação Africana de Futebol", "AFR", "FIFL", 1),
        FederationSeed("OFC", "Confederação de Futebol da Oceania", "OCE", "FIFL", 1),
        FederationSeed("AFA", "Associação do Futebol Argentino", "AR", "CONMEBOL", 2),
        FederationSeed("FFF", "Federação Francesa de Futebol", "FR", "UEFA", 2),
        FederationSeed("RFEF", "Real Federação Espanhola de Futebol", "ES", "UEFA", 2)
    )

    val competitions: List<CompetitionSeed> = listOf(
        // ---- CONMEBOL ----
        CompetitionSeed("Conmebol Libertadores da América", "COPA", CATEGORY_CONTINENTAL, "CONMEBOL", listOf(groups(8, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("Conmebol Sul-americana", "COPA", CATEGORY_CONTINENTAL, "CONMEBOL", listOf(groups(8, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("Copa de Campeones de la Conmebol", "COPA", CATEGORY_CONTINENTAL, "CONMEBOL", listOf(groups(4, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("Conmebol Recopa Sul-americana", "COPA", CATEGORY_SUPERCOPA_CLUBES, "CONMEBOL", listOf(knockout(homeAway = true, singleFinal = false, name = "Final em dois jogos"))),
        CompetitionSeed("Conmebol-Concacaf Supercopa From America", "COPA", CATEGORY_SUPERCOPA_CLUBES, "CONMEBOL", listOf(knockout(homeAway = false, name = "Final"))),
        // ---- CONCACAF ----
        CompetitionSeed("Concacaf Champions League", "COPA", CATEGORY_CONTINENTAL, "CONCACAF", listOf(knockout(homeAway = true))),
        CompetitionSeed("Concacaf North American", "COPA", CATEGORY_CONTINENTAL, "CONCACAF", listOf(groups(4, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("Concacaf Cup of Champions", "COPA", CATEGORY_CONTINENTAL, "CONCACAF", listOf(knockout(homeAway = false))),
        CompetitionSeed("Concacaf wins North American championship", "COPA", CATEGORY_SUPERCOPA_CLUBES, "CONCACAF", listOf(knockout(homeAway = false, name = "Final"))),
        // ---- UEFA ----
        CompetitionSeed("UEFA Supercopa", "COPA", CATEGORY_SUPERCOPA_CLUBES, "UEFA", listOf(knockout(homeAway = false, name = "Final (Champions x Europa League)"))),
        CompetitionSeed("UEFA Recopa", "COPA", CATEGORY_SUPERCOPA_CLUBES, "UEFA", listOf(knockout(homeAway = false, name = "Final (Conference x outras)"))),
        CompetitionSeed("UEFA Champions League", "COPA", CATEGORY_CONTINENTAL, "UEFA", listOf(groups(8, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("UEFA Europa League", "COPA", CATEGORY_CONTINENTAL, "UEFA", listOf(groups(8, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("UEFA Conference League", "COPA", CATEGORY_CONTINENTAL, "UEFA", listOf(groups(8, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("UEFA Championship League", "COPA", CATEGORY_CONTINENTAL, "UEFA", listOf(groups(8, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("UEFA Championship League 2", "COPA", CATEGORY_CONTINENTAL, "UEFA", listOf(groups(8, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("UEFA Championship League 3", "COPA", CATEGORY_CONTINENTAL, "UEFA", listOf(groups(8, 4, 2), knockout(homeAway = true))),
        // ---- FIFA ----
        CompetitionSeed("FIFA Intercontinental", "COPA", CATEGORY_CONTINENTAL, "FIFL", listOf(knockout(homeAway = false))),
        CompetitionSeed("FIFA Club World Cup", "COPA", CATEGORY_CONTINENTAL, "FIFL", listOf(groups(12, 4, 2, homeAway = false), knockout(homeAway = false))),
        CompetitionSeed("FIFA Club World Cup Qualifiers", "COPA", CATEGORY_CONTINENTAL, "FIFL", listOf(knockout(homeAway = false))),
        // ---- AFC ----
        CompetitionSeed("AFC Champions League Elite", "COPA", CATEGORY_CONTINENTAL, "AFC", listOf(groups(8, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("AFC Champions League Two", "COPA", CATEGORY_CONTINENTAL, "AFC", listOf(groups(8, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("AFC Challenge League", "COPA", CATEGORY_CONTINENTAL, "AFC", listOf(groups(4, 4, 1), knockout(homeAway = true))),
        // ---- CAF ----
        CompetitionSeed("Liga dos Campeões da CAF", "COPA", CATEGORY_CONTINENTAL, "CAF", listOf(groups(4, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("Copa das Confederações da CAF", "COPA", CATEGORY_CONTINENTAL, "CAF", listOf(groups(4, 4, 2), knockout(homeAway = true))),
        CompetitionSeed("Supercopa da CAF", "COPA", CATEGORY_SUPERCOPA_CLUBES, "CAF", listOf(knockout(homeAway = false, name = "Final"))),
        // ---- OFC ----
        CompetitionSeed("OCE Liga Da Oceania", "COPA", CATEGORY_CONTINENTAL, "OFC", listOf(groups(2, 4, 2), knockout(homeAway = false))),
        // ---- Brasil (FFB) ----
        CompetitionSeed("Brasileirão Série A", "LIGA", "LIGA", "FFB", listOf(league())),
        CompetitionSeed("Brasileirão Série B", "LIGA", "LIGA", "FFB", listOf(league())),
        CompetitionSeed("Brasileirão Série C", "LIGA", "LIGA", "FFB", listOf(league())),
        CompetitionSeed("Brasileirão Série D", "LIGA", "LIGA", "FFB", listOf(groups(8, 8, 4), knockout(homeAway = true))),
        CompetitionSeed("Brasileirão Série E", "LIGA", "LIGA", "FFB", listOf(league())),
        CompetitionSeed("Confederação Norte", "LIGA", "LIGA", "FFB", listOf(league())),
        CompetitionSeed("Confederação Sul", "LIGA", "LIGA", "FFB", listOf(league())),
        CompetitionSeed("Copa Do Brasil", "COPA", "COPA", "FFB", listOf(knockout(homeAway = true))),
        // ---- Argentina (AFA) ----
        CompetitionSeed("Primera División da Liga Argentina", "LIGA", "LIGA", "AFA", listOf(groups(2, 14, 4, homeAway = false), knockout(homeAway = false))),
        CompetitionSeed("Segunda División da Liga Argentina", "LIGA", "LIGA", "AFA", listOf(league())),
        CompetitionSeed("Conference División 1", "LIGA", "LIGA", "AFA", listOf(league())),
        CompetitionSeed("Conference División 2", "LIGA", "LIGA", "AFA", listOf(league())),
        CompetitionSeed("Conference División 3", "LIGA", "LIGA", "AFA", listOf(league())),
        CompetitionSeed("Copa Divisional de Conferencia Argentina", "COPA", "COPA", "AFA", listOf(knockout(homeAway = false))),
        CompetitionSeed("Tercera División da Liga Argentina", "LIGA", "LIGA", "AFA", listOf(league())),
        CompetitionSeed("Campeonato de Santa Cruz", "LIGA", "LIGA", "AFA", listOf(league())),
        CompetitionSeed("Campeonato de Santa Fe", "LIGA", "LIGA", "AFA", listOf(league())),
        CompetitionSeed("Campeonato Catamarca", "LIGA", "LIGA", "AFA", listOf(league())),
        CompetitionSeed("Campeonato Buenos Aires", "LIGA", "LIGA", "AFA", listOf(league())),
        CompetitionSeed("Copa Argentina", "COPA", "COPA", "AFA", listOf(knockout(homeAway = false))),
        CompetitionSeed("Supercopa Argentina", "COPA", CATEGORY_SUPERCOPA_CLUBES, "AFA", listOf(knockout(homeAway = false, name = "Final"))),
        // ---- França (FFF) ----
        CompetitionSeed("League 1", "LIGA", "LIGA", "FFF", listOf(league())),
        CompetitionSeed("League 2", "LIGA", "LIGA", "FFF", listOf(league())),
        CompetitionSeed("League 3", "LIGA", "LIGA", "FFF", listOf(league())),
        CompetitionSeed("Supercopa da França", "COPA", CATEGORY_SUPERCOPA_CLUBES, "FFF", listOf(knockout(homeAway = false, name = "Final"))),
        CompetitionSeed("Copa da França", "COPA", "COPA", "FFF", listOf(knockout(homeAway = false))),
        CompetitionSeed("La Liga", "LIGA", "LIGA", "RFEF", listOf(league())),
        CompetitionSeed("La Liga 2", "LIGA", "LIGA", "RFEF", listOf(league())),
        CompetitionSeed("La Liga 3", "LIGA", "LIGA", "RFEF", listOf(league())),
        CompetitionSeed("La Liga 4", "LIGA", "LIGA", "RFEF", listOf(league())),
        CompetitionSeed("Copa da Espanha", "COPA", "COPA", "RFEF", listOf(knockout(homeAway = false))),
        CompetitionSeed("Supercopa Rey", "COPA", CATEGORY_SUPERCOPA_CLUBES, "RFEF", listOf(knockout(homeAway = false, name = "Final")))
    )

    fun seed(db: SupportSQLiteDatabase) {
        val ids = HashMap<String, Long>()
        listOf("FIFL", "FFSA", "FFB").forEach { code -> findFederation(db, code)?.let { ids[code] = it } }
        federations.forEach { fed ->
            val parent = ids[fed.parentCode] ?: error("Federação superior ${fed.parentCode} não encontrada.")
            ids[fed.code] = FiflDatabaseSeed.ensureFederation(db, fed.code, fed.name, fed.country, parent, fed.level)
        }
        competitions.forEach { item ->
            val federationId = ids[item.federationCode] ?: error("Federação ${item.federationCode} não encontrada.")
            var competitionId = findCompetition(db, item.name)
            if (competitionId == null) {
                db.execSQL(
                    """INSERT INTO competitions (name, format, pointsWin, pointsDraw, pointsLoss, federationId, logoUri, competitionCategory)
                       VALUES (?, ?, 3, 1, 0, ?, NULL, ?)""",
                    arrayOf(item.name, item.format, federationId, item.category)
                )
                competitionId = findCompetition(db, item.name) ?: error("Falha ao cadastrar ${item.name}.")
            }
            if (countStages(db, competitionId) == 0) {
                item.stages.forEachIndexed { index, stage ->
                    db.execSQL(
                        """INSERT INTO competition_stages (competitionId, orderIndex, name, type, groupCount, teamsPerGroup, advance, homeAway, singleFinal)
                           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                        arrayOf(competitionId, index + 1, stage.name, stage.type, stage.groupCount, stage.teamsPerGroup, stage.advance, if (stage.homeAway) 1 else 0, if (stage.singleFinal) 1 else 0)
                    )
                }
            }
        }
        db.execSQL(
            """UPDATE competition_stages SET groupCount = 12
               WHERE type = 'GROUPS' AND groupCount = 8 AND name = 'Fase de grupos'
               AND competitionId IN (SELECT id FROM competitions WHERE name = 'FIFA Club World Cup')
               AND competitionId NOT IN (
                   SELECT c.id FROM competitions c
                   INNER JOIN seasons s ON s.competitionId = c.id
                   INNER JOIN matches m ON m.seasonId = s.id
                   WHERE c.name = 'FIFA Club World Cup'
               )"""
        )
    }

    private fun findFederation(db: SupportSQLiteDatabase, code: String): Long? =
        db.query("SELECT id FROM federations WHERE code = ?", arrayOf(code)).use { if (it.moveToFirst()) it.getLong(0) else null }

    private fun findCompetition(db: SupportSQLiteDatabase, name: String): Long? =
        db.query("SELECT id FROM competitions WHERE name = ?", arrayOf(name)).use { if (it.moveToFirst()) it.getLong(0) else null }

    private fun countStages(db: SupportSQLiteDatabase, competitionId: Long): Int =
        db.query("SELECT COUNT(*) FROM competition_stages WHERE competitionId = ?", arrayOf(competitionId)).use { if (it.moveToFirst()) it.getInt(0) else 0 }
}
