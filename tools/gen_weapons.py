#!/usr/bin/env python3
"""What Papon hits you with before he is dead (2026-12-22, made again with the 3dixel rules): the two cleavers in his fists, the one he
throws (item/fx_cleaver), the big spatula, the sugar skull of Las Calaveras (item/fx_calavera), and everything of gear.py's. One texel a unit, nothing smaller; a
cutting edge is a card. The held ones are patched into papon_boss's model in place (their pixels in its sheet's free rows from FREE
on), so nothing else of him changes; run gen_ascended.py and gen_muertos_papon.py after it: they carry the same bones.
"""
import geo_util
import json
import os

import numpy as np
from PIL import Image

import calavera as cal
import cantina
import gear
import getup
import instruments
import rations
import relics
from relics import GOLD, INK, LEATHER, blank, px, rows

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
FREE = 188
STEEL = [(40, 44, 66), (76, 86, 110), (120, 132, 150), (170, 180, 188), (222, 228, 226), (252, 252, 244)]
SPAN = {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}

# the blade, its spine on the left, its edge to the right, its tip the first row: forged steel, a hole to hang it by, a potato's calavera
# cut into it, and the bevel ground down to the edge
BLADE = ['14444445',
         '13333345',
         '13003345',
         '13003234',
         '13333234',
         '12222234',
         '12000234',
         '10202024',
         '10000024',
         '12020234',
         '12000234',
         '12222234',
         '11222234',
         '01111123']
EDGE = ['4.', '45', '45', '45', '45', '4.', '45', '45', '45', '45', '45', '45', '45', '4.']          # two nicks in it: it has been used


def ramp(art, r):
    return rows(art, {str(i): c for i, c in enumerate(r)})


def blade(edge_right):
    """The slab: the picture on its broad faces (the edge toward {@code edge_right(face)}), its spine and ends plain steel."""
    def paint(face, w, h):
        if (w, h) == (8, 14):
            a = ramp(BLADE, STEEL)
            return a if edge_right(face) else a[:, ::-1]
        a = blank(w, h, STEEL[2])
        for y in range(h):
            for x in range(w):
                px(a, x, y, STEEL[4] if face == 'up' else STEEL[1] if face == 'down' or y % 5 == 4 else STEEL[2])
        return a
    return paint


def scales(face, w, h):
    """The handle's scales: dark wood, its grain along it, two brass rivets."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            c = relics.WOOD[3 if x == 0 else 1 if x == w - 1 else 2]
            if x == w - 1 and y % 4 == 2:
                c = relics.WOOD[0]
            px(a, x, y, c)
    if face in ('east', 'west'):
        for y in (1, h - 2):
            px(a, 0, y, GOLD[4])
            px(a, 1, y, GOLD[2])
    return a


def bound(face, w, h):
    """Red leather wound round it."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            px(a, x, y, LEATHER[(3, 2, 1, 0)[(x + y + {'east': 2, 'south': 0, 'west': 2}.get(face, 0)) % 4]])
    return a


SPATULA = ['12333321',
           '23333332',
           '34....43',
           '32222223',
           '34....43',
           '32222223',
           '34....43',
           '32222223',
           '23333332']


def turner(face, w, h):
    if (w, h) == (8, 9):
        a = ramp(SPATULA, STEEL)
        if face == 'south':                                      # scorched where the grill has had it
            for x, y in ((1, 7), (2, 7), (2, 8), (5, 8), (6, 7)):
                px(a, x, y, (96, 70, 74))
        return a
    a = blank(w, h, STEEL[3])
    a[h - 1:, :, :3] = STEEL[2]
    return a


SKULL = ['..aAaaAa..',
         '.aAmaamAa.',
         '..KK..KK..',
         'pKKKKtKKKt',
         'pKwKKtKwKt',
         '.KKK..KKK.',
         '..p.KK.t..',
         'v..KKKK..v',
         '.v......v.',
         '.KwKwwKwK.']


def sugar(face, w, h):
    """White sugar; the calavera on the north side, icing scallops and a marigold round the others."""
    a = blank(w, h, cal.BONE[4])
    c = {'a': cal.MARIGOLD[1], 'A': cal.MARIGOLD[2], 'm': cal.ROSA[1], 'K': INK, 'p': cal.ROSA[1], 't': cal.TURQ[1], 'v': cal.PURPLE[1], 'w': cal.BONE[4]}
    if face == 'north' and w == 10:
        for y in range(h):
            for x in range(w):
                k = SKULL[y][x]
                if k in c:
                    px(a, x, y, c[k])
        return a
    if face in ('up', 'down'):
        for y in range(h):
            for x in range(w):
                q = abs(x - (w - 1) / 2) + abs(y - (h - 1) / 2)
                px(a, x, y, cal.BONE[3] if face == 'down' else cal.MARIGOLD[2] if q <= 1 else cal.MARIGOLD[1] if q <= 2 else cal.ROSA[1] if 5 <= q < 6 else cal.BONE[4])
        return a
    for y in range(h):
        for x in range(w):
            q = abs(x - (w - 1) / 2) + abs(y - (h / 2 - 0.5))
            px(a, x, y, cal.BONE[2] if y == h - 1 else cal.TURQ[1] if y == (1 if x % 4 in (0, 1) else 0) else cal.MARIGOLD[2] if q <= 1 else cal.ROSA[1] if q <= 2 else cal.BONE[4])
    return a


def jaw(face, w, h):
    a = blank(w, h, cal.BONE[3])
    if face == 'north':
        for x in range(w):
            px(a, x, 0, INK if x % 2 else cal.BONE[4])
    return a


# ===================================================================== in his fists

class Sheet:
    """The free rows of his sheet: pictures are kept (one that is there already is used again) and packed at the end, tallest first."""
    def __init__(self, free=FREE, size=256):
        self.free, self.size = free, size
        self.pics, self.uvs, self.put = {}, [], []
        self.tag, self.lit = '', []                              # pictures of one tag are never shared with another's

    def add(self, a, uv):
        key = (self.tag, a.shape, a.tobytes())
        self.pics.setdefault(key, a)
        self.uvs.append((key, uv))

    def pack(self):
        x, y, row, at = 0, self.free, 0, {}
        for key, a in sorted(self.pics.items(), key=lambda q: (-q[1].shape[0], -q[1].shape[1])):
            h, w = a.shape[:2]
            if x + w > self.size:
                x, y, row = 0, y + row, 0
            assert y + h <= self.size, 'the free rows are full'
            at[key] = (x, y)
            self.put.append(((x, y), a))
            if key[0] == 'glow':
                self.lit.append((x, y, w, h))
            x, row = x + w, max(row, h)
        for key, uv in self.uvs:
            uv['uv'] = list(at[key])


def cube(s, origin, size, paint, only=None):
    uv = {}
    for f, (i, j) in SPAN.items():
        w, h = size[i], size[j]
        if w and h and (only is None or f in only):
            a = paint(f, w, h)
            uv[f] = {'uv': None, 'uv_size': [w, h]}
            s.add(a, uv[f])
    return {'origin': [float(v) for v in origin], 'size': [float(v) for v in size], 'uv': uv}


def turned(c, pivot, rot):
    c['pivot'], c['rotation'] = [float(v) for v in pivot], [float(v) for v in rot]
    return c


def held(cubes):
    """{bone: cubes}; the grips where they always were: in the fist, along the arm, the edge forward (-z)."""
    s, out = Sheet(), {}
    out['big_spatula'] = [
        cube(s, [-11, -3, -1], [2, 6, 2], bound),
        cube(s, [-11.5, 3, -1.5], [3, 2, 3], relics.gold()),
        cube(s, [-11, -9, -1], [2, 6, 2], scales),
        cube(s, [-10.5, -12, -0.5], [1, 3, 1], relics.gold()),
        cube(s, [-14, -21, -0.5], [8, 9, 1], turner),
        cube(s, [-14, -22, 0], [8, 1, 0], relics.card(ramp(['5.555555'], STEEL)), only=('north',)),
    ]
    for side, x in (('r', -10.0), ('l', 10.0)):
        edge = ramp(EDGE, STEEL)[::-1]
        out['cleaver_' + side] = [
            cube(s, [x - 1, -2, -1], [2, 8, 2], scales),
            cube(s, [x - 1.5, 6, -1.5], [3, 1, 3], relics.gold()),
            cube(s, [x - 1, -4, -2], [2, 2, 4], relics.gold()),
            # the tip hangs down: the picture upside down on it; -z is at the right of an east face
            cube(s, [x - 0.5, -18, -5], [1, 14, 8], lambda f, w, h: blade(lambda g: g == 'east')(f, w, h)[::-1]),
            cube(s, [x, -18, -7], [0, 14, 2], relics.card(edge), only=('east',)),
        ]
    out.update(gear.held(cube, s, turned))
    out.update(cantina.held(cube, s))
    out.update(instruments.stolen(cube, s))
    out.update(getup.worn(s, cubes))
    s.pack()
    return s, out


def patch():
    path = os.path.join(ASSETS, 'geo/entity/papon_boss.geo.json')
    geo = json.load(open(path))
    s, bones = held({b['name']: b.get('cubes') for b in geo['minecraft:geometry'][0]['bones']})
    for b in geo['minecraft:geometry'][0]['bones']:
        if b['name'] in bones:
            b['cubes'] = bones[b['name']]
    with open(path, 'w', newline='\n') as f:
        json.dump(geo_util.settle(geo), f, separators=(',', ':'))
    for name in ('papon_boss', 'papon_boss_baked'):
        p = os.path.join(ASSETS, 'textures/entity/%s.png' % name)
        im = np.asarray(Image.open(p).convert('RGBA')).copy()
        im[FREE:256, :256] = 0
        for (x, y), a in s.put:
            im[y:y + a.shape[0], x:x + a.shape[1]] = a
        Image.fromarray(im, 'RGBA').save(p)
    # the crown lights itself (the baked form's glowmask)
    p = os.path.join(ASSETS, 'textures/entity/papon_boss_baked_glowmask.png')
    glow = np.asarray(Image.open(p).convert('RGBA')).copy()
    glow[:64] = glow[FREE:] = 0                                      # where the crown was; the torch's flame, between them, stays
    for x, y, w, h in s.lit:
        glow[y:y + h, x:x + w] = np.where(im[y:y + h, x:x + w, 3:] > 0, 255, 0)
    Image.fromarray(glow, 'RGBA').save(p)


# ===================================================================== thrown

def item(name, boxes, tex=64, scale=1.0, mid=(8, 8, 8)):
    """A block-item model: (from, size, paint, rotation, faces), one texel a unit, then the whole of it scaled about {@code mid} (put
    at the block's middle) to the size its attack was made for."""
    def fit(p):
        return [round(8 + (p[i] - mid[i]) * scale, 4) for i in range(3)]
    im, x, y, row, els = blank(tex, tex), 0, 0, 0, []
    for frm, size, paint, rot, only in boxes:
        faces = {}
        for f, (i, j) in SPAN.items():
            w, h = size[i], size[j]
            if not (w and h) or only and f not in only:
                continue
            a = paint(f, w, h)
            if x + w > tex:
                x, y, row = 0, y + row, 0
            im[y:y + h, x:x + w] = a
            k = 16.0 / tex
            faces[f] = {'uv': [x * k, y * k, (x + w) * k, (y + h) * k], 'texture': '#0'}
            x, row = x + w, max(row, h)
        e = {'from': fit(frm), 'to': fit([frm[i] + size[i] for i in range(3)]), 'faces': faces}
        if rot:
            e['rotation'] = dict(rot, origin=fit(rot['origin']))
        els.append(e)
    path = os.path.join(ASSETS, 'models/item/%s.json' % name)
    model = json.load(open(path if os.path.exists(path) else os.path.join(ASSETS, 'models/item/fx_spud.json')))
    model['textures'] = {k: 'papon:item/' + name for k in model['textures']}
    model.update(credit='Generated by tools/gen_weapons.py', elements=els)
    with open(path, 'w', newline='\n') as f:
        json.dump(model, f, separators=(',', ':'))
    Image.fromarray(im, 'RGBA').save(os.path.join(ASSETS, 'textures/item/%s.png' % name))
    return path


def cleaver():
    """The held one, lying corner to corner as the pack's sprite does: its tip to the upper right, its edge below it."""
    r = {'origin': [8, 8, 8], 'axis': 'z', 'angle': -45}
    edge = ramp(EDGE, STEEL)
    return item('fx_cleaver', [
        ([7, -3, 7], [2, 7, 2], scales, r, None),
        ([6.5, -4, 6.5], [3, 1, 3], relics.gold(), r, None),
        ([6, 4, 7], [4, 2, 2], relics.gold(), r, None),
        ([5, 6, 7.5], [8, 14, 1], blade(lambda f: f == 'south'), r, None),
        ([13, 6, 8], [2, 14, 0], lambda f, w, h: edge if f == 'south' else edge[:, ::-1], r, None),
    ])


def calavera():
    return item('fx_calavera', [
        ([3, 3, 3], [10, 10, 10], sugar, None, None),
        ([4, 1, 3.5], [8, 2, 8], jaw, None, None),
    ])


def slabs(cx, y, cz, strips, top, bottom, rim):
    """gear.disc for an item model."""
    out = []
    gear.disc(lambda s, o, size, paint: out.append((o, size, paint, None, None)), None, cx, y, cz, strips, top, bottom, rim)
    return out


def main():
    patch()
    instruments.patch(Sheet, cube)
    cleaver()
    calavera()
    item('fx_pinata', gear.pinata(), 128, 0.72)
    item('fx_candy', gear.candy())
    item('fx_sombrero', gear.sombrero(slabs), 128, 0.77, (8, 7, 8))
    item('fx_guitar', gear.guitar(), 64, 0.68, (8, 12, 8))
    item('fx_meteor', gear.meteor(), 128, 0.66)
    item('fx_tot', gear.fried())
    for name, (boxes, scale, mid) in rations.items().items():
        item(name, boxes, 128, scale, mid)
    for name, (boxes, scale, mid) in getup.items().items():
        item(name, boxes, 128, scale, mid)
    rations.foil(Sheet, cube, turned)
    getup.disguise(Sheet)
    getup.pictures()


if __name__ == '__main__':
    main()
