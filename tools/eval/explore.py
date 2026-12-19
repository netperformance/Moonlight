import sys, numpy as np
from common import manifest, yamnet_labels, key
from cats import group_idx
import efat
def labels_for(m): return yamnet_labels() if m == "yamnet" else list(efat.LABELS)
for model in sys.argv[1:]:
    C = np.load(f"cache_{model}.npz"); L = labels_for(model); G = group_idx(L)
    print("==", model, {g: [L[i] for i in v] for g, v in G.items() if g in ("sprechen",)} if model=="yamnet" else "")
    rows = {}
    for m in manifest():
        S = C[key(m["path"])].astype(np.float32)
        top = S.max(1); act = top >= np.quantile(top, 0.5)   # aktivere Hälfte der Fenster
        v = {g: float(np.max(S[act][:, ix], axis=1).mean()) for g, ix in G.items()}
        rows.setdefault(m["truth"], []).append(v)
    for t, vs in rows.items():
        print(f"{t:15}", "  ".join(f"{g[:5]} {np.mean([v[g] for v in vs]):.2f}" for g in vs[0]))
