"""Lädt deutsche Sprachproben (Multilingual LibriSpeech, test) über die HF datasets-server API."""
import json, os, sys, io, concurrent.futures as cf
import requests, soundfile as sf, numpy as np
from scipy.signal import resample_poly

OUT = os.path.join(os.path.dirname(__file__), "data", "speech_de")
os.makedirs(OUT, exist_ok=True)
N = int(sys.argv[1]) if len(sys.argv) > 1 else 60
TOTAL = 3394
API = "https://datasets-server.huggingface.co/rows?dataset=facebook/multilingual_librispeech&config=german&split=test&offset={}&length=1"

def get(i):
    off = (i * TOTAL) // N
    dst = os.path.join(OUT, f"mls_{off:05d}.wav")
    if os.path.exists(dst): return dst
    r = requests.get(API.format(off), timeout=60).json()["rows"][0]["row"]
    a = requests.get(r["audio"][0]["src"], timeout=120).content
    x, sr = sf.read(io.BytesIO(a), dtype="float32")
    if x.ndim > 1: x = x.mean(1)
    if sr != 16000: x = resample_poly(x, 16000, sr).astype(np.float32)
    sf.write(dst, x, 16000, subtype="PCM_16")
    with open(dst + ".txt", "w", encoding="utf-8") as f: f.write(r["transcript"])
    return dst

with cf.ThreadPoolExecutor(6) as ex:
    for p in ex.map(get, range(N)): print(p)
