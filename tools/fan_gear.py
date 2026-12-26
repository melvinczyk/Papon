#!/usr/bin/env python3.11
"""What the stands wear and hold, touched up (2026-12-25, the user: "use the original sombrero from the mod but touch it up a little, same with the baseball cap and the other one"): the three
hats in the shapes they always had, painted clean (one tone a face, its top row lit, its foot in shade, no speckle); the foam lump is a potato now ("like a potato top"). New are the flag's
stick and the maracas: they go through the fist and stand up out of it (ColiseumCrowdRenderer.grip). Rejected on the way: cut-out edges, checkered weaves, a cheese wedge, a domed cap, a taco,
stepped crowns. One texel a unit, in the free rows of arena_fan.png and, in the fiesta's colours, of the dead's three sheets. Run last by gen_band.py and gen_muertos.py band; it changes
nothing but its own bones and rows. Look: tools/fan_view.py out.png [--dead]; --old: with the arms' old hold."""
import json
import math
import os

import numpy as np
from PIL import Image

import calavera as cal
from geo_util import ASSETS

FREE, END = 112, 200                                              # fan_face's row is over it, the rose under it
SIDE = ('north', 'south', 'east', 'west')                         # east is the side on the left of whoever looks at him: lit
STRAW = [(176, 134, 72), (208, 168, 92), (228, 196, 116), (242, 216, 144)]
RED = [(138, 28, 38), (180, 38, 40), (204, 56, 46)]
LEAF = [(30, 86, 58), (44, 116, 64), (62, 144, 74)]
CLOTH = [(18, 62, 48), (28, 92, 56), (40, 120, 64), (70, 150, 82)]
SPUD = [(82, 50, 46), (116, 74, 50), (148, 100, 58), (176, 126, 72), (202, 154, 94), (224, 184, 122)]
WOOD = [(84, 52, 38), (120, 78, 44), (152, 106, 62)]
GOLD = [(156, 98, 34), (212, 156, 50), (248, 210, 92)]
SHELL = [(118, 20, 32), (168, 30, 38), (206, 48, 44), (236, 92, 70)]


def blank(w, h):
    return np.zeros((h, w, 4), np.uint8)


def px(a, x, y, c):
    if 0 <= y < a.shape[0] and 0 <= x < a.shape[1]:
        a[y, x] = (*c, 255)


def lie(face, a):
    """A picture [z][x] (the front row first) as the top or the underside of a box wants it."""
    return a[::-1, ::-1] if face == 'up' else a[:, ::-1]


def plain(ramp):
    """One calm tone a face; its top row lit, its foot in shade."""
    def paint(face, w, h):
        a, n = blank(w, h), {'north': 2, 'east': 2, 'up': 2, 'down': 0}.get(face, 1)
        for y in range(h):
            k = n if face not in SIDE else n + (y == 0 and h > 2) - (y == h - 1 and h > 2)
            for x in range(w):
                px(a, x, y, ramp[max(0, min(3, k))])
        return a
    return paint


def sombrero(c):
    def brim(face, w, h):
        a = blank(w, h)
        if face in SIDE:
            a[:] = (*RED[2 if face in ('north', 'east') else 1], 255)
            return a
        for z in range(h):
            for x in range(w):
                d = max(abs(x + .5 - w / 2), abs(z + .5 - h / 2))
                q = RED[2] if d > w / 2 - 1 else STRAW[1] if w / 2 - 3 < d < w / 2 - 2 or d < 6 else STRAW[2]        # a red edge, one plait inside it, the crown's shadow
                px(a, x, z, STRAW[0] if face == 'down' and d <= w / 2 - 1 else q)
        return lie(face, a)

    def crown(face, w, h):
        a = plain(STRAW)(face, w, h)
        if face in SIDE:
            k = 1 if face in ('north', 'east') else 0
            for x in range(w):
                px(a, x, h - 2, RED[1 + k]), px(a, x, h - 1, LEAF[1 + k])
        else:
            for z in range(3, h - 3):                              # the crease along its top
                px(a, w // 2 - 1, z, STRAW[1]), px(a, w // 2, z, STRAW[1])
        return a
    return [c([-11, 24, -11], [22, 1, 22], brim), c([-5, 25, -5], [10, 5, 10], crown)]


def cap(c):
    """Flat on top, down to his brows; plain (no letter on it: the user)."""
    return [c([-8.5, 23, -8.5], [17, 4, 17], plain(CLOTH)), c([-5, 23, -15.5], [10, 1, 7], plain(CLOTH))]


def lump(x, y, z, cell=3.6, seed=5):
    """Smooth noise in his hat's own space, 0 to 1: a patch of skin runs on round a corner and from one lump to the other."""
    def at(i, j, k):
        n = (i * 73856093 ^ j * 19349663 ^ k * 83492791 ^ seed * 2654435761) & 0xffffffff
        return ((n ^ n >> 13) * 1274126177 & 0xffff) / 0xffff
    q = [v / cell for v in (x, y, z)]
    b = [math.floor(v) for v in q]
    f = [(v - w) ** 2 * (3 - 2 * (v - w)) for v, w in zip(q, b)]
    return sum(at(b[0] + i, b[1] + j, b[2] + k) * (f[0] if i else 1 - f[0]) * (f[1] if j else 1 - f[1]) * (f[2] if k else 1 - f[2]) for i in (0, 1) for j in (0, 1) for k in (0, 1))


# his eyes, by the side they are on and where (as it is seen): a dark crease under a brow of skin, the lit lip of the dimple under it
EYES = {('north', 4): ((11, 1),), ('north', 3): ((3, 1),), ('south', 4): ((5, 2), (12, 1)), ('south', 3): ((3, 1),), ('east', 4): ((6, 1),), ('west', 4): ((3, 2),), ('west', 3): ((4, 1),),
        ('up', 12): ((8, 4),)}


def potato(c):
    """A potato on his head: two lumps painted as one, round, its skin in soft patches, a few eyes in it."""
    def skin(o):
        def paint(face, w, h):
            a = blank(w, h)
            for v in range(h):
                for u in range(w):
                    x, y, z = {'north': (o[0] + u, o[1] + h - 1 - v, o[2] - .5), 'south': (o[0] + w - 1 - u, o[1] + h - 1 - v, -o[2] - .5), 'east': (o[0] - .5, o[1] + h - 1 - v, o[2] + w - 1 - u),
                               'west': (-o[0] - .5, o[1] + h - 1 - v, o[2] + u), 'up': (o[0] + u, o[1] + (4 if w > 12 else 3) - .5, o[2] + v), 'down': (o[0] + u, o[1] - .5, o[2] + v)}[face]
                    x, y, z = x + .5, y + .5, z + .5
                    n = np.array([x / 64, (y - 26) / 20, z / 36])          # out from the middle of one long potato
                    n = n / np.linalg.norm(n)
                    lit = .52 * n[1] - .30 * n[2] - .22 * n[0]
                    k = 2.75 + 1.75 * lit + 2.6 * (lump(x, y, z) - .5) - (.8 if y < 25 else 0)
                    px(a, u, v, SPUD[max(1, min(5, int(round(k))))])
            for u, v in EYES.get((face, w if face == 'up' else h), ()):
                for q, r, k in ((-1, 0, 1), (0, 0, 0), (1, 0, 0), (0, 1, 5), (1, 1, 4), (0, -1, 2), (1, -1, 2)):
                    px(a, u + q, v + r, SPUD[k])
            return lie(face, a) if face not in SIDE else a
        return paint
    return [c(o, z, skin(o)) for o, z in (([-8, 24, -6], [16, 4, 12]), ([-6, 28, -4], [12, 3, 8]))]


def stick(face, w, h):
    """Turned wood, a dark ring every eight."""
    a = blank(w, h)
    for y in range(h):
        px(a, 0, y, WOOD[0 if y % 8 == 7 else 2 if face in ('north', 'east') else 1])
    return a


def knob(face, w, h):
    a = blank(w, h)
    a[:] = (*GOLD[2 if face in ('down', 'north', 'east') else 1], 255)
    return a


def flag(c):
    # (the stick first: ColiseumCrowdRenderer.bake takes the cloth's place from it)
    return [c([9.5, -15, -.5], [1, 24, 1], stick), c([9, -17, -1], [2, 2, 2], knob)]


def gourd(face, w, h):
    """Red, a yellow stripe and a green one round it. (It hangs from his arm: the pictures are upside down on it.)"""
    a, k = blank(w, h), 1 if face in ('north', 'east') else 0
    for y in range(h):
        q = SHELL[3] if face == 'down' else SHELL[0] if face == 'up' else SHELL[2 + k] if y == 0 else SHELL[0] if y == h - 1 else SHELL[1 + k]
        if h == 6 and face in SIDE:
            q = {2: GOLD[1 + k], 3: LEAF[1 + k]}.get(y, q)
        for x in range(w):
            px(a, x, y, q)
    return a[::-1]


def maraca(c, x):
    return [c([x - .5, -2, -.5], [1, 11, 1], stick), c([x - 2.5, -8, -2.5], [5, 6, 5], gourd), c([x - 1.5, -9, -1.5], [3, 8, 3], gourd)]


MAKE = {'sombrero': sombrero, 'cap': cap, 'foam_hat': potato, 'flag': flag, 'maraca_r': lambda c: maraca(c, -10), 'maraca_l': lambda c: maraca(c, 10)}
FIST = {'flag': [10.0, 6.0, 0.0], 'maraca_r': [-10.0, 6.0, 0.0], 'maraca_l': [10.0, 6.0, 0.0]}      # they turn in the middle of the fist


def fiesta(look):
    """bone: {living colour: the dead's}."""
    a, hi, b, _ = cal.FIESTA[look]
    cloth = {'marigold': cal.PURPLE, 'turquesa': cal.ROSA, 'rosa': cal.TURQ}[look]
    dark = [(44, 32, 60), (62, 46, 78), (80, 60, 98), (104, 80, 120)]
    d = lambda c, k: tuple(int(v * k) for v in c)
    straw = [(150, 100, 60), (180, 128, 74), (206, 158, 94), (228, 188, 120)] if look == 'turquesa' else dark
    felt = [d(cloth[0], .75), cloth[0], cloth[1], cloth[2]]
    return {'sombrero': {**dict(zip(STRAW, straw)), **dict(zip(RED, (d(a, .6), d(a, .8), a))), **dict(zip(LEAF, (d(b, .6), d(b, .8), b)))},
            'cap': dict(zip(CLOTH, felt)),
            'foam_hat': dict(zip(SPUD, (d(cal.MARIGOLD[0], .7), cal.MARIGOLD[0], (214, 104, 24), cal.MARIGOLD[1], (255, 180, 44), cal.MARIGOLD[2]))),
            'maraca_r': {**dict(zip(SHELL, felt)), LEAF[1]: d(a, .8), LEAF[2]: a}}


def patch(root=ASSETS):
    from gen_weapons import Sheet, cube
    from gen_muertos_papon import rect_list
    path = os.path.join(root, 'geo/entity/arena_fan.geo.json')
    geo = json.load(open(path))
    by = {b['name']: b for b in geo['minecraft:geometry'][0]['bones']}
    s = Sheet(FREE)

    def box(o, z, paint):                                          # (a side's picture is kept mirrored on the sheet: it is painted here as it is seen)
        return cube(s, o, z, lambda f, w, h: paint(f, w, h)[:, ::-1] if f in SIDE else paint(f, w, h))
    for name, make in MAKE.items():
        s.tag = name.split('_')[0]                                 # (each thing its own pictures: the dead's are other colours)
        by[name]['cubes'] = make(box)
        by[name]['pivot'] = FIST.get(name, by[name]['pivot'])
        assert all(float(v).is_integer() for q in by[name]['cubes'] for v in q['size']), name
    s.pack()
    assert max(y + a.shape[0] for (_, y), a in s.put) <= END, 'the rows between the faces and the rose are full'
    with open(path, 'w', newline='\n') as f:
        json.dump(geo, f, separators=(',', ':'))
    for sheet, look in (('arena_fan', None), ('arena_fan_muertos', 'marigold'), ('arena_fan_muertos_1', 'turquesa'), ('arena_fan_muertos_2', 'rosa')):
        p = os.path.join(root, 'textures/entity/%s.png' % sheet)
        im = np.asarray(Image.open(p).convert('RGBA')).copy()
        im[FREE:END] = 0
        for (x, y), a in s.put:
            im[y:y + a.shape[0], x:x + a.shape[1]] = a
        for name, to in (fiesta(look) if look else {}).items():
            for x, y, w, h in set(rect_list(by[name]['cubes'])):
                src = im[y:y + h, x:x + w].copy()
                for c, d in to.items():
                    im[y:y + h, x:x + w][(src[..., :3] == c).all(-1) & (src[..., 3] > 0)] = (*d, 255)
        Image.fromarray(im, 'RGBA').save(p)


if __name__ == '__main__':
    patch()
