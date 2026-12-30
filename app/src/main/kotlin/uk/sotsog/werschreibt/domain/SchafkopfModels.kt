package uk.sotsog.werschreibt.domain

import kotlinx.serialization.Serializable

@Serializable
enum class DisplayUnit(val label: String) {
    EURO_CENT("Euro / Cent"),
    DM_PFENNIG("DM / Pfennig"),
    POINTS("Punkte")
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Hell"),
    DARK("Dunkel")
}

@Serializable
enum class AccentTheme(val label: String) {
    SALBEI("Salbei (Icon)"),
    WALDGRUEN("Wirtshaus"),
    BAYERNBLAU("Bayernblau"),
    HERZROT("Weinrot"),
    SCHIEFER("Schiefer")
}

@Serializable
enum class TableLayoutMode(val label: String) {
    SPLIT_COLUMNS("2 Spalten"),
    SEATING_TABLE("Tischplan")
}

@Serializable
enum class GameType(
    val displayName: String,
    val shortName: String,
    val isSoloLike: Boolean,
    val supportsLaufende: Boolean,
    val supportsSchneiderSchwarz: Boolean,
    val supportsTout: Boolean = false
) {
    RUFSPIEL("Rufspiel", "Ruf", isSoloLike = false, supportsLaufende = true, supportsSchneiderSchwarz = true),
    FARBSOLO("Farbsolo", "Solo", isSoloLike = true, supportsLaufende = true, supportsSchneiderSchwarz = true, supportsTout = true),
    WENZ("Wenz", "Wenz", isSoloLike = true, supportsLaufende = true, supportsSchneiderSchwarz = true, supportsTout = true),
    GEIER("Geier", "Geier", isSoloLike = true, supportsLaufende = true, supportsSchneiderSchwarz = true, supportsTout = true),
    SIE("Sie", "Sie", isSoloLike = true, supportsLaufende = false, supportsSchneiderSchwarz = false),
    HOCHZEIT("Hochzeit", "Hochz.", isSoloLike = false, supportsLaufende = true, supportsSchneiderSchwarz = true),
    RAMSCH("Ramsch", "Ramsch", isSoloLike = true, supportsLaufende = false, supportsSchneiderSchwarz = false),
    KEIN_SPIEL("Kein Spiel", "Weiter", isSoloLike = false, supportsLaufende = false, supportsSchneiderSchwarz = false);

    companion object {
        val configurableTypes: List<GameType> = listOf(
            RUFSPIEL, FARBSOLO, WENZ, GEIER, SIE, HOCHZEIT, RAMSCH
        )
    }
}

@Serializable
enum class PassBehavior(val label: String) {
    DOUBLE_NEXT("Nächster gibt & verdoppeln (max. 4×)"),
    RAMSCH("Ramsch spielen")
}

@Serializable
data class GameTypeConfig(
    val enabled: Boolean = true,
    val basePrice: Int = 10,
    val minLaufende: Int = 3,
    val maxLaufende: Int = 8,
    val laufendePrice: Int = 10
)

@Serializable
data class RuleSet(
    val displayUnit: DisplayUnit = DisplayUnit.EURO_CENT,
    val schneiderBonus: Int = 10,
    val schwarzBonus: Int = 10,
    val allowLegen: Boolean = true,
    val allowSpritzen: Boolean = true,
    val passBehavior: PassBehavior = PassBehavior.DOUBLE_NEXT,
    val kreuzbockAfterWonSolo: Boolean = true,
    val ramschDurchmarschPrice: Int = 50,
    val gameConfigs: Map<GameType, GameTypeConfig> = defaultGameConfigs()
) {
    fun configFor(type: GameType): GameTypeConfig =
        gameConfigs[type] ?: defaultGameConfigs()[type] ?: GameTypeConfig()

    companion object {
        fun defaultGameConfigs(): Map<GameType, GameTypeConfig> = mapOf(
            GameType.RUFSPIEL to GameTypeConfig(
                enabled = true, basePrice = 10, minLaufende = 3, maxLaufende = 8, laufendePrice = 10
            ),
            GameType.FARBSOLO to GameTypeConfig(
                enabled = true, basePrice = 50, minLaufende = 3, maxLaufende = 8, laufendePrice = 10
            ),
            GameType.WENZ to GameTypeConfig(
                enabled = true, basePrice = 50, minLaufende = 2, maxLaufende = 4, laufendePrice = 10
            ),
            GameType.GEIER to GameTypeConfig(
                enabled = true, basePrice = 50, minLaufende = 2, maxLaufende = 4, laufendePrice = 10
            ),
            GameType.SIE to GameTypeConfig(
                enabled = true, basePrice = 200, minLaufende = 0, maxLaufende = 0, laufendePrice = 0
            ),
            GameType.HOCHZEIT to GameTypeConfig(
                enabled = true, basePrice = 10, minLaufende = 3, maxLaufende = 8, laufendePrice = 10
            ),
            GameType.RAMSCH to GameTypeConfig(
                enabled = true, basePrice = 10, minLaufende = 0, maxLaufende = 0, laufendePrice = 0
            )
        )
    }
}

@Serializable
data class Player(
    val id: String,
    val name: String,
    val isArchived: Boolean = false
)

@Serializable
data class RoundEntry(
    val gameType: GameType,
    val playerSeatIndices: List<Int>,
    val won: Boolean = true,
    val isTout: Boolean = false,
    val isSchneider: Boolean = false,
    val isSchwarz: Boolean = false,
    val laufende: Int = 0,
    val legenCount: Int = 0,
    val spritzenCount: Int = 0,
    val ramschJungfrauCount: Int = 0,
    val isRamschDurchmarsch: Boolean = false
)

@Serializable
data class RecordedRound(
    val id: String,
    val roundNumber: Int,
    val dealerSeatIndex: Int,
    val entry: RoundEntry,
    val isKreuzbockRound: Boolean = false,
    val kreuzbockRoundNumber: Int? = null,
    val bockDoublingsUsed: Int = 0,
    val totalMultiplier: Int = 1,
    val singleShareAmount: Int = 0,
    val deltas: List<Int> = listOf(0, 0, 0, 0),
    val timestampEpochMillis: Long = 0L
)

@Serializable
data class GameLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class GameSession(
    val id: String,
    val title: String,
    val createdAtEpochMillis: Long,
    val closedAtEpochMillis: Long? = null,
    val playerIds: List<String>,
    val initialDealerSeatIndex: Int = 0,
    val ruleSet: RuleSet = RuleSet(),
    val rounds: List<RecordedRound> = emptyList(),
    val location: GameLocation? = null
) {
    val isClosed: Boolean get() = closedAtEpochMillis != null
}

@Serializable
data class SharedSessionPackage(
    val formatVersion: Int = 1,
    val exportedAtEpochMillis: Long = 0L,
    val session: GameSession,
    val players: List<Player>
)

data class SessionDerivedState(
    val scores: List<Int>,
    val currentDealerSeatIndex: Int,
    val pendingBockDoublings: Int,
    val remainingKreuzbockRounds: Int,
    val nextKreuzbockIndex: Int?
) {
    val isKreuzbockActive: Boolean get() = remainingKreuzbockRounds > 0
    val nextBockMultiplier: Int get() = 1 shl minOf(pendingBockDoublings, SchafkopfEngine.MAX_BOCK_DOUBLINGS_PER_ROUND)
}

@Serializable
data class AppDatabaseState(
    val players: List<Player> = emptyList(),
    val sessions: List<GameSession> = emptyList(),
    val activeSessionId: String? = null,
    val defaultRuleSet: RuleSet = RuleSet(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentTheme: AccentTheme = AccentTheme.SALBEI,
    val keepScreenOn: Boolean = false,
    val largeTableMode: Boolean = false,
    val tableLayoutMode: TableLayoutMode = TableLayoutMode.SPLIT_COLUMNS
)

fun formatAmount(amount: Int, unit: DisplayUnit, showPlusSign: Boolean = false): String {
    val sign = when {
        amount < 0 -> "-"
        amount > 0 && showPlusSign -> "+"
        else -> ""
    }
    val absVal = kotlin.math.abs(amount)
    return when (unit) {
        DisplayUnit.EURO_CENT -> {
            val euros = absVal / 100
            val cents = absVal % 100
            "$sign$euros,${cents.toString().padStart(2, '0')} €"
        }
        DisplayUnit.DM_PFENNIG -> {
            val mark = absVal / 100
            val pfennig = absVal % 100
            "$sign$mark,${pfennig.toString().padStart(2, '0')} DM"
        }
        DisplayUnit.POINTS -> "$sign$absVal Pkt"
    }
}
