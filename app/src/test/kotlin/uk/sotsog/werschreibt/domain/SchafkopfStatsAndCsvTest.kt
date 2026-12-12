package uk.sotsog.werschreibt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SchafkopfStatsAndCsvTest {

    @Test
    fun session_and_player_stats_compute_correctly() {
        val players = listOf(
            Player("p0", "Anna"),
            Player("p1", "Beppo"),
            Player("p2", "Clara"),
            Player("p3", "Dieter")
        )
        var session = GameSession(
            id = "s1",
            title = "Freitagsrunde",
            createdAtEpochMillis = 1_700_000_000_000L,
            playerIds = players.map { it.id },
            ruleSet = RuleSet(kreuzbockAfterWonSolo = true)
        )

        // Runde 1: Rufspiel Anna & Clara gewonnen (+10 / -10)
        session = session.copy(
            rounds = session.rounds + SchafkopfEngine.calculateRound(
                session,
                RoundEntry(GameType.RUFSPIEL, listOf(0, 2), won = true),
                timestampEpochMillis = 1_700_000_060_000L
            )
        )
        // Runde 2: Farbsolo Beppo gewonnen (+150 / -50) -> teuerstes Spiel & startet Kreuzbock
        session = session.copy(
            rounds = session.rounds + SchafkopfEngine.calculateRound(
                session,
                RoundEntry(GameType.FARBSOLO, listOf(1), won = true),
                timestampEpochMillis = 1_700_000_120_000L
            )
        )
        // Runde 3: Kreuzbock (Anna & Clara gewinnen +20 / -20)
        session = session.copy(
            rounds = session.rounds + SchafkopfEngine.calculateRound(
                session,
                RoundEntry(GameType.RUFSPIEL, listOf(0), won = true),
                timestampEpochMillis = 1_700_000_180_000L
            )
        )

        val sessionStats = SchafkopfStatsCalculator.calculateSessionStats(session, players.map { it.name })
        assertEquals(3, sessionStats.totalRounds)
        assertEquals(3, sessionStats.playedRounds)
        assertEquals(1, sessionStats.kreuzbockRounds)
        assertNotNull(sessionStats.mostExpensiveRound)
        assertEquals(2, sessionStats.mostExpensiveRound!!.roundNumber)
        assertEquals(150, sessionStats.mostExpensiveRound!!.maxAbsoluteDelta)
        assertEquals(listOf(0, 10, -40, -20), sessionStats.scoreProgression[0])
        assertEquals(listOf(0, -10, 140, 120), sessionStats.scoreProgression[1])

        val beppoStats = SchafkopfStatsCalculator.calculatePlayerStats(players[1], listOf(session))
        assertEquals(1, beppoStats.sessionsPlayed)
        assertEquals(3, beppoStats.totalRoundsParticipated)
        assertEquals(1, beppoStats.roundsWon)
        assertEquals(2, beppoStats.roundsLost)
        assertEquals(120, beppoStats.totalBalanceEuroCent)
        assertEquals(150, beppoStats.bestSingleWin)
        assertEquals(1, beppoStats.soloCallsTotal)
        assertEquals(1, beppoStats.soloCallsWon)

        val csv = SchafkopfCsvExporter.exportSessionToCsv(session, players.map { it.name })
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("Freitagsrunde"))
        assertTrue(csv.contains("Farbsolo"))
        assertTrue(csv.contains("Kreuzbock"))
        assertTrue(csv.contains("1,50"))
        assertEquals("+0,50 DM", formatAmount(50, DisplayUnit.DM_PFENNIG, showPlusSign = true))
        assertEquals("-1,20 DM", formatAmount(-120, DisplayUnit.DM_PFENNIG))
    }
}
