package com.starknova.winner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Team::class, Player::class, PlayerRegistration::class, PlayerTransfer::class,
        Competition::class, Season::class, CompetitionEntry::class, Match::class],
    version = 2,
    exportSchema = false
)
abstract class WinnerDatabase : RoomDatabase() {
    abstract fun teamDao(): TeamDao
    abstract fun playerDao(): PlayerDao
    abstract fun registrationDao(): RegistrationDao
    abstract fun transferDao(): TransferDao
    abstract fun competitionDao(): CompetitionDao
    abstract fun seasonDao(): SeasonDao
    abstract fun competitionEntryDao(): CompetitionEntryDao
    abstract fun matchDao(): MatchDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS players (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, position TEXT NOT NULL, nationality TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS player_registrations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, playerId INTEGER NOT NULL, teamId INTEGER NOT NULL, startDate INTEGER NOT NULL, endDate INTEGER, registrationType TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS player_transfers (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, playerId INTEGER NOT NULL, fromTeamId INTEGER, toTeamId INTEGER NOT NULL, transferType TEXT NOT NULL, transferDate INTEGER NOT NULL, notes TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS competitions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, format TEXT NOT NULL, pointsWin INTEGER NOT NULL, pointsDraw INTEGER NOT NULL, pointsLoss INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS seasons (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, competitionId INTEGER NOT NULL, name TEXT NOT NULL, startDate INTEGER, endDate INTEGER, status TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS competition_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, seasonId INTEGER NOT NULL, teamId INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS matches (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, seasonId INTEGER NOT NULL, homeTeamId INTEGER NOT NULL, awayTeamId INTEGER NOT NULL, kickoff INTEGER, round INTEGER NOT NULL, status TEXT NOT NULL, homeScore INTEGER, awayScore INTEGER)")
            }
        }

        @Volatile private var INSTANCE: WinnerDatabase? = null
        fun getInstance(context: Context): WinnerDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(context.applicationContext, WinnerDatabase::class.java, "winner_database")
                    .addMigrations(MIGRATION_1_2)
                    .build().also { INSTANCE = it }
            }
    }
}
