"""Berechnet Fenster-Scores für alle Benchmark-Clips und speichert sie (npz)."""
import sys, time, numpy as np
from common import *
which = sys.argv[1]
out = {}
t0 = time.time()
for i, m in enumerate(manifest()):
    x = load(m["path"])
    if which == "yamnet":
        S = yamnet_windows(x, hop=4000)   # 0,25 s Hop
        st = np.arange(len(S)) * 0.25
    else:
        import efat
        name, _, ws = which.partition("@"); ws = float(ws.split("@")[0] or 1.0)
        S, st = efat.tag_windows(x, name, win_s=ws, hop_s=0.25 if ws <= 1 else (1.0 if "app" in which else 0.5))
    out[m["path"]] = S.astype(np.float16); out[m["path"] + "#t"] = st
from common import BENCH
np.savez_compressed(f"cache_{BENCH}_{which}.npz", **out)
print(which, "fertig", time.time() - t0, "s")
