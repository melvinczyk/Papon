"""Act III's props (3dixel), the venue's front door (docs/FINALE.md §7): a brass stanchion, the red velvet rope slung between two of
them across the doorway, one of the venue's two doors (hinged at the origin, opening toward +z), the old Creeper's cane. One pixel per
unit; each stands on y 0 with its front toward +z. PROPS = one build function each.

  python ~/.claude/skills/3dixel/core/render.py tools/finale_props/act3/src --out tools/finale_props/act3 --name vN
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.expanduser('~'), '.claude/skills/3dixel/core'))
from kit import FACES, face_size, hexc, part  # noqa: E402


def pal(*h):
    return [hexc(x) for x in h]


BRASS = pal('#5a3c10', '#8a6420', '#b88c30', '#dcb450', '#f4dc8c')
VELVET = pal('#3a060c', '#5e0c16', '#861624', '#a82434', '#c84050')
OAK = pal('#22140c', '#341e12', '#4a2c18', '#5e3a20', '#744a2a')
GLASS = pal('#3a2a10', '#7a5a20', '#c89a3a', '#f0c860')
WOOD = pal('#3a2418', '#5a3a22', '#7c5430', '#9c7040')
LIGHT = {'top': 1, 'front': 0, 'left': 0, 'right': -1, 'back': -1, 'bottom': -2}


def rgb(idx, ramp):
    return np.array(ramp)[np.clip(idx, 0, len(ramp) - 1)]


def solid(f, t, ramp, base, streak=0):
    out = {}
    for face in FACES:
        h, w = face_size(f, t, face)
        idx = np.full((h, w), base + LIGHT[face])
        if streak and face not in ('top', 'bottom'):
            idx[:, ::streak] += 1
        out[face] = rgb(idx, ramp)
    return out


def stanchion():
    """A brass post on a round foot, a ball on top: 15 px tall."""
    parts = []
    for f, t, b in (((-3, 0, -3), (3, 1, 3), 2), ((-2, 1, -2), (2, 2, 2), 2), ((-1, 2, -1), (1, 13, 1), 2),
                    ((-1.5, 12, -1.5), (1.5, 13, 1.5), 3), ((-1.5, 13, -1.5), (1.5, 15, 1.5), 3)):
        parts.append(part(f, t, solid(f, t, BRASS, b, streak=2 if t[1] - f[1] > 4 else 0)))
    return parts


ROPE_LEN = 100      # px between the two posts' hooks (OfrendaScript: the posts 100/16 blocks apart)


def rope():
    """The velvet rope from one post's hook (the origin, 13 px up) to the other's (ROPE_LEN along +x), sagging 7 px in the middle:
    short level pieces stepping down and up (no rotations: a pixel rope), a brass clip at each end."""
    parts = []
    n = 25
    step = ROPE_LEN / n
    for i in range(n):
        u = (i + 0.5) / n
        y = 13 - 28 * u * (1 - u)
        f, t = (i * step, y - 1, -1), ((i + 1) * step, y + 1, 1)
        parts.append(part(f, t, solid(f, t, VELVET, 2 + ((i // 3) % 2))))
    for x in (0, ROPE_LEN):
        f, t = (x - 1, 12, -1), (x + 1, 14, 1)
        parts.append(part(f, t, solid(f, t, BRASS, 3)))
    return parts


DOOR_W, DOOR_H = 56, 80


def door_face():
    """Dark oak in raised panels, a round porthole of warm glass, a brass push plate (h, w index image into OAK, glass marked -1)."""
    h, w = DOOR_H, DOOR_W
    idx = np.full((h, w), 2)
    idx[:, ::4] = 1                                    # the planks' seams
    idx[:2, :] = idx[-2:, :] = 3
    idx[:, :2] = idx[:, -2:] = 3
    # two raised panels below the window
    for y0, y1 in ((44, 60), (63, 76)):
        idx[y0:y1, 6:w - 6] = 3
        idx[y0, 6:w - 6] = 4
        idx[y1 - 1, 6:w - 6] = 1
    return idx


def door():
    """One of the two doors: hinged on its left edge at the origin, DOOR_W across (+x), DOOR_H up, 3 px thick; opens toward +z."""
    idx = door_face()
    img = rgb(idx, OAK)
    # the porthole: a disc of lit glass, brass rimmed
    yy, xx = np.mgrid[0:DOOR_H, 0:DOOR_W]
    cy, cx, r = 22, DOOR_W / 2, 10
    d = np.hypot(yy - cy, xx - cx + 0.5)
    img[d < r + 1.5] = np.array(BRASS[2])
    img[d < r] = np.array(GLASS[2])
    img[(d < r) & (yy < cy - 3) & (xx < cx)] = np.array(GLASS[3])
    # the push plate and bar
    img[34:40, DOOR_W - 12:DOOR_W - 6] = np.array(BRASS[3])
    img[36:38, 6:DOOR_W - 6] = np.array(BRASS[2])
    front = img                # rows from the top down
    back = front[:, ::-1]
    f, t = (0, 0, -1.5), (DOOR_W, DOOR_H, 1.5)
    tex = solid(f, t, OAK, 1)
    tex['front'] = front
    tex['back'] = back
    return [part(f, t, tex)]


def cane():
    """An old man's walking stick, 14 px, its crook to +x at the top, a rubber foot."""
    parts = []
    f, t = (-0.5, 1, -0.5), (0.5, 13, 0.5)
    parts.append(part(f, t, solid(f, t, WOOD, 2, streak=3)))
    f, t = (-0.5, 0, -0.5), (0.5, 1, 0.5)
    parts.append(part(f, t, solid(f, t, OAK, 0)))
    for f, t in (((-0.5, 13, -0.5), (2.5, 14, 0.5)), ((2.5, 12, -0.5), (3.5, 14, 0.5))):
        parts.append(part(f, t, solid(f, t, WOOD, 3)))
    return parts


PROPS = {'stanchion': stanchion, 'rope': rope, 'door': door, 'cane': cane}


def build_parts():
    out = []
    for dx, fn in ((-60, stanchion), (-50, rope), (60, door), (130, cane)):
        for p in fn():
            q = dict(p)
            q['from'] = (p['from'][0] + dx, p['from'][1], p['from'][2])
            q['to'] = (p['to'][0] + dx, p['to'][1], p['to'][2])
            q['tr'] = [((pv[0] + dx, pv[1], pv[2]), r) for pv, r in p['tr']]
            out.append(q)
    return out
