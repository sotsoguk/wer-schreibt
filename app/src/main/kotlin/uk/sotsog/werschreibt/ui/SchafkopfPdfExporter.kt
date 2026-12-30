package uk.sotsog.werschreibt.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import uk.sotsog.werschreibt.domain.DisplayUnit
import uk.sotsog.werschreibt.domain.GameSession
import uk.sotsog.werschreibt.domain.GameType
import uk.sotsog.werschreibt.domain.RecordedRound
import uk.sotsog.werschreibt.domain.SchafkopfEngine
import uk.sotsog.werschreibt.domain.formatAmount
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

/**
 * Erzeugt ein DIN-A4-PDF eines Schafkopf-Spiels im Stil eines handgeschriebenen
 * Wirtshaus-Zettels auf Karopapier — inklusive handgezeichneter Klammer links neben
 * der laufenden Spielnummer für zusammengehörige Kreuzbock-Runden.
 */
object SchafkopfPdfExporter {

    private const val PAGE_WIDTH = 595   // DIN A4 in PostScript-Punkten (72 dpi)
    private const val PAGE_HEIGHT = 842
    private const val GRID_STEP = 14.17f // ~5 mm Karopapier

    private const val MARGIN_LEFT = 54f
    private const val MARGIN_RIGHT = 562f
    private const val COL_NR_X = 56f
    private const val COL_NOTE_X = 84f
    private const val COL_PLAYERS_START_X = 196f
    private const val ROW_HEIGHT = 21f

    fun suggestedPdfFileName(session: GameSession): String {
        val safeTitle = session.title
            .lowercase(Locale.GERMANY)
            .replace(Regex("[^a-z0-9äöüß_-]+"), "_")
            .trim('_')
            .ifEmpty { "schafkopf" }
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.GERMANY).format(Date(session.createdAtEpochMillis))
        return "${safeTitle}_zettel_${dateStr}.pdf"
    }

    fun exportToCacheFile(
        context: Context,
        session: GameSession,
        playerNames: List<String>
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, suggestedPdfFileName(session))
        file.outputStream().use { out ->
            writePdfToStream(session, playerNames, out)
        }
        return file
    }

    fun writePdfToUri(
        context: Context,
        uri: Uri,
        session: GameSession,
        playerNames: List<String>
    ) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                writePdfToStream(session, playerNames, out)
            } ?: throw IllegalStateException("Ausgabestream konnte nicht geöffnet werden.")
            Toast.makeText(context, "PDF-Zettel erfolgreich gespeichert", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "PDF-Speichern fehlgeschlagen: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun writePdfToStream(
        session: GameSession,
        playerNames: List<String>,
        outputStream: OutputStream
    ) {
        val names = List(SchafkopfEngine.PLAYER_COUNT) { idx ->
            playerNames.getOrElse(idx) { "Spieler ${idx + 1}" }
        }
        val unit = session.ruleSet.displayUnit
        val dateFmt = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)

        // Kumulierte Stände pro Runde vorab berechnen
        val running = MutableList(SchafkopfEngine.PLAYER_COUNT) { 0 }
        val rows = session.rounds.map { round ->
            for (i in 0 until SchafkopfEngine.PLAYER_COUNT) {
                running[i] += round.deltas.getOrElse(i) { 0 }
            }
            RowData(
                round = round,
                cumulativeScores = running.toList(),
                note = buildRoundNote(round)
            )
        }

        // Schriften & Pinsel im Kugelschreiber-Stil
        val handwritingTypeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        val handwritingBoldTypeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)

        val paperBgPaint = Paint().apply {
            color = Color.rgb(252, 249, 240) // Warmes Schreibblock-Papier
            style = Paint.Style.FILL
        }
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(214, 226, 237)
            strokeWidth = 0.55f
        }
        val marginLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(232, 184, 184)
            strokeWidth = 0.9f
        }
        val inkLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 52, 92) // Dunkelblaue Kugelschreiber-Tinte
            strokeWidth = 1.15f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val inkFaintLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, 24, 52, 92)
            strokeWidth = 0.6f
            style = Paint.Style.STROKE
        }
        val bracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(34, 88, 62) // Dunkelgrüne Tinte für Kreuzbock-Klammer
            strokeWidth = 1.6f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val bracketLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(34, 88, 62)
            typeface = handwritingBoldTypeface
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 44, 82)
            typeface = handwritingBoldTypeface
            textSize = 20f
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(62, 82, 108)
            typeface = handwritingTypeface
            textSize = 10.5f
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 44, 82)
            typeface = handwritingBoldTypeface
            textSize = 11.5f
        }
        val rowTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 52, 92)
            typeface = handwritingTypeface
            textSize = 10.5f
        }
        val rowNegPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(156, 38, 42) // Kugelschreiber-Rot für Minus
            typeface = handwritingTypeface
            textSize = 10.5f
        }
        val rowPosPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 52, 92)
            typeface = handwritingTypeface
            textSize = 10.5f
        }
        val totalPosPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 92, 54)
            typeface = handwritingBoldTypeface
            textSize = 12f
        }
        val totalNegPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(156, 38, 42)
            typeface = handwritingBoldTypeface
            textSize = 12f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 114, 130)
            typeface = handwritingTypeface
            textSize = 9f
        }

        val playerColWidth = (MARGIN_RIGHT - COL_PLAYERS_START_X) / SchafkopfEngine.PLAYER_COUNT

        // Seitenaufteilung berechnen
        val firstPageStartY = 148f
        val nextPageStartY = 82f
        val bottomLimitY = PAGE_HEIGHT - 86f
        val rowsPerFirstPage = ((bottomLimitY - firstPageStartY) / ROW_HEIGHT).toInt().coerceAtLeast(1)
        val rowsPerNextPage = ((bottomLimitY - nextPageStartY) / ROW_HEIGHT).toInt().coerceAtLeast(1)

        val pagesData = mutableListOf<List<RowData>>()
        if (rows.isEmpty()) {
            pagesData.add(emptyList())
        } else {
            var idx = 0
            while (idx < rows.size) {
                val cap = if (pagesData.isEmpty()) rowsPerFirstPage else rowsPerNextPage
                val end = (idx + cap).coerceAtMost(rows.size)
                pagesData.add(rows.subList(idx, end))
                idx = end
            }
        }

        val pdf = PdfDocument()
        try {
            pagesData.forEachIndexed { pageIndex, pageRows ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas

                // 1. Karopapier-Hintergrund
                drawGraphPaper(canvas, paperBgPaint, gridPaint, marginLinePaint)

                // 2. Kopfzeile
                var cursorY: Float
                if (pageIndex == 0) {
                    canvas.drawText(session.title, MARGIN_LEFT, 54f, titlePaint)
                    drawHandLine(canvas, MARGIN_LEFT, 60f, MARGIN_RIGHT, 60f, inkLinePaint, seed = 1)

                    val dateText = buildString {
                        append("Datum: ${dateFmt.format(Date(session.createdAtEpochMillis))}")
                        if (session.closedAtEpochMillis != null) {
                            val endStr = dateFmt.format(Date(session.closedAtEpochMillis))
                            if (endStr != dateFmt.format(Date(session.createdAtEpochMillis))) {
                                append(" – $endStr")
                            }
                        }
                        append("   ·   ${session.rounds.size} Runden")
                    }
                    canvas.drawText(dateText, MARGIN_LEFT, 78f, metaPaint)

                    val locationLine = session.location?.let { "Ort: ${it.name}" }
                    if (locationLine != null) {
                        canvas.drawText(trimToWidth(locationLine, metaPaint, MARGIN_RIGHT - MARGIN_LEFT), MARGIN_LEFT, 94f, metaPaint)
                    }

                    val rufPrice = formatAmount(session.ruleSet.configFor(GameType.RUFSPIEL).basePrice, unit)
                    val soloPrice = formatAmount(session.ruleSet.configFor(GameType.FARBSOLO).basePrice, unit)
                    canvas.drawText("Tarif: Ruf $rufPrice · Solo $soloPrice", MARGIN_LEFT, if (locationLine != null) 110f else 94f, metaPaint)

                    cursorY = firstPageStartY - 18f
                } else {
                    canvas.drawText("${session.title} (Fortsetzung)", MARGIN_LEFT, 48f, metaPaint)
                    cursorY = nextPageStartY - 18f
                }

                // 3. Tabellenkopf
                val headerY = cursorY
                canvas.drawText("Nr.", COL_NR_X, headerY, headerPaint)
                canvas.drawText("Spiel", COL_NOTE_X, headerY, headerPaint)
                names.forEachIndexed { idx, name ->
                    val colRight = COL_PLAYERS_START_X + (idx + 1) * playerColWidth - 6f
                    val p = Paint(headerPaint).apply { textAlign = Paint.Align.RIGHT }
                    canvas.drawText(trimToWidth(name, p, playerColWidth - 10f), colRight, headerY, p)
                }
                val tableTopLineY = headerY + 6f
                drawHandLine(canvas, MARGIN_LEFT, tableTopLineY, MARGIN_RIGHT, tableTopLineY, inkLinePaint, seed = 10 + pageIndex)

                // 4. Rundenzeilen
                val rowTops = mutableListOf<Float>()
                var rowY = tableTopLineY + ROW_HEIGHT - 5f
                val firstRowTopY = tableTopLineY

                pageRows.forEachIndexed { localIdx, rowData ->
                    val rowTop = tableTopLineY + localIdx * ROW_HEIGHT
                    rowTops.add(rowTop)

                    // Leichte handschriftliche Trennlinie
                    val lineBottom = rowTop + ROW_HEIGHT
                    drawHandLine(canvas, MARGIN_LEFT, lineBottom, MARGIN_RIGHT, lineBottom, inkFaintLinePaint, seed = 100 + rowData.round.roundNumber)

                    // Laufende Spielnummer
                    canvas.drawText("${rowData.round.roundNumber}.", COL_NR_X, rowY, rowTextPaint)

                    // Spielart / Kurznotiz
                    val noteText = trimToWidth(rowData.note, rowTextPaint, COL_PLAYERS_START_X - COL_NOTE_X - 6f)
                    canvas.drawText(noteText, COL_NOTE_X, rowY, rowTextPaint)

                    // Kumulierte Stände der 4 Spieler
                    rowData.cumulativeScores.forEachIndexed { seatIdx, score ->
                        val colRight = COL_PLAYERS_START_X + (seatIdx + 1) * playerColWidth - 6f
                        val delta = rowData.round.deltas.getOrElse(seatIdx) { 0 }
                        val cellText = if (rowData.round.entry.gameType == GameType.KEIN_SPIEL || delta == 0) {
                            "—"
                        } else {
                            formatScoreCompact(score, unit)
                        }
                        val paint = Paint(if (score < 0 && cellText != "—") rowNegPaint else rowPosPaint).apply {
                            textAlign = Paint.Align.RIGHT
                        }
                        canvas.drawText(cellText, colRight, rowY, paint)
                    }

                    rowY += ROW_HEIGHT
                }

                // Vertikale handgezeichnete Spaltenlinien
                val tableBottomY = tableTopLineY + pageRows.size * ROW_HEIGHT
                drawHandLine(canvas, COL_NOTE_X - 4f, headerY - 12f, COL_NOTE_X - 4f, tableBottomY, inkFaintLinePaint, seed = 201)
                for (i in 0 until SchafkopfEngine.PLAYER_COUNT) {
                    val vx = COL_PLAYERS_START_X + i * playerColWidth
                    drawHandLine(canvas, vx, headerY - 12f, vx, tableBottomY, inkFaintLinePaint, seed = 210 + i)
                }

                // 5. Kreuzbock-Klammern links neben der laufenden Spielnummer zeichnen!
                drawKreuzbockBrackets(canvas, pageRows, rowTops, bracketPaint, bracketLabelPaint)

                // 6. Endstand auf der letzten Seite mit doppeltem Schlussstrich
                val isLastPage = pageIndex == pagesData.lastIndex
                if (isLastPage) {
                    val endLineY1 = tableBottomY + 4f
                    val endLineY2 = tableBottomY + 7.5f
                    drawHandLine(canvas, MARGIN_LEFT, endLineY1, MARGIN_RIGHT, endLineY1, inkLinePaint, seed = 301)
                    drawHandLine(canvas, MARGIN_LEFT, endLineY2, MARGIN_RIGHT, endLineY2, inkLinePaint, seed = 302)

                    val finalScores = if (rows.isEmpty()) listOf(0, 0, 0, 0) else rows.last().cumulativeScores
                    val totalY = endLineY2 + 18f
                    canvas.drawText("Endstand", COL_NR_X, totalY, headerPaint)
                    finalScores.forEachIndexed { seatIdx, score ->
                        val colRight = COL_PLAYERS_START_X + (seatIdx + 1) * playerColWidth - 6f
                        val paint = Paint(if (score < 0) totalNegPaint else totalPosPaint).apply {
                            textAlign = Paint.Align.RIGHT
                        }
                        canvas.drawText(formatAmount(score, unit, showPlusSign = true), colRight, totalY, paint)
                    }
                    // Doppelte Unterstreichung unter dem Endstand
                    drawHandLine(canvas, COL_PLAYERS_START_X, totalY + 5f, MARGIN_RIGHT, totalY + 5f, inkLinePaint, seed = 303)
                    drawHandLine(canvas, COL_PLAYERS_START_X, totalY + 8f, MARGIN_RIGHT, totalY + 8f, inkLinePaint, seed = 304)
                }

                // Fußzeile
                val footerText = "Wer schreibt? · Handgeschriebener Spielzettel"
                canvas.drawText(footerText, MARGIN_LEFT, PAGE_HEIGHT - 24f, footerPaint)
                val pageNumPaint = Paint(footerPaint).apply { textAlign = Paint.Align.RIGHT }
                canvas.drawText("Seite ${pageIndex + 1} / ${pagesData.size}", MARGIN_RIGHT, PAGE_HEIGHT - 24f, pageNumPaint)

                pdf.finishPage(page)
            }

            pdf.writeTo(outputStream)
        } finally {
            pdf.close()
        }
    }

    /**
     * Sucht zusammenhängende Kreuzbock-Abschnitte (typischerweise 4 Spiele) auf der aktuellen Seite
     * und zeichnet links neben der laufenden Spielnummer eine handgezeichnete geschweifte Klammer `{`
     * inkl. kleinem `KB`-Vermerk.
     */
    private fun drawKreuzbockBrackets(
        canvas: Canvas,
        pageRows: List<RowData>,
        rowTops: List<Float>,
        bracketPaint: Paint,
        labelPaint: Paint
    ) {
        var i = 0
        while (i < pageRows.size) {
            if (!pageRows[i].round.isKreuzbockRound) {
                i++
                continue
            }
            val startIdx = i
            while (i + 1 < pageRows.size && pageRows[i + 1].round.isKreuzbockRound) {
                // Neuer 4er-Kreuzbock-Block, falls Nummer wieder bei 1 beginnt
                val nextNum = pageRows[i + 1].round.kreuzbockRoundNumber
                if (nextNum == 1) break
                i++
            }
            val endIdx = i

            val topY = rowTops[startIdx] + 3f
            val bottomY = rowTops[endIdx] + ROW_HEIGHT - 3f
            val midY = (topY + bottomY) / 2f

            val rightX = MARGIN_LEFT - 6f   // Direkt links neben der laufenden Spielnummer
            val midX = rightX - 7f
            val tipX = rightX - 14f

            val path = Path().apply {
                moveTo(rightX, topY)
                cubicTo(midX - 1f, topY + 2f, midX + 1f, midY - 6f, tipX, midY)
                cubicTo(midX + 1f, midY + 6f, midX - 1f, bottomY - 2f, rightX, bottomY)
            }
            canvas.drawPath(path, bracketPaint)

            // Kleiner Vermerk links neben der Klammerspitze
            canvas.drawText("KB", tipX - 9f, midY + 3f, labelPaint)

            i++
        }
    }

    private fun drawGraphPaper(
        canvas: Canvas,
        bgPaint: Paint,
        gridPaint: Paint,
        marginLinePaint: Paint
    ) {
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        var x = GRID_STEP
        while (x < PAGE_WIDTH) {
            canvas.drawLine(x, 0f, x, PAGE_HEIGHT.toFloat(), gridPaint)
            x += GRID_STEP
        }
        var y = GRID_STEP
        while (y < PAGE_HEIGHT) {
            canvas.drawLine(0f, y, PAGE_WIDTH.toFloat(), y, gridPaint)
            y += GRID_STEP
        }

        // Dezente rote Block-Randlinie links
        canvas.drawLine(MARGIN_LEFT - 3f, 0f, MARGIN_LEFT - 3f, PAGE_HEIGHT.toFloat(), marginLinePaint)
    }

    private fun drawHandLine(
        canvas: Canvas,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        paint: Paint,
        seed: Int
    ) {
        val segments = 6
        val path = Path()
        path.moveTo(x1, y1)
        val dx = (x2 - x1) / segments
        val dy = (y2 - y1) / segments
        for (s in 1..segments) {
            val px = x1 + dx * s
            val py = y1 + dy * s
            val jitter = if (s == segments) 0f else (sin((seed * 31 + s * 17).toDouble()) * 0.55).toFloat()
            if (kotlin.math.abs(x2 - x1) >= kotlin.math.abs(y2 - y1)) {
                path.lineTo(px, py + jitter)
            } else {
                path.lineTo(px + jitter, py)
            }
        }
        canvas.drawPath(path, paint)
    }

    private fun buildRoundNote(round: RecordedRound): String {
        val e = round.entry
        if (e.gameType == GameType.KEIN_SPIEL) return "Weiter (×2)"
        val base = when {
            round.isKreuzbockRound -> "KB #${round.kreuzbockRoundNumber ?: ""}"
            e.gameType == GameType.RAMSCH && e.isRamschDurchmarsch -> "Ramsch DM"
            e.isTout -> "${e.gameType.shortName} Tout"
            else -> e.gameType.shortName
        }
        val extras = buildList {
            if (e.isSchwarz) add("Schw.")
            else if (e.isSchneider) add("Schn.")
            if (e.laufende > 0) add("${e.laufende}L")
            if (round.totalMultiplier > 1) add("×${round.totalMultiplier}")
        }
        return if (extras.isEmpty()) base else "$base ${extras.joinToString(" ")}"
    }

    private fun formatScoreCompact(amount: Int, unit: DisplayUnit): String {
        val sign = if (amount < 0) "-" else if (amount > 0) "+" else ""
        val absVal = kotlin.math.abs(amount)
        return when (unit) {
            DisplayUnit.EURO_CENT -> "$sign${absVal / 100},${(absVal % 100).toString().padStart(2, '0')} €"
            DisplayUnit.DM_PFENNIG -> "$sign${absVal / 100},${(absVal % 100).toString().padStart(2, '0')} DM"
            DisplayUnit.POINTS -> "$sign$absVal"
        }
    }

    private fun trimToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    private data class RowData(
        val round: RecordedRound,
        val cumulativeScores: List<Int>,
        val note: String
    )
}
