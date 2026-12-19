import os, csv, re
import numpy as np, soundfile as sf

R = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(R, "..", "..", "app", "src", "main", "assets")
MODELS = os.path.join(R, "models")

def load(p):
    x, sr = sf.read(p if os.path.isabs(p) else os.path.join(R, p), dtype="float32")
    assert sr == 16000
    return x

BENCH = os.environ.get("BENCH", "bench_free")   # bench_free (CC0/CC BY) oder bench (ESC-50, nur intern)

def manifest():
    return list(csv.DictReader(open(os.path.join(R, "data", BENCH, "manifest.csv"), encoding="utf-8")))

# ---------------- YAMNet (identisch zur App: 15600er Fenster) ----------------
_yam = None
def yamnet_labels():
    rows = list(csv.reader(open(os.path.join(ASSETS, "yamnet_class_map.csv"), encoding="utf-8")))[1:]
    return [r[2] for r in rows]

def yamnet_windows(x, hop=8000):
    global _yam
    from ai_edge_litert.interpreter import Interpreter
    if _yam is None:
        _yam = Interpreter(model_path=os.path.join(ASSETS, "yamnet.tflite"), num_threads=4)
        _yam.allocate_tensors()
    i, o = _yam.get_input_details()[0], _yam.get_output_details()[0]
    out, start, W = [], 0, 15600
    while True:
        buf = np.zeros(W, np.float32); n = min(W, len(x) - start)
        if n <= 0: break
        buf[:n] = x[start:start + n]
        _yam.set_tensor(i["index"], buf); _yam.invoke()
        out.append(_yam.get_tensor(o["index"])[0].copy())
        if start + W >= len(x): break
        start += hop
    return np.array(out)

# ---------------- Whisper (whisper.cpp über pywhispercpp) ----------------
_wh = {}
def whisper(x, model="ggml-small-q5_1.bin", threads=8):
    from pywhispercpp.model import Model
    import _pywhispercpp as w
    path = model if os.path.isabs(model) else (os.path.join(ASSETS, model) if os.path.exists(os.path.join(ASSETS, model)) else os.path.join(MODELS, model))
    if path not in _wh:
        _wh[path] = Model(path, n_threads=threads, language="de", translate=False, no_context=True,
                          suppress_nst=True, print_progress=False, print_realtime=False, redirect_whispercpp_logs_to=None)
    m = _wh[path]
    if len(x) < 17600: x = np.pad(x, (0, 17600 - len(x)))
    segs = m.transcribe(x.astype(np.float32))
    ctx = m._ctx
    ps = []
    for si in range(w.whisper_full_n_segments(ctx)):
        for ti in range(w.whisper_full_n_tokens(ctx, si)):
            t = w.whisper_full_get_token_text(ctx, si, ti)
            if t.startswith("[_") or t.startswith("<|"): continue
            ps.append(w.whisper_full_get_token_p(ctx, si, ti))
    text = re.sub(r"\s+", " ", " ".join(s.text for s in segs)).strip()
    return text, (float(np.mean(ps)) if ps else 0.0), len(ps)

HALLU = ["untertitel", "vielen dank fürs zuschauen", "vielen dank für's zuschauen", "amara.org",
         "copyright", "zdf", "bis zum nächsten mal", "abonnieren"]
def is_hallucination(t):
    l = t.lower()
    if re.fullmatch(r"[\W_♪*]*", l): return True
    return any(h in l for h in HALLU) and len(l) < 80

def wer(ref, hyp):
    norm = lambda s: re.sub(r"[^\wäöüß ]", " ", s.lower()).split()
    r, h = norm(ref), norm(hyp)
    d = np.arange(len(h) + 1)
    for i in range(1, len(r) + 1):
        prev, d[0] = d.copy(), i
        for j in range(1, len(h) + 1):
            d[j] = min(prev[j] + 1, d[j-1] + 1, prev[j-1] + (r[i-1] != h[j-1]))
    return d[len(h)] / max(1, len(r))
def key(p): return p.replace("\\", "/")
