package uk.sotsog.werschreibt.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uk.sotsog.werschreibt.domain.Player
import uk.sotsog.werschreibt.ui.AppUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayersScreen(
    uiState: AppUiState,
    onAddPlayer: (String) -> Unit,
    onRenamePlayer: (String, String) -> Unit,
    onSetArchived: (String, Boolean) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var editingPlayer by remember { mutableStateOf<Player?>(null) }
    var editNameText by remember { mutableStateOf("") }
    var statsPlayer by remember { mutableStateOf<Player?>(null) }

    val activePlayers = uiState.db.players.filterNot { it.isArchived }
    val archivedPlayers = uiState.db.players.filter { it.isArchived }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Spieler verwalten") })
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Neuer Spielername") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newName.isNotBlank()) {
                                onAddPlayer(newName.trim())
                                newName = ""
                            }
                        },
                        enabled = newName.isNotBlank(),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Hinzufügen")
                    }
                }
            }

            if (activePlayers.isEmpty()) {
                item {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Noch keine Spieler angelegt. Füge mindestens 4 Spieler hinzu, um eine Schafkopf-Runde zu starten.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                item {
                    Text(
                        text = "Aktive Spieler (${activePlayers.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(activePlayers, key = { it.id }) { player ->
                    PlayerRowCard(
                        player = player,
                        onStats = { statsPlayer = player },
                        onEdit = {
                            editingPlayer = player
                            editNameText = player.name
                        },
                        onToggleArchive = { onSetArchived(player.id, true) }
                    )
                }
            }

            if (archivedPlayers.isNotEmpty()) {
                item {
                    Text(
                        text = "Archiviert (${archivedPlayers.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                items(archivedPlayers, key = { it.id }) { player ->
                    PlayerRowCard(
                        player = player,
                        onStats = { statsPlayer = player },
                        onEdit = {
                            editingPlayer = player
                            editNameText = player.name
                        },
                        onToggleArchive = { onSetArchived(player.id, false) }
                    )
                }
            }
        }
    }

    if (statsPlayer != null) {
        PlayerStatsSheet(
            player = statsPlayer!!,
            allSessions = uiState.db.sessions,
            onDismiss = { statsPlayer = null }
        )
    }

    if (editingPlayer != null) {
        val target = editingPlayer!!
        AlertDialog(
            onDismissRequest = { editingPlayer = null },
            title = { Text("Spieler umbenennen") },
            text = {
                OutlinedTextField(
                    value = editNameText,
                    onValueChange = { editNameText = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenamePlayer(target.id, editNameText)
                        editingPlayer = null
                    },
                    enabled = editNameText.isNotBlank()
                ) {
                    Text("Speichern")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPlayer = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
private fun PlayerRowCard(
    player: Player,
    onStats: () -> Unit,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit
) {
    Card(
        onClick = onStats,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = player.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (player.isArchived) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Row {
                IconButton(onClick = onStats) {
                    Icon(
                        Icons.Default.BarChart,
                        contentDescription = "Spieler-Statistik",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Umbenennen")
                }
                IconButton(onClick = onToggleArchive) {
                    Icon(
                        if (player.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                        contentDescription = if (player.isArchived) "Wiederherstellen" else "Archivieren"
                    )
                }
            }
        }
    }
}
