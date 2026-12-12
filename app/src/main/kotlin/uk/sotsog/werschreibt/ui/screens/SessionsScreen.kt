package uk.sotsog.werschreibt.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uk.sotsog.werschreibt.domain.GameSession
import uk.sotsog.werschreibt.domain.Player
import uk.sotsog.werschreibt.domain.RuleSet
import uk.sotsog.werschreibt.domain.SchafkopfEngine
import uk.sotsog.werschreibt.domain.formatAmount
import uk.sotsog.werschreibt.ui.AppUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionsScreen(
    uiState: AppUiState,
    onLoadSession: (sessionId: String, reopen: Boolean) -> Unit,
    onDeleteSession: (String) -> Unit,
    onRequestNewSession: () -> Unit,
    onOpenSessionStats: (GameSession) -> Unit
) {
    val sessions = uiState.db.sessions
    val activeId = uiState.activeSession?.id
    val playerMap = uiState.activePlayerMap
    var sessionToDelete by remember { mutableStateOf<GameSession?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Spiele & Archiv") })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onRequestNewSession,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Neues Spiel") }
            )
        }
    ) { innerPadding ->
        if (sessions.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Noch keine Spiele vorhanden.", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Erstelle dein erstes Schafkopf-Spiel über den Button unten rechts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sessions, key = { it.id }) { session ->
                    SessionCard(
                        session = session,
                        isActive = session.id == activeId,
                        playerMap = playerMap,
                        onOpen = { onLoadSession(session.id, false) },
                        onReopen = { onLoadSession(session.id, true) },
                        onStats = { onOpenSessionStats(session) },
                        onDelete = { sessionToDelete = session }
                    )
                }
            }
        }
    }

    if (sessionToDelete != null) {
        val target = sessionToDelete!!
        AlertDialog(
            onDismissRequest = { sessionToDelete = null },
            title = { Text("Spiel löschen?") },
            text = { Text("„${target.title}“ wird dauerhaft entfernt.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteSession(target.id)
                    sessionToDelete = null
                }) {
                    Text("Löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToDelete = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
private fun SessionCard(
    session: GameSession,
    isActive: Boolean,
    playerMap: Map<String, Player>,
    onOpen: () -> Unit,
    onReopen: () -> Unit,
    onStats: () -> Unit,
    onDelete: () -> Unit
) {
    val derived = remember(session) { SchafkopfEngine.deriveState(session) }
    val fmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY) }
    val dateLine = remember(session.createdAtEpochMillis, session.closedAtEpochMillis) {
        val start = fmt.format(Date(session.createdAtEpochMillis))
        if (session.closedAtEpochMillis != null) {
            "Gestartet $start · Geschlossen ${fmt.format(Date(session.closedAtEpochMillis))}"
        } else {
            "Gestartet $start · Offen"
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        border = if (isActive) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isActive) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "AKTIV",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "$dateLine · ${session.rounds.size} Runden",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onStats) {
                        Icon(
                            Icons.Default.BarChart,
                            contentDescription = "Statistik & CSV-Export",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Löschen",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                session.playerIds.forEachIndexed { idx, id ->
                    val name = playerMap[id]?.name ?: "S${idx + 1}"
                    val score = derived.scores.getOrElse(idx) { 0 }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatAmount(score, session.ruleSet.displayUnit, showPlusSign = true),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (session.isClosed) {
                    OutlinedButton(onClick = onOpen) {
                        Text("Ansehen")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = onReopen) {
                        Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Wieder laden")
                    }
                } else if (!isActive) {
                    Button(onClick = onOpen) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Weiterspielen")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewSessionDialog(
    availablePlayers: List<Player>,
    defaultRuleSet: RuleSet,
    onQuickAddPlayer: (String, (Player) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onCreateSession: (title: String, orderedPlayerIds: List<String>, initialDealerSeat: Int, ruleSet: RuleSet) -> Unit
) {
    val defaultTitle = remember {
        "Schafkopf ${SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).format(Date())}"
    }
    var title by remember { mutableStateOf(defaultTitle) }
    var selectedPlayerIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var initialDealer by remember { mutableIntStateOf(0) }
    var quickName by remember { mutableStateOf("") }

    val playerMap = availablePlayers.associateBy { it.id }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Neues Spiel starten") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Spielname / Anlass") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "4 Spieler auswählen (${selectedPlayerIds.size}/4)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                if (availablePlayers.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availablePlayers.forEach { player ->
                            val selected = player.id in selectedPlayerIds
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedPlayerIds = if (selected) {
                                        selectedPlayerIds - player.id
                                    } else if (selectedPlayerIds.size < 4) {
                                        selectedPlayerIds + player.id
                                    } else {
                                        selectedPlayerIds
                                    }
                                },
                                label = { Text(player.name) }
                            )
                        }
                    }
                }

                // Quick-Add für neue Spieler direkt im Dialog
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = quickName,
                        onValueChange = { quickName = it },
                        label = { Text("Neuen Spieler anlegen") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val name = quickName.trim()
                            if (name.isNotEmpty()) {
                                quickName = ""
                                onQuickAddPlayer(name) { created ->
                                    if (selectedPlayerIds.size < 4 && created.id !in selectedPlayerIds) {
                                        selectedPlayerIds = selectedPlayerIds + created.id
                                    }
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Spieler hinzufügen")
                    }
                }

                if (selectedPlayerIds.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "Sitzreihenfolge & erster Geber",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Reihenfolge im Uhrzeigersinn festlegen (wichtig für Geber-Wechsel & Kreuzbock).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    selectedPlayerIds.forEachIndexed { idx, id ->
                        val name = playerMap[id]?.name ?: "?"
                        val isDealer = idx == initialDealer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${idx + 1}. $name",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isDealer) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { initialDealer = idx },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Style,
                                        contentDescription = "Erster Geber",
                                        tint = if (isDealer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val mutable = selectedPlayerIds.toMutableList()
                                            val tmp = mutable[idx - 1]
                                            mutable[idx - 1] = mutable[idx]
                                            mutable[idx] = tmp
                                            selectedPlayerIds = mutable
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Nach oben")
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < selectedPlayerIds.lastIndex) {
                                            val mutable = selectedPlayerIds.toMutableList()
                                            val tmp = mutable[idx + 1]
                                            mutable[idx + 1] = mutable[idx]
                                            mutable[idx] = tmp
                                            selectedPlayerIds = mutable
                                        }
                                    },
                                    enabled = idx < selectedPlayerIds.lastIndex,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Nach unten")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreateSession(
                        title,
                        selectedPlayerIds,
                        initialDealer.coerceIn(0, 3),
                        defaultRuleSet
                    )
                },
                enabled = selectedPlayerIds.size == 4
            ) {
                Text("Starten")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}
