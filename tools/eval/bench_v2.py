"""NEU-Stand: komplette v2-Pipeline inkl. Whisper (pro Sprach-Ereignis), 5-fach-Kreuzvalidierung
(das Modell sieht die Test-Clips nie im Training)."""
import json, sys, time, numpy as np
from sklearn.model_selection import StratifiedKFold
import train_v2 as T, pipeline_v2 as P
from common import whisper, key, BENCH
WM = sys.argv[1] if len(sys.argv) > 1 else "ggml-large-v3-turbo-q5_0.bin"
rows = T.data          # inkl. lachen
lab = np.array([T.MAP[m["truth"]] or "sonstiges" for m, _, _ in rows])
res, t0 = [], time.time()
for k, (tr, te_) in enumerate(StratifiedKFold(5, shuffle=True, random_state=0).split(np.zeros(len(rows)), lab)):
    d = T.fit([rows[i] for i in tr if T.MAP[rows[i][0]["truth"]]] + T.extra); json.dump(d, open("models/_cv.json", "w"))
    mdl = P.Model("models/_cv.json")
    for i in te_:
        m, f, (x, Sy, Se, te) = rows[i]
        ev = P.analyze(x, Sy, Se, te, mdl, whisper_fn=lambda a: whisper(a, WM, threads=16))
        res.append({**m, "pred": P.clip_category(ev), "events": ev})
    print("Fold", k, time.time() - t0, flush=True)
json.dump(res, open(f"results_v2_{BENCH}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1, default=float)
