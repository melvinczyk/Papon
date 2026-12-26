"""What he fights with that is no weapon (2026-12-26, phase one): the trompo, the spit of al pastor he slams down in the middle of a fight (boss/TrompoEntity), what it throws off (the slabs
of meat, and the knife that cuts them), and the bell off his counter (¡Orden lista!). After the real things: a tall vertical spit, the meat stacked in thin slices on it, widest above the
middle and tapering to its foot, a half pineapple on top, turning in front of an open gas burner over a round drip pan. Fronts face +z; a texel is a sixteenth of a block before the scene
sizes them. Built by tools/gen_fight_props.py; look: python3.11 tools/finale_props/look.py out.png '@fight_props.trompo'."""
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


# achiote: cool and brown in the folds, orange where it is wet, gold where the fire has caught an edge
ramp('pastor', ['#2c0d14', '#4d1615', '#752317', '#9e351a', '#c44f1f', '#e2722c', '#f49b48', '#ffc97a'])
ramp('char', ['#120a0e', '#221216', '#371b1a', '#54291e'])
ramp('pina', ['#7a4a12', '#a86f16', '#d39a22', '#f0c23c', '#ffe070', '#fff4b0'])
ramp('rind', ['#3a2614', '#5c3f1a', '#836022', '#a98636', '#c9ac58'])
ramp('penca', ['#12352c', '#1f5636', '#377a40', '#61a04e', '#97c46a'])
ramp('inox', ['#262a3a', '#3f4557', '#626a7b', '#8b94a2', '#b4bcc4', '#dadfe1', '#f7f9f6'])
ramp('laton', ['#4a2a16', '#76491a', '#a56f20', '#cf992c', '#ecc24a', '#fbe184', '#fff6cc'])
ramp('salsa', ['#3a0a12', '#6a1016', '#a01d18', '#cf331d', '#ee5a2a', '#ff8d4e', '#ffc58a'])
ramp('verde', ['#16301a', '#28501e', '#447524', '#6b9c2e', '#97bf42', '#c3dc6c', '#e8f2a8'])
ramp('madera', ['#22121a', '#3a2022', '#573228', '#784a34', '#996644', '#b9865c'])


# ---------------------------------------------------------------- the meat

def slices(w, h, i, up, seed=5):
    """Side i of the stack, a ring h high whose foot is `up` texels from the bottom: thin slices, one on another, never level; each with the light along its top edge and going under the
    next; a long stretch of one caught by the fire, here and there a line of fat."""
    p = Pix(w, h, 'pastor', 3)
    wave = np.random.RandomState(seed).rand(6) * 6.28
    ring = 8 * w
    for y in range(h):
        for x in range(w):
            a = 2 * math.pi * (i * w + x + 0.5) / ring
            Y = up + (h - 1 - y) + 1.1 * math.sin(a + wave[0]) + 0.7 * math.sin(a * 3 + wave[1] + up * 0.05)
            n, u = divmod(Y, 3.0)
            lot = np.random.RandomState(int(n + 40) * 131 + seed).rand(5)
            v = 3.3 + 0.9 * (lot[0] - 0.5) + (1.0 if u >= 2 else 0.2 if u >= 1 else -1.0)
            # one side of the whole stack has had more of the fire than the other
            v += 0.55 * math.sin(a + 1.3) + 0.45 * math.sin(a * 2 + lot[2] * 6.28)
            fire = math.sin(a + lot[2] * 6.28)
            if fire > 0.55 and lot[1] > 0.45 and u >= 1: v -= 1.6
            elif fire < -0.86 and lot[3] > 0.62 and u >= 2: v += 1.6
            p.put(x, y, 'pastor', v)
    return p


# (its shape: half width, from, to, in texels off the drip pan; widest above its middle)
STACK = [(4.6, 0, 3), (5.8, 3, 7), (7.0, 7, 12), (8.0, 12, 18), (8.6, 18, 25), (8.0, 25, 30), (6.8, 30, 34), (5.4, 34, 37)]
FOOT = 11                                                                       # where the meat begins, over the ground


def lid(a, y, name, tone, tr=(), under=False):
    """The top (or the under side) of a barrel of eight sides, exactly: four strips across it, side to side. All one tone: where they cross they are the same picture."""
    s, w, d = a * math.tan(math.pi / 8), max(1, int(round(2 * a))), max(1, int(round(2 * a * math.tan(math.pi / 8))))
    return [box((-a, y, -s), (a, y, s), {'bottom' if under else 'top': Pix(w, d, name, tone)}, tr=[((0, 0, 0), (0, 45 * k, 0)), *tr]) for k in range(4)]


def barrel(side, a, y0, h, top=None, under=None, tr=()):
    out = tube(side, a, y0, tr=tr)
    if top: out += lid(a, y0 + h, *top, tr=tr)
    if under: out += lid(a, y0, *under, tr=tr, under=True)
    return out


def meat():
    out = []
    for n, (a, y0, y1) in enumerate(STACK):
        w = max(2, int(round(2 * a * math.tan(math.pi / 8))))
        half = w / 2 / math.tan(math.pi / 8)
        out += barrel(lambda i, w=w, y0=y0, y1=y1: slices(w, y1 - y0, i, y0), half, FOOT + y0, y1 - y0, ('pastor', 4), ('pastor', 1), tr=[((0, 0, 0), (0, 11 * n, 0))])
    return out


def pineapple():
    """The half on top of it, cut side down, its leaves still on."""
    y0 = FOOT + 37
    def side(i, w=3, h=6):
        p = Pix(w, h, 'pina', 3)
        for y in range(h):
            for x in range(w):
                # (its eyes: a lozenge each, a dark bud in it)
                q = (x + i * w + (y // 2) * 2) % 4
                p.put(x, y, *(('rind', 2) if q == 0 else ('pina', 4 if q == 1 else 3) if y % 2 == 0 else ('pina', 2)))
        p.add(0, 0, 1, w, 1)
        return p
    out = barrel(side, 3.62, y0, 6, ('pina', 3), ('pina', 4))
    leaf = Pix.art(['...#..', '..##..', '..###.', '.####.', '.####.', '.###..', '..##..'], {'#': ('penca', 2)}).bevel(1, 1)
    leaf.add(2, 0, 1, 1, 7)
    for k in range(6):
        out += cut(leaf if k % 2 else leaf.flip(), -3, y0 + 12.5 - (k % 2), 0.6, 1.6, tr=[((0, y0 + 6, 0), (24 + 10 * (k % 2), 0, 0)), ((0, 0, 0), (0, 60 * k + 12, 0))])
    out += cut(leaf, -3, y0 + 13.5, -0.5, 0.5)
    return out


def skewer():
    """The steel through all of it, and the point it ends in."""
    bar = lambda w, h: soft_steel(w, h)
    return [box((-1, 6, -1), (1, FOOT + 1, 1), {'side': bar(2, FOOT - 5), 'ends': Pix(2, 2, 'inox', 3)}),
            box((-0.5, FOOT + 43, -0.5), (0.5, FOOT + 53, 0.5), {'side': bar(1, 10), 'ends': Pix(1, 1, 'inox', 6)})]


def soft_steel(w, h, base=4):
    p = Pix(w, h, 'inox', base)
    for y in range(h): p.add(0, y, 1 if y % 5 else 0).add(w - 1, y, -1)
    return p


def spit():
    """What turns: the meat, the pineapple, the steel."""
    return meat() + pineapple() + skewer()


# ---------------------------------------------------------------- what does not

def pan():
    """What has run down into the drip pan, and lies in it."""
    d = 21
    p = Pix(d, d)
    c = (d - 1) / 2
    a0 = np.random.RandomState(4).rand(5) * 6.28
    for y in range(d):
        for x in range(d):
            r, a = math.hypot(x - c, y - c), math.atan2(y - c, x - c)
            edge = 8.6 + 0.9 * math.sin(a * 3 + a0[0]) + 0.7 * math.sin(a * 5 + a0[1])
            if r < edge: p.put(x, y, 'pastor', 4 if r < edge - 2 and (x * 3 + y * 5) % 17 == 0 else 1 if r < edge - 1 else 2)
    return [box((-d / 2, 9.06, -d / 2), (d / 2, 9.06, d / 2), {'top': p})]


def rim(i, w=11, h=2):
    p = Pix(w, h, 'inox', 4)
    return p.add(0, 0, 1, w, 1).add(0, h - 1, -1, w, 1)


def stand():
    """Three legs of black iron, the pan on them, the post at the back with its two burners: a steel hood, the clay in it red hot."""
    out = barrel(rim, 13.3, 7, 2, ('inox', 4), ('iron', 1)) + pan()
    for k in range(3):
        a = math.radians(90 + 120 * k)
        c, s = math.cos(a), math.sin(a)
        leg = lambda w, h: Pix(w, h, 'iron', 2).add(0, 0, 1, 1, h)
        out.append(rod((14 * c, 0, 14 * s), (8 * c, 7.4, 8 * s), 2, leg, hint=(c, 0, s)))
        out.append(box((14 * c - 2, 0, 14 * s - 2), (14 * c + 2, 1, 14 * s + 2), {'side': Pix(4, 1, 'iron', 2), 'top': Pix(4, 4, 'iron', 3), 'bottom': Pix(4, 4, 'iron', 0)}))
    # the post, bent over at the top to hold the steel
    post = lambda w, h: Pix(w, h, 'iron', 2).add(0, 0, 1, 1, h)
    out.append(rod((0, 7, -14), (0, 60, -14), 2, post))
    out.append(rod((0, 59.5, -15), (0, 59.5, 1.5), 2, post, hint=(0, 1, 0)))
    out.append(box((-1.5, 56, -1.5), (1.5, 60, 1.5), {'side': soft_steel(3, 4), 'ends': Pix(3, 3, 'inox', 3)}))
    for y in (13, 31):
        out += burner(y)
    return out


def burner(y):
    """One of the two: a shallow steel box, open toward the meat; three bars of clay in it, glowing, a line of flame along the foot of each."""
    w, h = 15, 15
    face = Pix(w, h, 'inox', 4)
    face.rect(1, 1, w - 2, h - 2, 'char', 1)
    face.add(0, 0, 1, w, 1).add(0, 0, 1, 1, h).add(0, h - 1, -1, w, 1).add(w - 1, 0, -1, 1, h)
    glow = Pix(w, h)
    for r in range(3):
        for yy in range(4):
            for x in range(2, w - 2):
                # (hottest in the middle of a bar; the mesh over it shows as the dark lattice)
                hot = 3.2 - 0.32 * abs(x - (w - 1) / 2) - (0.9 if yy == 0 else 0) + (0.6 if yy == 2 else 0)
                if (x + yy) % 3: glow.put(x, 2 + 4 * r + yy, 'fire', max(0, hot))
    side = Pix(4, h, 'inox', 3).add(0, 0, 1, 1, h)
    top = Pix(w, 4, 'inox', 5)
    back = Pix(w, h, 'inox', 2).add(0, 0, 1, w, 1)
    out = [box((-w / 2, y, -13), (w / 2, y + h, -9.4), {'front': face, 'back': back, 'left': side, 'right': side, 'top': top, 'bottom': Pix(w, 4, 'inox', 1)})]
    q = box((-w / 2, y, -9.3), (w / 2, y + h, -9.3), {'front': glow}, glow=True)
    return out + [q]


def trompo():
    return stand() + spit() + rail() + [dict(p, tr=[*p['tr'], ((0, 0, 0), (0, 90, 0)), ((0, 0, 0), (0, 0, 0))]) for p in ()]


# ---------------------------------------------------------------- what it throws

def blade():
    """A slab off it, as the knife leaves it: a crescent as long as his arm, seared along the outside of the curve, wet inside, thin. Lies flat, its edge ahead (+z)."""
    w, d = 30, 13
    p = Pix(w, d)
    rs = np.random.RandomState(9)
    for y in range(d):
        for x in range(w):
            u = (x + 0.5 - w / 2) / (w / 2)
            front, back = 11.6 * (1 - u * u) ** 0.62 + 0.4, 6.6 * (1 - (u * 1.12) ** 2) if abs(u) < 0.89 else -1
            r = d - y - 0.5                                                 # from the front edge of the picture (its top) back
            if back - 0.4 <= r <= front:
                into = front - r
                if into < 1.2: p.put(x, y, 'char', 3 if (x // 3) % 3 else 2)
                elif into < 2.2: p.put(x, y, 'pastor', 6 if (x * 5) % 7 else 7)
                else: p.put(x, y, 'pastor', 5 - 0.55 * (into - 2.2) + (0.8 if (x + 2 * int(into)) % 6 == 0 else 0))
    return cut(p, -w / 2, d / 2, -1, 1, edge=(1, -1, 0, -1), tr=[((0, 0, 0), (90, 0, 0))])


def knife():
    """The knife that shaves it: a long thin blade, a wooden handle riveted twice. Hangs point down."""
    L, H = 26, 9
    p = Pix(4, L + H)
    for y in range(L):
        wide = 3 if y > 2 else 1 + y // 1
        for x in range(4):
            if x < min(4, wide + 1): p.put(x, L + H - 1 - y, 'inox', 6 if x == 0 else 5 if x == 1 else 4 if x == 2 else 3)
    for y in range(H):
        for x in range(1, 4): p.put(x, y, 'madera', 4 if x == 1 else 3 if x == 2 else 2)
    p.put(2, 2, 'laton', 5).put(2, 6, 'laton', 5)
    return cut(p, -2, (L + H) / 2, -0.5, 0.5)


# ---------------------------------------------------------------- the bell

def bell():
    """The bell on the counter of every kitchen: a dome of polished brass on a black foot, a button on it."""
    out = barrel(lambda i: Pix(5, 2, 'iron', 2).add(0, 0, 1, 5, 1), 6.6, 0, 2, ('iron', 3), ('iron', 0))
    for n, (a, y0, h, w) in enumerate(((5.7, 2, 2, 5), (5.4, 4, 1, 4), (4.9, 5, 1, 4), (4.1, 6, 1, 3), (2.9, 7, 1, 2))):
        def side(i, w=w, h=h, n=n):
            p = Pix(w, h, 'laton', (3, 3, 3, 4, 4)[n])
            if n == 0: p.add(0, h - 1, -1, w, 1)
            # (the window in it, up on the side the light comes from)
            if i == 7 and n in (1, 2): p.rect(w // 2 - 1, 0, 2, 1, 'laton', 6)
            if i in (2, 3): p.add(0, 0, -1, w, h)
            return p
        out += barrel(side, a, y0, h, ('laton', (3, 3, 4, 4, 4)[n]))
    out += tube(lambda i: Pix(1, 1, 'inox', 3), 1.2, 8)
    out += barrel(lambda i: Pix(2, 1, 'inox', 4), 2.2, 9, 1, ('inox', 5), ('inox', 2))
    return out


# ---------------------------------------------------------------- his two salsas

def bottle(name, tip):
    """A squeeze bottle, held upside down as he holds it: the nozzle at the bottom, the salsa seen through the plastic, a paper label round it with a chile on it."""
    chile = Pix.art(['.......', '.....gg', '...rrg.', '.rrrr..', '.rr....', '.......'], {'r': ('salsa' if name == 'salsa' else 'penca', 3), 'g': ('penca', 1 if name == 'salsa' else 4)})
    def side(i, w=3, h=11):
        p = Pix(w, h, name, 3).add(0, 0, 1, w, 2).add(0, h - 2, -1, w, 2)
        if i in (6, 7): p.add(0, 0, 1, 1, h)
        if i in (2, 3): p.add(w - 1, 0, -1, 1, h)
        # the label, all the way round
        for y in range(3, 9):
            for x in range(w): p.put(x, y, 'paper', 5 if y not in (3, 8) else 4)
        at = {7: 0, 0: 2, 1: 5}.get(i)
        if at is not None:
            for y in range(6):
                for x in range(w):
                    if at + x < 7 and chile.on[y, at + x]: p.put(x, 3 + y, name if chile.t[y, at + x] == 3 and name == 'salsa' else 'penca', chile.t[y, at + x])
        return p
    out = barrel(side, 3.62, 0, 11, (name, 2), (name, 2))
    out += barrel(lambda i: Pix(2, 2, tip, 4).add(0, 1, -1, 2, 1), 2.9, -2, 2, (tip, 4), (tip, 2))
    out += barrel(lambda i: Pix(1, 2, tip, 4), 1.6, -4, 2, None, (tip, 2))
    out += barrel(lambda i: Pix(1, 3, tip, 5), 0.8, -7, 3, None, (tip, 1))
    return out


def rail():
    """What the knife runs on: an arm off the top of the steel, a rail down past the meat, a wheel at its foot on the edge of the pan."""
    steel = lambda w, h: soft_steel(w, h)
    return [rod((0, 59.4, 0), (0, 59.4, 12.6), 1.6, steel, hint=(0, 1, 0)), rod((0, 59.8, 12.6), (0, 10.4, 12.6), 1, steel),
            box((-1.4, 58.2, -1.4), (1.4, 60.6, 1.4), {'side': Pix(3, 2, 'laton', 3), 'top': Pix(3, 3, 'laton', 4), 'bottom': Pix(3, 3, 'laton', 1)}),
            box((-1, 9.1, 11.4), (1, 11.1, 13.4), {'side': Pix(2, 2, 'iron', 3), 'ends': Pix(2, 2, 'iron', 2)})]


PROPS = {'trompo_rail': rail, 'salsa_bottle_red': lambda: bottle('salsa', 'laton'), 'salsa_bottle_green': lambda: bottle('verde', 'penca'), 'trompo_stand': stand, 'trompo_spit': spit, 'trompo_blade': blade, 'trompo_knife': knife, 'kitchen_bell': bell}
