package com.starknova.winner.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.withTransaction

@Entity(
    tableName = "organization_memberships",
    indices = [
        Index(value = ["organizationId", "memberType", "memberId"], unique = true),
        Index(value = ["organizationId", "memberType", "memberCode"], unique = true),
        Index(value = ["memberType", "memberId"]),
        Index(value = ["status"])
    ]
)
data class OrganizationMembershipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val organizationId: Long,
    val memberType: String,
    val memberId: Long?,
    val memberCode: String? = null,
    val status: String = "ACTIVE",
    val joinedAtEpochMillis: Long,
    val leftAtEpochMillis: Long? = null
)

@Entity(
    tableName = "authority_delegations",
    indices = [
        Index(value = ["grantingOrganizationId"]),
        Index(value = ["receivingOrganizationId"]),
        Index(value = ["competitionId"]),
        Index(value = ["grantingOrganizationId", "receivingOrganizationId", "competitionId", "authorityScope", "validFromEpochMillis"], unique = true)
    ]
)
data class AuthorityDelegationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val grantingOrganizationId: Long,
    val receivingOrganizationId: Long,
    val competitionId: Long?,
    val authorityScope: String,
    val validFromEpochMillis: Long,
    val validUntilEpochMillis: Long? = null,
    val status: String = "ACTIVE"
)

@Dao
interface OrganizationMembershipRoomDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: OrganizationMembershipEntity): Long

    @Query("SELECT * FROM organization_memberships WHERE organizationId = :organizationId AND status = 'ACTIVE' ORDER BY joinedAtEpochMillis, id")
    suspend fun listActive(organizationId: Long): List<OrganizationMembershipEntity>

    @Query("UPDATE organization_memberships SET status = 'ENDED', leftAtEpochMillis = :endedAt WHERE id = :membershipId AND status = 'ACTIVE' AND joinedAtEpochMillis < :endedAt")
    suspend fun endMembership(membershipId: Long, endedAt: Long): Int
}

@Dao
interface AuthorityDelegationRoomDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: AuthorityDelegationEntity): Long

    @Query("""
        SELECT * FROM authority_delegations
        WHERE grantingOrganizationId = :grantor
          AND receivingOrganizationId = :receiver
          AND (competitionId = :competitionId OR competitionId IS NULL)
          AND authorityScope = :scope
          AND status = 'ACTIVE'
          AND validFromEpochMillis <= :at
          AND (validUntilEpochMillis IS NULL OR validUntilEpochMillis > :at)
        ORDER BY competitionId IS NULL, validFromEpochMillis DESC
        LIMIT 1
    """)
    suspend fun findActive(grantor: Long, receiver: Long, competitionId: Long, scope: String, at: Long): AuthorityDelegationEntity?
}

enum class OrganizationMemberType { ORGANIZATION, CLUB, NATIONAL_TEAM, COUNTRY }
enum class AuthorityScope { COMPETITION_ADMINISTRATION, COMPETITION_ORGANIZATION, DISCIPLINARY, REGISTRATION }

class InternationalOrganizationAdministrationRepository(private val database: WinnerDatabase) {

    suspend fun addMember(
        organizationId: Long,
        memberType: OrganizationMemberType,
        memberId: Long,
        joinedAtEpochMillis: Long
    ): Long = database.withTransaction {
        require(memberId > 0) { "Member ID must be positive" }
        val organization = requireNotNull(database.sportsOrganizationDao().getById(organizationId)) {
            "Organization does not exist"
        }
        when (memberType) {
            OrganizationMemberType.ORGANIZATION -> {
                val memberOrganization = requireNotNull(database.sportsOrganizationDao().getById(memberId)) { "Member organization does not exist" }
                require(memberOrganization.universeId == organization.universeId) { "Member organization must belong to the same universe" }
            }
            OrganizationMemberType.CLUB ->
                require(database.teamDao().getById(memberId) != null) { "Club does not exist" }
            OrganizationMemberType.NATIONAL_TEAM ->
                require(database.nationalTeamDao().getNationalTeam(memberId) != null) { "National team does not exist" }
            OrganizationMemberType.COUNTRY -> error("Use addCountryMember with an ISO country code")
        }
        database.organizationMembershipDao().insert(
            OrganizationMembershipEntity(
                organizationId = organizationId,
                memberType = memberType.name,
                memberId = memberId,
                joinedAtEpochMillis = joinedAtEpochMillis
            )
        )
    }

    suspend fun addCountryMember(
        organizationId: Long,
        countryCode: String,
        joinedAtEpochMillis: Long
    ): Long = database.withTransaction {
        val normalizedCode = countryCode.trim().uppercase()
        require(normalizedCode.matches(Regex("^[A-Z]{2}$"))) { "Country code must be ISO alpha-2" }
        require(database.sportsOrganizationDao().getById(organizationId) != null) {
            "Organization does not exist"
        }
        database.organizationMembershipDao().insert(
            OrganizationMembershipEntity(
                organizationId = organizationId,
                memberType = OrganizationMemberType.COUNTRY.name,
                memberId = null,
                memberCode = normalizedCode,
                joinedAtEpochMillis = joinedAtEpochMillis
            )
        )
    }

    suspend fun endMembership(membershipId: Long, endedAtEpochMillis: Long): Boolean =
        database.organizationMembershipDao().endMembership(membershipId, endedAtEpochMillis) == 1

    suspend fun listActiveMembers(organizationId: Long): List<OrganizationMembershipEntity> =
        database.organizationMembershipDao().listActive(organizationId)

    suspend fun delegateAuthority(
        grantingOrganizationId: Long,
        receivingOrganizationId: Long,
        competitionId: Long?,
        scope: AuthorityScope,
        validFromEpochMillis: Long,
        validUntilEpochMillis: Long? = null
    ): Long = database.withTransaction {
        require(grantingOrganizationId != receivingOrganizationId) { "Self-delegation is not allowed" }
        require(validUntilEpochMillis == null || validUntilEpochMillis > validFromEpochMillis) {
            "Delegation end must be after its start"
        }
        val grantor = requireNotNull(database.sportsOrganizationDao().getById(grantingOrganizationId)) {
            "Granting organization does not exist"
        }
        val receiver = requireNotNull(database.sportsOrganizationDao().getById(receivingOrganizationId)) {
            "Receiving organization does not exist"
        }
        require(grantor.universeId == receiver.universeId) { "Organizations must belong to the same universe" }
        if (competitionId != null) {
            val competition = requireNotNull(database.internationalCompetitionDao().getCompetition(competitionId)) {
                "International competition does not exist"
            }
            require(competition.adminOrganizationId == grantingOrganizationId) {
                "Only the current competition administrator can delegate its authority"
            }
        }
        database.authorityDelegationDao().insert(
            AuthorityDelegationEntity(
                grantingOrganizationId = grantingOrganizationId,
                receivingOrganizationId = receivingOrganizationId,
                competitionId = competitionId,
                authorityScope = scope.name,
                validFromEpochMillis = validFromEpochMillis,
                validUntilEpochMillis = validUntilEpochMillis
            )
        )
    }

    suspend fun setCompetitionAdministrator(
        competitionId: Long,
        organizationId: Long,
        atEpochMillis: Long
    ) = database.withTransaction {
        val competition = requireNotNull(database.internationalCompetitionDao().getCompetition(competitionId)) {
            "International competition does not exist"
        }
        val organization = requireNotNull(database.sportsOrganizationDao().getById(organizationId)) {
            "Organization does not exist"
        }
        require(organization.isActive) { "Inactive organizations cannot administer competitions" }
        if (competition.adminOrganizationId != null && competition.adminOrganizationId != organizationId) {
            val delegation = database.authorityDelegationDao().findActive(
                competition.adminOrganizationId,
                organizationId,
                competitionId,
                AuthorityScope.COMPETITION_ADMINISTRATION.name,
                atEpochMillis
            )
            require(delegation != null) { "New administrator has no active delegated authority" }
        }
        database.internationalCompetitionDao().setAdministrator(competitionId, organizationId)
    }
}
