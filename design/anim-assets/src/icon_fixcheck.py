"""Check one finished icon animation from its files (fix round).

Run:  uv run --with pillow --with numpy python icon_fixcheck.py <key> [<key> ...]
Reads  design/icons/<key>.png and design/anim-assets/icons/<key>_f*.png, <key>_strip.png, <key>.json
Prints frame-0 identity, colours, bounding boxes, and the size of every step of the loop
       (256 px pixels, and the reviewer's 48 px coverage metric A / B from review/motion48.py).
Writes design/anim-assets/work/<key>_fix_48x6.png   48 px frames blown up 6x (top: area-averaged, bottom: nearest)
       design/anim-assets/work/<key>_fix_steps.png  each step i -> i+1 at 2x (orange = filled, pink = emptied)
"""
import json
import sys
from pathlib import Path
import numpy as np
from PIL import Image

DESIGN = Path(__file__).resolve().parents[2]
ICONS = DESIGN / "anim-assets" / "icons"
WORK = DESIGN / "anim-assets" / "work"
INK = (11, 42, 107, 255)
BG = (245, 241, 230)


def cov48(m):
    return np.array(Image.fromarray((m * 255).astype(np.uint8)).resize((48, 48), Image.BOX)).astype(float) / 255


def tint(cur, ref):
    out = np.full(cur.shape + (3,), 255, np.uint8)
    out[cur & ref] = INK[:3]
    out[cur & ~ref] = (255, 120, 0)
    out[~cur & ref] = (255, 150, 200)
    return out


def row(tiles, pad=6):
    h, w = tiles[0].shape[:2]
    canvas = np.full((h + 2 * pad, len(tiles) * (w + pad) + pad, 3), 200, np.uint8)
    for i, t in enumerate(tiles):
        canvas[pad:pad + h, pad + i * (w + pad):pad + i * (w + pad) + w] = t
    return canvas


def check(key):
    WORK.mkdir(parents=True, exist_ok=True)
    src = np.array(Image.open(DESIGN / "icons" / f"{key}.png").convert("RGBA"))
    meta = json.loads((ICONS / f"{key}.json").read_text(encoding="utf-8"))
    files = sorted(ICONS.glob(f"{key}_f*.png"), key=lambda p: int(p.stem.split("_f")[1]))
    arrs = []
    for f in files:
        im = Image.open(f)
        assert im.mode == "RGBA" and im.size == (256, 256), (f.name, im.mode, im.size)
        arrs.append(np.array(im))
    n = len(arrs)
    fr = [a[..., 3] > 0 for a in arrs]
    cols = sorted({tuple(int(v) for v in c) for a in arrs for c in np.unique(a.reshape(-1, 4), axis=0)})
    strip = np.array(Image.open(ICONS / f"{key}_strip.png").convert("RGBA"))
    ys, xs = np.nonzero(src[..., 3] > 0)
    sb = (int(xs.min()), int(ys.min()), int(xs.max()), int(ys.max()))
    print(f"== {key}: {n} frames, json frames {meta['frames']}, ms {meta['ms']}")
    print("   f0 identical to source:", bool(np.array_equal(arrs[0], src)))
    print("   colours in all frames:", cols, "-> only ink and transparent:", set(cols) == {INK, (0, 0, 0, 0)})
    print("   strip equals frames side by side:", bool(np.array_equal(strip, np.concatenate(arrs, axis=1))))
    print("   source bbox (inclusive):", sb)
    c = [cov48(f) for f in fr]
    for i in range(n):
        j = (i + 1) % n
        ys, xs = np.nonzero(fr[i])
        b = (int(xs.min()), int(ys.min()), int(xs.max()), int(ys.max()))
        inside = b[0] >= sb[0] and b[1] >= sb[1] and b[2] <= sb[2] and b[3] <= sb[3]
        d = np.abs(c[j] - c[i])
        d0 = np.abs(c[i] - c[0])
        print(f"   f{i}: bbox {b} inside source bbox {inside} | ink {int(fr[i].sum())} | vs f0: 256px {int((fr[i] != fr[0]).sum())}, "
              f"48px A {d0.sum():.1f} B {int((d0 > 0.5).sum())} | step f{i}->f{j}: 256px {int((fr[i] != fr[j]).sum())}, "
              f"48px A {d.sum():.1f} ({100 * d.sum() / c[0].sum():.1f}% of ink) B {int((d > 0.5).sum())}")
    for i in range(n):
        for j in range(i + 1, n):
            if np.array_equal(fr[i], fr[j]):
                print(f"   DUPLICATE frames f{i} and f{j}")

    tiles = []
    for filt in (Image.BOX, Image.NEAREST):
        line = []
        for f in fr:
            flat = np.full((256, 256, 3), BG, np.uint8)
            flat[f] = INK[:3]
            line.append(np.array(Image.fromarray(flat).resize((48, 48), filt).resize((288, 288), Image.NEAREST)))
        tiles.append(row(line))
    Image.fromarray(np.concatenate(tiles, axis=0)).save(WORK / f"{key}_fix_48x6.png")
    steps = [np.kron(tint(fr[(i + 1) % n], fr[i]), np.ones((2, 2, 1), np.uint8)) for i in range(n)]
    Image.fromarray(row(steps)).save(WORK / f"{key}_fix_steps.png")


if __name__ == "__main__":
    for k in sys.argv[1:]:
        check(k)
