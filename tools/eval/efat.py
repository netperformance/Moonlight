"""EfficientAT (AudioSet, 527 Klassen) mit export-freundlicher Mel-Vorverarbeitung.
EfficientMel ersetzt torch.stft durch conv1d mit DFT-Kernen -> 1:1 in ONNX exportierbar."""
import os, sys, numpy as np, torch, torch.nn as nn, torchaudio
R = os.path.dirname(os.path.abspath(__file__))
EA = os.path.join(R, "ext", "EfficientAT")
sys.path.insert(0, EA)
_cwd = os.getcwd(); os.chdir(EA)
from models.mn.model import get_model as get_mn
from models.dymn.model import get_model as get_dymn
from models.preprocess import AugmentMelSTFT
from helpers.utils import NAME_TO_WIDTH, labels as LABELS
os.chdir(_cwd)

SR = 32000

class EfficientMel(nn.Module):
    def __init__(self, n_mels=128, sr=32000, win=800, hop=320, n_fft=1024):
        super().__init__()
        self.hop, self.n_fft = hop, n_fft
        w = torch.hann_window(win, periodic=False)
        w = nn.functional.pad(w, ((n_fft - win) // 2, (n_fft - win + 1) // 2))  # wie torch.stft
        n = torch.arange(n_fft).float(); k = torch.arange(n_fft // 2 + 1).float()
        ang = 2 * np.pi * k[:, None] * n[None, :] / n_fft
        self.register_buffer("cos", (torch.cos(ang) * w)[:, None, :])
        self.register_buffer("sin", (-torch.sin(ang) * w)[:, None, :])
        mb, _ = torchaudio.compliance.kaldi.get_mel_banks(n_mels, n_fft, sr, 0.0, sr // 2 - 1000,
                                                          vtln_low=100.0, vtln_high=-500., vtln_warp_factor=1.0)
        self.register_buffer("mel", nn.functional.pad(mb, (0, 1)))
        self.register_buffer("pre", torch.tensor([[[-.97, 1.]]]))
    def forward(self, x):                     # x: [B, N] (32 kHz)
        x = nn.functional.conv1d(x.unsqueeze(1), self.pre)            # [B,1,N-1]
        p = self.n_fft // 2
        x = nn.functional.pad(x, (p, p), mode="reflect")
        re = nn.functional.conv1d(x, self.cos, stride=self.hop)
        im = nn.functional.conv1d(x, self.sin, stride=self.hop)
        pw = re * re + im * im                                         # [B,513,T]
        m = torch.matmul(self.mel, pw)
        return ((m + 1e-5).log() + 4.5) / 5.                           # [B,128,T]

class Tagger(nn.Module):
    """Waveform (32 kHz) -> 527 Sigmoid-Wahrscheinlichkeiten"""
    def __init__(self, name):
        super().__init__()
        os.chdir(EA)
        try:
            if name.startswith("dymn"):
                self.net = get_dymn(width_mult=NAME_TO_WIDTH(name), pretrained_name=name)
            else:
                self.net = get_mn(width_mult=NAME_TO_WIDTH(name), pretrained_name=name)
        finally:
            os.chdir(_cwd)
        self.mel = EfficientMel()
        self.eval()
    def forward(self, wav):
        spec = self.mel(wav).unsqueeze(1)
        logits, _ = self.net(spec)
        return torch.sigmoid(logits)

_models = {}
def tag_windows(x16, name, win_s=2.0, hop_s=0.5):
    """x16: 16-kHz-Audio -> [W,527] Scores für Fenster (32 kHz hochgerechnet)."""
    from scipy.signal import resample_poly
    if name not in _models: _models[name] = Tagger(name)
    m = _models[name]
    from dsp import up2
    x = up2(x16.astype(np.float32))   # wie in der App (Dsp.up2)
    W, H = int(win_s * SR), int(hop_s * SR)
    if len(x) < W: x = np.pad(x, (0, W - len(x)))
    starts = list(range(0, len(x) - W + 1, H))
    if starts[-1] + W < len(x): starts.append(len(x) - W)
    batch = torch.from_numpy(np.stack([x[s:s + W] for s in starts]))
    with torch.no_grad():
        return m(batch).numpy(), np.array(starts) / SR

if __name__ == "__main__":
    # Prüfen: EfficientMel == AugmentMelSTFT (eval)
    ref = AugmentMelSTFT(n_mels=128, sr=32000, win_length=800, hopsize=320); ref.eval()
    x = torch.randn(1, 64000) * 0.1
    a, b = ref(x), EfficientMel()(x)
    print("Mel max abs diff:", (a - b).abs().max().item(), a.shape, b.shape)
