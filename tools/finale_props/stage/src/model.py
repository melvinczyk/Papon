"""The stage's things, second making (2026-12-22, the user: "remake all of them in better style"; venue/src has the first of them): the other two guitars,
the drum kit, the amp, the lamp, the truss, the banner, a tambourine, the two horns (gen_puppets.py takes those). A texel is a sixteenth of a block where
the scene draws them (SCALE); pictures with a thickness (pix.cut), eight-sided tubes, rods.
Origins as ever: a guitar's where the picking hand meets the strings, neck along +x; the kit's the floor under its kick, front +z; a stick's the hand's end.
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
from pix import FLAT, KEYS, Pix, box, cut, disc, grain, moved, part, rod, tube, turned  # noqa: E402

ZWARD = ((0, 0, 0), (90, 0, 0))        # a thing built standing (y up) laid along +z, its top the front


def octa(n, ramp, tone):
    """An eight-sided picture n across: what closes a tube of half width n / 2."""
    p = Pix(n, n)
    c = (n - 1) / 2
    for y in range(n):
        for x in range(n):
            if abs(x - c) + abs(y - c) <= n / 2 * 1.4142 + 0.3:
                p.put(x, y, ramp, tone)
    return p


def dist_in(p):
    """How deep each texel lies inside a picture's outline (1 at the rim)."""
    d, on, k = np.zeros(p.on.shape, int), p.on.copy(), 0
    while on.any():
        k += 1
        d[on] = k
        o = np.pad(on, 1)
        on = on & o[:-2, 1:-1] & o[2:, 1:-1] & o[1:-1, :-2] & o[1:-1, 2:]
    return d


def fretboard(n, ramp, tone, dots, step=3, dot=('cream', 4)):
    p, q = Pix(n, 2, ramp, tone), Pix(n, 2, 'maple', 2)
    p.add(0, 0, 1, n)
    for x in range(2, n - 1, step):
        p.put(x, 0, 'steel', 4).put(x, 1, 'steel', 3)
    for x in dots:
        p.put(x, 1, *dot)
    q.add(0, 0, 1, n)
    return p, q


# ------------------------------------------------------------------ blindhustler's

def flyingv():
    """The lead's: a black flying V, its outer edges lit violet, a spear of a head. Two wings, the gap between them open."""
    w, h, x0, y1 = 16, 18, -12, 9
    body, rim = Pix(w, h), Pix(w, h)
    for i in range(w):
        x = x0 + i + 0.5
        out = 2.3 + max(0, 2.5 - x) * 0.45                  # half its width there, and where the gap between the wings begins
        gap = max(0, -4.6 - x) * 0.66
        for j in range(h):
            y = abs(y1 - j - 0.5)
            if y < out and y >= gap - 0.01 and not (gap > 0 and y < 0.6 + gap * 0.5):
                body.put(i, j, 'black', 3)
    edge = body.copy()
    o = np.pad(body.on, 1)
    lit = body.on & (~o[:-2, 1:-1] | ~o[2:, 1:-1]) & (np.abs(y1 - np.arange(h)[:, None] - 0.5) > 2.2 + np.maximum(0, 2.5 - (x0 + np.arange(w)[None] + 0.5)) * 0.39)
    for j, i in zip(*np.nonzero(lit)):
        rim.put(i, j, 'neon', 2 + (i % 5 == 1) + (i % 7 == 3))
        edge.r[j, i] = -1
    body = edge.bevel(1, 1)
    for x, y in ((2, 3), (3, 4), (4, 4), (5, 5), (6, 5), (1, 3), (8, 7), (9, 7)):       # the stage in its lacquer
        body.add(x, y, 1)
    for x, y in ((3, 13), (4, 13), (5, 12), (1, 15)):
        body.add(x, y, 1)
    back = body.copy().flip()
    # its pickguard: a sliver of white down the lower wing, two knobs on it
    for x, y in ((9, 11), (8, 11), (8, 12), (7, 12), (6, 12), (6, 13), (5, 13)):
        body.put(x, y, 'cream', 3)
    out = cut(body, x0, y1, -1, 1, back=back)
    out += cut(rim, x0, y1, -1.25, 1.25, edge=(1, 0, 0, 0), glow=True)
    pick = {'o': ('steel', 3), 'k': ('steel', 5), 'c': ('steel', 2)}
    for x in (-3, 0):
        out += cut(Pix.art(['kk', 'oo', 'oo', 'cc'], pick), x, 2, 1, 1.5)
    out += cut(Pix.art(['b', 'a', 'a', 'b'], {'a': ('brass', 5), 'b': ('brass', 3)}), -5, 2, 1, 1.6)
    out += cut(Pix.art(['a.', '.a', 'a.'], {'a': ('brass', 4)}), -7, 1.5, 1, 1.4)
    for x, y in ((-7, -4), (-5, -3)):
        out.append(box((x, y, 1), (x + 1, y + 1, 1.8), {'all': Pix(1, 1, 'steel', 2), 'front': Pix(1, 1, 'steel', 5)}))
    neck, under = fretboard(14, 'rose', 1, (4, 7, 10))
    out += cut(neck, 3, 1, 0.5, 1.5, back=under)
    # the head: a spear, edged as the body is
    head = Pix.art(['.###...',
                    '#####..',
                    '#######',
                    '#######',
                    '#####..',
                    '.###...'], {'#': ('black', 3)}).bevel(1, 1)
    for x in (1, 3):
        head.put(x, 1, 'steel', 5).put(x, 4, 'steel', 4)
    tip = Pix.art(['...##..',
                   '.....#.',
                   '......#',
                   '......#',
                   '.....#.',
                   '...##..'], {'#': ('neon', 3)})
    for y in range(6):
        for x in range(7):
            if tip.on[y, x]:
                head.r[y, x] = -1
    out += cut(head, 17, 3, 0.2, 1.2) + cut(tip, 17, 3, 0, 1.4, glow=True)
    for x in (18, 20):
        for y in (3, -4):
            out.append(box((x, y, 0.2), (x + 1, y + 1, 1.2), {'all': Pix(1, 1, 'steel', 3), 'top': Pix(1, 1, 'steel', 5), 'front': Pix(1, 1, 'steel', 4)}))
    return out


# ------------------------------------------------------------------ Zero's

def bass():
    """The bass: long horns, tobacco sunburst, a tortoise guard, the split pickup, a long neck and four pegs like ears. Its strings on four saddles."""
    body = Pix.art(['..####........###',
                    '.########...####.',
                    '###############..',
                    '##############...',
                    '#############....',
                    '#############....',
                    '#############....',
                    '#############....',
                    '##############...',
                    '#########.####...',
                    '.#######...###...',
                    '..####...........'], {'#': ('burst', 3)})
    d = dist_in(body)
    for y, x in zip(*np.nonzero(body.on)):
        body.t[y, x] = (0, 1, 2, 4, 5, 5, 5)[min(6, d[y, x])]
    for x, y in ((3, 1), (4, 1), (2, 2), (14, 1), (15, 0)):
        body.t[y, x] += 2                                    # the light on its shoulder
    back = body.copy().flip()
    back.rect(4, 5, 2, 2, 'steel', 4).put(4, 5, 'steel', 6)
    guard = Pix.art(['.................',
                     '.................',
                     '...........##....',
                     '.........####....',
                     '........#####....',
                     '........#####....',
                     '........#####....',
                     '.......######....',
                     '......#####......',
                     '.....####........',
                     '.....##..........',
                     '.................'], {'#': ('rose', 2)}).bevel(2, 1)
    for x, y in ((10, 3), (11, 5), (8, 8), (6, 9), (12, 6)):
        guard.put(x, y, 'burst', 3)                          # the shell's blotches
    body.over(guard)
    out = cut(body, -10, 6, -1, 1, back=back)
    out += cut(Pix.art(['ab', 'ab', 'ab', 'ab'], {'a': ('steel', 5), 'b': ('steel', 3)}), -7, 2, 1, 1.6)      # the bridge: four saddles
    for y in (1, -1):
        out.append(box((-5, y - 0.25, 1), (-4, y + 0.25, 1.4), {'all': Pix(1, 1, 'steel', 5)}))
    pick = {'o': ('black', 2), 'k': ('black', 4)}
    out += cut(Pix.art(['kk', 'oo'], pick), -2, 2, 1, 1.6) + cut(Pix.art(['kk', 'oo'], pick), 0, 0, 1, 1.6)      # the split pickup
    for x, y in ((-4, -3), (-6, -4)):
        out.append(box((x, y, 1), (x + 1, y + 1, 1.8), {'all': Pix(1, 1, 'steel', 2), 'front': Pix(1, 1, 'steel', 5), 'top': Pix(1, 1, 'steel', 6)}))
    neck, under = fretboard(18, 'rose', 2, (5, 8, 11, 14), dot=('cream', 5))
    neck.put(17, 0, 'cream', 5).put(17, 1, 'cream', 4)
    out += cut(neck, 3, 1, 0.5, 1.5, back=under)
    head = Pix.art(['..####.',
                    '.#######'[:7],
                    '#######',
                    '#####..',
                    '.##....'], {'#': ('maple', 4)}).bevel(1, 1)
    head.put(3, 3, 'maple', 1).put(4, 3, 'maple', 1)
    out += cut(head, 21, 3, 0.2, 1.2)
    for x in (21, 23, 25, 27):                               # four big ears, along the top of it
        y = 3 if x > 21 else 2
        out.append(box((x, y, 0.2), (x + 1, y + 1, 1.2), {'all': Pix(1, 1, 'steel', 3), 'front': Pix(1, 1, 'steel', 4)}))
        out.append(box((x, y + 1, -0.3), (x + 1, y + 2, 1.7), {'all': Pix(1, 1, 'steel', 5), 'left': Pix(2, 1, 'steel', 4), 'right': Pix(2, 1, 'steel', 3), 'top': Pix(1, 2, 'steel', 6)}))
    for x, y in ((22, 1), (24, 2), (26, 2)):
        out.append(box((x, y - 1, 1.2), (x + 1, y, 1.7), {'all': Pix(1, 1, 'steel', 5)}))
    return out


# ------------------------------------------------------------------ Mex's kit

def shell(i, w, h, tone=2):
    """One side of a drum: red sparkle, a chrome lug down its middle, its hoops top and bottom."""
    t = tone + (1, 0, 0, -1, -1, -1, 0, 1)[i]
    p = Pix(w, h, 'red', t)
    for y in range(1, h - 1):
        for x in range(w):
            if (x * 5 + y * 3 + i * 7) % 11 == 0:
                p.add(x, y, 2)
            elif (x * 3 + y * 7 + i) % 13 == 0:
                p.add(x, y, 1)
    c = w // 2
    if h > 3 and i % 2 == 0:
        p.rect(c, 1, 1, h - 2, 'steel', 3).put(c, 1, 'steel', 6).put(c, h - 2, 'steel', 2)
    p.rect(0, 0, w, 1, 'steel', 5 + (0, 0, -1, -2, -2, -2, -1, 0)[i])
    p.rect(0, h - 1, w, 1, 'steel', 3 + (0, 0, -1, -1, -2, -1, -1, 0)[i])
    return p


def skin(n):
    """A drum's head: white, worn grey where the sticks land."""
    p = octa(n, 'cream', 4)
    c = (n - 1) / 2
    for y in range(n):
        for x in range(n):
            r = np.hypot(x - c, y - c)
            if p.on[y, x]:
                p.t[y, x] = 4 - (r < n * 0.27) * ((x * 3 + y * 5) % 4 != 0) - (r > n * 0.46)
    return p


def drum(w, y0, h, at, tr=()):
    """A tom or a snare: w texels to a side, its head at y0 + h."""
    a = w * 1.2071
    return tube(lambda i: shell(i, w, h), a, y0, at=at, tr=tr, cap=skin(int(round(2 * a))), floor=octa(int(round(2 * a)), 'cream', 1))


def stand(x, z, h, foot=3.6, low=5):
    """A stand of steel tube: three legs, a thicker tube, a thinner one out of its clutch."""
    pipe = lambda t: (lambda w, n: Pix(w, n, 'steel', t))  # noqa: E731
    out = [rod((x, 1.5, z), (x, h * 0.6, z), 1, pipe(3)), rod((x, h * 0.6, z), (x, h, z), 1, pipe(4))]
    out.append(box((x - 1, h * 0.6 - 1, z - 1), (x + 1, h * 0.6 + 0.5, z + 1), {'side': Pix.art(['oo', 'ox'], {'o': ('black', 3), 'x': ('steel', 5)}), 'ends': Pix(2, 2, 'black', 3)}))
    for k in range(3):
        a = np.radians(30 + 120 * k)
        out.append(rod((x, low, z), (x + foot * np.cos(a), 0.5, z + foot * np.sin(a)), 1, pipe(3)))
        out.append(box((x + foot * np.cos(a) - 0.7, 0, z + foot * np.sin(a) - 0.7), (x + foot * np.cos(a) + 0.7, 1, z + foot * np.sin(a) + 0.7), {'all': Pix(1, 1, 'black', 2)}))
    return out


FOUR = ['#..#', '#..#', '####', '...#', '...#']


def drums():
    """The kit, seen from the front (+z): the kick with their 4 on its head, two toms on it, a snare and a floor tom, the stands, his stool."""
    r = 7 * 1.2071
    side = lambda i: shell((i + 6) % 8, 7, 9)  # noqa: E731
    out = tube(side, r, -5, floor=octa(17, 'cream', 2))
    head = octa(17, 'cream', 4)
    for y in range(17):
        for x in range(17):
            if head.on[y, x]:
                q = np.hypot(x - 8, y - 8)
                head.t[y, x] = 4 + (q < 5 and x + y < 13) - (q > 7.4)
                if 6.2 < q < 7.3:
                    head.put(x, y, 'red', 2 + (x + y < 14))    # a ring round it
    for v, row in enumerate(FOUR):
        for u, c in enumerate(row):
            if c == '#':
                head.rect(4 + u * 2, 4 + v * 2, 2, 2, 'red', 3)
                head.put(4 + u * 2, 4 + v * 2, 'red', 4)
    hoop = lambda i: Pix.art(['ooooooo', 'xxxxxxx'], {'o': ('maple', 5 - (i in (1, 2, 3))), 'x': ('maple', 3 - (i in (1, 2, 3)))})  # noqa: E731
    out += tube(hoop, r + 0.55, 3.6, cap=head) + tube(hoop, r + 0.55, -5.4)
    # the claws that hold the hoop
    for k in range(8):
        a = np.radians(22.5 + 45 * k)
        x, z = (r + 1.1) * np.sin(a), (r + 1.1) * np.cos(a)
        out.append(box((x - 0.5, 1.5, z - 0.5), (x + 0.5, 6, z + 0.5), {'side': Pix.art(['o', 'w', 'x', 'x'], {'o': ('steel', 5), 'w': ('steel', 6), 'x': ('steel', 3)}), 'ends': Pix(1, 1, 'steel', 5)}))
    out = moved(turned(out, ZWARD), (0, 9.4, 0))
    for s in (-1, 1):                                        # its spurs
        out.append(rod((s * 7.4, 5, 3), (s * 10, 0.4, 5), 1, lambda w, n: Pix(w, n, 'steel', 4)))
    # the toms on their post, tipped back at him
    for x in (-4.6, 4.6):
        tr = [((x, 18.5, -1), (-9, 0, 0))]
        out += drum(3, 18.5, 5, (x, -1), tr=tr)
        out.append(rod((x * 0.2, 17, -1.5), (x * 0.55, 20.5, -1.5), 1, lambda w, n: Pix(w, n, 'steel', 4)))
    out.append(box((-1.5, 17, -2.5), (1.5, 18, 0.5), {'side': Pix(3, 1, 'steel', 3), 'ends': Pix(3, 3, 'steel', 4)}))
    # the snare in its basket, the floor tom on its three legs
    out += drum(4, 11, 3, (5, -9)) + stand(5, -9, 11, 3.6, 5)
    out += drum(4, 4, 9, (13, -11))
    for k in range(3):
        a = np.radians(90 + 120 * k)
        x, z = 13 + 5.3 * np.sin(a), -11 + 5.3 * np.cos(a)
        out.append(rod((x, 0, z), (x, 8, z), 1, lambda w, n: Pix(w, n, 'steel', 4)))
    for x, z, h in ((-11, -9, 17), (-11, 0, 27), (12, 0, 27)):
        out += stand(x, z, h, 4 if h > 20 else 3.4, 7)
    # the kick's pedal, and the hat's
    for x, z in ((0, -7), (-10.4, -11.5)):
        plate = Pix.art(['oxo', 'xox', 'oxo', 'xox', 'ooo'], {'o': ('steel', 4), 'x': ('steel', 2)})
        out.append(box((x - 1.5, 0.8, z - 5), (x + 1.5, 1.4, z), {'top': plate, 'all': Pix(3, 1, 'steel', 2), 'left': Pix(5, 1, 'steel', 2), 'right': Pix(5, 1, 'steel', 2)}, tr=[((x, 0, z - 5), (-12, 0, 0))]))
    # his stool: a round of black leather
    pad = lambda i: Pix.art(['ooo', 'xxx'], {'o': ('black', 4 - (i in (3, 4, 5))), 'x': ('black', 2)})  # noqa: E731
    top = octa(7, 'black', 4)
    for x, y in ((2, 2), (3, 2), (2, 3)):
        top.add(x, y, 1)
    top.put(3, 3, 'black', 2)
    out += tube(pad, 3.62, 8.6, at=(0, -17), cap=top, floor=octa(7, 'black', 1)) + stand(0, -17, 8.6, 3.4, 5)
    return out


def plate(n, tone=4):
    """A cymbal's picture: spun brass, its grooves, the light in two fans across it, dirt at its middle."""
    p = disc(n, 'brass', tone)
    c = (n - 1) / 2
    for y in range(n):
        for x in range(n):
            if p.on[y, x]:
                r, a = np.hypot(x - c, y - c), np.degrees(np.arctan2(y - c, x - c)) % 180
                p.t[y, x] = tone - 1 + (int(r) % 2) * 0.6 + (2 if 28 < a < 62 else 1 if 15 < a < 75 else 0) - (1 if 118 < a < 160 else 0)
    return p


def cymbal(n=11, wing=True):
    p = plate(n)
    out = cut(p, -n / 2, n / 2, -0.25, 0.25, tr=[FLAT()], edge=(0, -1, 0, -1))
    bell = disc(3 if n < 10 else 4, 'brass', 5)
    bell.add(0, 0, -1)
    k = bell.w
    out += cut(bell, -k / 2, k / 2, 0.25, 1, tr=[FLAT()], edge=(-1, -2, -1, -2))
    out.append(box((-0.5, 1, -0.5), (0.5, 2, 0.5), {'side': Pix(1, 1, 'black', 3), 'top': Pix(1, 1, 'steel', 5)}))
    if wing:
        out.append(box((-1, 1.6, -0.3), (1, 2.4, 0.3), {'all': Pix(2, 1, 'steel', 5), 'left': Pix(1, 1, 'steel', 4), 'right': Pix(1, 1, 'steel', 3)}))
    return out


def hihat():
    """Two plates face to face on their rod, a breath between them."""
    top = moved(cymbal(8, False), (0, 0.3, 0))
    low = cut(plate(8, 3), -4, 4, -0.25, 0.25, tr=[FLAT()], edge=(0, -1, 0, -1))
    return top + moved(low, (0, -0.8, 0)) + [box((-0.5, -2, -0.5), (0.5, 4, 0.5), {'side': Pix(1, 6, 'steel', 5), 'top': Pix(1, 1, 'steel', 6)})]


def stick():
    """Hickory: his grip taped dark, the wood paler to the tip, the bead."""
    p = Pix.art(['w', 'o', 'n', 'o', 'o', 'n', 'o', 'n', 'k', 'x', 'k'], {'w': ('maple', 5), 'o': ('maple', 4), 'n': ('maple', 3), 'k': ('tape', 1), 'x': ('tape', 2)})
    q = p.copy()
    q.t -= 1
    return [box((-0.5, -1.5, -0.5), (0.5, 9.5, 0.5), {'side': p, 'left': q, 'back': q, 'top': Pix(1, 1, 'maple', 5), 'bottom': Pix(1, 1, 'tape', 0)}, tr=[ZWARD])]


# ------------------------------------------------------------------ the amp, the lamp, the truss

def amp():
    """A stack: two cabinets, the cones showing through the cloth, white piping, steel corners, and the head on them with its row of knobs and its red eye."""
    out = []
    for n, y in enumerate((0, 15)):
        f = Pix(18, 15, 'black', 2)
        f.add(0, 0, 1, 18).add(0, 14, -1, 18)
        f.rect(1, 1, 16, 13, 'cream', 1).rect(2, 2, 14, 11, 'black', 5)
        for v in range(2, 13):
            for u in range(2, 16):
                f.t[v, u] -= (u + v) % 2
        cone = Pix.art(['.###.', '#ooo#', '#oko#', '#ooo#', '.###.'], {'#': ('black', 1), 'o': ('black', 2), 'k': ('steel', 2)})
        for x in (3, 10):
            for v in (2, 8):
                f.over(cone, x, v)
        f.rect(2, 2, 14, 1, 'black', 1)                      # the frame's shadow on the cloth
        for x in (0, 17):
            for v in (0, 14):
                f.put(x, v, 'steel', 5 if v == 0 else 3)
        s = Pix(8, 15, 'black', 2)
        s.add(0, 0, 1, 8).add(0, 0, 1, 1, 15)
        s.rect(2, 6, 4, 2, 'black', 0).rect(2, 5, 4, 1, 'black', 4)
        for x in (0, 7):
            s.put(x, 0, 'steel', 4).put(x, 14, 'steel', 3)
        for x, v in ((5, 11), (6, 11), (1, 3), (6, 2)):
            s.add(x, v, 1)                                   # scuffs of a life in vans
        b = Pix(18, 15, 'black', 1)
        b.rect(3, 5, 12, 6, 'black', 0)
        b.rect(8, 7, 2, 2, 'steel', 3)
        top = Pix(18, 8, 'black', 3)
        top.bevel(1, 1)
        out.append(box((-9, y, -4), (9, y + 15, 4), {'front': f, 'back': b, 'left': s, 'right': s, 'ends': top}))
    h = Pix(18, 5, 'black', 3)
    h.add(0, 0, 1, 18)
    h.rect(1, 1, 16, 1, 'cream', 1)
    h.rect(2, 2, 14, 2, 'brass', 3).add(2, 2, 1, 14)
    for x in range(3, 13, 2):
        h.put(x, 2, 'black', 3).put(x, 3, 'black', 1)
    for x in (0, 17):
        h.put(x, 0, 'steel', 5).put(x, 4, 'steel', 3)
    sd = Pix(7, 5, 'black', 2)
    sd.add(0, 0, 1, 7)
    tp = Pix(18, 7, 'black', 3)
    tp.bevel(1, 1)
    tp.rect(5, 3, 8, 1, 'black', 0)
    out.append(box((-9, 30, -3.5), (9, 35, 3.5), {'front': h, 'back': Pix(18, 5, 'black', 1), 'left': sd, 'right': sd, 'ends': tp}))
    out.append(box((-4, 35, -0.5), (4, 36, 0.5), {'side': Pix(8, 1, 'black', 4), 'left': Pix(1, 1, 'steel', 4), 'right': Pix(1, 1, 'steel', 3), 'top': Pix(8, 1, 'black', 5)}))
    out.append(box((6, 31, 3.5), (7, 32, 4), {'all': Pix(1, 1, 'punch', 3)}, glow=True))
    return out


def lamp():
    """A stage lamp hung from its yoke (the origin), pointing along +z: a can with its cooling ribs, two barn doors, its glass alight."""
    def can(i):
        p = Pix(3, 10, 'black', 3 + (1 if i in (3, 4, 5) else 0))
        for y in (1, 3, 5):
            p.add(0, 9 - y, -2, 3)                           # ribs behind the lens
        p.add(0, 0, 1, 3)
        return p
    out = tube(can, 3.62, -5, floor=octa(7, 'black', 1))
    rim = lambda i: Pix(4, 1, 'steel', 3)  # noqa: E731
    out += tube(rim, 4.83, 4, floor=octa(10, 'black', 1))
    glass = octa(8, 'fire', 4)
    for y in range(8):
        for x in range(8):
            q = np.hypot(x - 3.5, y - 3.5)
            glass.t[y, x] = 4 if q < 2.6 else 3
    out.append(part((-4, 5.05, -4), (4, 5.05, 4), {'top': glass.img(0, True)}))
    ring = octa(10, 'steel', 3)
    out.append(part((-5, 5, -5), (5, 5, 5), {'top': ring.img()}))
    out = moved(turned(out, ZWARD), (0, -3.6, 0))
    door = Pix.art(['.#####.', '#######', '#######'], {'#': ('black', 3)}).bevel(1, 1)
    out += cut(door, -3.5, 3, 0, 0.6, tr=[((0, 0, 0), (62, 0, 0)), ]) and moved(cut(door, -3.5, 3, -0.6, 0, tr=[((0, 0, 0), (58, 0, 0))]), (0, 1.2, 5))
    out += moved(turned(cut(door, -3.5, 3, -0.6, 0, tr=[((0, 0, 0), (58, 0, 0))]), ((0, 0, 0), (0, 0, 180))), (0, -8.4, 5))
    bar = Pix.art(['#', '#', '#', '#', 'o', '#'], {'#': ('steel', 3), 'o': ('steel', 6)})
    for x in (-5, 4):
        out.append(box((x, -5, -0.5), (x + 1, 1, 0.5), {'side': bar, 'left': bar, 'right': bar, 'ends': Pix(1, 1, 'steel', 4)}))
    out.append(box((-5, 0.4, -0.5), (5, 1.4, 0.5), {'side': Pix(10, 1, 'steel', 3), 'left': Pix(1, 1, 'steel', 3), 'right': Pix(1, 1, 'steel', 2), 'ends': Pix(10, 1, 'steel', 4)}))
    out.append(box((-1, 1.4, -1), (1, 3, 1), {'side': Pix(2, 2, 'black', 4), 'ends': Pix(2, 2, 'black', 3)}))      # the clamp
    return out


def truss():
    """A length of lighting truss, 64 px along x, hung by its middle: four tubes, the lattice between them, a plate at each end."""
    def tubing(w, n, t=4):
        p = Pix(w, n, 'steel', t)
        for y in range(0, n, 8):
            p.put(0, y, 'steel', t + 1).put(0, min(n - 1, y + 1), 'steel', t - 2)      # where the lattice is welded on
        return p
    out = []
    for y in (-3.4, 3.4):
        for z in (-3, 3):
            out.append(rod((-32, y, z), (32, y, z), 1, lambda w, n: tubing(w, n, 4 if y > 0 else 3), hint=(0, 1, 0)))
    thin = lambda w, n: Pix(w, n, 'steel', 3)  # noqa: E731
    for i in range(8):
        x = -32 + 8 * i
        up = i % 2 * 2 - 1
        for z in (-3, 3):
            out.append(rod((x + 0.5, -3 * up, z), (x + 7.5, 3 * up, z), 1, thin, d=0.6))
        out.append(rod((x + 0.5, 3.4, 2.6 * up), (x + 7.5, 3.4, -2.6 * up), 1, thin, d=0.6, hint=(0, 1, 0)))
    end = Pix.art(['########', '#o....o#', '#......#', '#......#', '#......#', '#......#', '#o....o#', '########'], {'#': ('steel', 3), 'o': ('steel', 5)}).bevel(1, 1)
    for x in (-32, 31.4):
        out += turned(cut(end, -4, 4, -0.3, 0.3), ((0, 0, 0), (0, 90, 0)), ) and moved(turned(cut(end, -4, 4, -0.3, 0.3), ((0, 0, 0), (0, 90, 0))), (x + 0.3, 0, 0))
    return out


# ------------------------------------------------------------------ the banner

GLYPH = {'L': ['##...', '##...', '##...', '##...', '##...', '##...', '#####'], 'A': ['.###.', '##.##', '##.##', '##.##', '#####', '##.##', '##.##'],
         'S': ['.####', '##...', '##...', '.###.', '...##', '...##', '####.'], 'T': ['#####', '#####', '.##..', '.##..', '.##..', '.##..', '.##..'],
         'C': ['.####', '##...', '##...', '##...', '##...', '##...', '.####']}


def banner():
    """LAST CALL, on the curtain behind the drums, 12 x 4 blocks: painted cloth, gold letters as tall as a man with their thickness painted under them, a
    tankard either side, a fringe."""
    w, h = 192, 64
    p = Pix(w, h, 'plum', 1)
    # the cloth hangs in folds: broad ones, a tone each way
    for x in range(w):
        f = np.sin(x * 0.115) + 0.5 * np.sin(x * 0.31 + 1)
        p.t[:, x] = 1 + (f > 0.75) - (f < -0.95)
    for a, (r, t) in ((2, ('brass', 3)), (3, ('brass', 4)), (5, ('brass', 2))):
        for x in range(a, w - a):
            for y in (a, h - 9 - a):
                p.put(x, y, r, t if y < 30 else t - 1)
        for y in range(a, h - 8 - a):
            for x in (a, w - 1 - a):
                p.put(x, y, r, t if x < 90 else t - 1)
    # the letters: 4 px to a stroke's texel across, a drop of shadow under them
    text, k = 'LAST CALL', 4
    pitch = [0, 19, 40, 60, None, 90, 110, 131, 150]
    big = Pix(w, h)
    for c, dx in zip(text, pitch):
        if dx is None:
            continue
        for v, row in enumerate(GLYPH[c]):
            for u, ch in enumerate(row):
                if ch == '#':
                    big.rect(12 + dx + int(u * 3.6), 13 + v * k, 4, k, 'brass', 4)
    shadow = big.copy()
    shadow.r[shadow.on], shadow.t[shadow.on] = KEYS.index('brass'), 1
    dark = big.copy()
    dark.r[dark.on], dark.t[dark.on] = KEYS.index('plum'), 0
    for i in (4, 3):
        p.over(dark, i, i)
    p.over(shadow, 1, 1).over(shadow, 2, 2)
    big.bevel(2, 1)
    for y in range(h):
        for x in range(w):
            if big.on[y, x]:
                big.t[y, x] += 0 + (0.6 if y < 22 else -0.8 if y > 34 else 0) + (1 if (x + y) % 57 in (0, 1, 2, 3) else 0)
    p.over(big)
    # little lamps of paint between the words' ends and the edge: a star each
    star = Pix.art(['...#...', '...#...', '..###..', '#######', '..###..', '...#...', '...#...'], {'#': ('brass', 5)})
    p.over(star, 88 - 3 + 6, 23).over(star, 174, 23)
    # the hem: a gold fringe, threads hanging unevenly
    p.rect(0, h - 9, w, 2, 'brass', 3).add(0, h - 9, 1, w)
    for x in range(w):
        n = 5 + (x * 7 % 5 == 0) - (x * 3 % 7 == 0)
        for y in range(h - 7, h):
            if y < h - 7 + n and x % 4 != 3:
                p.put(x, y, 'brass', 4 - (x % 4) - (y > h - 4))
            else:
                p.r[y, x] = -1
    # and rings along its top
    for x in range(8, w, 16):
        p.rect(x, 0, 3, 3, 'steel', 4).put(x + 1, 1, 'plum', 0)
    back = p.copy().flip()
    m = back.on
    back.r[m], back.t[m] = KEYS.index('plum'), 1
    return [part((-w / 2, 0, 0.5), (w / 2, h, 0.5), {'front': p.img()}), part((-w / 2, 0, 0.4), (w / 2, h, 0.4), {'back': back.img()})]


# ------------------------------------------------------------------ a tambourine

def tambourine():
    """Eleven px across, held by its rim (the origin, its foot), its skin toward +z: a maple hoop with a painted 4, five pairs of brass jingles in it."""
    hoop = disc(11, 'maple', 4)
    inner = disc(9, 'cream', 4)
    for y in range(9):
        for x in range(9):
            if inner.on[y, x]:
                hoop.r[y + 1, x + 1] = -1
                q = np.hypot(x - 4, y - 4)
                inner.t[y, x] = 4 - (q > 3.4) + (x + y < 5)
    for x, y in ((3, 2), (3, 3), (3, 4), (4, 4), (5, 4), (5, 2), (5, 3), (5, 5), (5, 6)):
        inner.put(x, y, 'tape', 2)
    out = cut(hoop.bevel(1, 1), -5.5, 11, -1.5, 1.5) + cut(inner, -4.5, 10, 0.5, 1)
    for k in range(6):
        a = np.radians(60 * k + 30)
        x, y = 5.2 * np.cos(a), 5.5 + 5.2 * np.sin(a)
        if y < 1:
            continue
        j = disc(3, 'brass', 5)
        j.put(1, 1, 'brass', 2)
        for z in (-0.7, 0.2):
            out += moved(turned(cut(j, -1.5, 1.5, 0, 0.5, tr=[FLAT()]), ((0, 0, 0), (0, 0, 60 * k - 60))), (x, y, z + 0.2))
    return out


# ------------------------------------------------------------------ the horns (gen_puppets.py horns): the mouthpiece at the origin, out in front of him -z, up +y

def side(rows, key, z0, y1, t, x=0.0):
    """A picture of it from his right (its left column the farthest in front of him), t thick across him."""
    p = Pix.art(rows, key).bevel(1, 1)
    c = cut(p, -p.w, y1, -t / 2, t / 2)                      # drawn in x, y; turned so its x runs along -z ... 0
    return moved(turned(c, ((0, 0, 0), (0, -90, 0))), (x, 0, z0 + p.w))


def bell(rings, dark=1):
    """An eight-sided flare standing on y 0: (texels a side, height) from its throat up; hollow at the top."""
    out, y = [], 0.0
    for k, (w, h) in enumerate(rings):
        last = k == len(rings) - 1
        def face(i, w=w, h=h, last=last):
            t = 4 + (1, 0, 0, -1, -2, -1, 0, 1)[i]
            p = Pix(w, h, 'brass', t)
            p.add(0, 0, 1, w)
            if last:
                p.rect(0, 0, w, 1, 'brass', min(6, t + 2))
            return p
        n = int(round(2 * w * 1.2071))
        cap = octa(n, 'brass', 5)
        if last:
            c = (n - 1) / 2
            for v in range(n):
                for u in range(n):
                    q = np.hypot(u - c, v - c)
                    if cap.on[v, u] and q < n / 2 - 0.9:
                        cap.t[v, u] = 3 if q > n / 2 - 2 else dark if q > 1.1 else 0
        out += tube(face, w * 1.2071, y, cap=cap, floor=octa(n, 'brass', 2))
        y += h
    return out


def horn_sax():
    """A tenor: black mouthpiece, the neck's bend, the body with its keys down his front, the bow, the bell up and out to a wide flare."""
    m = {'#': ('brass', 4), 'o': ('brass', 3), 's': ('steel', 5), 'k': ('black', 3), 'c': ('straw', 2)}
    # from the side: in front of him to the left
    out = side(['..####cckk',
                '.####...kk',
                '.##.......'], m, -8, 0.6, 1.4)
    body = ['sss', '###', '###', '###', '###', 'sss', '###', '###', '###', '###', '###', '###', '###']
    out += side(body, m, -8, -1.4, 2.4)
    out += side(['##......',
                 '###..###',
                 '########',
                 '.######.',
                 '..####..'], m, -12.6, -12.4, 2.8)
    # the bell: up out of the bow, leaning away from him
    out += moved(turned(bell(((1, 2), (2, 2), (3, 2), (4, 1))), ((0, 0, 0), (-9, 0, 0))), (0, -12.4, -11.6))
    # its keys: pearls down the front of it, cups and their rod down the sides
    for i, y in enumerate((-4.4, -6.2, -8.0, -10.6)):
        out.append(box((-0.5, y, -8.7), (0.5, y + 1, -8), {'all': Pix(1, 1, 'cream', 4), 'top': Pix(1, 1, 'cream', 5)}))
        cup = disc(2, 'brass', 5)
        cup.put(1, 1, 'brass', 2)
        for s in (1, -1):
            out += moved(turned(cut(cup, -1, 1, 0, 0.7), ((0, 0, 0), (0, 90 * s, 0))), (1.2 * s, y + 0.4 - (0.9 if s < 0 else 0), -6.8))
    for s in (1, -1):
        out.append(rod((1.6 * s, -13.6, -5.7), (1.6 * s, -3.2, -5.7), 1, lambda w, n: Pix(w, n, 'steel', 4), d=0.6))
    out.append(box((0.9, -14, -11.4), (1.9, -12, -9.4), {'all': Pix(2, 2, 'brass', 3), 'front': Pix(1, 2, 'brass', 4), 'back': Pix(1, 2, 'brass', 3)}))      # the bell keys' guard
    return out


def pipe(p0, p1, ramp='brass', t=4, w=1):
    def tex(a, n):
        q = Pix(a, n, ramp, t)
        q.t[:, 0] += 1 if a > 1 else 0
        for y in range(3, n, 7):
            q.add(0, y, 1)
        return q
    return rod(p0, p1, w, tex, hint=(0, 1, 0) if abs(p1[1] - p0[1]) < 1e-6 else (0, 0, 1))


def horn_trombone():
    """The mouthpiece, the inner slide's two tubes one over the other, across to his left and the bell's tube forward to a wide flare."""
    cup = Pix.art(['o', 's', 's'], {'o': ('steel', 6), 's': ('steel', 4)})
    out = [box((-1, -1, -1), (1, 1, 0), {'side': Pix(2, 2, 'steel', 5), 'ends': Pix(2, 1, 'steel', 6), 'left': Pix(1, 2, 'steel', 4), 'right': Pix(1, 2, 'steel', 4)})]
    out += [pipe((0, 0, -1), (0, 0, -13), 'steel', 5), pipe((0, -3, -3), (0, -3, -13), 'steel', 4)]
    out.append(box((-0.5, -3, -4), (0.5, 0, -3), {'all': Pix(1, 3, 'brass', 3), 'ends': Pix(1, 1, 'brass', 3)}))              # what his left hand holds
    out += [pipe((0, -3, -3), (4.5, -3, -3)), pipe((4.5, -3.5, -3), (4.5, 3.5, -3)), pipe((4.5, 3, -3), (4.5, 3, -9))]
    for z in (-3, ):
        out.append(box((3.9, -3.6, z - 0.6), (5.1, -2.4, z + 0.6), {'all': Pix(1, 1, 'steel', 4)}))
        out.append(box((3.9, 2.4, z - 0.6), (5.1, 3.6, z + 0.6), {'all': Pix(1, 1, 'steel', 5)}))
    out.append(box((0.5, 0.0, -5), (4, 0.6, -4.4), {'side': Pix(4, 1, 'brass', 3), 'ends': Pix(4, 1, 'brass', 4)}, tr=[((0.5, 0, -4.7), (0, 0, 38))]))  # the stay between the two
    # a texel of dirt under each collar, the flare
    out += moved(turned(bell(((1, 2), (2, 2), (3, 2), (4, 1))), ((0, 0, 0), (-90, 0, 0))), (4.5, 3, -9))
    assert cup.on.all()
    return out


def horn_slide():
    """The outer slide, which runs: two brass tubes, the crook, its bumper, the brace his right hand moves."""
    out = [pipe((0, 0, -6), (0, 0, -16), 'brass', 4, 1), pipe((0, -3, -6), (0, -3, -16), 'brass', 3, 1)]
    for p in out:
        for a in range(3):
            c = p['from'][a] + (p['to'][a] - p['from'][a]) / 2
            if a != 1:
                p['from'], p['to'] = tuple(c - 0.6 if k == a else v for k, v in enumerate(p['from'])), tuple(c + 0.6 if k == a else v for k, v in enumerate(p['to']))
    crook = Pix.art(['##.', '.##', '..#', '.##', '##.'], {'#': ('brass', 4)}).bevel(1, 1)
    out += moved(turned(cut(crook, 0, 5, -0.6, 0.6), ((0, 0, 0), (0, 90, 0))), (0, -4, -15.4))
    out.append(box((-0.7, -2.2, -18.6), (0.7, -0.8, -18), {'all': Pix(1, 1, 'black', 3)}))
    out.append(box((-0.5, -3, -7), (0.5, 0, -6), {'all': Pix(1, 3, 'steel', 5), 'ends': Pix(1, 1, 'steel', 4)}))
    return out


PROPS = {'flyingv': flyingv, 'bass': bass, 'drums': drums, 'cymbal': cymbal, 'hihat': hihat, 'stick': stick, 'amp': amp, 'lamp': lamp, 'truss': truss, 'banner': banner, 'tambourine': tambourine}
SCALE = {'lamp': 1 / 1.3}


def build_parts():
    out = []
    for i, fn in enumerate((flyingv, bass, drums, amp, lamp, tambourine)):
        out += moved(fn(), ((i - 3) * 44, 0, 0))
    return out
