package uk.sotsog.werschreibt.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uk.sotsog.werschreibt.data.SchafkopfRepository
import uk.sotsog.werschreibt.domain.AccentTheme
import uk.sotsog.werschreibt.domain.AppDatabaseState
import uk.sotsog.werschreibt.domain.GameLocation
import uk.sotsog.werschreibt.domain.GameSession
import uk.sotsog.werschreibt.domain.Player
import uk.sotsog.werschreibt.domain.RoundEntry
import uk.sotsog.werschreibt.domain.RuleSet
import uk.sotsog.werschreibt.domain.SchafkopfEngine
import uk.sotsog.werschreibt.domain.SessionDerivedState
import uk.sotsog.werschreibt.domain.SharedSessionPackage
import uk.sotsog.werschreibt.domain.TableLayoutMode
import uk.sotsog.werschreibt.domain.ThemeMode

data class AppUiState(
    val db: AppDatabaseState = AppDatabaseState(),
    val activeSession: GameSession? = null,
    val activeDerivedState: SessionDerivedState? = null,
    val activePlayers: List<Player> = emptyList()
) {
    val activePlayerMap: Map<String, Player> get() = db.players.associateBy { it.id }
    val selectablePlayers: List<Player> get() = db.players.filterNot { it.isArchived }
}

class SchafkopfViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SchafkopfRepository.getInstance(application.applicationContext)

    val uiState: StateFlow<AppUiState> = repository.state
        .map { db ->
            val playerMap = db.players.associateBy { it.id }
            val active = db.sessions.firstOrNull { it.id == db.activeSessionId }
                ?: db.sessions.firstOrNull { !it.isClosed }
                ?: db.sessions.firstOrNull()
            val derived = active?.let { SchafkopfEngine.deriveState(it) }
            val orderedPlayers = active?.playerIds?.mapIndexed { idx, id ->
                playerMap[id] ?: Player(id = id, name = "Spieler ${idx + 1}")
            } ?: emptyList()

            AppUiState(
                db = db,
                activeSession = active,
                activeDerivedState = derived,
                activePlayers = orderedPlayers
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppUiState()
        )

    fun addPlayer(name: String, onCreated: ((Player) -> Unit)? = null) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val created = repository.addPlayer(name)
            onCreated?.invoke(created)
        }
    }

    fun renamePlayer(playerId: String, newName: String) {
        viewModelScope.launch { repository.renamePlayer(playerId, newName) }
    }

    fun setPlayerArchived(playerId: String, archived: Boolean) {
        viewModelScope.launch { repository.setPlayerArchived(playerId, archived) }
    }

    fun createSession(
        title: String,
        orderedPlayerIds: List<String>,
        initialDealerSeatIndex: Int,
        ruleSet: RuleSet,
        location: GameLocation? = null
    ) {
        viewModelScope.launch {
            repository.createSession(title, orderedPlayerIds, initialDealerSeatIndex, ruleSet, location)
        }
    }

    fun loadSession(sessionId: String, reopenIfClosed: Boolean = false) {
        viewModelScope.launch {
            repository.setActiveSession(sessionId, reopenIfClosed)
        }
    }

    fun closeActiveSession() {
        val activeId = uiState.value.activeSession?.id ?: return
        viewModelScope.launch { repository.closeSession(activeId) }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch { repository.deleteSession(sessionId) }
    }

    fun recordRound(entry: RoundEntry) {
        viewModelScope.launch { repository.recordRound(entry) }
    }

    fun undoLastRound() {
        viewModelScope.launch { repository.undoLastRound() }
    }

    fun deleteRound(roundId: String) {
        viewModelScope.launch { repository.deleteRound(roundId) }
    }

    fun setCurrentDealer(seatIndex: Int) {
        viewModelScope.launch { repository.setCurrentDealer(seatIndex) }
    }

    fun updateRules(ruleSet: RuleSet, applyToActiveSession: Boolean = true) {
        viewModelScope.launch { repository.updateRules(ruleSet, applyToActiveSession) }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch { repository.updateAppearance(themeMode = themeMode) }
    }

    fun setAccentTheme(accentTheme: AccentTheme) {
        viewModelScope.launch { repository.updateAppearance(accentTheme = accentTheme) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { repository.updateAppearance(keepScreenOn = enabled) }
    }

    fun setLargeTableMode(enabled: Boolean) {
        viewModelScope.launch { repository.updateAppearance(largeTableMode = enabled) }
    }

    fun setTableLayoutMode(mode: TableLayoutMode) {
        viewModelScope.launch { repository.updateAppearance(tableLayoutMode = mode) }
    }

    fun exportBackupJson(): String = repository.exportBackupJson()

    fun parseBackupJson(rawJson: String): Result<AppDatabaseState> = repository.parseBackupJson(rawJson)

    fun restoreBackup(backup: AppDatabaseState) {
        viewModelScope.launch { repository.restoreBackup(backup) }
    }

    fun exportSessionPackageJson(session: GameSession): String =
        repository.exportSessionPackageJson(session)

    fun parseSessionPackageJson(rawJson: String): Result<SharedSessionPackage> =
        repository.parseSessionPackageJson(rawJson)

    fun importSharedSession(pkg: SharedSessionPackage, onImported: ((GameSession) -> Unit)? = null) {
        viewModelScope.launch {
            val imported = repository.importSharedSession(pkg)
            onImported?.invoke(imported)
        }
    }
}
