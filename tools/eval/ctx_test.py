"""Whisper: volle 30-s-Fenster vs. audio_ctx passend zur Cliplänge (Tempo + Wortfehlerrate)."""
import glob, time, math, numpy as np, soundfile as sf
from pywhispercpp.model import Model
from common import wer, MODELS
import os
M = os.path.join(MODELS, "ggml-large-v3-turbo-q5_0.bin")
files = sorted(glob.glob("data/speech_de/*.wav"))[::6][:8]
def run(m, x, ctx):
    t = time.time()
    segs = m.transcribe(x, audio_ctx=ctx)
    return " ".join(s.text for s in segs), time.time() - t
m = Model(M, n_threads=8, language="de", no_context=True, suppress_nst=True, print_progress=False, print_realtime=False, redirect_whispercpp_logs_to=None)
for crop in (5, 12):
    res = {"voll": [], "dyn": []}; tt = {"voll": [], "dyn": []}
    for p in files:
        x, _ = sf.read(p, dtype="float32"); x = x[: 16000 * crop]
        ref_txt, _ = run(m, x, 0)                 # Referenz = volle Kontextlänge (gleiches Modell)
        dyn = min(1500, math.ceil(len(x) / 16000 * 50) + 128)
        for k, c in (("voll", 0), ("dyn", dyn)):
            txt, dt = run(m, x, c); tt[k].append(dt)
            res[k].append(min(1, wer(ref_txt, txt)))
    print(f"{crop:2d}s  voll {np.mean(tt['voll']):.2f}s  dyn {np.mean(tt['dyn']):.2f}s  Abweichung dyn vs voll {100*np.mean(res['dyn']):.1f}%")
