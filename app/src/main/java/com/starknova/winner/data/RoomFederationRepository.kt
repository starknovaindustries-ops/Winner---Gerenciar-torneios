package com.starknova.winner.data

import androidx.room.withTransaction
import com.starknova.winner.domain.federation.FederationRepository
import com.starknova.winner.domain.federation.FederationUniverse
import com.starknova.winner.domain.federation.FederationUniverseMode
import com.starknova.winner.domain.federation.OrganizationOrigin
import com.starknova.winner.domain.federation.OrganizationRelationship
import com.starknova.winner.domain.federation.OrganizationRelationshipPolicy
import com.starknova.winner.domain.federation.SportsOrganization
import com.starknova.winner.domain.federation.SportsOrganizationType

/**
 * Room adapter for federation domain use cases. Relationship validation and insertion
 * run in the same SQLite transaction to prevent concurrent hierarchy races.
 */
class RoomFederationRepository(private val database: WinnerDatabase) : FederationRepository {
    override suspend fun getUniverse(universeId: Long): FederationUniverse? =
        database.federationUniverseDao().getById(universeId)?.toDomain()

    override suspend fun getOrganization(organizationId: Long): SportsOrganization? =
        database.sportsOrganizationDao().getById(organizationId)?.toDomain()

    override suspend fun listOrganizations(universeId: Long): List<SportsOrganization> =
        database.sportsOrganizationDao().listForUniverse(universeId).map { it.toDomain() }

    override suspend fun listRelationships(universeId: Long): List<OrganizationRelationship> =
        database.organizationRelationshipDao().listForUniverse(universeId).map { it.toDomain() }

    override suspend fun insertOrganization(organization: SportsOrganization): Long =
        database.sportsOrganizationDao().insert(organization.toEntity())

    override suspend fun insertRelationship(relationship: OrganizationRelationship): Long =
        database.withTransaction {
            val from = database.sportsOrganizationDao().getById(relationship.fromOrganizationId)
                ?: throw IllegalArgumentException("Organization does not exist")
            val to = database.sportsOrganizationDao().getById(relationship.toOrganizationId)
                ?: throw IllegalArgumentException("Organization does not exist")
            require(from.universeId == to.universeId) { "Organizations must belong to the same universe" }
            val organizations = database.sportsOrganizationDao().listForUniverse(from.universeId).map { it.toDomain() }
            val relationships = database.organizationRelationshipDao().listForUniverse(from.universeId).map { it.toDomain() }
            OrganizationRelationshipPolicy.validate(relationship, organizations, relationships)
            database.organizationRelationshipDao().insert(relationship.toEntity())
        }
}

private fun FederationUniverseEntity.toDomain() = FederationUniverse(
    id = id,
    name = name,
    mode = FederationUniverseMode.valueOf(mode)
)

private fun SportsOrganizationEntity.toDomain() = SportsOrganization(
    id = id,
    universeId = universeId,
    name = name,
    type = SportsOrganizationType.valueOf(type),
    origin = OrganizationOrigin.valueOf(origin),
    countryCode = countryCode,
    externalReference = externalReference,
    isActive = isActive
)

private fun OrganizationRelationshipEntity.toDomain() = OrganizationRelationship(
    id = id,
    fromOrganizationId = fromOrganizationId,
    toOrganizationId = toOrganizationId,
    type = com.starknova.winner.domain.federation.OrganizationRelationshipType.valueOf(type),
    validFromEpochMillis = validFromEpochMillis,
    validUntilEpochMillis = validUntilEpochMillis
)

private fun SportsOrganization.toEntity() = SportsOrganizationEntity(
    id = id,
    universeId = universeId,
    name = name,
    type = type.name,
    origin = origin.name,
    countryCode = countryCode,
    externalReference = externalReference,
    isActive = isActive
)

private fun OrganizationRelationship.toEntity() = OrganizationRelationshipEntity(
    id = id,
    fromOrganizationId = fromOrganizationId,
    toOrganizationId = toOrganizationId,
    type = type.name,
    validFromEpochMillis = validFromEpochMillis,
    validUntilEpochMillis = validUntilEpochMillis
)
