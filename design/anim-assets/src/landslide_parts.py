"""Split landslide.png into connected parts (8-connected) and print each part's bbox.
Imported by landslide_anim.py; run directly to print the parts."""
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
SRC = ROOT / "design" / "icons" / "landslide.png"
INK = (11, 42, 107, 255)


def load_mask(path=SRC):
    a = np.array(Image.open(path).convert("RGBA"))
    return a[:, :, 3] > 0


def components(mask):
    """8-connected flood fill. Returns list of boolean masks, largest first."""
    h, w = mask.shape
    seen = np.zeros_like(mask)
    out = []
    for y0 in range(h):
        for x0 in range(w):
            if mask[y0, x0] and not seen[y0, x0]:
                stack = [(y0, x0)]
                seen[y0, x0] = True
                m = np.zeros_like(mask)
                while stack:
                    y, x = stack.pop()
                    m[y, x] = True
                    for dy in (-1, 0, 1):
                        for dx in (-1, 0, 1):
                            yy, xx = y + dy, x + dx
                            if 0 <= yy < h and 0 <= xx < w and mask[yy, xx] and not seen[yy, xx]:
                                seen[yy, xx] = True
                                stack.append((yy, xx))
                out.append(m)
    out.sort(key=lambda m: -int(m.sum()))
    return out


def bbox(m):
    yy, xx = np.nonzero(m)
    return int(xx.min()), int(yy.min()), int(xx.max()) + 1, int(yy.max()) + 1  # x0,y0,x1,y1 (exclusive)


if __name__ == "__main__":
    mask = load_mask()
    for i, m in enumerate(components(mask)):
        print(i, "px", int(m.sum()), "bbox", bbox(m))
    # slope surface: for each row, rightmost ink x of the biggest part
    slope = components(mask)[0]
    print("slope right edge per 7-px row band:")
    for y in range(23, 234, 7):
        xs = np.nonzero(slope[y + 3])[0]
        print("  y", y + 3, "right", int(xs.max()) + 1 if len(xs) else None)
