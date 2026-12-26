"""Working view only: 5x zoom of the cloud's upper half for every frame, to judge the step profile."""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ICONS = ROOT / "anim-assets" / "icons"
WORK = ROOT / "anim-assets" / "work"
Z = 5
box = (0, 15, 256, 125)
w, h = (box[2] - box[0]) * Z, (box[3] - box[1]) * Z
out = Image.new("RGB", (w * 2 + 10, h * 2 + 10), (245, 241, 230))
for i in range(4):
    f = Image.open(ICONS / f"haze_f{i}.png").convert("RGBA").crop(box).resize((w, h), Image.NEAREST)
    out.paste(f, ((i % 2) * (w + 10), (i // 2) * (h + 10)), f)
out.save(WORK / "haze_cloud_zoom.png")
