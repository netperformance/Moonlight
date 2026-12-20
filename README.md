<p align="center">
  <img src="docs/icon-512.png" width="128" alt="Moonlight app icon">
</p>

<h1 align="center">Moonlight</h1>

<p align="center">
  <b>Finds out what happens while you sleep – privately, on your phone.</b><br>
  Talking · Mumbling · Snoring · Coughing · Sneezing – with the spoken words as text.
</p>

<p align="center">
  <b>English</b> · <a href="README.de.md">Deutsch</a>
</p>

<p align="center">
  <img alt="Platform" src="https://img.shields.io/badge/platform-Android%208%2B%20(arm64)-3b2f6b">
  <img alt="Offline" src="https://img.shields.io/badge/100%25-offline-9e5e86">
  <img alt="License" src="https://img.shields.io/badge/license-Apache--2.0-7a4f8e">
</p>

---

Moonlight runs AI models directly on the phone: OpenAI's [Whisper large-v3-turbo](https://github.com/openai/whisper) writes down what is said,
while Google's [YAMNet](https://github.com/tensorflow/models/tree/master/research/audioset/yamnet) and [EfficientAT](https://github.com/fschmid56/EfficientAT) from JKU Linz recognise sounds such as snoring, coughing or sneezing.

Moonlight listens while you sleep and tells you in the morning what happened: whether you talked,
mumbled, snored, coughed or sneezed – and **what** you said. Every moment can be played back, saved
and shared.

All of it runs **offline on the phone**. The app has no internet permission; recordings never leave
the device unless you share them yourself.

Created by **Aaron Kreis ([aaron.de](https://aaron.de))**.

### Download
<p>
  <a href="https://github.com/netperformance/Moonlight/releases/download/v0.0.9/Moonlight-0.0.9.apk"><img alt="Download Moonlight 0.0.9 (APK)" src="https://img.shields.io/badge/Download-Moonlight%200.0.9%20APK-7a4f8e?style=for-the-badge"></a>
</p>

**[Moonlight-0.0.9.apk](https://github.com/netperformance/Moonlight/releases/download/v0.0.9/Moonlight-0.0.9.apk)** (≈ 1.4 GB, all models included) · newer versions: [Releases](https://github.com/netperformance/Moonlight/releases).
Open the file on your Android phone and allow installing from this source when asked – see [Installation](#installation).

<p align="center">
  <img src="docs/screens/en/1_heute.png" width="230" alt="Today screen">
  <img src="docs/screens/en/3_rueckblick.png" width="230" alt="Review of the night">
  <img src="docs/screens/en/5_gemerkt.png" width="230" alt="Saved moments">
</p>

## Contents
- [Features](#features)
- [Screenshots](#screenshots)
- [Privacy](#privacy)
- [How it works](#how-it-works) · [Models](#models)
- [Recognition quality](#recognition-quality)
- [Requirements](#requirements)
- [Installation](#installation)
- [Reliable recording at night (Xiaomi / HyperOS)](#reliable-recording-at-night-xiaomi--hyperos)
- [Building from source](#building-from-source)
- [Project structure](#project-structure)
- [Contributing](#contributing)
- [License](#license)

## Features
- **One slide to start** – “Off to dreamland”. The screen dims while recording.
- **Automatic detection** – sounds are cut out automatically (adaptive noise floor) and sorted into
  *talking, mumbling, snoring, coughing, sneezing* or *noise* while you sleep.
- **Speech to text** – what you say in your sleep is transcribed with Whisper large-v3-turbo.
- **Morning review** – a summary in plain words (“Talked 3×, mumbled 3×, snored briefly …”), each
  event with time, length, waveform and playback. Save it with the heart, delete it with the bin.
- **Filter and sort** – by category or saved moments; sort by time, length or loudness.
- **Calendar of your nights** – see at a glance which nights were busy.
- **Saved moments** – kept forever, even when old nights are deleted; download, share or delete them.
- **You decide what is recorded** – talking & mumbling, snoring and coughing & sneezing can be
  switched off; switched-off categories are detected but not stored.
- **German and English** – app texts and speech recognition, set separately
  (“Which language do you speak in your sleep?” – German, English or Automatic).

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screens/en/1_heute.png" width="220" alt="Today"><br><b>Today</b><br>Start with one slide</td>
    <td align="center"><img src="docs/screens/en/2_aufnahme.png" width="220" alt="Recording"><br><b>Recording</b><br>Dimmed screen, live counter</td>
    <td align="center"><img src="docs/screens/en/3_rueckblick.png" width="220" alt="Review"><br><b>Review</b><br>Play, save, delete</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/en/3b_rueckblick_filter.png" width="220" alt="Filtered review"><br><b>Filtered review</b><br>e.g. only talking</td>
    <td align="center"><img src="docs/screens/en/3c_filter_blatt.png" width="220" alt="Filter and sort"><br><b>Filter and sort</b><br>Categories with counts</td>
    <td align="center"><img src="docs/screens/en/4_kalender.png" width="220" alt="Calendar"><br><b>Calendar</b><br>All your nights</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/en/5_gemerkt.png" width="220" alt="Saved"><br><b>Saved</b><br>Download, share, delete</td>
    <td align="center"><img src="docs/screens/en/5b_gemerkt_filter.png" width="220" alt="Saved, filtered"><br><b>Saved, filtered</b><br>Sorted by length</td>
    <td align="center"><img src="docs/screens/en/6_einstellungen.png" width="220" alt="Settings"><br><b>Settings</b><br>What to record, language</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/en/7_profi.png" width="220" alt="For experts"><br><b>For experts</b><br>About, diagnostics, own model</td>
    <td align="center"><img src="docs/screens/en/8_lizenzen.png" width="220" alt="Licenses"><br><b>Licenses</b><br>Open source notices</td>
    <td align="center"><img src="docs/screens/en/9_zuverlaessig.png" width="220" alt="Reliable at night"><br><b>Reliable at night</b><br>One-time setup</td>
  </tr>
</table>

<p align="center">
  <img src="docs/icon_masks.png" width="480" alt="App icon on different launcher shapes"><br>
  <sub>The app icon on different launcher shapes.</sub>
</p>

*The screenshots are rendered from the app's code with sample data (`ScreenshotTest`).*

## Privacy
- **No internet permission.** `INTERNET` and `ACCESS_NETWORK_STATE` are removed explicitly in the
  [manifest](app/src/main/AndroidManifest.xml) (`tools:node="remove"`), and CI fails if the merged manifest contains it.
  You can verify it yourself: `aapt2 dump badging Moonlight.apk | grep permission`.
- **No accounts, no analytics, no cloud.** All models are inside the APK and run on the phone.
- **Your recordings stay private** in the app's own storage. They only leave the phone if you
  share a moment or export diagnostics yourself.
- **Automatic deletion** of old nights (7 / 30 days / never); saved moments are always kept.
- Recording other people may require their consent – please respect the law where you live.

## How it works

```mermaid
flowchart LR
    MIC[🎙️ Microphone] --> SEG[Cut out sounds<br/>adaptive noise floor]
    SEG --> CLS[Sort sounds<br/>YAMNet + EfficientAT]
    CLS --> FUS[Decide category<br/>fusion model]
    FUS -->|talking| WH[Speech to text<br/>Whisper large-v3-turbo]
    FUS -->|snoring, coughing, …| DB[(Night on the phone<br/>session.json + audio)]
    WH --> DB
    DB --> UI[Review · Calendar · Saved]
```

1. **Recording** – a foreground service records 16 kHz mono audio. A segmenter compares each 100 ms
   frame with the adaptive noise floor and cuts out clips with a short pre-roll; long sounds are split
   every 30 s so the analysis keeps up during the night.
2. **Sorting sounds** – two AudioSet models listen to every clip: YAMNet (fine timing, 0.975 s windows)
   and EfficientAT `mn40_as_ext` (high accuracy, 3 s windows).
3. **Deciding the category** – a small logistic regression combines both (38 features) into
   *talking, snoring, coughing, sneezing* or *noise*. It was trained only on freely licensed audio.
4. **Speech to text** – talking is transcribed with Whisper large-v3-turbo (whisper.cpp, on the
   CPU). Clear speech with usable text becomes *talking*, everything else *mumbling*. Typical Whisper
   phantasies on silence (“Thanks for watching”, “Untertitel …”) are filtered out.
5. **Storage** – each night is a folder with `session.json` and the clips; analysed clips are
   compressed to AAC (about 8× smaller).

### Models

| Step | Model | Source | License | Runtime |
|---|---|---|---|---|
| Speech to text | Whisper large-v3-turbo q8_0 (preliminary text: small q5_1) | [OpenAI](https://github.com/openai/whisper), ggml by [whisper.cpp](https://huggingface.co/ggerganov/whisper.cpp) | MIT | whisper.cpp (JNI) |
| Sound tagging, fine timing | YAMNet (AudioSet, 521 classes) | [Google](https://github.com/tensorflow/models/tree/master/research/audioset/yamnet) | Apache-2.0 | LiteRT |
| Sound tagging, high accuracy | EfficientAT `mn40_as_ext` (AudioSet mAP 0.487) | [JKU Linz](https://github.com/fschmid56/EfficientAT) (Schmid, Koutini, Widmer) | MIT | ONNX Runtime |
| Event fusion | Logistic regression (38 features), trained on CC0 / CC BY audio | this project | Apache-2.0 | Kotlin |

Whisper, YAMNet and EfficientAT are used unchanged; Whisper runs in a smaller version (q8_0: weights stored with 8 instead of 16 bits). On the phone it is almost four times as fast as the original (15 s instead of 56 s per sentence) and just as accurate. YAMNet and EfficientAT
know hundreds of sounds. The only part trained in this project is a small model of its own that evaluates their results and
two spectral features and decides between
*talking, snoring, coughing, sneezing* or *noise*; Whisper then decides between talking and mumbling. It was trained on freely
licensed audio (FSD50K, Freesound, Multilingual LibriSpeech) and measured with 5-fold cross-validation, i.e. always on clips
it was not trained on ([training data](docs/TRAINING_DATA.md)).

More: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) · [docs/NIGHT_RELIABILITY.md](docs/NIGHT_RELIABILITY.md)

## Recognition quality
Measured on a freely licensed benchmark with 478 clips (FSD50K, Freesound, Multilingual LibriSpeech
German), each embedded like a real recording (pre-roll, room noise). 5-fold cross-validation: the
model never sees its test clips.

| Category | Correct |
|---|---|
| Talking (normal / quiet) | 100 % / 100 % |
| Mumbling (synthetic) | 96.7 % |
| Snoring | 85.0 % |
| Coughing | 92.5 % |
| Sneezing | 82.5 % |
| Breathing (must not count as snoring) | 75.0 % |
| Other sounds | 98.5 % |
| **Macro average** | **91.3 %** |

Whisper word error rate (German, 40 speakers): **6.5 %** clear, 6.9 % quiet, 17.0 % muffled – as accurate as the unquantized model.

**Honest limits:** mumbling in the benchmark is synthetic, and real sleep-talk sounds different.
The weakest spots are breathing vs. snoring and sneezing vs. coughing.
Details: [docs/BENCHMARK.md](docs/BENCHMARK.md).

## Requirements
| | |
|---|---|
| Android | 8.0 or newer (API 26+), **arm64** |
| Memory | 6 GB RAM or more recommended (Whisper needs ≈ 1 GB while transcribing) |
| Storage | ≈ 1.4 GB for the app (all models included) + at least 1 GB free for recordings |
| Speed | Measured on a Dimensity 9400: sorting a clip ≈ 2 s, transcribing an event ≈ 15 s (≈ 25 s in the background). Slower phones simply catch up later in the night. |
| Night | Charger recommended; the app warns below 15 % battery and below 1 GB free storage. |

## Installation
1. Download `Moonlight-<version>.apk` from the [Releases](https://github.com/netperformance/Moonlight/releases) page.
2. Open it on your phone and allow installing from this source when asked.
3. Start Moonlight, allow the microphone and notifications.
4. Follow “Record reliably at night” on the Today screen once (see below).

## Reliable recording at night (Xiaomi / HyperOS)
Many phones stop background apps at night. Moonlight guides you through a one-time setup:
1. **Turn off battery optimization** for Moonlight (system dialog).
2. **Allow autostart** (Xiaomi, Redmi, POCO: Security → Autostart; other phones: Battery → Unrestricted).
3. **Lock Moonlight in recent apps** (Xiaomi: open recent apps, press and hold Moonlight, tap the lock).

If the phone still ends a night, Moonlight keeps everything up to then and shows in the review when
the recording stopped.

## Building from source
Requirements: JDK 17–21, Android SDK 35, NDK `27.2.12479018`, CMake `3.22.1`.

```bash
git clone --recursive https://github.com/netperformance/Moonlight.git   # whisper.cpp is a submodule
cd Moonlight
./gradlew testDebugUnitTest assembleDebug   # works without models (the app then cannot analyse)
```

**Models** (≈ 1.3 GB, not in git):
```bash
scripts/download_models.sh            # Windows: scripts\download_models.ps1
# EfficientAT is exported once from its PyTorch weights:
pip install -r tools/eval/requirements.txt
git clone https://github.com/fschmid56/EfficientAT tools/eval/ext/EfficientAT
python tools/eval/export_onnx.py mn40_as_ext && cp tools/eval/models/mn40_as_ext.onnx app/src/main/assets/
```

**Release signing** (optional): create `keystore/keystore.properties` (gitignored)
```properties
storeFile=/path/to/release.jks
storePassword=…
keyAlias=…
keyPassword=…
```
or set `MOONLIGHT_STORE_FILE`, `MOONLIGHT_STORE_PASSWORD`, `MOONLIGHT_KEY_ALIAS`,
`MOONLIGHT_KEY_PASSWORD`. Without it `assembleRelease` produces an unsigned APK.

**Checks:** `./gradlew ktlintCheck testDebugUnitTest lintDebug` – unit tests, a Python ↔ Kotlin
port test of the detection, and screenshot tests (`-Proborazzi.test.record=true` renders the
screens to `app/build/outputs/roborazzi`).

## Project structure
```
app/src/main/java/de/aaron/moonlight/
  audio/      recording service, segmentation, night lifecycle, WAV/AAC
  analysis/   YAMNet, EfficientAT, event detection, Whisper (JNI), work queue
  data/       models, JSON persistence, settings, language, export
  ui/         Jetpack Compose screens and the “Dusk” design system
app/src/main/cpp/     JNI bridge + whisper.cpp (submodule, v1.9.6)
app/src/main/res/     texts: values (English), values-de (German)
tools/eval/           Python benchmark, training of the fusion model, ONNX export
docs/                 architecture, benchmark, training data, wording, screenshots
```

## Contributing
Contributions are welcome – see [CONTRIBUTING.md](CONTRIBUTING.md) and the
[Code of Conduct](CODE_OF_CONDUCT.md). The most valuable help is real-world data: with the
diagnostics export (Settings → For experts) you can share nights to improve the detection.
Changes are listed in the [CHANGELOG](CHANGELOG.md).

## License
© 2026 Aaron Kreis ([aaron.de](https://aaron.de)).

Licensed under the [Apache License 2.0](LICENSE). When redistributing, keep the [NOTICE](NOTICE)
file and the copyright notice.

Third-party software and models (whisper.cpp, Whisper, YAMNet, EfficientAT, LiteRT, ONNX Runtime,
Nunito font, …): [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
Training and benchmark data (all CC0 / CC BY) with attributions: [docs/TRAINING_DATA.md](docs/TRAINING_DATA.md).
