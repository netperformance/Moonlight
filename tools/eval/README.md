# Benchmark & Modell-Werkzeuge (Desktop)

Python 3.12-venv: `uv venv -p 3.12 .venv` und
`uv pip install numpy scipy soundfile ai-edge-litert onnxruntime pywhispercpp requests scikit-learn librosa onnx torch torchvision torchaudio`
(torch aus https://download.pytorch.org/whl/cpu). EfficientAT: `git clone https://github.com/fschmid56/EfficientAT ext/EfficientAT`.

| Schritt | Skript |
|---|---|
| Deutsche Sprachproben (MLS, test) | `fetch_speech.py 60` |
| Frei lizenzierte Geräusche (FSD50K + Freesound, nur CC0/CC BY) | `fetch_free.py`, `fetch_extra.py` |
| Benchmark erzeugen | `make_bench.py`, `SOURCE=extra make_bench.py` |
| IST-Stand (alte App-Pipeline 1:1) | `bench_baseline.py` |
| Fenster-Scores cachen | `cache_scores.py yamnet` / `cache_scores.py mn40_as_ext@3@app` |
| Klassifikatoren vergleichen | `clf_eval.py yamnet mn40_as_ext@3 yamnet+mn40_as_ext@3` |
| Ereignis-Modell trainieren (-> models/event_lr.json -> App-Assets) | `EXTRA=bench_free_extra LR_C=0.1 train_v2.py` |
| NEU-Stand inkl. Whisper, Kreuzvalidierung | `bench_v2.py` |
| Auswertung | `report.py results_baseline.json results_v2.json` |
| Whisper-Wortfehlerrate | `wer_test.py <ggml-modell> 20` |
| ONNX-Export EfficientAT | `export_onnx.py mn40_as_ext` |
| Kotlin-Port-Test-Daten | `export_fixtures.py` -> `gradlew :app:testReleaseUnitTest` |
