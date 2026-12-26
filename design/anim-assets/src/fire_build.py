"""Build the looping "fire" icon animation for ReadyMY from design/icons/fire.png.

Run:  uv run --with pillow --with numpy python fire_build.py
Writes design/anim-assets/icons/fire_f*.png, fire_strip.png, fire.json, fire_sheet.png.

Every frame is the source picture plus whole-block edits (ink added or erased) whose edges sit on
the block edges measured in the source (see fire_measure.py). Frame 0 has no edits.
"""
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]
SRC = ROOT / "design" / "icons" / "fire.png"
OUT = ROOT / "design" / "anim-assets" / "icons"
INK = (11, 42, 107, 255)
BG = (245, 241, 230, 255)
MS = 110

# Block cells, inclusive pixel boxes (x0, y0, x1, y1), read off the source's own edges.
# Main flame tip: columns c2/c3/c4, rows A (top) and B.
A_C2 = (97, 9, 108, 20)
A_C3 = (109, 9, 121, 20)      # the source's tip block
B_C2 = (97, 21, 108, 32)
B_C4 = (122, 21, 134, 32)
# Right flame tip: columns d1/d2/d3.
R_UP = (172, 55, 184, 66)     # one 12-px row above the source tip (rows here run 67, 79, 91, 103)
R_D2 = (172, 67, 184, 78)     # the source's tip block
R_D3 = (185, 67, 196, 78)
# Inner cut-out (the white flame): its tip block and the cells around it.
C_TIP = (117, 121, 130, 129)  # the source's cut-out tip block
C_UP = (117, 111, 130, 120)   # one block above it (y=111 is an existing edge)

# Per frame: list of ("add" | "del", box). "add" paints ink, "del" erases to transparent.
# Main tip:  f0 source, f1 tip leans left, f2 one block shorter, f3 leans right.
# Right tip: f0 source, f1 one block taller, f2 source, f3 leans right.
# Cut-out:   f0 source, f1 one block shorter, f2 source, f3 one block taller.
FRAMES = [
    [],
    [("del", A_C3), ("add", A_C2), ("add", R_UP), ("add", C_TIP)],
    [("del", A_C3), ("del", B_C2)],
    [("del", B_C2), ("add", B_C4), ("del", R_D2), ("add", R_D3), ("del", C_UP)],
]


def build():
    src = np.array(Image.open(SRC).convert("RGBA"))
    frames = []
    for ops in FRAMES:
        a = src.copy()
        for kind, (x0, y0, x1, y1) in ops:
            a[y0:y1 + 1, x0:x1 + 1] = INK if kind == "add" else (0, 0, 0, 0)
        frames.append(a)
    return src, frames


def bbox(a):
    ys, xs = np.where(a[..., 3] > 0)
    return int(xs.min()), int(ys.min()), int(xs.max()), int(ys.max())


def sheet(frames):
    n, pad, lab = len(frames), 16, 14
    w = pad + n * (258 + pad)
    h = pad + lab + 258 + pad + lab + 48 + pad + lab + 258 + pad
    sh = Image.new("RGBA", (w, h), BG)
    d = ImageDraw.Draw(sh)
    grey = (150, 150, 150, 255)
    f0 = frames[0][..., 3] > 0
    y1, y2, y3 = pad + lab, pad + lab + 258 + pad + lab, pad + lab + 258 + pad + lab + 48 + pad + lab
    d.text((pad, pad), "256 px", fill=(60, 60, 60, 255))
    d.text((pad, y2 - lab), "48 px (smooth downscale, as a browser or ImageView would show it)", fill=(60, 60, 60, 255))
    d.text((pad, y3 - lab), "onion skin vs frame 0: grey = block gone, orange = block added", fill=(60, 60, 60, 255))
    for i, a in enumerate(frames):
        x = pad + i * (258 + pad)
        im = Image.fromarray(a)
        d.rectangle([x, y1, x + 257, y1 + 257], outline=grey)
        sh.alpha_composite(im, (x + 1, y1 + 1))
        d.text((x + 4, y1 + 4), f"f{i}", fill=(60, 60, 60, 255))
        sh.alpha_composite(im.resize((48, 48), Image.LANCZOS), (x + 1, y2))
        cur = a[..., 3] > 0
        o = np.zeros((256, 256, 4), np.uint8)
        o[f0] = (200, 200, 200, 255)       # frame 0 underneath, light grey
        o[cur] = INK                       # this frame on top
        o[cur & ~f0] = (230, 110, 20, 255) # blocks this frame adds
        d.rectangle([x, y3, x + 257, y3 + 257], outline=grey)
        sh.alpha_composite(Image.fromarray(o), (x + 1, y3 + 1))
    sh.convert("RGB").save(OUT / "fire_sheet.png")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    src, frames = build()
    n = len(frames)
    strip = Image.new("RGBA", (n * 256, 256), (0, 0, 0, 0))
    for i, a in enumerate(frames):
        Image.fromarray(a).save(OUT / f"fire_f{i}.png")
        strip.paste(Image.fromarray(a), (i * 256, 0))
    strip.save(OUT / "fire_strip.png")
    (OUT / "fire.json").write_text(json.dumps({
        "frames": n,
        "ms": [MS] * n,
        "block": ("irregular lattice measured from fire.png, not one integer grid: outer flame columns about "
                  "12.75 px (x edges 20,33,45,57,70,84,97,109,122,135,147,160,172,185,197,210,223,237) and rows "
                  "about 12 px (y edges 9,21,33,45,49,67,79,91,103,...); the inner cut-out sits on its own "
                  "about 11.6 px pitch (x edges 70,81,93,105,117,131,141,152,164,175,185; y edges "
                  "111,121,131,141,153,164,176). Edited blocks are 10-14 px wide and 9-12 px tall on those edges."),
    }, indent=2) + "\n", encoding="utf-8")
    sheet(frames)

    # Self-checks, re-read from disk so they describe the files, not the arrays in memory.
    disk = [np.array(Image.open(OUT / f"fire_f{i}.png")) for i in range(n)]
    assert all(d.shape == (256, 256, 4) for d in disk)
    same = bool((disk[0] == src).all())
    colours = sorted({tuple(int(v) for v in c) for d in disk for c in np.unique(d.reshape(-1, 4), axis=0)})
    sb = bbox(src)
    print("frame0_identical_to_source:", same)
    print("colours:", colours)
    print("source bbox:", sb, "margins L,T,R,B:", (sb[0], sb[1], 255 - sb[2], 255 - sb[3]))
    for i, d in enumerate(disk):
        b = bbox(d)
        inside = b[0] >= sb[0] and b[1] >= sb[1] and b[2] <= sb[2] and b[3] <= sb[3]
        changed = int(((d != disk[0]).any(axis=2)).sum())
        prev = int(((d != disk[i - 1]).any(axis=2)).sum())
        print(f"f{i}: changed_vs_f0={changed} changed_vs_prev={prev} bbox={b} inside_source_bbox={inside}")
        assert inside
    # Lattice check: every edited block edge must be a position where the source picture itself changes.
    ink = src[..., 3] > 0
    xcuts = {x for x in range(1, 256) if (ink[:, x] != ink[:, x - 1]).any()}
    ycuts = {y for y in range(1, 256) if (ink[y, :] != ink[y - 1, :]).any()}
    off = sorted({f"x={v}" for ops in FRAMES for _, (x0, _, x1, _) in ops for v in (x0, x1 + 1) if v not in xcuts}
                 | {f"y={v}" for ops in FRAMES for _, (_, y0, _, y1) in ops for v in (y0, y1 + 1) if v not in ycuts})
    print("edited block edges not on a source edge:", off or "none")
    # Readability at display size: 48-px pixels that change clearly (more than 60/255) between neighbours in the loop.
    small = [np.array(Image.alpha_composite(Image.new("RGBA", (48, 48), (255, 255, 255, 255)),
                                            Image.fromarray(d).resize((48, 48), Image.LANCZOS)).convert("L")).astype(int)
             for d in disk]
    print("48px pixels changing by >60/255:",
          {f"f{i}->f{(i + 1) % n}": int((abs(small[i] - small[(i + 1) % n]) > 60).sum()) for i in range(n)})
    st = np.array(Image.open(OUT / "fire_strip.png"))
    print("strip size:", st.shape[1], "x", st.shape[0],
          "matches frames:", all((st[:, i * 256:(i + 1) * 256] == disk[i]).all() for i in range(n)))
    assert same and colours == [(0, 0, 0, 0), INK]


if __name__ == "__main__":
    main()
