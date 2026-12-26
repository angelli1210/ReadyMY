"""Copy the animation frames into the app and write one <animation-list> per sprite.

Kenyalang: open (the original sprite) for most of the cycle, then half, closed, half (one 0.3 s blink).
Disaster icons: frame 0 is the original px_icon_<key>.png; frames 1..n-1 are added.
Run from the repo root: uv run --with pillow python design/anim-assets/src/export_to_app.py
"""
import json, os
from PIL import Image

REPO = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..', '..'))
ASSETS = os.path.join(REPO, 'design', 'anim-assets')
RES = os.path.join(REPO, 'app', 'src', 'main', 'res')
NODPI = os.path.join(RES, 'drawable-nodpi')
STEP = 70  # ms per blink step, the app's 14 fps pixel step

# sprite, blink period in ms (slightly different so birds on one screen never blink together)
BUDDIES = {'buddy_baby': 4200, 'buddy_youth': 4700, 'buddy_adult': 3900, 'buddy_ranger': 5100,
           'pose_waving': 4400, 'pose_reading': 4900, 'pose_thumbs_up': 4100}
ICONS = ['fire', 'flood', 'earthquake', 'haze', 'landslide']


def animation_list(path, items):
    lines = ['<?xml version="1.0" encoding="utf-8"?>',
             '<animation-list xmlns:android="http://schemas.android.com/apk/res/android" android:oneshot="false">']
    lines += [f'    <item android:drawable="@drawable/{d}" android:duration="{ms}" />' for d, ms in items]
    lines.append('</animation-list>')
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(lines) + '\n')


for name, period in BUDDIES.items():
    for state in ('half', 'closed'):
        im = Image.open(os.path.join(ASSETS, 'blink', f'{name}_{state}.png')).convert('RGBA')
        im.save(os.path.join(NODPI, f'{name}_{state}.webp'), lossless=True, quality=100, method=6)
    animation_list(os.path.join(RES, 'drawable', f'anim_{name}.xml'),
                   [(name, period - 4 * STEP), (f'{name}_half', STEP), (f'{name}_closed', 2 * STEP), (f'{name}_half', STEP)])

for key in ICONS:
    meta = json.load(open(os.path.join(ASSETS, 'icons', f'{key}.json'), encoding='utf-8'))
    src = Image.open(os.path.join(NODPI, f'px_icon_{key}.png')).convert('RGBA')
    assert Image.open(os.path.join(ASSETS, 'icons', f'{key}_f0.png')).convert('RGBA').tobytes() == src.tobytes(), key
    items = [(f'px_icon_{key}', meta['ms'][0])]
    for i in range(1, meta['frames']):
        Image.open(os.path.join(ASSETS, 'icons', f'{key}_f{i}.png')).convert('RGBA').save(
            os.path.join(NODPI, f'px_icon_{key}_{i}.png'), optimize=True)
        items.append((f'px_icon_{key}_{i}', meta['ms'][i]))
    animation_list(os.path.join(RES, 'drawable', f'anim_icon_{key}.xml'), items)

print('ok')
