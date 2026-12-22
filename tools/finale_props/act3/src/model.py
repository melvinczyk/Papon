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


PROPS = {'cane': cane}


def build_parts():
    out = []
    for dx, fn in ((0, cane),):
        for p in fn():
            q = dict(p)
            q['from'] = (p['from'][0] + dx, p['from'][1], p['from'][2])
            q['to'] = (p['to'][0] + dx, p['to'][1], p['to'][2])
            q['tr'] = [((pv[0] + dx, pv[1], pv[2]), r) for pv, r in p['tr']]
            out.append(q)
    return out
