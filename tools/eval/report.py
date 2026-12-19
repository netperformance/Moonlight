import json, sys
from collections import Counter, defaultdict
TRUTH_OK = {  # welche Vorhersage gilt als richtig
  "sprechen": {"sprechen"}, "sprechen_leise": {"sprechen"}, "murmeln": {"murmeln"},
  "schnarchen": {"schnarchen"}, "husten": {"husten"}, "niesen": {"niesen"},
  "atmen": {"sonstiges", "atmen"}, "sonstiges": {"sonstiges"}, "lachen": {"sprechen", "sonstiges", "murmeln", "lachen"},
}
def report(fn):
    res = json.load(open(fn, encoding="utf-8"))
    by = defaultdict(Counter)
    for r in res: by[r["truth"]][r["pred"]] += 1
    preds = sorted({r["pred"] for r in res})
    print(f"\n== {fn}")
    print(f"{'Wahrheit':16}" + "".join(f"{p[:10]:>11}" for p in preds) + "   richtig")
    tot = ok = 0
    for t in ["sprechen", "sprechen_leise", "murmeln", "schnarchen", "husten", "niesen", "atmen", "sonstiges"]:
        c = by[t]; n = sum(c.values())
        k = sum(v for p, v in c.items() if p in TRUTH_OK[t])
        tot += n; ok += k
        print(f"{t:16}" + "".join(f"{c[p]:>11}" for p in preds) + f"   {100*k/max(1,n):5.1f}%")
    # Makro-Mittel über Kategorien
    accs = [sum(v for p, v in by[t].items() if p in TRUTH_OK[t]) / max(1, sum(by[t].values())) for t in ["sprechen","sprechen_leise","murmeln","schnarchen","husten","niesen","atmen","sonstiges"]]
    print(f"Gesamt {100*ok/tot:.1f}%   Makro-Mittel {100*sum(accs)/len(accs):.1f}%")
for f in sys.argv[1:]: report(f)
