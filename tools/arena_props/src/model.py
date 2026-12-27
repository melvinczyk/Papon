"""What phase two throws at you in his coliseum (2026-12-26): the bull of La Corrida (a potato of a bull, fries for horns), the cape, the tejolote of El Molcajete, the pillars and the shaker of La
Lluvia de Sal, the banderillas, and the grater of El Rallador with what comes off it. After the real things: a toro de lidia, all shoulder, small behind, the divisa pinned in its hump; the pestle of a
volcanic stone molcajete, wide at the foot and worn smooth where it grinds; a diner's glass shaker; the paper-frilled darts of a bullfight; a steel box grater. Fronts face +z; a texel is a sixteenth
of a block before the game sizes them. Built by tools/gen_arena_props.py; look: python3.11 tools/finale_props/look.py out.png '@arena_props.toro'."""
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', '..', 'finale_props'))
sys.path.insert(0, os.path.join(HERE, '..', '..'))
import pix  # noqa: E402
from pix import Pix, box, cut, rod, tube  # noqa: E402


def ramp(name, cols):
    if name not in pix.RAMPS:
        pix.RAMPS[name] = cols
        pix.PAL[name] = np.array([pix.hexc(h) for h in cols])
        pix.KEYS.append(name)


# a russet's skin: plum in the folds, clay, straw where the sun is on it
ramp('russet', ['#2a1620', '#452428', '#66382c', '#875034', '#a86c40', '#c58c54', '#deae72', '#f2d29c'])
ramp('fry', ['#7a3f16', '#a8621c', '#cf8a26', '#ecb038', '#fbd05c', '#ffe893', '#fff7cf'])
ramp('basalt', ['#16141f', '#262431', '#393744', '#504e59', '#6a6870', '#87858a', '#a8a6a6'])
ramp('salt', ['#6f7390', '#969bb4', '#bcc2d2', '#dbe0e8', '#f0f3f5', '#ffffff'])
ramp('inox2', ['#262a3a', '#3f4557', '#626a7b', '#8b94a2', '#b4bcc4', '#dadfe1', '#f7f9f6'])
ramp('grana', ['#3a0818', '#64101f', '#921a26', '#bf2a2c', '#de4a38', '#f47a55'])
ramp('queso', ['#a85a14', '#d5841c', '#f3ac2c', '#ffcb4e', '#ffe48a'])
ramp('pure', ['#a8763a', '#cf9f58', '#e6c07c', '#f2d79c', '#f9e8bd', '#fdf3d6', '#fffbee'])
ramp('verde2', ['#12352c', '#1c5a3c', '#2c8048', '#54a85a'])


def skin(w, h, base=3.6, seed=0, top=0.8, foot=-1.0):
    """Potato: mottled, darker underneath, an eye here and there (a dimple with a lit lip)."""
    rs = np.random.RandomState(seed * 7 + w * 3 + h)
    p = Pix(w, h, 'russet', base)
    ph = rs.rand(6) * 6.28
    for y in range(h):
        for x in range(w):
            v = base + 0.55 * math.sin(x * 0.7 + ph[0]) * math.sin(y * 0.6 + ph[1]) + 0.45 * math.sin(x * 0.31 + y * 0.5 + ph[2])
            v += top * max(0, 1 - y / 3) + foot * max(0, (y - h * 0.6) / (h * 0.4))
            if rs.rand() < 0.06: v -= 0.9
            p.put(x, y, 'russet', v)
    for _ in range(max(0, w * h // 90)):
        x, y = rs.randint(1, max(2, w - 2)), rs.randint(1, max(2, h - 2))
        p.put(x, y, 'russet', 1).put(min(w - 1, x + 1), y, 'russet', 1.6)
        if y + 1 < h: p.put(x, y + 1, 'russet', 5)
    return p


def hide(f, t, seed, base=3.6, tr=(), **faces):
    w, h, d = (int(round(t[i] - f[i])) for i in range(3))
    tex = {'front': skin(w, h, base, seed), 'back': skin(w, h, base - .3, seed + 1), 'left': skin(d, h, base, seed + 2), 'right': skin(d, h, base, seed + 3),
           'top': skin(w, d, base + 1, seed + 4, 0, 0), 'bottom': skin(w, d, 1.6, seed + 5, 0, 0)}
    tex.update(faces)
    return box(f, t, tex, tr=tr)


def toro_body():
    """All shoulder: the barrel, the great hump of neck, the narrow quarters; the divisa in the hump; the tail."""
    out = [hide((-6, 9, -13), (6, 20, -2), 1, 3.4), hide((-7.5, 8, -4), (7.5, 23, 9), 2, 3.7), hide((-6, 17, -1), (6, 26, 10), 3, 4.0), hide((-5, 11, 8), (5, 21, 12), 4, 3.4)]
    # the ribbons of his house, pinned in it
    rose = Pix.art(['.rrr.', 'rwwwr', 'rwgwr', 'rwwwr', '.rrr.'], {'r': ('grana', 3), 'w': ('salt', 4), 'g': ('verde2', 2)})
    out += [box((-2.5, 26, 1), (2.5, 26.6, 6), {'top': rose, 'side': Pix(5, 1, 'grana', 2)})]
    for i, (c, x) in enumerate((('verde2', -1.8), ('salt', 0), ('grana', 1.8))):
        out.append(box((x - .8, 17, -1.6 - .2 * i), (x + .8, 26.3, -1.3 - .2 * i), {'side': Pix(2, 9, c, 3 if c != 'verde2' else 2)}))
    tail = lambda w, h: Pix(w, h, 'russet', 3)
    out.append(rod((0, 19, -13), (0, 21, -16), 1.6, tail))
    out.append(rod((0, 21, -16), (0, 11, -18), 1.2, tail))
    out.append(box((-1.5, 8, -19.5), (1.5, 11.5, -16.5), {'all': Pix(3, 3, 'verde2', 2).add(0, 0, 1, 3, 1), 'side': Pix(3, 4, 'verde2', 2).add(0, 0, 1, 3, 1)}))
    return out


def toro_head():
    """Hung off (0, 18, 11): the broad forehead with its curl, eyes set at the sides of the front, a wet muzzle, the ring; a fry for each horn, out and up."""
    f = skin(11, 11, 3.8, 11)
    f.rect(1, 3, 9, 1, 'russet', 1)                                              # one brow, all the way across
    for x, inner in ((1, 3), (7, 7)):
        f.rect(x, 4, 3, 2, 'salt', 4)
        f.put(inner, 4, 'grana', 1).put(inner, 5, 'grana', 0)
        f.add(x, 4, -1, 3, 1)
    out = [hide((-5.5, -7, 0), (5.5, 4, 7), 10, 3.8, front=f), hide((-4, -9, 5), (4, -2, 11), 14, 4.4)]
    m = Pix(8, 5, 'russet', 1.6).add(0, 0, 1, 8, 1)
    m.rect(1, 1, 2, 2, 'russet', 0).rect(5, 1, 2, 2, 'russet', 0)
    out.append(box((-4, -7.5, 11), (4, -2.5, 11.4), {'front': m, 'side': Pix(1, 5, 'russet', 1)}))
    ring = Pix.art(['b..b', 'b..b', '.bb.'], {'b': ('brass', 4)})
    out += cut(ring, -2, -5.6, 11.4, 12.2)
    out.append(box((-3.5, 3.5, 2), (3.5, 6, 6.5), {'all': Pix(7, 3, 'verde2', 1).add(0, 0, 1, 7, 1), 'top': Pix(7, 5, 'verde2', 2)}))
    fry = lambda w, h: fried(w, h)
    for s in (-1, 1):
        out += [rod((s * 5, 2, 3), (s * 11, 3.4, 4.5), 2.6, fry), rod((s * 10.6, 3.0, 4.4), (s * 13, 9.5, 8), 2.0, fry), rod((s * 12.9, 9, 7.8), (s * 12.2, 13, 10.5), 1.2, fry)]
        out.append(box((s * 7 - 1.8, -1.5, 1.5), (s * 7 + 1.8, .5, 3), {'all': Pix(4, 2, 'russet', 2.5)}))
    return out


def fried(w, h):
    p = Pix(w, h, 'fry', 3.4)
    for y in range(h):
        for x in range(w): p.put(x, y, 'fry', 3.4 + (0.9 if x == 0 else -0.8 if x == w - 1 else 0) + (0.7 if (x * 5 + y * 3) % 11 == 0 else 0) - (1.6 if y < 1 or y > h - 2 else 0))
    return p


def toro_leg():
    """From the hip (0, 0, 0) down eleven: thick above, the knee, the hoof burnt black."""
    hoof = Pix(4, 3, 'basalt', 1).add(0, 0, 1, 4, 1)
    return [hide((-2.5, -6, -2.5), (2.5, 2, 2.5), 21, 3.0), hide((-1.8, -10, -1.8), (1.8, -5, 1.8), 22, 2.4), box((-2, -12, -2), (2, -9, 2), {'side': hoof, 'ends': Pix(4, 4, 'basalt', 1)})]


def capote():
    """The cape, hung off a stick along x: folds, magenta-red outside, gold behind, heavier at the hem."""
    out = []
    for i in range(9):
        w, h = 4, 26 + (i % 2)
        z = 1.1 * math.sin(i * 1.5)
        p, q = Pix(w, h, 'grana', 3), Pix(w, h, 'queso', 2)
        for y in range(h):
            for x in range(w):
                v = 3 + 1.2 * math.sin((i * 4 + x) * 0.9 + y * 0.03) + (0.5 if y < 4 else 0) - (0.6 if y > h - 4 else 0)
                p.put(x, y, 'grana', v)
                q.put(x, y, 'queso', 1.4 + 0.9 * math.sin((i * 4 + x) * 0.9 + 1))
        p.rect(0, h - 2, w, 1, 'queso', 3)
        out.append(box((-18 + 4 * i, -h, z - .5), (-14 + 4 * i, 0, z + .5), {'front': p, 'back': q, 'left': Pix(1, h, 'grana', 2), 'right': Pix(1, h, 'grana', 2), 'ends': Pix(w, 1, 'grana', 1)}))
    wood = lambda w, h: Pix(w, h, 'oak', 3).add(0, 0, 1, 1, h)
    return out + [rod((-20, .6, 0), (20, .6, 0), 1.6, wood)]


def stone(w, h, i, up, seed=3):
    """Volcanic rock: full of holes, worn smooth and pale toward the foot."""
    rs = np.random.RandomState(seed + i * 17 + int(up * 3))
    p = Pix(w, h, 'basalt', 3)
    side = [0, .3, -.3, -.8, -1, -.5, .3, .6][i % 8]
    for y in range(h):
        for x in range(w):
            Y = up + h - 1 - y
            v = 3.1 + side + (0.9 if Y < 5 else 0) + 0.4 * math.sin(Y * .7 + i) + (rs.rand() - .5) * .7
            if rs.rand() < (.05 if Y < 5 else .13): v = .8
            p.put(x, y, 'basalt', v)
    return p


def tejolote():
    """The pestle, its foot at 0: a fat rounded bell of a foot, a waist, a knob to hold. A carved band of steps round its shoulder, the paint of it long gone but in the cuts."""
    out = []
    ring = [(3.4, 0, 1), (4.4, 1, 3), (5.0, 3, 8), (4.6, 8, 12), (3.9, 12, 16), (3.2, 16, 22), (2.8, 22, 30), (3.1, 30, 35), (3.4, 35, 39), (2.7, 39, 41), (1.6, 41, 42)]
    for a, y0, y1 in ring:
        w = max(2, int(round(2 * a * math.tan(math.pi / 8))))
        def side(i, w=w, y0=y0, y1=y1):
            p = stone(w, y1 - y0, i, y0)
            if (y0, y1) == (12, 16):
                for x in range(w):
                    on = (i * w + x) % 4
                    p.put(x, 0 if on < 2 else 1, 'grana', 2).put(x, 3, 'basalt', 1)
            return p
        half = w / 2 / math.tan(math.pi / 8)
        s = half * math.tan(math.pi / 8)
        out += tube(side, half, y0)
        d = max(1, int(round(2 * half)))
        for k in range(4):
            for face, y, tone in (('top', y1, 4), ('bottom', y0, 1)): out.append(box((-half, y, -s), (half, y, s), {face: Pix(d, w, 'basalt', tone)}, tr=[((0, 0, 0), (0, 45 * k, 0))]))
    return out


def crystal(w, h, seed, base=3.4):
    rs = np.random.RandomState(seed)
    p = Pix(w, h, 'salt', base)
    for y in range(h):
        for x in range(w): p.put(x, y, 'salt', base + (0.8 if x == 0 else -0.9 if x == w - 1 else 0) + (0.7 if y < 2 else 0) - (1.0 if y > h - 4 else 0) + (rs.rand() - .5) * 1.0)
    # facets: a slant of light across it
    for y in range(h):
        x = int((y * .6 + seed * 3) % max(3, w + 4))
        if x < w: p.put(x, y, 'salt', 5)
    return p


def sal_pilar():
    """A block of rock salt as big as you, driven into the sand, smaller ones grown round its foot."""
    def lump(x, z, w, h, turn, lean, seed, base=3.4):
        W = int(round(w * 2))
        return box((-w, -3, -w), (w, h, w), {'front': crystal(W, h + 3, seed, base + .3), 'back': crystal(W, h + 3, seed + 1, base - .4), 'left': crystal(W, h + 3, seed + 2, base), 'right': crystal(W, h + 3, seed + 3, base - .2),
                                             'top': crystal(W, W, seed + 4, 4.4), 'bottom': Pix(W, W, 'salt', 1)}, tr=[((0, 0, 0), (lean, turn, lean * .6))])
    out = []
    for x, z, w, h, turn, lean, seed in ((0, 0, 7, 40, 8, 2, 1), (6, 3, 4, 25, 30, -7, 5), (-6, 4, 4, 19, -20, 6, 9), (3, -6, 4, 28, 50, 5, 13), (-5, -5, 3, 13, 15, -8, 17)):
        part = lump(x, z, w, h, turn, lean, seed)
        out += pix.moved([part], (x, 0, z))
    return out


def salero():
    """The shaker, upright, its foot at 0: thick fluted glass, the salt seen through it to two thirds, a domed steel lid with its holes."""
    out = []
    for a, y0, y1 in ((6.6, 0, 2), (6.0, 2, 20), (5.2, 20, 24)):
        w = max(2, int(round(2 * a * math.tan(math.pi / 8))))
        def side(i, w=w, y0=y0, y1=y1):
            h = y1 - y0
            p = Pix(w, h, 'salt', 4)
            for y in range(h):
                Y = y0 + h - 1 - y
                for x in range(w):
                    full = Y < 17 + math.sin(i + x * .7)
                    p.put(x, y, 'salt' if full else 'glass', (4.4 if full else 2) + (.6 if x == 0 else -1.0 if x == w - 1 else 0) - (.8 if i in (2, 3, 4) else 0))
            return p
        out += tube(side, w / 2 / math.tan(math.pi / 8), y0)
    for a, y0, y1, t in ((5.8, 24, 27, 3), (5.4, 27, 29, 4), (4.2, 29, 31, 4), (2.4, 31, 32, 5)):
        w = max(2, int(round(2 * a * math.tan(math.pi / 8))))
        half = w / 2 / math.tan(math.pi / 8)
        out += tube(lambda i, w=w, h=y1 - y0, t=t: Pix(w, h, 'inox2', t + (.8 if i in (0, 7) else -.9 if i in (3, 4) else 0)).add(0, 0, 1, w, 1), half, y0)
        d = max(1, int(round(2 * half)))
        for k in range(4):
            p = Pix(d, w, 'inox2', 5)
            for x in range(1, d - 1, 2): p.put(x, w // 2, 'inox2', 0)
            out.append(box((-half, y1, -half * math.tan(math.pi / 8)), (half, y1, half * math.tan(math.pi / 8)), {'top': p}, tr=[((0, 0, 0), (0, 45 * k, 0))]))
    return out


def banderilla():
    """A fry as long as a spear, point down at 0: the end cut to a point and burnt hard, three frills of cut paper up it, green, white, red."""
    out = [box((-1.5, 6, -1.5), (1.5, 44, 1.5), {'side': fried(3, 38), 'ends': Pix(3, 3, 'fry', 5)}), box((-1, 2, -1), (1, 6, 1), {'side': Pix(2, 4, 'fry', 1), 'ends': Pix(2, 2, 'fry', 0)}),
           box((-.5, 0, -.5), (.5, 2, .5), {'side': Pix(1, 2, 'fry', 0), 'ends': Pix(1, 1, 'fry', 0)})]
    for n, (c, t) in enumerate((('grana', 3), ('salt', 4), ('verde2', 2))):
        fr = Pix.art(['ccccccc', 'ccccccc', 'c.c.c.c', 'c.c.c.c'], {'c': (c, t)})
        fr.add(0, 0, 1, 7, 1)
        for k in range(4): out += cut(fr, -3.5, 22 + 7 * n, 1.5, 2.1, tr=[((0, 22 + 7 * n, 1.5), (-22, 0, 0)), ((0, 0, 0), (0, 90 * k, 0))])
    return out


def rallador():
    """A box grater, its handle up, its foot at 0: four sides, each with its own teeth; cheese caught in them."""
    out = []
    W, H = 14, 24
    def face(kind):
        p = Pix(W, H, 'inox2', 4)
        p.add(0, 0, 1, W, 1).add(0, 0, 1, 1, H).add(W - 1, 0, -1, 1, H).rect(0, H - 2, W, 2, 'inox2', 2)
        for r in range(3, H - 4, 4 if kind == 0 else 3):
            for x in range(2 + (r % 2), W - 2, 4 if kind == 0 else 3):
                if kind == 0: p.rect(x, r, 2, 1, 'inox2', 6).rect(x, r + 1, 2, 1, 'inox2', 0)
                elif kind == 1: p.put(x, r, 'inox2', 6).put(x, r + 1, 'inox2', 0)
                else: p.rect(2, r, W - 4, 1, 'inox2', 0).rect(2, r - 1, W - 4, 1, 'inox2', 6)
                if (x * 7 + r * 5) % 13 == 0: p.put(x, r + 1, 'queso', 3)
        return p
    out.append(box((-7, 0, -5), (7, 24, 5), {'front': face(0), 'back': face(1), 'left': _narrow(2), 'right': _narrow(1), 'top': Pix(14, 10, 'inox2', 3), 'bottom': Pix(14, 10, 'inox2', 0)}))
    out.append(box((-7.6, 22.5, -5.6), (7.6, 24.6, 5.6), {'side': Pix(15, 2, 'grana', 3).add(0, 0, 1, 15, 1), 'top': Pix(15, 11, 'grana', 4), 'bottom': Pix(15, 11, 'grana', 1)}))
    grip = lambda w, h: Pix(w, h, 'grana', 3).add(0, 0, 1, 1, h)
    out += [rod((-5, 24, 0), (-5, 30, 0), 1.8, grip), rod((5, 24, 0), (5, 30, 0), 1.8, grip), rod((-6, 30.6, 0), (6, 30.6, 0), 2.6, grip)]
    return out


def puno():
    """The fist of El Puno de Pure, hung off the end of his arm (0, 0, 0) down: mash, lumpy, knuckles forward (-y is the way it is thrown), butter melting down it, a scrap of skin left in."""
    def pure(w, h, seed, base=3.4):
        rs = np.random.RandomState(seed + w * 5 + h)
        p, ph = Pix(w, h, 'queso', base), rs.rand(4) * 6.28
        for y in range(h):
            for x in range(w): p.put(x, y, 'pure', base + 0.7 * math.sin(x * 0.55 + ph[0]) * math.sin(y * 0.5 + ph[1]) + 0.5 * math.sin(x * 0.27 - y * 0.4 + ph[2]) + (0.6 if y < 2 else -0.7 if y > h - 3 else 0))
        for _ in range(max(1, w * h // 80)):
            x, y = rs.randint(0, w - 1), rs.randint(0, h - 1)
            p.put(x, y, 'russet', 4).put(min(w - 1, x + 1), y, 'russet', 3)
        return p
    def lump(f, t, seed, base=3.4):
        w, h, d = (int(round(t[i] - f[i])) for i in range(3))
        return box(f, t, {'front': pure(w, h, seed, base), 'back': pure(w, h, seed + 1, base), 'left': pure(d, h, seed + 2, base), 'right': pure(d, h, seed + 3, base), 'top': pure(w, d, seed + 4, base - .6), 'bottom': pure(w, d, seed + 5, base + .8)})
    out = [lump((-5, -4, -5), (5, 3, 5), 1, 2.6), lump((-8, -15, -7), (8, -3, 7), 2), lump((-7, -17, -8), (7, -5, 8), 3, 3.7), lump((-9, -13, -5), (9, -5, 5), 4, 3.1)]
    out += [lump((-8 + 4 * i, -19.4 + (i in (0, 3)), -5), (-4.4 + 4 * i, -14, 5.4), 10 + i, 4.2) for i in range(4)]                    # the knuckles
    out.append(lump((6, -12, 3), (11, -8, 9), 20, 3.8))                                                                                  # the thumb, over
    butter = Pix(6, 5, 'queso', 3).add(0, 0, 1, 6, 1)
    out.append(box((-3, -8.5, 7.6), (3, -3.5, 9), {'all': Pix(6, 5, 'queso', 2), 'front': butter, 'top': Pix(6, 1, 'queso', 4)}))
    return out


def _narrow(kind):
    p = Pix(10, 24, 'inox2', 3).add(0, 0, 1, 10, 1).add(9, 0, -1, 1, 24)
    for r in range(3, 20, 3):
        if kind == 2: p.rect(2, r, 6, 1, 'inox2', 0).rect(2, r - 1, 6, 1, 'inox2', 6)
        else:
            for x in range(2 + r % 2, 8, 2): p.put(x, r, 'inox2', 0)
    return p


def viruta():
    """What comes off it: a curl of cheese, thin, rolled at the end, lying along z."""
    out = []
    at = np.array([0., 0., -7.])
    for i in range(9):
        a = 0.05 * i * i
        n = at + np.array([0, math.sin(a), math.cos(a)]) * 2.2
        out.append(rod(tuple(at), tuple(n), 5, lambda w, h, i=i: Pix(w, h, 'queso', 2.6 + .8 * (i % 2)).add(0, 0, 1, 1, h), d=0.9, hint=(0, 1, 0)))
        at = n
    return out


def toro():
    out = toro_body() + pix.moved(toro_head(), (0, 18, 11))
    for x, z in ((-5, 6), (5, 6), (-4, -9), (4, -9)): out += pix.moved(toro_leg(), (x, 11.5, z))
    return out



# ---- phase three (2026-12-26): his sun and his desert

ramp('solar', ['#8a2a08', '#c4500c', '#ee8414', '#ffb42a', '#ffd95c', '#fff0a4', '#fffce0'])
ramp('nopal2', ['#12322e', '#1c5040', '#2c704a', '#469056', '#6cb064', '#9ccc7c'])
ramp('tuna', ['#5a0c34', '#94184c', '#cc2c62', '#ee5a80', '#ff96a4'])


def machete_sol():
    """The blade of El Machete del Sol, hung off his fist (0, 0, 0) down: a cane cutter's machete, its belly wide near the point, all of it light; a wrapped grip, a bar for a guard."""
    grip = Pix(3, 7, 'grana', 2)
    for y in range(0, 7, 2): grip.rect(0, y, 3, 1, 'grana', 4)
    out = [box((-1.5, -3, -1.5), (1.5, 4, 1.5), {'all': grip})]
    out.append(box((-3.5, -5.2, -1.8), (3.5, -3, 1.8), {'all': Pix(7, 2, 'solar', 3), 'front': Pix(7, 2, 'solar', 4)}))
    # its belly: wide a third from the point, the edge (-z, the way it is swung) white hot
    wide = [4, 4, 4.4, 4.8, 5.4, 6, 6.8, 7.4, 7.2, 6, 3.6]
    y = -5.2
    for i, w in enumerate(wide):
        h = 4
        n = max(2, int(round(w)))
        p = Pix(n, h, 'solar', 4)
        for x in range(n):
            for r in range(h): p.put(x, r, 'solar', 6 if x < 1 else 5 if x < n * .45 else 4 if x < n - 1 else 2.4)
        q = Pix(n, h, 'solar', 4)
        q.t[:] = p.t[:, ::-1]
        out.append(box((-.6, y - h, -w + 1.6), (.6, y, 1.6), {'all': Pix(1, h, 'solar', 5), 'left': p, 'right': q, 'front': Pix(1, h, 'solar', 2), 'back': Pix(1, h, 'solar', 6)}))
        y -= h
    return out


def nopal():
    """A prickly pear: pads out of pads, flat, thick at the rim, spines in rows, its red fruit along the tops."""
    def pad(w, h, seed):
        rs, p = np.random.RandomState(seed), Pix(w, h, 'nopal2', 3)
        for y in range(h):
            for x in range(w):
                u, v = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1
                p.put(x, y, 'nopal2', 3.7 - 1.3 * u - .9 * v + .3 * math.sin(x * 1.3 + y * .8 + seed))
        for y in range(1, h - 1, 3):
            for x in range(1 + (y // 3) % 2 * 2, w - 1, 4): p.put(x, y, 'salt', 4).put(x, min(h - 1, y + 1), 'nopal2', 1)
        return p
    def leaf(c, w, h, seed):
        x, y, z = c
        d = 3
        core = [box((x - w / 2, y + 1.5, z - d / 2), (x + w / 2, y + h - 1.5, z + d / 2), {'all': Pix(d, h - 3, 'nopal2', 2), 'front': pad(w, h - 3, seed), 'back': pad(w, h - 3, seed + 1), 'top': Pix(w, d, 'nopal2', 5), 'bottom': Pix(w, d, 'nopal2', 1)}),
                box((x - w / 2 + 1.5, y, z - d / 2 + .2), (x + w / 2 - 1.5, y + h, z + d / 2 - .2), {'all': Pix(d, h, 'nopal2', 2), 'front': pad(w - 3, h, seed + 2), 'back': pad(w - 3, h, seed + 3), 'top': Pix(w - 3, d, 'nopal2', 5)})]
        for i, fx in enumerate((-w / 2 + 2.5, 0, w / 2 - 2.5)):
            if (seed + i) % 4 == 0: continue
            core.append(box((x + fx - 1, y + h - (0 if i == 1 else 1.4), z - 1), (x + fx + 1, y + h + 3 - (0 if i == 1 else 1.4), z + 1), {'all': Pix(2, 3, 'tuna', 2).rect(0, 0, 2, 1, 'tuna', 4), 'top': Pix(2, 2, 'solar', 3)}))
        return core
    out = leaf((0, 0, 0), 11, 15, 1)
    out += leaf((-5.5, 12, 1.2), 9, 11, 5) + leaf((5, 13, -1.4), 9, 12, 9) + leaf((0, 15, .4), 8, 10, 14) + leaf((-7, 21.5, -.8), 7, 8, 18) + leaf((7, 23.5, 1), 7, 8, 22)
    side = leaf((0, 6, 0), 9, 11, 27)
    return out + side


def tuna_flor():
    """Its flower: what a cactus of his opens into before it goes."""
    petal = Pix.art(['.aba.', 'abcba', 'bcdcb', 'abcba', '.aba.'], {'a': ('tuna', 2), 'b': ('tuna', 3), 'c': ('tuna', 4), 'd': ('solar', 5)})
    return [box((-5, 0, -5), (5, 1, 5), {'all': Pix(10, 1, 'tuna', 2), 'top': petal}), box((-2, 1, -2), (2, 3.5, 2), {'all': Pix(4, 3, 'solar', 3), 'top': Pix(4, 4, 'solar', 5)})]


# ---------------------------------------------------------------------- phase four's (2026-12-27; boss/Mictlan)

ramp('obsidiana', ['#07060d', '#0f0e1b', '#1a1a2e', '#282b46', '#3b4262', '#5a678c', '#8fa3c4'])
ramp('jade2', ['#0b3a30', '#12604a', '#1f8c66', '#38b984', '#6fe0a6', '#b9ffd6'])
ramp('cera', ['#8a6238', '#b88a50', '#dbb274', '#eed29a', '#f8e6bd', '#fff6dc'])


def pelt(w, h, seed, base=2.2, spots=True):
    """Obsidian, and the rosettes of a jaguar in it: gold broken rings round a dark heart."""
    rs = np.random.RandomState(seed * 13 + w + h * 3)
    p = Pix(w, h, 'obsidiana', base)
    for y in range(h):
        for x in range(w): p.put(x, y, 'obsidiana', base + .5 * math.sin(x * .8 + seed) * math.sin(y * .7 + seed * 2) + (.9 if y == 0 else 0) - (.8 if y > h - 2 else 0))
    if not spots: return p
    for gy in range(1, h - 2, 4):
        for gx in range((gy // 4 + seed) % 2 * 2 + 1, w - 2, 5):
            x, y = gx + rs.randint(0, 2), gy + rs.randint(0, 2)
            for dx, dy, v in ((0, 0, 4), (1, 0, 5), (2, 1, 3), (0, 2, 3), (1, 2, 4), (-1, 1, 4)):
                if 0 <= x + dx < w and 0 <= y + dy < h and rs.rand() > .16: p.put(x + dx, y + dy, 'queso', v - 1)
    return p


def cat(f, t, seed, base=2.2, tr=(), spots=True, **faces):
    w, h, d = (max(1, int(round(t[i] - f[i]))) for i in range(3))
    tex = {'front': pelt(w, h, seed, base, spots), 'back': pelt(w, h, seed + 1, base - .3, spots), 'left': pelt(d, h, seed + 2, base, spots), 'right': pelt(d, h, seed + 3, base, spots),
           'top': pelt(w, d, seed + 4, base + .7, spots), 'bottom': pelt(w, d, seed + 5, base - 1, False)}
    tex.update(faces)
    return box(f, t, tex, tr=tr)


def jaguar_cuerpo():
    """Long and low: deep chest, tucked waist, high haunches; the shoulder blades up past the spine; a collar of jade and gold."""
    out = [cat((-4.5, 7, 0), (4.5, 16, 10), 1, 2.4), cat((-3.6, 8.5, -7), (3.6, 15.5, 1), 2, 2.1), cat((-4.2, 7.5, -12), (4.2, 16, -5), 3, 2.3)]
    for s in (-1, 1): out += [cat((s * 3.2 - 1.4, 9, 4.5), (s * 3.2 + 1.4, 17.2, 9.2), 5 + s, 2.6), cat((s * 3.6 - 1.4, 6.5, -11), (s * 3.6 + 1.4, 14, -5.5), 8 + s, 2.5)]
    out.append(cat((-3.2, 10.5, 9), (3.2, 17, 12), 12, 2.4))
    disc = Pix(9, 2, 'jade2', 3).add(0, 0, 1, 9, 1)
    for x in range(0, 9, 3): disc.rect(x, 0, 1, 2, 'queso', 3)
    out.append(box((-4.4, 9.5, 9.4), (4.4, 11.5, 11.2), {'side': disc, 'all': Pix(9, 2, 'jade2', 2)}))
    out.append(box((-1.5, 6.5, 10.8), (1.5, 9.8, 11.6), {'all': Pix(3, 3, 'queso', 3), 'front': Pix.art(['ggg', 'gjg', 'ggg'], {'g': ('queso', 4), 'j': ('jade2', 4)})}))
    return out


def jaguar_cabeza():
    """Hung off the end of the neck: broad, short in the muzzle, ears back, its mouth open on four fangs; eyes and the inside of its mouth lit green."""
    face = pelt(8, 7, 21, 2.6, False)
    for x in (1, 5): face.rect(x, 2, 2, 1, 'jade2', 5).put(x if x == 5 else 2, 3, 'jade2', 4)
    face.rect(1, 1, 6, 1, 'obsidiana', 0).put(3, 0, 'queso', 3).put(4, 0, 'queso', 3).put(2, 0, 'queso', 2).put(5, 0, 'queso', 2)
    nose = pelt(5, 3, 22, 3.4, False)
    nose.rect(1, 0, 3, 1, 'grana', 2).put(2, 1, 'obsidiana', 0)
    out = [cat((-4, -1, 0), (4, 6, 7), 20, 2.5, front=face), cat((-2.5, .4, 6), (2.5, 3.4, 10), 23, 3.0, spots=False, front=nose, bottom=Pix(5, 4, 'grana', 1))]
    # the jaw, dropped
    out.append(cat((-2.2, -3, 3), (2.2, -1.4, 9), 24, 2.4, (), False, top=Pix(4, 6, 'jade2', 2).rect(1, 1, 2, 4, 'jade2', 4)))
    tooth = Pix(1, 2, 'salt', 4)
    for x in (-1.9, 1.1):
        out += [box((x, -1.6, 8.6), (x + .8, .5, 9.4), {'all': tooth}), box((x + .1, -1.5, 7.8), (x + .7, .1, 8.4), {'all': tooth})]
    for s in (-1, 1): out.append(cat((s * 3 - 1.2, 5.4, .6), (s * 3 + 1.2, 7.8, 2.2), 27 + s, 2.2, (), False, front=Pix.art(['.o', 'gg'], {'o': ('obsidiana', 4), 'g': ('grana', 2)})))
    return out


def jaguar_pata():
    """A leg, from the shoulder (0, 0, 0) down ten: thick, a big soft paw, claws of gold."""
    out = [cat((-1.7, -5, -1.8), (1.7, 2, 1.8), 31, 2.4), cat((-1.4, -9, -1.3), (1.4, -4, 1.3), 32, 2.1), cat((-1.9, -10, -1.4), (1.9, -8, 2.8), 33, 2.8, (), False)]
    for x in (-1.4, -.3, .8): out.append(box((x, -10, 2.6), (x + .6, -9.2, 3.6), {'all': Pix(1, 1, 'queso', 5)}))
    return out


def jaguar_cola():
    fur = lambda w, h: pelt(w, h, 41, 2.3)
    tip = lambda w, h: Pix(w, h, 'queso', 3)
    return [rod((0, 0, 0), (0, -4, -5), 1.8, fur), rod((0, -4, -5), (0, -4.5, -10), 1.5, fur), rod((0, -4.5, -10), (0, -1.5, -13), 1.4, tip)]


def vela():
    """A church candle as thick as a barrel: wax run down it in ropes and set in a pool; a band of cut paper, a sugar skull on it; its wick."""
    def wax(w, h, i):
        p = Pix(w, h, 'cera', 3)
        for y in range(h):
            for x in range(w): p.put(x, y, 'cera', 3.3 + 1.5 * max(0, 1 - y / 7) + [0, .5, .1, -.7, -1, -.6, 0, .4][i % 8] + .35 * math.sin(y * .5 + i * 2 + x))
        return p
    a, w = 4.83, 4
    skull = Pix.art(['pppp', 'poop', 'oooo', 'xoox', 'oooo', 'pobp', 'pppp', 'p.p.'], {'p': ('grana', 4), 'o': ('salt', 4), 'x': ('basalt', 1), 'b': ('basalt', 2)})
    leaves = Pix.art(['pppp', 'pgpp', 'gggp', 'pgpp', 'ppgp', 'pggg', 'ppgp', 'p.p.'], {'p': ('grana', 3), 'g': ('queso', 3)})
    # papel picado all the way round it, its edge cut in teeth, a skull through every other sheet
    out = tube(lambda i: wax(w, 27, i), a, 0) + tube(lambda i: skull if i % 2 == 0 else leaves, a + .15, 9)
    out.append(box((-3.6, 25.4, -3.6), (3.6, 26, 3.6), {'all': Pix(7, 1, 'cera', 3), 'top': Pix(7, 7, 'cera', 4).rect(2, 2, 3, 3, 'cera', 5)}))
    out.append(box((-.5, 26, -.5), (.5, 29, .5), {'all': Pix(1, 3, 'basalt', 1)}))
    rs = np.random.RandomState(4)
    for i in range(9):
        an, h = i * .7 + rs.rand() * .3, 5 + rs.randint(0, 14)
        x, z = math.sin(an) * 4.3, math.cos(an) * 4.3
        out.append(box((x - .8, 27 - h, z - .8), (x + .8, 27.2, z + .8), {'all': Pix(2, h, 'cera', 4).add(0, h - 2, 1, 2, 2)}))
        out.append(box((x - 1.1, 26 - h, z - 1.1), (x + 1.1, 28 - h, z + 1.1), {'all': Pix(2, 2, 'cera', 5)}))
    for x, z, r, h in ((0, 0, 6.2, 1), (2.5, 1.5, 5, 2), (-2, -1.8, 5, 1.7)): out.append(box((x - r, 0, z - r), (x + r, h, z + r), {'all': Pix(int(2 * r), max(1, int(h)), 'cera', 2), 'top': Pix(int(2 * r), int(2 * r), 'cera', 3.6)}))
    return out


def piedra_fuego():
    """A lump of the sky, cracked and burning inside."""
    def rock(w, h, i):
        rs, p = np.random.RandomState(i), Pix(w, h, 'basalt', 1.6)
        for y in range(h):
            for x in range(w): p.put(x, y, 'basalt', 1.6 + .9 * math.sin(x * 1.1 + i) * math.sin(y * .9 + i * 2) + (rs.rand() - .5))
        x = rs.randint(1, w - 1)
        for y in range(h):
            p.put(x, y, 'fry', 4)
            x = int(np.clip(x + rs.randint(-1, 2), 0, w - 1))
            p.put(x, y, 'grana', 4)
        return p
    def lump(f, t, i): return box(f, t, {k: rock(int(t[a] - f[a]), int(t[b] - f[b]), i + j) for j, (k, a, b) in enumerate((('front', 0, 1), ('back', 0, 1), ('left', 2, 1), ('right', 2, 1), ('top', 0, 2), ('bottom', 0, 2)))})
    return [lump((-5, 3, -5), (5, 13, 5), 1), lump((-3, 1, -4), (4, 15, 3), 9), lump((-7, 5, -3), (7, 11, 4), 17), lump((-3, 5, -7), (3, 11, 7), 25)]


def diente():
    """One of the sugar skull moon's teeth, crown up: worn bone, a marigold painted on its front, two roots."""
    def bone(w, h, i, lo=3.2):
        p = Pix(w, h, 'salt', 4)
        for y in range(h):
            for x in range(w): p.put(x, y, 'salt', lo + 1.3 * (1 - y / max(1, h)) + .35 * math.sin(x * 1.3 + i) + .3 * math.sin(y * .8 + i * 2))
        return p
    def slab(f, t, i, lo=3.2): return box(f, t, {k: bone(max(1, int(round(t[a] - f[a]))), max(1, int(round(t[b] - f[b]))), i + j, lo) for j, (k, a, b) in enumerate((('front', 0, 1), ('back', 0, 1), ('left', 2, 1), ('right', 2, 1), ('top', 0, 2), ('bottom', 0, 2)))})
    flower = Pix.art(['..q.q..', '.qffq..', 'qfggfq.', '.fggfqq', 'qqffq..', '..qq.q.'], {'q': ('queso', 3), 'f': ('fry', 4), 'g': ('grana', 3)})
    out = [slab((-7, 9, -5), (7, 23, 5), 1, 3.6), slab((-6, 23, -4), (6, 24.4, 4), 5, 4.2), slab((-6, 7, -4), (6, 9, 4), 9, 2.8)]
    for x in (-3.4, 3.4): out += [slab((x - 2.4, 2, -3), (x + 2.4, 8, 3), 13 + x, 2.2), slab((x - 1.5, -3, -2), (x + 1.5, 3, 2), 17 + x, 1.6)]
    out.append(box((-3.5, 13, 5.02), (3.5, 19, 5.3), {'front': flower, 'back': flower}))
    return out


PROPS = {'diente': diente, 'jaguar_cuerpo': jaguar_cuerpo, 'jaguar_cabeza': jaguar_cabeza, 'jaguar_pata': jaguar_pata, 'jaguar_cola': jaguar_cola, 'vela': vela, 'piedra_fuego': piedra_fuego,
         'machete_sol': machete_sol, 'nopal': nopal, 'tuna_flor': tuna_flor, 'puno': puno, 'toro_body': toro_body, 'toro_head': toro_head, 'toro_leg': toro_leg, 'capote': capote, 'tejolote': tejolote, 'sal_pilar': sal_pilar, 'salero': salero, 'banderilla': banderilla,
         'rallador': rallador, 'viruta': viruta}
