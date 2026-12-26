"""Debug viewer: upscale a 256 px two-colour icon with a ruler so blocks can be read off.
usage: landslide_view.py <in.png> <out.png> [scale] [x0 y0 x1 y1]"""
import sys
from PIL import Image, ImageDraw

src, out = sys.argv[1], sys.argv[2]
s = int(sys.argv[3]) if len(sys.argv) > 3 else 4
box = tuple(int(v) for v in sys.argv[4:8]) if len(sys.argv) > 7 else (0, 0, 256, 256)
im = Image.open(src).convert("RGBA").crop(box)
w, h = im.size
pad = 26
bg = Image.new("RGBA", (w * s + pad, h * s + pad), (245, 241, 230, 255))
big = im.resize((w * s, h * s), Image.NEAREST)
bg.alpha_composite(big, (pad, pad))
d = ImageDraw.Draw(bg)
for x in range(box[0], box[2] + 1):
    if x % 10 == 0:
        X = pad + (x - box[0]) * s
        d.line([(X, pad - 6), (X, h * s + pad)], fill=(200, 60, 60, 255) if x % 50 == 0 else (190, 190, 190, 255))
        d.text((X + 1, 2), str(x), fill=(0, 0, 0, 255))
for y in range(box[1], box[3] + 1):
    if y % 10 == 0:
        Y = pad + (y - box[1]) * s
        d.line([(pad - 6, Y), (w * s + pad, Y)], fill=(200, 60, 60, 255) if y % 50 == 0 else (190, 190, 190, 255))
        d.text((1, Y + 1), str(y), fill=(0, 0, 0, 255))
bg.convert("RGB").save(out)
print(out, bg.size)
