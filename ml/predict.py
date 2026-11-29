"""Smoke-test exported model probabilities and warm CPU inference latency."""
import argparse
import json
from pathlib import Path
from time import perf_counter

import numpy as np
import onnxruntime as ort
from PIL import Image


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--model", type=Path, required=True, help="Version folder containing model.onnx and labels.json")
    parser.add_argument("--photo", type=Path, required=True)
    parser.add_argument("--runs", type=int, default=20)
    args = parser.parse_args()
    if args.runs < 1:
        parser.error("--runs must be positive")
    labels = json.loads((args.model / "labels.json").read_text(encoding="utf-8"))
    session = ort.InferenceSession(str(args.model / "model.onnx"), providers=["CPUExecutionProvider"])
    with Image.open(args.photo) as photo:
        pixels = np.asarray(photo.convert("RGB").resize((224, 224), Image.Resampling.BILINEAR), dtype=np.float32)
    pixels = pixels.transpose(2, 0, 1)[None]
    session.run(["probabilities"], {"image": pixels})  # Warm-up, excluded from measured inference time.
    timings = []
    for _ in range(args.runs):
        start = perf_counter()
        probabilities = session.run(["probabilities"], {"image": pixels})[0][0]
        timings.append((perf_counter() - start) * 1000)
    if len(probabilities) != len(labels) or not np.isfinite(probabilities).all() or not np.isclose(probabilities.sum(), 1, atol=1e-4):
        raise ValueError("Unexpected probabilities or label count")
    print(json.dumps({"top3": [{"machine": labels[i], "confidence": float(probabilities[i])}
                               for i in np.argsort(-probabilities)[:3]],
                      "latency_ms_mean": float(np.mean(timings)), "latency_ms_p95": float(np.percentile(timings, 95)),
                      "model_bytes": (args.model / "model.onnx").stat().st_size,
                      "timing_scope": "warm CPU inference, excludes file decoding and session loading"}, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
