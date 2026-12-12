package uk.sotsog.werschreibt.wear

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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

object WearStateStore {
    const val PATH_STATE = "/werschreibt/state"
    const val PATH_PASS = "/werschreibt/pass"
    const val KEY_PAYLOAD = "payload_json"

    private const val PREFS = "werschreibt_wear_prefs"
    private const val KEY_LAST_JSON = "last_payload_json"
    private const val KEY_MY_SEAT = "my_seat_index"
    private const val KEY_LAST_VIBRATED_ROUND = "last_vibrated_round"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val _payload = MutableStateFlow(WearSyncPayload())
    val payload: StateFlow<WearSyncPayload> = _payload.asStateFlow()

    fun load(context: Context): WearSyncPayload {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LAST_JSON, null)
        val parsed = if (raw != null) {
            runCatching { json.decodeFromString<WearSyncPayload>(raw) }.getOrDefault(WearSyncPayload())
        } else {
            WearSyncPayload()
        }
        _payload.value = parsed
        return parsed
    }

    fun saveFromJson(context: Context, rawJson: String): WearSyncPayload? {
        val parsed = runCatching { json.decodeFromString<WearSyncPayload>(rawJson) }.getOrNull() ?: return null
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LAST_JSON, json.encodeToString(parsed)).apply()
        _payload.value = parsed

        // Vibrieren, wenn der Nutzer als "Ich" markiert ist und jetzt geben muss!
        val mySeat = getMySeatIndex(context)
        val lastVibratedRound = prefs.getInt(KEY_LAST_VIBRATED_ROUND, -1)
        if (parsed.hasActiveSession && !parsed.isClosed && mySeat >= 0 &&
            parsed.dealerSeatIndex == mySeat && parsed.roundCount != lastVibratedRound
        ) {
            prefs.edit().putInt(KEY_LAST_VIBRATED_ROUND, parsed.roundCount).apply()
            vibrateDealerAlert(context)
        }
        return parsed
    }

    fun getMySeatIndex(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_MY_SEAT, -1)

    fun setMySeatIndex(context: Context, seatIndex: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_MY_SEAT, seatIndex)
            .apply()
    }

    private fun vibrateDealerAlert(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 140, 80, 140), -1))
        }
    }
}
