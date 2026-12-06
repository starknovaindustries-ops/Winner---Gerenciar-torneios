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
class InternationalOrganizationMigrationTest {

    private fun createVersion12Database(context: Context, name: String): SupportSQLiteOpenHelper {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(12) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE federation_universes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, mode TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE sports_organizations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, universeId INTEGER NOT NULL, name TEXT NOT NULL, type TEXT NOT NULL, origin TEXT NOT NULL, countryCode TEXT, externalReference TEXT, isActive INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE organization_relationships (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, fromOrganizationId INTEGER NOT NULL, toOrganizationId INTEGER NOT NULL, type TEXT NOT NULL, validFromEpochMillis INTEGER NOT NULL, validUntilEpochMillis INTEGER)")
                    db.execSQL("CREATE TABLE legacy_federation_map (legacyFederationId INTEGER NOT NULL PRIMARY KEY, organizationId INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE international_competitions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, confederationCode TEXT NOT NULL, competitionType TEXT NOT NULL, gender TEXT NOT NULL, ageCategory TEXT NOT NULL, seasonLabel TEXT NOT NULL, teamsPerGroup INTEGER NOT NULL, qualifiersPerGroup INTEGER NOT NULL, doubleRoundGroupStage INTEGER NOT NULL, knockoutLegs INTEGER NOT NULL, hasThirdPlacePlayoff INTEGER NOT NULL, status TEXT NOT NULL)")
                    db.execSQL("INSERT INTO federation_universes VALUES (1, 'WINNER Universe', 'BOTH')")
                    db.execSQL("INSERT INTO sports_organizations VALUES (10, 1, 'FIFA', 'WORLD_BODY', 'CUSTOM', NULL, NULL, 1)")
                    db.execSQL("INSERT INTO sports_organizations VALUES (20, 1, 'FIFB', 'WORLD_BODY', 'CUSTOM', NULL, NULL, 1)")
                    db.execSQL("INSERT INTO international_competitions VALUES (700, 'Copa Internacional', 'FIFB', 'CUP', 'MEN', 'SENIOR', '2026', 4, 2, 1, 1, 0, 'DRAFT')")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config)
    }

    @Test
    fun migration12To13PreservesCompetitionsAndCreatesMembershipAndDelegationTables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "winner-org-migration-12-test.db"
        val helper = createVersion12Database(context, name)
        try {
            val db = helper.writableDatabase
            WinnerDatabase.MIGRATION_12_13.migrate(db)

            val competition = db.query("SELECT id, name, confederationCode, adminOrganizationId FROM international_competitions WHERE id = 700")
            competition.use {
                assertTrue(it.moveToFirst())
                assertEquals(700L, it.getLong(0))
                assertEquals("Copa Internacional", it.getString(1))
                assertEquals("FIFB", it.getString(2))
                assertTrue(it.isNull(3))
            }

            listOf("organization_memberships", "authority_delegations").forEach { table ->
                val cursor = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
                cursor.use { assertTrue("Missing table $table", it.moveToFirst()) }
            }

            db.execSQL("INSERT INTO organization_memberships (organizationId, memberType, memberId, memberCode, status, joinedAtEpochMillis, leftAtEpochMillis) VALUES (20, 'COUNTRY', NULL, 'BR', 'ACTIVE', 1000, NULL)")
            db.execSQL("INSERT INTO authority_delegations (grantingOrganizationId, receivingOrganizationId, competitionId, authorityScope, validFromEpochMillis, validUntilEpochMillis, status) VALUES (20, 10, 700, 'COMPETITION_ADMINISTRATION', 1000, NULL, 'ACTIVE')")
            val membership = db.query("SELECT organizationId, memberType, memberCode FROM organization_memberships")
            membership.use {
                assertTrue(it.moveToFirst())
                assertEquals(20L, it.getLong(0))
                assertEquals("COUNTRY", it.getString(1))
                assertEquals("BR", it.getString(2))
            }
            val delegation = db.query("SELECT grantingOrganizationId, receivingOrganizationId, competitionId FROM authority_delegations")
            delegation.use {
                assertTrue(it.moveToFirst())
                assertEquals(20L, it.getLong(0))
                assertEquals(10L, it.getLong(1))
                assertEquals(700L, it.getLong(2))
            }
        } finally {
            helper.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun migration12To13RollsBackNewSchemaAndCompetitionColumnOnFailure() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "winner-org-migration-12-rollback-test.db"
        val helper = createVersion12Database(context, name)
        try {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                WinnerDatabase.MIGRATION_12_13.migrate(db)
                throw IllegalStateException("simulated migration failure")
            } catch (_: IllegalStateException) {
                // Leave transaction unsuccessful to verify SQLite rollback.
            } finally {
                db.endTransaction()
            }

            listOf("organization_memberships", "authority_delegations").forEach { table ->
                val cursor = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
                cursor.use { assertFalse("Table $table should have rolled back", it.moveToFirst()) }
            }
            val columns = db.query("PRAGMA table_info(international_competitions)")
            columns.use {
                var hasAdministrator = false
                while (it.moveToNext()) {
                    if (it.getString(1) == "adminOrganizationId") hasAdministrator = true
                }
                assertFalse(hasAdministrator)
            }
            val oldCompetition = db.query("SELECT id, confederationCode FROM international_competitions WHERE id = 700")
            oldCompetition.use {
                assertTrue(it.moveToFirst())
                assertEquals(700L, it.getLong(0))
                assertEquals("FIFB", it.getString(1))
            }
        } finally {
            helper.close()
            context.deleteDatabase(name)
        }
    }
}
