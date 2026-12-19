# Architecture

Moonlight is a single-module Android app (Kotlin, Jetpack Compose) with a small C++ JNI layer.

```mermaid
flowchart LR
    MIC[Microphone] --> RS[RecorderService<br/>foreground service]
    RS --> SEG[Segmenter<br/>noise floor, pre-roll, split]
    SEG -->|seg_N.wav| STORE[(SessionStore<br/>sessions/&lt;id&gt;/session.json)]
    SEG --> AN[Analyzer<br/>sounds + speech workers]
    AN --> YAM[Yamnet<br/>LiteRT]
    AN --> EFF[EfficientAt<br/>ONNX Runtime]
    YAM --> DET[EventDetector<br/>windows → events → fusion]
    EFF --> DET
    DET -->|speech events| WH[WhisperEngine → WhisperLib (JNI) → whisper.cpp]
    DET --> STORE
    WH --> STORE
    STORE --> UI[Compose UI<br/>Today · Review · Calendar · Saved · Settings]
    RS --> STATE[RecorderState<br/>StateFlow] --> UI
```

## Packages
| Package | Responsibility | Key classes |
|---|---|---|
| `audio` | Recording in a foreground service, segmentation, WAV files | `RecorderService`, `Segmenter` (pure, tested), `WavIO`, `RecorderState` |
| `analysis` | On-device ML: tagging, event detection, transcription | `Analyzer`, `Yamnet`, `EfficientAt`, `EventDetector`, `Dsp`, `WhisperEngine`, `WhisperLib` |
| `data` | Domain model, persistence, settings, export | `Models.kt` (`Session`, `Segment`, `Event`, `Category`), `SessionStore`, `SessionJson` (pure, tested), `Prefs`, `DiagnoseExport` |
| `ui` | Compose screens and the "Dämmerung" design system | `TodayScreen`, `RecordingScreen`, `ReviewScreen`, `CalendarScreen`, `FavoritesScreen`, `SettingsScreen`, `Components`, `Theme` |
| `cpp` | JNI bridge to whisper.cpp | `whisper_jni.cpp` |

## Threading
- **Recording**: one high-priority thread inside `RecorderService` reads 100 ms frames from
  `AudioRecord` and feeds the `Segmenter`; a partial wake lock is held while recording and analysing.
- **Analysis**: `Analyzer` uses a `WorkQueue` with two independent worker threads. The *sounds*
  lane sorts every finished clip (stage 1, ~2 s) and never waits for Whisper, so events appear and
  are counted at once. The *speech* lane runs Whisper (stage 2), compression and callbacks. After
  "stop" the service waits until both lanes are empty (`whenDrained`), then releases the models
  and stops itself – unless a new night has started meanwhile.
- **UI**: reads `RecorderState.status` and `SessionStore.version` (`StateFlow`s); file access runs on
  `Dispatchers.IO`.

## Event detection (v2)
1. YAMNet scores per 0.975 s window (hop 0.25 s) → group scores (speech, snore, cough, sneeze,
   breathing, laughter) + window level.
2. Window labels (max group, "other" below 0.15, "quiet" below floor + 6 dB), mode filter over 5 windows.
3. Events = active regions, split where the label changes for ≥ 1 s.
4. Per event a 38-dim feature vector (YAMNet + EfficientAT group statistics + low-frequency ratio
   + spectral flatness) → logistic regression (`assets/event_lr.json`) → category.
5. Speech events → Whisper. Clear speech with usable text → *Sprechen*, otherwise *Murmeln*.

The Kotlin code is a 1:1 port of `tools/eval/pipeline_v2.py`; `PortTest` checks equality on
fixtures exported from Python.

## Persistence
One folder per night: `files/sessions/<yyyyMMdd_HHmmss>/` with `seg_N.wav` (16 kHz mono PCM16)
and `session.json` (written atomically via a temp file). Enum names in JSON (`SPRECHEN`, …) are a
stable file format and must not be renamed.

## Native code
`app/src/main/cpp/CMakeLists.txt` builds whisper.cpp (submodule, tag v1.9.6) statically with
`-O3`, `armv8.2-a+fp16+dotprod`, no OpenMP, plus `libwhisper_jni.so`. The default model is
streamed directly from the uncompressed APK asset (no copy). Only `arm64-v8a` is built.
