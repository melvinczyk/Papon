#!/usr/bin/env python3
"""The food he fights with (2026-12-22, made again with the 3dixel rules; built by gen_weapons.py): the potato and the giant one (the meteor,
the stampede, the monoliths), the fry he throws like a javelin, the burrito he rolls you up in, the sprouts out of the ground, the
bottle of tequila, and the baked potato in foil that circles him. One texel a unit, then scaled to the size its attack was made for."""
import json
import math
import os

import numpy as np
from PIL import Image

import calavera as cal
import gear
import relics
from relics import GOLD, INK, WOOD, blank, px

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
SPUD = [(142, 84, 36), (180, 124, 48), (206, 154, 62), (224, 178, 86), (242, 206, 120)]
FRY = [(142, 74, 26), (202, 132, 36), (236, 182, 64), (252, 218, 112), (255, 242, 178)]
KETCHUP = [(110, 14, 30), (174, 26, 30), (222, 50, 36), (252, 134, 98)]
SPROUT = [(112, 56, 108), (168, 108, 126), (214, 190, 124), (236, 226, 158), (250, 248, 206)]
LEAF = [(28, 78, 58), (44, 124, 62), (86, 176, 66), (164, 218, 96)]
EARTH = [(66, 36, 36), (102, 60, 42), (142, 90, 54), (182, 128, 78)]
STEEL, DOUGH, CHAR = gear.STEEL, gear.DOUGH, gear.CHAR
SIDE = relics.SIDE

EYE = ['.11.', '1001', '.44.']


def skin(seed):
    """A potato's skin: bands of light from the upper left down to its shaded foot, an eye here and there (a dark crease, its lip lit)."""
    def paint(face, w, h):
        a = blank(w, h)
        f = SIDE.index(face) if face in SIDE else 4
        for y in range(h):
            for x in range(w):
                t = (y + 0.5) / h * 0.85 + (x + 0.5) / w * 0.3
                if face == 'up':
                    t = 0.05 + 0.3 * (y + x) / (w + h)
                elif face == 'down':
                    t = 1.2
                v = 3.95 - 2.1 * t
                n = int(v)
                if 0.4 < v - n < 0.6 and (x + y) % 2 and w > 5:
                    n += 1 if v - n > 0.5 else 0                      # a strip of dither where two bands meet
                if (x * 7 + y * 5 + seed + f * 3) % 31 == 0:
                    n -= 1                                            # a pore
                px(a, x, y, SPUD[max(0, min(4, n))])
        if w >= 6 and h >= 6:
            for i in range(max(1, w * h // 90)):
                ex, ey = 1 + (seed * 3 + f * 5 + i * 7) % max(1, w - 5), 1 + (seed + f * 3 + i * 5) % max(1, h - 4)
                gear.over(a, EYE, {str(k): c for k, c in enumerate(SPUD)}, ex, ey)
        return a
    return paint


def bud(face, w, h):
    a = blank(w, h, SPROUT[2])
    for y in range(h):
        for x in range(w):
            px(a, x, y, SPROUT[4] if face == 'up' or y == 0 and x == 0 else SPROUT[0] if y == h - 1 else SPROUT[1 if x == w - 1 else 3])
    return a


def spud():
    p = skin(4)
    return [([-5, -3, -3], [10, 6, 6], p, None, None), ([-3, -4, -2], [6, 8, 4], p, None, None),
            ([-3, -2, -4], [6, 4, 8], p, None, None), ([-6, -2, -2], [12, 4, 4], p, None, None)]


def giant():
    p = skin(9)
    return [([-9, -6, -6], [18, 12, 12], p, None, None), ([-6, -8, -4], [12, 16, 8], p, None, None),
            ([-6, -4, -8], [12, 8, 16], p, None, None), ([-11, -3.5, -3.5], [22, 7, 7], p, None, None),
            ([3, 8, -1], [2, 2, 2], bud, None, None), ([-5, 1, -10], [2, 2, 2], bud, None, None), ([-1, -2, 8], [2, 2, 2], bud, None, None)]


# ===================================================================== the fry

def crisp(i, n):
    """A ridge of it, {@code i} up from the butt: golden, browned at the end, the far end dipped in ketchup that has run."""
    def paint(face, w, h):
        a = blank(w, h)
        for y in range(h):
            for x in range(w):
                k = 3 if face == 'up' or y == 0 or x == 0 else 1 if y == h - 1 or face == 'down' else 2
                if x == w - 1 and face in SIDE:
                    k -= 1
                if i == 0:
                    k = max(0, k - 1)
                c = FRY[k]
                if (x * 5 + y * 3 + i * 7) % 19 == 4 and i not in (0, n - 1):
                    c = (255, 253, 240)                               # salt
                if i >= n - 2 or i == n - 3 and y < (2 if x % 3 == 1 else 1 if x % 3 == 0 else 0):
                    c = KETCHUP[max(0, min(3, k))]
                px(a, x, y, c)
        return a
    return paint


def fry():
    return [([-w / 2, i * 3, -w / 2], [w, 3, w], crisp(i, 8), None, None) for i in range(8) for w in ((4 if i % 2 == 0 else 3),)]


# ===================================================================== the burrito

TEAR = (0, 1, 2, 1, 2, 1, 0)


def wrapped(i):
    """One of its eight sides: foil below, torn open along a jagged edge, warm tortilla above it, browned in spots."""
    def paint(face, w, h):
        a = blank(w, h)
        for y in range(h):
            for x in range(w):
                edge = 8 + TEAR[x % 7]
                if y >= edge:
                    q = (x + y + i) // 3 + (x - y + 40) // 4
                    k = (3, 3, 4, 3)[q % 4]
                    if (x + y + i) % 3 == 0 and (x - y) % 4 == 1:
                        k = 5
                    if y == edge:
                        k = 5
                    if y >= h - 1:
                        k = 1
                    px(a, x, y, STEEL[k])
                else:
                    k = 3 if y == 0 else 2 if x < 5 else 1
                    c = DOUGH[k]
                    if y == edge - 1:
                        c = DOUGH[0]                                  # the foil's shadow
                    px(a, x, y, c)
        bx, by = 1 + i * 3 % 4, 2 + i * 2 % 3
        gear.over(a, ['.b.', 'bdb', '.b.'] if i % 2 else ['bd', '.b'], {'b': CHAR[1], 'd': CHAR[0]}, bx, by)
        if i == 2:                                                    # the fold
            for y in range(8):
                px(a, min(w - 1, 1 + y // 2), y, DOUGH[0])
        return a
    return paint


def octagon(w, picture):
    def paint(face, ww, hh):
        a, r = blank(ww, hh), w / 2
        for y in range(hh):
            for x in range(ww):
                dx, dy = abs(x + 0.5 - r), abs(y + 0.5 - r)
                if (dx + dy) / math.sqrt(2) <= r + 0.2:
                    px(a, x, y, picture(x, y, max(dx, dy, (dx + dy) / math.sqrt(2)) / r))
        return a
    return paint


def filling(x, y, q):
    if q > 0.86:
        return DOUGH[3 if x + y < 16 else 2]
    if q > 0.74:
        return LEAF[2 if (x + y) % 3 else 3]
    n = ((x // 3) * 2 + (y // 3) * 3 + (x // 3) * (y // 3)) % 5
    lit = x % 3 == 0 and y % 3 == 0
    return [(252, 246, 226), (112, 54, 40), KETCHUP[2], (252, 246, 226), (250, 196, 60)][n] if not lit else [(255, 255, 248), (164, 92, 60), KETCHUP[3], (228, 216, 188), (255, 230, 130)][n]


def burrito():
    w, d, h = 17, 7, 18
    turn = {'origin': [0, 0, 0], 'axis': 'y', 'angle': 45}
    pick = lambda a, b, p, q: (lambda f, ww, hh: (p if f == a else q)(f, ww, hh))
    out = []
    for j, rot in enumerate((None, turn)):
        out.append(([-w / 2, 0, -d / 2], [w, h, d], pick('east', 'west', wrapped(2 * j), wrapped(2 * j + 4)), rot, ('east', 'west')))
        out.append(([-d / 2, 0, -w / 2], [d, h, w], pick('north', 'south', wrapped(2 * j + 1), wrapped(2 * j + 5)), rot, ('north', 'south')))
    out.append(([-w / 2, 0, -w / 2], [w, h, w], pick('up', 'down', octagon(w, filling), octagon(w, lambda x, y, q: STEEL[2 + (x // 3 + y // 3) % 2])), None, ('up', 'down')))
    return out


# ===================================================================== the sprouts

def shoot(lo, hi):
    """A potato's shoot: purple where it broke out, pale up its length, light down its left."""
    def paint(face, w, h):
        a = blank(w, h)
        for y in range(h):
            for x in range(w):
                t = lo + (hi - lo) * (1 - (y + 0.5) / h)
                k = int(t) + (1 if x == 0 else 0) - (1 if x == w - 1 and w > 1 else 0)
                if face == 'up':
                    k = 4
                px(a, x, y, SPROUT[max(0, min(4, k))])
                if h > 5 and y % 4 == 2 and x == w // 2:
                    px(a, x, y, SPROUT[max(0, k - 1)])                 # a joint
        return a
    return paint


LEAVES = ['....3....', '.3..32..3', '332.32.32', '.32232232', '..321321.', '...2121..', '....11...', '....0....']


def leaves(face, w, h):
    a = gear.over(blank(w, h), LEAVES, {str(i): c for i, c in enumerate(LEAF)})
    return a


def clod(face, w, h):
    return gear.shade(EARTH, 2)(face, w, h)


def broken(face, w, h):
    """The ground it broke: a ragged round of turned earth, cracks running out from the middle."""
    a, r = blank(w, h), w / 2
    for y in range(h):
        for x in range(w):
            dx, dy = x + 0.5 - r, y + 0.5 - r
            q, t = math.hypot(dx, dy), math.atan2(dy, dx)
            if q < r - 1.5 + 1.4 * math.sin(t * 7) * math.cos(t * 3):
                crack = abs(math.sin(t * 3.5 + q * 0.12)) * q < 1.1
                px(a, x, y, EARTH[0 if crack else 2 if (q + 2 * math.sin(t * 5)) % 7 < 4 else 1])
    return a


def sprouts():
    out = [([-14, 0.3, -14], [28, 0, 28], broken, None, ('up',))]
    s225, c225 = math.sin(math.radians(22.5)), math.cos(math.radians(22.5))

    def top(x, y, z, tall):
        out.append(([x - 1, y, z - 1], [2, tall, 2], shoot(2.4, 4), None, None))
        for ang in (45, -45):
            out.append(([x - 4.5, y + tall - 3, z], [9, 8, 0], leaves, {'origin': [x, y, z], 'axis': 'y', 'angle': ang}, ('north', 'south')))
    for i, (dx, dz) in enumerate(((1, 0), (0, 1), (-1, 0), (0, -1))):
        bx, bz, tall = dx * 7, dz * 7, 9
        axis, ang = ('z', -22.5 * dx) if dx else ('x', 22.5 * dz)
        out.append(([bx - 1.5, -1, bz - 1.5], [3, tall + 1, 3], shoot(0, 2.6), {'origin': [bx, 0, bz], 'axis': axis, 'angle': ang}, None))
        top(bx + dx * s225 * (tall - 0.7), c225 * (tall - 0.7), bz + dz * s225 * (tall - 0.7), 4 + i % 2 * 3)
    out.append(([-1.5, -1, -1.5], [3, 14, 3], shoot(0, 3), None, None))
    top(0, 13, 0, 5)
    for i, (x, z) in enumerate(((8, 8), (-9, 7), (-7, -9), (9, -7))):
        out.append(([x - 2.5, -0.5, z - 2], [5, 3, 4], clod, {'origin': [x, 0, z], 'axis': 'zx'[i % 2], 'angle': (22.5, -22.5)[i // 2]}, None))
    return out


# ===================================================================== the tequila

TAG = ['h........e',
       'h........e',
       'rRRRRRRRRr',
       'rRyRyRyRRr',
       'rRRRRRRRRr',
       'cccctccccd',
       'cctcTtctcd',
       'cccTtTtccd',
       'tcttTTtctd',
       'ccttTTttcd',
       'cccoOOoccd',
       'yyyyyyyyyY',
       'h........e',
       'eeeeeeeeee']


def tequila():
    c = dict(gear.LABEL, o=WOOD[2], O=GOLD[2])
    tag = gear.label(TAG, c)
    return [([-4, 0.5, -4], [8, 11, 8], gear.spirit, None, None),
            ([-5, 0, -5], [10, 14, 10], gear.faces(gear.glass, north=tag, south=tag), None, None),
            ([-4, 14, -4], [8, 1, 8], gear.glass, None, None), ([-3, 15, -3], [6, 1, 6], gear.glass, None, None),
            ([-2, 16, -2], [4, 3, 4], gear.neck, None, None),
            ([-3, 19, -3], [6, 1, 6], relics.gold(), None, None),
            ([-2.5, 20, -2.5], [5, 4, 5], gear.cork, None, None)]


def items():
    """{name: (boxes, scale, the point that goes to the block's middle)}"""
    return {'fx_spud': (spud(), 0.667, (0, 0, 0)), 'fx_giant_spud': (giant(), 0.59, (0, 0, 0)), 'fx_fry': (fry(), 0.667, (0, 12, 0)),
            'fx_burrito': (burrito(), 0.706, (0, 11.33, 0)), 'fx_sprouts': (sprouts(), 0.5, (0, 16, 0)), 'tequila': (tequila(), 0.63, (0, 12.7, 0))}


# ===================================================================== the baked potato in foil

def crinkled(face, w, h):
    """Foil: broad facets, a bright ridge where two meet, the foot in shade."""
    a = blank(w, h)
    lift = {'up': 1, 'down': -2, 'east': 0, 'west': -1}.get(face, 0)
    for y in range(h):
        for x in range(w):
            p, q = (x + 2 * y + 1) // 5, (2 * x - y + 60) // 6
            k = (3, 4, 4, 3, 2)[(p + 2 * q) % 5] + lift
            if (x + 2 * y + 1) % 5 == 0 and y % 3 != 2:
                k = 5 if lift >= 0 else 3
            if y == h - 1 and face in SIDE:
                k -= 1
            px(a, x, y, STEEL[max(1, min(5, k))])
    return a


def torn(face, w, h):
    """A flap of it, torn along the top."""
    a = crinkled('north', w, h)
    for x in range(w):
        cut = (0, 1, 0, 0, 1, 2, 1)[x % 7]
        a[:cut, x] = 0
        px(a, x, cut, STEEL[5])
    return a


def flesh(face, w, h):
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            if face != 'up':
                c = SPUD[1 if y else 2]
            elif x in (0, w - 1) or y in (0, h - 1):
                c = SPUD[2]
            else:
                c = (255, 246, 206) if (x + 2 * y) % 5 < 2 else (246, 222, 158)
            px(a, x, y, c)
    return a


def fluff(face, w, h):
    return gear.shade([(226, 192, 122), (246, 222, 158), (255, 246, 206), (255, 252, 230)], 2)(face, w, h)


def cream(face, w, h):
    a = gear.shade([(206, 208, 216), (240, 240, 238), (255, 255, 252)], 1)(face, w, h)
    if face == 'up':
        px(a, 0, 1, LEAF[1]), px(a, 2, 0, LEAF[2])
    return a


def foil(Sheet, cube, turned):
    path = os.path.join(ASSETS, 'geo/entity/foil_potato.geo.json')
    geo = json.load(open(path))
    by = {b['name']: b for b in geo['minecraft:geometry'][0]['bones']}
    s = Sheet(0, 64)
    fan = lambda f, w, h: torn(f, h, w).transpose(1, 0, 2)
    body = [cube(s, [-7, 1, -4], [14, 4, 8], crinkled), cube(s, [-5, 0, -3], [10, 6, 6], crinkled), cube(s, [-5, 1.5, -5], [10, 3, 10], crinkled),
            cube(s, [7, 2, -1], [2, 2, 2], crinkled), cube(s, [-9, 2, -1], [2, 2, 2], crinkled),
            cube(s, [9, 1, 0], [3, 4, 0], lambda f, w, h: fan(f, w, h), only=('north',)),
            cube(s, [-12, 1, 0], [3, 4, 0], lambda f, w, h: fan(f, w, h)[:, ::-1], only=('north',))]
    for x, z, rx in ((-5, -3.5, 40), (-5, 3.5, -40)):
        body.append(turned(cube(s, [x, 5, z], [10, 3, 0], torn, only=('north',)), [0, 5, z], [rx, 0, 0]))
    for x, rz in ((-5.5, -36), (5.5, 36)):
        body.append(turned(cube(s, [x, 5, -3], [0, 3, 6], torn, only=('east',)), [x, 5, 0], [0, 0, rz]))
    by['foil']['cubes'] = body
    by['potato']['cubes'] = [cube(s, [-5, 5.5, -3], [10, 1, 6], flesh), cube(s, [-4, 6.5, -2], [8, 1, 4], fluff),
                             cube(s, [-2, 7.5, -1.5], [3, 1, 3], gear.butter), cube(s, [1.5, 7.5, -1], [2, 1, 2], cream)]
    s.pack()
    with open(path, 'w', newline='\n') as f:
        json.dump(geo, f, separators=(',', ':'))
    im = blank(64, 64)
    for (x, y), a in s.put:
        im[y:y + a.shape[0], x:x + a.shape[1]] = a
    Image.fromarray(im, 'RGBA').save(os.path.join(ASSETS, 'textures/entity/foil_potato.png'))
