"""ReadyMY disaster icon "flood": 4-frame looping water animation.

Run:  uv run --with pillow --with numpy python flood_anim.py
Reads  design/icons/flood.png
Writes design/anim-assets/icons/flood_f0..f3.png, flood_strip.png, flood.json, flood_sheet.png

How the frames are made
-----------------------
The source is blocky pixel art on an irregular lattice (measured with flood_measure.py /
flood_runs.py). Everything below y=143 is water-related: the wavy "skirt" where the water
cuts the house wall, wave line 1 and wave line 2. Each of the 29 lattice columns of the water
holds one of eight states (a step of the staircase wave); a frame is just a string of 29
states. Frame 0 is the source file itself. Frames 1..3 keep every source pixel above y=143
and redraw the water from the state strings, i.e. whole lattice blocks only.

States (rows are [top, bottom) in px; all levels are levels the source itself uses):
  tall hump (outside the house)  A crest, B, C, D
  low hump (under the house)     a crest, b, c
  T trough
  end caps                       d = D with the bottom block trimmed (the source's own line end)
                                 e = B with the bottom block trimmed, f = B with the top block trimmed
"""
import json
import shutil
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
SRC = HERE.parents[1] / "icons" / "flood.png"
OUT = HERE.parent / "icons"
INK = (11, 42, 107, 255)
BG = (245, 241, 230)
MS = 160

# --- lattice measured on flood.png -------------------------------------------------------
# x edges of the 29 water columns (6..10 px wide). Edges inside the source's flat runs
# (crests 36-52, 115-141, 204-221 and troughs 76-99, 159-180) are even subdivisions.
XE = [10, 17, 26, 36, 44, 52, 62, 70, 76, 84, 92, 99, 107, 115, 124, 132, 141, 149, 159,
      166, 173, 180, 186, 195, 204, 213, 221, 230, 240, 247]
WATER_TOP = 143            # nothing above this row ever changes
HOUSE_X = (63, 193)        # house wall span in the rows just above the water
W1 = {"A": (145, 167), "B": (152, 174), "C": (159, 181), "D": (166, 188), "T": (170, 188),
      "a": (151, 170), "b": (157, 176), "c": (164, 182),
      "d": (166, 181), "e": (152, 167), "f": (159, 174)}
W2 = {"A": (188, 209), "B": (195, 216), "C": (202, 223), "D": (209, 230), "T": (211, 230),
      "a": (190, 211), "b": (197, 217), "c": (204, 224),
      "d": (209, 224), "e": (195, 209), "f": (202, 216)}
# bottom row (exclusive) of the house skirt above a water column in that state
SKIRT = {"T": 157, "c": 150, "b": 143, "a": 143, "C": 145, "D": 152}

# --- the four phases (flow is left -> right, about a quarter wavelength per frame) ---------
F0 = "dCBAABCDTTTcbaaabcTTTDCBAABCd"   # = the source (used only to validate the model)
F1 = "dTTcbaaabcTTTcbaaabcTTTDCBAAe"
F2 = "fCDTTTcbaaabcTTTcbaaabcTTTDCf"
F3 = F1[::-1]
STATES = [F0, F1, F2, F3]
assert all(len(s) == len(XE) - 1 for s in STATES)


MIN_SKIRT_W = 10           # one house block: no piece of the house's bottom edge may be narrower


def water(states):
    """Boolean ink mask (256x256) of skirt + wave 1 + wave 2 for one state string."""
    m = np.zeros((256, 256), bool)
    skirt = np.zeros((256, 256), bool)
    for i, s in enumerate(states):
        a, b = XE[i], XE[i + 1]
        for lv in (W1, W2):
            t, e = lv[s]
            m[t:e, a:b] = True
        ha, hb = max(a, HOUSE_X[0]), min(b, HOUSE_X[1])
        if ha < hb:
            skirt[WATER_TOP:SKIRT[s], ha:hb] = True
    # A wave slope that starts right at a house corner leaves a peg only part of a column wide
    # (7 px in the half-wavelength frame). Drop every skirt run narrower than a house block:
    # the wall then ends flat on row 142 there, further from the water, never closer.
    for y in range(WATER_TOP, max(SKIRT.values())):
        d = np.diff(np.concatenate([[0], skirt[y].astype(int), [0]]))
        for x0, x1 in zip(np.nonzero(d == 1)[0], np.nonzero(d == -1)[0]):
            if x1 - x0 < MIN_SKIRT_W:
                skirt[y, x0:x1] = False
    return m | skirt


def to_img(mask):
    a = np.zeros((256, 256, 4), np.uint8)
    a[mask] = INK
    return Image.fromarray(a, "RGBA")


def components(mask):
    """Number of 8-connected ink blobs (house, wave 1, wave 2 must stay 3 separate shapes)."""
    seen = np.zeros_like(mask)
    n = 0
    for y0, x0 in zip(*np.nonzero(mask)):
        if seen[y0, x0]:
            continue
        n += 1
        q = deque([(y0, x0)])
        seen[y0, x0] = True
        while q:
            y, x = q.popleft()
            for dy in (-1, 0, 1):
                for dx in (-1, 0, 1):
                    yy, xx = y + dy, x + dx
                    if 0 <= yy < 256 and 0 <= xx < 256 and mask[yy, xx] and not seen[yy, xx]:
                        seen[yy, xx] = True
                        q.append((yy, xx))
    return n


def min_gap(upper, lower):
    """Smallest vertical clearance (px) between two state strings' wave 1 bottom / wave 2 top."""
    return min(W2[b][0] - W1[a][1] for a, b in zip(upper, lower))


def best_shift(a, b):
    """Rightward shift (px) of the wave-2 band that best maps mask a onto mask b."""
    band = slice(186, 232)
    best = (-1, 0)
    for s in range(1, 84):
        A, B = a[band, 10:247 - s], b[band, 10 + s:247]
        best = max(best, (float((A == B).mean()), s))
    return best[1]


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    src_img = Image.open(SRC).convert("RGBA")
    src = np.array(src_img)
    src_mask = src[..., 3] > 0

    # the model must reproduce the source up to its 1-px edge jitter
    model0 = water(F0)
    jitter = int((model0[WATER_TOP:] != src_mask[WATER_TOP:]).sum())
    print("model(F0) vs source below y=%d: %d px differ (edge jitter / rounded corners) of %d ink px"
          % (WATER_TOP, jitter, int(src_mask[WATER_TOP:].sum())))

    masks = [src_mask]
    for st in STATES[1:]:
        m = src_mask.copy()
        m[WATER_TOP:] = water(st)[WATER_TOP:]
        masks.append(m)

    frames = [src_img] + [to_img(m) for m in masks[1:]]
    shutil.copyfile(SRC, OUT / "flood_f0.png")   # frame 0 is the source file, byte for byte
    for i, f in enumerate(frames[1:], 1):
        f.save(OUT / ("flood_f%d.png" % i))
    strip = Image.new("RGBA", (256 * len(frames), 256), (0, 0, 0, 0))
    for i, f in enumerate(frames):
        strip.paste(f, (256 * i, 0))
    strip.save(OUT / "flood_strip.png")

    block = ("irregular lattice, measured per region. Water (y>=143): 29 columns with x edges %s "
             "(6-10 px wide, mean 8.2); row levels step 7 px for the tall side humps "
             "(tops 145/152/159/166, trough 170-188) and 6-7 px for the low hump under the house "
             "(tops 151/157/164); wave 2 = wave 1 + 39..43 px; wavelength 84 px = 10.5 columns. "
             "House (y<143, not animated): about 10 px blocks." % XE)
    (OUT / "flood.json").write_text(
        json.dumps({"frames": len(frames), "ms": [MS] * len(frames), "block": block}, indent=2) + "\n",
        encoding="utf-8")

    # ---- contact sheet -----------------------------------------------------------------
    n, pad, lab = len(frames), 16, 14
    cw = 258 + pad
    W = pad + n * cw
    y1 = pad + lab
    y2 = y1 + 258 + pad + lab
    y3 = y2 + 48 + pad + lab
    H = y3 + 258 + pad
    sheet = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(sheet)
    grey, ghost = (150, 150, 150), (200, 200, 200)
    for i, f in enumerate(frames):
        x = pad + i * cw
        d.text((x, y1 - lab), "f%d  256 px  %d ms" % (i, MS), fill=(90, 90, 90))
        d.rectangle([x, y1, x + 257, y1 + 257], outline=grey)
        sheet.paste(f, (x + 1, y1 + 1), f)
        d.text((x, y2 - lab), "f%d  48 px" % i, fill=(90, 90, 90))
        flat = Image.new("RGB", (256, 256), BG)
        flat.paste(f, (0, 0), f)
        sheet.paste(flat.resize((48, 48), Image.BOX), (x + 1, y2))
        d.text((x, y3 - lab), "f%d over f0 (grey = f0)" % i, fill=(90, 90, 90))
        d.rectangle([x, y3, x + 257, y3 + 257], outline=grey)
        g = np.zeros((256, 256, 4), np.uint8)
        g[masks[0]] = ghost + (255,)
        g[masks[i]] = INK
        on = Image.fromarray(g, "RGBA")
        sheet.paste(on, (x + 1, y3 + 1), on)
    sheet.save(OUT / "flood_sheet.png")

    # ---- self-checks -------------------------------------------------------------------
    f0 = np.array(Image.open(OUT / "flood_f0.png").convert("RGBA"))
    print("frame0 identical to source:", bool(Image.open(OUT / "flood_f0.png").mode == "RGBA"
                                              and f0.shape == src.shape and (f0 == src).all()))
    cols = set()
    for i in range(n):
        a = np.array(Image.open(OUT / ("flood_f%d.png" % i)))
        assert a.shape == (256, 256, 4), a.shape
        cols |= {tuple(int(v) for v in c) for c in np.unique(a.reshape(-1, 4), axis=0)}
        m = a[..., 3] > 0
        ys, xs = np.nonzero(m)
        print("f%d: changed px vs f0 = %5d | bbox x %d..%d y %d..%d | margins L%d T%d R%d B%d | "
              "blobs(8-conn) = %d | rows<%d same as source: %s"
              % (i, int((a != f0).any(axis=2).sum()), xs.min(), xs.max(), ys.min(), ys.max(),
                 xs.min(), ys.min(), 255 - xs.max(), 255 - ys.max(), components(m),
                 WATER_TOP, bool((a[:WATER_TOP] == src[:WATER_TOP]).all())))
    print("colours used across all frames:", sorted(cols))
    sa = np.array(Image.open(OUT / "flood_strip.png"))
    print("strip:", sa.shape, "== frames side by side:",
          all((sa[:, 256 * i:256 * i + 256] == np.array(frames[i])).all() for i in range(n)))
    for i in range(n):
        j = (i + 1) % n
        print("f%d -> f%d: best-fit flow of wave 2 = %d px right (quarter wavelength = 21)"
              % (i, j, best_shift(masks[i], masks[j])))
    for i, st in enumerate(STATES):
        skirt_gap = min(W1[s][0] - SKIRT[s] for k, s in enumerate(st)
                        if max(XE[k], HOUSE_X[0]) < min(XE[k + 1], HOUSE_X[1]))
        print("f%d model: min gap house-wave1 %d px, wave1-wave2 %d px" % (i, skirt_gap, min_gap(st, st)))
    # why the two lines do NOT run in opposite directions: clearance if wave 2 ran the other way
    for i in (1, 2, 3):
        print("if wave 2 ran opposite, f%d wave1-wave2 min gap would be %d px"
              % (i, min_gap(STATES[i], STATES[-i % 4])))
    # why the house's wavy bottom edge (rows 143..156) has to follow wave 1: with the source's
    # edge left as it is, the moved wave 1 would run into the house
    for i in (1, 2, 3):
        w1 = np.zeros((256, 256), bool)
        for k, s in enumerate(STATES[i]):
            w1[W1[s][0]:W1[s][1], XE[k]:XE[k + 1]] = True
        house = src_mask.copy()
        house[157:] = False
        house[WATER_TOP:, :HOUSE_X[0]] = False
        house[WATER_TOP:, HOUSE_X[1]:] = False
        print("if the house bottom edge stayed as in the source, f%d wave 1 would overlap the house by %d px"
              % (i, int((w1 & house).sum())))
    # the house's bottom edge (rows 143..156 inside the wall span) has no piece narrower than a block
    for i in range(n):
        a = np.array(Image.open(OUT / ("flood_f%d.png" % i)))[..., 3] > 0
        narrow = []
        for y in range(WATER_TOP, max(SKIRT.values())):
            row = a[y, HOUSE_X[0]:HOUSE_X[1]].astype(int)
            d = np.diff(np.concatenate([[0], row, [0]]))
            narrow += [(y, int(x0) + HOUSE_X[0], int(x1 - x0)) for x0, x1 in
                       zip(np.nonzero(d == 1)[0], np.nonzero(d == -1)[0]) if x1 - x0 < MIN_SKIRT_W]
        print("f%d: house bottom-edge runs narrower than %d px: %d" % (i, MIN_SKIRT_W, len(narrow)), narrow[:4])
        assert not narrow or i == 0, "peg in the house bottom edge"


if __name__ == "__main__":
    main()
