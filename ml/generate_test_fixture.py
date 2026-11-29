"""Generate a tiny RGB-sensitive ONNX fixture; this is not a trained classifier."""
import json
from pathlib import Path

import numpy as np
import onnx
from onnx import TensorProto, helper, numpy_helper


def main():
    target = Path(__file__).resolve().parents[1] / "src/test/resources/recognition/v1"
    target.mkdir(parents=True, exist_ok=True)
    nodes = [helper.make_node("ReduceMean", ["image", "axes"], ["channels"], keepdims=0),
             helper.make_node("Div", ["channels", "scale"], ["logits"]),
             helper.make_node("Concat", ["logits", "unknown"], ["all_logits"], axis=1),
             helper.make_node("Softmax", ["all_logits"], ["probabilities"], axis=1)]
    graph = helper.make_graph(nodes, "formai-test-rgb",
                              [helper.make_tensor_value_info("image", TensorProto.FLOAT, [1, 3, 224, 224])],
                              [helper.make_tensor_value_info("probabilities", TensorProto.FLOAT, [1, 4])],
                              [numpy_helper.from_array(np.array([2, 3], dtype=np.int64), "axes"),
                               numpy_helper.from_array(np.array(255 / 4, dtype=np.float32), "scale"),
                               numpy_helper.from_array(np.array([[0]], dtype=np.float32), "unknown")])
    model = helper.make_model(graph, opset_imports=[helper.make_opsetid("", 18)], ir_version=10)
    onnx.checker.check_model(model)
    onnx.save(model, target / "model.onnx")
    (target / "labels.json").write_text(json.dumps(["Prensa de pierna 45°", "Press de pecho", "Jalón polea alta", "Desconocida"], ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(target / "model.onnx")


if __name__ == "__main__":
    main()
