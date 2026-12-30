package uk.sotsog.werschreibt.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import uk.sotsog.werschreibt.domain.AccentTheme
import uk.sotsog.werschreibt.domain.AppDatabaseState
import uk.sotsog.werschreibt.domain.GameLocation
import uk.sotsog.werschreibt.domain.GameSession
import uk.sotsog.werschreibt.domain.Player
import uk.sotsog.werschreibt.domain.RoundEntry
import uk.sotsog.werschreibt.domain.RuleSet
import uk.sotsog.werschreibt.domain.SchafkopfEngine
import uk.sotsog.werschreibt.domain.SharedSessionPackage
import uk.sotsog.werschreibt.domain.TableLayoutMode
import uk.sotsog.werschreibt.domain.ThemeMode
import java.io.File
import java.util.UUID

class SchafkopfRepository(private val storageFile: File) {

    constructor(context: Context) : this(File(context.filesDir, "schafkopf_state.json"))

    companion object {
        @Volatile
        private var instance: SchafkopfRepository? = null

        fun getInstance(context: Context): SchafkopfRepository =
            instance ?: synchronized(this) {
                instance ?: SchafkopfRepository(context.applicationContext).also { instance = it }
            }
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val mutex = Mutex()
    private val _state = MutableStateFlow(loadFromDiskSync())
    val state: StateFlow<AppDatabaseState> = _state.asStateFlow()

    private fun loadFromDiskSync(): AppDatabaseState {
        if (!storageFile.exists()) return AppDatabaseState()
        return runCatching {
            val content = storageFile.readText(Charsets.UTF_8)
            json.decodeFromString<AppDatabaseState>(content)
        }.getOrElse {
            AppDatabaseState()
        }
    }

    private suspend fun updateState(transform: (AppDatabaseState) -> AppDatabaseState) {
        mutex.withLock {
            val updated = transform(_state.value)
            _state.value = updated
            withContext(Dispatchers.IO) {
                storageFile.parentFile?.mkdirs()
                val tempFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
                tempFile.writeText(json.encodeToString(updated), Charsets.UTF_8)
                if (!tempFile.renameTo(storageFile)) {
                    storageFile.writeText(json.encodeToString(updated), Charsets.UTF_8)
                    tempFile.delete()
                }
            }
        }
    }

    suspend fun addPlayer(name: String): Player {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Spielername darf nicht leer sein." }
        val newPlayer = Player(id = UUID.randomUUID().toString(), name = trimmed)
        updateState { db ->
            db.copy(players = db.players + newPlayer)
        }
        return newPlayer
    }

    suspend fun renamePlayer(playerId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        updateState { db ->
            db.copy(
                players = db.players.map { if (it.id == playerId) it.copy(name = trimmed) else it }
            )
        }
    }

    suspend fun setPlayerArchived(playerId: String, archived: Boolean) {
        updateState { db ->
            db.copy(
                players = db.players.map { if (it.id == playerId) it.copy(isArchived = archived) else it }
            )
        }
    }

    suspend fun createSession(
        title: String,
        orderedPlayerIds: List<String>,
        initialDealerSeatIndex: Int,
        ruleSet: RuleSet,
        location: GameLocation? = null
    ): GameSession {
        require(orderedPlayerIds.size == SchafkopfEngine.PLAYER_COUNT) {
            "Ein Schafkopf-Spiel benötigt genau 4 Spieler."
        }
        val session = GameSession(
            id = UUID.randomUUID().toString(),
            title = title.trim().ifEmpty { "Schafkopf-Runde" },
            createdAtEpochMillis = System.currentTimeMillis(),
            closedAtEpochMillis = null,
            playerIds = orderedPlayerIds,
            initialDealerSeatIndex = initialDealerSeatIndex.coerceIn(0, 3),
            ruleSet = ruleSet,
            rounds = emptyList(),
            location = location
        )
        updateState { db ->
            db.copy(
                sessions = listOf(session) + db.sessions,
                activeSessionId = session.id,
                defaultRuleSet = ruleSet
            )
        }
        return session
    }

    suspend fun setActiveSession(sessionId: String, reopenIfClosed: Boolean = false) {
        updateState { db ->
            val updatedSessions = if (reopenIfClosed) {
                db.sessions.map { s ->
                    if (s.id == sessionId) s.copy(closedAtEpochMillis = null) else s
                }
            } else {
                db.sessions
            }
            db.copy(sessions = updatedSessions, activeSessionId = sessionId)
        }
    }

    suspend fun closeSession(sessionId: String) {
        val now = System.currentTimeMillis()
        updateState { db ->
            db.copy(
                sessions = db.sessions.map { s ->
                    if (s.id == sessionId && s.closedAtEpochMillis == null) {
                        s.copy(closedAtEpochMillis = now)
                    } else {
                        s
                    }
                }
            )
        }
    }

    suspend fun deleteSession(sessionId: String) {
        updateState { db ->
            val remaining = db.sessions.filterNot { it.id == sessionId }
            val nextActive = if (db.activeSessionId == sessionId) {
                remaining.firstOrNull { !it.isClosed }?.id ?: remaining.firstOrNull()?.id
            } else {
                db.activeSessionId
            }
            db.copy(sessions = remaining, activeSessionId = nextActive)
        }
    }

    suspend fun recordRound(entry: RoundEntry) {
        updateState { db ->
            val activeId = db.activeSessionId ?: return@updateState db
            val session = db.sessions.firstOrNull { it.id == activeId } ?: return@updateState db
            if (session.isClosed) return@updateState db

            val recorded = SchafkopfEngine.calculateRound(session, entry)
            val updatedSession = session.copy(rounds = session.rounds + recorded)
            db.copy(
                sessions = db.sessions.map { if (it.id == activeId) updatedSession else it }
            )
        }
    }

    suspend fun undoLastRound() {
        updateState { db ->
            val activeId = db.activeSessionId ?: return@updateState db
            val session = db.sessions.firstOrNull { it.id == activeId } ?: return@updateState db
            if (session.isClosed || session.rounds.isEmpty()) return@updateState db

            val updatedSession = session.copy(rounds = session.rounds.dropLast(1))
            db.copy(
                sessions = db.sessions.map { if (it.id == activeId) updatedSession else it }
            )
        }
    }

    suspend fun deleteRound(roundId: String) {
        updateState { db ->
            val activeId = db.activeSessionId ?: return@updateState db
            val session = db.sessions.firstOrNull { it.id == activeId } ?: return@updateState db
            if (session.isClosed) return@updateState db

            val updatedSession = SchafkopfEngine.deleteRoundAndRecalculate(session, roundId)
            db.copy(
                sessions = db.sessions.map { if (it.id == activeId) updatedSession else it }
            )
        }
    }

    suspend fun setCurrentDealer(targetDealerSeatIndex: Int) {
        updateState { db ->
            val activeId = db.activeSessionId ?: return@updateState db
            val session = db.sessions.firstOrNull { it.id == activeId } ?: return@updateState db
            if (session.isClosed) return@updateState db

            val roundsPlayed = session.rounds.size
            val newInitialDealer = ((targetDealerSeatIndex - roundsPlayed) % 4 + 4) % 4
            val updatedSession = session.copy(initialDealerSeatIndex = newInitialDealer)
            db.copy(
                sessions = db.sessions.map { if (it.id == activeId) updatedSession else it }
            )
        }
    }

    suspend fun updateRules(ruleSet: RuleSet, applyToActiveSession: Boolean) {
        updateState { db ->
            val activeId = db.activeSessionId
            val updatedSessions = if (applyToActiveSession && activeId != null) {
                db.sessions.map { s ->
                    if (s.id == activeId && !s.isClosed) s.copy(ruleSet = ruleSet) else s
                }
            } else {
                db.sessions
            }
            db.copy(defaultRuleSet = ruleSet, sessions = updatedSessions)
        }
    }

    suspend fun updateAppearance(
        themeMode: ThemeMode? = null,
        accentTheme: AccentTheme? = null,
        keepScreenOn: Boolean? = null,
        largeTableMode: Boolean? = null,
        tableLayoutMode: TableLayoutMode? = null
    ) {
        updateState { db ->
            db.copy(
                themeMode = themeMode ?: db.themeMode,
                accentTheme = accentTheme ?: db.accentTheme,
                keepScreenOn = keepScreenOn ?: db.keepScreenOn,
                largeTableMode = largeTableMode ?: db.largeTableMode,
                tableLayoutMode = tableLayoutMode ?: db.tableLayoutMode
            )
        }
    }

    fun exportBackupJson(): String = json.encodeToString(_state.value)

    fun parseBackupJson(rawJson: String): Result<AppDatabaseState> = runCatching {
        json.decodeFromString<AppDatabaseState>(rawJson)
    }

    suspend fun restoreBackup(backup: AppDatabaseState) {
        updateState { backup }
    }

    fun exportSessionPackageJson(session: GameSession): String {
        val playerMap = _state.value.players.associateBy { it.id }
        val participatingPlayers = session.playerIds.mapIndexed { idx, id ->
            playerMap[id] ?: Player(id = id, name = "Spieler ${idx + 1}")
        }
        val pkg = SharedSessionPackage(
            formatVersion = 1,
            exportedAtEpochMillis = System.currentTimeMillis(),
            session = session,
            players = participatingPlayers
        )
        return json.encodeToString(pkg)
    }

    fun parseSessionPackageJson(rawJson: String): Result<SharedSessionPackage> = runCatching {
        val pkg = json.decodeFromString<SharedSessionPackage>(rawJson)
        require(pkg.session.playerIds.size == SchafkopfEngine.PLAYER_COUNT) {
            "Ungültige Spiel-Datei: Es müssen genau 4 Spieler enthalten sein."
        }
        pkg
    }

    /**
     * Importiert ein einzelnes geteiltes Spiel von Freunden.
     * Bestehende Spieler werden anhand ID oder Name (Groß-/Kleinschreibung ignoriert) zugeordnet;
     * unbekannte Spieler werden automatisch angelegt. Bestehende Spiele bleiben erhalten.
     */
    suspend fun importSharedSession(pkg: SharedSessionPackage): GameSession {
        var importedSession: GameSession = pkg.session
        updateState { db ->
            val updatedPlayers = db.players.toMutableList()
            val pkgPlayerById = pkg.players.associateBy { it.id }

            val mappedPlayerIds = pkg.session.playerIds.mapIndexed { idx, srcId ->
                val srcPlayer = pkgPlayerById[srcId] ?: Player(id = srcId, name = "Spieler ${idx + 1}")
                val existing = updatedPlayers.firstOrNull { it.id == srcPlayer.id }
                    ?: updatedPlayers.firstOrNull { it.name.equals(srcPlayer.name.trim(), ignoreCase = true) }

                if (existing != null) {
                    existing.id
                } else {
                    val created = Player(
                        id = UUID.randomUUID().toString(),
                        name = srcPlayer.name.trim().ifEmpty { "Spieler ${idx + 1}" }
                    )
                    updatedPlayers.add(created)
                    created.id
                }
            }

            val idAlreadyExists = db.sessions.any { it.id == pkg.session.id }
            val finalId = if (idAlreadyExists) UUID.randomUUID().toString() else pkg.session.id
            val finalSession = pkg.session.copy(
                id = finalId,
                playerIds = mappedPlayerIds,
                closedAtEpochMillis = pkg.session.closedAtEpochMillis ?: System.currentTimeMillis()
            )
            importedSession = finalSession

            val mergedSessions = (listOf(finalSession) + db.sessions)
                .sortedByDescending { it.createdAtEpochMillis }

            db.copy(
                players = updatedPlayers,
                sessions = mergedSessions
            )
        }
        return importedSession
    }
}
