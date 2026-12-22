"""The house's things, second making (2026-12-22, with venue and stage): chairs, stools, tables laid and broken, the buffet and what is on it, glasses, the
ledger, the photo booth, the doors, the rope and its posts, the sign over the band's door, the power pole, the frame of the last picture.
A texel is a sixteenth of a block where the scene draws them (SCALE). Each stands on y 0 with its front toward +z; what bodies meet is where it was: a
chair's seat 9.4 up, a stool's 9, the Twilight table's cloth 18.5, the buffet's 14.
"""
import importlib.util
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', '..'))
from pix import FLAT, KEYS, Pix, box, cut, disc, grain, moved, part, rod, tube, turned  # noqa: E402

_s = importlib.util.spec_from_file_location('venue_model', os.path.join(HERE, '../../venue/src/model.py'))
V = importlib.util.module_from_spec(_s)
_s.loader.exec_module(V)

FONT = {'C': ['###', '#..', '#..', '#..', '###'], 'A': ['.#.', '#.#', '###', '#.#', '#.#'], 'B': ['##.', '#.#', '##.', '#.#', '##.'], 'D': ['##.', '#.#', '#.#', '#.#', '##.'], 'F': ['###', '#..', '##.', '#..', '#..'],
        'L': ['#..', '#..', '#..', '#..', '###'], 'N': ['#..#', '##.#', '#.##', '#..#', '#..#'], 'O': ['###', '#.#', '#.#', '#.#', '###'], 'S': ['###', '#..', '###', '..#', '###'],
        'T': ['###', '.#.', '.#.', '.#.', '.#.'], 'Y': ['#.#', '#.#', '.#.', '.#.', '.#.'], ' ': ['..'] * 5}


def write(p, text, x, y, ramp, tone, k=1):
    for c in text:
        for v in range(5):
            for u, ch in enumerate(FONT[c][v]):
                if ch == '#':
                    p.rect(x + u * k, y + v * k, k, k, ramp, tone)
        x += (len(FONT[c][0]) + 1) * k
    return p


def wood(f, t, ramp='oak', base=3, seed=0, across=False):
    """A squared timber, its grain along its length."""
    (x0, y0, z0), (x1, y1, z1) = f, t
    w, h, d = (max(1, int(round(b - a))) for a, b in zip(f, t))
    g = lambda a, b, dt, s, ac: grain(a, b, ramp, base + dt, seed + s, ac)  # noqa: E731
    along = across or w > h and w >= d
    lie = d > h and d > w
    tex = {'front': g(w, h, 0, 0, along), 'back': g(w, h, -1, 1, along), 'left': g(d, h, 0, 2, lie), 'right': g(d, h, -1, 3, lie), 'top': g(w, d, 1, 4, not lie), 'bottom': g(w, d, -2, 5, not lie)}
    return box(f, t, tex)


# ------------------------------------------------------------------ to sit on

def chair():
    """The house's chair: a ladder-back of old oak, two slats and a carved top rail, its seat woven of rush in four fields."""
    rush = Pix(10, 10, 'straw', 3)
    for y in range(10):
        for x in range(10):
            up = abs(x - 4.5) < abs(y - 4.5)
            n = int(max(abs(x - 4.5), abs(y - 4.5)))
            rush.t[y, x] = 3 + ((y if not up else x) % 2) * -1 + (1 if n % 2 == 0 else 0) + (0.6 if y < x else 0)
            if abs(abs(x - 4.5) - abs(y - 4.5)) < 0.1:
                rush.t[y, x] = 1
    edge = Pix(10, 2, 'straw', 3)
    for x in range(10):
        edge.put(x, 0, 'straw', 4 - x % 2).put(x, 1, 'straw', 2 - x % 2)
    out = [box((-5, 7.4, -5), (5, 9.4, 5), {'side': edge, 'top': rush, 'bottom': Pix(10, 10, 'straw', 0)})]
    for x in (-5, 3):
        out.append(wood((x, 0, 3), (x + 2, 7.4, 5), seed=x + 9))
        out.append(wood((x, 0, -5.4), (x + 2, 20, -3.4), seed=x + 19, base=3))
        out.append(box((x - 0.25, 20, -5.65), (x + 2.25, 21, -3.15), {'side': Pix(2, 1, 'oak', 4), 'top': Pix(2, 2, 'oak', 5)}))
        out.append(wood((x + 0.5, 3, -3.4), (x + 1.5, 4, 3), base=2, seed=3))
    out.append(wood((-3, 4.6, 3.6), (3, 5.6, 4.6), base=3, seed=5))
    out.append(wood((-3, 3, -4.9), (3, 4, -3.9), base=2, seed=6))
    slat = Pix.art(['######', '######'], {'#': ('oak', 4)}).bevel(1, 1)
    out += cut(slat, -3, 13.4, -4.9, -3.9)
    top = Pix.art(['..##..', '.####.', '######', '#.##.#', '######'], {'#': ('oak', 4)}).bevel(1, 1)
    top.put(2, 1, 'oak', 6).put(3, 2, 'oak', 3)
    return out + cut(top, -3, 21, -4.9, -3.9)


def stool():
    """A bar stool: a round of red leather, buttoned, a brass band with its studs, four oak legs splayed, an iron ring for the feet."""
    top = disc(9, 'wine', 4)
    for y in range(9):
        for x in range(9):
            if top.on[y, x]:
                q = np.hypot(x - 4, y - 4)
                top.t[y, x] = 4 - (q > 3.6) + (x + y < 7 and 1.4 < q < 3.7) - (q < 1.2)
    top.put(4, 4, 'brass', 4)
    pad = Pix(9, 9, 'wine', 3)
    pad.r[~top.on] = -1
    low = pad.copy()
    out = cut(top, -4.5, 4.5, 8, 9, back=pad, tr=[FLAT()], edge=(-1, -2, -1, -2))
    band = disc(9, 'brass', 3)
    out += cut(band, -4.5, 4.5, 7, 8, back=low, tr=[FLAT()], edge=(0, 0, 0, 0))
    for s in (-1, 1):
        for z in (-1, 1):
            out.append(rod((3.7 * s, 0, 3.7 * z), (2.2 * s, 7, 2.2 * z), 1.4, lambda w, n: grain(w, n, 'oak', 4, 3), hint=(0, 0, 1)))
    ring = lambda w, n: Pix(w, n, 'iron', 4)  # noqa: E731
    for a, b in (((-3.3, -3.3), (3.3, -3.3)), ((-3.3, 3.3), (3.3, 3.3)), ((-3.3, -3.3), (-3.3, 3.3)), ((3.3, -3.3), (3.3, 3.3))):
        out.append(rod((a[0], 2.6, a[1]), (b[0], 2.6, b[1]), 0.8, ring, hint=(0, 1, 0)))
    return out


# ------------------------------------------------------------------ tables

def table_long():
    """The Twilight table: 9 blocks along x, 2 deep, a plum cloth with a gold hem in scallops down to 12.5, a runner sewn with leaves and moons, oak trestles
    under it (kobolds' room)."""
    w, d, h = 146, 34, 6
    top = Pix(w, d, 'plum', 3)
    for x in range(w):
        for y in range(d):
            top.t[y, x] = 3 + (np.sin(x * 0.21 + y * 0.05) > 0.86) - (np.sin(x * 0.13 - y * 0.09 + 2) > 0.93)
    for a, t in ((2, 3), (4, 2)):
        for x in range(a, w - a):
            top.put(x, a, 'brass', t).put(x, d - 1 - a, 'brass', t)
        for y in range(a, d - a):
            top.put(a, y, 'brass', t).put(w - 1 - a, y, 'brass', t)
    top.rect(0, 13, w, 8, 'plum', 1).rect(0, 13, w, 1, 'brass', 3).rect(0, 20, w, 1, 'brass', 2)
    leaf = Pix.art(['...###', '.#####', '######', '#####.', '###...'], {'#': ('leaf', 2)}).bevel(1, 1)
    for x in range(1, 5):
        leaf.put(x, 4 - x, 'leaf', 1)
    moon = Pix.art(['..###', '.##..', '##...', '.##..', '..###'], {'#': ('cream', 4)})
    for i, x in enumerate(range(7, w - 6, 14)):
        top.over(leaf if i % 2 else moon, x, 14)
        top.put(x + 9, 16, 'brass', 5).put(x + 9, 18, 'brass', 3).put(x + 8, 17, 'brass', 3).put(x + 10, 17, 'brass', 3)
    for x, y in ((30, 6), (31, 6), (31, 7), (98, 27), (99, 27), (98, 28), (70, 9)):
        top.put(x, y, 'plum', 1)                             # wine, spilt

    def fall(n, dt):
        p = Pix(n, h, 'plum', 3 + dt)
        for x in range(n):
            f = np.sin(x * 0.8) + 0.6 * np.sin(x * 0.37 + 1)
            p.t[:, x] += 0 + (f > 0.7) - (f < -0.7)
            deep = (2, 1, 0, 0, 0, 0, 1, 2)[x % 8]            # the scallops
            p.put(x, h - 1 - deep, 'brass', 4 + dt - (x % 8 > 4))
            p.r[h - deep:, x] = -1
        p.t[0] += 1
        return p
    out = [part((-73, 12.5, -17), (73, 18.5, 17), {'top': top.img(), 'front': fall(w, 0).img(), 'back': fall(w, -1).img(), 'left': fall(d, 0).img(), 'right': fall(d, -1).img()})]
    out[0]['double'] = True
    out.append(part((-72, 17, -16), (72, 17.4, 16), {'bottom': grain(144, 32, 'oak', 1, 4, True).img()}))
    for x in (-66, -1, 64):
        for z in (-12, 10):
            out.append(wood((x, 0, z), (x + 2, 17, z + 2), base=2, seed=x + z))
        out.append(wood((x - 0.5, 0, -15), (x + 2.5, 2, 15), base=3, seed=x))
        out.append(wood((x, 12, -10), (x + 2, 14, 10), base=2, seed=x + 3))
    out.append(wood((-64, 5, -1), (64, 7, 1), base=2, seed=8))
    return out


def table_broken():
    """Helvar's table after an arm went through it: the top split across its planks, one half tipped on its rim, the other flat on its face's side; the cask of
    a leg over with a hoop sprung off it; planks, nails, splinters. The middle is left low: somebody sits there."""
    D = V.TABLE_D
    top = V.planks(D)
    jag = [int(v) for v in np.round(12.5 + 1.8 * np.sin(np.arange(D) * 1.9) + np.array([(1.5, -1, 0, 2, -2)[k % 5] for k in range(D)]))]
    halves = []
    for s in (0, 1):
        p = top.copy()
        for y in range(D):
            x = jag[y]
            if s == 0:
                p.r[y, x:] = -1
            else:
                p.r[y, :x] = -1
            for u in ((x - 1, x - 2) if s == 0 else (x, x + 1)):
                if 0 <= u < D and p.r[y, u] == KEYS.index('oak'):
                    p.t[y, u] = 6 if u in (x - 1, x) else 5       # the fresh break: pale
        halves.append(p)
    under = [Pix(D, D), Pix(D, D)]
    for q, p in zip(under, halves):
        m = p.on[:, ::-1]
        q.r[m], q.t[m] = KEYS.index('oak'), 2
        q.t += (np.arange(D)[:, None] % 5 == 0) * -1
    # (over y: the half's own flat; then lifted by its outer rim)
    a = cut(halves[0], -D / 2, D / 2, 0, 3, back=under[0], tr=[FLAT()], edge=(0, 0, 0, 0))
    b = cut(halves[1], -D / 2, D / 2, 0, 3, back=under[1], tr=[FLAT()], edge=(0, 0, 0, 0))
    out = moved(turned(a, ((0, 0, 0), (0, 8, 0)), ((0, 0, 0), (0, 0, -24))), (-4, 1.4, 0))
    out += moved(turned(b, ((0, 0, 0), (0, -17, 0)), ((0, 0, 0), (4, 0, 11))), (5, 0.6, 1))

    def stave(i):
        p = V.bark(4, 15, 3 - i % 2, i)
        p.t[:, 3] = 1
        for y, t in ((11, 4), (12, 2)):
            p.rect(0, y, 4, 1, 'iron', t)
        p.rect(0, 2, 4, 2, 'oak', 5)                        # where the other hoop was
        return p
    out += moved(turned(tube(stave, 4.83, -7.5, cap=disc(9, 'oak', 1), floor=disc(9, 'oak', 1)), ((0, 0, 0), (90, 0, 0)), ((0, 0, 0), (0, 62, 0))), (3, 4.9, -13))
    hoop = Pix.art(['..#####..', '.#.....#.', '#.......#', '#.......#', '#.......#', '.#.....#.', '..#####..'], {'#': ('iron', 4)})
    out += moved(turned(cut(hoop, -4.5, 3.5, 0, 1, tr=[FLAT()]), ((0, 0, 0), (0, 30, 0))), (-15, 0, 13))
    for k, (x, z, n, yaw, tilt) in enumerate(((-13, -11, 9, 30, 0), (12, 14, 8, -50, 0), (-2, 15, 7, 80, 6), (18, -4, 6, 15, 0), (-19, 2, 5, 100, 0), (1, -3, 6, 40, -9), (15, -12, 5, 70, 0))):
        g = grain(n, 2, 'oak', 4, k, True)
        g.r[0, n - 1] = -1
        g.t[1, n - 1] = 6
        g.t[:, 0] = 6
        out += moved(turned(cut(g, -n / 2, 1, 0, 1, tr=[FLAT()]), ((0, 0, 0), (0, yaw, tilt))), (x, 0.05 + abs(tilt) * 0.06, z))
    for x, z, yaw in ((-7, 12, 20), (8, -8, 75), (16, 8, 130), (-10, -4, 60)):
        out.append(box((x - 1.5, 0, z), (x + 0.5, 1, z + 1), {'all': Pix(2, 1, 'oak', 6), 'left': Pix(1, 1, 'oak', 5), 'right': Pix(1, 1, 'oak', 4)}, tr=[((x, 0, z), (0, yaw, 0))]))
    return out


def bowl():
    """The punch: a cut-glass bowl of it with orange floating, its ladle, three cups, on a cask 12 high."""
    lid = disc(16, 'oak', 4)
    for y in range(16):
        if y % 5 == 4:
            lid.t[y] = 2
        for x in range(16):
            if lid.on[y, x] and np.hypot(x - 7.5, y - 7.5) > 6.8:
                lid.put(x, y, 'iron', 4 if x + y < 16 else 3)
            elif (x * 3 + y * 5) % 9 == 0:
                lid.add(x, y, -1)

    def stave(i):
        p = V.bark(5, 12, 4 - i % 2, i + 4)
        p.t[:, 4] = 1
        for y, t in ((1, 4), (2, 2), (9, 4), (10, 2)):
            p.rect(0, y, 5, 1, 'iron', t + (i in (0, 7)))
        return p
    out = tube(stave, 6.04, 0) + cut(lid, -8, 8, 10.5, 12, tr=[FLAT()], edge=(0, 0, 0, 0))

    def glass(i):
        p = Pix(4, 5, 'punch', 2 + (1, 0, 0, -1, -1, 0, 0, 1)[i])
        p.rect(0, 0, 4, 1, 'glass', 4).rect(0, 4, 4, 1, 'glass', 2)
        p.put(1, 1, 'glass', 3).put(1, 2, 'punch', 4).put(3, 3, 'punch', 1).put(3, 1, 'punch', 3)
        return p
    out += tube(lambda i: Pix(2, 1, 'glass', 3 - (i > 2)), 2.41, 12) + tube(glass, 4.83, 13, floor=disc(10, 'glass', 1))
    face = disc(9, 'punch', 3)
    for x, y in ((2, 2), (3, 2), (2, 3)):
        face.put(x, y, 'punch', 4)
    slice_ = Pix.art(['.#.', '#o#', '.#.'], {'#': ('fire', 1), 'o': ('fire', 3)})
    face.over(slice_, 4, 1).over(slice_, 1, 5)
    face.put(6, 6, 'cream', 5).put(7, 6, 'cream', 4).put(5, 7, 'leaf', 2)
    out.append(part((-4.5, 17, -4.5), (4.5, 17, 4.5), {'top': face.img()}))
    out.append(rod((2, 15.5, 1), (4.6, 22, 3), 1, lambda w, n: Pix(w, n, 'steel', 5)))
    out.append(box((4.2, 21.6, 2.6), (5.2, 22.6, 4.6), {'all': Pix(1, 1, 'steel', 5), 'left': Pix(2, 1, 'steel', 4), 'right': Pix(2, 1, 'steel', 3), 'top': Pix(1, 2, 'steel', 6)}))
    cup = Pix.art(['ww', 'rr'], {'w': ('glass', 4), 'r': ('punch', 2)})
    for x, z in ((-7, 2), (5, 4.5), (-5.5, -5.5)):
        out.append(box((x, 12, z), (x + 2, 14, z + 2), {'side': cup, 'top': Pix(2, 2, 'punch', 3)}))
    return out


# ------------------------------------------------------------------ the buffet

def taco():
    """One, seven across, on its fold: the shell, meat, leaf and red showing over the edge."""
    s = Pix.art(['..###..', '.#####.', '#######', '#######'], {'#': ('crust', 4)}).bevel(1, 1)
    for x, y in ((2, 2), (4, 1), (5, 3), (1, 3)):
        s.add(x, y, -1)
    f = Pix.art(['.glrlg.', 'gmmgmmr', 'm.....m'], {'g': ('leaf', 2), 'l': ('leaf', 3), 'r': ('punch', 3), 'm': ('crust', 1)})
    return cut(s, -3.5, 4, 1, 1.8) + cut(s, -3.5, 4, -1.8, -1) + cut(f, -3.5, 5, -1, 1, edge=(0, -1, 0, -1))


def dish(w, d, ramp='steel', tone=5):
    """A platter: its well a tone down, its rim lit."""
    p = Pix(w, d)
    for y in range(d):
        for x in range(w):
            q = np.hypot((x - (w - 1) / 2) / (w / 2), (y - (d - 1) / 2) / (d / 2))
            if q <= 1.02:
                p.put(x, y, ramp, tone - (q < 0.78) - (0.78 < q < 0.92 and x + y > (w + d) / 2))
    return cut(p, -w / 2, d / 2, 0, 1, tr=[FLAT()], edge=(0, -1, -1, -2))


def buffet(food=True):
    """The buffet: 96 along z, 16 deep, a white cloth sewn with a red and green band, its hem uneven; two box stands (17 up: the salad and the roast go on
    them), tacos, tamales in their leaves, sweet bread, and one dish somebody has already emptied."""
    w, d = 16, 96
    top = Pix(w, d, 'cream', 4)
    for y in range(d):
        for x in range(w):
            top.t[y, x] = 4 - (np.sin(y * 0.3 + x * 0.2) > 0.9)
    for a in (1, 14):
        top.rect(a, 0, 1, d, 'punch', 2)
    for y in range(2, d, 4):
        top.put(2, y, 'leaf', 2).put(13, y, 'leaf', 2)

    def fall(n, dt):
        p = Pix(n, 6, 'cream', 4 + dt)
        for x in range(n):
            f = np.sin(x * 0.7) + 0.7 * np.sin(x * 0.29 + 2)
            p.t[:, x] += -1 * (f < -0.5) - 1 * (f < -1.2)
            p.put(x, 3, 'punch', 2 if x % 4 != 1 else 3)
            if x % 4 == 1:
                p.put(x, 2, 'leaf', 2).put(x, 4, 'leaf', 1)
            if x % 11 in (3, 4, 5):
                p.r[5, x] = -1
        return p
    out = [part((-8, 8, -48), (8, 14, 48), {'top': top.img(), 'front': fall(w, 0).img(), 'back': fall(w, -1).img(), 'left': fall(d, 0).img(), 'right': fall(d, -1).img()})]
    out[0]['double'] = True
    for z in (-45, -1, 43):
        for x in (-7, 5):
            out.append(wood((x, 0, z), (x + 2, 13, z + 2), base=2, seed=z + x))
        out.append(wood((-5, 4, z + 0.5), (5, 5, z + 1.5), base=2, seed=z))
    for z in (-33.6, 27.2):                                  # the two stands
        c = grain(14, 3, 'pine', 4, 3, True)
        c.add(0, 0, 1, 14)
        c.put(0, 1, 'iron', 4).put(13, 1, 'iron', 4)
        out.append(box((-7, 14, z - 7), (7, 17, z + 7), {'side': c, 'top': grain(14, 14, 'pine', 5, 4, True)}))
    if not food:                                             # after the worm: every dish licked clean, not one of them straight any more
        for w_, d_, r, tone, z, x, yaw, tilt in ((12, 16, 'steel', 6, -14, 0.6, 9, 0), (12, 12, 'steel', 6, 2, -0.8, -16, 5), (12, 10, 'wine', 5, 14, 1, 22, 0), (12, 10, 'steel', 6, 41, -1, -12, 0)):
            out += moved(turned(clean(w_, d_, r, tone), ((0, 0, 0), (tilt, yaw, 0))), (x, 14.05 + 0.5 * (tilt > 0), z))
        return out
    out += moved(dish(12, 16), (0, 14, -14))
    for i, z in enumerate((-18.4, -14, -9.6)):
        out += moved(turned(taco(), ((0, 0, 0), (0, (4, -5, 3)[i], 0))), (0, 15, z))
    out += moved(dish(12, 12), (0, 14, 2))                   # the emptied one: two bones, a leaf
    for x, z, yaw in ((-2, 1, 30), (2, 3, -40)):
        b = Pix.art(['w...w', 'wwwww', 'w...w'], {'w': ('cream', 4)}).bevel(1, 1)
        out += moved(turned(cut(b, -2.5, 1.5, 0, 1, tr=[FLAT()]), ((0, 0, 0), (0, yaw, 0))), (x, 15, z))
    out += moved(dish(12, 10, 'wine', 4), (0, 14, 14))
    t = Pix.art(['.####.', '######', '######', '.####.'], {'#': ('straw', 3)}).bevel(1, 1)
    t.rect(2, 0, 1, 4, 'leaf', 1)
    for x, z, y, yaw in ((-2.5, 12, 0, 8), (2.8, 13, 0, -14), (-1, 16.5, 0, 20), (0.6, 14, 2, 60)):
        out += moved(turned(cut(t, -3, 2, 0, 2, tr=[FLAT()]), ((0, 0, 0), (0, yaw, 0))), (x, 15 + y, z))
    out += moved(dish(12, 10), (0, 14, 41))
    pan = disc(5, 'crust', 4).bevel(1, 1)
    for x, y in ((1, 1), (3, 1), (2, 3)):
        pan.put(x, y, 'cream', 4)
    for x, z, y in ((-2.8, 39.4, 0), (2.8, 40, 0), (0, 43.4, 0), (0.2, 41, 2)):
        out += moved(cut(pan, -2.5, 2.5, 0, 2, tr=[FLAT()], edge=(0, -1, 0, -1)), (x, 15 + y, z))
    return out


def salad():
    """A wooden bowl, twelve across, heaped: leaves standing up out of it at all angles, tomatoes, a ring of onion, the servers stuck in."""
    def side(i):
        p = grain(5, 3, 'maple', 3 + (1, 0, 0, -1, -1, -1, 0, 1)[i], i, True)
        p.add(0, 0, 1, 5)
        return p
    out = tube(lambda i: Pix(3, 1, 'maple', 1), 3.62, 0) + tube(side, 6.04, 1, floor=disc(12, 'maple', 1))
    bed = disc(12, 'leaf', 1)
    out.append(part((-6, 3.4, -6), (6, 3.4, 6), {'top': bed.img()}))
    leaf = Pix.art(['..##..', '.####.', '######', '######', '.####.', '..##..'], {'#': ('leaf', 2)}).bevel(1, 1)
    leaf.rect(2, 1, 1, 5, 'leaf', 3)
    red = Pix.art(['.##.', '####', '.##.'], {'#': ('plum', 3)}).bevel(1, 1)
    rng = np.random.default_rng(5)
    for k in range(9):
        a = np.radians(40 * k + 10)
        r = 3.8 if k % 3 else 1.6
        q = leaf if k % 4 != 3 else red
        q = q.copy()
        q.t += (k % 3) - 1 if q is not red else 0
        tilt = -34 - 10 * (k % 2)
        out += moved(turned(cut(q, -q.w / 2, q.h - 1, -0.5, 0.5, tr=[((0, 0, 0), (-tilt, 0, 0))]), ((0, 0, 0), (0, float(np.degrees(np.arctan2(np.cos(a), np.sin(a)))), 0))), (r * np.cos(a), 2.6 + (r < 2) * 1.2, r * np.sin(a)))
    tom = lambda s: {'side': Pix.art(['oxx', 'xxx', 'xxd'], {'o': ('punch', 4), 'x': ('punch', 2), 'd': ('punch', 1)}), 'top': Pix.art(['oxx', 'xgx', 'xxx'], {'o': ('punch', 4), 'x': ('punch', 3), 'g': ('leaf', 1)})}  # noqa: E731
    for x, y, z in ((-0.6, 5, 2.6), (2.6, 4.6, -1.4), (-4, 4, -1.6)):
        out.append(box((x - 1.5, y - 1.5, z - 1.5), (x + 1.5, y + 1.5, z + 1.5), tom(0), tr=[((x, y, z), (12, 25 * x, 9))]))
    for s in (1, -1):
        out.append(rod((s * 1.5, 3.5, -2.5), (s * 5.4, 9.5, -5.5), 1, lambda w, n: grain(w, n, 'maple', 4, 2)))
        spoon = Pix.art(['.#.', '###', '###'], {'#': ('maple', 5)}).bevel(0, 1)
        out += moved(turned(cut(spoon, -1.5, 3, -0.5, 0.5), ((0, 0, 0), (0, 25 * s, -33 * s))), (s * 5.2, 9, -5.4))
    return out


def roast():
    """A roast bird on its platter, eighteen across: the breast glazed, two legs trussed with their bones out, wings tucked, oranges and leaves round it."""
    out = dish(18, 14)
    leaf = Pix.art(['.##.', '####', '##..'], {'#': ('leaf', 2)}).bevel(1, 1)
    for k in range(9):
        a = np.radians(40 * k + 12)
        out += moved(turned(cut(leaf, -2, 1.5, 0, 0.7, tr=[FLAT()]), ((0, 0, 0), (0, 40 * k, 12))), (6.6 * np.cos(a), 1, 4.7 * np.sin(a)))
    orange = disc(4, 'fire', 1)
    orange.rect(1, 1, 2, 2, 'fire', 3)
    for x, z in ((-6.4, 2.6), (6.4, -2.4), (-5.8, -3.4)):
        out += moved(turned(cut(orange, -2, 2, 0, 1, tr=[FLAT()]), ((0, 0, 0), (0, 0, 10))), (x, 1.4, z))

    def skin(w, h, t, seed, top=False):
        p = Pix(w, h, 'crust', t)
        for y in range(h):
            for x in range(w):
                p.t[y, x] += 0 + (np.sin(x * 1.1 + seed) * np.sin(y * 0.9 + seed * 2) > 0.45) - (not top and y > h * 0.66) + (not top and y == 0)
        return p
    body = {'front': skin(8, 5, 3, 1), 'back': skin(8, 5, 2, 2), 'left': skin(9, 5, 3, 3), 'right': skin(9, 5, 2, 4), 'top': skin(8, 9, 4, 5, True), 'bottom': Pix(8, 9, 'crust', 0)}
    body['top'].rect(4, 1, 1, 7, 'crust', 3)
    out.append(box((-4, 1, -5), (4, 6, 4), body, tr=[((0, 1, 0), (-6, 0, 0))]))
    for s in (-1, 1):                                        # the breast: two lobes leaned together
        br = skin(4, 7, 4, 7 + s, True)
        br.rect(1, 1, 1, 3, 'crust', 5)
        lobe = {'top': br, 'front': skin(4, 3, 4, 8), 'back': skin(4, 3, 3, 8), 'left': skin(7, 3, 4 if s < 0 else 2, 9), 'right': skin(7, 3, 3, 9), 'bottom': Pix(4, 7, 'crust', 1)}
        out.append(box((0.2 if s > 0 else -4.2, 4.6, -4.6), (4.2 if s > 0 else -0.2, 7.6, 2.4), lobe, tr=[((0, 7.6, 0), (-4, 0, -24 * s))]))
    for s in (-1, 1):
        x = 3.2 * s
        out.append(box((x - 1.5, 2, -0.5), (x + 1.5, 5.6, 5.5), {'front': skin(3, 4, 3, 9), 'back': skin(3, 4, 2, 9), 'left': skin(6, 4, 4 if s < 0 else 2, 10), 'right': skin(6, 4, 2, 11), 'top': skin(3, 6, 5, 12, True)}, tr=[((x, 3, 0), (14, -14 * s, 0))]))
        out.append(box((x - 0.5, 3, 5), (x + 0.5, 4, 8), {'side': Pix(1, 1, 'cream', 4), 'left': Pix(3, 1, 'cream', 4), 'right': Pix(3, 1, 'cream', 3), 'top': Pix(1, 3, 'cream', 5)}, tr=[((x, 3, 0), (14, -14 * s, 0))]))
        out.append(box((x - 1, 2.5, 7.4), (x + 1, 4.5, 8.4), {'side': Pix(2, 2, 'cream', 4), 'left': Pix(1, 2, 'cream', 4), 'right': Pix(1, 2, 'cream', 3), 'top': Pix(2, 1, 'cream', 5)}, tr=[((x, 3, 0), (14, -14 * s, 0))]))
        out.append(box((4.2 * s - 1, 2.6, -4.6), (4.2 * s + 1, 4.6, 0.4), {'side': skin(2, 2, 3, 13), 'left': skin(5, 2, 3, 14), 'right': skin(5, 2, 2, 14), 'top': skin(2, 5, 4, 15, True)}, tr=[((4.2 * s, 3.6, -4), (0, 9 * s, 0))]))
    return out


# ------------------------------------------------------------------ to drink from

def glass():
    """A tumbler: thick glass, two fingers of something amber, a lump of ice in it."""
    side = Pix.art(['wgw', 'aha', 'aoa', 'bbb'], {'w': ('glass', 4), 'g': ('glass', 3), 'a': ('ale', 2), 'h': ('ale', 4), 'o': ('ale', 3), 'b': ('glass', 2)})
    dark = Pix.art(['gwg', 'aoa', 'xax', 'ddd'], {'w': ('glass', 4), 'g': ('glass', 2), 'a': ('ale', 2), 'o': ('ale', 3), 'x': ('ale', 1), 'd': ('glass', 1)})
    top = Pix.art(['www', 'wow', 'www'], {'w': ('glass', 4), 'o': ('ale', 3)})
    return [box((-1.5, 0, -1.5), (1.5, 4, 1.5), {'front': side, 'left': side, 'right': dark, 'back': dark, 'top': top, 'bottom': Pix(3, 3, 'glass', 1)}),
            box((-0.7, 3.4, -0.9), (0.3, 4.4, 0.1), {'side': Pix(1, 1, 'glass', 3), 'top': Pix(1, 1, 'glass', 4)}, tr=[((0, 4, 0), (0, 25, 14))])]


FLAME = {'d': 1, 'o': 2, 'l': 3, 'w': 4}


def glass_blue():
    """The tumbler in Ignis's blue soul fire, the one thing a ghost can hold: the glass alight from inside, flames off its rim."""
    k = {'d': ('soul', 1), 'o': ('soul', 2), 'l': ('soul', 3), 'w': ('soul', 4)}
    side = Pix.art(['wlw', 'owo', 'lwl', 'dod'], k)
    out = [box((-1.5, 0, -1.5), (1.5, 4, 1.5), {'side': side, 'top': Pix(3, 3, 'soul', 4), 'bottom': Pix(3, 3, 'soul', 1)}, glow=True)]
    f = Pix.art(['..o..', '.o...', '.ol..', 'olwo.', '.wwlo', 'olwl.'], k)
    for a in (45, 135):
        out += [dict(part((-2.5, 3, 0), (2.5, 9, 0), {'front': f.img(0, True)}, tr=[((0, 0, 0), (0, a, 0))]), double=True)]
    return out


def straw():
    """A very long straw, red and white round it like a barber's pole, a ribbed bend at the top, its mouth toward +z."""
    def stripe(n, dt=0, off=0):
        p = Pix(1, n)
        for y in range(n):
            p.put(0, y, 'punch' if (y + off) % 6 < 3 else 'cream', (3 if (y + off) % 6 < 3 else 5) + dt - (1 if (y + off) % 3 == 2 else 0))
        return p
    out = [box((-0.5, 0, -0.5), (0.5, 43, 0.5), {'front': stripe(43), 'left': stripe(43, 0, 1), 'back': stripe(43, -1, 2), 'right': stripe(43, -1, 3), 'top': Pix(1, 1, 'cream', 4)})]
    for i, (y, z) in enumerate(((43, 0), (44, 0.4), (44.9, 1.2))):
        out.append(box((-0.7, y, z - 0.7), (0.7, y + 0.8, z + 0.7), {'side': Pix(1, 1, 'cream', 4 - i % 2), 'ends': Pix(1, 1, 'cream', 5)}, tr=[((0, y, z), (25 * i, 0, 0))]))
    a, b = stripe(16), stripe(16, -1, 3)
    out.append(box((-0.5, 0, -0.5), (0.5, 16, 0.5), {'back': a, 'left': a, 'right': b, 'front': b, 'top': Pix(1, 1, 'punch', 1)}, tr=[((0, 0, 0), (90, 0, 0))]))
    out[-1:] = moved(out[-1:], (0, 45.6, 1.4))
    return out


def groupcandle():
    """A stub of a candle on a saucer, wax down one side of it, its flame."""
    dish_ = disc(7, 'cream', 4)
    for y in range(7):
        for x in range(7):
            if dish_.on[y, x] and np.hypot(x - 3, y - 3) < 2.6:
                dish_.t[y, x] = 2 if np.hypot(x - 3, y - 3) < 1.8 else 3
    out = cut(dish_, -3.5, 3.5, 0, 1, tr=[FLAT()], edge=(0, -1, 0, -1))
    a = Pix.art(['oo', 'ow', 'ow', 'oo', 'xo'], {'o': ('cream', 4), 'w': ('cream', 5), 'x': ('cream', 3)})
    out.append(box((-1, 1, -1), (1, 6, 1), {'side': a, 'top': Pix(2, 2, 'cream', 5)}))
    out.append(box((-1.6, 1, 0), (-0.6, 4, 1.4), {'side': Pix(1, 3, 'cream', 5), 'top': Pix(1, 1, 'cream', 5)}))
    out.append(box((0.4, 1, -1.5), (1.4, 3, -0.5), {'side': Pix(1, 2, 'cream', 3), 'top': Pix(1, 1, 'cream', 5)}))
    out.append(box((-0.3, 6, -0.3), (0.3, 6.7, 0.3), {'all': Pix(1, 1, 'black', 1)}))
    f = Pix.art(['.o.', '.l.', '.l.', 'olo', '.w.'], {'o': ('fire', 1), 'l': ('fire', 3), 'w': ('fire', 4)})
    for t in (45, 135):
        out += [dict(part((-1.5, 6.2, 0), (1.5, 11.2, 0), {'front': f.img(0, True)}, tr=[((0, 0, 0), (0, t, 0))]), double=True)]
    return out


def ledger():
    """Helvar's ledger, open: red boards with brass corners, two pages of names ruled and ticked, one crossed out, a ribbon down the gutter."""
    board = Pix(13, 9, 'wine', 2)
    for x, y in ((0, 0), (12, 0), (0, 8), (12, 8)):
        board.put(x, y, 'brass', 4)
    board.rect(6, 0, 1, 9, 'wine', 1)
    out = [box((-6.5, 0, -4.5), (6.5, 0.6, 4.5), {'top': board, 'side': Pix(13, 1, 'wine', 2), 'left': Pix(9, 1, 'wine', 2), 'right': Pix(9, 1, 'wine', 1), 'bottom': Pix(13, 9, 'wine', 1)})]
    for s in (-1, 1):
        p = Pix(6, 8, 'paper', 4)
        p.rect(5 if s < 0 else 0, 0, 1, 8, 'paper', 2)
        for y in (1, 3, 5):
            p.rect(1, y, 3 + (y + s) % 2, 1, 'rose', 2)
            p.put(4 if s < 0 else 5, y, 'leaf', 1)
        p.rect(1, 6, 4, 1, 'punch', 2)
        e = Pix(6, 1, 'paper', 3)
        f, t = ((-6, 0.6, -4), (0, 1.8, 4)) if s < 0 else ((0, 0.6, -4), (6, 1.8, 4))
        out.append(box(f, t, {'top': p, 'side': e, 'left': Pix(8, 1, 'paper', 3), 'right': Pix(8, 1, 'paper', 2)}, tr=[((0, 0.6, 0), (0, 0, 4 * s))]))
    out.append(box((-0.5, 1.7, -4.2), (0.5, 1.95, 6), {'top': Pix(1, 10, 'punch', 2), 'side': Pix(1, 1, 'punch', 2), 'left': Pix(10, 1, 'punch', 2), 'right': Pix(10, 1, 'punch', 1)}))
    return out


# ------------------------------------------------------------------ the photo booth, the sign, the doors

def booth():
    """The photo booth, drawn at 72 x 62 (1.4 of the mesh): red panels edged in cream, FOTOS in bulbs over it, a velvet curtain drawn to the sides, a night of
    stars at the back, a strip of somebody's photos stuck to it."""
    H, D, W = 56, 18, 72      # (the wall behind it is 16 off its origin: BOOTH, the house's front)
    out = []

    def panel(lit):
        p = grain(D, H, 'wine', 3 if lit else 2, 5)
        for a, r, t in ((1, 'cream', 3), (3, 'wine', 1)):
            for x in range(a, D - a):
                p.put(x, a, r, t).put(x, H - 1 - a, r, t - 1)
            for y in range(a, H - a):
                p.put(a, y, r, t).put(D - 1 - a, y, r, t - 1)
        # the strip of photos, the slot for coins
        p.rect(4, 14, 7, 21, 'cream', 5)
        for k in range(4):
            p.rect(5, 15 + 5 * k, 5, 4, ('plum', 'teal', 'plum', 'teal')[k], 2)
            p.rect(6 + k % 2, 16 + 5 * k, 3, 3, ('straw', 'leaf', 'fire', 'straw')[k], 3).put(7 + k % 2, 17 + 5 * k, 'black', 1)
        p.rect(9, 40, 5, 7, 'steel', 3).add(9, 40, 1, 5).rect(11, 42, 1, 3, 'black', 0)
        return p
    edge = grain(3, H, 'wine', 4, 7)
    inside = grain(D, H, 'plum', 1, 8)
    for x in (-36, 33):
        left, right = (panel(True), inside) if x < 0 else (inside, panel(False))
        out.append(box((x, 0, -D + 3), (x + 3, H, 3), {'left': left, 'right': right, 'front': edge, 'back': edge, 'top': Pix(3, D, 'wine', 4)}))
    back = Pix(66, H, 'plum', 1)
    for y in range(H):
        back.t[y] = 0 if y < 14 else 1 if y < 34 else 2
    rng = np.random.default_rng(4)
    for k in range(46):
        x, y = int(rng.integers(1, 64)), int(rng.integers(1, 52))
        back.put(x, y, 'cream' if k % 3 else 'brass', 4 if k % 4 else 5)
        if k % 7 == 0:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                back.put(x + dx, y + dy, 'plum', 4)
    moon = disc(13, 'brass', 5)
    for y in range(13):
        for x in range(13):
            if moon.on[y, x] and np.hypot(x - 9, y - 4) < 5.2:
                moon.r[y, x] = -1
    back.over(moon, 27, 9)
    for x in range(66):                                      # hills under it
        for y in range(int(47 - 4 * np.sin(x * 0.11) - 2 * np.sin(x * 0.27)), H):
            back.put(x, y, 'plum', 0)
    out.append(box((-33, 0, -D + 3), (33, H, -D + 4), {'front': back, 'back': grain(66, H, 'wine', 1, 9)}))
    out.append(box((-33, 0, -D + 4), (33, 0.5, 2), {'top': grain(66, D - 6, 'oak', 2, 3, True), 'front': Pix(66, 1, 'oak', 2)}))
    roof = grain(W, D, 'wine', 3, 2, True)
    sign = Pix(W, 9, 'wine', 2)
    sign.rect(0, 0, W, 1, 'cream', 4).rect(0, 8, W, 1, 'cream', 2)
    for v in range(1, 8):
        for x in range(4, W - 4):
            sign.put(x, v, 'black', 1)
    write(sign, 'FOTOS', 36 - 19, 2, 'fire', 3, 1)
    big = Pix(W, 9)
    write(big, 'FOTOS', 26, 2, 'fire', 4, 1)
    sign.rect(17, 2, 20, 5, 'black', 1)
    out.append(box((-36, H, -D + 3), (36, H + 1, 3), {'top': roof, 'side': Pix(W, 1, 'wine', 2), 'left': Pix(D, 1, 'wine', 3), 'right': Pix(D, 1, 'wine', 1), 'bottom': Pix(W, D, 'plum', 0)}))
    out.append(box((-36, H - 3, 3), (36, H + 6, 5), {'front': sign, 'back': Pix(W, 9, 'wine', 1), 'left': Pix(2, 9, 'wine', 3), 'right': Pix(2, 9, 'wine', 2), 'ends': Pix(W, 2, 'cream', 3)}))
    out += cut(big, -36, H + 6, 5, 5.6, edge=(0, 0, 0, 0), glow=True)
    for x in list(range(-33, -12, 5)) + list(range(13, 34, 5)):
        out.append(box((x - 1, H + 0.5, 5), (x + 1, H + 2.5, 6.4), {'all': Pix.art(['lw', 'ol'], {'w': ('fire', 4), 'l': ('fire', 3), 'o': ('fire', 2)}), 'left': Pix(1, 2, 'fire', 3), 'right': Pix(1, 2, 'fire', 2)}, glow=True))
    # the curtain: gathered to both sides on its rail
    out.append(rod((-33, H - 4, 1), (33, H - 4, 1), 1, lambda w, n: Pix(w, n, 'brass', 4), hint=(0, 1, 0)))
    for s in (-1, 1):
        n = 13
        c = Pix(n, 44, 'punch', 2)
        for x in range(n):
            c.t[:, x] = (3, 2, 1, 1, 2)[x % 5]
        for y in range(44):
            for x in range(n):
                if x > 7 + 5 * abs(np.cos(min(1.57, y * 0.045))) or y > 30 and x > 8 + (y - 30) * 0.2:
                    c.r[y, x] = -1
        c.t[26:29] -= 0
        c.rect(0, 27, 9, 2, 'brass', 4).rect(0, 28, 9, 1, 'brass', 2)
        c.r[27:29][c.r[27:29] < 0] = -1
        c = c if s < 0 else c.flip()
        out += cut(c, -33 if s < 0 else 33 - n, H - 4.5, 0, 2, edge=(0, -1, 0, -1))
    return out


def bandonly():
    """The sign over the band's door: BAND ONLY, cream on red enamel, a brass frame, its screws, a chip gone to rust."""
    p = Pix(40, 9, 'wine', 3)
    p.rect(0, 0, 40, 1, 'brass', 5).rect(0, 8, 40, 1, 'brass', 2)
    p.rect(0, 1, 1, 7, 'brass', 4).rect(39, 1, 1, 7, 'brass', 2)
    p.rect(1, 1, 38, 1, 'wine', 1).rect(1, 7, 38, 1, 'wine', 2)
    write(p, 'BAND ONLY', 2, 3, 'wine', 1)
    write(p, 'BAND ONLY', 2, 2, 'cream', 5)
    for x, y in ((38, 5), (37, 7), (38, 7), (38, 6), (36, 7)):
        p.put(x, y, 'crust', 1)
    side = Pix(1, 9, 'brass', 3)
    out = [box((-20, 0, 0), (20, 9, 1), {'front': p, 'back': Pix(40, 9, 'iron', 2), 'left': side, 'right': side, 'ends': Pix(40, 1, 'brass', 4)})]
    for x in (-18.5, 17.5):
        out.append(box((x, 9, 0), (x + 1, 11, 1), {'all': Pix.art(['o', 'x'], {'o': ('iron', 5), 'x': ('iron', 3)}), 'ends': Pix(1, 1, 'iron', 4)}))
    return out


DOOR_W, DOOR_H = 56, 80


def door():
    """One of the two doors: hinged on its left edge at the origin, 56 across, 80 up, 3 thick: planks of oak in a frame, a round window lit from inside,
    a brass bar rubbed bright in the middle, a kicked plate, three iron hinges with their nails."""
    p = Pix(DOOR_W, DOOR_H, 'oak', 3)
    for k in range(6, 50, 11):
        g = grain(11, DOOR_H, 'oak', 3 - (k // 11) % 2 * 0.6, k)
        p.over(g, k, 0)
        p.rect(k, 0, 1, DOOR_H, 'oak', 1).rect(k + 1, 0, 1, DOOR_H, 'oak', 4)
    p.over(grain(6, DOOR_H, 'oak', 4, 3), 0, 0).over(grain(6, DOOR_H, 'oak', 4, 4), 50, 0)
    for y, h in ((0, 6), (40, 6), (73, 7)):
        p.over(grain(44, h, 'oak', 4, y + 5, True), 6, y)
        p.rect(6, y + h, 44, 1, 'oak', 0) if y + h < DOOR_H else None
        p.rect(6, y, 44, 1, 'oak', 5)
        for x in (3, 52):
            p.put(x, y + 3, 'iron', 5).put(x + 1, y + 4, 'iron', 1)
    p.rect(5, 6, 1, 67, 'oak', 2).rect(50, 6, 1, 67, 'oak', 5)
    p.rect(0, 0, 1, DOOR_H, 'oak', 5).rect(55, 0, 1, DOOR_H, 'oak', 1)
    # the window: brass rim with its bolts, four panes, somebody's shadow in one
    for y in range(9, 37):
        for x in range(14, 43):
            q, a = np.hypot(x - 28, y - 22.5), np.degrees(np.arctan2(y - 22.5, x - 28)) % 45
            if q < 13.2:
                p.put(x, y, 'oak', 0)
            if q < 12.4:
                p.put(x, y, 'brass', 5 if x + y < 46 else 2 if x + y > 58 else 3)
                if 11 < q and a < 6:
                    p.put(x, y, 'brass', 6)
            if q < 10.2:
                p.put(x, y, 'fire', 2 + (y < 19) + ((x - y) % 17 in (0, 1)) * 1 - (y > 27))
                if x in (27, 28) or y in (22, 23):
                    p.put(x, y, 'brass', 1 if x == 28 or y == 23 else 3)
    # the bar, bright where hands go
    p.rect(8, 51, 40, 1, 'oak', 0)
    for y, t in ((47, 5), (48, 4), (49, 3), (50, 2)):
        p.rect(8, y, 40, 1, 'brass', t)
        p.add(18, y, 1, 20)
    for x in (8, 45):
        p.rect(x, 45, 3, 7, 'brass', 3).rect(x, 45, 3, 1, 'brass', 5)
    p.rect(8, 64, 40, 8, 'brass', 2).rect(8, 64, 40, 1, 'brass', 4)
    for x, y in ((14, 67), (15, 68), (16, 68), (30, 66), (31, 67), (40, 69), (41, 69), (22, 70)):
        p.put(x, y, 'brass', 0)
    for x in (9, 46):
        p.put(x, 65, 'brass', 5).put(x, 70, 'brass', 5)
    for y in (12, 56):                                       # the straps of its hinges
        p.rect(0, y, 14, 3, 'iron', 3).rect(0, y, 14, 1, 'iron', 5).put(14, y + 1, 'iron', 3)
        for x in (3, 8, 12):
            p.put(x, y + 1, 'iron', 5)
    side = grain(3, DOOR_H, 'oak', 2, 1)
    out = [box((0, 0, -1.5), (DOOR_W, DOOR_H, 1.5), {'front': p, 'back': p.flip(), 'left': side, 'right': side, 'top': grain(56, 3, 'oak', 3, 2, True), 'bottom': grain(56, 3, 'oak', 1, 2, True)})]
    bar = Pix(40, 2, 'brass', 4)
    bar.add(10, 0, 1, 20).add(0, 1, -2, 40)
    for z0, z1 in ((2.5, 4), (-4, -2.5)):
        out.append(box((8, 31, z0), (48, 33, z1), {'side': bar, 'left': Pix(1, 2, 'brass', 4), 'right': Pix(1, 2, 'brass', 3), 'ends': Pix(40, 1, 'brass', 5)}))
        for x in (9, 45):
            out.append(box((x, 31, min(abs(z0), abs(z1)) * np.sign(z0) - (1 if z0 > 0 else 0)), (x + 2, 33, min(abs(z0), abs(z1)) * np.sign(z0) + (0 if z0 > 0 else 1)), {'all': Pix(2, 2, 'brass', 3), 'left': Pix(1, 2, 'brass', 3), 'right': Pix(1, 2, 'brass', 2)}))
    return out


# ------------------------------------------------------------------ the rope

def stanchion():
    """A brass post on a heavy foot, 15 up, a collar with its hook's ring, a ball on top."""
    foot = disc(7, 'brass', 4)
    for y in range(7):
        for x in range(7):
            if foot.on[y, x]:
                foot.t[y, x] = 3 + (x + y < 5) - (x + y > 8) + (1 if np.hypot(x - 3, y - 3) < 1.5 else 0)
    out = cut(foot, -3.5, 3.5, 0, 1, tr=[FLAT()], edge=(0, -1, 0, -1))
    post = Pix(2, 11, 'brass', 3)
    post.t[:, 0] = 5
    for y in (1, 5, 8):
        post.add(0, y, -1, 2)
    dark = post.copy()
    dark.t -= 1
    out.append(box((-1.5, 1, -1.5), (1.5, 2, 1.5), {'side': Pix(3, 1, 'brass', 4), 'top': Pix(3, 3, 'brass', 4)}))
    out.append(box((-1, 2, -1), (1, 13, 1), {'front': post, 'left': post, 'right': dark, 'back': dark}))
    out.append(box((-1.5, 12, -1.5), (1.5, 13, 1.5), {'side': Pix.art(['wox'], {'w': ('brass', 6), 'o': ('brass', 4), 'x': ('brass', 2)}), 'ends': Pix(3, 3, 'brass', 3)}))
    ball = Pix.art(['wox', 'oxx'], {'w': ('brass', 6), 'o': ('brass', 5), 'x': ('brass', 3)})
    out.append(box((-1.5, 13.4, -1.5), (1.5, 15.4, 1.5), {'side': ball, 'ends': Pix.art(['woo', 'oox', 'oxx'], {'w': ('brass', 6), 'o': ('brass', 5), 'x': ('brass', 4)})}))
    return out


ROPE_LEN = 100      # px between the two posts' hooks (OfrendaScript: the posts 100/16 blocks apart)


def rope():
    """The velvet rope from one post's hook (the origin, 13 px up) to the other's (+x), sagging 7 in the middle: twisted, its strands lit one after another; a
    brass clip at each end."""
    pts = [(x, 13 - 28 * (x / ROPE_LEN) * (1 - x / ROPE_LEN), 0.0) for x in np.linspace(2, ROPE_LEN - 2, 13)]
    out = []
    for k, (a, b) in enumerate(zip(pts, pts[1:])):
        def twist(w, n, k=k):
            p = Pix(w, n, 'wine', 3)
            for y in range(n):
                for x in range(w):
                    p.t[y, x] = (4, 5, 3, 2)[(y + 2 * x + k * 8) % 4]
            return p
        out.append(rod(a, b, 2, twist, hint=(0, 0, 1)))
    for x, s in ((0, 1), (ROPE_LEN, -1)):
        out.append(rod((x, 13, 0), (x + 3 * s, 12.3, 0), 2.4, lambda w, n: Pix.art(['ww', 'oo', 'xx'][:n] if n <= 3 else ['ww'] * n, {'w': ('brass', 5), 'o': ('brass', 4), 'x': ('brass', 3)})))
    return out


# ------------------------------------------------------------------ the pole, the keyboard, the frame

def pole():
    """The power pole, 168 up, drawn at the size it stands (1.5 of the mesh): a tarred trunk with its rungs, two braces under the arm, green glass pots, the
    grey can that sparks."""
    out = []
    for y0, y1, w in ((0, 60, 9), (60, 120, 8), (120, 168, 7)):
        f = grain(w, y1 - y0, 'pine', 3, y0)
        g = grain(w, y1 - y0, 'pine', 2, y0 + 1)
        if y0 == 0:
            for a in (f, g):
                a.t[52:] -= 2                                # damp at the foot
            f.rect(2, 20, 5, 6, 'steel', 4).rect(3, 22, 3, 2, 'black', 1)      # its number
        out.append(box((-w / 2, y0, -w / 2), (w / 2, y1, w / 2), {'front': f, 'left': f, 'right': g, 'back': g, 'top': Pix(w, w, 'pine', 4)}))
    for i, y in enumerate(range(24, 140, 9)):
        s = 1 if i % 2 else -1
        out.append(box((min(3.5 * s, 7.5 * s), y, -0.5), (max(3.5 * s, 7.5 * s), y + 1, 0.5), {'side': Pix(4, 1, 'iron', 5), 'left': Pix(1, 1, 'iron', 5), 'right': Pix(1, 1, 'iron', 3), 'ends': Pix(4, 1, 'iron', 4)}))
    out.append(wood((-39, 144, 3), (39, 150, 8), 'pine', 4, 3))
    for s in (-1, 1):
        out.append(rod((3 * s, 128, 5.5), (24 * s, 144, 5.5), 3, lambda w, n: grain(w, n, 'pine', 3, 4)))
    pot = lambda i: Pix.art(['oo', 'xx', 'oo'], {'o': ('teal', 2 + (i in (0, 7)) - (i in (3, 4, 5))), 'x': ('teal', 1)})  # noqa: E731
    for x in (-34, -14, 14, 34):
        out += tube(pot, 2.41, 152, at=(x, 5.5), cap=disc(5, 'teal', 3)) + [box((x - 1, 150, 4.5), (x + 1, 152, 6.5), {'side': Pix(2, 2, 'iron', 4)})]
        out.append(box((x - 1, 155, 4.5), (x + 1, 156, 6.5), {'side': Pix(2, 1, 'teal', 3), 'top': Pix(2, 2, 'teal', 3)}))

    def can(i):
        p = Pix(7, 24, 'steel', 3 + (1, 0, 0, -1, -1, -1, 0, 1)[i])
        p.rect(0, 0, 7, 1, 'steel', 5).rect(0, 22, 7, 2, 'steel', 2).rect(0, 6, 7, 1, 'steel', 2)
        p.t[:, 0] += 1
        if i in (0, 1):
            p.rect(2, 10, 3, 4, 'fire', 2).put(3, 11, 'black', 0).put(3, 12, 'black', 0)
        p.rect(5, 15, 1, 6, 'crust', 1)                      # rust, running
        return p
    out += tube(can, 8.45, 104, at=(0, 13), cap=disc(17, 'steel', 4), floor=disc(17, 'steel', 1))
    for x in (-4, 3):
        out.append(box((x, 128, 12), (x + 2, 133, 14), {'side': Pix.art(['oo', 'xx', 'oo', 'xx', 'oo'], {'o': ('crust', 3), 'x': ('crust', 1)}), 'top': Pix(2, 2, 'steel', 5)}))
    out.append(box((-3, 110, 3.5), (3, 113, 6), {'side': Pix(6, 3, 'iron', 3), 'left': Pix(3, 3, 'iron', 3), 'right': Pix(3, 3, 'iron', 2), 'ends': Pix(6, 3, 'iron', 4)}))
    return out


def phone():
    """melvin's keyboard, drawn at the size it is held (0.42 of the mesh): eight across, three rows of keys, one of them red."""
    top = Pix.art(['kckckckc', 'ckckckck', 'krkccckk'], {'k': ('black', 3), 'c': ('steel', 5), 'r': ('punch', 3)})
    return [box((-4, -1, -1.5), (4, 0, 1.5), {'top': top, 'side': Pix(8, 1, 'black', 4), 'left': Pix(3, 1, 'black', 4), 'right': Pix(3, 1, 'black', 2), 'bottom': Pix(8, 3, 'black', 1)})]


def photoframe():
    """The last picture's frame, sixteen by nine: 64 x 36 px clear inside (the middle at the origin), a gilt frame 6 wide round it, worn to the red under the
    gold, a marigold at each corner, a plate for its name at the foot."""
    w, h, b = 76, 48, 6
    p = Pix(w, h)
    for y in range(h):
        for x in range(w):
            d = min(x, y, w - 1 - x, h - 1 - y)
            if d < b:
                lit = d == min(x, y)
                p.put(x, y, 'brass', (4, 5, 3, 2, 4, 1)[d] + (0 if lit else -1))
                if d == 2 and (x if d in (y, h - 1 - y) else y) % 4 == 1:
                    p.put(x, y, 'brass', 5)
                if (x * 7 + y * 11) % 53 == 0 and d in (0, 1):
                    p.put(x, y, 'wine', 3)
    out = cut(p, -w / 2, h / 2, -1.5, 1.5, edge=(1, -1, 0, -1))
    fl = disc(7, 'fire', 1)                                  # a marigold: rings of petals, each a tone up on the lit side
    for y in range(7):
        for x in range(7):
            if fl.on[y, x]:
                q, a = np.hypot(x - 3, y - 3), np.degrees(np.arctan2(y - 3, x - 3)) % 60
                fl.t[y, x] = (2 if a < 30 else 1) if q > 2.2 else (1 if a < 30 else 2) if q > 1.2 else 0
                if q > 2.2 and x + y < 4:
                    fl.t[y, x] += 1
    fl.put(3, 3, 'crust', 1)
    for sx in (-1, 1):
        for sy in (-1, 1):
            out += cut(fl, sx * 35 - 3.5, sy * 21 + 3.5, 1.5, 3)
    name = Pix(22, 5, 'brass', 4).bevel(1, 1)
    for x in range(3, 19):
        if x % 4 != 2:
            name.put(x, 2, 'brass', 1)
    return out + cut(name, -11, -18.5, 1.5, 2.5)


def clean(w, d, ramp='steel', tone=6):
    """A dish licked clean: the tongue's one long shine across the well, a drop, a star of light on the rim."""
    p = Pix(w, d)
    for y in range(d):
        for x in range(w):
            q = np.hypot((x - (w - 1) / 2) / (w / 2), (y - (d - 1) / 2) / (d / 2))
            if q <= 1.02:
                p.put(x, y, ramp, tone - (q < 0.78) - (0.78 < q < 0.92 and x + y > (w + d) / 2))
                if q < 0.74 and (x - y + (d - w) // 2) in (-3, -2, 1):
                    p.put(x, y, 'glass', 4 if (x - y + (d - w) // 2) != 1 else 3)
    p.put(w - 4, d - 4, 'glass', 3)
    return cut(p, -w / 2, d / 2, 0, 1, tr=[FLAT()], edge=(0, -1, -1, -2))


def buffet_empty():
    """The same buffet after the worm."""
    return buffet(False)


def bigplate_empty():
    """The great platter (the roast's and the salad's), licked clean."""
    return clean(18, 14)


def keg():
    """Tremorzilla's drink: a whole barrel with its head knocked out, twenty-one across the belly and twenty-four high, hooped, full to the lip and foaming over it;
    a slice of orange on the rim the size of a wheel, a paper parasol."""
    out = []
    for y0, h, a, k in ((0, 4, 9.2, 0), (4, 5, 10.1, 1), (9, 6, 10.6, 2), (15, 5, 10.1, 3), (20, 4, 9.2, 4)):
        def stave(i, h=h, k=k):
            p = V.bark(8, h, 4 - (i % 2 == 0), i * 7 + k)
            p.t[:, 0] = 2
            p.t[:, 4] = 1
            if k in (0, 4):
                r = 1 if k == 0 else h - 3
                p.rect(0, r, 8, 1, 'iron', 5 if i in (0, 7, 1) else 4).rect(0, r + 1, 8, 1, 'iron', 2)
            if k in (1, 3):
                r = h - 2 if k == 3 else 0
                p.rect(0, r, 8, 1, 'iron', 5 if i in (0, 7, 1) else 4).rect(0, r + 1, 8, 1, 'iron', 2)
                p.put(3 if i % 2 else 6, r, 'iron', 5)
            if k == 4 and i % 2 == 0:
                p.put(5, 0, 'oak', 5)
            return p
        out += tube(stave, a, y0, floor=disc(18, 'oak', 1) if k == 0 else None)
    # chalked on the belly: how strong it is
    mark = Pix.art(['#.#.#.#', '.#...#.', '#.#.#.#'], {'#': ('cream', 4)})
    out.append(part((-3.5, 10.5, 10.68), (3.5, 13.5, 10.68), {'front': mark.img()}))
    # the drink: a finger under the rim, and foam risen over it in lumps
    top = disc(18, 'ale', 3)
    for y in range(18):
        for x in range(18):
            if top.on[y, x]:
                r = np.hypot(x - 8.5, y - 8.5)
                if r > 5.6 + 1.3 * np.sin(np.arctan2(y - 8.5, x - 8.5) * 5 + 1):
                    top.put(x, y, 'foam', 3 + (x + y < 15) - ((x * 5 + y * 3) % 7 == 0))
                elif (x * 3 + y * 7) % 11 == 0:
                    top.put(x, y, 'ale', 4)
    out.append(part((-9, 23.2, -9), (9, 23.2, 9), {'top': top.img()}))
    rng = np.random.default_rng(3)
    for k in range(11):
        a = np.radians(k * 360 / 11 + 8)
        w, h = (4, 3) if k % 3 else (5, 4)
        f = Pix(w, h, 'foam', 3)
        f.add(0, 0, 1, w).add(0, h - 1, -1, w)
        c = Pix(w, w, 'foam', 4)
        c.put(int(rng.integers(0, w)), int(rng.integers(0, w)), 'foam', 3)
        r = 7.4 + 0.5 * (k % 2)
        out.append(box((-w / 2, 0, -w / 2), (w / 2, h, w / 2), {'side': f, 'top': c}, tr=[((0, 0, 0), (0, 25 * k, 0)), ]))
        out[-1:] = moved(out[-1:], (r * np.cos(a), 22.6 - 0.6 * (k % 2), r * np.sin(a)))
    for a, n in ((40, 8), (78, 5), (200, 7), (300, 9)):      # and down the outside
        d = Pix(2, n, 'foam', 3)
        d.add(0, 0, 1, 1, n)
        d.r[n - 1, 1] = -1
        out.append(box((-1, 23.5 - n, 9.6), (1, 23.5, 10.9), {'side': d, 'top': Pix(2, 1, 'foam', 4)}, tr=[((0, 0, 0), (0, a, 0))]))
    # the orange: a wheel of it, cut to sit on the rim
    o = disc(11, 'fire', 1)
    for y in range(11):
        for x in range(11):
            r, an = np.hypot(x - 5, y - 5), np.degrees(np.arctan2(y - 5, x - 5)) % 60
            if o.on[y, x] and r < 4.6:
                o.put(x, y, 'fire', 3 if r > 3.8 or r < 0.8 or an < 14 else 2)
    for y in range(8, 11):
        o.r[y, 5] = -1
    out += moved(turned(cut(o, -5.5, 5.5, -0.8, 0.8), ((0, 0, 0), (0, 0, -14)), ((0, 0, 0), (0, 62, 0))), (-6.6, 27, 5.6))
    # the parasol
    out.append(rod((4.5, 22, -4), (7.2, 33, -6), 0.7, lambda w, n: Pix(w, n, 'straw', 4)))
    for i in range(8):
        w = Pix.art(['..#..', '.###.', '.###.', '#####'], {'#': ('punch' if i % 2 else 'cream', 3 if i % 2 else 5)})
        w.add(0, 3, -1, 5)
        out.append(dict(part((-2.4, -3.6, 0), (2.4, 0.4, 0), {'front': w.img()}, tr=[((0, 0.4, 0), (-58, 0, 0)), ((0, 0, 0), (0, 45 * i, 0)), ((0, 0, 0), (-10, 0, -14))]), double=True))
        out[-1:] = moved(out[-1:], (7.3, 33.4, -6.1))
    return out


def straw_big():
    """The straw for it: 2.4 thick, striped round like a barber's pole, 54 up, the ribs of its bend, then 29 toward +z to his mouth (as straw)."""
    def stripe(n, off, dt):
        p = Pix(2, n)
        for y in range(n):
            for x in range(2):
                red = (y + off + x) % 9 < 4
                p.put(x, y, 'punch' if red else 'cream', (2 if red else 4) + dt + (x == 0))
        return p

    def pipe(n, tr=()):
        s = {f: stripe(n, 2 * i, dt) for i, (f, dt) in enumerate((('front', 0), ('right', -1), ('back', -1), ('left', 0)))}
        return box((-1.2, 0, -1.2), (1.2, n, 1.2), {**s, 'top': Pix.art(['ww', 'wk'], {'w': ('cream', 5), 'k': ('punch', 0)}), 'bottom': Pix(2, 2, 'cream', 3)}, tr=tr)
    out = [pipe(54)]
    y, z = 54.0, 0.0
    for i, a in enumerate((6, 22, 40, 58, 76)):              # ribs, each a little further over
        w = 1.75 if i % 2 == 0 else 1.3
        q = Pix(3, 2, 'cream', 5 if i % 2 == 0 else 3)
        q.add(0, 1, -1, 3)
        out += moved([box((-w, -0.4, -w), (w, 1.5, w), {'side': q, 'ends': Pix(3, 3, 'cream', 5)}, tr=[((0, 0, 0), (a, 0, 0))])], (0, y, z))
        y, z = y + 1.25 * np.cos(np.radians(a)), z + 1.25 * np.sin(np.radians(a))
    out += moved([pipe(26, [((0, 0, 0), (84, 0, 0))])], (0, y, z))
    return out


def mallet():
    """A xylophone's mallet for a kobold's fist, thirteen long, along +y from the grip: a stick, a wound red ball."""
    side = Pix.art(['oxx', 'xox', 'xxd'], {'o': ('punch', 4), 'x': ('punch', 2), 'd': ('punch', 1)})
    out = [box((-0.5, -2, -0.5), (0.5, 9, 0.5), {'side': grain(1, 11, 'maple', 4, 1), 'ends': Pix(1, 1, 'maple', 5)}),
           box((-0.7, -2, -0.7), (0.7, 1, 0.7), {'side': Pix(1, 3, 'punch', 1), 'ends': Pix(1, 1, 'punch', 2)}),
           box((-1.5, 9, -1.5), (1.5, 12, 1.5), {'side': side, 'top': Pix(3, 3, 'punch', 3), 'bottom': Pix(3, 3, 'punch', 1)})]
    for f, t in (((-1.9, 9.6, -0.9), (1.9, 11.4, 0.9)), ((-0.9, 9.6, -1.9), (0.9, 11.4, 1.9)), ((-0.9, 8.6, -0.9), (0.9, 12.4, 0.9))):
        out.append(box(f, t, {'side': Pix(2, 2, 'punch', 3), 'top': Pix(2, 2, 'punch', 4), 'bottom': Pix(2, 2, 'punch', 1)}))
    return out


def splat():
    """All of it, back again: a low gravy heap thirty across; a drumstick, half the bird, leaves, tomatoes, a taco, a dish on its edge, a whole fork stood up in it, and
    a boot nobody remembers serving."""
    rng = np.random.default_rng(11)

    def pool(w, d, ramp, tone, seed):
        p = Pix(w, d)
        for y in range(d):
            for x in range(w):
                a = np.arctan2(y - (d - 1) / 2, x - (w - 1) / 2)
                q = np.hypot((x - (w - 1) / 2) / (w / 2), (y - (d - 1) / 2) / (d / 2))
                if q < 0.84 + 0.13 * np.sin(a * 5 + seed) + 0.06 * np.sin(a * 11 + seed * 2):
                    p.put(x, y, ramp, tone + ((x * 5 + y * 7 + seed) % 13 == 0) - ((x * 3 + y * 11) % 17 == 0))
        return p.bevel(1, 1)
    out = cut(pool(30, 26, 'crust', 2, 1), -15, 13, 0, 0.8, tr=[FLAT()], edge=(0, -1, 0, -1))
    out += moved(cut(pool(21, 18, 'crust', 3, 3), -10.5, 9, 0, 1.6, tr=[FLAT()], edge=(0, -1, 0, -1)), (1, 0.8, 0))
    out += moved(cut(pool(13, 11, 'straw', 3, 5), -6.5, 5.5, 0, 1.8, tr=[FLAT()], edge=(0, -1, 0, -1)), (0, 2.4, -1))
    leaf = Pix.art(['..##..', '.####.', '######', '######', '.####.', '..##..'], {'#': ('leaf', 2)}).bevel(1, 1)
    leaf.rect(2, 1, 1, 5, 'leaf', 3)
    for x, y, z, rx, yaw in ((-8, 1.4, 5, 10, 30), (7.5, 2, 6, -20, 100), (-3, 4.2, 1.5, 24, -50), (9.5, 1, -7, 12, 200), (-11, 0.8, -4, 6, 160), (3, 4, -4.5, -30, 20)):
        out += moved(turned(cut(leaf, -3, 3, 0, 0.8, tr=[FLAT()]), ((0, 0, 0), (rx, yaw, 0))), (x, y, z))
    tom = {'side': Pix.art(['oxx', 'xxx', 'xxd'], {'o': ('punch', 4), 'x': ('punch', 2), 'd': ('punch', 1)}), 'top': Pix.art(['oxx', 'xgx', 'xxx'], {'o': ('punch', 4), 'x': ('punch', 3), 'g': ('leaf', 1)})}
    for x, y, z in ((5.5, 3, 3.6), (-6.4, 2.2, -5), (11.5, 1.4, 1)):
        out.append(box((x - 1.5, y - 1, z - 1.5), (x + 1.5, y + 2, z + 1.5), tom, tr=[((x, y, z), (14, 40 * x, 11))]))
    # half the bird, a bite the shape of a mouth out of it; its leg
    out += moved(turned([q for q in roast()[-14:]], ((0, 4, 0), (18, 0, 26))), (0.5, 2.4, -1.5))
    # a taco, whole
    out += moved(turned(taco(), ((0, 0, 0), (0, -35, 0)), ((0, 0, 0), (0, 0, 12))), (-6.8, 2.2, 2.4))
    # a dish on its edge
    out += moved(turned(clean(11, 11), ((0, 0, 0), (62, 0, 0)), ((0, 0, 0), (0, 28, 0))), (7.6, 4.8, -4.4))
    # the fork, stood up in it
    fork = Pix.art(['#.#.#', '#.#.#', '#.#.#', '#####', '.###.', '..#..', '..#..', '..#..', '..#..', '..#..', '..#..', '.##..', '.##..'], {'#': ('steel', 5)}).bevel(1, 1)
    out += moved(turned(cut(fork, -2.5, 13, -0.5, 0.5), ((0, 0, 0), (0, 0, 16)), ((0, 0, 0), (0, -14, 0))), (-2.6, 2.6, 2.6))
    # the boot: heel in the gravy, its sole to the room, one lace undone
    sole, hide = lambda w, h: Pix(w, h, 'black', 2), lambda w, h, t=3: grain(w, h, 'oak', t, w * h)
    top = Pix(5, 5, 'oak', 4)
    top.rect(1, 1, 3, 3, 'black', 0)
    lace = hide(5, 7, 4)
    for y in (1, 3, 5):
        lace.rect(1, y, 3, 1, 'straw', 4)
    boot = [box((-2.5, 1, -4.5), (2.5, 9, 0.5), {'front': lace, 'back': hide(5, 7, 2), 'left': hide(5, 7), 'right': hide(5, 7, 2), 'top': top}),
            box((-2.5, 1, 0.5), (2.5, 4.4, 5.5), {'front': hide(5, 3, 4), 'left': hide(5, 3), 'right': hide(5, 3, 2), 'top': hide(5, 5, 5)}),
            box((-2.8, 0, -4.8), (2.8, 1, 5.9), {'side': sole(5, 1), 'left': sole(11, 1), 'right': sole(11, 1), 'bottom': Pix(5, 11, 'black', 3), 'top': sole(5, 11)}),
            box((-2.8, 8.6, -4.8), (2.8, 9.4, 0.8), {'side': Pix(5, 1, 'oak', 5), 'top': top})]
    out += moved(turned(boot, ((0, 0, 0), (-24, 0, 0)), ((0, 0, 0), (0, 38, 0)), ((0, 0, 0), (0, 0, -14))), (6.4, 2.8, 8))
    for x, z in ((-13.4, 8.5), (13, 9.6), (14.6, -2.8), (-9, -11)):      # it went some way
        out += moved(cut(pool(4, 4, 'crust', 3, int(rng.integers(9))), -2, 2, 0, 0.7, tr=[FLAT()]), (x, 0, z))
    return out


def iou():
    """A slip off a pad, eleven by seven, upright on its foot, its writing toward +z: IOU, a line under it, his mark; one corner turned."""
    f = Pix.art(['ppppppppppp',
                 'pkpkkkpkpkp',
                 'pkpkpkpkpkp',
                 'pkpkpkpkpkp',
                 'pkpkkkpkkkp',
                 'ppppppppppp',
                 'priippiipic'], {'p': ('paper', 5), 'k': ('black', 1), 'i': ('paper', 1), 'r': ('red', 3), 'c': ('paper', 2)})
    b = Pix(11, 7, 'paper', 3)
    b.add(0, 0, 1, 11)
    return [part((-5.5, 0, 0.06), (5.5, 7, 0.06), {'front': f.img()}), part((-5.5, 0, -0.06), (5.5, 7, -0.06), {'back': b.img()})]


def sweat():
    """One fat drop, two across, its middle at the origin: pale blue, a white light on it."""
    d = Pix.art(['..o..', '.oo..', '.owb.', 'owobd', 'oobbd', '.bdd.'], {'o': ('soul', 4), 'w': ('soul', 5), 'b': ('soul', 3), 'd': ('soul', 2)})
    out = cut(d, -2.5, 3, -1, 1, edge=(0, -1, 0, -1), glow=True)
    m = Pix.art(['oob', 'obb', 'bbd'], {'o': ('soul', 4), 'b': ('soul', 3), 'd': ('soul', 2)})
    out.append(box((-1.5, -2.4, -1.7), (1.5, 0.6, 1.7), {'side': m, 'top': Pix(3, 3, 'soul', 4), 'bottom': Pix(3, 3, 'soul', 2)}, glow=True))
    return out


# ------------------------------------------------------------------ (2026-12-22, draft 5) the cake; the coats

def _icing(w, h, seed, ramp='cream', drip=True):
    """A side of the cake: icing over sponge, run down in fingers of different lengths, a line of jam in the middle."""
    p = Pix(w, h, 'crust', 4)
    p.rect(0, h // 2, w, 1, 'punch', 2)
    for x in range(w):
        n = 2 + int(2.2 + 1.6 * np.sin(x * 0.9 + seed) + 1.2 * np.sin(x * 2.3 + seed * 2)) if drip else h
        p.rect(x, 0, 1, min(h, max(2, n)), ramp, 5)
        p.put(x, min(h, max(2, n)) - 1, ramp, 3)
    return p.add(0, 0, 0, w)


def _tier(x0, x1, z0, z1, y0, y1, seed, ramp='cream'):
    w, d, h = int(x1 - x0), int(z1 - z0), int(y1 - y0)
    top = Pix(w, d, ramp, 5)
    for k in range(w * d // 9):
        top.put((k * 7 + seed) % w, (k * 5 + seed * 3) % d, ('punch', 'leaf', 'soul', 'straw')[k % 4], 3)
    f = lambda n, s, dt=0: (lambda q: q.add(0, 0, dt, q.t.shape[1], q.t.shape[0]) if dt else q)(_icing(n, h, s, ramp))  # noqa: E731
    return box((x0, y0, z0), (x1, y1, z1), {'front': f(w, seed), 'back': f(w, seed + 1, -1), 'left': f(d, seed + 2), 'right': f(d, seed + 3, -1), 'top': top, 'bottom': Pix(w, d, 'crust', 2)})


def _candle(x, y, z, ramp):
    f = Pix.art(['.o.', 'olo', '.w.'], {'o': ('fire', 1), 'l': ('fire', 3), 'w': ('fire', 4)})
    out = [box((x - 0.5, y, z - 0.5), (x + 0.5, y + 4, z + 0.5), {'side': Pix.art(['a', 'b', 'a', 'b'], {'a': (ramp, 3), 'b': ('cream', 5)}), 'top': Pix(1, 1, 'cream', 5)})]
    for t in (45, 135):
        out += moved([dict(part((-1.5, 4, 0), (1.5, 7, 0), {'front': f.img(0, True)}, tr=[((0, 0, 0), (0, t, 0))]), double=True)], (x, y, z))
    return out


def cake():
    """The cake: thirty across and two tiers, iced and dripping, sprinkled, cherries round it, seven candles. (cake_slice: an eighth of it, for when it has been cut.)"""
    out = dish(34, 24)
    out.append(_tier(-15, 15, -10, 10, 1, 11, 1))
    out.append(_tier(-9, 9, -6, 6, 11, 19, 5, 'rose'))
    ball = {'side': Pix.art(['ox', 'xd'], {'o': ('punch', 4), 'x': ('punch', 2), 'd': ('punch', 1)}), 'top': Pix(2, 2, 'punch', 3)}
    for i in range(8):
        x, z = -12.5 + 25 * (i % 4) / 3, (-8, 8)[i // 4]
        out.append(box((x - 1, 11, z - 1), (x + 1, 13, z + 1), ball))
    for i in range(7):
        out += _candle(-6 + 2 * i, 19, (-2, 2)[i % 2], ('punch', 'leaf', 'soul')[i % 3])
    return out


def cake_slice():
    """An eighth of the cake, stood as it was: 3.75 wide, the cut side all sponge and jam; its icing on top. Its middle at the origin."""
    out = [_tier(-1.875, 1.875, -10, 10, 0, 10, 2)]
    cutside = Pix(20, 10, 'crust', 4)
    for y in (3, 7):
        cutside.rect(0, y, 20, 1, 'punch', 3)
    cutside.rect(0, 0, 20, 2, 'cream', 5)
    for k in range(18):
        cutside.put((k * 7) % 20, 2 + (k * 3) % 8, 'crust', 3)
    for s in (-1, 1):
        out.append(part((1.9 * s, 0, -10), (1.9 * s, 10, 10), {'right' if s > 0 else 'left': cutside.img()}))
    return out


def cake_slice_top():
    """One of the four in the middle: a piece of the upper tier still on it."""
    out = cake_slice()
    out.append(_tier(-1.875, 1.875, -6, 6, 10, 18, 5, 'rose'))
    cutside = Pix(12, 8, 'crust', 4)
    cutside.rect(0, 0, 12, 2, 'rose', 4).rect(0, 5, 12, 1, 'punch', 3)
    for sd in (-1, 1):
        out.append(part((1.9 * sd, 10, -6), (1.9 * sd, 18, 6), {'right' if sd > 0 else 'left': cutside.img()}))
    return out


def cake_plate():
    """A slice on its side on a plate, a cherry on it: for whoever is handed one."""
    out = dish(11, 11)
    side = Pix.art(['ccccccc.', 'sssssscc', 'jjjjjjjc', 'ssssssss', 'ssssssss'], {'c': ('cream', 5), 's': ('crust', 4), 'j': ('punch', 3)})
    out.append(box((-4, 1, -1.8), (4, 6, 1.8), {'front': side, 'back': side, 'left': Pix(4, 5, 'crust', 4), 'right': Pix(4, 5, 'cream', 4), 'top': Pix(8, 4, 'cream', 5), 'bottom': Pix(8, 4, 'crust', 2)}))
    out.append(box((-3, 6, -1), (-1, 8, 1), {'side': Pix.art(['ox', 'xd'], {'o': ('punch', 4), 'x': ('punch', 2), 'd': ('punch', 1)}), 'top': Pix(2, 2, 'punch', 3)}))
    return out


def coats():
    """The coat check: a counter forty across and nineteen high with a hatch in it, a rail of coats behind it, tickets on nails, the sign over the lot."""
    out = [box((-20, 0, -3), (20, 17, 3), {'front': wood_panels(40, 17), 'back': Pix(40, 17, 'oak', 2), 'left': grain(6, 17, 'oak', 3, 1), 'right': grain(6, 17, 'oak', 2, 2)}),
           box((-21.5, 17, -4.5), (21.5, 19, 4.5), {'front': grain(43, 2, 'maple', 4, 3, True), 'back': grain(43, 2, 'maple', 2, 3, True), 'left': grain(9, 2, 'maple', 3, 4, True), 'right': grain(9, 2, 'maple', 3, 5, True), 'top': grain(43, 9, 'maple', 5, 6, True)})]
    # the rail, on two posts, and what hangs on it
    for x in (-19, 19):
        out.append(wood((x - 1, 0, -22), (x + 1, 46, -20), 'oak', 2, 7))
    out.append(wood((-20, 44, -22), (20, 46, -20), 'oak', 4, 8, True))
    for i, (ramp, t, n) in enumerate((('wine', 3, 22), ('black', 3, 26), ('leaf', 1, 20), ('straw', 3, 24), ('soul', 1, 26), ('punch', 1, 19), ('oak', 4, 23))):
        x = -15 + 5 * i
        p = Pix(8, n, ramp, t)
        p.rect(0, 0, 2, 1, 'oak', 1).rect(3, 2, 1, n - 2, ramp, max(0, t - 1)).add(0, 0, 1, 1, n)
        for y in range(4, n, 5):
            p.put(4, y, 'brass', 5)
        out.append(box((x - 4, 42 - n, -23), (x + 4, 42, -19), {'front': p, 'back': Pix(8, n, ramp, max(0, t - 1)), 'left': Pix(4, n, ramp, t), 'right': Pix(4, n, ramp, max(0, t - 1)), 'top': Pix(8, 4, ramp, t)}, tr=[((x, 42, -21), (0, 58 + 9 * (i % 3), 0))]))
        out.append(box((x - 0.4, 42, -21.4), (x + 0.4, 45, -20.6), {'side': Pix(1, 3, 'steel', 5)}))
    # the sign, between the posts, over whoever is behind the counter
    b = Pix(34, 9, 'wine', 1).bevel(1, 1)
    write(b, 'COATS', 5, 2, 'cream', 5)
    out += moved(cut(b, -17, 54.5, -0.8, 0.8, edge=(1, -1, 0, -1)), (0, 0, -20))
    return out


def wood_panels(w, h):
    p = Pix(w, h, 'oak', 3)
    for x in range(0, w, 8):
        p.rect(x, 0, 1, h, 'oak', 1).rect(x + 1, 0, 1, h, 'oak', 4)
        p.rect(x + 3, 3, 4, h - 6, 'oak', 2).rect(x + 3, 3, 4, 1, 'oak', 1)
    return p.rect(0, h - 2, w, 2, 'oak', 1).rect(0, 0, w, 1, 'oak', 5)


def mirror():
    """A tall looking-glass in a gilt frame on two feet: 30 across, 62 high, clear of the floor by four, leaned back a little; what is in it is the scene's (its glass at z 0, 24 x 50)."""
    p = Pix(30, 58)
    for y in range(58):
        for x in range(30):
            d = min(x, y, 29 - x, 57 - y)
            if d < 3:
                p.put(x, y, 'brass', (4, 5, 2)[d] - (0 if d == min(x, y) else 1))
    out = cut(p, -15, 62, -1.4, 1.0, edge=(1, -1, 0, -1))
    g = Pix(24, 52, 'glass', 2)
    for y in range(52):
        for x in range(24):
            if (x + y) % 37 in (3, 4, 5, 9):
                g.put(x, y, 'glass', 3)
    out.append(part((-12, 7, -0.6), (12, 59, -0.6), {'front': g.img()}))
    out.append(box((-15, 4, -1.6), (15, 62, -1.2), {'back': grain(30, 58, 'oak', 2, 5), 'side': Pix(1, 1, 'oak', 2)}))
    for s in (-1, 1):
        out.append(wood((12 * s - 1.5, 0, -6), (12 * s + 1.5, 4, 6), 'oak', 3, 4))
    return out


def mirrorframe():
    """The same frame, seen through from behind: what a mirror sees."""
    p = Pix(30, 58)
    for y in range(58):
        for x in range(30):
            d = min(x, y, 29 - x, 57 - y)
            if d < 3:
                p.put(x, y, 'brass', (4, 5, 2)[d] - (0 if d == min(x, y) else 1))
    out = cut(p, -15, 62, -1.4, 1.0, edge=(1, -1, 0, -1), back=p)
    for s in (-1, 1):
        out.append(wood((12 * s - 1.5, 0, -6), (12 * s + 1.5, 4, 6), 'oak', 3, 4))
    return out


def helm():
    """A knight's head, all there is in it: the helmet he hands in with his coat. Thirteen across, its middle at the origin, its face to +z."""
    f = Pix(13, 14, 'steel', 4)
    f.rect(1, 5, 11, 2, 'black', 0).rect(6, 1, 1, 12, 'steel', 6).rect(0, 0, 13, 1, 'steel', 6)
    for y in range(9, 13):
        for x in (2, 4, 8, 10):
            f.put(x, y, 'black', 1)
    s = Pix(13, 14, 'steel', 3)
    s.rect(9, 5, 4, 2, 'black', 0).rect(0, 0, 13, 1, 'steel', 5)
    out = [box((-6.5, -7, -6.5), (6.5, 7, 6.5), {'front': f, 'back': Pix(13, 14, 'steel', 2), 'left': s, 'right': s, 'top': Pix(13, 13, 'steel', 5), 'bottom': Pix(13, 13, 'black', 0)}),
           box((-5, 7, -5), (5, 9, 5), {'side': Pix(10, 2, 'steel', 4), 'top': Pix(10, 10, 'steel', 6)}),
           box((-1, 8, -7), (1, 13, 6), {'side': Pix(13, 5, 'wine', 3), 'front': Pix(2, 5, 'wine', 3), 'back': Pix(2, 5, 'wine', 2), 'top': Pix(2, 13, 'wine', 4)})]
    return out


PROPS = {'cake_slice_top': cake_slice_top, 'mirrorframe': mirrorframe, 'cake': cake, 'cake_slice': cake_slice, 'cake_plate': cake_plate, 'coats': coats, 'mirror': mirror, 'helm': helm,
         'chair': chair, 'stool': stool, 'table_long': table_long, 'table_broken': table_broken, 'bowl': bowl, 'buffet': buffet, 'salad': salad, 'roast': roast, 'glass': glass,
         'glass_blue': glass_blue, 'straw': straw, 'groupcandle': groupcandle, 'ledger': ledger, 'booth': booth, 'bandonly': bandonly, 'door': door, 'stanchion': stanchion, 'rope': rope,
         'pole': pole, 'phone': phone, 'photoframe': photoframe,
         'buffet_empty': buffet_empty, 'bigplate_empty': bigplate_empty, 'keg': keg, 'straw_big': straw_big, 'mallet': mallet, 'splat': splat, 'iou': iou, 'sweat': sweat}
SCALE = {'booth': 1 / 1.4, 'table_broken': 1 / 2.6, 'straw': 1 / 1.25, 'pole': 1 / 1.5, 'phone': 1 / 0.42, 'sweat': 0.32}


def build_parts():
    out = []
    for i, fn in enumerate((chair, stool, bowl, roast, ledger, stanchion)):
        out += moved(fn(), ((i - 3) * 24, 0, 0))
    return out
