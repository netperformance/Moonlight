# Night reliability (8 h on a real phone)

Goal: when you stop the recording in the morning, the review is there **immediately**; at most the
very last speech event is still being transcribed (shown as "Sprache wird noch ausgewertet …").

## Why 0.0.3 was slow
0.0.3 already analysed segments during the night, but
1. all models (EfficientAT 278 MB, Whisper turbo 574 MB) were loaded only when the **first** sound arrived
   – that alone costs tens of seconds on a phone,
2. Whisper ran for **every** speech-like event in the same queue as the sound classification, so sound
   results waited behind slow transcriptions,
3. after "stop" the app showed a waiting screen until the queue was empty.

## What 0.0.4 does
| Topic | Behaviour |
|---|---|
| Continuous processing | Every finished segment is queued at once. Single worker thread, priorities: warm-up → **sound classification** (stage 1, ~seconds) → **transcription** (stage 2) → callbacks. Sound events appear in the night while you sleep. |
| Warm models | All models load when recording starts and stay in memory all night; released after the last work item. Whisper is streamed from the APK asset (no copy), EfficientAT is memory-mapped. |
| Catch-up mode | Normally one speech event per Whisper call (best quality). From 3 open speech events on, short events are bundled into one 30-s window: **≈ 4× faster**, ~11 % of words differ (tools/eval/batch_test.py). |
| Stop | The review opens immediately. Work still open (normally only the last segment) finishes in the background service; affected events show "wird noch ausgewertet". |
| Persistent queue | The state lives in `session.json` (`analyzed=false` segments, `pending=true` events). After an app kill/crash the queue is rebuilt on the next app start (`Analyzer.resumePending`). |
| Process killed by the system | Heartbeat every 60 s. A night without end time is closed with the last heartbeat and marked "unterbrochen"; the review says "Die Aufnahme lief von 23:04 bis 02:13 …". Service is `START_STICKY`; Android 14+ does not allow restarting a microphone service from the background, so the analysis is resumed instead. |
| Phone restart | `BOOT_COMPLETED`: the night is closed as interrupted and a notification explains it (no automatic re-start – not allowed for microphone services). |
| HyperOS / MIUI | One-time setup screen ("Nachts zuverlässig aufnehmen"): battery optimisation off (system dialog), autostart on (Xiaomi security center), lock the app in recents. Shown on the Today screen until battery optimisation is off. |
| Microphone taken by a call/other app | Read errors → the recorder is reopened every 3 s; open segment is closed. While another app silences the mic, nothing is recorded (no crash). |
| Heat | `PowerManager.currentThermalStatus`: from MODERATE Whisper uses half the threads; SEVERE pauses 10 s between tasks, CRITICAL 60 s. Processing slows down, never stops. |
| Battery | Before start: warning below 15 % (not charging), hint "Ladegerät empfohlen" below 50 %. Partial wake lock only while recording/analysing. |
| Storage | Warning before start if < 1 GB free. Old nights are cleaned (7/30 days/never); saved moments are kept. |
| Time zone / DST | All times are stored as UTC epoch milliseconds and formatted in the current zone; a DST switch at night does not reorder or lose events. |
| Atomic writes | `session.json` is written to a temp file and renamed; WAV files are written in one go after the segment is complete. |

## Numbers
PC (Ryzen-class CPU, 8 threads), Whisper large-v3-turbo q5_0, full 30-s context:
- one short speech event: **~8 s**; 12 events bundled: 24.9 s instead of 96 s.
- shortening Whisper's encoder context (`audio_ctx`) to the clip length: 1.1–1.9× faster but 22–99 % of
  words change → **rejected** (quality first).
- EfficientAT mn40 per 3-s window: ~100 ms (4 threads).

Phone: measurement tools are prepared (`whisper-cli`/`whisper-bench` and an ONNX Runtime benchmark,
cross-compiled for arm64) and run from `/data/local/tmp` via adb – **pending, phone was not connected**.

Projection with `tools/eval/night_sim.py` (single worker, 8 h, 25 % of events contain speech, worst case:
speech in the last seconds before stop):

| Whisper per event on the phone | Max. backlog during the night | Wait after stop for the *last* event |
|---|---|---|
| 15 s | ~1 min | ~16 s |
| 30 s | ~1 min | ~31 s |
| 60 s | ~2.5 min | ~61 s |

Sound categories of all events are ready within ~1–2 s after stop in every case; only the text of the
last speech event may still follow.

## Storage per night
Segments are recorded as WAV (16 kHz mono, 32 KB/s) because the analysis needs PCM. As soon as a
segment is fully analysed (sounds + speech) it is compressed to **AAC-LC 32 kbit/s in .m4a (4 KB/s,
8× smaller)** by a low-priority queue step; the waveform bars are stored in session.json, so the UI
never has to decode audio. If encoding fails, the WAV is kept.

| Sound share of an 8-h night | WAV (0.0.3) | AAC (0.0.4) | 30 nights AAC |
|---|---|---|---|
| 5 % | 46 MB | ≈ 6 MB | ≈ 0.2 GB |
| 20 % | 184 MB | ≈ 23 MB | ≈ 0.7 GB |

The AAC encoder (MediaCodec + MediaMuxer) is not covered by JVM tests and must be checked on the phone.

## Battery (estimate, to be measured)
Recording loop ≈ 1–2 %/h; analysis depends on how much is spoken (Whisper uses the big cores).
Expected 10–25 % for a night without charger. Measurement: `adb shell dumpsys batterystats` over a night.

## If the phone needs more than ~10 s for the last speech event
Options, in this order:
1. **Provisional text:** on "stop", transcribe the last open speech event with the small model
   (ggml-small, ~3–4× faster) immediately and show it; the large-v3-turbo text replaces it a few seconds later.
2. **Transcribe while the sleeper is still talking:** start Whisper on the first seconds of a long
   speech segment before it ends (streaming), so only the tail is left at the end.
3. GPU backend for whisper.cpp (Vulkan/OpenCL) if it is stable on the device.

## Open / risks
- Phone measurements (load time, real-time factor, RAM peak via `dumpsys meminfo`).
- RAM: Whisper turbo (~0.8 GB) + EfficientAT (~0.3 GB) + LiteRT; fine on 8–16 GB phones, may be
  killed on 4 GB phones → then load Whisper only when needed.
- GPU/NPU backends (Vulkan/OpenCL for whisper.cpp, NNAPI/GPU delegate) not yet evaluated.
