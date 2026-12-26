#!/usr/bin/env python3
"""The mouths and eyes of his two serpents (2026-12-24, the user: "you need to fix the serpents and their heads, when they open their mouth it's really weird and looks glitched"). The jaws they
came with turn about the middle of the lower one, their teeth are planes as high as the head painted solid (they came out through the top of it), and the tongue is a block. Out with all that:

  hinge     one place for both jaws, well back (HINGE); the lower drops, the upper goes back a little
  teeth     fangs in front, a row down each side and across the front, above and below, standing in gums; the lower ones go up into the head when it shuts, the upper stay over the lip
  cheek     skin between the jaws at the corner, a fan of thin wedges that open with them
  tongue    three links and a fork, drawn back into the mouth when it is shut
  eyes      Ouros: one each side, a slit in it, under a gold brow (it had four). Boros: none, and no brows (the user: "the yellow headed snake shouldnt have eyes"): its mask is whole gold

Patches assets/papon/serpent/<kind>_head.json and its texture (rows 512 and on are its own); gen_serpents.py runs it last; as often as you like.
python3.11 tools/serpent_mouth.py && python3.11 tools/serpent_view.py out.png ouros,boros 0,0.5,1 35:12,90:5,0:-5"""
import json
import math
import os

import numpy as np
from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/papon')
OLD = ('fang', 'small_teeth', 'fang_sheath', 'teeth', 'mouth_flap_right', 'mouth_flap_left', 'tongue', 'tongue_sheath', 'glottis', 'cube_r3', 'cube_r4', 'lower_jaw')
MINE = ('gum', 'tooth', 'cheek', 'lick', 'eyebrow', 'chin')

# the same sums as client/SerpentModel.gape
HINGE = (-7.0, 14.0)                                          # y, z in the model's own space
DROP, LIFT, SKINS = 0.62, 0.26, 4
UPPER = {'ouros': (-7.0, 21.0), 'boros': (-2.0, -2.0)}        # where upper_jaw hangs (in its parent)
PARENT = {'ouros': (0.0, 0.0), 'boros': (-7.0, 21.3713)}      # where that is

GUM = [(74, 16, 38), (112, 28, 54), (152, 44, 70), (188, 70, 88), (222, 112, 118)]
FLESH = [(26, 6, 18), (52, 12, 30), (88, 22, 44), (124, 36, 58), (158, 54, 72), (190, 82, 92)]
IVORY = [(150, 104, 52), (204, 160, 92), (238, 210, 150), (252, 238, 200), (255, 252, 236)]
TONGUE = [(92, 10, 34), (138, 18, 40), (186, 30, 46), (222, 58, 58), (246, 104, 84)]
GOLD = [(104, 60, 14), (150, 96, 22), (202, 146, 34), (236, 190, 62), (255, 236, 136)]
SKIN = [(40, 10, 26), (68, 18, 36), (98, 30, 48), (130, 46, 60)]


def pose(name, p, k, time=0.0, kind=None):
    """How the parts of the head stand with the mouth open k: (pose, scale)."""
    one = (1, 1, 1)
    if name == 'lower_jaw':
        return p[:3] + [DROP * k, 0, 0], one
    if name == 'upper_jaw':
        a = -LIFT * k
        b = 'ouros' if p[2] > 0 else 'boros'
        hy, hz = HINGE[0] - PARENT[b][0], HINGE[1] - PARENT[b][1]
        y, z = UPPER[b][0] - hy, UPPER[b][1] - hz
        return [p[0], hy + y * math.cos(a) - z * math.sin(a), hz + y * math.sin(a) + z * math.cos(a), a, 0, 0], one
    if name.startswith('cheek_'):
        i = int(name.split('_')[2])
        return p[:3] + [-LIFT * k + (DROP + LIFT) * k * i / SKINS, 0, 0], one
    if name == 'lick_0':
        out = max(0.0, min(1.0, (k - 0.1) / 0.6))
        return [p[0], p[1], -6 + 17 * (1 - out), -0.16 * out + 0.03 * math.sin(time * 0.5), 0.05 * math.sin(time * 0.31), 0], one
    if name == 'lick_1':
        out = max(0.0, min(1.0, (k - 0.1) / 0.6))
        return p[:3] + [out * (-0.16 + 0.10 * math.sin(time * 0.5 - 0.9)), out * 0.10 * math.sin(time * 0.31 - 0.6), 0], one
    if name == 'lick_2':
        out = max(0.0, min(1.0, (k - 0.1) / 0.6))
        return p[:3] + [out * (0.26 + 0.16 * math.sin(time * 0.5 - 1.8)), out * 0.14 * math.sin(time * 0.31 - 1.2), 0], one
    return p, one


class Sheet:
    def __init__(self, kind):
        self.path = '%s/textures/entity/serpent_%s_head.png' % (ASSETS, kind)
        self.im = np.asarray(Image.open(self.path).convert('RGBA')).copy()
        self.glow = np.asarray(Image.open(self.path.replace('.png', '_glow.png')).convert('RGBA')).copy()
        self.im[512:] = 0
        self.glow[512:] = 0
        self.x, self.y, self.row = 0, 512, 0

    def take(self, w, h):
        if self.x + w > 512:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        at = [self.x, self.y]
        self.x, self.row = self.x + w, max(self.row, h)
        assert self.y + h <= 768, 'no more room'
        return at

    def box(self, box, fn, mirror=False):
        """A cube of its own on the sheet: fn(face, across, down, w, h) -> colour or None. Faces: top bottom side_a (-x) side_b (+x) front back; down is away from the top of the picture."""
        w, h, d = (int(v) for v in box[3:6])
        u, v = self.take(2 * (w + d), h + d)
        for f, (x, y, a, b) in rects((u, v), w, h, d).items():
            for j in range(b):
                for i in range(a):
                    c = fn(f, i, j, a, b)
                    if c is not None:
                        self.im[y + j, x + i] = [*(int(max(0, min(255, q))) for q in c), 255]
        return {'uv': [u, v], 'box': [float(q) for q in box], 'mirror': mirror, 'grow': 0.0}

    def paint(self, cube, face, fn, glow=False):
        w, h, d = (int(math.floor(v)) for v in cube['box'][3:6])
        x, y, a, b = rects(cube['uv'], w, h, d)[face]
        for j in range(b):
            for i in range(a):
                c = fn(i, j, a, b)
                if c is not None:
                    (self.glow if glow else self.im)[y + j, x + i] = [*(int(q) for q in c), 255] if len(c) == 3 else c

    def save(self):
        Image.fromarray(self.im).save(self.path)
        Image.fromarray(self.glow).save(self.path.replace('.png', '_glow.png'))


def rects(uv, w, h, d):
    u, v = uv
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'side_a': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'side_b': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}


def pick(ramp, v, i, j):
    """A ramp's colour at v 0..1, two neighbours mixed only in a thin strip where they meet."""
    x = max(0.0, min(0.999, v)) * len(ramp)
    n, f = int(x), x - int(x)
    if f > 0.93 and n + 1 < len(ramp) and (i + j) % 2:
        n += 1
    return ramp[n]


def wave(i, j, s=0.0):
    """A soft field, no two boxes alike."""
    return 0.5 + 0.5 * math.sin(i * 0.61 + s) * math.cos(j * 0.47 + s * 1.7)


# ---------------------------------------------------------------------------------------------------- the pieces

def tooth(sheet, x, y, z, w, up, n, size=1.0, bent=1.0):
    """A tooth: its root, and its point a pixel in from it, bent back. up: -1 it stands on the lower jaw, 1 it hangs from the upper."""
    out = []
    y0 = y
    # (each step narrower and a little further back)
    steps = {2: [(2, 2, 0.0), (1, 2, 0.5)], 3: [(3, 1, 0.0), (2, 2, 0.3), (1, 2, 0.8)], 4: [(4, 3, 0.0), (3, 3, 0.4), (2, 2, 1.0), (1, 2, 1.7)],
             5: [(3, 2, 0.0), (2, 2, 0.4), (1, 2, 1.0)]}[w if size < 2 or w > 3 else 5]
    total = sum(s[1] for s in steps)
    done = 0
    for a, h, back in steps:
        box = [x - a / 2, y0 if up > 0 else y0 - h, z - a / 2 + back * bent, a, h, a]

        def fn(face, i, j, ww, hh, done=done):
            along = (done + (j + 0.5 if up > 0 else hh - j - 0.5)) / total if face not in ('top', 'bottom') else (1.0 if (face == 'bottom') == (up > 0) else 0.0)
            v = 0.12 + 0.8 * along ** 0.7
            if face == 'back' or face in ('side_a', 'side_b') and ww > 1 and i == (0 if face == 'side_a' else ww - 1):
                v -= 0.2                                      # (in its own shade behind)
            if ww > 1 and face == 'front' and i == 0:
                v += 0.12
            return pick(IVORY, v, i, j)
        out.append(sheet.box(box, fn))
        done += h
        y0 += h * up
    return out


def gums(sheet, box, up):
    """A ridge the teeth stand in: wet along the edge, darker to the jaw and the throat."""
    def fn(face, i, j, w, h):
        v = 0.42 + 0.16 * wave(i, j, box[0])
        if face in ('side_a', 'side_b', 'front', 'back'):
            edge = j if up < 0 else h - 1 - j                 # 0: the edge the teeth come out of
            v = (0.86 if edge == 0 else 0.34) - 0.1 * (i % 5 == 2)
        elif i in (0, w - 1):
            v += 0.2
        if face in ('side_a', 'side_b'):
            front = i / w if face == 'side_a' else 1 - i / w
            v *= 0.55 + 0.45 * front
        elif face in ('top', 'bottom') and h > 8:
            v *= 0.55 + 0.45 * j / h
        return pick(GUM, v, i, j)
    return sheet.box(box, fn)


def cheek(sheet, length, rows):
    """A wedge of skin: nothing at the hinge, rows deep at its front edge; folds run from the corner. Drawn on the side of a box with no width."""
    u, v = sheet.take(2 * length, rows + length)
    for j in range(rows):
        for i in range(length):                               # i 0: the hinge
            if j <= (i + 1) * rows / length - 0.35:
                f = 0.5 + 0.35 * math.sin(j * 1.9) + 0.25 * i / length - (0.35 if i > length - 2 else 0)
                sheet.im[v + length + j, u + i] = [*pick(SKIN, f, i, j), 255]
    return {'uv': [u, v], 'box': None}


def licks(sheet, box, tip=0.0):
    def fn(face, i, j, w, h):
        v = 0.55
        if face == 'top':
            v = 0.62 - 0.34 * (abs(i - (w - 1) / 2) < 0.6 and w > 2) + 0.12 * wave(i, j, tip)      # (the furrow down its middle)
            if i == 0:
                v += 0.2
        elif face == 'bottom':
            v = 0.2
        elif face in ('side_a', 'side_b'):
            v = 0.4
        return pick(TONGUE, v + tip, i, j)
    return sheet.box(box, fn)


def part(parent, pose_, cubes):
    return {'parent': parent, 'pose': [round(float(v), 4) for v in pose_], 'cubes': cubes}


def eye(sheet, cube, side, cx, cy, back):
    """A snake's: an almond of ember in a dark socket, a slit down it, a spark; back: which way along the picture the back of the head is."""
    rows = {-3: (-2, 3), -2: (-4, 4), -1: (-5, 5), 0: (-5, 5), 1: (-4, 4), 2: (-2, 2)}
    iris = {-2: (-1, 2), -1: (-3, 3), 0: (-3, 3), 1: (-2, 2)}

    def fn(i, j, w, h, glow=False):
        x, y = (i - cx) * back, j - cy
        if y in iris and iris[y][0] <= x <= iris[y][1]:
            if x == 0 or x == 1 and y in (-1, 0):
                return None if glow else (22, 4, 8)
            if (x, y) == (-2, -1):
                return (255, 250, 200)
            hot = abs(x) + abs(y) * 0.8
            return (255, 214, 72) if hot < 1.9 else (255, 138, 28) if hot < 3 else (220, 48, 20)
        if not glow and y in rows and rows[y][0] <= x <= rows[y][1]:
            return (30, 10, 16) if y < 1 else (58, 18, 22)
        return None
    sheet.paint(cube, side, fn)
    sheet.paint(cube, side, lambda i, j, w, h: fn(i, j, w, h, True), glow=True)


# ---------------------------------------------------------------------------------------------------- a head

def patch(kind):
    path = '%s/serpent/%s_head.json' % (ASSETS, kind)
    model = json.load(open(path))
    parts = model['parts']
    floor = parts['lower_jaw']['cubes'][0]['uv']
    keep = {n: p for n, p in parts.items() if n not in OLD and not n.startswith(MINE)}
    sheet = Sheet(kind)
    root = 'ouros' if kind == 'ouros' else 'head'
    oy, oz = PARENT[kind]                                     # (what is written below is in the model's own space)
    hy, hz = HINGE
    uy, uz = oy + UPPER[kind][0], oz + UPPER[kind][1]

    # ---- the lower jaw
    jaw = {'uv': floor, 'box': [-14.0, 0.0, -20.6287 - hz, 28.0, 7.0, 42.0], 'mirror': False, 'grow': 0.0}

    def bed(i, j, w, h):                                      # (its floor: j 0 the throat)
        a, v = abs(i - (w - 1) / 2) / (w / 2), j / h
        return pick(FLESH, min(0.95, 0.02 + 0.8 * v ** 0.8 + 0.1 * a + 0.08 * (wave(i, j, 2) - 0.5) - (0.12 if a < 0.12 else 0)), i, j)
    sheet.paint(jaw, 'top', bed)
    lower = [jaw]
    for s in (-1, 1):
        lower.append(gums(sheet, [11 if s > 0 else -14, -2, -34, 3, 2, 26], -1))
    lower.append(gums(sheet, [-11, -2, -34.5, 22, 2, 3], -1))
    keep['lower_jaw'] = part(root, [0, hy - oy, hz - oz, 0, 0, 0], lower)
    cubes = []
    for s in (-1, 1):
        cubes += tooth(sheet, s * 9.5, -2, -33, 3, -1, 0, 2)                                       # (the two that stand up in front)
        for i, z in enumerate((-28, -23.5, -19, -14.5, -10.5)):
            cubes += tooth(sheet, s * 12.5, -2, z, 3 if i < 4 else 2, -1, i)
    for x in (-4.75, 0, 4.75):
        cubes += tooth(sheet, x, -2, -33, 2, -1, 9)
    keep['tooth_low'] = part('lower_jaw', [0, -0.05, 0, 0, 0, 0], cubes)

    # ---- the upper: the roof of the mouth, its gums, its teeth over the lip
    head = next(c for c in keep['upper_jaw']['cubes'] if c['box'][3:] == [30.0, 11.0, 44.0])

    def roof(i, j, w, h):                                     # (j h: the front; ribbed)
        a, v = abs(i - (w - 1) / 2) / (w / 2), j / h
        rib = 0.1 if (j + int(3 * a * a)) % 5 == 0 else 0
        return pick(FLESH, min(0.95, 0.02 + 0.78 * v ** 0.8 + 0.12 * a - rib - (0.14 if a < 0.07 else 0)), i, j)
    sheet.paint(head, 'bottom', roof)
    y, z = -7 - uy, -uz
    upper = [gums(sheet, [10.5 if s > 0 else -13.5, y, -20 + z, 3, 2, 26], 1) for s in (-1, 1)]
    upper.append(gums(sheet, [-10.5, y, -20 + z, 21, 2, 3], 1))
    keep['gum_up'] = part('upper_jaw', [0, 0, 0, 0, 0, 0], upper)
    cubes = []
    post = 2 if kind == 'boros' else 0                        # (his mask comes down to here in front)
    for s in (-1, 1):
        cubes += tooth(sheet, s * 13.1, y + post, -20.2 + z - post, 4, 1, 0, 2)
        for i, tz in enumerate((-15, -10.5, -6, -1.5, 3)):
            cubes += tooth(sheet, s * 13.9, y, tz + z, 3 if i < 4 else 2, 1, i)
    for x in (-7, -2.5, 2.5, 7):
        cubes += tooth(sheet, x, y, -21.45 + z, 3, 1, 5, bent=0)
    keep['tooth_up'] = part('upper_jaw', [0, 0.07, 0.04, 0, 0, 0], cubes)      # (a hair off the gum's own planes)

    # ---- the skin at the corners
    for s in (-1, 1):
        for i in range(SKINS):
            n = (17, 13, 13, 17)[i]
            c = cheek(sheet, n, max(3, round(n * math.tan((DROP + LIFT) / SKINS) + 0.6)))
            rows = max(3, round(n * math.tan((DROP + LIFT) / SKINS) + 0.6))
            c['box'] = [0.0, 0.0, -float(n), 0.0, float(rows), float(n)]
            c.update(mirror=False, grow=0.0)
            keep['cheek_%s_%d' % ('ab'[s > 0], i)] = part(root, [s * (13.6 + 0.08 * i), hy - oy, hz - oz, 0, 0, 0], [c])

    # ---- the tongue
    keep['lick_0'] = part('lower_jaw', [0, -0.6, -6, 0, 0, 0], [licks(sheet, [-3, -2, -11, 6, 2, 12])])
    keep['lick_1'] = part('lick_0', [0, -0.5, -11, 0, 0, 0], [licks(sheet, [-2.5, -1, -10, 5, 1, 10], 0.04)])
    keep['lick_2'] = part('lick_1', [0, 0, -10, 0, 0, 0], [licks(sheet, [-2, -1, -8, 4, 1, 8], 0.08)])
    for s in (-1, 1):
        keep['lick_f%s' % 'ab'[s > 0]] = part('lick_2', [s * 1, 0, -8, 0, -s * 0.3, 0], [licks(sheet, [-1, -1, -6, 2, 1, 6], 0.1), licks(sheet, [-0.5, -1, -10, 1, 1, 4], 0.2)])

    # ---- the eyes
    if kind == 'ouros':
        ouros_eyes(sheet, keep, head, y, z)
    else:
        boros_mask(sheet, keep)
    model['parts'] = order(keep)
    with open(path, 'w', newline='\n') as f:
        json.dump(model, f, separators=(',', ':'))
    sheet.save()
    print(kind, len(keep), 'parts,', sum(len(p['cubes']) for p in keep.values()), 'boxes, rows to', sheet.y + sheet.row)


def scales_like(sheet, cube, side):
    """The scaled look of a side, off the part of the head's that has no eye on it."""
    w, h, d = (int(v) for v in cube['box'][3:6])
    return rects(cube['uv'], w, h, d)[side]


def ouros_eyes(sheet, keep, head, y, z):
    big = {s: scales_like(sheet, head, s) for s in ('side_a', 'side_b')}
    # the painted ones go: scales over them, from the same rows of the same side
    for c in keep['upper_jaw']['cubes']:
        w, h, d = (int(v) for v in c['box'][3:6])
        if h != 11:
            continue
        for s in ('side_a', 'side_b'):
            x, v, a, b = rects(c['uv'], w, h, d)[s]
            bx, bv, ba, _ = big[s]
            clean = (0, 6) if s == 'side_a' else (ba - 6, ba)                                  # (the back end of it: no eye there)
            src = sheet.im[bv:bv + b, bx + clean[0]:bx + clean[1]].copy()
            for i in range(a):
                sheet.im[v:v + b, x + i] = src[:, i % 6]
            sheet.glow[v:v + b, x:x + a] = 0
    # one a side, two thirds back along what is seen of it (the front is at the right of side_a, the left of side_b)
    eye(sheet, head, 'side_a', 44 - 17, 5, -1)
    eye(sheet, head, 'side_b', 16, 5, 1)
    brows(sheet, keep, 'upper_jaw', 15.5, y - 9.5, -4 + z)


def boros_mask(sheet, keep):
    """Blind: beaten gold at the corners in front, his band of jade steps round all of the face. The gold runs over the holes in its sides no more."""
    helmet = keep['stone_helmet']
    helmet['pose'][1] = 12 - 0.06                             # (off the underside of the head, which it was in one plane with)
    for c in helmet['cubes']:
        if c['box'][3] == 1:
            c['grow'] = 0.05                                  # (the strips along its edges: the same, with its sides)
    mask = {tuple(c['box']): c for c in helmet['cubes']}
    posts = [mask[(x, -24.0, -24.0, 8.0, 16.0, 7.0)] for x in (9.0, -17.0)]
    for post in posts:
        for f in ('front', 'side_a', 'side_b'):
            sheet.paint(post, f, lambda i, j, w, h, f=f: band(sheet, post, f, i, j))
    sheet.glow[:] = 0
    for c in helmet['cubes']:
        for f in ('side_a', 'side_b'):
            x, y, w, h = rects(c['uv'], *(int(v) for v in c['box'][3:6]))[f]
            if w < 19:
                continue
            a = sheet.im[y:y + h, x:x + w].astype(int)
            jade = (a[..., 1] > a[..., 0]) & (a[..., 2] > 90)
            dark = (a[..., 0] < 128) & ~jade
            for i in range(w):
                rows_ = np.flatnonzero(dark[:, i])
                if len(rows_) < 2:
                    continue
                for j in range(rows_.min(), rows_.max() + 1):
                    if jade[j, i]:
                        near = rows_[np.abs(rows_ - j).argmin()]
                        sheet.im[y + j, x + i] = sheet.im[y + near, x + i]
    b = mask[(-9.0, -24.0, -24.0, 18.0, 13.0, 7.0)]
    sheet.paint(b, 'front', lambda i, j, w, h: snout(i, j, w, h))


def band(sheet, cube, face, i, j):
    """The jade steps between two bright edges, as on the snout; plain under it."""
    if j in (1, 5):
        return GOLD[4]
    if j in (2, 3, 4) and (i + (j - 2)) % 6 < 2 + (j == 2):
        return (28, 168, 132) if j > 2 else (112, 232, 190)
    return plain(sheet, cube, face, i, j)


def plain(sheet, cube, face, i, j):
    """Beaten gold: broad dents, a light edge on top."""
    return pick(GOLD, 0.52 + 0.22 * (wave(i, j, 4) - 0.5) + (0.3 if j == 0 else 0) - (0.2 if j > 13 else 0), i, j)


def snout(i, j, w, h):
    """Gold, and a band of jade steps. (No nostrils: with no eyes over them two dark dots are eyes.)"""
    if j in (2, 3, 4) and (i + (j - 2)) % 6 < 2 + (j == 2):
        return (28, 168, 132) if j > 2 else (112, 232, 190)
    if j in (1, 5):
        return GOLD[4]
    return pick(GOLD, 0.52 + 0.2 * (wave(i, j, 1) - 0.5) - (0.18 if j > 10 else 0) + (0.3 if j == 0 else 0), i, j)


def backs(kind, part_):
    """A feather is a card, its two sides in one plane: the back must be the front from behind, or one shows through the other in tatters."""
    model = json.load(open('%s/serpent/%s_%s.json' % (ASSETS, kind, part_)))
    path = '%s/textures/entity/serpent_%s_%s.png' % (ASSETS, kind, part_)
    im = np.asarray(Image.open(path).convert('RGBA')).copy()
    for p in model['parts'].values():
        for c in p['cubes']:
            w, h, d = (int(v) for v in c['box'][3:6])
            u, v = c['uv']
            if d == 0:
                im[v:v + h, u + w:u + 2 * w] = im[v:v + h, u:u + w][:, ::-1]
    Image.fromarray(im).save(path)


def brows(sheet, keep, parent, x, y, z):
    """A ridge of gold over each eye, down towards the nose."""
    for s in (-1, 1):
        def fn(face, i, j, w, h):
            v = {'top': 0.86, 'front': 0.6, 'back': 0.3, 'bottom': 0.12}.get(face, 0.5 + (0.3 if j == 0 else 0))
            return pick(GOLD, v - (0.25 if face in ('side_a', 'side_b', 'top') and (i if face != 'top' else j) % 4 == 3 else 0), i, j)
        keep['eyebrow_%s' % 'ab'[s > 0]] = part(parent, [s * x, y, z, 0.24, 0, 0], [sheet.box([-1.5, -1, -8, 3, 2, 15], fn)])


def order(parts):
    """Parents first (the game reads them in turn)."""
    out = {}
    while len(out) < len(parts):
        for n, p in parts.items():
            if n not in out and (p['parent'] is None or p['parent'] in out):
                out[n] = p
    return out


if __name__ == '__main__':
    for k in ('ouros', 'boros'):
        patch(k)
        backs(k, 'head')
        backs(k, 'body')
