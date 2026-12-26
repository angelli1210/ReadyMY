"""Measure the block lattice of design/icons/flood.png and dump it as ASCII."""
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "icons" / "flood.png"

im = Image.open(SRC)
print(im.mode, im.size)
a = np.array(im.convert("RGBA"))
cols = {tuple(c) for c in a.reshape(-1, 4)}
print("colours:", cols)
m = a[..., 3] > 0  # ink mask

ys, xs = np.nonzero(m)
print("bbox x %d..%d  y %d..%d" % (xs.min(), xs.max(), ys.min(), ys.max()))

# lattice lines: x where column x differs from column x-1 (anywhere), same for y
xcuts = [x for x in range(1, 256) if (m[:, x] != m[:, x - 1]).any()]
ycuts = [y for y in range(1, 256) if (m[y, :] != m[y - 1, :]).any()]
print("xcuts", xcuts)
print("xdiff", np.diff(xcuts).tolist())
print("ycuts", ycuts)
print("ydiff", np.diff(ycuts).tolist())

# cell grid: edges = [first cut .. last cut]
xe, ye = xcuts, ycuts
print("cells %d x %d" % (len(xe) - 1, len(ye) - 1))
for j in range(len(ye) - 1):
    row = ""
    for i in range(len(xe) - 1):
        cell = m[ye[j]:ye[j + 1], xe[i]:xe[i + 1]]
        assert cell.all() or not cell.any(), (i, j)
        row += "#" if cell.all() else "."
    print("%2d y%3d h%2d %s" % (j, ye[j], ye[j + 1] - ye[j], row))
print("col idx   " + "".join(str(i % 10) for i in range(len(xe) - 1)))
