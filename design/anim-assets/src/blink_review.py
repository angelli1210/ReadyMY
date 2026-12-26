"""Work file: zoomed open|half|closed strips read back from the written PNG frames.
  python blink_review.py <zoom> <context_px> [names...]   -> _work/blink/review_<name>.png
  python blink_review.py small                              -> _work/blink/review_small.png (120 px rows, x3 zoom)
"""
import json
import sys
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
SRC = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
OUT = ROOT / "design" / "anim-assets" / "blink"
WORK = ROOT / "design" / "anim-assets" / "_work" / "blink"
WORK.mkdir(parents=True, exist_ok=True)
meta = json.loads((OUT / "blink.json").read_text(encoding="utf-8"))


def states(n):
    return [Image.open(SRC / f"{n}.webp").convert("RGBA"),
            Image.open(OUT / f"{n}_half.png").convert("RGBA"),
            Image.open(OUT / f"{n}_closed.png").convert("RGBA")]


if sys.argv[1] == "small":
    # head crops of the 120-px-tall render, enlarged 3x with LANCZOS-free nearest so I see real pixels
    rows = []
    for n in meta:
        x, y, w, h = meta[n]["box"]
        tiles = []
        for s in states(n):
            k = 120 / s.height
            bg = Image.new("RGBA", s.size, (235, 235, 235, 255))
            bg.alpha_composite(s)
            sm = bg.resize((round(s.width * k), 120), Image.LANCZOS).convert("RGB")
            cx, cy = (x + w / 2) * k, (y + h / 2) * k
            c = sm.crop((int(cx - 30), int(cy - 24), int(cx + 30), int(cy + 24)))
            tiles.append(c.resize((c.width * 4, c.height * 4), Image.NEAREST))
        row = Image.new("RGB", (sum(t.width for t in tiles) + 8 * 4, tiles[0].height + 8), (255, 255, 255))
        px = 8
        for t in tiles:
            row.paste(t, (px, 4))
            px += t.width + 8
        rows.append(row)
    sheet = Image.new("RGB", (rows[0].width * 2, rows[0].height * 4), (255, 255, 255))
    for i, r in enumerate(rows):
        sheet.paste(r, ((i % 2) * rows[0].width, (i // 2) * rows[0].height))
    sheet.save(WORK / "review_small.png")
    print(sheet.size)
else:
    zoom, ctx = int(sys.argv[1]), int(sys.argv[2])
    for n in (sys.argv[3:] or list(meta)):
        x, y, w, h = meta[n]["box"]
        tiles = []
        for s in states(n):
            c = s.crop((x - ctx, y - ctx, x + w + ctx, y + h + ctx)).convert("RGB")
            tiles.append(c.resize((c.width * zoom, c.height * zoom), Image.NEAREST))
        sheet = Image.new("RGB", (sum(t.width for t in tiles) + 8 * 4, tiles[0].height + 16), (255, 255, 255))
        px = 8
        for t in tiles:
            sheet.paste(t, (px, 8))
            px += t.width + 8
        sheet.save(WORK / f"review_{n}.png")
        print(n, sheet.size)
