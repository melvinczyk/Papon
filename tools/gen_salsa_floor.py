"""What lies on the ground in his kitchen (boss/Cocina, client/GroundPaint; 2026-12-26), 16 px to a block:

  textures/entity/fight/salsa_{red,green}{,_b}.png   Salsa roja, salsa verde: 24 blocks of it, by the same sums as boss/SalsaFloor.at (change both)
  textures/entity/fight/half.png                     ¡Orden lista!: his right of the ground round him, 12 blocks, white (the game colours it)
  textures/entity/fight/geyser.png                   a column of salsa, four moments of it; red above, green below

  python3.11 tools/gen_salsa_floor.py [--sheet out.png]
"""
import math
import os
import sys

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/papon/textures/entity/fight')
RED = ['#3a0a12', '#64101a', '#8f1a19', '#bb2a1c', '#dc4423', '#f56d35', '#ffa866']
GREEN = ['#1a2e14', '#34501a', '#587820', '#83a22a', '#adc63c', '#d3df60', '#f3f6ac']            # (tomatillo, not grass)
REACH, BAND, CUT = 12.0, (3.2, 7.0), (4, 6, 10)


def rgb(h): return [int(h[i:i + 2], 16) for i in (1, 3, 5)]


def noise(n, cell, seed):
    """Smooth noise, n px square, a lump every `cell` px, 0..1."""
    r = np.random.RandomState(seed)
    k = int(n / cell) + 3
    g = r.rand(k, k)
    p = np.arange(n) / cell
    i, f = p.astype(int), p % 1
    f = f * f * (3 - 2 * f)
    a = g[i][:, i] * (1 - f)[None, :] + g[i][:, i + 1] * f[None, :]
    b = g[i + 1][:, i] * (1 - f)[None, :] + g[i + 1][:, i + 1] * f[None, :]
    return a * (1 - f)[:, None] + b * f[:, None]


def field(other):
    """boss/SalsaFloor.at for every px: (which: 0 / 1 red / 2 green, px to the nearest edge of its piece)."""
    n = 384
    c = (np.arange(n) + .5) / 16 - 12
    x, z = np.meshgrid(c, c)
    r, a = np.hypot(x, z), np.arctan2(z, x)
    r = r + .30 * np.sin(3 * a + 1) + .22 * np.sin(7 * a + 2)
    a = a + (.16 * np.sin(1.3 * r) + .07 * np.sin(3.1 * r + 1)) * np.minimum(1, r / 3)
    band = np.where(r < BAND[0], 0, np.where(r < BAND[1], 1, 2))
    cut = np.array(CUT)[band]
    f = (a / (2 * math.pi) + 1) * cut
    which = np.where((np.floor(f).astype(int) + band + (1 if other else 0)) % 2 == 0, 1, 2)
    side = np.minimum(f % 1, 1 - f % 1) / cut * 2 * math.pi * np.maximum(r, .05)
    ring = np.minimum(np.abs(r - BAND[0]), np.abs(r - BAND[1]))
    edge = np.minimum(np.minimum(side, ring), (REACH - .6) - r)
    return np.where(r > REACH - .6, 0, which), edge * 16


def salsa(color, other):
    n = 384
    which, edge = field(other)
    seed = 3 if color == 1 else 8
    lump, fine, wide = noise(n, 9, seed), noise(n, 4, seed + 1), noise(n, 34, seed + 2)
    ragged = 1.2 + 4.2 * noise(n, 7, seed + 3)
    on = (which == color) & (edge > ragged)
    # a puddle: thick in the middle of it, thin and dark at its lip, a wet light along the side the light comes from
    height = np.clip(edge / 13, 0, 1) ** .6 * 2.2 + 1.5 * lump + .7 * fine + .9 * wide
    gy, gx = np.gradient(height)
    slope = -(gx + gy) * 2.6                                              # (from up and to the left)
    v = 2.5 + slope * 2.6 + .9 * (wide - .5)
    lip = edge - ragged
    v = np.where(lip < 1.5, 1.0, np.where(lip < 3, np.minimum(v, 2.2), v))
    ramp = np.array([rgb(h) for h in (RED if color == 1 else GREEN)], float)
    t = np.clip(np.round(v), 0, 6).astype(int)
    im = np.zeros((n, n, 4), np.uint8)
    im[..., :3] = ramp[t]
    im[..., 3] = 255
    r = np.random.RandomState(seed + 9)
    # what is in it: onion, cilantro, seeds
    bits = [((246, 236, 214), (206, 190, 170)), ((58, 110, 44), (34, 74, 34)) if color == 1 else ((150, 40, 30), (100, 24, 24)), ((250, 214, 120), (196, 140, 60))]
    for k in range(1500):
        x, y = r.randint(2, n - 4, 2)
        if not on[y - 1:y + 3, x - 1:x + 4].all() or lip[y, x] < 5: continue
        hi, lo = bits[r.randint(3)]
        w, h = ((3, 2), (2, 1), (1, 2))[r.randint(3)]
        im[y:y + h, x:x + w, :3] = hi
        im[y + h, x:x + w, :3] = lo
    # flung past the lip of it
    for k in range(900):
        x, y = r.randint(3, n - 5, 2)
        if which[y, x] != color or not (0 < edge[y, x] < ragged[y, x] + 1): continue
        s = r.randint(1, 3)
        im[y:y + s, x:x + s, :3] = ramp[2 + r.randint(2)]
        on[y:y + s, x:x + s] = True
    im[~on] = 0
    return im


def half():
    n, c = 192, 96
    y, x = np.mgrid[0:n, 0:n] + .5
    dx, dz = x - c, y - c
    r, R = np.hypot(dx, dz), 5.6 * 16
    a = np.zeros((n, n))
    inside = (r < R) & (dx > 0)
    stripe = ((dx + dz) // 6) % 2 == 0
    a[inside] = 70
    a[inside & stripe] = 104
    a[inside & (r > R - 14)] += 40
    a[inside & (r > R - 4)] = 255
    a[inside & (dx < 3) & (r > 18)] = 255
    a[r < 14] = 0
    im = np.zeros((n, n, 4), np.uint8)
    im[..., :3] = 255
    im[..., 3] = a
    im[a == 0] = 0
    return im


def geyser():
    w, h = 32, 80
    im = np.zeros((2 * h, 4 * w, 4), np.uint8)
    for c, cols in enumerate((RED, GREEN)):
        ramp = np.array([rgb(q) for q in cols], float)
        for f in range(4):
            r = np.random.RandomState(20 + f)
            ph = r.rand(6) * 6.28
            # up: a stem and a head on it; then it opens, comes apart into tongues and drops, and falls
            for y in range(h):
                u = 1 - (y + .5) / h                                          # 0 the ground, 1 the top
                stem = (6.5 - 2.0 * f * .5) * (1 - .35 * u) + (4.5 - f) * math.exp(-((u) / .10) ** 2) + (4.0 + 2.2 * f) * math.exp(-((u - (.84 - .05 * f)) / (.13 + .03 * f)) ** 2)
                if u > .97 - .02 * f: stem *= .5
                stem += 1.1 * math.sin(u * 15 + ph[0]) + .8 * math.sin(u * 31 + ph[1])
                mid = w / 2 + 1.3 * math.sin(u * 7 + ph[2])
                for x in range(w):
                    d = (x + .5 - mid) / max(.6, stem)
                    if abs(d) >= 1: continue
                    torn = math.sin(x * 1.1 + ph[3] + 2.2 * math.sin(u * 9 + ph[4])) * math.sin(u * 22 + ph[5])
                    if torn > 1.05 - .24 * f - .25 * u: continue
                    v = 3.4 - 2.6 * d - .8 * abs(d) + 1.0 * math.sin(x * .9 + 3 * math.sin(u * 8 + ph[0])) - (1.0 if u < .08 else 0)
                    if abs(d) > .82: v = min(v, 1.3)
                    im[c * h + y, f * w + x] = [*ramp[int(np.clip(round(v), 0, 6))], 255]
            for k in range(10 + 9 * f):
                x, y = f * w + r.randint(1, w - 3), c * h + r.randint(1, int(h * (.35 + .16 * f)))
                s = r.randint(1, 4)
                im[y:y + s, x:x + s] = [*ramp[4], 255]
                im[y + s - 1, x:x + s] = [*ramp[2], 255]
    return im


def main():
    os.makedirs(OUT, exist_ok=True)
    clamp = '{"texture":{"clamp":true}}\n'
    made = {'half': half(), 'geyser': geyser()}
    for c, name in ((1, 'red'), (2, 'green')):
        for other in (False, True): made['salsa_%s%s' % (name, '_b' if other else '')] = salsa(c, other)
    for name, im in made.items():
        Image.fromarray(im).save(os.path.join(OUT, name + '.png'), optimize=True)
        open(os.path.join(OUT, name + '.png.mcmeta'), 'w').write(clamp)
    if '--sheet' in sys.argv:
        s = Image.new('RGB', (384 * 2 + 40 + 256, 390), (96, 140, 70))
        for im in ('salsa_red', 'salsa_green'): s.paste(Image.fromarray(made[im]), (0, 0), Image.fromarray(made[im]))
        for im in ('salsa_red_b', 'salsa_green_b'): s.paste(Image.fromarray(made[im]), (400, 0), Image.fromarray(made[im]))
        g = Image.fromarray(made['geyser']).resize((256, 320), 0)
        s.paste(g, (800, 0), g)
        s.resize((s.width * 2, s.height * 2), 0).save(sys.argv[sys.argv.index('--sheet') + 1])


main()
