"""Offline CLI and export smoke tests; synthetic images do not measure model quality."""
import contextlib
import io
import json
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import numpy as np
import onnxruntime as ort
import torch
from PIL import Image

import train


class TrainingOptionsTest(unittest.TestCase):
    def invalid(self, *options):
        with patch.object(sys, "argv", ["train.py", "--data", "/unused", "--out", "/unused", *options]):
            with contextlib.redirect_stderr(io.StringIO()):
                with self.assertRaises(SystemExit) as error:
                    train.main()
        self.assertEqual(error.exception.code, 2)

    def test_rejects_unknown_architecture(self):
        self.invalid("--arch", "unknown")

    def test_rejects_invalid_label_smoothing(self):
        for value in ("-0.1", "1.1", "nan", "inf"):
            with self.subTest(value=value):
                self.invalid("--label-smoothing", value)

    def smoke(self, arch, smoothing, explicit_arch):
        torch.set_num_threads(1)
        with tempfile.TemporaryDirectory(prefix="formai-train-") as directory:
            root = Path(directory)
            names = {"a": "Prensa", "b": "Jalón", "c": "Remo"}
            (root / "machines.json").write_text(json.dumps(names), encoding="utf-8")
            for split in ("train", "val", "test"):
                for index, slug in enumerate(names):
                    path = root / split / slug
                    path.mkdir(parents=True)
                    for photo in range(2):
                        Image.new("RGB", (224, 224), (index * 75, photo * 50, 100)).save(path / f"{photo}.jpg")
            constructor = getattr(train.models, f"mobilenet_v3_{arch}")
            created = []

            def offline_model(*, weights):
                self.assertIsNotNone(weights)
                model = constructor(weights=None)  # No download or network access.
                created.append(model)
                return model

            args = ["train.py", "--data", str(root), "--out", str(root / "out"),
                    "--epochs-head", "1", "--epochs-fine", "1"]
            if explicit_arch:
                args.extend(["--arch", arch, "--label-smoothing", str(smoothing)])
            with patch.object(sys, "argv", args), \
                    patch.object(train.models, f"mobilenet_v3_{arch}", side_effect=offline_model), \
                    patch.object(torch.backends.mps, "is_available", return_value=False), \
                    patch.object(torch.cuda, "is_available", return_value=False), \
                    contextlib.redirect_stdout(io.StringIO()):
                train.main()
            output = root / "out"
            self.assertEqual({file.name for file in output.iterdir()},
                             {"model.onnx", "labels.json", "metrics.json", "params.json"})
            self.assertEqual(json.loads((output / "labels.json").read_text()), list(names.values()))
            params = json.loads((output / "params.json").read_text())
            self.assertEqual(params["arch"], f"mobilenet_v3_{arch}")
            self.assertEqual(params["label_smoothing"], smoothing)
            metrics = json.loads((output / "metrics.json").read_text())
            self.assertLessEqual(metrics["top1"], metrics["top3"])
            self.assertLessEqual(metrics["top3"], 100)
            self.assertEqual(sum(metrics["per_class_count"].values()), 6)
            session = ort.InferenceSession(str(output / "model.onnx"), providers=["CPUExecutionProvider"])
            pixels = np.random.default_rng(42).uniform(0, 255, (1, 3, 224, 224)).astype(np.float32)
            probabilities = session.run(None, {"image": pixels})[0]
            with torch.no_grad():
                expected = train.Exportable(created[0]).eval()(torch.from_numpy(pixels)).numpy()
            np.testing.assert_allclose(probabilities, expected, rtol=1e-4, atol=1e-6)
            np.testing.assert_allclose(probabilities.sum(axis=1), [1.0], atol=1e-6)
            self.assertLess((output / "model.onnx").stat().st_size, 20 * 1024 * 1024)

    def test_default_small_keeps_outputs_and_export_parity(self):
        self.smoke("small", 0.0, explicit_arch=False)

    def test_large_with_label_smoothing_keeps_export_contract(self):
        self.smoke("large", 0.1, explicit_arch=True)


if __name__ == "__main__":
    unittest.main()
