"""Self-checks for the earthquake animation. Reads the PNG / JSON files written by
earthquake_frames.py (not its in-memory arrays) and prints the numbers. Exits non-zero
if a hard rule is broken."""
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

from earthquake_frames import OUT, X_EXTRA, Y_EXTRA
from earthquake_measure import SRC, lattice

INK = (11, 42, 107, 255)
CLEAR = (0, 0, 0, 0)
ok = True


def need(cond, msg):
    global ok
    print(("PASS  " if cond else "FAIL  ") + msg)
    ok = ok and bool(cond)


meta = json.load(open(os.path.join(OUT, "earthquake.json"), encoding="utf-8"))
n = meta["frames"]
src = np.array(Image.open(SRC).convert("RGBA"))
frames = []
for k in range(n):
    im = Image.open(os.path.join(OUT, f"earthquake_f{k}.png"))
    need(im.mode == "RGBA" and im.size == (256, 256), f"f{k} is 256x256 RGBA ({im.mode} {im.size})")
    frames.append(np.array(im))

need(sorted(meta) == ["block", "frames", "ms"] and len(meta["ms"]) == n,
     f"json: frames={n} ms={meta['ms']} (loop {sum(meta['ms'])} ms)")
need(np.array_equal(frames[0], src), "frame 0 pixel-identical to source (all 4 channels)")

cols = set()
for f in frames:
    cols |= {tuple(int(v) for v in c) for c in np.unique(f.reshape(-1, 4), axis=0)}
need(cols == {INK, CLEAR}, f"colours used across all frames: {sorted(cols)}")

xs, ys, _ = lattice()
lx, ly = set(xs) | set(X_EXTRA), set(ys) | set(Y_EXTRA)
sm = lambda a: np.array(Image.fromarray(a).resize((48, 48), Image.NEAREST))[:, :, 3] > 0
box = lambda a: np.array(Image.fromarray(a).resize((48, 48), Image.BOX))[:, :, 3].astype(int)
src_margin = None
for k, f in enumerate(frames):
    ink = f[:, :, 3] > 0
    yy, xx = np.nonzero(ink)
    bbox = (int(xx.min()), int(yy.min()), int(xx.max()) + 1, int(yy.max()) + 1)
    margin = (bbox[0], bbox[1], 256 - bbox[2], 256 - bbox[3])
    if k == 0:
        src_margin = margin
    changed = int((ink != (frames[0][:, :, 3] > 0)).sum())
    cx = {x for x in range(1, 256) if (ink[:, x] != ink[:, x - 1]).any()}
    cy = {y for y in range(1, 256) if (ink[y, :] != ink[y - 1, :]).any()}
    d48 = int((sm(f) != sm(frames[0])).sum())
    d48box = int((np.abs(box(f) - box(frames[0])) > 64).sum())
    print(f"f{k}: bbox(x0,y0,x1,y1)={bbox} margins(L,T,R,B)={margin} ink={int(ink.sum())} "
          f"changed_vs_f0={changed} | at 48px: {d48} of {int(sm(frames[0]).sum())} ink px differ "
          f"(nearest), {d48box} px differ by >25% coverage (box)")
    need(min(margin) >= min(src_margin), f"f{k} smallest margin {min(margin)} >= source's smallest {min(src_margin)}")
    need(margin[0] == src_margin[0] and margin[2] == src_margin[2], f"f{k} left/right margin unchanged")
    need(cx <= lx and cy <= ly, f"f{k} every edge on the lattice (off-lattice x {sorted(cx - lx)} y {sorted(cy - ly)})")
    # one connected trace: flood-fill from one ink pixel, nothing may be left over
    one = Image.fromarray(ink.astype(np.uint8) * 255).copy()  # copy: fromarray images are read-only
    ImageDraw.floodfill(one, (int(xx[0]), int(yy[0])), 0)
    need(not np.array(one).any(), f"f{k} ink is one connected piece")
    cols_ = np.nonzero(ink.sum(axis=0) > 15)[0]  # columns taller than the 15 px stub
    print(f"    wave spans x {int(cols_.min())}..{int(cols_.max()) + 1}, "
          f"mean ink x {float(np.nonzero(ink[:, cols_.min():cols_.max() + 1])[1].mean() + cols_.min()):.1f}")
    if k:
        need(changed > 0 and d48 > 0, f"f{k} differs from frame 0, also at 48 px")
print("top/bottom margin per frame vs source "
      f"{src_margin[1]}/{src_margin[3]}: " + ", ".join(
          f"f{k} {int(np.nonzero(f[:, :, 3])[0].min())}/{255 - int(np.nonzero(f[:, :, 3])[0].max())}"
          for k, f in enumerate(frames)))

strip = np.array(Image.open(os.path.join(OUT, "earthquake_strip.png")).convert("RGBA"))
need(strip.shape == (256, 256 * n, 4) and all(
    np.array_equal(strip[:, 256 * k:256 * (k + 1)], f) for k, f in enumerate(frames)),
    f"strip is {strip.shape[1]}x{strip.shape[0]} and equals the frames side by side")
print("ALL PASS" if ok else "SOME CHECKS FAILED")
sys.exit(0 if ok else 1)
