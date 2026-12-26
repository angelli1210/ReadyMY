"""Tiny numpy-only image helpers for blink_make.py (labelling, hole fill, dilation, blur)."""
import numpy as np


def label(mask):
    """4-connected component labelling. Returns (labels, count)."""
    h, w = mask.shape
    lab = np.zeros((h, w), np.int32)
    k = 0
    for sy, sx in zip(*np.nonzero(mask)):
        if lab[sy, sx]:
            continue
        k += 1
        stack = [(sy, sx)]
        lab[sy, sx] = k
        while stack:
            y, x = stack.pop()
            for ny, nx in ((y - 1, x), (y + 1, x), (y, x - 1), (y, x + 1)):
                if 0 <= ny < h and 0 <= nx < w and mask[ny, nx] and not lab[ny, nx]:
                    lab[ny, nx] = k
                    stack.append((ny, nx))
    return lab, k


def fill_holes(mask):
    """Fill every background region that does not touch the array border."""
    pad = np.pad(~mask, 1, constant_values=True)
    lab, _ = label(pad)
    return ~(lab == lab[0, 0])[1:-1, 1:-1]


def dilate(mask, r):
    """Dilate with a disc of radius r (pixels)."""
    out = np.zeros_like(mask)
    h, w = mask.shape
    for dy in range(-r, r + 1):
        for dx in range(-r, r + 1):
            if dx * dx + dy * dy > r * r + r:
                continue
            ys0, ys1 = max(0, dy), min(h, h + dy)
            xs0, xs1 = max(0, dx), min(w, w + dx)
            out[ys0:ys1, xs0:xs1] |= mask[ys0 - dy:ys1 - dy, xs0 - dx:xs1 - dx]
    return out


def gauss_blur(a, sigma):
    """Separable Gaussian blur with edge replication. a: float array HxW or HxWxC."""
    if sigma <= 0:
        return a.copy()
    r = max(1, int(np.ceil(sigma * 3)))
    k = np.exp(-0.5 * (np.arange(-r, r + 1) / sigma) ** 2)
    k /= k.sum()
    out = a.astype(np.float64)
    for ax in (0, 1):
        pad = [(0, 0)] * out.ndim
        pad[ax] = (r, r)
        p = np.pad(out, pad, mode="edge")
        acc = np.zeros_like(out)
        for i, kv in enumerate(k):
            sl = [slice(None)] * out.ndim
            sl[ax] = slice(i, i + out.shape[ax])
            acc += kv * p[tuple(sl)]
        out = acc
    return out
