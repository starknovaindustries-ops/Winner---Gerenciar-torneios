package com.starknova.winner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starknova.winner.data.*
import com.starknova.winner.domain.StandingsCalculator
import com.starknova.winner.domain.MatchSimulationService
import com.starknova.winner.domain.stages.CompetitionStageService
import com.starknova.winner.domain.stages.StageEngine
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

private val WinnerBackground = Color(0xFF0B1210)
private val WinnerSurface = Color(0xFF14211B)
private val WinnerYellow = Color(0xFF42D392)
private val WinnerMuted = Color(0xFF9AAFA4)
private val WinnerSurfaceRaised = Color(0xFF1C2D24)

@Composable
fun WinnerHome(database: WinnerDatabase) {
    var mainTab by remember { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    var openedCompetition by remember { mutableStateOf<Long?>(null) }
    var openedTeam by remember { mutableStateOf<Long?>(null) }
    val competitions by database.competitionDao().observeAll().collectAsState(initial = emptyList())
    val teams by database.teamDao().observeTeams().collectAsState(initial = emptyList())
    val players by database.playerDao().observeAll().collectAsState(initial = emptyList())
    val transfers by database.transferDao().observeAll().collectAsState(initial = emptyList())

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = WinnerBackground,
            surface = WinnerSurface,
            surfaceVariant = WinnerSurfaceRaised,
            primary = WinnerYellow,
            onPrimary = Color(0xFF062116),
            secondary = Color(0xFF9BE8C3),
            onBackground = Color(0xFFF4F8F5),
            onSurface = Color(0xFFF4F8F5)
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = WinnerBackground) {
            when {
                creating -> CompetitionWizard(
                    onBack = { creating = false },
                    onSave = { name, format, win, draw, loss ->
                        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main)
                        scope.launch {
                            val id = database.competitionDao().insert(
                                Competition(name = name, format = format, pointsWin = win, pointsDraw = draw, pointsLoss = loss)
                            )
                            database.seasonDao().insert(Season(competitionId = id, name = "Temporada 1"))
                            openedCompetition = id
                            creating = false
                        }
                    }
                )
                openedTeam != null -> {
                    val selectedTeam = teams.firstOrNull { it.id == openedTeam }
                    if (selectedTeam != null) {
                        SquadManagementScreen(
                            database = database,
                            team = selectedTeam,
                            onBack = { openedTeam = null }
                        )
                    } else {
                        EmptyWinnerState(Icons.Default.Groups, "Clube não encontrado")
                    }
                }
                openedCompetition != null -> CompetitionDetails(
                    database = database,
                    competitionId = openedCompetition!!,
                    onBack = { openedCompetition = null }
                )
                else -> HomeContent(
                    database = database,
                    selectedTab = mainTab,
                    competitions = competitions,
                    teams = teams,
                    players = players,
                    transfers = transfers,
                    onTab = { mainTab = it },
                    onCreate = { creating = true },
                    onOpenCompetition = { openedCompetition = it },
                    onOpenTeam = { openedTeam = it },
                    onAddTeam = { name, country, type ->
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                            database.teamDao().insert(Team(name = name, country = country, type = type))
                        }
                    },
                    onAddPlayer = { name, position, nationality, overall, value ->
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                            database.playerDao().insert(Player(name = name, position = position, nationality = nationality, overall = overall, marketValueEur = value))
                        }
                    },
                    onTransfer = { playerId, toTeamId, type, fee ->
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                            val current = database.registrationDao().currentForPlayer(playerId)
                            FootballRepository(database).registerTransfer(playerId, current?.teamId, toTeamId, type, System.currentTimeMillis(), feeEur = fee)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    database: WinnerDatabase,
    selectedTab: Int,
    competitions: List<Competition>,
    teams: List<Team>,
    players: List<Player>,
    transfers: List<PlayerTransfer>,
    onTab: (Int) -> Unit,
    onCreate: () -> Unit,
    onOpenCompetition: (Long) -> Unit,
    onOpenTeam: (Long) -> Unit,
    onAddTeam: (String, String, String) -> Unit,
    onAddPlayer: (String, String, String, Int, Long) -> Unit,
    onTransfer: (Long, Long, String, Long) -> Unit
) {
    var showTeamForm by remember { mutableStateOf(false) }
    var showPlayerForm by remember { mutableStateOf(false) }
    var teamName by remember { mutableStateOf("") }
    var teamCountry by remember { mutableStateOf("") }
    var teamType by remember { mutableStateOf("Clube") }
    var playerName by remember { mutableStateOf("") }
    var playerPosition by remember { mutableStateOf("") }
    var playerNationality by remember { mutableStateOf("") }
    var playerOverall by remember { mutableStateOf("60") }
    var playerMarketValue by remember { mutableStateOf("0") }
    var showTransferMarket by remember { mutableStateOf(false) }
    var marketPlayerId by remember { mutableStateOf<Long?>(null) }
    var marketTeamId by remember { mutableStateOf<Long?>(null) }
    var marketType by remember { mutableStateOf("CONTRATO") }
    var marketFee by remember { mutableStateOf("0") }
    var teamOveralls by remember { mutableStateOf<Map<Long, Int>>(emptyMap()) }
    LaunchedEffect(teams, transfers) {
        teamOveralls = teams.associate { team ->
            team.id to (database.registrationDao().averageOverall(team.id)?.toInt()?.coerceIn(1, 99) ?: 60)
        }
    }

    Column(Modifier.fillMaxSize().background(WinnerBackground)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(34.dp).background(WinnerYellow, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.SportsSoccer, contentDescription = null, tint = Color(0xFF062116), modifier = Modifier.size(22.dp))
                    }
                    Text("WINNER", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                }
                Text(
                    when (selectedTab) { 0 -> "CENTRAL DE COMPETIÇÕES"; 1 -> "GESTÃO DE CLUBES"; 2 -> "ELENCO E MERCADO"; else -> "ORGANIZAÇÕES E FEDERAÇÕES" },
                    color = WinnerMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp
                )
            }
            IconButton(onClick = { }) { Icon(Icons.Default.Search, "Pesquisar", tint = WinnerMuted, modifier = Modifier.size(25.dp)) }
            IconButton(onClick = { }) { Icon(Icons.Default.MoreVert, "Mais opções", tint = WinnerMuted) }
        }
        Row(Modifier.fillMaxWidth().height(66.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            MainTab(Icons.Default.EmojiEvents, selectedTab == 0, "Torneios") { onTab(0) }
            MainTab(Icons.Default.Groups, selectedTab == 1, "Clubes") { onTab(1) }
            MainTab(Icons.Default.Person, selectedTab == 2, "Jogadores") { onTab(2) }
            MainTab(Icons.Default.AccountTree, selectedTab == 3, "Federações") { onTab(3) }
        }
        HorizontalDivider(color = Color(0xFF263A30), thickness = 1.dp)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> {
                    if (competitions.isEmpty()) {
                        EmptyWinnerState(Icons.Default.EmojiEvents, "Ainda não há torneios")
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(competitions, key = { it.id }) { competition ->
                                CompetitionCard(competition) { onOpenCompetition(competition.id) }
                            }
                        }
                    }
                }
                1 -> {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Text("Clubes e seleções", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(12.dp))
                        if (showTeamForm) {
                            OutlinedTextField(teamName, { teamName = it }, label = { Text("Nome do clube") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(teamCountry, { teamCountry = it }, label = { Text("País") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = teamType == "Clube", onClick = { teamType = "Clube" }, label = { Text("Clube") })
                                FilterChip(selected = teamType == "Seleção", onClick = { teamType = "Seleção" }, label = { Text("Seleção") })
                            }
                            Button(onClick = { if (teamName.isNotBlank()) { onAddTeam(teamName.trim(), teamCountry.trim(), teamType); teamName = ""; teamCountry = ""; showTeamForm = false } }, enabled = teamName.isNotBlank()) { Text("Salvar clube") }
                            TextButton(onClick = { showTeamForm = false }) { Text("Cancelar") }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(teams, key = { it.id }) { team ->
                                ClubManagementCard(team = team, overall = teamOveralls[team.id] ?: 60) { onOpenTeam(team.id) }

                            }
                        }
                    }
                }
                2 -> {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Text("Jogadores", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        OutlinedButton(onClick = { showTransferMarket = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.SwapHoriz, null); Spacer(Modifier.width(8.dp)); Text("MERCADO DE TRANSFERÊNCIAS") }
                        Text("${transfers.size} movimentações registradas no histórico", color = WinnerMuted, fontSize = 12.sp)
                        if (transfers.isNotEmpty()) {
                            Text("ÚLTIMAS MOVIMENTAÇÕES", color = WinnerMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            transfers.take(3).forEach { transfer ->
                                val movedPlayer = players.firstOrNull { it.id == transfer.playerId }
                                val origin = teams.firstOrNull { it.id == transfer.fromTeamId }?.name ?: "Sem clube anterior"
                                val destination = teams.firstOrNull { it.id == transfer.toTeamId }?.name ?: "Destino"
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = WinnerSurface),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(movedPlayer?.name ?: "Jogador", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            Text(if (transfer.transferType == "EMPRESTIMO") "EMPRÉSTIMO" else "TRANSFERÊNCIA", color = WinnerYellow, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(origin, color = WinnerMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                            Icon(Icons.Default.ArrowForward, contentDescription = "Para", tint = WinnerYellow, modifier = Modifier.size(16.dp))
                                            Text(destination, color = Color(0xFFB9D8C6), fontSize = 11.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                                        }
                                        Text("Taxa: €${transfer.feeEur}", color = WinnerMuted, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                        if (showPlayerForm) {
                            OutlinedTextField(playerName, { playerName = it }, label = { Text("Nome do jogador") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(playerPosition, { playerPosition = it }, label = { Text("Posição") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(playerNationality, { playerNationality = it }, label = { Text("Nacionalidade") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(playerOverall, { playerOverall = it.filter(Char::isDigit).take(2) }, label = { Text("Overall (1–99)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(playerMarketValue, { playerMarketValue = it.filter(Char::isDigit) }, label = { Text("Valor de mercado (€)") }, modifier = Modifier.fillMaxWidth())
                            Button(onClick = { if (playerName.isNotBlank()) { onAddPlayer(playerName.trim(), playerPosition.trim(), playerNationality.trim(), (playerOverall.toIntOrNull() ?: 60).coerceIn(1, 99), playerMarketValue.toLongOrNull() ?: 0L); playerName = ""; playerPosition = ""; playerNationality = ""; playerOverall = "60"; playerMarketValue = "0"; showPlayerForm = false } }, enabled = playerName.isNotBlank()) { Text("Salvar jogador") }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(players, key = { it.id }) { player ->
                                PlayerManagementCard(player = player)

                            }
                        }
                    }
                }
                else -> FiflManagementPanel(database)
            }
            if (selectedTab == 0 || selectedTab == 1 || selectedTab == 2) {
                FloatingActionButton(
                    onClick = { when (selectedTab) { 0 -> onCreate(); 1 -> showTeamForm = !showTeamForm; 2 -> showPlayerForm = !showPlayerForm } },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(22.dp),
                    containerColor = WinnerYellow,
                    contentColor = Color.Black,
                    shape = RoundedCornerShape(24.dp)
                ) { Icon(Icons.Default.Add, "Adicionar", modifier = Modifier.size(30.dp)) }
            }
        }
    }
    if (showTransferMarket) {
        AlertDialog(
            onDismissRequest = { showTransferMarket = false },
            title = { Text("Mercado de transferências") },
            text = {
                Column(Modifier.heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Escolha o jogador", fontWeight = FontWeight.Bold)
                    LazyColumn(Modifier.heightIn(max = 130.dp)) {
                        items(players, key = { it.id }) { player ->
                            Row(Modifier.fillMaxWidth().clickable { marketPlayerId = player.id }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = marketPlayerId == player.id, onClick = { marketPlayerId = player.id })
                                Text("${player.name} • OVR ${player.overall} • €${player.marketValueEur}")
                            }
                        }
                    }
                    Text("2. Clube ou seleção de destino", fontWeight = FontWeight.Bold)
                    LazyColumn(Modifier.heightIn(max = 130.dp)) {
                        items(teams, key = { it.id }) { team ->
                            Row(Modifier.fillMaxWidth().clickable { marketTeamId = team.id }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = marketTeamId == team.id, onClick = { marketTeamId = team.id })
                                Text(team.name)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = marketType == "CONTRATO", onClick = { marketType = "CONTRATO" }, label = { Text("Definitivo") })
                        FilterChip(selected = marketType == "EMPRESTIMO", onClick = { marketType = "EMPRESTIMO" }, label = { Text("Empréstimo") })
                    }
                    OutlinedTextField(marketFee, { marketFee = it.filter(Char::isDigit) }, label = { Text("Taxa (€)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val playerId = marketPlayerId
                    val teamId = marketTeamId
                    if (playerId != null && teamId != null) {
                        onTransfer(playerId, teamId, marketType, marketFee.toLongOrNull() ?: 0L)
                        showTransferMarket = false
                        marketPlayerId = null
                        marketTeamId = null
                        marketFee = "0"
                    }
                }, enabled = marketPlayerId != null && marketTeamId != null) { Text("CONFIRMAR TRANSFERÊNCIA") }
            },
            dismissButton = { TextButton(onClick = { showTransferMarket = false }) { Text("Cancelar") } }
        )
    }
}


@Composable
private fun ClubManagementCard(team: Team, overall: Int, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = WinnerSurface),
        border = BorderStroke(1.dp, Color(0xFF294638))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!team.logoUri.isNullOrBlank()) {
                AsyncImage(
                    model = team.logoUri,
                    contentDescription = "Escudo de ${team.name}",
                    modifier = Modifier.size(58.dp),
                    contentScale = ContentScale.Fit
                )
            } else {
                Box(
                    Modifier.size(58.dp).background(Color(0xFF244735), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (team.type == "Seleção") Icons.Default.Flag else Icons.Default.Shield,
                        contentDescription = null,
                        tint = WinnerYellow,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(team.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    listOf(team.type, team.country).filter { it.isNotBlank() }.joinToString(" • "),
                    color = WinnerMuted,
                    fontSize = 11.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("FORÇA DO ELENCO", color = WinnerMuted, fontSize = 9.sp, letterSpacing = 0.8.sp)
                    Spacer(Modifier.weight(1f))
                    Text(overall.toString(), color = WinnerYellow, fontWeight = FontWeight.Black, fontSize = 18.sp)
                }
                LinearProgressIndicator(
                    progress = { overall.coerceIn(1, 99) / 99f },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = WinnerYellow,
                    trackColor = Color(0xFF30443A)
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = "Detalhes do clube", tint = WinnerMuted)
        }
    }
}

@Composable
private fun PlayerManagementCard(player: Player) {
    val rating = (player.overallCalculated ?: player.overall).coerceIn(1, 99)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = WinnerSurface),
        border = BorderStroke(1.dp, Color(0xFF294638))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                Modifier.width(58.dp).background(Color(0xFF244735), RoundedCornerShape(14.dp)).padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(rating.toString(), color = WinnerYellow, fontSize = 23.sp, fontWeight = FontWeight.Black)
                Text("GER", color = WinnerMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(player.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    listOf(player.position.ifBlank { "Posição não definida" }, player.nationality.ifBlank { "Nacionalidade não definida" }).joinToString(" • "),
                    color = WinnerMuted,
                    fontSize = 11.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PlayerMiniAttribute("RIT", player.pace)
                    PlayerMiniAttribute("FIN", player.shooting)
                    PlayerMiniAttribute("PAS", player.passing)
                    PlayerMiniAttribute("DRI", player.dribbling)
                }
                Text("Valor de mercado: €${player.marketValueEur}", color = Color(0xFFB9D8C6), fontSize = 10.sp)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = "Ficha do jogador", tint = WinnerMuted)
        }
    }
}

@Composable
private fun PlayerMiniAttribute(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.coerceIn(0, 99).toString(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Text(label, color = WinnerMuted, fontSize = 8.sp)
    }
}

@Composable
private fun MainTab(icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, label: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth(0.25f).fillMaxHeight().clickable(onClick = onClick).padding(horizontal = 5.dp, vertical = 7.dp)
            .background(if (selected) Color(0xFF1D3B2D) else Color.Transparent, RoundedCornerShape(12.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, label, tint = if (selected) WinnerYellow else WinnerMuted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = if (selected) Color.White else WinnerMuted, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun EmptyWinnerState(icon: androidx.compose.ui.graphics.vector.ImageVector, message: String) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(210.dp).background(Color(0xFF292929), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = WinnerYellow, modifier = Modifier.size(94.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(message, color = WinnerMuted, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CompetitionCard(competition: Competition, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = WinnerSurface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).background(Color(0xFF244735), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = WinnerYellow, modifier = Modifier.size(27.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(competition.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("COMPETIÇÃO • WINNER", color = WinnerMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = "Abrir competição", tint = WinnerMuted, modifier = Modifier.size(25.dp))
            }
            HorizontalDivider(color = Color(0xFF2B4035))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.FormatListNumbered, contentDescription = null, tint = WinnerYellow, modifier = Modifier.size(17.dp))
                Text(if (competition.format == "LIGA") "Liga" else competition.format, color = Color(0xFFE0ECE4), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Text("TOQUE PARA GERENCIAR", color = WinnerMuted, fontSize = 9.sp, letterSpacing = 0.7.sp)
            }
        }
    }
}

@Composable
private fun CompetitionWizard(
    onBack: () -> Unit,
    onSave: (String, String, Int, Int, Int) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("LIGA") }
    var matches by remember { mutableIntStateOf(2) }
    var win by remember { mutableIntStateOf(3) }
    var draw by remember { mutableIntStateOf(1) }
    var loss by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().background(WinnerBackground)) {
        Row(Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (step == 0) onBack() else step = (step - 1).coerceAtLeast(0) }) { Icon(Icons.Default.ArrowBack, null, tint = Color.White) }
            Text("Criar torneio", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("${step + 1}/4", color = WinnerYellow, modifier = Modifier.padding(end = 12.dp))
        }
        Row(Modifier.fillMaxWidth().height(58.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            listOf(Icons.Default.Info, Icons.Default.SportsSoccer, Icons.Default.BarChart, Icons.Default.Rule).forEachIndexed { index, icon ->
                Icon(icon, null, tint = if (step == index) WinnerYellow else Color.White, modifier = Modifier.size(27.dp).clickable { step = index })
            }
        }
        HorizontalDivider(color = Color(0xFF353535))
        Column(Modifier.weight(1f).fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            when (step) {
                0 -> {
                    Text("Competição", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                1 -> {
                    Text("Selecione um formato", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    listOf("LIGA", "COPA", "MATA-MATA").forEach { option ->
                        Row(Modifier.fillMaxWidth().clickable { format = option }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = format == option, onClick = { format = option }, colors = RadioButtonDefaults.colors(selectedColor = WinnerYellow))
                            Spacer(Modifier.width(12.dp))
                            Text(when(option) { "LIGA" -> "Liga"; "COPA" -> "Copa"; else -> "Mata-mata" }, color = Color.White, fontSize = 18.sp)
                        }
                    }
                }
                2 -> {
                    Text("Estatísticas", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Configuração de pontos da competição", color = WinnerMuted)
                    NumberSetting("Número de encontros", matches, { matches = it.coerceIn(1, 4) })
                    NumberSetting("Pontos por uma vitória", win, { win = it.coerceIn(0, 10) })
                    NumberSetting("Pontos por um empate", draw, { draw = it.coerceIn(0, 10) })
                    NumberSetting("Pontos por uma derrota", loss, { loss = it.coerceIn(0, 10) })
                }
                3 -> {
                    Text("Regras", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Critérios de classificação", color = Color.White)
                    Text("Total de pontos • Saldo de gols • Gols marcados", color = WinnerMuted)
                    Text("Promoção/rebaixamento e pontos bônus/penalidades poderão ser configurados nas regras da competição.", color = WinnerMuted)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.End) {
            if (step < 3) {
                Button(onClick = { step++ }, enabled = step != 0 || name.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = WinnerYellow, contentColor = Color.Black)) { Text("PRÓXIMO") }
            } else {
                Button(onClick = { if (name.isNotBlank()) onSave(name.trim(), format, win, draw, loss) }, enabled = name.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = WinnerYellow, contentColor = Color.Black)) {
                    Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("SALVAR")
                }
            }
        }
    }
}

@Composable
private fun NumberSetting(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, modifier = Modifier.weight(1f))
        IconButton(onClick = { onChange(value - 1) }) { Icon(Icons.Default.RemoveCircle, null, tint = Color.White) }
        Text(value.toString(), color = Color.White, modifier = Modifier.padding(horizontal = 10.dp))
        IconButton(onClick = { onChange(value + 1) }) { Icon(Icons.Default.AddCircle, null, tint = Color.White) }
    }
}

@Composable
private fun CompetitionDetails(database: WinnerDatabase, competitionId: Long, onBack: () -> Unit) {
    val competitions by database.competitionDao().observeAll().collectAsState(initial = emptyList())
    val seasons by database.seasonDao().observeAll().collectAsState(initial = emptyList())
    val teams by database.teamDao().observeTeams().collectAsState(initial = emptyList())
    val competition = competitions.firstOrNull { it.id == competitionId }
    val season = seasons.firstOrNull { it.competitionId == competitionId }
    var detailTab by remember { mutableIntStateOf(0) }
    val entries by if (season == null) remember { mutableStateOf(emptyList<CompetitionEntry>()) } else database.competitionEntryDao().observeForSeason(season.id).collectAsState(initial = emptyList())
    val matches by if (season == null) remember { mutableStateOf(emptyList<Match>()) } else database.matchDao().observeForSeason(season.id).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var table by remember { mutableStateOf(emptyList<com.starknova.winner.domain.StandingRow>()) }
    var showClubPicker by remember { mutableStateOf(false) }
    val stages by database.competitionStageDao().observeForCompetition(competitionId).collectAsState(initial = emptyList())
    var showStageEditor by remember { mutableStateOf(false) }
    var advanceMessage by remember { mutableStateOf<String?>(null) }
    var groupTables by remember { mutableStateOf(emptyMap<String, List<com.starknova.winner.domain.StandingRow>>()) }

    if (showStageEditor) {
        StageEditorDialog(database, competitionId, stages, locked = matches.isNotEmpty(), onDismiss = { showStageEditor = false })
    }

    Column(Modifier.fillMaxSize().background(WinnerBackground)) {
        Row(Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Color.White) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(competition?.name ?: "Torneio", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(listOf("Detalhes", "Clubes", "Classificação", "Partidas", "Estatísticas", "Gráficos")[detailTab], color = Color.White)
            }
            IconButton(onClick = { }) { Icon(Icons.Default.Save, null, tint = WinnerYellow) }
            IconButton(onClick = { }) { Icon(Icons.Default.MoreVert, null, tint = Color.White) }
        }
        Row(Modifier.fillMaxWidth().height(62.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            val icons = listOf(Icons.Default.Info, Icons.Default.Groups, Icons.Default.FormatListNumbered, Icons.Default.CalendarMonth, Icons.Default.BarChart, Icons.Default.ShowChart)
            icons.forEachIndexed { index, icon ->
                Column(Modifier.weight(1f).fillMaxHeight().clickable { detailTab = index }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(icon, null, tint = if (detailTab == index) WinnerYellow else Color.White, modifier = Modifier.size(27.dp))
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(4.dp).background(if (detailTab == index) WinnerYellow else Color.Transparent))
                }
            }
        }
        HorizontalDivider(color = Color(0xFF353535))
        when (detailTab) {
            0 -> {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Nome", color = WinnerMuted)
                    Text(competition?.name ?: "", color = Color.White, fontSize = 22.sp)
                    HorizontalDivider(color = WinnerMuted)
                    Text("Formato", color = WinnerMuted)
                    Text(if (competition?.format == "LIGA") "Liga" else competition?.format ?: "", color = Color.White, fontSize = 19.sp)
                    Text("Número de encontros", color = WinnerMuted)
                    Text("2", color = Color.White, fontSize = 18.sp)
                    Text("Pontos por vitória / empate / derrota", color = WinnerMuted)
                    Text("${competition?.pointsWin ?: 3} / ${competition?.pointsDraw ?: 1} / ${competition?.pointsLoss ?: 0}", color = Color.White)
                    Text("Critérios de classificação", color = WinnerMuted)
                    Text("Total de pontos • Saldo de gols • Gols marcados", color = Color.White)
                    HorizontalDivider(color = WinnerMuted)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Fases", color = WinnerMuted)
                        TextButton(onClick = { showStageEditor = true }) { Text(if (matches.isEmpty()) "EDITAR FASES" else "VER FASES", color = WinnerYellow) }
                    }
                    if (stages.isEmpty()) Text("Nenhuma fase configurada. Toque em EDITAR FASES para montar a competição.", color = WinnerMuted)
                    stages.forEach { stage ->
                        Column {
                            Text("${stage.orderIndex}. ${stage.name} • ${stageTypeLabel(stage.type)}", color = Color.White, fontSize = 16.sp)
                            Text(stageSummary(stage), color = WinnerMuted, fontSize = 13.sp)
                        }
                    }
                }
            }
            1 -> {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Clubes participantes", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { showClubPicker = !showClubPicker }) { Text(if (showClubPicker) "FECHAR" else "ADICIONAR CLUBES", color = WinnerYellow) }
                    }
                    if (showClubPicker) {
                        Text("Selecione os clubes cadastrados na aba Clubes:", color = WinnerMuted)
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(teams.filter { team -> entries.none { it.teamId == team.id } }, key = { it.id }) { team ->
                                Row(Modifier.fillMaxWidth().clickable {
                                    val s = season
                                    if (s != null) scope.launch { database.competitionEntryDao().insert(CompetitionEntry(seasonId = s.id, teamId = team.id)) }
                                }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AddCircle, null, tint = WinnerYellow)
                                    Spacer(Modifier.width(10.dp))
                                    Text(team.name, color = Color.White)
                                }
                            }
                        }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(entries, key = { it.id }) { entry ->
                            val team = teams.firstOrNull { it.id == entry.teamId }
                            Card(colors = CardDefaults.cardColors(containerColor = WinnerSurface), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Shield, null, tint = WinnerYellow)
                                    Spacer(Modifier.width(12.dp))
                                    Text(team?.name ?: "Clube #${entry.teamId}", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("CLASSIFICAÇÃO", color = Color.White, fontWeight = FontWeight.Bold)
                        IconButton(onClick = {
                            scope.launch {
                                val rule = competition
                                table = StandingsCalculator.calculate(entries.map { it.teamId }, matches.filter { it.stage == "REGULAR" && it.status == "FINALIZADA" }, rule?.pointsWin ?: 3, rule?.pointsDraw ?: 1, rule?.pointsLoss ?: 0)
                                groupTables = matches.filter { it.stage == CompetitionStageService.STAGE_GROUP }
                                    .groupBy { it.groupName ?: "?" }.toSortedMap()
                                    .mapValues { (_, groupMatches) ->
                                        StandingsCalculator.calculate(
                                            groupMatches.flatMap { listOf(it.homeTeamId, it.awayTeamId) }.distinct(), groupMatches,
                                            rule?.pointsWin ?: 3, rule?.pointsDraw ?: 1, rule?.pointsLoss ?: 0
                                        )
                                    }
                            }
                        }) { Icon(Icons.Default.Refresh, null, tint = Color.White) }
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Clube", color = WinnerMuted); Text("PTS  J  SG", color = WinnerMuted)
                    }
                    if (table.isEmpty() && groupTables.isEmpty()) Text("Atualize a classificação para calcular os dados dos jogos.", color = WinnerMuted)
                    groupTables.forEach { (groupName, rows) ->
                        Text("Grupo $groupName", color = WinnerYellow, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
                        rows.forEachIndexed { index, row ->
                            val team = teams.firstOrNull { it.id == row.teamId }
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${index + 1}", color = WinnerYellow, modifier = Modifier.width(28.dp))
                                Text(team?.name ?: "Equipe", color = Color.White, modifier = Modifier.weight(1f))
                                Text("${row.points}   ${row.played}   ${row.goalDifference}", color = Color.White)
                            }
                            HorizontalDivider(color = Color(0xFF353535))
                        }
                    }
                    table.forEachIndexed { index, row ->
                        val team = teams.firstOrNull { it.id == row.teamId }
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}", color = WinnerYellow, modifier = Modifier.width(28.dp))
                            Text(team?.name ?: "Equipe", color = Color.White, modifier = Modifier.weight(1f))
                            Text("${row.points}   ${row.played}   ${row.goalDifference}", color = Color.White)
                        }
                        HorizontalDivider(color = Color(0xFF353535))
                    }
                }
            }
            3 -> {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    if (season != null && stages.isNotEmpty()) {
                        Button(
                            onClick = {
                                scope.launch {
                                    advanceMessage = try {
                                        CompetitionStageService.advance(database, season.id).message
                                    } catch (e: IllegalArgumentException) {
                                        e.message ?: "Não foi possível avançar a fase."
                                    } catch (e: IllegalStateException) {
                                        e.message ?: "Não foi possível avançar a fase."
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WinnerYellow, contentColor = Color.Black)
                        ) { Text("AVANÇAR FASE") }
                        advanceMessage?.let { Text(it, color = WinnerMuted, modifier = Modifier.padding(vertical = 6.dp)) }
                        if (matches.any { it.stage.startsWith("KO_") }) {
                            TextButton(onClick = {
                                scope.launch {
                                    val decided = CompetitionStageService.settleAllTies(database, season.id)
                                    advanceMessage = "$decided confronto(s) decidido(s) nos pênaltis."
                                }
                            }) { Text("DECIDIR EMPATES NOS PÊNALTIS", color = WinnerYellow) }
                        }
                    }
                    if (season != null && matches.any { it.kickoff == null }) {
                        Button(onClick = { scope.launch { MatchSimulationService.scheduleSeason(database, season.id, System.currentTimeMillis()) } }, colors = ButtonDefaults.buttonColors(containerColor = WinnerYellow, contentColor = Color.Black)) {
                            Text("GERAR CALENDÁRIO SIMULADO")
                        }
                    }
                    if (matches.isEmpty()) {
                        EmptyWinnerState(Icons.Default.CalendarMonth, "Nenhuma partida cadastrada")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(matches, key = { it.id }) { match ->
                                val home = teams.firstOrNull { it.id == match.homeTeamId }?.name ?: "Casa"
                                val away = teams.firstOrNull { it.id == match.awayTeamId }?.name ?: "Fora"
                                Card(colors = CardDefaults.cardColors(containerColor = WinnerSurface)) {
                                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                        matchStageLabel(match, matches)?.let { Text(it, color = WinnerMuted, fontSize = 12.sp) }
                                        if (match.status == CompetitionStageService.STATUS_BYE) {
                                            Text("$home avança direto", color = Color.White)
                                        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(home, color = Color.White)
                                            val penalties = if (match.homePenalties != null && match.awayPenalties != null) " (${match.homePenalties} x ${match.awayPenalties} pên.)" else ""
                                            Text(if (match.status == "FINALIZADA") "${match.homeScore} x ${match.awayScore}$penalties" else "vs", color = WinnerYellow)
                                            Text(away, color = Color.White)
                                        }
                                        if (match.kickoff != null) {
                                            Text(java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale("pt", "BR")).format(java.util.Date(match.kickoff)), color = WinnerMuted, fontSize = 12.sp)
                                        }
                                        if (match.status != "FINALIZADA" && match.status != CompetitionStageService.STATUS_BYE) {
                                            TextButton(onClick = { scope.launch { MatchSimulationService.simulate(database, match.id) } }) {
                                                Text("SIMULAR PARTIDA • OVR", color = WinnerYellow)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            4 -> EmptyWinnerState(Icons.Default.BarChart, "As estatísticas aparecerão com os resultados das partidas")
            else -> EmptyWinnerState(Icons.Default.ShowChart, "Os gráficos aparecerão com o andamento da competição")
        }
    }
}

private fun matchStageLabel(match: Match, all: List<Match>): String? = when {
    match.stage == CompetitionStageService.STAGE_GROUP -> "Grupo ${match.groupName ?: ""}".trim()
    match.stage.startsWith("KO_") -> {
        val base = match.stage.removePrefix("KO_").toIntOrNull()?.let { StageEngine.roundLabel(it) } ?: "Mata-mata"
        val twoLegs = all.any { it.stage == match.stage && it.tieNumber == match.tieNumber && it.leg == 2 }
        when {
            !twoLegs -> base
            match.leg == 2 -> "$base • volta"
            else -> "$base • ida"
        }
    }
    else -> null
}
