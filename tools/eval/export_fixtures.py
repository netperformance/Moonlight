"""Testdaten für den Kotlin-Unit-Test (Port-Gleichheit Python <-> Kotlin)."""
import json, pickle, numpy as np
import pipeline_v2 as P
from dsp import up2, spectral_feats
from common import key
from common import BENCH
data = pickle.load(open(f"v2_inputs_{BENCH}.pkl", "rb"))
mdl = P.Model("models/event_lr.json")
want = ["schnarchen", "husten", "sprechen_leise", "sonstiges", "niesen", "atmen"]
fx = []
for t in want:
    m, f, (x, Sy, Se, te) = next(d for d in data if d[0]["truth"] == t)
    lab, db, floor = P.window_labels(x, Sy)
    raw = P.events_from_labels(lab)
    evs = []
    for a, b in raw:
        ff, t0, t1 = P.event_inputs(x, Sy, Se, te, a, b)
        pr = mdl.probs(ff)
        evs.append({"a": int(a), "b": int(b), "t0": t0, "t1": t1, "feats": ff, "cls": mdl.cls[int(pr.argmax())], "prob": float(pr.max())})
    fx.append({"name": key(m["path"]), "x": np.round(x, 6).tolist(), "Sy": np.round(Sy, 5).tolist(), "Se": np.round(Se, 5).tolist(),
               "te": te.tolist(), "labels": lab.tolist(), "events": evs})
sig = (np.sin(np.arange(3000) * 0.3) * 0.5 + np.random.default_rng(0).standard_normal(3000) * 0.1).astype(np.float32)
json.dump({"clips": fx, "up2_in": sig.tolist(), "up2_out": up2(sig).tolist(), "spec": spectral_feats(sig)},
          open("../../app/src/test/resources/fixtures.json", "w"))
print("ok", [len(c["events"]) for c in fx])
