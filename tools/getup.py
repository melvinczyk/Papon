#!/usr/bin/env python3
"""What he wears, and what else is thrown about in phases one and two (2026-12-22; built by gen_weapons.py). His apron, the toque and the
mustache he rips off, the butter, the crown and the wings of fries keep their shapes and colours to the cube (the user: "keep the original
style"): only the painting is cleaned up, over the cubes gen_vendor.py made. New: the vegetables the crowd throws, and the pictures of the
things the renderer draws itself (the mash wave, La Ola's salsa, El Machacador)."""
import geo_util
import json
import math
import os

import numpy as np
from PIL import Image

import calavera as cal
import gear
import rations
import relics
from gear import SIDE, over, shade
from relics import GOLD, blank, px

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
SPAN = {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}
RED = [(96, 16, 38), (146, 24, 40), (190, 36, 42), (224, 66, 52)]
TOMATO = [(110, 16, 38), (168, 28, 38), (214, 48, 40), (240, 92, 58), (255, 164, 120)]
CARROT = [(150, 58, 26), (206, 92, 24), (240, 132, 34), (255, 176, 72), (255, 214, 130)]
CABBAGE = [(38, 88, 56), (70, 132, 62), (118, 176, 78), (172, 214, 110), (220, 240, 168)]
MASH = [(168, 118, 74), (206, 164, 104), (232, 202, 142), (248, 228, 178), (255, 246, 214)]
GRAVY = [(64, 30, 26), (100, 50, 32), (140, 78, 42), (186, 118, 66)]
SALSA = [(84, 10, 30), (128, 18, 32), (174, 28, 34), (210, 48, 38), (240, 96, 60)]
STEEL = gear.STEEL


# ===================================================================== what he wears: his own shapes and colours, only the painting cleaned up

AP = [(134, 22, 30), (158, 28, 30), (186, 34, 32), (212, 56, 46)]
WHITE = [(176, 172, 184), (208, 206, 204), (232, 231, 224), (246, 246, 240), (255, 255, 252)]
STACHE = [(10, 8, 14), (24, 20, 26), (50, 48, 60), (104, 104, 120)]
FRIED = [(184, 120, 44), (220, 170, 66), (238, 194, 84), (250, 214, 110)]
PAT = [(214, 168, 64), (238, 206, 98), (250, 226, 120), (255, 244, 186)]


def same(s, cubes, paint):
    """The cubes as they are, painted again: paint(i, face, w, h) for the i-th."""
    out = []
    for i, c in enumerate(cubes):
        size = [math.ceil(v) for v in c['size']]
        uv = {}
        for f, (a, b) in SPAN.items():
            w, h = size[a], size[b]
            if w and h:
                uv[f] = {'uv': None, 'uv_size': [w, h]}
                s.add(paint(i, f, w, h), uv[f])
        out.append(dict(c, uv=uv))
        out[-1].pop('mirror', None)
    return out


def grid(w, h, ramp, k):
    """A picture from k(x, y), a step of the ramp."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            px(a, x, y, ramp[max(0, min(len(ramp) - 1, k(x, y)))])
    return a


def apron(i, face, w, h):
    """Red, its white trim, the pocket: lit along the top of the cloth and the left, a hem at its foot."""
    a = grid(w, h, AP, lambda x, y: 1 if face == 'down' or y == h - 1 or x == w - 1 and w > 1 else 3 if x == 0 and w > 1 or y == 1 else 2)
    if face == 'north' and w == 12:
        for x in range(w):
            px(a, x, 0, WHITE[2 if x == w - 1 else 3])
        for x in range(4, 8):
            px(a, x, 2, AP[0])
    elif face == 'up':
        a[:] = grid(w, h, WHITE, lambda x, y: 3)
    return a


def toque(i, face, w, h):
    """The band, its stitched foot; the puff, a pleat every third texel, the light rolling off it to the right and under."""
    if face in SIDE:
        if i == 0:
            return grid(w, h, WHITE, lambda x, y: 1 if y == h - 1 else 2 if y == 0 or x > w - 3 else 3)
        return grid(w, h, WHITE, lambda x, y: (1 if x % 3 == 0 else 4 if x % 3 == 1 and y < 3 else 3) - (1 if y == h - 1 else 0))
    if face == 'down':
        return grid(w, h, WHITE, lambda x, y: 1)

    def top(x, y):
        dx, dy = x - (w - 1) / 2, y - (h - 1) / 2
        r = max(abs(dx), abs(dy)) / (w / 2)
        return 4 if r < 0.45 else 3 - (1 if r > 0.6 and (x if abs(dy) > abs(dx) else y) % 3 == 0 else 0)
    return grid(w, h, WHITE, top)


def mustache(i, face, w, h):
    """Too black, too shiny: one clean shine along the top of the hair; the strip of glue; the price tag on its string."""
    if i == 1:
        return grid(w, h, [(186, 152, 98), (214, 184, 128)], lambda x, y: 0 if x == w - 1 else 1)
    if i == 8:
        return grid(w, h, WHITE, lambda x, y: 2)
    if i == 9:
        a = grid(w, h, WHITE, lambda x, y: 2 if x == w - 1 and y == h - 1 else 3)
        px(a, 0, 0, (200, 30, 30))
        return a
    if face == 'down':
        return grid(w, h, STACHE, lambda x, y: 0)
    if face == 'up':
        return grid(w, h, STACHE, lambda x, y: 1)
    return grid(w, h, STACHE, lambda x, y: (3 if w > 4 and x in (2, 7) or w == 2 and x == 0 else 2) if y == 0 else 0 if y == h - 1 else 1)


def butter(i, face, w, h):
    """The pat, the puddle under it, its two runs: a gloss along the top and the left."""
    a = grid(w, h, PAT, lambda x, y: 0 if face == 'down' else (3 if x == 0 or y == 0 else 2) if face == 'up' and w > 2 else 0 if y == h - 1 and h > 1 else 1 if x == w - 1 and w > 1 else 2)
    if i == 0 and face == 'up':
        px(a, 1, 1, PAT[3])
        px(a, 2, 1, PAT[3])
    return a


def fried(along, w, h, e, q, n, dark=0):
    """A crinkle-cut face: a ridge every other texel from its far end e, its upper edge lit, the lower in shade, the far end browned."""
    def k(x, y):
        c, r = e(x, y), q(x, y)
        if c == 0:
            return 0
        return (2 if c % 2 else 1) + (1 if r == 0 and c % 2 else 0) - dark
    a = grid(w, h, FRIED, k)
    for y in range(h):
        for x in range(w):
            if e(x, y) % 9 == 5 and q(x, y) == (e(x, y) // 9) % n:
                px(a, x, y, (255, 250, 232))                          # a grain of salt
    return a


def standing(i, face, w, h):
    """The crown: eight fries on end, and the slab they stand on, crinkle-cut too."""
    if i == 8:
        if face in ('up', 'down'):
            return grid(w, h, FRIED, lambda x, y: (1 if min(x, y, w - 1 - x, h - 1 - y) == 0 else 2 if y % 2 else 1) - (1 if face == 'down' else 0))
        return grid(w, h, FRIED, lambda x, y: 1 if x % 2 else 2)
    if face not in SIDE:
        return grid(w, h, FRIED, lambda x, y: 3 if x + y == 0 else 2 if face == 'up' else 0)
    return fried('y', w, h, lambda x, y: y + 1, lambda x, y: x, w)


def feather(left):
    def paint(i, face, w, h):
        if face in ('east', 'west'):
            return grid(w, h, FRIED, lambda x, y: 1 if x + y == 0 else 0)
        flip = left if face != 'south' else not left                 # which way its far end lies on this face
        return fried('x', w, h, (lambda x, y: w - 1 - x) if flip else (lambda x, y: x), lambda x, y: y, h, 1 if face == 'down' else 0)
    return paint


def worn(s, cubes):
    """His, on his own sheet: {bone: cubes}. The crown is the only thing of his that glows: its pictures are kept apart (Sheet.tag)."""
    out = {'apron': same(s, cubes['apron'], apron), 'butter': same(s, cubes['butter'], butter)}
    for side in 'rl':
        for i in range(1, 8):
            b = 'fry_%s%d' % (side, i)
            out[b] = same(s, cubes[b], feather(side == 'l'))
            for c in out[b]:
                c['origin'][2] = 8 + 0.03 * i                         # a hair apart, so they do not flicker where they cross
    if 'toque' in cubes:                                              # the truck scene's disguise
        out.update(toque=same(s, cubes['toque'], toque), mustache=same(s, cubes['mustache'], mustache))
    s.tag = 'glow'
    out['fry_crown'] = same(s, cubes['fry_crown'], standing)
    s.tag = ''
    return out


def disguise(Sheet):
    """The vendor's hat, mustache and apron, painted again in his model (rows 52 on of its sheet are free)."""
    path = os.path.join(ASSETS, 'geo/entity/taco_vendor.geo.json')
    geo, s = json.load(open(path)), Sheet(52, 128)
    for b in geo['minecraft:geometry'][0]['bones']:
        if b['name'] in ('toque', 'mustache', 'apron'):
            b['cubes'] = same(s, b['cubes'], {'toque': toque, 'mustache': mustache, 'apron': apron}[b['name']])
    s.pack()
    with open(path, 'w', newline='\n') as f:
        json.dump(geo_util.settle(geo), f, separators=(',', ':'))
    p = os.path.join(ASSETS, 'textures/entity/taco_vendor.png')
    im = np.asarray(Image.open(p).convert('RGBA')).copy()
    im[52:] = 0
    # one head of hair, whichever of his models he is in: the boss's
    boss = {b['name']: b for b in json.load(open(os.path.join(ASSETS, 'geo/entity/papon_boss.geo.json')))['minecraft:geometry'][0]['bones']}
    his = np.asarray(Image.open(os.path.join(ASSETS, 'textures/entity/papon_boss.png')).convert('RGBA'))
    for b in geo['minecraft:geometry'][0]['bones']:
        if b['name'] in ('hair', 'wisps'):
            for c, d in zip(b['cubes'], boss[b['name']]['cubes']):
                assert c['size'] == d['size']
                w, h, z = (math.ceil(v) for v in c['size'])
                (x, y), (u, v) = geo_util.corner(c), geo_util.corner(d)
                im[y:y + h + z, x:x + 2 * (w + z)] = his[v:v + h + z, u:u + 2 * (w + z)]
    for (x, y), a in s.put:
        im[y:y + a.shape[0], x:x + a.shape[1]] = a
    Image.fromarray(im, 'RGBA').save(p)


# ===================================================================== what the crowd throws

def ball(ramp):
    """A round thing's skin: light from the upper left, a gloss on it, its foot in shade."""
    def paint(face, w, h):
        a = blank(w, h)
        for y in range(h):
            for x in range(w):
                dx, dy = (x + 0.5) / w - 0.32, (y + 0.5) / h - 0.28
                v = 3.7 - 3.6 * math.hypot(dx, dy) + (0.4 if face == 'up' else -1.2 if face == 'down' else 0)
                px(a, x, y, ramp[max(0, min(3, int(v)))])
        if w >= 6 and h >= 4 and face != 'down':
            px(a, 2, 1, ramp[4])
            px(a, 1, 1, ramp[4])
        return a
    return paint


STAR = ['g..G..g.', '.gG.Gg..', '..ggG...', 'GgglgggG', '..Ggg...', '.gG.gG..', 'g...g..G', '........']


def tomato():
    p = ball(TOMATO)
    g = {'g': cal.LEAF[1], 'G': cal.LEAF[0], 'l': (120, 190, 90)}
    return [([-4, -3, -4], [8, 6, 8], p, None, None), ([-3, -4, -3], [6, 8, 6], p, None, None), ([-5, -2, -3], [10, 4, 6], p, None, None), ([-3, -2, -5], [6, 4, 10], p, None, None),
            ([-4, 4.05, -4], [8, 0, 8], lambda f, w, h: relics.rows(STAR, g), None, ('up', 'down')),
            ([-0.5, 4, -0.5], [1, 2, 1], shade(cal.LEAF), None, None)]


def rooty(i):
    def paint(face, w, h):
        a = blank(w, h)
        for y in range(h):
            for x in range(w):
                k = (3 if x == 0 else 1 if x == w - 1 else 2) + (1 if face == 'up' else -1 if face == 'down' else 0)
                if y == (1 + i) % h and x > 0 and face in SIDE:
                    k -= 1                                            # a crease round it
                px(a, x, y, CARROT[max(0, min(4, k))])
        return a
    return paint


FROND = ['.l...l.', 'glg.lgl', '.gl.lg.', 'l.g.g.l', 'glgGglg', '.gGGGg.', '..gGg..', '...G...']


def carrot():
    f = relics.rows(FROND, {'l': (150, 206, 96), 'g': cal.LEAF[1], 'G': cal.LEAF[0]})
    out = [([-w / 2, y, -w / 2], [w, n, w], rooty(i), None, None) for i, (w, y, n) in enumerate(((5, 2, 4), (4, -2, 4), (3, -6, 4), (2, -9, 3), (1, -11, 2)))]
    for a in (45, -45):
        out.append(([-3.5, 5.6, 0], [7, 8, 0], lambda face, w, h: f, {'origin': [0, 6, 0], 'axis': 'y', 'angle': a}, ('north', 'south')))
    return out


def leafy(i):
    """Cabbage: leaves wrapped over one another, a pale rib up each, its veins off it, a frilled light edge."""
    def paint(face, w, h):
        a = blank(w, h)
        for y in range(h):
            for x in range(w):
                d = abs(x - w // 2)
                k = 3 if y < h * 0.4 else 2                          # paler toward its frilled edge
                if d == 0 or d == y - h // 3 and d < w // 2 or face == 'up' and d == abs(y - h // 2):
                    k += 1                                            # the rib, a vein off it either way
                if y == 0 and face in SIDE:
                    k = 4
                if y == h - 1 and face in SIDE or face == 'down':
                    k = 1
                px(a, x, y, CABBAGE[k])
        return a
    return paint


def cabbage():
    return [([-4, -4, -4], [8, 8, 8], leafy(0), None, None), ([-5, -3, -3], [10, 5, 6], leafy(1), None, None), ([-3, -3.5, -5], [6, 6, 10], leafy(2), None, None),
            ([-3, 3, -3], [6, 2, 6], leafy(3), None, None),
            ([-5, -4.5, -2], [2, 7, 5], leafy(1), {'origin': [-5, -4, 0], 'axis': 'z', 'angle': 22.5}, None),
            ([3, -4.5, -3], [2, 7, 5], leafy(2), {'origin': [5, -4, 0], 'axis': 'z', 'angle': -22.5}, None)]


def items():
    return {'fx_tomato': (tomato(), 0.8, (0, 0, 0)), 'fx_carrot': (carrot(), 0.62, (0, 1, 0)), 'fx_cabbage': (cabbage(), 0.85, (0, 0, 0))}


# ===================================================================== drawn by the renderer

def ripple(x, y, n, seed):
    """Smooth, tiling at n."""
    q = 2 * math.pi / n
    return (math.sin(q * (x + 2 * math.sin(q * y + seed)) * 1 + seed) + 0.7 * math.sin(q * (2 * x - y) + 2.1 * seed) + 0.6 * math.sin(q * (x + 3 * y) + 0.7 * seed)) / 2.3


def mash_wave():
    """32 x 32, tiled round the ring: heaped mash in soft lobes, lit on their tops, forked through; gravy runs down off the crest."""
    a = blank(32, 32)
    lobes = [(5, 12, 7), (16, 10, 8), (27, 13, 7), (0, 21, 8), (11, 22, 8), (22, 21, 8), (6, 31, 8), (17, 32, 8), (28, 31, 8)]
    for y in range(32):
        for x in range(32):
            k = 0
            for lx, ly, r in lobes:                              # the nearest in front wins: the lower ones overlap the ones above
                dx = (x - lx + 16) % 32 - 16
                d = math.hypot(dx / 1.15, y - ly) / r
                if d < 1:
                    k = 4.4 - 3.0 * math.hypot(dx / r + 0.35, (y - ly) / r + 0.62) + (0.8 if d < 0.6 else 0.4)
                    if d > 0.9:
                        k = min(k, 1.2)
            px(a, x, y, MASH[max(0, min(4, int(k)))])
    run = [3, 3, 4, 6, 9, 10, 8, 5, 4, 3, 4, 5, 5, 4, 4, 7, 12, 14, 13, 8, 5, 4, 3, 3, 4, 6, 8, 8, 6, 4, 3, 3]
    for x in range(32):
        for y in range(run[x]):
            n = run[(x + 1) % 32]
            k = 3 if y == 0 else 2 if y < 2 or run[x - 1] <= y else 0 if y == run[x] - 1 else 1
            if run[x] > 7 and y == run[x] - 3 and n >= run[x] - 2:
                k = 3                                                 # the bead's gleam
            px(a, x, y, GRAVY[k])
        px(a, x, run[x], MASH[1])
    for x, y in ((13, 6), (24, 16), (3, 25), (19, 27)):           # chives
        px(a, x, y, cal.LEAF[1])
        px(a, x + 1, y - 1, (96, 176, 74))
    return a


CHUNKS = [('T', 3, 9), ('o', 12, 7), ('T', 20, 11), ('c', 28, 8), ('o', 6, 17), ('c', 14, 15), ('T', 25, 19), ('o', 18, 22), ('T', 9, 25), ('c', 2, 23), ('o', 28, 28), ('T', 17, 29), ('c', 22, 26), ('p', 0, 13), ('p', 23, 5), ('p', 11, 20)]
BIT = {'T': (['.hhr.', 'hrrrd', 'rsrrd', '.rdd.'], {'h': (255, 170, 128), 'r': (236, 82, 54), 's': (255, 206, 110), 'd': (140, 18, 34)}),
       'o': (['ww.', 'wvw', '.wd'], {'w': (255, 244, 224), 'v': (228, 200, 206), 'd': (186, 140, 156)}),
       'c': (['.g.', 'gGg', '.G.'], {'g': (92, 176, 66), 'G': (38, 108, 54)}),
       'p': (['ggG', 'gyG'], {'g': (70, 160, 70), 'G': (30, 92, 56), 'y': (244, 236, 180)})}


def salsa_wave():
    """32 x 128, sixteen texels a block both ways along La Ola (the renderer's CURL): v runs up its back (0), over the crest (CREST) and down
    the curl: streaks of salsa drawn up it, a lit lip of pink froth at the crest, diced tomato, onion, coriander and chilli riding in it."""
    n, crest = 128, 50
    a = blank(32, n)
    for y in range(n):
        for x in range(32):
            t = ripple(x, y / 4, 32, 1.3) * 0.9 + 0.5 * math.sin(2 * math.pi * (3 * x / 32) + 2 * math.pi * y / 64)
            k = 2.1 + 0.8 * t + 1.4 * math.exp(-((y - crest) / 11) ** 2) - max(0, min(0.8, (y - 86) / 40))
            px(a, x, y, SALSA[max(0, min(4, int(k)))])
    for x in range(32):
        y = crest + round(2.2 * math.sin(2 * math.pi * x / 16) + 1.2 * math.sin(2 * math.pi * x * 3 / 32))
        for d, c in ((-1, (255, 232, 214)), (0, (255, 206, 178)), (1, (255, 206, 178)), (2, (255, 158, 122)), (3, (255, 158, 122))):
            if d not in (-1, 3) or x % 5 < 3:
                px(a, x, y + d, c)
    for i in range(3):
        for k, x, y in CHUNKS:
            art, c = BIT[k]
            y = y * 41 // 32 + i * 42
            for j, r in enumerate(art):
                for q, o in enumerate(r):
                    if o in c and y + j < n:
                        px(a, (x + i * 11 + q) % 32, y + j, c[o])
    return a


def flood_wave():
    """Los Cinco Soles, the fourth: the same wave of the sea (salsa_wave's streaks and crest), foam where its froth was, nothing diced in it."""
    keep = dict(BIT)
    try:
        for k in BIT: BIT[k] = ([], {})
        a = salsa_wave()
    finally: BIT.update(keep)
    sea = [(8, 34, 78), (14, 62, 118), (24, 98, 156), (52, 146, 190), (112, 200, 214)]
    foam = {(255, 232, 214): (255, 255, 255), (255, 206, 178): (226, 248, 250), (255, 158, 122): (158, 222, 230)}
    for y in range(len(a)):
        for x in range(len(a[0])):
            c = tuple(int(v) for v in a[y][x][:3])
            px(a, x, y, foam.get(c) or sea[min(range(5), key=lambda i: sum(abs(int(p) - q) for p, q in zip(SALSA[i], c)))])
    return a


def masher():
    """El Machacador's atlas, 128 x 128, sixteen texels a block: 0,0 the plate's top (4 x 4 blocks, tiling); 64,0 its underside, mash stuck to
    it; 0,64 an edge (64 x 22) with its bevel; 64,64 the handle's red wood (64 x 16, the grain along it); 64,80 the steel of the shaft
    (16 x 48); 80,80 the brass of its collars (16 x 16)."""
    a = blank(128, 128)
    for y in range(64):
        for x in range(64):
            g = ripple(x, y * 4, 64, 2.0) * 0.5 + 0.35 * math.sin(2 * math.pi * (y * 7 + x // 9 * 3) / 32)      # brushed
            k = 3 + (1 if g > 0.45 else -1 if g < -0.5 else 0)
            u, v = x % 32, y % 32
            if u == 0 or v == 0:
                k = 1                                                 # the plates it is made of
            elif u == 1 or v == 1:
                k = 4
            px(a, x, y, STEEL[k])
            q = ripple(x, y, 64, 4.4) + 0.5 * ripple(x * 2, y * 2, 64, 1.2)
            k2 = 2 if u and v else 1
            if (y * 3 + x) % 16 == 0:
                k2 += 1
            c = STEEL[k2]
            if q > 0.18:                                              # the last lot, stuck to it
                e = q - 0.18
                c = MASH[1 if e < 0.10 else 2 if e < 0.3 else 3 if e < 0.7 else 4]
                if e >= 0.3 and (x * 5 + y * 11) % 53 == 0:
                    c = rations.SPUD[1]                              # skin in it
            px(a, 64 + x, y, c)
    for i in range(2):
        for j in range(2):
            for ox, oy in ((4, 4), (27, 4), (4, 27), (27, 27)):
                x, y = i * 32 + ox, j * 32 + oy
                for r, row in enumerate(['.hh.', 'hmmd', 'hmmd', '.dd.']):
                    for q, o in enumerate(row):
                        if o != '.':
                            px(a, x + q, y + r, STEEL[{'h': 5, 'm': 3, 'd': 1}[o]])
    for y in range(22):
        for x in range(64):
            k = 5 if y < 2 else 4 if y < 4 else 1 if y == 4 else 2 if y < 17 else 3 if y < 20 else 1
            if 5 <= y < 17 and (x + y) % 21 < 3:
                k = 3
            px(a, x, 64 + y, STEEL[k])
            if y > 15 and ripple(x, 9, 64, 3.1) > 0.25 - (y - 15) * 0.09:
                px(a, x, 64 + y, MASH[3 if y < 20 else 2])
    for y in range(16):
        for x in range(64):
            k = 3 if y in (1, 2, 3) else 2 if y < 11 else 1 if y < 15 else 0
            c = RED[k]
            if (y * 13 + x // 11 * 5) % 17 == 0 and y > 3:
                c = RED[max(0, k - 1)]                                # grain
            if (x % 64 < 4 or 57 <= x % 64 < 59) and y:
                c = gear.PINE[2 if y < 9 else 1]                      # worn through to the wood where it is held
            px(a, 64 + x, 64 + y, c)
    for y in range(48):
        for x in range(16):
            k = (2, 3, 5, 5, 4, 3, 3, 3, 3, 2, 2, 2, 2, 1, 1, 1)[x]
            px(a, 64 + x, 80 + y, STEEL[k])
    for y in range(16):
        for x in range(16):
            k = 5 if x in (2, 3) else 3 if x < 9 else 2 if x < 14 else 1
            px(a, 80 + x, 80 + y, GOLD[max(0, min(len(GOLD) - 1, k - (1 if y in (0, 15) else 0) - (2 if y in (5, 10) else 0)))])
    return a


def pictures():
    for name, fn in (('mash_wave', mash_wave), ('salsa_wave', salsa_wave), ('flood_wave', flood_wave), ('masher', masher)):
        Image.fromarray(fn(), 'RGBA').save(os.path.join(ASSETS, 'textures/entity/%s.png' % name))
