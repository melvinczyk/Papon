"""Scene 7's things (boss/DeathScene, client/DeathFx): his throne, gold, his face over it, warm; the steps that come up to it for you; what he leaves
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

# close tones: what is round is shown by the light rolling over it, never by a line drawn round it (the user: "a lot of drastic and hard outlines")
ramp('gilt', ['#5c3026', '#7c4726', '#9e6428', '#bf832f', '#d9a13d', '#edbc55', '#f8d376', '#fde8a4'])
ramp('plush', ['#3c0f22', '#4f1427', '#641a2c', '#792331', '#8e2e37', '#a33d3f', '#b75049'])
ramp('cantera', ['#4a3d48', '#5f505a', '#756469', '#8c7a78', '#a39088', '#b9a698', '#cdbca9', '#dfd1bb'])


def grid(w, h):
    """The middles of a picture's texels: x from its middle to the right, y from its foot up."""
    y, x = np.mgrid[0:h, 0:w]
    return x + 0.5 - w / 2, h - y - 0.5


def inside(mask):
    """How deep in a shape each texel is."""
    from scipy.ndimage import distance_transform_edt
    return distance_transform_edt(np.pad(mask, 1))[1:-1, 1:-1] - 0.5 * mask


def tones(v):
    """Whole tones: where one meets the next, one line of texels takes turns between them (none of it where the change is so slow that it would be a field of dots)."""
    h, w = v.shape
    y, x = np.mgrid[0:h, 0:w]
    gy, gx = np.gradient(np.pad(v, 1, mode='edge'))
    near = np.abs(v - np.floor(v) - 0.5) < np.minimum(0.16, 0.45 * np.hypot(gx, gy)[1:-1, 1:-1])
    return np.where(near, np.floor(v) + (x + y) % 2, np.round(v))


def lit(height, on, name, base, gain=1.0, fall=0.8, most=1.7, across=0.6):
    """A carved thing under one light from up on the left: a tone a texel by the slope of it, a little darker toward its foot; where two tones meet they mix in a thin strip."""
    h, w = height.shape
    gy, gx = np.gradient(np.pad(height, 1, mode='edge'))
    slope = np.clip((gx * across + gy * 0.8)[1:-1, 1:-1] * gain, -most, most)
    y, x = np.mgrid[0:h, 0:w]
    v = tones(base + slope - fall * (y / max(1, h - 1) - 0.4))
    p = Pix(w, h)
    p.r[on] = pix.KEYS.index(name)
    p.t[on] = v[on]
    return p


def chain(w, h, pts, bend=1.0):
    """A stem of round pieces run together through (x, y, radius): its shape and its roundness."""
    X, Y = grid(w, h)
    d = np.full((h, w), -9.0)
    H = np.zeros((h, w))
    for (x0, y0, r0), (x1, y1, r1) in zip(pts, pts[1:] if len(pts) > 1 else pts):
        n = (x1 - x0) ** 2 + (y1 - y0) ** 2
        k = np.clip(((X - x0) * (x1 - x0) + (Y - y0) * (y1 - y0)) / n, 0, 1) if n else np.zeros((h, w))
        r = r0 + (r1 - r0) * k
        q = np.hypot(X - x0 - k * (x1 - x0), Y - y0 - k * (y1 - y0))
        d = np.maximum(d, r - q)
        H = np.maximum(H, np.sqrt(np.clip(r * r - q * q, 0, None)) * bend)
    return d > 0, H


def soft(w, h, name, base, top=0.0, foot=0.0, left=0.0, seed=0):
    """A plain side of something: lighter where the light comes over the edge of it, darker toward the foot, no line anywhere."""
    y, x = np.mgrid[0:h, 0:w]
    v = base + top * np.exp(-y / 1.6) - foot * (y / max(1, h - 1)) ** 1.5 + left * np.exp(-x / 2.0)
    p = Pix(w, h, name, 0)
    p.t[:] = np.round(v)
    return p


def solid(f, t, name, base=4, tr=(), **more):
    w, h, d = (int(round(b - a)) for a, b in zip(f, t))
    q = {'front': soft(w, h, name, base, 0.8, 1.2, 0.4), 'back': soft(w, h, name, base - 1, 0.6, 1.2), 'left': soft(d, h, name, base - 0.3, 0.8, 1.2), 'right': soft(d, h, name, base - 1, 0.6, 1.2),
         'top': soft(w, d, name, base + 1, 0, 0.6, 0.3), 'bottom': soft(w, d, name, 0)}
    q.update(more)
    return box(f, t, q, tr=tr)


def puffs(w, h, px=14.0, py=16.0, base=3.2):
    """Velvet drawn down into buttons, a pillow between every four of them."""
    X, Y = grid(w, h)
    Y = Y - h / 2
    a, b = X / px + Y / py, X / px - Y / py
    ca, cb = np.abs(a - np.round(a)), np.abs(b - np.round(b))
    H = 5.0 * np.sqrt(np.sin(np.pi * ca) * np.sin(np.pi * cb) + 0.02)
    p = lit(H, np.ones((h, w), bool), 'plush', base, 0.95, 0.8, 1.3, 0.22)
    knot = np.maximum(ca, cb) < 0.10
    p.r[knot], p.t[knot] = pix.KEYS.index('gilt'), np.where(Y > np.round(Y / py * 2) * py / 2, 5, 3)[knot]
    return p


BACK_W, BACK_H = 56, 54                                                        # (from y 13, behind the seat, up)


def back_shape():
    """The back of it: drawn in at the seat, wide at the shoulders, its top one long curve."""
    X, Y = grid(BACK_W, BACK_H)
    Y = Y + 13
    y = np.array([13, 20, 27, 34, 41, 48, 54, 58])
    half = np.interp(Y, y, [18.2, 17.2, 17.0, 18.0, 20.0, 22.3, 23.6, 23.6])
    over = 53.5 + 9.5 * np.cos(np.clip(np.abs(X) / 24.0, 0, 1) * np.pi / 2) ** 1.5
    return (np.abs(X) < half) & (Y < over)


FACE = [(-6, 13, 4, -1.4), (3, 13, 4, -1.4), (-7, 12, 3, -1.0), (5, 12, 3, -1.0),                    # his brows: (x, y, wide, tones)
        (-6, 10, 4, 1.0), (3, 10, 4, 1.0), (-5, 9, 3, -2.6), (3, 9, 3, -2.6), (-6, 8, 4, -0.8), (3, 8, 4, -0.8),
        (-1, 11, 2, 0.7), (-1, 10, 2, 0.8), (-1, 9, 2, 0.9), (-1, 8, 2, 1.0), (-1, 7, 2, 1.0), (1, 9, 1, -0.7), (1, 8, 1, -0.8), (1, 7, 1, -0.9), (-2, 6, 4, -1.2),
        (-5, 4, 10, -2.4), (-4, 3, 8, -0.7), (-3, 2, 6, 0.6)]


def crest():
    """Over it all: a fan of plumes, and him in the middle of it."""
    w, h = 54, 34
    X, Y = grid(w, h)
    out, H = np.zeros((h, w), bool), np.zeros((h, w))
    for i in range(7):
        a = math.radians(-60 + 20 * i)
        long_ = 20.0 + 10.0 * math.cos(a) ** 2
        dx, dy = math.sin(a), math.cos(a)
        on, hh = chain(w, h, [(5 * dx, 3 + 5 * dy, 1.6), ((long_ - 3) * dx, 3 + (long_ - 3) * dy, 3.1)])
        out |= on
        H = np.maximum(H, hh)
    r = np.hypot(X, Y - 3)
    fan = lit(H, out, 'gilt', 4.2, 0.6, 0.0)
    fan.t[out] = np.round(fan.t[out] + np.clip((r[out] - 17) / 8, -1.6, 0.9))
    on, hh = chain(16, 19, [(0, 8.6, 7.9), (0, 10.4, 7.6)])
    face = lit(hh, on, 'gilt', 5.0, 0.5, 0.6, 1.2)
    for x, y, n, d in FACE:
        face.t[18 - y - 1, x + 8:x + 8 + n] += d
    return fan, face


SCROLL = ['..#####..', '.#.....#.', '#.......#', '#...##..#', '#..#..#.#', '#..##.#.#', '#.....#..', '.#....#..', '..####...']


def side_front(s):
    """The front of an arm and the leg under it, one long curve: the scroll, the knee, the foot. (Its outer side to the right for s 1, to the left for -1; the light on both from the left.)"""
    w, h = 16, 30
    stem = lambda *pts: chain(w, h, [(x * s, y, r) for x, y, r in pts])
    on, H = stem((0.5, 22.5, 6.6))
    a, b = stem((-1.0, 18, 4.6), (-2.2, 13.5, 4.2), (-0.8, 10, 4.9), (1.0, 6, 3.2), (2.2, 3.4, 2.7))
    c, d = stem((1.2, 1.8, 2.6), (4.4, 1.6, 2.4))
    p = lit(np.maximum(b, d * 1.05), a | c, 'gilt', 4.2, 0.6, 0.9)
    p.over(lit(H * 0.9, on, 'gilt', 4.9, 0.55, 0.3))
    for y, row in enumerate(SCROLL):                                           # the scroll: one line, a tone and a half down, wound in
        for x, c in enumerate(row if s > 0 else row[::-1]):
            if c == '#':
                p.t[y + 3, x + (4 if s > 0 else 3)] = 3.4
    return p


def apron():
    """Under the seat, between the legs: a moulding, its lower edge let down in the middle, a plain boss on it."""
    w, h = 34, 9
    X, Y = grid(w, h)
    on = Y > 3.2 - 3.4 * np.cos(np.clip(np.abs(X) / 9.0, 0, 1) * np.pi / 2) ** 2 + 1.2 * np.cos(np.clip(np.abs(np.abs(X) - 13) / 4, 0, 1) * np.pi / 2)
    p = lit(np.sqrt(np.clip(inside(on), 0, 2.4)) * 1.5, on, 'gilt', 4.0, 0.7, 0.6)
    on, H = chain(w, h, [(-2.5, 3.9, 2.9), (2.5, 3.9, 2.9)])
    p.over(lit(H, on, 'gilt', 5.0, 0.5, 0.2))
    return p


def knob(x, y, z, tr=()):
    """A turned finial on a shoulder: a neck, a round body, a point."""
    out = []
    for a, y0, n, base in ((2.4, 0, 3, 3.6), (3.6, 3, 5, 4.8), (2.4, 8, 1, 5.0), (1.2, 9, 3, 5.6)):
        w = max(1, int(round(2 * a * math.tan(math.pi / 8))))
        k = w / (2 * math.tan(math.pi / 8))
        out += pix.tube(lambda i, w=w, n=n, base=base: soft(w, n, 'gilt', base + (0.3, -0.6, -1.0, -1.2, -1.0, -0.4, 0.5, 0.7)[i], 0.5, 0.9), k, y + y0, at=(x, z), tr=tr, cap=disc(max(1, int(round(2 * k))), 'gilt', base + 0.6),
                        floor=disc(max(1, int(round(2 * k))), 'gilt', 1))
    return out


LEAN = [((0, 14, -8), (-4, 0, 0))]                                            # the back leans back


def throne():
    """On the floor of his box (Coliseum.box), its middle at 0, its seat at 17. (2026-12-25, third time, after real ones: padded velvet in a thin carved frame, narrow at the seat and wide at
    the shoulders, scrolled arms run down into the legs, a crest: a fan of plumes, his face in it.)"""
    shape = back_shape()
    d = inside(np.vstack([shape, np.repeat(shape[-1:], 9, 0)]))[:BACK_H]       # (it goes on down behind the seat)
    ring = shape & (d < 4.6)
    pad_ = shape & (d > 3.4)
    velvet = puffs(BACK_W, BACK_H)
    velvet.t -= 1.2 * np.exp(-np.clip(d - 4.6, 0, 9) / 1.3)                    # deep in its frame: the shade of it
    velvet.r[~pad_] = -1
    roll = np.sqrt(np.clip(2.3 ** 2 - (d - 2.3) ** 2, 0, None))
    frame = lit(roll * 1.1, ring, 'gilt', 4.4, 0.62, 1.0)
    behind = lit(np.sqrt(np.clip(d, 0, 5)) * 1.6, shape, 'gilt', 2.8, 0.6, 1.0).flip()
    x0, top = -BACK_W / 2, 13 + BACK_H
    back = cut(velvet, x0, top, -11, -8) + cut(frame, x0, top, -12, -6, back=behind)
    fan, face = crest()
    back += cut(fan, -27, 55 + 34, -10.5, -7.5) + cut(face, -8, 56 + 19, -8, -4.5)
    for s in (-1, 1):
        back += knob(s * 20.5, 53.0, -9)
    out = pix.turned(back, *LEAN)
    # the seat: a rail, and a deep cushion over it
    out.append(solid((-20, 8, -12), (20, 13, 9), 'gilt', 3))
    w, h, dp = 38, 5, 20
    X, Y = grid(w, dp)
    edge = np.minimum(np.minimum(X + w / 2, w / 2 - X), np.minimum(Y, dp - Y))
    sat = lit(np.sqrt(np.clip(edge, 0, 5)) * 1.7, np.ones((dp, w), bool), 'plush', 4.0, 0.55, -0.6, 1.2)
    out.append(box((-19, 12, -8), (19, 17, 12), {'top': sat, 'front': soft(w, h, 'plush', 4.0, 1.0, 1.8), 'left': soft(dp, h, 'plush', 3.4, 0.8, 1.6), 'right': soft(dp, h, 'plush', 2.6, 0.8, 1.6), 'back': soft(w, h, 'plush', 2),
                                                 'bottom': soft(w, dp, 'plush', 0)}))
    out += cut(apron(), -17, 13, 8, 11)
    for s in (-1, 1):
        # an arm: upholstered down its side, a round pad along the top, the scroll at the front of it
        x = s * 24
        a, b = (x - 3, x + 3)
        flank = soft(20, 11, 'plush', 3.0, -1.2, 1.0)                          # (under the pad's shade)
        out.append(box((a, 10, -10), (b, 21, 10), {'left': flank, 'right': flank.flip().add(0, 0, -0.7, 20, 11), 'back': soft(6, 11, 'plush', 1.6), 'front': soft(6, 11, 'plush', 2)}))
        out.append(solid((a - 1, 8, -11), (b + 1, 11, 10), 'gilt', 3.6))
        out += pix.tube(lambda i: soft(4, 20, 'plush', (4.6, 5.2, 4.6, 3.6, 2.6, 2.0, 2.6, 3.8)[i]), 4 / (2 * math.tan(math.pi / 8)), -10, at=(x, -22.5), tr=[((x, 0, 0), (90, 0, 0))], cap=disc(10, 'plush', 3), floor=disc(10, 'plush', 2))
        out += cut(side_front(s), x - 8, 30, 9, 14)
        # a leg behind
        out.append(solid((s * 20 - 2, 0, -13), (s * 20 + 2, 9, -9), 'gilt', 2.8))
    return out


def snow(f, t):
    w, h, d = (int(round(b - a)) for a, b in zip(f, t))
    side = lambda n, k: soft(n, h, 'snow', k, 0.6, 0.9)
    return box(f, t, {'top': soft(w, d, 'snow', 4), 'front': side(w, 3), 'left': side(d, 3), 'right': side(d, 2), 'back': side(w, 2), 'bottom': soft(w, d, 'snow', 1)})


def frost():
    """What a winter leaves on it (client/DeathFx): snow lying along the top of everything, a few icicles."""
    def cap(mask, deep=2):
        """Snow along the upper edge of a shape: a texel over it, some way down on to it."""
        m = np.vstack([np.zeros((1, mask.shape[1]), bool), mask])
        up = np.vstack([m[1:], np.zeros((1, m.shape[1]), bool)])
        on = up & ~m
        for k in range(1, deep + 1):
            on |= m & ~np.vstack([np.zeros((k, m.shape[1]), bool), m[:-k]])
        return lit(np.sqrt(np.clip(inside(on), 0, 2)) * 1.2, on, 'snow', 3.2, 0.5, 0.3)
    shape = back_shape()
    shape[12:] = False
    fan, face = crest()
    face.r[10:] = -1
    fan.r[24:] = -1
    x0, top = -BACK_W / 2, 13 + BACK_H
    a = cap(shape)
    a.r[12:] = -1
    out = cut(a, x0, top + 1, -12.5, -5.5) + cut(cap(fan.on, 1), -27, 55 + 35, -11, -7) + cut(cap(face.on, 1), -8, 56 + 20, -8.5, -4)
    for x, y, n in ((-17, 57, 4), (-13, 59, 6), (12, 59, 5), (16, 57, 7), (19, 55, 3)):
        out.append(snow((x, y - n, -5.8), (x + 1, y, -4.8)))
    out = pix.turned(out, *LEAN)
    out.append(snow((-18, 16, -6), (18, 18, 11)))
    for s in (-1, 1):
        x = s * 24
        out.append(snow((x - 3, 26, -9), (x + 3, 28, 9)))
        scroll = side_front(s)
        scroll.r[9:] = -1
        c = cap(scroll.on, 1)
        c.r[7:] = -1
        out += cut(c, x - 8, 31, 8.5, 14.5)
    for x, n in ((-15, 3), (-8, 5), (3, 3), (9, 6), (15, 4)):
        out.append(snow((x, 16 - n, 11.2), (x + 1, 16, 12.2)))
    return out


# ---------------------------------------------------------------- the steps

def carpet(w, h, base, foot=0.0, top=0.0):
    """The runner on them: its nap, and a narrow gold band woven in near each edge, a tone or two off it."""
    p = soft(w, h, 'plush', base, top, foot)
    for x in (2, w - 3):
        p.r[:, x] = pix.KEYS.index('gilt')
        p.t[:, x] = np.clip(p.t[:, x], 1, 4)
    return p


def paving(w, h, base, foot=0.0, top=0.0, seed=0, long_=19):
    """Cut stone: long pieces, each a shade its own, the joint between two only half a tone down."""
    p = soft(w, h, 'cantera', base, top, foot)
    for x in range(w):
        q = (x + seed * 7) // long_
        p.t[:, x] += (0, 0.6, -0.4, 0.3)[(q + seed) % 4] - (0.7 if (x + seed * 7) % long_ == 0 else 0)
    p.t = np.round(p.t)
    return p


def step():
    """One of them: its top at 0, as deep as the next one is far, so that they stand as one stair: a stone tread rounded over at the lip, the riser in its shade, the runner up the middle; a
    slope of dark stone under it all."""
    w, h, d, c = 62, 11, 18, 32
    top = paving(w, d, 4.7, seed=1)
    top.add(0, 0, -1, w, 2).add(0, d - 1, 1, w, 1)
    front = paving(w, h, 3.6, 1.0, seed=2)
    front.add(0, 0, 1, w, 2).add(0, 2, -1, w, 1)                               # the lip, and the shade under it
    side = lambda k: soft(d, h, 'cantera', k, 0.8, 1.0)
    out = [box((-w / 2, -h, -d / 2), (w / 2, 0, d / 2), {'front': front, 'top': top, 'left': side(3.2), 'right': side(2.4), 'back': soft(w, h, 'cantera', 1)})]
    tread, riser = carpet(c, d, 3.8), carpet(c, 9, 3.4, 1.4)
    tread.add(0, 0, -1, c, 2).add(0, d - 1, 1, c, 1)
    out.append(box((-c / 2, -8, -d / 2 + 1), (c / 2, 1, d / 2 + 1), {'top': tread, 'front': riser, 'left': soft(d, 9, 'plush', 2.4), 'right': soft(d, 9, 'plush', 1.6)}))
    under = soft(w - 2, 20, 'cantera', 0.8)
    out.append(box((-w / 2 + 1, -15, -10), (w / 2 - 1, -9, 10), {'bottom': under, 'left': soft(20, 6, 'cantera', 2.2, 0.4, 1.0), 'right': soft(20, 6, 'cantera', 1.6, 0.4, 1.0), 'front': soft(w - 2, 6, 'cantera', 1), 'back': soft(w - 2, 6, 'cantera', 1)},
                   tr=[((0, -10, 0), (math.degrees(math.atan2(8, 18)), 0, 0))]))
    return out


def landing():
    """The floor in front of the throne: its top at 0; the same stone, the runner on to the foot of it."""
    w, h, d, c = 184, 14, 28, 32
    top = paving(w, d, 4.7, seed=3, long_=23).add(0, d - 1, 1, w, 1)
    front = paving(w, h, 3.6, 1.2, seed=4, long_=23).add(0, 0, 1, w, 2).add(0, 2, -1, w, 1)
    side = lambda k: soft(d, h, 'cantera', k, 0.8, 1.0)
    out = [box((-w / 2, -h, -d / 2), (w / 2, 0, d / 2), {'front': front, 'top': top, 'left': side(3.2), 'right': side(2.4), 'back': soft(w, h, 'cantera', 1), 'bottom': soft(w, d, 'cantera', 0.8)})]
    out.append(box((-c / 2, -8, -d / 2), (c / 2, 1, d / 2 + 1), {'top': carpet(c, d + 1, 3.8), 'front': carpet(c, 9, 3.4, 1.4), 'left': soft(d + 1, 9, 'plush', 2.4), 'right': soft(d + 1, 9, 'plush', 1.6), 'back': soft(c, 9, 'plush', 1)}))
    return out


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


PROPS = {'end_voucher': voucher, 'end_taco': taco, 'end_throne': throne, 'end_frost': frost, 'end_step': step, 'end_landing': landing, 'end_leg': leg, 'end_key': key, 'end_flowers_0': lambda: flowers(1), 'end_flowers_1': lambda: flowers(2),
         'end_flowers_2': lambda: flowers(5), 'end_drift': drift, 'end_petal_0': lambda: petal(0), 'end_petal_1': lambda: petal(1), 'end_petal_2': lambda: petal(2), 'end_sun': lambda: orb('potato_sun'), 'end_moon': lambda: orb('muertos_moon'),
         'end_coupon': coupon, 'end_hand': hand, 'end_drop_0': lambda: drop(2), 'end_drop_1': lambda: drop(3.4), 'end_drop_2': lambda: drop(1),
         **{'end_stain_%d' % i: (lambda q=q: q.picture()) for i, q in enumerate(STAINS)}, **{'end_bloom_%d' % i: (lambda q=q: q.picture(True)) for i, q in enumerate(STAINS)}}
