"""Quantizes a whisper.cpp ggml model (f16) to Q4_0 – byte-identical to whisper.cpp's
`whisper-quantize <in> <out> q4_0` (v1.9.6), without having to build it.

    python tools/eval/quantize_q4_0.py models/ggml-large-v3-turbo.bin models/ggml-large-v3-turbo-q4_0.bin

Used for the quantization comparison in docs/BENCHMARK.md (Q4_0 is the fastest variant on ARM,
but less accurate than Q8_0, which the app uses).

Needs only numpy. Reference: ggml/src/ggml-quants.c quantize_row_q4_0_ref and
examples/common-ggml.cpp ggml_common_quantize_0.
"""
import struct
import sys

import numpy as np

GGML_FILE_MAGIC = 0x67676D6C
QNT_VERSION, QNT_FACTOR = 2, 1000
FTYPE_MOSTLY_Q4_0 = 2
TYPE_F32, TYPE_F16, TYPE_Q4_0 = 0, 1, 2
QK = 32
SKIP = {"encoder.conv1.bias", "encoder.conv2.bias", "encoder.positional_embedding", "decoder.positional_embedding"}


def quantize_q4_0(x: np.ndarray) -> bytes:
    """ggml quantize_row_q4_0_ref for a flat float32 array (length multiple of 32)."""
    b = x.astype(np.float32).reshape(-1, QK)
    idx = np.argmax(np.abs(b), axis=1)  # first element with the largest magnitude, like the C loop
    mx = b[np.arange(len(b)), idx]
    d = (mx / np.float32(-8)).astype(np.float32)
    with np.errstate(divide="ignore"):
        inv = np.where(d != 0, np.float32(1) / d, np.float32(0)).astype(np.float32)
    q = b * inv[:, None]
    q = np.minimum(15, np.trunc((q + np.float32(8.5)).astype(np.float32)).astype(np.int8)).astype(np.uint8)
    qs = (q[:, :16] | (q[:, 16:] << 4)).astype(np.uint8)
    out = np.empty((len(b), 18), dtype=np.uint8)
    out[:, :2] = d.astype(np.float16).view(np.uint8).reshape(-1, 2)
    out[:, 2:] = qs
    return out.tobytes()


def main(src: str, dst: str) -> None:
    with open(src, "rb") as f, open(dst, "wb") as o:
        magic, = struct.unpack("<I", f.read(4))
        if magic != GGML_FILE_MAGIC:
            sys.exit("not a ggml whisper model")
        o.write(struct.pack("<I", magic))
        hp = list(struct.unpack("<11i", f.read(44)))
        hp[10] = QNT_VERSION * QNT_FACTOR + FTYPE_MOSTLY_Q4_0
        o.write(struct.pack("<11i", *hp))
        n_mel, n_fft = struct.unpack("<2i", f.read(8))
        o.write(struct.pack("<2i", n_mel, n_fft) + f.read(n_mel * n_fft * 4))
        n_vocab, = struct.unpack("<i", f.read(4))
        o.write(struct.pack("<i", n_vocab))
        for _ in range(n_vocab):
            ln, = struct.unpack("<I", f.read(4))
            o.write(struct.pack("<I", ln) + f.read(ln))
        while True:
            head = f.read(12)
            if len(head) < 12:
                break
            n_dims, length, ttype = struct.unpack("<3i", head)
            ne = struct.unpack(f"<{n_dims}i", f.read(4 * n_dims))
            name = f.read(length)
            n = int(np.prod(ne))
            quant = n_dims == 2 and name.decode() not in SKIP
            if quant and ttype not in (TYPE_F32, TYPE_F16):
                sys.exit(f"{name.decode()}: input must be f16/f32")
            data = f.read(n * (4 if ttype == TYPE_F32 else 2))
            o.write(struct.pack("<3i", n_dims, length, TYPE_Q4_0 if quant else ttype))
            o.write(struct.pack(f"<{n_dims}i", *ne) + name)
            if quant:
                x = np.frombuffer(data, dtype=np.float32 if ttype == TYPE_F32 else np.float16).astype(np.float32)
                o.write(quantize_q4_0(x))
            else:
                o.write(data)


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
