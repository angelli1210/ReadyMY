"""Debug preview: the frames as the chip shows them (48 px and 96 px, area-averaged), blown up
with nearest-neighbour so the surviving motion can be judged by eye. Bottom row: what changes
between each frame and the next (red). usage: landslide_preview48.py <out.png>"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image

ICONS = Path(__file__).resolve().parents[1] / "icons"
BG = (245, 241, 230, 255)
frames = [Image.open(p).convert("RGBA") for p in sorted(ICONS.glob("landslide_f*.png"))]
n = len(frames)


def shown(fr, size):
    bg = Image.new("RGBA", (size, size), BG)
    bg.alpha_composite(fr.resize((size, size), Image.BOX))
    return bg


Z, pad = 6, 12
cell = 48 * Z
sheet = Image.new("RGBA", (pad + n * (cell + pad), pad + 3 * (cell + pad)), (255, 255, 255, 255))
for i, fr in enumerate(frames):
    x = pad + i * (cell + pad)
    sheet.paste(shown(fr, 48).resize((cell, cell), Image.NEAREST), (x, pad))
    sheet.paste(shown(fr, 96).resize((cell, cell), Image.NEAREST), (x, pad + cell + pad))
    a = np.array(shown(fr, 48)).astype(int)
    b = np.array(shown(frames[(i + 1) % n], 48)).astype(int)
    diff = np.abs(a - b)[:, :, :3].max(axis=2)
    out = np.array(shown(fr, 48))
    out[diff > 40] = (220, 50, 40, 255)
    sheet.paste(Image.fromarray(out, "RGBA").resize((cell, cell), Image.NEAREST), (x, pad + 2 * (cell + pad)))
sheet.convert("RGB").save(sys.argv[1])
print(sys.argv[1], sheet.size)
