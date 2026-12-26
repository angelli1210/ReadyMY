"""Independent check of the blink deliverables, reading only the files on disk.
For every sprite: frame size/mode, pixels differing from the original outside the box (must be 0),
alpha unchanged, patch == crop of frame, edited pixels keep the sprite's 2x2 pixel grid,
no bright highlight pixel left on the eye, half != closed.
"""
import json
import sys
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
SRC = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
OUT = ROOT / "design" / "anim-assets" / "blink"
meta = json.loads((OUT / "blink.json").read_text(encoding="utf-8"))
ok = True
for n, m in meta.items():
    orig_im = Image.open(SRC / f"{n}.webp").convert("RGBA")
    orig = np.asarray(orig_im)
    x, y, w, h = m["box"]
    assert m["size"] == [orig.shape[1], orig.shape[0]], "size in json"
    line = [f"{n}: size {m['size']} box {m['box']}"]
    frames = {}
    for key in ("half", "closed"):
        im = Image.open(OUT / f"{n}_{key}.png")
        assert im.mode == "RGBA" and im.format == "PNG" and im.size == orig_im.size, (im.mode, im.size)
        f = np.asarray(im)
        frames[key] = f
        diff = (f != orig).any(axis=2)
        inside = np.zeros_like(diff)
        inside[y:y + h, x:x + w] = True
        outside = int((diff & ~inside).sum())
        patch = Image.open(OUT / f"{n}_patch_{key}.png")
        assert patch.mode == "RGBA" and patch.size == (w, h), patch.size
        patch_ok = bool((np.asarray(patch) == f[y:y + h, x:x + w]).all())
        alpha_same = bool((f[..., 3] == orig[..., 3]).all())
        box = f[y:y + h, x:x + w].astype(int)
        grid_ok = x % 2 == 0 and y % 2 == 0 and bool(
            (box.reshape(h // 2, 2, w // 2, 2, 4) == box[::2, ::2].reshape(h // 2, 1, w // 2, 1, 4)).all())
        lum = 0.299 * box[..., 0] + 0.587 * box[..., 1] + 0.114 * box[..., 2]
        ob = orig[y:y + h, x:x + w].astype(int)
        olum = 0.299 * ob[..., 0] + 0.587 * ob[..., 1] + 0.114 * ob[..., 2]
        # bright pixels in the box that are not already non-eye bright pixels (beak yellow) in the original
        bright_new = int(((lum > 110) & diff[y:y + h, x:x + w]).sum())
        bright_eye_left = int(((lum > 110) & (olum > 150) & (np.ptp(ob[..., :3], axis=2) < 40)).sum())
        line.append(f"  {key}: outside-box diff px = {outside}, changed px in box = {int((diff & inside).sum())}, "
                    f"alpha same = {alpha_same}, patch==crop = {patch_ok}, 2x2 grid kept = {grid_ok}, "
                    f"white highlight px left = {bright_eye_left}, new bright px = {bright_new}")
        ok &= outside == 0 and alpha_same and patch_ok and grid_ok and bright_eye_left == 0 and bright_new == 0
    assert (frames["half"] != frames["closed"]).any()
    print("\n".join(line))
for extra in ("blink_sheet.png", "blink_small.png"):
    im = Image.open(OUT / extra)
    print(extra, im.size, im.mode)
print("ALL OK" if ok else "FAILED")
sys.exit(0 if ok else 1)
