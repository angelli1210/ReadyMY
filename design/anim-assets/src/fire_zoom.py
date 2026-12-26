"""Debug view: fire.png at 4x on a light background with a ruler every 10 px, to read the lattice by eye."""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]
OUT = ROOT / "design" / "anim-assets" / "debug"
OUT.mkdir(parents=True, exist_ok=True)
S = 4
im = Image.open(ROOT / "design" / "icons" / "fire.png").convert("RGBA")
big = Image.new("RGBA", (256 * S + 40, 256 * S + 40), (245, 241, 230, 255))
big.alpha_composite(im.resize((256 * S, 256 * S), Image.NEAREST), (40, 40))
d = ImageDraw.Draw(big)
for v in range(0, 256, 10):
    d.line([(40 + v * S, 30), (40 + v * S, 40)], fill=(200, 0, 0, 255))
    d.line([(30, 40 + v * S), (40, 40 + v * S)], fill=(200, 0, 0, 255))
    if v % 20 == 0:
        d.text((40 + v * S + 2, 2), str(v), fill=(0, 0, 0, 255))
        d.text((2, 40 + v * S + 2), str(v), fill=(0, 0, 0, 255))
big.save(OUT / "fire_zoom4.png")
