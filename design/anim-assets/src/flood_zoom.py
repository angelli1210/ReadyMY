"""Zoomed views of the source icon for judging the lattice (debug only)."""
import sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "icons" / "flood.png"
OUT = Path(__file__).resolve().parent / "_debug_flood"
OUT.mkdir(parents=True, exist_ok=True)

src = sys.argv[1] if len(sys.argv) > 1 else str(SRC)
name = sys.argv[2] if len(sys.argv) > 2 else "src"
a = np.array(Image.open(src).convert("RGBA"))
m = a[..., 3] > 0


def zoom(x0, y0, x1, y1, k, fn):
    sub = m[y0:y1, x0:x1]
    h, w = sub.shape
    img = Image.new("RGB", (w * k + 40, h * k + 20), (245, 241, 230))
    d = ImageDraw.Draw(img)
    for y in range(h):
        for x in range(w):
            if sub[y, x]:
                d.rectangle([40 + x * k, 20 + y * k, 40 + x * k + k - 1, 20 + y * k + k - 1], fill=(11, 42, 107))
    # ruler every 10 px
    for x in range(x0, x1):
        if x % 10 == 0:
            d.line([40 + (x - x0) * k, 0, 40 + (x - x0) * k, h * k + 20], fill=(220, 120, 120))
            d.text((42 + (x - x0) * k, 2), str(x), fill=(160, 0, 0))
    for y in range(y0, y1):
        if y % 10 == 0:
            d.line([0, 20 + (y - y0) * k, w * k + 40, 20 + (y - y0) * k], fill=(220, 120, 120))
            d.text((2, 22 + (y - y0) * k), str(y), fill=(160, 0, 0))
    img.save(OUT / fn)
    print(OUT / fn, img.size)


zoom(0, 136, 256, 236, 7, name + "_waves.png")
zoom(0, 20, 256, 140, 6, name + "_house.png")
