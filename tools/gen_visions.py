#!/usr/bin/env python3
"""What he remembers, in the smoke behind him (client/Visions, 2026-12-23): shadow pictures, 160 x 100 px, a sheet of FRAMES of each from
nothing to whole (noise eaten away). textures/entity/vision_<name>.png."""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

from geo_util import ASSETS

W, H, FRAMES = 160, 100, 8
INK, BACK, LIT = (22, 14, 24, 235), (52, 38, 56, 150), (255, 178, 74, 255)
GROUND = 92


class Pic:
    def __init__(self):
        self.im = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.im)

    def poly(self, pts, c=INK): self.d.polygon([tuple(p) for p in pts], fill=c)
    def box(self, x, y, w, h, c=INK): self.d.rectangle([x, y, x + w - 1, y + h - 1], fill=c)
    def line(self, a, b, w=2, c=INK): self.d.line([a, b], fill=c, width=w)
    def disc(self, x, y, r, c=INK): self.d.ellipse([x - r, y - r, x + r, y + r], fill=c)

    def potato(self, x, s=1.0, look=1, c=INK):
        """Him, small and square, his two sprouts up."""
        w, h = int(17 * s), int(21 * s)
        y = GROUND - h - int(3 * s)
        self.box(x, y + 1, w, h - 1, c)
        self.box(x + 1, y, w - 2, 1, c)
        self.box(x + int(3 * s), GROUND - int(3 * s), int(4 * s), int(3 * s), c)
        self.box(x + w - int(7 * s), GROUND - int(3 * s), int(4 * s), int(3 * s), c)
        self.line((x + w // 2 - 2, y), (x + w // 2 - 3, y - int(4 * s)), 1, c)
        self.line((x + w // 2 + 1, y), (x + w // 2 + 3, y - int(5 * s)), 1, c)
        e = x + (w - 7 if look > 0 else 3)
        self.box(e, y + int(7 * s), 2, 2, LIT)
        self.box(e + 3 * (1 if look > 0 else 1), y + int(7 * s), 2, 2, LIT)

    def pyramid(self, x, w, steps, h, c=BACK):
        for i in range(steps):
            k = i / steps
            self.box(int(x + w * k / 2.3), GROUND - int(h * (i + 1) / steps), int(w * (1 - k / 1.15)), int(h / steps) + 1, c)
        self.box(int(x + w * 0.44), GROUND - h, int(w * 0.12), h, tuple(int(v * 0.8) for v in c[:3]) + (c[3],))

    def rider(self, x, s, c=INK, banner=False):
        g = GROUND
        L = lambda px, py: (x + px * s, g - py * s)
        self.poly([L(4, 14), L(8, 21), L(26, 21), L(30, 17), L(28, 12), L(8, 11)], c)                 # the horse
        self.poly([L(5, 17), L(-3, 27), L(-9, 23), L(-8, 20), L(-2, 20), L(3, 12)], c)
        for px in (7, 11, 23, 27):
            self.poly([L(px, 13), L(px + 3, 13), L(px + 2, 0), L(px, 0)], c)
        self.poly([L(30, 18), L(35, 8), L(32, 8), L(28, 14)], c)
        self.poly([L(13, 20), L(11, 34), L(19, 34), L(20, 20)], c)                                    # the man, his morion
        self.poly([L(12, 34), L(12, 40), L(18, 40), L(18, 34)], c)
        self.poly([L(9, 39), L(13, 42), L(15, 46), L(17, 42), L(22, 39)], c)
        self.line(L(8, 14), L(4, 62), max(1, int(1.6 * s)), c)
        if banner:
            self.poly([L(4, 61), L(22, 57), L(18, 52), L(22, 46), L(5, 49)], c)
        else:
            self.poly([L(2, 60), L(4, 68), L(6, 60)], c)
        self.box(int(L(12.4, 38)[0]), int(L(0, 38)[1]), 2, 1, LIT)


def ignis():
    """The blow that made the scar: a horned knight three times his height, the great sword come down on him, and he has not moved."""
    p = Pic()
    p.poly([(34, 92), (38, 58), (48, 58), (47, 92)])
    p.poly([(56, 92), (55, 58), (66, 58), (72, 92)])
    p.poly([(32, 60), (30, 30), (72, 30), (69, 60)])
    p.poly([(20, 40), (24, 24), (40, 26), (38, 44)])                       # pauldrons
    p.poly([(62, 26), (78, 24), (84, 40), (66, 44)])
    p.poly([(42, 30), (41, 13), (51, 9), (61, 13), (60, 30)])
    for s, x in ((-1, 42), (1, 60)):                                        # horns
        p.poly([(x, 16), (x + 9 * s, 12), (x + 14 * s, 1), (x + 5 * s, 6), (x, 9)])
    p.box(45, 18, 5, 2, LIT)
    p.box(53, 18, 5, 2, LIT)
    p.poly([(74, 32), (94, 40), (92, 47), (72, 42)])
    p.poly([(30, 38), (60, 48), (90, 42), (90, 48), (60, 56), (30, 46)])
    p.line((86, 34), (96, 54), 3)                                           # guard
    p.poly([(89, 41), (93, 48), (132, 66), (138, 66), (134, 61)])           # blade
    p.line((94, 45), (134, 63), 1, LIT)
    p.potato(130, 1.05, -1)
    for x, h in ((26, 7), (74, 9), (84, 5), (16, 4)):
        p.poly([(x, 92), (x + 3, 92 - h), (x + 6, 92)], (255, 120, 40, 210))
    return p.im


def moctezuma():
    """The emperor on his seat under his feathers, and a friend beside him who came up to his elbow."""
    p = Pic()
    p.pyramid(84, 74, 6, 62)
    p.box(38, 78, 44, 14)
    p.box(32, 84, 56, 8)
    p.poly([(70, 78), (70, 34), (78, 30), (82, 36), (82, 78)])
    hx, hy = 56, 40
    for i in range(11):
        a = np.radians(196 + i * 14.8)
        x, y = hx + np.cos(a) * 28, hy + np.sin(a) * 28
        p.line((hx, hy), (x, y), 4)
        p.disc(x, y, 2.6, (40, 92, 78, 235))
    p.disc(hx, hy, 7)
    p.box(hx - 9, hy, 4, 3)
    p.box(hx - 5, hy - 1, 2, 2, LIT)
    p.poly([(48, 48), (66, 48), (70, 78), (46, 78)])
    p.poly([(46, 70), (66, 70), (66, 78), (38, 78)])
    p.box(36, 72, 7, 20)
    p.poly([(50, 52), (36, 62), (38, 66), (54, 60)])
    p.line((34, 36), (34, 92), 2)
    p.disc(34, 34, 3, (40, 92, 78, 235))
    p.potato(8, 1.0, 1)
    return p.im


def gates():
    """The gates of his city stand open. He is between them, arms out in welcome; and what comes is very much bigger than he is."""
    p = Pic()
    p.poly([(38, 92), (38, 6), (122, 6), (122, 92)], (92, 66, 62, 120))      # dust with a light in it
    p.box(0, 14, 24, 78)
    p.box(136, 14, 24, 78)
    for x in range(0, 24, 6):
        p.box(x, 9, 4, 5)
        p.box(136 + x, 9, 4, 5)
    p.poly([(24, 16), (40, 24), (40, 92), (24, 92)], BACK[:3] + (225,))
    p.poly([(136, 16), (120, 24), (120, 92), (136, 92)], BACK[:3] + (225,))
    p.rider(92, 0.9, (40, 26, 38, 220))
    p.rider(38, 0.95, (40, 26, 38, 220))
    p.rider(62, 1.28, INK, True)
    x = 46
    p.disc(x, 74, 3)
    p.box(x - 3, 77, 7, 10)
    p.box(x - 3, 86, 3, 6)
    p.box(x + 1, 86, 3, 6)
    p.line((x - 2, 79), (x - 9, 74), 2)
    p.line((x + 2, 79), (x + 9, 74), 2)
    for i in range(5):
        a = np.radians(210 + i * 30)
        p.line((x, 73), (x + np.cos(a) * 8, 73 + np.sin(a) * 8), 1)
    return p.im


def fall():
    """What was left: the city burning, the seat tipped over, the feathers in the dust, and the lances standing where the crowd was."""
    p = Pic()
    p.pyramid(56, 92, 7, 66)
    r = np.random.default_rng(3)
    for x, h in ((62, 34), (84, 56), (100, 70), (118, 48), (136, 30)):
        for i in range(7):
            y = GROUND - 20 - h + i * 5
            p.disc(x + (6 - i) * 2.4 + 2 * np.sin(i * 1.4 + x), y - 12, 3 + (6 - i) * 0.9, (30, 20, 30, 170))
        p.poly([(x - 5, GROUND - 18), (x, GROUND - 32), (x + 5, GROUND - 18)], (255, 120, 40, 220))
    p.poly([(18, 92), (26, 66), (34, 68), (30, 80), (52, 84), (52, 92)])
    for i in range(7):
        a = np.radians(190 + i * 18)
        p.line((66, 91), (66 + np.cos(a) * 15, 91 + np.sin(a) * 13), 2)
    for i, x in enumerate((6, 14, 40, 76, 92, 108, 126, 142, 152)):
        h = int(r.integers(44, 66))
        p.line((x, 92), (x + (i % 3 - 1) * 3, 92 - h), 1)
        p.poly([(x + (i % 3 - 1) * 3 - 2, 92 - h), (x + (i % 3 - 1) * 3, 86 - h), (x + (i % 3 - 1) * 3 + 2, 92 - h)])
    return p.im


def warrior():
    """What is carved over his door: an empty seat at the head of the stair, the moon behind it, and somebody with a sword coming up."""
    p = Pic()
    p.disc(108, 34, 28, (112, 140, 150, 150))
    for i in range(6):
        p.box(56 + i * 9, 86 - i * 6, 104 - i * 9, 6 + i * 6, INK if i else INK)
    p.box(128, 16, 7, 42)                                                   # the back of it, its two horns, the seat, the arm
    p.poly([(126, 18), (131, 8), (137, 18)])
    p.box(108, 44, 24, 5)
    p.box(109, 44, 4, 14)
    p.box(106, 35, 24, 3)
    p.box(107, 35, 3, 10)
    p.disc(131, 22, 2, LIT)
    x = 34
    p.disc(x, 50, 5)
    p.poly([(x - 6, 56), (x + 7, 56), (x + 5, 75), (x - 5, 75)])
    p.poly([(x - 5, 56), (x - 18, 82), (x - 10, 86), (x - 2, 74)])
    p.poly([(x - 4, 74), (x + 1, 74), (x - 4, 92), (x - 9, 92)])
    p.poly([(x, 74), (x + 5, 74), (x + 13, 92), (x + 8, 92)])
    p.line((x + 4, 60), (x + 14, 68), 3)
    p.line((x + 11, 72), (x + 30, 44), 2)
    p.line((x + 12, 64), (x + 19, 68), 2)
    p.box(x + 2, 49, 2, 1, LIT)
    return p.im


def noise(seed):
    r = np.random.default_rng(seed)
    out = np.zeros((H, W))
    for n, a in ((8, 0.5), (4, 0.3), (2, 0.2)):
        g = r.random((H // n + 2, W // n + 2))
        out += a * np.asarray(Image.fromarray((g * 255).astype('uint8')).resize(((W // n + 2) * n, (H // n + 2) * n), Image.BICUBIC), float)[:H, :W] / 255
    out = (out - out.min()) / (out.max() - out.min())
    y = np.linspace(1, 0, H)[:, None]
    return out * 0.7 + y * 0.3                                               # it comes up from the ground


def sheet(im, seed):
    a = np.asarray(im).astype(float)
    n = noise(seed)
    out = np.zeros((H * FRAMES, W, 4), 'uint8')
    for i in range(FRAMES):
        k = (i + 1) / FRAMES
        f = a.copy()
        m = np.clip((k * 1.25 - n) / 0.12, 0, 1) if i < FRAMES - 1 else np.ones_like(n)
        # its borders never quite hard: the smoke takes a bite here and there
        edge = np.minimum.reduce([np.roll(a[..., 3], s, ax) for ax in (0, 1) for s in (1, -1)]) == 0
        m = np.where(edge, m * (0.35 + 0.65 * (n > 0.45)), m)
        f[..., 3] = np.round(f[..., 3] * m / 16) * 16
        out[i * H:(i + 1) * H] = np.clip(f, 0, 255)
    return Image.fromarray(out)


ALL = {'ignis': ignis, 'moctezuma': moctezuma, 'gates': gates, 'fall': fall, 'warrior': warrior}

def smoke():
    """The bank it stands in: pale, thick in the middle, torn at the edges."""
    n = noise(40)
    y, x = np.mgrid[0:H, 0:W]
    d = np.sqrt(((x - W / 2) / (W * 0.5)) ** 2 + ((y - H * 0.62) / (H * 0.62)) ** 2)
    a = np.clip((1.05 - d + (n - 0.5) * 0.7) / 0.5, 0, 1)
    out = np.zeros((H, W, 4), 'uint8')
    c = 168 + (n - 0.5) * 70
    out[..., 0], out[..., 1], out[..., 2] = np.clip(c + 8, 0, 255), np.clip(c - 4, 0, 255), np.clip(c - 2, 0, 255)
    out[..., 3] = np.round(a * 205 / 24) * 24
    return Image.fromarray(out)


if __name__ == '__main__':
    smoke().save(os.path.join(ASSETS, 'textures/entity/vision_smoke.png'), optimize=True)
    look = Image.new('RGB', (W * 3 * 2, H * 3 * 3), (120, 110, 100))
    for i, (k, fn) in enumerate(ALL.items()):
        im = fn()
        sheet(im, i + 1).save(os.path.join(ASSETS, 'textures/entity/vision_%s.png' % k), optimize=True)
        im = Image.alpha_composite(smoke(), im)
        big = im.resize((W * 3, H * 3), Image.NEAREST)
        look.paste(big, (i % 2 * W * 3, i // 2 * H * 3), big)
    if len(sys.argv) > 1:
        look.save(sys.argv[1])
