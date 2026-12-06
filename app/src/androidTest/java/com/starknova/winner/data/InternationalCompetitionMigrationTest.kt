package com.starknova.winner.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InternationalCompetitionMigrationTest {
    @Test
    fun migration10To11CreatesCompetitionTablesAndIndexes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "winner-international-migration-10-test.db"
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        try {
            val db = helper.writableDatabase
            WinnerDatabase.MIGRATION_10_11.migrate(db)
            listOf(
                "international_competitions",
                "international_competition_entries",
                "international_competition_matches"
            ).forEach { table ->
                val cursor = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
                cursor.use { assertTrue("Missing table $table", it.moveToFirst()) }
            }
            val index = db.query("SELECT name FROM sqlite_master WHERE type='index' AND name='index_international_competition_matches_competitionId_tieId_legNumber'")
            index.use { assertTrue(it.moveToFirst()) }
        } finally {
            helper.close()
            context.deleteDatabase(name)
        }
    }
}
