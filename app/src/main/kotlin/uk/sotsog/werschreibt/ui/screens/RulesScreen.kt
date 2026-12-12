package uk.sotsog.werschreibt.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import uk.sotsog.werschreibt.domain.AccentTheme
import uk.sotsog.werschreibt.domain.DisplayUnit
import uk.sotsog.werschreibt.domain.GameType
import uk.sotsog.werschreibt.domain.GameTypeConfig
import uk.sotsog.werschreibt.domain.PassBehavior
import uk.sotsog.werschreibt.domain.RuleSet
import uk.sotsog.werschreibt.domain.TableLayoutMode
import uk.sotsog.werschreibt.domain.ThemeMode
import uk.sotsog.werschreibt.domain.formatAmount
import uk.sotsog.werschreibt.ui.AppUiState
import uk.sotsog.werschreibt.ui.theme.previewColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RulesScreen(
    uiState: AppUiState,
    onUpdateRules: (RuleSet) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentTheme: (AccentTheme) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetLargeTableMode: (Boolean) -> Unit,
    onSetTableLayoutMode: (TableLayoutMode) -> Unit,
    onSaveBackup: () -> Unit,
    onShareBackup: () -> Unit,
    onRestoreBackup: () -> Unit
) {
    val rules = uiState.activeSession?.takeIf { !it.isClosed }?.ruleSet ?: uiState.db.defaultRuleSet
    val step = if (rules.displayUnit == DisplayUnit.POINTS) 1 else 5

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Regeln & Tarife")
                        Text(
                            text = if (uiState.activeSession != null && !uiState.activeSession.isClosed) {
                                "Gilt für aktives Spiel & neue Spiele"
                            } else {
                                "Standard-Vorlage für neue Spiele"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Erscheinungsbild (Hell / Dunkel / System & Akzentfarbe)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Erscheinungsbild", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = uiState.db.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size)
                                ) {
                                    Text(mode.label)
                                }
                            }
                        }
                        Text("Akzentfarbe", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AccentTheme.entries.forEach { accent ->
                                FilterChip(
                                    selected = uiState.db.accentTheme == accent,
                                    onClick = { onSetAccentTheme(accent) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(accent.previewColor())
                                        )
                                    },
                                    label = { Text(accent.label) }
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        Text("Spieltisch-Layout", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            TableLayoutMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = uiState.db.tableLayoutMode == mode,
                                    onClick = { onSetTableLayoutMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, TableLayoutMode.entries.size)
                                ) {
                                    Text(mode.label)
                                }
                            }
                        }
                        SwitchSettingRow(
                            title = "Bildschirm aktiv lassen",
                            subtitle = "Verhindert Standby am Spieltisch (ideal für Tablets)",
                            checked = uiState.db.keepScreenOn,
                            onCheckedChange = onSetKeepScreenOn
                        )
                        SwitchSettingRow(
                            title = "Großschrift am Spieltisch",
                            subtitle = "Größere Stände & Geber-Anzeige für bessere Lesbarkeit",
                            checked = uiState.db.largeTableMode,
                            onCheckedChange = onSetLargeTableMode
                        )
                    }
                }
            }

            // Datensicherung (Backup & Wiederherstellung)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Datensicherung (Backup)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Sichere alle ${uiState.db.sessions.size} Spiele, ${uiState.db.players.size} Spieler und Einstellungen als JSON-Datei, z. B. für ein neues Handy.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = onSaveBackup, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sichern")
                            }
                            OutlinedButton(onClick = onShareBackup, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Teilen")
                            }
                        }
                        OutlinedButton(
                            onClick = onRestoreBackup,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Backup wiederherstellen")
                        }
                    }
                }
            }

            // Einheit
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Anzeige-Einheit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            DisplayUnit.entries.forEachIndexed { idx, unit ->
                                SegmentedButton(
                                    selected = rules.displayUnit == unit,
                                    onClick = { onUpdateRules(rules.copy(displayUnit = unit)) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, DisplayUnit.entries.size)
                                ) {
                                    Text(unit.label)
                                }
                            }
                        }
                    }
                }
            }

            // Allgemeine Regeln: Legen, Spritzen, Kreuzbock, Schneider/Schwarz, Durchmarsch
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sonderregeln & Zuschläge", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                        SwitchSettingRow(
                            title = "Legen / Klopfen erlauben",
                            subtitle = "Verdoppelt jeweils den Spielwert (×2)",
                            checked = rules.allowLegen,
                            onCheckedChange = { onUpdateRules(rules.copy(allowLegen = it)) }
                        )
                        SwitchSettingRow(
                            title = "Spritzen (Kontra / Re) erlauben",
                            subtitle = "Verdoppelt jeweils den Spielwert (×2)",
                            checked = rules.allowSpritzen,
                            onCheckedChange = { onUpdateRules(rules.copy(allowSpritzen = it)) }
                        )
                        SwitchSettingRow(
                            title = "Kreuzbock nach gewonnenem Farbsolo",
                            subtitle = "4 Spiele über Kreuz (1&3 vs. 2&4), automatisch ×2",
                            checked = rules.kreuzbockAfterWonSolo,
                            onCheckedChange = { onUpdateRules(rules.copy(kreuzbockAfterWonSolo = it)) }
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        PriceStepperRow(
                            label = "Schneider-Aufschlag",
                            amount = rules.schneiderBonus,
                            unit = rules.displayUnit,
                            step = step,
                            onChange = { onUpdateRules(rules.copy(schneiderBonus = it)) }
                        )
                        PriceStepperRow(
                            label = "Schwarz-Aufschlag (zusätzlich)",
                            amount = rules.schwarzBonus,
                            unit = rules.displayUnit,
                            step = step,
                            onChange = { onUpdateRules(rules.copy(schwarzBonus = it)) }
                        )
                        PriceStepperRow(
                            label = "Ramsch Durchmarsch-Wert",
                            amount = rules.ramschDurchmarschPrice,
                            unit = rules.displayUnit,
                            step = step,
                            onChange = { onUpdateRules(rules.copy(ramschDurchmarschPrice = it)) }
                        )
                    }
                }
            }

            // Verhalten bei "Kein Spiel"
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Wenn kein Spiel zustande kommt", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        PassBehavior.entries.forEach { behavior ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = rules.passBehavior == behavior,
                                    onClick = { onUpdateRules(rules.copy(passBehavior = behavior)) }
                                )
                                Text(
                                    text = behavior.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Spielarten-Konfiguration
            item {
                Text(
                    text = "Spielarten & Laufende",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(GameType.configurableTypes, key = { it.name }) { type ->
                val cfg = rules.configFor(type)
                GameTypeConfigCard(
                    type = type,
                    config = cfg,
                    unit = rules.displayUnit,
                    priceStep = step,
                    onChange = { updatedCfg ->
                        val newMap = rules.gameConfigs.toMutableMap().apply { put(type, updatedCfg) }
                        onUpdateRules(rules.copy(gameConfigs = newMap))
                    }
                )
            }
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun GameTypeConfigCard(
    type: GameType,
    config: GameTypeConfig,
    unit: DisplayUnit,
    priceStep: Int,
    onChange: (GameTypeConfig) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(type.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Switch(
                    checked = config.enabled,
                    onCheckedChange = { onChange(config.copy(enabled = it)) }
                )
            }

            if (config.enabled) {
                HorizontalDivider()
                PriceStepperRow(
                    label = "Grundpreis",
                    amount = config.basePrice,
                    unit = unit,
                    step = priceStep,
                    onChange = { onChange(config.copy(basePrice = it)) }
                )
                if (type.supportsLaufende) {
                    IntStepperRow(
                        label = "Min. Laufende",
                        value = config.minLaufende,
                        min = 1,
                        max = config.maxLaufende.coerceAtLeast(1),
                        onChange = { onChange(config.copy(minLaufende = it)) }
                    )
                    IntStepperRow(
                        label = "Max. Laufende",
                        value = config.maxLaufende,
                        min = config.minLaufende,
                        max = 14,
                        onChange = { onChange(config.copy(maxLaufende = it)) }
                    )
                    PriceStepperRow(
                        label = "Preis pro Laufendem",
                        amount = config.laufendePrice,
                        unit = unit,
                        step = priceStep,
                        onChange = { onChange(config.copy(laufendePrice = it)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PriceStepperRow(
    label: String,
    amount: Int,
    unit: DisplayUnit,
    step: Int,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((amount - step).coerceAtLeast(0)) }) {
                Icon(Icons.Default.Remove, contentDescription = "Weniger")
            }
            Text(
                text = formatAmount(amount, unit),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(68.dp),
                textAlign = TextAlign.Center
            )
            IconButton(onClick = { onChange(amount + step) }) {
                Icon(Icons.Default.Add, contentDescription = "Mehr")
            }
        }
    }
}

@Composable
private fun IntStepperRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((value - 1).coerceAtLeast(min)) }) {
                Icon(Icons.Default.Remove, contentDescription = "Weniger")
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(40.dp),
                textAlign = TextAlign.Center
            )
            IconButton(onClick = { onChange((value + 1).coerceAtMost(max)) }) {
                Icon(Icons.Default.Add, contentDescription = "Mehr")
            }
        }
    }
}
