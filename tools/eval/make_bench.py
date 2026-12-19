"""Erzeugt den Benchmark-Satz data/<BENCH>/<klasse>/*.wav (16 kHz mono) + manifest.csv.

Nur frei lizenzierte Geräusche (CC0/CC BY) aus data/free (fetch_free.py); SOURCE=extra baut den
zusätzlichen Trainingssatz aus data/free_extra (fetch_extra.py).

Jeder Clip wird wie ein App-Segment eingebettet: ~1 s Vorlauf + Ereignis + 3 s Nachlauf,
mit leichtem Raumrauschen. Klassen (Wahrheit):
  sprechen        deutsche Sprache (MLS), normaler Pegel
  sprechen_leise  dieselbe Sprache 25 dB leiser (Handy auf dem Nachttisch)
  murmeln         Sprache tiefpassgefiltert (400 Hz), leise, mit Rauschen  -> unverständlich (synthetisch!)
  schnarchen      Freesound (CC0/CC BY)
  husten/niesen/atmen/sonstiges  FSD50K (nur CC0/CC BY)
"""
import os, csv, glob, random
import numpy as np, soundfile as sf
from scipy.signal import resample_poly, butter, sosfilt

R = os.path.dirname(os.path.abspath(__file__))
SOURCE = os.environ.get("SOURCE", "free")
OUT = os.path.join(R, "data", "bench_free_extra" if SOURCE == "extra" else "bench_free")
rng = np.random.default_rng(1234)
random.seed(1234)

def pink(n, db):
    w = rng.standard_normal(n)
    f = np.fft.rfft(w); f /= np.maximum(1, np.sqrt(np.arange(len(f))))
    p = np.fft.irfft(f, n); p /= np.sqrt(np.mean(p**2)) + 1e-9
    return (p * 10**(db/20)).astype(np.float32)

def rms_db(x): return 20*np.log10(np.sqrt(np.mean(x**2))+1e-9)

def embed(x, floor_db=-62):
    x = x.astype(np.float32)
    pre, post = int(16000*rng.uniform(0.8, 1.5)), 16000*3
    y = np.concatenate([np.zeros(pre, np.float32), x, np.zeros(post, np.float32)])
    y += pink(len(y), floor_db)
    return np.clip(y, -1, 1)

rows = []
def save(cls, name, x, src):
    d = os.path.join(OUT, cls); os.makedirs(d, exist_ok=True)
    p = os.path.join(d, name + ".wav")
    sf.write(p, x, 16000, subtype="PCM_16")
    rows.append((cls, os.path.relpath(p, R), src))

def norm_load(p):
    x, sr = sf.read(p, dtype="float32")
    nz = np.nonzero(np.abs(x) > 1e-4)[0]
    if len(nz): x = x[nz[0]:nz[-1] + 1]
    return x * 10**((rng.uniform(-25, -15) - rms_db(x)) / 20)

if True:
    src = "free_extra" if SOURCE == "extra" else "free"
    for r in csv.DictReader(open(os.path.join(R, "data", src, "sources.csv"), encoding="utf-8")):
        save(r["class"], os.path.basename(r["file"])[:-4], embed(norm_load(os.path.join(R, r["file"]))), r["url"])

if SOURCE == "extra":   # nur Trainings-Geräusche, keine Sprache
    with open(os.path.join(OUT, "manifest.csv"), "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f); w.writerow(["truth", "path", "source"]); w.writerows(rows)
    raise SystemExit(0)
lp = butter(4, 400, "low", fs=16000, output="sos")
for p in sorted(glob.glob(os.path.join(R, "data", "speech_de", "*.wav"))):
    x, _ = sf.read(p, dtype="float32")
    L = int(16000 * rng.uniform(3, 8)); s = int(rng.integers(0, max(1, len(x)-L)))
    c = x[s:s+L]; c = c * 10**((-20 - rms_db(c))/20)
    tx = open(p + ".txt", encoding="utf-8").read().strip()
    base = os.path.basename(p)[:-4]
    save("sprechen", base, embed(c), tx)
    save("sprechen_leise", base, embed(c * 10**(-25/20)), tx)
    m = sosfilt(lp, c).astype(np.float32); m = m * 10**((-42 - rms_db(m))/20)
    m += pink(len(m), -52)
    save("murmeln", base, embed(m), tx)

with open(os.path.join(OUT, "manifest.csv"), "w", newline="", encoding="utf-8") as f:
    w = csv.writer(f); w.writerow(["truth", "path", "source"]); w.writerows(rows)
from collections import Counter
print(Counter(r[0] for r in rows))
