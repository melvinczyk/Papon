#!/usr/bin/env python3
"""His ghost in the finale (docs/FINALE.md, Act I; 2026-12-17, the user: "make him like a ghostly blue color and have no legs because
he floats now"): papon_ascended without its legs, its props and its scar, a wisp of a tail where the legs were.

  python3.11 tools/gen_finale_ghost.py      -> geo/entity/finale_ghost.geo.json, textures/entity/finale_ghost.png

  torso > tail1 > tail2 > ... > tail5    the body running out into a tail, swaying behind him (tools/gen_finale_anims.py GB), fainter
                                         and more ragged to its tip
Texture: the Ascended one's own shading read as light and dark, painted in moonlit blues: navy in the lines (brows, lids, mouth), near
white where the gold shone. Its eyes get dark pupils with a glint (the Ascended form's are solid white: nothing to look, roll or wink
with). Drawn see-through and fully lit by client/FinaleActorRenderer.
"""
import json
import os
import random

import numpy as np
from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/papon')
KEEP = {'root', 'torso', 'body', 'brow_r', 'brow_l', 'arm_r', 'arm_r_mesh', 'fore_r', 'hand_r', 'arm_l', 'arm_l_mesh', 'fore_l', 'hand_l',
        'hair', 'wisps', 'sweat', 'blush', 'tears', 'mouth', 'lip_up', 'mouth_in', 'teeth', 'lip_low', 'tongue', 'eye_r', 'eye_l',
        'mouth_corner_r', 'mouth_corner_l', 'lid_r', 'lid_l'} | {'wing_%s%s' % (s, k) for s in 'rl' for k in ('', '2', '3', '4')}
# the tail: (width, height, top y) under the body's bottom (y 4), each hung from the one above
TAIL = [(14, 3, 4), (11, 3, 1), (8, 3, -2), (5, 3, -5), (2, 2, -8)]
TAIL_ALPHA = [0.92, 0.80, 0.64, 0.46, 0.30]
TAIL_V = 192                       # a free band of the atlas
# light -> colour
RAMP = [(0.0, (8, 14, 40)), (0.22, (26, 52, 126)), (0.5, (70, 140, 230)), (0.75, (140, 206, 255)), (1.0, (236, 251, 255))]
PUPIL, GLINT = (10, 18, 52), (255, 255, 255)


def ramp(l):
    xs = [p for p, _ in RAMP]
    return np.stack([np.interp(l, xs, [c[i] for _, c in RAMP]) for i in range(3)], -1)


def box_rects(c):
    (u, v), (w, h, d) = c['uv'], (int(round(s)) for s in c['size'])
    return {'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d), 'east': (u, v + d, d, h), 'north': (u + d, v + d, w, h),
            'west': (u + d + w, v + d, d, h), 'south': (u + 2 * d + w, v + d, w, h)}


def main():
    geo = json.load(open(os.path.join(ASSETS, 'geo/entity/papon_ascended.geo.json')))
    g = geo['minecraft:geometry'][0]
    g['description']['identifier'] = 'geometry.finale_ghost'
    g['bones'] = [b for b in g['bones'] if b['name'] in KEEP]
    parent, v = 'torso', TAIL_V
    tail = []
    for i, (w, h, top) in enumerate(TAIL):
        c = {'origin': [-w / 2, top - h, -w / 2], 'size': [w, h, w], 'uv': [0, v]}
        tail.append({'name': 'tail%d' % (i + 1), 'parent': parent, 'pivot': [0, top, 0], 'cubes': [c]})
        parent, v = 'tail%d' % (i + 1), v + w + h + 1
    g['bones'] += tail
    with open(os.path.join(ASSETS, 'geo/entity/finale_ghost.geo.json'), 'w', newline='\n') as f:
        json.dump(geo, f, separators=(',', ':'))

    im = Image.open(os.path.join(ASSETS, 'textures/entity/papon_ascended.png')).convert('RGBA')
    a = np.asarray(im).astype(float)
    k = im.width // g['description']['texture_width']
    lum = (0.30 * a[..., 0] + 0.55 * a[..., 1] + 0.15 * a[..., 2]) / 255
    bones = {b['name']: b for b in g['bones']}
    # the body's own range of light, stretched over the ramp's middle (so the pixels that made his face still do)
    body = np.zeros(lum.shape, bool)
    for x, y, w, h in box_rects(bones['body']['cubes'][0]).values():
        body[y * k:(y + h) * k, x * k:(x + w) * k] = True
    lo, hi = np.percentile(lum[body], (4, 97))
    l = 0.40 + (lum - lo) / (hi - lo) * 0.42
    l = np.where(l < 0.40, 0.40 * np.clip(lum / max(lo, 1e-6), 0, 1) ** 1.3, l)
    out = np.zeros(a.shape)
    out[..., :3] = ramp(np.clip(l, 0, 1))
    out[..., 3] = a[..., 3]
    r = random.Random(11)

    def rect(x, y, w, h, fn):
        for yy in range(y * k, (y + h) * k):
            for xx in range(x * k, (x + w) * k):
                out[yy, xx] = fn((xx - x * k) / max(1, w * k - 1), (yy - y * k) / max(1, h * k - 1), out[yy, xx])

    # the body fades a little to its bottom, where the tail begins
    for name, (x, y, w, h) in box_rects(bones['body']['cubes'][0]).items():
        if name not in ('up', 'down'):
            rect(x, y, w, h, lambda u, t, c: np.array([*(c[:3] * (1.06 - 0.16 * t)).clip(0, 255), c[3] * (1 - 0.08 * max(0, t - 0.6) / 0.4)]))
        elif name == 'down':
            rect(x, y, w, h, lambda u, t, c: np.array([40, 84, 170, 0]))      # open into the tail (no floor seen through him)
    # the brows, the lips and the lids' edges: strong dark lines (he acts with them)
    for name in ('brow_r', 'brow_l'):
        for c in bones[name]['cubes']:
            for x, y, w, h in box_rects(c).values():
                rect(x, y, w, h, lambda u, t, q: np.array([18, 34, 92, 255]))
    for name in ('teeth',):
        for c in bones[name]['cubes']:
            for x, y, w, h in box_rects(c).values():
                rect(x, y, w, h, lambda u, t, q: np.array([250, 254, 255, 255]))
    for name in ('mouth_in',):
        for c in bones[name]['cubes']:
            for x, y, w, h in box_rects(c).values():
                rect(x, y, w, h, lambda u, t, q: np.array([12, 20, 58, 255]))
    for name in ('tongue',):
        for c in bones[name]['cubes']:
            for x, y, w, h in box_rects(c).values():
                rect(x, y, w, h, lambda u, t, q: np.array([92, 120, 220, 255]))
    # his eyes: dark, a glint in the middle of the front
    for name in ('eye_r', 'eye_l'):
        for c in bones[name]['cubes']:
            for x, y, w, h in box_rects(c).values():
                rect(x, y, w, h, lambda u, t, q: np.array([*PUPIL, 255]))
            x, y, w, h = box_rects(c)['north']
            rect(x + w // 2, y, 1, h, lambda u, t, q: np.array([*GLINT, 255]))
    # the tail
    for i, b in enumerate(tail):
        w, h, _ = TAIL[i]
        for name, (x, y, fw, fh) in box_rects(b['cubes'][0]).items():
            def px(u, t, _, i=i, name=name):
                below = TAIL_ALPHA[i + 1] if i + 1 < len(TAIL_ALPHA) else 0.0
                al = TAIL_ALPHA[i] + (below - TAIL_ALPHA[i]) * t if name not in ('up', 'down') else 0.0
                if i >= 1 and name not in ('up', 'down') and t > 0.66 and r.random() < 0.18 + 0.09 * i:
                    al *= 0.35                                                     # ragged edges
                light = 0.62 - 0.05 * i + 0.10 * t + r.uniform(-0.05, 0.05)
                return np.array([*ramp(np.clip(light, 0, 1)), 255 * al])
            rect(x, y, fw, fh, px)
    Image.fromarray(out.clip(0, 255).astype(np.uint8), 'RGBA').save(os.path.join(ASSETS, 'textures/entity/finale_ghost.png'))
    print('finale_ghost: %d bones, body light %.2f..%.2f' % (len(g['bones']), lo, hi))


if __name__ == '__main__':
    main()
