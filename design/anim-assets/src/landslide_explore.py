"""Exploration only: for each movable part and each candidate block shift, the smallest
Chebyshev gap to every other part left at home. Tells which whole-block moves have room."""
import numpy as np
from landslide_parts import load_mask, components, bbox

NAMES = ["slope", "B1", "B3", "B2", "d0", "d4", "d1", "d2", "d3"]
mask = load_mask()
parts = dict(zip(NAMES, components(mask)))


def shift(m, dx, dy):
    out = np.zeros_like(m)
    h, w = m.shape
    ys, xs = np.nonzero(m)
    ys2, xs2 = ys + dy, xs + dx
    ok = (ys2 >= 0) & (ys2 < h) & (xs2 >= 0) & (xs2 < w)
    assert ok.all(), "shifted off canvas"
    out[ys2, xs2] = True
    return out


def gap(a, b, limit=40):
    """Smallest Chebyshev distance between two masks (0 = overlap), capped at limit."""
    if (a & b).any():
        return 0
    grown = a.copy()
    for d in range(1, limit + 1):
        g = grown.copy()
        g[1:, :] |= grown[:-1, :]; g[:-1, :] |= grown[1:, :]
        grown = g.copy()
        grown[:, 1:] |= g[:, :-1]; grown[:, :-1] |= g[:, 1:]
        if (grown & b).any():
            return d - 1  # number of empty pixels between them
    return limit


if __name__ == "__main__":
    print("source gaps (empty px between parts), only those < 25:")
    for i, a in enumerate(NAMES):
        for b in NAMES[i + 1:]:
            g = gap(parts[a], parts[b], 25)
            if g < 25:
                print(f"  {a:>5}-{b:<5} {g}")
    B = 7
    cands = [(1, 1), (-1, -1), (2, 2), (-2, -2), (1, -1), (0, -1), (1, 0), (2, 0), (0, 1), (-1, 0), (0, -2)]
    for name in ["B1", "B2", "B3", "d0", "d1", "d2", "d3", "d4"]:
        print(name, bbox(parts[name]))
        for bx, by in cands:
            try:
                s = shift(parts[name], bx * B, by * B)
            except AssertionError:
                print(f"   ({bx:+d},{by:+d}) off canvas"); continue
            gs = {o: gap(s, parts[o], 12) for o in NAMES if o != name}
            near = {o: g for o, g in gs.items() if g < 12}
            x0, y0, x1, y1 = bbox(s)
            print(f"   ({bx:+d},{by:+d}) bbox {x0},{y0},{x1},{y1}  near: {near}")
