# Open-source readiness review (2026-12-19)

Scope: whole repository (app, native code, tools, docs) for a public open-source release of
**Moonlight** by Aaron Kreis (aaron.de). Priorities: **Blocker** (must be solved before publishing),
**Sollte** (should, before or soon after 1.0), **Kann** (nice to have).

## Blocker

| # | Finding | Status |
|---|---|---|
| B1 | **Signing key and its password were committed** (`keystore/sleeptalk.jks`, `keystore.properties`). | Removed from the tree, `.gitignore`d, signing now via local file or env vars. **Still in the git history.** Before publishing: (a) publish a **fresh history** (one initial commit of the current tree – simplest and safest), or (b) rewrite with `git filter-repo --path keystore --invert-paths` and verify. In both cases create a **new release key**; the old one must be treated as compromised once anything of the old history leaks. A new key means existing installs must be uninstalled once. |
| B2 | **No LICENSE file.** | Done: Apache-2.0 (LICENSE + NOTICE). Proposal: Apache-2.0 (patent grant, NOTICE file already prepared, compatible with all dependencies: MIT, Apache-2.0, OFL font). SPDX headers already say Apache-2.0; adjust with one search/replace if another license is chosen. |
| B3 | **ESC-50 is CC BY-NC 3.0.** The event fusion `app/src/main/assets/event_lr.json` (38×5 logistic regression) is trained on features of ESC-50 clips; the benchmark uses ESC-50. Whether model weights are "adapted material" is legally unclear; for an Apache-licensed project that may be used commercially this is a risk. | Open. Recommended: retrain the fusion on freely licensed audio only – e.g. FSD50K clips filtered to **CC0 / CC BY** (snoring, cough, sneeze, breathing, speech classes exist), plus own recordings donated under CC0 – then replace `event_lr.json`. ESC-50 may stay as a *private* evaluation set (not redistributed). Effort: ~1 day with `tools/eval`. Multilingual LibriSpeech (CC BY 4.0) is fine with attribution; Common Voice is **not** used. |
| B4 | Git history contains the commit author e-mail address and the old project name. | Decide which e-mail to publish (e.g. GitHub no-reply address); solved together with B1 by a fresh history. |

## Sollte

| # | Finding | Status |
|---|---|---|
| S1 | `applicationId` is still `de.aaron.sleeptalk` (namespace already `de.aaron.moonlight`). Changing it creates a *new* app: the old one has to be uninstalled and its nights are lost (export first). | Open. Proposal: switch to `de.aaron.moonlight` together with the new release key (B1), before the first public build. |
| S2 | Code comments are partly German, partly English. Contributors expect English. | Partly done (new/changed files English). Translate remaining comments. |
| S3 | Global singletons (`SessionStore`, `Prefs`, `Analyzer`, `RecorderState`) make some code hard to test. | Core logic extracted into pure classes (`Segmenter`, `SessionJson`, `EventDetector`, `Dsp`) with tests. Further: constructor injection / small DI. |
| S4 | Navigation uses string routes in `MainActivity`. | Works; replace with a sealed `Screen` type or Navigation Compose. |
| S5 | Model downloads have no checksum verification; EfficientAT must be exported with PyTorch. | Add SHA-256 checks to the download scripts; publish the exported `mn40_as_ext.onnx` as a GitHub release asset. |
| S6 | Recognition is German-only (Whisper language `de`, hallucination list, UI). | UI is translation-ready (strings.xml). Make transcription language configurable. |
| S7 | Performance and battery use on real phones not measured. | Measure analysis time per night on 2–3 devices; document. |
| S8 | Trademark: "Moonlight" has a medium risk (US mark, "Moonlight Game Streaming" app). | Check DPMA/EUIPO before publishing; a distinctive subtitle (e.g. "Moonlight – Sleep Talk") reduces risk. |

## Kann

- Android Lint baseline and detekt in CI (ktlint is set up).
- Gradle version catalog (`libs.versions.toml`), Renovate/Dependabot.
- R8/minify for a smaller APK (needs keep rules for JNI classes).
- More UI languages (`values-en/strings.xml`), F-Droid/fastlane metadata.

## Done in this round
- Renamed to **Moonlight** (app name, code namespace, classes, Gradle project, notification texts, export file names).
- Secrets out of the tree; signing via `keystore/keystore.properties` or `MOONLIGHT_*` env vars.
- All UI texts in `strings.xml` (plurals, locale-aware dates) – ready for translations.
- Attribution: README, `NOTICE`, SPDX + copyright header in every source file, in-app
  "Über Moonlight" (version, "von Aaron Kreis", aaron.de via browser intent – no internet permission)
  and an open-source licenses screen.
- `Segmenter` extracted from `RecorderService`, `SessionJson` from `SessionStore`; new unit tests
  (segmentation, persistence round-trip, Python↔Kotlin port, screenshots) – all green.
- JNI bridge hardened (null checks, OOM paths, empty input).
- ktlint (`.editorconfig`), GitHub Actions CI (lint, tests, debug build, INTERNET check),
  README, ARCHITECTURE, BENCHMARK, CONTRIBUTING, CODE_OF_CONDUCT, CHANGELOG, THIRD_PARTY_NOTICES,
  issue/PR templates, `tools/eval/requirements.txt`, Linux download script.
- Raw benchmark result files removed from git (summary in docs/BENCHMARK.md).
