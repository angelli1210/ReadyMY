"""Measure the block lattice of design/icons/haze.png and dump it as a text grid."""
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]  # .../design
SRC = ROOT / "icons" / "haze.png"

im = Image.open(SRC).convert("RGBA")
a = np.array(im)
print("size", im.size, "colours", sorted({tuple(c) for c in a.reshape(-1, 4)}))
m = a[..., 3] > 0
ys, xs = np.where(m)
print("bbox x", xs.min(), xs.max(), "y", ys.min(), ys.max())

# x positions where any row changes between column x-1 and x
xc = [x for x in range(1, 256) if (m[:, x] != m[:, x - 1]).any()]
yc = [y for y in range(1, 256) if (m[y, :] != m[y - 1, :]).any()]
print("x cuts", xc)
print("x gaps", np.diff(xc).tolist())
print("y cuts", yc)
print("y gaps", np.diff(yc).tolist())

# cell grid using cuts (plus image edges)
xe = [0] + xc + [256]
ye = [0] + yc + [256]
print("cols", len(xe) - 1, "rows", len(ye) - 1)
for j in range(len(ye) - 1):
    row = ""
    for i in range(len(xe) - 1):
        cell = m[ye[j]:ye[j + 1], xe[i]:xe[i + 1]]
        assert cell.all() or not cell.any()
        row += "#" if cell.all() else "."
    print(f"{ye[j]:3d}-{ye[j+1]-1:3d} {row}")
