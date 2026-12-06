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
        PlayerContract::class, TransferOffer::class, TransferOfferRevision::class, LoanAgreement::class,
        NationalTeam::class, PlayerNationality::class, NationalTeamCampaign::class, NationalTeamCallup::class,
        NationalTeamCallupEvent::class, PlayerAvailability::class, NationalTeamStaff::class,
        NationalTeamFixture::class, NationalTeamAppearance::class, CalendarEvent::class,
        InternationalCompetition::class, InternationalCompetitionEntry::class, InternationalCompetitionMatch::class,
        FederationUniverseEntity::class, SportsOrganizationEntity::class,
        OrganizationRelationshipEntity::class, LegacyFederationMapEntity::class,
        OrganizationMembershipEntity::class, AuthorityDelegationEntity::class],
    version = 13,
    exportSchema = false
)
abstract class WinnerDatabase : RoomDatabase() {
    abstract fun teamDao(): TeamDao
    abstract fun playerDao(): PlayerDao
    abstract fun registrationDao(): RegistrationDao
    abstract fun transferDao(): TransferDao
    abstract fun transferMarketDao(): TransferMarketDao
    abstract fun nationalTeamDao(): NationalTeamDao
    abstract fun calendarEventDao(): CalendarEventDao
    abstract fun internationalCompetitionDao(): InternationalCompetitionDao
    abstract fun internationalCareerStatsDao(): InternationalCareerStatsDao
    abstract fun competitionDao(): CompetitionDao
    abstract fun seasonDao(): SeasonDao
    abstract fun competitionEntryDao(): CompetitionEntryDao
    abstract fun matchDao(): MatchDao
    abstract fun federationDao(): FederationDao
    abstract fun leagueDivisionDao(): LeagueDivisionDao
    abstract fun federationUniverseDao(): FederationUniverseRoomDao
    abstract fun sportsOrganizationDao(): SportsOrganizationRoomDao
    abstract fun organizationRelationshipDao(): OrganizationRelationshipRoomDao
    abstract fun legacyFederationMapDao(): LegacyFederationMapRoomDao
    abstract fun organizationMembershipDao(): OrganizationMembershipRoomDao
    abstract fun authorityDelegationDao(): AuthorityDelegationRoomDao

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

        internal val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE players ADD COLUMN birthDateEpochMillis INTEGER")
                db.execSQL("ALTER TABLE players ADD COLUMN gender TEXT")
                db.execSQL("CREATE TABLE IF NOT EXISTS national_teams (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, countryCode TEXT NOT NULL, teamCategory TEXT NOT NULL, confederationCode TEXT NOT NULL, logoUri TEXT, headCoachName TEXT, associationName TEXT, isPlayable INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_national_teams_countryCode_teamCategory ON national_teams(countryCode, teamCategory)")
                db.execSQL("CREATE TABLE IF NOT EXISTS player_nationalities (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, playerId INTEGER NOT NULL, countryCode TEXT NOT NULL, eligibilityStatus TEXT NOT NULL, eligibilityBasis TEXT NOT NULL, sportingSwitchStatus TEXT NOT NULL, acquiredAtEpochMillis INTEGER, isPrimary INTEGER NOT NULL, sourceNote TEXT NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_player_nationalities_playerId_countryCode ON player_nationalities(playerId, countryCode)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_player_nationalities_countryCode ON player_nationalities(countryCode)")
                db.execSQL("CREATE TABLE IF NOT EXISTS national_team_campaigns (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, nationalTeamId INTEGER NOT NULL, name TEXT NOT NULL, squadLevel TEXT NOT NULL, campaignType TEXT NOT NULL, competitionId INTEGER, seasonId INTEGER, windowStartEpochMillis INTEGER, windowEndEpochMillis INTEGER, selectionDeadlineEpochMillis INTEGER, rosterLimit INTEGER NOT NULL, goalkeeperLimit INTEGER NOT NULL, status TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_national_team_campaigns_nationalTeamId ON national_team_campaigns(nationalTeamId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS national_team_callups (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, campaignId INTEGER NOT NULL, playerId INTEGER NOT NULL, status TEXT NOT NULL, squadStage TEXT NOT NULL, shirtNumber INTEGER, squadRole TEXT NOT NULL, calledAtEpochMillis INTEGER NOT NULL, decisionAtEpochMillis INTEGER, replacedByCallupId INTEGER)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_national_team_callups_campaignId_playerId ON national_team_callups(campaignId, playerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_national_team_callups_playerId ON national_team_callups(playerId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS national_team_callup_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, callupId INTEGER NOT NULL, eventType TEXT NOT NULL, previousStatus TEXT, newStatus TEXT NOT NULL, reason TEXT NOT NULL, actor TEXT NOT NULL, occurredAtEpochMillis INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_national_team_callup_events_callupId ON national_team_callup_events(callupId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS player_availability (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, playerId INTEGER NOT NULL, availabilityType TEXT NOT NULL, startEpochMillis INTEGER NOT NULL, endEpochMillis INTEGER, note TEXT NOT NULL, source TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_player_availability_playerId ON player_availability(playerId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS national_team_staff (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, nationalTeamId INTEGER NOT NULL, staffName TEXT NOT NULL, role TEXT NOT NULL, startEpochMillis INTEGER NOT NULL, endEpochMillis INTEGER, isActive INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_national_team_staff_nationalTeamId ON national_team_staff(nationalTeamId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS national_team_fixtures (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, campaignId INTEGER NOT NULL, nationalTeamId INTEGER NOT NULL, opponentCountryCode TEXT, opponentName TEXT NOT NULL, kickoffEpochMillis INTEGER NOT NULL, venue TEXT, isHome INTEGER NOT NULL, fixtureType TEXT NOT NULL, status TEXT NOT NULL, goalsFor INTEGER, goalsAgainst INTEGER)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_national_team_fixtures_campaignId ON national_team_fixtures(campaignId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS national_team_appearances (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, fixtureId INTEGER NOT NULL, playerId INTEGER NOT NULL, started INTEGER NOT NULL, minutesPlayed INTEGER NOT NULL, goals INTEGER NOT NULL, assists INTEGER NOT NULL, yellowCards INTEGER NOT NULL, redCard INTEGER NOT NULL, rating REAL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_national_team_appearances_fixtureId_playerId ON national_team_appearances(fixtureId, playerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_national_team_appearances_playerId ON national_team_appearances(playerId)")
            }
        }

        internal val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS calendar_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sourceType TEXT NOT NULL, sourceId INTEGER NOT NULL, eventType TEXT NOT NULL, title TEXT NOT NULL, startEpochMillis INTEGER NOT NULL, endEpochMillis INTEGER, timeZoneId TEXT, venue TEXT, status TEXT NOT NULL, competitionId INTEGER, seasonId INTEGER, campaignId INTEGER, clubHomeTeamId INTEGER, clubAwayTeamId INTEGER, nationalTeamId INTEGER)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_calendar_events_sourceType_sourceId ON calendar_events(sourceType, sourceId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_calendar_events_startEpochMillis ON calendar_events(startEpochMillis)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_calendar_events_eventType ON calendar_events(eventType)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_calendar_events_competitionId ON calendar_events(competitionId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_calendar_events_nationalTeamId ON calendar_events(nationalTeamId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_calendar_events_clubHomeTeamId ON calendar_events(clubHomeTeamId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_calendar_events_clubAwayTeamId ON calendar_events(clubAwayTeamId)")
            }
        }


        internal val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS international_competitions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, confederationCode TEXT NOT NULL, competitionType TEXT NOT NULL, gender TEXT NOT NULL, ageCategory TEXT NOT NULL, seasonLabel TEXT NOT NULL, teamsPerGroup INTEGER NOT NULL, qualifiersPerGroup INTEGER NOT NULL, doubleRoundGroupStage INTEGER NOT NULL, knockoutLegs INTEGER NOT NULL, hasThirdPlacePlayoff INTEGER NOT NULL, status TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_international_competitions_confederationCode ON international_competitions(confederationCode)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_international_competitions_status ON international_competitions(status)")
                db.execSQL("CREATE TABLE IF NOT EXISTS international_competition_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, competitionId INTEGER NOT NULL, nationalTeamId INTEGER NOT NULL, groupCode TEXT NOT NULL, seed INTEGER, status TEXT NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_international_competition_entries_competitionId_nationalTeamId ON international_competition_entries(competitionId, nationalTeamId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_international_competition_entries_competitionId_groupCode ON international_competition_entries(competitionId, groupCode)")
                db.execSQL("CREATE TABLE IF NOT EXISTS international_competition_matches (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, competitionId INTEGER NOT NULL, stage TEXT NOT NULL, groupCode TEXT, matchday INTEGER, homeNationalTeamId INTEGER NOT NULL, awayNationalTeamId INTEGER NOT NULL, kickoffEpochMillis INTEGER, status TEXT NOT NULL, homeGoals INTEGER, awayGoals INTEGER, homePenalties INTEGER, awayPenalties INTEGER, tieId TEXT NOT NULL, legNumber INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_international_competition_matches_competitionId_stage_groupCode_matchday ON international_competition_matches(competitionId, stage, groupCode, matchday)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_international_competition_matches_homeNationalTeamId ON international_competition_matches(homeNationalTeamId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_international_competition_matches_awayNationalTeamId ON international_competition_matches(awayNationalTeamId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_international_competition_matches_competitionId_tieId_legNumber ON international_competition_matches(competitionId, tieId, legNumber)")
            }
        }


        internal val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS federation_universes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, mode TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS sports_organizations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, universeId INTEGER NOT NULL, name TEXT NOT NULL, type TEXT NOT NULL, origin TEXT NOT NULL, countryCode TEXT, externalReference TEXT, isActive INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sports_organizations_universeId ON sports_organizations(universeId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sports_organizations_externalReference ON sports_organizations(externalReference)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sports_organizations_universeId_name ON sports_organizations(universeId, name)")
                db.execSQL("CREATE TABLE IF NOT EXISTS organization_relationships (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, fromOrganizationId INTEGER NOT NULL, toOrganizationId INTEGER NOT NULL, type TEXT NOT NULL, validFromEpochMillis INTEGER NOT NULL, validUntilEpochMillis INTEGER)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_organization_relationships_fromOrganizationId_type ON organization_relationships(fromOrganizationId, type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_organization_relationships_toOrganizationId_type ON organization_relationships(toOrganizationId, type)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_organization_relationships_fromOrganizationId_toOrganizationId_type_validFromEpochMillis ON organization_relationships(fromOrganizationId, toOrganizationId, type, validFromEpochMillis)")
                db.execSQL("CREATE TABLE IF NOT EXISTS legacy_federation_map (legacyFederationId INTEGER NOT NULL PRIMARY KEY, organizationId INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_legacy_federation_map_organizationId ON legacy_federation_map(organizationId)")

                // A single BOTH universe supports real references and user-created bodies.
                db.execSQL("INSERT INTO federation_universes (id, name, mode) VALUES (1, 'WINNER Universe', 'BOTH')")

                // Keep every legacy federation ID as the new organization ID.
                // The original federations table remains untouched for backward compatibility.
                db.execSQL("""
                    INSERT INTO sports_organizations
                        (id, universeId, name, type, origin, countryCode, externalReference, isActive)
                    SELECT id, 1, name, 'OTHER', 'IMPORTED',
                           CASE WHEN TRIM(country) = '' THEN NULL ELSE country END,
                           NULL, 1
                    FROM federations
                    ORDER BY id
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO legacy_federation_map (legacyFederationId, organizationId)
                    SELECT id, id FROM federations ORDER BY id
                """.trimIndent())
            }
        }

        internal val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Existing international competitions remain intact and initially unassigned.
                db.execSQL("ALTER TABLE international_competitions ADD COLUMN adminOrganizationId INTEGER")

                db.execSQL("CREATE TABLE IF NOT EXISTS organization_memberships (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, organizationId INTEGER NOT NULL, memberType TEXT NOT NULL, memberId INTEGER, memberCode TEXT, status TEXT NOT NULL, joinedAtEpochMillis INTEGER NOT NULL, leftAtEpochMillis INTEGER)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_organization_memberships_organizationId_memberType_memberId ON organization_memberships(organizationId, memberType, memberId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_organization_memberships_organizationId_memberType_memberCode ON organization_memberships(organizationId, memberType, memberCode)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_organization_memberships_memberType_memberId ON organization_memberships(memberType, memberId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_organization_memberships_status ON organization_memberships(status)")

                db.execSQL("CREATE TABLE IF NOT EXISTS authority_delegations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, grantingOrganizationId INTEGER NOT NULL, receivingOrganizationId INTEGER NOT NULL, competitionId INTEGER, authorityScope TEXT NOT NULL, validFromEpochMillis INTEGER NOT NULL, validUntilEpochMillis INTEGER, status TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_authority_delegations_grantingOrganizationId ON authority_delegations(grantingOrganizationId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_authority_delegations_receivingOrganizationId ON authority_delegations(receivingOrganizationId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_authority_delegations_competitionId ON authority_delegations(competitionId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_authority_delegations_grantingOrganizationId_receivingOrganizationId_competitionId_authorityScope_validFromEpochMillis ON authority_delegations(grantingOrganizationId, receivingOrganizationId, competitionId, authorityScope, validFromEpochMillis)")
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13).addCallback(DEFAULT_DATA_CALLBACK).build().also { INSTANCE = it }
            }
    }
}
