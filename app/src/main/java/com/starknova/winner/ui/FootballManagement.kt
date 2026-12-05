package com.starknova.winner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.starknova.winner.data.*
import com.starknova.winner.domain.StandingsCalculator
import com.starknova.winner.domain.LeagueCompetitionService
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

private val sections = listOf("Federações", "Equipes", "Jogadores", "Transferências", "Competições", "Temporadas", "Partidas", "Tabela")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FootballManagement(database: WinnerDatabase) {
    var selected by remember { mutableIntStateOf(0) }
    Scaffold(topBar = { TopAppBar(title = { Text("WINNER • Gerenciar Torneios") }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selected) {
                sections.forEachIndexed { index, label ->
                    Tab(selected = selected == index, onClick = { selected = index }, text = { Text(label, maxLines = 1) })
                }
            }
            when (selected) {
                0 -> FederationsPanel(database)
                1 -> TeamsPanel(database)
                2 -> PlayersPanel(database)
                3 -> TransfersPanel(database)
                4 -> CompetitionsPanel(database)
                5 -> SeasonsPanel(database)
                6 -> MatchesPanel(database)
                else -> StandingsPanel(database)
            }
        }
    }
}

@Composable
private fun FederationsPanel(database: WinnerDatabase) {
    val federations by database.federationDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var logoUri by remember { mutableStateOf("") }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    val divisions by if (selectedId == null) remember { mutableStateOf(emptyList<LeagueDivision>()) } else database.leagueDivisionDao().observeForFederation(selectedId!!).collectAsState(initial = emptyList())
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Federações e ligas", style = MaterialTheme.typography.titleLarge)
        Text("A Federação Padrão do Jogo já vem cadastrada com seis divisões.")
        OutlinedTextField(name, { name = it }, label = { Text("Nome da federação") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(country, { country = it }, label = { Text("País") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(logoUri, { logoUri = it }, label = { Text("URL/URI do logo") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { if (name.isNotBlank()) scope.launch { database.federationDao().insert(Federation(name = name.trim(), country = country.trim(), logoUri = logoUri.trim().ifBlank { null })); name = ""; country = ""; logoUri = "" } }, enabled = name.isNotBlank()) { Text("Criar federação") }
        federations.forEach { federation ->
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                if (!federation.logoUri.isNullOrBlank()) AsyncImage(model = federation.logoUri, contentDescription = "Logo", modifier = Modifier.fillMaxWidth().height(88.dp), contentScale = ContentScale.Fit)
                Text(federation.name, style = MaterialTheme.typography.titleMedium)
                Text(if (federation.isDefault) "Padrão do jogo" else federation.country)
                Button(onClick = { selectedId = federation.id }) { Text(if (selectedId == federation.id) "Selecionada" else "Ver ligas") }
            } }
        }
        divisions.forEach { division ->
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(10.dp)) {
                Text("${division.tier}ª • ${division.name}", style = MaterialTheme.typography.titleMedium)
                Text("${division.clubsCount} clubes • ${division.regularRounds} rodadas • ${division.titlePlayoffSpots} vagas nos playoffs")
                Text("Acesso: ${division.promotionSpots} • Rebaixamento: ${division.relegationSpots}")
            } }
        }
    }
}

@Composable
private fun TeamsPanel(database: WinnerDatabase) {
    val teams by database.teamDao().observeTeams().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Clube") }
    var logoUri by remember { mutableStateOf("") }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Clubes e seleções", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(name, { name = it }, label = { Text("Nome") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(country, { country = it }, label = { Text("País") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(logoUri, { logoUri = it }, label = { Text("URL/URI do escudo") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { type = "Clube" }) { Text(if (type == "Clube") "✓ Clube" else "Clube") }
            Button(onClick = { type = "Seleção" }) { Text(if (type == "Seleção") "✓ Seleção" else "Seleção") }
            Button(onClick = { if (name.isNotBlank()) scope.launch { database.teamDao().insert(Team(name = name.trim(), type = type, country = country.trim(), logoUri = logoUri.trim().ifBlank { null })); name = ""; country = ""; logoUri = "" } }, enabled = name.isNotBlank()) { Text("Adicionar") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(teams, key = { it.id }) { team ->
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                    if (!team.logoUri.isNullOrBlank()) AsyncImage(model = team.logoUri, contentDescription = "Escudo", modifier = Modifier.fillMaxWidth().height(88.dp), contentScale = ContentScale.Fit)
                    Text(team.name, style = MaterialTheme.typography.titleMedium)
                    Text("ID ${team.id} • ${team.type} • ${team.country}")
                } }
            }
        }
    }
}

@Composable
private fun PlayersPanel(database: WinnerDatabase) {
    val players by database.playerDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var position by remember { mutableStateOf("") }
    var nationality by remember { mutableStateOf("") }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Cadastro de jogadores", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(name, { name = it }, label = { Text("Nome do jogador") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(position, { position = it }, label = { Text("Posição") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(nationality, { nationality = it }, label = { Text("Nacionalidade") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { scope.launch { database.playerDao().insert(Player(name = name.trim(), position = position.trim(), nationality = nationality.trim())); name = ""; position = ""; nationality = "" } }, enabled = name.isNotBlank()) { Text("Cadastrar jogador") }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(players, key = { it.id }) { player -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                Text(player.name, style = MaterialTheme.typography.titleMedium)
                Text("ID ${player.id} • ${player.position} • ${player.nationality}")
            } } }
        }
    }
}

@Composable
private fun TransfersPanel(database: WinnerDatabase) {
    val players by database.playerDao().observeAll().collectAsState(initial = emptyList())
    val teams by database.teamDao().observeTeams().collectAsState(initial = emptyList())
    val transfers by database.transferDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var playerId by remember { mutableStateOf<Long?>(null) }
    var fromTeamId by remember { mutableStateOf<Long?>(null) }
    var toTeamId by remember { mutableStateOf<Long?>(null) }
    var type by remember { mutableStateOf("DEFINITIVA") }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Histórico de transferências", style = MaterialTheme.typography.titleLarge)
        Text("Selecione o jogador")
        players.forEach { p -> Button(onClick = { playerId = p.id }) { Text(if (playerId == p.id) "✓ ${p.name}" else p.name) } }
        Text("Clube de origem (opcional para primeiro vínculo)")
        teams.forEach { t -> Button(onClick = { fromTeamId = t.id }) { Text(if (fromTeamId == t.id) "✓ ${t.name}" else t.name) } }
        Text("Clube de destino")
        teams.forEach { t -> Button(onClick = { toTeamId = t.id }) { Text(if (toTeamId == t.id) "✓ ${t.name}" else t.name) } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { type = "DEFINITIVA" }) { Text(if (type == "DEFINITIVA") "✓ Definitiva" else "Definitiva") }
            Button(onClick = { type = "EMPRESTIMO" }) { Text(if (type == "EMPRESTIMO") "✓ Empréstimo" else "Empréstimo") }
        }
        Button(onClick = {
            val p = playerId
            val destination = toTeamId
            if (p != null && destination != null) scope.launch {
                FootballRepository(database).registerTransfer(p, fromTeamId, destination, type, System.currentTimeMillis())
                playerId = null; fromTeamId = null; toTeamId = null
            }
        }, enabled = playerId != null && toTeamId != null && fromTeamId != toTeamId) { Text("Registrar transferência") }
        Text("Movimentações registradas", style = MaterialTheme.typography.titleMedium)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(transfers, key = { it.id }) { transfer ->
                val playerName = players.firstOrNull { it.id == transfer.playerId }?.name ?: "Jogador #${transfer.playerId}"
                val destination = teams.firstOrNull { it.id == transfer.toTeamId }?.name ?: "Equipe #${transfer.toTeamId}"
                val origin = teams.firstOrNull { it.id == transfer.fromTeamId }?.name ?: "Primeiro vínculo"
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(10.dp)) {
                    Text(playerName, style = MaterialTheme.typography.titleMedium)
                    Text("$origin → $destination • ${transfer.transferType}")
                } }
            }
        }
    }
}

@Composable
private fun CompetitionsPanel(database: WinnerDatabase) {
    val competitions by database.competitionDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("LIGA") }
    var logoUri by remember { mutableStateOf("") }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Cadastro de competições", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(name, { name = it }, label = { Text("Nome da competição") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(logoUri, { logoUri = it }, label = { Text("URL/URI do logo") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { format = "LIGA" }) { Text(if (format == "LIGA") "✓ Liga" else "Liga") }
            Button(onClick = { format = "COPA" }) { Text(if (format == "COPA") "✓ Copa" else "Copa") }
        }
        Button(onClick = { scope.launch { database.competitionDao().insert(Competition(name = name.trim(), format = format, logoUri = logoUri.trim().ifBlank { null })); name = "" } }, enabled = name.isNotBlank()) { Text("Criar competição") }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(competitions, key = { it.id }) { c -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                if (!c.logoUri.isNullOrBlank()) AsyncImage(model = c.logoUri, contentDescription = "Logo", modifier = Modifier.fillMaxWidth().height(88.dp), contentScale = ContentScale.Fit)
                Text(c.name, style = MaterialTheme.typography.titleMedium)
                Text("ID ${c.id} • ${c.format} • Vitória ${c.pointsWin} pts")
            } } }
        }
    }
}

@Composable
private fun SeasonsPanel(database: WinnerDatabase) {
    val competitions by database.competitionDao().observeAll().collectAsState(initial = emptyList())
    val seasons by database.seasonDao().observeAll().collectAsState(initial = emptyList())
    val teams by database.teamDao().observeTeams().collectAsState(initial = emptyList())
    val federations by database.federationDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var competitionId by remember { mutableStateOf<Long?>(null) }
    var federationId by remember { mutableStateOf<Long?>(null) }
    var divisionId by remember { mutableStateOf<Long?>(null) }
    var name by remember { mutableStateOf("") }
    var seasonId by remember { mutableStateOf<Long?>(null) }
    var currentName by remember { mutableStateOf("") }
    var nextName by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val divisions by if (federationId == null) remember { mutableStateOf(emptyList<LeagueDivision>()) } else database.leagueDivisionDao().observeForFederation(federationId!!).collectAsState(initial = emptyList())
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Temporadas por divisão", style = MaterialTheme.typography.titleLarge)
        Text("Competição")
        competitions.forEach { c -> Button(onClick = { competitionId = c.id }) { Text(if (competitionId == c.id) "✓ ${c.name}" else c.name) } }
        Text("Federação")
        federations.forEach { f -> Button(onClick = { federationId = f.id; divisionId = null }) { Text(if (federationId == f.id) "✓ ${f.name}" else f.name) } }
        Text("Divisão da temporada")
        divisions.forEach { d -> Button(onClick = { divisionId = d.id }) { Text(if (divisionId == d.id) "✓ ${d.name}" else d.name) } }
        OutlinedTextField(name, { name = it }, label = { Text("Nome/ano da temporada") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            val comp = competitionId
            val division = divisionId
            if (comp != null && division != null && name.isNotBlank()) scope.launch {
                database.seasonDao().insert(Season(competitionId = comp, name = name.trim(), divisionId = division))
                message = "Temporada criada."
                name = ""
            }
        }, enabled = competitionId != null && divisionId != null && name.isNotBlank()) { Text("Criar temporada da divisão") }
        HorizontalDivider()
        Text("Temporadas cadastradas")
        seasons.forEach { season ->
            val divisionName = divisions.firstOrNull { it.id == season.divisionId }?.name ?: "Sem divisão"
            Button(onClick = { seasonId = season.id }) { Text(if (seasonId == season.id) "✓ ${season.name} • $divisionName" else "${season.name} • $divisionName") }
        }
        Text("Inscrever equipes na temporada selecionada")
        teams.forEach { team -> Button(onClick = { val id = seasonId; if (id != null) scope.launch { database.competitionEntryDao().insert(CompetitionEntry(seasonId = id, teamId = team.id)); message = "Equipe inscrita." } }, enabled = seasonId != null) { Text("Inscrever ${team.name}") } }
        HorizontalDivider()
        Text("Encerrar temporada e aplicar acessos/rebaixamentos", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(currentName, { currentName = it }, label = { Text("Nome da temporada concluída") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(nextName, { nextName = it }, label = { Text("Nome da próxima temporada") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            val fed = federationId
            val comp = competitionId
            if (fed != null && comp != null) scope.launch {
                message = try {
                    val count = LeagueCompetitionService.applyPromotionRelegation(database, fed, comp, currentName.trim(), nextName.trim())
                    "Acessos/rebaixamentos aplicados. ${count} novas temporadas criadas."
                } catch (error: Exception) { error.message ?: "Não foi possível aplicar a movimentação." }
            }
        }, enabled = federationId != null && competitionId != null && currentName.isNotBlank() && nextName.isNotBlank()) { Text("Aplicar movimentações") }
        if (message.isNotBlank()) Text(message)
    }
}

@Composable
private fun MatchesPanel(database: WinnerDatabase) {
    val seasons by database.seasonDao().observeAll().collectAsState(initial = emptyList())
    val teams by database.teamDao().observeTeams().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var seasonId by remember { mutableStateOf<Long?>(null) }
    var homeId by remember { mutableStateOf<Long?>(null) }
    var awayId by remember { mutableStateOf<Long?>(null) }
    var round by remember { mutableStateOf("1") }
    var scoreHome by remember { mutableStateOf("") }
    var scoreAway by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val matches by if (seasonId == null) remember { mutableStateOf(emptyList<Match>()) } else database.matchDao().observeForSeason(seasonId!!).collectAsState(initial = emptyList())
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Calendário, partidas e resultados", style = MaterialTheme.typography.titleLarge)
        seasons.forEach { season -> Button(onClick = { seasonId = season.id; message = "" }) { Text(if (seasonId == season.id) "✓ ${season.name}" else season.name) } }
        Button(onClick = {
            val id = seasonId
            if (id != null) scope.launch {
                message = try { "Calendário gerado: ${LeagueCompetitionService.generateRegularFixtures(database, id)} partidas." }
                catch (error: Exception) { error.message ?: "Erro ao gerar calendário." }
            }
        }, enabled = seasonId != null) { Text("Gerar calendário automático (18 rodadas)") }
        Button(onClick = {
            val id = seasonId
            if (id != null) scope.launch {
                message = try { "Semifinais geradas: ${LeagueCompetitionService.generatePlayoffSemifinals(database, id)} partidas." }
                catch (error: Exception) { error.message ?: "Erro ao gerar playoffs." }
            }
        }, enabled = seasonId != null) { Text("Gerar semifinais dos playoffs") }
        Button(onClick = {
            val id = seasonId
            if (id != null) scope.launch {
                message = try { LeagueCompetitionService.generatePlayoffFinal(database, id); "Final criada com os vencedores das semifinais." }
                catch (error: Exception) { error.message ?: "Erro ao gerar final." }
            }
        }, enabled = seasonId != null) { Text("Gerar final dos playoffs") }
        if (message.isNotBlank()) Text(message)
        HorizontalDivider()
        Text("Criar partida manualmente")
        Text("Mandante")
        teams.forEach { t -> Button(onClick = { homeId = t.id }) { Text(if (homeId == t.id) "✓ ${t.name}" else t.name) } }
        Text("Visitante")
        teams.forEach { t -> Button(onClick = { awayId = t.id }) { Text(if (awayId == t.id) "✓ ${t.name}" else t.name) } }
        OutlinedTextField(round, { round = it.filter(Char::isDigit) }, label = { Text("Rodada") })
        Button(onClick = { val id = seasonId; val h = homeId; val a = awayId; if (id != null && h != null && a != null && h != a) scope.launch { FootballRepository(database).createMatch(Match(seasonId = id, homeTeamId = h, awayTeamId = a, round = round.toIntOrNull() ?: 1)); homeId = null; awayId = null } }, enabled = seasonId != null && homeId != null && awayId != null && homeId != awayId) { Text("Criar partida") }
        Text("Partidas da temporada", style = MaterialTheme.typography.titleMedium)
        matches.forEach { match ->
            val home = teams.firstOrNull { it.id == match.homeTeamId }?.name ?: "Mandante"
            val away = teams.firstOrNull { it.id == match.awayTeamId }?.name ?: "Visitante"
            val stageLabel = when (match.stage) {
                LeagueCompetitionService.SEMIFINAL -> "Semifinal"
                LeagueCompetitionService.FINAL -> "Final"
                else -> "Rodada ${match.round}"
            }
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("$stageLabel • $home x $away", style = MaterialTheme.typography.titleMedium)
                if (match.status == "FINALIZADA") {
                    Text("${match.homeScore} x ${match.awayScore} • Finalizada")
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(scoreHome, { scoreHome = it.filter(Char::isDigit) }, label = { Text("Casa") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(scoreAway, { scoreAway = it.filter(Char::isDigit) }, label = { Text("Fora") }, modifier = Modifier.weight(1f))
                    }
                    Button(onClick = {
                        val h = scoreHome.toIntOrNull()
                        val a = scoreAway.toIntOrNull()
                        if (h != null && a != null) scope.launch {
                            FootballRepository(database).recordMatchResult(match.id, h, a)
                            scoreHome = ""
                            scoreAway = ""
                        }
                    }, enabled = scoreHome.toIntOrNull() != null && scoreAway.toIntOrNull() != null) { Text("Salvar placar") }
                }
            } }
        }
    }
}

@Composable
private fun StandingsPanel(database: WinnerDatabase) {
    val seasons by database.seasonDao().observeAll().collectAsState(initial = emptyList())
    val teams by database.teamDao().observeTeams().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var seasonId by remember { mutableStateOf<Long?>(null) }
    var rows by remember { mutableStateOf(emptyList<com.starknova.winner.domain.StandingRow>()) }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Classificação automática", style = MaterialTheme.typography.titleLarge)
        seasons.forEach { s -> Button(onClick = {
            seasonId = s.id
            scope.launch {
                val entries = database.competitionEntryDao().observeForSeason(s.id)
                val matchRows = database.matchDao().completedForSeason(s.id)
                val comp = database.competitionDao().observeAll()
                val allComps = comp.first()
                val rules = allComps.firstOrNull { it.id == s.competitionId }
                rows = StandingsCalculator.calculate(entries.first().map { it.teamId }, matchRows,
                    rules?.pointsWin ?: 3, rules?.pointsDraw ?: 1, rules?.pointsLoss ?: 0)
            }
        }) { Text(if (seasonId == s.id) "✓ ${s.name}" else s.name) } }
        Text("Equipe | P | J | V | E | D | SG", style = MaterialTheme.typography.labelMedium)
        rows.forEachIndexed { index, row ->
            val teamName = teams.firstOrNull { it.id == row.teamId }?.name ?: "Equipe #${row.teamId}"
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(10.dp)) {
                Text("${index + 1}. $teamName • ${row.points} pts", style = MaterialTheme.typography.titleMedium)
                Text("${row.played} J • ${row.wins} V • ${row.draws} E • ${row.losses} D • SG ${row.goalDifference}")
            } }
        }
        if (seasonId == null) Text("Selecione uma temporada para calcular a tabela.")
    }
}
