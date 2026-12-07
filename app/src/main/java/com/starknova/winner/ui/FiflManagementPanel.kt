package com.starknova.winner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.starknova.winner.data.WinnerDatabase
import com.starknova.winner.domain.SupercupQualificationService
import kotlinx.coroutines.launch

@Composable
fun FiflManagementPanel(database: WinnerDatabase) {
    val federations by database.federationDao().observeAll().collectAsState(initial = emptyList())
    val competitions by database.competitionDao().observeAll().collectAsState(initial = emptyList())
    val seasons by database.seasonDao().observeAll().collectAsState(initial = emptyList())
    val teams by database.teamDao().observeTeams().collectAsState(initial = emptyList())
    val qualifications by database.supercupQualificationDao().observeAll().collectAsState(initial = emptyList())
    val seasonEntries by if (sourceSeasonId == null) remember { mutableStateOf(emptyList<com.starknova.winner.data.CompetitionEntry>()) } else database.competitionEntryDao().observeForSeason(sourceSeasonId!!).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var sourceCompetitionId by remember { mutableStateOf<Long?>(null) }
    var sourceSeasonId by remember { mutableStateOf<Long?>(null) }
    var championTeamId by remember { mutableStateOf<Long?>(null) }
    var message by remember { mutableStateOf("") }

    val sourceCompetitions = competitions.filter { it.competitionCategory == "LIGA" || it.competitionCategory == "COPA" }
    val selectedCompetition = sourceCompetitions.firstOrNull { it.id == sourceCompetitionId }
    val selectedSeason = seasons.firstOrNull { it.id == sourceSeasonId && it.competitionId == sourceCompetitionId }
    val selectedTeam = teams.firstOrNull { it.id == championTeamId }
    val eligibleTeamIds = if (selectedSeason == null) emptySet() else seasonEntries.map { it.teamId }.toSet()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Federações FIFL", style = MaterialTheme.typography.titleLarge)
            Text("Hierarquia oficial de organizações", style = MaterialTheme.typography.bodyMedium)
        }
        items(federations.filter { it.code != null }, key = { it.id }) { federation ->
            val parent = federations.firstOrNull { it.id == federation.parentFederationId }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${federation.code} • ${federation.name}", style = MaterialTheme.typography.titleMedium)
                    Text(if (parent == null) "Nível internacional" else "Filiada a ${parent.code}")
                }
            }
        }
        item {
            Text("Competições filiadas", style = MaterialTheme.typography.titleLarge)
            Text("As nove competições são cadastradas automaticamente e associadas à federação responsável.")
        }
        items(competitions, key = { it.id }) { competition ->
            val federation = federations.firstOrNull { it.id == competition.federationId }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp)) {
                    Text(competition.name, style = MaterialTheme.typography.titleMedium)
                    Text("${competition.format} • ${competition.competitionCategory} • ${federation?.code ?: "Sem federação"}")
                }
            }
        }
        item {
            Text("Supercopa dos Campeões", style = MaterialTheme.typography.titleLarge)
            Text("Vagas: 1 campeão de liga + 1 campeão de copa.")
            Text("1. Selecione a competição de origem")
        }
        items(sourceCompetitions, key = { it.id }) { competition ->
            Button(
                onClick = {
                    sourceCompetitionId = competition.id
                    sourceSeasonId = null
                    championTeamId = null
                    message = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text((if (sourceCompetitionId == competition.id) "✓ " else "") + competition.name)
            }
        }
        item {
            Text("2. Selecione a temporada")
        }
        items(seasons.filter { it.competitionId == sourceCompetitionId }, key = { it.id }) { season ->
            Button(
                onClick = {
                    sourceSeasonId = season.id
                    championTeamId = null
                    message = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text((if (sourceSeasonId == season.id) "✓ " else "") + season.name)
            }
        }
        item {
            Text("3. Indique o campeão inscrito na temporada")
        }
        items(teams.filter { it.id in eligibleTeamIds }, key = { it.id }) { team ->
            Button(
                onClick = { championTeamId = team.id; message = "" },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text((if (championTeamId == team.id) "✓ " else "") + team.name)
            }
        }
        item {
            Button(
                onClick = {
                    val competitionId = sourceCompetitionId
                    val seasonId = sourceSeasonId
                    val teamId = championTeamId
                    if (competitionId != null && seasonId != null && teamId != null) {
                        scope.launch {
                            message = try {
                                val slot = SupercupQualificationService(database)
                                    .registerChampion(competitionId, seasonId, teamId)
                                "Vaga ${slot} preenchida com ${selectedTeam?.name ?: "o campeão"}."
                            } catch (error: Exception) {
                                error.message ?: "Não foi possível registrar o campeão."
                            }
                        }
                    }
                },
                enabled = selectedCompetition != null && selectedSeason != null && selectedTeam != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Registrar campeão na Supercopa")
            }
            if (message.isNotBlank()) Text(message)
            Text("Vagas preenchidas", style = MaterialTheme.typography.titleMedium)
        }
        items(qualifications, key = { it.id }) { qualification ->
            val team = teams.firstOrNull { it.id == qualification.teamId }
            val source = competitions.firstOrNull { it.id == qualification.sourceCompetitionId }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp)) {
                    Text(if (qualification.slotType == "LIGAS") "Vaga de Liga" else "Vaga de Copa")
                    Text(team?.name ?: "Equipe #${qualification.teamId}")
                    Text(source?.name ?: "Competição de origem")
                }
            }
        }
    }
}
