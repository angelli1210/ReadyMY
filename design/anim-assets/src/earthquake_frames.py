"""Build the "earthquake" icon animation: a quick left / right shake of the seismograph trace.

Run:  uv run --with pillow --with numpy python earthquake_frames.py
Writes into ../icons/: earthquake_f0..f3.png, earthquake_strip.png, earthquake.json,
earthquake_sheet.png.  Check the result with earthquake_check.py.

How the frames are drawn
- The source is cut into cells along its own lattice (every x / y where the picture changes,
  see earthquake_measure.py).  The lattice is irregular: steps of about 8.5 px, some half
  steps, 1 px jogs.
- "One block left / right" moves every vertical edge of the wave to a neighbouring lattice
  line about 8.5 px away (tables LEFT and RIGHT).  No edge leaves the lattice, so block
  widths vary the same way they do in the source.
- The two flat end stubs stay anchored at x=9 and x=247 (one gets a block shorter, the other
  a block longer), so the left / right margin never changes.
- "Taller / shorter" moves the top edge of the main peak and the bottom edge of the main
  trough by one block row.
"""
import json
import os

import numpy as np
from PIL import Image, ImageDraw

from earthquake_measure import SRC, lattice

OUT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "icons"))
INK = (11, 42, 107, 255)
BG = (245, 241, 230)
MS = [900, 70, 70, 70]  # frame 0 rests, frames 1..3 are the shake

# Lattice lines the source has no cut at, because the block there is several steps long
# (end stubs, peak cap, trough foot) or is the outermost one.
X_EXTRA = [46, 222]           # one 9 px block inside each end stub (55-9, 213+9)
Y_EXTRA = [27, 43, 212, 232]  # cap 35..60 is 3 rows of ~8 px, foot 202..222 is 2 rows of 10 px

# Where each measured x cut of the wave (55..213) goes for a one-block jump.
LEFT = {55: 46, 66: 55, 71: 66, 80: 71, 84: 71, 85: 71, 88: 80, 93: 84, 101: 93, 106: 101,
        107: 101, 115: 106, 116: 107, 123: 115, 133: 123, 141: 133, 150: 141, 158: 150,
        160: 150, 161: 150, 167: 158, 174: 167, 178: 167, 182: 174, 183: 174, 191: 183,
        196: 183, 199: 191, 204: 196, 205: 196, 213: 205}
RIGHT = {55: 66, 66: 71, 71: 80, 80: 88, 84: 93, 85: 93, 88: 93, 93: 101, 101: 107, 106: 115,
         107: 116, 115: 123, 116: 123, 123: 133, 133: 141, 141: 150, 150: 158, 158: 167,
         160: 167, 161: 167, 167: 174, 174: 182, 178: 183, 182: 191, 183: 191, 191: 199,
         196: 204, 199: 205, 204: 213, 205: 213, 213: 222}


def build_frames():
    """Return (list of 256x256 bool ink masks, xs, ys)."""
    xs, ys, _ = lattice()
    src = np.array(Image.open(SRC).convert("RGBA"))[:, :, 3] > 0
    ys2 = sorted(set(ys) | set(Y_EXTRA))
    row = {y: j for j, y in enumerate(ys2)}  # row index of the cell that starts at y
    grid = np.array([[src[ys2[j], xs[i]] for i in range(len(xs) - 1)]
                     for j in range(len(ys2) - 1)])

    def frame(xmap, peaks):
        g = grid.copy()
        if peaks > 0:    # copy the outermost block row one row further out
            g[row[27]] = g[row[35]]
            g[row[222]] = g[row[212]]
        elif peaks < 0:  # drop the outermost block row
            g[row[35]] = False
            g[row[212]] = False
        out = np.zeros((256, 256), bool)
        for i in range(len(xs) - 1):
            a, b = xmap.get(xs[i], xs[i]), xmap.get(xs[i + 1], xs[i + 1])
            for j in range(len(ys2) - 1):
                if g[j, i]:
                    out[ys2[j]:ys2[j + 1], a:b] = True
        return out

    assert (frame({}, 0) == src).all(), "cell grid does not reproduce the source"
    frames = [src, frame(LEFT, +1), frame(RIGHT, -1), frame(LEFT, 0)]
    return frames, xs, ys


def rgba(mask):
    a = np.zeros((256, 256, 4), np.uint8)
    a[mask] = INK
    return Image.fromarray(a, "RGBA")


def sheet(frames):
    n, pad, gap, lab = len(frames), 20, 20, 14
    col = lambda k: pad + k * (256 + gap)
    y1 = pad + lab
    y2 = y1 + 256 + gap + lab
    y3 = y2 + 48 + gap + lab
    im = Image.new("RGB", (col(n) - gap + pad, y3 + 256 + pad), BG)
    d = ImageDraw.Draw(im)
    f0 = frames[0]
    d.text((pad, y2 - lab), "48 px (nearest)", fill=(90, 90, 90))
    d.text((pad, y3 - lab), "onion skin: grey = frame 0 only, light blue = added in this frame",
           fill=(90, 90, 90))
    for k, m in enumerate(frames):
        x = col(k)
        d.text((x, y1 - lab), f"f{k}  {MS[k]} ms", fill=(90, 90, 90))
        d.rectangle([x - 1, y1 - 1, x + 256, y1 + 256], outline=(150, 150, 150))
        im.paste(rgba(m), (x, y1), rgba(m))
        small = rgba(m).resize((48, 48), Image.NEAREST)
        im.paste(small, (x + 104, y2), small)
        o = np.zeros((256, 256, 3), np.uint8) + np.array(BG, np.uint8)
        o[f0 & ~m] = (200, 200, 200)
        o[m] = INK[:3]
        o[m & ~f0] = (70, 140, 230)
        im.paste(Image.fromarray(o), (x, y3))
    return im


def main():
    os.makedirs(OUT, exist_ok=True)
    frames, xs, ys = build_frames()
    strip = Image.new("RGBA", (256 * len(frames), 256), (0, 0, 0, 0))
    for k, m in enumerate(frames):
        rgba(m).save(os.path.join(OUT, f"earthquake_f{k}.png"))
        strip.paste(rgba(m), (256 * k, 0))
    strip.save(os.path.join(OUT, "earthquake_strip.png"))
    block = (
        "Irregular lattice measured from earthquake.png (every x / y where a column / row "
        "differs from its neighbour). Nominal block about 8.5 px (ink bbox 238 x 187 px = "
        "28 x 22 blocks; a rigid shift re-lands best on the source's own cuts at 8 to 9 px), "
        "with half steps of about 4 px and 1 px jogs. "
        f"x cuts: {xs[1:-1]}. y cuts: {ys[1:-1]}. "
        f"Lines added for the new frames: x {X_EXTRA} (one 9 px block inside each end stub), "
        f"y {Y_EXTRA} (one block row above / inside the 25 px peak cap = 3 rows of ~8 px, and "
        "inside / below the 20 px trough foot = 2 rows of 10 px). "
        "Every edge in frames 1-3 lies on one of these lines."
    )
    with open(os.path.join(OUT, "earthquake.json"), "w", encoding="utf-8") as f:
        json.dump({"frames": len(frames), "ms": MS, "block": block}, f, indent=2)
        f.write("\n")
    sheet(frames).save(os.path.join(OUT, "earthquake_sheet.png"))
    print("wrote", len(frames), "frames to", OUT)


if __name__ == "__main__":
    main()
