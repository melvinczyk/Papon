"""The props of src/model.py as boxes of a GeckoLib rig (gen_weapons, gen_band): cubes(sheet, parts, turn, at) puts them in a bone.
A model faces +z; his front is north, and a rig file's x runs the other way from the world's. A plane that is seen from both sides is two, a hair apart."""
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [os.path.join(HERE, 'src'), os.path.join(os.path.expanduser('~'), '.claude/skills/3dixel/core')]
import model  # noqa: E402,F401
from render import rot_matrix  # noqa: E402

FACE = {'front': 'north', 'back': 'south', 'left': 'east', 'right': 'west', 'top': 'up', 'bottom': 'down'}
S = np.diag([-1.0, 1.0, -1.0])
HAIR = 0.03


def cubes(s, parts, turn=(0, 0, 0), at=(0, 0, 0)):
    """{@code turn}: degrees about x, y, z in the model's own space, its foot at the origin; {@code at}: where that goes in the rig file."""
    P, out = rot_matrix(*turn), []
    for p in parts:
        R, t = np.eye(3), np.zeros(3)
        for pv, rot in p['tr']:
            Q, pv = rot_matrix(*rot), np.asarray(pv, float)
            R, t = Q @ R, Q @ (t - pv) + pv
        f, g = np.asarray(p['from'], float), np.asarray(p['to'], float)
        size, mid = g - f, (f + g) / 2
        flat = [i for i in range(3) if size[i] == 0]
        faces = [k for k, im in p['tex'].items() if im is not None and im[..., 3].any()]
        for group in ([[k] for k in faces] if flat else [faces]):
            c = mid.copy()
            if flat:
                i = flat[0]
                c[i] += HAIR * (1 if group[0] in ('front', 'right', 'top') else -1) * (1 if len(faces) > 1 else 0)
            w = S @ (P @ (R @ c + t))                              # its middle, in the world
            M = S @ P @ R @ S
            b = math.asin(max(-1, min(1, -M[2, 0])))
            a, z = (math.atan2(M[2, 1], M[2, 2]), math.atan2(M[1, 0], M[0, 0])) if abs(M[2, 0]) < 0.99999 else (math.atan2(-M[1, 2], M[1, 1]), 0.0)
            c = np.array([-w[0], w[1], w[2]]) + at
            uv = {}
            for k in group:
                im = p['tex'][k]
                px = np.zeros(im.shape, np.uint8)
                px[..., :3], px[..., 3] = np.round(im[..., :3] * 255), np.where(im[..., 3] > 0, 255, 0)
                uv[FACE[k]] = {'uv': None, 'uv_size': [im.shape[1], im.shape[0]]}
                s.add(px, uv[FACE[k]])
            q = {'origin': [round(float(v), 3) for v in c - size / 2], 'size': [float(v) for v in size], 'uv': uv}
            rot = [round(-math.degrees(a), 3), round(-math.degrees(b), 3), round(math.degrees(z), 3)]
            if any(abs(v) > 0.001 for v in rot):
                q['pivot'], q['rotation'] = [round(float(v), 3) for v in c], rot
            out.append(q)
    return out
