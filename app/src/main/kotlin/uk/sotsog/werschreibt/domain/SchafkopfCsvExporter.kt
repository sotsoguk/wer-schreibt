package uk.sotsog.werschreibt.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SchafkopfCsvExporter {

    private const val SEP = ";"

    /**
     * Erzeugt eine UTF-8-CSV-Datei (mit BOM für Excel-Kompatibilität auf Deutsch)
     * mit Kopfdaten, Endständen und vollständigem Rundenprotokoll.
     */
    fun exportSessionToCsv(
        session: GameSession,
        playerNames: List<String>
    ): String {
        val dateFmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY)
        val names = List(SchafkopfEngine.PLAYER_COUNT) { idx ->
            playerNames.getOrElse(idx) { "Spieler ${idx + 1}" }
        }
        val derived = SchafkopfEngine.deriveState(session)
        val unit = session.ruleSet.displayUnit

        val sb = StringBuilder()
        // UTF-8 BOM für saubere Umlaute in Excel
        sb.append('\uFEFF')

        // Metadaten
        sb.appendLine("Spiel${SEP}${csvEscape(session.title)}")
        sb.appendLine("Gestartet${SEP}${dateFmt.format(Date(session.createdAtEpochMillis))}")
        sb.appendLine(
            "Geschlossen${SEP}" + (session.closedAtEpochMillis?.let { dateFmt.format(Date(it)) } ?: "Offen")
        )
        sb.appendLine("Einheit${SEP}${unit.label}")
        sb.appendLine()

        // Endstand-Zusammenfassung
        sb.appendLine("Endstand${SEP}${names.joinToString(SEP) { csvEscape(it) }}")
        sb.appendLine(
            "Gesamt${SEP}${derived.scores.joinToString(SEP) { formatCsvNumber(it, unit) }}"
        )
        sb.appendLine()

        // Runden-Tabelle
        val header = listOf(
            "Runde",
            "Zeitpunkt",
            "Geber",
            "Spielart",
            "Spieler",
            "Ergebnis",
            "Kreuzbock",
            "Bock-Faktor",
            "Legen",
            "Spritzen",
            "Gesamt-Faktor",
            "Tout",
            "Schneider",
            "Schwarz",
            "Laufende",
            "Jungfrau",
            "Durchmarsch"
        ) + names.map { csvEscape(it) }
        sb.appendLine(header.joinToString(SEP))

        for (round in session.rounds) {
            val dealer = names.getOrElse(round.dealerSeatIndex) { "?" }
            val actors = round.entry.playerSeatIndices.joinToString(" & ") { idx ->
                names.getOrElse(idx) { "?" }
            }
            val resultText = when {
                round.entry.gameType == GameType.KEIN_SPIEL -> "Weiter"
                round.entry.gameType == GameType.RAMSCH && round.entry.isRamschDurchmarsch -> "Durchmarsch"
                round.entry.gameType == GameType.RAMSCH -> "Verloren"
                round.entry.won -> "Gewonnen"
                else -> "Verloren"
            }
            val row = listOf(
                round.roundNumber.toString(),
                if (round.timestampEpochMillis > 0L) dateFmt.format(Date(round.timestampEpochMillis)) else "",
                csvEscape(dealer),
                csvEscape(
                    when {
                        round.isKreuzbockRound -> "Kreuzbock"
                        round.entry.isTout -> "${round.entry.gameType.displayName} Tout"
                        else -> round.entry.gameType.displayName
                    }
                ),
                csvEscape(actors),
                resultText,
                if (round.isKreuzbockRound) "Ja (#${round.kreuzbockRoundNumber ?: ""})" else "Nein",
                "x${1 shl round.bockDoublingsUsed}",
                round.entry.legenCount.toString(),
                round.entry.spritzenCount.toString(),
                "x${round.totalMultiplier}",
                if (round.entry.isTout) "Ja" else "Nein",
                if (round.entry.isSchneider) "Ja" else "Nein",
                if (round.entry.isSchwarz) "Ja" else "Nein",
                round.entry.laufende.toString(),
                round.entry.ramschJungfrauCount.toString(),
                if (round.entry.isRamschDurchmarsch) "Ja" else "Nein"
            ) + round.deltas.map { formatCsvNumber(it, unit) }

            sb.appendLine(row.joinToString(SEP))
        }

        return sb.toString()
    }

    fun suggestedFileName(session: GameSession): String {
        val safeTitle = session.title
            .lowercase(Locale.GERMANY)
            .replace(Regex("[^a-z0-9äöüß_-]+"), "_")
            .trim('_')
            .ifEmpty { "schafkopf" }
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.GERMANY).format(Date(session.createdAtEpochMillis))
        return "${safeTitle}_${dateStr}.csv"
    }

    private fun formatCsvNumber(amount: Int, unit: DisplayUnit): String = when (unit) {
        DisplayUnit.EURO_CENT, DisplayUnit.DM_PFENNIG -> {
            val sign = if (amount < 0) "-" else ""
            val abs = kotlin.math.abs(amount)
            "$sign${abs / 100},${(abs % 100).toString().padStart(2, '0')}"
        }
        DisplayUnit.POINTS -> amount.toString()
    }

    private fun csvEscape(value: String): String {
        return if (value.contains(SEP) || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
