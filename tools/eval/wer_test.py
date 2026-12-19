"""Deutsche Wortfehlerrate pro Whisper-Modell: ganze MLS-Clips (mit vollständiger Referenz),
klar / leise (-25 dB, Rauschen) / gedämpft (Tiefpass 1 kHz, leise)."""
import sys, glob, json, time, numpy as np, soundfile as sf
from scipy.signal import butter, sosfilt
from common import whisper, wer
model, n = sys.argv[1], int(sys.argv[2])
rng = np.random.default_rng(7)
lp = butter(4, 1000, "low", fs=16000, output="sos")
def rms_db(x): return 20*np.log10(np.sqrt(np.mean(x**2))+1e-9)
files = sorted(glob.glob("data/speech_de/*.wav"))[::max(1, 60 // n)][:n]
res = {"klar": [], "leise": [], "gedaempft": []}; secs = []
for p in files:
    x, _ = sf.read(p, dtype="float32"); ref = open(p + ".txt", encoding="utf-8").read()
    x = x * 10**((-20 - rms_db(x))/20)
    noise = (rng.standard_normal(len(x)) * 10**(-62/20)).astype(np.float32)
    var = {"klar": x, "leise": x * 10**(-25/20) + noise,
           "gedaempft": (lambda m: m * 10**((-40 - rms_db(m))/20))(sosfilt(lp, x).astype(np.float32)) + noise}
    for k, v in var.items():
        t = time.time(); txt, pp, nn = whisper(v.astype(np.float32), model, threads=16); secs.append(time.time() - t)
        res[k].append(min(1.0, wer(ref, txt)))
out = {k: float(np.mean(v)) for k, v in res.items()}; out["sek_pro_clip"] = float(np.mean(secs))
print(model, json.dumps(out)); json.dump(out, open(f"wer_{model}.json", "w"))
