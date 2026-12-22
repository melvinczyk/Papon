"""Pixel art into solid props (3dixel parts), for tools/finale_props/venue: one texel is one unit everywhere.

A picture (Pix) is a grid of ramp + tone, so an edge or a shadow can take the next tone of the same colour. cut() gives a flat picture a
thickness, its edge coloured by the pixels along it (as the game does with an item); tube() is an eight-sided barrel; rod() a bar from a
point to a point. Ramps run dark to light and shift in hue: cool shadows, warm lights.
"""
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.expanduser('~'), '.claude/skills/3dixel/core'))
from kit import FACES, hexc, part  # noqa: E402,F401

RAMPS = {
    'red':    ['#2e0618', '#560a1e', '#861222', '#b71f26', '#de3b2e', '#fb7048', '#ffb98a'],
    'cream':  ['#6f6a86', '#9c95a4', '#c4bcb9', '#e2dbcb', '#f6f0dd', '#fffdf4'],
    'maple':  ['#4a2418', '#77401f', '#a5662b', '#cc913f', '#e9b95f', '#fbdc93'],
    'rose':   ['#150a12', '#261218', '#3a1d1e', '#522c24', '#6f4130'],
    'steel':  ['#1b1d30', '#33374e', '#565c74', '#838a9d', '#b3bac4', '#dde2e2', '#ffffff'],
    'iron':   ['#14141f', '#23242f', '#363843', '#4e515a', '#6d7175', '#969a96'],
    'black':  ['#07070d', '#11111a', '#1d1d29', '#2d2e3c', '#444656', '#666a78'],
    'oak':    ['#1f0f14', '#351a18', '#50291d', '#6e3c24', '#8d532e', '#ad6f3d', '#cb9155'],
    'foam':   ['#a88f86', '#cdb79f', '#e8d8b9', '#f8efd6', '#fffcf0'],
    'ale':    ['#6b2a0c', '#9c4a10', '#cf7a1a', '#f0a930', '#ffd870'],
    'paper':  ['#5b4a4c', '#a08a72', '#cbb58c', '#e6d5ac', '#f7ebcb', '#fffbec'],
    'violet': ['#2c1450', '#4d2488', '#7a44c4', '#ab7aec'],
    'teal':   ['#0c3440', '#136a70', '#2aa89c', '#7ce0c4'],
    'leaf':   ['#0e3a24', '#1f6a34', '#46a848', '#9ade74'],
    'tape':   ['#5a1226', '#8c1f2c', '#c43a34', '#e8604a'],
    'brass':  ['#3a1f0c', '#6b3f10', '#9c6a18', '#cf9a2c', '#f0c955', '#ffedaa', '#fffbe6'],
    'burst':  ['#120609', '#2e0f0a', '#5c220c', '#9a4710', '#d68420', '#f7be48', '#ffe694'],
    'plum':   ['#170a2a', '#271342', '#3c205c', '#56327e', '#7a50a4', '#a67ccb'],
    'wine':   ['#1f0310', '#3d0819', '#651024', '#931c2f', '#c03440', '#e46a60'],
    'crust':  ['#3a1206', '#6a260a', '#9c4210', '#cb6a1c', '#ec9a38', '#ffcf78'],
    'punch':  ['#4a0614', '#8a0f22', '#c8243a', '#f05a5a', '#ffaaa0'],
    'soul':   ['#0c2a6a', '#1c55c0', '#2e90f0', '#6ccbff', '#c8f4ff', '#ffffff'],
    'glass':  ['#36506a', '#5f87a0', '#9cc2cf', '#d2ebec', '#ffffff'],
    'fire':   ['#8a2a06', '#e0620e', '#ffa726', '#ffe070', '#fffbe0'],
    'neon':   ['#4a18b0', '#7a30f0', '#a45cff', '#cda0ff', '#f4e6ff'],
    'straw':  ['#4e3414', '#7d5a20', '#ab8433', '#d3b052', '#eed58a'],
    'pine':   ['#1c1216', '#33211e', '#4d3429', '#694a36', '#866347', '#a5815d'],
    'black2': ['#05050a', '#0c0c14', '#15151f', '#20202c', '#30313f'],
}
PAL = {k: np.array([hexc(h) for h in v]) for k, v in RAMPS.items()}
KEYS = list(PAL)


class Pix:
    """h x w texels: which ramp, which tone; ramp -1 is nothing there."""

    def __init__(self, w, h, ramp=None, tone=0):
        self.r = np.full((h, w), -1 if ramp is None else KEYS.index(ramp))
        self.t = np.full((h, w), float(tone))

    @classmethod
    def art(cls, rows, key):
        """From rows of letters; key: letter -> (ramp, tone)."""
        p = cls(len(rows[0]), len(rows))
        for y, row in enumerate(rows):
            assert len(row) == p.w, (y, row)
            for x, c in enumerate(row):
                if c in key:
                    p.put(x, y, *key[c])
        return p

    w = property(lambda s: s.r.shape[1])
    h = property(lambda s: s.r.shape[0])
    on = property(lambda s: s.r >= 0)

    def put(self, x, y, ramp, tone):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.r[y, x], self.t[y, x] = KEYS.index(ramp), tone
        return self

    def rect(self, x, y, w, h, ramp, tone):
        for j in range(y, y + h):
            for i in range(x, x + w):
                self.put(i, j, ramp, tone)
        return self

    def add(self, x, y, d, w=1, h=1):
        self.t[max(0, y):y + h, max(0, x):x + w] += d
        return self

    def over(self, other, x=0, y=0):
        for j in range(other.h):
            for i in range(other.w):
                if other.on[j, i] and 0 <= y + j < self.h and 0 <= x + i < self.w:
                    self.r[y + j, x + i], self.t[y + j, x + i] = other.r[j, i], other.t[j, i]
        return self

    def copy(self):
        q = Pix(self.w, self.h)
        q.r, q.t = self.r.copy(), self.t.copy()
        return q

    def flip(self):
        q = Pix(self.w, self.h)
        q.r, q.t = self.r[:, ::-1].copy(), self.t[:, ::-1].copy()
        return q

    def bevel(self, lit=1, dark=1):
        """A worked edge: the top and left rim catch the light, the bottom and right lose it."""
        o = np.pad(self.on, 1)
        up, left, down, right = ~o[:-2, 1:-1], ~o[1:-1, :-2], ~o[2:, 1:-1], ~o[1:-1, 2:]
        self.t[self.on & (up | left)] += lit
        self.t[self.on & (down | right) & ~up] -= dark
        return self

    def img(self, d=0.0, glow=False):
        out = np.zeros((self.h, self.w, 4))
        for k, name in enumerate(KEYS):
            m = self.r == k
            pal = PAL[name]
            out[m, :3] = pal[np.clip(np.round(self.t[m] + d), 0, len(pal) - 1).astype(int)]
        out[..., 3] = self.on * (2.0 if glow else 1.0)
        return out


def cut(p, x0, y1, z0, z1, back=None, tr=(), edge=(1, -1, 0, -1), glow=False):
    """A picture with a thickness: its top left texel's corner at (x0, y1), its face at z1, its back at z0. edge: tones added to the
    pixels' own along the top, bottom, left and right edges. glow: drawn unlit."""
    q = back or p.flip()
    h, w = p.h, p.w
    out = [part((x0, y1 - h, z1), (x0 + w, y1, z1), {'front': p.img(0, glow)}, tr=tr), part((x0, y1 - h, z0), (x0 + w, y1, z0), {'back': q.img(0, glow)}, tr=tr)]
    d = max(1, int(round(z1 - z0)))
    o = np.pad(p.on, 1)

    def strip(cells, dt, across):
        """Texels along an edge by its depth: the arris next to the face a tone up."""
        s = Pix(len(cells), d)
        for i, (y, x) in enumerate(cells):
            for k in range(d):
                s.r[k, i], s.t[k, i] = p.r[y, x], p.t[y, x] + dt - (0 if k == d - 1 else 1)
        return s.img(0, glow) if across else s.img(0, glow).transpose(1, 0, 2)
    for y in range(h):
        for name, open_, dt in (('top', ~o[y, 1:-1], edge[0]), ('bottom', ~o[y + 2, 1:-1], edge[1])):
            x = 0
            while x < w:
                if not (p.on[y, x] and open_[x]):
                    x += 1
                    continue
                e = x
                while e < w and p.on[y, e] and open_[e]:
                    e += 1
                im = strip([(y, i) for i in range(x, e)], dt, True)
                yy = y1 - y if name == 'top' else y1 - y - 1
                out.append(part((x0 + x, yy, z0), (x0 + e, yy, z1), {name: im if name == 'top' else im[::-1]}, tr=tr))
                x = e
    for x in range(w):
        for name, open_, dt in (('left', ~o[1:-1, x], edge[2]), ('right', ~o[1:-1, x + 2], edge[3])):
            y = 0
            while y < h:
                if not (p.on[y, x] and open_[y]):
                    y += 1
                    continue
                e = y
                while e < h and p.on[e, x] and open_[e]:
                    e += 1
                im = strip([(i, x) for i in range(y, e)], dt, False)
                xx = x0 + x if name == 'left' else x0 + x + 1
                out.append(part((xx, y1 - e, z0), (xx, y1 - y, z1), {name: im if name == 'left' else im[:, ::-1]}, tr=tr))
                y = e
    return out


def box(f, t, tex, tr=(), glow=False):
    """A box from Pix faces: {'front': Pix, ...}; 'side' stands for the four around, 'ends' for top and bottom, 'all' for the rest."""
    out = {}
    for face in FACES:
        p = tex.get(face, tex.get('side' if face not in ('top', 'bottom') else 'ends', tex.get('all')))
        if p is not None:
            out[face] = p.img({'top': 1, 'front': 0, 'left': 0, 'right': -1, 'back': -1, 'bottom': -2}[face] if face not in tex and not glow else 0, glow)
    return part(f, t, out, tr=tr)


def tube(face, a, y0, at=(0, 0), tr=(), cap=None, floor=None):
    """An eight-sided barrel, a its half width: face(i) is the Pix of side i (0 the front, then round to the right), standing on y0."""
    x, z = at
    out = []
    s = a * math.tan(math.pi / 8)
    for i in range(8):
        p = face(i)
        out.append(part((x - s, y0, z + a), (x + s, y0 + p.h, z + a), {'front': p.img()}, tr=[((x, 0, z), (0, 45 * i, 0)), *tr]))
        top = y0 + p.h
    # the ends: a picture as wide as the barrel with its corners off
    for p, y, name in ((cap, top, 'top'), (floor, y0, 'bottom')):
        if p is not None:
            out.append(part((x - p.w / 2, y, z - p.h / 2), (x + p.w / 2, y, z + p.h / 2), {name: p.img()}, tr=tr))
    return out


def disc(d, ramp, tone):
    """A round picture d across, as a pixel artist would step it."""
    p = Pix(d, d)
    c = (d - 1) / 2
    for y in range(d):
        for x in range(d):
            if math.hypot(x - c, y - c) <= d / 2 - 0.12:
                p.put(x, y, ramp, tone)
    return p


def grain(w, h, ramp='oak', base=3, seed=0, across=False):
    """Wood: strokes along the grain (down; across: along x), a tone up here, a tone down there."""
    if across:
        q = grain(h, w, ramp, base, seed)
        p = Pix(w, h)
        p.r, p.t = q.r.T.copy(), q.t.T.copy()
        return p
    rng = np.random.default_rng(int(seed) % 9973)
    p = Pix(w, h, ramp, base)
    for x in range(w):
        y = int(rng.integers(-3, 3))
        while y < h:
            n = int(rng.integers(3, 8))
            d = (-1, 0, 1, 0, -1)[(x * 2 + y) % 5]
            p.t[max(0, y):max(0, y + n), x] += d
            y += n + int(rng.integers(1, 4))
    return p


def lathe(rings, w, tex, tr=(), at=(0, 0)):
    """Something turned: rings of (half width in texels of a side, y0, y1), each an eight-sided tube; tex(w, h, i) -> Pix of side i. w is unused where a ring says its own."""
    out = []
    for n, y0, y1 in rings:
        out += tube(lambda i, n=n, h=int(round(y1 - y0)): tex(n, h, i), n * 1.2071, y0, at=at, tr=tr)
    return out


def moved(parts, d):
    out = []
    for p in parts:
        q = dict(p)
        q['from'], q['to'] = tuple(np.add(p['from'], d)), tuple(np.add(p['to'], d))
        q['tr'] = [(tuple(np.add(pv, d)), r) for pv, r in p['tr']]
        out.append(q)
    return out


def turned(parts, *tr):
    """Outer turns [(pivot, (rx, ry, rz)), ...] after a part's own."""
    return [{**p, 'tr': [*p['tr'], *tr]} for p in parts]


FLAT = lambda at=(0, 0, 0): (at, (-90, 0, 0))      # a picture drawn in x, y laid on the floor: its top away from the front  # noqa: E731


def euler(R):
    """(rx, ry, rz) for render.rot_matrix (Rx Ry Rz)."""
    sy = np.clip(R[0, 2], -1, 1)
    ry = math.asin(sy)
    if abs(sy) < 0.99999:
        return tuple(math.degrees(v) for v in (math.atan2(-R[1, 2], R[2, 2]), ry, math.atan2(-R[0, 1], R[0, 0])))
    return math.degrees(math.atan2(R[2, 1], R[1, 1])), math.degrees(ry), 0.0


def rod(p0, p1, w, tex, d=None, hint=(0, 0, 1), tr=()):
    """A bar w wide (d deep) from p0 to p1; tex: {'front': Pix (w x length, its top at p1), ...} or a function (w, length) -> Pix."""
    p0, p1 = np.array(p0, float), np.array(p1, float)
    y = p1 - p0
    n = np.linalg.norm(y)
    y /= n
    z = np.array(hint, float) - y * np.dot(hint, y)
    z /= np.linalg.norm(z)
    R = np.stack([np.cross(y, z), y, z], 1)
    d = d or w
    L = max(1, int(round(n)))
    if callable(tex):
        a, b = max(1, int(round(w))), max(1, int(round(d)))
        tex = {'front': tex(a, L), 'back': tex(a, L), 'left': tex(b, L), 'right': tex(b, L), 'ends': Pix(a, b, KEYS[tex(a, L).r[0, 0]], tex(a, L).t[0, 0])}
        side = {k: v for k, v in tex.items() if k != 'ends'}
        for k, dt in (('left', 0), ('right', -1), ('back', -1)):
            side[k].t += dt
        tex = {**side, 'ends': tex['ends']}
    f, t = (-w / 2, 0, -d / 2), (w / 2, n, d / 2)
    o = tuple(p0)
    b = box(f, t, tex, tr=[((0, 0, 0), euler(R))])
    # moved to p0 after turning: a turn of nothing about a far pivot cannot move it, so shift the box and its pivot together
    b['from'], b['to'] = tuple(np.add(f, o)), tuple(np.add(t, o))
    b['tr'] = [(o, euler(R)), *tr]
    return b
