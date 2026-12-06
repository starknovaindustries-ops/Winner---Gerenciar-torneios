package com.starknova.winner.domain.federation

/**
 * Domain foundation for mixed real/custom federation universes.
 * These types are deliberately independent from Android and Compose.
 */
enum class FederationUniverseMode { REAL, CUSTOM, BOTH }
enum class OrganizationOrigin { REAL_REFERENCE, CUSTOM, IMPORTED }
enum class SportsOrganizationType {
    WORLD_BODY, CONTINENTAL_CONFEDERATION, NATIONAL_ASSOCIATION,
    REGIONAL_ASSOCIATION, STATE_ASSOCIATION, LOCAL_ASSOCIATION,
    LEAGUE_OPERATOR, CUP_OPERATOR, OTHER
}
enum class OrganizationRelationshipType {
    SUBORDINATE_TO, MEMBER_OF, RECOGNIZED_BY,
    DELEGATED_AUTHORITY_TO, COOPERATES_WITH
}

data class FederationUniverse(
    val id: Long,
    val name: String,
    val mode: FederationUniverseMode
)

data class SportsOrganization(
    val id: Long = 0,
    val universeId: Long,
    val name: String,
    val type: SportsOrganizationType,
    val origin: OrganizationOrigin,
    val countryCode: String? = null,
    val externalReference: String? = null,
    val isActive: Boolean = true
)

data class OrganizationRelationship(
    val id: Long = 0,
    val fromOrganizationId: Long,
    val toOrganizationId: Long,
    val type: OrganizationRelationshipType,
    val validFromEpochMillis: Long,
    val validUntilEpochMillis: Long? = null
)

sealed class FederationDomainError(message: String) : IllegalArgumentException(message) {
    data object BlankOrganizationName : FederationDomainError("Organization name cannot be blank")
    data object InvalidUniverse : FederationDomainError("Universe does not exist")
    data object OriginNotAllowed : FederationDomainError("Organization origin is not allowed by universe mode")
    data object OrganizationNotFound : FederationDomainError("Organization does not exist")
    data object CrossUniverseRelationship : FederationDomainError("Organizations must belong to the same universe")
    data object SelfRelationship : FederationDomainError("An organization cannot be related to itself")
    data object InvalidRelationshipPeriod : FederationDomainError("Relationship end must be after its start")
    data object DuplicateRelationship : FederationDomainError("An equivalent relationship already exists for an overlapping period")
    data object HierarchyCycle : FederationDomainError("SUBORDINATE_TO relationship would create a hierarchy cycle")
}

/** Pure policy: no database, Android, UI, or side effects. */
object FederationUniversePolicy {
    fun validateOrigin(mode: FederationUniverseMode, origin: OrganizationOrigin) {
        val allowed = when (mode) {
            FederationUniverseMode.REAL -> origin == OrganizationOrigin.REAL_REFERENCE
            FederationUniverseMode.CUSTOM -> origin == OrganizationOrigin.CUSTOM
            FederationUniverseMode.BOTH -> true
        }
        if (!allowed) throw FederationDomainError.OriginNotAllowed
    }
}

object OrganizationRelationshipPolicy {
    fun validate(
        candidate: OrganizationRelationship,
        organizations: Collection<SportsOrganization>,
        existing: Collection<OrganizationRelationship>
    ) {
        if (candidate.fromOrganizationId == candidate.toOrganizationId) {
            throw FederationDomainError.SelfRelationship
        }
        if (candidate.validUntilEpochMillis != null &&
            candidate.validUntilEpochMillis <= candidate.validFromEpochMillis
        ) throw FederationDomainError.InvalidRelationshipPeriod

        val from = organizations.firstOrNull { it.id == candidate.fromOrganizationId }
            ?: throw FederationDomainError.OrganizationNotFound
        val to = organizations.firstOrNull { it.id == candidate.toOrganizationId }
            ?: throw FederationDomainError.OrganizationNotFound
        if (from.universeId != to.universeId) throw FederationDomainError.CrossUniverseRelationship

        val duplicate = existing.any {
            it.fromOrganizationId == candidate.fromOrganizationId &&
                it.toOrganizationId == candidate.toOrganizationId &&
                it.type == candidate.type && periodsOverlap(it, candidate)
        }
        if (duplicate) throw FederationDomainError.DuplicateRelationship

        if (candidate.type == OrganizationRelationshipType.SUBORDINATE_TO &&
            createsHierarchyCycle(candidate, existing)
        ) throw FederationDomainError.HierarchyCycle
    }

    private fun periodsOverlap(a: OrganizationRelationship, b: OrganizationRelationship): Boolean {
        val aEnd = a.validUntilEpochMillis ?: Long.MAX_VALUE
        val bEnd = b.validUntilEpochMillis ?: Long.MAX_VALUE
        return a.validFromEpochMillis < bEnd && b.validFromEpochMillis < aEnd
    }

    private fun createsHierarchyCycle(
        candidate: OrganizationRelationship,
        existing: Collection<OrganizationRelationship>
    ): Boolean {
        // from -> to means "from is subordinate to to".
        // Adding A -> B is cyclic when B already reaches A through active hierarchy edges.
        val edges = existing.filter {
            it.type == OrganizationRelationshipType.SUBORDINATE_TO &&
                periodsOverlap(it, candidate)
        }
        val adjacency = edges.groupBy({ it.fromOrganizationId }, { it.toOrganizationId })
        val pending = ArrayDeque<Long>()
        val visited = mutableSetOf<Long>()
        pending.add(candidate.toOrganizationId)
        while (pending.isNotEmpty()) {
            val current = pending.removeFirst()
            if (current == candidate.fromOrganizationId) return true
            if (visited.add(current)) adjacency[current].orEmpty().forEach(pending::addLast)
        }
        return false
    }
}
