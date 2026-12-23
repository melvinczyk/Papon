"""The venue's things, second making (2026-12-22, the user: "The props are all garbage ... remake all of them in better style"): pixel art with
a thickness, sixteen texels to the block, shaded and worn. Helpers in tools/finale_props/pix.py. Each stands on y 0 with its front toward +z; the guitars'
origin is where the picking hand meets the strings, the neck along +x (the player's left).
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
from pix import FLAT, KEYS, Pix, box, cut, disc, part, rod, tube  # noqa: E402


# ------------------------------------------------------------------ the Stratocaster

def strat():
    """melvin's: candy red, a cream guard, three black pickups, two knobs, a maple neck with the big curl of a head. 1 px of it is 1 px of him."""
    body = Pix.art(['...#####........',
                    '.########....##.',
                    '##########.#####',
                    '##############..',
                    '############....',
                    '#############...',
                    '#############...',
                    '############....',
                    '#############...',
                    '########.#####..',
                    '.########..##...',
                    '...#####........'], {'#': ('red', 3)}).bevel(1, 1)
    # the light runs down it from the shoulder: a gleam over the tail, a glint on each horn
    for x, y in ((4, 1), (5, 1), (3, 2), (4, 2), (2, 3), (3, 3), (2, 4), (12, 2), (13, 2), (1, 5)):
        body.add(x, y, 1)
    for x, y in ((4, 1), (3, 2), (2, 3), (13, 1)):
        body.add(x, y, 1)
    for x, y in ((2, 9), (2, 8), (1, 8), (1, 7), (13, 9), (12, 10)):
        body.add(x, y, -1)
    back = body.copy().flip()
    # his sleeve has worn it to the wood at the shoulder, a chip off the lower edge
    body.put(5, 0, 'maple', 3).put(6, 0, 'maple', 4).put(6, 1, 'maple', 2).put(4, 11, 'maple', 1)
    guard = Pix.art(['................',
                     '................',
                     '............##..',
                     '........#####...',
                     '.......#####....',
                     '......#######...',
                     '......#######...',
                     '.....#######....',
                     '....########....',
                     '...#####..##....',
                     '...####.........',
                     '................'], {'#': ('cream', 4)}).bevel(1, 1)
    body.over(guard)
    # what the strings throw on it, the jack's plate, the strap's button
    for x in range(7, 12):
        body.add(x, 7, -1)
    body.put(1, 9, 'steel', 5).put(2, 10, 'steel', 3)
    out = cut(body, -10, 6, -1, 1, back=strat_back(back))
    # the bridge and its saddles, three pickups (the one at the bridge aslant), its knobs
    bridge = Pix.art(['ab', 'ac', 'ab', 'ac'], {'a': ('steel', 5), 'b': ('steel', 3), 'c': ('steel', 1)})
    out += cut(bridge, -6.5, 2, 1, 1.5)
    pick = {'o': ('black', 3), 'k': ('black', 4), 'c': ('black', 1)}
    out += cut(Pix.art(['.k', '.o', 'o.', 'c.'], pick), -3.5, 2, 1, 1.5)
    for x in (-0.5, 2):
        out += cut(Pix.art(['k', 'o', 'o', 'c'], pick), x, 2, 1, 1.5)
    for x, y in ((-2, -3), (-5, -3)):
        k = 'black'
        out.append(box((x, y - 1, 1), (x + 1, y, 1.6), {'all': Pix(1, 1, k, 1), 'top': Pix(1, 1, k, 4), 'front': Pix(1, 1, k, 3)}))
    # the neck: a fret every third px a tone down, the dots, the strings' shine along its upper edge
    n = 13
    neck, under = Pix(n, 2, 'maple', 5), Pix(n, 2, 'maple', 2)
    neck.add(0, 1, -1, n)
    for x in range(1, 12, 2):
        neck.add(x, 0, -1)
    for x in (3, 6, 9):
        neck.put(x, 1, 'rose', 2)
    neck.put(12, 0, 'cream', 5).put(12, 1, 'cream', 4)      # the nut
    under.add(0, 0, 1, n)
    out += cut(neck, 3, 1, 0.5, 1.5, back=under)
    wood = {'#': ('maple', 4)}
    head = Pix.art(['...###.',
                    '.######',
                    '#######',
                    '######.',
                    '.###...'], wood).bevel(1, 1)
    for x, y in ((3, 2), (4, 1), (5, 1)):
        head.put(x, y, 'maple', 1)                           # the maker's name
    for x in (1, 3):
        head.put(x, 3 if x > 1 else 2, 'steel', 4)
    turned = head.copy().flip()
    turned.r[1:4, 1:6], turned.t[1:4, 1:6] = KEYS.index('maple'), 3
    for x in (1, 3, 5):
        turned.put(x, 2, 'steel', 4)
    out += cut(head, 16, 3, 0.2, 1.2, back=turned)
    for x, y in ((17, 2), (19, 3), (21, 3)):
        out.append(box((x, y, 0.2), (x + 1, y + 1, 1.2), {'all': Pix(1, 1, 'steel', 3), 'top': Pix(1, 1, 'steel', 5), 'front': Pix(1, 1, 'steel', 4)}))
    return out


def strat_back(p):
    """Its back: the cream cover over the springs, the neck's plate with its screws, the rash his belt has left."""
    p.rect(6, 4, 5, 4, 'cream', 4)
    for x in range(7, 10):
        p.put(x, 5, 'cream', 1).put(x, 6, 'cream', 2)
    p.rect(3, 5, 2, 2, 'steel', 4).put(3, 5, 'steel', 6)
    for x, y in ((11, 9), (12, 8), (12, 9)):
        p.put(x, y, 'maple', 2)
    return p


# ------------------------------------------------------------------ the tavern's table and tankard

def planks(d, seed=3):
    """The top of a big barrel for a table: planks across, their grain, two nails to a plank's end, an iron band shrunk round it."""
    rng = np.random.default_rng(seed)
    p = disc(d, 'oak', 4)
    edges = [0, 5, 10, 16, 21, d]
    for k in range(5):
        a, b = edges[k], edges[k + 1]
        base = (4, 3, 4, 4, 3)[k]
        p.t[a:b] = base
        p.t[b - 1] = 2                                       # the gap to the next
        p.t[a] += 1                                          # its arris
        for y in range(a + 1, b - 1):                        # grain: long strokes, a tone down, their ends staggered
            x = int(rng.integers(-6, 3))
            while x < d:
                n = int(rng.integers(5, 11))
                if (y - a) % 3 == 1:
                    p.add(max(0, x), y, -1, max(0, min(n, x + n)))
                x += n + int(rng.integers(5, 10))
    # a butted joint in two of them, a knot, rings where cups have stood, two cuts of a knife
    for x, k in ((9, 1), (17, 3)):
        p.t[edges[k]:edges[k + 1] - 1, x] = 1
        for dx in (-1, 1):
            p.put(x + dx, edges[k] + 1, 'iron', 4)
    for dx, dy, t in ((0, 0, 0), (1, 0, 1), (-1, 0, 1), (0, 1, 1), (0, -1, 5), (2, 0, 5), (-2, 0, 5)):
        p.put(6 + dx, 18 + dy, 'oak', t)
    for cx, cy in ((18, 7), (9, 13)):
        for a in range(0, 360, 12):
            if cx == 9 and 200 < a < 300:
                continue
            x, y = int(round(cx + 2.4 * np.cos(np.radians(a)))), int(round(cy + 2.4 * np.sin(np.radians(a))))
            p.t[y, x] = min(p.t[y, x], 2)
    for x, y in ((15, 12), (16, 13), (17, 14), (20, 17), (19, 18)):
        p.put(x, y, 'oak', 2)
    # the band
    r = np.hypot(*(np.mgrid[0:d, 0:d] - (d - 1) / 2))
    ring = p.on & (r > d / 2 - 1.35)
    for y, x in zip(*np.nonzero(ring)):
        p.put(x, y, 'iron', 4 if x + y < d + 6 else 3)
    for a in range(20, 380, 45):
        x, y = (int(round((d - 1) / 2 + (d / 2 - 0.9) * f(np.radians(a)))) for f in (np.cos, np.sin))
        if p.on[y, x]:
            p.put(x, y, 'iron', 5)
    return p


def bark(w, h, base=3, seed=0):
    """A turned leg of oak: strokes down the grain."""
    rng = np.random.default_rng(seed)
    p = Pix(w, h, 'oak', base)
    for x in range(w):
        y = int(rng.integers(0, 4))
        while y < h:
            n = int(rng.integers(3, 7))
            p.add(x, y, (-1, 1)[(x + y) % 3 == 0], 1, n)
            y += n + int(rng.integers(2, 5))
    p.add(0, 0, 1, 1, h)
    return p


TABLE_D, TABLE_H = 26, 23


def table():
    """Helvar's: a barrel's end on a cask of a leg, four feet. 26 across, 23 high at the size it is drawn (Room.BIG_K)."""
    top = planks(TABLE_D)
    under = Pix(TABLE_D, TABLE_D)
    under.r, under.t = top.r.copy(), np.full_like(top.t, 1)
    out = cut(top, -TABLE_D / 2, TABLE_D / 2, TABLE_H - 3, TABLE_H, back=under, tr=[FLAT()], edge=(0, 0, 0, 0))

    def stave(i):
        p = bark(4, 15, 3 - i % 2, i)
        p.t[:, 3] = 1
        for y, t in ((2, 4), (3, 2), (11, 4), (12, 2)):
            p.rect(0, y, 4, 1, 'iron', t)
        p.put(1, 2, 'iron', 5).put(1, 11, 'iron', 5)
        p.rect(0, 0, 4, 1, 'oak', 1)                        # the top's shadow
        return p
    out += tube(stave, 4.83, 5)
    # the collar under the top and the feet: four beams from the middle out, shod with iron
    out.append(box((-7, TABLE_H - 5, -2), (7, TABLE_H - 3, 2), {'side': bark(14, 2, 2, 9), 'left': bark(4, 2, 2, 8), 'right': bark(4, 2, 2, 8), 'ends': Pix(14, 4, 'oak', 1)}))
    out.append(box((-2, TABLE_H - 5, -7), (2, TABLE_H - 3, 7), {'front': bark(4, 2, 3, 7), 'back': bark(4, 2, 2, 7), 'left': bark(14, 2, 2, 6), 'right': bark(14, 2, 1, 6), 'ends': Pix(4, 14, 'oak', 1)}))
    out.append(box((-3, 0.5, -3), (3, 5, 3), {'side': bark(6, 4, 2, 5), 'ends': Pix(6, 6, 'oak', 1)}))
    for i in range(4):
        tr = [((0, 0, 0), (0, 45 + 90 * i, 0))]
        side = Pix.art(['######.....',
                        '########...',
                        '##########.',
                        '###########',
                        '###########'], {'#': ('oak', 3)}).bevel(1, 1)
        for x, y in ((3, 2), (4, 2), (5, 3), (6, 3), (2, 3), (1, 1)):
            side.add(x, y, -1)
        side.rect(8, 2, 3, 3, 'iron', 3)
        side.r[2, 10] = -1
        side.put(8, 2, 'iron', 4).put(9, 2, 'iron', 4).put(10, 3, 'iron', 4).put(9, 3, 'iron', 5).put(9, 4, 'iron', 2).put(10, 4, 'iron', 2)
        out += cut(side, 2, 5, -1.5, 1.5, tr=tr)
    return out


def tankard():
    """A mug of ale: eight staves in two hoops, a handle to get a fist through, a head running over the brim."""
    def stave(i):
        p = Pix(3, 8, 'oak', (5, 4, 4, 3, 3, 3, 4, 5)[i])
        p.t[:, 2] -= 2                                      # the seam
        for y in (2, 3, 6):
            p.add((i + y) % 2, y, -1)
        for y, t in ((1, 4), (6, 3)):
            p.rect(0, y, 3, 1, 'iron', t + (1 if i in (7, 0) else 0 if i in (1, 6) else -1))
        p.put(1, 1, 'iron', 5)
        p.add(0, 7, -1, 3)
        return p
    out = tube(stave, 3.62, 0, floor=disc(7, 'oak', 1))

    def head(i):
        p = Pix(3, 5, 'foam', 3 if i not in (3, 4, 5) else 2)
        p.t[0] += 1
        drip = ((3, 4, 2), (2, 2, 3), (3, 2, 2), (2, 3, 2), (2, 2, 2), (3, 4, 3), (2, 2, 3), (2, 5, 3))[i]
        for x in range(3):
            p.r[drip[x]:, x] = -1
            p.t[drip[x] - 1, x] -= 1
        return p
    out += tube(head, 4.0, 5)
    # the top of it: four strips across make the eight sides; then what is heaped on it
    w = 4.0 * np.tan(np.pi / 8)
    for i in range(4):
        out.append(part((-w, 9.96 + i * 0.01, -4), (w, 9.96 + i * 0.01, 4), {'top': Pix(3, 8, 'foam', 4).img()}, tr=[((0, 0, 0), (0, 45 * i, 0))]))
    heap = Pix.art(['.###.', '####.', '#####', '.####', '..##.'], {'#': ('foam', 4)})
    heap.add(3, 3, -1).add(2, 2, -1)
    out += cut(heap, -3, 2.5, 10, 11, tr=[FLAT()], edge=(-1, -1, 0, -1))
    out.append(box((-2, 11, -1.5), (0, 12, 0.5), {'side': Pix(2, 1, 'foam', 3), 'top': Pix(2, 2, 'foam', 4)}))
    grip = Pix.art(['###.',
                    '####',
                    '..##',
                    '..##',
                    '####',
                    '###.'], {'#': ('oak', 4)}).bevel(1, 1)
    grip.put(0, 0, 'iron', 4).put(0, 1, 'iron', 3).put(0, 4, 'iron', 4).put(0, 5, 'iron', 2)
    return out + cut(grip, 3, 7.01, -1, 1)


# ------------------------------------------------------------------ the microphone

def mic():
    """The singer's: an iron foot, a tube in a tube with its clutch, the microphone in a clip, tipped up at whoever sings (he stands behind it, at -z),
    its lead looped off its tail and wound down to the floor."""
    foot = disc(10, 'black', 3).bevel(2, 1)
    r = np.hypot(*(np.mgrid[0:10, 0:10] - 4.5))
    foot.t[(r > 2.6) & (r < 3.6) & foot.on] -= 1
    foot.put(3, 2, 'black', 5).put(2, 3, 'black', 5).put(6, 7, 'iron', 4).put(7, 6, 'iron', 3)     # where boots have rubbed it
    flat = [FLAT()]
    out = cut(foot, -5, 5, 0, 1, tr=flat, edge=(0, 0, 0, 0))
    hub = disc(4, 'black', 3).bevel(1, 1)
    out += cut(hub, -2, 2, 1, 2, tr=flat, edge=(0, 0, 0, 0))

    def pipe(n, w, t):
        p = Pix(w, n, 'steel', t)
        p.t[:, 0] += 1
        return p
    low = pipe(12, 2, 3)
    for y in (3, 8):
        low.add(1, y, -1)
    low.rect(0, 9, 2, 2, 'tape', 2).put(0, 9, 'tape', 3).put(1, 10, 'tape', 1)      # a turn of red tape
    out.append(box((-1, 2, -1), (1, 14, 1), {'side': low, 'left': low, 'ends': Pix(2, 2, 'steel', 2)}))
    grip = Pix.art(['###', '#o#', '###'], {'#': ('black', 3), 'o': ('black', 1)}).bevel(1, 1)
    out.append(box((-1.5, 14, -1.5), (1.5, 17, 1.5), {'side': grip, 'left': grip, 'top': Pix(3, 3, 'black', 4), 'bottom': Pix(3, 3, 'black', 0)}))
    up = pipe(8, 1, 5)
    up.t[2] += 1
    up.t[6:] -= 1
    out.append(box((-0.5, 17, -0.5), (0.5, 25, 0.5), {'side': up, 'left': up}))
    # the microphone, upright here and then tipped 38 degrees up from level, away from the room
    m = (0, 26.3, -0.6)
    tip = [(m, (-52, 0, 0))]
    y = m[1]
    clip = Pix.art(['###', 'k#k'], {'#': ('black', 4), 'k': ('black', 2)})
    out.append(box((-1.5, y - 1.5, m[2] - 1.5), (1.5, y + 0.5, m[2] + 1.5), {'side': clip, 'ends': Pix(3, 3, 'black', 3)}, tr=tip))
    out.append(box((-1, 24, -1), (1, 26, 1), {'side': Pix(2, 2, 'black', 3), 'ends': Pix(2, 2, 'black', 2)}))

    def handle(t):
        p = Pix(2, 9, 'black', t)
        p.t[:, 0] += 1
        p.t[0] += 1
        p.t[8] -= 1
        return p
    sw = handle(3).put(0, 2, 'steel', 6).put(0, 3, 'steel', 3)      # its switch
    out.append(box((-1, y - 5, m[2] - 1), (1, y + 4, m[2] + 1), {'side': handle(3), 'back': sw, 'ends': Pix(2, 2, 'black', 1)}, tr=tip))
    collar = Pix.art(['ooc'], {'o': ('steel', 5), 'c': ('steel', 3)})
    out.append(box((-1.5, y + 4, m[2] - 1.5), (1.5, y + 5, m[2] + 1.5), {'side': collar, 'ends': Pix(3, 3, 'steel', 2)}, tr=tip))

    def mesh(i):
        """One side of the grille: a weave a tone deep, the band round it, the light on two sides."""
        lit = (0, 0, 1, 1, 0, 0, -1, -1)[i]
        p = Pix(2, 4, 'steel', 3 + lit)
        for v in range(4):
            p.add((v + i) % 2, v, 1)
        p.rect(0, 2, 2, 1, 'steel', 5 + min(0, lit))
        return p
    out += tube(mesh, 2.414, y + 5, at=(0, m[2]), tr=tip, floor=disc(4, 'steel', 1))
    w = 1.0
    for i in range(4):
        q = Pix(2, 5, 'steel', 4)
        for v in range(5):
            q.add((v + i) % 2, v, -1)
        yy = y + 9 + i * 0.01
        out.append(part((-w, yy, m[2] - 2.414), (w, yy, m[2] + 2.414), {'top': q.img()}, tr=[((0, 0, m[2]), (0, 45 * i, 0)), *tip]))
    dome = Pix.art(['wo.', 'oxo', '.ox'], {'w': ('steel', 6), 'o': ('steel', 5), 'x': ('steel', 4), '.': ('steel', 4)})
    out.append(box((-1.5, y + 9, m[2] - 1.5), (1.5, y + 10, m[2] + 1.5), {'side': Pix.art(['oxo'], {'o': ('steel', 4), 'x': ('steel', 3)}), 'top': dome}, tr=tip))
    # the lead: off its tail, a slack loop, twice round the tube, and the rest in a coil on the floor
    lead = lambda w, n: Pix(w, n, 'black', 2)  # noqa: E731
    a = np.radians(38)
    t = (0, y - 5 * np.sin(a), m[2] + 5 * np.cos(a))
    pts = [t, (0.2, t[1] - 3.2, t[2] + 1.2), (1.2, 17.5, 3.4), (1.8, 12.5, 2.4), (1.7, 10, -0.4), (0, 9, -1.7), (-1.7, 8, 0), (0, 7, 1.7), (1.8, 6, 0.4), (3.2, 3, 1.2), (4.6, 1.5, 2.6)]
    for k in range(13):
        b = np.radians(200 - 40 * k)
        r = 3.6 if k < 9 else 2.8
        pts.append((7.4 + r * np.cos(b), 0.5 + (k == 0) * 0.5 + (k > 8) * 0.9, 4.4 + r * np.sin(b)))
    for p, q in zip(pts, pts[1:]):
        out.append(rod(p, q, 1, lead, hint=(0.31, 0.2, 0.93) if abs(q[1] - p[1]) > 0.3 else (0, 1, 0)))
    return out


# ------------------------------------------------------------------ the announcement

def card():
    """What he announces from: a sheet folded once, in his right fist by its edge (the origin; finale/Card), its writing toward him. A heading, two lines, and four small
    faces with a line each: the ones it is about. The back is bare but for the crease and what shows through."""
    front = Pix.art(['ppppppppppp',
                     'pkkkkkkkkkp',
                     'pkkkkkkkkkp',
                     'ppppppppppp',
                     'pppiiiiippp',
                     'cccccccccccc'[:11],
                     'prrpiiiiipp',
                     'ppppppppppp',
                     'pvvpiiiippp',
                     'ppppppppppp',
                     'pttpiiiiipp',
                     'ppppppppppw',
                     'poopiiippww'], {'p': ('paper', 4), 'c': ('paper', 2), 'k': ('red', 2), 'i': ('paper', 0), 'r': ('leaf', 2), 'v': ('violet', 2), 't': ('teal', 2), 'o': ('red', 4), 'w': ('red', 3)})
    for x in (2, 4, 6, 8):
        front.put(x, 1, 'paper', 5)                          # the heading, cut out of its bar
    for x in (3, 5, 7):
        front.put(x, 2, 'paper', 4)
    back = Pix(11, 13, 'paper', 4)
    back.t[5] = 2
    back.t[4] = 5
    for y in (8, 9, 11):
        back.add(3, y, -1, 4)
    back.put(0, 12, 'red', 2).put(1, 12, 'red', 1).put(0, 11, 'red', 2)       # the seal's wax, through it
    back.add(0, 0, 1, 11)
    fold = [((0, 4, 0), (-13, 0, 0))]
    out = []
    for y0, y1, r0, tr in ((-4, 4, 5, ()), (4, 9, 0, fold)):
        h = y1 - y0
        a, b = front.img()[r0:r0 + h], back.img()[r0:r0 + h]
        out += [part((-10, y0, 0.06), (1, y1, 0.06), {'front': a}, tr=tr), part((-10, y0, -0.06), (1, y1, -0.06), {'back': b}, tr=tr)]
    return out


# ------------------------------------------------------------------ Mex's ring, when Simply Swords is not installed (finale/Vanilla.TEMPEST: the real one is that mod's item)

def chakram():
    """A plain steel ring with four small blades, 16 px, its middle at the origin."""
    p = Pix(16, 16)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = float(np.hypot(dx, dy))
            blade = min(abs(dx), abs(dy)) < 1.6 and r < 8.2
            if 4.6 < r < 6.9 or (blade and r > 6):
                p.put(x, y, 'steel', int(np.clip(round(2.4 - (dx + dy) / 6 + (0.8 if r > 6 else -0.6)), 0, 4)))
    return cut(p, -8, 8, -0.5, 0.5)


PROPS = {'chakram': chakram, 'card': card, 'strat': strat, 'table': table, 'tankard': tankard, 'mic': mic}
# how big the scene draws them (finale/Room, Band): the mesh is made that much smaller, so a texel is a sixteenth of a block in the world
SCALE = {'table': 12 / TABLE_H, 'tankard': 0.8}


def build_parts():
    out = []
    for i, fn in enumerate((strat, table, tankard, mic)):
        dx = (-45, 0, 28, 50)[i]
        for p in fn():
            q = dict(p)
            q['from'], q['to'] = (p['from'][0] + dx, *p['from'][1:]), (p['to'][0] + dx, *p['to'][1:])
            q['tr'] = [((pv[0] + dx, pv[1], pv[2]), r) for pv, r in p['tr']]
            out.append(q)
    return out
