"""Build the looping "haze" icon animation for ReadyMY.

Source: design/icons/haze.png (256x256, ink + transparent).
Measured lattice (see haze_measure.py / haze_runs.py): blocks are nominally 6 px,
anchored at x=9, y=23, with 1-3 px of resampling jitter. Every move here is a
rigid sideways translation of a whole row band by one or two blocks (6 or 12 px),
so each piece keeps the exact ragged edges the source has.

Run:  uv run --with pillow --with numpy python design/anim-assets/src/haze_frames.py
"""
from pathlib import Path
import json
import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]  # .../design
SRC = ROOT / "icons" / "haze.png"
OUT = ROOT / "anim-assets" / "icons"
WORK = ROOT / "anim-assets" / "work"
OUT.mkdir(parents=True, exist_ok=True)
WORK.mkdir(parents=True, exist_ok=True)

INK = (11, 42, 107, 255)
BLOCK = 6
MS = 220
BG = (245, 241, 230)

# Row bands of the source (inclusive y ranges), from haze_runs.py.
BANDS = {
    "dome": (23, 71),       # top lobe of the cloud
    "shoulder": (72, 96),   # the two side lobes, down to where the belly starts
    # y 97..148 is the cloud's belly. Its widest rows (112..133) touch both 9-px margins,
    # so it cannot move without leaving the source's bounding box. It stays put.
    "foot": (149, 166),     # the three tapering rows under the belly
    "top": (179, 201),      # long bar
    "bottom": (211, 233),   # dot, short bar, dot
}

# Offsets in blocks per frame. Frame 0 is the source.
# Cloud: it drifts left and back. The dome travels 2 blocks (one per frame); the shoulders
#   and the foot travel 1 block, a frame apart. So the cloud leans into the drift around
#   its fixed belly, and every step of the loop moves the dome plus one other band.
# Bars: the long bar and the dot/bar/dot row slide 2 blocks either side of home, in
#   opposite directions (2 blocks = 2.25 px at 48 px; 1 block was too faint to see).
FRAMES = [
    {"dome": 0, "shoulder": 0, "foot": 0, "top": 0, "bottom": 0},
    {"dome": -1, "shoulder": -1, "foot": 0, "top": 2, "bottom": -2},
    {"dome": -2, "shoulder": -1, "foot": -1, "top": 0, "bottom": 0},
    {"dome": -1, "shoulder": 0, "foot": -1, "top": -2, "bottom": 2},
]


def shift_band(mask, y0, y1, dx):
    """Translate rows y0..y1 of a boolean mask by dx pixels, filling with empty."""
    if dx == 0:
        return
    band = mask[y0:y1 + 1]
    moved = np.zeros_like(band)
    if dx > 0:
        assert not band[:, -dx:].any(), "ink would leave the canvas"
        moved[:, dx:] = band[:, :-dx]
    else:
        assert not band[:, :-dx].any(), "ink would leave the canvas"
        moved[:, :dx] = band[:, -dx:]
    mask[y0:y1 + 1] = moved


def to_image(mask):
    a = np.zeros((256, 256, 4), np.uint8)
    a[mask] = INK
    return Image.fromarray(a, "RGBA")


def bbox(mask):
    ys, xs = np.where(mask)
    return int(xs.min()), int(ys.min()), int(xs.max()), int(ys.max())


def small(img, size=48, method=Image.BOX):
    flat = Image.new("RGB", img.size, BG)
    flat.paste(img, (0, 0), img)
    return flat.resize((size, size), method)


def main():
    src_img = Image.open(SRC).convert("RGBA")
    src = np.array(src_img)
    src_mask = src[..., 3] > 0

    masks = []
    for off in FRAMES:
        m = src_mask.copy()
        for name, (y0, y1) in BANDS.items():
            shift_band(m, y0, y1, off[name] * BLOCK)
        masks.append(m)
    frames = [to_image(m) for m in masks]
    n = len(frames)

    # ---- deliverables -------------------------------------------------------
    for i, f in enumerate(frames):
        f.save(OUT / f"haze_f{i}.png")
    strip = Image.new("RGBA", (256 * n, 256), (0, 0, 0, 0))
    for i, f in enumerate(frames):
        strip.paste(f, (256 * i, 0))
    strip.save(OUT / "haze_strip.png")
    (OUT / "haze.json").write_text(json.dumps({
        "frames": n,
        "ms": [MS] * n,
        "block": ("6 px nominal blocks, lattice anchored at x=9, y=23 "
                  "(x cuts 9,15,21,...; y cuts 23,29,35,...), with 1-3 px jitter from the "
                  "non-integer upscale (right half sits about 3 px early: 150,156,...,247). "
                  "Frames move whole row bands sideways by 6 or 12 px (1 or 2 blocks): cloud dome "
                  "up to 2 blocks, cloud shoulders and foot 1 block, bar row and dot row 2 blocks "
                  "either side of home."),
    }, indent=2) + "\n", encoding="utf-8")

    # ---- contact sheet ------------------------------------------------------
    pad, gap, label_h = 16, 16, 14
    cell = 256 + 2  # 1-px frame around each
    w = pad * 2 + n * cell + (n - 1) * gap
    row1_y = pad + label_h
    row2_y = row1_y + cell + gap + label_h
    row3_y = row2_y + 48 + 2 + gap + label_h
    h = row3_y + cell + pad
    sheet = Image.new("RGB", (w, h), BG)
    d = ImageDraw.Draw(sheet)
    grey = (150, 150, 150)
    ghost = (200, 200, 200)
    for i, f in enumerate(frames):
        x = pad + i * (cell + gap)
        # row 1: full size
        d.text((x, row1_y - label_h), f"f{i}  256 px  {MS} ms", fill=(90, 90, 90))
        d.rectangle([x, row1_y, x + 257, row1_y + 257], outline=grey)
        sheet.paste(f, (x + 1, row1_y + 1), f)
        # row 2: 48 px
        d.text((x, row2_y - label_h), f"f{i}  48 px", fill=(90, 90, 90))
        d.rectangle([x, row2_y, x + 49, row2_y + 49], outline=grey)
        sheet.paste(small(f), (x + 1, row2_y + 1))
        # row 3: onion skin, frame 0 in light grey under frame i
        d.text((x, row3_y - label_h), f"f{i} over f0 (grey)", fill=(90, 90, 90))
        d.rectangle([x, row3_y, x + 257, row3_y + 257], outline=grey)
        under = np.zeros((256, 256, 4), np.uint8)
        under[masks[0]] = ghost + (255,)
        under = Image.fromarray(under, "RGBA")
        sheet.paste(under, (x + 1, row3_y + 1), under)
        sheet.paste(f, (x + 1, row3_y + 1), f)
    sheet.save(OUT / "haze_sheet.png")

    # ---- working views (not deliverables) -----------------------------------
    # 3x zoom of every frame with added blocks in orange and removed blocks in grey
    Z = 3
    zoom = Image.new("RGB", (n * 256 * Z + (n - 1) * 8, 256 * Z), BG)
    for i, m in enumerate(masks):
        a = np.zeros((256, 256, 3), np.uint8)
        a[:] = BG
        a[m] = INK[:3]
        a[m & ~masks[0]] = (230, 120, 20)
        a[~m & masks[0]] = (190, 190, 190)
        zoom.paste(Image.fromarray(a, "RGB").resize((256 * Z, 256 * Z), Image.NEAREST),
                   (i * (256 * Z + 8), 0))
    zoom.save(WORK / "haze_zoom_diff.png")
    # 48 px frames blown up 6x (what a viewer of the chip actually gets), BOX and NEAREST
    S = 6
    tiny = Image.new("RGB", (n * 48 * S + (n - 1) * 8, 2 * 48 * S + 8), BG)
    for i, f in enumerate(frames):
        for r, method in enumerate((Image.BOX, Image.NEAREST)):
            t = small(f, 48, method).resize((48 * S, 48 * S), Image.NEAREST)
            tiny.paste(t, (i * (48 * S + 8), r * (48 * S + 8)))
    tiny.save(WORK / "haze_48px_x6.png")

    # ---- self-checks --------------------------------------------------------
    f0 = np.array(Image.open(OUT / "haze_f0.png").convert("RGBA"))
    identical = bool(np.array_equal(f0, src)) and Image.open(OUT / "haze_f0.png").mode == "RGBA"
    print("frame0 identical to source:", identical)
    assert identical

    colours = set()
    for i in range(n):
        im = Image.open(OUT / f"haze_f{i}.png")
        assert im.mode == "RGBA" and im.size == (256, 256)
        colours |= {tuple(int(v) for v in c) for c in np.array(im).reshape(-1, 4)}
    print("colours used:", sorted(colours))
    assert colours == {INK, (0, 0, 0, 0)}

    sb = bbox(src_mask)
    print("source bbox (x0,y0,x1,y1):", sb, "margins L,T,R,B:",
          (sb[0], sb[1], 255 - sb[2], 255 - sb[3]))
    for i, m in enumerate(masks):
        b = bbox(m)
        changed = int((m != masks[0]).sum())
        ink = int(m.sum())
        t_box = np.array(small(frames[i], 48, Image.BOX)).astype(int)
        t0_box = np.array(small(frames[0], 48, Image.BOX)).astype(int)
        t_nn = np.array(small(frames[i], 48, Image.NEAREST)).astype(int)
        t0_nn = np.array(small(frames[0], 48, Image.NEAREST)).astype(int)
        vis_box = int((np.abs(t_box - t0_box).max(axis=2) > 40).sum())
        vis_nn = int((np.abs(t_nn - t0_nn).max(axis=2) > 0).sum())
        print(f"f{i}: bbox={b} changed_px_vs_f0={changed} ink_px={ink} "
              f"48px_changed(box,>40/255)={vis_box} 48px_changed(nearest)={vis_nn}")
        assert b[0] >= sb[0] and b[1] >= sb[1] and b[2] <= sb[2] and b[3] <= sb[3], "margin broken"
        assert ink == int(src_mask.sum()), "a rigid shift must keep the ink count"

    # loop smoothness: pixels changed between consecutive frames (incl. last -> first)
    for i in range(n):
        j = (i + 1) % n
        print(f"step f{i}->f{j}: changed_px={int((masks[i] != masks[j]).sum())}")
    # all frames distinct
    for i in range(n):
        for j in range(i + 1, n):
            assert (masks[i] != masks[j]).any(), f"f{i} == f{j}"
    # strip matches frames
    s = np.array(Image.open(OUT / "haze_strip.png").convert("RGBA"))
    assert s.shape == (256, 256 * n, 4)
    for i in range(n):
        assert np.array_equal(s[:, 256 * i:256 * (i + 1)], np.array(frames[i]))
    print("strip ok:", s.shape[1], "x", s.shape[0])


if __name__ == "__main__":
    main()
