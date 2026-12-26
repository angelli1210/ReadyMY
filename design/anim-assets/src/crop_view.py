"""Crop a region of an image and save it enlarged (nearest neighbour), for looking at detail.
Run:  uv run --with pillow python crop_view.py <in.png> <out.png> x0 y0 x1 y1 [scale]"""
import sys
from PIL import Image

src, dst = sys.argv[1], sys.argv[2]
x0, y0, x1, y1 = (int(v) for v in sys.argv[3:7])
z = int(sys.argv[7]) if len(sys.argv) > 7 else 1
im = Image.open(src).crop((x0, y0, x1, y1))
im.resize((im.width * z, im.height * z), Image.NEAREST).save(dst)
