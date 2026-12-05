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
class TransferMarketMigrationTest {
    @Test
    fun migration7To8PreservesLegacyTransfersAndCreatesMarketTables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("winner-migration-7-test.db")
            .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE player_transfers (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, playerId INTEGER NOT NULL, fromTeamId INTEGER, toTeamId INTEGER NOT NULL, transferType TEXT NOT NULL, transferDate INTEGER NOT NULL, notes TEXT NOT NULL, feeEur INTEGER NOT NULL DEFAULT 0)")
                    db.execSQL("INSERT INTO player_transfers (id, playerId, fromTeamId, toTeamId, transferType, transferDate, notes, feeEur) VALUES (41, 7, 2, 3, 'PERMANENT', 123456, 'registro antigo', 900000)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        try {
            val db = helper.writableDatabase
            WinnerDatabase.MIGRATION_7_8.migrate(db)
            val cursor = db.query("SELECT id, notes, feeEur, transferOfferId FROM player_transfers WHERE id = 41")
            cursor.use {
                assertTrue(it.moveToFirst())
                assertEquals(41L, it.getLong(0))
                assertEquals("registro antigo", it.getString(1))
                assertEquals(900000L, it.getLong(2))
                assertTrue(it.isNull(3))
            }
            val tables = db.query("SELECT name FROM sqlite_master WHERE type='table'")
            val names = mutableSetOf<String>()
            tables.use { while (it.moveToNext()) names += it.getString(0) }
            assertTrue(names.containsAll(setOf("player_contracts", "transfer_offers", "transfer_offer_revisions", "loan_agreements")))
            val version = db.version
            assertEquals(7, version) // Migration is run by Room's version controller after this SQL step.
        } finally {
            helper.close()
            context.deleteDatabase("winner-migration-7-test.db")
        }
    }
}
