package uk.sotsog.werschreibt.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.TextIncrease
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uk.sotsog.werschreibt.BuildConfig
import uk.sotsog.werschreibt.domain.DisplayUnit
import uk.sotsog.werschreibt.domain.GameSession
import uk.sotsog.werschreibt.domain.GameType
import uk.sotsog.werschreibt.domain.Player
import uk.sotsog.werschreibt.domain.RecordedRound
import uk.sotsog.werschreibt.domain.RoundEntry
import uk.sotsog.werschreibt.domain.SchafkopfStatsCalculator
import uk.sotsog.werschreibt.domain.SessionDerivedState
import uk.sotsog.werschreibt.domain.TableLayoutMode
import uk.sotsog.werschreibt.domain.formatAmount
import uk.sotsog.werschreibt.ui.AppUiState
import uk.sotsog.werschreibt.ui.theme.LocalAppDarkTheme
import uk.sotsog.werschreibt.ui.theme.NegativeRed
import uk.sotsog.werschreibt.ui.theme.NegativeRedDark
import uk.sotsog.werschreibt.ui.theme.PositiveGreen
import uk.sotsog.werschreibt.ui.theme.PositiveGreenDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TableScreen(
    uiState: AppUiState,
    isTablet: Boolean,
    onRecordRound: (RoundEntry) -> Unit,
    onUndoLastRound: () -> Unit,
    onDeleteRound: (String) -> Unit,
    onCloseSession: () -> Unit,
    onReopenSession: (String) -> Unit,
    onSetDealer: (Int) -> Unit,
    onRequestNewSession: () -> Unit,
    onOpenSessionStats: (GameSession) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleLargeMode: (Boolean) -> Unit,
    onSetLayoutMode: (TableLayoutMode) -> Unit
) {
    val session = uiState.activeSession
    val derived = uiState.activeDerivedState
    val players = uiState.activePlayers
    val layoutMode = uiState.db.tableLayoutMode
    val largeMode = uiState.db.largeTableMode
    val keepScreenOn = uiState.db.keepScreenOn

    var showRoundSheet by remember { mutableStateOf(false) }
    var showCloseConfirm by remember { mutableStateOf(false) }
    var showUndoConfirm by remember { mutableStateOf(false) }
    var showDealerDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var roundToDelete by remember { mutableStateOf<RecordedRound?>(null) }
    var tabletRightTab by remember { mutableIntStateOf(0) } // 0 = Verlauf, 1 = Live-Chart

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = session?.title ?: "Wer schreibt?",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (session != null) {
                            val dateStr = remember(session.createdAtEpochMillis, session.closedAtEpochMillis) {
                                val fmt = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
                                val start = fmt.format(Date(session.createdAtEpochMillis))
                                if (session.closedAtEpochMillis != null) {
                                    "Gestartet $start · Geschlossen ${fmt.format(Date(session.closedAtEpochMillis))}"
                                } else {
                                    "Gestartet $start · ${session.rounds.size} Runden"
                                }
                            }
                            Text(
                                text = dateStr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (session != null) {
                        IconButton(onClick = { onOpenSessionStats(session) }) {
                            Icon(Icons.Default.BarChart, contentDescription = "Statistik & CSV-Export")
                        }
                    }
                    if (session != null && !session.isClosed) {
                        if (session.rounds.isNotEmpty()) {
                            IconButton(onClick = { showUndoConfirm = true }) {
                                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Letzte Runde rückgängig")
                            }
                        }
                        TextButton(onClick = { showCloseConfirm = true }) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Schließen")
                        }
                    }
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(Icons.Default.Info, contentDescription = "Über die App")
                    }
                }
            )
        },
        floatingActionButton = {
            if (session != null && !session.isClosed && derived != null) {
                ExtendedFloatingActionButton(
                    onClick = { showRoundSheet = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Neue Runde") }
                )
            }
        }
    ) { innerPadding ->
        if (session == null || derived == null || players.size < 4) {
            EmptyTableState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                onStartNewGame = onRequestNewSession
            )
        } else if (isTablet) {
            // Tablet 2-Spalten-Ansicht (links Scoreboard / Tischplan, rechts Verlauf / Live-Chart)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.50f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TableQuickControlsRow(
                        layoutMode = layoutMode,
                        largeMode = largeMode,
                        keepScreenOn = keepScreenOn,
                        onSetLayoutMode = onSetLayoutMode,
                        onToggleLargeMode = onToggleLargeMode,
                        onToggleKeepScreenOn = onToggleKeepScreenOn
                    )

                    if (session.isClosed) {
                        ClosedSessionBanner(
                            onReopen = { onReopenSession(session.id) },
                            onNewSession = onRequestNewSession
                        )
                    } else {
                        DealerAndStatusBanner(
                            dealerName = players[derived.currentDealerSeatIndex].name,
                            derived = derived,
                            players = players,
                            largeMode = largeMode,
                            onChangeDealer = { showDealerDialog = true }
                        )
                    }

                    if (layoutMode == TableLayoutMode.SEATING_TABLE) {
                        SeatingTableView(
                            players = players,
                            scores = derived.scores,
                            dealerSeatIndex = if (session.isClosed) -1 else derived.currentDealerSeatIndex,
                            derived = derived,
                            unit = session.ruleSet.displayUnit,
                            largeMode = largeMode
                        )
                    } else {
                        ScoreboardGrid(
                            players = players,
                            scores = derived.scores,
                            dealerSeatIndex = if (session.isClosed) -1 else derived.currentDealerSeatIndex,
                            unit = session.ruleSet.displayUnit,
                            largeMode = largeMode
                        )
                    }
                }

                // Rechte Spalte: Verlauf oder Live-Chart
                Column(
                    modifier = Modifier
                        .weight(0.50f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = tabletRightTab == 0,
                            onClick = { tabletRightTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2)
                        ) { Text("Verlauf (${session.rounds.size})") }
                        SegmentedButton(
                            selected = tabletRightTab == 1,
                            onClick = { tabletRightTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2)
                        ) { Text("Live-Chart") }
                    }

                    if (tabletRightTab == 0) {
                        if (session.rounds.isEmpty()) {
                            EmptyRoundsCard()
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 84.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(session.rounds.reversed(), key = { it.id }) { round ->
                                    RoundHistoryCard(
                                        round = round,
                                        players = players,
                                        unit = session.ruleSet.displayUnit,
                                        canDelete = !session.isClosed,
                                        onDelete = { roundToDelete = round }
                                    )
                                }
                            }
                        }
                    } else {
                        TabletLiveChartPanel(
                            session = session,
                            players = players,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 84.dp)
                        )
                    }
                }
            }
        } else {
            // Smartphone-Ansicht (vertikal, ebenfalls mit Tischplan- & Großschrift-Option)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    TableQuickControlsRow(
                        layoutMode = layoutMode,
                        largeMode = largeMode,
                        keepScreenOn = keepScreenOn,
                        onSetLayoutMode = onSetLayoutMode,
                        onToggleLargeMode = onToggleLargeMode,
                        onToggleKeepScreenOn = onToggleKeepScreenOn
                    )
                }

                if (session.isClosed) {
                    item {
                        ClosedSessionBanner(
                            onReopen = { onReopenSession(session.id) },
                            onNewSession = onRequestNewSession
                        )
                    }
                } else {
                    item {
                        DealerAndStatusBanner(
                            dealerName = players[derived.currentDealerSeatIndex].name,
                            derived = derived,
                            players = players,
                            largeMode = largeMode,
                            onChangeDealer = { showDealerDialog = true }
                        )
                    }
                }

                item {
                    if (layoutMode == TableLayoutMode.SEATING_TABLE) {
                        SeatingTableView(
                            players = players,
                            scores = derived.scores,
                            dealerSeatIndex = if (session.isClosed) -1 else derived.currentDealerSeatIndex,
                            derived = derived,
                            unit = session.ruleSet.displayUnit,
                            largeMode = largeMode
                        )
                    } else {
                        ScoreboardGrid(
                            players = players,
                            scores = derived.scores,
                            dealerSeatIndex = if (session.isClosed) -1 else derived.currentDealerSeatIndex,
                            unit = session.ruleSet.displayUnit,
                            largeMode = largeMode
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Verlauf (${session.rounds.size} Runden)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (session.rounds.isEmpty()) {
                    item { EmptyRoundsCard() }
                } else {
                    items(session.rounds.reversed(), key = { it.id }) { round ->
                        RoundHistoryCard(
                            round = round,
                            players = players,
                            unit = session.ruleSet.displayUnit,
                            canDelete = !session.isClosed,
                            onDelete = { roundToDelete = round }
                        )
                    }
                }
            }
        }
    }

    if (showRoundSheet && session != null && derived != null && players.size == 4) {
        RoundEntrySheet(
            session = session,
            derivedState = derived,
            players = players,
            onDismiss = { showRoundSheet = false },
            onConfirm = { entry ->
                onRecordRound(entry)
                showRoundSheet = false
            }
        )
    }

    if (showCloseConfirm && session != null) {
        AlertDialog(
            onDismissRequest = { showCloseConfirm = false },
            title = { Text("Spiel schließen?") },
            text = {
                Text("„${session.title}“ wird mit dem heutigen Datum im Archiv gespeichert. Du kannst es dort jederzeit wieder einsehen oder erneut laden.")
            },
            confirmButton = {
                Button(onClick = {
                    showCloseConfirm = false
                    onCloseSession()
                }) {
                    Text("Spiel schließen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseConfirm = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    if (showUndoConfirm) {
        AlertDialog(
            onDismissRequest = { showUndoConfirm = false },
            title = { Text("Letzte Runde rückgängig?") },
            text = { Text("Die letzte eingetragene Runde wird gelöscht und Punktestände, Geber sowie Bock-Zähler werden zurückgesetzt.") },
            confirmButton = {
                Button(onClick = {
                    showUndoConfirm = false
                    onUndoLastRound()
                }) {
                    Text("Rückgängig")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUndoConfirm = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    if (roundToDelete != null) {
        val target = roundToDelete!!
        AlertDialog(
            onDismissRequest = { roundToDelete = null },
            title = { Text("Runde #${target.roundNumber} löschen?") },
            text = {
                val label = target.entry.gameType.displayName + if (target.entry.isTout) " Tout" else ""
                Text("Die Runde ($label) wird entfernt und alle nachfolgenden Runden, Punktestände sowie Geber- und Bock-Zähler werden automatisch neu berechnet.")
            },
            confirmButton = {
                Button(onClick = {
                    onDeleteRound(target.id)
                    roundToDelete = null
                }) {
                    Text("Löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { roundToDelete = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text("Über „Wer schreibt?“") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Schlanker, 100 % offline-fähiger Schafkopf-Schreiber für 4 Spieler — für Smartphone, Tablet (Split-Screen & Tischplan) und Wear OS Smartwatch.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Open Source unter MIT-Lizenz\ngithub.com/sotsoguk/wer-schreibt",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showInfoDialog = false }) {
                    Text("OK")
                }
            }
        )
    }

    if (showDealerDialog && players.size == 4 && derived != null) {
        AlertDialog(
            onDismissRequest = { showDealerDialog = false },
            title = { Text("Aktuellen Geber korrigieren") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Wer gibt in dieser Runde die Karten?", style = MaterialTheme.typography.bodyMedium)
                    players.forEachIndexed { idx, player ->
                        OutlinedButton(
                            onClick = {
                                onSetDealer(idx)
                                showDealerDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${idx + 1}. ${player.name}" + if (idx == derived.currentDealerSeatIndex) " (aktuell)" else ""
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showDealerDialog = false }) {
                    Text("Schließen")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TableQuickControlsRow(
    layoutMode: TableLayoutMode,
    largeMode: Boolean,
    keepScreenOn: Boolean,
    onSetLayoutMode: (TableLayoutMode) -> Unit,
    onToggleLargeMode: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FilterChip(
            selected = layoutMode == TableLayoutMode.SEATING_TABLE,
            onClick = {
                val next = if (layoutMode == TableLayoutMode.SEATING_TABLE) {
                    TableLayoutMode.SPLIT_COLUMNS
                } else {
                    TableLayoutMode.SEATING_TABLE
                }
                onSetLayoutMode(next)
            },
            leadingIcon = {
                Icon(
                    if (layoutMode == TableLayoutMode.SEATING_TABLE) Icons.Default.TableRestaurant else Icons.Default.GridView,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text(if (layoutMode == TableLayoutMode.SEATING_TABLE) "Tischplan" else "Karten-Grid") }
        )
        FilterChip(
            selected = largeMode,
            onClick = { onToggleLargeMode(!largeMode) },
            leadingIcon = { Icon(Icons.Default.TextIncrease, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text("Groß") }
        )
        FilterChip(
            selected = keepScreenOn,
            onClick = { onToggleKeepScreenOn(!keepScreenOn) },
            leadingIcon = { Icon(Icons.Default.LightMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text("Display an") }
        )
    }
}

@Composable
private fun SeatingTableView(
    players: List<Player>,
    scores: List<Int>,
    dealerSeatIndex: Int,
    derived: SessionDerivedState,
    unit: DisplayUnit,
    largeMode: Boolean
) {
    val lineColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
    val feltBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    val feltBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Oben: Sitz 3 (gegenüber von Sitz 1)
        PlayerScoreCard(
            seatNumber = 3,
            name = players[2].name,
            score = scores[2],
            isDealer = dealerSeatIndex == 2,
            unit = unit,
            largeMode = largeMode,
            modifier = Modifier.fillMaxWidth(0.64f)
        )

        // Mitte: Sitz 2 (links) — Filztisch — Sitz 4 (rechts)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayerScoreCard(
                seatNumber = 2,
                name = players[1].name,
                score = scores[1],
                isDealer = dealerSeatIndex == 1,
                unit = unit,
                largeMode = largeMode,
                modifier = Modifier.weight(1f)
            )

            // Zentraler Schafkopf-Filztisch (mit Kreuzbock-Linien falls aktiv)
            Surface(
                modifier = Modifier
                    .weight(0.75f)
                    .height(if (largeMode) 112.dp else 94.dp),
                shape = RoundedCornerShape(18.dp),
                color = feltBg,
                border = BorderStroke(1.5.dp, feltBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (derived.isKreuzbockActive) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            drawLine(
                                color = lineColor,
                                start = Offset(size.width / 2f, 8f),
                                end = Offset(size.width / 2f, size.height - 8f),
                                strokeWidth = 4f,
                                pathEffect = dash
                            )
                            drawLine(
                                color = lineColor,
                                start = Offset(8f, size.height / 2f),
                                end = Offset(size.width - 8f, size.height / 2f),
                                strokeWidth = 4f,
                                pathEffect = dash
                            )
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(6.dp)
                    ) {
                        Text(
                            text = if (derived.isKreuzbockActive) "KREUZBOCK" else "TISCH",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (derived.pendingBockDoublings > 0) {
                            Text(
                                text = "Bock ×${derived.nextBockMultiplier}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else if (derived.isKreuzbockActive) {
                            Text(
                                text = "Spiel ${derived.nextKreuzbockIndex ?: 1} · ×2",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            PlayerScoreCard(
                seatNumber = 4,
                name = players[3].name,
                score = scores[3],
                isDealer = dealerSeatIndex == 3,
                unit = unit,
                largeMode = largeMode,
                modifier = Modifier.weight(1f)
            )
        }

        // Unten: Sitz 1
        PlayerScoreCard(
            seatNumber = 1,
            name = players[0].name,
            score = scores[0],
            isDealer = dealerSeatIndex == 0,
            unit = unit,
            largeMode = largeMode,
            modifier = Modifier.fillMaxWidth(0.64f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TabletLiveChartPanel(
    session: GameSession,
    players: List<Player>,
    modifier: Modifier = Modifier
) {
    val playerNames = players.map { it.name }
    val stats = remember(session, playerNames) {
        SchafkopfStatsCalculator.calculateSessionStats(session, playerNames)
    }
    val unit = session.ruleSet.displayUnit

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (stats.totalRounds == 0) {
            EmptyRoundsCard()
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Live-Punkteverlauf", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    ScoreProgressionChart(
                        progression = stats.scoreProgression,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        playerNames.forEachIndexed { idx, name ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(PlayerChartColors[idx % PlayerChartColors.size])
                                )
                                Text(name, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            stats.mostExpensiveRound?.let { expensive ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Teuerstes Spiel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Runde #${expensive.roundNumber} · ${expensive.label} (${formatAmount(expensive.maxAbsoluteDelta, unit)})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyRoundsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Text(
            text = "Noch keine Runden eingetragen. Tippe unten auf „Neue Runde“, um das erste Spiel zu schreiben.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun EmptyTableState(
    modifier: Modifier = Modifier,
    onStartNewGame: () -> Unit
) {
    Box(modifier = modifier.padding(24.dp), contentAlignment = Alignment.Center) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Style,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "Kein aktives Spiel",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Wähle 4 Spieler in ihrer Sitzreihenfolge aus und starte deine erste Schafkopf-Runde.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Button(onClick = onStartNewGame) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Neues Spiel starten")
                }
            }
        }
    }
}

@Composable
private fun ClosedSessionBanner(
    onReopen: () -> Unit,
    onNewSession: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Dieses Spiel ist abgeschlossen",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onReopen) {
                    Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Wieder öffnen")
                }
                Button(onClick = onNewSession) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Neues Spiel")
                }
            }
        }
    }
}

@Composable
private fun DealerAndStatusBanner(
    dealerName: String,
    derived: SessionDerivedState,
    players: List<Player>,
    largeMode: Boolean,
    onChangeDealer: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (largeMode) 16.dp else 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = Icons.Default.Style,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Column {
                        Text(
                            text = "Es gibt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = dealerName,
                            style = if (largeMode) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (derived.pendingBockDoublings > 0) {
                        val rest = (derived.pendingBockDoublings - 2).coerceAtLeast(0)
                        val label = if (rest > 0) {
                            "Bock ×${derived.nextBockMultiplier} (+$rest)"
                        } else {
                            "Bock ×${derived.nextBockMultiplier}"
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    IconButton(onClick = onChangeDealer) {
                        Icon(
                            Icons.Default.SwapHoriz,
                            contentDescription = "Geber ändern",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        if (derived.isKreuzbockActive) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(
                        text = "Kreuzbock aktiv · Spiel ${derived.nextKreuzbockIndex ?: 1} (noch ${derived.remainingKreuzbockRounds}) · automatisch ×2",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "${players[0].name} & ${players[2].name}  gegen  ${players[1].name} & ${players[3].name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreboardGrid(
    players: List<Player>,
    scores: List<Int>,
    dealerSeatIndex: Int,
    unit: DisplayUnit,
    largeMode: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayerScoreCard(
                seatNumber = 1,
                name = players[0].name,
                score = scores[0],
                isDealer = dealerSeatIndex == 0,
                unit = unit,
                largeMode = largeMode,
                modifier = Modifier.weight(1f)
            )
            PlayerScoreCard(
                seatNumber = 2,
                name = players[1].name,
                score = scores[1],
                isDealer = dealerSeatIndex == 1,
                unit = unit,
                largeMode = largeMode,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayerScoreCard(
                seatNumber = 3,
                name = players[2].name,
                score = scores[2],
                isDealer = dealerSeatIndex == 2,
                unit = unit,
                largeMode = largeMode,
                modifier = Modifier.weight(1f)
            )
            PlayerScoreCard(
                seatNumber = 4,
                name = players[3].name,
                score = scores[3],
                isDealer = dealerSeatIndex == 3,
                unit = unit,
                largeMode = largeMode,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PlayerScoreCard(
    seatNumber: Int,
    name: String,
    score: Int,
    isDealer: Boolean,
    unit: DisplayUnit,
    largeMode: Boolean,
    modifier: Modifier = Modifier
) {
    val dark = LocalAppDarkTheme.current
    val scoreColor = when {
        score > 0 -> if (dark) PositiveGreenDark else PositiveGreen
        score < 0 -> if (dark) NegativeRedDark else NegativeRed
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = modifier,
        border = if (isDealer) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (isDealer) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(if (largeMode) 14.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$seatNumber. $name",
                    style = if (largeMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isDealer) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "GIBT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = formatAmount(score, unit, showPlusSign = true),
                style = if (largeMode) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = scoreColor
            )
        }
    }
}

@Composable
private fun RoundHistoryCard(
    round: RecordedRound,
    players: List<Player>,
    unit: DisplayUnit,
    canDelete: Boolean,
    onDelete: () -> Unit
) {
    val dark = LocalAppDarkTheme.current
    val dealerName = players.getOrNull(round.dealerSeatIndex)?.name ?: "?"

    val titleText = buildString {
        append("#${round.roundNumber} · ")
        if (round.isKreuzbockRound) {
            append("Kreuzbock #${round.kreuzbockRoundNumber ?: ""}")
        } else if (round.entry.gameType == GameType.RAMSCH && round.entry.isRamschDurchmarsch) {
            append("Ramsch (Durchmarsch)")
        } else if (round.entry.isTout) {
            append("${round.entry.gameType.displayName} Tout")
        } else {
            append(round.entry.gameType.displayName)
        }
    }

    val badges = buildList {
        if (round.entry.gameType != GameType.KEIN_SPIEL && round.entry.gameType != GameType.RAMSCH) {
            add(if (round.entry.won) "Gewonnen" else "Verloren")
        }
        if (round.entry.isTout) add("Tout")
        if (round.entry.isSchwarz) add("Schwarz")
        else if (round.entry.isSchneider) add("Schneider")
        if (round.entry.laufende > 0) add("${round.entry.laufende} Lauf.")
        if (round.entry.ramschJungfrauCount > 0) add("${round.entry.ramschJungfrauCount}× Jungfrau")
        if (round.entry.legenCount > 0) add("${round.entry.legenCount}× Legen")
        if (round.entry.spritzenCount > 0) add("${round.entry.spritzenCount}× Spritzen")
        if (round.bockDoublingsUsed > 0) add("Bock ×${1 shl round.bockDoublingsUsed}")
        if (round.totalMultiplier > 1) add("Gesamt ×${round.totalMultiplier}")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Geber: $dealerName",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Runde löschen",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            if (badges.isNotEmpty()) {
                Text(
                    text = badges.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (round.entry.gameType != GameType.KEIN_SPIEL) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    players.forEachIndexed { idx, player ->
                        val delta = round.deltas.getOrElse(idx) { 0 }
                        val color: Color = when {
                            delta > 0 -> if (dark) PositiveGreenDark else PositiveGreen
                            delta < 0 -> if (dark) NegativeRedDark else NegativeRed
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatAmount(delta, unit, showPlusSign = true),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }
}
