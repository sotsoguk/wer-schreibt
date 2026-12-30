<p align="center">
  <img src="app/src/main/res/drawable-nodpi/ic_launcher_foreground.png" width="140" alt="Wer schreibt? App-Icon" />
</p>

<h1 align="center">Wer schreibt?</h1>

<p align="center">
  <strong>Der schlanke, 100 % offline-fähige Schafkopf-Schreiber für Android-Smartphones, Tablets &amp; Wear OS</strong>
</p>

<p align="center">
  <a href="https://github.com/sotsoguk/wer-schreibt/releases/latest">
    <img src="https://img.shields.io/github/v/release/sotsoguk/wer-schreibt?label=Download&color=4B6649" alt="Latest Release" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Wear%20OS-3.0%2B-4285F4?logo=wearos&logoColor=white" alt="Wear OS 3.0+" />
  <img src="https://img.shields.io/badge/Offline-100%25%20Privat-5E6F5C" alt="100% Offline" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/Lizenz-MIT-blue" alt="MIT License" />
  </a>
</p>

---

## Einblicke (Screenshots)

### Smartphone (Tischplan, Statistiken & Einstellungen)

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/phone_table.png" width="260" alt="Spieltisch mit Tischplan und Kreuzbock" /><br /><sub><b>Spieltisch &amp; Tischplan</b></sub></td>
    <td align="center"><img src="docs/screenshots/phone_stats.png" width="260" alt="Spiel-Statistik mit Punkteverlauf" /><br /><sub><b>Statistiken &amp; Punkteverlauf</b></sub></td>
    <td align="center"><img src="docs/screenshots/phone_rules.png" width="260" alt="Regeln, Design und Backup" /><br /><sub><b>Design, Tarife &amp; Backup</b></sub></td>
  </tr>
</table>

### Tablet-Modus (2-Spalten-Layout mit Live-Chart & NavigationRail)

<p align="center">
  <img src="docs/screenshots/tablet_split.png" width="820" alt="Tablet 2-Spalten-Ansicht mit Tischplan und Live-Chart" />
</p>

---

## Download & Installation

Die signierten Android-APKs findest du immer unter **[Releases](https://github.com/sotsoguk/wer-schreibt/releases/latest)**:

- **Handy & Tablet:** `WerSchreibt-v1.5.apk`
- **Wear OS Smartwatch (optional):** `WerSchreibt-Wear-v1.5.apk`

### Installation auf Android
1. Lade `WerSchreibt-v1.5.apk` aus dem neuesten Release herunter und tippe die Datei an.
2. Erlaube beim ersten Mal **„Aus dieser Quelle zulassen“**.
3. **Hinweis zu Google Play Protect:** Da die App nicht im Play Store liegt und selbst signiert ist, zeigt Play Protect eventuell *„Unbekannte / schädliche App blockiert“*. Tippe dort einfach auf **„Weitere Details“ → „Trotzdem installieren“**. Die App ist vollständig Open Source; Internet wird nur optional für die OpenStreetMap-Ortsuche und Kartenansicht genutzt.
4. **Tipp für automatische Updates:** Mit der kostenlosen App [Obtainium](https://github.com/ImranR98/Obtainium) kannst du einfach `https://github.com/sotsoguk/wer-schreibt` hinzufügen und bekommst neue Versionen automatisch gemeldet.

---

## Alle Funktionen im Überblick

### 🃏 Schafkopf-Regelwerk & Abrechnung
- **Fokus aufs aktive Spiel:** Immer ein aktives Spiel direkt im Blick — Spiele lassen sich mit Datum schließen, archivieren, wieder laden oder neu anlegen.
- **4 Spieler & Geber-Rotation:** Dauerhafte Spielerverwaltung, freie Sitzreihenfolge zu Beginn und deutliche Anzeige, wer gerade gibt (inkl. Korrekturmöglichkeit).
- **Währung / Einheit:** Wahlweise **Euro / Cent**, **DM / Pfennig** (für die altmodische Wirtshaus-Runde 😉) oder **Punkte**.
- **Konfigurierbare Spielarten:** **Rufspiel, Farbsolo, Wenz, Geier, Sie, Hochzeit, Ramsch** — einzeln ein-/ausschaltbar mit eigenem Grundpreis sowie **Tout**-Option (×2, ohne Schneider/Schwarz) für Solo-Spiele und **Laufende Trümpfe** (Minimum, Maximum & Wert pro Laufendem).
- **Schneider & Schwarz:** Konfigurierbare Aufschläge.
- **Legen & Spritzen:** Ein-/ausschaltbar, verdoppeln jeweils den Spielwert.
- **Kein Spiel (4× Weiter):** Wahlweise **Weitergeben & Verdoppeln** (Bock-Warteschlange mit **max. ×4 pro Runde**, alle weiteren Verdopplungen werden in den nächsten Spielen heruntergespielt) oder **Ramsch**.
- **Ramsch-Sonderfälle:** Unterstützt **Jungfrau** (je ×2) und **Durchmarsch** (konfigurierbarer Wert).
- **Kreuzbock nach gewonnenem Farbsolo:** Optional 4 Runden automatisch über Kreuz (Sitz 1 & 3 gegen 2 & 4) mit doppeltem Spielwert.
- **Fehlerkorrektur:** Letzte Runde rückgängig machen **oder jede beliebige Runde löschen** — alle nachfolgenden Runden, Geber, Bock- & Kreuzbock-Zähler werden automatisch neu berechnet.

### 📱 Tablet-Optimierung
- **Automatisches 2-Spalten-Layout** mit seitlicher `NavigationRail` ab 600 dp Bildschirmbreite.
- **Umschaltbar zwischen Karten-Grid und echtem Tischplan** (Sitzreihenfolge im Uhrzeigersinn inkl. Kreuzbock-Verbindungslinien).
- **Live-Chart** direkt neben dem Spieltisch, **Großschrift-Modus** und **„Bildschirm aktiv lassen“** (`FLAG_KEEP_SCREEN_ON`).

### 📊 Statistiken, PDF-Zettel, Export & Karten-Ansicht
- **Spiel-Statistiken:** Punkteverlauf als Liniendiagramm, teuerstes Spiel, Spielarten-Verteilung, Bock- & Kreuzbock-Zähler.
- **Spieler-Statistiken:** Gewinnquote als Ring-Diagramm, Gesamtbilanz über alle Spiele, Solo-Quote, Ramsch-Bilanz und Spielarten-Auswertung.
- **Handgeschriebener PDF-Zettel:** DIN-A4-PDF auf Karopapier in Kugelschreiber-Optik mit kumulierten Ständen, doppeltem Schlussstrich und handgezeichneter **Kreuzbock-Klammer (`{ KB`)** links neben den 4 Kreuzbock-Spielen.
- **Spiele mit Freunden teilen & importieren:** Einzelne abgeschlossene Spiele als `.werschreibt.json` exportieren und auf anderen Geräten importieren (Spieler mit gleichem Namen werden automatisch zugeordnet).
- **Spielorte & Spiele-Karte:** Optionaler Spielort per OpenStreetMap-Geosuche beim Anlegen eines Spiels — alle Spielorte lassen sich in *Spiele & Archiv* auf einer interaktiven Karte anzeigen.
- **CSV-Export:** Excel-kompatible CSV-Datei (UTF-8 mit BOM, `;`-getrennt) teilen oder speichern.
- **Komplett-Backup (JSON):** Alle Spieler, Spiele und Einstellungen sichern, teilen und z. B. auf einem neuen Handy wiederherstellen.

### ⌚ Wear OS Smartwatch-Companion (`:wear`)
- Live-Synchronisation über den Android Wearable Data Layer (100 % offline via Bluetooth).
- Zeigt **Geber**, **Bock/Kreuzbock** und alle **4 Stände** direkt auf der Uhr **und als Wear OS Kachel (Tile)**.
- **Geber-Vibration:** Markiere deinen Namen auf der Uhr — sie vibriert kurz, sobald du geben musst.
- **Quick-Action „Kein Spiel (Weiter)“** direkt vom Handgelenk auslösbar.

### 🎨 Erscheinungsbild
- **Hell / Dunkel / Systemstandard** frei wählbar.
- **5 harmonische Akzentfarben:** *Salbei (passend zum Icon)*, *Wirtshaus*, *Bayernblau*, *Weinrot* und *Schiefer*.

---

## Selbst bauen

Voraussetzungen: **JDK 17** und **Android SDK (API 36)**.

```bash
# Unit-Tests ausführen
./gradlew :app:testDebugUnitTest

# Debug-APKs bauen (Handy/Tablet & Wear OS)
./gradlew :app:assembleDebug :wear:assembleDebug
```

## Lizenz

Dieses Projekt ist Open Source und steht unter der [MIT-Lizenz](LICENSE).
