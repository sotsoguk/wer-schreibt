package uk.sotsog.werschreibt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import uk.sotsog.werschreibt.domain.GameSession
import uk.sotsog.werschreibt.domain.SchafkopfCsvExporter
import uk.sotsog.werschreibt.ui.CsvExportHelper
import uk.sotsog.werschreibt.ui.SchafkopfViewModel
import uk.sotsog.werschreibt.ui.screens.NewSessionDialog
import uk.sotsog.werschreibt.ui.screens.PlayersScreen
import uk.sotsog.werschreibt.ui.screens.RulesScreen
import uk.sotsog.werschreibt.ui.screens.SessionStatsSheet
import uk.sotsog.werschreibt.ui.screens.SessionsScreen
import uk.sotsog.werschreibt.ui.screens.TableScreen
import uk.sotsog.werschreibt.ui.theme.WerSchreibtTheme

private enum class AppTab(val label: String, val icon: ImageVector) {
    TABLE("Spieltisch", Icons.Default.Style),
    SESSIONS("Spiele", Icons.Default.FolderOpen),
    PLAYERS("Spieler", Icons.Default.Groups),
    RULES("Regeln", Icons.Default.Tune)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SchafkopfApp()
        }
    }
}

@Composable
fun SchafkopfApp(viewModel: SchafkopfViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.TABLE) }
    var showNewSessionDialog by rememberSaveable { mutableStateOf(false) }
    var statsSessionId by rememberSaveable { mutableStateOf<String?>(null) }

    var pendingSaveSession by remember { mutableStateOf<GameSession?>(null) }
    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val session = pendingSaveSession
        if (uri != null && session != null) {
            val names = session.playerIds.mapIndexed { idx, id ->
                uiState.activePlayerMap[id]?.name ?: "Spieler ${idx + 1}"
            }
            CsvExportHelper.writeCsvToUri(context, uri, session, names)
        }
        pendingSaveSession = null
    }

    WerSchreibtTheme(
        themeMode = uiState.db.themeMode,
        accentTheme = uiState.db.accentTheme
    ) {
    Scaffold(
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (currentTab) {
                AppTab.TABLE -> TableScreen(
                    uiState = uiState,
                    onRecordRound = { viewModel.recordRound(it) },
                    onUndoLastRound = { viewModel.undoLastRound() },
                    onDeleteRound = { viewModel.deleteRound(it) },
                    onCloseSession = { viewModel.closeActiveSession() },
                    onReopenSession = { viewModel.loadSession(it, reopenIfClosed = true) },
                    onSetDealer = { viewModel.setCurrentDealer(it) },
                    onRequestNewSession = { showNewSessionDialog = true },
                    onOpenSessionStats = { statsSessionId = it.id }
                )
                AppTab.SESSIONS -> SessionsScreen(
                    uiState = uiState,
                    onLoadSession = { id, reopen ->
                        viewModel.loadSession(id, reopenIfClosed = reopen)
                        currentTab = AppTab.TABLE
                    },
                    onDeleteSession = { viewModel.deleteSession(it) },
                    onRequestNewSession = { showNewSessionDialog = true },
                    onOpenSessionStats = { statsSessionId = it.id }
                )
                AppTab.PLAYERS -> PlayersScreen(
                    uiState = uiState,
                    onAddPlayer = { viewModel.addPlayer(it) },
                    onRenamePlayer = { id, name -> viewModel.renamePlayer(id, name) },
                    onSetArchived = { id, archived -> viewModel.setPlayerArchived(id, archived) }
                )
                AppTab.RULES -> RulesScreen(
                    uiState = uiState,
                    onUpdateRules = { viewModel.updateRules(it, applyToActiveSession = true) },
                    onSetThemeMode = { viewModel.setThemeMode(it) },
                    onSetAccentTheme = { viewModel.setAccentTheme(it) }
                )
            }
        }
    }

    val statsSession = remember(statsSessionId, uiState.db.sessions) {
        statsSessionId?.let { id -> uiState.db.sessions.firstOrNull { it.id == id } }
    }
    if (statsSession != null) {
        val playerNames = statsSession.playerIds.mapIndexed { idx, id ->
            uiState.activePlayerMap[id]?.name ?: "Spieler ${idx + 1}"
        }
        SessionStatsSheet(
            session = statsSession,
            playerNames = playerNames,
            onShareCsv = {
                CsvExportHelper.shareSessionCsv(context, statsSession, playerNames)
            },
            onSaveCsv = {
                pendingSaveSession = statsSession
                saveCsvLauncher.launch(SchafkopfCsvExporter.suggestedFileName(statsSession))
            },
            onDismiss = { statsSessionId = null }
        )
    }

    if (showNewSessionDialog) {
        NewSessionDialog(
            availablePlayers = uiState.selectablePlayers,
            defaultRuleSet = uiState.db.defaultRuleSet,
            onQuickAddPlayer = { name, onCreated -> viewModel.addPlayer(name, onCreated) },
            onDismiss = { showNewSessionDialog = false },
            onCreateSession = { title, orderedIds, initialDealer, ruleSet ->
                viewModel.createSession(title, orderedIds, initialDealer, ruleSet)
                showNewSessionDialog = false
                currentTab = AppTab.TABLE
            }
        )
    }
    }
}
