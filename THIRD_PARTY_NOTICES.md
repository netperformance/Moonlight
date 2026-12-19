# Third-party notices

Moonlight — Copyright 2026 Aaron Kreis (aaron.de).

Moonlight uses or ships the following third-party components. "Shipped" means the
component ends up inside the APK; "build/test" means it is only used to build or test.

| Component | Use | Author | License | Source |
|---|---|---|---|---|
| whisper.cpp / ggml (git submodule, tag v1.9.6) | shipped (native) | Georgi Gerganov and contributors | MIT | https://github.com/ggml-org/whisper.cpp |
| Whisper large-v3-turbo (q5_0) and small (q5_1, provisional text) weights, ggml conversions | shipped (asset, downloaded) | OpenAI; ggml conversion by ggerganov | MIT | https://github.com/openai/whisper, https://huggingface.co/ggerganov/whisper.cpp |
| YAMNet TFLite model + class map | shipped (asset, downloaded) | The TensorFlow Authors / Google | Apache-2.0 | https://github.com/tensorflow/models/tree/master/research/audioset/yamnet |
| EfficientAT `mn40_as_ext` (code used for export + weights) | shipped (asset, exported to ONNX) | Florian Schmid, Khaled Koutini, Gerhard Widmer | MIT | https://github.com/fschmid56/EfficientAT |
| AudioSet ontology / class labels (`audioset_labels.csv`) | shipped (asset) | Google | CC BY 4.0 | https://research.google.com/audioset/ |
| LiteRT (formerly TensorFlow Lite) `com.google.ai.edge.litert:litert` | shipped | Google | Apache-2.0 | https://github.com/google-ai-edge/LiteRT |
| ONNX Runtime `com.microsoft.onnxruntime:onnxruntime-android` | shipped | Microsoft | MIT | https://github.com/microsoft/onnxruntime |
| AndroidX, Jetpack Compose, Material 3, Material Icons | shipped | The Android Open Source Project | Apache-2.0 | https://developer.android.com/jetpack |
| Kotlin standard library, kotlinx.coroutines | shipped | JetBrains | Apache-2.0 | https://kotlinlang.org |
| Nunito font | shipped (`res/font/nunito.ttf`) | The Nunito Project Authors | SIL Open Font License 1.1 (see `licenses/NUNITO_OFL.txt`) | https://github.com/googlefonts/nunito |
| JUnit 4, org.json | test | JUnit team; JSON.org | EPL-1.0; Public Domain (json 2024) | |
| Robolectric | test | Robolectric authors | MIT | https://robolectric.org |
| Roborazzi | test | takahirom | Apache-2.0 | https://github.com/takahirom/roborazzi |
| ktlint Gradle plugin | build | JLLeitschuh / Pinterest | MIT | https://github.com/JLLeitschuh/ktlint-gradle |

## Data used for development (not in the repository)

`event_lr.json` (shipped) is a small logistic regression trained on features of these clips; the
CC BY authors are credited in [docs/TRAINING_DATA.md](docs/TRAINING_DATA.md).

| Dataset | Use | License | Note |
|---|---|---|---|
| FSD50K clips (via Freesound) | training of `event_lr.json` + benchmark | CC0 1.0 / CC BY 3.0 (per clip) | Authors listed in docs/TRAINING_DATA.md |
| Freesound snoring clips | training + benchmark | CC0 1.0 / CC BY (per clip) | Authors listed in docs/TRAINING_DATA.md |
| Multilingual LibriSpeech (German, test split) | speech benchmark | CC BY 4.0 | Attribution: Pratap et al., 2020. |

The model files are not committed; `scripts/download_models.sh` / `.ps1` fetch them,
`tools/eval/export_onnx.py` exports the EfficientAT model.
