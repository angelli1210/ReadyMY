"""Review sheets for the fire frames (debug only, not a deliverable).

  debug/fire_review_big.png   : every frame at 2x (512 px), two per row
  debug/fire_review_small.png : every frame at 48 / 72 / 120 px (smooth and nearest), plus the 48 px
                                versions magnified 5x so the changes can be judged
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
ICONS = ROOT / "design" / "anim-assets" / "icons"
OUT = ROOT / "design" / "anim-assets" / "debug"
OUT.mkdir(parents=True, exist_ok=True)
BG = (245, 241, 230, 255)
CHIP = (255, 255, 255, 255)

frames = [Image.open(p).convert("RGBA") for p in sorted(ICONS.glob("fire_f*.png"))]
n = len(frames)

big = Image.new("RGBA", (2 * 532, ((n + 1) // 2) * 532), BG)
for i, f in enumerate(frames):
    big.alpha_composite(f.resize((512, 512), Image.NEAREST), (10 + (i % 2) * 532, 10 + (i // 2) * 532))
big.convert("RGB").save(OUT / "fire_review_big.png")

rows = [(48, Image.LANCZOS, 1), (48, Image.NEAREST, 1), (72, Image.LANCZOS, 1), (120, Image.LANCZOS, 1),
        (48, Image.LANCZOS, 5), (48, Image.NEAREST, 5)]
w = 10 + n * 260
h = 10 + sum(s * m + 10 for s, _, m in rows)
small = Image.new("RGBA", (w, h), BG)
y = 10
for s, flt, m in rows:
    for i, f in enumerate(frames):
        t = Image.new("RGBA", (s, s), CHIP)
        t.alpha_composite(f.resize((s, s), flt))
        small.alpha_composite(t.resize((s * m, s * m), Image.NEAREST), (10 + i * 260, y))
    y += s * m + 10
small.convert("RGB").save(OUT / "fire_review_small.png")
print("ok", n)
