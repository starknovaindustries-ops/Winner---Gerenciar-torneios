package com.starknova.winner.domain.federation

/**
 * Persistence contract. Implementations must keep each write atomic and enforce
 * uniqueness again inside the database transaction to protect concurrent callers.
 */
interface FederationRepository {
    suspend fun getUniverse(universeId: Long): FederationUniverse?
    suspend fun getOrganization(organizationId: Long): SportsOrganization?
    suspend fun listOrganizations(universeId: Long): List<SportsOrganization>
    suspend fun listRelationships(universeId: Long): List<OrganizationRelationship>
    suspend fun insertOrganization(organization: SportsOrganization): Long
    suspend fun insertRelationship(relationship: OrganizationRelationship): Long
}

data class CreateSportsOrganizationCommand(
    val universeId: Long,
    val name: String,
    val type: SportsOrganizationType,
    val origin: OrganizationOrigin,
    val countryCode: String? = null,
    val externalReference: String? = null
)

class CreateSportsOrganizationUseCase(private val repository: FederationRepository) {
    suspend operator fun invoke(command: CreateSportsOrganizationCommand): Long {
        val name = command.name.trim()
        if (name.isEmpty()) throw FederationDomainError.BlankOrganizationName
        val universe = repository.getUniverse(command.universeId)
            ?: throw FederationDomainError.InvalidUniverse
        FederationUniversePolicy.validateOrigin(universe.mode, command.origin)
        return repository.insertOrganization(
            SportsOrganization(
                universeId = universe.id,
                name = name,
                type = command.type,
                origin = command.origin,
                countryCode = command.countryCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() },
                externalReference = command.externalReference?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
    }
}

data class AddOrganizationRelationshipCommand(
    val fromOrganizationId: Long,
    val toOrganizationId: Long,
    val type: OrganizationRelationshipType,
    val validFromEpochMillis: Long,
    val validUntilEpochMillis: Long? = null
)

class AddOrganizationRelationshipUseCase(private val repository: FederationRepository) {
    suspend operator fun invoke(command: AddOrganizationRelationshipCommand): Long {
        val from = repository.getOrganization(command.fromOrganizationId)
            ?: throw FederationDomainError.OrganizationNotFound
        val to = repository.getOrganization(command.toOrganizationId)
            ?: throw FederationDomainError.OrganizationNotFound
        if (from.universeId != to.universeId) throw FederationDomainError.CrossUniverseRelationship

        val candidate = OrganizationRelationship(
            fromOrganizationId = from.id,
            toOrganizationId = to.id,
            type = command.type,
            validFromEpochMillis = command.validFromEpochMillis,
            validUntilEpochMillis = command.validUntilEpochMillis
        )
        val organizations = repository.listOrganizations(from.universeId)
        val relationships = repository.listRelationships(from.universeId)
        OrganizationRelationshipPolicy.validate(candidate, organizations, relationships)
        return repository.insertRelationship(candidate)
    }
}
