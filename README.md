<p align="center">
  <img src="app/src/main/res/drawable-nodpi/ic_launcher_foreground.png" width="140" alt="Wer schreibt? App-Icon" />
</p>

# Wer schreibt? — Schafkopf-Schreiber für Android

Eine schlanke, **100 % offline-fähige** Android-App (Kotlin & Jetpack Compose), die am Spieltisch das Schreiben beim 4-Spieler-Schafkopf übernimmt — ohne Werbung, ohne Tracking, Open Source unter der **MIT-Lizenz**.

## Download (APK)

Die jeweils aktuelle, signierte Android-APK findest du direkt unter **[Releases](../../releases/latest)**.

### Installation auf Android
1. `WerSchreibt-v1.2.apk` aus dem neuesten Release herunterladen.
2. Die Datei auf dem Android-Handy antippen.
3. Einmalig **„Aus dieser Quelle zulassen“** erlauben (und bei Google Play Protect ggf. *Weitere Details → Trotzdem installieren*).

## Funktionen

- **Fokus aufs aktive Spiel:** Immer ein aktives Spiel direkt im Blick — Spiele können mit Datum geschlossen, archiviert, wieder geladen oder neu erstellt werden.
- **4 Spieler & Geber-Anzeige:** Spielerverwaltung, freie Sitzreihenfolge zu Spielbeginn, automatische Geber-Rotation (inkl. Korrekturmöglichkeit).
- **Konfigurierbares Regelwerk (Euro/Cent, DM/Pfennig oder Punkte):**
  - Spielarten einzeln ein-/ausschaltbar: **Rufspiel, Farbsolo, Wenz, Geier, Hochzeit, Ramsch**
  - Grundpreise, **Laufende Trümpfe** (Minimum, Maximum & Preis pro Laufendem)
  - **Schneider** & **Schwarz** Zuschläge
  - **Legen (Klopfen)** & **Spritzen (Kontra / Re)** (verdoppeln jeweils den Spielwert)
  - **Kein Spiel (4× Weiter):** Wahlweise *Weitergeben & Verdoppeln* (Bock-Warteschlange mit max. ×4 pro Runde; restliche Verdopplungen werden in den nächsten Spielen heruntergespielt) oder *Ramsch*
  - **Ramsch** inkl. **Jungfrau** (je ×2) und **Durchmarsch**
  - **Kreuzbock nach gewonnenem Farbsolo** (optional): 4 Spiele automatisch über Kreuz (Sitz 1 & 3 vs. 2 & 4) mit doppeltem Wert
- **Fehlerkorrektur:** Letzte Runde rückgängig machen **oder jede beliebige Runde löschen** (alle nachfolgenden Runden, Geber & Bock-Zähler werden automatisch neu berechnet).
- **Statistiken & Diagramme:**
  - Pro Spiel: Punkteverlauf als Liniendiagramm, teuerstes Spiel, Spielarten-Verteilung, Bock-/Kreuzbock-Übersicht.
  - Pro Spieler: Gewinnquote als Ring-Diagramm, Gesamtbilanz, Solo-Quote, Ramsch-Bilanz und Spielarten-Auswertung.
- **CSV-Export:** Jedes Spiel als Excel-kompatible CSV-Datei teilen oder direkt auf dem Gerät speichern.
- **Erscheinungsbild:** Wahlweise Hell-, Dunkel- oder Systemmodus sowie 5 harmonische Akzentfarben (Salbei, Wirtshaus, Bayernblau, Weinrot, Schiefer).

## Selbst bauen

Voraussetzungen: JDK 17 und Android SDK (API 36).

```bash
./gradlew testDebugUnitTest assembleDebug
```

## Lizenz

Dieses Projekt steht unter der [MIT-Lizenz](LICENSE).
