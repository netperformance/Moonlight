"""Zusätzliche CC0/CC-BY-Trainingsclips aus FSD50K (nie im Test verwendet):
data/free_extra/<klasse>/*.wav + sources.csv. Überspringt alle Clips aus data/free."""
import csv, io, json, os, random, re
import numpy as np, requests, soundfile as sf
from scipy.signal import resample_poly
from math import gcd
R = os.path.dirname(os.path.abspath(__file__))
FSD = os.path.join(R, "data", "fsd50k"); OUT = os.path.join(R, "data", "free_extra")
HF = "https://huggingface.co/datasets/Fhrozen/FSD50k/resolve/main/clips"
random.seed(99)
used = {r["id"] for r in csv.DictReader(open(os.path.join(R, "data", "free", "sources.csv"), encoding="utf-8"))}
def free(u): u = (u or "").lower(); return "publicdomain/zero" in u or re.search(r"/licenses/by/\d", u) is not None
def lic(u): return "CC0 1.0" if "zero" in u.lower() else "CC BY " + re.search(r"/by/([\d.]+)", u).group(1)
info, clips = {}, []
for sp in ("dev", "eval"):
    info.update({(sp, k): v for k, v in json.load(open(os.path.join(FSD, f"{sp}_clips_info_FSD50K.json"), encoding="utf-8")).items()})
for sp in ("dev", "eval"):
    for r in csv.DictReader(open(os.path.join(FSD, f"{sp}.csv"), encoding="utf-8")):
        m = info.get((sp, r["fname"]))
        if m and free(m.get("license")) and r["fname"] not in used:
            clips.append((sp, r["fname"], set(r["labels"].split(",")), m))
VOCAL = {"Speech", "Male_speech_and_man_speaking", "Female_speech_and_woman_speaking", "Child_speech_and_kid_speaking",
         "Conversation", "Laughter", "Cough", "Sneeze", "Breathing", "Gasp", "Sigh", "Singing", "Whispering", "Screaming", "Shout", "Yell"}
OTHER = ["Rain", "Wind", "Door", "Knock", "Walk_and_footsteps", "Typing", "Tick-tock", "Dog", "Cat", "Water_tap_and_faucet",
         "Toilet_flush", "Car_passing_by", "Bird", "Cricket", "Drawer_open_or_close", "Cupboard_open_or_close", "Keys_jangling",
         "Zipper_(clothing)", "Crumpling_and_crinkling", "Thunder", "Ringtone", "Alarm"]
PLAN = [("husten", "Cough", 80), ("niesen", "Sneeze", 80), ("atmen", "Breathing", 80)] + [("sonstiges", o, 6) for o in OTHER]
rows, s = [], requests.Session()
for cls, label, n in PLAN:
    c = [x for x in clips if label in x[2] and not ((x[2] & VOCAL) - {label})]
    random.shuffle(c); k = 0
    for sp, fn, _, m in c:
        if k >= n: break
        d = os.path.join(OUT, cls); os.makedirs(d, exist_ok=True); p = os.path.join(d, f"{label}_fsd{fn}.wav")
        if not os.path.exists(p):
            try:
                x, sr = sf.read(io.BytesIO(s.get(f"{HF}/{sp}/{fn}.wav", timeout=60).content), dtype="float32")
            except Exception: continue
            x = x.mean(1) if x.ndim > 1 else x
            if sr != 16000: g = gcd(int(sr), 16000); x = resample_poly(x, 16000 // g, int(sr) // g)
            if len(x) > 16000 * 8: st = random.randint(0, len(x) - 16000 * 8); x = x[st:st + 16000 * 8]
            sf.write(p, np.clip(x, -1, 1).astype(np.float32), 16000, subtype="PCM_16")
        rows.append({"class": cls, "file": os.path.relpath(p, R).replace("\\", "/"), "source": "FSD50K", "id": fn,
                     "title": m.get("title", ""), "author": m.get("uploader", ""), "license": lic(m["license"]), "url": f"https://freesound.org/s/{fn}/"})
        k += 1
    print(cls, label, k, flush=True)
with open(os.path.join(OUT, "sources.csv"), "w", newline="", encoding="utf-8") as f:
    w = csv.DictWriter(f, fieldnames=list(rows[0].keys())); w.writeheader(); w.writerows(rows)
