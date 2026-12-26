"""Measure the block lattice of design/icons/earthquake.png and dump it as a cell grid."""
import os
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.normpath(os.path.join(HERE, "..", "..", "icons", "earthquake.png"))


def lattice(src=SRC):
    """Return (xs, ys, grid): cut positions on each axis and the bool cell grid."""
    a = np.array(Image.open(src).convert("RGBA"))
    ink = a[:, :, 3] > 0
    # a cut is any x where column x differs from column x-1 (same for rows)
    xs = [0] + [x for x in range(1, 256) if (ink[:, x] != ink[:, x - 1]).any()] + [256]
    ys = [0] + [y for y in range(1, 256) if (ink[y, :] != ink[y - 1, :]).any()] + [256]
    grid = np.zeros((len(ys) - 1, len(xs) - 1), bool)
    for j in range(len(ys) - 1):
        for i in range(len(xs) - 1):
            cell = ink[ys[j]:ys[j + 1], xs[i]:xs[i + 1]]
            assert cell.all() or not cell.any(), (i, j)  # every cell is uniform
            grid[j, i] = cell[0, 0]
    return xs, ys, grid


if __name__ == "__main__":
    a = np.array(Image.open(SRC).convert("RGBA"))
    cols = sorted({tuple(int(v) for v in c) for c in a.reshape(-1, 4)})
    print("size", a.shape, "colours", cols)
    xs, ys, grid = lattice()
    print("x cuts", xs)
    print("x widths", [b - a_ for a_, b in zip(xs, xs[1:])])
    print("y cuts", ys)
    print("y heights", [b - a_ for a_, b in zip(ys, ys[1:])])
    print("     " + "".join(f"{i % 100:>3}" for i in range(grid.shape[1])))
    for j, row in enumerate(grid):
        print(f"{j:>2} {ys[j]:>3} " + "".join(" ##" if c else "  ." for c in row))
    yy, xx = np.nonzero(a[:, :, 3] > 0)
    print("bbox", xx.min(), yy.min(), xx.max() + 1, yy.max() + 1,
          "margins L/T/R/B", xx.min(), yy.min(), 255 - xx.max(), 255 - yy.max())
