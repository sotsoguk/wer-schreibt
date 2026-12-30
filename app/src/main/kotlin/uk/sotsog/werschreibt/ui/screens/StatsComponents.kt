package uk.sotsog.werschreibt.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uk.sotsog.werschreibt.domain.DisplayUnit
import uk.sotsog.werschreibt.domain.GameSession
import uk.sotsog.werschreibt.domain.GameTypeStat
import uk.sotsog.werschreibt.domain.Player
import uk.sotsog.werschreibt.domain.SchafkopfStatsCalculator
import uk.sotsog.werschreibt.domain.formatAmount
import uk.sotsog.werschreibt.ui.theme.LocalAppDarkTheme
import uk.sotsog.werschreibt.ui.theme.NegativeRed
import uk.sotsog.werschreibt.ui.theme.LocalAppDarkTheme
import uk.sotsog.werschreibt.ui.theme.NegativeRedDark
import uk.sotsog.werschreibt.ui.theme.PositiveGreen
import uk.sotsog.werschreibt.ui.theme.PositiveGreenDark
import kotlin.math.max
import kotlin.math.roundToInt

internal val PlayerChartColors = listOf(
    Color(0xFF1B5E20), // Waldgrün
    Color(0xFFD84315), // Rostrot
    Color(0xFF1565C0), // Königsblau
    Color(0xFFB45309)  // Bernstein/Gold
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SessionStatsSheet(
    session: GameSession,
    playerNames: List<String>,
    onShareCsv: () -> Unit,
    onSaveCsv: () -> Unit,
    onSharePdf: () -> Unit,
    onSavePdf: () -> Unit,
    onShareSessionPackage: () -> Unit,
    onSaveSessionPackage: () -> Unit,
    onDismiss: () -> Unit
) {
    val stats = remember(session, playerNames) {
        SchafkopfStatsCalculator.calculateSessionStats(session, playerNames)
    }
    val unit = session.ruleSet.displayUnit
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Spiel-Statistik",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${session.title} · ${stats.totalRounds} Runden",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (session.location != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = session.location.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Export-Aktionen: Handgeschriebener PDF-Zettel, Freunde-Export & CSV
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = onSharePdf, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF-Zettel teilen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(onClick = onSavePdf, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF speichern", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onShareSessionPackage, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("An Freunde", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(onClick = onSaveSessionPackage, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Spiel (.json)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onShareCsv, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CSV teilen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(onClick = onSaveCsv, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CSV speichern", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (stats.totalRounds == 0) {
                Text(
                    text = "Noch keine Runden gespielt — sobald die erste Runde eingetragen ist, erscheinen hier Verlauf und Auswertungen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Verlaufs-Diagramm
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Punkteverlauf", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        ScoreProgressionChart(
                            progression = stats.scoreProgression,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            playerNames.forEachIndexed { idx, name ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(PlayerChartColors[idx % PlayerChartColors.size])
                                    )
                                    Text(name, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // Teuerstes Spiel
                stats.mostExpensiveRound?.let { expensive ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Teuerstes Spiel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Runde #${expensive.roundNumber} · ${expensive.label} (${formatAmount(expensive.maxAbsoluteDelta, unit)})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            val detail = buildString {
                                if (expensive.totalMultiplier > 1) append("Faktor ×${expensive.totalMultiplier} · ")
                                append("Gewinner: ${expensive.winnerNames.joinToString(" & ")}")
                            }
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // Kennzahlen
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatTile("Gespielt", "${stats.playedRounds}", Modifier.weight(1f))
                    MiniStatTile("Weiter", "${stats.passRounds}", Modifier.weight(1f))
                    MiniStatTile("Max Faktor", "×${stats.highestMultiplier}", Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatTile("Bock-Runden", "${stats.bockRounds}", Modifier.weight(1f))
                    MiniStatTile("Kreuzbock", "${stats.kreuzbockRounds}", Modifier.weight(1f))
                    MiniStatTile("Max Laufende", "${stats.maxLaufende}", Modifier.weight(1f))
                }

                // Was wurde gespielt?
                if (stats.gameTypeBreakdown.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Was wurde gespielt?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            val maxCount = stats.gameTypeBreakdown.maxOf { it.count }.coerceAtLeast(1)
                            stats.gameTypeBreakdown.forEach { item ->
                                SimpleCountBarRow(
                                    label = item.label,
                                    count = item.count,
                                    total = stats.totalRounds,
                                    maxCount = maxCount
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerStatsSheet(
    player: Player,
    allSessions: List<GameSession>,
    onDismiss: () -> Unit
) {
    val stats = remember(player, allSessions) {
        SchafkopfStatsCalculator.calculatePlayerStats(player, allSessions)
    }
    val dark = LocalAppDarkTheme.current
    val winColor = if (dark) PositiveGreenDark else PositiveGreen
    val lossColor = if (dark) NegativeRedDark else NegativeRed
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Statistik: ${player.name}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (stats.totalRoundsParticipated == 0) {
                Text(
                    text = "Für ${player.name} wurden noch keine gewerteten Runden gespielt.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Gewinnquote Ring-Diagramm + Hauptzahlen
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        WinRateDonutChart(
                            winRate = stats.winRate,
                            winColor = winColor,
                            lossColor = lossColor,
                            modifier = Modifier.size(96.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Gewinnquote",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${stats.roundsWon} gew. · ${stats.roundsLost} verl.",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${stats.sessionsPlayed} Spiele · ${stats.totalRoundsParticipated} Runden",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (stats.totalBalanceEuroCent != 0 || (stats.totalBalanceDmPfennig == 0 && stats.totalBalancePoints == 0)) {
                                Text(
                                    text = "Bilanz: ${formatAmount(stats.totalBalanceEuroCent, DisplayUnit.EURO_CENT, showPlusSign = true)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (stats.totalBalanceEuroCent >= 0) winColor else lossColor
                                )
                            }
                            if (stats.totalBalanceDmPfennig != 0) {
                                Text(
                                    text = "DM-Bilanz: ${formatAmount(stats.totalBalanceDmPfennig, DisplayUnit.DM_PFENNIG, showPlusSign = true)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (stats.totalBalanceDmPfennig >= 0) winColor else lossColor
                                )
                            }
                            if (stats.totalBalancePoints != 0) {
                                Text(
                                    text = "Punkte: ${formatAmount(stats.totalBalancePoints, DisplayUnit.POINTS, showPlusSign = true)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (stats.totalBalancePoints >= 0) winColor else lossColor
                                )
                            }
                        }
                    }
                }

                // Kennzahlen-Reihe
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatTile(
                        "Bester Gewinn",
                        formatAmount(stats.bestSingleWin, DisplayUnit.EURO_CENT, showPlusSign = true),
                        Modifier.weight(1f)
                    )
                    MiniStatTile(
                        "Höchster Verlust",
                        formatAmount(stats.worstSingleLoss, DisplayUnit.EURO_CENT),
                        Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatTile("Solos", "${stats.soloCallsWon}/${stats.soloCallsTotal}", Modifier.weight(1f))
                    MiniStatTile("Ramsch verl.", "${stats.ramschLosses}", Modifier.weight(1f))
                    MiniStatTile("Durchmarsch", "${stats.ramschDurchmarschWins}", Modifier.weight(1f))
                }

                // Gespielte Spielarten mit Gewonnen/Verloren-Balken
                if (stats.gameTypeBreakdown.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Gespielte Spielarten",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Grün = gewonnen, Rot = verloren",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider()
                            val maxCount = stats.gameTypeBreakdown.maxOf { it.count }.coerceAtLeast(1)
                            stats.gameTypeBreakdown.forEach { item ->
                                WinLossBarRow(
                                    stat = item,
                                    maxCount = maxCount,
                                    winColor = winColor,
                                    lossColor = lossColor
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MiniStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WinRateDonutChart(
    winRate: Float,
    winColor: Color,
    lossColor: Color,
    modifier: Modifier = Modifier
) {
    val pct = (winRate * 100f).roundToInt()
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokeWidth = 12.dp.toPx()
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

            drawArc(
                color = lossColor.copy(alpha = 0.35f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            drawArc(
                color = winColor,
                startAngle = -90f,
                sweepAngle = 360f * winRate.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$pct%",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun ScoreProgressionChart(
    progression: List<List<Int>>,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val zeroLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)

    Canvas(modifier = modifier) {
        val allValues = progression.flatten()
        val minVal = (allValues.minOrNull() ?: 0).coerceAtMost(0)
        val maxVal = (allValues.maxOrNull() ?: 0).coerceAtLeast(0)
        val span = max(maxVal - minVal, 10).toFloat()

        val padX = 8.dp.toPx()
        val padY = 10.dp.toPx()
        val chartW = (size.width - 2 * padX).coerceAtLeast(1f)
        val chartH = (size.height - 2 * padY).coerceAtLeast(1f)

        fun yFor(value: Int): Float = padY + ((maxVal - value).toFloat() / span) * chartH

        // Null-Linie
        val zeroY = yFor(0)
        drawLine(
            color = zeroLineColor,
            start = Offset(padX, zeroY),
            end = Offset(size.width - padX, zeroY),
            strokeWidth = 1.5.dp.toPx()
        )
        // Rahmen oben/unten
        drawLine(gridColor, Offset(padX, padY), Offset(size.width - padX, padY), 1.dp.toPx())
        drawLine(gridColor, Offset(padX, size.height - padY), Offset(size.width - padX, size.height - padY), 1.dp.toPx())

        progression.forEachIndexed { playerIdx, points ->
            if (points.size < 2) return@forEachIndexed
            val path = Path()
            val stepX = chartW / (points.size - 1).coerceAtLeast(1)
            points.forEachIndexed { idx, value ->
                val x = padX + idx * stepX
                val y = yFor(value)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = PlayerChartColors[playerIdx % PlayerChartColors.size],
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
private fun SimpleCountBarRow(
    label: String,
    count: Int,
    total: Int,
    maxCount: Int
) {
    val pct = if (total == 0) 0 else ((count * 100f) / total).roundToInt()
    val fraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0.05f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = "$count× ($pct%)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun WinLossBarRow(
    stat: GameTypeStat,
    maxCount: Int,
    winColor: Color,
    lossColor: Color
) {
    val totalFraction = (stat.count.toFloat() / maxCount.toFloat()).coerceIn(0.05f, 1f)
    val winShare = if (stat.count == 0) 0f else stat.wins.toFloat() / stat.count.toFloat()

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stat.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = "${stat.count}× (${stat.wins} gew. / ${stat.losses} verl.)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(totalFraction)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
            ) {
                if (winShare > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(winShare)
                            .height(10.dp)
                            .background(winColor)
                    )
                }
                if (1f - winShare > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(1f - winShare)
                            .height(10.dp)
                            .background(lossColor)
                    )
                }
            }
        }
    }
}
