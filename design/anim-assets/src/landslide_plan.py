"""Exploration only (fix round): find 4-frame loops for the three boulders in which every step
of the loop, including the seam f3 -> f0, changes a similar number of pixels.

Each boulder walks a closed 4-corner loop, one block per step, so it is never 'reset':
  square  = axis moves (up / right / down / left)
  diamond = diagonal moves (off the slope / down the slope / onto the slope / up the slope)
Loops are clockwise on screen (the way a rock rolling down a slope that falls to the right turns).
The home position (frame 0) may be any corner of the loop.

Run:  uv run --with pillow --with numpy python landslide_plan.py
"""
import itertools
import numpy as np
from landslide_parts import load_mask, components, bbox

B = 7
MIN_GAP = 5          # the source's own tightest gap between two parts (B3 to d4)

mask = load_mask()
comps = components(mask)
parts = {"slope": comps[0]}
for i, m in enumerate(sorted(comps[1:4], key=lambda m: bbox(m)[1]), 1):
    parts[f"B{i}"] = m
for i, m in enumerate(sorted(comps[4:], key=lambda m: bbox(m)[1])):
    parts[f"d{i}"] = m
SX0, SY0, SX1, SY1 = bbox(mask)


def shift(m, dx, dy):
    out = np.zeros_like(m)
    ys, xs = np.nonzero(m)
    ys, xs = ys + dy, xs + dx
    if ys.min() < SY0 or xs.min() < SX0 or ys.max() >= SY1 or xs.max() >= SX1:
        return None                                   # would leave the source's own bounding box
    out[ys, xs] = True
    return out


def grow(m, r):
    g = m.copy()
    for _ in range(r):
        n = g.copy()
        n[1:, :] |= g[:-1, :]; n[:-1, :] |= g[1:, :]
        g = n.copy()
        g[:, 1:] |= n[:, :-1]; g[:, :-1] |= n[:, 1:]
    return g


_cache = {}


def placed(name, off):
    key = (name, off)
    if key not in _cache:
        m = shift(parts[name], off[0] * B, off[1] * B)
        _cache[key] = (m, None if m is None else grow(m, MIN_GAP))
    return _cache[key]


def clash(a, b):
    """True when two placed parts are closer than MIN_GAP empty pixels."""
    return bool((a[1] & b[0]).any())


SQUARE = [(0, 0), (0, -1), (1, -1), (1, 0)]            # clockwise from the bottom-left corner
DIAMOND = [(0, 0), (1, -1), (2, 0), (1, 1)]            # clockwise from the left corner


def loops():
    out = {}
    for kind, base in (("square", SQUARE), ("diamond", DIAMOND)):
        for start in range(4):
            seq = base[start:] + base[:start]
            ox, oy = seq[0]
            out[f"{kind}{start}"] = [(x - ox, y - oy) for x, y in seq]
    # no room for a loop: go out and back along one line, still one block per step
    for dx, dy in [(0, -1), (1, -1), (1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1)]:
        out[f"bounce{dx:+d}{dy:+d}"] = [(0, 0), (dx, dy), (2 * dx, 2 * dy), (dx, dy)]     # home at one end
        if (dx, dy) > (0, 0) or (dx, dy) == (0, -1) or (dx, dy) == (1, -1):
            out[f"sway{dx:+d}{dy:+d}"] = [(0, 0), (dx, dy), (0, 0), (-dx, -dy)]           # home in the middle
            out[f"sway{-dx:+d}{-dy:+d}"] = [(0, 0), (-dx, -dy), (0, 0), (dx, dy)]
    return out


LOOPS = loops()
STILL = [n for n in parts if n[0] != "B"]


def feasible_alone(name, seq):
    for off in seq:
        p = placed(name, off)
        if p[0] is None:
            return False
        if any(clash(p, placed(o, (0, 0))) for o in STILL):
            return False
    return True


if __name__ == "__main__":
    ok = {}
    for b in ("B1", "B2", "B3"):
        ok[b] = [k for k, seq in LOOPS.items() if feasible_alone(b, seq)]
        print(b, "loops that clear the slope and the debris at home:", {k: LOOPS[k][1:] for k in ok[b]})
    print()
    rows = []
    for k1, k2, k3 in itertools.product(ok["B1"], ok["B2"], ok["B3"]):
        seqs = {"B1": LOOPS[k1], "B2": LOOPS[k2], "B3": LOOPS[k3]}
        good = True
        for f in range(4):
            ps = [placed(b, seqs[b][f]) for b in ("B1", "B2", "B3")]
            if clash(ps[0], ps[1]) or clash(ps[1], ps[2]) or clash(ps[0], ps[2]):
                good = False
                break
        if not good:
            continue
        frames = []
        for f in range(4):
            m = np.zeros_like(mask)
            for b in ("B1", "B2", "B3"):
                m |= placed(b, seqs[b][f])[0]
            frames.append(m)
        steps = [int((frames[f] != frames[(f + 1) % 4]).sum()) for f in range(4)]
        rows.append((max(steps) / min(steps), k1, k2, k3, steps))
    rows.sort()
    print(f"{len(rows)} boulder combinations keep a {MIN_GAP} px gap in every frame (ratio = biggest step / smallest step):")
    for r in rows:
        print(f"  ratio {r[0]:.2f}  B1 {r[1]:9s} B2 {r[2]:9s} B3 {r[3]:9s} steps {r[4]}")
