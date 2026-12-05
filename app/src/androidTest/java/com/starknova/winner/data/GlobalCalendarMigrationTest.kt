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
class GlobalCalendarMigrationTest {
    @Test
    fun migration9To10CreatesIndexedCalendarWithoutChangingExistingMatches() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("winner-calendar-migration-9-test.db")
            .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE matches (id INTEGER PRIMARY KEY NOT NULL, kickoff INTEGER)")
                    db.execSQL("INSERT INTO matches (id, kickoff) VALUES (77, 123456789)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        try {
            val db = helper.writableDatabase
            WinnerDatabase.MIGRATION_9_10.migrate(db)

            val match = db.query("SELECT id, kickoff FROM matches WHERE id = 77")
            match.use {
                assertTrue(it.moveToFirst())
                assertEquals(77L, it.getLong(0))
                assertEquals(123456789L, it.getLong(1))
            }

            val table = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='calendar_events'")
            table.use { assertTrue(it.moveToFirst()) }

            val uniqueIndex = db.query("SELECT name FROM sqlite_master WHERE type='index' AND name='index_calendar_events_sourceType_sourceId'")
            uniqueIndex.use { assertTrue(it.moveToFirst()) }

            val columns = db.query("PRAGMA table_info(calendar_events)")
            val names = mutableSetOf<String>()
            columns.use { while (it.moveToNext()) names += it.getString(1) }
            assertTrue(names.containsAll(setOf(
                "sourceType", "sourceId", "eventType", "title", "startEpochMillis",
                "status", "competitionId", "seasonId", "campaignId", "nationalTeamId"
            )))
        } finally {
            helper.close()
            context.deleteDatabase("winner-calendar-migration-9-test.db")
        }
    }
}
