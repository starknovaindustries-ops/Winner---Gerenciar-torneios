package com.starknova.winner.domain.federation

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FederationUseCasesTest {
    private class FakeFederationRepository : FederationRepository {
        val universes = mutableMapOf(1L to FederationUniverse(1, "Meu universo", FederationUniverseMode.BOTH))
        val organizations = mutableListOf<SportsOrganization>()
        val relationships = mutableListOf<OrganizationRelationship>()
        private var nextOrganizationId = 1L
        private var nextRelationshipId = 1L

        override suspend fun getUniverse(universeId: Long) = universes[universeId]
        override suspend fun getOrganization(organizationId: Long) =
            organizations.firstOrNull { it.id == organizationId }
        override suspend fun listOrganizations(universeId: Long) =
            organizations.filter { it.universeId == universeId }
        override suspend fun listRelationships(universeId: Long): List<OrganizationRelationship> {
            val ids = organizations.filter { it.universeId == universeId }.map { it.id }.toSet()
            return relationships.filter { it.fromOrganizationId in ids && it.toOrganizationId in ids }
        }
        override suspend fun insertOrganization(organization: SportsOrganization): Long {
            val id = nextOrganizationId++
            organizations += organization.copy(id = id)
            return id
        }
        override suspend fun insertRelationship(relationship: OrganizationRelationship): Long {
            val id = nextRelationshipId++
            relationships += relationship.copy(id = id)
            return id
        }
    }

    @Test fun bothUniverseAcceptsRealAndCustomOrganizations() = runBlocking {
        val repository = FakeFederationRepository()
        val create = CreateSportsOrganizationUseCase(repository)
        create(CreateSportsOrganizationCommand(1, " FIFA ", SportsOrganizationType.WORLD_BODY, OrganizationOrigin.REAL_REFERENCE))
        create(CreateSportsOrganizationCommand(1, "Liga Inventada", SportsOrganizationType.LEAGUE_OPERATOR, OrganizationOrigin.CUSTOM))
        assertEquals(listOf("FIFA", "Liga Inventada"), repository.organizations.map { it.name })
    }

    @Test fun multipleIndependentInternationalBodiesCanBeCreated() = runBlocking {
        val repository = FakeFederationRepository()
        val create = CreateSportsOrganizationUseCase(repository)
        val ids = listOf("FIFA", "FIFB", "FIFAL").map { acronym ->
            create(CreateSportsOrganizationCommand(
                1, acronym, SportsOrganizationType.WORLD_BODY, OrganizationOrigin.CUSTOM
            ))
        }
        assertEquals(3, ids.toSet().size)
        assertEquals(listOf("FIFA", "FIFB", "FIFAL"), repository.organizations.map { it.name })
    }

    @Test fun customUniverseRejectsRealReferenceOrigin() = runBlocking {
        val repository = FakeFederationRepository()
        repository.universes[2] = FederationUniverse(2, "Custom", FederationUniverseMode.CUSTOM)
        val create = CreateSportsOrganizationUseCase(repository)
        assertThrows(FederationDomainError.OriginNotAllowed::class.java) {
            runBlocking {
                create(CreateSportsOrganizationCommand(2, "FIFA", SportsOrganizationType.WORLD_BODY, OrganizationOrigin.REAL_REFERENCE))
            }
        }
        assertEquals(0, repository.organizations.size)
    }

    @Test fun blankOrganizationNameIsRejectedWithoutWrite() = runBlocking {
        val repository = FakeFederationRepository()
        val create = CreateSportsOrganizationUseCase(repository)
        assertThrows(FederationDomainError.BlankOrganizationName::class.java) {
            runBlocking {
                create(CreateSportsOrganizationCommand(1, "   ", SportsOrganizationType.OTHER, OrganizationOrigin.CUSTOM))
            }
        }
        assertEquals(0, repository.organizations.size)
    }

    @Test fun validSubordinationCanBeCreated() = runBlocking {
        val repository = FakeFederationRepository()
        val create = CreateSportsOrganizationUseCase(repository)
        val confederation = create(CreateSportsOrganizationCommand(1, "Confederação", SportsOrganizationType.CONTINENTAL_CONFEDERATION, OrganizationOrigin.CUSTOM))
        val association = create(CreateSportsOrganizationCommand(1, "Associação", SportsOrganizationType.NATIONAL_ASSOCIATION, OrganizationOrigin.CUSTOM))
        val add = AddOrganizationRelationshipUseCase(repository)
        add(AddOrganizationRelationshipCommand(association, confederation, OrganizationRelationshipType.SUBORDINATE_TO, 100))
        assertEquals(1, repository.relationships.size)
    }

    @Test fun indirectHierarchyCycleIsRejected() = runBlocking {
        val repository = FakeFederationRepository()
        val create = CreateSportsOrganizationUseCase(repository)
        val a = create(CreateSportsOrganizationCommand(1, "A", SportsOrganizationType.OTHER, OrganizationOrigin.CUSTOM))
        val b = create(CreateSportsOrganizationCommand(1, "B", SportsOrganizationType.OTHER, OrganizationOrigin.CUSTOM))
        val c = create(CreateSportsOrganizationCommand(1, "C", SportsOrganizationType.OTHER, OrganizationOrigin.CUSTOM))
        val add = AddOrganizationRelationshipUseCase(repository)
        add(AddOrganizationRelationshipCommand(a, b, OrganizationRelationshipType.SUBORDINATE_TO, 0))
        add(AddOrganizationRelationshipCommand(b, c, OrganizationRelationshipType.SUBORDINATE_TO, 0))
        assertThrows(FederationDomainError.HierarchyCycle::class.java) {
            runBlocking {
                add(AddOrganizationRelationshipCommand(c, a, OrganizationRelationshipType.SUBORDINATE_TO, 0))
            }
        }
        assertEquals(2, repository.relationships.size)
    }

    @Test fun cooperationDoesNotCreateHierarchyCycle() = runBlocking {
        val repository = FakeFederationRepository()
        val create = CreateSportsOrganizationUseCase(repository)
        val a = create(CreateSportsOrganizationCommand(1, "A", SportsOrganizationType.OTHER, OrganizationOrigin.CUSTOM))
        val b = create(CreateSportsOrganizationCommand(1, "B", SportsOrganizationType.OTHER, OrganizationOrigin.CUSTOM))
        val add = AddOrganizationRelationshipUseCase(repository)
        add(AddOrganizationRelationshipCommand(a, b, OrganizationRelationshipType.COOPERATES_WITH, 0))
        add(AddOrganizationRelationshipCommand(b, a, OrganizationRelationshipType.COOPERATES_WITH, 0))
        assertEquals(2, repository.relationships.size)
    }

    @Test fun organizationsFromDifferentUniversesCannotBeRelated() = runBlocking {
        val repository = FakeFederationRepository()
        repository.universes[2] = FederationUniverse(2, "Outro", FederationUniverseMode.BOTH)
        val create = CreateSportsOrganizationUseCase(repository)
        val a = create(CreateSportsOrganizationCommand(1, "A", SportsOrganizationType.OTHER, OrganizationOrigin.CUSTOM))
        val b = create(CreateSportsOrganizationCommand(2, "B", SportsOrganizationType.OTHER, OrganizationOrigin.CUSTOM))
        val add = AddOrganizationRelationshipUseCase(repository)
        assertThrows(FederationDomainError.CrossUniverseRelationship::class.java) {
            runBlocking {
                add(AddOrganizationRelationshipCommand(a, b, OrganizationRelationshipType.MEMBER_OF, 0))
            }
        }
        assertEquals(0, repository.relationships.size)
    }

    @Test fun expiredRelationshipDoesNotCauseCycleForLaterPeriod() = runBlocking {
        val repository = FakeFederationRepository()
        val create = CreateSportsOrganizationUseCase(repository)
        val a = create(CreateSportsOrganizationCommand(1, "A", SportsOrganizationType.OTHER, OrganizationOrigin.CUSTOM))
        val b = create(CreateSportsOrganizationCommand(1, "B", SportsOrganizationType.OTHER, OrganizationOrigin.CUSTOM))
        val add = AddOrganizationRelationshipUseCase(repository)
        add(AddOrganizationRelationshipCommand(a, b, OrganizationRelationshipType.SUBORDINATE_TO, 0, 10))
        add(AddOrganizationRelationshipCommand(b, a, OrganizationRelationshipType.SUBORDINATE_TO, 10, 20))
        assertEquals(2, repository.relationships.size)
    }

    @Test fun overlappingDuplicateRelationshipIsRejected() = runBlocking {
        val repository = FakeFederationRepository()
        val create = CreateSportsOrganizationUseCase(repository)
        val a = create(CreateSportsOrganizationCommand(1, "A", SportsOrganizationType.OTHER, OrganizationOrigin.CUSTOM))
        val b = create(CreateSportsOrganizationCommand(1, "B", SportsOrganizationType.OTHER, OrganizationOrigin.CUSTOM))
        val add = AddOrganizationRelationshipUseCase(repository)
        add(AddOrganizationRelationshipCommand(a, b, OrganizationRelationshipType.MEMBER_OF, 0, 100))
        assertThrows(FederationDomainError.DuplicateRelationship::class.java) {
            runBlocking {
                add(AddOrganizationRelationshipCommand(a, b, OrganizationRelationshipType.MEMBER_OF, 50, 150))
            }
        }
        assertEquals(1, repository.relationships.size)
    }
}
