"""Scene 5's memories (boss/TaleScene, client/TaleFx): who stands in them, shadows in the smoke, all grey but the gold. (2026-12-24, second version: the first were statues that slid;
the user: "redo the textures with codixel and the models too ... the horses don't even move at all they just float") Everybody who moves comes in pieces: a limb's mesh hangs
from its joint (the origin) straight down, and the scene bends it; the rest stands on 0, fronts face +z. One texel is a sixteenth of a block before the scene sizes them.
Light from the top left, detail at one texel. Built by tools/gen_tale_props.py; the smoke they stand in is tale_props/paint.js."""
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


# (2026-12-24, the user: "we still want them to be grey, no color except for the gold because this is a prophecy reading or memory") one grey for all of it, from the smoke's own
# shadow to its light (tale_props/paint.js), each stuff its own stretch of it: what tells a horse from its rider is how dark they are. Gold is the only colour there is.
GREY = ['#0b0b0f', '#16161b', '#222229', '#303038', '#404048', '#53535a', '#69686e', '#828086', '#9d9a9e', '#b9b5b6', '#d4d0ce', '#eeebe6']


def grey(name, lo, hi, n=6):
    """A ramp of n steps from lo to hi along GREY (0..11, a half is half way)."""
    out = []
    for i in range(n):
        v = lo + (hi - lo) * i / (n - 1)
        a, k = GREY[int(v)], v - int(v)
        b = GREY[min(11, int(v) + 1)]
        out.append('#' + ''.join('%02x' % round(int(a[j:j + 2], 16) * (1 - k) + int(b[j:j + 2], 16) * k) for j in (1, 3, 5)))
    ramp(name, out)


ramp('gilt', ['#4a2c10', '#84560f', '#bf861c', '#eeb834', '#ffdf76', '#fff6c8'])
for _n, _lo, _hi, _k in (('jade', 1, 9, 6), ('quetzal', 2, 9.5, 6), ('macaw', 1, 7, 6), ('turq', 1.5, 8.5, 6), ('brown', 1, 7.5, 6), ('pale', 2.5, 9.5, 6), ('hair', 0, 3.6, 5), ('beard', .5, 5.5, 5), ('bay', .4, 6.8, 7), ('coal', 0, 4.8, 7),
                         ('dapple', 2.6, 10, 7), ('iron2', 1, 10.8, 7), ('lime', 1.4, 9, 7), ('robe', .4, 6.4, 7), ('stela', .4, 6.6, 7), ('spud', 1.2, 9, 7), ('russet', .8, 8, 7), ('cedar', .5, 5.8, 6), ('linen', 5, 11, 6)):
    grey(_n, _lo, _hi, _k)
ramp('ember', ['#84560f', '#bf861c', '#eeb834', '#ffdf76', '#fff6c8'])


# ---------------------------------------------------------------- what a face of it looks like: (w, h, base tone, seed) -> Pix

def lit(p, side=0):
    """Light from the top left: the arris at the top a tone up, the foot of it going down."""
    for y in range(p.h):
        for x in range(p.w):
            if p.on[y, x]:
                p.t[y, x] += (0.9 if y == 0 and p.h > 2 else 0) + (0.5 if x == 0 and p.w > 2 else 0) - (0.5 if x == p.w - 1 and p.w > 3 else 0) - 0.9 * max(0, y / max(1, p.h - 1) - 0.62) + side
    return p


def coat(r):
    """Hide: muscle in soft plates, the hair of it one way."""
    def f(w, h, base=3, seed=0):
        p = Pix(w, h, r, base)
        for y in range(h):
            for x in range(w):
                p.t[y, x] += 0.75 * math.sin(x * 0.55 + seed) * math.cos(y * 0.42 + seed * 1.7) + (0.45 if (x + 3 * y + seed) % 13 == 0 else -0.45 if (2 * x + y + seed) % 11 == 0 else 0)
        return lit(p)
    return f


def skin(r):
    """Muscle: a lit ridge down the middle left of it, shadow where it turns away."""
    def f(w, h, base=3, seed=0):
        p = Pix(w, h, r, base)
        for y in range(h):
            for x in range(w):
                u = (x + 0.5) / w
                p.t[y, x] += 0.9 - 2.2 * abs(u - 0.36) + (0.35 if (y + seed) % 7 == 2 else 0)
        return lit(p)
    return f


def cloth(r, trim=None, row=2):
    """Folds down it, deeper toward the hem; a woven border when it has a trim."""
    def f(w, h, base=3, seed=0):
        p = Pix(w, h, r, base)
        for x in range(w):
            k = (x + seed) % 5
            for y in range(h):
                p.t[y, x] += (0.9 if k == 0 else 0.2 if k == 1 else -0.9 if k == 3 else -0.2) * min(1, 0.45 + y / max(1, h))
        if trim:
            for x in range(w):
                for j in range(row):
                    p.put(x, h - 1 - j, trim, 3 + ((x // 2 + j) % 2) * 1.2 - (0.8 if x > w * 0.7 else 0))
        return lit(p)
    return f


def plate(r='iron2'):
    """Beaten iron: a soft window of light top left, lames, a rivet at each end, a dent here and there."""
    def f(w, h, base=3, seed=0):
        p = Pix(w, h, r, base)
        for y in range(h):
            for x in range(w):
                u, v = (x + 0.5) / w, (y + 0.5) / h
                p.t[y, x] += 1.5 * max(0, 1 - math.hypot((u - 0.3) * 1.6, (v - 0.28) * 1.4) * 1.5) - 0.7 * u
                if h > 6 and (y + seed) % 6 == 5:
                    p.t[y, x] -= 1.4
                elif h > 6 and (y + seed) % 6 == 0:
                    p.t[y, x] += 0.7
                if h > 6 and (y + seed) % 6 == 2 and x in (1, w - 2) and w > 5:
                    p.t[y, x] += 1.2
        return lit(p)
    return f


def stone(r='lime', bw=9, bh=5):
    """Courses of dressed stone, each its own tone, a chip out of a corner, a stain under a joint."""
    def f(w, h, base=3, seed=0):
        p = Pix(w, h, r, base)
        for y in range(h):
            row = (y + seed) // bh
            for x in range(w):
                q = (x + (row % 2) * bw // 2 + seed * 3)
                v, u = (y + seed) % bh, q % bw
                p.t[y, x] += (0.6, 0, -0.5, 0.25, -0.2)[(q // bw * 7 + row * 5 + seed) % 5]
                if v == bh - 1 or u == bw - 1:
                    p.t[y, x] -= 1.3
                elif v == 0:
                    p.t[y, x] += 0.7
                if (q // bw * 3 + row) % 5 == 0 and u == bw - 2 and v == bh - 2:
                    p.t[y, x] -= 1
        return lit(p)
    return f


def stucco(r='lime', band='robe'):
    """Limewashed, rain-streaked, a red band along the top of it."""
    def f(w, h, base=4, seed=0):
        p = Pix(w, h, r, base)
        for y in range(h):
            for x in range(w):
                p.t[y, x] += -0.8 if (x * 7 + seed) % 17 == 0 and y > 2 and y < h * (0.5 + 0.08 * (x % 5)) else 0.4 if (x + y * 3 + seed) % 19 == 0 else 0
                if band and h > 6 and y in (2, 3):
                    p.put(x, y, band, 3 - (0.8 if y == 3 else 0) + (0.8 if x % 6 == 0 else 0))
        return lit(p)
    return f


def planks(w, h, base=3, seed=0):
    p = Pix(w, h, 'cedar', base)
    for x in range(w):
        for y in range(h):
            p.t[y, x] += -1.7 if x % 7 == 6 else 0.8 if x % 7 == 0 else (0.35, 0, -0.35)[(x // 7 + y // 9 + seed) % 3] + (-0.6 if (x * 5 + y + seed) % 23 < 3 else 0)
            if y % 26 in (5, 6, 7):
                p.put(x, y, 'gilt', 3.4 if y % 26 == 5 else 2.4 if y % 26 == 6 else 1.2)
                if x % 7 == 3 and y % 26 == 6:
                    p.t[y, x] = 5
    return p


def block(f, t, tex, base=3, seed=0, tr=(), **more):
    """A box of the same stuff on every side: the top a tone up, the side away from the light and the bottom down."""
    w, h, d = (max(1, int(round(b - a))) for a, b in zip(f, t))
    q = {'front': tex(w, h, base, seed), 'back': tex(w, h, base - 0.4, seed + 1), 'left': tex(d, h, base + 0.1, seed + 2), 'right': tex(d, h, base - 0.8, seed + 3),
         'top': tex(w, d, base + 0.9, seed + 4), 'bottom': tex(w, d, base - 1.6, seed + 5)}
    q.update(more)
    return box(f, t, q, tr=tr)


def art(rows, **key):
    return Pix.art(rows, key)


def strip(r, tone, w, h):
    return Pix(w, h, r, tone)


# ---------------------------------------------------------------- a horse, in pieces (skins: its coat)

COATS = {'': 'bay', 'coal': 'coal', 'dapple': 'dapple'}


def horse_body(r):
    """From the ground under the middle of it: the withers 30 up."""
    c, red, gold = coat(r), cloth('robe', 'gilt'), 'gilt'
    out = [block((-5.5, 17, -12), (5.5, 29, 9), c, 3.2, 1), block((-6, 17.5, -18), (6, 30.5, -8), c, 3.4, 4, tr=[((0, 24, -12), (-7, 0, 0))]), block((-5, 15.5, 7), (5, 29, 15), c, 3.2, 7, tr=[((0, 24, 9), (10, 0, 0))])]
    # what he sits on: a red cloth to the knee with a gold hem, a high saddle; the strap across the chest with a disc on it
    for s in (-1, 1):
        out.append(block((s * 6.5 - 0.5, 15, -6), (s * 6.5 + 0.5, 29, 5), red, 3.2, 2))
    out += [block((-6.5, 29, -6), (6.5, 30, 5), red, 3.8, 3), block((-4, 30, -4), (4, 31, 4), cloth('cedar'), 3, 1), block((-4, 30, -7), (4, 35, -5), cloth('cedar'), 3, 2), block((-3, 30, 4), (3, 33, 6), cloth('cedar'), 3, 3)]
    out.append(block((-5.5, 21, 15), (5.5, 23, 16), cloth('robe'), 3, 3, tr=[((0, 24, 9), (10, 0, 0))]))
    out += turned(cut(art(['.yy.', 'ywwy', 'ywyy', '.yy.'], y=(gold, 3), w=(gold, 5)), -2, 24, 16, 17), ((0, 24, 9), (10, 0, 0)))
    return out


def horse_head(r):
    """The neck and the head on it, from where the neck comes out of the chest."""
    c = coat(r)
    lean = [((0, 0, 0), (26, 0, 0))]
    out = [block((-3, -6, -5), (3, 9, 5), c, 3.2, 2, tr=lean), block((-2.5, 8, -4), (2.5, 19, 4), c, 3.4, 3, tr=lean)]
    mane, q = Pix(6, 25), 'hair' if r != 'dapple' else 'dapple'
    for y in range(25):
        n = 3 + (y * 5 % 4) - (y > 21)
        for x in range(n):
            mane.put(x, y, q, (3 if q == 'hair' else 6) - x * 0.55 + (0.8 if y % 3 == 0 else 0))
    out += turned(cut(mane, 4, 21, -0.5, 0.5), ((0, 0, 0), (0, 90, 0)), lean[0])
    # the head: a cheek, a nose that narrows, the nostril, an eye with the light in it, the bridle, a blaze
    top = (0, 18.4, 8.8)
    hd = [(top, (30, 0, 0))]
    blaze = coat(r)(4, 12, 3.4, 1)
    for y in range(1, 11):
        blaze.put(1, y, 'linen', 4)
        if y > 6:
            blaze.put(2, y, 'linen', 3)
    x, y, z = top
    out.append(block((x - 3, y - 8, z - 4), (x + 3, y + 1, z + 3), c, 3.4, 5, tr=hd))
    out.append(block((x - 2, y - 5, z + 2), (x + 2, y, z + 14), c, 3.2, 6, tr=hd, front=art(['bbbb', 'bnnb', 'nbbn', 'dddd', 'dddd'], b=(r, 2), n=('hair', 0), d=(r, 1)), top=blaze))
    for s in (-1, 1):
        ex = x + s * 3
        eye = art(['kk', 'kw'] if s > 0 else ['kk', 'wk'], k=('hair', 0), w=('linen', 5))
        out.append(pix.part((ex + s * 0.05, y - 3, z), (ex + s * 0.05, y - 1, z + 2), {'right' if s > 0 else 'left': eye.img()}, tr=hd))
        out.append(block((ex - (0.6 if s < 0 else 0), y - 7, z + 2), (ex + (0.6 if s > 0 else 0), y + 0.4, z + 3), cloth('robe'), 3, 1, tr=hd))
        out += turned(cut(art(['.t', 'tt', 'tt', 'tt'], t=(r, 3)), x + s * 1.8 - 1, y + 5, z - 3, z - 2), hd[0])
    out.append(block((x - 2.4, y - 5.4, z + 9), (x + 2.4, y + 0.3, z + 10), cloth('robe'), 3, 2, tr=hd))
    return out


def horse_tail(r):
    q = 'hair' if r != 'dapple' else 'dapple'
    p = Pix(5, 17)
    for y in range(17):
        a, b = (1, 4) if y < 3 else (0, 5) if y < 13 else (0 + (y > 14), 5 - (y - 12) // 2)
        for x in range(a, b):
            p.put(x, y, q, (3 if q == 'hair' else 5) + (0.9 if (x + y // 3) % 3 == 0 else -0.6 if (x + y // 3) % 3 == 1 else 0) - y * 0.05)
    return turned(cut(p, -2.5, 0, -1, 1), ((0, 0, 0), (0, 0, 0))) + turned(cut(p, -2.5, 0, -1, 1), ((0, 0, 0), (0, 90, 0)))


def leg_part(r, w, h, d, base, sock=False, hoof=False):
    """A length of leg from its joint down: muscle, the bone at the front of it, a tendon behind; a hoof with its rings."""
    def side(w, h, b, seed):
        p = coat(r)(w, h, b, seed)
        p.t[:, w - 1] -= 0.6
        if h > 3:
            p.t[1:3, 0] += 0.5
        if sock:
            for y in range(h):
                if y > h * 0.55 + (y % 2):
                    p.r[y, :], p.t[y, :] = pix.KEYS.index('linen'), 3.6
        return p
    out = [block((-w / 2, -h, -d / 2), (w / 2, 0.8, d / 2), side, base, 2)]
    if hoof:
        hf = lambda w, h, b=2, s=0: art(['i' * w, 'j' * w][:h] if h <= 2 else ['i' * w] * h, i=('hair', 3.6), j=('hair', 1.6))      # noqa: E731
        out.append(block((-w / 2 - 0.5, -h - 2, -d / 2), (w / 2 + 0.5, -h, d / 2 + 1.5), hf, 2, 1))
    return out


# ---------------------------------------------------------------- the men of iron

def iron_man(captain):
    """From the seat of the saddle (the origin) up: a breastplate, an arm on the reins, a thigh and a boot either side of the horse; his right arm is another piece."""
    P, out = plate(), []
    chest = P(10, 12, 3.6, 2)
    for y in range(12):
        chest.t[y, 5] += 1.4                                    # the ridge down the front of it
        chest.t[y, 6] -= 0.8
    out += [block((-5, 1, -3), (5, 13, 3), P, 3.4, 2, front=chest), block((-5.5, -1, -3.5), (5.5, 2, 3.5), P, 3, 5), block((-3, 12.5, -2.5), (3, 14, 2.5), cloth('linen'), 4, 1)]
    for s in (-1, 1):
        out.append(block((s * 6.5 - 2, -9, -1.5), (s * 6.5 + 2, 2, 2.5), cloth('robe', 'gilt'), 3, 2, tr=[((s * 5, 1, 0), (-32, 0, 5 * s))]))
        out.append(block((s * 7.5 - 1.5, -17, 4), (s * 7.5 + 1.5, -7, 7), cloth('cedar'), 2.4, 3))
        out.append(block((s * 7.5 - 1.5, -18, 4), (s * 7.5 + 1.5, -16, 9), cloth('cedar'), 1.8, 4))
        out.append(block((s * 6.8 - 2.2, 9, -2.8), (s * 6.8 + 2.2, 14, 2.8), P, 4, 3, tr=[((s * 6, 13, 0), (0, 0, 10 * s))]))
    out += limb_down((6.8, 12, 0), 6, 7, P, (-34, 0, 4), (-52, 0, -26), glove=True)
    # his head: a beard, two eyes, nothing in them
    face = art(['ssssssss', 'sssss' + 'sss', 'skkssskk'[:8], 'swkssswk'[:8], 'sssttsss', 'bbsttsbb', 'bbbbbbbb', '.bbbbbb.'], s=('pale', 3.4), t=('pale', 4.4), k=('hair', 0), w=('linen', 5), b=('beard', 2.6))
    side = art(['ssssssss', 'ssssssss', 'sssshhhh', 'ssshhhhh', 'ssssshhh', 'bbbsshhh', 'bbbbbhhh', '.bbbb...'], s=('pale', 2.8), h=('beard', 1.6), b=('beard', 2.2))
    out.append(box((-4, 14, -4), (4, 22, 4), {'front': face, 'left': side.flip(), 'right': side, 'back': cloth('beard')(8, 8, 2, 1), 'top': strip('beard', 2, 8, 8), 'bottom': strip('beard', 0, 8, 8)}))
    # the morion: a brim turned up fore and aft, the comb, a feather off it
    brim = P(12, 14, 4, 1)
    out += [block((-6, 21, -5), (6, 22, 5), P, 4, 1), block((-3, 21.5, 4), (3, 23, 8), P, 4.4, 2, tr=[((0, 21.5, 4), (-24, 0, 0))]), block((-3, 21.5, -8), (3, 23, -4), P, 3.4, 2, tr=[((0, 21.5, -4), (24, 0, 0))]), block((-4.5, 22, -4.5), (4.5, 26, 4.5), P, 3.8, 3)]
    comb = art(['....iiii....', '..iijjjjii..', '.ijjjjjjjji.', 'ijjjjjjjjjji'], i=('iron2', 6), j=('iron2', 4))
    out += turned(cut(comb, -6, 30, -0.5, 0.5), ((0, 0, 0), (0, 90, 0)))
    if captain:
        plume = art(['...rrr....', '..rqqrr...', '.rqqqqrr..', 'rqqrrqqrr.', 'rqr..rqqrr', '.r....rqqr', '.......rqr', '........rr'], r=('macaw', 3), q=('macaw', 4.4))
        out += turned(cut(plume, -5, 7, -0.5, 0.5), ((0, 0, 0), (0, 90, 0)), ((0, 0, 0), (0, 0, -9)), ) if False else moved(turned(cut(plume, -1, 6, -0.5, 0.5), ((0, 0, 0), (0, 90, 0))), (-4.6, 24, -1))
        cape = Pix(14, 24)
        for y in range(24):
            for x in range(14):
                if y < 21 + (x * 5 % 4):
                    cape.put(x, y, 'robe', 3.4 + (1 if x % 5 == 0 else -1 if x % 5 == 3 else 0) - y * 0.03)
                    if y >= 19 + (x * 5 % 4):
                        cape.put(x, y, 'gilt', 3 + (x % 2))
        out += cut(cape, -7, 13, -4.2, -3.2, tr=[((0, 13, -3.5), (13, 0, 0))])
    return out


def limb_down(at, a, b, tex, ra, rb, glove=False, tr=(), hand='pale'):
    """An arm fixed in one bend: the upper arm a long, the forearm b, turned ra and then rb on top of it."""
    x, y, z = at
    out = [block((x - 2, y - a, z - 2), (x + 2, y + 1, z + 2), tex, 3.6, 1, tr=[(at, ra), *tr]),
           block((x - 1.8, y - a - b, z - 1.8), (x + 1.8, y - a + 1, z + 1.8), tex, 3.4, 2, tr=[((x, y - a, z), rb), (at, ra), *tr])]
    out.append(block((x - 1.6, y - a - b - 2.5, z - 1.6), (x + 1.6, y - a - b, z + 1.6), plate('iron2') if glove else skin(hand), 3, 3, tr=[((x, y - a, z), rb), (at, ra), *tr]))
    return out


def lance_arm():
    """The captain's right arm, holding a pole upright (the origin: his shoulder)."""
    P = plate()
    out = limb_down((0, 0, 0), 6, 7, P, (-20, 0, -8), (-70, 0, 0), glove=True)
    out.append(rod((-1.2, -26, 6.6), (-1.2, 44, 6.6), 1, lambda a, L: Pix(a, L, 'cedar', 3)))
    out += cut(art(['..w..', '..w..', '.www.', '.wjw.', 'wwjww', '..j..'], w=('iron2', 6), j=('iron2', 3)), -3.7, 50, 6.1, 7.1)
    return out


FLAG_W, FLAG_N = 5, 6


def flag(k):
    """The banner, one upright strip of it (k of FLAG_N) from its own hoist edge: the scene bends them after one another."""
    W, H = FLAG_W * FLAG_N, 20
    p = Pix(W, H)
    for x in range(W):
        for y in range(H):
            tail = abs(((y - 10) % 20) - 10) if x > W - 9 else 0
            if x > W - 9 and x - (W - 9) > abs(y - 9.5) * 0.95:
                continue
            p.put(x, y, 'linen', 4 - (0.9 if (x + y // 5) % 6 == 5 else 0) - (0.6 if y > 16 else 0))
            if y in (0, 1, 18, 19):
                p.put(x, y, 'gilt', 3 + (x % 3 == 0))
            if 5 <= y <= 14 and 5 <= x <= 17 and (abs(x - 11) <= 1 or abs(y - 9.5) <= 1.2):
                p.put(x, y, 'robe', 3.4 if (x + y) % 5 else 4.4)
    q = Pix(FLAG_W, H)
    q.r, q.t = p.r[:, k * FLAG_W:(k + 1) * FLAG_W].copy(), p.t[:, k * FLAG_W:(k + 1) * FLAG_W].copy()
    return [pix.part((0, -H, 0.02), (FLAG_W, 0, 0.02), {'front': q.img()}), pix.part((0, -H, -0.02), (FLAG_W, 0, -0.02), {'back': q.flip().img(-0.7)})]


# ---------------------------------------------------------------- Moctezuma

def mocte_body():
    """From his hips (the origin) up."""
    sk, gold = skin('brown'), 'gilt'
    chest = sk(10, 13, 3.4, 1)
    for x in range(10):                                          # the collar of him: turquoise and gold, row under row, a disc of the sun
        for y in range(6):
            if abs(x - 4.5) < 5.6 - y * 0.55:
                chest.put(x, y, ('gilt', 'turq', 'gilt', 'macaw', 'gilt', 'gilt')[y], (4, 3.4, 3, 3.4, 4, 2.4)[y] + (0.8 if (x + y) % 2 else 0))
    out = [block((-5, 0, -3), (5, 13, 3), sk, 3.4, 1, front=chest)]
    out += cut(art(['.yyyy.', 'ywwwwy', 'ywtty' + 'y', 'ywttwy', 'yywwyy', '.yyyy.'], y=(gold, 3), w=(gold, 5), t=('turq', 4)), -3, 9, 3, 4)
    out.append(block((-5.5, -3, -3.5), (5.5, 2, 3.5), cloth('linen', 'macaw'), 4, 1))
    flap = cloth('linen', 'turq', 4)(6, 12, 4, 2)
    out += cut(flap, -3, 0, 3.4, 4.2)
    # the cape knotted at his shoulder, turquoise, a gold hem with a wave along it
    cape = Pix(18, 27)
    for y in range(27):
        a = max(0, 3 - y // 2)
        for x in range(a, 18 - a):
            cape.put(x, y, 'turq', 3 + (1 if x % 6 == 0 else -1 if x % 6 == 3 else 0) + 0.3 - y * 0.02)
            if y > 21:
                cape.put(x, y, 'gilt' if y in (22, 26) else 'macaw', 3.4 + ((x // 2 + y) % 2) * 1.1)
    out += cut(cape, -9, 13.5, -4.4, -3.4, tr=[((0, 13, -3.5), (7, 0, 0))])
    for s in (-1, 1):
        out.append(block((s * 5.4 - 2, 11, -3.2), (s * 5.4 + 2, 14, 3.2), cloth('turq', 'gilt', 1), 3.4, 3))
    out.append(block((-2, 12.5, -2), (2, 14.5, 2), sk, 2.8, 2))
    # his face: the brow up, the eyes wide, a bar of turquoise through his nose
    face = art(['hhhhhhhh', 'hssssssh', 'hkksskkh', 'swksswks', 'swksswks', 'sssttsss', 'ssjjjjss', 'sssddsss', '.ssssss.'], h=('hair', 1), s=('brown', 3.6), t=('brown', 4.8), k=('hair', 0), w=('linen', 5), j=('turq', 4), d=('brown', 1))
    side = art(['hhhhhhhh', 'sshhhhhh', 'ssshhhhh', 'ssshhhhh', 'sssgghhh', 'sssgghhh', 'sssshhhh', 'ssssshhh', '.ssss.hh'], h=('hair', 1.4), s=('brown', 3), g=('gilt', 4))
    out.append(box((-4, 14, -4), (4, 23, 4), {'front': face, 'left': side.flip(), 'right': side, 'back': cloth('hair')(8, 9, 1.6, 1), 'top': strip('hair', 1.5, 8, 8), 'bottom': strip('brown', 1, 8, 8)}))
    for s in (-1, 1):
        out.append(block((s * 4.6 - 0.7, 17, -1), (s * 4.6 + 0.7, 19.6, 1.6), lambda w, h, b=4, q=0: Pix(w, h, 'gilt', b), 4, 1))
    # the feathers: a band of gold and turquoise, a row of red, a row of blue with gold discs, and the long green ones
    band = Pix(12, 3)
    for x in range(12):
        band.put(x, 0, 'gilt', 5 - (x % 3 == 2))
        band.put(x, 1, 'turq' if x % 3 else 'gilt', 4)
        band.put(x, 2, 'gilt', 3 - (x % 3 == 2))
    out += cut(band, -6, 25, 3.6, 4.8)
    for s in (-1, 1):
        out.append(block((s * 5 - 1, 22, -4), (s * 5 + 1, 25, 4), lambda w, h, b=3, q=0: Pix(w, h, 'gilt', b), 3, 1))
    W, H, m = 65, 37, 32
    fan = Pix(W, H)
    N = 17
    for k in list(range(0, N, 2)) + list(range(1, N, 2)):          # every other one lies on the two beside it
        a = math.radians(-86 + k * 172 / (N - 1))
        L = 31 - abs(k - (N - 1) / 2) * 0.55 - (1.6 if k % 2 == 0 else 0)
        for r in np.arange(4, L, 0.4):
            wide = 0.5 if r < 9 else 1.0 if r < 13 else 1.55 if r < L - 3 else 0.9 if r < L - 1 else 0.3
            for off in np.arange(-wide, wide + 0.01, 0.5):
                x, y = m + math.sin(a) * r + math.cos(a) * off, H - 3 - math.cos(a) * r + math.sin(a) * off
                xi, yi = int(round(x)), int(round(y))
                e = 1.0 if abs(off) < 0.3 else -0.5 if off > 0 else 0.4
                if r < 9:
                    fan.put(xi, yi, 'macaw', 3 + e * 0.8 - (r < 5.5))
                elif r < 11.2:
                    fan.put(xi, yi, 'gilt', 3.6 + e * 0.8)
                elif r < 14:
                    fan.put(xi, yi, 'turq', 2.6 + e)
                else:
                    fan.put(xi, yi, 'quetzal', 2.5 + e + 1.0 * (r - 14) / (L - 14) - (0.8 if k % 2 == 0 else 0))
    out += cut(fan, -m - 0.5, 24.5 + H - 3, -1.6, -0.6, edge=(0.5, -1, 0, -1), tr=[((0, 24, -1), (-7, 0, 0))])
    return out


def arm_up(tex, r, base=3.5):
    """An upper arm, 6 long, from the shoulder; a gold band on it."""
    return [block((-2, -6, -2), (2, 1.5, 2), tex, base, 1), block((-2.3, -4.5, -2.3), (2.3, -3, 2.3), lambda w, h, b=3, s=0: Pix(w, h, r, b), 3.4, 1)]


def arm_low(tex, r, base=3.5, hand='brown'):
    """A forearm, 7, and an open hand, from the elbow."""
    h = skin(hand)
    return [block((-1.7, -7, -1.7), (1.7, 0.6, 1.7), tex, base, 2), block((-2, -6.8, -2), (2, -4.6, 2), lambda w, q, b=3, s=0: Pix(w, q, r, b), 3.6, 1),
            block((-1.7, -9.5, -1), (1.7, -7, 1), h, 3.8, 3), block((-1.7, -11.2, -0.6), (1.7, -9.5, 0.6), h, 4, 5), block((1.2, -9.6, -0.5), (2.4, -8, 0.7), h, 3.6, 4)]


def thigh(tex, base=3.3):
    return [block((-2.3, -8, -2.3), (2.3, 1, 2.3), tex, base, 1)]


def shin(tex, foot, base=3.3, band='gilt'):
    out = [block((-1.9, -8, -1.9), (1.9, 0.8, 1.9), tex, base, 2), block((-2.2, -3.4, -2.2), (2.2, -1.6, 2.2), lambda w, h, b=3, s=0: Pix(w, h, band, b), 3.4, 1)]
    out.append(block((-2.1, -9.5, -2), (2.1, -7.6, 4), foot, 2.8, 3))
    return out


def tray():
    """What he gives them: gold on a woven mat, discs and beads heaped."""
    mat = Pix(18, 12, 'cedar', 4)
    for y in range(12):
        for x in range(18):
            mat.t[y, x] += 0.8 if (x // 2 + y // 2) % 2 else -0.6
    out = [box((-9, 0, -6), (9, 1.5, 6), {'top': mat, 'side': Pix(18, 2, 'cedar', 3), 'bottom': Pix(18, 12, 'cedar', 1)})]
    r = np.random.default_rng(3)
    disc = art(['.yyyy.', 'ywwwyy', 'ywkkyy', 'ywkkyo', 'yyyyoo', '.yooo.'], y=('gilt', 3), w=('gilt', 5), k=('gilt', 1), o=('gilt', 2))
    for i in range(9):
        x, z = r.uniform(-6, 6), r.uniform(-3.5, 3.5)
        out += turned(cut(disc, x - 3, 3, z - 0.6, z + 0.6), ((x, 0, z), (-90 + r.uniform(-24, 24), 0, r.uniform(-20, 20))), ((x, 0, z), (0, r.uniform(0, 360), 0)), ) if i < 6 else moved(cut(disc, x - 3, 6, z - 0.6, z + 0.6, tr=[((x, 2, z), (-30, r.uniform(-60, 60), 0))]), (0, 1, 0))
    return [q if i == 0 else moved([q], (0, 2.2, 0))[0] for i, q in enumerate(out)]


# ---------------------------------------------------------------- the warrior

def hero_body(cape=True):
    """From the hips up, seen from behind: a head of dark hair, iron on the shoulders. Nobody yet."""
    P, out = plate(), []
    out += [block((-5, 0, -3), (5, 13, 3), P, 3.2, 2), block((-5.4, -2, -3.4), (5.4, 2, 3.4), cloth('cedar', 'gilt'), 2.6, 1)]
    hair = cloth('hair')(8, 8, 2.4, 2)
    face = art(['hhhhhhhh', 'hhhhhhhh', 'hssssssh', 'ssssssss', 'ssssssss', 'ssssssss', 'ssssssss', '.ssssss.'], h=('hair', 2), s=('pale', 1))
    out.append(box((-4, 13.5, -4), (4, 21.5, 4), {'front': face, 'back': hair, 'left': hair, 'right': cloth('hair')(8, 8, 1.8, 1), 'top': cloth('hair')(8, 8, 3.2, 3), 'bottom': strip('hair', 0, 8, 8)}))
    for s in (-1, 1):
        out.append(block((s * 6.6 - 2.6, 9.5, -3.2), (s * 6.6 + 2.6, 14, 3.2), P, 4, 3, tr=[((s * 6, 13, 0), (0, 0, 12 * s))]))
        out.append(block((s * 6.6 - 2.2, 8, -2.8), (s * 6.6 + 2.2, 10, 2.8), P, 2.8, 4, tr=[((s * 6, 13, 0), (0, 0, 12 * s))]))
    if cape:
        out += moved(turned(hero_cape(0) + moved(hero_cape(1), (0, -9, 0)) + moved(hero_cape(2), (0, -18, 0)), ((0, 0, 0), (9, 0, 0))), (0, 13.2, -3.6))
    return out


def hero_cape(k):
    """The cloak, a third of it (9 long) from its own top edge: red, worn through at the hem."""
    p = Pix(14, 27)
    for y in range(27):
        a = 1 if y < 2 else 0
        for x in range(a, 14 - a):
            if y < 23 + (x * 7 % 5) - (3 if x in (3, 9) else 0):
                p.put(x, y, 'robe', 3 + (1.2 if x % 5 == 0 else 0.3 if x % 5 == 1 else -1.1 if x % 5 == 3 else -0.2) - y * 0.025)
    q = Pix(14, 9)
    q.r, q.t = p.r[k * 9:k * 9 + 9].copy(), p.t[k * 9:k * 9 + 9].copy()
    return cut(q, -7, 0.2 if k else 0, -0.6, 0.4)


def hero_sword():
    """In a fist (the origin), its point straight down: 24 of blade, the light along one edge."""
    b = Pix(5, 25)
    for y in range(25):
        w = 2.4 if y < 21 else 2.4 - (y - 20) * 0.6
        for x in range(5):
            if abs(x - 2) <= w:
                b.put(x, y, 'iron2', 6 if x == 0 else 5 if x == 1 else 3.6 if x == 2 else 2.6)
                if y < 10 and x == 2 and y % 3:
                    b.put(x, y, 'gilt', 4)
    g = art(['y.........y', 'yywyywyywyy', '..yyyyyyy..'], y=('gilt', 3), w=('gilt', 5))
    out = cut(b, -2.5, -4, -0.5, 0.5) + cut(g, -5.5, -2, -1, 1)
    out += [block((-0.8, -2, -0.8), (0.8, 4, 0.8), cloth('robe'), 3, 1), block((-1.4, 4, -1.4), (1.4, 6.6, 1.4), lambda w, h, b=3, s=0: Pix(w, h, 'gilt', b), 4, 1)]
    return out


def warrior():
    """All of him standing (scene 7 has him so): the pieces put together."""
    leg = lambda s: moved(thigh(cloth('cedar'), 2.6) + moved(shin(plate(), plate(), 3), (0, -8, 0)), (2.6 * s, 17.5, 0))      # noqa: E731
    arm = lambda s, r: moved(turned(arm_up(plate(), 'gilt') + moved(turned(arm_low(plate(), 'gilt', hand='pale'), ((0, 0, 0), (-16, 0, 0))), (0, -6, 0)), ((0, 0, 0), r)), (6.8 * s, 29, 0))      # noqa: E731
    out = moved(hero_body(), (0, 17.5, 0)) + leg(-1) + leg(1) + arm(1, (6, 0, 8)) + arm(-1, (-14, 0, -10))
    return out + moved(turned(hero_sword(), ((0, 0, 0), (-10, 0, -12))), (-10, 16.6, 5))


def throne():
    """His own chair at the head of its steps, empty: limestone, red up the middle of the stair, a sun of gold on the back of it."""
    out, S = [], stone('lime', 12, 5)
    for i in range(5):
        w = 72 - i * 8
        out.append(block((-w / 2, i * 5, -18 + i * 3), (w / 2, i * 5 + 5, 18 - i * 5), S, 3.2 + (i % 2) * 0.3, i))
        run = cloth('robe', 'gilt', 1)(16, 5, 3.2, 1)
        z = 18 - i * 5
        out.append(pix.part((-8, i * 5, z + 0.1), (8, i * 5 + 5, z + 0.1), {'front': run.img()}))
        out.append(pix.part((-8, i * 5 + 5.1, z - 5), (8, i * 5 + 5.1, z), {'top': cloth('robe')(16, 5, 4, 1).img()}))
    y = 25
    G = plate('gilt')
    out += [block((-9, y, -9), (9, y + 8, 3), stone('lime', 9, 4), 4, 3), block((-8, y + 8, -8), (8, y + 10, 3), cloth('robe', 'gilt', 1), 3.6, 2), block((-9, y + 8, -11), (9, y + 34, -7), stone('lime', 9, 6), 4, 1)]
    for s in (-1, 1):
        out.append(block((s * 10 - 2, y, -9), (s * 10 + 2, y + 15, 4), stone('lime', 6, 5), 4, 5 + s))
        out.append(block((s * 10 - 2.5, y + 15, -9.5), (s * 10 + 2.5, y + 17, 5), G, 3, 5 + s))
        # a serpent's head at the end of each arm
        out.append(block((s * 10 - 2.5, y + 12, 4), (s * 10 + 2.5, y + 17, 9), G, 3.4, 2))
        out.append(pix.part((s * 10 - 2.5, y + 12, 9.05), (s * 10 + 2.5, y + 17, 9.05), {'front': art(['yyyyy', 'yjyjy', 'yyyyy', 'wkwkw', 'ykkky'], y=('gilt', 3), j=('jade', 4), w=('linen', 5), k=('macaw', 1)).img()}))
    sun = art(['.......o.......', '...o...y...o...', '....y.oyo.y....', '.....yywyy.....', '...yywwwwwyy...', '..o.ywwwwwy.o..', '.oyywwkwkwwyyo.', 'oyywwwwwwwwwyyo', '.oyywwkkkwwyyo.', '..o.ywwwwwy.o..', '...yywwwwwyy...', '.....yywyy.....', '....y.oyo.y....',
               '...o...y...o...', '.......o.......'], o=('gilt', 2), y=('gilt', 3), w=('gilt', 5), k=('gilt', 1))
    out += cut(sun, -7.5, y + 33, -7, -5.8)
    for x in (-8, -3, 2, 7):
        out.append(block((x - 1, y + 34, -10), (x + 1, y + 38 + (3 if abs(x) < 4 else 0), -8), G, 3.6, 2))
    return out


# ---------------------------------------------------------------- the oldest potatoes, and their stone

def elder():
    """Older than anybody: a potato with a white beard to its belt and brows it can hardly see under, a shawl round it. Its arms are other pieces."""
    r = 'spud'
    b = coat(r)
    face = b(11, 14, 4, 1)
    rows_ = ['...........', '.ccc...ccc.', 'cccc...cccc', '..kk...kk..', '...........', '....ttt....', '...ttttt...', '.cccccccccc', 'ccccccccccc', 'ccccc.ccccc', '.cccccccccc', '..ccccccccc', '..cccccccc.', '...cccccc..']
    for y, row in enumerate(rows_):
        for x, k in enumerate(row):
            if k == 'c':
                face.put(x, y, 'linen', 4.4 - (0.9 if (x + y) % 3 == 0 else 0) - y * 0.05)
            elif k == 'k':
                face.put(x, y, 'hair', 0)
            elif k == 't':
                face.t[y, x] += 0.9 if y == 5 else 0.2
    face.put(5, 9, 'macaw', 0)
    out = [block((-5.5, 3, -5), (5.5, 17, 5), b, 4, 1, front=face)]
    out += cut(art(['.wwwwwww.', 'wwwwwwwww', 'wwwvwwvww', '.wwwwvww.', '..wvwww..', '...www...', '...ww....', '....w....'], w=('linen', 4.4), v=('linen', 3)), -4.5, 9, 5, 6.4)
    out += [block((-6.2, 4, -5.8), (6.2, 8.4, 4.4), cloth('macaw', 'turq', 2), 3, 2)]
    for s in (-1, 1):
        out.append(block((s * 2.8 - 1.7, 0, -1.6), (s * 2.8 + 1.7, 3.4, 2.4), b, 3, 2))
        out.append(block((s * 3 - 2, 14.6, 4.6), (s * 3 + 2, 16, 6.2), lambda w, h, b=4, q=0: Pix(w, h, 'linen', b), 4.6, 1, tr=[((s * 3, 15, 5), (0, 0, -9 * s))]))
    out += cut(art(['.l.', 'll.', '.l.', '.s.'], l=('quetzal', 4), s=('quetzal', 2)), -1.5, 20.6, -0.5, 0.5)
    return out


def elder_arm(tool):
    b = coat('spud')
    out = [block((-1.4, -8, -1.4), (1.4, 1, 1.4), b, 4, 1), block((-1.8, -10, -1.8), (1.8, -7.6, 1.8), b, 4.4, 2)]
    if tool:
        out.append(rod((0, -9, -3), (0, -9, 7), 1, lambda a, L: Pix(a, L, 'cedar', 4), hint=(0, 1, 0)))
        out.append(block((-2.2, -11.2, 5), (2.2, -6.8, 9), stone('stela', 9, 9), 5, 1))
    else:
        out.append(rod((0, -9, -2), (0, -9, 6), 1, lambda a, L: Pix(a, L, 'gilt', 3), hint=(0, 1, 0)))
        out.append(block((-1, -9.6, 6), (1, -8.4, 8), plate('gilt'), 4.4, 1))
    return out


def stela():
    S = stone('stela', 22, 35)
    face = S(44, 70, 3.4, 2)
    r = np.random.default_rng(4)
    for y in range(70):
        for x in range(44):
            if x in (3, 40) and 3 <= y <= 66 or y in (3, 66, 25, 46) and 3 <= x <= 40:
                face.t[y, x] = 1
            elif x in (4, 41) and 3 < y <= 66 or y in (4, 67, 26, 47) and 3 < x <= 41:
                face.t[y, x] += 1.4
            elif x < 3 or x > 41:                                   # a key pattern down both its edges
                k = (y // 2) % 4
                face.t[y, x] += -1.3 if (k == 0 or (k == 2 and x % 42 == 1)) else 0.4
    for _ in range(26):                                             # lichen, where the rain sits
        x, y = int(r.integers(0, 42)), int(r.integers(0, 68))
        for j in range(2):
            for i in range(3 - j):
                face.put(x + i, y + j, 'quetzal', 1.6 + (j == 0) * 0.8)
    out = [block((-22, 0, -4), (22, 70, 4), S, 3.2, 2, front=face)]
    T = stone('stela', 9, 4)
    out += [block((-18, 70, -4), (18, 74, 4), T, 4, 3), block((-12, 74, -4), (12, 77, 4), T, 4, 1), block((-27, 0, -8), (27, 5, 8), T, 3.4, 4)]
    return out


# ---------------------------------------------------------------- his city

def tower():
    S = stucco()
    out = [block((-16, 0, -12), (16, 92, 12), stone('lime', 12, 8), 4, 1), block((-18, 86, -14), (18, 96, 14), S, 4.4, 2), block((-18, 0, -14), (18, 10, 14), stone('lime', 10, 5), 3, 3)]
    for x in (-15, -5, 5, 15):
        out.append(block((x - 3, 96, 8), (x + 3, 104, 14), stucco(band=None), 4.6, x + 20))
    # a face on it, of the old kind: a brow, two eyes, teeth
    f = art(['..kkkkkkkkkkkkkkkk..', '.kttttttttttttttttk.', 'kttrrrrttttttrrrrttk', 'kttkggkttttttkggkttk', 'kttkkkkttkkttkkkkttk', 'ktttttttkttkttttttt.', 'kttttttttttttttttttk', '.ktkkkkkkkkkkkkkktk.', '.ktkwkwkwkwkwkwkktk.',
             '.ktkkkkkkkkkkkkkktk.', '..kttttttttttttttk..', '...kkkkkkkkkkkkkk...'], k=('lime', 1), t=('turq', 3.4), r=('macaw', 3), w=('linen', 5), g=('gilt', 4))
    out += cut(f, -10, 74, 12, 14)
    for y in (20, 34):
        g = Pix(26, 4, 'robe', 2)
        for x in range(26):
            g.put(x, (x // 2) % 4 if (x // 8) % 2 else 3 - (x // 2) % 4, 'linen', 4)
        out += cut(g, -13, y + 4, 12, 12.6)
    return out


def leaf():
    """One leaf of the gate, hinged on its left edge (the origin), 32 across."""
    out = [block((0, 0, -2), (32, 80, 2), planks, 3.2, 1)]
    ring = art(['.yyy.', 'yw..y', 'y...y', 'y...y', '.yyy.'], y=('gilt', 3), w=('gilt', 5))
    out += cut(ring, 24, 40, 2, 3.2)
    boss = art(['.yyyy.', 'ywwyyy', 'ywyyyy', 'yyyyyo', 'yyyyoo', '.yooo.'], y=('gilt', 3), w=('gilt', 5), o=('gilt', 1))
    for y in (68, 30, 18):
        for x in (4, 13, 22):
            out += cut(boss, x, y, 2, 3)
    return out


CITY = []                                    # where its windows are: x, y, z in texels (boss/TaleScene.WINDOWS is this list, printed by the build)


def city():
    out = []

    def temple(x, z, tiers, w, h, seed):
        y = 0
        for i in range(tiers):
            k = w - i * (w - 14) / max(1, tiers - 1)
            k = int(round(k / 2) * 2)
            out.append(block((x - k / 2, y, z - k * 0.3), (x + k / 2, y + h, z + k * 0.3), stucco(), 4.2 + (0.3 if i % 2 else 0), seed + i))
            y += h
        n = tiers * h
        steps = Pix(8, n, 'lime', 4)
        steps.t[::2] += 1.6
        steps.t[:, 0], steps.t[:, 7] = 6, 3
        out.extend(cut(steps, x - 4, n, z + w * 0.3 - 1, z + w * 0.3 + 1, tr=[((x, 0, z + w * 0.3), (-math.degrees(math.atan2((w - 14) * 0.3, n)), 0, 0))]))
        out.append(block((x - 6, y, z - 4), (x + 6, y + 9, z + 4), stucco(), 4.4, seed))
        out.append(block((x - 7, y + 9, z - 5), (x + 7, y + 12, z + 5), stucco('robe', None), 3.4, seed + 1))
        out.append(block((x - 4, y + 12, z - 3), (x + 4, y + 17, z + 3), stucco('turq', 'gilt'), 3, seed + 2))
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
        out.append(block((x - w / 2, 0, z - 7), (x + w / 2, h, z + 7), stucco(band='robe' if i % 2 else 'turq'), 4, i, tr=()))
        out.append(block((x - w / 2 - 1, h, z - 8), (x + w / 2 + 1, h + 2, z + 8), stucco(band=None), 5, i))
        CITY.append((x - w * 0.22, h * 0.5, z + 7.5))
        CITY.append((x + w * 0.22, h * 0.5, z + 7.5))
    return out


def serpent_scales(w, h, base=3, seed=0):
    p = Pix(w, h, 'quetzal', base)
    for y in range(h):
        for x in range(w):
            u, v = (x + (y // 4 % 2) * 3 + seed) % 6, y % 4
            p.t[y, x] += 1.2 if v == 1 and u in (1, 2) else 0.5 if v == 0 or u == 1 else -1.1 if u == 5 or v == 3 else 0
    return lit(p)


def serpent_body():
    """A length of it, 16 along z, its belly banded, red and gold plumes standing off its back and its sides (the origin: its middle)."""
    belly = Pix(14, 16, 'lime', 5)
    belly.t[::4] -= 1.8
    out = [block((-7, -7, -8.5), (7, 7, 8.5), serpent_scales, 3, 1, bottom=belly)]

    def plume(n, L, seed):
        p = Pix(16, L)
        for k in range(n):
            x0 = 1 + k * 5
            for y in range(L):
                lean = int((L - 1 - y) * 0.45)
                for x in range(3):
                    if y > 1 or x == 1:
                        q = (L - 1 - y) / L
                        p.put(x0 + x - lean + 2, y, 'macaw' if q < 0.42 else 'gilt' if q < 0.54 else 'quetzal', (3.2 if q < 0.42 else 4 if q < 0.54 else 3.4 + q) + (0.8 if x == 1 else -0.5 if x == 2 else 0))
        return p
    out += turned(moved(cut(plume(3, 11, 1), -8, 17, -0.5, 0.5), (0, 0, 0)), ((0, 0, 0), (0, 90, 0)))
    for s in (-1, 1):
        out += turned(cut(plume(3, 8, 2), -8, 13, -0.5, 0.5), ((0, 0, 0), (0, 90, 0)), ((0, 0, 0), (0, 0, -62 * s)))
    return out


def serpent_head(jaw=False):
    """Its head (the origin: where it goes onto the neck), the lower jaw another piece."""
    if jaw:
        out = [block((-6, -4, 0), (6, 0, 19), serpent_scales, 2.4, 3, bottom=Pix(12, 19, 'lime', 4), top=Pix(12, 19, 'macaw', 2))]
        teeth = art(['w..w..w..w..w..w..w', 'w..w..w..w..w..w..w', 'wwwwwwwwwwwwwwwwwww'], w=('linen', 5))
        for s in (-1, 1):
            out += turned(cut(teeth, -19, 2.4, -0.4, 0.4), ((0, 0, 0), (0, 90, 0)), ) if False else moved(turned(cut(teeth, 0, 2.4, -0.4, 0.4), ((0, 0, 0), (0, -90, 0))), (5.4 * s, 0, 0.5))
        return out
    out = [block((-8, -1, -6), (8, 11, 8), serpent_scales, 3.2, 1), block((-6.5, -1, 7), (6.5, 7, 23), serpent_scales, 3.4, 4, bottom=Pix(13, 16, 'macaw', 1))]
    nose = art(['..yyyyyyy..', '.ykkyyykky.', '.ykkyyykky.', 'yyyyyyyyyyy'], y=('quetzal', 4), k=('hair', 0))
    out += cut(nose, -5.5, 6, 23, 24.4)
    fang = art(['ww', 'ww', 'wv', '.w', '.w'], w=('linen', 5), v=('linen', 3))
    small = art(['w..w..w..w..w', 'w..w..w..w..w'], w=('linen', 5))
    for s in (-1, 1):
        out += cut(fang if s < 0 else fang.flip(), s * 5 - 1, -1, 21, 22.4)
        out += moved(turned(cut(small, 0, 0, -0.4, 0.4), ((0, 0, 0), (0, -90, 0))), (6 * s, -1, 8))
        # an eye under a heavy brow, lit
        out.append(block((s * 8 - 1, 5, 1), (s * 8 + 1, 9, 6), lambda w, h, b=4, q=0: Pix(w, h, 'gilt', b), 4, 1))
        e = art(['jwjj', 'jkkj'], j=('gilt', 4), w=('gilt', 5), k=('macaw', 0))
        out.append(pix.part((s * 9.05, 5.8, 1.5), (s * 9.05, 7.8, 5.5), {'right' if s > 0 else 'left': e.img(0, True)}))
        out.append(block((s * 7 - 2.6, 9, -1), (s * 7 + 2.6, 11.6, 9), serpent_scales, 4, 2, tr=[((s * 7, 9, 0), (0, 0, -10 * s))]))
    # the ruff of it: three rows, red, gold, green, right round the back of its head
    W, H, m = 57, 57, 28
    ruff = Pix(W, H)
    for k in list(range(0, 24, 2)) + list(range(1, 24, 2)):
        a = math.radians(k * 15)
        L = 27 - (3 if k % 2 == 0 else 0)
        for r in np.arange(8, L, 0.4):
            wide = 1.2 if r < 13 else 1.9 if r < L - 4 else 1.1 if r < L - 1.4 else 0.4
            for off in np.arange(-wide, wide + 0.01, 0.5):
                x, y = int(round(m + math.sin(a) * r + math.cos(a) * off)), int(round(m - math.cos(a) * r + math.sin(a) * off))
                e = 1.0 if abs(off) < 0.3 else -0.6 if off > 0 else 0.3
                ruff.put(x, y, 'macaw' if r < 14 else 'gilt' if r < 16 else 'quetzal', (3 if r < 14 else 4 if r < 16 else 3.2) + e - (0.7 if k % 2 == 0 else 0))
    out += cut(ruff, -m - 0.5, 5 + m, -5.4, -4.4, tr=[((0, 5, -5), (12, 0, 0))])
    return out


def glyph(rows, top):
    p = Pix.art(rows, {'o': ('gilt', 2), 'y': ('gilt', 3), 'w': ('gilt', 5)})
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



B, C_ = skin('brown'), cloth('cedar')
PROPS = {'tale_warrior': warrior, 'tale_hero_body': lambda: hero_body(False), 'tale_hero_cape_0': lambda: hero_cape(0), 'tale_hero_cape_1': lambda: hero_cape(1), 'tale_hero_cape_2': lambda: hero_cape(2), 'tale_hero_sword': hero_sword,
         'tale_hero_thigh': lambda: thigh(C_, 2.6), 'tale_hero_shin': lambda: shin(plate(), plate(), 3), 'tale_hero_arm': lambda: arm_up(plate(), 'gilt'), 'tale_hero_fore': lambda: arm_low(plate(), 'gilt', hand='pale'),
         'tale_throne': throne, 'tale_mocte_body': mocte_body, 'tale_mocte_arm': lambda: arm_up(B, 'gilt'), 'tale_mocte_fore': lambda: arm_low(B, 'gilt'), 'tale_mocte_thigh': lambda: thigh(B), 'tale_mocte_shin': lambda: shin(B, cloth('cedar'), band='turq'), 'tale_tray': tray,
         'tale_captain': lambda: iron_man(True), 'tale_rider': lambda: iron_man(False), 'tale_lance': lance_arm, **{'tale_flag_%d' % k: (lambda k=k: flag(k)) for k in range(FLAG_N)},
         'tale_tower': tower, 'tale_leaf': leaf, 'tale_city': city, 'tale_stela': stela, 'tale_elder': elder, 'tale_elder_mallet': lambda: elder_arm(True), 'tale_elder_chisel': lambda: elder_arm(False), 
         'tale_potato': lambda: glyph(POTATO, 67 - 3), 'tale_man': lambda: glyph(MAN, 42), 'tale_seat': lambda: glyph(SEAT, 21), 'tale_serpent_head': serpent_head, 'tale_serpent_jaw': lambda: serpent_head(True), 'tale_serpent_body': serpent_body,
         'tale_coupon': coupon, 'tale_crust_a': lambda: crust(0), 'tale_crust_b': lambda: crust(1), 'tale_crust_c': lambda: crust(2), 'tale_crust_d': lambda: crust(3)}
# the horse, a coat at a time: the same pieces, another picture (client/TaleFx: mesh@skin)
HORSE = {'tale_horse_body': horse_body, 'tale_horse_head': horse_head, 'tale_horse_tail': horse_tail, 'tale_fore_up': lambda r: leg_part(r, 4, 10, 5, 3), 'tale_fore_low': lambda r: leg_part(r, 3, 7, 3, 2.8, r != 'coal', True),
         'tale_hind_up': lambda r: leg_part(r, 5, 10, 7, 3.2), 'tale_hind_low': lambda r: leg_part(r, 3, 8, 4, 2.8, r == 'dapple', True)}
