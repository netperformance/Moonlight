"""DSP-Hilfen, identisch in Kotlin nachgebaut (Dsp.kt)."""
import numpy as np
# Halbband-FIR für 16->32 kHz (Kaiser-gefenstertes sinc, 63 Taps)
def _halfband(taps=63, beta=8.0):
    n = np.arange(taps) - (taps - 1) / 2
    h = np.sinc(n / 2) * np.kaiser(taps, beta)
    return (h / h.sum() * 2).astype(np.float32)
HB = _halfband()
def up2(x):
    y = np.zeros(2 * len(x), np.float32); y[::2] = x
    return np.convolve(y, HB, mode="same").astype(np.float32)

def spectral_feats(x, floor_q=0.5):
    """Tieffrequenz-Anteil (<500 Hz) und spektrale Flachheit, gemittelt über die lauteren Frames."""
    N, H = 512, 256
    if len(x) < N: x = np.pad(x, (0, N - len(x)))
    nf = 1 + (len(x) - N) // H
    w = np.hanning(N).astype(np.float32)
    F = np.stack([x[i*H:i*H+N] * w for i in range(nf)])
    P = np.abs(np.fft.rfft(F, axis=1)) ** 2 + 1e-12
    e = P.sum(1); act = e >= np.quantile(e, floor_q)
    k500 = int(500 / 16000 * N)
    low = (P[act, 1:k500].sum(1) / P[act, 1:].sum(1)).mean()
    flat = (np.exp(np.log(P[act, 1:]).mean(1)) / P[act, 1:].mean(1)).mean()
    return [float(low), float(flat)]
