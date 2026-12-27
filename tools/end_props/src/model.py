"""Scene 7's things (boss/DeathScene, client/DeathFx): his throne, gold, his face over it, warm; the steps that come up to it for you; what he leaves
behind him on the sand; the key; snow, and flowers; petals; the sun and the moon; and a coupon somebody has written on. Fronts face +z, one texel is a sixteenth of a block
before the scene sizes them. Built by tools/gen_end_props.py."""
import math
import os
import sys

import numpy as np
from PIL import Image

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
ramp('gilt', ['#4e2a22', '#734021', '#9a5e22', '#bf8128', '#dca336', '#f0c04e', '#fbd977', '#fff0b4'])
ramp('quetzal', ['#0f3a38', '#165449', '#22745a', '#3b956a', '#6bb982', '#a6d9a2'])
ramp('cantera', ['#4a3d44', '#5f5054', '#77665f', '#8f7e70', '#a79683', '#beae97', '#d2c4aa', '#e4d8be'])
ramp('almagre', ['#3e1a20', '#5c2625', '#7c352a', '#9a4835', '#b56247', '#cd8463'])
ramp('turq', ['#17393f', '#23545a', '#347271', '#4f9189', '#76ae9d', '#a4cab5'])
ramp('spud', ['#7a5232', '#96693c', '#b1824a', '#c79a5c', '#d9b072', '#e8c68c'])
ramp('sack', ['#4a3528', '#684d36', '#866846', '#a3845a', '#bd9f72', '#d4ba8d', '#e6d3ac'])
ramp('leafy', ['#22382c', '#34553a', '#4e7747', '#739858', '#a0ba76'])
ramp('petal', ['#6f5a86', '#9c86ae', '#cbb8d2', '#efe6ee'])
ramp('shell', ['#6d6466', '#a0968e', '#cfc5b3', '#ece4d0'])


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


def stone(w, h, base=4.0, seed=0, block=None, foot=1.0, top=0.6, more=0, name='gilt'):
    """Something very old, gold unless it is said: soft patches where hands and weather have been, big blocks a shade apart, the joints half worn away."""
    from scipy.ndimage import gaussian_filter
    rs = np.random.RandomState(seed + 7)
    y, x = np.mgrid[0:h, 0:w]
    wear = gaussian_filter(rs.rand(h + 16, w + 16), 3.2)[8:-8, 8:-8]
    v = base + top * np.exp(-y / 1.5) - foot * (y / max(1, h - 1)) ** 1.6 + (wear - 0.5) * 6.5 + more
    if block:
        bw, bh = block
        row = y // bh
        off = (row % 2) * (bw // 2) + seed % 5
        v += np.array([0.35, -0.3, 0.1, -0.1, 0.25])[((x + off) // bw + 2 * row + seed) % 5]
        v -= 0.75 * (((x + off) % bw == 0) | ((y % bh == 0) & (y > 0)))
    p = Pix(w, h, name, 0)
    p.t[:] = np.round(v)
    return p


def slab(f, t, base=4.0, seed=0, block=None, tr=(), **more):
    w, h, d = (int(round(b - a)) for a, b in zip(f, t))
    q = {'front': stone(w, h, base, seed, block), 'back': stone(w, h, base - 1.4, seed + 1, block), 'left': stone(d, h, base - 0.3, seed + 2, block), 'right': stone(d, h, base - 1.0, seed + 3, block),
         'top': stone(w, d, base + 1.1, seed + 4, None, 0.4, 0), 'bottom': stone(w, d, 1, seed + 5)}
    q.update(more)
    return box(f, t, q, tr=tr)


def tint(p, on, name, by=0.0):
    """What is left of the paint on a carving: its colour changed, its light kept."""
    p.r[on] = pix.KEYS.index(name)
    p.t[on] = np.clip(np.round(p.t[on] + by), 0, len(pix.RAMPS[name]) - 1)
    return p


def spud_relief(w, h, X, Y, rx, ry):
    """A potato in low relief, a bud or two in it."""
    e = (X / rx) ** 2 + (Y / ry) ** 2
    H = 2.6 * np.sqrt(np.clip(1 - e, 0, None))
    return e < 1, H


FRET = ['######.', '#....#.', '#.##.#.', '#.#..#.', '#.####.', '#......', '#######']


def fret(p, x0, y0, n, flip=False, dt=-1.1, name=None):
    """The stepped fret of every temple, cut in: a tone down, a row of them."""
    for i in range(n):
        for y, row in enumerate(FRET):
            for x, c in enumerate(row):
                if c == '#':
                    q = x0 + (n * 7 - 1 - i * 7 - x if flip else i * 7 + x)
                    if 0 <= q < p.w and 0 <= y0 + y < p.h:
                        p.t[y0 + y, q] += dt
                        if name:
                            p.r[y0 + y, q] = pix.KEYS.index(name)
    return p


SUN = 60                                                                       # (its picture's side)


def sun():
    """The sun stone, and he is the sun: turquoise behind his head, a red ring set with beads of jade, a plain rim, and the rays out past it."""
    n = SUN
    X, Y = grid(n, n)
    Y = Y - n / 2
    r, a = np.hypot(X, Y), np.arctan2(X, Y)
    H, rays = np.zeros((n, n)), np.zeros((n, n), bool)
    for i in range(16):
        q = math.radians(22.5 * i)
        u, v = X * math.sin(q) + Y * math.cos(q), X * math.cos(q) - Y * math.sin(q)
        far, wide = (28.6, 4.2) if i % 2 == 0 else (26.8, 2.4)
        half = wide * np.clip((far - u) / (far - 21.5), 0, 1) ** 0.8
        m = (u > 20) & (np.abs(v) < half)
        rays |= m
        H = np.maximum(H, np.where(m, 2.4 - 0.7 * np.abs(v), 0))
    disc_ = r < 23.6
    rim, inner = (r > 20.8) & disc_, (r > 15.0) & (r <= 16.4)
    H = np.where(disc_, 0, H)
    H[rim] = 1.9 * np.sqrt(np.clip(1 - ((r - 22.2) / 1.7) ** 2, 0, 1))[rim]
    H[inner] = 1.3 * np.sqrt(np.clip(1 - ((r - 15.7) / 0.9) ** 2, 0, 1))[inner]
    potato = np.zeros((n, n), bool)
    for i in range(8):
        q = math.radians(22.5 + 45 * i)
        u, v = X * math.sin(q) + Y * math.cos(q) - 18.6, X * math.cos(q) - Y * math.sin(q)
        m, hh = spud_relief(n, n, v, u, 1.95, 1.95)
        potato |= m
        H = np.where(m, hh, H)
    p = lit(H, disc_ | rays, 'gilt', 4.8, 0.6, 0.5, 1.4)
    red, blue = (r > 16.4) & (r <= 20.8) & ~potato, r <= 15.0
    for on, name in ((red, 'almagre'), (blue, 'turq')):
        p.r[on] = pix.KEYS.index(name)
        p.t[on] = 2
    tint(p, potato, 'turq', -1.0)
    p.t[blue & (np.abs(X - 2) < 9) & (np.abs(Y + 2) < 11)] = 1                               # his shade on it, down to the right
    return p


SKIN = {'e9ba62': ('gilt', 6), 'd9aa51': ('gilt', 5), 'ce9f47': ('gilt', 5), 'c8973a': ('gilt', 4), 'b6872f': ('gilt', 3), 'a9771c': ('gilt', 2), '86693e': ('gilt', 1), '6b522d': ('gilt', 0),
        '342918': ('ink', 0), 'ffffff': ('shell', 3)}


FAN = 80                                                                       # (how wide, in texels)


def plumes():
    """Moctezuma's own headdress, behind the sun: long green feathers in a fan, a shaft down each, a red band and a gold disc on them where they come out from under the rays."""
    w, h = FAN, 40
    X, Y = grid(w, h)
    Y = Y - 4.5                                                                # (the sun's middle is up here)
    p = Pix(w, h)
    n = 17
    for i in sorted(range(n), key=lambda q: (q % 2 == 0, abs(q - 8))):         # every other one lies over its neighbours
        q = math.radians(-94 + 188 * i / (n - 1))
        far = 33.5 + 4.5 * abs(math.sin(q)) ** 2 - (3.0 if i % 2 else 0)
        u, v = X * math.sin(q) + Y * math.cos(q), X * math.cos(q) - Y * math.sin(q)
        half = 3.5 * np.sqrt(np.clip(1 - np.clip((u - far + 3.6) / 3.6, 0, 1) ** 2, 0, 1)) * np.clip(0.55 + u / 60, 0, 1.05)
        on = (u > 14) & (u < far) & (np.abs(v) < half)
        f = lit(1.7 * np.sqrt(np.clip(1 - (v / 3.6) ** 2, 0, None)), on, 'quetzal', 3.2 - 1.6 * (i % 2), 0.5, 0, 0.8)
        f.t[on & (np.abs(v) < 0.5)] += 1                                       # its shaft
        if i % 2 == 0:
            tint(f, on & (u > far - 5.4) & (u < far - 3.6), 'almagre', 0.4)
        tint(f, on & (u > far - 2.4), 'gilt', 1.4)
        p.over(f)
    return p


def cast(u, v, w, h):
    """A piece of his own skin (tools/src/papon_base.png, the sheet every one of them is made from), in gold: texel for texel, only the metal changed."""
    im = Image.open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'papon_base.png')).convert('RGB')
    p = Pix(w, h, 'gilt', 5)
    for y in range(h):
        for x in range(w):
            p.put(x, y, *SKIN['%02x%02x%02x' % im.getpixel((u + x, v + y))])
    return p


HIM = 57                                                                       # (his middle, up from the floor)


def him():
    """Papon. Not a face like his: his own head, as wide and as tall as he stands (16 by 20), half out of the sun, his brows on it."""
    d, z = 9, -5
    side = cast(0, 16, 16, 20)
    right, left = side.t[:, :d], cast(32, 16, 16, 20).t[:, -d:]
    def slice_(t):
        q = Pix(d, 20, 'gilt', 5)
        q.t[:] = t
        return q
    top = Pix(16, d, 'gilt', 5)
    top.t[:] = cast(16, 0, 16, 16).t[-d:]
    y0 = HIM - 10
    out = [box((-8, y0, z), (8, y0 + 20, z + d), {'front': cast(16, 16, 16, 20), 'left': slice_(right), 'right': slice_(left), 'top': top, 'bottom': Pix(16, d, 'gilt', 2)})]
    for a in (-8, 2):
        out.append(box((a, y0 + 16.5, z + d - 0.5), (a + 6, y0 + 17.5, z + d + 0.5), {'front': Pix(6, 1, 'gilt', 1), 'side': Pix(1, 1, 'gilt', 1), 'top': Pix(6, 1, 'gilt', 2), 'bottom': Pix(6, 1, 'gilt', 0)}))
    return out


def little():
    """Him again, small: for a row of him."""
    return Pix.art(['llbbbbd', 'lbbbbbd', 'bkkbkkd', 'bbdldbd', 'bdlbbdd', 'bdbbbdd', 'bmmmmmd', 'bbdddbd'],
                   {'l': ('gilt', 6), 'b': ('gilt', 5), 'd': ('gilt', 3), 'k': ('ink', 0), 'm': ('gilt', 0)})


def rack():
    """The front of the seat: where they cut rows of skulls, he has a row of himself."""
    w, h = 44, 13
    p = stone(w, h, 4.4, 5, None, 0.6)
    for x in range(2, w - 2):
        for y in range(1, h - 1):
            p.put(x, y, 'almagre', 1 if y < 4 else 2)
    for i in range(5):
        x = 2 + 8 * i + 1
        for y in range(4, 12):
            p.put(x + 7, y, 'almagre', 0)                                      # the shade each throws
        p.over(little(), x, 3)
    return p


def serpent(x, y, z):
    """A feathered serpent's head as it stands at the foot of their temples: the jaw open, a long snout curled at the end, a round eye under a heavy brow, a collar of plumes."""
    lift = [((0, 4, 0), (-8, 0, 0))]
    out = []
    def cheek(dark):
        p = stone(8, 8, 4.4 - dark, 3, None, 0.8)
        eye = Pix.art(['.ggg.', 'ggggg', 'ggkkg', 'ggkkg', '.ggg.'], {'g': ('gilt', 5 - dark), 'k': ('ink', 0)})
        p.over(eye, 1, 1)
        return tint(p, np.arange(8)[:, None] * np.ones(8)[None] > 6, 'almagre', -1.4)
    def snout(n, dark):
        p = stone(n, 5, 4.6 - dark, 4, None, 0.5)
        tint(p, np.arange(5)[:, None] * np.ones(n)[None] > 3, 'almagre', -1.4)
        return p
    def teeth(n, dark):
        p = Pix(n, 2)
        for q in range(0, n, 2):
            p.put(q, 0, 'shell', 3 - dark).put(q, 1, 'shell', 2 - dark) if q % 4 == 0 else p.put(q, 0, 'shell', 2 - dark)
        return p
    # (its left side is at -x: its nose is at the right of that picture)
    out.append(box((-5, 4, 0), (5, 12, 8), {'front': stone(10, 8, 4.4, 5), 'left': cheek(0), 'right': cheek(1).flip(), 'top': stone(10, 8, 5, 6), 'bottom': Pix(10, 8, 'almagre', 1), 'back': stone(10, 8, 2)}, tr=lift))
    nose = snout(8, 0)
    out.append(box((-4, 4, 8), (4, 9, 14), {'front': nose, 'left': snout(6, 0.3), 'right': snout(6, 1), 'top': stone(8, 6, 5, 7), 'bottom': Pix(8, 6, 'almagre', 1), 'back': stone(8, 5, 2)}, tr=lift))
    out.append(slab((-3, 9, 11), (3, 11, 14), 4.8, 9, tr=lift))                # the curl of it
    for s in (-1, 1):
        a, b = (3, 6) if s > 0 else (-6, -3)
        out.append(box((a, 11, 1), (b, 13, 9), {q: tint(stone(*n, k_, 8), np.ones(n[::-1], bool), 'turq', -1.3) for q, n, k_ in
                                                (('front', (3, 2), 4.4), ('left', (8, 2), 4.4), ('right', (8, 2), 3.6), ('top', (3, 8), 5), ('back', (3, 2), 3), ('bottom', (3, 8), 2))}, tr=lift))
        out.append({**box((s * 3.9, 2, 8), (s * 3.9, 4, 14), {'left': teeth(6, 0), 'right': teeth(6, 0)}, tr=lift), 'double': True})
    fang = Pix.art(['s..s..s..s', 's.......s.'.replace('.s.', '..s')[:10]], {'s': ('shell', 3)})
    out += cut(fang.over(Pix(1, 1)), -5 + 0, 4, 12.6, 13.6, tr=lift)
    gum = lambda a_, b_, k_: Pix(a_, b_, 'almagre', k_)
    out.append(box((-4, 2, 0), (4, 5, 7), {'side': gum(7, 3, 1), 'front': gum(8, 3, 1), 'back': gum(8, 3, 1), 'top': gum(8, 7, 1), 'bottom': gum(8, 7, 0)}))
    jaw = lambda n, k_: tint(stone(n, 3, k_, 11), np.arange(3)[:, None] * np.ones(n)[None] < 1, 'almagre', -1.0)
    out.append(box((-4, 0, 0), (4, 3, 12), {'front': jaw(8, 4.0), 'left': jaw(12, 3.8), 'right': jaw(12, 3.0), 'top': gum(8, 12, 2), 'bottom': stone(8, 12, 1), 'back': stone(8, 3, 2)}))
    n = 22                                                                     # the collar
    X, Y = grid(n, 17)
    c = Pix(n, 17)
    for i in (0, 6, 1, 5, 2, 4, 3):
        q = math.radians(-78 + 26 * i)
        m, hh = chain(n, 17, [(3 * math.sin(q), 5.5 + 3 * math.cos(q), 2.0), (8.0 * math.sin(q), 5.5 + 8.0 * math.cos(q), 2.4)])
        c.over(tint(lit(hh, m, 'gilt', 4.4, 0.55, 0), m, *(('turq', -1.1) if i % 2 == 0 else ('gilt', -0.4))))
    c.over(stone(10, 6, 3.6, 12), 6, 11)
    out += cut(c, -n / 2, 17, -2, 0.5)
    return moved(out, (x, y, z))


def spud(x, y, z, yaw, lean, size=(5, 8, 5), seed=0):
    """A potato as simple as they come here: what every Papon is, one block in their skin (tools/src/papon_base.png, its plain sides), a shade browner than the gold round it, leaning where it was put."""
    w, h, d = size
    def skin(n, face, m=h):
        q = cast(1 + (seed * 3 + face * 5) % (15 - n), 18 + (seed * 2 + face * 3) % (17 - m), n, m)
        q.r[:] = pix.KEYS.index('spud')
        q.t = np.clip(q.t - 1, 1, 5)
        q.t[-1] -= 1                                                           # its foot
        q.t[0, 0] = q.t[0, -1] = q.t[1, 0]
        return q
    return [box((x - w / 2, y, z - d / 2), (x + w / 2, y + h, z + d / 2), {'front': skin(w, 0), 'back': skin(w, 1), 'left': skin(d, 2), 'right': skin(d, 3), 'top': skin(w, 4, d).add(0, d - 1, 1, w, 1), 'bottom': Pix(w, d, 'spud', 1)},
                tr=[((x, y, z), (0, 0, lean)), ((x, y, z), (0, yaw, 0))])]


def bowl(x, y, z):
    """The stone vessel for hearts. Potatoes, here."""
    out = []
    for a, y0, n, base in ((4.2, 0, 2, 3.2), (6.0, 2, 4, 4.0), (6.8, 6, 2, 4.8)):
        w = int(round(2 * a * math.tan(math.pi / 8)))
        k = w / (2 * math.tan(math.pi / 8))
        def face(i, w=w, n=n, base=base):
            p = stone(w, n, base + (0.3, -0.4, -0.9, -1.2, -1.0, -0.4, 0.4, 0.7)[i], i, None, 0.5, 0.4)
            return tint(p, np.ones((n, w), bool), 'turq', -1.3) if n == 4 else p
        out += pix.tube(face, k, y + y0, at=(x, z), cap=disc(int(round(2 * k)), 'gilt', 2 if y0 == 6 else 5), floor=disc(int(round(2 * k)), 'gilt', 1))
    out += spud(x - 2.5, y + 7, z + 1.5, 10, 9, (5, 6, 4), 1) + spud(x + 2.7, y + 7, z + 1.4, -8, -11, (4, 5, 4), 2) + spud(x + 0.1, y + 7, z - 2.4, 4, -3, (6, 8, 4), 3)
    return out


def vine(w, h, pts, leaves, flowers):
    """A potato plant that has found its own way up: a stem, its leaves by threes, a few of its flowers."""
    p = Pix(w, h)
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = max(abs(x1 - x0), abs(y1 - y0))
        for k in range(n + 1):
            p.put(round(x0 + (x1 - x0) * k / n), round(y0 + (y1 - y0) * k / n), 'leafy', 1)
    leaf = Pix.art(['.bb..', 'bcbb.', '.bbab', '..aa.'], {'a': ('leafy', 1), 'b': ('leafy', 2), 'c': ('leafy', 4)})
    for x, y, f in leaves:
        p.over(leaf.flip() if f else leaf, x, y)
    bloom = Pix.art(['.a.', 'aya', '.b.'], {'a': ('petal', 3), 'b': ('petal', 2), 'y': ('gilt', 6)})
    for x, y in flowers:
        p.over(bloom, x, y)
    return p


def throne():
    """On the floor of his box (Coliseum.box), its middle at 0, its seat at 17. After Moctezuma's own (the Teocalli of the Sacred War) and his feather headdress: a temple to sit on, the sun for a back with
    Papon's own head in it, and potatoes in the vessels. Old, but kept: it is in use, so nothing on it is broken (the user, 2026-12-25)."""
    foot = stone(68, 4, 4.4, 1, None, 0.8, 0.8)
    for x in range(3, 64, 6):                                                  # a row of jade along the foot of it
        foot.rect(x, 1, 2, 2, 'turq', 3).add(x, 1, 1).add(x + 1, 2, -1)
    out = [slab((-34, 0, -14), (34, 4, 14), 4.0, 1, None, front=foot)]
    # the seat, and a potato sack over it
    out.append(slab((-22, 4, -12), (22, 17, 11), 4.0, 2, (11, 7), front=rack()))
    w, d = 30, 19
    def sack(w, h, base, foot=0.0):
        p = stone(w, h, base, 31, None, foot, 0)
        p.r[:] = pix.KEYS.index('sack')
        y, x = np.mgrid[0:h, 0:w]
        p.t -= (x % 4 == 1) & (y % 4 == 1) | (x % 4 == 3) & (y % 4 == 3)          # its coarse weave, a thread here and there
        for q in (3, w - 5):
            p.r[:, q:q + 2] = pix.KEYS.index('almagre')
            p.t[:, q:q + 2] = np.clip(base - 1, 1, 4)
        return p
    top = sack(w, d, 4)
    lap = sack(w, 3, 4, 0.8)
    for x in range(1, w, 3):
        lap.r[2, x] = -1                                                       # its frayed end
    out.append(box((-15, 16, -7), (15, 18, 12), {'top': top, 'front': sack(w, 2, 4), 'left': Pix(d, 2, 'sack', 3), 'right': Pix(d, 2, 'sack', 2), 'back': Pix(w, 2, 'sack', 2), 'bottom': Pix(w, d, 'sack', 1)}))
    out += cut(lap, -15, 17, 11, 12)
    # the arms: steps up to the back, the fret on their sides, a vessel on each
    for s in (-1, 1):
        a, b = (22, 33) if s > 0 else (-33, -22)
        flank = lambda dark: fret(stone(24, 16, 4.6 - dark, 21, None, 0.8), 2, 5, 3, dark > 0, 0, 'turq')
        out.append(slab((a, 4, -12), (b, 20, 12), 4.2, 3 + s, (12, 8), left=flank(0.0), right=flank(0.8)))
        out.append(slab((a, 20, -13), (b, 28, -5), 4.4, 5 + s))
        out += bowl((a + b) / 2, 20, 3.5)
        out += serpent((a + b) / 2, 4, 11)
    # the back: a wall, its shoulders in steps
    wall = stone(44, 24, 4.4, 8, None, 0.5, 0.4)
    wall.rect(0, 13, 44, 9, 'almagre', 2)                                      # a frieze behind whoever sits: the fret in gold on red
    wall.rect(0, 12, 44, 1, 'gilt', 5).rect(0, 22, 44, 1, 'gilt', 3)
    for i in range(6):
        for y, row in enumerate(FRET):
            for x, c in enumerate(row):
                if c == '#':
                    wall.put(1 + i * 7 + (x if i < 3 else 6 - x), 14 + y, 'gilt', 5 - (y > 4))
    out.append(slab((-22, 17, -13), (22, 41, -7), 3.8, 8, (15, 8), front=wall))
    for s in (-1, 1):
        a, b = (22, 27) if s > 0 else (-27, -22)
        out.append(slab((a, 28, -13), (b, 36, -7.5), 4.2, 9 + s))
    behind = lit(np.zeros((SUN, SUN)), sun().on, 'gilt', 2.6, 0, 1.0).flip()
    out += cut(sun(), -SUN / 2, 57 + SUN / 2, -10, -5, back=behind)
    fan = plumes()
    out += cut(fan, -FAN / 2, 57 - 4.5 + 40, -12, -10.5, back=tint(fan.flip(), fan.flip().on, 'quetzal', -1.0))
    out += him()
    # what grows on it
    out += cut(vine(16, 30, [(13, 0), (12, 5), (9, 10), (10, 16), (7, 22), (8, 29)], [(9, 0, 0), (12 - 3, 6, 1), (4, 9, 1), (10, 13, 0), (3, 18, 1), (8, 22, 0), (4, 26, 1)], [(12, 4), (3, 15), (10, 19)]), 15, 53, -5, -4)
    return out


def snow(f, t):
    w, h, d = (int(round(b - a)) for a, b in zip(f, t))
    side = lambda n, k: soft(n, h, 'snow', k, 0.6, 0.9)
    return box(f, t, {'top': soft(w, d, 'snow', 4), 'front': side(w, 3), 'left': side(d, 3), 'right': side(d, 2), 'back': side(w, 2), 'bottom': soft(w, d, 'snow', 1)})


def frost():
    """What a winter leaves on it (client/DeathFx): snow lying along the top of everything, a few icicles."""
    def cap(mask, deep=1):
        """Snow along the upper edge of a shape: a texel over it, some way down on to it."""
        m = np.vstack([np.zeros((1, mask.shape[1]), bool), mask])
        up = np.vstack([m[1:], np.zeros((1, m.shape[1]), bool)])
        on = up & ~m
        for k in range(1, deep + 1):
            on |= m & ~np.vstack([np.zeros((k, m.shape[1]), bool), m[:-k]])
        return lit(np.sqrt(np.clip(inside(on), 0, 2)) * 1.2, on, 'snow', 3.2, 0.5, 0.3)
    fan = cap(plumes().on, 1)
    fan.r[26:] = -1
    disc_ = cap(sun().on, 1)
    disc_.r[16:] = -1
    out = cut(fan, -FAN / 2, 57 - 4.5 + 41, -12.5, -10) + cut(disc_, -SUN / 2, 58 + SUN / 2, -10.2, -4.5) + [snow((-8.5, HIM + 9, -5), (8.5, HIM + 11, 4.5))]
    out += [snow((-15.5, 17, -6), (15.5, 19, 12.5)), snow((-21.5, 16, -6.5), (-15.5, 18, 10.5)), snow((15.5, 16, -6.5), (21.5, 18, 10.5)), snow((-21, 3, 12), (21, 5, 14.5))]
    for s in (-1, 1):
        a, b = (22, 33) if s > 0 else (-33, -22)
        m = (a + b) / 2
        out += [snow((a - 0.5, 27, -13.5), (b + 0.5, 29, -4.5)), snow((a + 0.5, 19, -4.5), (b - 0.5, 21, 0)), snow((m - 3, 34.6, -1), (m + 3, 35.6, 3)), snow((m - 5.5, 15, 13), (m + 5.5, 17, 24)),
                snow((s * 24.5 - 3, 35, -13.5), (s * 24.5 + 3, 37, -7))]
    for x, n in ((-18, 4), (-9, 3), (-2, 5), (6, 3), (13, 6), (19, 3)):
        out.append(snow((x, 17 - n, 11.6), (x + 1, 17, 12.6)))
    return out


# ---------------------------------------------------------------- the steps

def rock(*a, **k):
    """The pale stone they are cut from."""
    return stone(*a, **k, name='cantera')


def step():
    """One of them: its top at 0, as deep as the next one is far, so that they stand as one stair. A temple's: worn stone, a potato cut in the riser between two frets, a smooth ramp of a rail down
    either side."""
    w, h, d = 56, 11, 18
    y, x = np.mgrid[0:d, 0:w]
    top = rock(w, d, 4.9, 1, None, 0, 0, 0.9 * np.exp(-((x - w / 2 + 0.5) / 11.0) ** 2))           # worn pale by nobody, up the middle
    top.add(0, 0, -1, w, 2)                                                    # under the next one
    front = rock(w, h, 3.7, 2, (14, 30), 1.2, 0.9)
    fret(front, 3, 2, 2, False, -1.0)
    fret(front, w - 16, 2, 2, True, -0.9)
    for y in range(3, 10):
        front.add(w // 2 + 3, y, -1)
    front.over(little(), w // 2 - 4, 1)
    side = lambda k_: rock(d, h, k_, 4)
    out = [box((-w / 2, -h, -d / 2), (w / 2, 0, d / 2), {'front': front, 'top': top, 'left': side(3.2), 'right': side(2.4), 'back': rock(w, h, 1, 5)})]
    slope = [((0, 0, 0), (math.degrees(math.atan2(8, 18)), 0, 0))]
    for s in (-1, 1):
        a, b = (28, 36) if s > 0 else (-36, -28)
        ramp_ = stone(8, 20, 5.0, 6, None, 0, 0)
        ramp_.rect(3, 0, 2, 20, 'turq', 3)
        out.append(box((a, -9, -10), (b, 5, 10), {'top': ramp_, 'front': stone(8, 14, 3.8, 7), 'back': stone(8, 14, 2, 7), 'left': stone(20, 14, 3.7, 8, None, 0.8), 'right': stone(20, 14, 2.9, 8, None, 0.8), 'bottom': stone(8, 20, 1, 9)}, tr=slope))
    out.append(box((-28, -15, -10), (28, -9, 10), {'bottom': rock(56, 20, 0.8, 10, None, 0, 0), 'left': rock(20, 6, 2, 11), 'right': rock(20, 6, 1.6, 11), 'front': rock(56, 6, 1, 11), 'back': rock(56, 6, 1, 11)},
                   tr=[((0, -10, 0), (math.degrees(math.atan2(8, 18)), 0, 0))]))
    return out


def landing():
    """The floor in front of the throne: its top at 0; big slabs, a band of the fret along the edge of it."""
    w, h, d = 184, 14, 28
    top = rock(w, d, 5.0, 12, (23, 14), 0, 0)
    front = fret(rock(w, h, 3.8, 13, None, 1.0, 0.9), 2, 4, 26, False, -0.9)
    return [box((-w / 2, -h, -d / 2), (w / 2, 0, d / 2), {'front': front, 'top': top, 'left': rock(d, h, 3.2, 14), 'right': rock(d, h, 2.4, 14), 'back': rock(w, h, 1, 15), 'bottom': rock(w, d, 0.8, 16)})]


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


# what is in each of the four on his menu (tools/tacos.py paints them flat): six rows of eleven, the lower three down in the shell
_LEAF = {'d': ('leaf', 1), 'g': ('leaf', 2), 'G': ('leaf', 3), 'W': ('paper', 5), 'T': ('tape', 3), 't': ('tape', 1)}
FILLINGS = {
    'al_pastor': (['..oRa.GoR..', '.GRrAaRrRg.', 'gRrWrRgrAaG', '.rRrrRrRrr.', '.rrRrrRrrr.', '..rrrrrrr..'], {**_LEAF, 'r': ('tape', 1), 'R': ('tape', 2), 'o': ('crust', 3), 'a': ('brass', 4), 'A': ('brass', 5)}),
    'carne_asada': (['..nBG.nBn..', '.BnbBWbBnG.', 'WbBgbBnbgBb', '.bBbbBbbBb.', '.bbBbbbBbb.', '..bbbbbbb..'], {**_LEAF, 'b': ('oak', 1), 'B': ('oak', 2), 'n': ('oak', 4)}),
    'pollo': (['.G.wK.TT.G.', 'gGwKkwTtKGg', 'GgKkGwKkgKd', '.kKkkKkkKk.', '.kkKkkkKkk.', '..kkkkkkk..'], {**_LEAF, 'k': ('oak', 5), 'K': ('oak', 6), 'w': ('paper', 3)}),
    'papa': (['..yyP.yyP..', '.WyPPpyPPp.', 'TWPPpWWPpWT', '.pWppWWppt.', '.pppWpppWp.', '..ppppppp..'], {**_LEAF, 'p': ('brass', 2), 'P': ('brass', 3), 'y': ('brass', 4)}),
}


def taco(kind=None):
    """Scene 8's: one, with everything, eleven texels across. Two sides of a blistered shell leaned apart on their fold, and what is in it standing up over the edge: meat, leaf, cheese, tomato.
    ``kind``: one of the four on his menu (tools/tacos.py), its own filling in its own tortilla."""
    half = ['...#####...', '.#########.', '###########', '###########', '###########', '.#########.', '...#####...']

    def shell(seed):
        p = Pix.art(half[:6], {'#': ('paper', 4) if kind == 'pollo' else ('crust', 4)}).bevel(1, 1)
        rng = np.random.default_rng(seed)
        for x, y, d in ((2, 2, -1), (3, 2, -1), (7, 3, -1), (8, 3, -1), (5, 1, -1), (4, 4, -2), (9, 2, 1), (6, 4, 1), (1, 3, 1)):
            p.add(x, y, d)
        for x in range(2, 9, 2):
            p.add(x, 5, -1 - int(rng.integers(0, 2)))
        return p
    if kind:
        rows, inks = FILLINGS[kind]
        fill = Pix.art(rows, inks)
    else:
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


# ---------------------------------------------------------------- his window at night (entity/npc/VendorState.CLOSED, client/VendorRenderer)

ramp('papa', ['#6b4a2a', '#8a6633', '#b7862f', '#c9983c', '#dba94e', '#e8b85c'])
PRINT.update(B='11110100011000111110100011000111110', M='10001110111010110101100011000110001', S='01111100001000001110000010000111110')


def shutter():
    """The steel shutter of the serving window, eighty by forty, painted by hand a long time ago: him asleep in a nightcap, CERRADO, and that they open at dawn. Stood on its foot."""
    w, h = 80, 40
    y, x = np.mgrid[0:h, 0:w]
    r = np.random.default_rng(5)
    p = Pix(w, h, 'steel', 0)
    slat = np.array([4.4, 5.0, 4.1, 3.0])                                    # rolled: light on its shoulder, dark where it hooks into the next
    p.t[:] = np.round(slat[y % 4] - 0.7 * (y / h) - 0.35 * np.abs(x / w - 0.4))
    for _ in range(9):                                                      # rubbed: dull streaks down it, where rain and hands go
        a, b, n = int(r.integers(0, w)), int(r.integers(0, h - 8)), int(r.integers(4, 14))
        p.t[b:b + n, a] -= 1
    seam = np.where(y % 4 == 3, -0.55, 0.0) + np.where(y % 4 == 1, 0.4, 0.0)

    def paint(a, b, ramp_, tone, worn=0.06):
        # (thin in places: the steel comes through on the shoulder of a slat)
        if 0 <= a < w and 0 <= b < h and not (b % 4 == 1 and r.random() < worn):
            p.put(a, b, ramp_, max(0, round(tone + seam[b, a])))

    im = Image.open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'papon_base.png')).convert('RGB')
    fx, fy = 6, 15
    skin = np.array([pix.hexc(c) for c in pix.RAMPS['papa']], float)
    for b in range(20):
        for a in range(16):
            c = np.array(im.getpixel((16 + a, 16 + b)), float)
            eye = b == 4 and (2 <= a <= 4 or 11 <= a <= 13)
            paint(fx + a, fy + b, 'papa', 4 if eye else int(np.argmin(((skin / (1 if skin.max() > 2 else 1 / 255) - c) ** 2).sum(1))))
    for a in (2, 3, 4, 11, 12, 13):                                         # shut
        paint(fx + a, fy + 5, 'papa', 0)
    for a in list(range(1, 6)) + list(range(10, 15)):                       # his brows, at rest
        paint(fx + a, fy + 2, 'papa', 0)
    for a in range(6, 10):                                                  # and his mouth a little open
        paint(fx + a, fy + 14, 'black', 2)
    for b in range(2, 9):                                                   # the nightcap, its end hanging over to the side
        for a in range((0, 0, 0, 1, 2, 3, 5, 7, 9)[b], (0, 0, 16, 16, 16, 15, 15, 15, 14)[b]):
            paint(fx + a, fy - b, 'red', 4 - (a > 6) - (a > 11))
    for a in range(-1, 17):
        for b in (0, 1):
            paint(fx + a, fy - 1 + b, 'cream', 4 - b)
    for k, (a, b) in enumerate([(14, -7), (15, -7), (15, -6), (16, -6), (16, -5), (17, -5), (17, -4), (17, -3)]):
        paint(fx + a, fy + b, 'red', 2)
        paint(fx + a, fy + b + 1, 'red', 2)
    for a in range(16, 19):
        for b in range(-2, 1):
            if (a, b) not in ((16, -2), (18, -2)):
                paint(fx + a, fy + b, 'cream', 4)

    def word(text, x0, y0, tall, bold, ramp_, tone):
        for n, c in enumerate(text):
            if c == ' ':
                x0 += 4
                continue
            on = np.array([int(b) for b in PRINT[c]]).reshape(7, 5)
            for j in range(7 * tall):
                for i in range(5 + bold):
                    if any(0 <= i - k < 5 and on[j // tall, i - k] for k in range(bold + 1)):
                        paint(x0 + i, y0 + j, ramp_, tone, 0.06 * bold)
            x0 += 6 + bold
        return x0
    word('CERRADO', 28, 4, 2, 1, 'red', 3)
    word('ABRIMOS', 32, 21, 1, 0, 'black', 2)
    word('AL ALBA', 32, 29, 1, 0, 'black', 2)
    back = Pix(w, h, 'steel', 1)
    bar = lambda n, m, t: soft(n, m, 'iron', t, 1, 1)
    return [box((-w / 2, 0, 0), (w / 2, h, 1), {'front': p, 'back': back, 'side': Pix(1, h, 'steel', 2), 'top': Pix(w, 1, 'steel', 3), 'bottom': Pix(w, 1, 'steel', 0)}),
            box((-w / 2, 0, 1), (w / 2, 2, 2), {'front': bar(w, 2, 3), 'side': bar(1, 2, 2), 'top': Pix(w, 1, 'iron', 4), 'bottom': Pix(w, 1, 'iron', 0)}),
            box((-5, 1, 2), (5, 2, 3), {'front': bar(10, 1, 4), 'side': bar(1, 1, 3), 'top': Pix(10, 1, 'iron', 5), 'bottom': Pix(10, 1, 'iron', 1)})]


PROPS = {'end_shutter': shutter, 'end_voucher': voucher, 'end_taco': taco, **{'end_taco_' + k: (lambda k=k: taco(k)) for k in FILLINGS}, 'end_throne': throne, 'end_frost': frost, 'end_step': step, 'end_landing': landing, 'end_leg': leg, 'end_key': key, 'end_flowers_0': lambda: flowers(1), 'end_flowers_1': lambda: flowers(2),
         'end_flowers_2': lambda: flowers(5), 'end_drift': drift, 'end_petal_0': lambda: petal(0), 'end_petal_1': lambda: petal(1), 'end_petal_2': lambda: petal(2), 'end_sun': lambda: orb('potato_sun'), 'end_moon': lambda: orb('muertos_moon'),
         'end_coupon': coupon, 'end_hand': hand, 'end_drop_0': lambda: drop(2), 'end_drop_1': lambda: drop(3.4), 'end_drop_2': lambda: drop(1),
         **{'end_stain_%d' % i: (lambda q=q: q.picture()) for i, q in enumerate(STAINS)}, **{'end_bloom_%d' % i: (lambda q=q: q.picture(True)) for i, q in enumerate(STAINS)}}
