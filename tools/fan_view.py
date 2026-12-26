#!/usr/bin/env python3.11
"""The stands' Papons up close, with what they wear and hold (tools/fan_view.py out.png [--dead] [--old DIR]): every hat, the flag, and the maracas, arms down, out, up and over their heads, from two sides.
What each thing does in a hand is ColiseumCrowdRenderer.hold's (the same sums here: grip)."""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import finale_animatic as A
import finale_raster as R

HATS = ('sombrero', 'cap', 'foam_hat')
PROPS = {1: ('foam_finger',), 2: ('flag',), 3: ('maraca_r', 'maraca_l')}
FACE_OFF = ('mouth_in', 'teeth', 'tongue', 'lid_r', 'lid_l', 'tear_r', 'tear_l', 'drop_r', 'drop_l', 'rose', 'lady')
W, H = 300, 280


def grip(x):
    """ColiseumCrowdRenderer.grip: how far a hand turns what it holds from along the arm, so it stands up out of the fist whatever the arm does."""
    return max(-125, min(0, -180 + 0.2 * (x + 180) - x))


def draw(rig, atlas, flag, hat, prop, arms, eye, held=True, jersey=False, size=(W, H), at=(0, 1.0, 0), fov=46, t=0, amp=.05, lift=0):
    Ro, Po, Sc = rig.rest.copy(), np.zeros((len(rig.names), 3)), np.ones((len(rig.names), 3))
    ix = rig.index
    arms = arms if len(arms) == 4 else (*arms, arms[0], -arms[1])     # right x z, left x z
    out = lambda x, z: z * max(-1, min(1, 3 * math.cos(math.radians(x))))
    Ro[ix['arm_r']] += (arms[0], 0, out(*arms[:2]))
    Ro[ix['arm_l']] += (arms[2], 0, out(*arms[2:]))
    Po[ix['root'], 1] = lift
    if held:
        for b in ('flag', 'maraca_r', 'maraca_l'):
            Ro[ix[b], 0] += grip(arms[0 if b == 'maraca_r' else 2])
    hide = np.zeros(len(rig.names), bool)
    for n in FACE_OFF:
        if n in ix:
            hide[ix[n]] = True
    for i, h in enumerate(HATS):
        hide[ix[h]] = hat != i + 1
    for k, bs in PROPS.items():
        for b in bs:
            hide[ix[b]] = prop != k
    hide[ix['jersey']] = not jersey
    M, vis = R.hierarchy(rig.parent, rig.pivot, Ro, Po, Sc, hide)
    P, UV, sh = rig.world(A.S(1.0), M, vis)
    cv = A.Canvas(*size, eye, at, fov, 0, atlas)
    cv.color[:] = (.30, .29, .33)
    cv.quads(P, UV, rig.tid, np.outer(.5 + .5 * sh, np.ones(3)))
    if prop == 2:
        c = rig.P0[rig.bone == ix['flag']].reshape(-1, 3)
        top = c[c[:, 1] < c[:, 1].min() + .01].mean(0)
        m = M[ix['flag']]
        hoist, fly = np.array([0, 8.0, 0]), 14 * np.array([.94, 0, -.34]) if held else np.array([0, 0, -11.2])
        hoist = hoist if held else np.array([0, 6.4, 0])
        top = top + ([0, 2.5, 0] if held else 0)
        w0, h0 = atlas.info[flag][1:]
        nx, ny = 10, 4
        n = np.cross(fly, hoist)
        n = n / np.linalg.norm(n) * 16 * (amp if held else 0)

        def wave(u, v):                                            # FlagCloth.wave, on a pole
            return u * (.6 + .4 * u) * (math.sin(u * 7.5 - t * .55 + v * .8) + .35 * math.sin(u * 13 - t * .9))

        def corner(i, j):
            u, v = i / nx, j / ny
            return (m @ np.r_[top + fly * u + hoist * v + n * wave(u, v), 1])[:3] * [-1, 1, 1] / 16
        Q, U, S = [], [], []
        for i in range(nx):
            for j in range(ny):
                Q.append([corner(i, j), corner(i + 1, j), corner(i + 1, j + 1), corner(i, j + 1)])
                U.append([(i / nx * w0, j / ny * h0), ((i + 1) / nx * w0, j / ny * h0), ((i + 1) / nx * w0, (j + 1) / ny * h0), (i / nx * w0, (j + 1) / ny * h0)])
                S.append(.93 + .5 * (wave((i + 1) / nx, j / ny) - wave(i / nx, j / ny)))
        cv.quads(np.array(Q), np.array(U, float), flag, np.outer(np.array(S), np.ones(3)))
    return Image.fromarray((np.clip(cv.color, 0, 1) * 255).astype(np.uint8))


def preview():
    """fan_gear's things on copies of the sheets and the model: nothing in the mod is touched (--mod: what is in it)."""
    import shutil
    import fan_gear
    root = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'build/items/preview')
    shutil.rmtree(root, ignore_errors=True)
    for d in ('geo/entity', 'textures/entity'):
        os.makedirs(os.path.join(root, d))
    os.symlink(os.path.join(A.ASSETS, 'animations'), os.path.join(root, 'animations'))
    for f in ['geo/entity/arena_fan.geo.json'] + ['textures/entity/%s.png' % n for n in ('arena_fan', 'arena_fan_muertos', 'arena_fan_muertos_1', 'arena_fan_muertos_2', 'potato_flag', 'potato_flag_muertos')]:
        shutil.copy(os.path.join(A.ASSETS, f), os.path.join(root, f))
    fan_gear.patch(root)
    A.ASSETS = root


def main():
    dead, old = '--dead' in sys.argv, '--old' in sys.argv
    if not old and '--mod' not in sys.argv:
        preview()
    atlas = R.Atlas()
    rig = A.Rig('arena_fan', 'arena_fan_muertos' if dead else 'arena_fan', 'mariachi', atlas)
    flag = atlas.add('flag', A.Tex.papon('textures/entity/potato_flag%s.png' % ('_muertos' if dead else '')))
    atlas.bake()
    front, side = (-1.7, 2.3, -3.7), (3.2, 2.6, 2.4) if '--hats' in sys.argv else (3.6, 2.2, -2.2)
    rows = [[('sombrero', 1, 0, (0, 6)), ('cap', 2, 0, (0, 6)), ('potato', 3, 0, (0, 6))]]
    for p, n in ((2, 'flag'), (3, 'maracas')):
        rows.append([('%s %s' % (n, s), 0 if p != 2 else 1, p, a) for s, a in (('down', (-20, 6)), ('out', (-70, 10)), ('up', (-120, 14)), ('overhead', (-165, 30)))])
    n = 8 if '--hats' not in sys.argv else 6
    rows = rows[:1] if '--hats' in sys.argv else rows
    out = Image.new('RGB', (W * n, H * len(rows)))
    for j, row in enumerate(rows):
        eyes = (front, side) if j else (front, side)
        i = 0
        for label, hat, prop, arms in row:
            for e in eyes:
                im = draw(rig, atlas, flag, hat, prop, arms, e, not old)
                ImageDraw.Draw(im).text((4, 3), label, fill=(255, 240, 160))
                out.paste(im, (W * i, H * j))
                i += 1
    out.save([a for a in sys.argv[1:] if a.endswith('.png')][0])


if __name__ == '__main__':
    main()
