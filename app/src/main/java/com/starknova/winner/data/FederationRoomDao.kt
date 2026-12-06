package com.starknova.winner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface FederationUniverseRoomDao {
    @Query("SELECT * FROM federation_universes WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FederationUniverseEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: FederationUniverseEntity): Long
}

@Dao
interface SportsOrganizationRoomDao {
    @Query("SELECT * FROM sports_organizations WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SportsOrganizationEntity?

    @Query("SELECT * FROM sports_organizations WHERE universeId = :universeId ORDER BY name COLLATE NOCASE")
    suspend fun listForUniverse(universeId: Long): List<SportsOrganizationEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: SportsOrganizationEntity): Long
}

@Dao
interface OrganizationRelationshipRoomDao {
    @Query("""
        SELECT r.* FROM organization_relationships r
        INNER JOIN sports_organizations o ON o.id = r.fromOrganizationId
        WHERE o.universeId = :universeId
        ORDER BY r.validFromEpochMillis, r.id
    """)
    suspend fun listForUniverse(universeId: Long): List<OrganizationRelationshipEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: OrganizationRelationshipEntity): Long
}

@Dao
interface LegacyFederationMapRoomDao {
    @Query("SELECT * FROM legacy_federation_map WHERE legacyFederationId = :legacyId LIMIT 1")
    suspend fun getByLegacyId(legacyId: Long): LegacyFederationMapEntity?

    @Query("SELECT COUNT(*) FROM legacy_federation_map")
    suspend fun count(): Int
}
