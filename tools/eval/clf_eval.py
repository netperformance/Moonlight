"""Vergleicht Klassifikatoren: Clip-Merkmale aus Fenster-Scores -> 5 Klassen
(sprechen[inkl. leise+murmeln], schnarchen, husten, niesen, sonstiges[inkl. atmen]),
logistische Regression, 5-fach Kreuzvalidierung."""
import sys, numpy as np
from common import manifest, yamnet_labels, key
from cats import group_idx
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import StratifiedKFold, cross_val_predict
import efat
MAP = {"sprechen": "sprechen", "sprechen_leise": "sprechen", "murmeln": "sprechen", "schnarchen": "schnarchen",
       "husten": "husten", "niesen": "niesen", "atmen": "sonstiges", "sonstiges": "sonstiges", "lachen": None}
def feats(S, G):
    top = S.max(1); act = top >= np.quantile(top, 0.5)
    f = []
    for g, ix in G.items():
        v = S[:, ix].max(1)
        f += [v[act].mean(), v.max(), np.sort(v)[-3:].mean()]
    return f
def build(models):
    X, y = [], []
    Cs = {m: np.load(f"cache_{m}.npz") for m in models}
    Gs = {m: group_idx(yamnet_labels() if m == "yamnet" else list(efat.LABELS)) for m in models}
    for m in manifest():
        t = MAP[m["truth"]]
        if t is None: continue
        f = []
        for mo in models: f += feats(Cs[mo][key(m["path"])].astype(np.float32), Gs[mo])
        X.append(f); y.append(t)
    return np.array(X), np.array(y)
if __name__ == "__main__":
    for combo in [a.split("+") for a in sys.argv[1:]]:
        X, y = build(combo)
        p = cross_val_predict(LogisticRegression(C=3, max_iter=3000, class_weight="balanced"), X, y,
                              cv=StratifiedKFold(5, shuffle=True, random_state=0))
        cls = sorted(set(y)); acc = {c: (p[y == c] == c).mean() for c in cls}
        print(f"{'+'.join(combo):28} makro {100*np.mean(list(acc.values())):.1f}%  " + "  ".join(f"{c[:6]} {100*a:.0f}%" for c, a in acc.items()))
