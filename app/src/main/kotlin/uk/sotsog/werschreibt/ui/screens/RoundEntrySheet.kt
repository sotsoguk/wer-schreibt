package uk.sotsog.werschreibt.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uk.sotsog.werschreibt.domain.GameSession
import uk.sotsog.werschreibt.domain.GameType
import uk.sotsog.werschreibt.domain.PassBehavior
import uk.sotsog.werschreibt.domain.Player
import uk.sotsog.werschreibt.domain.RoundEntry
import uk.sotsog.werschreibt.domain.SchafkopfEngine
import uk.sotsog.werschreibt.domain.SessionDerivedState
import uk.sotsog.werschreibt.domain.formatAmount
import uk.sotsog.werschreibt.ui.theme.LocalAppDarkTheme
import uk.sotsog.werschreibt.ui.theme.NegativeRed
import uk.sotsog.werschreibt.ui.theme.LocalAppDarkTheme
import uk.sotsog.werschreibt.ui.theme.NegativeRedDark
import uk.sotsog.werschreibt.ui.theme.PositiveGreen
import uk.sotsog.werschreibt.ui.theme.PositiveGreenDark

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoundEntrySheet(
    session: GameSession,
    derivedState: SessionDerivedState,
    players: List<Player>,
    onDismiss: () -> Unit,
    onConfirm: (RoundEntry) -> Unit
) {
    val rules = session.ruleSet
    val isKreuzbock = derivedState.isKreuzbockActive
    val enabledTypes = remember(rules) {
        GameType.configurableTypes.filter { rules.configFor(it).enabled }
    }

    var selectedGameType by remember {
        mutableStateOf(
            if (isKreuzbock) GameType.RUFSPIEL
            else enabledTypes.firstOrNull() ?: GameType.RUFSPIEL
        )
    }
    var selectedSeats by remember { mutableStateOf<List<Int>>(if (isKreuzbock) SchafkopfEngine.KREUZBOCK_TEAM_A else emptyList()) }
    var won by remember { mutableStateOf(true) }
    var isTout by remember { mutableStateOf(false) }
    var isSchneider by remember { mutableStateOf(false) }
    var isSchwarz by remember { mutableStateOf(false) }
    var laufende by remember { mutableIntStateOf(0) }
    var legenCount by remember { mutableIntStateOf(0) }
    var spritzenCount by remember { mutableIntStateOf(0) }
    var isRamschDurchmarsch by remember { mutableStateOf(false) }
    var ramschJungfrauCount by remember { mutableIntStateOf(0) }

    val effectiveConfig = remember(selectedGameType, isKreuzbock, rules) {
        rules.configFor(if (isKreuzbock) GameType.RUFSPIEL else selectedGameType)
    }

    val currentEntry = remember(
        selectedGameType, selectedSeats, won, isTout, isSchneider, isSchwarz,
        laufende, legenCount, spritzenCount, isRamschDurchmarsch, ramschJungfrauCount, isKreuzbock
    ) {
        val effectiveType = if (isKreuzbock) GameType.RUFSPIEL else selectedGameType
        val effectiveTout = !isKreuzbock && effectiveType.supportsTout && isTout
        RoundEntry(
            gameType = effectiveType,
            playerSeatIndices = selectedSeats,
            won = when {
                effectiveType == GameType.RAMSCH && !isKreuzbock -> isRamschDurchmarsch
                effectiveType == GameType.SIE && !isKreuzbock -> true
                else -> won
            },
            isTout = effectiveTout,
            isSchneider = if (effectiveTout) false else (isSchneider || isSchwarz),
            isSchwarz = if (effectiveTout) false else isSchwarz,
            laufende = laufende,
            legenCount = legenCount,
            spritzenCount = spritzenCount,
            ramschJungfrauCount = ramschJungfrauCount,
            isRamschDurchmarsch = isRamschDurchmarsch
        )
    }

    val isValid = remember(currentEntry, isKreuzbock) {
        when {
            isKreuzbock -> currentEntry.playerSeatIndices.isNotEmpty()
            currentEntry.gameType == GameType.KEIN_SPIEL -> true
            currentEntry.gameType == GameType.RAMSCH -> currentEntry.playerSeatIndices.size == 1
            currentEntry.gameType.isSoloLike -> currentEntry.playerSeatIndices.size == 1
            else -> currentEntry.playerSeatIndices.size == 2
        }
    }

    val previewRound = remember(currentEntry, isValid) {
        if (isValid) runCatching { SchafkopfEngine.calculateRound(session, currentEntry) }.getOrNull() else null
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header mit Geber
            Column {
                Text(
                    text = if (isKreuzbock) {
                        "Kreuzbock #${derivedState.nextKreuzbockIndex ?: 1} (Runde ${session.rounds.size + 1})"
                    } else {
                        "Neue Runde #${session.rounds.size + 1}"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Es gibt: ${players[derivedState.currentDealerSeatIndex].name}" +
                        if (derivedState.pendingBockDoublings > 0) " · Bock ×${derivedState.nextBockMultiplier} aktiv" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (isKreuzbock) {
                // Kreuzbock-Team-Auswahl
                Text("Welches Kreuz-Team hat gewonnen?", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val teamASelected = selectedSeats == SchafkopfEngine.KREUZBOCK_TEAM_A
                    KreuzbockTeamCard(
                        title = "Team 1 & 3",
                        names = "${players[0].name} & ${players[2].name}",
                        selected = teamASelected,
                        onClick = {
                            selectedSeats = SchafkopfEngine.KREUZBOCK_TEAM_A
                            won = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                    KreuzbockTeamCard(
                        title = "Team 2 & 4",
                        names = "${players[1].name} & ${players[3].name}",
                        selected = !teamASelected,
                        onClick = {
                            selectedSeats = SchafkopfEngine.KREUZBOCK_TEAM_B
                            won = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                // Spielart auswählen
                Text("Spielart", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    enabledTypes.forEach { type ->
                        FilterChip(
                            selected = selectedGameType == type,
                            onClick = {
                                selectedGameType = type
                                selectedSeats = emptyList()
                                won = true
                                isTout = false
                                laufende = 0
                                isSchneider = false
                                isSchwarz = false
                                isRamschDurchmarsch = false
                                ramschJungfrauCount = 0
                            },
                            label = { Text(type.displayName) }
                        )
                    }
                    FilterChip(
                        selected = selectedGameType == GameType.KEIN_SPIEL,
                        onClick = {
                            if (rules.passBehavior == PassBehavior.RAMSCH && rules.configFor(GameType.RAMSCH).enabled) {
                                selectedGameType = GameType.RAMSCH
                                selectedSeats = emptyList()
                            } else {
                                selectedGameType = GameType.KEIN_SPIEL
                                selectedSeats = emptyList()
                            }
                        },
                        label = {
                            Text(
                                if (rules.passBehavior == PassBehavior.RAMSCH) "Kein Spiel → Ramsch" else "Kein Spiel (Weiter)"
                            )
                        }
                    )
                }
            }

            if (selectedGameType == GameType.KEIN_SPIEL && !isKreuzbock) {
                val nextDealer = players[(derivedState.currentDealerSeatIndex + 1) % 4].name
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Zusammengeworfen (4× Weiter)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Nächster Geber: $nextDealer. Eine weitere Verdopplung wird in die Bock-Warteschlange aufgenommen (max. ×4 pro Spiel, Rest danach).",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                // Spieler-Auswahl (bei nicht-Kreuzbock)
                if (!isKreuzbock) {
                    if (selectedGameType == GameType.RAMSCH) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !isRamschDurchmarsch,
                                onClick = { isRamschDurchmarsch = false },
                                shape = SegmentedButtonDefaults.itemShape(0, 2)
                            ) { Text("Normal (Verlierer)") }
                            SegmentedButton(
                                selected = isRamschDurchmarsch,
                                onClick = {
                                    isRamschDurchmarsch = true
                                    ramschJungfrauCount = 0
                                },
                                shape = SegmentedButtonDefaults.itemShape(1, 2)
                            ) { Text("Durchmarsch") }
                        }
                    }

                    val playerPrompt = when {
                        selectedGameType == GameType.RAMSCH && isRamschDurchmarsch -> "Wer hat den Durchmarsch gemacht?"
                        selectedGameType == GameType.RAMSCH -> "Wer hat den Ramsch verloren?"
                        selectedGameType.isSoloLike -> "Wer spielt allein?"
                        else -> "Wer spielt zusammen? (2 Spieler wählen)"
                    }
                    Text(playerPrompt, style = MaterialTheme.typography.labelLarge)

                    val maxSelect = if (selectedGameType.isSoloLike) 1 else 2
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        players.forEachIndexed { idx, player ->
                            val isSelected = idx in selectedSeats
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedSeats = if (isSelected) {
                                        selectedSeats - idx
                                    } else if (maxSelect == 1) {
                                        listOf(idx)
                                    } else if (selectedSeats.size < maxSelect) {
                                        selectedSeats + idx
                                    } else {
                                        listOf(selectedSeats.last(), idx)
                                    }
                                },
                                label = { Text("${idx + 1}. ${player.name}") }
                            )
                        }
                    }

                    // Gewonnen / Verloren (nicht bei Ramsch und Sie)
                    if (selectedGameType == GameType.SIE) {
                        Text(
                            text = "Sie (4 Ober & 4 Unter): Der Alleinspieler gewinnt automatisch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Medium
                        )
                    } else if (selectedGameType != GameType.RAMSCH) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = won,
                                onClick = { won = true },
                                shape = SegmentedButtonDefaults.itemShape(0, 2)
                            ) { Text("Gewonnen") }
                            SegmentedButton(
                                selected = !won,
                                onClick = { won = false },
                                shape = SegmentedButtonDefaults.itemShape(1, 2)
                            ) { Text("Verloren") }
                        }

                        if (selectedGameType == GameType.FARBSOLO && won && rules.kreuzbockAfterWonSolo) {
                            Text(
                                text = "Hinweis: Ein gewonnenes Farbsolo startet 4 Kreuzbock-Runden (über Kreuz, ×2).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Tout-Option bei Einzelspielen (Farbsolo, Wenz, Geier)
                    if (selectedGameType.supportsTout) {
                        FilterChip(
                            selected = isTout,
                            onClick = {
                                isTout = !isTout
                                if (isTout) {
                                    isSchneider = false
                                    isSchwarz = false
                                }
                            },
                            label = { Text("Tout (×2 · ohne Schneider/Schwarz)") }
                        )
                    }
                }

                // Ramsch Jungfrau
                if (selectedGameType == GameType.RAMSCH && !isKreuzbock && !isRamschDurchmarsch) {
                    StepperRow(
                        label = "Jungfrau (je ×2)",
                        value = ramschJungfrauCount,
                        onDecrement = { ramschJungfrauCount = (ramschJungfrauCount - 1).coerceAtLeast(0) },
                        onIncrement = { ramschJungfrauCount = (ramschJungfrauCount + 1).coerceAtMost(2) }
                    )
                }

                // Schneider / Schwarz (entfällt bei Tout)
                val showSchneiderSchwarz = (isKreuzbock || selectedGameType.supportsSchneiderSchwarz) && !isTout
                if (showSchneiderSchwarz) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isSchneider || isSchwarz,
                            onClick = {
                                if (isSchwarz) {
                                    isSchwarz = false
                                    isSchneider = true
                                } else {
                                    isSchneider = !isSchneider
                                }
                            },
                            label = { Text("Schneider (+${formatAmount(rules.schneiderBonus, rules.displayUnit)})") }
                        )
                        FilterChip(
                            selected = isSchwarz,
                            onClick = {
                                isSchwarz = !isSchwarz
                                if (isSchwarz) isSchneider = true
                            },
                            label = { Text("Schwarz (+${formatAmount(rules.schneiderBonus + rules.schwarzBonus, rules.displayUnit)})") }
                        )
                    }
                }

                // Laufende (auch bei Tout möglich)
                val showLaufende = (isKreuzbock || selectedGameType.supportsLaufende) && effectiveConfig.maxLaufende > 0
                if (showLaufende) {
                    StepperRow(
                        label = "Laufende (ab ${effectiveConfig.minLaufende} bis ${effectiveConfig.maxLaufende})",
                        value = laufende,
                        onDecrement = {
                            laufende = when {
                                laufende <= effectiveConfig.minLaufende -> 0
                                else -> laufende - 1
                            }
                        },
                        onIncrement = {
                            laufende = when {
                                laufende == 0 -> effectiveConfig.minLaufende
                                laufende < effectiveConfig.maxLaufende -> laufende + 1
                                else -> effectiveConfig.maxLaufende
                            }
                        }
                    )
                }

                // Legen & Spritzen
                if (rules.allowLegen) {
                    StepperRow(
                        label = "Legen / Klopfen (je ×2)",
                        value = legenCount,
                        onDecrement = { legenCount = (legenCount - 1).coerceAtLeast(0) },
                        onIncrement = { legenCount = (legenCount + 1).coerceAtMost(4) }
                    )
                }
                if (rules.allowSpritzen) {
                    StepperRow(
                        label = "Spritzen / Kontra / Re (je ×2)",
                        value = spritzenCount,
                        onDecrement = { spritzenCount = (spritzenCount - 1).coerceAtLeast(0) },
                        onIncrement = { spritzenCount = (spritzenCount + 1).coerceAtMost(4) }
                    )
                }

                // Live-Vorschau
                if (previewRound != null) {
                    val dark = LocalAppDarkTheme.current
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Vorschau", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Faktor ×${previewRound.totalMultiplier}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            HorizontalDivider()
                            Row(modifier = Modifier.fillMaxWidth()) {
                                players.forEachIndexed { idx, player ->
                                    val delta = previewRound.deltas[idx]
                                    val color = when {
                                        delta > 0 -> if (dark) PositiveGreenDark else PositiveGreen
                                        delta < 0 -> if (dark) NegativeRedDark else NegativeRed
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = player.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatAmount(delta, rules.displayUnit, showPlusSign = true),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = color
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onConfirm(currentEntry) },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Runde speichern")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun KreuzbockTeamCard(
    title: String,
    names: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text(names, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrement) {
                Icon(Icons.Default.Remove, contentDescription = "Weniger")
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(32.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            IconButton(onClick = onIncrement) {
                Icon(Icons.Default.Add, contentDescription = "Mehr")
            }
        }
    }
}
