"""Measure the block lattice of design/icons/fire.png and dump it as a cell grid."""
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
SRC = ROOT / "design" / "icons" / "fire.png"

im = Image.open(SRC).convert("RGBA")
a = np.array(im)
print("size", im.size, "colours", {tuple(c) for c in a.reshape(-1, 4)})
ink = a[..., 3] > 0
ys, xs = np.where(ink)
print("bbox x", xs.min(), xs.max(), "y", ys.min(), ys.max())

# positions where a column differs from the previous column / a row from the previous row
xcuts = [x for x in range(1, 256) if (ink[:, x] != ink[:, x - 1]).any()]
ycuts = [y for y in range(1, 256) if (ink[y, :] != ink[y - 1, :]).any()]
print("xcuts", xcuts)
print("xgaps", np.diff(xcuts).tolist())
print("ycuts", ycuts)
print("ygaps", np.diff(ycuts).tolist())

# cell grid: each cell between consecutive cuts must be uniform
xe = [xs.min()] + [c for c in xcuts if xs.min() < c <= xs.max()] + [xs.max() + 1]
ye = [ys.min()] + [c for c in ycuts if ys.min() < c <= ys.max()] + [ys.max() + 1]
xe = sorted(set(xe)); ye = sorted(set(ye))
print("cols", len(xe) - 1, "rows", len(ye) - 1)
for r in range(len(ye) - 1):
    row = ""
    for c in range(len(xe) - 1):
        cell = ink[ye[r]:ye[r + 1], xe[c]:xe[c + 1]]
        assert cell.all() or not cell.any(), (r, c)
        row += "#" if cell.all() else "."
    print(f"{r:2d} y{ye[r]:3d}-{ye[r+1]-1:3d} {row}")
print("xe", xe)
print("ye", ye)
