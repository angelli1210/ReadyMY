"""Measure the block lattice of design/icons/landslide.png and dump it as a cell grid."""
import sys
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
SRC = ROOT / "design" / "icons" / "landslide.png"


def lattice(mask):
    """Return x and y cut positions: every column/row index where the picture changes."""
    h, w = mask.shape
    xs = [0] + [x for x in range(1, w) if (mask[:, x] != mask[:, x - 1]).any()] + [w]
    ys = [0] + [y for y in range(1, h) if (mask[y, :] != mask[y - 1, :]).any()] + [h]
    return xs, ys


def cells(mask, xs, ys):
    g = np.zeros((len(ys) - 1, len(xs) - 1), dtype=np.uint8)
    for j in range(len(ys) - 1):
        for i in range(len(xs) - 1):
            blk = mask[ys[j]:ys[j + 1], xs[i]:xs[i + 1]]
            assert blk.min() == blk.max(), ("cell not uniform", i, j)
            g[j, i] = blk[0, 0]
    return g


if __name__ == "__main__":
    im = Image.open(SRC).convert("RGBA")
    a = np.array(im)
    print("size", im.size, "colours", sorted({tuple(c) for c in a.reshape(-1, 4)}))
    mask = a[:, :, 3] > 0
    xs, ys = lattice(mask)
    print("xs", xs)
    print("dx", [xs[i + 1] - xs[i] for i in range(len(xs) - 1)])
    print("ys", ys)
    print("dy", [ys[i + 1] - ys[i] for i in range(len(ys) - 1)])
    g = cells(mask, xs, ys)
    print("grid", g.shape)
    print("     " + "".join(f"{i % 100:>2d}"[-1] if i % 10 else str(i // 10 % 10) for i in range(g.shape[1])))
    for j, row in enumerate(g):
        print(f"{j:>3d}  " + "".join("#" if v else "." for v in row) + f"  y={ys[j]}..{ys[j+1]}")
    yy, xx = np.nonzero(mask)
    print("bbox", xx.min(), yy.min(), xx.max(), yy.max())


def pitch(mask, axis):
    """Best-fit regular pitch: weight each cut position by how many pixels of edge sit on it,
    then pick the period whose Fourier magnitude is largest. Returns (pitch, offset, share of
    edge length lying within 1 px of that regular lattice)."""
    m = mask if axis == 0 else mask.T
    n = m.shape[1]
    wgt = np.array([0] + [(m[:, x] != m[:, x - 1]).sum() for x in range(1, n)], dtype=float)
    pos = np.arange(n)
    best = None
    for p in np.arange(5.0, 14.01, 0.05):
        z = (wgt * np.exp(-2j * np.pi * pos / p)).sum()
        if best is None or abs(z) > best[0]:
            best = (abs(z), p, (-np.angle(z) / (2 * np.pi) * p) % p)
    _, p, off = best
    d = np.abs(((pos - off + p / 2) % p) - p / 2)
    return round(float(p), 2), round(float(off), 2), round(float(wgt[d <= 1.0].sum() / wgt.sum()), 3)


if __name__ == "__main__":
    print("pitch x (pitch, offset, edge share within 1px):", pitch(mask, 0))
    print("pitch y (pitch, offset, edge share within 1px):", pitch(mask, 1))


def major_cuts(mask, axis, min_edge=6, merge=2):
    """Cut lines that carry at least min_edge px of edge, with lines <= merge px apart merged
    (the upscale left 1-2 px of jitter). Returns merged positions and the spacings between them."""
    m = mask if axis == 0 else mask.T
    n = m.shape[1]
    wgt = [0] + [int((m[:, x] != m[:, x - 1]).sum()) for x in range(1, n)]
    groups = []
    for x in range(n):
        if wgt[x] >= min_edge:
            if groups and x - groups[-1][-1] <= merge:
                groups[-1].append(x)
            else:
                groups.append([x])
    pos = [round(sum(p * wgt[p] for p in g) / sum(wgt[p] for p in g)) for g in groups]
    return pos, [b - a for a, b in zip(pos, pos[1:])]


if __name__ == "__main__":
    from collections import Counter
    for axis, nm in ((0, "x"), (1, "y")):
        pos, gaps = major_cuts(mask, axis)
        print(f"major {nm} lines:", pos)
        print(f"  spacing histogram {nm}:", sorted(Counter(gaps).items()), "median", sorted(gaps)[len(gaps) // 2])
        for off in range(7):
            hit = sum(1 for p in pos if min((p - off) % 7, 7 - (p - off) % 7) <= 1)
            print(f"    lines within 1 px of {off} + 7k: {hit}/{len(pos)}")
