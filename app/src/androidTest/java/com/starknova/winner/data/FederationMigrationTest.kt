package com.starknova.winner.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FederationMigrationTest {
    private fun createVersion11Database(context: Context, name: String): SupportSQLiteOpenHelper {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE federations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, country TEXT NOT NULL, logoUri TEXT, isDefault INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE league_divisions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, federationId INTEGER NOT NULL, tier INTEGER NOT NULL, name TEXT NOT NULL, clubsCount INTEGER NOT NULL, regularRounds INTEGER NOT NULL, promotionSpots INTEGER NOT NULL, titlePlayoffSpots INTEGER NOT NULL, relegationSpots INTEGER NOT NULL, promotionTargetTier INTEGER, relegationTargetTier INTEGER, seasonFormat TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE competitions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, format TEXT NOT NULL, pointsWin INTEGER NOT NULL, pointsDraw INTEGER NOT NULL, pointsLoss INTEGER NOT NULL, federationId INTEGER, logoUri TEXT)")
                    db.execSQL("CREATE TABLE seasons (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, competitionId INTEGER NOT NULL, name TEXT NOT NULL, startDate INTEGER, endDate INTEGER, status TEXT NOT NULL, divisionId INTEGER)")
                    db.execSQL("INSERT INTO federations (id, name, country, logoUri, isDefault) VALUES (41, 'FIFA Test Legacy', 'CH', 'content://logos/41', 1)")
                    db.execSQL("INSERT INTO federations (id, name, country, logoUri, isDefault) VALUES (87, 'Federação Personalizada', 'BR', NULL, 0)")
                    db.execSQL("INSERT INTO league_divisions (id, federationId, tier, name, clubsCount, regularRounds, promotionSpots, titlePlayoffSpots, relegationSpots, promotionTargetTier, relegationTargetTier, seasonFormat) VALUES (501, 41, 1, 'Elite', 20, 38, 0, 0, 3, NULL, 2, 'double_round_robin')")
                    db.execSQL("INSERT INTO competitions (id, name, format, pointsWin, pointsDraw, pointsLoss, federationId, logoUri) VALUES (701, 'Legacy Cup', 'CUP', 3, 1, 0, 41, 'content://competition/701')")
                    db.execSQL("INSERT INTO seasons (id, competitionId, name, startDate, endDate, status, divisionId) VALUES (901, 701, '2025', 1000, 2000, 'FINALIZADA', 501)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config)
    }

    @Test
    fun migration11To12PreservesLegacyIdsDataAndReferences() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "winner-federation-migration-11-test.db"
        val helper = createVersion11Database(context, name)
        try {
            val db = helper.writableDatabase
            WinnerDatabase.MIGRATION_11_12.migrate(db)

            val universe = db.query("SELECT id, name, mode FROM federation_universes")
            universe.use {
                assertTrue(it.moveToFirst())
                assertEquals(1L, it.getLong(0))
                assertEquals("WINNER Universe", it.getString(1))
                assertEquals("BOTH", it.getString(2))
            }

            val organizations = db.query("SELECT id, universeId, name, type, origin, countryCode FROM sports_organizations ORDER BY id")
            organizations.use {
                assertEquals(2, it.count)
                assertTrue(it.moveToFirst())
                assertEquals(41L, it.getLong(0))
                assertEquals(1L, it.getLong(1))
                assertEquals("FIFA Test Legacy", it.getString(2))
                assertEquals("OTHER", it.getString(3))
                assertEquals("IMPORTED", it.getString(4))
                assertEquals("CH", it.getString(5))
                assertTrue(it.moveToNext())
                assertEquals(87L, it.getLong(0))
                assertEquals("Federação Personalizada", it.getString(2))
            }

            val map = db.query("SELECT legacyFederationId, organizationId FROM legacy_federation_map ORDER BY legacyFederationId")
            map.use {
                assertEquals(2, it.count)
                assertTrue(it.moveToFirst())
                assertEquals(41L, it.getLong(0))
                assertEquals(41L, it.getLong(1))
                assertTrue(it.moveToNext())
                assertEquals(87L, it.getLong(0))
                assertEquals(87L, it.getLong(1))
            }

            val oldRecords = db.query("""
                SELECT f.id, f.logoUri, f.isDefault, d.id, c.id, c.federationId, s.id, s.divisionId
                FROM federations f
                JOIN league_divisions d ON d.federationId = f.id
                JOIN competitions c ON c.federationId = f.id
                JOIN seasons s ON s.competitionId = c.id
                WHERE f.id = 41
            """.trimIndent())
            oldRecords.use {
                assertTrue(it.moveToFirst())
                assertEquals(41L, it.getLong(0))
                assertEquals("content://logos/41", it.getString(1))
                assertEquals(1L, it.getLong(2))
                assertEquals(501L, it.getLong(3))
                assertEquals(701L, it.getLong(4))
                assertEquals(41L, it.getLong(5))
                assertEquals(901L, it.getLong(6))
                assertEquals(501L, it.getLong(7))
            }

            val uniqueIndex = db.query("SELECT name FROM sqlite_master WHERE type='index' AND name='index_legacy_federation_map_organizationId'")
            uniqueIndex.use { assertTrue(it.moveToFirst()) }
        } finally {
            helper.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun migration11To12RollsBackAllNewTablesAndSeedRowsWhenTransactionFails() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "winner-federation-migration-11-rollback-test.db"
        val helper = createVersion11Database(context, name)
        try {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                WinnerDatabase.MIGRATION_11_12.migrate(db)
                // Simulate a failure after migration statements but before the caller commits.
                throw IllegalStateException("simulated migration failure")
            } catch (_: IllegalStateException) {
                // The transaction intentionally remains unmarked successful.
            } finally {
                db.endTransaction()
            }

            listOf(
                "federation_universes",
                "sports_organizations",
                "organization_relationships",
                "legacy_federation_map"
            ).forEach { table ->
                val cursor = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
                cursor.use { assertFalse("Table $table should have rolled back", it.moveToFirst()) }
            }
            val oldFederation = db.query("SELECT id, name FROM federations WHERE id = 41")
            oldFederation.use {
                assertTrue(it.moveToFirst())
                assertEquals(41L, it.getLong(0))
                assertEquals("FIFA Test Legacy", it.getString(1))
            }
        } finally {
            helper.close()
            context.deleteDatabase(name)
        }
    }
}
