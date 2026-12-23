"""What the mourners hold (3dixel): the little potato-smiley flag on a stick (held lowered), a white handkerchief (crumpled,
a corner hanging), one marigold. One pixel per unit, each built round its grip at the origin (the hand bone's pivot), along -y
(hanging from the fist) or +y (held up). PROPS = one build function each.

  python ~/.claude/skills/3dixel/core/render.py tools/finale_props/extras/src --out tools/finale_props/extras --name vN
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.expanduser('~'), '.claude/skills/3dixel/core'))
from kit import FACES, face_size, hexc, part  # noqa: E402


def pal(*h):
    return [hexc(x) for x in h]


WOOD = pal('#3a2418', '#5a3a22', '#7c5430', '#9c7040')
GREEN = pal('#0c3a22', '#16603a', '#24864e')
WHITE = pal('#a4a8b8', '#d4d4dc', '#f2f0ec')
RED = pal('#6a1218', '#a8202a', '#d03a3a')
POTATO = pal('#6a4420', '#a87436', '#d4a050', '#ecc878')
LINEN = pal('#6e7488', '#9ea2b4', '#c8cad2', '#e6e6ea', '#f8f8f6')
MARIGOLD = pal('#5a1e06', '#a03c0a', '#d8640e', '#f49420', '#fcc040', '#fde488')
STEM = pal('#14301a', '#24502a', '#3c7434')
LIGHT = {'top': 1, 'front': 0, 'left': 0, 'right': -1, 'back': -1, 'bottom': -2}


def rgb(idx, ramp):
    return np.array(ramp)[np.clip(idx, 0, len(ramp) - 1)]


def stick_tex(f, t):
    out = {}
    for face in FACES:
        h, w = face_size(f, t, face)
        idx = np.full((h, w), 2 + LIGHT[face])
        if face not in ('top', 'bottom'):
            idx[::3, :] -= 1                       # grain knots
        out[face] = rgb(idx, WOOD)
    return out


def flag_art():
    """9 x 6: green | white | red, a potato smiley in the white band (the coliseum's flag, small)."""
    w, h = 9, 6
    img = np.zeros((h, w, 3))
    for c in range(w):
        ramp = GREEN if c < 3 else (WHITE if c < 6 else RED)
        for r in range(h):
            k = 1 + (1 if r == 0 else 0) - (1 if r == h - 1 else 0) + ((c + r) % 4 == 0)
            img[r, c] = ramp[min(len(ramp) - 1, k)]
    # the potato smiley in the white band: two eyes, a smile, a rounded top (indices into POTATO, None = flag)
    spud = [[None, 3, None], [0, 2, 0], [2, 3, 2], [1, 0, 1], [None, 1, None]]
    for r, row in enumerate(spud):
        for c, k in enumerate(row):
            if k is not None:
                img[r + 1 - (r == 4), 3 + c] = POTATO[k] if r < 4 else img[r, 3 + c]
    return img


def flag():
    """Held lowered: the stick hangs from the fist, the cloth drooping off it."""
    parts = []
    f, t = (-0.5, -14, -0.5), (0.5, 1, 0.5)
    parts.append(part(f, t, stick_tex(f, t)))
    art = flag_art()
    # the cloth in two panels, the outer one sagging, along the stick's lower end
    for k, (x0, sl, rot) in enumerate(((0.5, slice(0, 5), 0), (5.5, slice(5, 9), -26))):
        tex = art[:, sl]
        f, t = (x0, -14, 0), (x0 + tex.shape[1], -8, 0)
        tr = [((x0, -8, 0), (0, 0, rot))] if rot else []
        if k == 1:
            tr = [((5.5, -8, 0), (0, 0, rot))]
        p = part(f, t, {'front': tex, 'back': tex[:, ::-1]}, tr)
        p['double'] = True
        parts.append(p)
    return parts


def hanky():
    """A crumpled handkerchief bunched in the fist, one corner hanging below with a lace edge."""
    parts = []

    def cloth(f, t, seed):
        out = {}
        for face in FACES:
            h, w = face_size(f, t, face)
            idx = np.full((h, w), 3 + LIGHT[face])
            for c in range(w):
                idx[:, c] += 1 if (c + seed) % 3 == 0 else 0
            if face not in ('top', 'bottom'):
                idx[-1, :] -= 1
            out[face] = rgb(idx, LINEN)
        return out
    f, t = (-2, -1, -1.5), (2, 2, 1.5)
    parts.append(part(f, t, cloth(f, t, 0), [((0, 0, 0), (0, 20, 8))]))
    f, t = (-1, -6, -0.5), (2, -1, 0.5)
    parts.append(part(f, t, cloth(f, t, 1), [((0, -1, 0), (6, 0, -10))]))
    # the lace hem on the hanging corner
    lace = np.zeros((1, 3, 4))
    lace[0, :, :3] = LINEN[4]
    lace[0, :, 3] = [1, 0, 1]
    p = part((-1, -7, 0), (2, -6, 0), {'front': lace, 'back': lace[:, ::-1]}, [((0, -1, 0), (6, 0, -10))])
    p['double'] = True
    parts.append(p)
    return parts


def flower():
    """One marigold held up by its stem: a cupped head of three tiers, a leaf."""
    parts = []
    f, t = (-0.5, -4, -0.5), (0.5, 7, 0.5)
    parts.append(part(f, t, {face: rgb(np.full(face_size(f, t, face), 1 + LIGHT[face] // 2), STEM) for face in FACES}))

    def petals(f, t, base):
        out = {}
        for face in FACES:
            h, w = face_size(f, t, face)
            idx = np.full((h, w), base + LIGHT[face])
            idx[(np.arange(h)[:, None] + np.arange(w)[None, :]) % 2 == 1] -= 1
            out[face] = rgb(idx, MARIGOLD)
        return out
    for (s, y0, y1, base) in ((2, 7, 9, 3), (3, 8, 10, 4), (2, 10, 11, 4)):
        f, t = (-s / 2 - 0.5 * (s % 2 == 0) + 0.5, y0, -s / 2 - 0.5 * (s % 2 == 0) + 0.5), (s / 2 + 0.5 * (s % 2 == 0) + 0.5, y1, s / 2 + 0.5 * (s % 2 == 0) + 0.5)
        f = (-(s // 2) - (s % 2) * 0.5, y0, -(s // 2) - (s % 2) * 0.5)
        t = (f[0] + s, y1, f[2] + s)
        parts.append(part(f, t, petals(f, t, base), [((0, y0, 0), (0, 45 * (s == 3), 0))]))
    leaf = np.zeros((3, 3, 3))
    leaf[...] = STEM[2]
    leaf[0, 0] = leaf[2, 2] = STEM[1]
    p = part((0.5, 1, 0), (3.5, 4, 0), {'front': leaf, 'back': leaf[:, ::-1]}, [((0.5, 1, 0), (0, 0, 30))])
    p['double'] = True
    parts.append(p)
    return parts


PROPS = {'flag': flag, 'hanky': hanky, 'flower': flower}


def build_parts():
    out = []
    for dx, fn in ((-10, flag), (2, hanky), (12, flower)):
        for p in fn():
            q = dict(p)
            q['from'] = (p['from'][0] + dx, p['from'][1] + 14, p['from'][2])
            q['to'] = (p['to'][0] + dx, p['to'][1] + 14, p['to'][2])
            q['tr'] = [((pv[0] + dx, pv[1] + 14, pv[2]), r) for pv, r in p['tr']]
            out.append(q)
    return out
