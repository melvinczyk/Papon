"""Scene 5's memories (tools/tale_props/src/model.py) into the game: meshes/finale_tale_*.json, their textures, and the smoke they stand in (textures/entity/tale_smoke.png).
python3.11 tools/gen_tale_props.py [sheet.png]"""
import os
import subprocess
import sys

import numpy as np
from PIL import Image

import gen_finale_props as G

W, H = 256, 96


def smoke():
    """A bank of it, 1/8 block to a texel, that closes on itself left to right: rolled heads lit from the top left, in six flat tones; thick at the foot, torn at the top."""
    r = np.random.default_rng(7)
    tone, a = np.zeros((H, W)), np.zeros((H, W))
    ys, xs = np.mgrid[0:H, 0:W].astype(float)
    puffs = []
    for k in range(230):
        y = H - 4 - abs(r.normal(0, 0.42)) * H
        size = r.uniform(5, 13) * (1.25 - 0.6 * (H - y) / H)
        puffs.append((r.uniform(0, W), y, size))
    puffs.sort(key=lambda p: p[1])                        # the lower, the nearer
    for x, y, s in puffs:
        dx, dy = (xs - x + W / 2) % W - W / 2, ys - y
        d = np.hypot(dx, dy * 1.15) / s
        rag = 0.10 * np.sin(np.arctan2(dy, dx) * 5 + x) + 0.05 * np.sin(np.arctan2(dy, dx) * 9 + y)
        on = d < 1 + rag
        z = np.sqrt(np.clip(1 - (d / 1.15) ** 2, 0, 1))
        lit = 0.5 + 0.34 * (-dx - 1.4 * dy) / s * 0.62 + 0.12 * z
        tone[on] = lit[on]
        a[on] = 1
    high = (H - ys) / H
    cells = r.random((H // 3 + 1, W // 3 + 1))
    torn = cells[(ys // 3).astype(int), (xs // 3).astype(int)]
    a[(high > 0.62) & (torn < (high - 0.62) * 2.6)] = 0
    n = 6
    idx = np.clip(np.floor(tone * n + (((xs + ys) % 2) - 0.5) * 0.28), 0, n - 1).astype(int)
    pal = np.array([[70, 56, 84], [92, 76, 104], [116, 98, 124], [142, 122, 144], [168, 148, 164], [194, 176, 184]])
    im = np.zeros((H, W, 4), np.uint8)
    im[..., :3] = pal[idx]
    im[..., 3] = (a * np.where(high > 0.75, 150, np.where(high > 0.55, 200, 235))).astype(np.uint8)
    im[a == 0] = 0
    Image.fromarray(im).save(os.path.join(G.ASSETS, 'textures/entity/tale_smoke.png'), optimize=True)


def main():
    m = G.load('tale_props/src')
    for name, make in m.PROPS.items():
        print(name, '%d faces, %d px' % G.export(name, make()))
    print('windows:', ', '.join('{%gF, %gF, %gF}' % tuple(round(v, 1) for v in w) for w in m.CITY))
    smoke()
    if len(sys.argv) > 1:
        subprocess.run([sys.executable, os.path.join(G.HERE, 'finale_props/look.py'), sys.argv[1], 'size=420x420', 'cols=4', 'tale_ignis:-24,8', 'tale_arm:-60,10', 'tale_blade:-60,20', 'tale_warrior:160,8', 'tale_throne:-24,14', 'tale_moctezuma:-24,8',
                        'tale_captain:-50,8', 'tale_rider:40,8', 'tale_tower:-24,8', 'tale_leaf:-24,8', 'tale_city:-14,10', 'tale_stela:-24,8', 'tale_potato:0,0', 'tale_coupon:0,0'], check=True)


if __name__ == '__main__':
    main()
