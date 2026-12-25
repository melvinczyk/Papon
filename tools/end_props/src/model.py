"""Scene 7's things (boss/DeathScene, client/DeathFx): his throne, gold, with his face and the four seasons cut in it, warm; the steps that come up to it for you; what he leaves
behind him on the sand; the key; snow, and flowers; petals; the sun and the moon; and a coupon somebody has written on. Fronts face +z, one texel is a sixteenth of a block
before the scene sizes them. Built by tools/gen_end_props.py."""
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'finale_props'))
import pix  # noqa: E402
from pix import Pix, box, cut, disc, moved, rod  # noqa: E402

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'src/main/resources/assets/papon')


def ramp(name, cols):
    if name not in pix.RAMPS:
        pix.RAMPS[name] = cols
        pix.PAL[name] = np.array([pix.hexc(h) for h in cols])
        pix.KEYS.append(name)


ramp('sunstone', ['#3b2a2c', '#5a4138', '#7d5f4a', '#a08260', '#c2a67c', '#dfc79c'])
ramp('gold', ['#4a2410', '#7c4312', '#b0701a', '#dda02c', '#f6cb52', '#ffe99a', '#fffbe0'])
ramp('velvet', ['#2a0616', '#4c0a20', '#76122a', '#a52234', '#cf4444'])
ramp('jadeite', ['#073028', '#0d5a46', '#1f936a', '#58d49a', '#c2ffd8'])
ramp('bone', ['#4c4038', '#7a6a58', '#a5937a', '#cbbb9e', '#e6dbc2', '#f7f0de'])
ramp('gore', ['#1e0206', '#3a050b', '#5e0a10', '#871416', '#b0281f'])
ramp('marigold', ['#7c2606', '#b84a08', '#e87a12', '#ffa62a', '#ffd062', '#fff0a8'])
ramp('rosa', ['#5e0e44', '#982066', '#d24a92', '#f28abc', '#ffd0e4'])
ramp('snow', ['#7f97c4', '#a9bfe0', '#cfdff2', '#ebf4fc', '#ffffff'])
ramp('ink', ['#1a1430', '#2c2350', '#463a76'])


# ---------------------------------------------------------------- his throne

def beaten(w, h, base=3, seed=0, rim=True):
    """Gold somebody worked for years: a bright rim, a groove inside it, hammer marks in the field in short runs."""
    p = Pix(w, h, 'gold', base)
    for y in range(h):
        for x in range(w):
            e = min(x, y, w - 1 - x, h - 1 - y)
            if rim and e == 0:
                p.t[y, x] += 1.6 if y == 0 or x == 0 else -0.6
            elif rim and e == 1 and min(w, h) > 5:
                p.t[y, x] -= 1.5
            else:
                k = (x // 3 + 2 * (y // 2) + seed) % 7
                p.t[y, x] += (0.7 if k == 0 else -0.6 if k == 3 else 0) - 0.9 * y / h
    return p


def gold(f, t, base=3, seed=0, tr=(), **more):
    w, h, d = (int(round(b - a)) for a, b in zip(f, t))
    q = {'front': beaten(w, h, base, seed), 'back': beaten(w, h, base - 1, seed + 1), 'left': beaten(d, h, base, seed + 2), 'right': beaten(d, h, base - 1, seed + 3), 'top': beaten(w, d, base + 1, seed + 4),
         'bottom': beaten(w, d, 1, seed + 5)}
    q.update(more)
    return box(f, t, q, tr=tr)


HIS_FACE = ['....dddddd....', '...dppppppd...', '..dppppppppd..', '.dppppppppppd.', '.dpwwppppwwpd.', '.dpwkppppwkpd.', '.dppppppppppd.', '.dppdddddddpd.', '.dpdwwwwwwdpd.', '.dppdddddddpd.', '..dppppppppd..', '...dddddddd...']


def season(k):
    """A panel of the back: spring's shoot, summer's sun, autumn's maize, winter's star."""
    art = [['.........', '....g....', '.g..g..g.', '..g.g.g..', '...ggg...', '....g....', '....g....', '...ggg...', '.........'],
           ['....y....', '.y..y..y.', '..yyyyy..', '..yhhhy..', 'yyyhhhyyy', '..yhhhy..', '..yyyyy..', '.y..y..y.', '....y....'],
           ['....o....', '...ooo...', '...oyo...', '..goyog..', '..goyog..', '..goyog..', '...gog...', '....g....', '....g....'],
           ['....s....', '.s..s..s.', '..s.s.s..', '...sss...', 'ssssssss.', '...sss...', '..s.s.s..', '.s..s..s.', '....s....']][k]
    return Pix.art(art, {'g': ('jadeite', 3), 'y': ('gold', 5), 'h': ('gold', 6), 'o': ('marigold', 3), 's': ('snow', 3)})


def throne():
    """Over the gold blocks of his box (Coliseum.box): from the foot of the seat, its middle at 0. Worn where he sat."""
    out = []
    # the seat, his four seasons along the front of it, and the cushion with the hollow in it
    front = beaten(52, 16, 3, 1)
    for i in range(4):
        front.rect(4 + i * 12, 3, 9, 10, 'gold', 1)
        front.over(season(i), 4 + i * 12, 4)
    out.append(gold((-26, 0, -9), (26, 16, 9), 3, 1, front=front))
    cushion = Pix(36, 14, 'velvet', 3)
    for y in range(14):
        for x in range(36):
            r = math.hypot((x - 17.5) / 13, (y - 7) / 5.4)
            cushion.t[y, x] += 0.9 if 0.95 < r < 1.15 else -1.1 if r < 0.95 and y < 9 else -0.4 if r < 0.95 else 0
            if min(x, y, 35 - x, 13 - y) == 0:
                cushion.r[y, x], cushion.t[y, x] = pix.KEYS.index('gold'), 4 - (x + y) % 2
    hem = Pix(36, 1, 'velvet', 4)
    out.append(box((-18, 16, -5), (18, 17, 9), {'top': cushion, 'front': hem, 'side': Pix(14, 1, 'velvet', 2)}))
    # the back: a panel of velvet in a gold frame, his face at the head of it, the seasons down the sides
    back = beaten(40, 40, 3, 2)
    back.rect(9, 14, 22, 26, 'velvet', 2)
    for y in range(14, 40):
        for x in range(9, 31):
            back.t[y, x] += (0.9 if (x + y) % 8 == 0 or (x - y) % 8 == 0 else 0) - 0.8 * (y > 34)
    back.over(Pix.art(HIS_FACE, {'d': ('gold', 1), 'p': ('gold', 5), 'w': ('gold', 6), 'k': ('gold', 0)}), 13, 1)
    for i in range(4):
        x, y = (0, 34)[i % 2] - 0, 14 + 12 * (i // 2)
        back.over(season(i), (0 if i % 2 == 0 else 31), y)
    out.append(gold((-20, 16, -25), (20, 56, -7), 3, 2, front=back))
    out.append(gold((-15, 56, -24), (15, 60, -12), 4, 3))
    out.append(gold((-9, 60, -23), (9, 63, -14), 4, 4))
    # the sun behind it, its points long and short
    R = 34
    sun = Pix(2 * R + 1, R + 14)
    for y in range(sun.h):
        for x in range(sun.w):
            dx, dy = x - R, R - y
            r, a = math.hypot(dx, dy), math.degrees(math.atan2(dx, dy))
            k = abs((a + 7.5) % 15 - 7.5) / 7.5
            long_ = int(math.floor((a + 7.5) / 15)) % 2 == 0
            if r < 20 or r < (34 if long_ else 27) - 1.5 and k < (1 - (r - 20) / ((34 if long_ else 27) - 20)) * 0.95:
                p = 4 - k * 1.6 + (1.2 if k < 0.2 else 0) - (0.8 if r < 21 else 0) + (0.5 if dx < 0 else 0)
                sun.put(x, y, 'gold', p)
    out += cut(sun, -R - 0.5, 50 + R, -27, -25)
    # the arms: each a feathered serpent's place, worn smooth, a jade eye at the end of it
    for s in (-1, 1):
        x0, x1 = (19, 26) if s > 0 else (-26, -19)
        end = beaten(7, 11, 4, 6)
        end.rect(2, 3, 3, 3, 'jadeite', 3).put(3, 4, 'jadeite', 4).put(2, 3, 'jadeite', 4)
        out.append(gold((x0, 16, -9), (x1, 27, 14), 3, 6 + s, front=end))
        out.append(gold((x0 + 1, 0, 9), (x1 - 1, 16, 14), 3, 8 + s))
        # a post each side of the back, a flame of gold on it
        out.append(gold((s * 23 - 3, 27, -22), (s * 23 + 3, 58, -16), 3, 10 + s))
        flame = Pix.art(['...a...', '..ab...', '..abb..', '.abcb..', '.abccb.', 'abccccb', 'abcccbb', '.abccb.', '..bbb..'], {'a': ('gold', 6), 'b': ('gold', 4), 'c': ('marigold', 4)})
        out += cut(flame, s * 23 - 3.5, 67, -20, -18)
    return out


# ---------------------------------------------------------------- the steps

def dressed(w, h, base=3, seed=0, lip=0):
    """A slab: wide courses, chipped at the lip, gold along the edge of it."""
    p = Pix(w, h, 'sunstone', base)
    for y in range(h):
        for x in range(w):
            q = (x + seed * 5) // 15
            p.t[y, x] += (0.4, -0.3, 0.1)[(q + seed) % 3] - (1.1 if (x + seed * 5) % 15 == 14 else 0) - 0.8 * y / max(1, h) + (0.6 if (x * 5 + y * 11 + seed * 3) % 29 == 0 else -0.5 if (x * 7 + y * 3 + seed) % 31 == 0 else 0)
    for y in range(min(lip, h)):
        for x in range(w):
            p.r[y, x], p.t[y, x] = pix.KEYS.index('gold'), 4.4 - y * 1.4 - (0.8 if (x * 3 + seed) % 11 == 0 else 0)
    return p


def fret(p, x0, y0, n, seed=0):
    """The stepped fret of every pyramid there ever was, cut into it."""
    art = ['aaaaa.', 'a...a.', 'a.a.a.', 'a.aaa.', 'a.....']
    for i in range(n):
        for y, row in enumerate(art):
            for x, c in enumerate(row):
                if c == 'a':
                    p.put(x0 + i * 6 + x, y0 + y, 'gold' if (i + seed) % 2 else 'jadeite', 3 - (y == 4))
    return p


def step():
    """One of them: its top at 0."""
    w, h, d = 60, 13, 19
    f = fret(dressed(w, h, 3, 1, 2), 3, 5, 9)
    top = dressed(w, d, 4, 2)
    for x in range(w):
        top.r[d - 1, x], top.t[d - 1, x] = pix.KEYS.index('gold'), 5
    for y in range(4, d - 3):                                    # worn hollow by nobody
        for x in range(20, 40):
            top.t[y, x] -= 0.5 * (1 - ((x - 29.5) / 10) ** 2)
    return [box((-w / 2, -h, -d / 2), (w / 2, 0, d / 2), {'front': f, 'top': top, 'left': dressed(d, h, 3, 3, 2), 'right': dressed(d, h, 2, 4, 2), 'back': dressed(w, h, 1, 5), 'bottom': dressed(w, d, 0, 6)})]


def landing():
    """The floor in front of the throne: its top at 0."""
    w, h, d = 184, 24, 44
    f = fret(dressed(w, h, 3, 2, 2), 2, 8, 30)
    top = dressed(w, d, 4, 3)
    for y in range(0, d, 11):
        top.add(0, y, -1, w, 1)
    return [box((-w / 2, -h, -d / 2), (w / 2, 0, d / 2), {'front': f, 'top': top, 'left': dressed(d, h, 3, 3, 2), 'right': dressed(d, h, 2, 4, 2), 'back': dressed(w, h, 1, 5), 'bottom': dressed(w, d, 0, 6)})]


# ---------------------------------------------------------------- what is on the sand

def flat(im, w, d):
    """A picture lying down: its top edge away from us."""
    return pix.part((-w / 2, 0, -d / 2), (w / 2, 0, d / 2), {'top': im})


def smear():
    """Where he was dragged, or dragged himself: from z 0 back to its beginning, thick here, scraped there."""
    w, d = 26, 64
    r = np.random.default_rng(4)
    p = Pix(w, d)
    lanes = r.uniform(0, 1, w)
    for x in range(w):
        side = abs(x - (w - 1) / 2) / (w / 2)
        for y in range(d):
            run = lanes[x] + 0.35 * math.sin(y * 0.21 + x) + 0.25 * math.sin(y * 0.07 + x * 2.1)
            if side + 0.42 * run < 1.02 and not (side > 0.55 and (x * 7 + y // 5) % 4 == 0):
                p.put(x, y, 'gore', 2.6 - 1.9 * side + (0.9 if (x + y // 9) % 5 == 0 else 0))
    return [moved([flat(p.img(), w, d)], (0, 0, -d / 2))[0]]


def pool():
    w = 44
    p = Pix(w, w)
    for y in range(w):
        for x in range(w):
            dx, dy = x - 21.5, y - 21.5
            a = math.atan2(dy, dx)
            r = math.hypot(dx, dy) / (17 + 2.4 * math.sin(a * 3 + 1) + 1.6 * math.sin(a * 5))
            if r < 1:
                p.put(x, y, 'gore', 2.6 if r < 0.8 else 1.6)
                if (dx + dy * 2 + 60) % 23 < 2 and r < 0.7 and dx < 4:
                    p.put(x, y, 'gore', 4)
    return [flat(p.img(), w, w)]


def leg():
    """What he stood on (papon_muertos leg: 6 x 4 x 6), where it came off him."""
    def side(w, seed):
        p = Pix(w, 4, 'bone', 3)
        for x in range(w):
            p.t[0, x], p.r[0, x] = 2 + (x + seed) % 2, pix.KEYS.index('gore')
            p.t[1, x] += 1
            p.t[3, x] -= 1.3
            p.t[1:3, x] -= 0.8 if (x + seed) % 3 == 2 else 0
        return p
    top = Pix(6, 6, 'gore', 2)
    top.rect(1, 1, 4, 4, 'gore', 0)
    return [box((-3, 0, -3), (3, 4, 3), {'front': side(6, 0), 'back': side(6, 1), 'left': side(6, 2), 'right': side(6, 3), 'top': top, 'bottom': Pix(6, 6, 'bone', 1)})]


def hand():
    """His, the one he put up to stop it."""
    def side(w, seed):
        p = Pix(w, 3, 'bone', 4)
        p.t[2] -= 1.4
        for x in range(w):
            p.t[0, x], p.r[0, x] = 2 + (x + seed) % 2, pix.KEYS.index('gore')
            if (x + seed) % 2:
                p.t[1:, x] -= 0.9
        return p
    top = Pix(5, 7, 'gore', 2)
    top.rect(1, 1, 3, 5, 'gore', 0)
    return [box((-2.5, 0, -3.5), (2.5, 3, 3.5), {'front': side(5, 0), 'back': side(5, 1), 'left': side(7, 0), 'right': side(7, 1), 'top': top, 'bottom': Pix(5, 7, 'bone', 2)})]


def drop(tone):
    d = Pix(1, 1, 'gore', tone)
    return [box((-.5, -.5, -.5), (.5, .5, .5), {k: d for k in ('front', 'back', 'left', 'right', 'top', 'bottom')})]


# ---------------------------------------------------------------- his blood on the sand: it stays

PX = 1 / 8
RED = {'dark': (70, 4, 8), 'blood': (138, 10, 14), 'wet': (190, 22, 22), 'shine': (236, 84, 74)}
BLOOM = ((255, 150, 20), (255, 96, 24), (255, 206, 60))


class Stain:
    """Cells of an eighth of a block about its own middle."""

    def __init__(self, seed):
        self.s, self.rs = {}, np.random.RandomState(seed)

    def put(self, x, z, k):
        self.s[(int(math.floor(x / PX)), int(math.floor(z / PX)))] = k

    def pool(self, cx, cz, r):
        rs, n = self.rs, int(r * 1.6 / PX)
        ph = rs.uniform(0, 6.28, 5)
        for i in range(-n, n + 1):
            for j in range(-n, n + 1):
                x, z = i * PX, j * PX
                a, d = math.atan2(z, x), math.hypot(x, z)
                e = r * (1 + .16 * math.sin(3 * a + ph[0]) + .12 * math.sin(5 * a + ph[1]) + .09 * math.sin(9 * a + ph[2]))
                if d < e:
                    self.put(cx + x, cz + z, 'dark' if d > e - .16 else 'wet' if rs.rand() < .1 else 'shine' if abs(x + z + .3 * r) < .09 and rs.rand() < .5 else 'blood')
        return self

    def spray(self, cx, cz, r, n):
        rs = self.rs
        for _ in range(n):
            a, d = rs.uniform(0, 6.28), r * rs.rand() ** .6
            x, z = cx + math.cos(a) * d, cz + math.sin(a) * d
            for q in range(rs.randint(1, 4)):
                self.put(x + math.cos(a) * q * PX, z + math.sin(a) * q * PX, ['blood', 'dark', 'wet'][rs.randint(3)])
        return self

    def drag(self, z0, z1, off, w0, w1, streak):
        """A piece of the way he went, z0 to z1 (blocks along it, {off}: how far along the whole of it this piece starts)."""
        rs, n = self.rs, int(abs(z1 - z0) / PX) + 1
        for i in range(n):
            t = i / n
            w = w0 + (w1 - w0) * t + .12 * math.sin((off / PX + i) * .37) + .08 * rs.rand()
            x, z = .14 * math.sin((off + t * abs(z1 - z0)) * 1.4), z0 + (z1 - z0) * t
            for j in range(int(-w / PX), int(w / PX) + 1):
                g, edge = streak[(j + 32) % 64], abs(j) * PX > w - .2
                if g < .16 and i % 9 < 7 or edge and rs.rand() < .4:
                    continue
                self.put(x + j * PX, z, 'dark' if edge or g > .8 else 'wet' if g < .3 else 'blood')
        return self

    def picture(self, bloom=False):
        """Lying flat, a texel an eighth of a block: the scene draws it twice the size."""
        r = max(max(abs(a), abs(b)) for a, b in self.s) + 2
        im = np.zeros((2 * r, 2 * r, 4))
        q = np.random.RandomState(2)
        for (x, z), k in sorted(self.s.items()):
            if bloom and q.rand() < .12:
                continue
            im[z + r, x + r] = [*(np.array(BLOOM[q.randint(3)] if bloom else RED[k]) / 255), 1]
        return [flat(im, 2 * r, 2 * r)]


def stains():
    """end_stain_<n>: where it hit him; the slide, a block at a time (4); where he fell; where the hand lies; the crawl (3); what the wrist leaves (3); where he is held."""
    streak = np.random.RandomState(3).rand(64)
    out = [Stain(11).spray(0, .6, 3.6, 130).pool(0, 0, 1.0)]
    out += [Stain(12 + i).drag(.5, -.7, i * 1.0, .7 + .04 * i, .74 + .04 * i, streak) for i in range(4)]
    out += [Stain(20).spray(0, 0, 2.8, 70).pool(0, 0, 1.45), Stain(21).spray(0, 0, .9, 9).pool(0, 0, .55)]
    out += [Stain(30 + i).drag(.5, -.7, i * 1.0, .72, .76, streak) for i in range(3)]
    out += [Stain(40 + i).spray(0, 0, .5, 7).pool(0, 0, .24) for i in range(3)]
    return out + [Stain(50).spray(0, 0, 2.6, 50).pool(0, 0, 1.7)]


STAINS = stains()


def key():
    """Hers: a black head with a red R on it, a steel blade cut both ways, and on the ring a purple tag with a potato."""
    head = Pix.art(['.kkkkkk.', 'kkllllkk', 'klrrrkkk', 'klrkkrkk', 'klrrrkkk', 'klrkrkkk', 'klrkkrkk', 'kkkkkkkk', '.kkkkkk.'], {'k': ('black', 2), 'l': ('black', 4), 'r': ('tape', 3)})
    blade = Pix.art(['ssss', 'hssd', 'hss.', 'hssd', 'hssd', 'hs..', 'hssd', 'hss.', 'hssd', '.ss.'], {'s': ('steel', 4), 'h': ('steel', 6), 'd': ('steel', 2)})
    tag = Pix.art(['.vvvvvv.', 'vlllllvv', 'vlvyyvvv', 'vvyhyyvv', 'vvyyoyvv', 'vvyoyyvv', 'vvvyyvvv', 'vvvvvvvd', '.vvvvdd.'], {'v': ('violet', 1), 'l': ('violet', 3), 'd': ('violet', 0), 'y': ('brass', 4), 'h': ('brass', 5), 'o': ('brass', 2)})
    ring = Pix.art(['.sss.', 's...s', 's...s', '.sss.'], {'s': ('steel', 5)})
    return cut(head, -4, 5, -1, 1) + cut(blade, -2, -4, -0.5, 0.5) + cut(ring, -8, 7, -0.5, 0.5) + cut(tag, -14, 5, -0.5, 0.5, tr=[((-7, 4, 0), (0, 0, 14))])


# ---------------------------------------------------------------- the year

BLOOMS = {'marigold': ['...ooo...', '..oyoyo..', '.oyhyhyo.', '.ohyyyho.', '.oyhyhyo.', '..oyoyo..', '...ooo...', '....g....', '....g.g..', '..g.ggg..', '..gggg...', '....g....', '....g....'],
          'rosa': ['.........', '..rr.rr..', '.rprrprr.', '.rrryrrr.', '..ryhyr..', '.rrryrrr.', '.rprrprr.', '..rrgrr..', '....g....', '.gg.g....', '..ggg.gg.', '....ggg..', '....g....'],
          'snow': ['.........', '....w....', '..w.w.w..', '...wyw...', '.wwyhyww.', '...wyw...', '..w.w.w..', '....w....', '....g....', '....ggg..', '.gg.g....', '..ggg....', '....g....']}


def flowers(seed):
    """A patch of them, three blocks across: every flower two pictures crossed, no two the same height."""
    r = np.random.default_rng(seed)
    out = []
    names = list(BLOOMS)
    for i in range(9):
        x, z = (i % 3 - 1) * 15 + r.uniform(-5, 5), (i // 3 - 1) * 15 + r.uniform(-5, 5)
        name = names[0] if r.random() < 0.62 else names[1 + int(r.random() < 0.4)]
        p = Pix.art(BLOOMS[name], {'o': ('marigold', 2), 'y': ('marigold', 3), 'h': ('marigold', 5), 'r': ('rosa', 2), 'p': ('rosa', 3), 'w': ('snow', 3), 'g': ('leaf', 2)})
        for y in range(8, 13):
            p.t[y][p.on[y]] -= (y - 8) * 0.3
        a, im = float(r.integers(0, 90)), p.img()
        sink = int(r.integers(0, 4))
        for turn in (a, a + 90):
            for face, pic in (('front', im), ('back', im[:, ::-1])):
                out.append(pix.part((x - 4.5, -sink, z), (x + 4.5, 13 - sink, z), {face: pic}, tr=[((x, 0, z), (0, turn, 0))]))
    return out


def drift():
    """Snow, lying: a patch four blocks across, thin at its edge."""
    w = 64
    p = Pix(w, w)
    for y in range(w):
        for x in range(w):
            dx, dy = x - 31.5, y - 31.5
            a = math.atan2(dy, dx)
            r = math.hypot(dx, dy) / (26 + 3.5 * math.sin(a * 3 + 2) + 2.2 * math.sin(a * 7))
            if r < 1 and not (r > 0.86 and (x // 2 + y // 2) % 2):
                p.put(x, y, 'snow', 3.4 - 1.6 * max(0, r - 0.6) / 0.4 + (0.8 if (x + 2 * y) % 17 < 3 and r < 0.8 else -0.7 if (2 * x - y) % 19 < 3 else 0))
    return [flat(p.img(), w, w)]


def petal(k):
    """One of them: he is a hundred thousand of these."""
    name = ('marigold', 'marigold', 'rosa')[k]
    p = Pix.art(['.aa.', 'abba', 'abca', '.cc.'], {'a': (name, 4 - k % 2), 'b': (name, 3), 'c': (name, 2)})
    im = p.img()
    return [pix.part((-2, -2, 0), (2, 2, 0), {'front': im}), pix.part((-2, -2, 0), (2, 2, 0), {'back': im[:, ::-1]})]


def orb(name):
    from PIL import Image
    im = np.asarray(Image.open(os.path.join(ASSETS, 'textures/environment/%s.png' % name)).convert('RGBA'), float) / 255
    if im[..., 3].min() > 0.99:                                      # (a sky picture is laid on by adding it: black is nothing)
        im[..., 3] = (im[..., :3].max(-1) > 0.34) * 1.0
    im[..., 3] = (im[..., 3] > 0.35) * 1.0
    h, w = im.shape[:2]
    return [pix.part((-w / 2, -h / 2, 0), (w / 2, h / 2, 0), {'front': im})]


# ---------------------------------------------------------------- the coupon

PRINT = {'G': '0111010000100001001110001100010111', 'O': '01110100011000110001100011000101110', 'D': '11110100011000110001100011000111110', 'F': '11111100001000011110100001000010000', 'R': '11110100011000111110101001001010001',
         'N': '10001110011010110011100011000110001', 'E': '11111100001000011110100001000011111', '(': '00010001000100001000010000010000010', ')': '01000001000001000010000100010001000', '1': '00100011000010000100001000010001110',
         'T': '11111001000010000100001000010000100', 'A': '01110100011000111111100011000110001', 'C': '01110100011000010000100001000101110', 'U': '10001100011000110001100011000101110', 'P': '11110100011000111110100001000010000',
         '.': '00000000000000000000000000110001100', 'V': '10001100011000110001100010101000100', 'I': '01110001000010000100001000010001110', 'L': '10000100001000010000100001000011111'}
PRINT['G'] = '01110100011000010111100011000101110'
# his hand: big round letters, heavy where he leans on the pen, none of them on the line
HAND = {'T': ['#######', '...#...', '...#...', '..#....', '..#....', '..#....', '..#....', '.......', '.......', '.......'], 'o': ['.....', '.....', '.....', '.###.', '#...#', '#...#', '.###.', '.....', '.....', '.....'],
        'm': ['.......', '.......', '.......', '#.##.#.', '##.##.#', '#..#..#', '#..#..#', '.......', '.......', '.......'], 'y': ['.....', '.....', '.....', '#...#', '#...#', '.#..#', '..###', '....#', '...#.', '###..'],
        'c': ['....', '....', '....', '.###', '#...', '#...', '.###', '....', '....', '....'], 'h': ['#....', '#....', '#....', '#.##.', '##..#', '#...#', '#...#', '.....', '.....', '.....'],
        'a': ['.....', '.....', '.....', '.##.#', '#..##', '#..##', '.##.#', '.....', '.....', '.....'], 'p': ['.....', '.....', '.....', '#.##.', '##..#', '#...#', '####.', '#....', '#....', '#....'],
        'i': ['.', '#', '.', '#', '#', '#', '#', '.', '.', '.'], 'n': ['.....', '.....', '.....', '#.##.', '##..#', '#...#', '#...#', '.....', '.....', '.....'], ',': ['..', '..', '..', '..', '..', '..', '.#', '.#', '#.', '..'],
        't': ['..#.', '..#.', '####', '.#..', '.#..', '.#..', '..##', '....', '....', '....'], 'k': ['#....', '#....', '#..#.', '#.#..', '##...', '#.#..', '#..##', '.....', '.....', '.....'], 'u': ['.....', '.....', '.....', '#...#', '#...#', '#..##', '.##.#', '.....', '.....', '.....'],
        '.': ['.', '.', '.', '.', '.', '.', '#', '.', '.', '.']}


def printed(p, text, x, y, ramp_, tone):
    for c in text:
        if c != ' ':
            for i, b in enumerate(PRINT[c]):
                if b == '1':
                    p.put(x + i % 5, y + i // 5, ramp_, tone)
        x += 6 if c != ' ' else 4
    return x


def width(text):
    return sum(6 if c != ' ' else 4 for c in text) - 1


def written(p, text, x, y):
    for n, c in enumerate(text):
        if c == ' ':
            x += 4
            continue
        dy = (0, -1, 0, 1, 0, 0, -1)[n % 7]
        for j, row in enumerate(HAND[c]):
            for i, b in enumerate(row):
                if b == '#':
                    p.put(x + i, y + j + dy, 'ink', (n + i + j) % 5 == 0)
        x += len(HAND[c][0]) + 1
    return x


def coupon():
    """The one you came with, opened out flat: a stub, a taco, what it is good for; a fold down it, a thumb's grease, one corner bent. And what he wrote under it."""
    w, h = 118, 66
    p = Pix(w, h, 'paper', 4)
    r = np.random.default_rng(3)
    for y in range(h):
        for x in range(w):
            e = min(x, y, w - 1 - x, h - 1 - y)
            p.t[y, x] += -1.2 if e == 0 else 0
            p.t[y, x] -= 0.9 if math.hypot((x - 97) / 13, (y - 52) / 10) < 1 else 0             # his thumb
            p.t[y, x] -= 0.8 if x in (58,) else 0
            p.t[y, x] += 0.6 if x == 59 else 0
    for x, y in r.integers((2, 2), (w - 2, h - 2), (26, 2)):
        p.t[y, x] -= 0.8
    # the border: red, and the teeth of the stub
    for x in range(3, w - 3):
        for y in (3, h - 4):
            p.put(x, y, 'tape', 2)
    for y in range(3, h - 3):
        for x in (3, w - 4):
            p.put(x, y, 'tape', 2)
    for y in range(0, h, 6):
        p.r[y:y + 3, 0] = -1
        p.r[y:y + 3, w - 1] = -1
    # a taco each side of the words
    taco = Pix.art(['....ggrgg....', '..grbgbrbgg..', '.ybrbbgbbrby.', 'yyyyyyyyyyyyy', 'yhyyyyyyyyyoy', 'yhyyyoyyyyyoy', '.yhyyyyyyyoy.', '..yyhyyyoyy..', '....ooooo....'],
                   {'g': ('leaf', 2), 'r': ('tape', 3), 'b': ('oak', 3), 'y': ('brass', 4), 'h': ('brass', 5), 'o': ('brass', 2)})
    head = 'TACO COUPON'
    x = (w - width(head)) // 2
    printed(p, head, x + 1, 9, 'tape', 0)
    printed(p, head, x, 8, 'tape', 2)
    p.over(taco, 9, 7).over(taco.flip(), w - 22, 7)
    for x in range(12, w - 12, 2):
        p.put(x, 19, 'tape', 2)
    line = 'GOOD FOR ONE (1)'
    printed(p, line, (w - width(line)) // 2, 23, 'black', 3)
    printed(p, 'TACO.', (w - width('TACO.')) // 2, 32, 'black', 3)
    written(p, 'To my champion,', 17, 43)
    written(p, 'thank you.', 38, 53)
    for k in range(7):                                                      # the corner
        for j in range(7 - k):
            p.r[h - 1 - j, w - 1 - k] = -1
    for k in range(7):
        p.put(w - 1 - k, h - 8 + k, 'paper', 5)
    im = p.img()
    dull = Pix(w, h, 'paper', 3)
    return [pix.part((-w / 2, -h / 2, 0.5), (w / 2, h / 2, 0.5), {'front': im}), pix.part((-w / 2, -h / 2, -0.5), (w / 2, h / 2, -0.5), {'back': dull.img()})]


def taco():
    """Scene 8's: one, with everything, eleven texels across. Two sides of a blistered shell leaned apart on their fold, and what is in it standing up over the edge: meat, leaf, cheese, tomato."""
    half = ['...#####...', '.#########.', '###########', '###########', '###########', '.#########.', '...#####...']

    def shell(seed):
        p = Pix.art(half[:6], {'#': ('crust', 4)}).bevel(1, 1)
        rng = np.random.default_rng(seed)
        for x, y, d in ((2, 2, -1), (3, 2, -1), (7, 3, -1), (8, 3, -1), (5, 1, -1), (4, 4, -2), (9, 2, 1), (6, 4, 1), (1, 3, 1)):
            p.add(x, y, d)
        for x in range(2, 9, 2):
            p.add(x, 5, -1 - int(rng.integers(0, 2)))
        return p
    fill = Pix.art(['..g.y..g...', '.ggrgygrgg.', 'ggrgyggrygg', '.mmmmmmmmm.', '.mmMmmmMmm.', '..mmmmmmm..'],
                   {'g': ('leaf', 3), 'r': ('tape', 3), 'y': ('brass', 5), 'm': ('oak', 2), 'M': ('oak', 3)})
    for x, y in ((0, 2), (5, 1), (8, 2), (3, 2)):
        fill.add(x, y, -1)
    lean = lambda g: [((0, 0, 0), (11 * g, 0, 0))]
    return (cut(shell(3), -5.5, 6, 1, 2, tr=lean(1)) + cut(shell(8), -5.5, 6, -2, -1, tr=lean(-1)) + cut(fill, -5.5, 7, 0, 1, edge=(0, -1, 0, -1), tr=lean(0.4))
            + cut(fill.flip(), -5.5, 7, -1, 0, edge=(0, -1, 0, -1), tr=lean(-0.4)))


def voucher():
    """The little one's, scene 1's: a sheet out of a school book, a red crayon round it, a taco as he sees one, and what he would like it to say. The N is the wrong way round."""
    w, h = 56, 74
    p = Pix(w, h, 'paper', 4)
    r = np.random.default_rng(11)
    for y in range(9, h - 3, 7):                                            # ruled
        for x in range(w):
            p.t[y, x] -= 0.9
    for x, y in r.integers((2, 2), (w - 2, h - 2), (18, 2)):
        p.t[y, x] -= 0.8

    def crayon(x, y, ramp_, tone):
        for i, j in ((0, 0), (1, 0), (0, 1), (1, 1)):
            if 0 <= x + i < w and 0 <= y + j < h and (i + j == 0 or r.random() < 0.72):
                p.put(x + i, y + j, ramp_, tone + int(r.integers(-1, 2)))
    for t in range(2 * (w + h)):                                            # round it, twice, not quite the same way
        for off in (1, 3):
            k = t % (2 * (w + h))
            wob = round(0.8 * math.sin(k * 0.19 + off))
            x, y = (k, off + wob) if k < w else (w - 2 - off + wob, k - w) if k < w + h else (2 * w + h - k, h - 2 - off + wob) if k < 2 * w + h else (off + wob, 2 * (w + h) - k)
            crayon(min(w - 1, max(0, x)), min(h - 1, max(0, y)), 'tape', 2)

    def scrawl(text, x, y, ramps):
        n = 0
        for c in text:
            if c != ' ':
                dy = (0, 1, -1, 0, 1)[n % 5]
                for i, b in enumerate(PRINT[c]):
                    if b == '1':
                        a = 4 - i % 5 if c == 'N' else i % 5
                        p.put(x + a, y + i // 5 + dy, ramps[n % len(ramps)], 2)
                n += 1
            x += 6 if c != ' ' else 4
    scrawl('TACO', (w - width('TACO')) // 2, 8, ('tape',))
    scrawl('COUPON', (w - width('COUPON')) // 2, 18, ('tape', 'leaf'))
    for y in range(28, 47):                                                 # the taco
        for x in range(12, 45):
            q = math.hypot((x - 28) / 15.5, (y - 46) / 15)
            if q < 1 and y < 46:
                p.put(x, y, 'brass', 4 + int((x * 2 + y * 3) % 7 == 0) - int((x + y) % 5 == 0))
            elif q < 1.17 and y < 45 and r.random() < 0.9:
                p.put(x, y, 'tape' if (x // 4) % 3 == 1 else 'leaf', 3 - int(r.random() < 0.3))
    for x in range(13, 44):
        p.put(x, 46, 'brass', 2)
    scrawl('GOOD FOR', (w - width('GOOD FOR')) // 2, 51, ('black',))
    scrawl('1OO TACO', (w - width('1OO TACO')) // 2, 61, ('black', 'black', 'black', 'tape', 'leaf'))
    p.r[:5, 0:2] = -1                                                       # where it came out of the book
    for y in range(8, h, 9):
        p.r[y:y + 3, 0] = -1
    dull = Pix(w, h, 'paper', 3)
    dull.r[:5, w - 2:] = -1
    return [pix.part((-w / 2, -h / 2, 0.4), (w / 2, h / 2, 0.4), {'front': p.img()}), pix.part((-w / 2, -h / 2, -0.4), (w / 2, h / 2, -0.4), {'back': dull.img()})]


PROPS = {'end_voucher': voucher, 'end_taco': taco, 'end_throne': throne, 'end_step': step, 'end_landing': landing, 'end_leg': leg, 'end_key': key, 'end_flowers_0': lambda: flowers(1), 'end_flowers_1': lambda: flowers(2),
         'end_flowers_2': lambda: flowers(5), 'end_drift': drift, 'end_petal_0': lambda: petal(0), 'end_petal_1': lambda: petal(1), 'end_petal_2': lambda: petal(2), 'end_sun': lambda: orb('potato_sun'), 'end_moon': lambda: orb('muertos_moon'),
         'end_coupon': coupon, 'end_hand': hand, 'end_drop_0': lambda: drop(2), 'end_drop_1': lambda: drop(3.4), 'end_drop_2': lambda: drop(1),
         **{'end_stain_%d' % i: (lambda q=q: q.picture()) for i, q in enumerate(STAINS)}, **{'end_bloom_%d' % i: (lambda q=q: q.picture(True)) for i, q in enumerate(STAINS)}}
