<img src="docs/icon-512.png" width="96" align="right">

# Moonlight 🌙

**Moonlight listens while you sleep and tells you in the morning what happened** – talking,
mumbling, snoring, coughing, sneezing – with the spoken words transcribed.
Everything runs **offline on the phone**: the app has no internet permission and sends no data anywhere.

Created by **Aaron Kreis ([aaron.de](https://aaron.de))**.

> 🇩🇪 Moonlight hört nachts mit und zeigt dir morgens, ob du gesprochen, gemurmelt, geschnarcht,
> gehustet oder geniest hast – inklusive Text des Gesprochenen. Alles läuft offline auf dem Handy.
> Die App ist derzeit auf Deutsch.

<p>
<img src="docs/screens/1_heute.png" width="200"> <img src="docs/screens/3_rueckblick.png" width="200">
<img src="docs/screens/4_kalender.png" width="200">
</p>

## Features
- One slide to start ("Ab ins Traumland"); the phone screen dims while recording.
- Sound events are cut out automatically (adaptive noise floor), each event is classified and
  speech is transcribed with Whisper.
- Morning review with a plain-language summary, waveform playback, saving favourite moments,
  calendar of nights, automatic clean-up of old nights.
- German and English (app texts and transcription; "Automatic" detects other spoken languages).
- Diagnostics export (ZIP via the Android share sheet) – only if *you* share it.

## How recognition works
| Step | Model | Runs |
|---|---|---|
| Sound tagging, fine timing | YAMNet (AudioSet, 521 classes), 0.975 s windows | LiteRT |
| Sound tagging, high accuracy | EfficientAT `mn40_as_ext` (AudioSet mAP 0.487), 3 s windows | ONNX Runtime |
| Event fusion | logistic regression over both + 2 spectral features | Kotlin |
| Speech → text | Whisper large-v3-turbo (q5_0) | whisper.cpp (JNI) |

Measured on a freely licensed 478-clip benchmark (FSD50K, Freesound, German speech) the macro accuracy
is 91.3 %; see [docs/BENCHMARK.md](docs/BENCHMARK.md) and [docs/TRAINING_DATA.md](docs/TRAINING_DATA.md).

## Building
Requirements: JDK 17–21, Android SDK 35, NDK `27.2.12479018`, CMake `3.22.1`.

```bash
git clone --recursive <this repo>          # whisper.cpp is a git submodule
./gradlew testDebugUnitTest assembleDebug  # works without models (app then cannot analyse)
```

Models (≈ 860 MB, not in git):
```bash
scripts/download_models.sh                 # Windows: scripts\download_models.ps1
# EfficientAT has to be exported once from its PyTorch weights:
pip install -r tools/eval/requirements.txt
git clone https://github.com/fschmid56/EfficientAT tools/eval/ext/EfficientAT
python tools/eval/export_onnx.py mn40_as_ext && cp tools/eval/models/mn40_as_ext.onnx app/src/main/assets/
```

Release signing (optional): create `keystore/keystore.properties`
```
storeFile=keystore/release.jks
storePassword=…
keyAlias=…
keyPassword=…
```
or set `MOONLIGHT_STORE_FILE`, `MOONLIGHT_STORE_PASSWORD`, `MOONLIGHT_KEY_ALIAS`,
`MOONLIGHT_KEY_PASSWORD`. Without it `assembleRelease` produces an unsigned APK.

## Project layout
See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

```
app/src/main/java/de/aaron/moonlight/
  audio/     recording service, segmentation, WAV I/O
  analysis/  YAMNet, EfficientAT, event detection, Whisper (JNI)
  data/      models, JSON persistence, settings, diagnostics export
  ui/        Jetpack Compose screens and design system
app/src/main/cpp/   JNI bridge + whisper.cpp submodule
tools/eval/         Python benchmark, training of the event fusion, ONNX export
```

## Privacy
- No `INTERNET` permission (removed explicitly in the manifest, checked in CI).
- Recordings stay in the app's private storage; old nights are deleted automatically
  (7 / 30 days / never), saved moments are kept.
- Recording other people may require their consent – please respect local law.

## Contributing
See [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).

## License
Copyright 2026 Aaron Kreis ([aaron.de](https://aaron.de)).
Licensed under the [Apache License 2.0](LICENSE); keep the [NOTICE](NOTICE) when redistributing.
Third-party components: [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
