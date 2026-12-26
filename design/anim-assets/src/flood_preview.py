"""Debug previews of the flood frames (not a deliverable): big 2x view and real-size views."""
from pathlib import Path
from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
ICONS = HERE.parent / "icons"
OUT = HERE / "_debug_flood"
OUT.mkdir(exist_ok=True)
BG = (245, 241, 230)
frames = [Image.open(ICONS / ("flood_f%d.png" % i)).convert("RGBA") for i in range(4)]


def flat(f):
    im = Image.new("RGB", f.size, BG)
    im.paste(f, (0, 0), f)
    return im


# 2x view, 2 x 2 grid
big = Image.new("RGB", (2 * 532, 2 * 532), (255, 255, 255))
for i, f in enumerate(frames):
    big.paste(flat(f).resize((512, 512), Image.NEAREST), (10 + (i % 2) * 532, 10 + (i // 2) * 532))
big.save(OUT / "big.png")

# real display sizes, each then blown up with nearest so the device pixels can be judged
rows = [(48, Image.BOX, 6, "48 px box"), (48, Image.BILINEAR, 6, "48 px bilinear"),
        (48, Image.NEAREST, 6, "48 px nearest"), (120, Image.BOX, 2, "120 px box")]
W = 20 + 4 * 300
H = 20 + sum(s * k + 30 for s, _, k, _ in rows)
sm = Image.new("RGB", (W, H), (255, 255, 255))
d = ImageDraw.Draw(sm)
y = 10
for size, flt, k, label in rows:
    d.text((10, y), label + " (shown x%d)" % k, fill=(0, 0, 0))
    for i, f in enumerate(frames):
        t = flat(f).resize((size, size), flt).resize((size * k, size * k), Image.NEAREST)
        sm.paste(t, (10 + i * 300, y + 14))
    y += size * k + 30
sm.save(OUT / "small.png")
print(OUT / "big.png", OUT / "small.png")
