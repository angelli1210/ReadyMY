"""Work file: contrast-stretched view of the refilled area, to hunt for halos / rectangles / rings.
Greys 30..100 are stretched to 0..255. One row per sprite: open | half | closed, zoom 3.
Also prints, per sprite, mean luminance of the fill's outer 2-px rim vs the 2-px band just outside it.
"""
import json
import numpy as np
from PIL import Image
import blink_make as bm
from blink_util import dilate

bm.WORK.mkdir(parents=True, exist_ok=True)
meta = json.loads((bm.OUT / "blink.json").read_text(encoding="utf-8"))
rows = []
for n in meta:
    x, y, w, h = meta[n]["box"]
    c = bm.analyse(n)
    Mn, core = c["M"], (c["L"] < 20)
    Lf = bm.lum(c["fill"])                      # the fill itself (no lid edge, no line)
    rim_in = Mn & dilate(~Mn, 2)
    rim_out = dilate(Mn, 2) & ~Mn & ~dilate(core, 2)
    far_out = dilate(Mn, 5) & ~dilate(Mn, 2) & ~dilate(core, 2) & (c["S"][..., 3] > 250)
    print(f"{n}: fill interior {Lf[Mn & ~rim_in].mean():.1f} | fill rim 2px {Lf[rim_in].mean():.1f} | "
          f"head 0-2px outside {c['L'][rim_out].mean():.1f} | head 3-5px outside {c['L'][far_out].mean():.1f}")
    tiles = []
    ctx = 24
    for f in (np.asarray(bm.load(n)), np.asarray(Image.open(bm.OUT / f"{n}_half.png").convert("RGBA")),
              np.asarray(Image.open(bm.OUT / f"{n}_closed.png").convert("RGBA"))):
        crop = f[y - ctx:y + h + ctx, x - ctx:x + w + ctx, :3].astype(float)
        st = np.clip((crop - 30) / 70 * 255, 0, 255).astype(np.uint8)
        t = Image.fromarray(st)
        tiles.append(t.resize((t.width * 3, t.height * 3), Image.NEAREST))
    row = Image.new("RGB", (sum(t.width for t in tiles) + 8 * 4, tiles[0].height + 8), (255, 255, 255))
    px = 8
    for t in tiles:
        row.paste(t, (px, 4))
        px += t.width + 8
    rows.append(row)
W = max(r.width for r in rows)
for i in range(0, len(rows), 4):
    part = rows[i:i + 4]
    sheet = Image.new("RGB", (W, sum(r.height for r in part)), (255, 255, 255))
    yy = 0
    for r in part:
        sheet.paste(r, (0, yy))
        yy += r.height
    sheet.save(bm.WORK / f"seam_{i // 4}.png")
    print(sheet.size)
