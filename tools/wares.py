#!/usr/bin/env python3.11
"""What the other Papons wear and hold, touched up (2026-12-25, the user, after the stands' hats: "do them all"): the tacos, the truck line's and the mourners' hats (the stands' own, fan_gear),
the wandering Papon's hat and kit, Gerbin's kitchen, Don Pollo's chicken and phone. The shapes they always had, at most a corner taken off, painted clean: one tone a side, lit on top, dark at
its foot, no speckle and no checkers. Each rig's pictures go into the free rows of its own sheet; nothing else on it changes. Run last by gen_model, gen_vendor, gen_customers, gen_gerbin and
gen_finale_mourner (wares.patch(rig)).    python3.11 tools/wares.py [rig ...]"""
import json
import os
import sys

import numpy as np
from PIL import Image

import fan_gear as fan
from fan_gear import GOLD, LEAF, RED, SIDE, STRAW, WOOD, blank, lie, plain, px, stick
from geo_util import ASSETS

CORN = [(164, 106, 44), (208, 152, 62), (234, 188, 88), (250, 218, 128)]
MEAT = [(74, 42, 36), (104, 60, 42), (134, 80, 50), (160, 102, 62)]
TOMATO = [(126, 24, 36), (172, 34, 38), (208, 52, 44), (236, 100, 74)]
LETTUCE = [(44, 98, 50), (76, 140, 58), (116, 176, 72), (166, 208, 104)]
CANVAS = [(42, 64, 48), (60, 90, 54), (80, 114, 62), (104, 140, 76)]
LEATHER = [(70, 40, 34), (102, 60, 40), (134, 84, 50)]
BURLAP = [(142, 104, 66), (176, 134, 84), (204, 164, 108), (226, 192, 136)]
STEEL = [(76, 86, 110), (124, 136, 154), (172, 182, 192), (222, 228, 230)]
CREAM = [(188, 172, 146), (222, 208, 178), (242, 232, 206), (252, 246, 228)]
ROAST = [(98, 48, 30), (142, 76, 38), (182, 106, 48), (216, 146, 74)]
BONE = [(190, 176, 154), (222, 210, 186), (240, 232, 212), (252, 248, 234)]
WATER = [(74, 128, 176), (108, 164, 204), (156, 202, 226), (226, 242, 248)]
BLUE = [(28, 52, 104), (38, 78, 150), (54, 106, 188), (96, 150, 220)]
INK = (28, 28, 38)


def lit(face):
    return {'north': 1, 'east': 1, 'up': 1}.get(face, 0)


# ===================================================================== tacos

def taco(c, at, long=5, tall=2, along='z'):
    """A corn shell folded round its foot, open at the top, what is in it standing out of it."""
    x, y, z = at

    def turn(o, s):
        return ([x + o[2], y + o[1], z + o[0]], [s[2], s[1], s[0]]) if along == 'x' else ([x + o[0], y + o[1], z + o[2]], s)

    def shell(face, w, h):
        a = plain(CORN)(face, w, h)
        if face == 'up':
            a[:] = (*CORN[3], 255)                                 # its lip
        return a

    def filling(face, w, h):
        a, k = blank(w, h), lit(face)
        row = [LETTUCE[1 + k], LETTUCE[2 + k], TOMATO[1 + k], LETTUCE[1 + k], CORN[2 + k]]
        for v in range(h):
            for u in range(w):
                i = v if face in ('up', 'down') and along == 'z' else u
                if face in SIDE and w == 1:
                    i = 0
                px(a, u, v, row[i % 5])
        return a
    # the fold it stands on, its two sides, and the filling between them (three wide on the middle of the old two)
    return [c(*turn([.5, 0, 1], [1, 1, long - 2]), shell), *(c(*turn([i, 1, 0], [1, tall, long]), shell) for i in (-.5, 1.5)), c(*turn([.5, 1, .5], [1, tall + 1, long - 1]), filling)]


# ===================================================================== the wandering Papon

def hat(c):
    """His straw hat: the stands' sombrero in his own size, a red band round it."""
    def brim(face, w, h):
        a = blank(w, h)
        if face in SIDE:
            a[:] = (*STRAW[1 + lit(face)], 255)
            return a
        for z in range(h):
            for x in range(w):
                d = max(abs(x + .5 - w / 2), abs(z + .5 - h / 2))
                px(a, x, z, STRAW[0] if face == 'down' else STRAW[3] if d > w / 2 - 1 else STRAW[1] if w / 2 - 3 < d < w / 2 - 2 or d < 6 else STRAW[2])
        return lie(face, a)

    def crown(face, w, h):
        a = plain(STRAW)(face, w, h)
        if face in SIDE:
            a[h - 1] = (*RED[1 + lit(face)], 255)
        else:
            a[3:h - 3, w // 2 - 1:w // 2 + 1] = (*STRAW[1], 255)
        return a
    return [c([-9, 24, -9], [18, 1, 18], brim), c([-5, 25, -5], [10, 4, 10], crown)]


def bag(face, w, h):
    """Green canvas: a flap over its top, two leather straps buckled over it, a pocket under."""
    a = plain(CANVAS)(face, w, h)
    if face == 'south':
        a[1:5] = (*CANVAS[2], 255)
        a[5] = (*CANVAS[0], 255)                                   # the flap's edge
        a[8:11, 4:8] = (*CANVAS[2], 255)
        a[7, 4:8] = (*CANVAS[0], 255)
    for x in (2, 9):
        if w == 12 and face != 'down':
            a[:7 if face == 'south' else h, x] = (*LEATHER[2 if face in ('south', 'up') else 1], 255)
            if face == 'south':
                px(a, x, 6, GOLD[1])
    return a


def roll(face, w, h):
    """The burlap sack rolled up on top, strapped down; its ends show the roll."""
    a = plain(BURLAP)(face, w, h)
    if w == 3 and face in SIDE:
        a[:] = (*BURLAP[2], 255)
        px(a, 1, 1, BURLAP[0])
    else:
        for x in (2, 9):
            a[:, x] = (*LEATHER[2 if face in ('south', 'up') else 1], 255)
    return a


def slice_(c):
    """The spatula: a wooden handle, a slotted steel blade."""
    def blade(face, w, h):
        a = plain(STEEL)(face, w, h)
        if face in ('north', 'south'):
            a[1:3, 1] = (*STEEL[0], 255)
        return a
    return [c([9.5, -2, -.5], [1, 6, 1], stick), c([8.5, -6, -.5], [3, 4, 1], blade)]


def shaker(c):
    def glass(face, w, h):
        a, k = blank(w, h), lit(face)
        a[:] = (*CREAM[2 + k], 255)
        if face in SIDE:
            a[0] = (*WATER[2 + k], 255)                            # the air over the salt
        return a
    return [c([-11, 2, -1], [2, 1, 2], lambda f, w, h: blank(w, h) + np.array((*RED[1 + lit(f)], 255), np.uint8)), c([-11, 0, -1], [2, 2, 2], glass)]


SODA = {'red': [(130, 22, 36), (184, 32, 40), (222, 60, 52), (242, 118, 92)], 'orange': [(170, 74, 26), (222, 110, 30), (246, 146, 48), (254, 190, 98)],
        'yellow': [(170, 122, 26), (218, 168, 36), (244, 204, 62), (254, 230, 124)], 'green': [(38, 98, 42), (62, 142, 54), (98, 180, 72), (156, 214, 112)]}


def jarrito(flavour):
    """The bottle in his fist: soda up into the neck, a cream label with the fruit on it, a gold cap."""
    r = SODA[flavour]

    def body(face, w, h):
        a = plain(r)(face, w, h)
        if face in SIDE:
            a[1:4] = (*CREAM[2 + lit(face)], 255)
            px(a, 1, 1, LEAF[1]), px(a, 1, 2, r[1])
        return a

    def neck(face, w, h):
        a, k = blank(w, h), lit(face)
        a[:] = (*r[2 + k], 255)
        if face in SIDE:
            a[0] = (*WATER[2 + k], 255)
        return a
    return lambda c: [c([-11, 0, -1], [2, 3, 2], neck), c([-11.5, -5, -1.5], [3, 5, 3], body), c([-11, 3, -1], [2, 1, 2], lambda f, w, h: blank(w, h) + np.array((*GOLD[1 + lit(f)], 255), np.uint8))]


# ===================================================================== Gerbin's kitchen

def tomato(c, at, size=3):
    def skin(face, w, h):
        a = plain(TOMATO)(face, w, h)
        if size == 3:
            if face in ('north', 'east'):
                px(a, 0, 0, TOMATO[2]), px(a, 2, 0, TOMATO[2])     # (one lit pixel at its shoulder)
            if face == 'up':
                for u, v in ((1, 0), (0, 1), (2, 1), (1, 2)):
                    px(a, u, v, LEAF[2])
                px(a, 1, 1, LEAF[0])                               # where the stalk was
        elif face == 'up':
            px(a, 0, 0, LEAF[1])
        return a
    return [c(at, [size] * 3, skin)]


def leaves(face, w, h):
    """A head of lettuce: pale ribs up its sides, the leaves darker between them and at the foot."""
    a = plain(LETTUCE)(face, w, h)
    if face in SIDE and w > 2:
        for x in range(1, w, 3):
            a[max(0, h - 3):h, x] = (*LETTUCE[3 if lit(face) else 2], 255)
    elif face == 'up' and w > 2:
        a[1:-1, 1:-1] = (*LETTUCE[3], 255)                         # its heart
    return a


def lettuce(c, at, size):
    x, y, z = at
    w, h, d = size
    return [c([x + 1, y, z + 1], [w - 2, 1, d - 2], leaves), c([x, y + 1, z], [w, h - 1, d], leaves)]


def brush(c):
    def bristles(face, w, h):
        a, k = blank(w, h), lit(face)
        for x in range(w):
            a[:, x] = (*STRAW[(1 if x % 2 else 2) + k], 255)
        return a
    return [c([4.5, 5, -1], [2, 1, 3], plain([WOOD[0], WOOD[1], WOOD[2], (182, 132, 80)])), c([4.5, 3, -1], [2, 2, 3], bristles)]


def knife(c):
    def blade(face, w, h):
        a = plain(STEEL)(face, w, h)
        if face in ('east', 'west'):
            a[:, 0 if face == 'west' else w - 1] = (*STEEL[3], 255)              # the ground edge, away from him
        return a
    return [c([-6, 5, 0], [1, 3, 1], stick), dict(c([-6, 0, -.5], [1, 5, 2], blade), inflate=-0.3)]


def slats(ramp):
    """Boards, a dark joint between them."""
    def paint(face, w, h):
        a, k = blank(w, h), lit(face)
        for y in range(h):
            a[y] = (*ramp[0 if h > 2 and y % 3 == 2 and face in SIDE else 1 + k], 255)
        return a
    return paint


def tub(rim, wall, inside):
    """An open tub seen from above: its rim, and what is in it."""
    def paint(face, w, h):
        a = plain(wall)(face, w, h)
        if face == 'up':
            a[:] = (*rim, 255)
            a[1:-1, 1:-1] = (*inside, 255)
        elif face in SIDE:
            a[0] = (*rim, 255)
        return a
    return paint


def board(face, w, h):
    a = blank(w, h)
    a[:] = (*BURLAP[2 if face == 'up' else 1 + lit(face)], 255)
    if face == 'up':
        a[2::3] = (*BURLAP[1], 255)                                # its three planks
    return a


def suds(face, w, h):
    """The water in the sink, suds along one side of it."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            px(a, x, y, WATER[1] if face != 'up' else WATER[3] if y < 2 else WATER[2] if y < 3 else WATER[1])
    return a


def shreds(face, w, h):
    a, k = blank(w, h), lit(face)
    for x in range(w):
        a[:, x] = (*LETTUCE[(1 if x % 2 else 2) + k], 255)
    return a


def chop(c):
    return [c([-4, 12.8, -16], [7, 1, 9], board), c([7, 12.8, -16], [5, 4, 6], slats(BURLAP)), *lettuce(c, [8, 16.8 - 1, -15], [3, 3, 4]),
            c([-12, 12.8, -15], [5, 3, 5], tub(BLUE[3], BLUE, LETTUCE[2]))]


def sink(c):
    return [c([-13, 12.8, -15], [6, 3, 6], tub(BURLAP[3], BURLAP, BURLAP[0])), *tomato(c, [-12, 15.8, -14], 2), *tomato(c, [-10, 15.8, -12], 2),
            c([7, 12.8, -14], [5, 2, 5], tub(BLUE[3], BLUE, WATER[1])), *tomato(c, [8, 14.3, -13], 2), dict(c([-5.5, 11.6, -15], [8, 1, 8], suds), inflate=-0.2)]


# ===================================================================== Don Pollo

def drumstick(c):
    return [c([5.5, 8.5, -5.5], [3, 3, 3], plain(ROAST)), c([6, 9, -6.5], [2, 2, 1], plain(ROAST)), c([6.5, 9.5, -7.5], [1, 1, 1], plain(BONE)), c([6, 9.5, -8.5], [2, 1, 1], plain(BONE))]


def phone(c):
    def case(face, w, h):
        a = blank(w, h)
        a[:] = (*INK, 255)
        if face == 'north':
            a[0:3] = (*BLUE[2], 255)
            a[0] = (*BLUE[3], 255)
        elif face == 'south':
            px(a, 0, 0, STEEL[1])                                  # its camera
        return a
    return [c([-8, 7.5, -3.5], [2, 4, 1], case)]


HATS = {'sombrero': fan.sombrero, 'cap': lambda c: fan.cap(c)}
HELD = {'taco': lambda c: taco(c, [-11, 2, -9])}
# {rig: ((the first free row, the end of them), {bone: its boxes})}
RIGS = {                                                          # (rows 104 and down: npc_face.py)
    'wandering_papon': ((202, 256), {'hat': hat, 'backpack': lambda c: [c([-6, 7, 8], [12, 12, 4], bag), c([-6, 19, 8.5], [12, 3, 3], roll)],
                                     'backpack_ground': lambda c: [c([-23, 0, 4], [12, 12, 4], bag)], 'spatula': slice_, 'shaker': shaker,
                                     'taco_a': lambda c: taco(c, [-4.5, 6, -16], 4, 1, 'x'), 'taco_b': lambda c: taco(c, [.5, 6, -16], 4, 1, 'x'),
                                     **{'jarrito_' + f: jarrito(f) for f in SODA}}),
    'customer_papon': ((64, 128), {**HATS, **HELD}),
    'finale_mourner': ((88, 256), {**HATS, **HELD}),
    'taco_vendor': ((74, 128), {'served_taco': HELD['taco']}),
    'don_pollo': ((53, 104), {'taco': lambda c: taco(c, [-8, 8.5, -6.5]), 'drumstick': drumstick, 'phone': phone}),
    'reviewbrah': ((32, 104), {'taco': lambda c: taco(c, [-6.5, 10.5, -6])}),
    'gerbin': ((73, 104), {'knife': knife, 'tomato': lambda c: tomato(c, [-7, 3, -1]), 'brush': brush, 'lettuce_held': lambda c: lettuce(c, [3.5, 2, -2], [4, 4, 4]), 'chop_station': chop,
                           'chop_lettuce': lambda c: lettuce(c, [-3, 13.8, -15], [4, 4, 5]), 'chop_shreds': lambda c: [c([-3, 13.8, -11], [5, 1, 3], shreds), c([-2, 14.8, -10.5], [3, 1, 2], shreds)],
                           'sink_station': sink}),
}


def patch(*names, root=ASSETS):
    from gen_muertos_papon import rect_list
    from gen_weapons import Sheet, cube
    for name in names or RIGS:
        (free, end), make = RIGS[name]
        path, pic = os.path.join(root, 'geo/entity/%s.geo.json' % name), os.path.join(root, 'textures/entity/%s.png' % name)
        geo, im = json.load(open(path)), np.asarray(Image.open(pic).convert('RGBA')).copy()
        bones = geo['minecraft:geometry'][0]['bones']
        s = Sheet(free, im.shape[1])

        def box(o, z, paint):                                      # (painted as it is seen; a side is kept mirrored on the sheet)
            return cube(s, o, z, lambda f, w, h: paint(f, w, h)[:, ::-1] if f in SIDE else paint(f, w, h))
        done = set()
        for b in bones:
            if b['name'] in make:
                b['cubes'] = make[b['name']](box)
                done.add(b['name'])
        assert done == set(make), (name, set(make) - done)
        s.pack()
        assert max(y + a.shape[0] for (_, y), a in s.put) <= end, '%s: the free rows are full' % name
        for b in bones:                                            # nobody else's picture is under them
            for x, y, w, h in rect_list(b.get('cubes', [])) if b['name'] not in make else ():
                assert y + h <= free or y >= end, (name, b['name'], 'has pictures in the rows', x, y, w, h)
        im[free:end] = 0
        for (x, y), a in s.put:
            im[y:y + a.shape[0], x:x + a.shape[1]] = a
        with open(path, 'w', newline='\n') as f:
            json.dump(geo, f, separators=(',', ':'))
        Image.fromarray(im, 'RGBA').save(pic)


if __name__ == '__main__':
    patch(*sys.argv[1:])
