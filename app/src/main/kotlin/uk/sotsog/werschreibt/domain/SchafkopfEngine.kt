package uk.sotsog.werschreibt.domain

import java.util.UUID

object SchafkopfEngine {
    const val PLAYER_COUNT = 4
    const val MAX_BOCK_DOUBLINGS_PER_ROUND = 2 // max. 4-fach (2^2) pro Runde
    const val KREUZBOCK_ROUNDS_PER_SOLO = 4

    val KREUZBOCK_TEAM_A = listOf(0, 2)
    val KREUZBOCK_TEAM_B = listOf(1, 3)

    /**
     * Berechnet den aktuellen abgeleiteten Spielzustand deterministisch aus allen Runden.
     */
    fun deriveState(session: GameSession): SessionDerivedState {
        val scores = MutableList(PLAYER_COUNT) { 0 }
        var dealer = session.initialDealerSeatIndex.floorMod(PLAYER_COUNT)
        var pendingBockDoublings = 0
        var remainingKreuzbock = 0
        var kreuzbockTotalInBlock = 0

        for (round in session.rounds) {
            for (i in 0 until PLAYER_COUNT) {
                scores[i] += round.deltas.getOrElse(i) { 0 }
            }
            dealer = (dealer + 1) % PLAYER_COUNT

            if (round.entry.gameType == GameType.KEIN_SPIEL) {
                if (session.ruleSet.passBehavior == PassBehavior.DOUBLE_NEXT) {
                    pendingBockDoublings += 1
                }
            } else {
                pendingBockDoublings = (pendingBockDoublings - round.bockDoublingsUsed).coerceAtLeast(0)

                if (round.isKreuzbockRound && remainingKreuzbock > 0) {
                    remainingKreuzbock -= 1
                    if (remainingKreuzbock == 0) {
                        kreuzbockTotalInBlock = 0
                    }
                }

                if (session.ruleSet.kreuzbockAfterWonSolo &&
                    round.entry.gameType == GameType.FARBSOLO &&
                    round.entry.won
                ) {
                    remainingKreuzbock += KREUZBOCK_ROUNDS_PER_SOLO
                    kreuzbockTotalInBlock += KREUZBOCK_ROUNDS_PER_SOLO
                }
            }
        }

        val nextKreuzbockIndex = if (remainingKreuzbock > 0) {
            val played = (kreuzbockTotalInBlock - remainingKreuzbock).coerceAtLeast(0)
            played + 1
        } else {
            null
        }

        return SessionDerivedState(
            scores = scores,
            currentDealerSeatIndex = dealer,
            pendingBockDoublings = pendingBockDoublings,
            remainingKreuzbockRounds = remainingKreuzbock,
            nextKreuzbockIndex = nextKreuzbockIndex
        )
    }

    /**
     * Berechnet eine neue Runde anhand des aktuellen Session-Zustands (ohne sie bereits anzuhängen).
     * Ideal für Live-Vorschau im Eingabe-Dialog sowie zum Speichern.
     */
    fun calculateRound(
        session: GameSession,
        entry: RoundEntry,
        timestampEpochMillis: Long = System.currentTimeMillis(),
        roundId: String = UUID.randomUUID().toString()
    ): RecordedRound {
        val state = deriveState(session)
        val rules = session.ruleSet
        val roundNumber = session.rounds.size + 1

        if (entry.gameType == GameType.KEIN_SPIEL) {
            return RecordedRound(
                id = roundId,
                roundNumber = roundNumber,
                dealerSeatIndex = state.currentDealerSeatIndex,
                entry = entry.copy(playerSeatIndices = emptyList(), isTout = false),
                isKreuzbockRound = false,
                kreuzbockRoundNumber = null,
                bockDoublingsUsed = 0,
                totalMultiplier = 1,
                singleShareAmount = 0,
                deltas = listOf(0, 0, 0, 0),
                timestampEpochMillis = timestampEpochMillis
            )
        }

        val isKreuzbock = state.isKreuzbockActive
        val bockDoublingsUsed = minOf(state.pendingBockDoublings, MAX_BOCK_DOUBLINGS_PER_ROUND)
        val effectiveLegen = if (rules.allowLegen) entry.legenCount.coerceAtLeast(0) else 0
        val effectiveSpritzen = if (rules.allowSpritzen) entry.spritzenCount.coerceAtLeast(0) else 0
        val kreuzbockDoubling = if (isKreuzbock) 1 else 0

        if (entry.gameType == GameType.RAMSCH && !isKreuzbock) {
            val actor = entry.playerSeatIndices.firstOrNull()
                ?: throw IllegalArgumentException("Bei Ramsch muss ein Spieler ausgewählt werden.")
            require(actor in 0 until PLAYER_COUNT) { "Ungültiger Sitzplatz: $actor" }

            val base = if (entry.isRamschDurchmarsch) {
                rules.ramschDurchmarschPrice
            } else {
                rules.configFor(GameType.RAMSCH).basePrice
            }
            val jungfrauDoublings = if (entry.isRamschDurchmarsch) 0 else entry.ramschJungfrauCount.coerceIn(0, 2)
            val totalDoublings = bockDoublingsUsed + effectiveLegen + effectiveSpritzen + jungfrauDoublings
            val multiplier = 1 shl totalDoublings.coerceAtMost(20)
            val share = base * multiplier

            val deltas = MutableList(PLAYER_COUNT) { seat ->
                if (entry.isRamschDurchmarsch) {
                    if (seat == actor) 3 * share else -share
                } else {
                    if (seat == actor) -3 * share else share
                }
            }

            return RecordedRound(
                id = roundId,
                roundNumber = roundNumber,
                dealerSeatIndex = state.currentDealerSeatIndex,
                entry = entry.copy(
                    playerSeatIndices = listOf(actor),
                    won = entry.isRamschDurchmarsch,
                    isTout = false,
                    isSchneider = false,
                    isSchwarz = false,
                    laufende = 0,
                    legenCount = effectiveLegen,
                    spritzenCount = effectiveSpritzen,
                    ramschJungfrauCount = jungfrauDoublings
                ),
                isKreuzbockRound = false,
                kreuzbockRoundNumber = null,
                bockDoublingsUsed = bockDoublingsUsed,
                totalMultiplier = multiplier,
                singleShareAmount = share,
                deltas = deltas,
                timestampEpochMillis = timestampEpochMillis
            )
        }

        // Reguläres Spiel oder Kreuzbock-Spiel
        val effectiveGameType = if (isKreuzbock) GameType.RUFSPIEL else entry.gameType
        val config = rules.configFor(effectiveGameType)
        val effectiveTout = !isKreuzbock && effectiveGameType.supportsTout && entry.isTout
        val effectiveWon = if (effectiveGameType == GameType.SIE && !isKreuzbock) true else entry.won

        // Bei Tout entfallen Schneider & Schwarz (alle Stiche sind Pflicht)
        val effectiveSchneider = if (effectiveTout || !effectiveGameType.supportsSchneiderSchwarz) {
            false
        } else {
            entry.isSchneider || entry.isSchwarz
        }
        val effectiveSchwarz = if (effectiveTout || !effectiveGameType.supportsSchneiderSchwarz) {
            false
        } else {
            entry.isSchwarz
        }
        val schneiderPart = if (effectiveSchneider) rules.schneiderBonus else 0
        val schwarzPart = if (effectiveSchwarz) rules.schwarzBonus else 0

        val effectiveLaufende = if (effectiveGameType.supportsLaufende && entry.laufende >= config.minLaufende && config.maxLaufende > 0) {
            entry.laufende.coerceAtMost(config.maxLaufende)
        } else {
            0
        }
        val laufendePart = effectiveLaufende * config.laufendePrice

        val baseValue = config.basePrice + schneiderPart + schwarzPart + laufendePart
        val toutDoubling = if (effectiveTout) 1 else 0
        val totalDoublings = bockDoublingsUsed + kreuzbockDoubling + toutDoubling + effectiveLegen + effectiveSpritzen
        val multiplier = 1 shl totalDoublings.coerceAtMost(20)
        val share = baseValue * multiplier

        val actors = if (isKreuzbock) {
            // Über Kreuz sitzende Spieler spielen automatisch zusammen: (0,2) vs (1,3)
            val chosenSeat = entry.playerSeatIndices.firstOrNull() ?: 0
            if (chosenSeat in KREUZBOCK_TEAM_A) KREUZBOCK_TEAM_A else KREUZBOCK_TEAM_B
        } else {
            entry.playerSeatIndices.distinct()
        }

        val deltas = if (effectiveGameType.isSoloLike && !isKreuzbock) {
            require(actors.size == 1 && actors[0] in 0 until PLAYER_COUNT) {
                "Einzelspiel benötigt genau 1 Alleinspieler."
            }
            val soloSeat = actors[0]
            List(PLAYER_COUNT) { seat ->
                if (effectiveWon) {
                    if (seat == soloSeat) 3 * share else -share
                } else {
                    if (seat == soloSeat) -3 * share else share
                }
            }
        } else {
            require(actors.size == 2 && actors.all { it in 0 until PLAYER_COUNT }) {
                "Partner-Spiel benötigt genau 2 verschiedene Spieler."
            }
            val teamSet = actors.toSet()
            List(PLAYER_COUNT) { seat ->
                val isActor = seat in teamSet
                if (effectiveWon) {
                    if (isActor) share else -share
                } else {
                    if (isActor) -share else share
                }
            }
        }

        return RecordedRound(
            id = roundId,
            roundNumber = roundNumber,
            dealerSeatIndex = state.currentDealerSeatIndex,
            entry = entry.copy(
                gameType = effectiveGameType,
                playerSeatIndices = actors,
                won = effectiveWon,
                isTout = effectiveTout,
                isSchneider = effectiveSchneider,
                isSchwarz = effectiveSchwarz,
                laufende = effectiveLaufende,
                legenCount = effectiveLegen,
                spritzenCount = effectiveSpritzen,
                ramschJungfrauCount = 0,
                isRamschDurchmarsch = false
            ),
            isKreuzbockRound = isKreuzbock,
            kreuzbockRoundNumber = if (isKreuzbock) state.nextKreuzbockIndex else null,
            bockDoublingsUsed = bockDoublingsUsed,
            totalMultiplier = multiplier,
            singleShareAmount = share,
            deltas = deltas,
            timestampEpochMillis = timestampEpochMillis
        )
    }

    /**
     * Entfernt eine einzelne Runde anhand ihrer ID und berechnet alle verbleibenden Runden
     * (inkl. Rundennummer, Geber, Bock-Warteschlange und Kreuzbock-Zähler) konsistent neu.
     */
    fun deleteRoundAndRecalculate(session: GameSession, roundId: String): GameSession {
        val remaining = session.rounds.filterNot { it.id == roundId }
        if (remaining.size == session.rounds.size) return session

        var rebuilt = session.copy(rounds = emptyList())
        for (oldRound in remaining) {
            val recalculated = calculateRound(
                session = rebuilt,
                entry = oldRound.entry,
                timestampEpochMillis = oldRound.timestampEpochMillis,
                roundId = oldRound.id
            )
            rebuilt = rebuilt.copy(rounds = rebuilt.rounds + recalculated)
        }
        return rebuilt
    }

    private fun Int.floorMod(mod: Int): Int = ((this % mod) + mod) % mod
}
