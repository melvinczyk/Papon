#!/usr/bin/env python3.11
"""The gold cracks his song opens in him (2026-12-23, the serenade): from his strumming hand up the arm, across his front and round him.

  textures/entity/papon_cracks_0..9.png    papon_boss's own sheet, everything clear but the cracks; each frame further than the last
                                           (client/BossRenderer draws them additively, one frame melting into the next)
A crack is the border between two cells of a 3D Voronoi pattern through his body at rest, so it runs on round his corners.

  python3.11 tools/gen_cracks.py      (after gen_vendor.py)"""
import json
import math
import os

import numpy as np
from PIL import Image

from geo_util import ASSETS, faces

FRAMES = 10
SKIN = {'body', 'arm_r_mesh', 'arm_l_mesh', 'fore_r', 'fore_l', 'leg_r', 'leg_l'}
FIST, SHOULDER = np.array([-10, 4.5, 0]), np.array([-8, 11, 0])
GUITAR = np.array([-7, 7, -8.])          # where the hand meets his front, over the strings
CELL = 5.2


def reach(name, p):
    """How far along the way from his strumming fist a point is (px)."""
    if name in ('fore_r', 'arm_r_mesh'):
        return np.linalg.norm(p - FIST)
    d = 7 + min(np.linalg.norm(p - SHOULDER), np.linalg.norm(p - GUITAR))
    if name in ('fore_l', 'arm_l_mesh'):
        return 7 + 15 + np.linalg.norm(p - np.array([8, 11, 0]))
    return d


def seeds():
    rng = np.random.default_rng(77)
    g = np.stack(np.meshgrid(*[np.arange(a, b, CELL) for a, b in ((-20, 21), (-8, 34), (-16, 17))], indexing='ij'), -1).reshape(-1, 3)
    return g + rng.uniform(-0.42, 0.42, g.shape) * CELL


def texels(cube):
    """Every texel of a cube: (x, y in the sheet, its place in the model at rest)."""
    o, s, uv = np.array(cube['origin']), np.array(cube['size']), cube['uv']
    if isinstance(uv, dict):
        rect = {k: (f['uv'][0], f['uv'][1], f['uv'][0] + f['uv_size'][0], f['uv'][1] + f['uv_size'][1]) for k, f in uv.items()}
    else:
        rect = faces(uv[0], uv[1], *[int(math.ceil(v)) for v in s])
    for f, (x0, y0, x1, y1) in rect.items():
        x0, y0, x1, y1 = (int(round(v)) for v in (x0, y0, x1, y1))
        for y in range(y0, y1):
            for x in range(x0, x1):
                a, b = (x + 0.5 - x0) / (x1 - x0), (y + 0.5 - y0) / (y1 - y0)
                # the front's left edge on the sheet is his right side (x < 0 in the file)
                q = {'north': (a, 1 - b, 0), 'south': (1 - a, 1 - b, 1), 'east': (0, 1 - b, 1 - a), 'west': (1, 1 - b, a),
                     'up': (a, 1, 1 - b), 'down': (a, 0, 1 - b)}[f]
                yield x, y, o + np.array(q) * s


def main():
    geo = json.load(open(os.path.join(ASSETS, 'geo/entity/papon_boss.geo.json')))['minecraft:geometry'][0]
    size = int(geo['description']['texture_width'])
    S = seeds()
    pts = []
    for b in geo['bones']:
        if b['name'] in SKIN:
            for c in b.get('cubes', []):
                for x, y, p in texels(c):
                    d = np.sort(np.linalg.norm(S - p, axis=1))[:2]
                    pts.append((x, y, d[1] - d[0], reach(b['name'], p)))
    far = max(p[3] for p in pts)
    out = []
    for i in range(FRAMES):
        im = np.zeros((size, size, 4), np.uint8)
        front = 2.0 + (far - 1.0) * ((i + 1) / FRAMES)
        for x, y, edge, d in pts:
            if d > front:
                continue
            young = max(0.0, 1 - (front - d) / 5)          # white hot where they are still running, wider where they are old
            w = 0.62 + 0.5 * min(1, (front - d) / 14)
            if edge < w:
                k = 1.0 - 0.35 * edge / w
                r, g, b = (255, 226, 150) if edge < w * 0.45 else (255, 168, 44)
                im[y, x] = (int(r * k), int(min(255, g + 60 * young) * k), int(min(255, b + 120 * young) * k), 255)
            elif edge < w * 2.1:                            # its light on the skin beside it
                im[y, x] = (92, 46, 6, 255)
        path = os.path.join(ASSETS, 'textures/entity/papon_cracks_%d.png' % i)
        # eyes() adds the sheet on: clear must be black
        im[im[..., 3] == 0] = (0, 0, 0, 0)
        Image.fromarray(im, 'RGBA').save(path)
        out.append(path)
    print(len(out), 'frames, reach', round(far, 1))


if __name__ == '__main__':
    main()
