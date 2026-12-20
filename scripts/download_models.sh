#!/usr/bin/env bash
# Downloads the models into app/src/main/assets (needed once before building a full APK).
# The EfficientAT ONNX model is exported from PyTorch weights, see tools/eval/README.md.
set -euo pipefail
DST="$(cd "$(dirname "$0")/.." && pwd)/app/src/main/assets"
mkdir -p "$DST"
fetch() { [ -f "$DST/$1" ] || { echo "Downloading $1 ..."; curl -fsSL -o "$DST/$1" "$2"; }; }
fetch yamnet.tflite "https://storage.googleapis.com/download.tensorflow.org/models/tflite/task_library/audio_classification/android/lite-model_yamnet_classification_tflite_1.tflite"
fetch yamnet_class_map.csv "https://raw.githubusercontent.com/tensorflow/models/master/research/audioset/yamnet/yamnet_class_map.csv"
fetch ggml-small-q5_1.bin "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small-q5_1.bin"
fetch ggml-large-v3-turbo-q8_0.bin "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-large-v3-turbo-q8_0.bin"
[ -f "$DST/mn40_as_ext.onnx" ] || echo "mn40_as_ext.onnx missing: run 'python tools/eval/export_onnx.py mn40_as_ext' and copy models/mn40_as_ext.onnx to $DST"
