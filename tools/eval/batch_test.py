"""Whisper-Batching: mehrere kurze Sprachclips in EINEM 30-s-Fenster (mit 1 s Stille dazwischen)
vs. jeder Clip einzeln. Misst Zeit und Wortabweichung (einzeln = Referenz)."""
import glob, time, numpy as np, soundfile as sf
import _pywhispercpp as w
from pywhispercpp.model import Model
from common import wer, MODELS
import os
M = os.path.join(MODELS, "ggml-large-v3-turbo-q5_0.bin")
m = Model(M, n_threads=8, language="de", no_context=True, suppress_nst=True, print_progress=False, print_realtime=False, redirect_whispercpp_logs_to=None)
rng = np.random.default_rng(3)
files = sorted(glob.glob("data/speech_de/*.wav"))[1::5][:12]
clips = []
for p in files:
    x, _ = sf.read(p, dtype="float32")
    # Schnitt an Sprechpausen (wie echte Ereignisse): leiseste 100-ms-Stellen suchen
    e = np.array([np.sqrt(np.mean(x[i:i+1600]**2)) for i in range(0, len(x)-1600, 800)])
    quiet = np.nonzero(e < np.percentile(e, 15))[0] * 800
    a = int(rng.choice(quiet[quiet < len(x) - 16000 * 3]))
    ends = quiet[(quiet > a + 16000 * 2.5) & (quiet < a + 16000 * 6)]
    b = int(ends[0]) if len(ends) else a + 16000 * 4
    clips.append(x[a:b])
def single(x):
    if len(x) < 17600: x = np.pad(x, (0, 17600 - len(x)))
    return " ".join(s.text for s in m.transcribe(x)).strip()
t = time.time(); ref = [single(c) for c in clips]; t_single = time.time() - t
GAP = 32000
def batch(group):
    buf, spans = [], []
    pos = 0
    for c in group:
        spans.append((pos, pos + len(c))); buf += [c, np.zeros(GAP, np.float32)]; pos += len(c) + GAP
    audio = np.concatenate(buf)
    m.transcribe(audio, token_timestamps=True)
    ctx = m._ctx; texts = [""] * len(group); cur = None
    for si in range(w.whisper_full_n_segments(ctx)):
        for ti in range(w.whisper_full_n_tokens(ctx, si)):
            d = w.whisper_full_get_token_data(ctx, si, ti)
            tt = w.whisper_full_get_token_text(ctx, si, ti)
            if tt.startswith("[_") or tt.startswith("<|"): continue
            ms = (d.t0 + d.t1) * 5
            # ganze Wörter zuordnen: ein Token ohne führendes Leerzeichen gehört zum vorigen Wort
            if tt.startswith(" ") or cur is None:
                cur = next((i for i, (a, b) in enumerate(spans) if ms < (b + GAP / 2) / 16), len(group) - 1)
            texts[cur] += tt
    return [x.strip() for x in texts]
t = time.time(); out = []; group = []; total = 0
for c in clips:
    if total + len(c) + GAP > 28 * 16000 and group:
        out += batch(group); group, total = [], 0
    group.append(c); total += len(c) + GAP
out += batch(group); t_batch = time.time() - t
dev = [min(1, wer(r, o)) for r, o in zip(ref, out)]
print(f"{len(clips)} Clips: einzeln {t_single:.1f}s, gebündelt {t_batch:.1f}s, Wortabweichung {100*np.mean(dev):.1f}%")
for r, o in list(zip(ref, out))[:4]: print(" E:", r, "\n B:", o)
