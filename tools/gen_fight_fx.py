#!/usr/bin/env python3
"""The pictures of the fight's own effects (client/BladeTrail): the wake of a blade and the glint that warns of it. In grey: the game colours them.
  textures/effect/blade_trail.png  64x16: left is where the blade is, right is where it was; top is the edge, bottom the handle
  textures/effect/glint.png        32x32: a star of light, four long points and four short
python3.11 tools/gen_fight_fx.py"""
import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/papon/textures/effect')


def trail():
    r, w, h = np.random.default_rng(4), 64, 16
    px = np.zeros((h, w, 4), np.uint8)
    # strands: a few rows each, of their own length and strength, so that it tears off in ribbons and not in a smear
    long, lit = np.zeros(h), np.zeros(h)
    y = 0
    while y < h:
        n = 2 if y == 0 else int(r.integers(1, 4))
        long[y:y + n], lit[y:y + n] = (1, 1) if y == 0 else (r.uniform(.45, .95), r.uniform(.5, .95))
        y += n
    for y in range(h):
        v = y / (h - 1)
        for x in range(w):
            u = x / (w - 1) / max(.1, long[y] * (1 - .5 * v))
            a = (1 if y < 2 else (.86 - .62 * v) * lit[y]) * max(0, 1 - u) ** .7
            k = a * 5
            step = np.floor(k) + (1 if k % 1 > .5 + (.22 if (x // 2 + y) % 2 else -.22) else 0)       # (five steps, a thin strip of dither where two meet)
            tone = 255 if y < 2 else 246 - 22 * int(3 * v)
            px[y, x] = (tone, tone, tone, int(255 * min(1, step / 5)))
    px[px[..., 3] == 0, :3] = 255
    Image.fromarray(px).save(os.path.join(OUT, 'blade_trail.png'))


def glint():
    n = 32
    c = (n - 1) / 2
    px = np.zeros((n, n, 4), np.uint8)
    for y in range(n):
        for x in range(n):
            dx, dy = abs(x - c), abs(y - c)
            far, off = max(dx, dy), min(dx, dy)
            ray = 1 if off <= .5 + 2.6 * (1 - far / 15.5) ** 2.4 and far <= 15.5 else 0
            diag = 1 if abs(dx - dy) < 1 and far <= 5.5 else 0
            d = np.hypot(dx, dy)
            core = d < 3.4
            halo = max(0, 1 - d / 11) ** 2 * .42
            a, tone = 0, 255
            if core or ray and far < 9:
                a = 1
            elif ray:
                a, tone = .85 if far < 13 else .6, 232
            elif diag:
                a, tone = .8, 236
            elif halo > .05:
                a, tone = np.floor(halo * 8 + .5) / 8, 214
            px[y, x] = (tone, tone, tone, int(255 * a))
    px[px[..., 3] == 0, :3] = 255
    Image.fromarray(px).save(os.path.join(OUT, 'glint.png'))


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    trail()
    glint()
