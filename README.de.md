<p align="center">
  <img src="docs/icon-512.png" width="128" alt="App-Icon von Moonlight">
</p>

<h1 align="center">Moonlight</h1>

<p align="center">
  <b>Findet heraus, was passiert, während du schläfst – privat, auf deinem Handy.</b><br>
  Sprechen · Murmeln · Schnarchen · Husten · Niesen – inklusive Text des Gesprochenen.
</p>

<p align="center">
  <a href="README.md">English</a> · <b>Deutsch</b>
</p>

<p align="center">
  <img alt="Plattform" src="https://img.shields.io/badge/Plattform-Android%208%2B%20(arm64)-3b2f6b">
  <img alt="Offline" src="https://img.shields.io/badge/100%25-offline-9e5e86">
  <img alt="Lizenz" src="https://img.shields.io/badge/Lizenz-Apache--2.0-7a4f8e">
</p>

---

Moonlight nutzt KI-Modelle direkt auf dem Handy: [Whisper large-v3-turbo](https://github.com/openai/whisper) von OpenAI schreibt auf, was gesprochen wird,
[YAMNet](https://github.com/tensorflow/models/tree/master/research/audioset/yamnet) von Google und [EfficientAT](https://github.com/fschmid56/EfficientAT) von der Universität Linz erkennen Geräusche wie Schnarchen,
Husten oder Niesen.

Moonlight hört nachts mit und zeigt dir morgens, was passiert ist: ob du gesprochen, gemurmelt,
geschnarcht, gehustet oder geniest hast – und **was** du gesagt hast. Jeden Moment kannst du
anhören, dir merken und teilen.

Alles läuft **offline auf dem Handy**. Die App hat keine Internet-Berechtigung; Aufnahmen verlassen
das Gerät nur, wenn du sie selbst teilst.

Entwickelt von **Aaron Kreis ([aaron.de](https://aaron.de))**.

### Download
<p>
  <a href="https://github.com/netperformance/Moonlight/releases/download/v0.0.9/Moonlight-0.0.9.apk"><img alt="Moonlight 0.0.9 herunterladen (APK)" src="https://img.shields.io/badge/Download-Moonlight%200.0.9%20APK-7a4f8e?style=for-the-badge"></a>
</p>

**[Moonlight-0.0.9.apk](https://github.com/netperformance/Moonlight/releases/download/v0.0.9/Moonlight-0.0.9.apk)** (≈ 1,4 GB, alle Modelle enthalten) · neuere Versionen: [Releases](https://github.com/netperformance/Moonlight/releases).
Die Datei auf dem Android-Handy öffnen und die Installation aus dieser Quelle erlauben, wenn danach gefragt wird – siehe [Installation](#installation).

<p align="center">
  <img src="docs/screens/de/1_heute.png" width="230" alt="Startseite Heute">
  <img src="docs/screens/de/3_rueckblick.png" width="230" alt="Rückblick auf die Nacht">
  <img src="docs/screens/de/5_gemerkt.png" width="230" alt="Gemerkte Momente">
</p>

## Inhalt
- [Funktionen](#funktionen)
- [Screenshots](#screenshots)
- [Datenschutz](#datenschutz)
- [So funktioniert es](#so-funktioniert-es) · [Verwendete Modelle](#verwendete-modelle)
- [Erkennungsqualität](#erkennungsqualität)
- [Voraussetzungen](#voraussetzungen)
- [Installation](#installation)
- [Nachts zuverlässig aufnehmen (Xiaomi / HyperOS)](#nachts-zuverlässig-aufnehmen-xiaomi--hyperos)
- [Selbst bauen](#selbst-bauen)
- [Projektstruktur](#projektstruktur)
- [Mitmachen](#mitmachen)
- [Lizenz](#lizenz)

## Funktionen
- **Mit einem Wisch starten** – „Ab ins Traumland“. Während der Aufnahme wird der Bildschirm dunkel.
- **Automatische Erkennung** – Geräusche werden automatisch ausgeschnitten (mitlaufendes
  Grundrauschen) und schon während du schläfst eingeordnet: *Sprechen, Murmeln, Schnarchen, Husten,
  Niesen* oder *Geräusch*.
- **Sprache als Text** – was du im Schlaf sagst, schreibt Whisper large-v3-turbo auf.
- **Rückblick am Morgen** – eine Zusammenfassung in einfachen Worten („3× gesprochen, 3× gemurmelt,
  kurz geschnarcht …“), jedes Ereignis mit Uhrzeit, Länge, Wellenform und zum Anhören. Mit dem Herz
  merken, mit dem Mülleimer löschen.
- **Filtern und sortieren** – nach Kategorie oder nur gemerkte; sortieren nach Uhrzeit, Länge oder Lautstärke.
- **Kalender deiner Nächte** – auf einen Blick sehen, in welchen Nächten viel los war.
- **Gemerkte Momente** – bleiben für immer, auch wenn alte Nächte gelöscht werden; herunterladen,
  teilen oder löschen.
- **Du entscheidest, was aufgezeichnet wird** – Sprechen & Murmeln, Schnarchen sowie Husten & Niesen
  lassen sich ausschalten; Ausgeschaltetes wird erkannt, aber nicht gespeichert.
- **Deutsch und Englisch** – App-Texte und Spracherkennung, getrennt einstellbar
  („Welche Sprache sprichst du im Schlaf?“ – Deutsch, English oder Automatisch).

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screens/de/1_heute.png" width="220" alt="Heute"><br><b>Heute</b><br>Start mit einem Wisch</td>
    <td align="center"><img src="docs/screens/de/2_aufnahme.png" width="220" alt="Aufnahme"><br><b>Aufnahme</b><br>Abgedunkelt, Zähler läuft mit</td>
    <td align="center"><img src="docs/screens/de/3_rueckblick.png" width="220" alt="Rückblick"><br><b>Rückblick</b><br>Anhören, merken, löschen</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/de/3b_rueckblick_filter.png" width="220" alt="Rückblick gefiltert"><br><b>Rückblick gefiltert</b><br>z. B. nur Sprechen</td>
    <td align="center"><img src="docs/screens/de/3c_filter_blatt.png" width="220" alt="Filtern und sortieren"><br><b>Filtern und sortieren</b><br>Kategorien mit Anzahl</td>
    <td align="center"><img src="docs/screens/de/4_kalender.png" width="220" alt="Kalender"><br><b>Kalender</b><br>Alle deine Nächte</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/de/5_gemerkt.png" width="220" alt="Gemerkt"><br><b>Gemerkt</b><br>Herunterladen, teilen, löschen</td>
    <td align="center"><img src="docs/screens/de/5b_gemerkt_filter.png" width="220" alt="Gemerkt gefiltert"><br><b>Gemerkt gefiltert</b><br>Nach Länge sortiert</td>
    <td align="center"><img src="docs/screens/de/6_einstellungen.png" width="220" alt="Einstellungen"><br><b>Einstellungen</b><br>Was aufzeichnen, Sprache</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/de/7_profi.png" width="220" alt="Für Profis"><br><b>Für Profis</b><br>Über, Diagnose, eigenes Modell</td>
    <td align="center"><img src="docs/screens/de/8_lizenzen.png" width="220" alt="Lizenzen"><br><b>Lizenzen</b><br>Open-Source-Hinweise</td>
    <td align="center"><img src="docs/screens/de/9_zuverlaessig.png" width="220" alt="Nachts zuverlässig"><br><b>Nachts zuverlässig</b><br>Einmalige Einrichtung</td>
  </tr>
</table>

<p align="center">
  <img src="docs/icon_masks.png" width="480" alt="App-Icon auf verschiedenen Launcher-Formen"><br>
  <sub>Das App-Icon auf verschiedenen Launcher-Formen.</sub>
</p>

*Die Screenshots werden aus dem Code der App mit Beispieldaten erzeugt (`ScreenshotTest`).*

## Datenschutz
- **Keine Internet-Berechtigung.** `INTERNET` und `ACCESS_NETWORK_STATE` werden im
  [Manifest](app/src/main/AndroidManifest.xml) ausdrücklich entfernt (`tools:node="remove"`), und
  die CI schlägt fehl, falls sie im zusammengeführten Manifest auftauchen. Selbst prüfen:
  `aapt2 dump badging Moonlight.apk | grep permission`.
- **Kein Konto, keine Analyse-Dienste, keine Cloud.** Alle Modelle stecken in der APK und laufen auf
  dem Handy.
- **Deine Aufnahmen bleiben privat** im eigenen Speicher der App. Sie verlassen das Handy nur, wenn du
  selbst einen Moment teilst oder eine Diagnose exportierst.
- **Automatisches Löschen** alter Nächte (7 / 30 Tage / nie); gemerkte Momente bleiben immer erhalten.
- Wer andere Personen aufnimmt, braucht unter Umständen deren Einverständnis – bitte beachte das
  geltende Recht.

## So funktioniert es

```mermaid
flowchart LR
    MIC[🎙️ Mikrofon] --> SEG[Geräusche ausschneiden<br/>mitlaufendes Grundrauschen]
    SEG --> CLS[Geräusche einordnen<br/>YAMNet + EfficientAT]
    CLS --> FUS[Kategorie entscheiden<br/>Fusionsmodell]
    FUS -->|Sprechen| WH[Sprache als Text<br/>Whisper large-v3-turbo]
    FUS -->|Schnarchen, Husten, …| DB[(Nacht auf dem Handy<br/>session.json + Audio)]
    WH --> DB
    DB --> UI[Rückblick · Kalender · Gemerkt]
```

1. **Aufnahme** – ein Vordergrund-Dienst nimmt mit 16 kHz mono auf. Der Segmenter vergleicht jedes
   100-ms-Stück mit dem mitlaufenden Grundrauschen und schneidet Clips mit kurzem Vorlauf aus. Lange
   Geräusche werden alle 30 s geteilt, damit die Auswertung nachts Schritt hält.
2. **Geräusche einordnen** – zwei AudioSet-Modelle hören jeden Clip: YAMNet (feine Zeitauflösung,
   0,975-s-Fenster) und EfficientAT `mn40_as_ext` (hohe Genauigkeit, 3-s-Fenster).
3. **Kategorie entscheiden** – eine kleine logistische Regression verbindet beide (38 Merkmale) zu
   *Sprechen, Schnarchen, Husten, Niesen* oder *Geräusch*. Trainiert wurde sie nur mit frei
   lizenzierten Aufnahmen.
4. **Sprache als Text** – Sprechen wird mit Whisper large-v3-turbo aufgeschrieben (whisper.cpp, auf
   der CPU). Deutliche Sprache mit brauchbarem Text wird zu *Sprechen*, alles andere zu *Murmeln*.
   Typische Whisper-Phantasien bei Stille („Untertitel im Auftrag des ZDF“, „Thanks for watching“)
   werden herausgefiltert.
5. **Speicherung** – jede Nacht ist ein Ordner mit `session.json` und den Clips; ausgewertete Clips
   werden zu AAC komprimiert (etwa 8× kleiner).

### Verwendete Modelle

| Schritt | Modell | Herkunft | Lizenz | Laufzeit |
|---|---|---|---|---|
| Sprache als Text | Whisper large-v3-turbo q8_0 (vorläufiger Text: small q5_1) | [OpenAI](https://github.com/openai/whisper), ggml von [whisper.cpp](https://huggingface.co/ggerganov/whisper.cpp) | MIT | whisper.cpp (JNI) |
| Geräusche, feine Zeitauflösung | YAMNet (AudioSet, 521 Klassen) | [Google](https://github.com/tensorflow/models/tree/master/research/audioset/yamnet) | Apache-2.0 | LiteRT |
| Geräusche, hohe Genauigkeit | EfficientAT `mn40_as_ext` (AudioSet mAP 0,487) | [JKU Linz](https://github.com/fschmid56/EfficientAT) (Schmid, Koutini, Widmer) | MIT | ONNX Runtime |
| Ereignis-Fusion | Logistische Regression (38 Merkmale), trainiert mit CC0-/CC-BY-Aufnahmen | dieses Projekt | Apache-2.0 | Kotlin |

Whisper, YAMNet und EfficientAT sind unverändert übernommen; Whisper nutzt die App in einer verkleinerten Fassung (q8_0: Gewichte mit 8 statt 16 Bit). Sie läuft auf dem Handy fast viermal so schnell wie das Original (15 s statt 56 s pro Satz) und ist genauso genau. YAMNet und
EfficientAT kennen Hunderte Geräusche. Selbst trainiert ist nur ein eigenes kleines Modell, das ihre Ergebnisse und zwei
Klangmerkmale auswertet und daraus die Geräusche im Schlafzimmer bestimmt: *Sprechen, Schnarchen, Husten, Niesen* oder *Geräusch*; ob Sprechen oder Murmeln, entscheidet danach
Whisper. Trainiert wurde sie mit frei lizenzierten Aufnahmen (FSD50K, Freesound, Multilingual LibriSpeech), gemessen mit
5-facher Kreuzvalidierung, also immer an Aufnahmen, die beim Training nicht dabei waren ([Trainingsdaten](docs/TRAINING_DATA.md)).

Mehr dazu (auf Englisch): [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) · [docs/NIGHT_RELIABILITY.md](docs/NIGHT_RELIABILITY.md)

## Erkennungsqualität
Gemessen auf einem frei lizenzierten Benchmark mit 478 Clips (FSD50K, Freesound, Multilingual
LibriSpeech Deutsch). Jeder Clip ist wie eine echte Aufnahme eingebettet (Vorlauf, Raumrauschen).
5-fache Kreuzvalidierung: Das Modell sieht seine Testclips nie.

| Kategorie | Richtig |
|---|---|
| Sprechen (normal / leise) | 100 % / 100 % |
| Murmeln (synthetisch) | 96,7 % |
| Schnarchen | 85,0 % |
| Husten | 92,5 % |
| Niesen | 82,5 % |
| Atmen (darf nicht als Schnarchen zählen) | 75,0 % |
| Andere Geräusche | 98,5 % |
| **Durchschnitt (macro)** | **91,3 %** |

Wortfehlerrate von Whisper (Deutsch, 40 Sprecher): **6,5 %** deutlich, 6,9 % leise, 17,0 % genuschelt – so genau wie das unkomprimierte Modell.

**Ehrliche Grenzen:** Das Murmeln im Benchmark ist synthetisch, echtes Sprechen im Schlaf klingt
anders. Am schwächsten sind Atmen gegenüber Schnarchen und Niesen gegenüber Husten.
Details: [docs/BENCHMARK.md](docs/BENCHMARK.md).

## Voraussetzungen
| | |
|---|---|
| Android | 8.0 oder neuer (API 26+), **arm64** |
| Arbeitsspeicher | 6 GB RAM oder mehr empfohlen (Whisper braucht beim Aufschreiben ≈ 1 GB) |
| Speicherplatz | ≈ 1,4 GB für die App (alle Modelle enthalten) + mindestens 1 GB frei für Aufnahmen |
| Geschwindigkeit | Gemessen auf einem Dimensity 9400: Clip einordnen ≈ 2 s, ein Ereignis aufschreiben ≈ 15 s (im Hintergrund ≈ 25 s). Langsamere Handys holen das später in der Nacht nach. |
| Nachts | Ladegerät empfohlen; die App warnt unter 15 % Akku und unter 1 GB freiem Speicher. |

## Installation
1. `Moonlight-<version>.apk` auf der Seite [Releases](https://github.com/netperformance/Moonlight/releases) herunterladen.
2. Auf dem Handy öffnen und die Installation aus dieser Quelle erlauben, wenn danach gefragt wird.
3. Moonlight starten, Mikrofon und Benachrichtigungen erlauben.
4. Einmal „Nachts zuverlässig aufnehmen“ auf der Startseite durchgehen (siehe unten).

## Nachts zuverlässig aufnehmen (Xiaomi / HyperOS)
Viele Handys beenden Apps im Hintergrund nachts. Moonlight führt durch eine einmalige Einrichtung:
1. **Akku-Optimierung ausschalten** für Moonlight (System-Dialog).
2. **Autostart erlauben** (Xiaomi, Redmi, POCO: Sicherheit → Autostart; andere Handys:
   Akku → Keine Einschränkungen).
3. **Moonlight in der Übersicht sperren** (Xiaomi: Übersicht der zuletzt genutzten Apps öffnen,
   Moonlight gedrückt halten, auf das Schloss tippen).

Beendet das Handy eine Nacht trotzdem, bleibt alles bis dahin erhalten, und der Rückblick zeigt, wann
die Aufnahme aufgehört hat.

## Selbst bauen
Voraussetzungen: JDK 17–21, Android SDK 35, NDK `27.2.12479018`, CMake `3.22.1`.

```bash
git clone --recursive https://github.com/netperformance/Moonlight.git   # whisper.cpp ist ein Submodul
cd Moonlight
./gradlew testDebugUnitTest assembleDebug   # klappt auch ohne Modelle (die App kann dann nichts auswerten)
```

**Modelle** (≈ 1,3 GB, nicht im Git):
```bash
scripts/download_models.sh            # Windows: scripts\download_models.ps1
# EfficientAT wird einmal aus den PyTorch-Gewichten exportiert:
pip install -r tools/eval/requirements.txt
git clone https://github.com/fschmid56/EfficientAT tools/eval/ext/EfficientAT
python tools/eval/export_onnx.py mn40_as_ext && cp tools/eval/models/mn40_as_ext.onnx app/src/main/assets/
```

**Signieren** (optional): `keystore/keystore.properties` anlegen (steht in `.gitignore`)
```properties
storeFile=/pfad/zu/release.jks
storePassword=…
keyAlias=…
keyPassword=…
```
oder die Umgebungsvariablen `MOONLIGHT_STORE_FILE`, `MOONLIGHT_STORE_PASSWORD`,
`MOONLIGHT_KEY_ALIAS`, `MOONLIGHT_KEY_PASSWORD` setzen. Ohne sie erzeugt `assembleRelease` eine
unsignierte APK.

**Prüfungen:** `./gradlew ktlintCheck testDebugUnitTest lintDebug` – Unit-Tests, ein Vergleichstest
der Erkennung zwischen Python und Kotlin und Screenshot-Tests (`-Proborazzi.test.record=true` rendert
die Screens nach `app/build/outputs/roborazzi`).

## Projektstruktur
```
app/src/main/java/de/aaron/moonlight/
  audio/      Aufnahme-Dienst, Segmentierung, Ablauf der Nächte, WAV/AAC
  analysis/   YAMNet, EfficientAT, Ereigniserkennung, Whisper (JNI), Arbeitswarteschlange
  data/       Datenmodell, JSON-Speicherung, Einstellungen, Sprache, Export
  ui/         Jetpack-Compose-Screens und das Design „Dämmerung“
app/src/main/cpp/     JNI-Brücke + whisper.cpp (Submodul, v1.9.6)
app/src/main/res/     Texte: values (Englisch), values-de (Deutsch)
tools/eval/           Python-Benchmark, Training des Fusionsmodells, ONNX-Export
docs/                 Architektur, Benchmark, Trainingsdaten, Wording, Screenshots
```

## Mitmachen
Beiträge sind willkommen – siehe [CONTRIBUTING.md](CONTRIBUTING.md) und den
[Verhaltenskodex](CODE_OF_CONDUCT.md). Am wertvollsten sind echte Daten: Mit dem Diagnose-Export
(Einstellungen → Für Profis) kannst du Nächte teilen, um die Erkennung zu verbessern.
Änderungen stehen im [CHANGELOG](CHANGELOG.md).

## Lizenz
© 2026 Aaron Kreis ([aaron.de](https://aaron.de)).

Lizenziert unter der [Apache License 2.0](LICENSE). Bei jeder Weitergabe müssen die Datei
[NOTICE](NOTICE) und der Urheberhinweis erhalten bleiben.

Software und Modelle Dritter (whisper.cpp, Whisper, YAMNet, EfficientAT, LiteRT, ONNX Runtime,
Schrift Nunito, …): [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
Trainings- und Benchmark-Daten (alle CC0 / CC BY) mit Quellenangaben:
[docs/TRAINING_DATA.md](docs/TRAINING_DATA.md).
