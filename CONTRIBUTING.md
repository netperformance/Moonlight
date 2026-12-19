# Contributing to Moonlight

Thanks for your interest! Moonlight is a privacy-first Android app: **everything runs on the
device, the app has no internet permission.** Contributions must keep it that way.

## Getting started
1. Clone with submodules: `git clone --recursive <repo>` (or `git submodule update --init`).
2. Install JDK 17–21, Android SDK 35, NDK 27.2.12479018 and CMake 3.22.1.
3. `./gradlew testDebugUnitTest ktlintCheck assembleDebug` – builds without models.
4. For a working app download the models: `scripts/download_models.sh` (see README).

## Rules
- No network code, no analytics, no libraries that add the `INTERNET` permission
  (the manifest removes it; CI checks the merged manifest).
- UI texts belong in `app/src/main/res/values/strings.xml`, never hard-coded.
- Run `./gradlew ktlintFormat` before committing; add unit tests for logic (`app/src/test`).
- Detection changes must be measured with `tools/eval` and the numbers put in the PR.
- New source files start with the SPDX header:
  ```
  /*
   * SPDX-License-Identifier: Apache-2.0
   * Copyright 2026 Aaron Kreis (aaron.de)
   */
  ```
- Do not commit audio recordings, datasets, model weights or signing keys.

## Pull requests
Small, focused PRs with a clear description. By contributing you agree that your contribution
is licensed under the project license.
