"""Scene 8's Papon (boss/ShopScene) and the vendor he stays as: his ghost, with his hat and his apron on. The blue is the finale's (gen_finale_ghost.RAMP); his own pixels in it, what
he wears a step paler so that it still reads as cloth; see-through toward the bottom, where there are no legs.
  python3.11 tools/gen_chef_ghost.py      -> textures/entity/{papon_boss,taco_vendor}_ghost.png (+ the glint of his eyes: papon_boss_ghost_glowmask.png)"""
import json
import os

import numpy as np
from PIL import Image

from gen_finale_ghost import ASSETS, PUPIL, box_rects, ramp

WORN = ('toque', 'apron')


def ghost(name):
    g = json.load(open(os.path.join(ASSETS, 'geo/entity/%s.geo.json' % name)))['minecraft:geometry'][0]
    a = np.asarray(Image.open(os.path.join(ASSETS, 'textures/entity/%s.png' % name)).convert('RGBA')).astype(float)
    k = a.shape[1] // g['description']['texture_width']
    bones = {b['name']: b for b in g['bones']}
    lum = (0.30 * a[..., 0] + 0.55 * a[..., 1] + 0.15 * a[..., 2]) / 255

    def rects(bone):
        for c in bones.get(bone, {}).get('cubes', []):
            faces = box_rects(c) if isinstance(c['uv'], list) else {s: (min(q['uv'][0], q['uv'][0] + q['uv_size'][0]), min(q['uv'][1], q['uv'][1] + q['uv_size'][1]), *map(abs, q['uv_size'])) for s, q in c['uv'].items()}
            for side, r in faces.items():
                x, y, w, h = (int(round(v)) for v in r)
                yield side, slice(y * k, (y + h) * k), slice(x * k, (x + w) * k)
    body = np.zeros(lum.shape, bool)
    for _, ys, xs in rects('body'):
        body[ys, xs] = True
    lo, hi = np.percentile(lum[body], (4, 97))
    light = 0.40 + (lum - lo) / (hi - lo) * 0.42
    light = np.where(light < 0.40, 0.40 * np.clip(lum / max(lo, 1e-6), 0, 1) ** 1.3, light)
    out = np.zeros(a.shape)
    out[..., 3] = a[..., 3]
    cloth = np.zeros(lum.shape, bool)
    for b in WORN:
        for _, ys, xs in rects(b):
            cloth[ys, xs] = True
    # cloth: its own folds, high up in the blue
    c0, c1 = np.percentile(lum[cloth & (a[..., 3] > 0)], (3, 97))
    light = np.where(cloth, 0.62 + 0.36 * np.clip((lum - c0) / max(1e-6, c1 - c0), 0, 1), light)
    out[..., :3] = ramp(np.clip(light, 0, 1))
    for b in ('brow_r', 'brow_l'):
        for _, ys, xs in rects(b):
            out[ys, xs, :3] = (18, 34, 92)
    for b, rgb in (('teeth', (250, 254, 255)), ('mouth_in', (12, 20, 58)), ('tongue', (92, 120, 220))):
        for _, ys, xs in rects(b):
            out[ys, xs, :3] = rgb
    glow = np.zeros(a.shape)
    for b in ('eye_r', 'eye_l'):
        for side, ys, xs in rects(b):
            out[ys, xs, :3] = PUPIL
            if side == 'north':
                mid = xs.start + (xs.stop - xs.start) // 2
                out[ys.start:ys.start + k, mid:mid + k] = glow[ys.start:ys.start + k, mid:mid + k] = (255, 255, 255, 255)
    # nothing under his belt: the bottom third of him thins out, and there is no floor to him
    for side, ys, xs in rects('body'):
        if side == 'down':
            out[ys, xs, 3] = 0
        elif side != 'up':
            n = ys.stop - ys.start
            out[ys, xs, 3] *= (1 - 0.75 * np.clip((np.arange(n) / n - 0.66) / 0.34, 0, 1))[:, None]
    for _, ys, xs in rects('fraud_coupon'):                                # (the little one's: paper)
        out[ys, xs] = a[ys, xs]
    im = Image.fromarray(out.clip(0, 255).astype(np.uint8), 'RGBA')
    im.save(os.path.join(ASSETS, 'textures/entity/%s_ghost.png' % name))
    if name == 'papon_boss':
        Image.fromarray(glow.astype(np.uint8), 'RGBA').save(os.path.join(ASSETS, 'textures/entity/%s_ghost_glowmask.png' % name))
    print(name, 'body light %.2f..%.2f' % (lo, hi), 'cloth %.2f..%.2f' % (c0, c1))


if __name__ == '__main__':
    ghost('papon_boss')
    ghost('taco_vendor')
