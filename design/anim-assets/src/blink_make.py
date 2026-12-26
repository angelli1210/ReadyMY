"""Kenyalang blink frames (half-closed and closed eye) for the 7 buddy/pose sprites.

Run:  uv run --with pillow --with numpy python blink_make.py
Out:  design/anim-assets/blink/  (<name>_half.png, <name>_closed.png, patches, blink.json,
      blink_sheet.png, blink_small.png)

How it works
- Every sprite is an exact 2x nearest-neighbour upscale (pixel pairs on even coordinates), so
  all drawing is done on the half-size "native" image and written back as 2x2 blocks.
- The eye disc is found as the near-black blob that encloses the white highlight.
- The disc (plus its 2-native-px soft fringe) is refilled with the head's grey by solving a
  membrane (Laplace) fill from the surrounding head pixels, so the head's gradient continues
  across the old eye and there is no seam. (Copying the head's fine grain into the fill was
  tried and dropped: under a contrast stretch it showed as streaks, the plain fill did not.)
- half   = lid (the fill) over the upper half of the disc, original pixels below the lid line.
- closed = fill over the whole disc + a stair-stepped near-black arc where the lower-middle
  of the eye was.
"""
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

from blink_util import label, fill_holes, dilate, gauss_blur

ROOT = Path(__file__).resolve().parents[3]
SRC = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
OUT = ROOT / "design" / "anim-assets" / "blink"
WORK = ROOT / "design" / "anim-assets" / "_work" / "blink"

# rough eye centre in full-size pixels (only a seed for the search)
SEED = {
    "buddy_baby": (295, 274), "buddy_youth": (310, 287), "buddy_adult": (310, 304),
    "buddy_ranger": (365, 312), "pose_waving": (329, 236), "pose_reading": (289, 254),
    "pose_thumbs_up": (301, 236),
}
NAMES = list(SEED)

# ---- look of the blink (native = half-size pixels) -------------------------------------
P = dict(
    fringe=4,         # native px around the disc that are refilled too (soft edge + faint halo)
    lid_soft=0.6,     # gaussian sigma (native px) of the lid edge
    line_t=3,         # closed-eye line thickness, native px (= 6 px full size, like the outlines)
    line_soft=0.7,    # sigma of the line's soft fringe
    line_gain=1.5,    # >1 keeps the line core fully black, leaving only a faint 1-px fringe
    step=2,           # stair step height, native px (= 4 px full size, like the outlines' steps)
    arc_runs=(0.40, 0.73),  # share of the half-width where the line climbs one step (twice)
    arc_width=0.94,   # arc width as a share of the disc width
    arc_bottom=0.40,  # arc's lowest row sits this share of the disc's half-height below centre
)
NAVY = (11, 42, 107)
GREY = (235, 235, 235)


def lum(a):
    return 0.299 * a[..., 0] + 0.587 * a[..., 1] + 0.114 * a[..., 2]


def load(name):
    return Image.open(SRC / f"{name}.webp").convert("RGBA")


def find_disc(L, cx, cy, r=32):
    """Eye disc mask (native px, full-image array) = dark blob enclosing the bright highlight."""
    win = L[cy - r:cy + r, cx - r:cx + r]
    bright = win > 150
    for T in (32, 26, 20, 16):
        lab, k = label(win < T)
        sizes = np.bincount(lab.ravel())
        for cid in np.argsort(-sizes[1:])[:5] + 1:
            c = fill_holes(lab == cid)
            ys, xs = np.nonzero(c)
            leak = ys.min() == 0 or xs.min() == 0 or ys.max() == 2 * r - 1 or xs.max() == 2 * r - 1
            if (c & bright).sum() >= 20 and not leak and np.ptp(xs) < 42 and np.ptp(ys) < 42:
                full = np.zeros(L.shape, bool)
                full[cy - r:cy + r, cx - r:cx + r] = c
                return full, T
    raise RuntimeError("eye disc not found")


def membrane(img, M, cons, iters=6000):
    """Fill img[M] (HxWx3 float) with the harmonic surface pinned to img where cons is True.
    Pixels that are neither M nor cons are ignored (free edge)."""
    out = img.astype(np.float64).copy()
    ys, xs = np.nonzero(M)
    sl = (slice(ys.min() - 2, ys.max() + 3), slice(xs.min() - 2, xs.max() + 3))   # work window only
    u, M, cons = out[sl].copy(), M[sl], cons[sl]
    known = (M | cons).astype(np.float64)
    u[M] = u[cons].mean(axis=0)
    shifts = ((1, 0), (-1, 0), (0, 1), (0, -1))
    den = sum(np.roll(known, s, (0, 1)) for s in shifts)[M][:, None]
    for _ in range(iters):
        uk = u * known[..., None]
        u[M] = sum(np.roll(uk, s, (0, 1)) for s in shifts)[M] / den
    out[sl] = u
    return out


def arc_mask(shape, cx, w, y_bottom, p):
    """Stair-stepped closed-eye line on the native grid, mirror-symmetric about cx.
    Three runs per side: the low middle run, then one step up, then one more step up."""
    m = np.zeros(shape, bool)
    hw = w * p["arc_width"] / 2
    for x in range(shape[1]):
        u = abs(x + 0.5 - cx) / hw
        if u > 1:
            continue
        lvl = sum(u >= r for r in p["arc_runs"])
        yb = y_bottom - p["step"] * lvl
        m[yb - p["line_t"] + 1:yb + 1, x] = True
    return m


def analyse(name, p=P):
    """Everything that does not depend on the lid/line look."""
    full = np.asarray(load(name)).copy()
    S = full[::2, ::2].astype(np.float64)                 # native image
    sy0, sx0 = SEED[name][1], SEED[name][0]
    up = np.repeat(np.repeat(full[::2, ::2], 2, 0), 2, 1)[:full.shape[0], :full.shape[1]]
    assert (up == full)[sy0 - 80:sy0 + 80, sx0 - 80:sx0 + 80].all(), "eye area is not a clean 2x upscale"
    L = lum(S)
    D, T = find_disc(L, sx0 // 2, sy0 // 2)
    core = (L < 20) & ~dilate(D, 1)                        # other outlines' black (beak, casque): never touched
    # Where the beak outline runs within 3 native px of the disc, the strip between them is one
    # merged dark shadow; it has to go with the eye or it stays behind as a bump on the beak line.
    gap = dilate(D, 3) & dilate(core, 1)
    # Refill = the disc and its hard 2-px edge, the gap strip, and the faint darker halo out to
    # "fringe" px; in that outer part other outlines keep their own 1-px soft edge.
    M = (dilate(D, 2) | gap | (dilate(D, p["fringe"]) & ~dilate(core, 1))) & ~core
    ring = dilate(M, 1) & ~M
    cons = ring & ~dilate(core, 1) & (S[..., 3] > 250)     # clean head-grey pixels pin the fill
    fill = membrane(S[..., :3], M, cons)
    ys, xs = np.nonzero(D)
    x0, x1, y0, y1 = int(xs.min()), int(xs.max()), int(ys.min()), int(ys.max())
    black = np.median(S[..., :3][D & (L < 14)], axis=0)
    # how clean is the border the fill is pinned to? (mean luminance by distance from the disc)
    prof = []
    for d in range(1, 7):
        band = dilate(D, d) & ~dilate(D, d - 1) & ~dilate(core, 2)
        prof.append(round(float(L[band].mean()), 1))
    return dict(name=name, full=full, S=S, L=L, D=D, M=M, fill=fill, black=black, T=T,
                gap_px=int((gap & ~core & ~dilate(D, 2)).sum()),
                core_touch=int((dilate(M, 1) & core).sum()),
                x0=x0, y0=y0, w=x1 - x0 + 1, h=y1 - y0 + 1, cx=(x0 + x1 + 1) / 2, cy=(y0 + y1 + 1) / 2,
                profile=prof, ring_grey=S[..., :3][cons].mean(0).round(1).tolist())


def render(c, p=P):
    """Native-size half and closed images + info."""
    S, M, fill = c["S"], c["M"], c["fill"]
    # half: lid over the upper half
    cut = int(np.floor(c["cy"] + 0.5))                     # first native row left uncovered
    lid = np.zeros(M.shape)
    lid[:cut] = 1.0
    lid = gauss_blur(lid, p["lid_soft"]) * M
    half = S.copy()
    half[..., :3] = fill * lid[..., None] + S[..., :3] * (1 - lid[..., None])
    # closed: full fill + arc
    y_bottom = int(np.floor(c["cy"] + p["arc_bottom"] * c["h"] / 2 + 0.5))
    arc = arc_mask(M.shape, c["cx"], c["w"], y_bottom, p)
    assert not (arc & ~M).any(), "arc leaves the refilled region"
    a = np.clip(gauss_blur(arc.astype(np.float64), p["line_soft"]) * p["line_gain"], 0, 1) * M
    closed = S.copy()
    base = np.where(M[..., None], fill, S[..., :3])
    closed[..., :3] = c["black"] * a[..., None] + base * (1 - a[..., None])
    return half, closed, dict(cut_row=cut * 2, arc_bottom=y_bottom * 2)


def to_full(c, nat):
    """Native image -> full-size frame; only the box is taken from it."""
    full = c["full"]
    my, mx = np.nonzero(c["M"])
    bx0, bx1, by0, by1 = int(mx.min()) * 2, int(mx.max()) * 2 + 2, int(my.min()) * 2, int(my.max()) * 2 + 2
    up = np.repeat(np.repeat(np.clip(np.rint(nat), 0, 255).astype(np.uint8), 2, 0), 2, 1)
    f = full.copy()
    f[by0:by1, bx0:bx1, :3] = up[by0:by1, bx0:bx1, :3]
    return f, [bx0, by0, bx1 - bx0, by1 - by0]


def self_check(name, c, box):
    """Re-open what was written; count differing pixels outside and inside the box."""
    full = c["full"]
    x, y, w, h = box
    Mfull = np.repeat(np.repeat(c["M"], 2, 0), 2, 1)[:full.shape[0], :full.shape[1]]
    res = {}
    for key in ("half", "closed"):
        f = np.asarray(Image.open(OUT / f"{name}_{key}.png").convert("RGBA"))
        assert f.shape == full.shape
        diff = (f != full).any(axis=2)
        inside = np.zeros_like(diff)
        inside[y:y + h, x:x + w] = True
        pt = np.asarray(Image.open(OUT / f"{name}_patch_{key}.png").convert("RGBA"))
        assert (pt == f[y:y + h, x:x + w]).all(), "patch does not match frame"
        res[key] = dict(outside=int((diff & ~inside).sum()), inside=int((diff & inside).sum()),
                        alpha_changed=int((f[..., 3] != full[..., 3]).sum()),
                        bright_left=int(((lum(f.astype(float)) > 110) & Mfull).sum()))
    return res


def on_bg(arr, bg, height):
    im = Image.fromarray(arr, "RGBA")
    im = im.resize((round(im.width * height / im.height), height), Image.LANCZOS)
    out = Image.new("RGBA", im.size, bg + (255,))
    out.alpha_composite(im)
    return out.convert("RGB")


def sheets(data):
    pad, zoom, ctx = 12, 4, 14
    rows = []
    for name, (full, frames, box) in data.items():
        x, y, w, h = box
        states = [full, frames["half"], frames["closed"]]
        tiles = []
        for s in states:
            c = Image.fromarray(s[y - ctx:y + h + ctx, x - ctx:x + w + ctx], "RGBA").convert("RGB")
            tiles.append(c.resize((c.width * zoom, c.height * zoom), Image.NEAREST))
        for bg in (GREY, NAVY):
            tiles += [on_bg(s, bg, 220) for s in states]
        rh = max(t.height for t in tiles)
        row = Image.new("RGB", (sum(t.width for t in tiles) + pad * (len(tiles) + 1), rh + 2 * pad + 14),
                        (255, 255, 255))
        d = ImageDraw.Draw(row)
        d.text((pad, 2), f"{name}   box {box}   open | half | closed   (eye x{zoom}, then 220 px on grey 235 and navy)",
               fill=(0, 0, 0))
        px = pad
        for i, t in enumerate(tiles):
            if i >= 3:
                bgc = GREY if i < 6 else NAVY
                d.rectangle([px - pad // 2, 14 + pad // 2, px + t.width + pad // 2, 14 + pad + rh + pad // 2], fill=bgc)
            row.paste(t, (px, 14 + pad + (rh - t.height) // 2))
            px += t.width + pad
        rows.append(row)
    sheet = Image.new("RGB", (max(r.width for r in rows), sum(r.height for r in rows)), (255, 255, 255))
    yy = 0
    for r in rows:
        sheet.paste(r, (0, yy))
        yy += r.height
    sheet.save(OUT / "blink_sheet.png")

    # real-size check: 120 px tall, 7 sprites x 3 states on light grey
    cells = [[on_bg(s, GREY, 120) for s in (full, fr["half"], fr["closed"])] for full, fr, _ in data.values()]
    cw = max(c.width for row in cells for c in row) + 10
    small = Image.new("RGB", (cw * 7 + 10, 3 * 130 + 26), GREY)
    d = ImageDraw.Draw(small)
    for i, (name, row) in enumerate(zip(data, cells)):
        d.text((10 + i * cw, 4), name, fill=(60, 60, 60))
        for j, c in enumerate(row):
            small.paste(c, (10 + i * cw, 22 + j * 130))
    small.save(OUT / "blink_small.png")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    data, meta = {}, {}
    for name in NAMES:
        c = analyse(name)
        half, closed, info = render(c)
        frames = {}
        for key, nat in (("half", half), ("closed", closed)):
            f, box = to_full(c, nat)
            frames[key] = f
            Image.fromarray(f, "RGBA").save(OUT / f"{name}_{key}.png")
            Image.fromarray(f[box[1]:box[1] + box[3], box[0]:box[0] + box[2]], "RGBA").save(
                OUT / f"{name}_patch_{key}.png")
        data[name] = (c["full"], frames, box)
        meta[name] = {"size": [c["full"].shape[1], c["full"].shape[0]], "box": box}
        chk = self_check(name, c, box)
        print(f"{name}: size {meta[name]['size']} box {box} disc {[c['x0'] * 2, c['y0'] * 2, c['w'] * 2, c['h'] * 2]} "
              f"T{c['T']} cut_row {info['cut_row']} arc_bottom {info['arc_bottom']} ring_grey {c['ring_grey']} "
              f"gap_px {c['gap_px']} outline_px_touching_fill {c['core_touch']}")
        print(f"    luminance by distance 1..6 native px from the disc: {c['profile']}")
        for key, v in chk.items():
            print(f"    {key}: differing px outside box = {v['outside']}, inside = {v['inside']}, "
                  f"alpha changed = {v['alpha_changed']}, bright px left in refilled area = {v['bright_left']}")
            assert v["outside"] == 0 and v["alpha_changed"] == 0
    (OUT / "blink.json").write_text(json.dumps(meta, indent=2), encoding="utf-8")
    sheets(data)


if __name__ == "__main__":
    main()
