"""Trainiert die Ereignis-Klassifikation (LR) und bewertet die v2-Pipeline mit 5-fach-Kreuzvalidierung."""
import json, os, sys, numpy as np
from collections import Counter
from common import manifest, load, key
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import StratifiedKFold
import pipeline_v2 as P

MAP = {"sprechen": "sprechen", "sprechen_leise": "sprechen", "murmeln": "sprechen", "schnarchen": "schnarchen",
       "husten": "husten", "niesen": "niesen", "atmen": "sonstiges", "sonstiges": "sonstiges", "lachen": None}
from common import BENCH
CY, CE = np.load(f"cache_{BENCH}_yamnet.npz"), np.load(f"cache_{BENCH}_mn40_as_ext@3@app.npz")

def inputs(m):
    k = key(m["path"]); x = load(m["path"])
    Sy = CY[k].astype(np.float32)
    Se, te = CE[k].astype(np.float32), CE[k + "#t"]
    return x, Sy, Se, te   # EfficientAT bereits wie in der App: up2, 3-s-Fenster, Hop 1 s

data = []
for m in manifest():
    x, Sy, Se, te = inputs(m)
    lab, db, floor = P.window_labels(x, Sy)
    act = np.nonzero(lab >= 0)[0]
    a, b = (act[0], act[-1] + 1) if len(act) else (0, len(Sy))
    f, _, _ = P.event_inputs(x, Sy, Se, te, a, b)
    data.append((m, f, (x, Sy, Se, te)))

def fit(rows):
    X = np.array([f for m, f, _ in rows]); y = np.array([MAP[m["truth"]] for m, _, _ in rows])
    mu, sd = X.mean(0), X.std(0) + 1e-6
    lr = LogisticRegression(C=float(os.environ.get("LR_C", "1.0")), max_iter=5000, class_weight="balanced").fit((X - mu) / sd, y)
    return {"classes": list(lr.classes_), "mean": mu.tolist(), "std": sd.tolist(),
            "coef": lr.coef_.tolist(), "intercept": lr.intercept_.tolist(),
            "speech": {"min_p": 0.45, "min_tokens": 1, "min_clarity": 0.67}}

rows = [d for d in data if MAP[d[0]["truth"]]]

# Optional zusätzliche Trainingsclips (nie im Test): EXTRA=bench_free_extra
extra = []
if os.environ.get("EXTRA"):
    import common
    eb = os.environ["EXTRA"]
    CYx, CEx = np.load(f"cache_{eb}_yamnet.npz"), np.load(f"cache_{eb}_mn40_as_ext@3@app.npz")
    common.BENCH = eb
    for m in common.manifest():
        k = key(m["path"]); x = load(m["path"])
        Sy, Se, te = CYx[k].astype(np.float32), CEx[k].astype(np.float32), CEx[k + "#t"]
        lab, _, _ = P.window_labels(x, Sy)
        act = np.nonzero(lab >= 0)[0]
        a, b = (act[0], act[-1] + 1) if len(act) else (0, len(Sy))
        f, _, _ = P.event_inputs(x, Sy, Se, te, a, b)
        if MAP[m["truth"]]: extra.append((m, f, None))
    common.BENCH = BENCH
if __name__ == "__main__":
    # Kreuzvalidierung der kompletten Pipeline (ohne Whisper -> sprechen inkl. murmeln)
    y = np.array([MAP[m["truth"]] for m, _, _ in rows])
    preds = {}
    for tr, te_ in StratifiedKFold(5, shuffle=True, random_state=0).split(np.zeros(len(y)), y):
        d = fit([rows[i] for i in tr] + extra); json.dump(d, open("models/_cv.json", "w"))
        mdl = P.Model("models/_cv.json")
        for i in te_:
            m, f, (x, Sy, Se, te) = rows[i]
            ev = P.analyze(x, Sy, Se, te, mdl)
            preds[key(m["path"])] = (P.clip_category(ev), len(ev))
    by = {}
    for m, _, _ in rows:
        c, n = preds[key(m["path"])]
        by.setdefault(m["truth"], Counter())[c] += 1
    accs = []
    for t, c in by.items():
        a = c[MAP[t]] / sum(c.values()); accs.append(a)
        print(f"{t:15} {100*a:5.1f}%  {dict(c)}")
    print("Makro", np.mean(accs))
    # Endmodell auf allen Daten
    json.dump(fit(rows + extra), open("models/event_lr.json", "w"), indent=1)
    import pickle; pickle.dump(data, open(f"v2_inputs_{BENCH}.pkl", "wb"))
