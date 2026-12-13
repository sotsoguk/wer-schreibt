package uk.sotsog.werschreibt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SchafkopfEngineTest {

    private fun newSession(ruleSet: RuleSet = RuleSet(), initialDealer: Int = 0): GameSession =
        GameSession(
            id = "session-1",
            title = "Test-Runde",
            createdAtEpochMillis = 1_000L,
            playerIds = listOf("p0", "p1", "p2", "p3"),
            initialDealerSeatIndex = initialDealer,
            ruleSet = ruleSet
        )

    private fun GameSession.play(entry: RoundEntry): GameSession {
        val round = SchafkopfEngine.calculateRound(this, entry, timestampEpochMillis = 2_000L)
        assertEquals("Nullsumme muss immer 0 sein", 0, round.deltas.sum())
        return copy(rounds = rounds + round)
    }

    @Test
    fun rufspiel_standard_schneider_schwarz_and_laufende() {
        var session = newSession()

        // Rufspiel gewonnen, Schneider, 3 Laufende -> 10 + 10 (Schneider) + 30 (3 Laufende) = 50 ct
        session = session.play(
            RoundEntry(
                gameType = GameType.RUFSPIEL,
                playerSeatIndices = listOf(0, 2),
                won = true,
                isSchneider = true,
                laufende = 3
            )
        )
        assertEquals(listOf(50, -50, 50, -50), session.rounds.last().deltas)
        assertEquals(1, SchafkopfEngine.deriveState(session).currentDealerSeatIndex)

        // Rufspiel verloren, Schwarz (impliziert Schneider), 2 Laufende (< Min 3 -> 0), 1x Legen (x2)
        // Base = 10 + 10 + 10 + 0 = 30 -> x2 = 60
        session = session.play(
            RoundEntry(
                gameType = GameType.RUFSPIEL,
                playerSeatIndices = listOf(1, 3),
                won = false,
                isSchwarz = true,
                laufende = 2,
                legenCount = 1
            )
        )
        assertEquals(listOf(60, -60, 60, -60), session.rounds.last().deltas)
        assertEquals(listOf(110, -110, 110, -110), SchafkopfEngine.deriveState(session).scores)
    }

    @Test
    fun wenz_and_geier_laufende_bounds_and_spritzen() {
        var session = newSession()
        // Wenz: Base 50, Min Laufende 2, Max 4; 6 eingetragen -> gedeckelt auf 4 (+40) = 90
        // 1x Legen + 1x Spritzen -> x4 -> 360 pro Gegner, +1080 für Alleinspieler
        session = session.play(
            RoundEntry(
                gameType = GameType.WENZ,
                playerSeatIndices = listOf(2),
                won = true,
                laufende = 6,
                legenCount = 1,
                spritzenCount = 1
            )
        )
        assertEquals(listOf(-360, -360, 1080, -360), session.rounds.last().deltas)
        assertEquals(4, session.rounds.last().entry.laufende)
    }

    @Test
    fun kein_spiel_bock_queue_caps_at_4x_and_carries_over_remaining_doublings() {
        var session = newSession(RuleSet(passBehavior = PassBehavior.DOUBLE_NEXT))

        // 3x Kein Spiel hintereinander -> 3 ausstehende Verdopplungen, Geber rückt 3x weiter (0->1->2->3)
        session = session.play(RoundEntry(GameType.KEIN_SPIEL, emptyList()))
        session = session.play(RoundEntry(GameType.KEIN_SPIEL, emptyList()))
        session = session.play(RoundEntry(GameType.KEIN_SPIEL, emptyList()))

        val beforePlayed = SchafkopfEngine.deriveState(session)
        assertEquals(3, beforePlayed.currentDealerSeatIndex)
        assertEquals(3, beforePlayed.pendingBockDoublings)
        assertEquals(4, beforePlayed.nextBockMultiplier)

        // Nächstes Spiel nutzt maximal 2 Verdopplungen (= 4x): Rufspiel 10 * 4 = 40
        session = session.play(RoundEntry(GameType.RUFSPIEL, listOf(0, 1), won = true))
        assertEquals(2, session.rounds.last().bockDoublingsUsed)
        assertEquals(4, session.rounds.last().totalMultiplier)
        assertEquals(listOf(40, 40, -40, -40), session.rounds.last().deltas)

        // Restliche 1 Verdopplung wird im nächsten Spiel heruntergespielt (= 2x): Rufspiel 10 * 2 = 20
        val afterFirstBock = SchafkopfEngine.deriveState(session)
        assertEquals(1, afterFirstBock.pendingBockDoublings)
        assertEquals(2, afterFirstBock.nextBockMultiplier)

        session = session.play(RoundEntry(GameType.RUFSPIEL, listOf(2, 3), won = true))
        assertEquals(1, session.rounds.last().bockDoublingsUsed)
        assertEquals(2, session.rounds.last().totalMultiplier)
        assertEquals(listOf(-20, -20, 20, 20), session.rounds.last().deltas)

        // Danach wieder normal (0 Verdopplungen)
        val afterAllBocks = SchafkopfEngine.deriveState(session)
        assertEquals(0, afterAllBocks.pendingBockDoublings)
        assertEquals(1, afterAllBocks.nextBockMultiplier)
    }

    @Test
    fun ramsch_normal_jungfrau_and_durchmarsch() {
        var session = newSession()

        // Normaler Ramsch: Verlierer Sitz 1 zahlt je 10 an 3 andere -> -30 / +10
        session = session.play(
            RoundEntry(GameType.RAMSCH, listOf(1), won = false)
        )
        assertEquals(listOf(10, -30, 10, 10), session.rounds.last().deltas)

        // Ramsch mit 1x Jungfrau (x2): Verlierer Sitz 0 zahlt je 20 -> -60 / +20
        session = session.play(
            RoundEntry(GameType.RAMSCH, listOf(0), won = false, ramschJungfrauCount = 1)
        )
        assertEquals(listOf(-60, 20, 20, 20), session.rounds.last().deltas)

        // Ramsch Durchmarsch: Gewinner Sitz 3 erhält je 50 (ramschDurchmarschPrice) -> +150 / -50
        session = session.play(
            RoundEntry(GameType.RAMSCH, listOf(3), won = true, isRamschDurchmarsch = true)
        )
        assertEquals(listOf(-50, -50, -50, 150), session.rounds.last().deltas)
    }

    @Test
    fun kreuzbock_triggers_4_double_cross_team_rounds_only_after_won_farbsolo() {
        var session = newSession(RuleSet(kreuzbockAfterWonSolo = true))

        // Verlorenes Farbsolo -> KEIN Kreuzbock
        session = session.play(RoundEntry(GameType.FARBSOLO, listOf(0), won = false))
        assertFalse(SchafkopfEngine.deriveState(session).isKreuzbockActive)

        // Gewonnenes Farbsolo -> 4 Kreuzbock-Runden!
        session = session.play(RoundEntry(GameType.FARBSOLO, listOf(1), won = true))
        var state = SchafkopfEngine.deriveState(session)
        assertTrue(state.isKreuzbockActive)
        assertEquals(4, state.remainingKreuzbockRounds)
        assertEquals(1, state.nextKreuzbockIndex)

        // 4 Kreuzbock-Runden herunterspielen (automatisch Team 0&2 vs 1&3, automatisch x2 -> 10*2 = 20)
        for (expectedIdx in 1..4) {
            val winnerTeamSeat = if (expectedIdx % 2 == 1) 0 else 1
            session = session.play(RoundEntry(GameType.RUFSPIEL, listOf(winnerTeamSeat), won = true))
            val lastRound = session.rounds.last()
            assertTrue(lastRound.isKreuzbockRound)
            assertEquals(expectedIdx, lastRound.kreuzbockRoundNumber)
            assertEquals(2, lastRound.totalMultiplier)
            if (winnerTeamSeat == 0) {
                assertEquals(listOf(20, -20, 20, -20), lastRound.deltas)
            } else {
                assertEquals(listOf(-20, 20, -20, 20), lastRound.deltas)
            }
        }

        // Nach 4 Kreuzbock-Runden wieder normal
        state = SchafkopfEngine.deriveState(session)
        assertFalse(state.isKreuzbockActive)
        assertEquals(0, state.remainingKreuzbockRounds)
    }

    @Test
    fun delete_round_recalculates_following_rounds_and_bock_state() {
        var session = newSession(RuleSet(passBehavior = PassBehavior.DOUBLE_NEXT))
        // Runde 1: Kein Spiel -> Bock x2 für Runde 2
        session = session.play(RoundEntry(GameType.KEIN_SPIEL, emptyList()))
        val passRoundId = session.rounds.first().id
        // Runde 2: Rufspiel (mit Bock x2 -> +20 / -20)
        session = session.play(RoundEntry(GameType.RUFSPIEL, listOf(0, 1), won = true))
        assertEquals(listOf(20, 20, -20, -20), session.rounds.last().deltas)

        // Runde 1 ("Kein Spiel") versehentlich eingetragen -> löschen!
        val cleaned = SchafkopfEngine.deleteRoundAndRecalculate(session, passRoundId)
        assertEquals(1, cleaned.rounds.size)
        assertEquals(1, cleaned.rounds.first().roundNumber)
        assertEquals(0, cleaned.rounds.first().dealerSeatIndex)
        assertEquals(1, cleaned.rounds.first().totalMultiplier)
        assertEquals(listOf(10, 10, -10, -10), cleaned.rounds.first().deltas)
    }

    @Test
    fun tout_doubles_solo_value_ignores_schneider_schwarz_and_keeps_laufende() {
        var session = newSession(RuleSet(kreuzbockAfterWonSolo = true))

        // Wenz Tout gewonnen mit 3 Laufenden (50 + 30 = 80), Tout -> x2 = 160 pro Gegner (+480 für Alleinspieler)
        // Schneider/Schwarz werden bei Tout ignoriert
        session = session.play(
            RoundEntry(
                gameType = GameType.WENZ,
                playerSeatIndices = listOf(1),
                won = true,
                isTout = true,
                isSchneider = true,
                isSchwarz = true,
                laufende = 3
            )
        )
        val wenzTout = session.rounds.last()
        assertTrue(wenzTout.entry.isTout)
        assertFalse(wenzTout.entry.isSchneider)
        assertFalse(wenzTout.entry.isSchwarz)
        assertEquals(2, wenzTout.totalMultiplier)
        assertEquals(listOf(-160, 480, -160, -160), wenzTout.deltas)
        assertFalse(SchafkopfEngine.deriveState(session).isKreuzbockActive)

        // Farbsolo Tout gewonnen -> x2 (= 100 pro Gegner) UND startet Kreuzbock
        session = session.play(
            RoundEntry(
                gameType = GameType.FARBSOLO,
                playerSeatIndices = listOf(0),
                won = true,
                isTout = true
            )
        )
        assertEquals(listOf(300, -100, -100, -100), session.rounds.last().deltas)
        assertTrue(SchafkopfEngine.deriveState(session).isKreuzbockActive)
    }

    @Test
    fun sie_uses_configurable_price_and_always_wins_for_solo_player() {
        val customConfigs = RuleSet.defaultGameConfigs().toMutableMap().apply {
            put(GameType.SIE, GameTypeConfig(enabled = true, basePrice = 250, minLaufende = 0, maxLaufende = 0, laufendePrice = 0))
        }
        var session = newSession(RuleSet(gameConfigs = customConfigs, kreuzbockAfterWonSolo = true))

        // Sie mit 1x Legen (x2): 250 * 2 = 500 pro Gegner -> +1500 für Sitz 2
        session = session.play(
            RoundEntry(
                gameType = GameType.SIE,
                playerSeatIndices = listOf(2),
                won = false, // wird automatisch auf true korrigiert
                legenCount = 1
            )
        )
        val sieRound = session.rounds.last()
        assertTrue(sieRound.entry.won)
        assertFalse(sieRound.entry.isTout)
        assertEquals(2, sieRound.totalMultiplier)
        assertEquals(listOf(-500, -500, 1500, -500), sieRound.deltas)
        assertFalse(SchafkopfEngine.deriveState(session).isKreuzbockActive)
    }
}
