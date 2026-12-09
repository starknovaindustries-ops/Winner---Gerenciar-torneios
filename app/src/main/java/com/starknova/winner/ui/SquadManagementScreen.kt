package com.starknova.winner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starknova.winner.data.*
import kotlinx.coroutines.launch

private data class SquadSlotUi(val index: Int, val label: String, val group: String)

private val formations = mapOf(
    "4-3-3" to listOf("GOL", "LD", "ZAG", "ZAG", "LE", "VOL", "MC", "MC", "PD", "ATA", "PE"),
    "4-2-3-1" to listOf("GOL", "LD", "ZAG", "ZAG", "LE", "VOL", "VOL", "PD", "MEI", "PE", "ATA"),
    "4-4-2" to listOf("GOL", "LD", "ZAG", "ZAG", "LE", "MD", "MC", "MC", "ME", "ATA", "ATA"),
    "3-5-2" to listOf("GOL", "ZAG", "ZAG", "ZAG", "ALA D", "VOL", "MC", "MC", "ALA E", "ATA", "ATA"),
    "3-4-3" to listOf("GOL", "ZAG", "ZAG", "ZAG", "ALA D", "MC", "MC", "ALA E", "PD", "ATA", "PE")
)

@Composable
fun SquadManagementScreen(database: WinnerDatabase, team: Team, onBack: () -> Unit) {
    val players by database.playerDao().observeAll().collectAsState(initial = emptyList())
    val assignments by database.squadDao().observeForTeam(team.id).collectAsState(initial = emptyList())
    val tactic by database.teamTacticDao().observeForTeam(team.id).collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var formation by remember(team.id, tactic?.formation) { mutableStateOf(tactic?.formation ?: "4-3-3") }
    var style by remember(team.id, tactic?.tacticalStyle) { mutableStateOf(tactic?.tacticalStyle ?: "EQUILIBRADO") }
    var choosingSlot by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf("") }

    val starterPositions = formations[formation] ?: formations.getValue("4-3-3")
    val slots = buildList {
        starterPositions.forEachIndexed { index, label -> add(SquadSlotUi(index, label, "TITULAR")) }
        listOf("GOL", "DEF", "DEF", "MEI", "MEI", "ATA", "ATA").forEachIndexed { index, label ->
            add(SquadSlotUi(11 + index, label, "RESERVA"))
        }
    }
    val assignedPlayerIds = assignments.map { it.playerId }.toSet()
    val selectedSlot = slots.firstOrNull { it.index == choosingSlot }

    Column(Modifier.fillMaxSize().background(Color(0xFF0B1210))) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Voltar", tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text(team.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text("ELENCO E TÁTICA", color = Color(0xFF9AAFA4), fontSize = 10.sp, letterSpacing = 1.2.sp)
            }
            Icon(Icons.Default.Groups, null, tint = Color(0xFF42D392), modifier = Modifier.size(28.dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            formations.keys.forEach { option ->
                FilterChip(
                    selected = formation == option,
                    onClick = {
                        formation = option
                        scope.launch { database.teamTacticDao().save(TeamTactic(team.id, option, style)) }
                    },
                    label = { Text(option, fontSize = 11.sp) }
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("EQUILIBRADO", "OFENSIVO", "DEFENSIVO", "CONTRA-ATAQUE").forEach { option ->
                FilterChip(
                    selected = style == option,
                    onClick = {
                        style = option
                        scope.launch { database.teamTacticDao().save(TeamTactic(team.id, formation, option)) }
                    },
                    label = { Text(option.replace("-", " "), fontSize = 9.sp) }
                )
            }
        }
        Text(
            "TITULARES • ${assignments.count { it.slotIndex < 11 }}/11",
            color = Color(0xFF42D392), fontWeight = FontWeight.Bold, fontSize = 11.sp,
            modifier = Modifier.padding(start = 18.dp, top = 8.dp, bottom = 8.dp)
        )
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(bottom = 18.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF142B20)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SportsSoccer, null, tint = Color(0xFF42D392))
                            Spacer(Modifier.width(8.dp))
                            Text("FORMAÇÃO $formation", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        slots.filter { it.group == "TITULAR" }.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { slot ->
                                    SquadSlotCard(slot, assignments.firstOrNull { it.slotIndex == slot.index }, players.firstOrNull { p -> p.id == assignments.firstOrNull { it.slotIndex == slot.index }?.playerId }) { choosingSlot = slot.index }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "BANCO DE RESERVAS • ${assignments.count { it.slotIndex >= 11 }}/7",
                    color = Color(0xFF9AAFA4), fontWeight = FontWeight.Bold, fontSize = 11.sp,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }
            items(slots.filter { it.group == "RESERVA" }) { slot ->
                val assignment = assignments.firstOrNull { it.slotIndex == slot.index }
                val player = players.firstOrNull { it.id == assignment?.playerId }
                SquadBenchRow(slot, player) { choosingSlot = slot.index }
            }
            item {
                if (message.isNotBlank()) Text(message, color = Color(0xFF42D392), modifier = Modifier.padding(8.dp))
                Text(
                    "A escalação é salva automaticamente. Cada atleta só pode ocupar uma vaga neste elenco.",
                    color = Color(0xFF9AAFA4), fontSize = 10.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }

    if (selectedSlot != null) {
        AlertDialog(
            onDismissRequest = { choosingSlot = null },
            title = { Text("Selecionar jogador • ${selectedSlot.label}") },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(players.filter { it.id !in assignedPlayerIds || assignments.any { a -> a.slotIndex == selectedSlot.index && a.playerId == it.id } }, key = { it.id }) { player ->
                        TextButton(
                            onClick = {
                                scope.launch {
                                    database.squadDao().saveAssignment(
                                        SquadAssignment(
                                            teamId = team.id,
                                            playerId = player.id,
                                            slotIndex = selectedSlot.index,
                                            role = selectedSlot.group,
                                            position = selectedSlot.label
                                        )
                                    )
                                    database.teamTacticDao().save(TeamTactic(team.id, formation, style))
                                    message = "${player.name} escalado como ${selectedSlot.label}."
                                    choosingSlot = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(player.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("${player.position} • GER ${player.overallCalculated ?: player.overall}", color = Color(0xFF9AAFA4), fontSize = 11.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosingSlot = null }) { Text("Fechar") } },
            dismissButton = {
                TextButton(onClick = {
                    scope.launch { database.squadDao().clearSlot(team.id, selectedSlot.index); choosingSlot = null }
                }) { Text("Limpar vaga") }
            }
        )
    }
}

@Composable
private fun RowScope.SquadSlotCard(
    slot: SquadSlotUi,
    assignment: SquadAssignment?,
    player: Player?,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.weight(1f),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF203D2D)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(slot.label, color = Color(0xFF42D392), fontWeight = FontWeight.Black, fontSize = 10.sp)
            Text(player?.name ?: "Selecionar", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1)
            Text(if (player != null) "GER ${player.overallCalculated ?: player.overall}" else "Vaga livre", color = Color(0xFF9AAFA4), fontSize = 9.sp)
        }
    }
}

@Composable
private fun SquadBenchRow(slot: SquadSlotUi, player: Player?, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF14211B)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(slot.label, color = Color(0xFF42D392), fontWeight = FontWeight.Bold, modifier = Modifier.width(52.dp))
            Column(Modifier.weight(1f)) {
                Text(player?.name ?: "Vaga de reserva disponível", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(if (player != null) "GER ${player.overallCalculated ?: player.overall}" else "Toque para selecionar jogador", color = Color(0xFF9AAFA4), fontSize = 10.sp)
            }
            Text("EDITAR", color = Color(0xFF42D392), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}
