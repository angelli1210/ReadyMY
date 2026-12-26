"""Print the ink runs of every distinct row band of haze.png and save zoomed views."""
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]  # .../design
SRC = ROOT / "icons" / "haze.png"
OUT = ROOT / "anim-assets" / "work"
OUT.mkdir(parents=True, exist_ok=True)

im = Image.open(SRC).convert("RGBA")
m = np.array(im)[..., 3] > 0


def runs(row):
    out, x = [], 0
    while x < 256:
        if row[x]:
            s = x
            while x < 256 and row[x]:
                x += 1
            out.append((s, x - 1))
        else:
            x += 1
    return out


prev = None
start = 0
for y in range(257):
    r = runs(m[y]) if y < 256 else None
    if r != prev:
        if prev:
            print(f"y {start:3d}-{y-1:3d} h={y-start:2d}  {prev}")
        prev, start = r, y

# zoomed view x4 with a 6-px reference grid anchored at (9, 23)
Z = 4
big = Image.new("RGB", (256 * Z, 256 * Z), (245, 241, 230))
big.paste(im.resize((256 * Z, 256 * Z), Image.NEAREST), (0, 0), im.resize((256 * Z, 256 * Z), Image.NEAREST))
d = ImageDraw.Draw(big)
for k in range(-4, 44):
    x = (9 + 6 * k) * Z
    y = (23 + 6 * k) * Z
    d.line([(x, 0), (x, 256 * Z)], fill=(230, 80, 80), width=1)
    d.line([(0, y), (256 * Z, y)], fill=(230, 80, 80), width=1)
big.save(OUT / "haze_zoom_grid.png")
big.crop((0, 160 * Z, 256 * Z, 245 * Z)).save(OUT / "haze_zoom_lower.png")
big.crop((0, 15 * Z, 256 * Z, 175 * Z)).save(OUT / "haze_zoom_upper.png")
