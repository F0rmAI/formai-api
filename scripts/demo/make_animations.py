"""Builds one usage-guide animation (MP4) and the demo photo sets per recognizable machine.

The animation is didactic: photos of the machine with a slow zoom, the machine name, each key step
and each common mistake as on-screen text. It is not a recording of the exercise being performed.

Usage (Pillow is required; the training venv has it):
    ml/.venv/bin/python scripts/demo/make_animations.py --dataset <dataset root with train/ and test/> \
        --out <assets dir> [--font <ttf>] [--machines scripts/demo/machines.json]

Output per machine slug, ready for scripts/demo/demo-setup.sh:
    <out>/<slug>/animation.mp4      18-30 s, 1280x720, H.264, yuv420p, faststart
    <out>/<slug>/animation.json     {"seconds": n}
    <out>/<slug>/reference/*.jpg    8 reference photos (train split)
    <out>/<slug>/test/*.jpg         3 held-out photos (test split) to simulate recognition

The photos come from public web searches (see the dataset README) and must never be committed.
Requires ffmpeg on the PATH and Pillow. Text is drawn with Pillow, so ffmpeg needs no drawtext/freetype.
"""

from __future__ import annotations

import argparse
import json
import shutil
import subprocess
import tempfile
import textwrap
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

WIDTH, HEIGHT, FPS = 1280, 720, 25
NAVY = "0x0B1B3F"
ACCENT, ERROR, WHITE = (245, 200, 75), (255, 138, 128), (255, 255, 255)
TITLE_SECONDS, STEP_SECONDS, MISTAKE_SECONDS = 3.0, 3.5, 3.0


def pick_photos(folder: Path, count: int, offset: int = 0) -> list[Path]:
    """Returns `count` photos spread evenly over the sorted folder, so the set is varied and stable."""
    photos = sorted(folder.glob("*.jpg"))
    if len(photos) < count:
        raise SystemExit(f"{folder} has {len(photos)} photos; {count} are needed")
    step = len(photos) / count
    return [photos[(int(index * step) + offset) % len(photos)] for index in range(count)]


def text_overlay(directory: Path, name: str, label: str, label_color: tuple[int, int, int], body: str,
                 font: Path, body_size: int, wrap: int) -> Path:
    """Draws the label and the wrapped body on a transparent frame, to the right of the photo card."""
    image = Image.new("RGBA", (WIDTH, HEIGHT), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.text((680, 160), label, font=ImageFont.truetype(str(font), 30), fill=label_color)
    draw.multiline_text((680, 220), "\n".join(textwrap.wrap(body, width=wrap)),
                        font=ImageFont.truetype(str(font), body_size), fill=WHITE, spacing=14)
    path = directory / name
    image.save(path)
    return path


def segment(photo: Path, seconds: float, overlay: Path, out: Path) -> None:
    """Renders one scene: blurred photo background, zooming photo card and the text overlay."""
    frames = int(seconds * FPS)
    graph = (
        f"[0:v]scale={WIDTH}:{HEIGHT}:force_original_aspect_ratio=increase,crop={WIDTH}:{HEIGHT},"
        f"boxblur=20:2,drawbox=x=0:y=0:w=iw:h=ih:color={NAVY}@0.72:t=fill[bg];"
        f"[1:v]scale=1200:1200:force_original_aspect_ratio=increase,crop=1200:1200,"
        f"zoompan=z='min(zoom+0.0009,1.15)':x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)'"
        f":d={frames}:s=560x560:fps={FPS}[card];"
        f"[bg][card]overlay=x=60:y=80:shortest=1[scene];"
        f"[scene][2:v]overlay=0:0,"
        f"fade=t=in:st=0:d=0.4,fade=t=out:st={seconds - 0.4}:d=0.4,scale=out_range=tv,format=yuv420p[v]"
    )
    subprocess.run(
        ["ffmpeg", "-loglevel", "error", "-y",
         "-loop", "1", "-t", str(seconds), "-i", str(photo),
         "-loop", "1", "-t", str(seconds), "-i", str(photo),
         "-loop", "1", "-t", str(seconds), "-i", str(overlay),
         "-filter_complex", graph, "-map", "[v]", "-r", str(FPS), "-t", str(seconds),
         "-c:v", "libx264", "-preset", "medium", "-crf", "23", "-pix_fmt", "yuv420p", str(out)],
        check=True,
    )


def build_animation(machine: dict, photos: list[Path], font: Path, out: Path) -> int:
    """Concatenates the title, step and mistake scenes into one MP4 and returns its length in seconds."""
    with tempfile.TemporaryDirectory() as tmp:
        work = Path(tmp)
        scenes: list[Path] = []
        steps = machine["keySteps"]
        title = text_overlay(work, "title.png", "Guía de uso FormAI", ACCENT, machine["name"], font, 56, 18)
        scenes.append(work / "00.mp4")
        segment(photos[0], TITLE_SECONDS, title, scenes[-1])
        for index, step in enumerate(steps, start=1):
            label = f"Paso {index} de {len(steps)}" + (" · con supervisión" if step["requiresSupervision"] else "")
            overlay = text_overlay(work, f"step{index}.png", label, ACCENT, step["text"], font, 40, 26)
            scenes.append(work / f"1{index}.mp4")
            segment(photos[index % len(photos)], STEP_SECONDS, overlay, scenes[-1])
        for index, mistake in enumerate(machine["commonMistakes"], start=1):
            overlay = text_overlay(work, f"mistake{index}.png", "Error común: evítalo", ERROR, mistake, font, 40, 26)
            scenes.append(work / f"2{index}.mp4")
            segment(photos[(index + 1) % len(photos)], MISTAKE_SECONDS, overlay, scenes[-1])
        playlist = work / "scenes.txt"
        playlist.write_text("".join(f"file '{scene}'\n" for scene in scenes), encoding="utf-8")
        subprocess.run(
            ["ffmpeg", "-loglevel", "error", "-y", "-f", "concat", "-safe", "0", "-i", str(playlist),
             "-c", "copy", "-movflags", "+faststart", str(out)],
            check=True,
        )
    total = TITLE_SECONDS + STEP_SECONDS * len(machine["keySteps"]) + MISTAKE_SECONDS * len(machine["commonMistakes"])
    return int(round(total))


def main() -> None:
    root = Path(__file__).resolve().parent
    parser = argparse.ArgumentParser(description=(__doc__ or '').splitlines()[0])
    parser.add_argument("--dataset", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--machines", type=Path, default=root / "machines.json")
    parser.add_argument("--font", type=Path,
                        default=root.parents[2] / "formai-mobile-app/assets/fonts/PlusJakartaSans-Bold.ttf")
    args = parser.parse_args()
    if not shutil.which("ffmpeg"):
        raise SystemExit("ffmpeg is required")
    machines = json.loads(args.machines.read_text(encoding="utf-8"))
    for machine in machines:
        slug = machine["slug"]
        target = args.out / slug
        for sub in ("reference", "test"):
            shutil.rmtree(target / sub, ignore_errors=True)
            (target / sub).mkdir(parents=True)
        references = pick_photos(args.dataset / "train" / slug, 8)
        for index, photo in enumerate(references, start=1):
            shutil.copyfile(photo, target / "reference" / f"{index:02d}.jpg")
        for index, photo in enumerate(pick_photos(args.dataset / "test" / slug, 3), start=1):
            shutil.copyfile(photo, target / "test" / f"{index:02d}.jpg")
        seconds = build_animation(machine, pick_photos(args.dataset / "train" / slug, 4, offset=3), args.font,
                                  target / "animation.mp4")
        (target / "animation.json").write_text(json.dumps({"seconds": seconds}), encoding="utf-8")
        print(f"{slug}: {seconds} s, {(target / 'animation.mp4').stat().st_size / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
