"""Latih dan klasifikasi Foto Agunan. PyTorch CPU. Dipanggil proses Java."""

import json
import random
import sys
from pathlib import Path

import torch
import torch.nn as nn
from PIL import Image

MIN_CONFIDENCE = 0.55
IMAGE_SIZE = 64
EPOCHS = 6


class Net(nn.Module):
    def __init__(self, classes: int):
        super().__init__()
        self.features = nn.Sequential(
            nn.Conv2d(3, 16, 3, padding=1),
            nn.ReLU(),
            nn.MaxPool2d(2),
            nn.Conv2d(16, 32, 3, padding=1),
            nn.ReLU(),
            nn.MaxPool2d(2),
            nn.Conv2d(32, 64, 3, padding=1),
            nn.ReLU(),
            nn.AdaptiveAvgPool2d(1),
        )
        self.fc = nn.Linear(64, classes)

    def forward(self, batch):
        out = self.features(batch)
        return self.fc(out.view(out.size(0), -1))


def load_tensor(path: str):
    image = Image.open(path).convert("RGB").resize((IMAGE_SIZE, IMAGE_SIZE))
    pixels = list(image.getdata())
    channels = [[], [], []]
    for pixel in pixels:
        channels[0].append(pixel[0] / 255.0)
        channels[1].append(pixel[1] / 255.0)
        channels[2].append(pixel[2] / 255.0)
    data = channels[0] + channels[1] + channels[2]
    return torch.tensor(data, dtype=torch.float32).view(3, IMAGE_SIZE, IMAGE_SIZE)


def split_80_20(items):
    random.shuffle(items)
    test_count = max(1, round(len(items) * 0.2))
    if test_count >= len(items):
        test_count = 1
    return items[test_count:], items[:test_count]


def train(job_path: str, model_path: str):
    job = json.loads(Path(job_path).read_text(encoding="utf-8"))
    grouped = {}
    for item in job["images"]:
        grouped.setdefault(item["label"], []).append(item["path"])
    labels = sorted(grouped)
    if len(labels) < 2:
        fail("Minimal 2 folder untuk Train.")
    train_set = []
    test_set = []
    for label in labels:
        paths = grouped[label]
        if len(paths) < 5:
            fail(f"Folder {label} punya kurang dari 5 gambar latih.")
        train_paths, test_paths = split_80_20(paths)
        index = labels.index(label)
        train_set.extend((path, index) for path in train_paths)
        test_set.extend((path, index) for path in test_paths)
    model = Net(len(labels))
    optimizer = torch.optim.Adam(model.parameters(), lr=0.001)
    loss_fn = nn.CrossEntropyLoss()
    model.train()
    for _ in range(EPOCHS):
        random.shuffle(train_set)
        for path, index in train_set:
            tensor = load_tensor(path).unsqueeze(0)
            target = torch.tensor([index])
            optimizer.zero_grad()
            loss = loss_fn(model(tensor), target)
            loss.backward()
            optimizer.step()
    correct = 0
    model.eval()
    with torch.no_grad():
        for path, index in test_set:
            pred = int(torch.argmax(model(load_tensor(path).unsqueeze(0)), dim=1))
            if pred == index:
                correct += 1
    Path(model_path).parent.mkdir(parents=True, exist_ok=True)
    torch.save({"labels": labels, "state": model.state_dict()}, model_path)
    emit(
        {
            "ok": True,
            "classes": labels,
            "trainCount": len(train_set),
            "testCount": len(test_set),
            "testAccuracy": correct / len(test_set),
        }
    )


def predict(job_path: str, model_path: str):
    blob = torch.load(model_path, map_location="cpu", weights_only=False)
    labels = blob["labels"]
    model = Net(len(labels))
    model.load_state_dict(blob["state"])
    model.eval()
    job = json.loads(Path(job_path).read_text(encoding="utf-8"))
    predictions = []
    with torch.no_grad():
        for item in job["images"]:
            logits = model(load_tensor(item["path"]).unsqueeze(0))
            probs = torch.softmax(logits, dim=1)[0]
            score, index = torch.max(probs, dim=0)
            confidence = float(score)
            label = labels[int(index)] if confidence >= MIN_CONFIDENCE else None
            predictions.append(
                {"id": item["id"], "label": label, "confidence": confidence}
            )
    emit({"ok": True, "predictions": predictions})


def emit(payload):
    sys.stdout.write(json.dumps(payload))
    sys.exit(0)


def fail(message):
    sys.stdout.write(json.dumps({"ok": False, "message": message}))
    sys.exit(1)


def main():
    if len(sys.argv) < 2:
        fail("Perintah skrip tidak lengkap.")
    command = sys.argv[1]
    if command == "train" and len(sys.argv) == 4:
        train(sys.argv[2], sys.argv[3])
    elif command == "predict" and len(sys.argv) == 4:
        predict(sys.argv[2], sys.argv[3])
    else:
        fail("Perintah skrip tidak dikenal.")


if __name__ == "__main__":
    try:
        main()
    except Exception as ex:  # noqa: BLE001 — batas proses untuk Java
        fail(str(ex))
