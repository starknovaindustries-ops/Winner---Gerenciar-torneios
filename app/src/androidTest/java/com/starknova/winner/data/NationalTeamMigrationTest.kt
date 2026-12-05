package com.starknova.winner.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NationalTeamMigrationTest {
    @Test
    fun migration8To9PreservesPlayersAndCreatesSelectionTables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("winner-national-migration-8-test.db")
            .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE players (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, position TEXT NOT NULL, nationality TEXT NOT NULL, overall INTEGER NOT NULL DEFAULT 60, marketValueEur INTEGER NOT NULL DEFAULT 0, pace INTEGER NOT NULL, shooting INTEGER NOT NULL, passing INTEGER NOT NULL, dribbling INTEGER NOT NULL, defending INTEGER NOT NULL, physical INTEGER NOT NULL, overallCalculated INTEGER, gender TEXT)")
                    db.execSQL("INSERT INTO players (id, name, position, nationality, overall, marketValueEur, pace, shooting, passing, dribbling, defending, physical, overallCalculated) VALUES (9, 'Jogador legado', 'MID', 'BRA', 77, 500000, 70, 75, 80, 78, 50, 65, 70)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        try {
            val db = helper.writableDatabase
            WinnerDatabase.MIGRATION_8_9.migrate(db)
            val player = db.query("SELECT id, name, nationality, birthDateEpochMillis, gender FROM players WHERE id = 9")
            player.use {
                assertTrue(it.moveToFirst())
                assertEquals(9L, it.getLong(0))
                assertEquals("Jogador legado", it.getString(1))
                assertEquals("BRA", it.getString(2))
                assertTrue(it.isNull(3))
                assertTrue(it.isNull(4))
            }
            val tables = db.query("SELECT name FROM sqlite_master WHERE type='table'")
            val names = mutableSetOf<String>()
            tables.use { while (it.moveToNext()) names += it.getString(0) }
            assertTrue(names.containsAll(setOf(
                "national_teams", "player_nationalities", "national_team_campaigns",
                "national_team_callups", "national_team_callup_events", "player_availability",
                "national_team_staff", "national_team_fixtures", "national_team_appearances"
            )))
            val uniqueNationalityIndex = db.query("SELECT name FROM sqlite_master WHERE type='index' AND name='index_player_nationalities_playerId_countryCode'")
            uniqueNationalityIndex.use { assertTrue(it.moveToFirst()) }
        } finally {
            helper.close()
            context.deleteDatabase("winner-national-migration-8-test.db")
        }
    }
}
