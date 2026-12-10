package com.starknova.winner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.room.withTransaction
import com.starknova.winner.data.CompetitionStage
import com.starknova.winner.data.WinnerDatabase
import com.starknova.winner.domain.stages.StageEngine
import kotlinx.coroutines.launch

private val EditorBackground = Color(0xFF0B1210)
private val EditorSurface = Color(0xFF14211B)
private val EditorAccent = Color(0xFF42D392)
private val EditorMuted = Color(0xFF9AAFA4)

fun stageTypeLabel(type: String): String = when (type) {
    StageEngine.TYPE_GROUPS -> "Fase de grupos"
    StageEngine.TYPE_LEAGUE -> "Pontos corridos"
    StageEngine.TYPE_KNOCKOUT -> "Mata-mata"
    else -> type
}

/** Resumo de uma linha usado na aba Detalhes. */
fun stageSummary(stage: CompetitionStage): String = when (stage.type) {
    StageEngine.TYPE_GROUPS -> "${stage.groupCount} grupos • avançam ${stage.advance} por grupo • " + if (stage.homeAway) "ida e volta" else "jogo único"
    StageEngine.TYPE_LEAGUE -> (if (stage.homeAway) "Turno e returno" else "Turno único") + if (stage.advance > 0) " • avançam ${stage.advance}" else ""
    else -> (if (stage.homeAway) "Ida e volta" else "Jogo único") + if (stage.homeAway && stage.singleFinal) " • final em jogo único" else ""
}

private data class StageDraft(
    val name: String,
    val type: String,
    val groupCount: Int = 0,
    val teamsPerGroup: Int = 0,
    val advance: Int = 0,
    val homeAway: Boolean = false,
    val singleFinal: Boolean = true
)

private fun CompetitionStage.toDraft() = StageDraft(name, type, groupCount, teamsPerGroup, advance, homeAway, singleFinal)

private fun validate(drafts: List<StageDraft>): String? {
    if (drafts.isEmpty()) return "Adicione pelo menos uma fase."
    drafts.forEachIndexed { index, d ->
        if (d.name.isBlank()) return "A fase ${index + 1} precisa de um nome."
        if (d.type == StageEngine.TYPE_GROUPS && d.groupCount < 1) return "\"${d.name}\": informe pelo menos 1 grupo."
        if (d.type == StageEngine.TYPE_GROUPS && d.advance < 1) return "\"${d.name}\": informe quantos classificam por grupo."
        if (d.type == StageEngine.TYPE_KNOCKOUT && index != drafts.lastIndex) return "\"${d.name}\": o mata-mata deve ser a última fase."
    }
    return null
}

/**
 * Editor das fases de uma competição. Com [locked] = true (a temporada já tem partidas geradas)
 * as fases só podem ser consultadas, para não deixar partidas apontando para fases que sumiram.
 */
@Composable
fun StageEditorDialog(
    database: WinnerDatabase,
    competitionId: Long,
    current: List<CompetitionStage>,
    locked: Boolean,
    onDismiss: () -> Unit
) {
    val drafts = remember { mutableStateListOf<StageDraft>().also { list -> list.addAll(current.map { it.toDraft() }) } }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            shape = RoundedCornerShape(16.dp),
            color = EditorBackground
        ) {
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                Text("Fases da competição", color = Color.White, fontSize = 22.sp)
                Text(
                    if (locked) "Já existem partidas geradas nesta temporada. Crie uma nova temporada para alterar as fases."
                    else "As fases acontecem na ordem da lista. O mata-mata deve ser a última.",
                    color = EditorMuted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp)
                )
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    drafts.forEachIndexed { index, draft ->
                        Card(colors = CardDefaults.cardColors(containerColor = EditorSurface), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${index + 1}. ${stageTypeLabel(draft.type)}", color = EditorAccent, modifier = Modifier.weight(1f))
                                    if (!locked) {
                                        IconButton(onClick = { if (index > 0) { val d = drafts.removeAt(index); drafts.add(index - 1, d) } }) { Icon(Icons.Default.ArrowUpward, null, tint = Color.White) }
                                        IconButton(onClick = { if (index < drafts.lastIndex) { val d = drafts.removeAt(index); drafts.add(index + 1, d) } }) { Icon(Icons.Default.ArrowDownward, null, tint = Color.White) }
                                        IconButton(onClick = { drafts.removeAt(index) }) { Icon(Icons.Default.Delete, null, tint = Color.White) }
                                    }
                                }
                                OutlinedTextField(
                                    value = draft.name, onValueChange = { drafts[index] = draft.copy(name = it) },
                                    label = { Text("Nome da fase") }, singleLine = true, enabled = !locked, modifier = Modifier.fillMaxWidth()
                                )
                                if (draft.type == StageEngine.TYPE_GROUPS) {
                                    Stepper("Grupos", draft.groupCount, locked) { drafts[index] = draft.copy(groupCount = it.coerceAtLeast(1)) }
                                    Stepper("Classificam por grupo", draft.advance, locked) { drafts[index] = draft.copy(advance = it.coerceAtLeast(1)) }
                                }
                                if (draft.type == StageEngine.TYPE_LEAGUE) {
                                    Stepper("Classificam (0 = todos)", draft.advance, locked) { drafts[index] = draft.copy(advance = it.coerceAtLeast(0)) }
                                }
                                ToggleRow(if (draft.type == StageEngine.TYPE_KNOCKOUT) "Ida e volta" else "Turno e returno", draft.homeAway, locked) { drafts[index] = draft.copy(homeAway = it) }
                                if (draft.type == StageEngine.TYPE_KNOCKOUT && draft.homeAway) {
                                    ToggleRow("Final em jogo único", draft.singleFinal, locked) { drafts[index] = draft.copy(singleFinal = it) }
                                }
                            }
                        }
                    }
                    if (!locked) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { drafts.add(StageDraft("Fase de grupos", StageEngine.TYPE_GROUPS, groupCount = 4, teamsPerGroup = 4, advance = 2, homeAway = false)) }) { Text("+ GRUPOS", color = EditorAccent) }
                            TextButton(onClick = { drafts.add(StageDraft("Pontos corridos", StageEngine.TYPE_LEAGUE, homeAway = true)) }) { Text("+ LIGA", color = EditorAccent) }
                            TextButton(onClick = { drafts.add(StageDraft("Mata-mata", StageEngine.TYPE_KNOCKOUT, homeAway = false)) }) { Text("+ MATA-MATA", color = EditorAccent) }
                        }
                    }
                }
                error?.let { Text(it, color = Color(0xFFFF8A80), modifier = Modifier.padding(top = 6.dp)) }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (locked) "FECHAR" else "CANCELAR", color = Color.White) }
                    if (!locked) {
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val problem = validate(drafts.toList())
                                error = problem
                                if (problem == null) {
                                    val rows = drafts.mapIndexed { i, d ->
                                        CompetitionStage(
                                            competitionId = competitionId, orderIndex = i + 1, name = d.name.trim(), type = d.type,
                                            groupCount = if (d.type == StageEngine.TYPE_GROUPS) d.groupCount else 0,
                                            teamsPerGroup = if (d.type == StageEngine.TYPE_GROUPS) d.teamsPerGroup else 0,
                                            advance = if (d.type == StageEngine.TYPE_KNOCKOUT) 0 else d.advance,
                                            homeAway = d.homeAway,
                                            singleFinal = d.type != StageEngine.TYPE_KNOCKOUT || d.singleFinal
                                        )
                                    }
                                    scope.launch {
                                        database.withTransaction {
                                            database.competitionStageDao().deleteForCompetition(competitionId)
                                            database.competitionStageDao().insertAll(rows)
                                        }
                                        onDismiss()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EditorAccent, contentColor = Color.Black)
                        ) { Text("SALVAR") }
                    }
                }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: Int, locked: Boolean, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, modifier = Modifier.weight(1f))
        IconButton(onClick = { onChange(value - 1) }, enabled = !locked) { Icon(Icons.Default.RemoveCircle, null, tint = Color.White) }
        Text(value.toString(), color = Color.White, modifier = Modifier.padding(horizontal = 8.dp))
        IconButton(onClick = { onChange(value + 1) }, enabled = !locked) { Icon(Icons.Default.AddCircle, null, tint = Color.White) }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, locked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, enabled = !locked)
    }
}
