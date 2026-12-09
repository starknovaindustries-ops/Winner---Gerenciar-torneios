package com.starknova.winner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Team::class, Player::class, PlayerRegistration::class, PlayerTransfer::class,
        Competition::class, Season::class, CompetitionEntry::class, Match::class, Federation::class, LeagueDivision::class, SupercupQualification::class, SquadAssignment::class, TeamTactic::class, CareerSave::class, CareerManagerProfile::class, CareerEmployment::class],
    version = 10,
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
    abstract fun federationDao(): FederationDao
    abstract fun leagueDivisionDao(): LeagueDivisionDao
    abstract fun supercupQualificationDao(): SupercupQualificationDao
    abstract fun squadDao(): SquadDao
    abstract fun teamTacticDao(): TeamTacticDao
    abstract fun careerDao(): CareerDao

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
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE teams ADD COLUMN logoUri TEXT")
                db.execSQL("ALTER TABLE competitions ADD COLUMN federationId INTEGER")
                db.execSQL("ALTER TABLE competitions ADD COLUMN logoUri TEXT")
                db.execSQL("CREATE TABLE IF NOT EXISTS federations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, country TEXT NOT NULL, logoUri TEXT, isDefault INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS league_divisions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, federationId INTEGER NOT NULL, tier INTEGER NOT NULL, name TEXT NOT NULL, clubsCount INTEGER NOT NULL, regularRounds INTEGER NOT NULL, promotionSpots INTEGER NOT NULL, titlePlayoffSpots INTEGER NOT NULL, relegationSpots INTEGER NOT NULL, promotionTargetTier INTEGER, relegationTargetTier INTEGER, seasonFormat TEXT NOT NULL)")
                db.execSQL("INSERT INTO federations (id, name, country, logoUri, isDefault) VALUES (1, 'Federação Padrão do Jogo', '', NULL, 1)")
                val divisions = listOf("1st Division", "2nd Division", "3rd Division", "4th Division", "5th Division", "6th Division")
                divisions.forEachIndexed { index, divisionName ->
                    val tier = index + 1
                    val promotions = if (tier == 1) 0 else 4
                    val relegations = if (tier == 6) 0 else 4
                    val promotionTarget = if (tier > 1) (tier - 1).toString() else "NULL"
                    val relegationTarget = if (tier < 6) (tier + 1).toString() else "NULL"
                    db.execSQL("INSERT INTO league_divisions (federationId, tier, name, clubsCount, regularRounds, promotionSpots, titlePlayoffSpots, relegationSpots, promotionTargetTier, relegationTargetTier, seasonFormat) VALUES (1, $tier, '$divisionName', 10, 18, $promotions, 4, $relegations, $promotionTarget, $relegationTarget, 'double_round_robin')")
                }
            }
        }
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE seasons ADD COLUMN divisionId INTEGER")
                db.execSQL("ALTER TABLE matches ADD COLUMN stage TEXT NOT NULL DEFAULT 'REGULAR'")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE players ADD COLUMN overall INTEGER NOT NULL DEFAULT 60")
                db.execSQL("ALTER TABLE players ADD COLUMN marketValueEur INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_transfers ADD COLUMN feeEur INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE players ADD COLUMN pace INTEGER NOT NULL DEFAULT 50")
                db.execSQL("ALTER TABLE players ADD COLUMN shooting INTEGER NOT NULL DEFAULT 50")
                db.execSQL("ALTER TABLE players ADD COLUMN passing INTEGER NOT NULL DEFAULT 50")
                db.execSQL("ALTER TABLE players ADD COLUMN dribbling INTEGER NOT NULL DEFAULT 50")
                db.execSQL("ALTER TABLE players ADD COLUMN defending INTEGER NOT NULL DEFAULT 50")
                db.execSQL("ALTER TABLE players ADD COLUMN physical INTEGER NOT NULL DEFAULT 50")
                db.execSQL("ALTER TABLE players ADD COLUMN overallCalculated INTEGER")
            }
        }

        internal val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE federations ADD COLUMN code TEXT")
                db.execSQL("ALTER TABLE federations ADD COLUMN parentFederationId INTEGER")
                db.execSQL("ALTER TABLE federations ADD COLUMN organizationLevel INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE competitions ADD COLUMN competitionCategory TEXT NOT NULL DEFAULT 'LIGA'")
                db.execSQL("UPDATE competitions SET competitionCategory = CASE WHEN format = 'COPA' THEN 'COPA' ELSE 'LIGA' END")
                FiflDatabaseSeed.seed(db)
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS squad_assignments (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, teamId INTEGER NOT NULL, playerId INTEGER NOT NULL, slotIndex INTEGER NOT NULL, role TEXT NOT NULL, position TEXT NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_squad_assignments_teamId_slotIndex ON squad_assignments(teamId, slotIndex)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_squad_assignments_playerId ON squad_assignments(playerId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS team_tactics (teamId INTEGER NOT NULL PRIMARY KEY, formation TEXT NOT NULL, tacticalStyle TEXT NOT NULL)")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS career_saves (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, startType TEXT NOT NULL, currentDateMillis INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL, status TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS career_manager_profiles (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, careerSaveId INTEGER NOT NULL, displayName TEXT NOT NULL, nationality TEXT NOT NULL, role TEXT NOT NULL, tacticalKnowledge INTEGER NOT NULL, leadership INTEGER NOT NULL, motivation INTEGER NOT NULL, playerDevelopment INTEGER NOT NULL, adaptability INTEGER NOT NULL, reputation INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_career_manager_profiles_careerSaveId ON career_manager_profiles(careerSaveId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS career_employments (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, careerSaveId INTEGER NOT NULL, teamId INTEGER NOT NULL, role TEXT NOT NULL, startedAtMillis INTEGER NOT NULL, endedAtMillis INTEGER, status TEXT NOT NULL, boardConfidence INTEGER NOT NULL, reasonForDeparture TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_career_employments_careerSaveId_teamId_startedAtMillis ON career_employments(careerSaveId, teamId, startedAtMillis)")
            }
        }

        private val DEFAULT_DATA_CALLBACK = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                db.execSQL("INSERT INTO federations (id, name, country, logoUri, isDefault) VALUES (1, 'Federação Padrão do Jogo', '', NULL, 1)")
                db.execSQL("INSERT INTO league_divisions (federationId, tier, name, clubsCount, regularRounds, promotionSpots, titlePlayoffSpots, relegationSpots, promotionTargetTier, relegationTargetTier, seasonFormat) VALUES (1, 1, '1st Division', 10, 18, 0, 4, 4, NULL, 2, 'double_round_robin')")
                db.execSQL("INSERT INTO league_divisions (federationId, tier, name, clubsCount, regularRounds, promotionSpots, titlePlayoffSpots, relegationSpots, promotionTargetTier, relegationTargetTier, seasonFormat) VALUES (1, 2, '2nd Division', 10, 18, 4, 4, 4, 1, 3, 'double_round_robin')")
                db.execSQL("INSERT INTO league_divisions (federationId, tier, name, clubsCount, regularRounds, promotionSpots, titlePlayoffSpots, relegationSpots, promotionTargetTier, relegationTargetTier, seasonFormat) VALUES (1, 3, '3rd Division', 10, 18, 4, 4, 4, 2, 4, 'double_round_robin')")
                db.execSQL("INSERT INTO league_divisions (federationId, tier, name, clubsCount, regularRounds, promotionSpots, titlePlayoffSpots, relegationSpots, promotionTargetTier, relegationTargetTier, seasonFormat) VALUES (1, 4, '4th Division', 10, 18, 4, 4, 4, 3, 5, 'double_round_robin')")
                db.execSQL("INSERT INTO league_divisions (federationId, tier, name, clubsCount, regularRounds, promotionSpots, titlePlayoffSpots, relegationSpots, promotionTargetTier, relegationTargetTier, seasonFormat) VALUES (1, 5, '5th Division', 10, 18, 4, 4, 4, 4, 6, 'double_round_robin')")
                db.execSQL("INSERT INTO league_divisions (federationId, tier, name, clubsCount, regularRounds, promotionSpots, titlePlayoffSpots, relegationSpots, promotionTargetTier, relegationTargetTier, seasonFormat) VALUES (1, 6, '6th Division', 10, 18, 4, 4, 0, 5, NULL, 'double_round_robin')")
                FiflDatabaseSeed.seed(db)
            }
        }

        internal fun createInMemoryForTests(context: Context): WinnerDatabase =
            Room.inMemoryDatabaseBuilder(context, WinnerDatabase::class.java)
                .allowMainThreadQueries()
                .addCallback(DEFAULT_DATA_CALLBACK)
                .build()

        @Volatile private var INSTANCE: WinnerDatabase? = null
        fun getInstance(context: Context): WinnerDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(context.applicationContext, WinnerDatabase::class.java, "winner_database")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10).addCallback(DEFAULT_DATA_CALLBACK).build().also { INSTANCE = it }
            }
    }
}
