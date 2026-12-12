package uk.sotsog.werschreibt.wear

import android.content.Context
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import uk.sotsog.werschreibt.domain.AppDatabaseState
import uk.sotsog.werschreibt.domain.SchafkopfEngine
import uk.sotsog.werschreibt.domain.formatAmount

@Serializable
data class WearSyncPayload(
    val hasActiveSession: Boolean = false,
    val sessionTitle: String = "",
    val playerNames: List<String> = emptyList(),
    val formattedScores: List<String> = emptyList(),
    val rawScores: List<Int> = emptyList(),
    val dealerSeatIndex: Int = 0,
    val bockMultiplier: Int = 1,
    val pendingBockDoublings: Int = 0,
    val kreuzbockText: String = "",
    val roundCount: Int = 0,
    val isClosed: Boolean = false,
    val updatedAt: Long = 0L
)

object WearSyncManager {
    const val PATH_STATE = "/werschreibt/state"
    const val PATH_PASS = "/werschreibt/pass"
    const val KEY_PAYLOAD = "payload_json"

    private val json = Json { encodeDefaults = true }

    fun buildPayload(db: AppDatabaseState): WearSyncPayload {
        val session = db.sessions.firstOrNull { it.id == db.activeSessionId }
            ?: db.sessions.firstOrNull { !it.isClosed }
            ?: return WearSyncPayload(hasActiveSession = false, updatedAt = System.currentTimeMillis())

        val playerMap = db.players.associateBy { it.id }
        val names = session.playerIds.mapIndexed { idx, id ->
            playerMap[id]?.name ?: "S${idx + 1}"
        }
        val derived = SchafkopfEngine.deriveState(session)
        val unit = session.ruleSet.displayUnit
        val formatted = derived.scores.map { formatAmount(it, unit, showPlusSign = true) }
        val kreuzbock = if (derived.isKreuzbockActive) {
            "Kreuzbock ${derived.nextKreuzbockIndex ?: 1} (×2)"
        } else {
            ""
        }

        return WearSyncPayload(
            hasActiveSession = true,
            sessionTitle = session.title,
            playerNames = names,
            formattedScores = formatted,
            rawScores = derived.scores,
            dealerSeatIndex = derived.currentDealerSeatIndex,
            bockMultiplier = derived.nextBockMultiplier,
            pendingBockDoublings = derived.pendingBockDoublings,
            kreuzbockText = kreuzbock,
            roundCount = session.rounds.size,
            isClosed = session.isClosed,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun pushState(context: Context, db: AppDatabaseState) {
        runCatching {
            val payload = buildPayload(db)
            val request = PutDataMapRequest.create(PATH_STATE).apply {
                dataMap.putString(KEY_PAYLOAD, json.encodeToString(payload))
                dataMap.putLong("ts", payload.updatedAt)
            }.asPutDataRequest().setUrgent()
            Wearable.getDataClient(context).putDataItem(request).await()
        }
    }
}
