"""Build the looping 'landslide' icon animation from design/icons/landslide.png.

Run:  uv run --with pillow --with numpy python landslide_anim.py
Writes into design/anim-assets/icons/: landslide_f*.png, landslide_strip.png,
landslide.json, landslide_sheet.png.  Every pixel is a whole-part move of the source's
own pixels: boulders and the source's own debris bits move in 7-px blocks.  Nothing is
added or removed, and the slope never changes.
"""
import json
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
from landslide_parts import SRC, INK, load_mask, components, bbox

OUT = Path(__file__).resolve().parents[1] / "icons"
B = 7            # one block: the slope's stair is 7 px wide and 7 px tall
MS = 130         # per-frame duration
MIN_GAP = 5      # empty px that must stay between parts = the source's own tightest gap (B3 to d4)
BG = (245, 241, 230, 255)

# Per frame: part -> (blocks right, blocks down).  Parts not listed are at home.
# (+1,-1) is one block off the slope, (+1,+1) one stair down the slope.
#
# The loop must not 'reset': every step, including f3 -> f0, has to change about the same
# amount.  So no part ever jumps home; each one walks a closed path one block per step
# (landslide_plan.py lists the paths that keep MIN_GAP in this tightly packed icon):
#   B1 (top, biggest)  rolls round a 1-block square: left, up, right, down.  A diagonal step
#                      along the slope has no room (3 px from debris d1).
#   B2 (middle)        tumbles: hops off the slope (+1,-1), travels down it (+2,0), lands one
#                      stair lower (+1,+1), rolls back up.  All four steps are diagonal.
#   B3 (bottom)        cannot go down (debris d4, right margin) or along the slope (4 px from
#                      it), so it hops straight up in f1 and is back down in f2.
#   d0, d3 (debris)    slide one stair down the slope in f3 and return in f0; this fills the
#                      two steps in which B3 rests.  No bits are added, so nothing pops in or out.
# The boulders are a quarter turn apart (B1 goes left while B2 goes up-right), not in step.
FRAMES = [
    {},                                                                    # frame 0 = the source
    {"B1": (-1, 0), "B2": (1, -1), "B3": (0, -1)},
    {"B1": (-1, -1), "B2": (2, 0)},
    {"B1": (0, -1), "B2": (1, 1), "d0": (1, 1), "d3": (1, 1)},
]


def name_parts(mask):
    """slope = biggest part; B1..B3 = the three boulders top to bottom; d0..d4 = debris top to bottom."""
    comps = components(mask)
    parts = {"slope": comps[0]}
    for i, m in enumerate(sorted(comps[1:4], key=lambda m: bbox(m)[1]), 1):
        parts[f"B{i}"] = m
    for i, m in enumerate(sorted(comps[4:], key=lambda m: bbox(m)[1])):
        parts[f"d{i}"] = m
    return parts


def shift(m, dx, dy):
    out = np.zeros_like(m)
    ys, xs = np.nonzero(m)
    ys, xs = ys + dy, xs + dx
    assert ys.min() >= 0 and xs.min() >= 0 and ys.max() < m.shape[0] and xs.max() < m.shape[1], "off canvas"
    out[ys, xs] = True
    return out


def gap(a, b, limit=12):
    """Empty pixels between two masks (Chebyshev), 0 when they touch or overlap, capped at limit."""
    grown = a.copy()
    for d in range(limit + 1):
        if (grown & b).any():
            return max(d - 1, 0)
        g = grown.copy()
        g[1:, :] |= grown[:-1, :]; g[:-1, :] |= grown[1:, :]
        grown = g.copy()
        grown[:, 1:] |= g[:, :-1]; grown[:, :-1] |= g[:, 1:]
    return limit


def build(parts, spec):
    """Return {name: mask} of every part as placed in this frame."""
    assert set(spec) <= set(parts) - {"slope"}, f"unknown or fixed part in {spec}"
    placed = {}
    for name, m in parts.items():
        bx, by = spec.get(name, (0, 0))
        placed[name] = shift(m, bx * B, by * B)
    return placed


def to_image(mask):
    a = np.zeros(mask.shape + (4,), dtype=np.uint8)
    a[mask] = INK
    return Image.fromarray(a)


def sheet(masks, path):
    n, pad, lab = len(masks), 16, 14
    W = pad + n * (256 + pad)
    rows_y = [pad + lab, pad + lab + 256 + pad + lab, pad + lab + 256 + pad + lab + 48 + pad + lab]
    H = rows_y[2] + 256 + pad
    im = Image.new("RGBA", (W, H), BG)
    d = ImageDraw.Draw(im)
    grey, ghost, added = (150, 150, 150, 255), (205, 203, 196, 255), (214, 84, 40, 255)
    d.text((pad, rows_y[0] - lab), f"landslide - {n} frames at 256 px - {MS} ms per frame", fill=(60, 60, 60, 255))
    d.text((pad, rows_y[1] - lab), "48 px  (left: area-averaged, right: nearest-neighbour)", fill=(60, 60, 60, 255))
    d.text((pad, rows_y[2] - lab), "onion skin on frame 0:  grey = left empty,  orange = newly filled,  ink = unchanged",
           fill=(60, 60, 60, 255))
    for i, m in enumerate(masks):
        x = pad + i * (256 + pad)
        fr = to_image(m)
        im.alpha_composite(fr, (x, rows_y[0]))
        d.rectangle([x - 1, rows_y[0] - 1, x + 256, rows_y[0] + 256], outline=grey)
        d.text((x + 3, rows_y[0] + 2), f"f{i}", fill=(120, 120, 120, 255))
        im.alpha_composite(fr.resize((48, 48), Image.BOX), (x + 64, rows_y[1]))
        im.alpha_composite(fr.resize((48, 48), Image.NEAREST), (x + 144, rows_y[1]))
        onion = np.zeros((256, 256, 4), dtype=np.uint8)
        onion[masks[0] & ~m] = ghost
        onion[m & masks[0]] = INK
        onion[m & ~masks[0]] = added
        im.alpha_composite(Image.fromarray(onion), (x, rows_y[2]))
        d.rectangle([x - 1, rows_y[2] - 1, x + 256, rows_y[2] + 256], outline=grey)
    im.convert("RGB").save(path)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    src = load_mask()
    parts = name_parts(src)
    sx0, sy0, sx1, sy1 = bbox(src)
    masks, report = [], []
    for i, spec in enumerate(FRAMES):
        placed = build(parts, spec)
        names = list(placed)
        worst = min(((gap(placed[a], placed[b]), a, b) for k, a in enumerate(names) for b in names[k + 1:]))
        assert worst[0] >= MIN_GAP, f"frame {i}: parts too close {worst}"
        m = np.zeros_like(src)
        for p in placed.values():
            m |= p
        assert int(m.sum()) == sum(int(p.sum()) for p in placed.values()), f"frame {i}: parts overlap"
        x0, y0, x1, y1 = bbox(m)
        assert x0 >= sx0 and y0 >= sy0 and x1 <= sx1 and y1 <= sy1, f"frame {i}: outside source margin {bbox(m)}"
        masks.append(m)
        report.append({"frame": i, "changed_px_vs_f0": int((m != src).sum()),
                       "bbox_x0_y0_x1_y1_inclusive": [x0, y0, x1 - 1, y1 - 1],
                       "tightest_gap_px": list(worst), "ink_px": int(m.sum())})

    for i, m in enumerate(masks):
        to_image(m).save(OUT / f"landslide_f{i}.png")
    strip = Image.new("RGBA", (256 * len(masks), 256), (0, 0, 0, 0))
    for i, m in enumerate(masks):
        strip.paste(to_image(m), (256 * i, 0))
    strip.save(OUT / "landslide_strip.png")
    (OUT / "landslide.json").write_text(json.dumps({
        "frames": len(masks), "ms": [MS] * len(masks),
        "block": "no single grid shared by the whole icon; block = 7 px in x and y, the slope's stair "
                 "tread and riser (slope lines near x = 6 + 7k, y = 2 + 7k, 1-2 px jitter; median spacing "
                 "of merged x cut lines 7 px); boulders have their own phase and about 7.2-7.6 px pitch; "
                 "source debris bits are 11 x 11 px. Every move is a rigid shift of a whole source part by "
                 "one 7 px block per frame; nothing is added or removed",
    }, indent=2) + "\n", encoding="utf-8")
    sheet(masks, OUT / "landslide_sheet.png")

    # ---- self-checks, read back from the files that were written ----
    src_rgba = np.array(Image.open(SRC).convert("RGBA"))
    files = [np.array(Image.open(OUT / f"landslide_f{i}.png")) for i in range(len(masks))]
    colours = sorted({tuple(int(v) for v in c) for a in files for c in np.unique(a.reshape(-1, 4), axis=0)})
    strip_a = np.array(Image.open(OUT / "landslide_strip.png"))
    print("frame0_identical_to_source:", bool(files[0].shape == src_rgba.shape and (files[0] == src_rgba).all()))
    print("colours_in_all_frames:", colours)
    print("strip_matches_frames:", all((strip_a[:, 256 * i:256 * (i + 1)] == a).all() for i, a in enumerate(files)),
          strip_a.shape)
    print("source_bbox_inclusive:", [sx0, sy0, sx1 - 1, sy1 - 1])
    for r in report:
        print(r)
    # how much of the motion survives at 48 px: area-averaged frames, pixels whose alpha moved by > 25 %
    small = [np.array(Image.open(OUT / f"landslide_f{i}.png").resize((48, 48), Image.BOX))[:, :, 3].astype(int)
             for i in range(len(masks))]
    steps = []
    for i in range(len(small)):
        j = (i + 1) % len(small)
        steps.append(int((masks[i] != masks[j]).sum()))
        print(f"step f{i}->f{j}: 256px changed {steps[-1]} | 48px pixels changing by >25% alpha:",
              int((abs(small[i] - small[j]) > 64).sum()))
    print("biggest step / smallest step: %.2f" % (max(steps) / min(steps)))
    assert max(steps) <= 1.25 * min(steps), "the loop has a step that is much bigger than the others"
    assert all(int(m.sum()) == int(src.sum()) for m in masks), "rigid moves must keep the ink count"


if __name__ == "__main__":
    main()
