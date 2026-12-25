#!/usr/bin/env python3.11
"""What the last blow did to him, and what it left on the man who holds him (boss/DeathScene; drawn by client/Wounds over the rigs' own bones, so no rig is changed): flat boxes of
one colour each -> meshes/wounds.json, the colours in a corner nothing uses of the sheets they are drawn with; and the blood on his own eyes (textures/misc/lens_blood.png).
Hurt, not butchered (2026-12-25, the user: "less gory", then "more bloody"): a level cut at the wrist, no bone, no meat, a whole face with a crack in it, and it runs.
python3.11 tools/gen_wounds.py"""
import json
import os

import numpy as np
from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/papon')
INK = {'dark': (70, 4, 8), 'blood': (138, 10, 14), 'wet': (190, 22, 22), 'shine': (236, 84, 74), 'black': (22, 8, 12), 'bruise': (92, 40, 92), 'tear': (120, 205, 255), 'film': (176, 220, 238), 'glint': (244, 253, 255)}
SHEETS = {'papon': ('papon_muertos', 'papon_ascended'), 'mariachi': ('mariachi', 'mariachi_muertos')}
SIZE = {'papon': 512, 'mariachi': 256}


def spot(kind, name):
    i = list(INK).index(name)
    return SIZE[kind] - 2 - 2 * (i % 8), SIZE[kind] - 2 - 2 * (i // 8)


def wounds():
    rs = np.random.RandomState(5)
    c = []
    # under him: not a clean bottom, an uneven dark edge, a little longer where the legs were
    for x in range(-8, 8, 2):
        for z in range(-8, 8, 2):
            leg = min(np.hypot(x + 1 + 4, z + 1), np.hypot(x + 1 - 4, z + 1))
            d = max(.25, 1.9 - leg * .3 + rs.uniform(-.5, .5))
            c.append(('body', (x, 4.02 - d, z), (2, d, 2), ['dark', 'dark', 'dark', 'blood'][rs.randint(4)]))
    for i in range(16):                                           # and a little way up the edge of him
        for ax, v in ((0, -8.1), (0, 8.0), (2, -8.12), (2, 8.0)):
            h = .7 * np.sin(i * 1.3 + v) + rs.uniform(-.3, 2.6)
            if h < .3:
                continue
            o, z = [0, 4, 0], [1, h, 1]
            o[ax], z[ax], o[2 - ax] = v, .12, i - 8
            c.append(('body', tuple(o), tuple(z), ['blood', 'dark'][rs.randint(2)]))
    # the wrist: cut across, level, dark inside its edge; the end of that sleeve soaked through all the way round, and it has run up the rest of it. It never dries
    # (that box of the arm ends at 3.5: the end of it, with the cut on it, is under that, or it is a white square at the end of him)
    c += [('fore_r', (-12.66, 3.28, -3.16), (4.32, .30, 6.32), 'blood'), ('fore_r', (-12.0, 3.20, -2.5), (3.0, .2, 5.0), 'dark'), ('fore_r', (-11.5, 3.14, -1.7), (1.4, .2, 1.6), 'wet'), ('fore_r', (-10.4, 3.14, .5), (.9, .2, 1.3), 'wet')]
    for ax, v in ((2, -3.52), (2, 3.40), (0, -13.02), (0, -8.10)):
        n = 5 if ax == 2 else 7
        w = (4.2 if ax == 2 else 6.2) / n
        for i in range(n):
            a = (-12.6 if ax == 2 else -3.1) + i * w
            for h, k, d in ((2.0 + rs.uniform(0, 1.3), ['blood', 'blood', 'dark'][rs.randint(3)], .10), (rs.uniform(.5, 1.6), 'dark', .13), (rs.uniform(2.4, 4.6) if rs.rand() < .45 else 0, 'wet', .15)):
                if h:
                    o, q = [a, 4.24, a], [w, h, w]
                    o[ax], q[ax] = v - (d - .10 if v in (-3.52, -13.02) else 0), d
                    c.append(('fore_r', tuple(o), tuple(q), k))
    # (the user: "his right arm isnt bleeding throughout, its just white at the stump") no white left on it anywhere near the end: soaked, all the way round, halfway to the elbow; it runs on up it
    for ax, v, lo, w in ((2, -3.46, -12.62, 4.24), (2, 3.34, -12.62, 4.24), (0, -12.96, -3.12, 6.24), (0, -8.16, -3.12, 6.24)):
        for i in range(8):
            a, b = [lo + w * i / 8, 3.3, lo + w * i / 8], [w / 8 + .01, 5.0 + 1.8 * np.sin(i * 1.9 + v) ** 2, w / 8 + .01]
            a[ax], b[ax] = v, .12
            c.append(('fore_r', tuple(a), tuple(b), ['blood', 'dark', 'blood', 'wet'][rs.randint(4)]))
    for ax, v, lo, w in ((2, -3.60, -13.02, 5.04), (2, 3.50, -13.02, 5.04), (0, -13.10, -3.52, 7.04), (0, -8.02, -3.52, 7.04)):
        for i in range(8):
            h = rs.uniform(.4, 2.2) + (2.6 if rs.rand() < .35 else 0)
            a, b = [lo + w * i / 8, 6.96, lo + w * i / 8], [w / 8 + .01, h, w / 8 + .01]
            a[ax], b[ax] = v, .10
            c.append(('arm_r_mesh', tuple(a), tuple(b), ['blood', 'dark', 'blood', 'wet'][rs.randint(4)]))
    # and the hand he had it in, and the cuff of that
    for ax, v in ((2, -3.52), (2, 3.40), (0, 12.92), (0, 8.0)):
        n = 5 if ax == 2 else 7
        w = (4.2 if ax == 2 else 6.2) / n
        for i in range(n):
            a = (8.4 if ax == 2 else -3.1) + i * w
            o, q = [a, 1.5 + rs.uniform(0, .8), a], [w, rs.uniform(1.0, 3.6), w]
            o[ax], q[ax] = v, .12
            c.append(('fore_l', tuple(o), tuple(q), ['blood', 'dark', 'blood', 'wet'][rs.randint(4)]))
    # his face: a crack down from the brow, a black eye, one tooth out, a line from the brow and one from the mouth
    for x, y, w, h, k in ((6.4, 21.8, .5, 2.2, 'black'), (5.7, 21.6, .8, .5, 'black'), (6.6, 17.2, .5, 1.4, 'black'), (7.0, 15.6, .5, 1.7, 'black'), (-6.6, 17.6, 4.4, .6, 'bruise'), (-7.2, 18.2, .7, 1.6, 'bruise'),
                          (5.9, 9.6, .8, 8.0, 'blood'), (6.7, 12.6, .7, 3.4, 'dark'), (4.9, 15.4, .8, 1.8, 'blood'), (-4.9, 4.2, .9, 5.4, 'blood'), (-3.9, 6.4, .8, 3.0, 'wet'), (3.6, 5.2, .9, 4.0, 'blood'),
                          (-.9, 11.2, .7, 1.8, 'blood'), (-6.4, 12.4, .8, .8, 'blood'), (-7.2, 10.2, .6, .6, 'dark'), (1.8, 19.6, .7, .7, 'blood')):
        c.append(('body', (x, y, -8.22), (w, h, .1), k))
    c.append(('teeth', (1.9, 9.36, -8.13), (1, 1.1, .1), 'black'))
    return c


def red():
    """His hands on it, and down the front of him."""
    rs, c = np.random.RandomState(4), []
    for s, x0 in (('r', -12.12), ('l', 7.88)):
        for i in range(4):
            for j in range(6):
                h = rs.uniform(.8, 3.4)
                if (i in (0, 3) or j in (0, 5)) and rs.rand() < .85:
                    c.append(('arm_%s_mesh' % s, (x0 + i * 1.06, 3.86, -3.12 + j * 1.04), (1.06, h, 1.04), ['blood', 'wet', 'dark', 'blood'][rs.randint(4)]))
    for i in range(12):
        c.append(('body', (-6 + i, 4 + rs.uniform(0, 1), -8.7), (1, max(.3, 2.4 * np.sin(i / 11 * 3.1) + rs.uniform(-1, .9)), .2), ['blood', 'dark', 'blood', 'wet'][rs.randint(4)]))
    return c


def ink(name):
    """Nothing but a colour (client/Tears draws them: they run)."""
    return [('body', (0, 0, 0), (0, 0, 0), name)]


def inks(kind):
    for n in SHEETS[kind]:
        path = os.path.join(ASSETS, 'textures/entity/%s.png' % n)
        im = np.asarray(Image.open(path).convert('RGBA')).copy()
        assert im.shape[0] == SIZE[kind]
        for k, c in INK.items():
            x, y = spot(kind, k)
            was = im[y:y + 2, x:x + 2]
            assert not was[..., 3].any() or (was[..., :3] == c).all(), (n, k)
            was[:] = [*c, 255]
        Image.fromarray(im, 'RGBA').save(path)


def lens():
    """Red coming down over it, in the picture's own big dots: more at the edges, and a few that have run."""
    H, W = 144, 256
    rs = np.random.RandomState(8)
    ys, xs = np.mgrid[-1:1:H * 1j, -1:1:W * 1j]

    def cloud(ns):
        out = np.zeros((H, W))
        for i, n in enumerate(ns):
            out += np.asarray(Image.fromarray((rs.rand(max(2, n * 9 // 16), n) * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC), float) / 255 / 1.7 ** i
        return (out - out.min()) / np.ptp(out)
    a = np.clip(np.clip(xs ** 2 * .8 + ys ** 2 * 1.2 - .42, 0, 1) ** .8 * (.55 + .7 * cloud((4, 9, 20, 44))) * 1.2, 0, .9)
    for _ in range(9):
        x, w, y = int(rs.uniform(0, W)), rs.randint(2, 6), int(rs.uniform(.25, .8) * H)
        a[:y, x:x + w] = np.maximum(a[:y, x:x + w], .62)
        a[y:y + w, max(0, x - 1):x + w + 1] = .74
    k = np.clip(a * 1.1, 0, 1)[..., None]
    rgb = np.array([.34, .01, .02]) * k + np.array([.55, .03, .03]) * (1 - k)
    os.makedirs(os.path.join(ASSETS, 'textures/misc'), exist_ok=True)
    Image.fromarray((np.dstack([rgb, np.round(a * 12) / 12]) * 255).astype(np.uint8), 'RGBA').save(os.path.join(ASSETS, 'textures/misc/lens_blood.png'))


def main():
    out = {}
    for name, kind, cubes in (('him', 'papon', wounds()), ('red', 'mariachi', red()), *(('ink_' + n, 'mariachi', ink(n)) for n in ('film', 'tear', 'glint'))):
        S = SIZE[kind]
        out[name] = [[b, *(round(float(v), 3) for v in (*o, *s)), round((spot(kind, k)[0] + 1) / S, 6), round((spot(kind, k)[1] + 1) / S, 6)] for b, o, s, k in cubes]
    for kind in SHEETS:
        inks(kind)
    with open(os.path.join(ASSETS, 'meshes/wounds.json'), 'w', newline='\n') as f:
        json.dump(out, f, separators=(',', ':'))
    lens()
    print({k: len(v) for k, v in out.items()})


if __name__ == '__main__':
    main()
