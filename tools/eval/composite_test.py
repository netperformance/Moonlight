"""Prüft Ereignis-Aufteilung: Schnarchen + Sprechen + Husten in einem Clip."""
import numpy as np, soundfile as sf, json
from common import load, manifest, yamnet_windows
import efat, pipeline_v2 as P
from dsp import up2
mf = manifest()
def first(t, k=0): return [m for m in mf if m["truth"] == t][k]["path"]
def core(p):  # Clip ohne Vor-/Nachlauf
    x = load(p); e = np.abs(x) > 0.01; i = np.nonzero(e)[0]; return x[max(0, i[0]-800): i[-1]+800]
q = np.zeros(16000, np.float32)
x = np.concatenate([q, core(first("schnarchen", 3)), q, core(first("sprechen", 5)), q, core(first("husten", 2)), q * 3])
x += (np.random.default_rng(0).standard_normal(len(x)) * 10**(-62/20)).astype(np.float32)
sf.write("data/composite.wav", x, 16000)
Sy = yamnet_windows(x, hop=4000)
Se, te = efat.tag_windows(x, "mn40_as_ext", win_s=3.0, hop_s=1.0)
for e in P.analyze(x, Sy, Se, te, P.Model()):
    print(f"{e['t0']:6.2f}-{e['t1']:6.2f}s  {e['cat']:10} {e['prob']:.2f}")
