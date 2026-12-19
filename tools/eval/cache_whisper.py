import sys, json, time
from common import *
model, subset = sys.argv[1], (sys.argv[2] if len(sys.argv) > 2 else "all")
SP = {"sprechen", "sprechen_leise", "murmeln"}
out, t0 = {}, time.time()
for m in manifest():
    if subset == "speech" and m["truth"] not in SP: continue
    x = load(m["path"])
    t1 = time.time()
    text, p, n = whisper(x, model, threads=6)
    out[m["path"]] = {"text": text, "p": p, "n": n, "sec": time.time() - t1}
json.dump(out, open(f"whisper_{model}_{subset}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=0)
print(model, subset, "fertig", time.time() - t0)
