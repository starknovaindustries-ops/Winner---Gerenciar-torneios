package com.starknova.winner.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "federation_universes")
data class FederationUniverseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mode: String
)

@Entity(
    tableName = "sports_organizations",
    indices = [
        Index(value = ["universeId"]),
        Index(value = ["externalReference"]),
        Index(value = ["universeId", "name"])
    ]
)
data class SportsOrganizationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val universeId: Long,
    val name: String,
    val type: String,
    val origin: String,
    val countryCode: String?,
    val externalReference: String?,
    val isActive: Boolean
)

@Entity(
    tableName = "organization_relationships",
    indices = [
        Index(value = ["fromOrganizationId", "type"]),
        Index(value = ["toOrganizationId", "type"]),
        Index(value = ["fromOrganizationId", "toOrganizationId", "type", "validFromEpochMillis"], unique = true)
    ]
)
data class OrganizationRelationshipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromOrganizationId: Long,
    val toOrganizationId: Long,
    val type: String,
    val validFromEpochMillis: Long,
    val validUntilEpochMillis: Long?
)

@Entity(
    tableName = "legacy_federation_map",
    indices = [Index(value = ["organizationId"], unique = true)]
)
data class LegacyFederationMapEntity(
    @PrimaryKey val legacyFederationId: Long,
    val organizationId: Long
)
