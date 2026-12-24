"""Scene 5's memories (boss/TaleScene, client/TaleFx): what stands in the smoke while he tells it, as big as it was. Everybody is made of smoke: five tones of a dark
violet, the edges the light catches a tone up, and only fire, gold and jade have a colour of their own. Fronts face +z, feet at 0. One texel is a sixteenth of a block
before the scene sizes them. Built by tools/gen_tale_props.py."""
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'finale_props'))
import pix  # noqa: E402
from pix import Pix, box, cut, moved, rod, turned  # noqa: E402


def ramp(name, cols):
    if name not in pix.RAMPS:
        pix.RAMPS[name] = cols
        pix.PAL[name] = np.array([pix.hexc(h) for h in cols])
        pix.KEYS.append(name)


ramp('shade', ['#0c0712', '#150d1c', '#1f1428', '#2c1e37', '#3e2c4b', '#574263'])
ramp('ember', ['#7a1a08', '#d2480c', '#ff8a1e', '#ffc650', '#fff0b0'])
ramp('gilt', ['#5a3210', '#a86a18', '#e8a830', '#ffd868', '#fff4c0'])
ramp('jade', ['#07302a', '#0e5a48', '#1c9a70', '#5fdca0', '#d0ffdc'])


# ---------------------------------------------------------------- what a face of smoke looks like

def lit(p, side=0):
    """Light from the top left, a tone; the foot of it lost in the smoke."""
    for y in range(p.h):
        for x in range(p.w):
            if p.on[y, x]:
                p.t[y, x] += (1 if y == 0 else 0) + (0.6 if x == 0 and p.w > 2 else 0) - (0.8 if y > p.h * 0.72 else 0) + side
    return p


def plate(w, h, base=2, seed=0):
    """Beaten plate: lames across, a rivet at each end, a dent here and there."""
    p = Pix(w, h, 'shade', base)
    for y in range(h):
        k = (y + seed) % 5
        for x in range(w):
            p.t[y, x] += 1 if k == 0 else -1 if k == 4 else 0
            if k == 2 and (x == 1 or x == w - 2) and w > 4:
                p.t[y, x] += 1
            if (x * 5 + y * 3 + seed) % 23 == 0:
                p.t[y, x] -= 1
    return lit(p)


def cloth(w, h, base=2, seed=0):
    """Folds down it, deeper toward the hem."""
    p = Pix(w, h, 'shade', base)
    for x in range(w):
        k = (x + seed) % 4
        for y in range(h):
            p.t[y, x] += (0.8 if k == 0 else -0.8 if k == 2 else 0) * min(1, 0.4 + y / max(1, h))
    return lit(p)


def stone(w, h, base=2, seed=0, bw=8, bh=5):
    """Courses of dressed stone, each block its own tone."""
    p = Pix(w, h, 'shade', base)
    for y in range(h):
        r = (y + seed) // bh
        for x in range(w):
            q = (x + (r % 2) * bw // 2 + seed * 3) // bw
            p.t[y, x] += (0.7, 0, -0.5, 0.3)[(q * 7 + r * 5 + seed) % 4]
            if (y + seed) % bh == bh - 1 or (x + (r % 2) * bw // 2 + seed * 3) % bw == bw - 1:
                p.t[y, x] -= 1.2
    return lit(p)


def planks(w, h, seed=0):
    p = Pix(w, h, 'shade', 2)
    for x in range(w):
        for y in range(h):
            p.t[y, x] += -1.3 if x % 6 == 5 else (0.5, 0, -0.3)[(x // 6 + y // 9 + seed) % 3]
            if y % 26 in (5, 6):
                p.t[y, x] = 4 if (x % 6 == 2 and y % 26 == 5) else 3.3                       # the iron bands and their studs
    return lit(p)


def hide(w, h, base=2, seed=0):
    p = Pix(w, h, 'shade', base)
    for x in range(w):
        for y in range(h):
            p.t[y, x] += 0.8 if (x + 2 * y + seed) % 9 == 0 else -0.7 if (3 * x + y + seed) % 11 == 0 else 0
    return lit(p)


def block(f, t, tex=plate, base=2, seed=0, tr=(), **more):
    """A box with the same stuff on every side, the sides a little darker."""
    w, h, d = (int(round(b - a)) for a, b in zip(f, t))
    q = {'front': tex(w, h, base, seed) if tex is not planks else planks(w, h, seed), 'back': tex(w, h, base, seed + 1) if tex is not planks else planks(w, h, seed + 1),
         'left': tex(d, h, base, seed + 2) if tex is not planks else planks(d, h, seed + 2), 'right': tex(d, h, base - 1, seed + 3) if tex is not planks else planks(d, h, seed + 3),
         'top': Pix(w, d, 'shade', base + 1), 'bottom': Pix(w, d, 'shade', max(0, base - 2))}
    q.update(more)
    return box(f, t, q, tr=tr)


def horn(points, w0, w1, ramp_='shade', tone=3, tr=()):
    out = []
    n = len(points) - 1
    for i in range(n):
        w = max(1, int(round(w0 + (w1 - w0) * i / max(1, n - 1))))
        def tx(a, L, i=i):
            p = Pix(a, L, ramp_, tone - (n - 1 - i) * 0.5)
            p.t[:, 0] += 1
            p.t[::3] -= 0.6
            return p
        out.append(rod(points[i], points[i + 1], w, tx, tr=tr))
    return out


# ---------------------------------------------------------------- Ignis

def ignis_body():
    out = []
    # a skirt of plates over nothing: he stands on fire
    fire = Pix(12, 16)
    for x in range(12):
        top = 5 + int(3 * math.sin(x * 1.9)) + (x % 3)
        for y in range(16):
            if y < 16 - max(0, abs(x - 5.5) - 3) * 2 and y < 9 + top:
                fire.put(x, y, 'ember', max(0, 3.4 - y * 0.24 - abs(x - 5.5) * 0.3))
    out += cut(fire, -6, 16, -0.5, 0.5, glow=True)
    out += cut(fire, -6, 16, -0.5, 0.5, glow=True, tr=[((0, 0, 0), (0, 90, 0))])
    for s in (-1, 1):
        out.append(block((s * 5 - 4, 12, -5), (s * 5 + 4, 24, 5), plate, 2, 3 + s, tr=[((s * 5, 24, 0), (0, 0, 9 * s))]))
    out.append(block((-6, 14, 3), (6, 25, 6), plate, 3, 1, tr=[((0, 25, 4), (-9, 0, 0))]))
    out.append(block((-8, 23, -4), (8, 28, 4), plate, 2, 4))
    # the ribs, and the furnace in them
    chest = plate(20, 16, 2, 2)
    heart = Pix.art(['...o..o...', '..oyo.yo..', '.oywyoywo.', '..oywwyo..', '...oywo...', '....oy....', '.....o....'], {'o': ('ember', 1), 'y': ('ember', 2), 'w': ('ember', 4)})
    for x in range(20):
        for y in range(16):
            if abs(x - 9.5) + abs(y - 7) < 6.5:
                chest.t[y, x] -= 1
    out.append(block((-10, 28, -6), (10, 44, 6), plate, 2, 2, front=chest))
    out += cut(heart, -5, 40, 6, 6.6, glow=True)
    for s in (-1, 1):
        out.append(block((s * 6 - 4, 34, 5), (s * 6 + 4, 44, 8), plate, 3, 6, tr=[((s * 6, 44, 6), (0, -14 * s, 0))]))
        out.append(block((s * 15 - 6, 38, -7), (s * 15 + 6, 48, 7), plate, 3, 5 + s, tr=[((s * 12, 40, 0), (0, 0, 14 * s))]))
        out += horn([(s * 17, 46, 0), (s * 22, 51, 0), (s * 24, 58, -1)], 4, 2, tone=3)
        out += horn([(s * 19, 41, 0), (s * 26, 42, 0)], 3, 2, tone=3)
    # the shield arm, down
    out.append(block((14, 24, -4), (21, 39, 4), plate, 2, 7, tr=[((17, 39, 0), (-8, 0, 6))]))
    out.append(block((15, 12, -5), (24, 26, 5), plate, 3, 8, tr=[((18, 26, 0), (-24, 0, 4))]))
    # his face: two coals in a slot
    face = plate(12, 13, 2, 1)
    for x in range(12):
        for y in range(5, 8):
            face.put(x, y, 'shade', 0)
    out.append(block((-6, 44, -6), (6, 57, 6), plate, 2, 1, front=face, tr=[((0, 44, 0), (6, 0, 0))]))
    eye = Pix.art(['ow..', '.oww', '..oo'], {'o': ('ember', 2), 'w': ('ember', 4)})
    out += cut(eye, -5, 52, 5.6, 6.6, glow=True)
    out += cut(eye.flip(), 1, 52, 5.6, 6.6, glow=True)
    out.append(block((-1, 47, 6), (1, 58, 8), plate, 4, 1, tr=[((0, 44, 0), (6, 0, 0))]))
    for s in (-1, 1):
        out += horn([(s * 5, 55, 0), (s * 11, 58, 1), (s * 14, 65, 2), (s * 12, 73, 5)], 5, 2, tone=4)
    return out


def ignis_arm():
    """His right arm from the shoulder (the origin), straight down. The scene swings it."""
    return [block((-4, -15, -4), (4, 2, 4), plate, 2, 3), block((-5, -29, -5), (5, -14, 5), plate, 3, 9), block((-4, -34, -4), (4, -28, 4), plate, 3, 2)]


def ignis_blade():
    """Out of the fist (the origin), forward: 58 long, a hand and a half wide, fire along both its edges and down its middle."""
    out = []
    L, W = 58, 9
    p = Pix(W, L)
    hot = Pix(W, L)
    for y in range(L):
        half = min(4.4, 0.6 + y * 0.42)
        for x in range(W):
            e = abs(x - 4)
            if e <= half:
                p.put(x, y, 'shade', 3 - (y + x) % 3 * 0.5 + (1 if x < 4 else 0))
                if e > half - 1.1:
                    hot.put(x, y, 'ember', 4 if (y * 3 + x) % 7 else 3)
                elif x == 4 and y > 9 and y % 9 < 6:
                    hot.put(x, y, 'ember', 2 + (y % 9 < 3))
    at = [((0, 0, 0), (90, 0, 0))]
    out += cut(p, -4.5, 62, -0.6, 0.6, tr=at)
    out += cut(hot, -4.5, 62, -1.0, 1.0, glow=True, tr=at)
    out.append(block((-9, 2, -1.5), (9, 5, 1.5), plate, 4, 2, tr=at))
    out.append(block((-1.5, -11, -1.5), (1.5, 2, 1.5), cloth, 2, 2, tr=at))
    return out


# ---------------------------------------------------------------- the warrior, the throne

def warrior():
    """Seen from behind: a head, a cloak, a sword let down to the ground. Nobody yet."""
    out = [block((-4, 24, -4), (4, 32, 4), hide, 2, 3), block((-4, 12, -2), (4, 24, 2), cloth, 2, 1)]
    for s in (-1, 1):
        out.append(block((s * 2 - 2, 0, -2 + (1 if s > 0 else -1)), (s * 2 + 2, 12, 2 + (1 if s > 0 else -1)), cloth, 1, 2 + s))
        out.append(block((s * 6 - 2, 12, -2), (s * 6 + 2, 24, 2), cloth, 2, 4 + s, tr=[((s * 5, 23, 0), (-10 if s < 0 else 4, 0, 7 * s))]))
    cape = Pix(12, 20)
    for y in range(20):
        for x in range(12):
            if y < 17 + (x * 5 % 4) and (y > 1 or 1 <= x < 11):
                cape.put(x, y, 'shade', 3 + (0.8 if x % 4 == 0 else -0.8 if x % 4 == 2 else 0) - y * 0.05)
    out += cut(cape, -6, 24, 2, 3, tr=[((0, 24, 2), (-9, 0, 0))])
    blade = Pix(3, 20)
    for y in range(20):
        for x in range(3):
            if y < 18 or x == 1:
                blade.put(x, y, 'gilt', 4 if x == 1 else 3 if x == 0 else 2)
    tilt = [((-8, 13, 0), (-14, 0, -16))]
    out += cut(blade, -9.5, 11, -0.5, 0.5, tr=tilt, glow=True)
    out.append(block((-11, 11, -1), (-5, 12, 1), plate, 4, 1, tr=tilt))
    out.append(block((-8.5, 12, -0.5), (-7.5, 16, 0.5), cloth, 2, 1, tr=tilt))
    return out


def throne():
    """His own chair at the head of its steps, empty."""
    out = []
    for i in range(5):
        out.append(block((-36 + i * 4, i * 5, -18 + i * 3), (36 - i * 4, i * 5 + 5, 18 - i * 5), stone, 2 + (i % 2) * 0.5, i))
    y = 25
    out.append(block((-9, y, -9), (9, y + 8, 3), stone, 3, 3))
    out.append(block((-9, y + 8, -11), (9, y + 34, -7), stone, 3, 1))
    for s in (-1, 1):
        out.append(block((s * 10 - 2, y, -9), (s * 10 + 2, y + 15, 4), stone, 3, 5 + s))
    # the sun on its back
    sun = Pix.art(['....o....', '.o..y..o.', '..oywyo..', '..ywwwy..', 'oywwwwwyo', '..ywwwy..', '..oywyo..', '.o..y..o.', '....o....'], {'o': ('gilt', 1), 'y': ('gilt', 2), 'w': ('gilt', 4)})
    out += cut(sun, -4.5, y + 31, -7, -6.2, glow=True)
    for x in (-8, -3, 2, 7):
        out.append(block((x - 1, y + 34, -10), (x + 1, y + 38 + (3 if abs(x) < 4 else 0), -8), stone, 4, 2))
    return out


# ---------------------------------------------------------------- Moctezuma, and who came

def moctezuma():
    out = [block((-4, 24, -4), (4, 32, 4), hide, 3, 3), block((-5, 11, -3), (5, 24, 3), cloth, 3, 1), block((-6, 1, -4), (6, 13, 4), cloth, 2, 2)]
    for s in (-1, 1):
        # both hands out to them, open
        out.append(block((s * 7 - 2, 11, -2), (s * 7 + 2, 23, 2), cloth, 3, 4 + s, tr=[((s * 6, 23, 0), (-58, 0, 26 * s))]))
        out.append(block((s * 2 - 2, 0, -1), (s * 2 + 2, 2, 4), hide, 2, 1))
        out.append(block((s * 4 - 1, 20, 3), (s * 4 + 1, 24, 4), plate, 4, 1))
    # the feathers: a fan of them, each long and thin, jade at the ends
    W, H = 49, 30
    fan = Pix(W, H)
    m = 24
    for k in range(13):
        a = math.radians(-84 + k * 14)
        L = 25 - abs(k - 6) * 0.7
        for r in np.arange(6, L, 0.5):
            for off in (-1, 0, 1):
                if off and (r < 9 or r > L - 2.5):
                    continue
                x, y = m + math.sin(a) * r + math.cos(a) * off * 0.9, H - 2 - math.cos(a) * r + math.sin(a) * off * 0.9
                xi, yi = int(round(x)), int(round(y))
                if r > L - 8:
                    fan.put(xi, yi, 'jade', 3 if off == 0 else 2 - (r > L - 3))
                elif r > L - 10:
                    fan.put(xi, yi, 'gilt', 2)
                else:
                    fan.put(xi, yi, 'shade', 4 if off == 0 else 2 + (k % 2))
    out += cut(fan, -m - 0.5, 27 + H - 2, -4, -3, edge=(0, -1, 0, -1))
    band = Pix.art(['gwgwgwgwgw', 'yjyjyjyjyj'], {'g': ('gilt', 2), 'w': ('gilt', 4), 'y': ('gilt', 1), 'j': ('jade', 3)})
    out += cut(band, -5, 32, 4, 5, glow=True)
    disc = Pix.art(['.yy.', 'yjjy', 'yjjy', '.yy.'], {'y': ('gilt', 3), 'j': ('jade', 3)})
    out += cut(disc, -2, 23, 3, 4, glow=True)
    return out


def mounted(banner):
    """A man on a horse with a pike, all iron. It walks where the scene walks it."""
    out = []
    H = lambda f, t, b=2, s=0, tr=(): out.append(block(f, t, hide, b, s, tr=tr))        # noqa: E731
    H((-5, 14, -12), (5, 25, 11), 2, 1)
    H((-3, 21, 7), (3, 36, 13), 2, 2, [((0, 22, 9), (24, 0, 0))])
    H((-3, 33, 12), (3, 40, 24), 3, 3, [((0, 36, 13), (18, 0, 0))])
    for s in (-1, 1):
        H((s * 2 - 1, 39, 13), (s * 2 + 1, 43, 15), 3, 1)
        for z, a in ((-10, 7 * s), (8, -9 * s)):
            H((s * 3 - 2, 6, z - 2), (s * 3 + 2, 16, z + 2), 2, z, [((s * 3, 15, z), (a, 0, 0))])
            H((s * 3 - 1, 0, z - 1), (s * 3 + 2, 7, z + 2), 1, z + 1, [((s * 3, 15, z), (a, 0, 0))])
    mane = Pix(4, 16)
    for y in range(16):
        for x in range(4):
            if x < 2 + (y * 3 % 5) % 3:
                mane.put(3 - x, y, 'shade', 4 - (y % 3) * 0.7)
    out.append(block((-1, 24, 4), (1, 39, 8), cloth, 3, 2, tr=[((0, 24, 8), (24, 0, 0))]))
    out.append(block((-1, 10, -16), (1, 25, -13), cloth, 3, 2, tr=[((0, 24, -13), (-16, 0, 0))]))
    # the man
    out.append(block((-5, 25, -5), (5, 37, 2), plate, 3, 2))
    for s in (-1, 1):
        out.append(block((s * 6 - 2, 15, -3), (s * 6 + 2, 27, 2), plate, 2, 3, tr=[((s * 5, 27, 0), (-20, 0, 6 * s))]))
        out.append(block((s * 7 - 2, 26, -3), (s * 7 + 2, 37, 1), plate, 3, 4, tr=[((s * 7, 36, -1), (-38, 0, 4 * s))]))
    out.append(block((-4, 37, -5), (4, 45, 3), hide, 1, 3))
    slit = Pix.art(['ww..ww'], {'w': ('ember', 3)})
    out += cut(slit, -3, 42, 3, 3.6, glow=True)
    # his morion: a brim that turns up before and behind, and the comb
    out.append(block((-6, 44, -6), (6, 45, 4), plate, 4, 1))
    out.append(block((-4, 45, -5), (4, 48, 3), plate, 4, 1))
    comb = Pix.art(['....sss....', '..sssssss..', '.sssssssss.', 'sssssssssss'], {'s': ('shade', 4)})
    out += turned(cut(comb, -5.5, 52, -0.5, 0.5), ((0, 0, -1), (0, 90, 0)))
    # the pike
    top = 82 if banner else 74
    out.append(rod((-9, 12, 5), (-9, top, 3), 1, lambda a, L: plate(a, L, 3, 1)))
    tip = Pix.art(['..w..', '..w..', '.www.', '.www.', 'wwwww', '..w..'], {'w': ('gilt', 3)})
    out += cut(tip, -11.5, top + 6, 2.5, 3.5, glow=True)
    if banner:
        flag = Pix(22, 16)
        for x in range(22):
            for y in range(16):
                if x < 22 - abs((y % 8) - 4) * 1.4 or x < 14:
                    flag.put(x, y, 'shade', 3 + 0.9 * math.sin(x * 0.7 + y * 0.12))
        for x in range(4, 13):
            for y in range(3, 13):
                if x == 8 or y == 7:
                    flag.put(x, y, 'ember', 2)                                        # a cross on it
        out += turned(cut(flag, 0, top - 1, -0.5, 0.5), ((0, 0, 0), (0, 90, 0)), ) if False else moved(turned(cut(flag, 0, top - 1, -0.5, 0.5), ((0, 0, 0), (0, 76, 0))), (-9, 0, 3))
    return out


# ---------------------------------------------------------------- the city

def tower():
    out = [block((-16, 0, -12), (16, 92, 12), stone, 2, 1), block((-18, 88, -14), (18, 96, 14), stone, 3, 2), block((-18, 0, -14), (18, 8, 14), stone, 3, 3)]
    for x in (-15, -5, 5, 15):
        out.append(block((x - 3, 96, 8), (x + 3, 104, 14), stone, 3, x + 20))
    # a face on it, of the old kind: a brow, two eyes, teeth
    f = Pix(20, 18)
    art = ['..kkkkkkkkkkkkkkkk..', '.kttttttttttttttttk.', 'kttkkkkttttttkkkkttk', 'kttkggkttttttkggkttk', 'kttkkkkttkkttkkkkttk', 'ktttttttkttkttttttt.', 'kttttttttttttttttttk', '.ktkkkkkkkkkkkkkktk.', '.ktkwkwkwkwkwkwkktk.',
           '.ktkkkkkkkkkkkkkktk.', '..kttttttttttttttk..', '...kkkkkkkkkkkkkk...']
    f = Pix.art(art, {'k': ('shade', 0), 't': ('shade', 4), 'w': ('shade', 5), 'g': ('ember', 2)})
    out += cut(f, -10, 74, 12, 14)
    for y in (20, 34):
        g = Pix(26, 4, 'shade', 1)
        for x in range(26):
            g.t[(x // 2) % 4 if (x // 8) % 2 else 3 - (x // 2) % 4, x] = 4
        out += cut(g, -13, y + 4, 12, 12.6)
    return out


def leaf():
    """One leaf of the gate, hinged on its left edge (the origin), 32 across."""
    out = [block((0, 0, -2), (32, 80, 2), planks, 2, 1)]
    ring = Pix.art(['.yyy.', 'y...y', 'y...y', 'y...y', '.yyy.'], {'y': ('gilt', 2)})
    out += cut(ring, 24, 40, 2, 3)
    return out


CITY = []                                    # where its windows are: x, y, z in texels (boss/TaleScene.WINDOWS is this list, printed by the build)


def city():
    out = []

    def temple(x, z, tiers, w, h, seed):
        y = 0
        for i in range(tiers):
            k = w - i * (w - 14) / max(1, tiers - 1)
            k = int(round(k / 2) * 2)
            out.append(block((x - k / 2, y, z - k * 0.3), (x + k / 2, y + h, z + k * 0.3), stone, 2 + (0.5 if i % 2 else 0), seed + i))
            y += h
        n = tiers * h
        steps = Pix(8, n, 'shade', 3)
        steps.t[::2] += 1
        out.extend(cut(steps, x - 4, n, z + w * 0.3 - 1, z + w * 0.3 + 1, tr=[((x, 0, z + w * 0.3), (-math.degrees(math.atan2((w - 14) * 0.3, n)), 0, 0))]))
        out.append(block((x - 6, y, z - 4), (x + 6, y + 9, z + 4), stone, 3, seed))
        out.append(block((x - 7, y + 9, z - 5), (x + 7, y + 12, z + 5), stone, 4, seed + 1))
        out.append(block((x - 4, y + 12, z - 3), (x + 4, y + 17, z + 3), stone, 3, seed + 2))
        CITY.append((x, y + 4, z + 4.5))
        for i in range(0, tiers - 1):
            k = w - i * (w - 14) / max(1, tiers - 1)
            for s in (-1, 1):
                CITY.append((x + s * k * 0.33, i * h + h * 0.55, z + k * 0.3 + 0.5))

    temple(0, -10, 6, 96, 11, 1)
    temple(-72, -4, 4, 58, 9, 3)
    temple(70, -2, 4, 52, 10, 5)
    r = np.random.default_rng(5)
    for i, x in enumerate((-106, -44, -30, 33, 44, 104, -88, 90)):
        w, h, z = int(r.integers(6, 10)) * 2, int(r.integers(9, 19)), int(r.integers(14, 24))
        out.append(block((x - w / 2, 0, z - 7), (x + w / 2, h, z + 7), stone, 2, i, tr=()))
        out.append(block((x - w / 2 - 1, h, z - 8), (x + w / 2 + 1, h + 2, z + 8), stone, 4, i))
        CITY.append((x - w * 0.22, h * 0.5, z + 7.5))
        CITY.append((x + w * 0.22, h * 0.5, z + 7.5))
    return out


# ---------------------------------------------------------------- the stone the oldest potatoes carved

def stela():
    face = stone(44, 70, 2, 2, 22, 35)
    for y in range(3, 67):
        for x in range(3, 41):
            if x in (3, 40) or y in (3, 66) or y in (25, 46):
                face.put(x, y, 'shade', 0)
                if x + 1 < 40 and y + 1 < 66:
                    face.t[y + 1, x + 1] += 0.5
    out = [block((-22, 0, -4), (22, 70, 4), stone, 2, 2, front=face)]
    out.append(block((-18, 70, -4), (18, 74, 4), stone, 3, 3))
    out.append(block((-12, 74, -4), (12, 77, 4), stone, 3, 1))
    out.append(block((-27, 0, -8), (27, 5, 8), stone, 3, 4))
    return out


def glyph(rows, top):
    p = Pix.art(rows, {'o': ('gilt', 1), 'y': ('gilt', 2), 'w': ('gilt', 4)})
    return cut(p, -p.w / 2, top, 3.6, 4.5, glow=True)


POTATO = ['.........o...o..........', '........o...o...........', '......yyyyyyyyyyy.......', '.....yyyyyyyyyyyyy......', '.....yyoooyyyoooyy......', '.....yyowoyyyowoyy......', '.....yyyyyyoyyyyyy......', '.....yyyyyoooyyyyy......',
          '.....yyyyyyyyyyyyy......', '.....yyoooooooooyy......', '.....yyowowowowoyy......', '.....yyoooooooooyy......', '.....yyyyyyyyyyyyy......', '......yy.......yy.......', '......oo.......oo.......']
MAN = ['............w...........', '............w...........', '......yyy...w...........', '......yyy...w...........', '......yyy..www..........', '.......y..yy............', '.....yyyyyy.............', '....y.yyy...............', '....y.yyy........ooo....', '....y.yyy......ooo......',
       '......y.y....ooo........', '......y.y..ooo..........', '.....yy.yy.o............']
SEAT = ['........o..w..o.........', '.......yyyyyyyyy........', '.......yyyyyyyyy........', '.......yyywwwyyy........', '.......yyywwwyyy........', '.......yyyyyyyyy........', '.......yyyyyyyyy........', '......yyyyyyyyyyy.......', '......yyyyyyyyyyy.......', '......yy.......yy.......',
        '....ooooooooooooooo.....', '...ooooooooooooooooo....', '..ooooooooooooooooooo...']


def coupon():
    """The one you came with (item/taco_coupon.png, blown up to his hand): a taco on it, a stub, a corner he has thumbed."""
    from PIL import Image
    im = np.asarray(Image.open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'src/main/resources/assets/papon/textures/item/taco_coupon.png')).convert('RGBA'), float) / 255
    ys, xs = np.nonzero(im[..., 3] > 0.5)
    im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    im[..., 3] = (im[..., 3] > 0.5) * 1.0
    h, w = im.shape[:2]
    return [pix.part((-w / 2, -h / 2, 0.25), (w / 2, h / 2, 0.25), {'front': im}), pix.part((-w / 2, -h / 2, -0.25), (w / 2, h / 2, -0.25), {'back': im[:, ::-1] * [0.82, 0.82, 0.82, 1]})]


ramp('crust', ['#2c1408', '#55290f', '#7e4418', '#a96224', '#d18d3a', '#f0bd62'])
ramp('flesh', ['#8a5a22', '#c48f3c', '#eac66e', '#fbe8ac', '#fff8dc'])


def crust(seed):
    """Scene 6: a plate of what he was baked in, four texels by four (the front of him is covered in them): scorched skin outside, lit from the top left, blistered here
    and there; what is under it steaming and pale; broken where it broke."""
    r = np.random.default_rng(seed)
    out, back = Pix(4, 4, 'crust', 3), Pix(4, 4, 'flesh', 3)
    for y in range(4):
        for x in range(4):
            out.t[y, x] += (1 if y == 0 else 0) + (0.6 if x == 0 else 0) - (1 if y == 3 else 0) - (0.6 if x == 3 else 0)
            back.t[y, x] -= 1 if x in (0, 3) or y in (0, 3) else 0
    for x, y in r.integers(0, 4, (2, 2)):
        out.t[y, x] -= 2                         # a blister, and the light on its lip
        if y > 0:
            out.t[y - 1, x] += 1
    for x, y in [((0, 0), (3, 3)), ((3, 0),), ((0, 3), (1, 3)), ((3, 3), (0, 0))][seed % 4]:
        out.on[y, x] = False
        back.on[y, 3 - x] = False
    return cut(out, -2, 2, -0.5, 0.5, back=back)


PROPS = {'tale_ignis': ignis_body, 'tale_arm': ignis_arm, 'tale_blade': ignis_blade, 'tale_warrior': warrior, 'tale_throne': throne, 'tale_moctezuma': moctezuma, 'tale_captain': lambda: mounted(True), 'tale_rider': lambda: mounted(False),
         'tale_tower': tower, 'tale_leaf': leaf, 'tale_city': city, 'tale_stela': stela, 'tale_potato': lambda: glyph(POTATO, 67 - 3), 'tale_man': lambda: glyph(MAN, 42), 'tale_seat': lambda: glyph(SEAT, 21),
         'tale_coupon': coupon, 'tale_crust_a': lambda: crust(0), 'tale_crust_b': lambda: crust(1), 'tale_crust_c': lambda: crust(2), 'tale_crust_d': lambda: crust(3)}
