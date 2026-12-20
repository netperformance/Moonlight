# Lädt bzw. erzeugt die Modelle in app/src/main/assets (einmalig vor dem Build nötig)
$dst = Join-Path $PSScriptRoot "../app/src/main/assets"
New-Item -ItemType Directory -Force $dst | Out-Null
$files = @{
  "yamnet.tflite" = "https://storage.googleapis.com/download.tensorflow.org/models/tflite/task_library/audio_classification/android/lite-model_yamnet_classification_tflite_1.tflite"
  "yamnet_class_map.csv" = "https://raw.githubusercontent.com/tensorflow/models/master/research/audioset/yamnet/yamnet_class_map.csv"
  "ggml-small-q5_1.bin" = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small-q5_1.bin"
  "ggml-large-v3-turbo-q8_0.bin" = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-large-v3-turbo-q8_0.bin"
}
foreach ($k in $files.Keys) {
  $p = Join-Path $dst $k
  if (-not (Test-Path $p)) { Write-Host "Lade $k ..."; curl.exe -sSL -o $p $files[$k] }
}
# EfficientAT mn40_as_ext als ONNX: wird aus den PyTorch-Gewichten exportiert (siehe tools/eval/README.md)
if (-not (Test-Path (Join-Path $dst "mn40_as_ext.onnx"))) {
  Write-Host "mn40_as_ext.onnx fehlt: in tools/eval 'python export_onnx.py mn40_as_ext' ausführen und nach assets kopieren."
}
