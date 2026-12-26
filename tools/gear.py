#!/usr/bin/env python3
"""The rest of what he carries and throws in phases one to three (2026-12-22, made again with the 3dixel rules), painted for
gen_weapons.py: one texel a unit, no two boxes in one plane, light from the upper left, every patch something you can name.
Painters are (face, w, h) -> RGBA. The held ones keep the places, sizes and pivots his animations know."""
import math

import numpy as np

import calavera as cal
import relics
from relics import GOLD, INK, LEATHER, WOOD, blank, px, rows

SIDE = ('north', 'south', 'east', 'west')
IRON = [(18, 18, 30), (34, 34, 48), (54, 56, 70), (84, 88, 102), (132, 138, 148)]
STEEL = [(40, 44, 66), (76, 86, 110), (120, 132, 150), (170, 180, 188), (222, 228, 226), (252, 252, 244)]
TEQ = [(138, 62, 26), (194, 106, 26), (234, 156, 44), (252, 206, 104)]
DOUGH = [(176, 122, 74), (216, 172, 108), (240, 210, 152), (252, 234, 188)]
CHAR = [(92, 48, 34), (146, 84, 44)]
CRUST = [(128, 62, 26), (182, 104, 30), (226, 152, 50), (250, 198, 88), (255, 228, 142)]
SKIN = [(92, 54, 34), (134, 86, 42), (172, 118, 52), (204, 152, 72), (228, 184, 104)]
BRICK = [(92, 28, 36), (138, 46, 40), (178, 72, 50), (212, 112, 76)]
FIRE = [(206, 44, 28), (246, 112, 22), (255, 186, 52), (255, 240, 170)]
CREAM = [(202, 176, 142), (246, 234, 206)]
BLUE = [(26, 44, 104), (40, 88, 172), (92, 150, 220)]
CLOTH = [(18, 14, 28), (34, 28, 46), (56, 48, 72)]
PINE = [(156, 96, 46), (200, 140, 68), (232, 182, 104), (248, 214, 150)]
CREPE = {'r': [(150, 20, 52), (222, 40, 62), (250, 104, 96)], 'o': [(182, 74, 20), (240, 132, 26), (255, 188, 76)],
         'y': [(190, 132, 20), (246, 200, 40), (255, 236, 130)], 'g': [(18, 98, 66), (40, 164, 80), (126, 218, 112)],
         'b': [(26, 64, 140), (40, 124, 210), (110, 190, 238)], 'p': [(76, 34, 128), (138, 62, 188), (196, 126, 222)],
         'm': [(142, 24, 104), (226, 48, 138), (250, 128, 176)]}


def shade(ramp, light=None):
    """A plain face of a round-edged thing: lit along its top and left, in shade at its foot and right."""
    n = len(ramp)

    def paint(face, w, h):
        a = blank(w, h)
        mid = n // 2 if light is None else light
        for y in range(h):
            for x in range(w):
                k = mid + (1 if y == 0 or x == 0 else 0) - (1 if y == h - 1 or x == w - 1 else 0) + (1 if face == 'up' else -1 if face == 'down' else 0)
                px(a, x, y, ramp[max(0, min(n - 1, k))])
        return a
    return paint


def faces(rest, **own):
    """A painter with pictures of its own for some faces, {@code rest} for the others."""
    def paint(face, w, h):
        p = own.get(face)
        if p is None:
            return rest(face, w, h)
        return p(face, w, h) if callable(p) else p
    return paint


def over(a, art, colors, x0=0, y0=0):
    for y, r in enumerate(art):
        for x, k in enumerate(r):
            if k in colors:
                c = colors[k]
                px(a, x0 + x, y0 + y, c[:3], c[3] if len(c) > 3 else 255)
    return a


# ===================================================================== glass

def glass(face, w, h):
    """Clear glass: a bright rim, a streak of light down its left, faintly green between."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            rim = x in (0, w - 1) or y in (0, h - 1)
            px(a, x, y, (236, 250, 242) if x == 0 or y == 0 else (166, 208, 200) if rim else (206, 234, 224), 205 if rim else 58)
            if w > 3 and x == 1 and 1 < y < h - 2:
                px(a, x, y, (255, 255, 252), 170)
    return a


def spirit(face, w, h):
    """The tequila: bright where the light comes through at the top left, amber at its foot, a few bubbles."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            t = (y + 0.5) / h + 0.25 * (x + 0.5) / w
            px(a, x, y, TEQ[3 if y == 0 or face == 'up' else 2 if t < 0.8 else 1])
    if h > 4 and face in SIDE:
        for x, y in ((1, h - 3), (w - 2, h - 5), (w // 2, 2)):
            px(a, x, y, TEQ[3])
    return a


def cork(face, w, h):
    a = shade(WOOD, 2)(face, w, h)
    if face in ('north', 'south'):                       # the tax stamp over the top of it
        for y in range(h):
            px(a, w // 2, y, cal.LEAF[1])
        px(a, w // 2, h // 2, GOLD[4])
    elif face == 'up':
        for y in range(h):
            px(a, w // 2, y, cal.LEAF[1])
    return a


def neck(face, w, h):
    a = glass(face, w, h)
    if face in SIDE:
        for x in range(w):
            px(a, x, h - 1, GOLD[4] if x == 0 else GOLD[2])          # the foil round its foot
    return a


AGAVE = ['h....e',
         'RRRRRr',
         'cccccd',
         'ctcctd',
         'cTttTd',
         'tTTtTt',
         'yyyyyY',
         'e....e']
LABEL = {'h': (244, 252, 246, 215), 'e': (176, 214, 206, 205), '.': (206, 234, 224, 60), 'R': cal.RED[1], 'r': cal.RED[0], 'c': CREAM[1], 'd': CREAM[0],
         't': (30, 104, 116), 'T': (66, 160, 152), 'y': GOLD[3], 'Y': GOLD[1]}
BONES = ['h......e',
         'h......e',
         'GGGGGGGg',
         'kkwwwwkk',
         'kwwwwwwk',
         'kwKwwKwk',
         'kwwKKwwk',
         'kkwKwKkk',
         'kGkkkkGk',
         'gGGGGGGg',
         'e......e']
BLACK = {'h': LABEL['h'], 'e': LABEL['e'], '.': LABEL['.'], 'G': GOLD[3], 'g': GOLD[1], 'k': (30, 24, 40), 'K': (30, 24, 40), 'w': CREAM[1]}


def label(art, colors):
    return over(blank(len(art[0]), len(art)), art, colors)


def bottle(cube, s):
    return [cube(s, [-11.5, 2, -1.5], [3, 3, 3], cork),
            cube(s, [-11, -1, -1], [2, 3, 2], neck),
            cube(s, [-12, -2, -2], [4, 1, 4], glass),
            cube(s, [-13, -10, -3], [6, 8, 6], faces(glass, north=label(AGAVE, LABEL), south=label(AGAVE, LABEL)))]


def jug(cube, s):
    """The handle: 1.75 litres, a black label with a gold rim and a skull on it: he knows what it does."""
    return [cube(s, [-11.5, 2, -1.5], [3, 2, 3], cork),
            cube(s, [-11, -1, -1], [2, 3, 2], neck),
            cube(s, [-12.5, -2, -2.5], [5, 1, 5], glass),
            cube(s, [-14, -13, -4], [8, 11, 8], faces(glass, north=label(BONES, BLACK), south=label(BONES, BLACK))),
            cube(s, [-16, -10, -0.5], [1, 7, 1], glass),
            cube(s, [-15, -4, -0.5], [1, 1, 1], glass),
            cube(s, [-15, -10, -0.5], [1, 1, 1], glass)]


# ===================================================================== fire

FLAME = ['.233332.',
         '12333321',
         '12333321',
         '.1233321',
         '.1223321',
         '..12321.',
         '1.1232..',
         '...121..',
         '..1.1...',
         '....1...']


def flame():
    """A torn flame, its foot the first row (what he holds hangs head down)."""
    return over(blank(8, 10), FLAME, {str(i): c for i, c in enumerate(FIRE)})


def rag(face, w, h):
    """A dish towel stuffed in the neck: a red check, singed at the burning end."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            px(a, x, y, CHAR[1] if y == h - 1 and face in SIDE else cal.RED[1] if x % 2 and y % 2 == 0 else cal.RED[2] if x % 2 or y % 2 == 0 else CREAM[1])
    return a


def full(face, w, h):
    """Glass with the tequila still in it, the agave on a scrap of label."""
    a = spirit(face, w, h)
    if face in SIDE:
        for y in range(h):
            px(a, 0, y, (252, 236, 190)), px(a, w - 1, y, TEQ[0])
        if face in ('north', 'south'):
            over(a, ['RRRR', 'cttd', 'tTTt'], LABEL, 0, h - 4)
    return a


def molotov(cube, s, turned):
    f = relics.card(flame())
    fire = [cube(s, [-14, -16, 0], [8, 10, 0], f, only=('north',)) for _ in (0, 1)]
    return [cube(s, [-12, -3, -2], [4, 6, 4], full),
            cube(s, [-11, -5, -1], [2, 2, 2], neck),
            cube(s, [-11.5, -7, -1.5], [3, 2, 3], rag),
            turned(fire[0], [-10, -7, 0], [0, 45, 0]), turned(fire[1], [-10, -7, 0], [0, -45, 0])]


# ===================================================================== round things, flat

def disc(cube, s, cx, y, cz, strips, top, bottom, rim):
    """A disc one unit thick, in strips along x that meet edge to edge: strips = [(half width, depth)] from its near edge (-z) to its
    middle, mirrored; its faces are cut out of the pictures {@code top} and {@code bottom} (their first row the near edge)."""
    out, n = [], top.shape[0]
    z = -n // 2
    for hw, d in list(strips) + [q for q in reversed(strips[:-1])]:
        x0, z0 = n // 2 - hw, z + n // 2

        def paint(face, w, h, x0=x0, z0=z0):
            if face not in ('up', 'down'):
                return rim(face, w, h)
            a = (top if face == 'up' else bottom)[z0:z0 + h, x0:x0 + w]
            return a[:, ::-1] if face == 'down' else a
        out.append(cube(s, [cx - hw, y, cz + z], [2 * hw, 1, d], paint))
        z += d
    return out


def griddle(hot):
    """The comal, 14 across: black iron with rings worn bright by the turning; its face (toward you) has a sun cast in it, rubbed to brass."""
    a = blank(14, 14, IRON[1])
    for y in range(14):
        for x in range(14):
            dx, dy = x - 6.5, y - 6.5
            d, t = math.hypot(dx, dy), math.atan2(dy, dx)
            c = IRON[3] if 6 < d and dx + dy < 0 else IRON[2] if 6 < d else IRON[2] if 5 <= d < 6 else IRON[1] if d >= 3.6 or not hot else IRON[0]
            if hot:
                ray = abs(math.sin(4 * t)) < 0.42
                c = GOLD[4] if d < 1 else GOLD[3] if d < 2.2 else GOLD[2] if d < 2.9 else GOLD[2] if d < 4.8 and ray else c
            elif 2 <= d < 3:
                c = IRON[2]
            px(a, x, y, c)
    return a


def comal(cube, s):
    return [cube(s, [9, 1, -1], [2, 3, 2], bound)] + disc(cube, s, 10, 0, 0, [(3, 1), (5, 2), (6, 2), (7, 4)], griddle(False), griddle(True), shade(IRON, 2)) + [
        cube(s, [1, 0, -2], [2, 1, 4], faces(shade(IRON, 3), up=ears(), down=ears())), cube(s, [17, 0, -2], [2, 1, 4], faces(shade(IRON, 3), up=ears()[:, ::-1], down=ears()[:, ::-1]))]


def ears():
    """A lug to lift it by: a loop of iron, open in the middle."""
    return over(blank(2, 4), ['43', '3.', '3.', '32'], {str(i): c for i, c in enumerate(IRON)})


def bound(face, w, h):
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            px(a, x, y, LEATHER[(3, 2, 1, 0)[(x + y + (2 if face in ('east', 'west') else 0)) % 4]])
    return a


BLISTER = ((5, 4, 1.6), (12, 5, 1.3), (8, 9, 2.0), (3, 10, 1.2), (14, 11, 1.7), (6, 14, 1.4), (11, 14, 1.0), (9, 2, 1.0))


def flour():
    """A flour tortilla, 18 across: pale, its rim thicker and lighter, the blisters toasted: dark in the middle, golden round it."""
    a = blank(18, 18)
    for y in range(18):
        for x in range(18):
            dx, dy = x - 8.5, y - 8.5
            d = math.hypot(dx, dy)
            c = DOUGH[3] if 7.6 < d and dx + dy < 2 else DOUGH[1] if 7.6 < d else DOUGH[2]
            for bx, by, r in BLISTER:
                q = math.hypot(x - bx, y - by)
                if q <= r:
                    c = CHAR[1] if q < r - 0.9 else DOUGH[0]
                elif q <= r + 0.9 and c == DOUGH[2]:
                    c = DOUGH[1] if x + y > bx + by else DOUGH[3]
            px(a, x, y, c)
    return a


def tortilla(cube, s):
    return disc(cube, s, -10, -2, 0, [(4, 1), (6, 2), (8, 3), (9, 6)], flour(), flour()[::-1], shade(DOUGH, 2))


# ===================================================================== small things

def brick(face, w, h):
    """Fired clay: a lit edge, a bed of mortar still on its underside, a chip out of one corner."""
    a = shade(BRICK, 2)(face, w, h)
    if face == 'down':
        a = shade([(150, 140, 136), (190, 180, 168), (222, 214, 198)], 1)(face, w, h)
    elif face == 'up' and h >= 4:
        for y in range(1, h - 1):
            px(a, w // 2, y, BRICK[0])                 # the frog
    elif w >= 3:
        px(a, w - 1, 0, BRICK[0])
        px(a, 1, h - 2, BRICK[1])
    return a


def crumb(face, w, h):
    """A tater tot: shreds of potato pressed together, lying every way but in rows, fried gold, browner at both ends."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            if face in ('up', 'down'):
                k = 1 if (x + y) % 2 else 2 if 0 < x < w - 1 and 0 < y < h - 1 else 1
            else:
                k = (3, 2, 2, 3, 1)[(x + 2 * y) % 5] - (1 if y in (0, h - 1) else 0) - (1 if x == w - 1 else 0)
            px(a, x, y, CRUST[max(0, k)])
    return a


def receiver(face, w, h):
    """The gatling's housing: gunmetal plates with a seam, rivets, a brass plate on its side, chef's warning stripes at the muzzle."""
    a = shade(IRON, 2)(face, w, h)
    if face in SIDE and h == 8:
        for x in range(w):
            px(a, x, 0, GOLD[3] if x % 2 == 0 else INK)          # the end the barrels are not (his fist's)
            px(a, x, h - 3, IRON[0])
        for x in (0, w - 1):
            px(a, x, 2, STEEL[3]), px(a, x, h - 2, STEEL[3])
        if face in ('east', 'west'):
            over(a, ['GGG', 'GjG', 'GGG'], {'G': GOLD[3], 'j': cal.RED[1]}, 1, 1)
    return a


def crate(face, w, h):
    """The hopper: slats of a potato crate."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            px(a, x, y, WOOD[0] if y % 2 else WOOD[3] if x == 0 else WOOD[2])
            if x in (0, w - 1):
                px(a, x, y, WOOD[2] if y % 2 else WOOD[3])
    return a


def spuds(face, w, h):
    """Potatoes heaped in it, each its light side, its shadow and an eye."""
    a = blank(w, h, SKIN[1])
    for y in range(h):
        for x in range(w):
            q = (x + 2 * (y // 2 % 2)) % 4
            px(a, x, y, SKIN[(4, 3, 2, 0)[q]] if y % 2 == 0 else SKIN[(3, 2, 1, 0)[q]])
    return a


def barrel(face, w, h):
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            px(a, x, y, INK if face in ('up', 'down') else STEEL[3 if x == 0 else 1] if y > 1 else STEEL[4 if x == 0 else 2])
            if face in SIDE and h > 6 and y >= h - 2:
                px(a, x, y, CHAR[0] if y == h - 1 else IRON[2])            # scorched at the muzzle (it points down)
    return a


def gun(cube, s):
    return [cube(s, [-13, -4, -2.5], [5, 8, 5], receiver),
            cube(s, [-12.5, -2, -6.5], [4, 5, 4], crate),
            cube(s, [-12, -1.5, -7.5], [3, 4, 1], spuds),
            cube(s, [-12, 4, -1.5], [3, 2, 3], shade(IRON, 1))]


def barrels(cube, s):
    out = [cube(s, [x, -14, z], [2, 10, 2], barrel) for x in (-13, -10) for z in (-2.5, 0.5)]
    return out + [cube(s, [-13.5, y, -3], [6, 1, 6], relics.gold()) for y in (-7, -12)]


def lighter(cube, s):
    """A fat red lighter with a flame on it, chrome on top."""
    body = shade(cal.RED, 1)
    emblem = over(body('east', 2, 3), ['y.', 'oy', 'o.'], {'y': FIRE[2], 'o': FIRE[1]})
    return [cube(s, [9, 1, -1], [2, 3, 2], faces(body, east=emblem, west=emblem)),
            cube(s, [9, 4, -1], [2, 1, 2], shade(STEEL, 3)),
            cube(s, [9.5, 5, -0.5], [1, 1, 1], shade(STEEL, 2))]


KEY = ['gGg', 'G.G', 'gGg', '.G.', '.Gg', '.G.', '.Gg']


def keys(cube, s):
    """The van's: a steel ring, two keys hanging off it, a black fob with a red ram's head of a badge."""
    k = {'G': GOLD[4], 'g': GOLD[2]}
    c = {'G': STEEL[4], 'g': STEEL[2]}
    one, two = over(blank(3, 7), KEY, k), over(blank(3, 7), KEY, c)[:, ::-1]
    ring = over(blank(3, 3), ['GGg', 'G.g', 'Ggg'], c)
    fob = over(shade(IRON, 1)('east', 2, 3), ['..', 'rR', '..'], {'r': cal.RED[1], 'R': cal.RED[2]})
    return [cube(s, [10, 1, -1.5], [0, 3, 3], relics.card(ring), only=('east',)),
            cube(s, [9.5, -5, -2.5], [0, 7, 3], relics.card(one), only=('east',)),
            cube(s, [10.5, -5, -0.5], [0, 7, 3], relics.card(two), only=('east',)),
            cube(s, [9.5, -2, -3.5], [1, 3, 2], faces(shade(IRON, 1), east=fob, west=fob))]


def can(face, w, h):
    """Butane: orange, a cream label with a flame on it, a light down one edge."""
    a = shade(CREPE['o'], 1)(face, w, h)
    if face in SIDE and h == 7:
        over(a, ['ccd', 'cfd', 'cFd'], {'c': CREAM[1], 'd': CREAM[0], 'f': FIRE[2], 'F': FIRE[0]}, 0, 2)
    return a


def nozzle(face, w, h):
    """Steel, blued by the heat toward its mouth, a brass collar where it leaves the head."""
    a = blank(w, h)
    n = max(w, h)
    for y in range(h):
        for x in range(w):
            i = x if w > h else y
            i = i if face != 'west' else n - 1 - i
            k = i if face in ('up', 'down') else n - 1 - i
            px(a, x, y, BLUE[1] if k == 0 and n > 1 else cal.PURPLE[1] if k == 1 else GOLD[3] if k >= n - 2 and n > 1 else STEEL[3])
    return a


def torch(cube, s):
    return [cube(s, [8.5, -5, -1.5], [3, 7, 3], can),
            cube(s, [8, -6, -2], [4, 1, 4], shade(STEEL, 2)),
            cube(s, [8.5, -8, -2.5], [3, 2, 4], shade(IRON, 1)),
            cube(s, [9.5, -6, -3], [1, 1, 1], shade(CREPE['r'], 1)),
            cube(s, [11.5, -7.5, -1], [1, 1, 1], relics.gold()),
            cube(s, [9.5, -7.5, -8.5], [1, 1, 6], nozzle)]


# ===================================================================== salt

SAL = ['.ww..w..w...', 'w...w.w.w...', '.w..www.w...', '..w.w.w.w...', 'ww..w.w.www.']


def salt(face, w, h):
    """A glass shaker two thirds full (it hangs head down: the salt lies at its foot), the salt's own drifts, a blue band that says SAL."""
    a = glass(face, w, h)
    if face not in SIDE:
        return shade([(196, 206, 210), (226, 234, 234), (250, 252, 248)], 1)(face, w, h) if face == 'up' else a
    top = h // 3
    for x in range(1, w - 1):
        t = top + (1 if (x * 3) % 7 < 3 else 0)
        for y in range(t, h - 1):
            grain = (x + 3 * y) % 11 == 0
            px(a, x, y, (255, 255, 250) if y == t or x < w // 3 and not grain else (208, 214, 224) if grain or x == w - 2 else (238, 240, 240))
    if h > 10:                                                       # the giant's band and its word, the right way up when the shaker is
        band = blank(w, 7, BLUE[1])
        for x in range(w):
            px(band, x, 0, BLUE[2]), px(band, x, 6, BLUE[0])
        over(band, SAL, {'w': CREAM[1]}, (w - 11) // 2, 1)
        a[2:9] = band[::-1]                                          # (upside down; a side is kept mirrored on the sheet)
    else:
        for x in range(w):
            px(a, x, 1, BLUE[2] if x == 0 else BLUE[1])
    return a


def cap(face, w, h):
    """The steel cap, screwed down (a knurled edge), holes in its face."""
    a = shade(STEEL, 3)(face, w, h)
    if face == 'down':
        c = (w - 1) / 2
        step = 2 if w < 8 else 3
        for y in range(1 if step == 2 else 2, h - 1, step):
            for x in range(1 if step == 2 else 2, w - 1, step):
                if math.hypot(x - c, y - c) < c - 0.4:
                    px(a, x, y, INK)
                    if step == 3:
                        px(a, x, y + 1, STEEL[4])
    elif face in SIDE:
        for x in range(w):
            for y in range(1, h):
                px(a, x, y, STEEL[(3, 1)[x % 2]] if y < h - 1 else STEEL[1])
    return a


def shaker(cube, s):
    return [cube(s, [8, -5, -2], [4, 7, 4], salt), cube(s, [7.5, -7, -2.5], [5, 2, 5], cap)]


def giant_shaker(cube, s):
    return [cube(s, [-7, 44, -7], [14, 20, 14], salt), cube(s, [-8, 40, -8], [16, 4, 16], cap)]


# ===================================================================== thrown

def crepe(k):
    """Crepe paper: rows of fringe two deep, each strip lit at its fold and dark where it curls over the next."""
    r = CREPE[k]

    def paint(face, w, h):
        a = blank(w, h)
        for y in range(h):
            for x in range(w):
                if face in ('up', 'down'):
                    q = min(x, y, w - 1 - x, h - 1 - y)
                    px(a, x, y, r[2 if q % 2 == 0 else 1])
                else:
                    px(a, x, y, r[2] if y % 2 == 0 and (x + y // 2) % 2 == 0 else r[1] if y % 2 == 0 or (x + y // 2) % 2 == 0 else r[0])
        return a
    return paint


GRINNER = ['yyyyyyyy',
           'yKKyyKKy',
           'yKwyyKwy',
           'mKKyyKKm',
           'mmyyyymm',
           'yKyyyyKy',
           'yKKKKKKy',
           'yyKwwKyy']


def tassel(k, w=3, h=5):
    r = CREPE[k]
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            if y < h - 1 - (1 if x % 2 else 0):
                px(a, x, y, GOLD[3] if y == 0 else r[2 if x % 2 == 0 else 0])
    return a


def pinata():
    """The seven-pointed star of the posadas (eight, here) with a potato's grin: points of fringed crepe, each its own colour, two
    boxes to a point, tassels on the four that stand straight. The rope's knot on top."""
    face = over(blank(8, 8), GRINNER, {'y': CREPE['y'][1], 'K': INK, 'w': (255, 250, 236), 'm': CREPE['m'][1]})
    for x in range(8):
        for y in range(8):
            if GRINNER[y][x] == 'y' and (x + y) % 2 == 0 and y < 1:
                px(face, x, y, CREPE['y'][2])
    out = [([4, 4, 4], [8, 8, 8], faces(crepe('y'), north=face), None, None)]
    c = [8, 8, 8]
    for k, tip, rot in (('ro', 'y', None), ('gb', 'm', {'origin': c, 'axis': 'z', 'angle': 45})):
        z = 5 if rot is None else 5.5
        d = 6 if rot is None else 5
        ends = 12 if rot is None else 13
        for i, (dx, dy) in enumerate(((1, 0), (-1, 0), (0, 1), (0, -1))):
            col = k[i % 2]
            n, m = (4, 3), (2, 2)
            for (width, length), at, kk in ((n, ends, col), (m, ends + 3, tip)):
                lo, hi = at, at + length
                if dx + dy < 0:
                    lo, hi = 16 - hi, 16 - lo
                w = width
                deep = d if width == 4 else 2
                zz = z if width == 4 else 7
                frm = [lo, 8 - w / 2, zz] if dx else [8 - w / 2, lo, zz]
                size = [length, w, deep] if dx else [w, length, deep]
                out.append((frm, size, crepe(kk), rot, None))
    for x, y, k in ((17, 2.5, 'm'), (-4, 2.5, 'g'), (6.5, -6, 'b')):
        out.append(([x, y, 8], [3, 5, 0], relics.card(tassel(k)), None, ('north', 'south')))
    out.append(([7, 17, 7], [2, 1, 2], shade(PINE, 1), None, None))
    return out


def candy():
    """A boiled sweet: a pink and white swirl, glossy, its cellophane twisted out at both ends."""
    def swirl(face, w, h):
        a = blank(w, h)
        for y in range(h):
            for x in range(w):
                k = (x + y) % 4
                r = CREPE['m'] if k < 2 else [(214, 178, 196), (250, 238, 240), (255, 255, 255)]
                px(a, x, y, r[0] if y == h - 1 and face in SIDE else r[2] if y == 0 else r[1])
        if face in SIDE and w > 3:
            px(a, 1, 1, (255, 255, 255)), px(a, 2, 1, (255, 255, 255))
        return a
    fan = over(blank(4, 7), ['...Y', '..YA', '.YAY', 'YAYA', '.YAY', '..YA', '...Y'], {'Y': GOLD[4], 'A': GOLD[2]})
    out = [([5, 5, 5], [6, 6, 6], swirl, None, None)]
    for x, pic in ((11, fan), (1, fan[:, ::-1])):
        for ang in (45, -45):
            out.append(([x, 4.5, 8], [4, 7, 0], lambda f, w, h, pic=pic: pic if f == 'south' else pic[:, ::-1],
                        {'origin': [8, 8, 8], 'axis': 'x', 'angle': ang}, ('north', 'south')))
    return out


def brim(under):
    """The sombrero's brim, 20 across: black felt, a rope of gold round its edge, a stepped scroll of gold and red inside it."""
    a = blank(20, 20)
    for y in range(20):
        for x in range(20):
            dx, dy = x - 9.5, y - 9.5
            d, t = math.hypot(dx, dy), math.atan2(dy, dx)
            c = CLOTH[1] if d < 6 or under else CLOTH[2] if dx + dy < -3 else CLOTH[1]
            k = int((t + math.pi) / (2 * math.pi) * 24)
            if d >= 8.7:
                c = GOLD[4 if k % 2 else 2]
            elif not under and 6.7 <= d < 7.7:
                c = GOLD[3] if k % 3 else cal.RED[1]
            px(a, x, y, c)
    return a


def crown(face, w, h):
    a = shade(CLOTH, 1)(face, w, h)
    if face in SIDE:
        for x in range(w):
            px(a, x, h - 1, cal.RED[1] if x % 4 in (1, 2) else GOLD[3])
            if h > 4:
                px(a, x, h - 2, GOLD[2] if x % 2 else GOLD[4])
                if x % 4 == 1:
                    px(a, x, h - 4, GOLD[3])
    return a


def pinch(face, w, h):
    a = shade(CLOTH, 1)(face, w, h)
    if face == 'up':
        for y in range(1, h - 1):
            px(a, w // 2, y, CLOTH[0]), px(a, w // 2 - 1, y, CLOTH[0])
    elif face in ('north', 'south'):
        over(a, ['.G..G.', '..GG..'], {'G': GOLD[3]}, (w - 6) // 2, h - 2)
    return a


def sombrero(boxes):
    """El Sombrero Asesino: a brim that turns up at its rim, a tall pinched crown, a red band."""
    out = boxes(8, 6, 8, [(4, 1), (7, 2), (9, 3), (10, 8)], brim(False), brim(True), relics.gold())
    out += [([4, 7, 4], [8, 5, 8], crown, None, None), ([5, 12, 5], [6, 3, 6], pinch, None, None)]
    for frm, size in (([-2, 7, 4], [1, 1, 8]), ([17, 7, 4], [1, 1, 8]), ([4, 7, -2], [8, 1, 1]), ([4, 7, 17], [8, 1, 1])):
        out.append((frm, size, relics.gold(), None, None))
    return out


SOUND = ['pppppppp',
         'pPGGGGPp',
         'PGKKKKGP',
         'PGKKKKGP',
         'PGKKKKGP',
         'pPGGGGPp',
         'pPPPPPPp',
         'pPKKKKPp',
         'pPPPPPPp']


def guitar():
    """A little requinto: a waisted body of pine edged in dark wood, a rose of gold round its mouth, strings all the way up to the pegs."""
    c = {'p': PINE[1], 'P': PINE[2], 'G': GOLD[3], 'K': INK}

    def top(face, w, h):
        a = over(blank(w, h, PINE[2]), SOUND, c)
        for y in range(h):
            for x in range(w):
                if (x == 0 or y == h - 1) or x == w - 1:
                    px(a, x, y, WOOD[1])
        for y in range(7):
            px(a, w // 2 - 1, y, STEEL[2 if 2 <= y <= 4 else 4]), px(a, w // 2, y, STEEL[1 if 2 <= y <= 4 else 3])
        return a

    def waist(face, w, h):
        a = blank(w, h, PINE[2])
        for y in range(h):
            for x in range(w):
                if x in (0, w - 1) or y == 0:
                    px(a, x, y, WOOD[1])
        for y in range(h):
            px(a, w // 2 - 1, y, STEEL[4]), px(a, w // 2, y, STEEL[3])
        return a

    def frets(face, w, h):
        a = blank(w, h, WOOD[0])
        for y in range(h):
            px(a, 0, y, STEEL[4] if y % 3 else GOLD[4]), px(a, w - 1, y, STEEL[2] if y % 3 else GOLD[2])
        return a
    side = shade(WOOD, 2)
    return [([4, 0, 6.5], [8, 9, 3], faces(side, north=top, south=shade(WOOD, 2)), None, None),
            ([5, 9, 6.5], [6, 4, 3], faces(side, north=waist), None, None),
            ([7, 13, 7], [2, 7, 1], faces(side, north=frets), None, None),
            ([6, 20, 7], [4, 4, 1], faces(side, north=over(side('north', 4, 4), ['....', 'G..G', '.ss.', 'G..G'], {'G': GOLD[4], 's': STEEL[4]})), None, None),
            ([5, 21, 7], [1, 2, 1], relics.gold(), None, None), ([10, 21, 7], [1, 2, 1], relics.gold(), None, None)]


CRACK = ['.....1........',
         '....12........',
         '....2.....1...',
         '...12....12...',
         '...2321.12....',
         '..12..232.....',
         '..1....3......',
         '.......23.....',
         '......12321...',
         '......1...21..']


def cinder(face, w, h):
    """El Gran Meteoro: a potato the size of a house, its skin burnt dark, the light of the fire in it showing through the cracks."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            q = (x * 2 + y * 3) % 17
            k = 2 + (1 if y == 0 or face == 'up' else 0) - (1 if y >= h - 2 or face == 'down' else 0) - (1 if q in (0, 1) else 0)
            px(a, x, y, SKIN[max(0, k)])
    if w >= 10 and h >= 8:
        for y in range(min(h, 10)):
            for x in range(w):
                r = CRACK[y]
                if x < 14 and r[x if face in ('north', 'east', 'up') else 13 - x] != '.':
                    px(a, x, y, FIRE[int(r[x if face in ('north', 'east', 'up') else 13 - x])])
    else:
        for i in range(min(w, h)):
            if i % 3 != 2:
                px(a, i, (i * 2 + 1) % h, FIRE[1 + i % 2])
    return a


butter = shade(CREPE['y'], 1)


def meteor():
    return [([1, 3, 3], [14, 10, 10], cinder, None, None),
            ([4, 1, 4], [8, 2, 8], cinder, None, None),
            ([-1, 5, 5], [2, 6, 6], cinder, None, None), ([15, 5, 5], [2, 6, 6], cinder, None, None),
            ([4, 5, 1], [8, 6, 2], cinder, None, None), ([4, 5, 13], [8, 6, 2], cinder, None, None),
            ([5, 13, 5], [6, 1, 6], butter, None, None),
            ([6, 14, 6], [4, 1, 4], butter, None, None)]


def fried():
    return [([5, 4, 5], [6, 8, 6], crumb, None, None)]


def held(cube, s, turned):
    """{bone: cubes} for gen_weapons.patch: his bones as they are, only what is on them new."""
    return {
        'bottle': bottle(cube, s), 'bottle_liquid': [cube(s, [-12.5, -9.5, -2.5], [5, 7, 5], spirit)],
        'handle': jug(cube, s), 'handle_liquid': [cube(s, [-13.5, -12.5, -3.5], [7, 10, 7], spirit)],
        'molotov': molotov(cube, s, turned), 'comal': comal(cube, s), 'tortilla': tortilla(cube, s),
        'brick': [cube(s, [8.5, -1, -2], [3, 3, 4], brick)], 'tot': [cube(s, [-12, -3, -2], [4, 5, 4], crumb)],
        'potato_gun': gun(cube, s), 'gun_barrels': barrels(cube, s), 'lighter': lighter(cube, s), 'keys': keys(cube, s),
        'torch': torch(cube, s), 'salt_shaker': shaker(cube, s), 'giant_shaker': giant_shaker(cube, s)}
