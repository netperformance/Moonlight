# Changelog

All notable changes are documented here. Versions follow `0.0.x` until the first public release.

## [0.0.4] – unreleased
### ⚠️ Breaking
- New app ID **`de.aaron.moonlight`** and a **new signing key**. Moonlight 0.0.4 cannot be installed
  over 0.0.3 (`de.aaron.sleeptalk`): uninstall the old app first. Its nights are lost unless you
  export them before (Settings → Für Profis → Diagnose exportieren → „Exportieren“ or „Teilen“).
### Changed
- Sound fusion model retrained only on freely licensed audio (FSD50K/Freesound CC0 + CC BY, MLS);
  ESC-50 (non-commercial) removed. Benchmark: 91.3 % macro on the free test set.
- Settings "Was möchtest du aufzeichnen?": switched-off categories are still detected (so snoring is
  not mistaken for speech) but not stored; clips containing only such events are deleted. Snoring is
  off by default. Wording reviewed throughout the app (docs/WORDING.md).
- Live event counter on the recording screen and in the notification.
- Project renamed from "SleepTalk" to **Moonlight** (code namespace `de.aaron.moonlight`).
- All UI texts moved to `strings.xml` (ready for translations).
- Recording segmentation extracted into `Segmenter`, JSON persistence into `SessionJson`, both unit-tested.
- Release signing reads credentials from `keystore/keystore.properties` or environment variables; no secrets in git.
- JNI bridge hardened against null/invalid arguments.
### Added
- Provisional text after "stop": the small Whisper model shows a first text in ~5 s, the accurate
  large-v3-turbo text replaces it (~20 s on a Dimensity 9400). Whisper now uses all cores ≥ 60 % of the max clock.
- Continuous analysis during the night: warm models, two-stage priority queue, catch-up batching,
  review opens immediately after stop, persistent resume after app kills.
- Analysed clips are compressed to AAC (.m4a, ≈ 8× smaller); waveform stored in session.json.
- Night reliability: battery/storage checks, thermal throttling, HyperOS setup, interrupted nights,
  boot notification, microphone re-open.
- "Über Moonlight" (version, author Aaron Kreis – aaron.de) and an open-source licenses screen.
- ktlint, GitHub Actions CI, contributor docs, third-party notices.

## [0.0.3] – 2026-12-19
### Added
- Design "Dämmerung": Today, Recording, Review, Calendar, Saved, Settings.
- Event detection v2: YAMNet + EfficientAT mn40 + spectral features, per-event categories incl. "Murmeln".
- Whisper large-v3-turbo (q5_0), loaded directly from the APK assets.
- Saving ("Gemerkt") and deleting events with undo; automatic clean-up of old nights.
- Diagnostics export (ZIP via the Android share sheet).
