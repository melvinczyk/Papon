"""The names in the fight's cutscenes, lettered (client/TitleCard moves them, letter by letter). python3.11 tools/title_cards.py [preview.png]
  textures/gui/title_<card>.png and titles.json: {card: {"w","h", "pieces": {name: [u, v, w, h, x, y]}, "letters": [names in order]}}; x, y: where it stands in the finished card
Alphabets drawn here (no font): slab (his truck), roman (his bowl), flame (his song), aztec (the guardian), plain (small lines)."""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

from gen_items import ASSETS

SS = 8


# ------------------------------------------------------------------ letters: masks, one row a texel
class Pen:
    def __init__(s, w, h):
        s.w, s.h = w, h
        s.im = Image.new('L', (int(w * SS), int(h * SS)), 0)
        s.d = ImageDraw.Draw(s.im)

    def box(s, x0, y0, x1, y1, on=255): s.d.rectangle([x0 * SS, y0 * SS, x1 * SS - 1, y1 * SS - 1], fill=on)

    def poly(s, *p, on=255): s.d.polygon([(x * SS, y * SS) for x, y in p], fill=on)

    def ring(s, x0, y0, x1, y1, side, top, clip=None, step=0):
        """A round (or, with ``step``, a stepped square) ring; ``clip``: only what is in there."""
        a = Image.new('L', s.im.size, 0)
        d = ImageDraw.Draw(a)
        for q, on in ((0, 255), (1, 0)):
            b = (x0 + q * side, y0 + q * top, x1 - q * side, y1 - q * top)
            if step: d.polygon([(x * SS, y * SS) for x, y in stepped(*b, step if not q else max(0, step - 1))], fill=on)
            else:
                X, Y = np.mgrid[0:s.im.size[1], 0:s.im.size[0]][::-1]
                cx, cy, rx, ry = (b[0] + b[2]) / 2 * SS, (b[1] + b[3]) / 2 * SS, (b[2] - b[0]) / 2 * SS, (b[3] - b[1]) / 2 * SS
                m = np.abs((X - cx) / rx) ** 2.5 + np.abs((Y - cy) / ry) ** 2.5 <= 1
                arr = np.array(a)
                arr[m] = on
                a = Image.fromarray(arr)
                d = ImageDraw.Draw(a)
        arr = np.array(a)
        if clip:
            k = np.zeros_like(arr)
            c = [int(v * SS) for v in clip]
            k[max(0, c[1]):c[3], max(0, c[0]):c[2]] = 1
            arr = arr * k
        s.im = Image.fromarray(np.maximum(np.array(s.im), arr))
        s.d = ImageDraw.Draw(s.im)

    def path(s, pts, width):
        """A stroke through points (Catmull-Rom), ``width`` thick."""
        p = [pts[0]] + list(pts) + [pts[-1]]
        for i in range(1, len(p) - 2):
            for t in np.linspace(0, 1, 40):
                a, b, c, e = (np.array(p[i + k], float) for k in (-1, 0, 1, 2))
                x, y = 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - e) * t * t + (3 * b - a - 3 * c + e) * t ** 3)
                r = width / 2
                s.d.ellipse([(x - r) * SS, (y - r) * SS, (x + r) * SS, (y + r) * SS], fill=255)

    def mask(s):
        a = np.array(s.im, float) / 255
        h, w = int(s.h), int(s.w)
        return a[:h * SS, :w * SS].reshape(h, SS, w, SS).mean((1, 3)) >= 0.5


def stepped(x0, y0, x1, y1, k):
    if k <= 0: return [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]
    st = [(j, k - j) for j in range(k + 1)]
    out = []
    def corner(cx, cy, sx, sy, flip):
        q = []
        for i in range(k):
            a, b = i, k - i
            q += [(cx + sx * a, cy + sy * b), (cx + sx * (a + 1), cy + sy * b)] if True else []
        q.append((cx + sx * k, cy))
        return q[::-1] if flip else q
    out += corner(x0, y0, 1, 1, False) + corner(x1, y0, -1, 1, True) + corner(x1, y1, -1, -1, False) + corner(x0, y1, 1, -1, True)
    return out


WIDE = {'I': .0, 'M': 1.22, 'W': 1.3, 'E': .8, 'F': .77, 'L': .75, 'S': .8, 'P': .86, 'B': .88, 'R': .94, 'C': .92, 'T': .9, 'Y': .96, 'H': .98, 'N': 1.0, 'A': 1.02, 'G': .96}


def letter(ch, H, s, h, wide=1.0, serif=(0, 0), step=0):
    """One capital: H tall, stems ``s``, thin strokes ``h``; serif: (how far out, how thick); step: Aztec, corners in steps."""
    acute, ch = ch in 'ÓÚ', {'Ó': 'O', 'Ú': 'U'}.get(ch, ch)
    e, k = serif
    W = round(max(s, H * 0.86 * wide * WIDE.get(ch, 0.95)) if ch != 'I' else s) + 2 * e
    top = round(H * .34) if acute else 0
    p = Pen(W, H + top)
    L, R, T, B, M = e, W - e, top, top + H, top + H * .5

    def stem(x, y0=None, y1=None, w=s, feet=(True, True)):
        y0, y1 = T if y0 is None else y0, B if y1 is None else y1
        p.box(x, y0, x + w, y1)
        if k:
            for on, y in ((feet[0], y0), (feet[1], y1 - k)):
                if on: p.box(x - e, y, x + w + e, y + k)

    def tick(x, y0, y1, w=None):
        if k: p.box(x, y0, x + (w or max(2, k)), y1)
    if ch == 'I': stem(L)
    elif ch in 'HN':
        stem(L), stem(R - s if ch == 'H' else R - h, w=s if ch == 'H' else h)
        if ch == 'H': p.box(L, M - h / 2, R, M + h / 2)
        else: p.poly((L, T), (L + s * 1.15, T), (R, B), (R - s * 1.15, B))
        if ch == 'N' and s == h: stem(R - s)
    elif ch in 'EFL':
        stem(L, feet=(True, True))
        if ch != 'L': p.box(L, T, R, T + max(h, k)), tick(R - max(2, k), T, T + H * .3), p.box(L, M - h / 2, R - (R - L) * .24, M + h / 2), tick(R - (R - L) * .24 - max(1, k - 1), M - H * .13, M + H * .13)
        if ch != 'F': p.box(L, B - max(h, k), R, B), tick(R - max(2, k), B - H * .3, B)
    elif ch == 'T':
        stem((W - s) / 2, feet=(False, True)), p.box(L, T, R, T + max(h, k)), tick(L, T, T + H * .3), tick(R - max(2, k), T, T + H * .3)
    elif ch in 'PRB':
        stem(L)
        low = T + H * (.56 if ch != 'B' else .52)
        if ch == 'R': p.poly((L + (R - L) * .38, low - h), (L + (R - L) * .38 + s * 1.05, low - h), (R + e * .6, B), (R + e * .6 - s * 1.1, B)), k and p.box(R - s * .9, B - k, R + e, B)
        for y0, y1, x1 in ((T, low, R - (1 if ch == 'B' else 0)),) + (((low - h, B, R),) if ch == 'B' else ()): p.ring(x1 - (R - L) * 1.35, y0, x1, y1, s, h, (L + s * .5, y0, W, y1), step), p.box(L, y0, L + (R - L) * .5, y0 + h), p.box(L, y1 - h, L + (R - L) * .5, y1)
    elif ch in 'OCG':
        if ch == 'O': p.ring(L, T, R, B, s, h, None, step)
        else:
            p.ring(L, T, R, B, s, h, (0, 0, L + (R - L) * .62, H + top), step)
            for y0, y1 in ((T, T + H * .34), (B - H * .34, B)): p.ring(L, T, R, B, s if step else s * .9, h, (L + (R - L) * .55, y0, W, y1), step)
            if ch == 'G': p.box(R - s, M + H * .04, R, B - H * .1), p.box(R - s - (R - L) * .2, M + H * .04, R + e * .5, M + H * .04 + max(h, k))
    elif ch == 'D': stem(L), p.ring(L - (R - L) * .3, T, R, B, s, h, (L + s * .5, T, W, B), step), p.box(L, T, L + (R - L) * .5, T + h), p.box(L, B - h, L + (R - L) * .5, B)
    elif ch == 'U':
        stem(L, y1=B - H * .3, feet=(True, False)), stem(R - s, y1=B - H * .3, feet=(True, False)), p.ring(L, T - H * .1, R, B, s, h, (0, B - H * .42, W, B), step)
    elif ch == 'S':
        if step:
            p.box(L, T, R, T + h), p.box(L, T, L + s, M + h / 2), p.box(L, M - h / 2, R, M + h / 2), p.box(R - s, M - h / 2, R, B), p.box(L, B - h, R, B)
        else:
            q, x0, x1 = s * .92, L + s * .46, R - s * .46
            w = x1 - x0
            p.path([(x1, T + H * .27), (x1 - w * .12, T + q * .56 + .4), (x0 + w * .45, T + q * .5), (x0 + w * .04, T + H * .2), (x0 + w * .16, T + H * .4), (x0 + w * .84, B - H * .4), (x1 - w * .04, B - H * .2), (x0 + w * .55, B - q * .5), (x0 + w * .12, B - q * .56 - .4), (x0, B - H * .27)], q)
            tick(R - max(2, k), T, T + H * .32), tick(L, B - H * .32, B)
    elif ch in 'AVWMY':
        c = W / 2
        if ch == 'A': p.poly((c - s * .55, T), (c + s * .55, T), (R, B), (R - s * 1.1, B), (c, T + H * .22), (L + h * 1.1, B), (L, B)), p.box(L + (R - L) * .2, B - H * .34, R - (R - L) * .2, B - H * .34 + max(h * .9, 1.5))
        if ch == 'Y': p.poly((L, T), (L + s * 1.15, T), (c + s * .1, M + 1), (R - h * 1.15, T), (R, T), (c + s / 2, M + H * .12), (c - s / 2, M + H * .12)), stem(c - s / 2, y0=M, feet=(False, True))
        if ch == 'M': stem(L, w=max(h, s * .8)), stem(R - s), p.poly((L, T), (L + s * 1.1, T), (c + .5, B - H * .28), (R - s * 1.1, T), (R, T), (c + s * .4, B), (c - s * .4, B))
        if ch == 'W':
            q = (R - L) / 4
            for i, w in ((0, s), (1, h), (2, s), (3, h)):
                x, y0, y1 = L + q * i, (T, B)[i % 2], (B, T)[i % 2]
                p.poly((x - (w * .05), y0), (x + w * 1.05, y0), (x + q + w * .5, y1), (x + q - w * .5, y1))
        if k and ch == 'A': p.box(L - e, B - k, L + h + e, B), p.box(R - s - e, B - k, W, B)
        if k and ch in 'YW': p.box(L - e, T, L + s + e, T + k), p.box(R - h - e, T, W, T + k)
    if acute:
        c = W / 2
        p.poly((c - 1, top - 1.5), (c + s * .5, 0), (c + s * .5 + max(2, s * .7), 0), (c + max(2, s * .6), top - 1.5))
    return p.mask()


# ------------------------------------------------------------------ paint
def hexc(h): return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


def shift(m, dx, dy):
    o = np.zeros_like(m)
    h, w = m.shape
    o[max(0, dy):min(h, h + dy), max(0, dx):min(w, w + dx)] = m[max(0, -dy):min(h, h - dy), max(0, -dx):min(w, w - dx)]
    return o


def noise(w, h, cell, seed):
    r = np.random.default_rng(seed).random((int(h / cell[1]) + 2, int(w / cell[0]) + 2))
    y, x = np.mgrid[0:h, 0:w]
    u, v = x / cell[0], y / cell[1]
    i, j = u.astype(int), v.astype(int)
    f, g = u - i, v - j
    f, g = f * f * (3 - 2 * f), g * g * (3 - 2 * g)
    return (r[j, i] * (1 - f) + r[j, i + 1] * f) * (1 - g) + (r[j + 1, i] * (1 - f) + r[j + 1, i + 1] * f) * g


def paint(mask, ramp, side, deep=3, pad=3, value=None, seed=0, lit=1.2, dark=1.4, drop=None, rim=None):
    """A letter as a solid thing: its face in bands of ``ramp`` (dark to light), an edge caught by the light from the upper left, ``deep`` texels of its side under it (``side``: light, dark)."""
    h, w = mask.shape
    m = np.pad(mask, ((pad, pad + deep), (pad, pad + (2 if drop else 0))))
    H, W = m.shape
    out = np.zeros((H, W, 4))
    if drop: out[shift(m, 2, deep) | shift(m, 1, deep)] = (*hexc(drop[0]), drop[1])
    if rim:                                                                  # what keeps it off a bright picture
        body = m.copy()
        for d in range(1, deep + 1): body |= shift(m, 0, d)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1)): out[shift(body, dx, dy) & ~body] = (*hexc(rim), 235)
    for d in range(deep, 0, -1): out[shift(m, 0, d) & ~m] = (*hexc(side[0] if d < deep else side[1]), 255)
    y, x = np.mgrid[0:H, 0:W]
    t = (y - pad) / h
    v = value(x - pad, y - pad, w, h) if value else (1 - t) * .55 + .25
    v = v * (len(ramp) - 1) + (noise(W, H, (6, 4), seed) - .5) * .9
    v = v + lit * (m & ~shift(m, 1, 1)) - dark * (m & ~shift(m, -1, -1))
    dith = ((x + y) % 2) * .24 - .12
    c = np.clip(np.round(v + dith), 0, len(ramp) - 1).astype(int)
    R = np.array([hexc(q) for q in ramp])
    out[m, :3] = R[c[m]]
    out[m, 3] = 255
    return out.astype(np.uint8)


class Card:
    def __init__(s): s.pieces, s.letters = {}, []

    def put(s, name, im, x, y): s.pieces[name] = (np.asarray(im, np.uint8), round(x), round(y))

    def word(s, text, y, gap, make, pad=3, prefix='', arc=None, space=8):
        """Set, centred on x 0; ``make(ch, i)`` paints a letter. ``arc(x)``: how much lower it hangs."""
        ims = [None if c == ' ' else make(c, i) for i, c in enumerate(text)]
        wide = sum(space if a is None else a.shape[1] - 2 * pad + gap for a in ims) - gap
        x = -wide / 2
        for i, a in enumerate(ims):
            if a is None:
                x += space
                continue
            w = a.shape[1] - 2 * pad
            n = '%s%d' % (prefix, i)
            s.put(n, a, x - pad, y - pad + (arc(x + w / 2) if arc else 0) - (a.shape[0] if False else 0))
            if not prefix: s.letters.append(n)
            x += w + gap
        return wide

    def pack(s, path):
        W, x, y, row, at = 512, 0, 0, 0, {}
        for n, (a, _, _) in sorted(s.pieces.items(), key=lambda q: -q[1][0].shape[0]):
            h, w = a.shape[:2]
            if x + w > W: x, y, row = 0, y + row + 1, 0
            at[n], x, row = (x, y), x + w + 1, max(row, h)
        H = 256
        assert y + row <= H, (path, y + row)
        im = np.zeros((H, W, 4), np.uint8)
        out = {}
        for n, (a, px, py) in s.pieces.items():
            u, v = at[n]
            im[v:v + a.shape[0], u:u + a.shape[1]] = a
            out[n] = [u, v, a.shape[1], a.shape[0], px, py]
        os.makedirs(os.path.dirname(path), exist_ok=True)
        Image.fromarray(im).save(path)
        return {'letters': s.letters, 'pieces': out}


TINY = {
    'A': '.###.|##.##|##.##|#####|##.##|##.##|##.##', 'B': '####.|##.##|##.##|####.|##.##|##.##|####.', 'C': '.####|##...|##...|##...|##...|##...|.####',
    'D': '####.|##.##|##.##|##.##|##.##|##.##|####.', 'E': '#####|##...|##...|####.|##...|##...|#####', 'F': '#####|##...|##...|####.|##...|##...|##...',
    'G': '.####|##...|##...|##.##|##.##|##.##|.####', 'H': '##.##|##.##|##.##|#####|##.##|##.##|##.##', 'I': '##|##|##|##|##|##|##',
    'L': '##...|##...|##...|##...|##...|##...|#####', 'M': '##...##|###.###|#######|##.#.##|##...##|##...##|##...##', 'N': '##..##|###.##|######|##.###|##..##|##..##|##..##',
    'O': '.###.|##.##|##.##|##.##|##.##|##.##|.###.', 'R': '####.|##.##|##.##|####.|##.##|##.##|##.##', 'S': '.####|##...|##...|.###.|...##|...##|####.',
    'T': '######|..##..|..##..|..##..|..##..|..##..|..##..', 'U': '##.##|##.##|##.##|##.##|##.##|##.##|.###.', 'W': '##...##|##...##|##...##|##.#.##|#######|###.###|##...##',
    'Y': '##..##|##..##|.####.|..##..|..##..|..##..|..##..'}
TINY['Ú'] = '...##|..#..|' + TINY['U']


def small(text, ramp, shade, gap=1, space=5, by=1):
    """A small line, one piece: lit above, ``shade`` a texel under it; ``by``: texels a texel."""
    rows = {ch: [r for r in TINY[ch].split('|')] for ch in set(text) - {' '}}
    w = sum(space if ch == ' ' else len(rows[ch][0]) + gap for ch in text) + 1
    high = max(map(len, rows.values()))
    m, x = np.zeros((high + 2, w + 1), bool), 1
    for ch in text:
        if ch != ' ':
            for y, r in enumerate(rows[ch]):
                for i, q in enumerate(r): m[high + 1 - len(rows[ch]) + y, x + i] = q == '#'
        x += space if ch == ' ' else len(rows[ch][0]) + gap
    m = np.repeat(np.repeat(m, by, 0), by, 1)
    im = np.zeros((*m.shape, 4), np.uint8)
    im[shift(m, 0, 1) | shift(m, 1, 1) | shift(m, 1, 0) | shift(m, -1, 0) | shift(m, 0, -1)] = (*hexc(shade), 255)
    t = (np.arange(len(m)) - (high - 6) * by) / (7 * by)
    for y in range(len(m)): im[y][m[y]] = (*hexc(ramp[len(ramp) - 1 - int(np.clip(t[y] * len(ramp), 0, len(ramp) - 1))]), 255)
    return im


def art(rows, key):
    im = np.zeros((len(rows), max(map(len, rows)), 4), np.uint8)
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch in key: im[y, x] = (*hexc(key[ch]), 255)
    return im


# ------------------------------------------------------------------ the four
def chef():
    """His truck's sign: fat painted letters on an arch, red down their sides, one bolt each; the small print on a strip of cut paper."""
    c = Card()
    gold = ['8f2a1c', 'c2541f', 'e58a26', 'f7bd3c', 'ffe07a', 'fff6c8']

    def make(ch, i):
        m = letter(ch, 34, 10, 6, .98, (3, 5))
        a = paint(m, gold, ('a3242a', '5e1226'), 5, 3, lambda x, y, w, h: np.where(y < h * .5, .92 - y / h * .5, .74 - y / h * .5), i, .9, 1.1, ('1a0a12', 120))
        return a
    c.word('CHEF PAPON', 0, 2, make, arc=lambda x: (x / 118) ** 2 * 13, space=13)
    text = small('EL CHEF Y EL MANAGER', ['e8dcc0', 'fff8e4'], '5e1226')
    h, w = 19, text.shape[1] + 42
    r = np.zeros((h + 6, w, 4), np.uint8)
    for x in range(w):
        cut = abs((x % 10) - 4.5)
        for y in range(h + 6):
            inside = y < h + (3 if cut < 2 else 1 if cut < 4 else 0)
            if not inside or (y == h - 2 and x % 10 in (4, 5)) or (y == 2 and x % 5 == 2): continue
            q = 'c22b32' if y < h - 5 else 'a01f33'
            if x < 12 or x >= w - 12: q = '1f7f47' if y < h - 5 else '17633f'
            elif x < 15 or x >= w - 15: q = 'f4ecd8'
            r[y, x] = (*hexc(q), 255)
    q = r[5:5 + text.shape[0], 21:21 + text.shape[1]]
    q[text[..., 3] > 0] = text[text[..., 3] > 0]
    c.put('ribbon', r, -w / 2, 53)
    return c


def coliseo():
    """Cut over a gate: thin Roman capitals in old gold, laurels either side, a line they stand on."""
    c = Card()
    gold = ['5c3216', '8c5520', 'bd8430', 'e2b34c', 'f6dc86', 'fffbe0']
    wide = c.word('EL COLISEO PAPA', 0, 3, lambda ch, i: paint(letter(ch, 27, 5, 2, .78, (1, 2)), gold, ('6e3f1c', '33180f'), 3, 3, lambda x, y, w, h: .95 - .62 * y / h, i, .7, .9, ('0c0610', 150), '2a120c'), space=10)
    w = int(wide + 26)
    line = np.zeros((3, w, 4), np.uint8)
    for x in range(w):
        k = 1 - abs(x - w / 2) / (w / 2)
        for y, q in enumerate(('fff6cf', 'e2b34c', '8c5520')): line[y, x] = (*hexc(q), int(255 * min(1, k * 4)))
    c.put('line', line, -w / 2, 33)
    s = small('WHERE CHALLENGERS GET MASHED', ['e8c67a', 'fff3cf'], '2a1410', 3, 8)
    c.put('sub', s, -s.shape[1] / 2, 41)
    return c


def siempre():
    """His own song: leaning, sharp-footed, crimson that has been in the fire."""
    c = Card()
    hot = ['4a0714', '8c0f1e', 'd0242a', 'f4622c', 'ffb13e', 'fff0a8']

    def make(ch, i):
        m = letter(ch, 32, 7, 4, .8, (2, 2))
        h, w = m.shape
        o = np.zeros((h, w + 8), bool)                                      # leaning
        for y in range(h): o[y, round((h - 1 - y) * .25):][:w] = m[y]
        return paint(o, hot, ('5a0a1c', '25040f'), 4, 3, lambda x, y, w, h: 1.0 - .85 * y / h, i, .8, 1.0, ('10020a', 150), '1c0309')
    wide = c.word('PARA SIEMPRE', 0, -5, make, space=15)
    w = int(wide * .92)
    sw = np.zeros((11, w, 4), np.uint8)                                      # one stroke of the brush under it
    n = noise(w, 11, (9, 1.2), 5)
    for x in range(w):
        k = x / w
        y0, th = 6 - 4 * k + 1.6 * math.sin(k * 5), 6.5 * math.sin(math.pi * min(1, k * 1.05 + .02)) ** .6 * (1 - .45 * k)
        for y in range(11):
            if abs(y - y0) < th / 2 + (n[y, x] - .5) * 1.6: sw[y, x] = (*hexc('f4622c' if y - y0 < -th * .2 else 'd0242a' if y - y0 < th * .25 else '8c0f1e'), 255)
    c.put('stroke', sw, -w / 2 - 4, 38)
    s = small('EL ÚLTIMO BAILE', ['ffb13e', 'fff0a8'], '4a0714', 3, 8)
    c.put('sub', s, -s.shape[1] / 2, 50)
    return c


def guardian():
    """Carved: square, cornered in steps; jade in the cuts once he is lit. The stone and the light in it are two pieces."""
    c = Card()
    bone = ['3b3040', '5f5058', '8f7f78', 'bfb09a', 'e4d8bb', 'fbf5df']
    text, base = 'PAPON', []

    def make(ch, i): return paint(letter(ch, 42, 11, 8, 1.06, (0, 0), 3), bone, ('6a5a5e', '241a2c'), 5, 3, lambda x, y, w, h: .9 - .45 * y / h, 40 + i, .8, 1.2, ('06030c', 160), '120b18')
    c.word(text, 0, 7, make)
    # a line cut down the middle of every stroke: dark in the stone, jade with a light in it
    for i, ch in enumerate(text):
        m = letter(ch, 42, 11, 8, 1.06, (0, 0), 3)
        d = np.zeros(m.shape, int)
        k, q = m.copy(), 0
        while k.any():
            q += 1
            k = k & shift(k, 1, 0) & shift(k, -1, 0) & shift(k, 0, 1) & shift(k, 0, -1)
            d[k] = q
        groove = (d == 3) & (m)
        a, x, y = c.pieces['%d' % i]
        lit = np.zeros_like(a)
        gy, gx = np.nonzero(groove)
        for yy, xx in zip(gy, gx):
            a[yy + 3, xx + 3, :3] = hexc('4a3c48')
            lit[yy + 3, xx + 3] = (*hexc('9dffd2' if yy < 16 else '3fe0a0' if yy < 30 else '1fb07e'), 255)
        c.put('lit%d' % i, lit, x, y)
    s = small('THE FINAL GUARDIAN', ['f08a1e', 'ffc23a', 'ffe98a'], '6b2418', 1, 4, 2)
    c.put('sub', s, -s.shape[1] / 2, 57)
    # a stepped fret, running out from the middle, either side of it
    unit = ['oooooooo..', 'o......o..', 'o.oooo.o..', 'o.o..o.o..', 'o.o.oo.o..', 'o.o....o..', 'o.oooooo..', 'o.........', 'oooooooooo']
    row = np.concatenate([art([u.ljust(10, '.') for u in unit], {'o': 'd9862a'}) for _ in range(5)], 1)
    row[:4][row[:4, :, 3] > 0] = (*hexc('f7b83e'), 255)
    c.put('fret_r', row, s.shape[1] / 2 + 7, 59)
    c.put('fret_l', row[:, ::-1], -s.shape[1] / 2 - 7 - row.shape[1], 59)
    return c


def extras(c, kind):
    """What flies: a petal, an ember, a soft light."""
    if kind == 'petal':
        c.put('petal', art(['.oy.', 'oyyr', 'ryor', '.rr.'], {'o': 'f59a24', 'y': 'ffd257', 'r': 'd9541e'}), 0, 0)
        c.put('petal2', art(['.pP', 'pPm', 'mm.'], {'p': 'ff8fc0', 'P': 'e8468f', 'm': 'a4236a'}), 0, 0)
    if kind == 'ember': c.put('ember', art(['ow', 'ro'], {'o': 'ffb13e', 'w': 'fff0a8', 'r': 'f4622c'}), 0, 0)
    g = np.zeros((32, 32, 4), np.uint8)
    y, x = np.mgrid[0:32, 0:32]
    r = np.hypot(x - 15.5, y - 15.5) / 16
    g[..., :3] = 255
    g[..., 3] = (np.clip(1 - r, 0, 1) ** 2 * 255).astype(int)
    c.put('light', g, 0, 0)
    return c


CARDS = {'chef': (chef, ''), 'coliseo': (coliseo, ''), 'siempre': (siempre, 'ember'), 'guardian': (guardian, 'petal')}


def main():
    data, cards = {}, {}
    for n, (make, kind) in CARDS.items():
        cards[n] = extras(make(), kind)
        data[n] = cards[n].pack(os.path.join(ASSETS, 'textures/gui/title_%s.png' % n))
        xs = [p[1] for k, p in cards[n].pieces.items() if p[1]] + [0]
        print(n, 'half as wide:', -min(xs))
    with open(os.path.join(ASSETS, 'titles.json'), 'w') as f: json.dump(data, f, separators=(',', ':'))
    if len(sys.argv) > 1:
        o = Image.new('RGB', (860, 4 * 180), (70, 74, 92))
        for r, (n, c) in enumerate(cards.items()):
            t = Image.new('RGBA', (430, 90))
            for k, (a, x, y) in c.pieces.items():
                if k in ('petal', 'petal2', 'ember', 'light'): continue
                i = Image.fromarray(a)
                t.alpha_composite(i, (215 + x, 8 + y))
            t = t.resize((860, 180), 0)
            o.paste(t, (0, r * 180), t)
        o.save(sys.argv[1])


if __name__ == '__main__':
    main()
