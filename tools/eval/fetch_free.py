"""Frei lizenzierte Trainings-/Testdaten (nur CC0 und CC BY), ersetzt ESC-50.

- FSD50K (Fonseca et al., Zenodo; Spiegel: huggingface.co/datasets/Fhrozen/FSD50k):
  Husten, Niesen, Atmen, Lachen und Alltagsgeräusche; Lizenz wird PRO CLIP geprüft.
- Freesound (für Schnarchen, das FSD50K nicht enthält): öffentliche Suchseiten,
  nur "Creative Commons 0" und "Attribution", HQ-Vorschau (gleiche Lizenz wie der Sound).
Schreibt data/free/<klasse>/*.wav (16 kHz mono) und data/free/sources.csv (Attribution).
"""
import csv, io, json, os, re, random, sys, time
import numpy as np, requests, soundfile as sf
from scipy.signal import resample_poly

R = os.path.dirname(os.path.abspath(__file__))
FSD = os.path.join(R, "data", "fsd50k")
OUT = os.path.join(R, "data", "free")
HF = "https://huggingface.co/datasets/Fhrozen/FSD50k/resolve/main/clips"
UA = {"User-Agent": "Mozilla/5.0 (research; moonlight-eval)"}
random.seed(7)

def free_license(url):
    u = (url or "").lower()
    return "publicdomain/zero" in u or re.search(r"/licenses/by/\d", u) is not None

def lic_name(url):
    return "CC0 1.0" if "zero" in url.lower() else "CC BY " + re.search(r"/by/([\d.]+)", url).group(1)

def to16k(data, sr):
    x = data.mean(1) if data.ndim > 1 else data
    if sr != 16000:
        from math import gcd
        g = gcd(int(sr), 16000); x = resample_poly(x, 16000 // g, int(sr) // g)
    return x.astype(np.float32)

rows = []
def target(cls, name):
    return os.path.join(OUT, cls, name + ".wav")

def save(cls, name, x, meta):
    d = os.path.join(OUT, cls); os.makedirs(d, exist_ok=True)
    p = target(cls, name)
    if x is not None:
        sf.write(p, np.clip(x, -1, 1), 16000, subtype="PCM_16")
    rows.append({"class": cls, "file": os.path.relpath(p, R).replace("\\", "/"), **meta})

# ---------------- FSD50K ----------------
info = {}
for split in ("dev", "eval"):
    info.update({(split, k): v for k, v in json.load(open(os.path.join(FSD, f"{split}_clips_info_FSD50K.json"), encoding="utf-8")).items()})
clips = []
for split in ("dev", "eval"):
    for r in csv.DictReader(open(os.path.join(FSD, f"{split}.csv"), encoding="utf-8")):
        meta = info.get((split, r["fname"]))
        if meta and free_license(meta.get("license")):
            clips.append((split, r["fname"], set(r["labels"].split(",")), meta))
print("FSD50K Clips mit CC0/CC BY:", len(clips))

VOCAL = {"Speech", "Male_speech_and_man_speaking", "Female_speech_and_woman_speaking", "Child_speech_and_kid_speaking",
         "Conversation", "Laughter", "Cough", "Sneeze", "Breathing", "Gasp", "Sigh", "Singing", "Whispering", "Screaming", "Shout", "Yell"}
def pick(target, n, forbid=VOCAL):
    c = [x for x in clips if target in x[2] and not ((x[2] & forbid) - {target})]
    random.shuffle(c); return c[:n]

PLAN = [("husten", "Cough", 40), ("niesen", "Sneeze", 40), ("atmen", "Breathing", 40), ("lachen", "Laughter", 6)]
OTHER = ["Rain", "Wind", "Door", "Knock", "Walk_and_footsteps", "Typing", "Tick-tock", "Dog", "Cat", "Water_tap_and_faucet",
         "Toilet_flush", "Car_passing_by", "Bird", "Cricket", "Drawer_open_or_close", "Cupboard_open_or_close", "Keys_jangling",
         "Zipper_(clothing)", "Crumpling_and_crinkling", "Thunder", "Ringtone", "Alarm"]
PLAN += [("sonstiges", o, 6) for o in OTHER]

sess = requests.Session()
for cls, label, n in PLAN:
    got = pick(label, n)
    for split, fname, labels, meta in got:
        name = f"{label}_fsd{fname}"
        fmeta = {"source": "FSD50K", "id": fname, "title": meta.get("title", ""),
                 "author": meta.get("uploader", ""), "license": lic_name(meta["license"]), "url": f"https://freesound.org/s/{fname}/"}
        if os.path.exists(target(cls, name)):
            save(cls, name, None, fmeta); continue
        try:
            a = sess.get(f"{HF}/{split}/{fname}.wav", timeout=60).content
            x = to16k(*sf.read(io.BytesIO(a), dtype="float32"))
        except Exception as e:
            print("skip", fname, e); continue
        if len(x) > 16000 * 8:
            s = random.randint(0, len(x) - 16000 * 8); x = x[s:s + 16000 * 8]
        save(cls, name, x, fmeta)
    print(cls, label, len(got), flush=True)

# ---------------- Freesound: Schnarchen ----------------
# resumable: metadata cache, short timeouts, polite pacing
META = os.path.join(OUT, "freesound_snoring.json")
cache = json.load(open(META, encoding="utf-8")) if os.path.exists(META) else {}
TO = (10, 30)
def get(url, **kw):
    for attempt in range(3):
        try:
            r = sess.get(url, headers=UA, timeout=TO, **kw)
            if r.status_code == 429: time.sleep(20); continue
            return r
        except Exception as e:
            time.sleep(5)
    return None

ids = list(cache.keys())
if len(ids) < 60:
    for q in ("snoring", "snore"):
        for lic in ("Creative Commons 0", "Attribution"):
            for page in range(1, 6):
                r = get("https://freesound.org/search/", params={"q": q, "f": f'license:"{lic}"', "page": page})
                new = re.findall(r'href="/people/[^/]+/sounds/(\d+)/"', r.text) if r else []
                if not new: break
                ids += [i for i in dict.fromkeys(new) if i not in ids]
                time.sleep(1)
print("Freesound snoring Kandidaten:", len(ids), flush=True)
n_ok = 0
for sid in ids:
    if n_ok >= 40: break
    name = f"snoring_fs{sid}"
    m = cache.get(sid)
    if m and m.get("skip"): continue
    if m and os.path.exists(target("schnarchen", name)):
        save("schnarchen", name, None, m); n_ok += 1; continue
    r = get(f"https://freesound.org/s/{sid}/")
    if not r: continue
    h = r.text
    lic = re.search(r'href="(https?://creativecommons\.org/[^"]+)"', h)
    if not lic or not free_license(lic.group(1)):
        cache[sid] = {"skip": True}; continue
    title = re.search(r'<meta property="og:title" content="([^"]*)"', h)
    user = re.search(r'href="/people/([^/"]+)/"', h)
    prev = re.search(r'https://cdn\.freesound\.org/previews/\d+/\d+_\d+-hq\.mp3', h) or re.search(r'https://cdn\.freesound\.org/previews/\d+/\d+_\d+-lq\.mp3', h)
    if not prev: cache[sid] = {"skip": True}; continue
    a = get(prev.group(0))
    time.sleep(1)
    try:
        x = to16k(*sf.read(io.BytesIO(a.content), dtype="float32"))
    except Exception:
        cache[sid] = {"skip": True}; continue
    if len(x) < 16000 * 2: cache[sid] = {"skip": True}; continue
    L = min(len(x), 16000 * random.randint(4, 8))
    e = np.convolve(x ** 2, np.ones(16000), "valid")
    c = int(np.argmax(e)); s0 = max(0, min(len(x) - L, c - L // 2))
    meta = {"source": "Freesound", "id": sid, "title": title.group(1) if title else "", "author": user.group(1) if user else "",
            "license": lic_name(lic.group(1)), "url": f"https://freesound.org/s/{sid}/"}
    cache[sid] = meta
    save("schnarchen", name, x[s0:s0 + L], meta)
    n_ok += 1
    json.dump(cache, open(META, "w", encoding="utf-8"), indent=0)
    print("schnarchen", n_ok, sid, flush=True)
json.dump(cache, open(META, "w", encoding="utf-8"), indent=0)
# alte Dateien ohne Metadaten (aus dem abgebrochenen Lauf) entfernen
known = {f"snoring_fs{k}.wav" for k, v in cache.items() if not v.get("skip")}
for f in os.listdir(os.path.join(OUT, "schnarchen")):
    if f not in known: os.remove(os.path.join(OUT, "schnarchen", f))
print("schnarchen", n_ok)

with open(os.path.join(OUT, "sources.csv"), "w", newline="", encoding="utf-8") as f:
    w = csv.DictWriter(f, fieldnames=["class", "file", "source", "id", "title", "author", "license", "url"])
    w.writeheader(); w.writerows(rows)
from collections import Counter
print(Counter(r["class"] for r in rows), Counter(r["license"] for r in rows))
