import numpy as np
from clf_eval import build, MAP
from common import manifest, load
from dsp import spectral_feats
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import StratifiedKFold, cross_val_predict
from sklearn.preprocessing import StandardScaler
from sklearn.pipeline import make_pipeline
X, y = build(["yamnet", "mn40_as_ext@3"])
sp = np.array([spectral_feats(load(m["path"])) for m in manifest() if MAP[m["truth"]] is not None])
for nm, XX in [("ohne", X), ("mit Spektral", np.hstack([X, sp]))]:
    for C in (0.3, 1, 3, 10):
        p = cross_val_predict(make_pipeline(StandardScaler(), LogisticRegression(C=C, max_iter=5000, class_weight="balanced")), XX, y,
                              cv=StratifiedKFold(5, shuffle=True, random_state=0))
        acc = {c: (p[y == c] == c).mean() for c in sorted(set(y))}
        print(f"{nm:14} C={C:<4} makro {100*np.mean(list(acc.values())):.1f}%  " + "  ".join(f"{c[:6]} {100*a:.0f}%" for c, a in acc.items()))
