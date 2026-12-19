"""IST-Stand: bildet Analyzer.kt/YamnetClassifier.kt der App 1:1 nach."""
import json, sys, time
import numpy as np
from common import *
from common import BENCH

L = yamnet_labels()
SPEECH = {"Speech", "Child speech, kid speaking", "Conversation", "Narration, monologue", "Babbling",
  "Whispering", "Shout", "Bellow", "Whoop", "Yell", "Children shouting", "Laughter", "Baby laughter", "Giggle",
  "Snicker", "Belly laugh", "Chuckle, chortle", "Male speech, man speaking", "Female speech, woman speaking"}
SNORE = {"Snoring", "Breathing", "Gasp", "Wheeze", "Snort", "Pant"}
COUGH = {"Cough", "Throat clearing"}; SNEEZE = {"Sneeze"}
def cat(l): return "sprechen" if l in SPEECH else "schnarchen" if l in SNORE else "husten" if l in COUGH else "niesen" if l in SNEEZE else "sonstiges"
CAT = np.array([cat(l) for l in L])

def classify(x):
    S = yamnet_windows(x)
    sp = (S[:, CAT == "sprechen"].max(1) >= 0.3) | (CAT[S.argmax(1)] == "sprechen")
    frac = sp.mean()
    avg = S.mean(0)
    best, bs = None, 0
    for c in ["sprechen", "schnarchen", "husten", "niesen"]:
        v = avg[CAT == c].max()
        if v > bs: best, bs = c, v
    c = best if bs >= 0.1 else "sonstiges"
    text = None
    if frac >= 0.2:
        t, p, n = whisper(x)
        if t and not is_hallucination(t): text, c = t, "sprechen"
    return c, text, float(frac)

if __name__ == "__main__":
    res = []
    t0 = time.time()
    for i, m in enumerate(manifest()):
        c, text, frac = classify(load(m["path"]))
        res.append({**m, "pred": c, "text": text, "speech_frac": frac})
        if i % 50 == 0: print(i, m["truth"], c, text, flush=True)
    json.dump(res, open(f"results_baseline_{BENCH}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print("Zeit", time.time() - t0)
