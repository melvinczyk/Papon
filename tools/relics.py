#!/usr/bin/env python3
"""What Papon, the Final Guardian fights with (2026-12-22: his hammer, bow, arrow, headdress and wings made again), painted texel by
texel for gen_muertos_papon: one texel a unit, cutting edges and plumes as cards with a drawn outline, every tone off a hue-shifted
ramp (codixel's P.hueRamp), each patch of it something you can name. Painters are (face, w, h) -> RGBA, or (RGBA, glow).

  EL MAZO     a femur, its grip bound in red leather, through a drum of greenstone carved with a stepped fret the souls burn in;
              gold hoops; a sugar skull of bone for each striking end; obsidian teeth down its flanks as on a macuahuitl; a stepped
              temple of gold on top with the souls' fire standing on it
  EL ARCO     a recurve of dark wood inlaid with jade, gold at every joint, obsidian teeth along its outer edge, plumes at its tips
  the arrow   light for a shaft, a knapped obsidian head bound on in gold, quetzal fletching
"""
import math

import numpy as np

import calavera as cal

BONE = cal.BONE
INK = cal.INK
GOLD = cal.GOLD
JADE = [(16, 52, 60), (24, 92, 84), (34, 140, 104), (70, 196, 132), (156, 238, 180)]
STONE = [(30, 40, 52), (44, 62, 68), (62, 88, 86), (88, 118, 106), (126, 154, 130)]          # greenstone, dark to light
OBSIDIAN = [(16, 12, 26), (34, 28, 54), (62, 50, 92), (110, 92, 150), (190, 178, 222)]
WOOD = [(44, 20, 28), (76, 34, 32), (112, 58, 40), (150, 92, 54)]
LEATHER = [(84, 14, 40), (132, 24, 42), (184, 42, 44), (222, 92, 66)]
SOUL = [(18, 110, 92), (28, 186, 116), (92, 246, 150), (190, 255, 200), (238, 255, 236)]
QUETZAL = [(14, 58, 62), (18, 102, 76), (30, 150, 84), (78, 204, 98), (170, 236, 130)]
CRIMSON = [(96, 16, 46), (156, 26, 46), (212, 50, 48), (246, 120, 78)]
SIDE = ('north', 'south', 'east', 'west')


def blank(w, h, c=None):
    a = np.zeros((h, w, 4), np.uint8)
    if c is not None:
        a[:] = (*c, 255)
    return a


def px(a, x, y, c, alpha=255):
    if 0 <= y < a.shape[0] and 0 <= x < a.shape[1]:
        a[y, x] = (*c, alpha)


def rows(art, colors, glow=None):
    """A picture drawn as rows of letters; {@code glow}: the letters that burn."""
    h, w = len(art), len(art[0])
    a, g = blank(w, h), blank(w, h)
    for y, r in enumerate(art):
        for x, k in enumerate(r):
            if k in colors:
                px(a, x, y, colors[k])
                if glow and k in glow:
                    px(g, x, y, colors[k])
    return (a, g) if glow else a


# ===================================================================== gold, bone, leather, stone

def gold(studs=None):
    """Beaten gold: light along its top edge, dark along its foot, a hammered dent every third texel; studs of jade on demand."""
    def paint(face, w, h):
        a = blank(w, h, GOLD[2])
        for y in range(h):
            for x in range(w):
                c = GOLD[4] if y == 0 and x < w - 1 else GOLD[1] if y == h - 1 and h > 1 else GOLD[3] if x == 0 else GOLD[2]
                if h > 2 and 0 < y < h - 1 and (x + 2 * y) % 5 == 2:
                    c = GOLD[1]
                px(a, x, y, c)
        if studs and face in SIDE and h >= 2:
            for x in range(1, w - 1, 3):
                px(a, x, h // 2, JADE[4])
                px(a, x + 1, h // 2, JADE[2])
        return a
    return paint


def femur(wrap=()):
    """A long bone: lit down its left, in shade down its right, a hairline crack; between the rows of {@code wrap} it is bound in red
    leather, the binding climbing round it from face to face."""
    def paint(face, w, h):
        a = blank(w, h, BONE[3])
        turn = {'north': 0, 'east': 1, 'south': 2, 'west': 3}.get(face, 0)
        for y in range(h):
            for x in range(w):
                c = BONE[4] if x == 0 else BONE[2] if x == w - 1 else BONE[3]
                if (y + turn * 5) % 11 == 6 and x == w - 1:
                    c = BONE[1]
                if wrap and wrap[0] <= y < wrap[1]:
                    k = (y + turn * w + x) % 4
                    c = LEATHER[(3, 2, 1, 0)[k]]
                    if y in (wrap[0], wrap[1] - 1):
                        c = GOLD[3] if x == 0 else GOLD[2]
                px(a, x, y, c)
        return a
    return paint


def knuckle(face, w, h):
    a = blank(w, h, BONE[3])
    for y in range(h):
        for x in range(w):
            px(a, x, y, BONE[4] if x + y == 0 or face == 'up' else BONE[1] if x + y == w + h - 2 else BONE[2] if y == h - 1 else BONE[3])
    return a


def greca(face, w, h):
    """The drum: greenstone, its edges chipped light, and on each flank the stepped fret of Mitla, the souls burning in the cut."""
    a, g = blank(w, h, STONE[2]), blank(w, h)
    for y in range(h):
        for x in range(w):
            c = STONE[3] if y == 0 or x == 0 else STONE[1] if y == h - 1 or x == w - 1 else STONE[2]
            if 0 < x < w - 1 and 0 < y < h - 1 and (x * 2 + y) % 7 == 0:
                c = STONE[1]
            px(a, x, y, c)
    fret = ['.........',
            '.sssssss.',
            '.s.....s.',
            '.s.sss.s.',
            '.s.s.s.s.',
            '.s.s...s.',
            '.s.sssss.',
            '.s.......',
            '.sssssss.']
    if face in ('east', 'west') and w >= 9:
        for y in range(min(h, 9)):
            for x in range(9):
                k = fret[y][x if face == 'east' else 8 - x]
                if k == 's':
                    c = SOUL[2] if (x + y) % 5 else SOUL[3]
                    px(a, x, y, c)
                    px(g, x, y, c)
                elif y and fret[y - 1][x if face == 'east' else 8 - x] == 's':
                    px(a, x, y, STONE[0])                        # the cut's shadow
    return a, g


HAMMER_SKULL = ['..aA.Aa..',
                '.aKKoKKa.',
                'aKKKwKKKa',
                'AKsKwKsKA',
                'aKKKwKKKa',
                '.aKwKwKa.',
                'c.wK.Kw.c',
                'wcwwwwwcw',
                '.KKKKKKK.',
                '..K.K.K..']


def striker(front):
    """A striking end: the sugar skull carved out of bone, the souls looking out of it; its flanks ringed like a drum's."""
    colors = {'K': INK, 'a': cal.MARIGOLD[1], 'A': cal.MARIGOLD[2], 'o': cal.ROSA[1], 'c': cal.TURQ[1], 's': SOUL[3], 'w': BONE[4]}

    def paint(face, w, h):
        a, g = blank(w, h, BONE[3]), blank(w, h)
        if face == front:
            for y in range(h):
                for x in range(w):
                    px(a, x, y, BONE[4] if y < 7 and 1 < x < w - 2 else BONE[2] if x in (0, w - 1) or y == h - 1 else BONE[3])
                    k = HAMMER_SKULL[y][x] if y < len(HAMMER_SKULL) and x < 9 else '.'
                    if k in colors:
                        px(a, x, y, colors[k])
                        if k == 's':
                            px(g, x, y, SOUL[4])
        else:
            for y in range(h):
                for x in range(w):
                    c = BONE[4] if y == 0 else BONE[1] if y == h - 1 else BONE[3]
                    if face in ('east', 'west') and w == 3 and x == 1:
                        c = cal.ROSA[1] if y % 3 == 1 else cal.MARIGOLD[1] if y % 3 == 0 else BONE[2]      # painted dots round it
                    px(a, x, y, c)
        return a, g
    return paint


def steps(face, w, h):
    """A tread of the temple: gold, a row of jade let into it."""
    a = gold()(face, w, h)
    if face == 'down':                                    # the hammer is head down in the model: its top is this face
        for y in range(h):
            for x in range(w):
                q = min(x, y, w - 1 - x, h - 1 - y)
                px(a, x, y, GOLD[4] if q == 0 and (x == 0 or y == 0) else GOLD[1] if q == 0 else JADE[3] if q == 1 and (x + y) % 2 else JADE[1] if q == 1 else GOLD[2])
    return a


# ===================================================================== obsidian, fire, feathers

def teeth(n, along, deep):
    """A row of n knapped blades as a card, {@code along} by {@code deep}, their points at the last row: each one its lit facet on the
    left, its dark one on the right, a hard white edge at the point."""
    a = blank(along, deep)
    step = along / n
    for i in range(n):
        c0 = step * (i + 0.5) - 0.5
        for y in range(deep):
            half = (step / 2) * (1 - y / deep) - 0.05
            for x in range(along):
                dx = x - c0
                if abs(dx) <= max(0.5, half):
                    px(a, x, y, OBSIDIAN[4] if y == deep - 1 else OBSIDIAN[3] if dx < -0.2 else OBSIDIAN[1] if dx > 0.2 else OBSIDIAN[2])
    return a


FLAME = ['..12333321..',
         '..12344321..',
         '.1233443321.',
         '.1234443321.',
         '.12.344.321.',
         '.1..343..21.',
         '.1..233..1..',
         '....23...1..',
         '..1.12......',
         '.....1......',
         '......1.....']


def flame(face, w, h):
    """The souls' fire on the temple, its foot at the first row (the head hangs down in the model)."""
    a, g = blank(w, h), blank(w, h)
    for y in range(min(h, len(FLAME))):
        for x in range(min(w, 12)):
            k = FLAME[y][x]
            if k != '.':
                c = SOUL[int(k)]
                px(a, x, y, c, (0, 150, 190, 225, 245)[int(k)])
                px(g, x, y, c, (0, 150, 190, 225, 245)[int(k)])
    return a, g


def plume(ramp, tip, h, w=5, eye=None, down=(BONE[4], BONE[2])):
    """A feather, its tip the first row: the quill down its middle, barbs slanting off it (a darker one every third, a nick in the
    vane here and there), pale down at its foot; a tip of another colour, and an eye in it if asked."""
    a = blank(w, h)
    mid = w // 2
    for y in range(h):
        end = h - 1 - y
        half = 0 if y == 0 else 1 if y < (2 if w < 6 else 3) else mid
        if end < 2:
            half = 0
        elif end < max(3, h // 6):
            half = min(half, 1)
        for x in range(w):
            dx = x - mid
            if abs(dx) > half or (abs(dx) == mid and half == mid and (y + (3 if dx > 0 else 0)) % 9 == 6):
                continue
            slant = (y - abs(dx)) % 3
            r = tip if y < h * 0.2 else ramp
            if end < max(3, h // 6):
                c = down[0] if dx <= 0 else down[1]
            elif dx == 0:
                c = r[-1] if y < h * 0.2 else GOLD[3] if y % 5 else GOLD[4]
            else:
                k = (2 if dx < 0 else 1) + (1 if slant == 0 and dx < 0 else 0) - (1 if slant == 2 else 0)
                c = r[max(0, min(len(r) - 1, k))]
            px(a, x, y, c)
    if eye and h > 14:
        y0 = int(h * 0.2) + 1
        for dy, row in enumerate(('.ggg.', 'gtttg', 'gtktg', 'gtttg', '.ggg.')):
            for dx, k in enumerate(row):
                if k != '.' and w == 5:
                    px(a, dx, y0 + dy, {'g': GOLD[3], 't': eye, 'k': INK}[k])
    return a


def card(a, g=None):
    """A painter for one picture on every face drawn (cards: one face, seen from both sides)."""
    return lambda face, w, h: (a, g) if g is not None else a


# ===================================================================== the bow

def stave(outer='down'):
    """Dark wood along the limb: its grain runs the long way, a line of jade let into the side, gold pins in it."""
    def paint(face, w, h):
        a = blank(w, h, WOOD[1])
        long_x = w >= h
        for y in range(h):
            for x in range(w):
                i, j, n = (x, y, h) if long_x else (y, x, w)
                c = WOOD[3] if j == 0 else WOOD[1] if j == n - 1 else WOOD[2]
                if n == 1:
                    c = WOOD[2] if i % 5 else WOOD[1]
                if face in ('east', 'west') and n >= 2 and j == n - 1:
                    c = JADE[3] if i % 4 in (0, 1) else JADE[1] if i % 4 == 2 else GOLD[3]
                px(a, x, y, c)
        return a
    return paint


def grip(face, w, h):
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            k = ((x if w >= h else y) + (y if w >= h else x)) % 4
            px(a, x, y, LEATHER[(3, 2, 1, 0)[k]])
    return a


def sun(face, w, h):
    """The little sun on the bow's brow: gold rays round a jade heart that burns."""
    a, g = gold()(face, w, h), blank(w, h)
    if w >= 3 and h >= 3:
        c, d = w // 2, h // 2
        for y in range(h):
            for x in range(w):
                q = abs(x - c) + abs(y - d)
                px(a, x, y, SOUL[3] if q == 0 else GOLD[4] if q == 1 else GOLD[2] if q % 2 == 0 else GOLD[1])
        px(g, c, d, SOUL[3])
    return a, g


def cord(face, w, h):
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            px(a, x, y, BONE[4] if (x + y) % 3 else BONE[2])
    return a


def shaft(face, w, h):
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            px(a, x, y, SOUL[4] if y % 6 == 0 else SOUL[3] if y % 6 < 3 else SOUL[2])
    return a, a.copy()


HEAD = ['..g3g..',
        '..g2g..',
        '.13321.',
        '1433210',
        '1432210',
        '1433210',
        '.13211.',
        '.14210.',
        '..321..',
        '..421..',
        '...3...',
        '...4...']


def arrowhead():
    """A knapped obsidian point (its tip the last row), bound on in gold: scallops of light down its left, one bright flake edge."""
    return rows(HEAD, {'g': GOLD[3], **{str(i): c for i, c in enumerate(OBSIDIAN)}})


def fletching():
    """Quetzal and crimson vanes slanting off the shaft, open at the middle where the shaft runs."""
    a = blank(5, 7)
    for y in range(7):
        for x in range(5):
            dx = abs(x - 2)
            if dx == 0 or y < dx - 1 or y > 4 + dx:
                continue
            r = CRIMSON if y in (2, 3) else QUETZAL
            px(a, x, y, r[3 if x < 2 and (y - dx) % 2 else 2 if x < 2 else 1])
    return a


# ===================================================================== the headdress and the wings

def band(face, w, h):
    """The penacho's band: gold, red cloth showing in a stepped line through it, a jade stud between the steps."""
    a = gold()(face, w, h)
    if face in SIDE and h >= 3:
        for x in range(w):
            k = x % 6
            px(a, x, 1, JADE[4] if k == 0 else JADE[2] if k == 1 else CRIMSON[2] if k in (3, 4) else GOLD[3])
    return a


SUN = ['..h.h..',
       '.hgggd.',
       'hgtjtgd',
       '.gjsjg.',
       'hgtjtgd',
       '.dgggd.',
       '..d.d..']


def disc(face, w, h):
    """The sun over his brow (and the spools at his ears): rays of beaten gold, turquoise and jade inside, the souls' light its heart."""
    if min(w, h) < 3:
        return gold()(face, w, h)
    a, g = gold()(face, w, h), blank(w, h)
    n = min(w, h)
    colors = {'h': GOLD[4], 'g': GOLD[3], 'd': GOLD[1], 't': cal.TURQ[1], 'j': JADE[3], 's': SOUL[4]}
    off = (7 - n) // 2
    for y in range(n):
        for x in range(n):
            k = SUN[y + off][x + off]
            if k in colors:
                px(a, x, y, colors[k])
            if k == 's':
                px(g, x, y, SOUL[4])
    return a, g


def wing(seg, nseg):
    """A plane of his wing: the arm bone along the top and one finger of bone down each plume's quill; the plumes the souls' light,
    see-through, shorter one by one toward the wing's tip with a gap at the ends, lit along the edge away from him (x = 0 is by his body), their ends the headdress's crimson."""
    def paint(face, w, h):
        a, g = blank(w, h), blank(w, h)
        n = 2
        wide = w / n
        for i in range(n):
            x0, x1 = int(round(i * wide)), int(round((i + 1) * wide))
            c = (x0 + x1 - 1) // 2
            length = h - 1 - i * (4 if seg == nseg - 1 else 2)      # longest by his body, each shorter toward the tip: the wing sweeps up and out
            for y in range(3, length + 1):
                end = length - y
                half = 0 if end == 0 else 1 if end < 3 else 9
                for x in range(x0, x1):
                    dx = x - c
                    if abs(dx) > half:
                        continue
                    t = (y - 3) / max(1, length - 3)
                    lead = x == x1 - 1 or half == 1 and dx == 1 or end == 0       # the light on the leading edge, away from him
                    slant = (y - abs(dx)) % 4 == 0
                    if t > 0.84:
                        col, al, lit = CRIMSON[3 if lead else 2 if not slant else 1], 225, 0
                    elif t > 0.78:
                        col, al, lit = GOLD[4 if lead else 3], 235, 0
                    else:
                        col = SOUL[3] if lead else SOUL[1] if slant else SOUL[2] if t < 0.45 else SOUL[1] if dx > 0 else SOUL[0]
                        al, lit = (225 if lead else 175), (200 if lead else 90)
                    if x == x0 and end > 2 and t > 0.3:      # the dark between two plumes
                        col, al, lit = SOUL[0], 150, 0
                    px(a, x, y, col, al)
                    if lit:
                        px(g, x, y, col, lit)
            for y in range(3, int(length * 0.62)):              # the finger bone down the quill
                px(a, c, y, BONE[4] if y % 6 else BONE[1])
                g[y, c] = 0
        for x in range(w):                                       # the arm bone, a knuckle at each joint
            for y, col in enumerate((BONE[4], BONE[3], BONE[1])):
                px(a, x, y, col)
                g[y, x] = 0
        for x in (0, 1, w - 2, w - 1):
            px(a, x, 3, BONE[2])
            g[3, x] = 0
        px(a, 0, 0, BONE[2]), px(a, w - 1, 0, BONE[2])
        return a, g
    return paint
