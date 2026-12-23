#!/usr/bin/env python3
"""The four boss bars (client/BossBarRenderer): textures/gui/bar_p1.png to bar_p4.png.

(2026-12-22, the user: "redo each boss bar for each phase a lot better using your codixel skill") Pixel art, one texel to a GUI
pixel, every pixel placed; his face on each is his own (the front of his head in that phase's skin, `portrait`), so the bar shows
the man you are fighting. Each sheet is 288x256:
  frame      0,0    288x40   the bar; its channel (the fill's place) at 40,19 204x10
  fill       0,40   288x10   four frames, one under the other, tiling every 32 px (scrolled sideways by code)
  medallion  0,80   48x48    centred on (20, 24) of the frame
  overlay    48,80  48x48    a light over it, faded in and out by code
  sprites    96,80           what rides the fill's tip, and each bar's own small things (SPRITES below)
  rays       0,128  52x52    three only: the sun's rays, eight frames of one step round

  p1  El Calvo: a taco the length of the bar, lettuce, tomato and cheese spilling over; salsa for the fill, a tortilla chip
      scooping at its edge; his face on a talavera plate; a toothpick flag and a lime at the end
  p2  El Papa Horneado: a baked potato split along its length in torn foil, papel picado strung over it; melted butter; his baked
      face in a sunburst of fries; the shaker that salted him at the end
  p3  Para Siempre: gold and crimson enamel, a step fret, rubies, a golden wing swept off the end; divine fire; the god on a sun
      stone, its rays turning
  p4  The Final Guardian: obsidian and old bone, a garland of cempasuchil, candles; skulls in the dark of the channel; marigold
      fire over rose and violet with the dead's light at its edge; his calavera in his penacho, marigolds under it

  python3.11 tools/gen_boss_bars.py [--out <dir>]
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import calavera as cal

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
CH = (40, 19, 204, 10)          # the channel: x, y, w, h
PERIOD = 32                     # the fill tiles at this

SHELL = [(104, 50, 30), (158, 86, 34), (204, 132, 44), (234, 176, 72), (250, 214, 122), (255, 238, 172)]
LETTUCE = [(28, 74, 50), (48, 118, 48), (96, 168, 54), (160, 210, 84)]
TOMATO = [(118, 18, 38), (190, 34, 36), (228, 78, 50), (250, 142, 100)]
CHEESE = [(196, 104, 24), (244, 164, 40), (255, 212, 88)]
CREMA = [(196, 176, 156), (240, 228, 206), (255, 250, 236)]
SKIN = [(58, 30, 30), (94, 52, 34), (136, 82, 42), (176, 114, 54), (212, 152, 78)]
FLESH = [(214, 168, 96), (246, 218, 146), (255, 244, 200)]
FOIL = [(58, 66, 92), (98, 110, 136), (148, 162, 180), (200, 210, 216), (246, 248, 242)]
FRY = [(150, 78, 24), (214, 142, 36), (246, 196, 72), (255, 232, 134)]
GOLD = [(82, 34, 26), (140, 72, 24), (196, 124, 28), (236, 176, 48), (252, 218, 100), (255, 246, 186)]
ENAMEL = [(56, 6, 26), (104, 10, 34), (164, 22, 42), (216, 48, 50)]
OBS = [(12, 9, 20), (24, 18, 38), (42, 32, 64), (70, 54, 104), (112, 92, 156)]
BONE = cal.BONE
WAX = [(150, 120, 104), (208, 186, 156), (240, 226, 196), (255, 248, 226)]
FLAME = [(214, 70, 24), (250, 146, 30), (255, 214, 88), (255, 250, 214)]
SOUL = [(18, 86, 116), (34, 168, 180), (110, 232, 214), (222, 255, 244)]
FIESTA = [((236, 46, 140), (166, 22, 108)), ((255, 160, 36), (204, 96, 24)), ((40, 176, 180), (24, 112, 140)), ((250, 214, 72), (206, 150, 34)),
          ((66, 168, 74), (30, 110, 68)), ((140, 66, 190), (88, 34, 136))]


# ------------------------------------------------------------------ pixels

class Sheet:
    def __init__(self, w=288, h=256):
        self.a = np.zeros((h, w, 4), np.uint8)

    def px(self, x, y, c, over=True):
        x, y = int(x), int(y)
        if 0 <= y < self.a.shape[0] and 0 <= x < self.a.shape[1] and c is not None and (over or not self.a[y, x, 3]):
            self.a[y, x] = (*c[:3], c[3] if len(c) > 3 else 255)

    def rect(self, x, y, w, h, c):
        for j in range(h):
            for i in range(w):
                self.px(x + i, y + j, c)

    def art(self, x, y, rows, pal):
        for j, r in enumerate(rows):
            for i, k in enumerate(r):
                if k in pal: self.px(x + i, y + j, pal[k])

    def paste(self, x, y, im):
        for j in range(im.shape[0]):
            for i in range(im.shape[1]):
                if im[j, i, 3]: self.px(x + i, y + j, im[j, i])

    def outline(self, x0, y0, w, h, c, diag=False):
        """A one-pixel line round everything painted inside this rectangle."""
        m = self.a[y0:y0 + h, x0:x0 + w, 3] > 0
        for j in range(h):
            for i in range(w):
                if m[j, i]: continue
                near = [(0, 1), (0, -1), (1, 0), (-1, 0)] + ([(1, 1), (1, -1), (-1, 1), (-1, -1)] if diag else [])
                if any(0 <= j + b < h and 0 <= i + a < w and m[j + b, i + a] for a, b in near): self.px(x0 + i, y0 + j, c)

    def save(self, path):
        Image.fromarray(self.a).save(path)
        print(path)


def rnd(*k):
    v = 1469598103
    for i in k: v = ((v ^ (int(i) & 0xFFFFFFFF)) * 16777619 + 0x9E37) & 0xFFFFFFFF
    v ^= v >> 13
    v = v * 0x5BD1E995 & 0xFFFFFFFF
    return ((v ^ (v >> 15)) & 0xFFFF) / 65536


def band(ramp, v, x, y, strip=0.18):
    """A flat step of the ramp for v (0..1); only a thin strip where two steps meet is mixed, checkered."""
    f = max(0, min(0.9999, v)) * len(ramp)
    i, r = int(f), f - int(f)
    if r > 1 - strip and (x + y) % 2 and i + 1 < len(ramp): i += 1
    elif r < strip and (x + y) % 2 == 0 and i > 0: i -= 1
    return ramp[i]


def inside(pts, x, y):
    c = False
    for (ax, ay), (bx, by) in zip(pts, pts[1:] + pts[:1]):
        if (ay > y) != (by > y) and x < (bx - ax) * (y - ay) / (by - ay) + ax: c = not c
    return c


def wave(n, k, x, f):
    """A ripple that tiles at PERIOD and comes round in four frames."""
    return math.sin(2 * math.pi * (n * x / PERIOD + k * f / 4))


def portrait(model, tex, hair=True):
    """The front of his head as the game draws it, a texel to a pixel: rows of RGBA, 18 wide (his hair shows a pixel each side)."""
    g = json.load(open(os.path.join(ASSETS, f'geo/entity/{model}.geo.json')))['minecraft:geometry'][0]
    im = np.asarray(Image.open(os.path.join(ASSETS, f'textures/entity/{tex}.png')).convert('RGBA'))
    keep = {'body', 'brow_r', 'brow_l', 'wisps', 'lip_up', 'mouth_in', 'teeth', 'lip_low', 'eye_r', 'eye_l', 'mouth_corner_r', 'mouth_corner_l'}
    w, h, top = 18, 23, 27
    out, zb = np.zeros((h, w, 4), np.uint8), np.full((h, w), 1e9)
    for b in g['bones']:
        if b['name'] not in keep: continue
        for c in b.get('cubes', []):
            (ox, oy, oz), (sx, sy, sz) = c['origin'], c['size']
            if isinstance(c['uv'], dict):
                if 'north' not in c['uv']: continue
                (u, v), (uw, vh) = c['uv']['north']['uv'], c['uv']['north']['uv_size']
            else:
                d = 1 if 0 < sz < 1 else int(sz)
                u, v, uw, vh = c['uv'][0] + d, c['uv'][1] + d, max(1, int(sx)), max(1, int(sy))
            for j in range(h):
                for i in range(w):
                    fx, fy = (i - w / 2 + 0.5 - ox) / sx, (oy + sy - (top - j - 0.5)) / sy
                    if 0 <= fx < 1 and 0 <= fy < 1 and oz < zb[j, i]:
                        t = im[int(v + fy * vh), int(u + fx * uw)]
                        if t[3] > 40: out[j, i], zb[j, i] = t, oz
    if hair:
        for i in (0, w - 1):
            for j, c in ((9, (62, 44, 36)), (10, (44, 30, 30)), (11, (34, 24, 26))): out[j, i] = (*c, 255)
    return out


def channel(s, deep, line, lip):
    """The dark the fill runs in: a line round it, a shadow under its top edge."""
    x, y, w, h = CH
    s.rect(x - 1, y - 1, w + 2, h + 2, line)
    s.rect(x, y, w, h, deep[1])
    s.rect(x, y, w, 2, deep[0])
    for i in range(x, x + w): s.px(i, y + h, lip)


# ------------------------------------------------------------------ one: El Calvo

def taco(s):
    x0, x1, y0, y1 = 31, 257, 14, 36
    # the far half of the shell behind the filling, then the filling, then the near half
    for x in range(x0 + 5, x1 - 4):
        t = 8 + round(0.9 * math.sin(x * 0.11) + 0.5 * math.sin(x * 0.31))
        for y in range(t, 18): s.px(x, y, SHELL[3] if y == t else SHELL[2] if y == t + 1 else SHELL[1])
    x = x0 + 7
    k = 0
    while x < x1 - 14:                              # lettuce: ruffled leaves, each a lit edge over a dark fold
        w = 9 + int(rnd(k, 1) * 5)
        top = 7 + int(rnd(k, 2) * 3)
        for i in range(w):
            u = (i + 0.5) / w * 2 - 1
            t = top + round(3.2 * u * u) + (1 if (i % 4) == 2 else 0)
            for y in range(t, 18):
                d = y - t
                s.px(x + i, y, LETTUCE[3] if d == 0 else LETTUCE[2] if d < 3 and i % 4 != 2 else LETTUCE[1] if d < 6 else LETTUCE[0])
        x += w - 2
        k += 1
    for i, tx in enumerate((50, 77, 103, 128, 156, 181, 209, 232)):       # diced tomato, sat in the leaves
        ty = 8 + (i * 5) % 3
        s.art(tx, ty, ['.hrr.', 'hrrrd', 'rrrrd', 'rrrdd', '.ddd.'], {'h': TOMATO[3], 'r': TOMATO[2] if i % 2 else TOMATO[1], 'd': TOMATO[0]})
    # the near half
    for y in range(y0, y1):
        for x in range(x0, x1):
            cx = min(x - x0, x1 - 1 - x)
            r = 11
            if y > y1 - r and cx < r and (r - cx - 0.5) ** 2 + (y - (y1 - r) + 0.5) ** 2 > r * r: continue
            if cx < 2 - (y - y0) // 2: continue
            v = 0.9 - 0.66 * (y - y0) / (y1 - y0) + 0.05 * math.sin(x * 0.13) + 0.04 * math.sin(x * 0.37 + 2) - 0.03 * max(0, 5 - cx)
            s.px(x, y, band(SHELL[1:5], v, x, y, 0))
    for x in range(x0 + 2, x1 - 2): s.px(x, y0, SHELL[5] if x % 9 else SHELL[4])
    for i, (bx, by) in enumerate(((44, 32), (63, 31), (86, 33), (104, 31), (129, 32), (151, 33), (170, 31), (196, 32), (218, 33), (236, 31), (58, 16), (118, 16), (187, 16))):
        s.art(bx, by, (['.bb.', 'bddb', '.bb.'], ['.bbb.', 'bddb.'], ['bb.', 'bdb'])[i % 3], {'b': SHELL[1], 'd': SHELL[0]})     # toasted blisters
    channel(s, ((30, 12, 16), (52, 20, 22)), SHELL[0], SHELL[4])
    for i, cx in enumerate((46, 61, 72, 90, 111, 121, 140, 149, 168, 178, 199, 221, 229)):      # cheese, melting down over the lip
        ln = 4 + int(rnd(i, 7) * 3)
        lean = 1 if i % 2 else -1
        for j in range(ln):
            q = cx + (j // 2) * lean
            s.px(q, 11 + j, CHEESE[2])
            s.px(q + 1, 11 + j, CHEESE[1])
        s.px(q + (1 if lean > 0 else 0), 11 + ln, CHEESE[0])
    s.outline(0, 0, 288, 40, (58, 24, 24))
    # a lime wedge leaning on the end
    s.art(249, 27, ['...kkkkkk...', '..kgggggGk..', '.kgwllwlgGk.', 'kgwllwllwgGk', 'kgllwlwllgGk', 'kglwllllwgGk', '.kgggggggGk.', '..kkkkkkkk..'],
          {'k': (24, 58, 40), 'g': (86, 160, 52), 'G': (44, 110, 50), 'w': (240, 250, 200), 'l': (184, 222, 96)})
    # the flag on its toothpick: a potato smiling where the eagle goes
    s.rect(243, 1, 1, 14, (214, 160, 96))
    s.px(243, 0, (250, 214, 150))
    s.art(244, 1, ['kkkkkkkkkkkkkkk.', 'gggGwwwwwwWrrrRk', 'gggGwwyyywWrrrRk', 'gggGwykykyWrrrRk', 'gggGwyyyyyWrrrRk', 'gggGwykkkyWrrrRk', 'gggGwwyyywWrrrRk', 'gGGGwWWWWWWrRRRk', '.kkkkkkkkkkkkkk.'],
          {'k': (44, 26, 34), 'g': (34, 138, 76), 'G': (22, 96, 66), 'w': (250, 244, 226), 'W': (208, 196, 188), 'r': (214, 44, 48), 'R': (150, 24, 44), 'y': (222, 170, 82)})


def plate(s, cx, cy):
    """A talavera plate, his face on it."""
    blue, sky, white, sh = (30, 62, 150), (92, 146, 218), (248, 244, 230), (204, 206, 216)
    for y in range(48):
        for x in range(48):
            dx, dy = x + 0.5 - 24, y + 0.5 - 24
            r, a = math.hypot(dx, dy), math.atan2(dy, dx)
            if r > 22: continue
            low = dx + dy > 10
            if r > 20.8: c = blue
            elif r > 14.6:
                p = (a / (2 * math.pi) * 12) % 1 - 0.5                       # twelve petals round the rim, a yellow dot between them
                q = (r - 17.7) / 2.7
                c = sh if low else white
                if (p / 0.27) ** 2 + q * q < 1: c = sky if (p / 0.12) ** 2 + (q / 0.5) ** 2 < 1 else blue
                elif abs(abs(p) - 0.5) < 0.07 and abs(r - 18.4) < 1.1: c = (246, 176, 44)
            elif r > 13.6: c = blue
            else: c = (228, 96, 60) if ((x // 3) + (y // 3)) % 2 else (250, 236, 206)     # the red check of the paper under him
            s.px(cx - 24 + x, cy - 24 + y, c)
    face(s, cx, cy, portrait('papon_boss', 'papon_boss'))


def face(s, cx, cy, im, dy=0, rim=(46, 24, 26)):
    """His head, a dark line round it, set on the middle of the medallion."""
    h, w = im.shape[:2]
    x0, y0 = cx - w // 2, cy - 13 + dy
    m = np.pad(im[..., 3] > 0, 1)
    for j in range(h + 2):
        for i in range(w + 2):
            if not m[j, i] and any(0 <= j + b < h + 2 and 0 <= i + a < w + 2 and m[j + b, i + a] for a, b in ((0, 1), (0, -1), (1, 0), (-1, 0))):
                s.px(x0 + i - 1, y0 + j - 1, rim)
    s.paste(x0, y0, im)


def salsa(s):
    bits = [(3, 3, 'T'), (9, 6, 'o'), (14, 3, 'c'), (18, 6, 'T'), (24, 4, 'o'), (28, 7, 'c'), (6, 7, 's'), (21, 2, 's'), (12, 5, 's'), (30, 3, 's')]
    for f in range(4):
        for y in range(10):
            for x in range(288):
                v = 0.92 - y / 11 + 0.07 * wave(1, 1, x, f) + 0.05 * wave(3, -1, x + y * 2, f)
                s.px(x, 40 + f * 10 + y, band([(110, 14, 34), (160, 22, 34), (200, 38, 34), (228, 66, 42)], v, x, y))
            if y == 0:
                for x in range(288): s.px(x, 40 + f * 10, (255, 150, 104) if wave(2, 1, x, f) > -0.2 else (240, 98, 66))
        for bx, by, k in bits:
            for r in range(9):
                x, y = bx + r * 32, 40 + f * 10 + by
                if k == 'T': s.art(x, y, ['hrr', 'rrd'], {'h': (255, 170, 126), 'r': (244, 96, 62), 'd': (150, 20, 34)})
                elif k == 'o': s.art(x, y, ['ww', 'wd'], {'w': (252, 238, 212), 'd': (214, 176, 158)})
                elif k == 'c': s.art(x, y, ['gG', '.g'], {'g': (92, 172, 62), 'G': (46, 116, 54)})
                else: s.px(x, y, (255, 206, 96))


def p1(s):
    taco(s)
    salsa(s)
    plate(s, 24, 104)
    # the chip at the salsa's edge, loaded
    s.art(96, 80, ['....kkkkkkk...', '...kTTrrwTrk..', '..kTrrgTrrrrk.', '.kLLyyyyyyyyDk', '..kLyyybyyyDk.', '..kLyyyyyybDk.', '...kLyyyyyDk..', '...kLybyyyDk..', '....kLyyyDk...', '....kLyyyDk...',
                    '.....kLyDk....', '.....kLyDk....', '......kDk.....', '......kDk.....', '.......k......'],
          {'k': (70, 30, 24), 'T': (250, 142, 100), 'r': (212, 48, 40), 'g': (92, 172, 62), 'w': (252, 238, 212), 'L': (255, 236, 160), 'y': (244, 194, 88), 'D': (196, 122, 40), 'b': (182, 104, 40)})


# ------------------------------------------------------------------ two: El Papa Horneado

PUNCH = [['.............', '.............', '...o..o..o...', '....o.o.o....', '..oo.o.o.oo..', '....o.o.o....', '...o..o..o...', '.............', 'x.x.x.x.x.x.x'],       # a flower
         ['.............', '.............', '...oo...oo...', '...oo...oo...', '.............', '..o.......o..', '...ooooooo...', '.............', 'x.x.x.x.x.x.x'],       # a potato's grin
         ['.............', '.............', '......o......', '..o..ooo..o..', '.ooo..o..ooo.', '..o..ooo..o..', '......o......', '.............', 'x.x.x.x.x.x.x']]       # three stars


def baked(s):
    x0, x1, y0, y1 = 31, 254, 13, 37
    for y in range(y0, y1):
        for x in range(x0, x1):
            u = min(x - x0, x1 - 1 - x) + 0.5
            lump = 0.8 * math.sin(x * 0.09) + 0.5 * math.sin(x * 0.23 + 1)
            top, bot = y0 + (max(0, 9 - u) ** 2) / 9 + max(0, lump), y1 - (max(0, 9 - u) ** 2) / 9 - max(0, -lump)
            if not top <= y + 0.5 <= bot: continue
            v = 0.95 - 0.8 * (y - y0) / (y1 - y0) + 0.08 * math.sin(x * 0.17 + y)
            s.px(x, y, band(SKIN[1:], v, x, y, 0))
    for i, (ex, ey) in enumerate(((50, 15), (74, 16), (99, 15), (133, 16), (160, 15), (188, 16), (215, 15), (236, 16))):
        s.art(ex, ey, ['.ddd', 'dll.'] if i % 2 else ['ddd.', '.lld'], {'d': SKIN[1], 'l': SKIN[4]})     # its eyes
    # the split: fluffy flesh round the channel
    x, y, w, h = CH
    for i in range(x - 4, x + w + 3):
        e = max(0, x - 1 - i, i - x - w)
        up = 2 if (i // 5) % 3 else 3
        for j in range(y - up + e // 2, y + h + 2 - e // 2): s.px(i, j, FLESH[2] if j < y - 1 else FLESH[1] if j < y + h else FLESH[0])
    channel(s, ((44, 20, 20), (70, 36, 24)), SKIN[1], FLESH[2])
    # torn foil round its foot
    for x in range(x0, x1):
        u = min(x - x0, x1 - 1 - x) + 0.5
        k = (x * 7 // 5) % 11
        tear = 31 + (abs(k - 5) + 1) // 2 - (1 if (x // 23) % 2 else 0)
        for y in range(tear, 40):
            if y + 0.5 > 39 - (max(0, 10 - u) ** 2) / 10: continue
            a, b = (x + 2 * y) // 7, (x - 2 * y) // 6
            v = rnd(a, b, 5)
            c = FOIL[1] if v < 0.25 else FOIL[2] if v < 0.62 else FOIL[3]
            if y > 36: c = FOIL[max(0, FOIL.index(c) - 1)]
            if y == tear: c = FOIL[4]
            s.px(x, y, c)
    s.outline(0, 12, 288, 28, (40, 20, 28))
    # papel picado on a string over it
    line = {}
    for x in range(36, 243): line[x] = round(2.3 * math.sin(math.pi * ((x - 36) % 69) / 69))         # three swags
    hung = {}
    for i in range(13):
        fx = 38 + i * 16
        ty = max(line[fx], line[fx + 12])
        hung[i] = (fx, ty)
        hi, lo = FIESTA[i % 6]
        for j, row in enumerate(PUNCH[i % 3]):
            for k, o in enumerate(row):
                if o in 'o' or (o == '.' and j == 8): continue
                s.px(fx + k, ty + j, lo if j > 6 or k > 10 else hi)
        for k in range(13): s.px(fx + k, ty, (250, 238, 212))
    for i in range(12):                              # the string between them, stepping from one to the next
        (a, ya), (b, yb) = hung[i], hung[i + 1]
        for k in range(1, 4): s.px(a + 12 + k, round(ya + (yb - ya) * k / 4), (250, 238, 212))
    for x in range(33, 38): s.px(x, hung[0][1], (250, 238, 212))
    for x in range(243, 247): s.px(x, hung[12][1], (250, 238, 212))
    # the shaker
    s.art(244, 5, ['....kkkkkk....', '...kwSSSSsk...', '..kwSkSkSssk..', '..kwSSSSSssk..', '..kddddddddk..', '...kggggggk...', '..kwg....ggk..', '..kwg....ggk..', '.kwg......ggk.', '.kwgoWoWWogGk.', '.kwWWWWWWWWGk.', '.kwWWOWWWWoGk.',
                    '.kwWWWWWWoWGk.', '.kwWoWWWOWWGk.', '.kwWWWWWWWoGk.', '.kwWWWoWWWWGk.', '.kwWWWWWOWoGk.', '.kwWOWWWWWWGk.', '.kwWWWWoWWoGk.', '.kwWWWWWWWWGk.', '.kwWWOWWWoWGk.', '.kwWWWWWWoWGk.', '.kgWoWWWoWoGk.', '.kGggggggggGk.', '..kkkkkkkkkk..'],
          {'k': (44, 48, 72), 'w': (255, 255, 250), 'S': FOIL[3], 's': FOIL[1], 'd': FOIL[1], 'g': (176, 206, 214), 'G': (120, 150, 172), '.': None, 'W': (250, 246, 236), 'o': (222, 216, 214), 'O': (255, 255, 255)})
    for y, a, b in ((11, 249, 253), (12, 249, 253), (13, 248, 254)):
        for x in range(a, b): s.px(x, y, (206, 226, 226, 130))


def butter(s):
    for f in range(4):
        for y in range(10):
            for x in range(288):
                v = 0.98 - y / 10.5 + 0.10 * wave(1, 1, x + y, f) + 0.06 * wave(2, -1, x - y, f)
                s.px(x, 40 + f * 10 + y, band([(190, 96, 22), (226, 140, 28), (248, 182, 48), (255, 214, 88), (255, 236, 140)], v, x, y))
        for x in range(288):
            s.px(x, 40 + f * 10, (255, 252, 218) if wave(1, 1, x, f) > -0.55 else (255, 232, 140))
            if wave(1, 1, x + 7, f) > 0.72: s.px(x, 42 + f * 10, (255, 250, 206))                      # the gloss
        for bx, by, art in ((4, 5, ['gG.', '.gG']), (15, 3, ['.gG', 'gG.']), (25, 6, ['gGG'])):          # chives
            for r in range(9): s.art(bx + r * 32, 40 + f * 10 + by, art, {'g': (112, 174, 60), 'G': (56, 122, 50)})
        for bx, by in ((10, 7), (20, 5), (30, 3)):
            for r in range(9): s.px(bx + r * 32, 40 + f * 10 + by, (255, 255, 250))


def fries(s, cx, cy):
    """His baked face in a sunburst of fries."""
    n = 11
    for order in (1, 0):                             # the short ones behind, the long ones in front
        for i in range(n):
            if i % 2 != order: continue
            a = -math.pi / 2 + (i - n // 2) * math.radians(19)
            ln = (23.8 if order == 0 else 20.6) - rnd(i, 3) * 1.4
            ca, sa = math.cos(a), math.sin(a)
            for y in range(48):
                for x in range(48):
                    dx, dy = x + 0.5 - 24, y + 0.5 - 24
                    d, q = dx * ca + dy * sa, -dx * sa + dy * ca
                    if not 10 < d < ln or abs(q) > 2.5: continue
                    lit = q * (1 if ca * -0.7 + sa * -0.7 < 0 else 1)
                    up = (-sa * -0.7 + ca * -0.7) > 0             # which long side faces the light (top left)
                    lit = q if up else -q
                    c = FRY[0] if abs(q) > 1.6 or d > ln - 1 else FRY[3] if lit > 0.5 else FRY[2] if lit > -0.6 else FRY[1]
                    if d > ln - 3 and c != FRY[0]: c = FRY[1] if lit < 0.5 else FRY[2]
                    s.px(cx - 24 + x, cy - 24 + y, c)
    for y in range(48):
        for x in range(48):
            dx, dy = x + 0.5 - 24, y + 0.5 - 24
            r, a = math.hypot(dx, dy), math.atan2(dy, dx)
            if r > 16.6: continue
            if r > 15.6: c = (74, 22, 30)
            elif r > 13.4: c = (250, 240, 216) if int((a / (2 * math.pi) + 1) * 20) % 2 else (206, 38, 44)      # the paper cone's stripes
            elif r > 12.6: c = (110, 18, 36)
            else: c = (168, 28, 40) if dx + dy > 6 else (206, 38, 44)
            s.px(cx - 24 + x, cy - 24 + y, c)
    f = portrait('papon_boss', 'papon_boss_baked')
    face(s, cx, cy, f)
    for x, y in ((-5, -9), (3, -10), (6, -4), (-7, -1), (1, -8), (5, 3), (-6, 5)): s.px(cx + x, cy + y, (255, 252, 240))      # salted
    s.art(cx - 4, cy - 12, ['.hbbbbo.', 'hbbbbbbo', 'bb.bo.bo', '.b..o...'], {'h': (255, 252, 206), 'b': (255, 226, 112), 'o': (232, 166, 48)})     # a pat of butter on his crown


def p2(s):
    baked(s)
    butter(s)
    fries(s, 24, 104)
    # the melt's own edge, then the glint, three frames
    s.art(96, 80, ['hh..', 'bbh.', 'bbbh', 'bbbh', 'bbbo', 'bbbo', 'bboo', 'bbo.', 'boo.', 'oo..'], {'h': (255, 252, 218), 'b': (255, 214, 88), 'o': (226, 140, 28)})
    for f, n in enumerate((1, 2, 3, 2)):
        cx, cy = 108 + f * 9, 84
        for k in range(-n, n + 1):
            c = (255, 255, 255) if abs(k) < n else (255, 236, 150)
            s.px(cx + k, cy, c)
            s.px(cx, cy + k, c)
        if n == 3:
            for a, b in ((1, 1), (1, -1), (-1, 1), (-1, -1)): s.px(cx + a, cy + b, (255, 236, 150))


# ------------------------------------------------------------------ three: Para Siempre

FRET = ['GGGGGG..', 'G....G..', 'G.GG.G..', 'G..G.GGG']


def gilded(s):
    x0, x1, y0, y1 = 32, 250, 11, 37
    # the wing off its end: five golden feathers, crimson at the quill, the longest on top
    for i, (ang, ln) in enumerate(((8, 15), (-7, 19), (-21, 23), (-35, 26), (-50, 28))):
        a = math.radians(ang)
        bx, by = 246, 29 - i * 1.6
        ca, sa = math.cos(a), math.sin(a)
        for y in range(40):
            for x in range(236, 280):
                dx, dy = x + 0.5 - bx, y + 0.5 - by
                d, q = dx * ca + dy * sa, -dx * sa + dy * ca
                if not 0 < d < ln: continue
                w = 2.7 * min(1, (ln - d) / 5) ** 0.6
                if abs(q) > w: continue
                c = GOLD[0] if abs(q) > w - 0.8 else GOLD[5] if abs(q) < 0.45 else GOLD[4] if q < 0 else GOLD[2]
                if d < 8 and c not in (GOLD[0], GOLD[5]): c = ENAMEL[3] if q < 0 else ENAMEL[2]
                s.px(x, y, c)
    for y in range(y0, y1):
        for x in range(x0, x1):
            step = 3 if y in (y0, y0 + 1, y1 - 1, y1 - 2) else 0              # stepped corners
            if x >= x1 - step or x < x0 + step: continue
            k = (y - y0) / (y1 - y0 - 1)
            v = 0.98 - 0.8 * k + (0.10 if (x + y) % 46 < 7 else 0)              # polished: a slanted gleam now and then
            s.px(x, y, band(GOLD[1:5], v, x, y, 0))
    for x in range(x0 + 3, x1 - 3):
        s.px(x, y0, GOLD[5])
        s.px(x, y1 - 1, GOLD[0])
    # an enamel frieze above, the step fret in gold on it; a plain line of enamel below
    for y0_, h in ((13, 4), (32, 3)):
        s.rect(40, y0_, 204, h, ENAMEL[1])
        for x in range(40, 244): s.px(x, y0_, ENAMEL[0])
    for i in range(25):
        x = 42 + i * 8
        for j, r in enumerate(FRET):
            for k, o in enumerate(r):
                if o == 'G' and x + k < 243: s.px(x + k, 13 + j, GOLD[5] if j == 0 else GOLD[4] if j < 3 else GOLD[3])
    for i in range(25):
        x = 43 + i * 8
        s.px(x, 33, GOLD[4])
        s.px(x + 1, 33, GOLD[3])
    channel(s, ((30, 2, 16), (54, 6, 26)), GOLD[0], GOLD[5])
    # three suns set along its brow, a ruby in each
    for cx in (92, 142, 192):
        s.art(cx - 7, 7, ['.......h.......', '...h...h...h...', '....h.hhh.h....', '.....hyyyo.....', '..h.hyrRryo.o..', '...hyrWRRryo...', '.hhhyRRRRdyooo.', '...hyrRRdryo...', '..h.hyrdryo.o..', '.....hyyyo.....', '....o.ooo.o....'],
              {'h': GOLD[5], 'y': GOLD[4], 'o': GOLD[2], 'r': (150, 16, 44), 'R': (226, 40, 58), 'd': (120, 10, 40), 'W': (255, 196, 180)})
    s.outline(0, 0, 288, 40, (44, 14, 22))


def fire(s):
    ramp = [(96, 8, 34), (158, 18, 38), (214, 36, 38), (246, 92, 34), (255, 164, 48), (255, 222, 112), (255, 250, 216)]
    for f in range(4):
        for x in range(288):
            tongue = 0.5 + 0.28 * wave(3, 1, x + 1.6 * math.sin(2 * math.pi * x / 32), f) + 0.22 * wave(5, -1, x, f) + 0.12 * wave(2, 2, x, f)
            for y in range(10):
                up = (9 - y) / 9                                             # 0 at the foot, 1 at the top
                v = 0.95 - up * (1.12 - 0.62 * tongue)
                s.px(x, 40 + f * 10 + y, band(ramp, v, x, y, 0.14))
        for bx, by in ((5, 7), (16, 4), (26, 6)):                                # sparks rising through it
            for r in range(9): s.px((bx + r * 32), 40 + f * 10 + (by - 2 * f) % 8, (255, 244, 180))


def sun_stone(s, cx, cy):
    for y in range(48):
        for x in range(48):
            dx, dy = x + 0.5 - 24, y + 0.5 - 24
            r, a = math.hypot(dx, dy), math.atan2(dy, dx)
            if r > 18: continue
            lit = -(dx + dy) / (r + 0.01) / 1.414
            if r > 17: c = GOLD[0]
            elif r > 15.8: c = GOLD[5] if lit > 0.45 else GOLD[4] if lit > -0.3 else GOLD[2]
            elif r > 13.0:                                                       # the ring of glyphs
                p = (a / (2 * math.pi) * 20) % 1
                c = ENAMEL[1] if p < 0.4 else GOLD[3] if lit > -0.2 else GOLD[2]
            elif r > 12.2: c = GOLD[0]
            else: c = ENAMEL[3] if r > 10.8 else ENAMEL[2]
            s.px(cx - 24 + x, cy - 24 + y, c)
    f = portrait('papon_ascended', 'papon_ascended')
    for j in range(f.shape[0]):                                                  # gold, not baked: his skin's tones moved up the gold ramp
        for i in range(1, 17):
            r, g, b, a = (int(v) for v in f[j, i])
            if a and r > 150 and r - b > 90: f[j, i, :3] = band(GOLD[2:6], (r - 160) / 84, i, j, 0)
    face(s, cx, cy, f, 1, GOLD[0])
    rows = ['h...h...hh...h...h', 'hh.hyh.hyyo.hyo.oo', 'hyhyyohyyyyohyyoyo', 'hyyrryyyRRyyyrryyo', 'hyyrryyyRRyyyrryyo', 'oooooooooooooooooo']
    crown = lambda x, y: 0 <= y < 6 and 0 <= x < 18 and rows[y][x] != '.'
    s.art(cx - 9, cy - 15, rows, {'h': GOLD[5], 'y': GOLD[4], 'o': GOLD[2], 'r': (196, 26, 52), 'R': (244, 60, 70)})
    for x in range(-10, 10):                                                     # a dark line over its points, to lift it off the stone
        for y in range(-16, -9):
            if crown(x + 9, y + 15) is False and any(crown(x + 9 + a, y + 15 + b) for a, b in ((0, 1), (1, 0), (-1, 0), (0, -1))): s.px(cx + x, cy + y, GOLD[0])
    y = cy - 9
    for x in range(cx - 10, cx + 10): s.px(x, y, GOLD[0])


def rays(s):
    for f in range(8):
        ox, oy = (f % 4) * 52, 128 + (f // 4) * 52
        for i in range(16):
            a = i * math.pi / 8 + f * math.pi / 32
            ln, w = (25.6, 3.3) if i % 2 == 0 else (22.4, 2.4)
            ca, sa = math.cos(a), math.sin(a)
            for y in range(52):
                for x in range(52):
                    dx, dy = x + 0.5 - 26, y + 0.5 - 26
                    d, q = dx * ca + dy * sa, -dx * sa + dy * ca
                    if not 15.5 < d < ln: continue
                    e = w * (ln - d) / (ln - 16.5)
                    if abs(q) > e: continue
                    side = q * (-sa * -0.7 + ca * -0.7) > 0
                    s.px(ox + x, oy + y, (GOLD[5] if side else GOLD[3]) if i % 2 == 0 else ((250, 110, 60) if side else ENAMEL[2]))
        s.outline(ox, oy, 52, 52, GOLD[0])


def p3(s):
    gilded(s)
    fire(s)
    sun_stone(s, 24, 104)
    rays(s)
    # the fire's edge, four frames of tongues licking ahead of it
    for f in range(4):
        for y in range(12):
            reach = 3.4 + 2.6 * math.sin(y * 1.15 + f * math.pi / 2) + 1.2 * math.sin(y * 2.3 - f * math.pi / 2)
            for x in range(9):
                v = 1 - x / max(1, reach)
                if v > 0: s.px(96 + f * 10 + x, 80 + y, band([(214, 36, 38), (246, 92, 34), (255, 164, 48), (255, 222, 112), (255, 250, 216)], v, x, y))


# ------------------------------------------------------------------ four: the Final Guardian

MARI = {7: ['..ooo..', '.ohhoo.', 'ohoyhoo', 'ohyydor', 'oohydor', '.ooorr.', '..rrr..'], 5: ['.oho.', 'ohyoo', 'oyyor', 'ooorr', '.rrr.']}
MPAL = {'o': (250, 142, 26), 'h': (255, 196, 60), 'y': (255, 230, 124), 'd': (190, 76, 20), 'r': (196, 74, 24)}
CRANE = ['.bbbbb.', 'bbbbbbb', 'b..b..b', 'b..b..b', 'bbb.bbb', '.bbbbb.', '.b.b.b.']


def marigold(s, x, y, n, k=0):
    r = MARI[n]
    s.art(x - n // 2, y - n // 2, r if k % 2 == 0 else [q[::-1] for q in r], MPAL)


def altar(s):
    x0, x1, y0, y1 = 32, 256, 12, 38
    for y in range(y0, y1):
        for x in range(x0, x1):
            e = min(y - y0, y1 - 1 - y)
            step = 4 if e < 2 else 2 if e < 4 else 0
            if x < x0 + step or x >= x1 - step: continue
            b = min(x - x0 - step, x1 - step - 1 - x, e)
            if b == 0: c = BONE[3] if y < y0 + 6 else BONE[2] if y < y1 - 4 else BONE[1]
            elif b == 1: c = OBS[0]
            else:
                q = (x * 2 + y * 3) % 61                                         # obsidian: long glassy facets, a hard gleam on their edges
                c = OBS[3] if q < 3 else OBS[2] if q < 14 or 40 < q < 47 else OBS[1]
                if y > 30 and c != OBS[1]: c = OBS[OBS.index(c) - 1]
            s.px(x, y, c)
    channel(s, ((10, 6, 18), (22, 12, 34)), BONE[1], BONE[2])
    for i in range(18):                                                           # a wall of skulls in the dark behind the fill
        for j, r in enumerate(CRANE):
            for k, o in enumerate(r):
                if o == 'b': s.px(43 + i * 11 + k, 21 + j, (58, 40, 78) if j < 2 else (46, 30, 64))
    for i in range(25):                                                           # the fret along its foot, inlaid bone
        x = 44 + i * 8
        for j, r in enumerate(FRET):
            for k, o in enumerate(r):
                if o == 'G' and x + k < 243: s.px(x + k, 31 + j, BONE[3] if j == 0 else BONE[2] if j < 3 else BONE[1])
    # the garland: hung in swags off its brow, big heads at the pins, small ones and leaves between
    pins = [46, 78, 110, 142, 174, 206, 236]
    for a, b in zip(pins, pins[1:]):
        for x in range(a, b + 1):
            y = 12 + round(4 * math.sin(math.pi * (x - a) / (b - a)))
            s.px(x, y, cal.LEAF[0])
            if x % 3: s.px(x, y + (1 if x % 2 else -1), cal.LEAF[1] if x % 4 else (96, 180, 84))
        for n, t in enumerate((0.27, 0.5, 0.73)):
            x = a + round((b - a) * t)
            marigold(s, x, 12 + round(4 * math.sin(math.pi * t)), 5, n)
    for i, x in enumerate(pins):
        marigold(s, x, 12, 7, i)
        for k in (-1, 1): s.px(x + 5 * k, 11, ROSE_HI if i % 2 else (112, 224, 196))
    s.outline(0, 0, 288, 40, (8, 5, 14))
    # the candles at its end
    for x, y, w in ((246, 13, 6), (253, 6, 7), (261, 18, 6)):
        for j in range(y, 39):
            for i in range(w):
                c = WAX[3] if i == 1 else WAX[2] if i < w - 2 else WAX[1]
                if i in (0, w - 1): c = WAX[0]
                if j == y: c = WAX[3] if 0 < i < w - 1 else WAX[1]
                if j == 38: c = WAX[0]
                s.px(x + i, j, c)
        for i, ln in ((0, 5), (w - 2, 9), (w // 2, 3)):                         # wax run down them
            for j in range(ln): s.px(x + i, y + j, WAX[3] if j < ln - 1 else WAX[2])
        s.px(x + w // 2, y - 1, (44, 28, 34))
        for j in range(y, 39):
            for i in (x - 1, x + w): s.px(i, j, (24, 14, 26), over=False)


ROSE_HI = (255, 96, 170)


def offering(s):
    ramp = [(74, 24, 112), (136, 28, 130), (206, 36, 122), (240, 78, 72), (250, 132, 34), (255, 184, 56)]
    for f in range(4):
        for y in range(10):
            for x in range(288):
                v = 1.0 - y / 9.6 + 0.09 * wave(1, 1, x, f) + 0.07 * wave(3, -1, x, f)
                s.px(x, 40 + f * 10 + y, band(ramp, v, x, y, 0.2))
        for x in range(288): s.px(x, 40 + f * 10, (255, 240, 172) if wave(2, 1, x, f) > -0.4 else (255, 206, 92))
        for i, (bx, by) in enumerate(((3, 3), (11, 6), (19, 2), (26, 5))):        # petals adrift in it
            y = by + (1 if (f + i) % 4 == 0 else 0)
            for r in range(9): s.art(bx + r * 32, 40 + f * 10 + y, ['.hh', 'hoo'] if i % 2 else ['hh.', 'ooh'], {'h': (255, 226, 120), 'o': (255, 166, 44)})


def guardian(s, cx, cy):
    # the penacho: quetzal plumes fanned behind him, rose at the eye, gold at the tip
    n = 13
    for order in (1, 0):
        for i in range(n):
            if i % 2 != order: continue
            a = math.radians(-90 + (i - n // 2) * 17.5)
            ln = 24 if order == 0 else 20.5
            ca, sa = math.cos(a), math.sin(a)
            for y in range(48):
                for x in range(48):
                    dx, dy = x + 0.5 - 24, y + 0.5 - 24
                    d, q = dx * ca + dy * sa, -dx * sa + dy * ca
                    if not 8 < d < ln: continue
                    w = 3.0 * min(1, (ln - d + 0.6) / 3.2) ** 0.5
                    if abs(q) > w: continue
                    lit = q * (-sa * -0.7 + ca * -0.7) > 0
                    R = cal.JADE if order == 0 else cal.TURQ
                    c = OBS[0] if abs(q) > w - 0.75 else R[2] if lit else R[1]
                    if order == 0 and ln - 6.4 < d < ln - 2.4 and abs(q) < 1.7: c = cal.ROSA[1] if d < ln - 3.4 else cal.MARIGOLD[2]
                    s.px(cx - 24 + x, cy - 24 + y, c)
    for y in range(48):
        for x in range(48):
            r = math.hypot(x + 0.5 - 24, y + 0.5 - 24)
            if r < 15.4: s.px(cx - 24 + x, cy - 24 + y, BONE[3] if r > 14.4 and x + y < 44 else BONE[1] if r > 14.4 else OBS[0] if r > 13.4 else OBS[2] if x + y < 40 else OBS[1])
    # cempasuchil heaped round the foot of it
    for i in range(9):
        a = math.radians(-8 + i * 24.5)
        marigold(s, round(cx + math.cos(a) * 17), round(cy + math.sin(a) * 17), 7 if i % 2 == 0 else 5, i)
    face(s, cx, cy, portrait('papon_muertos', 'papon_muertos', hair=False), 0, OBS[0])
    # his gold band with its jade
    s.art(cx - 9, cy - 14, ['......hhhhhh......', '.....hyjJJjyo.....', 'hhhhhyyJWJJyyooooo', 'jyrryjyyjjyyjyrryj', 'oooooooooooooooooo'],
          {'h': GOLD[5], 'y': GOLD[4], 'o': GOLD[2], 'j': cal.JADE[1], 'J': cal.JADE[2], 'W': cal.JADE[3], 'r': cal.RED[1]})


def p4(s):
    altar(s)
    offering(s)
    guardian(s, 24, 104)
    # overlay: the dead's light along the medallion's own edge
    m = s.a[80:128, 0:48, 3] > 0
    for y in range(48):
        for x in range(48):
            if m[y, x] and not all(0 <= y + b < 48 and 0 <= x + a < 48 and m[y + b, x + a] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): s.px(48 + x, 80 + y, SOUL[2])
    # the soul fire at the fill's edge
    for f in range(4):
        for y in range(12):
            reach = 3.2 + 2.6 * math.sin(y * 1.0 + f * math.pi / 2) + 1.3 * math.sin(y * 2.2 - f * math.pi / 2)
            for x in range(9):
                v = 1 - x / max(1, reach)
                if v > 0: s.px(96 + f * 10 + x, 80 + y, band(SOUL, v, x, y))
    # candle flames, four frames
    F = [['...o...', '...o...', '..oy...', '..oyo..', '.oyyo..', '.oywyo.', '.oywyo.', '..owo..', '...b...'], ['..o....', '...o...', '..oyo..', '..oyo..', '.oyyyo.', '.oywyo.', '.oywyo.', '..owo..', '...b...'],
         ['.......', '...o...', '...yo..', '..oyo..', '..oyyo.', '.oywyo.', '.oywyo.', '..owo..', '...b...'], ['....o..', '...o...', '..oyo..', '..oyo..', '.oyyo..', '.oywyo.', '.oywyo.', '..owo..', '...b...']]
    for f, r in enumerate(F): s.art(96 + f * 8, 96, r, {'o': FLAME[1], 'y': FLAME[2], 'w': FLAME[3], 'b': (70, 120, 200)})
    # a falling petal, four turns; the bone that marks a stage, whole and broken
    for f, r in enumerate((['.hho', 'hooo', 'oor.'], ['.ho.', '.hoo', '..or'], ['hho.', 'ooor', '.rr.'], ['..h.', '.hoo', '.or.'])): s.art(96 + f * 6, 110, r, MPAL)
    bone = ['b.b', 'bbb', '.b.', '.b.', '.b.', '.b.', '.b.', '.b.', '.b.', '.b.', '.b.', '.b.', 'bdb', 'd.d']
    s.art(140, 80, bone, {'b': BONE[4], 'd': BONE[2]})
    s.art(146, 80, [r if i not in (6, 7) else '...' for i, r in enumerate(bone)], {'b': BONE[1], 'd': BONE[0]})


BARS = {1: p1, 2: p2, 3: p3, 4: p4}


def build(out):
    for k, fn in BARS.items():
        s = Sheet()
        fn(s)
        s.save(os.path.join(out, f'bar_p{k}.png'))


if __name__ == '__main__':
    build(sys.argv[sys.argv.index('--out') + 1] if '--out' in sys.argv else os.path.join(ASSETS, 'textures/gui'))
