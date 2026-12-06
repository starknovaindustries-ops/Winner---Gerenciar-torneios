package com.starknova.winner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.starknova.winner.data.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InternationalGovernanceScreen(database: WinnerDatabase, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val competitions by database.internationalCompetitionDao().observeCompetitions().collectAsState(initial = emptyList())
    var organizations by remember { mutableStateOf(emptyList<SportsOrganizationEntity>()) }
    var orgName by remember { mutableStateOf("") }
    var orgType by remember { mutableStateOf("CONFEDERATION") }
    var countryCode by remember { mutableStateOf("") }
    var selectedOrg by remember { mutableStateOf<Long?>(null) }
    var parentOrganization by remember { mutableStateOf<Long?>(null) }
    var childOrganization by remember { mutableStateOf<Long?>(null) }
    var memberCountry by remember { mutableStateOf("") }
    var competitionName by remember { mutableStateOf("") }
    var competitionCode by remember { mutableStateOf("GLOBAL") }
    var competitionKind by remember { mutableStateOf("CUP") }
    var seasonLabel by remember { mutableStateOf("2027") }
    var adminOrg by remember { mutableStateOf<Long?>(null) }
    var grantor by remember { mutableStateOf<Long?>(null) }
    var receiver by remember { mutableStateOf<Long?>(null) }
    var message by remember { mutableStateOf("") }

    suspend fun reloadOrganizations() {
        organizations = database.sportsOrganizationDao().listForUniverse(1L)
    }
    LaunchedEffect(Unit) { reloadOrganizations() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Governança internacional", style = MaterialTheme.typography.titleLarge)
                        Text("Organizações • filiações • competições", style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Voltar") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text("Sistema de organizações", style = MaterialTheme.typography.titleMedium)
                        Text("${organizations.size} organizações • ${competitions.size} competições internacionais", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Text("Criar organização", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(orgName, { orgName = it }, label = { Text("Nome (ex.: FIFA, FIFB, CONMEBOL)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("WORLD_BODY", "CONFEDERATION", "NATIONAL_ASSOCIATION").forEach { type ->
                    FilterChip(selected = orgType == type, onClick = { orgType = type }, label = {
                        Text(when (type) { "WORLD_BODY" -> "Mundial"; "CONFEDERATION" -> "Continental"; else -> "Nacional" })
                    })
                }
            }
            OutlinedTextField(countryCode, { countryCode = it.uppercase().take(2) }, label = { Text("País (ISO-2, opcional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(
                onClick = {
                    scope.launch {
                        try {
                            database.sportsOrganizationDao().insert(
                                SportsOrganizationEntity(
                                    universeId = 1L,
                                    name = orgName.trim(),
                                    type = orgType,
                                    origin = "USER_CREATED",
                                    countryCode = countryCode.trim().ifBlank { null },
                                    externalReference = null,
                                    isActive = true
                                )
                            )
                            orgName = ""; countryCode = ""; reloadOrganizations()
                            message = "Organização criada."
                        } catch (error: Exception) { message = error.message ?: "Falha ao criar organização." }
                    }
                },
                enabled = orgName.isNotBlank()
            ) { Icon(Icons.Default.Add, null); Text(" Criar organização") }

            HorizontalDivider()
            Text("Organizações cadastradas", style = MaterialTheme.typography.titleLarge)
            organizations.forEach { org ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(org.name, style = MaterialTheme.typography.titleMedium)
                        Text("${org.type.replace('_', ' ')} • ${if (org.isActive) "Ativa" else "Inativa"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("ID ${org.id}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            HorizontalDivider()
            Text("Hierarquia organizacional", style = MaterialTheme.typography.titleLarge)
            Text("Relacione uma entidade mundial, confederação continental ou associação nacional.")
            organizations.forEach { org ->
                FilterChip(selected = parentOrganization == org.id, onClick = { parentOrganization = org.id }, label = { Text("Superior: ${org.name}") })
            }
            organizations.filter { it.id != parentOrganization }.forEach { org ->
                FilterChip(selected = childOrganization == org.id, onClick = { childOrganization = org.id }, label = { Text("Entidade vinculada: ${org.name}") })
            }
            Button(
                onClick = {
                    val parent = parentOrganization
                    val child = childOrganization
                    if (parent != null && child != null) scope.launch {
                        try {
                            database.organizationRelationshipDao().insert(
                                OrganizationRelationshipEntity(
                                    fromOrganizationId = parent,
                                    toOrganizationId = child,
                                    type = "GOVERNS",
                                    validFromEpochMillis = System.currentTimeMillis(),
                                    validUntilEpochMillis = null
                                )
                            )
                            message = "Relação organizacional registrada."
                        } catch (error: Exception) { message = error.message ?: "Falha ao criar relação." }
                    }
                },
                enabled = parentOrganization != null && childOrganization != null && parentOrganization != childOrganization
            ) { Text("Vincular entidades") }

            HorizontalDivider()
            Text("Filiação de país", style = MaterialTheme.typography.titleLarge)
            Text("Selecione uma organização e vincule um país por código ISO-2.")
            organizations.forEach { org ->
                FilterChip(selected = selectedOrg == org.id, onClick = { selectedOrg = org.id }, label = { Text(org.name) })
            }
            OutlinedTextField(memberCountry, { memberCountry = it.uppercase().take(2) }, label = { Text("Código do país (ex.: BR)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(
                onClick = {
                    val orgId = selectedOrg
                    if (orgId != null) scope.launch {
                        try {
                            InternationalOrganizationAdministrationRepository(database).addCountryMember(orgId, memberCountry, System.currentTimeMillis())
                            memberCountry = ""; message = "País filiado à organização."
                        } catch (error: Exception) { message = error.message ?: "Falha na filiação." }
                    }
                },
                enabled = selectedOrg != null && memberCountry.length == 2
            ) { Text("Registrar filiação") }

            HorizontalDivider()
            Text("Nova competição internacional", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(competitionName, { competitionName = it }, label = { Text("Nome da competição") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(competitionCode, { competitionCode = it.uppercase() }, label = { Text("Código da confederação/organização") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(seasonLabel, { seasonLabel = it }, label = { Text("Temporada") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = competitionKind == "CUP", onClick = { competitionKind = "CUP" }, label = { Text("Copa") })
                FilterChip(selected = competitionKind == "LEAGUE", onClick = { competitionKind = "LEAGUE" }, label = { Text("Liga") })
                FilterChip(selected = competitionKind == "QUALIFIER", onClick = { competitionKind = "QUALIFIER" }, label = { Text("Eliminatórias") })
            }
            Text("Organização administradora", style = MaterialTheme.typography.titleSmall)
            organizations.filter { it.isActive }.forEach { org ->
                FilterChip(selected = adminOrg == org.id, onClick = { adminOrg = org.id }, label = { Text(org.name) })
            }
            Button(
                onClick = {
                    scope.launch {
                        try {
                            val newId = database.internationalCompetitionDao().insertCompetition(
                                InternationalCompetition(
                                    name = competitionName.trim(),
                                    confederationCode = competitionCode.trim(),
                                    competitionType = competitionKind,
                                    seasonLabel = seasonLabel.trim()
                                )
                            )
                            val administrator = adminOrg
                            if (administrator != null) {
                                InternationalOrganizationAdministrationRepository(database).setCompetitionAdministrator(newId, administrator, System.currentTimeMillis())
                            }
                            competitionName = ""; message = "Competição internacional criada."
                        } catch (error: Exception) { message = error.message ?: "Falha ao criar competição." }
                    }
                },
                enabled = competitionName.isNotBlank() && competitionCode.isNotBlank() && seasonLabel.isNotBlank()
            ) { Text("Criar competição") }

            HorizontalDivider()
            Text("Delegar autoridade", style = MaterialTheme.typography.titleLarge)
            Text("A organização administradora pode delegar escopos a outra organização.")
            organizations.forEach { org ->
                FilterChip(selected = grantor == org.id, onClick = { grantor = org.id }, label = { Text("Origem: ${org.name}") })
            }
            organizations.filter { it.id != grantor }.forEach { org ->
                FilterChip(selected = receiver == org.id, onClick = { receiver = org.id }, label = { Text("Destino: ${org.name}") })
            }
            Button(
                onClick = {
                    val from = grantor; val to = receiver
                    if (from != null && to != null) scope.launch {
                        try {
                            InternationalOrganizationAdministrationRepository(database).delegateAuthority(
                                grantingOrganizationId = from,
                                receivingOrganizationId = to,
                                competitionId = null,
                                scope = AuthorityScope.COMPETITION_ORGANIZATION,
                                validFromEpochMillis = System.currentTimeMillis()
                            )
                            message = "Delegação registrada."
                        } catch (error: Exception) { message = error.message ?: "Falha na delegação." }
                    }
                },
                enabled = grantor != null && receiver != null && grantor != receiver
            ) { Text("Delegar organização de competição") }

            HorizontalDivider()
            Text("Competições internacionais", style = MaterialTheme.typography.titleLarge)
            competitions.forEach { competition ->
                val administrator = organizations.firstOrNull { it.id == competition.adminOrganizationId }?.name ?: "Sem administrador"
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(competition.name, style = MaterialTheme.typography.titleMedium)
                        Text("${competition.competitionType} • ${competition.seasonLabel} • ${competition.confederationCode}", style = MaterialTheme.typography.bodySmall)
                        Text("Administradora: $administrator", style = MaterialTheme.typography.bodyMedium)
                        if (competition.adminOrganizationId == null) {
                            organizations.filter { it.isActive }.forEach { org ->
                                Text(org.name, color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp))
                                Button(onClick = {
                                    scope.launch {
                                        try {
                                            InternationalOrganizationAdministrationRepository(database).setCompetitionAdministrator(
                                                competition.id, org.id, System.currentTimeMillis()
                                            )
                                            message = "Administrador definido."
                                        } catch (error: Exception) { message = error.message ?: "Não foi possível definir." }
                                    }
                                }) { Text("Definir como administradora") }
                            }
                        }
                    }
                }
            }
            if (message.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                    Text(message, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
