"""Neue Erkennung (v2). Wird 1:1 in Kotlin (EventDetector.kt) nachgebaut.

1. YAMNet-Fenster (0,975 s, Hop 0,25 s) -> Gruppen-Scores + Fensterpegel
2. Fensterlabel (Gruppe mit max. Score, < MIN_SCORE -> 'other', leise -> 'ruhe'), Modus-Glättung über 5 Fenster
3. Ereignisse = zusammenhängende aktive Bereiche, an stabilen Labelwechseln (>= 1 s) geteilt
4. Pro Ereignis Merkmale (YAMNet + EfficientAT-mn40 3-s-Fenster + Spektrum) -> logistische Regression -> Kategorie
5. 'sprechen' -> Whisper: verwertbarer Text -> Sprechen, sonst Murmeln
"""
import json, numpy as np
from common import yamnet_labels, is_hallucination
from cats import group_idx
from dsp import spectral_feats

YL = yamnet_labels()
import efat
EL = list(efat.LABELS)
GY, GE = group_idx(YL), group_idx(EL)
GROUPS = list(GY.keys())             # sprechen schnarchen husten niesen atmen lachen
HOP_Y, WIN_Y = 0.25, 0.975
WIN_E, HOP_E = 3.0, 1.0
MIN_SCORE, ACT_DB, SMOOTH, MIN_SPLIT = 0.15, 6.0, 5, 4

def win_db(x, i):
    s = int(i * HOP_Y * 16000); w = x[s:s + 15600]
    return 20 * np.log10(np.sqrt(np.mean(w.astype(np.float64) ** 2)) + 1e-9) if len(w) else -100

def group_scores(S, G):
    return np.stack([S[:, G[g]].max(1) for g in GROUPS], 1)     # [W, 6]

def window_labels(x, Sy):
    gy = group_scores(Sy, GY)
    db = np.array([win_db(x, i) for i in range(len(Sy))])
    floor = np.percentile(db, 10)
    lab = np.where(gy.max(1) >= MIN_SCORE, gy.argmax(1), len(GROUPS))       # 6 = other
    lab = np.where(db > floor + ACT_DB, lab, -1)                              # -1 = ruhe
    # Modus-Glättung
    sm = lab.copy(); h = SMOOTH // 2
    for i in range(len(lab)):
        v = lab[max(0, i - h): i + h + 1]
        vals, cnt = np.unique(v, return_counts=True)
        sm[i] = vals[cnt.argmax()] if cnt.max() > 1 else lab[i]
    return sm, db, floor

def events_from_labels(lab):
    ev, i, n = [], 0, len(lab)
    while i < n:
        if lab[i] < 0: i += 1; continue
        j = i
        while j < n and lab[j] >= 0: j += 1
        # aktiver Bereich [i, j): an stabilen Wechseln teilen
        start, cur = i, lab[i]
        k = i
        while k < j:
            if lab[k] != cur:
                r = k
                while r < j and lab[r] == lab[k]: r += 1
                if r - k >= MIN_SPLIT and k - start >= MIN_SPLIT:
                    ev.append((start, k)); start = k
                cur = lab[k]; k = r
            else: k += 1
        ev.append((start, j)); i = j
    return ev    # Fenster-Indizes [a, b)

def feats(Sy, Se, x_slice):
    f = []
    for S, G in ((Sy, GY), (Se, GE)):
        if len(S) == 0: S = np.zeros((1, S.shape[1] if S.ndim == 2 else 527), np.float32)
        for g in GROUPS:
            v = S[:, G[g]].max(1)
            f += [float(v.mean()), float(v.max()), float(np.sort(v)[-3:].mean())]
    return f + spectral_feats(x_slice)

def event_inputs(x, Sy, Se, te, a, b):
    t0, t1 = a * HOP_Y, (b - 1) * HOP_Y + WIN_Y
    sel = [k for k, t in enumerate(te) if t < t1 and t + WIN_E > t0]
    Se_ev = Se[sel] if sel else Se[[int(np.argmin(np.abs(te - t0)))]]
    xs = x[int(t0 * 16000): int(t1 * 16000)]
    return feats(Sy[a:b], Se_ev, xs), t0, t1

class Model:
    def __init__(self, path="models/event_lr.json"):
        d = json.load(open(path))
        self.cls, self.mu, self.sd = d["classes"], np.array(d["mean"]), np.array(d["std"])
        self.W, self.b = np.array(d["coef"]), np.array(d["intercept"])
        self.sp = d["speech"]
    def probs(self, f):
        z = self.W @ ((np.array(f) - self.mu) / self.sd) + self.b
        e = np.exp(z - z.max()); return e / e.sum()

def clarity(f):
    """Sprach-Deutlichkeit: Mittel der Sprach-Scores von YAMNet (f[0]) und EfficientAT (f[18])"""
    return (f[0] + f[18]) / 2

def decide_speech(text, p, n, clar, sp):
    if not text or is_hallucination(text) or n < sp["min_tokens"]: return "murmeln"
    if clar < sp["min_clarity"]: return "murmeln"
    return "sprechen" if p >= sp["min_p"] else "murmeln"

def analyze(x, Sy, Se, te, model, whisper_fn=None):
    lab, db, floor = window_labels(x, Sy)
    out = []
    for a, b in events_from_labels(lab):
        f, t0, t1 = event_inputs(x, Sy, Se, te, a, b)
        pr = model.probs(f); c = model.cls[int(pr.argmax())]
        e = {"t0": t0, "t1": t1, "cat": c, "prob": float(pr.max()), "clarity": clarity(f)}
        if c == "sprechen" and whisper_fn:
            pad = int(0.3 * 16000)
            text, p, n = whisper_fn(x[max(0, int(t0 * 16000) - pad): int(t1 * 16000) + pad])
            e.update(text=text, p=p, n=n, cat=decide_speech(text, p, n, e["clarity"], model.sp))
        out.append(e)
    # benachbarte gleiche Kategorien verschmelzen (Lücke < 1,5 s)
    merged = []
    for e in out:
        if merged and merged[-1]["cat"] == e["cat"] and e["t0"] - merged[-1]["t1"] < 1.5:
            merged[-1]["t1"] = e["t1"]; merged[-1]["prob"] = max(merged[-1]["prob"], e["prob"])
            if e.get("text"): merged[-1]["text"] = (merged[-1].get("text", "") + " " + e["text"]).strip()
        else: merged.append(dict(e))
    return merged

def clip_category(events):
    """Für den Benchmark: dominierende Kategorie eines Clips."""
    if not events: return "sonstiges"
    dur = {}
    for e in events: dur[e["cat"]] = dur.get(e["cat"], 0) + (e["t1"] - e["t0"]) * e["prob"]
    nz = {k: v for k, v in dur.items() if k != "sonstiges"}
    return max(nz, key=nz.get) if nz else "sonstiges"
