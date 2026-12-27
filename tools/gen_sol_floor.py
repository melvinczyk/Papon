"""Phase three's two pictures (boss/Sol, client/SolRenderer; 2026-12-26):

  textures/entity/fight/piedra.png     La Piedra del Sol, laid over his whole ring (stretched to it): after the Aztec sun stone in Mexico City. His own face for Tonatiuh's (tools/src/papon_base.png),
                                       the four suns round it, the twenty days, the band of fives, the eight points of the sun, the two fire serpents nose to nose at the foot of it
  textures/entity/fight/solecito.png   a little sun: its rays (left), its face (right)

  python3.11 tools/gen_sol_floor.py [--sheet out.png]
"""
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'src/main/resources/assets/papon/textures/entity/fight')
# worn stone, warm; the paint left in it: ochre, red, a green-blue
STONE = ['#33222a', '#4d343a', '#6d4c48', '#8f6a58', '#b08a6a', '#cdab80', '#e6cc9c']
GOLD = ['#6e3410', '#9c5612', '#cc8018', '#eca82c', '#fbcc54', '#ffe894']
RED = ['#3c0c18', '#681620', '#962824', '#c0442c', '#de6c40']
TEAL = ['#12343a', '#1c5452', '#2e7a68', '#56a082']
N = 512


def rgb(h): return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)], float)


def noise(n, cell, seed):
    r = np.random.RandomState(seed)
    k = int(n / cell) + 3
    g, p = r.rand(k, k), np.arange(n) / cell
    i, f = p.astype(int), p % 1
    f = f * f * (3 - 2 * f)
    a = g[i][:, i] * (1 - f)[None, :] + g[i][:, i + 1] * f[None, :]
    b = g[i + 1][:, i] * (1 - f)[None, :] + g[i + 1][:, i + 1] * f[None, :]
    return a * (1 - f)[:, None] + b * f[:, None]


def stone():
    """Height (what is carved, 0..1) and paint (0 stone, 1 gold, 2 red, 3 teal) of every pixel; lit from the top left."""
    c = (np.arange(N) + .5) / N * 2 - 1
    x, y = np.meshgrid(c, c)
    r, a = np.hypot(x, y), np.arctan2(x, -y)                     # (0 up, clockwise)
    h, paint = np.full((N, N), .5), np.zeros((N, N), int)
    turn = lambda n, off=0.0: ((a / (2 * math.pi) * n + off) % 1) - .5            # across a field: -.5 .. .5
    def put(mask, high, col=None):
        h[mask] = high if np.isscalar(high) else high[mask]
        if col is not None: paint[mask] = col
    def rim(at, wide=.007, high=.95, col=1): put(np.abs(r - at) < wide, high, col)
    # the points of the sun, behind the days: four great, four less
    for n, off, reach, wide, col in ((4, .5, .79, .30, 1), (4, 0, .73, .24, 2)):
        u = np.abs(turn(n, off)) * 2 * math.pi / n * r
        tri = (r > .50) & (r < reach) & (u < wide * (reach - r) / (reach - .50) * .5)
        inner = tri & (u < wide * (reach - r) / (reach - .50) * .5 - .016)
        put(tri, .95, col)
        put(inner, .55, 3 if col == 1 else 1)
        put(tri & (u < .008), .9, col)
    # the fives: a band of quincunxes between the points
    band = (r > .50) & (r < .585) & (paint == 0)
    u, v = turn(40), (r - .5425) / .0425
    put(band, .42)
    put(band & (np.hypot(u * 2.2, v) < .30), .95, 1)
    for su in (-1, 1):
        for sv in (-1, 1): put(band & (np.hypot((u - su * .30) * 2.4, v - sv * .55) < .24), .9, 3)
    # feathers under the serpents
    f = (r > .60) & (r < .72) & (paint == 0)
    u = turn(56)
    put(f, .4)
    put(f & (np.abs(u) < .36 * np.sqrt(np.clip((.72 - r) / .12 + .12, 0, 1))), .8, 2)
    put(f & (np.abs(u) < .07), .95, 1)
    # the twenty days
    day = (r > .335) & (r < .485)
    u, v, k = turn(20) * 2, (r - .41) / .075, np.floor(a / (2 * math.pi) * 20).astype(int) % 20
    put(day, .35)
    put(day & (np.abs(u) < .84) & (np.abs(v) < .86), .72)
    rs = np.random.RandomState(20)
    for d in range(20):
        # each its own sign, the same left and right as they mostly are
        g = rs.rand(6, 4) < .52
        g[2:4, 0] = True
        cell = day & (k == d) & (np.abs(u) < .66) & (np.abs(v) < .7)
        gi, gj = np.clip(((v + .7) / 1.4 * 6).astype(int), 0, 5), np.clip((np.abs(u) / .66 * 4).astype(int), 0, 3)
        put(cell & g[gi, gj], 1.0, [1, 2, 3, 1][d % 4])
        put(cell & ~g[gi, gj], .5)
    # the serpents: segments round the edge, tails at the top, heads at the foot
    s = (r > .80) & (r < .965)
    u, v = turn(30), (r - .8825) / .0825
    put(s, .4)
    put(s & (np.abs(u) < .41) & (np.abs(v) < .82), .78, 1)
    put(s & (np.abs(u) < .27) & (np.abs(v) < .52), .5, 2)
    put(s & (np.hypot(u * 1.9, v) < .30), .95, 1)
    foot = np.abs(np.abs(a) - math.pi)
    head = (r > .775) & (r < .985) & (foot < .30)
    put(head, .84, 3)
    put(head & (foot < .012), .1)
    eye = np.hypot((foot - .19) * .88, r - .90)
    put(eye < .034, .98, 1)
    put(eye < .016, .15, 2)
    jaw = head & (foot < .15) & (np.abs(r - .86) < .014)
    put(jaw, .15, 2)
    put(head & (foot < .15) & (np.abs(np.abs(r - .86) - .024) < .012) & ((foot * 60 % 1) < .55), 1.0, 0)
    top = (r > .80) & (r < .985) & (np.abs(a) < .11)
    put(top, .85, 1)
    put(top & (np.abs(np.abs(a) - .055) < .012), .3, 2)
    for q in (.325, .495, .595, .735, .795, .975): rim(q)
    # the four suns that were, in their squares; and round it all the ring he is in
    put(r < .318, .45)
    for sx in (-1, 1):
        for sy in (-1, 1):
            m = np.maximum(np.abs(x - sx * .178), np.abs(y - sy * .165))
            put(m < .078, .95, 1)
            put(m < .064, .5, 2)
            put((np.hypot(x - sx * .178, y - sy * .165) < .042), .95, 3)
            put((np.hypot(x - sx * .178, y - sy * .165) < .018), .4, 1)
    # (the claws either side, and the point over him)
    for sx in (-1, 1): put(np.hypot(x - sx * .262, y) < .05, .9, 1), put(np.hypot(x - sx * .262, y) < .028, .4, 2)
    put((np.abs(x) < (.30 + y) * .6) & (y > -.30) & (y < -.18), .92, 1)
    return x, y, r, h, paint


def light(h, paint, r):
    crack, wear = noise(N, 46, 3), noise(N, 7, 4)
    q = np.pad(h, 1, 'edge')
    slope = (q[1:-1, 1:-1] - q[:-2, 1:-1]) + (q[1:-1, 1:-1] - q[1:-1, :-2]) - (q[2:, 1:-1] - q[1:-1, 1:-1]) * .8 - (q[1:-1, 2:] - q[1:-1, 1:-1]) * .8
    v = .18 + .52 * h + .42 * slope + .20 * (crack - .5) + .16 * (wear - .5)
    lines = np.abs(noise(N, 60, 9) - .5) < .006
    v[lines] -= .22
    out = np.zeros((N, N, 4), np.uint8)
    for i, cols in enumerate((STONE, GOLD, RED, TEAL)):
        pal = np.array([rgb(k) for k in cols])
        m = paint == i
        out[m, :3] = pal[np.clip((v[m] * len(cols)).astype(int), 0, len(cols) - 1)]
    out[..., 3] = np.where(r < .99, 255, 0)
    return out


def face(im, mid, tall):
    """His, texel for texel, in gold, in the middle of it."""
    src = Image.open(os.path.join(HERE, 'src', 'papon_base.png')).convert('RGB').crop((16, 16, 32, 36))
    lum = np.asarray(src.convert('L')).astype(float)
    lo, hi = np.percentile(lum, 2), np.percentile(lum, 97)
    k = np.clip((lum - lo) / (hi - lo), 0, 1)
    pal = np.array([rgb(c) for c in GOLD])
    g = pal[np.clip((k * 5.99).astype(int), 0, 5)].astype(np.uint8)
    n = tall // 20
    big = np.repeat(np.repeat(g, n, 0), n, 1)
    y0, x0 = mid - big.shape[0] // 2, mid - big.shape[1] // 2
    im[y0 - n:y0 + big.shape[0] + n, x0 - n:x0 + big.shape[1] + n, :3] = rgb(STONE[0])
    im[y0:y0 + big.shape[0], x0:x0 + big.shape[1], :3] = big
    im[y0 - n:y0 + big.shape[0] + n, x0 - n:x0 + big.shape[1] + n, 3] = 255
    return im


def solecito():
    im = np.zeros((32, 64, 4), np.uint8)
    pal = np.array([rgb(c) for c in ['#a8380c', '#e06a10', '#fb9c1c', '#ffc93e', '#ffe988', '#fffbe0']])
    c = np.arange(32) + .5 - 16
    x, y = np.meshgrid(c, c)
    r, a = np.hypot(x, y), np.arctan2(y, x)
    u = np.abs(((a / (2 * math.pi) * 12) % 1) - .5) * 2
    long = np.where((np.floor(a / (2 * math.pi) * 12).astype(int) % 2) == 0, 15.5, 12.5)
    ray = r < 8 + (long - 8) * (1 - u)
    im[:, :32][ray] = np.concatenate([pal[np.clip((4.4 - (r[ray] - 7) * .42).astype(int), 0, 4)], np.full((ray.sum(), 1), 255)], 1)
    disc = r < 15.4
    tone = np.clip((3.6 - (x + y) * .07 - np.maximum(0, r - 12) * .6), 0, 5).astype(int)
    im[:, 32:][disc] = np.concatenate([pal[tone[disc]], np.full((disc.sum(), 1), 255)], 1)
    src = np.asarray(Image.open(os.path.join(HERE, 'src', 'papon_base.png')).convert('L')).astype(float)[16:36, 16:32]
    dark = src < np.percentile(src, 22)
    for j in range(20):
        for i in range(16):
            if dark[j, i] and r[j + 6, i + 8] < 13: im[j + 6, 32 + i + 8, :3] = rgb('#7a2408')
    return im


if __name__ == '__main__':
    x, y, r, h, paint = stone()
    im = face(light(h, paint, r), N // 2, 120)
    Image.fromarray(im).save(os.path.join(OUT, 'piedra.png'))
    sun = solecito()
    Image.fromarray(sun).save(os.path.join(OUT, 'solecito.png'))
    if '--sheet' in sys.argv:
        s = Image.new('RGBA', (1100, 540), (90, 70, 50, 255))
        a, b = Image.fromarray(im), Image.fromarray(sun).resize((512, 256), 0)
        s.paste(a, (14, 14), a)
        s.paste(b, (560, 140), b)
        s.convert('RGB').save(sys.argv[sys.argv.index('--sheet') + 1])
