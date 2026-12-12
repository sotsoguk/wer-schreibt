package uk.sotsog.werschreibt

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import uk.sotsog.werschreibt.domain.AppDatabaseState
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
import uk.sotsog.werschreibt.wear.WearSyncManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    var pendingRestoreBackup by remember { mutableStateOf<AppDatabaseState?>(null) }

    // Bildschirm aktiv lassen (besonders praktisch für Tablets am Spieltisch)
    val keepScreenOn = uiState.db.keepScreenOn
    DisposableEffect(keepScreenOn) {
        val window = (context as? Activity)?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Automatisch aktuellen Spielstand an verbundene Wear-OS-Uhr synchronisieren
    LaunchedEffect(uiState.db) {
        WearSyncManager.pushState(context.applicationContext, uiState.db)
    }

    // CSV-Speichern Launcher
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

    // Backup-Speichern Launcher
    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            CsvExportHelper.writeTextToUri(
                context = context,
                uri = uri,
                content = viewModel.exportBackupJson(),
                successMessage = "Datensicherung gespeichert"
            )
        }
    }

    // Backup-Wiederherstellen Launcher
    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            CsvExportHelper.readTextFromUri(context, uri)
                .mapCatching { raw -> viewModel.parseBackupJson(raw).getOrThrow() }
                .onSuccess { parsed ->
                    pendingRestoreBackup = parsed
                }
                .onFailure {
                    Toast.makeText(
                        context,
                        "Ungültige Backup-Datei: ${it.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()
                }
        }
    }

    val backupFileName = remember {
        "werschreibt_backup_${SimpleDateFormat("yyyy-MM-dd", Locale.GERMANY).format(Date())}.json"
    }

    WerSchreibtTheme(
        themeMode = uiState.db.themeMode,
        accentTheme = uiState.db.accentTheme
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTablet = maxWidth >= 600.dp

            val screenContent: @Composable (Modifier) -> Unit = { contentMod ->
                Box(modifier = contentMod) {
                    when (currentTab) {
                        AppTab.TABLE -> TableScreen(
                            uiState = uiState,
                            isTablet = isTablet,
                            onRecordRound = { viewModel.recordRound(it) },
                            onUndoLastRound = { viewModel.undoLastRound() },
                            onDeleteRound = { viewModel.deleteRound(it) },
                            onCloseSession = { viewModel.closeActiveSession() },
                            onReopenSession = { viewModel.loadSession(it, reopenIfClosed = true) },
                            onSetDealer = { viewModel.setCurrentDealer(it) },
                            onRequestNewSession = { showNewSessionDialog = true },
                            onOpenSessionStats = { statsSessionId = it.id },
                            onToggleKeepScreenOn = { viewModel.setKeepScreenOn(it) },
                            onToggleLargeMode = { viewModel.setLargeTableMode(it) },
                            onSetLayoutMode = { viewModel.setTableLayoutMode(it) }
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
                            onSetAccentTheme = { viewModel.setAccentTheme(it) },
                            onSetKeepScreenOn = { viewModel.setKeepScreenOn(it) },
                            onSetLargeTableMode = { viewModel.setLargeTableMode(it) },
                            onSetTableLayoutMode = { viewModel.setTableLayoutMode(it) },
                            onSaveBackup = { saveBackupLauncher.launch(backupFileName) },
                            onShareBackup = {
                                CsvExportHelper.shareBackupJson(
                                    context = context,
                                    backupJson = viewModel.exportBackupJson(),
                                    fileName = backupFileName
                                )
                            },
                            onRestoreBackup = {
                                openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            }
                        )
                    }
                }
            }

            if (isTablet) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                    screenContent(Modifier.weight(1f).fillMaxSize())
                }
            } else {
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
                    screenContent(
                        Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    )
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

            if (pendingRestoreBackup != null) {
                val backup = pendingRestoreBackup!!
                AlertDialog(
                    onDismissRequest = { pendingRestoreBackup = null },
                    title = { Text("Backup wiederherstellen?") },
                    text = {
                        Text(
                            "Das Backup enthält ${backup.players.size} Spieler und ${backup.sessions.size} Spiele. " +
                                "Aktuelle lokale Daten werden dabei ersetzt."
                        )
                    },
                    confirmButton = {
                        Button(onClick = {
                            viewModel.restoreBackup(backup)
                            pendingRestoreBackup = null
                            Toast.makeText(context, "Backup wiederhergestellt", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("Wiederherstellen")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingRestoreBackup = null }) {
                            Text("Abbrechen")
                        }
                    }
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
}
