package com.starknova.winner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Team::class, Player::class, PlayerRegistration::class, PlayerTransfer::class,
        Competition::class, Season::class, CompetitionEntry::class, Match::class, Federation::class, LeagueDivision::class,
        PlayerContract::class, TransferOffer::class, TransferOfferRevision::class, LoanAgreement::class],
    version = 8,
    exportSchema = false
)
abstract class WinnerDatabase : RoomDatabase() {
    abstract fun teamDao(): TeamDao
    abstract fun playerDao(): PlayerDao
    abstract fun registrationDao(): RegistrationDao
    abstract fun transferDao(): TransferDao
    abstract fun transferMarketDao(): TransferMarketDao
    abstract fun competitionDao(): CompetitionDao
    abstract fun seasonDao(): SeasonDao
    abstract fun competitionEntryDao(): CompetitionEntryDao
    abstract fun matchDao(): MatchDao
    abstract fun federationDao(): FederationDao
    abstract fun leagueDivisionDao(): LeagueDivisionDao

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
                db.execSQL("ALTER TABLE player_transfers ADD COLUMN transferOfferId INTEGER")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_player_transfers_transferOfferId ON player_transfers(transferOfferId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS player_contracts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, playerId INTEGER NOT NULL, teamId INTEGER NOT NULL, startDate INTEGER NOT NULL, endDate INTEGER NOT NULL, salaryAmountMinor INTEGER NOT NULL, currencyCode TEXT NOT NULL, salaryPeriod TEXT NOT NULL, signingBonusMinor INTEGER NOT NULL, agentCommissionBasisPoints INTEGER NOT NULL, releaseClauseAmountMinor INTEGER, status TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_player_contracts_playerId ON player_contracts(playerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_player_contracts_teamId ON player_contracts(teamId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS transfer_offers (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, playerId INTEGER NOT NULL, fromTeamId INTEGER, toTeamId INTEGER NOT NULL, transferType TEXT NOT NULL, feeAmountMinor INTEGER NOT NULL, currencyCode TEXT NOT NULL, status TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transfer_offers_playerId ON transfer_offers(playerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transfer_offers_fromTeamId ON transfer_offers(fromTeamId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transfer_offers_toTeamId ON transfer_offers(toTeamId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS transfer_offer_revisions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, offerId INTEGER NOT NULL, revisionNumber INTEGER NOT NULL, actorTeamId INTEGER, feeAmountMinor INTEGER NOT NULL, currencyCode TEXT NOT NULL, status TEXT NOT NULL, message TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_transfer_offer_revisions_offerId_revisionNumber ON transfer_offer_revisions(offerId, revisionNumber)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transfer_offer_revisions_offerId ON transfer_offer_revisions(offerId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS loan_agreements (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, offerId INTEGER NOT NULL, playerId INTEGER NOT NULL, parentClubId INTEGER NOT NULL, borrowingClubId INTEGER NOT NULL, loanStartDate INTEGER NOT NULL, loanEndDate INTEGER NOT NULL, loanFeeAmountMinor INTEGER NOT NULL, currencyCode TEXT NOT NULL, parentClubWageShareBasisPoints INTEGER NOT NULL, borrowingClubWageShareBasisPoints INTEGER NOT NULL, purchaseClauseType TEXT NOT NULL, purchaseFeeAmountMinor INTEGER, purchaseConditionKey TEXT, status TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_loan_agreements_offerId ON loan_agreements(offerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_loan_agreements_playerId ON loan_agreements(playerId)")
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
            }
        }

        @Volatile private var INSTANCE: WinnerDatabase? = null
        fun getInstance(context: Context): WinnerDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(context.applicationContext, WinnerDatabase::class.java, "winner_database")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8).addCallback(DEFAULT_DATA_CALLBACK).build().also { INSTANCE = it }
            }
    }
}
