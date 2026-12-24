"""The prophecy as it is on the wall (2026-12-24, the user: "just 2D images like its a prophecy from a wall or something, that theme"): flat figures in profile, as a codex
has them, painted on old plaster over stone. Grey, and gold the only colour. python3.11 tools/tale_wall/paint.py [out.png [scale]]"""
import math
import sys

import numpy as np
from PIL import Image, ImageDraw

W, H, GROUND = 288, 120, 98
INK, DEEP, DARK, MID, PALE, BONE = '#1b1b20', '#34353b', '#4d4e55', '#6e6f76', '#a9a9aa', '#d3d1ca'
GOLD = ('#7d5512', '#c18a25', '#efc65a')


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def fbm(w, h, cell, seed, octaves=4):
    r, out, amp = np.random.default_rng(seed), np.zeros((h, w)), 1.0
    for o in range(octaves):
        c = max(1, cell / 2 ** o)
        g = r.random((int(h / c) + 3, int(w / c) + 3))
        y, x = np.mgrid[0:h, 0:w] / c
        i, j = y.astype(int), x.astype(int)
        u, v = y - i, x - j
        u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
        out += amp * ((g[i, j] * (1 - v) + g[i, j + 1] * v) * (1 - u) + (g[i + 1, j] * (1 - v) + g[i + 1, j + 1] * v) * u)
        amp *= .5
    return (out - out.min()) / (out.max() - out.min())


class Panel:
    def __init__(self):
        self.im = Image.new('RGBA', (W, H), (0, 0, 0, 0))

    def shape(self, pts, fill, line=INK):
        """A flat piece with a line round it."""
        m = Image.new('L', (W, H), 0)
        ImageDraw.Draw(m).polygon([(round(x), round(y)) for x, y in pts], fill=255)
        self.stamp(np.array(m) > 0, fill, line)

    def stamp(self, m, fill, line=INK):
        a = np.array(self.im)
        if line:
            o = m.copy()
            o[1:] |= m[:-1]; o[:-1] |= m[1:]; o[:, 1:] |= m[:, :-1]; o[:, :-1] |= m[:, 1:]
            a[o & ~m] = (*rgb(line), 255)
        a[m] = (*rgb(fill), 255)
        self.im = Image.fromarray(a)

    def disc(self, x, y, r, fill, line=INK):
        yy, xx = np.mgrid[0:H, 0:W]
        self.stamp((xx - x) ** 2 + (yy - y) ** 2 <= r * r, fill, line)

    def limb(self, pts, widths, fill, line=INK):
        """A leg, an arm, a neck: a line of joints, as wide as it is at each."""
        yy, xx = np.mgrid[0:H, 0:W]
        m = np.zeros((H, W), bool)
        for (a, b), (wa, wb) in zip(zip(pts, pts[1:]), zip(widths, widths[1:])):
            d = np.subtract(b, a)
            k = np.clip(((xx - a[0]) * d[0] + (yy - a[1]) * d[1]) / max(1e-6, d @ d), 0, 1)
            m |= np.hypot(xx - a[0] - k * d[0], yy - a[1] - k * d[1]) <= (wa + (wb - wa) * k) / 2
        self.stamp(m, fill, line)

    def ink(self, pts, col=INK):
        ImageDraw.Draw(self.im).line([(round(x), round(y)) for x, y in pts], fill=(*rgb(col), 255))

    def dot(self, x, y, col, w=1, h=1):
        ImageDraw.Draw(self.im).rectangle([round(x), round(y), round(x) + w - 1, round(y) + h - 1], fill=(*rgb(col), 255))


def fret(p, y, flip=False):
    """The stepped fret, all along."""
    pat = ['XXXXXXXXXXXX', '...........X', '.XXXXXXX...X', '.X.....X...X', '.X.XXX.X...X', '.X...X.XXXXX', '.XXXXX......'][::-1 if flip else 1]
    for j, row in enumerate(pat):
        for x in range(W):
            p.dot(x, y + j, DEEP if row[x % 12] == 'X' else PALE)
    for q in (y - 2, y + 8):
        for x in range(W):
            p.dot(x, q, GOLD[1] if x % 9 else GOLD[2])


def horse(p, x, y, step, coat, cloth, s=1.0):
    """Facing left, its feet on y. step: where it is in its walk (0..1)."""
    q = lambda a, b: (x + a * s, y + b * s)                                                    # noqa: E731
    tone = {PALE: MID, MID: DARK, DARK: DEEP, BONE: PALE}[coat]
    for i, (hx, far) in enumerate(((13, 1), (37, 1), (11, 0), (35, 0))):
        u = (step + (0, .5, .5, 0)[i]) % 1
        sw = math.sin(u * 2 * math.pi)
        lift = max(0, math.cos(u * 2 * math.pi)) * 5
        fx, fore = hx - 7 * sw, i % 2 == 0
        knee = ((hx + fx) / 2 + (-3 if fore else 3) * (lift / 5 + .35), -9.5 - lift * .7)
        p.limb([q(hx, -17), q(*knee), q(fx, -2 - lift)], [7.5 * s, 4 * s, 3 * s], tone if far else coat)
        p.shape([q(fx - 3, -lift), q(fx - 2, -2.6 - lift), q(fx + 2, -2.6 - lift), q(fx + 2, -lift)], INK, None)
    p.limb([q(43, -27), q(48, -22), q(48, -12), q(46, -7)], [4 * s, 5 * s, 4 * s, 1.5], DEEP)
    p.shape([q(6, -23), q(9, -29), q(16, -31), q(27, -29), q(37, -31), q(43, -28), q(44, -21), q(40, -15), q(30, -13), q(17, -13), q(9, -16)], coat)
    p.shape([q(7, -18), q(5, -29), q(0, -35), q(-7, -31), q(-10, -32), q(-11, -36), q(-4, -42), q(1, -45), q(3, -49), q(5, -45), q(12, -39), q(18, -30)], coat)
    for i in range(6):                                                                        # the mane, cut in steps
        p.dot(*q(5 + i * 2, -44 + i * 2.4), DEEP, 3, 3)
    p.dot(*q(-3, -40), INK, 2, 2)
    p.ink([q(-10, -34), q(-6, -34)])
    p.ink([q(-7, -38), q(-3, -34), q(5, -31), q(14, -28)], GOLD[1])                            # the bridle
    p.shape([q(15, -32), q(31, -31), q(33, -17), q(24, -14), q(14, -18)], cloth)
    for i in range(5):
        p.dot(*q(15 + i * 4, -18 + (i % 2)), GOLD[1], 2, 2)


def iron(p, x, y, lance=False, s=1.0):
    """A man of iron in the saddle, from the hips up; facing left."""
    q = lambda a, b: (x + a * s, y + b * s)                                                    # noqa: E731
    p.limb([q(3, -1), q(-1, 7), q(1, 14)], [6 * s, 5 * s, 4 * s], PALE)
    p.shape([q(-4, 14), q(3, 13), q(3, 16), q(-4, 16)], INK, None)
    p.shape([q(-3, 1), q(-5, -9), q(-3, -14), q(6, -14), q(9, -8), q(7, 1)], PALE)
    p.ink([q(-4, -6), q(7, -6)], MID)
    p.ink([q(1, -13), q(1, 0)], BONE)
    p.dot(*q(-3, 0), GOLD[1], 10, 2)
    p.shape([q(-3, -16), q(-4, -20), q(-3, -23), q(5, -23), q(6, -17), q(3, -14)], BONE)          # his face, and the beard on it
    p.shape([q(-4, -18), q(-1, -18), q(4, -21), q(5, -16), q(1, -12), q(-4, -13)], DEEP, None)
    p.dot(*q(-2, -21), INK)
    p.shape([q(-8, -21), q(-4, -25), q(-1, -30), q(3, -30), q(6, -25), q(10, -21), q(5, -23), q(-3, -23)], PALE)          # the morion, its comb
    p.shape([q(-3, -27), q(1, -33), q(5, -27)], GOLD[1], None)
    if lance:
        p.ink([q(-9, 14), q(-9, -46)], INK)
        p.ink([q(-8, 14), q(-8, -46)], PALE)
        p.shape([q(-10, -46), q(-8.5, -52), q(-7, -46)], BONE)
        p.shape([q(-7, -45), q(13, -43), q(9, -38), q(13, -33), q(-7, -31)], BONE)
        p.shape([q(-1, -43.5), q(1, -43.5), q(1, -32), q(-1, -32)], GOLD[1], None)
        p.shape([q(-6, -39), q(8, -39), q(8, -37), q(-6, -37)], GOLD[1], None)
    p.limb([q(3, -11), q(-1, -5), q(-8, -6)], [5 * s, 4 * s, 3.4 * s], MID)


def scroll(p, x, y, g=1):
    """What somebody says, in a codex: a curl out of the mouth."""
    pts = [(x + (1.0 + .95 * a) * math.cos(a) * g, y - (1.0 + .95 * a) * math.sin(a)) for a in np.linspace(0, 5.6, 50)]
    p.ink(pts, GOLD[2])


def lord(p, x, y):
    """His friend, facing right; his arms out to them."""
    q = lambda a, b: (x + a, y + b)                                                            # noqa: E731
    # the feathers, a fan of them behind his head
    for ring, (n, long_, w, tones) in enumerate(((15, 31, 4.2, (DARK, MID)), (13, 21, 3.6, (PALE, BONE)))):
        for i in range(n):
            a = math.radians(66 + i * (176 / (n - 1)))
            c, s_ = math.cos(a), -math.sin(a)
            o, e = (3 + 6 * c, -43 + 6 * s_), (3 + long_ * c, -43 + long_ * s_)
            p.limb([q(*o), q(*e)], [2.2, w], tones[i % 2])
            if not ring:
                p.dot(*q(e[0] - .5, e[1] - .5), GOLD[2] if i % 2 else GOLD[1], 2, 2)
    # the cloak, its hem stepped
    p.shape([q(-2, -33), q(-9, -29), q(-15, -6), q(-5, -4), q(3, -10), q(5, -30)], DARK)
    for i in range(4):
        p.dot(*q(-14 + i * 4, -9 + (i % 2)), GOLD[1], 2, 3)
    for hx, fx in ((-1, -4), (4, 6)):
        p.limb([q(hx, -15), q(hx + (fx - hx) * .4 + 1.5, -8), q(fx, -2)], [6.5, 5, 3.6], MID)
        p.shape([q(fx - 2, 0), q(fx - 2, -2.5), q(fx + 3, -2), q(fx + 6, 0)], INK, None)
        p.dot(*q(fx - 2, -5), GOLD[1], 4, 2)
    p.shape([q(-4, -31), q(7, -31), q(7, -16), q(-3, -16)], MID)
    p.shape([q(-4, -18), q(8, -18), q(9, -12), q(6, -4), q(1, -4), q(-4, -11)], BONE)              # what he has round his hips
    p.dot(*q(-4, -18), GOLD[1], 12, 2)
    for i in range(3):
        p.dot(*q(2 + (i % 2) * 2, -13 + i * 3), DEEP, 2, 2)
    p.disc(*q(3, -27), 4, GOLD[1])
    p.disc(*q(3, -27), 1.5, GOLD[2], GOLD[0])
    # his head: the brow and the nose one line, as they are drawn
    p.shape([q(-3, -34), q(-4, -44), q(5, -46), q(8, -43), q(11, -38.5), q(8, -37.5), q(8, -34), q(4, -32)], MID)
    p.dot(*q(4, -41), BONE, 3, 2)
    p.dot(*q(6, -41), INK, 1, 2)
    p.ink([q(6, -36), q(8, -36)])
    p.disc(*q(-1, -38), 2.2, GOLD[2])
    p.shape([q(-5, -43), q(-4, -48), q(6, -49), q(9, -44), q(4, -45)], GOLD[1])
    for i in range(3):
        p.dot(*q(-2 + i * 4, -47), GOLD[2], 2, 2)
    p.limb([q(5, -28), q(12, -24), q(20, -29)], [5, 4.2, 3.4], MID)
    p.limb([q(3, -28), q(10, -20), q(19, -20)], [5, 4.2, 3.4], MID)
    p.disc(*q(23, -31), 3, GOLD[2])
    p.disc(*q(22, -21), 2.4, GOLD[1])
    for a, b in ((12.5, -26), (12, -22)):
        p.dot(*q(a, b), GOLD[1], 2, 3)


def serpent(p, pts, wide=10.5):
    """The Feathered Serpent, along pts, its head at the last of them, looking left."""
    P = np.array(pts, float)
    far = np.r_[0, np.cumsum(np.hypot(*np.diff(P, axis=0).T))]
    at = lambda d: np.array([np.interp(d, far, P[:, k]) for k in (0, 1)])                        # noqa: E731
    n = int(far[-1] / 4.6)
    for i in range(n + 1):                                                                       # its feathers, all down its back
        d = i * 4.6
        a, t = at(d), at(min(far[-1], d + 1)) - at(max(0, d - 1))
        t = t / max(1e-6, np.hypot(*t))
        nrm = np.array([t[1], -t[0]])
        if nrm[1] > 0 and abs(nrm[1]) > .2:
            nrm = -nrm
        e = a + nrm * (wide * .5 + 6.5) - t * 5
        p.limb([a + nrm * wide * .3, e], [4, 2.2], (MID, PALE)[i % 2])
        p.dot(*(e - .5), GOLD[1], 2, 2)
    p.limb(pts, [wide * (.35 + .65 * min(1, k / 3)) for k in range(len(pts))], DARK)
    for i in range(2, int(far[-1] / 5)):
        a, t = at(i * 5), at(min(far[-1], i * 5 + 1)) - at(i * 5 - 1)
        t = t / max(1e-6, np.hypot(*t))
        b = np.array([-t[1], t[0]])
        b = b if b[1] > 0 else -b
        p.ink([a + b * .5, a + b * (wide * .5 - 1)], PALE)
        p.dot(*(a - b * 2.5), GOLD[1], 2, 1)
    x, y = pts[-1]
    q = lambda a, b: (x + a, y + b)                                                            # noqa: E731
    for i in range(9):                                                                           # the ruff
        a = math.radians(-70 + i * 26)
        p.limb([q(3, 0), q(3 + 17 * math.cos(a), -17 * math.sin(a))], [3, 4], (PALE, MID)[i % 2])
        p.dot(*q(2 + 17 * math.cos(a), -.5 - 17 * math.sin(a)), GOLD[2], 2, 2)
    p.shape([q(6, -8), q(-6, -9), q(-13, -6), q(-20, -5), q(-21, -1), q(-10, 0), q(2, 2), q(8, 0)], PALE)
    p.shape([q(8, 1), q(0, 3), q(-8, 6), q(-15, 7), q(-14, 10), q(-4, 10), q(7, 8)], MID)
    for i in range(4):
        p.shape([q(-18 + i * 4, 0), q(-16 + i * 4, 0), q(-17 + i * 4, 3 + (i == 0) * 2)], BONE, None)
    p.ink([q(-9, 5), q(-19, 4), q(-23, 7)], GOLD[1])
    p.ink([q(-19, 4), q(-24, 2)], GOLD[1])
    p.disc(*q(-3, -4.5), 2.6, GOLD[2])
    p.dot(*q(-4, -5), INK, 2, 2)
    p.shape([q(-21, -5), q(-22, -9), q(-17, -8), q(-16, -5)], GOLD[1])


def sun(p, x, y, r):
    """The sun up there is a potato. It was always a potato."""
    for i in range(12):
        a = i * math.pi / 6
        p.shape([(x + (r + 1) * math.cos(a - .2), y + (r + 1) * math.sin(a - .2)), (x + (r + 6 - 2 * (i % 2)) * math.cos(a), y + (r + 6 - 2 * (i % 2)) * math.sin(a)),
                 (x + (r + 1) * math.cos(a + .2), y + (r + 1) * math.sin(a + .2))], GOLD[1])
    p.disc(x, y, r, GOLD[1])
    p.shape([(x - 4, y - 5), (x + 4, y - 5), (x + 5, y + 6), (x - 5, y + 6)], GOLD[2], GOLD[0])
    p.dot(x - 3, y - 2, INK, 2, 1); p.dot(x + 2, y - 2, INK, 2, 1); p.dot(x - 3, y + 3, INK, 7, 1)
    p.dot(x - 1, y - 7, GOLD[0]); p.dot(x + 1, y - 8, GOLD[0])


def wall(paint, seed=7, much=.36):
    """The figures as they are on it now: the stone, the plaster over it, the paint on that, and what the years have left of both."""
    yy, xx = np.mgrid[0:H, 0:W]
    big, fine, gone = fbm(W, H, 40, seed), fbm(W, H, 9, seed + 1), fbm(W, H, 26, seed + 2, 5)
    # stones, course by course
    ramp = [np.array(rgb(c), float) for c in ('#26272b', '#303136', '#3b3c42', '#474850')]
    stone, r = np.zeros((H, W, 3)), np.random.default_rng(seed)
    y0 = 0
    while y0 < H:
        high, x0 = int(r.integers(17, 24)), -int(r.integers(0, 20))
        while x0 < W:
            wide, tone = int(r.integers(26, 46)), r.random()
            m = (yy >= y0) & (yy < y0 + high) & (xx >= x0) & (xx < x0 + wide)
            v = np.clip(.25 + .4 * tone + .5 * (big - .5) + .25 * (fine - .5), 0, .99)
            stone[m] = np.array(ramp)[(v * 4).astype(int)][m]
            edge = m & ((yy == y0) | (xx == x0))
            stone[edge] = rgb('#5a5b63')
            stone[m & ((yy >= y0 + high - 1) | (xx >= x0 + wide - 1))] = rgb('#141518')
            x0 += wide
        y0 += high
    # the plaster, gone at the edges and in places
    rim = np.minimum.reduce([xx, W - 1 - xx, yy * 1.6, (H - 1 - yy) * 1.6]) / 16
    keep = gone * .9 + np.clip(rim, 0, 1) * .55 > much + .28
    tones = [np.array(rgb(c), float) for c in ('#77787c', '#828387', '#8d8d90')]
    face = np.array(tones)[np.clip((big * .7 + fine * .3) * 3, 0, 2.99).astype(int)]
    out = np.where(keep[..., None], face, stone)
    lip = keep & ~np.roll(keep, 1, 0) | keep & ~np.roll(keep, 1, 1)
    out[lip] = rgb('#a4a4a5')
    under = ~keep & (np.roll(keep, 1, 0) | np.roll(keep, 1, 1))
    out[under] = rgb('#17181b')
    # the paint: worn thin, flaked, and it goes with the plaster it is on
    a = np.array(paint.im).astype(float)
    on = (a[..., 3] > 0) & keep & ~lip
    gold = on & (a[..., 0] - a[..., 2] > 40)
    worn = (fbm(W, H, 13, seed + 5, 4) > .80) & ~gold
    k = np.where(worn, .35, np.where(gold, 1, .93))[..., None]
    out = np.where(on[..., None], a[..., :3] * k + out * (1 - k), out)
    # two cracks right through it
    for sx, lean, s in ((92, .35, 3), (214, -.25, 4)):
        x, r2 = float(sx), np.random.default_rng(s)
        for y in range(4, H - 6):
            x += lean + r2.uniform(-1.1, 1.1)
            c = int(np.clip(x, 1, W - 2))
            out[y, c] = rgb('#1b1c1f')
            if r2.random() < .5:
                out[y, c + 1] = out[y, c + 1] * .6 + np.array(rgb('#c4c4c4')) * .4
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8))


def riders(step=0.12):
    p = Panel()
    fret(p, 8)
    fret(p, H - 16, True)
    sun(p, 88, 36, 9)
    serpent(p, [(292, 74), (281, 52), (264, 36), (240, 31), (216, 36), (194, 32), (172, 27), (150, 31), (137, 43), (127, 57)])
    for x, coat, cloth, lead, d in ((238, MID, DEEP, True, .55), (192, BONE, MID, False, .3), (142, DARK, PALE, False, 0)):
        horse(p, x, GROUND, step + d, coat, cloth)
        iron(p, x + 22, GROUND - 32, lead)
    for i, (a, b) in enumerate(((13, 61), (5, 69))):                                             # the steps he stands on
        top = GROUND - 10 + 5 * i
        p.shape([(a, GROUND + 1), (a, top), (b, top), (b, GROUND + 1)], (PALE, MID)[i])
        for k in range(a + 3, b - 2, 7):
            p.dot(k, top + 2, GOLD[1] if not i else DEEP, 3, 1)
    lord(p, 36, GROUND - 10)
    scroll(p, 56, 47)
    p.ink([(0, GROUND + 1), (W, GROUND + 1)])
    return p


if __name__ == '__main__':
    out, k = (sys.argv + ['tools/out/tale_wall.png'])[1], int((sys.argv + ['', '5'])[2] if len(sys.argv) > 2 else 5)
    im = wall(riders())
    im.resize((W * k, H * k), 0).save(out)
