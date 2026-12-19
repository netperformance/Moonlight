import sys, time, numpy as np, torch, onnxruntime as ort
import efat
name = sys.argv[1] if len(sys.argv) > 1 else "mn40_as_ext"
out = f"models/{name}.onnx"
m = efat.Tagger(name)
x = torch.randn(1, 96000) * 0.05
torch.onnx.export(m, (x,), out, input_names=["wav"], output_names=["probs"],
                  dynamic_axes={"wav": {0: "b", 1: "n"}, "probs": {0: "b"}}, opset_version=17, dynamo=False)
s = ort.InferenceSession(out, providers=["CPUExecutionProvider"])
for n in (96000, 64000):
    x = (np.random.randn(2, n) * 0.05).astype(np.float32)
    a = m(torch.from_numpy(x)).detach().numpy(); b = s.run(None, {"wav": x})[0]
    print(n, "max diff", np.abs(a - b).max())
o = ort.SessionOptions(); o.intra_op_num_threads = 4
s = ort.InferenceSession(out, o, providers=["CPUExecutionProvider"])
x = (np.random.randn(1, 96000) * 0.05).astype(np.float32)
s.run(None, {"wav": x}); t = time.time()
for _ in range(10): s.run(None, {"wav": x})
print("ms/3s-Fenster (PC, 4 Threads):", (time.time() - t) * 100)
import os; print("MB", os.path.getsize(out) / 1e6)
