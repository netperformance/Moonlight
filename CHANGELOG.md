# Changelog

All notable changes are documented here. Versions follow `0.0.x` until the first public release.

## [0.0.9] – unreleased
### Changed
- Review: newest events on top (was oldest first), across all recordings of a night; clips still
  being analysed appear at the very top. "Gemerkt" uses the same order and the same sort options
  (Neueste zuerst / Älteste zuerst / Länge / Lautstärke).
- "Gemerkt": every moment has the same heart + bin block as in the review. The heart un-saves it
  (it stays in the review), the bin deletes it everywhere – with "Rückgängig" like in the review.

## [0.0.8] – 2026-12-20
### Fixed
- Recording screen: no more "Noch keine Ereignisse". Before the first event the counter is hidden;
  while a sound is being recorded it says "Ich höre gerade etwas …" (a clip only ends after 3 s of
  quiet, so the counter cannot move while you are still talking), then "Wird ausgewertet …" until the
  clip is sorted and counted. "Neue Aufnahmen werden ausgewertet …" was also shown for leftover work
  of earlier recordings – it now only refers to the current recording.
- After a clip had played to the end, its button kept showing "pause" instead of "play". Playback
  only ended at the exact event end (+0.5 s padding); when the file ended earlier the player stopped
  silently and the button never switched back. Now the end of the file or a stopped player also ends
  playback, the progress resets, and tapping again plays from the start (review and saved).
- Transcription took 40–80 s per sentence on the phone. Cause: the 5-bit model (q5_0) has to be
  unpacked for every calculation, which is slow on ARM – especially on the efficiency cores where
  Android runs a background app. Whisper large-v3-turbo now ships as **q8_0**: 15 s instead of
  19–29 s with all cores, 25 s instead of 82 s on the efficiency cores, and as accurate as the
  unquantized model (German WER 6.5 / 6.9 / 17.0 % vs. 6.7 / 7.0 / 18.2 % for q5_0). The APK grows
  by 300 MB (≈ 1.4 GB); measurements in docs/BENCHMARK.md.
- Several recordings in one night (start → stop → start …) showed only the newest one; earlier
  recordings disappeared from the review once their analysis finished. No data was lost – each
  recording is its own folder – but the review, Today tile and calendar now show a **night** as all
  recordings started on the same sleep day (noon to noon): events merged chronologically, duration =
  recorded time, and a line "3 Aufnahmen: 23:04–02:13, …". Saved moments are grouped per night.

## [0.0.7] – 2026-12-20
### Fixed
- Sorting a new clip waited behind a running Whisper transcription (up to a minute on the efficiency
  cores). Analysis now runs on two independent workers: sounds are sorted and counted at once while
  Whisper works in parallel.
- While clips were still being analysed, the review said "Es war eine ruhige Nacht" / "Alles ruhig".
  Now it says "Wird ausgewertet … – Deine Aufnahmen werden gerade ausgewertet und sind gleich da." and
  shows a calm placeholder per clip ("02:14 Uhr · wird ausgewertet …") that turns into the events as
  soon as they are ready. Same on the Today tile and in the calendar. "Quiet night" only appears when
  everything is analysed and nothing was found.

## [0.0.6] – 2026-12-19
### Fixed
- "Ab ins Traumland" snapped back after the first night: a new night was refused until the previous
  night was completely analysed (several minutes). A night can now always be started; the older
  analysis continues in the background and keeps the models warm.
- Whisper took ~50 s per clip when HyperOS moved the app to the 4 efficiency cores, because it still
  ran 8 threads. The thread count now follows the cores the app may currently use.
### Changed
- Night durations under one minute are not shown ("2 Ereignisse" instead of "2 Ereignisse · 0 Min").

## [0.0.5] – 2026-12-19
### Added
- Language settings: app language (System / Deutsch / English, also in Android's per-app language
  settings on Android 13+) and the language spoken in your sleep for the transcription
  (Deutsch / English / Automatic; follows the app language until chosen). Full English translation;
  dates and times follow the app language. Whisper hallucination filter for English as well.
### Fixed
- Live counter stayed at "Noch keine Ereignisse" during a recording: a clip only ended after 3 s
  below the threshold, and the noise floor never rose while it was loud, so with lasting background
  noise nothing was analysed before "stop". The floor now drifts up slowly while loud, and clips are
  split after 30 s (was 60 s). Every clip is traceable with `adb logcat -s MoonlightClip`.
### Changed
- Settings "Was möchtest du aufzeichnen?": switched-off categories are still detected (so snoring is
  not mistaken for speech) but not stored; clips containing only such events are deleted. Snoring is
  off by default. Wording reviewed throughout the app (docs/WORDING.md).

## [0.0.4] – 2026-12-19
### ⚠️ Breaking
- New app ID **`de.aaron.moonlight`** and a **new signing key**. Moonlight 0.0.4 cannot be installed
  over 0.0.3 (`de.aaron.sleeptalk`): uninstall the old app first. Its nights are lost unless you
  export them before (Settings → Für Profis → Diagnose exportieren → „Exportieren“ or „Teilen“).
### Changed
- Sound fusion model retrained only on freely licensed audio (FSD50K/Freesound CC0 + CC BY, MLS);
  ESC-50 (non-commercial) removed. Benchmark: 91.3 % macro on the free test set.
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
