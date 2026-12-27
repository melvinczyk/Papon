#!/usr/bin/env python3
"""What the quick time events are drawn with (client/QteGame), one sheet a phase, in the colours of that phase's boss bar (gen_boss_bars, the user's own go-ahead on the look):

  qte_1  the taco stand: gingham paper, a cleaver, hot sauce, the stand's awning
  qte_2  the potato: slices of him in foil, a masher, butter, fries on a string
  qte_3  Mexico: talavera, the piñata stick, tequila, papel picado in the flag's colours
  qte_4  the Day of the Dead: cempasuchil round bone, a femur, a black clay jug, papel picado of skulls

textures/gui/qte_<n>.png, 256 x 256:
  keys 24x24 at 24 n, 0: resting, next, right, wrong, off      wide 72x24: 0,24 72,24 0,48 72,48 0,72
  lives 16x16 at 120,0 and 136,0 (gone)      needle 9x24 at 154,0
  tool 48x48 at 144,32 (its end to the left)      drink 48x48 at 192,32 (upright)
  ring 64x64 at 144,80      closing ring 64x64 at 0,128      flowers 16x16 at 64 + 16 n, 128 (green, white, red, gold)
  garland 128x28 at 0,96 (tiles)

  python3.11 tools/gen_qte_ui.py [--look out.png]
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import calavera as cal
import gen_boss_bars as bb
from gen_boss_bars import BONE, ENAMEL, FLESH, FOIL, FRY, GOLD, LETTUCE, OBS, SHELL, SKIN, SOUL, TOMATO, band, rnd

OUT = os.path.join(bb.ASSETS, 'textures/gui')
BLUE, SKY, WHITE, YOLK = (30, 62, 150), (92, 146, 218), (248, 244, 230), (246, 176, 44)
GREEN, RED = [(12, 72, 48), (24, 116, 66), (60, 160, 84)], [(118, 14, 30), (190, 28, 40), (226, 66, 58)]
MARI = [(150, 56, 20), (214, 98, 22), (250, 142, 26), (255, 196, 60), (255, 230, 124)]
GREY = [(44, 40, 42), (78, 72, 72), (112, 104, 102), (146, 138, 132)]
WOOD = [(70, 38, 26), (112, 64, 34), (154, 96, 48), (196, 136, 74)]


def mix(a, b, k): return tuple(int(round(a[i] + (b[i] - a[i]) * k)) for i in range(3))


def depth(x, y, w, h, r):
    """How far inside a rounded box a pixel is."""
    dx, dy = abs(x + .5 - w / 2) - (w / 2 - r), abs(y + .5 - h / 2) - (h / 2 - r)
    return r - (math.hypot(max(dx, 0), max(dy, 0)) + min(max(dx, dy), 0))


# ------------------------------------------------------------------ the keys: resting, next, right, wrong, off

def key1(s, X, Y, w, h, st):
    """A sheet of the stand's gingham paper in its steel tray."""
    ink = [TOMATO[1], (240, 150, 24), LETTUCE[1], (96, 12, 30), GREY[1]][st]
    mid = [(250, 238, 214), (255, 222, 112), (186, 224, 120), (234, 116, 84), GREY[2]][st]
    for y in range(h):
        for x in range(w):
            d = depth(x, y, w, h, 4)
            if d <= 0: continue
            if y >= h - 3: c = FOIL[1] if y < h - 1 else FOIL[0]
            elif d < 1: c = mix(ink, (30, 10, 14), .55)
            elif d < 5: c = ink if ((x // 2) + (y // 2)) % 2 else mix(ink, (255, 246, 230), .8 if st != 4 else .3)
            else: c = mix(mid, (255, 255, 246), .35) if d < 6 and x + y < (w + h) / 2 else mid
            s.px(X + x, Y + y, c)


def key2(s, X, Y, w, h, st):
    """A slice off a potato: the skin round it, foil under it."""
    skin = [SKIN, SKIN, SKIN, [(24, 14, 16), (44, 24, 22), (66, 34, 26), (90, 46, 30), (110, 60, 36)], GREY + [GREY[3]]][st]
    flesh = [FLESH, [(240, 170, 44), (255, 206, 84), (255, 238, 156)], [(150, 190, 84), (196, 220, 116), (232, 244, 176)], [(120, 52, 30), (164, 78, 42), (200, 112, 60)], [GREY[1], GREY[2], GREY[2]]][st]
    for y in range(h):
        for x in range(w):
            lump = .9 * math.sin(x * .55 + 1) + .7 * math.sin(y * .7 + x * .2)
            d = depth(x, y, w, h - 1, 9) + lump * .55 - .3
            if d <= 0: continue
            if d < 2.6: c = skin[1] if d < 1 else skin[3] if x + y * 1.4 < (w + h) * .5 else skin[2]
            else: c = band(flesh, 1.05 - (x / w * .35 + y / h * .75), x, y)
            if y > h - 5 and d < 4.5: c = FOIL[1 + (x * 7 + y * 3) % 3]              # torn foil
            s.px(X + x, Y + y, c)
    if st == 2:
        for i, (a, b) in enumerate(((.25, .3), (.72, .25), (.8, .62), (.2, .66))): s.art(X + int(a * w), Y + int(b * h), ['gG'] if i % 2 else ['g', 'G'], {'g': LETTUCE[2], 'G': LETTUCE[1]})
    if st == 1: s.art(X + 5, Y + 4, ['hhh.', 'h...'], {'h': (255, 252, 214)})


def key3(s, X, Y, w, h, st):
    """A talavera tile."""
    line = [BLUE, ENAMEL[2], GREEN[1], RED[0], GREY[1]][st]
    soft = [SKY, (240, 92, 60), GREEN[2], RED[1], GREY[2]][st]
    glaze = [WHITE, (255, 214, 92), (214, 240, 196), (240, 130, 104), GREY[2]][st]
    dot = [YOLK, WHITE, YOLK, YOLK, GREY[3]][st]
    for y in range(h):
        for x in range(w):
            d = depth(x, y, w, h, 2)
            if d <= 0: continue
            cx, cy = min(x, w - 1 - x), min(y, h - 4 - y)
            r = math.hypot(cx - 1, cy - 1)
            if y >= h - 3: c = mix(line, (20, 14, 30), .55)
            elif d < 1: c = line
            elif d < 2: c = soft
            elif r < 2.4: c = dot
            elif r < 5.2: c = line if r < 4.4 else soft
            else: c = mix(glaze, (255, 255, 255), .4) if y < 4 else glaze
            s.px(X + x, Y + y, c)


def key4(s, X, Y, w, h, st):
    """Cempasuchil all round a button of old bone."""
    petals = [[OBS[1], (92, 48, 74), (140, 66, 70), (178, 92, 58)], MARI, [SOUL[0], SOUL[0], SOUL[1], SOUL[2], SOUL[3]], [(60, 8, 44), (110, 14, 70), (176, 24, 100), (226, 60, 130)], [OBS[0], OBS[1], OBS[2], OBS[2]]][st]
    bone = [BONE[1:4], [BONE[3], (255, 244, 206), (255, 252, 230)], [(140, 220, 200), (190, 244, 224), (232, 255, 246)], [BONE[0], BONE[1], BONE[1]], [OBS[2], OBS[3], OBS[3]]][st]
    for y in range(h):
        for x in range(w):
            d = depth(x, y, w, h, 11)
            along = (x - w / 2) if abs(y - h / 2) > h / 2 - 7 and 10 < x < w - 10 else math.atan2(y + .5 - h / 2, min(x + .5 - 12, 0) if x < w / 2 else max(x + .5 - w + 12, 0)) * 10
            d += .9 * math.cos(along * 2 * math.pi / 5.2) - .7
            if d <= 0: continue
            if d < 5.2:
                n = len(petals)
                c = band(petals, .15 + d / 6.4 + (.18 if x + y < (w + h) / 2 else -.04) - (.25 if math.cos(along * 2 * math.pi / 5.2) < -.72 else 0), x, y)
            elif d < 6.1: c = OBS[0]
            else: c = band(bone, 1 - y / h * .9, x, y)
            s.px(X + x, Y + y, c)


# ------------------------------------------------------------------ what he comes at you with

def rod(s, x0, x1, y, ramp, w=6):
    for x in range(x0, x1):
        for j in range(w): s.px(x, y + j, ramp[3] if j == 1 else ramp[2] if j < w * .6 else ramp[1] if j < w - 1 else ramp[0])


def cleaver(s, X, Y):
    for y in range(4, 32):
        for x in range(6, 30):
            if x > 27 and y < 6 or math.hypot(x - 25, y - 9) < 1.8: continue
            c = FOIL[4] if x < 8 else FOIL[3] if x < 10 else band(FOIL[1:4], 1.0 - (x - 10) / 26 - (y - 4) / 80, x, y)
            if 12 < x + y * .5 < 15: c = FOIL[4]
            s.px(X + x, Y + y, c)
    for y in range(32, 47):
        for x in range(22, 29): s.px(X + x, Y + y, FOIL[1] if y < 34 else WOOD[3] if x == 23 else WOOD[2] if x < 26 else WOOD[1])
    for y in (37, 43): s.px(X + 25, Y + y, GOLD[4])


def masher(s, X, Y):
    rod(s, X + 26, X + 47, Y + 21, WOOD, 7)
    rod(s, X + 24, X + 27, Y + 20, FOIL, 9)
    for x in range(11, 25):                        # its two arms
        k = (x - 11) / 14
        for sg in (-1, 1):
            y = 24 + sg * (15 * (1 - k) ** .7 + 1)
            for j in range(3): s.px(X + x, Y + int(y) + j - 1, FOIL[3 - j])
    for y in range(4, 45):                         # the plate, end on, wire bent back and forth
        z = int(2 * math.sin(y * .78))
        for j in range(5): s.px(X + 7 + z + j, Y + y, [FOIL[4], FOIL[3], FOIL[2], FOIL[1], FOIL[0]][j])
    for x, y in ((4, 9), (3, 17), (4, 30), (3, 39)): s.art(X + x, Y + y, ['.ff', 'fFF', '.FF'], {'f': FLESH[2], 'F': FLESH[1]})


def palo(s, X, Y):
    """The stick for the piñata, in its tissue."""
    for x in range(3, 47):
        for j in range(8):
            b = (x + j // 2) // 5 % 3
            r = [GREEN, [(196, 186, 176), WHITE, (255, 255, 255)], RED][b] if x < 36 else WOOD
            s.px(X + x, Y + 20 + j, r[2] if j < 3 else r[1] if j < 6 else r[0])
        if x < 36 and x % 5 in (0, 1):
            for j in (19, 28): s.px(X + x, Y + j, [GREEN, [(226, 218, 206)] * 3, RED][(x + 2) // 5 % 3][1])
    for i in range(9): s.px(X + 2, Y + 21 + i % 6, WHITE)
    for i in range(5):                                              # its ribbons
        for k in range(8 - i % 3): s.px(X + 34 + i + k // 3, Y + 28 + k, [GREEN[2], WHITE, RED[2], YOLK, RED[1]][i])


def femur(s, X, Y):
    rod(s, X + 10, X + 40, Y + 21, [BONE[0], BONE[1], BONE[3], BONE[4]], 6)
    for cx, cy, r in ((8, 19, 5.6), (8, 28, 5.6), (41, 20, 4.6), (41, 27, 4.6)):
        for y in range(48):
            for x in range(48):
                d = math.hypot(x + .5 - cx, y + .5 - cy)
                if d < r: s.px(X + x, Y + y, band(BONE[1:5], .95 - ((x - cx) + (y - cy) + r * 2) / (r * 5), x, y))
    for i, x in enumerate((17, 22, 27)): s.art(X + x, Y + 22, ['.p.', 'pyp', '.p.'], {'p': (236, 46, 140) if i % 2 == 0 else SOUL[1], 'y': MARI[3]})
    bb.marigold(s, X + 34, Y + 23, 7)


def body(s, X, Y, prof, ramp, x0=24):
    """A turned thing, upright: its half width at every row."""
    for y, w in prof:
        for x in range(int(-w), int(w) + 1):
            s.px(X + x0 + x, Y + y, band(ramp, .8 - (x + w) / (2 * w + 1) * .75 + (.25 if -w + 1 < x < -w * .4 else 0), x, y, .1))


def steps(rows): return [(y, w) for a, b, w0, w1 in rows for y, w in ((y, w0 + (w1 - w0) * (y - a) / max(1, b - a)) for y in range(a, b))]


def sauce(s, X, Y):
    body(s, X, Y, steps([(3, 16, 1, 4)]), TOMATO)
    body(s, X, Y, steps([(16, 19, 9, 9)]), TOMATO[:3])
    body(s, X, Y, steps([(19, 46, 9, 9.4)]), TOMATO)
    for y in range(25, 40):
        for x in range(-8, 9): s.px(X + 24 + x, Y + y, (252, 240, 216) if x < 4 else (226, 204, 184))
    s.art(X + 18, Y + 28, ['.......g.', '......gg.', '..rrrrg..', '.rRRRr...', 'rRRr.....', 'rr.......'], {'g': LETTUCE[2], 'r': TOMATO[1], 'R': TOMATO[2]})


def butter(s, X, Y):
    """A jug of it, melted, running down the side."""
    body(s, X, Y, steps([(6, 9, 8, 7), (9, 18, 7, 8), (18, 40, 11, 11), (40, 45, 11, 8)]), FOIL[1:])
    for x in range(-7, 8): s.px(X + 24 + x, Y + 6, FRY[3])
    for i, ln in enumerate((9, 17, 6, 12, 5)):
        for y in range(ln):
            for k in range(3): s.px(X + 16 + i * 3 + k, Y + 7 + y, FRY[3] if k == 0 else FRY[2])
    for a in range(24):
        t = math.radians(-80 + a * 7)
        for r in (8, 9, 10): s.px(X + 34 + int(math.cos(t) * r * .6), Y + 24 + int(math.sin(t) * r), FOIL[3 if r == 10 else 2])


def tequila(s, X, Y):
    body(s, X, Y, steps([(2, 8, 3.4, 3.4)]), GOLD[1:5])
    body(s, X, Y, steps([(8, 18, 2.6, 2.8), (18, 24, 3, 9.5), (24, 46, 9.5, 9.5)]), [(150, 84, 20), (206, 134, 34), (240, 184, 72), (255, 226, 146)])
    for y in range(28, 42):
        for x in range(-9, 10): s.px(X + 24 + x, Y + y, GREEN[1] if x < -3 else WHITE if x < 4 else RED[1])
    s.art(X + 20, Y + 30, ['...a...', '.a.a.a.', '.aaaaa.', 'a.aAa.a', '.aAAAa.', '..AAA..'], {'a': GREEN[2], 'A': GREEN[0]})          # agave
    for y in range(26, 45): s.px(X + 17, Y + y, (255, 248, 214))


def clay(s, X, Y):
    body(s, X, Y, steps([(6, 9, 6, 5), (9, 15, 5, 5), (15, 26, 6, 13), (26, 38, 13, 12), (38, 46, 12, 6)]), OBS)
    for x in range(-5, 6): s.px(X + 24 + x, Y + 6, SOUL[2])
    s.art(X + 18, Y + 22, ['...bbbbbb...', '..bbbbbbbb..', '.bbbbbbbbbb.', '.bkkkbbkkkb.', '.bkokbbkokb.', '.bkkkbbkkkb.', '.bbbbkkbbbb.', '..bbbbbbbb..', '..bkbkbkbk..', '...bbbbbb...'], {'b': BONE[3], 'k': OBS[0], 'o': MARI[2]})
    for i in range(6): s.px(X + 14 + i * 4, Y + 37 + i % 2, (236, 46, 140))


# ------------------------------------------------------------------ rings, strings

def ring_of(s, X, Y, k):
    for y in range(64):
        for x in range(64):
            dx, dy = x + .5 - 32, y + .5 - 32
            r, a = math.hypot(dx, dy), math.atan2(dy, dx) / (2 * math.pi) + .5
            lit = (.5 - (dx + dy) / 90)
            c = None
            if k == 1:                                         # a tortilla, bitten through
                q = r + .7 * math.sin(a * 60) * .6
                if 23 < q < 29.5: c = band(SHELL[1:], lit * .9 + .1 - abs(q - 26) / 14, x, y)
                if c and rnd(int(a * 34), 5) < .3 and abs(q - 26) < 1.6: c = SHELL[1]
                if 29.5 <= q < 30.5 or 22 < q <= 23: c = SHELL[0]
            elif k == 2:                                       # the fry cone's rim, fries stood round it
                n = a * 26 % 1 - .5
                if r < 22 or r > 31.5 - rnd(int(a * 26), 2) * 2.4: pass
                elif r < 26: c = (WHITE if int(a * 40) % 2 else RED[1]) if 22.8 < r < 25.2 else RED[0]
                elif abs(n) < .36: c = FRY[3] if n < -.1 else FRY[2] if n < .16 else FRY[1]
            elif k == 3:                                       # the flag's three colours, a sun's teeth
                n = abs(a * 24 % 1 - .5)
                if 22 < r < 27.4: c = [GREEN, [(200, 190, 180), WHITE, (255, 255, 255)], RED][int(a * 12) % 3][2 if lit > .6 else 1] if 22.8 < r < 26.4 else GOLD[1]
                elif 27.4 <= r < 27.4 + 4.2 * (1 - n * 2): c = GOLD[4] if lit > .5 else GOLD[3]
            if c: s.px(X + x, Y + y, c)
    if k == 4:                                                 # a crown of cempasuchil
        for i in range(120):
            a = i / 120 * 2 * math.pi
            s.px(X + 32 + math.cos(a) * 26, Y + 32 + math.sin(a) * 26, cal.LEAF[1])
        for i in range(20):
            a = i / 20 * 2 * math.pi
            bb.marigold(s, round(X + 31.5 + math.cos(a) * 26), round(Y + 31.5 + math.sin(a) * 26), 7 if i % 2 == 0 else 5, i)
        for i in range(10):
            a = (i + .5) / 10 * 2 * math.pi
            s.px(X + 31.5 + math.cos(a) * 30, Y + 31.5 + math.sin(a) * 30, (255, 96, 170) if i % 2 else SOUL[2])


def closing(s, X, Y, k):
    ramp = [None, TOMATO, FRY, [ENAMEL[3], GOLD[3], GOLD[4], GOLD[5]], SOUL][k]
    for y in range(64):
        for x in range(64):
            dx, dy = x + .5 - 32, y + .5 - 32
            r, a = math.hypot(dx, dy), math.atan2(dy, dx)
            if abs(r - 29) < 1.5 and (k != 4 or math.cos(a * 24) > -.75): s.px(X + x, Y + y, ramp[3] if r < 29.4 else ramp[2])



def rod_up(s, x, y0, y1):
    for y in range(y0, y1): s.px(x, y, FRY[3]), s.px(x + 1, y, FRY[2]), s.px(x + 2, y, FRY[1])


SKULL = ['.............', '...ooooooo...', '..o.......o..', '..o.oo.oo.o..', '..o.oo.oo.o..', '..o...o...o..', '...o.....o...', '...o.o.o.o...', '....ooooo....', '.............', 'x.x.x.x.x.x.x']


def paper(s, x, y, rows, lit, dark):
    """A sheet of papel picado."""
    for j, r in enumerate(rows):
        for i, ch in enumerate(r):
            if ch == '.' and j < len(rows) - 1 or ch == 'x': s.px(x + i, y + j, lit if i + j < 15 else dark)


def string(s, X, Y, k):
    if k == 1:                                                 # the awning
        for x in range(128):
            red = x // 16 % 2 == 0
            r = [TOMATO[0], TOMATO[1], TOMATO[2]] if red else [(206, 186, 168), (246, 232, 208), (255, 250, 236)]
            edge = 16 + int(5.4 * math.sqrt(max(0, 1 - ((x % 16 - 7.5) / 8) ** 2)))
            for y in range(edge): s.px(X + x, Y + y, GOLD[4] if y == 0 else GOLD[2] if y == 1 else r[2] if y < 6 else r[1] if y < edge - 2 else r[0])
        return
    for x in range(128):
        y = 2 + round(3 * math.sin(math.pi * (x % 64) / 64))
        s.px(X + x, Y + y, [None, None, WOOD[2], WHITE, cal.LEAF[1]][k])
        if k == 2 and x % 2: s.px(X + x, Y + y + 1, WOOD[1])
    for i in range(8):
        x = i * 16 + 2
        y = 3 + round(3 * math.sin(math.pi * ((x + 6) % 64) / 64))
        if k == 2:
            if i % 2:                                          # him, small
                for v in range(17):
                    for u in range(12):
                        d = ((u - 5.5) / 5.8) ** 2 + ((v - 8) / 8.4) ** 2 + .05 * math.sin(v * 1.3)
                        if d < 1: s.px(X + x + u, Y + y + v, SKIN[1] if d > .82 else band(SKIN[2:], 1 - (u + v) / 28, u, v))
                for u, v in ((3, 5), (8, 9), (4, 12)): s.px(X + x + u, Y + y + v, SKIN[1])
            else:                                              # a cone of fries
                for j, u in enumerate((1, 4, 7, 9)): rod_up(s, X + x + u - 1, Y + y + j % 2 * 2, Y + y + 9)
                for v in range(8, 20):
                    w = 6 - (v - 8) * .32
                    for u in range(12):
                        if abs(u - 5.5) < w: s.px(X + x + u, Y + y + v, WHITE if (u // 2) % 2 else RED[1])
        elif k == 3: paper(s, X + x, Y + y, [r.replace('.', '.') for r in bb.PUNCH[i % 3][:1] * 3 + bb.PUNCH[i % 3]], *[(GREEN[2], GREEN[1]), (WHITE, (214, 204, 192)), (RED[2], RED[1])][i % 3 if i < 6 else (0, 2)[i - 6]])
        else:
            paper(s, X + x, Y + y, SKULL[:1] * 2 + SKULL, *[((236, 46, 140), (166, 22, 108)), ((140, 66, 190), (88, 34, 136)), ((40, 176, 180), (24, 112, 140)), ((255, 160, 36), (204, 96, 24))][i % 4])
    if k == 4:
        for x in (0, 32, 64, 96, 127): bb.marigold(s, X + min(124, max(3, x)), Y + 3 + round(3 * math.sin(math.pi * (x % 64) / 64)), 7, x // 32)


LIFE = {1: (['................', '................', '....gg.rr.gg....', '...gGGrRRgGGg...', '..kLLLLLLLLLLk..', '.kLyyyyyyyyyyDk.', '.kLyybyyyyyyyDk.', 'kLyyyyyyyybyyyDk', 'kLyyyyybyyyyyyDk', 'kyyyyyyyyyyyyDDk', 'kDyybyyyyyybyDDk', '.kDDDDDDDDDDDDk.', '..kkkkkkkkkkkk..'],
                 {'g': LETTUCE[3], 'G': LETTUCE[2], 'r': TOMATO[2], 'R': TOMATO[1], 'k': SHELL[0], 'L': SHELL[5], 'y': SHELL[3], 'D': SHELL[2], 'b': SHELL[1]}),
        2: (['................', '....kkkkkk......', '..kkLLLLyykk....', '.kLLLyyyyyyyk...', '.kLyyybyyyyyyk..', 'kLyyyyyyyyyyyyk.', 'kLyyyyyyyyybyyk.', 'kyybyyyyyyyyyDDk', 'kyyyyyyyyyyyyDDk', '.kyyyyybyyyyDDk.', '.kDyyyyyyyyDDDk.', '..kDDyyyDDDDkk..', '...kkkkkkkkk....'],
                 {'k': SKIN[0], 'L': SKIN[4], 'y': SKIN[3], 'D': SKIN[2], 'b': SKIN[1]}),
        3: (['................', '................', '......kkkk......', '.....kLyyyk.....', '.....kyyyDk.....', '....kLyyyyDk....', '....kRGWRGWk....', '....kRGWRGWk....', 'kkk.kyyyyyDk.kkk', 'kLykkyyyyyDkkyDk', 'kLyyyyyyyyyyyyDk', '.kDRyGyWyRyGyDk.', '..kkDDDDDDDDkk..', '....kkkkkkkk....'],
                 {'k': GOLD[0], 'L': GOLD[5], 'y': GOLD[4], 'D': GOLD[2], 'R': RED[1], 'G': GREEN[1], 'W': WHITE}),
        4: (['................', '....kkkkkkkk....', '...kbbbppbbbk...', '..kbbbpyypbbbk..', '..kbbbbppbbbbk..', '.kboooobboooobk.', '.kbokkobbokkobk.', '.kbokkobbokkobk.', '.kboooobboooobk.', '.kbbbbbkkbbbbbk.', '..kdbjbbbbjbdk..', '...kdbbbbbbdk...', '...kbkbkbkbkk...', '....kbbbbbbk....', '.....kkkkkk.....'],
                 {'k': OBS[0], 'b': BONE[3], 'd': BONE[1], 'p': (236, 46, 140), 'y': MARI[3], 'o': MARI[2], 'j': SOUL[1]})}
NEEDLE = {1: (['ggwrr....', 'gwwwr....', 'ggwrr....', '...l.....'] + ['...lk....'] * 18 + ['...k.....'], {'g': GREEN[1], 'w': WHITE, 'r': RED[1], 'l': SHELL[5], 'k': SHELL[2]}),
          2: (['l.l.l.l..'] * 6 + ['lflflfd..', '.lffffd..', '..lfd....'] + ['...ld....'] * 10 + ['..lffd...'] * 4 + ['...ld....'], {'l': FOIL[4], 'f': FOIL[3], 'd': FOIL[1]}),
          3: (['...l.....', '..lyo....', '.lyyoo...', 'lyyyooo..', '...ro....'] + ['...yo....'] * 13 + ['g.wyo.r..', '.gwyor...', 'g.wyo.r..', '.gwyor...', 'g.w.o.r..'], {'l': GOLD[5], 'y': GOLD[4], 'o': GOLD[2], 'r': RED[1], 'g': GREEN[1], 'w': WHITE}),
          4: (['.bb.bd...', 'bbbbbdd..', '.bbbbd...', '..bbd....'] + ['..bbd....'] * 15 + ['.bbbbd...', 'bbbbbdd..', '.bb.bd...'], {'b': BONE[4], 'd': BONE[1]})}


def flower(s, X, Y, r):
    for y in range(16):
        for x in range(16):
            dx, dy = x + .5 - 8, y + .5 - 8
            d, a = math.hypot(dx, dy), math.atan2(dy, dx)
            e = 6.4 + 1.3 * math.cos(a * 6)
            if d < e: s.px(X + x, Y + y, (GOLD[1] if d > 2 else YOLK) if d < 2.8 else mix(r[0], (20, 8, 20), .4) if d > e - 1 else r[2] if dx + dy < -1 else r[1])


def build(k):
    s = bb.Sheet(256, 256)
    for st in range(5):
        [None, key1, key2, key3, key4][k](s, 24 * st, 0, 24, 24, st)
        [None, key1, key2, key3, key4][k](s, 72 * (st % 2), 24 + 24 * (st // 2), 72, 24, st)
    s.art(120, 0, *LIFE[k])
    s.art(136, 0, LIFE[k][0], {ch: mix(c, (38, 30, 36), .72) for ch, c in LIFE[k][1].items()})
    s.art(154, 0, *NEEDLE[k])
    [None, cleaver, masher, palo, femur][k](s, 144, 32)
    s.outline(144, 32, 48, 48, [None, (48, 26, 26), (48, 26, 26), (44, 14, 22), OBS[0]][k])
    [None, sauce, butter, tequila, clay][k](s, 192, 32)
    s.outline(192, 32, 48, 48, [None, (58, 10, 22), (48, 34, 40), (58, 24, 14), OBS[0]][k])
    ring_of(s, 144, 80, k)
    closing(s, 0, 128, k)
    for i, r in enumerate((GREEN, [(196, 186, 176), (240, 232, 218), (255, 255, 250)], RED, [GOLD[2], GOLD[3], GOLD[4]])): flower(s, 64 + 16 * i, 128, r)
    string(s, 0, 96, k)
    s.save(os.path.join(OUT, f'qte_{k}.png'))
    return s


if __name__ == '__main__':
    made = [build(k) for k in (1, 2, 3, 4)]
    if '--look' in sys.argv:
        im = Image.new('RGBA', (256 * 2 * 3, 200 * 2 * 3), (58, 50, 46, 255))
        for i, s in enumerate(made):
            a = Image.fromarray(s.a).crop((0, 0, 256, 200)).resize((768, 600), 0)
            im.paste(a, (i % 2 * 768, i // 2 * 600), a)
        im.save(sys.argv[sys.argv.index('--look') + 1])
