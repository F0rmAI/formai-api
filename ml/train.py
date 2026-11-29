"""Train MobileNetV3 (small or large) and export a self-contained ONNX graph (NFR-018)."""
import argparse
import json
import random
from datetime import datetime, timezone
from pathlib import Path

import numpy as np
import torch
from torch import nn
from torch.utils.data import DataLoader
from torchvision import datasets, models, transforms

MEAN = [0.485, 0.456, 0.406]
STD = [0.229, 0.224, 0.225]


class Exportable(nn.Module):
    """Accept RGB pixels in NCHW order, float32 0..255; return probabilities."""

    def __init__(self, model):
        super().__init__()
        self.model = model
        self.register_buffer("mean", torch.tensor(MEAN).view(1, 3, 1, 1))
        self.register_buffer("std", torch.tensor(STD).view(1, 3, 1, 1))

    def forward(self, image):
        return torch.softmax(self.model((image / 255.0 - self.mean) / self.std), dim=1)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--data", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--epochs-head", type=int, default=8)
    parser.add_argument("--epochs-fine", type=int, default=12)
    parser.add_argument("--arch", choices=("small", "large"), default="small")
    parser.add_argument("--label-smoothing", type=float, default=0.0)
    parser.add_argument("--seed", type=int, default=42)
    args = parser.parse_args()
    if args.epochs_head < 1 or args.epochs_fine < 1:
        parser.error("Both training phases require at least one epoch")
    if not 0.0 <= args.label_smoothing <= 1.0:
        parser.error("--label-smoothing must be between 0 and 1")
    random.seed(args.seed)
    np.random.seed(args.seed)
    torch.manual_seed(args.seed)
    if torch.cuda.is_available():
        torch.cuda.manual_seed_all(args.seed)
    torch.backends.cudnn.benchmark = False
    torch.backends.cudnn.deterministic = True
    device = torch.device("mps" if torch.backends.mps.is_available() else "cuda" if torch.cuda.is_available() else "cpu")
    print(f"Device: {device}", flush=True)
    training = transforms.Compose([
        transforms.RandomResizedCrop(224, scale=(0.6, 1.0)),
        transforms.RandomHorizontalFlip(), transforms.RandomRotation(15),
        transforms.ColorJitter(0.3, 0.3, 0.3), transforms.ToTensor(),
        transforms.Normalize(MEAN, STD),
    ])
    evaluation = transforms.Compose([
        transforms.Resize((224, 224), interpolation=transforms.InterpolationMode.BILINEAR),
        transforms.ToTensor(), transforms.Normalize(MEAN, STD),
    ])
    splits = {name: datasets.ImageFolder(args.data / name, training if name == "train" else evaluation)
              for name in ("train", "val", "test")}
    classes = splits["train"].classes  # ImageFolder's alphabetical slug order is the output order.
    if len(classes) < 3 or any(ds.classes != classes for ds in splits.values()):
        raise ValueError("Train, val and test must contain the same (at least three) nonempty classes")
    names = json.loads((args.data / "machines.json").read_text(encoding="utf-8"))
    if not isinstance(names, dict) or any(not isinstance(names.get(slug), str) or not names[slug].strip() for slug in classes):
        raise ValueError("machines.json must map every class slug to a nonempty display name")
    labels = [names[slug].strip() for slug in classes]
    if len(set(labels)) != len(labels):
        raise ValueError("Display names must be unique")
    generator = torch.Generator().manual_seed(args.seed)
    loaders = {name: DataLoader(ds, batch_size=32, shuffle=name == "train", num_workers=0, generator=generator)
               for name, ds in splits.items()}
    model = (models.mobilenet_v3_small(weights=models.MobileNet_V3_Small_Weights.IMAGENET1K_V1)
             if args.arch == "small" else
             models.mobilenet_v3_large(weights=models.MobileNet_V3_Large_Weights.IMAGENET1K_V2))
    model.classifier[3] = nn.Linear(model.classifier[3].in_features, len(classes))
    model.to(device)
    criterion = nn.CrossEntropyLoss(label_smoothing=args.label_smoothing)

    @torch.no_grad()
    def evaluate(split):
        model.eval()
        top1 = top3 = total = 0
        correct = [0] * len(classes)
        counts = [0] * len(classes)
        for images, targets in loaders[split]:
            images, targets = images.to(device), targets.to(device)
            best = model(images).topk(3, dim=1).indices
            hits = best[:, 0] == targets
            top1 += hits.sum().item()
            top3 += (best == targets[:, None]).any(dim=1).sum().item()
            total += len(targets)
            for label, hit in zip(targets.cpu().tolist(), hits.cpu().tolist()):
                counts[label] += 1
                correct[label] += int(hit)
        return {"top1": round(100 * top1 / total, 3), "top3": round(100 * top3 / total, 3),
                "per_class_accuracy": {labels[i]: round(100 * correct[i] / counts[i], 3) for i in range(len(classes))},
                "per_class_count": dict(zip(labels, counts))}

    def train(epochs, learning_rate, backbone):
        for parameter in model.features.parameters():
            parameter.requires_grad = backbone
        optimizer = torch.optim.AdamW((p for p in model.parameters() if p.requires_grad), lr=learning_rate)
        for epoch in range(epochs):
            model.train()
            if not backbone:
                model.features.eval()  # Freeze pretrained batch-normalization statistics with the backbone.
            for images, targets in loaders["train"]:
                images, targets = images.to(device), targets.to(device)
                optimizer.zero_grad(set_to_none=True)
                criterion(model(images), targets).backward()
                optimizer.step()
            print(f"Phase {'fine' if backbone else 'head'}, epoch {epoch + 1}/{epochs}: {evaluate('val')}", flush=True)

    train(args.epochs_head, 1e-3, False)
    train(args.epochs_fine, 1e-4, True)
    metrics = evaluate("test")  # Only evaluate the held-out test set after training is complete.
    args.out.mkdir(parents=True, exist_ok=True)
    model.eval().cpu()
    torch.onnx.export(Exportable(model).eval(), (torch.zeros(1, 3, 224, 224),),
                      str(args.out / "model.onnx"), input_names=["image"], output_names=["probabilities"],
                      opset_version=18, dynamo=False, external_data=False)
    params = {**{k: str(v) if isinstance(v, Path) else v for k, v in vars(args).items()},
              "arch": f"mobilenet_v3_{args.arch}", "torch": torch.__version__, "device": str(device),
              "batch_size": 32, "optimizer": "AdamW", "weight_decay": 0.01, "lr_head": 1e-3, "lr_fine": 1e-4,
              "normalization_mean": MEAN, "normalization_std": STD,
              "augmentation": {"crop_scale": [0.6, 1.0], "horizontal_flip": 0.5, "rotation_degrees": 15, "color_jitter": 0.3},
              "class_slugs": classes, "images": {k: len(v) for k, v in splits.items()},
              "trained_at": datetime.now(timezone.utc).isoformat(), "opset": 18,
              "input": {"name": "image", "shape": [1, 3, 224, 224], "range": [0, 255]},
              "output": "probabilities"}
    for filename, value in (("labels.json", labels), ("metrics.json", metrics), ("params.json", params)):
        (args.out / filename).write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(metrics, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
