"""Dump per-column vertical ink runs (grouped) for the lower half of flood.png (debug only)."""
import sys
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
src = sys.argv[1] if len(sys.argv) > 1 else str(ROOT / "icons" / "flood.png")
y0 = int(sys.argv[2]) if len(sys.argv) > 2 else 116
m = np.array(Image.open(src).convert("RGBA"))[..., 3] > 0


def runs(col, off):
    out, start = [], None
    for i, v in enumerate(col):
        if v and start is None:
            start = i
        if not v and start is not None:
            out.append((start + off, i + off))  # [start, end)
            start = None
    if start is not None:
        out.append((start + off, len(col) + off))
    return tuple(out)


prev, xs = None, 0
for x in range(257):
    r = runs(m[y0:, x], y0) if x < 256 else None
    if r != prev:
        if prev is not None:
            print("x %3d..%3d w%2d  %s" % (xs, x, x - xs, " ".join("%d-%d" % p for p in prev)))
        prev, xs = r, x
