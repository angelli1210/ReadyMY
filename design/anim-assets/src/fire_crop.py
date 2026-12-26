"""Debug: the edited region (tips and cut-out top) of every frame at 4x, to look for stray pixels."""
from pathlib import Path
from PIL import Image
ROOT = Path(__file__).resolve().parents[3]
ICONS = ROOT / "design" / "anim-assets" / "icons"
frames = [Image.open(p).convert("RGBA") for p in sorted(ICONS.glob("fire_f*.png"))]
box = (84, 0, 212, 144)
w, h = (box[2] - box[0]) * 4, (box[3] - box[1]) * 4
out = Image.new("RGBA", (10 + 2 * (w + 10), 10 + ((len(frames) + 1) // 2) * (h + 10)), (245, 241, 230, 255))
for i, f in enumerate(frames):
    out.alpha_composite(f.crop(box).resize((w, h), Image.NEAREST), (10 + (i % 2) * (w + 10), 10 + (i // 2) * (h + 10)))
out.convert("RGB").save(ROOT / "design" / "anim-assets" / "debug" / "fire_crop4.png")
print(out.size)
