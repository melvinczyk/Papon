#!/usr/bin/env python3.11
"""The storyboard of his death, made again (2026-12-25): stills on the real rigs in the real bowl, lit as the old scene's own frames are. No game, no simulator.

    tools/fight_draw.sh death; python3.11 tools/death_snakes.py      once: the frames it stands on, and the serpents
    python3.11 tools/death_board.py                                  build/fight/board/death_<n>.jpg: pages
    python3.11 tools/death_board.py 12 13                            those panels, big

A panel stands on a frame of the old scene (its light, stands, band); what is new is put over it. What is torn off him is in wounds()."""
import copy
import json
import multiprocessing as mp
import os
import sys

import fight_draw as D  # first: one thread a picture
import finale_animatic as F
import cv2
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import fight_board as FB

R, OUT, FONT = D.R, 'build/fight/board', '/System/Library/Fonts/Helvetica.ttc'

# ------------------------------------------------------------------ colours, in a corner nothing uses of each texture they are drawn with

INK = {'dark': (70, 4, 8), 'blood': (138, 10, 14), 'wet': (190, 22, 22), 'shine': (236, 84, 74), 'meat': (206, 84, 62), 'starch': (232, 196, 120), 'bone': (236, 226, 200), 'marrow': (150, 60, 50),
       'black': (22, 8, 12), 'bruise': (92, 40, 92), 'tear': (120, 205, 255), 'brow': (96, 58, 36), 'petal': (255, 150, 20), 'petal2': (255, 96, 24), 'petal3': (255, 206, 60)}
SPOT = {}
_papon = F.Tex.papon


def painted(path):
    a = _papon(path)
    n = os.path.basename(path)[:-4]
    if n in ('papon_muertos', 'papon_ascended', 'mariachi', 'mariachi_muertos', 'arena_fan', 'arena_fan_muertos') and n not in SPOT:
        h, w = a.shape[:2]
        a = a.copy()
        full = 1 if a.max() <= 1.01 else 255
        for i, (k, c) in enumerate(INK.items()):
            x, y = w - 2 - 2 * (i % 8), h - 2 - 2 * (i // 8)
            if (a[y:y + 2, x:x + 2, 3] > 0).any():
                print('! %s is used at %d %d' % (n, x, y))
            a[y:y + 2, x:x + 2] = [*(np.array(c) / 255 * full), full]
        SPOT[n] = (w, h)
        CACHE[n] = a
    return CACHE.get(n, a)


CACHE = {}
F.Tex.papon = staticmethod(painted)


def ink(name, tex):
    i, (w, h) = list(INK).index(name), SPOT[tex]
    return np.tile([w - 1 - 2 * (i % 8), h - 1 - 2 * (i // 8)], (4, 1)).astype(float)


def grown(rig, tex, cubes, drop=(), notch=()):
    """The rig with cubes of one ink each on its bones ((bone, origin, size, ink)), without the faces {@code drop} says, and with pieces bitten out of its body."""
    g = copy.copy(rig)
    P, U, B = [], [], []
    body = rig.index['body']
    bite = lambda p: any((np.array(o) - 1e-6 < p).all() and (p < np.array(o) + s + 1e-6).all() for o, s in notch)
    for p, u, b in zip(rig.P0, rig.UV, rig.bone):
        if any(b == rig.index[n] and p[:, 1].min() >= lo - .01 and p[:, 1].max() <= hi + .01 for n, lo, hi in drop):
            continue
        if b == body and rig.names[0] == 'root' and drop and np.ptp(p, 0).max() >= 16:
            e, f = p[1] - p[0], p[3] - p[0]
            n, m = int(round(np.abs(e).max())), int(round(np.abs(f).max()))
            into = np.array([8, 14, 0.]) - p.mean(0)
            ax = np.argmin(np.ptp(p, 0))
            into = np.eye(3)[ax] * (-1 if p[0][ax] > [0, 14, 0][ax] else 1)
            for i in range(n):
                for j in range(m):
                    c = p[0] + e * (i + .5) / n + f * (j + .5) / m
                    if bite(c + into * .5):
                        continue
                    q = [(i / n, j / m), ((i + 1) / n, j / m), ((i + 1) / n, (j + 1) / m), (i / n, (j + 1) / m)]
                    P.append([p[0] + e * a + f * b_ for a, b_ in q])
                    U.append([u[0] + (u[1] - u[0]) * a + (u[3] - u[0]) * b_ for a, b_ in q])
                    B.append(b)
            continue
        P.append(p), U.append(u), B.append(b)
    for bone, o, s, c in cubes:
        for p, _ in F.cube_faces({'origin': o, 'size': s, 'uv': [0, 0]}):
            P.append(p), U.append(ink(c, tex)), B.append(rig.index[bone])
    g.P0, g.UV, g.bone = np.array(P, float), np.array(U, float), np.array(B, np.int64)
    return g


def wounds(tex):
    """What the last blow took: both legs and a hand. Hurt, not butchered (2026-12-25, the user: "less gory"): no bone, no meat, a level cut at the wrist, his face his own."""
    rs = np.random.RandomState(5)
    c = []
    # under him: not a clean bottom, an uneven dark edge, a little longer where the legs were
    for x in range(-8, 8, 2):
        for z in range(-8, 8, 2):
            leg = min(np.hypot(x + 1 + 4, z + 1), np.hypot(x + 1 - 4, z + 1))
            d = max(.25, 1.9 - leg * .3 + rs.uniform(-.5, .5))
            c.append(('body', (x, 4.02 - d, z), (2, d, 2), ['dark', 'dark', 'dark', 'blood'][rs.randint(4)]))
    # and a little way up the edge of him
    for i in range(16):
        for ax, v in ((0, -8.1), (0, 8.0), (2, -8.12), (2, 8.0)):
            h = .7 * np.sin(i * 1.3 + v) + rs.uniform(-.3, 2.6)
            if h < .3:
                continue
            o, z = [0, 4, 0], [1, h, 1]
            o[ax], z[ax], o[2 - ax] = v, .12, i - 8
            c.append(('body', tuple(o), tuple(z), ['blood', 'dark'][rs.randint(2)]))
    # the wrist: cut across, level, dark inside its edge; two runs down the sleeve of it
    c += [('fore_r', (-12.5, 4.3, -3.0), (4, .22, 6), 'blood'), ('fore_r', (-11.9, 4.14, -2.4), (2.8, .2, 4.8), 'dark')]
    for i in range(4):
        for ax, v in ((2, -3.45), (2, 3.35), (0, -12.95), (0, -8.1)):
            h = [2.6, 1.3, 3.4, 1.8][(i + ax + (v > 0)) % 4]
            o, z = [0, 4.4, 0], [1, h, 1]
            o[ax], z[ax], o[2 - ax] = v, .12, (-12.5 + i if ax == 2 else -3 + i * 1.6)
            c.append(('fore_r', tuple(o), tuple(z), ['blood', 'dark', 'blood', 'wet'][i]))
    # his face: a crack down from the brow, a black eye, one tooth out, a line from the brow and one from the mouth
    z = -8.22
    for x, y, w, h, k in ((6.4, 21.8, .5, 2.2, 'black'), (5.7, 21.6, .8, .5, 'black'), (6.6, 17.2, .5, 1.4, 'black'), (7.0, 15.6, .5, 1.7, 'black'),
                          (-6.6, 17.6, 4.4, .6, 'bruise'), (-7.2, 18.2, .7, 1.6, 'bruise'),
                          (2.4, 9.4, 1, 1.1, 'black'),
                          (5.9, 9.6, .8, 8.0, 'blood'), (6.7, 12.6, .7, 3.4, 'dark'), (4.9, 15.4, .8, 1.8, 'blood'),
                          (-4.9, 4.2, .9, 5.4, 'blood'), (-3.9, 6.4, .8, 3.0, 'wet'), (3.6, 5.2, .9, 4.0, 'blood'), (-.9, 11.2, .7, 1.8, 'blood'),
                          (-6.4, 12.4, .8, .8, 'blood'), (-7.2, 10.2, .6, .6, 'dark'), (1.8, 19.6, .7, .7, 'blood')):
        c.append(('body', (x, y, z), (w, h, .1), k))
    return c


# ------------------------------------------------------------------ what the stands feel: their own faces, moved; nothing on them painted over (the user, 2026-12-25)

# brows: how far up, how far the inner ends tilt up (degrees); lids: 0 open .. 1 shut, and only at the outer corner; the light of the eye: aside, down, its size;
# the mouth: how far it opens (px), how far its ends pull down; tears
FEELS = {
    'shock': dict(brow=(2.0, 10), eye=(0, 0, .75), open=3.2, bend=.9),
    'sob': dict(brow=(.8, 20), lid=1, open=2.6, bend=1.0, tears=2),
    'plead': dict(brow=(1.2, 22), slope=1, eye=(0, -.6, 1), bend=1.2, tears=1),
    'down': dict(brow=(.3, 14), lid=.45, eye=(0, 1.0, 1), bend=1.0, tears=1),
    'brave': dict(brow=(-.6, -8), lid=.25, eye=(0, 0, 1), bend=.5, tears=1),
    'fear': dict(brow=(1.8, 16), eye=(.8, -.7, .75), open=1.2, bend=.6),
    'chant': dict(brow=(.8, 18), lid=.7, open=3.4, bend=.6, tears=2),
}


def feeling(rig, name, dead):
    """A fan with that on his face: his own brows tilted, the light in his eyes moved, lids of his own bone, his own mouth opened or its ends pulled down."""
    o = dict(dict(lid=0, slope=0, eye=(0, 0, 1), open=0, bend=0, tears=0), **FEELS[name])
    body = rig.index['body']
    front = next(i for i, (p, b) in enumerate(zip(rig.P0, rig.bone)) if b == body and np.ptp(p[:, 2]) < .01 and p[0, 2] < -7.9 and np.ptp(p[:, 1]) > 19)
    p0, u0 = rig.P0[front], rig.UV[front]
    lo, hi = u0.min(0), u0.max(0)
    A = np.linalg.lstsq(np.c_[(u0 - lo) / (hi - lo) * [16, 20], np.ones(4)], p0, rcond=None)[0]        # (texel of his face -> place on it)
    P, U, B = [], [], []

    def piece(c, r, w, h, at=(0, 0), z=.03, size=1.0, tall=1.0):
        """These texels of his face, somewhere else on it."""
        q = (u0 - lo) / (hi - lo)
        m = np.array([c + w / 2, r + h / 2])
        t = m + (q - .5) * [w, h]
        to = m + at + (q - .5) * [w * size, h * size * tall]
        P.append(np.c_[to, np.ones(4)] @ A - [0, 0, z]), U.append(lo + t / [16, 20] * (hi - lo)), B.append(body)

    aside, down, size = o['eye']
    if dead:
        for i, x in enumerate((2, 11)):
            piece(x, 5, 2, 2, (0, -2), .02)                            # the dark of the socket, over where the light was
            piece(x, 3, 2, 2, (.5 + aside, .5 + down), .04, size)
    else:
        for x in (3, 12):
            piece(x - 1, 4, 1, 1, (1, 0), .02), piece(x, 4, 1, 1, (aside * .6, 0), .04)
    # lids: plain bone (or skin) from beside his nose, down from the top of the eye
    top, high = (2, 5) if dead else (3.6, 1.6)
    plain = (6, 17, 4, 1) if dead else (6, 2, 4, 1)
    for x in ((1, 10) if dead else (2, 11)):
        w = 5 if dead else 3

        def lid(x, y, w, h, z):
            q = (u0 - lo) / (hi - lo)
            P.append(np.c_[np.array([x, y]) + q * [w, h], np.ones(4)] @ A - [0, 0, z]), U.append(lo + (np.array(plain[:2]) + q * plain[2:]) / [16, 20] * (hi - lo)), B.append(body)
        if o['lid']:
            lid(x, top, w, high * o['lid'] * (.86 if dead else 1), .06)
        if o['slope'] and dead:                                        # down at the outside only
            for i, h in enumerate((2.0, 1.4, .8)):
                lid(x + i if x < 8 else x + w - 1 - i, top, 1, h, .06)
    # his mouth in five pieces, each a little lower than the one nearer the middle; open, the lower teeth go down with the jaw
    first, wide, row, rows = (2, 13, 14, 3) if dead else (3, 10, 13, 1)
    if o['open'] or o['bend']:
        lid_ = lambda x, y, w, h, z: (P.append(np.c_[np.array([x, y]) + (u0 - lo) / (hi - lo) * [w, h], np.ones(4)] @ A - [0, 0, z]), U.append(lo + (np.array(plain[:2]) + (u0 - lo) / (hi - lo) * plain[2:]) / [16, 20] * (hi - lo)), B.append(body))
        lid_(first, row, wide, rows, .02)
        n = wide if not dead else 13
        for i in range(n):
            c, k = first + i * wide / n, abs((i + .5) / n - .5) * 2
            dy = o['bend'] * (k ** 1.6 * 1.6 - .5)
            jaw = o['open'] * max(0, 1 - k ** 6)                    # (square, not a bow: a bow is a grin)
            if dead:
                piece(c, 14, wide / n, 1, (0, dy), .05)
                if jaw > .2:
                    piece(c, 15, wide / n, 1, (0, dy + jaw / 2), .04, 1, jaw + 1.05)
                else:
                    piece(c, 15, wide / n, 1, (0, dy), .05)
                piece(c, 16, wide / n, 1, (0, dy + jaw), .05)
            else:
                piece(c, 13, wide / n, 1, (0, dy + jaw / 2), .05, 1, jaw + 1.05)
    g = grown(rig, 'arena_fan', [('body', (x, y - h, -8.09), (w, h, .02), 'tear') for x, y, w, h in ((-5, 17 if dead else 19, .9, 6.5), (4.1, 17 if dead else 19, .9, 6.5), (-3.4, 17 if dead else 19, .8, 3.6), (2.6, 17 if dead else 19, .8, 3.6))[:o['tears'] * 2]], [('mouth_in', -99, 99)])
    # his brows, where they are, up and tilted
    for n, way in (('brow_r', 1), ('brow_l', -1)):
        m, a, piv = g.bone == rig.index[n], np.radians(o['brow'][1] * way), np.array(rig.pivot[rig.index[n]])
        q = g.P0[m] - piv
        g.P0[m] = np.stack([q[..., 0] * np.cos(a) - q[..., 1] * np.sin(a), q[..., 0] * np.sin(a) + q[..., 1] * np.cos(a) + o['brow'][0], q[..., 2] - .12], -1) + piv
    g.P0, g.UV, g.bone = np.concatenate([g.P0, P]), np.concatenate([g.UV, U]), np.concatenate([g.bone, B])
    return g


STUNNED = {'shock': 7, 'plead': 2, 'fear': 1}
GRIEF = {'sob': 4, 'plead': 4, 'down': 3, 'brave': 1}
STORM = {'fear': 5, 'plead': 2, 'sob': 2, 'shock': 1}
SHOUT = {'chant': 7, 'plead': 2, 'brave': 1}

DROP = [('fore_r', 1.5, 4.5), ('leg_r', -9, 99), ('leg_l', -9, 99)]
NOTCH = []

L = FB.LOOKS
L.update({
    'stunned': dict(lid=(.6, .3), corner=(-.3, -.3), brow=(.4, .4), tilt=-10, open=.9, wide=.8, teeth=1, eyes=.8, down=.5),
    'knows': dict(lid=(.35, 0), corner=(-.9, -.9), brow=(1.0, 1.0), tilt=-18, open=.7, wide=.9, teeth=1, eyes=1.0, down=.8),
    'strain': dict(lid=(.6, .35), corner=(-1.2, -1.2), brow=(-.2, -.2), tilt=16, open=1.0, wide=1.2, teeth=1, eyes=.8),
    'terror': dict(lid=(.2, 0), corner=(-1.2, -1.2), brow=(1.6, 1.6), tilt=-22, open=2.4, wide=1.0, teeth=1, eyes=1.7),
    'over': dict(lid=(.55, .45), corner=(-.4, -.4), brow=(1.0, 1.0), tilt=-20, open=.5, wide=.8, eyes=.8, down=.8),
    'dear': dict(lid=(.5, .35), corner=(.8, 1.1), brow=(1.1, 1.1), tilt=-14, open=.6, wide=1, teeth=1, eyes=.9),
    'smile': dict(lid=(.5, .3), corner=(1.3, 1.3), brow=(1.2, 1.2), tilt=-12, open=.7, wide=1.1, teeth=1, eyes=.9),
    'wink': dict(lid=(1, .1), corner=(.6, 1.6), brow=(-.1, 1.7), tilt=-4, open=.9, wide=1.1, teeth=1, eyes=1.0, aside=0),
    'listens': dict(lid=(1, 1), corner=(1.0, 1.0), brow=(1.1, 1.1), tilt=-12, eyes=.9),
    'huh': dict(lid=(.5, 0), corner=(.2, 1.2), brow=(.1, 1.8), tilt=0, open=.4, wide=.8, eyes=1, aside=-1, down=.3),
})

# ------------------------------------------------------------------ blood on the sand: it stays, and every panel after has it

PX = 1 / 8


def stain():
    s, rs = {}, np.random.RandomState(11)

    def put(x, z, k):
        s[(int(np.floor(x / PX)), int(np.floor(z / PX)))] = k

    def pool(cx, cz, r, k=1.0):
        n = int(r * 1.6 / PX)
        ph = rs.uniform(0, 6.28, 5)
        for i in range(-n, n + 1):
            for j in range(-n, n + 1):
                x, z = i * PX, j * PX
                a, d = np.arctan2(z, x), np.hypot(x, z)
                e = r * (1 + .16 * np.sin(3 * a + ph[0]) + .12 * np.sin(5 * a + ph[1]) + .09 * np.sin(9 * a + ph[2]))
                if d < e:
                    put(cx + x, cz + z, 'dark' if d > e - .16 else 'wet' if rs.rand() < .1 else 'shine' if abs(x + z + .3 * r) < .09 and rs.rand() < .5 else 'blood')

    def spray(cx, cz, r, n):
        for _ in range(n):
            a, d = rs.uniform(0, 6.28), r * rs.rand() ** .6
            x, z = cx + np.cos(a) * d, cz + np.sin(a) * d
            for q in range(rs.randint(1, 4)):
                put(x + np.cos(a) * q * PX, z + np.sin(a) * q * PX, ['blood', 'dark', 'wet'][rs.randint(3)])

    def drag(x0, z0, x1, z1, w0, w1):
        n = int(np.hypot(x1 - x0, z1 - z0) / PX) + 1
        streak = rs.rand(64)
        for i in range(n):
            t = i / n
            w = w0 + (w1 - w0) * t + .12 * np.sin(i * .37) + .08 * rs.rand()
            x, z = x0 + (x1 - x0) * t + .14 * np.sin(t * 7), z0 + (z1 - z0) * t
            for j in range(int(-w / PX), int(w / PX) + 1):
                g = streak[(j + 32) % 64]
                edge = abs(j) * PX > w - .2
                if g < .16 and i % 9 < 7 or edge and rs.rand() < .4:
                    continue
                put(x + j * PX, z, 'dark' if edge or g > .8 else 'wet' if g < .3 else 'blood')
    # where it hit him, where he came down and slid, where he lay, the way he went on, where he is held
    pool(-2.2, -11.2, 1.0)
    spray(-2.2, -10.6, 3.6, 130)
    drag(-2.4, -11.2, -2.4, -16.4, .7, .85)
    pool(-2.4, -16.4, 1.45)
    spray(-2.4, -16.4, 2.8, 70)
    pool(-4.2, -15.2, .55)
    drag(-2.4, -16.4, -2.4, -19.4, .7, .8)
    for i in range(5):
        pool(-1.12 + .1 * (i % 2), -17.0 - i * .8, .26)              # what his wrist leaves each time he puts it down
    pool(-2.4, -19.9, 1.7)
    spray(-2.4, -19.9, 2.6, 50)
    return s


STAIN = stain()


# ------------------------------------------------------------------ a panel


class Panel(D.Picture):
    def __init__(self, stock, scene, p, poses, geo, W, H):
        fr = copy.copy(scene['frames'][p['on']])
        eye, aim, fov = p['cam']
        fr.update(eye=eye, aim=aim, fov=fov, roll=p.get('roll', 0), focus=float(np.linalg.norm(np.subtract(aim, eye))), bokeh=p.get('bokeh', 0), vignette=p.get('vignette', 0), vignetteColor=p.get('red', 0),
                  blur=0, flash=0, dim=0, tint=0, pov=False, show=[], gone=p.get('gone', False))
        for k in ('fans', 'mood'):
            if 'fansOf' in p:
                fr[k] = scene['frames'][p['fansOf']][k]
        fr.update(p.get('fr', {}))
        self.old = p.get('things', ('step', 'landing', 'sun', 'moon', 'drift', 'flowers', 'petal', 'coupon'))
        fr['things'] = [t for t in fr.get('things', []) if any(w in t[0] for w in self.old)]
        if p.get('nofx'):
            fr['fx'] = {}
        if 'you' in p:
            fr['yourself'] = p['you']
            if p['you'] is None:
                del fr['yourself']
        super().__init__(stock, scene, fr, poses, W, H)
        self.p, self.bin = p, geo

    # ---- him

    def himself(self):
        p, fr = self.p, self.fr
        if not p.get('him', True) or fr.get('gone'):
            return
        o = p['him'] if isinstance(p.get('him'), dict) else {}
        name = o.get('rig', fr['rig'])
        rig = self.k.hurt[name] if o.get('hurt', True) else self.k.rigs[name]
        g = self.poses.get(fr['time'], 'him ' + fr['rig'])
        ch, hid, names = g
        L_ = np.zeros((3, len(rig.names), 3))
        L_[2] = 1
        hide = np.zeros(len(rig.names), bool)
        keep = o.get('keep', False)
        for j, n in enumerate(names):
            i = rig.index.get(n)
            if i is None:
                continue
            c = ch[j]
            if keep:
                L_[0, i], L_[1, i] = np.degrees([-c[0], -c[1], c[2]]) - rig.rest[i], (-c[3], c[4], c[5])
            L_[2, i] = c[6:9]
            hide[i] = hid[j]
        for n in ('blood', 'blood_drop', 'hand_blood', 'hand_blood_drop', 'tears', 'sweat', 'blush') if not o.get('tears') else ('blood', 'blood_drop', 'hand_blood', 'hand_blood_drop'):
            if n in rig.index:
                hide[rig.index[n]] = True
        if o.get('tears'):
            i = rig.index['tears']
            hide[i], L_[2, i] = False, 1
        if 'face' in o:
            FB.looks(L_, rig.index, o['face'])
        lean = o.get('lean', 0)
        if not keep:
            # over on his front by that much, whatever is lowest of him on the sand
            a = np.radians(lean)
            low = min(12 + y * np.cos(a) + z * np.sin(a) for y in (-8.5, 12) for z in (-8, 8)) if lean else 3.4
            L_[0, rig.index['torso']] = (lean, 0, o.get('roll', 0))
            L_[1, rig.index['torso'], 1] = -low + o.get('up', 0)
        for n, r in o.get('rot', {}).items():
            L_[0, rig.index[n]] = r
        at, yaw = o.get('at', fr['him'][:3]), o.get('yaw', fr['him'][3])
        if len(at) == 2:
            at = (at[0], 0, at[1])
        s = o.get('scale', fr.get('scale') or 1.7)
        M, vis = R.hierarchy(rig.parent, rig.pivot, L_[0] + rig.rest, L_[1], L_[2], hide)
        E = F.T(*at) @ F.Ry(180 - yaw) @ F.S(s)
        P, idx, sh = R.skin(E @ F.S(1 / 16), M, vis, rig.P0, rig.bone, -1.0)
        if 'only' in o:
            of = np.array([rig.names[b].startswith(o['only']) for b in rig.bone[idx]])
            P, idx, sh = np.ascontiguousarray(P[of]), idx[of], np.ascontiguousarray(sh[of])
        n = fr.get('night', 0)
        rgb = np.clip((.35 + .65 * sh)[:, None] * self.lit((at[0], at[1] + .8, at[2]), 15 if n > .3 else 0), 0, 1)
        if 'petals' in o:
            # what of him has gone to flowers, from that wrist up and across
            c = P.mean(1)
            right = np.array([np.cos(np.radians(yaw)), 0, np.sin(np.radians(yaw))])
            q = ((c - at) @ right) * -1 + .35 * np.sin(c[:, 1] * 5) + .2 * np.sin(c[:, 1] * 11)
            gone = q > o['petals']
            P, idx, rgb = np.ascontiguousarray(P[~gone]), idx[~gone], rgb[~gone]
        self.cv.quads(P, rig.UV[idx], self.k.tex.get(name), rgb)
        if self.k.glow.get(name) is not None:
            self.cv.quads(P, rig.UV[idx], self.k.glow[name], np.ones((len(P), 3)))
        self.joints = lambda b, q: ((E @ F.S(1 / 16)) @ (M[rig.index[b]] @ np.r_[q, 1]) * [1, 1, 1, 1])[:3]

    def bits(self):
        """What is lying about, or flying: a leg, his hand; how each is turned."""
        rig = self.k.rigs['papon_muertos']
        for kind, at, turn, s in self.p.get('bits', ()):
            b = rig.index['leg_r' if kind == 'leg' else 'fore_r']
            on = rig.bone == b
            P = rig.P0[on]
            U = rig.UV[on]
            if kind == 'hand':
                f = np.array([q[:, 1].max() <= 4.51 for q in P])
                P, U = P[f], U[f]
            lo, hi = P.reshape(-1, 3).min(0), P.reshape(-1, 3).max(0)
            mid = (lo + hi) / 2
            cubes = [((lo[0], hi[1], lo[2]), (hi[0] - lo[0], .25, hi[2] - lo[2]), 'blood'), ((lo[0] + .7, hi[1] + .1, lo[2] + .7), (hi[0] - lo[0] - 1.4, .3, hi[2] - lo[2] - 1.4), 'dark')]
            Q, V = list(P), list(U)
            for o, z, k in cubes:
                for q, _ in F.cube_faces({'origin': o, 'size': z, 'uv': [0, 0]}):
                    Q.append(q), V.append(ink(k, 'papon_muertos'))
            E = F.T(*at) @ F.Ry(turn[1]) @ F.Rx(turn[0]) @ D.F.Ry(turn[2]) @ F.S(s / 16)
            W = np.ascontiguousarray((np.array(Q) - mid) @ E[:3, :3].T + E[:3, 3])
            self.cv.quads(W, np.array(V), self.k.tex['papon_muertos'], (.4 + .6 * R.shades(W))[:, None] * self.lit((at[0], 1, at[2]), 15 if self.fr['night'] > .3 else 0))

    def mats(self):
        """The stain, as far as it has got ({@code blood}: the z it has reached)."""
        to = self.p.get('blood', -99)
        if to is None:
            return
        cells = [(k, v) for k, v in STAIN.items() if k[1] * PX > to]
        if 'bloom' in self.p:
            rs = np.random.RandomState(2)
            cells = [(k, v if (k[1] * PX) < self.p['bloom'] else ['petal', 'petal2', 'petal3'][rs.randint(3)]) for k, v in cells]
        x = np.array([k for k, _ in cells], float) * PX
        y = .034
        P = np.stack([np.stack([x[:, 0] + a, np.full(len(x), y), x[:, 1] + b], -1) for a, b in ((0, 0), (0, PX), (PX, PX), (PX, 0))], 1)
        c = np.array([INK[v] for _, v in cells]) / 255 * self.lit((-2.4, .5, -18), 13 if self.fr['night'] > .3 else 0)
        c = np.where(np.array([v in ('shine', 'wet') for _, v in cells])[:, None], np.minimum(1, c * 1.25), c)
        self.cv.quads(np.ascontiguousarray(P), np.zeros((len(P), 4, 2)), self.k.white, c)

    def drops(self):
        """Blood in the air, petals, rain, snow: squares turned to the camera."""
        cv = self.cv

        def squares(at, w, h, rgb, al=1.0, mode=R.BLEND):
            at = np.asarray(at, float)
            up = np.array([0, 1, 0.]) if h > w * 3 else cv.u
            q = np.stack([at + a * w * cv.r + b * h * up for a, b in ((-1, 1), (-1, -1), (1, -1), (1, 1))], 1)
            for i in (1, -1):
                cv.quads(np.ascontiguousarray(q[:, ::i]), np.zeros((len(q), 4, 2)), self.k.white, np.ascontiguousarray(np.broadcast_to(rgb, (len(q), 3)).astype(float)), mode, al)
        for at, way, n, spread, size, kinds in self.p.get('burst', ()):
            rs = np.random.RandomState(n)
            t = rs.rand(n) ** .7
            q = np.array(at) + np.array(way) * t[:, None] + rs.normal(0, spread, (n, 3)) * (.25 + t[:, None])
            q = q[q[:, 1] > .05]
            lit = self.lit((q[:, 0].mean(), 1.5, q[:, 2].mean()), 14 if self.fr['night'] > .3 else 0)
            for i, k in enumerate(kinds):
                m = q[i::len(kinds)]
                squares(m, size * (1 + .5 * (i % 2)), size * (1 + .5 * (i % 2)), np.array(INK[k]) / 255 * lit, 1.0, R.OPAQUE)
        for kind, n in self.p.get('air', ()):
            rs = np.random.RandomState(7 if kind == 'rain' else 8)
            d = rs.uniform(5, 28, n)
            x, y = rs.uniform(-1, 1, (2, n)) * 1.05
            at = cv.eye + cv.f * d[:, None] + cv.r * (x * d * self.W / 2 / cv.focal)[:, None] + cv.u * (y * d * self.H / 2 / cv.focal)[:, None]
            at = at[np.argsort(-d)]
            if kind == 'rain':
                squares(at, .006, .34, (.62, .74, .95), .32)
            elif kind == 'beads':
                squares(at, .013, .034, (.7, .84, 1.0), .85)
            elif kind == 'petals':
                for i, k in enumerate(('petal', 'petal2', 'petal3')):
                    squares(at[i::3], .05, .036, np.array(INK[k]) / 255, 1.0)
            else:
                squares(at, .028, .028, (.97, .98, 1.0), .95)

    # ---- the rest of them

    def actors(self):
        p, fr, k = self.p, self.fr, self.k
        rig = k.weeps['mariachi']
        for i, b in enumerate(fr['band']):
            if i not in p.get('band', range(13)):
                continue
            inst, w, h = D.ROLES[i]
            hidden = [x + e for x in D.INSTRUMENTS for e in ('', '_floor') if not (x == inst or i >= 10 and x == 'hand_mic')]
            hidden += [q for q, on in (('bow', inst == 'violin'), ('mic_stand', False), ('shades', i == 0 and p.get('shades', False)), ('chair', i == 9)) if not on]
            o = p.get('singer', {}) if i == 0 else {}
            at, yaw = o.get('at', b[:3]), o.get('yaw', b[3])
            clip = o.get('clip') or (p.get('clips') or {}).get(i) or p.get('clip')
            if clip:
                clip = tuple(c.replace('@', {'guitar': 'guitar', 'vihuela': 'guitar', 'guitarron': 'guitar'}.get(inst, inst if inst in ('trumpet', 'violin') else 'coro')) if isinstance(c, str) else c for c in clip)
                La = rig.local(clip[0], clip[1] + (i % 4) * .13)
                hide = np.array([n in hidden for n in rig.names])
                for n, r in o.get('rot', {}).items():
                    La[0, rig.index[n]] = r
                M, vis = R.hierarchy(rig.parent, rig.pivot, La[0] + rig.rest, La[1], La[2], hide)
            else:
                M, vis = rig.pose_game(*self.poses.get(fr['time'], 'band %d' % i), hidden)
            for n in ('tearsheet',) if not p.get('crying') else ():
                pass
            tex = 'mariachi_muertos' if fr['bones'][i] else 'mariachi'
            src = k.bloody if i == 0 and p.get('hands') else rig
            E = F.T(*at) @ F.Ry(180 - yaw) @ np.diag([1.12 * w, 1.12 * h, 1.12 * w, 1.0])
            P, idx, sh = R.skin(E @ F.S(1 / 16), M, vis, src.P0, src.bone, -1.0)
            if not p.get('crying'):
                m = idx < src.dry[0]
                m |= idx >= src.dry[1]
                P, idx, sh = np.ascontiguousarray(P[m]), idx[m], np.ascontiguousarray(sh[m])
            rgb = np.clip((.35 + .65 * sh)[:, None] * self.lit((at[0], at[1] + .8, at[2]), 14 if fr['night'] > .3 else 0), 0, 1)
            self.cv.quads(P, src.UV[idx], k.tex[tex] if tex in k.tex else rig.tid, rgb)
        if 'yourself' in fr:
            self.yourself(fr['yourself'])

    def fans(self):
        """Everybody in the stands with a face for it: one pass a feeling, each seat's by its own dice."""
        fr, sc, was = self.fr, self.scene, self.k.rigs['arena_fan']
        feel = self.p.get('feel')
        if not feel or 'fans' not in fr:
            return super().fans()
        key = 'seatsDead' if fr['dead'] else 'seats'
        seats = np.array(sc[key], float).reshape(-1, 5)
        roll = np.random.RandomState(5).permutation(len(seats)) % sum(feel.values())
        n = 0
        for name, w in feel.items():
            mine = (roll >= n) & (roll < n + w)
            n += w
            there = seats.copy()
            there[~mine, 1] -= 9999
            f = copy.copy(fr)
            f['fans'] = [list(p) for p in fr['fans']]
            for p in f['fans']:
                p[12] = p[13] = 0                                      # (brows and mouth: feeling())
                p[2] += {'down': 9, 'sob': -5, 'chant': -8, 'fear': 4}.get(name, 0)
            self.fr, self.scene = f, dict(sc, **{key: there})
            self.k.rigs['arena_fan'] = self.k.feels[name, bool(fr['dead']) and not fr.get('wave', -1) > 0]
            super().fans()
        self.fr, self.scene, self.k.rigs['arena_fan'] = fr, sc, was

    def serpents(self, geo):
        n = self.p.get('snakes')
        if n is None:
            return
        self.fr['geo'] = self.k.snakes[0][n]
        super().serpents(self.k.snakes[1])

    def ignis(self):
        for name, at, s, turn in self.p.get('put', ()):
            m, E = self.k.tale[name], F.T(*at) @ F.Ry(turn[1]) @ F.Rx(turn[0]) @ F.S(s)
            P = np.ascontiguousarray(m.P @ E[:3, :3].T + E[:3, 3])
            self.cv.quads(P, m.UV, m.tid[''], (.5 + .5 * R.shades(P))[:, None] * np.ones(3))
        self.mats()
        self.bits()
        self.drops()

    def draw(self, geo):
        im = super().draw(geo)
        for f in self.p.get('over', ()):
            im = f(self, im)
        return im


# ------------------------------------------------------------------ over the picture


def clouds(H, W, seed, octaves=(4, 9, 20, 44), warp=1.0):
    rs = np.random.RandomState(seed)
    out = np.zeros((H, W), np.float32)
    for i, n in enumerate(octaves):
        out += cv2.resize(rs.rand(max(2, n * 9 // 16), n).astype(np.float32), (W, H), interpolation=cv2.INTER_CUBIC) / (1.7 ** i)
    out -= out.min()
    return out / out.max()


def bars(a):
    b = int(a.shape[0] * D.BAR)
    a[:b] = a[a.shape[0] - b:] = 0
    return a


def his_eyes(s, k=1.0):
    """Out of his eyes: twice, soft, red coming down over it."""
    def f(p, im):
        a = np.asarray(im, np.float32) / 255
        H, W = a.shape[:2]
        a = cv2.GaussianBlur(a, (0, 0), H / 260 * k)
        a = .58 * a + .42 * np.roll(np.roll(a, int(W * .022 * k), 1), int(H * .012), 0)
        g = a.mean(-1, keepdims=True)
        a = g * .45 + a * .55
        ys, xs = np.mgrid[-1:1:H * 1j, -1:1:W * 1j]
        edge = np.clip((xs ** 2 * .8 + ys ** 2 * 1.2) - .35 * (2 - k), 0, 1) ** .8 * (.55 + .7 * clouds(H, W, s))
        m = np.clip(edge * 1.25, 0, .96)[..., None]
        a = a * (1 - m) + np.array([.32, .012, .02]) * m
        # what has run down over the eye
        rs = np.random.RandomState(s)
        lay = np.zeros((H, W), np.float32)
        for _ in range(int(9 * k)):
            x, w = rs.uniform(0, 1) ** 1 * W, rs.uniform(.008, .03) * W
            y = rs.uniform(.25, .8) * H
            cv2.line(lay, (int(x), 0), (int(x + rs.uniform(-.02, .02) * W), int(y)), .75, int(w))
            cv2.circle(lay, (int(x), int(y)), int(w * .8), .9, -1)
        lay = cv2.GaussianBlur(lay, (0, 0), H / 70)[..., None]
        a = a * (1 - lay * .8) + np.array([.5, .02, .03]) * lay * .8
        return Image.fromarray((bars(np.clip(a, 0, 1)) * 255).astype(np.uint8))
    return f


def warrior(cut=None):
    """The same frame, and you the only thing in it made of smoke (in exactly your shape), and behind you what was foretold."""
    def f(p, im):
        W, H = im.size
        q = copy.copy(p)
        q.cv = F.Canvas(W, H, p.fr['eye'], p.fr['aim'], p.fr['fov'], p.fr['roll'], p.k.atlas)
        q.cv.color[:] = 0
        q.cv.depth[:] = 1e9
        q.yourself(p.fr['yourself'])
        me = (q.cv.depth < 1e8).astype(np.float32)
        ys, xs = np.mgrid[0:H, 0:W].astype(np.float32)
        n1, n2 = clouds(H, W, 21), clouds(H, W, 22, (7, 16, 36, 80))
        # his edge comes away upward and downwind
        torn = np.zeros_like(me)
        for i in range(1, 26):
            d = i / 25
            mx = xs - W * (.075 * d) * (n1 - .2) * 1.6 + np.sin(ys / H * 18 + i * .3) * W * .003 * d
            my = ys + H * .15 * d * (n2 + .1)
            torn = np.maximum(torn, cv2.remap(me, mx, my, cv2.INTER_LINEAR) * (1 - d) ** 1.1 * np.clip(n2 * 1.9 - .45, 0, 1))
        away = np.hypot((xs - W * .5) / W, (ys - H * .5) / H)
        back = .60 + .22 * (n1 - .5) - .62 * away
        back = back + .10 * (n2 - .5)
        # the seat, and two long shapes, only just there
        lay = np.zeros((H, W), np.float32)
        for s in (-1, 1):
            pts = [(W * (.5 + s * (.17 + .13 * t + .06 * np.sin(t * 7))), H * (.86 - .72 * t + .05 * np.sin(t * 9))) for t in np.linspace(0, 1, 40)]
            for i, (a, b) in enumerate(zip(pts, pts[1:])):
                cv2.line(lay, tuple(map(int, a)), tuple(map(int, b)), 1.0, max(2, int(W * (.036 - .024 * i / 40))))
            cv2.ellipse(lay, (int(W * (.5 + s * .185)), int(H * .155)), (int(W * .042), int(H * .045)), 0, 0, 360, 1.0, -1)
        lay = cv2.GaussianBlur(lay, (0, 0), H / 60)
        back = back * (1 - .30 * lay * (.4 + n2))
        k = np.clip(np.maximum(me, torn * .95), 0, 1)
        body = .07 + .10 * n2 * me + .05 * (1 - me)
        rim = np.clip(cv2.GaussianBlur(me, (0, 0), H / 70) - me, 0, 1)
        g = back * (1 - k) + body * k + rim * .28
        a = np.repeat(g[..., None], 3, -1) * np.array([1.0, .985, .96])
        a *= .93 + .07 * np.random.RandomState(1).rand(H, W, 1)
        a = np.clip(a, 0, 1)
        if cut:
            real = np.asarray(im, np.float32) / 255
            for x0, x1 in cut:
                a[:, int(x0 * W):int(x1 * W)] = real[:, int(x0 * W):int(x1 * W)]
        return Image.fromarray((bars(a.copy()) * 255).astype(np.uint8))
    return f


def lamps(p, im):
    """The stands' own lamps up a little: these are shots of faces."""
    a = np.asarray(im).astype(float) / 255
    return Image.fromarray((np.clip(a ** .8 * 1.18, 0, 1) * 255).astype(np.uint8))


def cold(p, im):
    a = np.asarray(im, np.float32) / 255
    a = a.mean(-1, keepdims=True) * .55 + a * .45
    return Image.fromarray((bars(np.clip(a * [.92, 1.0, 1.12], 0, 1)) * 255).astype(np.uint8))


# ------------------------------------------------------------------ the story

X, Z = -2.4, -19.9
SKY = ('step', 'landing', 'sun', 'moon')
HIM, FELL = (X, Z), (X, -16.4)
LEGS = [('leg', (-3.9, .34, -10.6), (84, 30, 0), 2.1), ('leg', (-.7, .34, -9.6), (96, 200, 0), 2.1)]
HAND = ('hand', (-4.5, .26, -14.2), (80, 60, 0), 1.9)
LEFT = LEGS + [HAND]
YOU = [X, 0, Z + 3.0, 180, 0, 26, 0, 0, 4, 0, 7, -10, 0, -7, 0, 0]
FARYOU = [X + 2.6, 0, -11.0, 180, 0, 4, 0, 0, 4, 0, 7, -10, 0, -7, 0, 0]
KNEEL = [X + 1.95, 0, Z + 1.15, 120, 0, 8, .28, 0, -26, 0, 4, -34, 6, -6, 58, -52]
UPRIGHT = {'arm_r': (-10, 0, 26), 'arm_l': (-6, 0, -20)}
HOLD = dict(at=(X - 1.55, 0, Z - 1.35), yaw=-52, clip=('end_hold', .5))


def crawl(**o):
    return dict(dict(at=(X, -17.6), yaw=180, lean=66, face='strain', rot={'arm_l': (-150, 0, -16), 'arm_r': (-96, 0, 30), 'fore_r': (-20, 0, 0)}), **o)


def held(**o):
    return dict(dict(at=HIM, yaw=0, lean=-14, face='over', rot=UPRIGHT), **o)


STAGE = dict(at=(0, 1, -36.4), yaw=8, clip=('shocked_a', .5))
NIGHT, SMILE, MORNING = 30, 102, 139
F0 = (X, 1.5, Z)
BOW = ('bow', 1.0)

PANELS = [
    # ---- the last blow
    dict(act='THE LAST BLOW', on=1, cam=((2.6, .8, -2.9), (-2.0, 1.9, -6.9), 56), roll=-7, blood=None, him=dict(at=(X, 1.1, -7.6), yaw=0, lean=-24, scale=2.0, face='terror', rot={'arm_r': (-120, 0, 50), 'arm_l': (-60, 0, -70)}),
         you=[X + .2, 0, -3.6, 180, 0, -8, 0, 8, -120, -20, 10, 20, 0, -14, 34, -30], bits=[('leg', (-3.7, .7, -5.3), (40, 20, 30), 2.0), ('leg', (-.7, 1.0, -5.2), (-50, 70, 10), 2.0), ('hand', (-4.4, 3.5, -5.6), (30, 40, 60), 1.9)],
         burst=[((X - .9, 1.0, -7.0), (-.6, -.3, 2.0), 150, .34, .034, ('blood', 'wet', 'dark')), ((X + .9, 1.1, -7.0), (.9, -.3, 1.8), 150, .34, .034, ('blood', 'wet', 'dark')), ((X - 1.5, 2.9, -7.0), (-1.4, .9, 1.2), 120, .28, .032, ('blood', 'wet', 'dark'))],
         note='Your last hit, slowed right down. It takes both his legs and the hand he put up to stop it. All sound drops to a ringing.'),
    dict(on=NIGHT, cam=((-5.7, .5, -11.9), (-2.9, .85, -16.4), 48), him=dict(at=FELL, yaw=0, lean=52, face='stunned', rot={'arm_l': (-150, 0, -24), 'arm_r': (-120, 0, 50)}), you=None, bits=LEFT, blood=-17.8,
         singer=dict(at=(0, 1, -36.4), yaw=8), note='He lands face down and slides, leaving a real smear. His own hand drops in front of us. The blood stays for the whole scene.'),
    dict(on=NIGHT, fansOf=0, cam=((22.4, 9.8, 36.6), (24.2, 9.3, 43.0), 46), you=None, him=False, over=[lamps], note='The stands. Every face stopped: mouths open, eyes wide. Not one sound out of thousands of them.'),
    dict(on=NIGHT, cam=((-2.4, 2.6, -29.0), (.3, 2.9, -38), 50), clip=('jaw_drop', 1.2), him=False, you=None, singer=dict(at=(0, 1, -36.4), yaw=8, clip=('shocked_a', .5)), note='The band. A trumpet slips out of a hand; we hear only that, on the stone.'),
    dict(on=NIGHT, cam=((-2.0, .42, -11.5), (-2.4, .92, -15.6), 38), him=dict(at=FELL, yaw=0, lean=58, face='stunned', rot={'arm_l': (-140, 0, -30), 'arm_r': (-40, 0, 40)}), you=None, bits=LEFT[2:], blood=-17.8, bokeh=.5,
         note='His face, close: a crack down from his brow, a black eye, a tooth gone, blood from his brow and his mouth. He breathes.'),
    dict(on=NIGHT, cam=((-1.6, 1.0, -11.9), (-2.75, 1.35, -16.0), 40), him=dict(at=FELL, yaw=0, lean=26, face='knows', rot={'arm_r': (-112, -34, 0), 'arm_l': (-60, 0, -40), 'fore_r': (-24, 0, 0)}), you=None, blood=-17.8,
         burst=[((-3.0, 1.75, -14.9), (.1, -1.6, .2), 36, .06, .03, ('blood', 'wet'))], note='He lifts his hand to look at it. There is no hand. No scream: just his face as he understands.'),
    dict(on=NIGHT, cam=((-1.2, 10.5, -12.2), (-2.4, 0, -14.4), 52), him=dict(at=FELL, yaw=150, lean=74, face='strain', rot={'arm_l': (-140, 0, -30), 'arm_r': (-100, 0, 40)}), you=None, bits=LEFT, blood=-17.8,
         note='From straight above: what is left of him, and what is not.'),
    # ---- the throne
    dict(act='THE THRONE', on=NIGHT, cam=((-4.3, 1.7, -11.0), (-1.0, 4.6, -34), 50), him=dict(at=FELL, yaw=180, lean=20, rot={'arm_l': (-104, 0, -20), 'arm_r': (-60, 0, 24)}), you=None, bits=LEFT[2:], blood=-17.8, singer=STAGE, say="No... not yet... I can still...",
         note='He looks up. The throne, empty, nobody guarding it. (The line we already have.)'),
    dict(on=NIGHT, cam=((-3.9, .55, -23.6), (-1.9, 1.25, -17.0), 44), him=crawl(at=(X, -18.4), lean=34, rot={'arm_l': (-128, 0, -18), 'arm_r': (-74, 0, 34)}), you=FARYOU, bits=LEFT, blood=-19.6, singer=STAGE, note='He goes for it anyway, on one hand and a wrist. You stand behind him and he does not even look at you.'),
    dict(on=NIGHT, cam=((1.5, .5, -20.6), (-1.1, .55, -18.6), 40), him=crawl(at=(X, -18.0), lean=40, rot={'arm_r': (-88, 0, 30), 'arm_l': (-120, 0, -16)}), you=None, blood=-19.6, singer=STAGE, burst=[((-1.1, .25, -19.0), (.1, .3, -.2), 46, .16, .024, ('blood', 'wet'))], note='The wrist comes down on the stone, slips, comes down again. Each one leaves its mark.'),
    dict(on=NIGHT, cam=((X, 1.2, -19.4), (-1.5, 4.9, -34), 74), him=dict(at=(X - .1, -.35, -19.6), yaw=180, lean=0, only=('arm_l', 'fore_l'), rot={'arm_l': (-92, 22, 0)}), you=None, singer=dict(at=(-1.6, .5, -27.6), yaw=0, clip=('end_run', .25)), blood=-19,
         over=[his_eyes(3, .65)], note='Out of his eyes, slow motion: his arm reaching, the throne swimming in two. The maestro has jumped off the stage.'),
    dict(on=NIGHT, cam=((X, 1.0, -19.6), (-2.5, 1.35, -24), 70), roll=11, him=dict(at=(X + .1, -.45, -19.8), yaw=180, lean=0, only=('arm_r', 'fore_r'), rot={'arm_r': (-88, -18, 0)}), you=None, singer=dict(at=(-2.5, 0, -23.0), yaw=2, clip=('end_run', .55), rot={'arm_r': (-95, 0, 14), 'arm_l': (-95, 0, -14)}), blood=-19,
         over=[his_eyes(8, 1.0)], note='His heart, slower. The view tips over. The maestro running at him, arms out, shouting with no sound.'),
    dict(on=NIGHT, cam=((3.4, 1.0, -22.2), (-2.7, 1.0, -20.4), 44), him=dict(at=HIM, yaw=180, lean=40, face='strain', rot={'arm_l': (-130, 0, -10), 'arm_r': (-40, 0, 30)}), you=None, singer=dict(at=(-2.6, 0, -22.1), yaw=0, clip=('end_hold', .4)), hands=1, blood=-99, crying=1,
         say='¡Jefe! ...¡Jefe!', who='Maestro', note='He throws himself down in front of him and stops him, out of breath.'),
    dict(on=NIGHT, cam=((-3.0, 1.35, -18.9), (-4.0, 1.25, -21.2), 44), him=False, you=None, singer=dict(at=(-4.0, 0, -21.6), yaw=-20, clip=('end_hold', .5), rot={'arm_r': (-100, 28, 0), 'arm_l': (-100, -28, 0)}), hands=1, crying=1,
         say='(sniffs) Jefe... no, no... (sniffs)', who='Maestro', note='He tries to hold it shut. He looks at his hands. He sniffs, and it is barely a voice.'),
    # ---- you
    dict(act='THE PROPHECY', on=NIGHT, cam=((X + 1.5, 2.1, Z + 5.6), (X - .3, 1.15, Z), 44), him=held(face='knows'), you=[X + 1.0, 0, Z + 3.4, *YOU[3:]], singer=HOLD, hands=1, crying=1, note='The maestro turns him over and holds him up. A shadow comes over them both.'),
    dict(on=NIGHT, cam=((X + .15, 1.55, Z + 2.5), (X + .05, 1.62, Z), 38), him=held(face='knows', lean=-8), you=None, singer=HOLD, hands=1, note='He looks up.'),
    dict(on=NIGHT, cam=((X, 1.0, Z + 1.0), (X, 1.42, Z + 3.0), 58), you=[X, 0, Z + 3.0, 180, 0, 14, 0, 0, 4, 0, 7, -10, 0, -7, 0, 0], him=False, band=(), note='You, standing over him. Nothing special. Then a drum...'),
    dict(on=NIGHT, cam=((X, 1.0, Z + 1.0), (X, 1.42, Z + 3.0), 58), you=[X, 0, Z + 3.0, 180, 0, 14, 0, 0, 4, 0, 7, -10, 0, -7, 0, 0], him=False, band=(), over=[warrior()],
         note='...and the SAME frame is smoke: the warrior of the prophecy, in exactly your shape (your skin, your armour), his serpents behind you.'),
    dict(on=NIGHT, cam=((X, 1.0, Z + 1.0), (X, 1.42, Z + 3.0), 58), you=[X, 0, Z + 3.0, 180, 0, 14, 0, 0, 4, 0, 7, -10, 0, -7, 0, 0], him=False, band=(), over=[warrior([(.40, .5), (.6, .72)])],
         note='You. The warrior. You. The warrior. Four cuts, faster each time, until they are one.'),
    dict(on=NIGHT, cam=((X + .5, 1.35, Z + 3.7), (X - .05, 1.4, Z), 44), roll=5, him=held(face='terror', lean=-26, rot={'arm_r': (-86, 0, 34), 'arm_l': (-96, 0, -36)}), you=None, singer=HOLD, hands=1, crying=1,
         say="No. No, no, no... it's YOU.", note='He loses it: pushes himself away from you, what is left of his arm up between you.'),
    dict(on=NIGHT, cam=((X - .5, 1.6, Z + 4.3), (X, 1.2, Z), 38), him=held(face='over', lean=-10), you=None, singer=HOLD, hands=1, crying=1, say='All this time... then it is over. My time is over.', note='And it goes out of him. He looks at the throne, and lets it go.'),
    # ---- what he leaves
    dict(act='WHAT HE LEAVES', on=NIGHT, cam=((X - 2.3, 1.8, Z + 4.4), (X + .75, 1.2, Z + .4), 42), him=held(face='dear', rot={'arm_l': (-74, 34, -4), 'arm_r': (-10, 0, 26)}), you=KNEEL, singer=HOLD, hands=1, put=[('finale_end_key', (X + 1.28, 1.0, Z + 1.05), .5, (0, 60))], say="Don't scratch her.", note='His one hand, shaking, finds the keys. He puts them in yours and will not let go until you nod. (Recorded line.)'),
    dict(on=NIGHT, cam=((-2.4, 2.5, -29.2), (.2, 2.6, -38), 48), clip=BOW, crying=1, him=False, you=None, singer=HOLD, note='Behind them the band have come to the edge of the stage. One after another they bow, and stay down.'),
    dict(on=NIGHT, cam=((22.4, 9.8, 36.6), (24.2, 9.3, 43.0), 40), crying=1, you=None, him=False, over=[lamps], note='It goes through the stands, each his own way: sobbing, lip shaking, looking away, holding it in. First sound from them in a minute.'),
    # ---- the world without him
    dict(act='THE WORLD COMES APART', on=77, cam=((9, 1.6, 7), (-1, 30, -16), 74), snakes='wild', you=None, him=False, note='A roar cuts it off. Nobody holds his serpents any more: they go for each other over the bowl.'),
    dict(on=79, things=SKY, cam=((-9.4, 2.4, -11.2), (-1.2, 4.0, -27), 62), him=held(face='knows', yaw=200), you=[X + 1.5, 0, Z + 1.5, 190, 0, -20, 0, 0, 10, 0, 7, -10, 0, -7, 0, 0], singer=HOLD, hands=1, snakes='low', note='Day. In one second. Slow at first, this camera never moves...'),
    dict(on=NIGHT, things=SKY, cam=((-9.4, 2.4, -11.2), (-1.2, 4.0, -27), 62), him=held(face='knows', yaw=200), you=[X + 1.5, 0, Z + 1.5, 190, 0, -20, 0, 0, 10, 0, 7, -10, 0, -7, 0, 0], singer=HOLD, hands=1, snakes='low', air=[('rain', 900)], note='...night, and rain, thin enough to see everything through...'),
    dict(on=79, things=SKY, cam=((-9.4, 2.4, -11.2), (-1.2, 4.0, -27), 62), him=held(face='knows', yaw=200), you=[X + 1.5, 0, Z + 1.5, 190, 0, -20, 0, 0, 10, 0, 7, -10, 0, -7, 0, 0], singer=HOLD, hands=1, snakes='low', air=[('snow', 340)], over=[cold], note='...day, and the rain is snow. Rain, snow, day, night, faster and faster; the weather never hides anybody.'),
    dict(on=82, fansOf=0, cam=((22.4, 9.7, 37.0), (24.2, 9.2, 43.0), 48), roll=4, crying=1, him=False, you=None, air=[('rain', 170)], over=[lamps], note='The stands, frightened now: eyes up, teeth chattering, holding on.'),
    dict(on=84, cam=((2.6, 12.4, -38.4), (0, 12, -46.6), 46), him=False, you=None, air=[('snow', 90)], over=[cold], note='The throne he kept warm: frost over the seat. It will not hold.'),
    dict(on=NIGHT, cam=((X + 1.0, 1.2, Z + 4.6), (X - .35, 1.45, Z), 46), roll=-6, him=held(face='shout', lean=4, rot={'arm_r': (-20, 0, 118), 'arm_l': (-16, 0, -20)}), you=None, singer=HOLD, hands=1, crying=1, air=[('rain', 170)],
         burst=[((X - 2.0, 2.2, Z + .1), (-.5, .1, .3), 50, .18, .034, ('blood', 'wet'))], say='GO!!!', note='He throws that arm out at the throne. (The GO we already have.)'),
    dict(on=91, cam=((4.6, .7, -17.8), (-.3, 5.6, -36), 66), him=False, you=[1.2, 0, -20.6, 188, 0, -18, 0, 12, 50, 0, 6, -50, 0, -6, -44, 44], singer=HOLD, snakes='low', air=[('snow', 160)], note='The steps slam up out of the ground, one, two, three. You are already running.'),
    dict(on=NIGHT, cam=((3.6, 8.4, -29.4), (-1.0, 6.7, -34.2), 60), roll=-7, him=False, you=[0, 5.1, -33.6, 180, 0, -10, 0, 14, 56, 0, 6, -56, 0, -6, -46, 46], snakes='low', fr={'things': None}, steps=1, air=[('rain', 700)], note='A serpent goes by right over the steps. They are coming apart behind you.'),
    dict(on=101, cam=((1.5, 10.6, -39.8), (0, 11.7, -46.6), 44), him=False, air=[('snow', 90)], note='You turn. You sit.'),
    # ---- still
    dict(act='EVERYTHING STOPS', on=SMILE, cam=((-13, 6.5, -21), (0, 9.5, -46), 60), him=held(face='smile', yaw=180), singer=HOLD, hands=1, snakes='turned', air=[('beads', 300), ('snow', 170)], note='Silence. Every drop and every flake hangs where it was.'),
    dict(on=SMILE, fansOf=NIGHT, cam=((22.4, 9.6, 37.4), (24.2, 9.2, 43.0), 38), him=False, you=None, crying=1, air=[('beads', 110), ('snow', 40)], note='The stands, stopped in the middle of crying.'),
    dict(on=SMILE, cam=((-2.2, 2.4, -30.4), (.6, 2.7, -38), 44), him=False, you=None, clip=BOW, crying=1, air=[('beads', 90), ('snow', 40)], note='The band, stopped in the middle of a bow.'),
    dict(on=SMILE, cam=((X + .7, 1.7, Z - 4.9), (X + .1, 1.3, Z), 38), him=held(face='smile', yaw=180, lean=-10, tears=1, rot={'arm_r': (-10, 0, 40), 'arm_l': (-6, 0, -20)}), you=None, singer=dict(at=(X + 1.5, 0, Z + 1.35), yaw=130, clip=('end_hold', .5)), hands=1, band=(0,), air=[('beads', 70), ('snow', 30)],
         burst=[((X + 1.75, 1.0, Z - .1), (0, -.6, 0), 20, .06, .035, ('blood', 'wet'))], note='And him, looking up at you, smiling. A drop of his blood on its way down, not falling.'),
    dict(on=SMILE, cam=((0, 14.2, -43.2), (0, 17.0, 0), 88), him=False, snakes='turned', air=[('beads', 200), ('snow', 120)], note='Then one thing moves. Two heads turn to the throne.'),
    dict(on=79, cam=((-3, 3.0, 9.0), (0, 40, -20), 86), him=False, you=None, snakes='spiral', air=[('snow', 160)], note='They go up, round each other, taking the rain and the snow with them, day and night still beating behind.'),
    dict(on=NIGHT, cam=((-38, 14, 30), (0, 52, -20), 84), him=False, snakes='spiral', steps=1, air=[('rain', 260)], note='Tighter. Faster. The whole bowl pulled up after them. And it stops.'),
    dict(on=136, cam=((0, 13.8, -43.2), (0, 11.0, 0), 80), him=held(rig='papon_ascended', face='smile', yaw=180), singer=HOLD, note='Dawn. It goes across the stands and gives them their faces back.'),
    dict(on=133, cam=((0, 11.0, -36.4), (0, 12.1, -46.6), 50), him=False, snakes='guard', note='You on the throne, a serpent coiled down each post, heads at your side. It is balanced again. THE shot.'),
    # ---- goodbye
    dict(act='GOODBYE', on=MORNING, cam=((-3.2, 1.5, -26.6), (-3.75, 1.15, -20.8), 46), him=held(rig='papon_ascended', face='dear', yaw=180), you=None, hands=1, crying=1, note='Quiet. The maestro does the only thing he can: he picks up his guitar, hands still red, and plays him "Amor Eterno".'),
    dict(on=MORNING, cam=((X + .6, 1.6, Z - 4.9), (X, 1.2, Z), 38), him=held(rig='papon_ascended', face='listens', yaw=180), you=None, hands=1, note='His own face again, and what we did to it. He listens.'),
    dict(on=152, cam=((-33.2, 9.6, -23.0), (-40, 9.3, -27.6), 30), him=False, you=None, crying=1, feel=SHOUT, say='PAPON! PAPON! PAPON!', who='The stands', note='One voice says his name. Then ten. Then everybody, crying.'),
    dict(on=MORNING, cam=((X + .7, 1.5, Z - 5.0), (X + .3, 1.35, Z), 42), him=held(rig='papon_ascended', face='huh', yaw=180, rot={'arm_r': (-24, 0, 104), 'arm_l': (-6, 0, -20)}), you=None, hands=1, note='He goes to wave to them. Wrong arm. He looks at it... shrugs, and waves it anyway. They laugh, and cry harder.'),
    dict(on=MORNING, cam=((X + .35, 1.6, Z - 4.7), (X, 1.25, Z), 36), him=held(rig='papon_ascended', face='dear', yaw=180), you=None, hands=1, say="Don't cry. We'll be fine.",
         note='To all of them. He means it. The stands go quiet to hear it.'),
    dict(on=161, cam=((-31.2, 9.7, -21.4), (-37.4, 9.0, -25.6), 40), him=False, you=None, feel={}, note='Nobody says anything back. One hat comes off, then a row of them, then the whole house: every hat held in both hands, every head down.'),
    dict(on=161, cam=((-2.6, 4.6, -35.6), (-3.2, 2.7, -41.0), 46), him=False, you=None, clips={i: ('end_bare', 1.6) for i in (1, 2, 3, 10, 11, 12)}, crying=1, feel={}, note='The band too. The horns and the choir have nothing left to play: hats off, down at their sides, crying.'),
    dict(on=MORNING, cam=((X - .5, 1.55, Z - 4.2), (X, 1.3, Z), 34), him=held(rig='papon_ascended', face='wink', yaw=180), you=None, hands=1, say='Keep it warm for me...   ...amigo.', note='Then up to you, on the throne. He stops. Two seconds, only the guitar. Then the one word, soft, and a wink. It is the last thing he says.'),
    dict(on=172, gone=False, cam=((X + 5.4, 2.3, Z - 5.0), (X - .6, .7, Z + 2.6), 54), him=held(rig='papon_ascended', face='smile', yaw=180, petals=.35), you=None, hands=1, bloom=-99, air=[('petals', 260)],
         burst=[((X + .9, 1.0, Z), (2.2, 1.9, 1.4), 420, .42, .04, ('petal', 'petal2', 'petal3'))], note='On the first sung word it starts, where his hand was: marigolds. And everywhere he bled, all the way back, the blood opens into flowers.'),
    dict(on=172, gone=False, cam=((X + .3, 1.6, Z - 4.8), (X + .1, 1.3, Z), 38), him=held(rig='papon_ascended', face='listens', yaw=180, petals=.05), you=None, hands=1, bloom=-99,
         burst=[((X + .1, 1.4, Z), (2.6, 1.7, .4), 420, .3, .032, ('petal', 'petal2', 'petal3'))], note='His face goes last, still smiling.'),
    dict(on=178, gone=True, cam=((X + 1.7, 1.6, Z - 5.2), (X - 1.7, 1.05, Z - 1.2), 44), you=None, hands=1, crying=1, bloom=-99, air=[('petals', 120)], note='The maestro, with nobody to play to. He plays.'),
    dict(on=133, cam=((0, 12.3, -41.2), (0, 12.0, -46.6), 56), him=False, snakes='guard', air=[('petals', 420)], note='He goes past you, over the throne, and up into the morning.'),
    dict(on=184, gone=True, cam=((-2.3, 1.55, -19.0), (-2.3, 0, -19.72), 40), blood=None, air=[('petals', 30)], note='Where he lay: a taco coupon. We go in until we can read it: "To my champion, thank you." Black. Credits.'),
]


def stock():
    k = D.Stock(['death'])
    a = json.load(open(OUT + '/snakes.json')), np.fromfile(OUT + '/snakes.bin', np.uint8)
    k.snakes = a[0], memoryview(a[1].tobytes())
    k.hurt = {n: grown(k.rigs[n], n, wounds(n), DROP, NOTCH) for n in ('papon_muertos', 'papon_ascended')}
    tears = lambda e: [('body', (x, y, -8.2), (w, h, .1), 'tear') for x, y, w, h in ((-5.8, 11, 1, 7.6), (-4.4, 14.4, .9, 4.2), (4.6, 11, 1, 7.6), (3.4, 14, .9, 4.6))]
    k.weeps = {n: grown(k.rigs[n], n, tears(n)) for n in ('mariachi', 'arena_fan')}
    k.feels = {(n, d): feeling(k.rigs['arena_fan'], n, d) for n in FEELS for d in (True, False)}
    for n, g in k.weeps.items():
        g.dry = len(g.P0) - 24, len(g.P0)
    rs, red = np.random.RandomState(4), []
    for s, x0 in (('r', -12.12), ('l', 7.88)):
        for i in range(4):
            for j in range(6):
                h = rs.uniform(.8, 3.4)
                if (i in (0, 3) or j in (0, 5)) and rs.rand() < .85:
                    red.append(('arm_%s_mesh' % s, (x0 + i * 1.06, 3.86, -3.12 + j * 1.04), (1.06, h, 1.04), ['blood', 'wet', 'dark', 'blood'][rs.randint(4)]))
    for i in range(12):
        red.append(('body', (-6 + i, 4 + rs.uniform(0, 1), -8.7), (1, max(.3, 2.4 * np.sin(i / 11 * 3.1) + rs.uniform(-1, .9)), .2), ['blood', 'dark', 'blood', 'wet'][rs.randint(4)]))
    b = grown(k.weeps['mariachi'], 'mariachi', red)
    b.dry = k.weeps['mariachi'].dry
    k.bloody = b
    return k


def shoot(job):
    i, w = job
    p = dict(PANELS[i])
    sc = D.SCENES['death'][0]
    fr = sc['frames'][p['on']]
    if p['cam'] is None:
        p['cam'] = (fr['eye'], fr['aim'], fr['fov'])
    if p.get('steps'):
        p['fr'] = {'things': sc['frames'][101]['things']}
    elif 'things' in p.get('fr', {}):
        p.pop('fr')
    h, aa = w * 9 // 16, 2
    p.setdefault('feel', p.get('feel') or (STUNNED if i < 14 else GRIEF if i < 24 else STORM if i < 34 else GRIEF))
    im = Panel(STOCK, sc, p, D.SCENES['death'][1], D.SCENES['death'][2], w * aa, h * aa).draw(D.SCENES['death'][2]).resize((w, h), Image.LANCZOS)
    if 'say' in p:
        d, f = ImageDraw.Draw(im), ImageFont.truetype(FONT, h // 21)
        who = p.get('who', 'Papon') + ': '
        if d.textlength(who + p['say'], f) > w * .94:
            f = ImageFont.truetype(FONT, int(h / 21 * w * .94 / d.textlength(who + p['say'], f)))
        y, x = h * (1 - D.BAR) + h * .025, (w - d.textlength(who + p['say'], f)) / 2
        d.text((x, y), who, (255, 190, 60), f)
        d.text((x + d.textlength(who, f), y), p['say'], (255, 255, 255), f)
    return i, im


def wrap(d, text, f, w):
    rows = ['']
    for t in text.split():
        if d.textlength(rows[-1] + ' ' + t, f) > w:
            rows.append(t)
        else:
            rows[-1] = (rows[-1] + ' ' + t).strip()
    return rows


def main():
    global STOCK
    os.chdir(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    D.SCENES['death'] = json.load(open(os.path.join(D.DRAW, 'death.json'))), F.Poses(D.DRAW, 'death'), np.memmap(os.path.join(D.DRAW, 'death_geo.bin'), np.uint8, 'r')
    STOCK = stock()
    picks = [int(a) - 1 for a in sys.argv[1:]]
    w = 960 if picks else 640
    jobs = [(i, w) for i in picks or range(len(PANELS))]
    with mp.get_context('fork').Pool(min(6, len(jobs))) as pool:
        got = dict(pool.imap_unordered(shoot, jobs))
    if picks:
        for i in picks:
            got[i].save(OUT + '/panel_%02d.png' % (i + 1))
            print(OUT + '/panel_%02d.png' % (i + 1))
        return
    h, foot, head, cols = w * 9 // 16, 62, 44, 3
    f, g = ImageFont.truetype(FONT, 17), ImageFont.truetype(FONT, 26)
    acts = []
    for i, p in enumerate(PANELS):
        if 'act' in p:
            acts.append((p['act'], []))
        acts[-1][1].append(i)
    for old in [q for q in os.listdir(OUT) if q.startswith('death_')]:
        os.remove(os.path.join(OUT, old))
    for a, (name, ps) in enumerate(acts):
        rows = (len(ps) + cols - 1) // cols
        page = Image.new('RGB', (cols * (w + 10) + 10, head + rows * (h + foot + 10) + 6), (22, 20, 19))
        d = ImageDraw.Draw(page)
        d.text((14, 9), '%d. %s' % (a + 1, name), (255, 176, 60), g)
        for j, i in enumerate(ps):
            x, y = 10 + j % cols * (w + 10), head + j // cols * (h + foot + 10)
            page.paste(got[i], (x, y))
            for r, row in enumerate(wrap(d, '%d. %s' % (i + 1, PANELS[i]['note']), f, w - 8)[:3]):
                d.text((x + 4, y + h + 4 + r * 19), row, (236, 226, 206), f)
        page.save('%s/death_%d.jpg' % (OUT, a + 1), quality=90)
        print('%s/death_%d.jpg' % (OUT, a + 1))


STOCK = None
if __name__ == '__main__':
    main()
