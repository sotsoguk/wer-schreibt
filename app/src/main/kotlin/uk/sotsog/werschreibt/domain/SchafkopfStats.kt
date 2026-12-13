package uk.sotsog.werschreibt.domain

data class GameTypeStat(
    val label: String,
    val count: Int,
    val wins: Int = 0
) {
    val losses: Int get() = (count - wins).coerceAtLeast(0)
}

data class ExpensiveRoundHighlight(
    val roundNumber: Int,
    val label: String,
    val maxAbsoluteDelta: Int,
    val totalMultiplier: Int,
    val winnerNames: List<String>,
    val loserNames: List<String>
)

data class SessionStatistics(
    val totalRounds: Int,
    val playedRounds: Int,
    val passRounds: Int,
    val kreuzbockRounds: Int,
    val bockRounds: Int,
    val highestMultiplier: Int,
    val maxLaufende: Int,
    val gameTypeBreakdown: List<GameTypeStat>,
    val mostExpensiveRound: ExpensiveRoundHighlight?,
    /** Pro Spieler (0..3) eine Liste der kumulierten Stände von Runde 0 (=0) bis Runde N. */
    val scoreProgression: List<List<Int>>
)

data class PlayerStatistics(
    val player: Player,
    val sessionsPlayed: Int,
    val totalRoundsParticipated: Int,
    val roundsWon: Int,
    val roundsLost: Int,
    val totalBalanceEuroCent: Int,
    val totalBalanceDmPfennig: Int,
    val totalBalancePoints: Int,
    val bestSingleWin: Int,
    val worstSingleLoss: Int,
    val soloCallsWon: Int,
    val soloCallsTotal: Int,
    val ramschLosses: Int,
    val ramschDurchmarschWins: Int,
    val gameTypeBreakdown: List<GameTypeStat>
) {
    val decidedRounds: Int get() = roundsWon + roundsLost
    val winRate: Float get() = if (decidedRounds == 0) 0f else roundsWon.toFloat() / decidedRounds.toFloat()
}

object SchafkopfStatsCalculator {

    fun calculateSessionStats(
        session: GameSession,
        playerNames: List<String>
    ): SessionStatistics {
        val counts = linkedMapOf<String, Int>()
        val progression = List(SchafkopfEngine.PLAYER_COUNT) { mutableListOf(0) }
        val running = MutableList(SchafkopfEngine.PLAYER_COUNT) { 0 }

        var playedRounds = 0
        var passRounds = 0
        var kreuzbockRounds = 0
        var bockRounds = 0
        var highestMultiplier = 1
        var maxLaufende = 0
        var bestExpensive: ExpensiveRoundHighlight? = null

        for (round in session.rounds) {
            for (i in 0 until SchafkopfEngine.PLAYER_COUNT) {
                running[i] += round.deltas.getOrElse(i) { 0 }
                progression[i].add(running[i])
            }

            if (round.entry.gameType == GameType.KEIN_SPIEL) {
                passRounds++
                counts["Kein Spiel"] = (counts["Kein Spiel"] ?: 0) + 1
                continue
            }

            playedRounds++
            if (round.isKreuzbockRound) kreuzbockRounds++
            if (round.bockDoublingsUsed > 0) bockRounds++
            if (round.totalMultiplier > highestMultiplier) highestMultiplier = round.totalMultiplier
            if (round.entry.laufende > maxLaufende) maxLaufende = round.entry.laufende

            val categoryLabel = when {
                round.isKreuzbockRound -> "Kreuzbock"
                round.entry.gameType == GameType.RAMSCH && round.entry.isRamschDurchmarsch -> "Ramsch (Durchm.)"
                round.entry.isTout -> "${round.entry.gameType.displayName} Tout"
                else -> round.entry.gameType.displayName
            }
            counts[categoryLabel] = (counts[categoryLabel] ?: 0) + 1

            val maxAbs = round.deltas.maxOfOrNull { kotlin.math.abs(it) } ?: 0
            if (maxAbs > 0 && (bestExpensive == null || maxAbs > bestExpensive.maxAbsoluteDelta)) {
                val winners = round.deltas.mapIndexedNotNull { idx, d ->
                    if (d > 0) playerNames.getOrElse(idx) { "S${idx + 1}" } else null
                }
                val losers = round.deltas.mapIndexedNotNull { idx, d ->
                    if (d < 0) playerNames.getOrElse(idx) { "S${idx + 1}" } else null
                }
                bestExpensive = ExpensiveRoundHighlight(
                    roundNumber = round.roundNumber,
                    label = categoryLabel,
                    maxAbsoluteDelta = maxAbs,
                    totalMultiplier = round.totalMultiplier,
                    winnerNames = winners,
                    loserNames = losers
                )
            }
        }

        val breakdown = counts.entries
            .map { GameTypeStat(label = it.key, count = it.value) }
            .sortedByDescending { it.count }

        return SessionStatistics(
            totalRounds = session.rounds.size,
            playedRounds = playedRounds,
            passRounds = passRounds,
            kreuzbockRounds = kreuzbockRounds,
            bockRounds = bockRounds,
            highestMultiplier = highestMultiplier,
            maxLaufende = maxLaufende,
            gameTypeBreakdown = breakdown,
            mostExpensiveRound = bestExpensive,
            scoreProgression = progression
        )
    }

    fun calculatePlayerStats(
        player: Player,
        allSessions: List<GameSession>
    ): PlayerStatistics {
        var sessionsPlayed = 0
        var totalRounds = 0
        var wins = 0
        var losses = 0
        var balanceEuro = 0
        var balanceDm = 0
        var balancePoints = 0
        var bestWin = 0
        var worstLoss = 0
        var soloTotal = 0
        var soloWon = 0
        var ramschLosses = 0
        var ramschDurchmarschWins = 0

        // Zählt alle Runden nach Spielart, an denen der Spieler als aktiver Spieler / Team beteiligt war (oder alle Runden)
        val typeCounts = linkedMapOf<String, Pair<Int, Int>>() // label -> (count, wins)

        for (session in allSessions) {
            val seatIndex = session.playerIds.indexOf(player.id)
            if (seatIndex < 0) continue
            sessionsPlayed++

            for (round in session.rounds) {
                if (round.entry.gameType == GameType.KEIN_SPIEL) continue
                totalRounds++
                val delta = round.deltas.getOrElse(seatIndex) { 0 }
                when (session.ruleSet.displayUnit) {
                    DisplayUnit.EURO_CENT -> balanceEuro += delta
                    DisplayUnit.DM_PFENNIG -> balanceDm += delta
                    DisplayUnit.POINTS -> balancePoints += delta
                }

                if (delta > 0) {
                    wins++
                    if (delta > bestWin) bestWin = delta
                } else if (delta < 0) {
                    losses++
                    if (delta < worstLoss) worstLoss = delta
                }

                val isActor = seatIndex in round.entry.playerSeatIndices
                if (round.isKreuzbockRound) {
                    val prev = typeCounts["Kreuzbock"] ?: (0 to 0)
                    typeCounts["Kreuzbock"] = (prev.first + 1) to (prev.second + if (delta > 0) 1 else 0)
                } else if (round.entry.gameType == GameType.RAMSCH) {
                    val prev = typeCounts["Ramsch"] ?: (0 to 0)
                    typeCounts["Ramsch"] = (prev.first + 1) to (prev.second + if (delta > 0) 1 else 0)
                    if (isActor) {
                        if (round.entry.isRamschDurchmarsch) ramschDurchmarschWins++
                        else ramschLosses++
                    }
                } else if (isActor) {
                    val label = if (round.entry.isTout) {
                        "${round.entry.gameType.displayName} Tout"
                    } else {
                        round.entry.gameType.displayName
                    }
                    val prev = typeCounts[label] ?: (0 to 0)
                    typeCounts[label] = (prev.first + 1) to (prev.second + if (round.entry.won) 1 else 0)

                    if (round.entry.gameType.isSoloLike) {
                        soloTotal++
                        if (round.entry.won) soloWon++
                    }
                }
            }
        }

        val breakdown = typeCounts.entries
            .map { GameTypeStat(label = it.key, count = it.value.first, wins = it.value.second) }
            .sortedByDescending { it.count }

        return PlayerStatistics(
            player = player,
            sessionsPlayed = sessionsPlayed,
            totalRoundsParticipated = totalRounds,
            roundsWon = wins,
            roundsLost = losses,
            totalBalanceEuroCent = balanceEuro,
            totalBalanceDmPfennig = balanceDm,
            totalBalancePoints = balancePoints,
            bestSingleWin = bestWin,
            worstSingleLoss = worstLoss,
            soloCallsWon = soloWon,
            soloCallsTotal = soloTotal,
            ramschLosses = ramschLosses,
            ramschDurchmarschWins = ramschDurchmarschWins,
            gameTypeBreakdown = breakdown
        )
    }
}
