#!/usr/bin/env python3
"""What the band plays (2026-12-22, made again with the 3dixel rules; run by gen_weapons.py, and by gen_band.py after its own: the guitars with a waist, a rose round the mouth and flowers painted on the big ones; the violin; the trumpet with a round bell;
maracas, microphones, and the chair, painted blue with a woven seat. Patched into mariachi's model in place, one texel a unit, the
pictures in its sheet's free rows: every bone, every pivot, the strings, the necks and the mouthpiece are where the hands know them."""
import geo_util
import json
import os

import numpy as np
from PIL import Image

import calavera as cal
import gear
import relics
from relics import GOLD, INK, WOOD, blank, px

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
FREE = 200
CEDAR = [(140, 76, 42), (186, 112, 58), (220, 152, 84), (244, 192, 126)]
ROSEWOOD = [(84, 40, 32), (132, 70, 40), (172, 102, 54), (206, 142, 82)]
VARNISH = [(66, 20, 26), (112, 36, 26), (162, 62, 28), (206, 104, 44), (242, 160, 84)]
EBONY = [(20, 16, 26), (40, 32, 42), (74, 62, 70)]
BRASS = [(122, 62, 26), (180, 112, 30), (226, 170, 50), (250, 216, 108), (255, 246, 196)]
STRAW = [(150, 98, 44), (196, 142, 64), (228, 184, 98), (248, 220, 146)]
BLUE = [(22, 36, 92), (32, 70, 150), (50, 112, 198), (104, 168, 226)]
STEEL = gear.STEEL
IVORY = (244, 230, 198)

# lower bout, waist, upper bout: (width, height) from the bottom up; bottom: its y; the neck's length; the mouth: (y, radius)
KINDS = {
    'guitar': dict(bouts=((12, 5), (8, 3), (10, 4)), bottom=-4.5, front=-3, d=3, neck=(-2, 13), head=4, mouth=(2, 1.3), top=gear.PINE),
    'requinto': dict(bouts=((8, 4), (4, 1), (6, 2)), bottom=-3, front=-2.5, d=3, neck=(-1.75, 8), head=3, mouth=(0, 1.0), top=gear.PINE),
    'vihuela': dict(bouts=((10, 4), (6, 3), (8, 3)), bottom=-3.75, front=-4, d=4, neck=(-2.5, 9), head=3, mouth=(1.75, 1.3), top=CEDAR),
    'guitarron': dict(bouts=((16, 7), (12, 4), (14, 6)), bottom=-6.5, front=-6, d=6, neck=(-3.5, 13), head=4, mouth=(2.5, 2.3), top=ROSEWOOD),
}
FLOWER = ['.r.l', 'ryr.', '.r.l']


def belly(kind, i):
    """The front of bout {@code i}: its part of one picture of the whole face."""
    k = KINDS[kind]
    bouts, wood = k['bouts'], k['top']
    y0 = k['bottom'] + sum(b[1] for b in bouts[:i])
    tall = sum(b[1] for b in bouts)
    my, r = k['mouth']

    def paint(face, w, h):
        a = blank(w, h)
        for y in range(h):
            for x in range(w):
                ux, uy = x + 0.5 - w / 2, y0 + h - y - 0.5
                up = bouts[i + 1][0] / 2 if i < 2 else 1
                down = bouts[i - 1][0] / 2 if i else 0
                rim = x in (0, w - 1) or y == 0 and abs(ux) > up or y == h - 1 and abs(ux) > down
                q = ((ux * ux) + (uy - my) ** 2) ** 0.5
                t = (uy - k['bottom']) / tall - 0.3 * (ux / bouts[0][0])                    # the light, from its upper left
                n = 3 if t > 0.55 else 2
                if int(ux + 20) % 5 == 1 and int(uy + 20) % 6 < 4:
                    n -= 1                                                                 # the grain
                c = wood[max(0, n)]
                if q < r:
                    c = (46, 22, 26) if ux + (my - uy) < r * 0.5 else (84, 44, 34)          # the mouth, the light on its far lip
                elif q < r + 1:
                    c = {'vihuela': cal.TURQ[1], 'guitarron': cal.RED[1]}.get(kind, GOLD[2])
                elif q < r + 2 and kind == 'guitarron':
                    c = IVORY if ux < 0 else STRAW[2]
                if rim:
                    lit = 0 if y == h - 1 or x == w - 1 else 1
                    c = WOOD[1 + lit] if kind == 'guitarron' else CEDAR[lit]
                px(a, x, y, c)
        bridge = 1 if kind != 'guitarron' else 2
        if i == 0:
            half = 2 if kind == 'requinto' else 3 if kind != 'guitarron' else 4
            for x in range(w // 2 - half, w // 2 + half):
                px(a, x, h - 1 - bridge, EBONY[2] if x == w // 2 - half else EBONY[0])
            if kind == 'guitarron':                                                       # painted by hand: a flower each side of the bridge
                gear.over(a, FLOWER, {'r': cal.ROSA[1], 'y': cal.MARIGOLD[2], 'l': cal.LEAF[1]}, 11, 2)
                gear.over(a, [r[::-1] for r in FLOWER], {'r': cal.MARIGOLD[1], 'y': cal.RED[1], 'l': cal.LEAF[1]}, 1, 2)
        for y in range(h - (1 + bridge if i == 0 else 0)):
            uy = y0 + h - y - 0.5
            over = abs(uy - my) < r
            px(a, w // 2 - 1, y, STEEL[3 if over else 4])
        return a
    return paint


def flank(face, w, h):
    """Its ribs and its back: dark wood, bound in ivory where it meets the front; the back in two halves about a seam."""
    a = blank(w, h)
    side = face in ('east', 'west')
    for y in range(h):
        for x in range(w):
            if face == 'south':
                n = 2 if (x < w // 2) == ((x + y // 3) % 3 != 0) else 1
                c = IVORY if x in (w // 2 - 1,) and y % 2 == 0 else WOOD[3 if y == 0 else 0 if y == h - 1 else n]
            else:
                last = (w if side else h) - 1
                front = (x == last if face == 'east' else x == 0) if side else (y == 0 if face == 'up' else y == last)
                long = y if side else x
                n = 2 if face != 'down' else 1
                c = IVORY if front else WOOD[n + 1 if long % 7 == 2 else n - 1 if long == (h if side else w) - 1 else n]
            px(a, x, y, c)
    return a


def frets(face, w, h):
    a = blank(w, h, EBONY[1] if face != 'south' else WOOD[2])
    for y in range(h):
        for x in range(w):
            if face == 'north':
                fret = y % 3 == 2
                px(a, x, y, GOLD[4 if x == 0 else 2] if fret else STEEL[4] if x == 0 else IVORY if y % 6 == 0 else EBONY[0])
            elif face == 'south':
                px(a, x, y, WOOD[3] if x == 0 else WOOD[1])
            else:
                px(a, x, y, GOLD[2] if y % 3 == 2 else EBONY[1])
    return a


def head(face, w, h):
    a = gear.shade(WOOD, 1)(face, w, h)
    if face == 'north':
        for y in range(1, h - 1):
            px(a, 1, y, EBONY[0]), px(a, w - 2, y, EBONY[0])
        px(a, 1, h - 1, IVORY), px(a, 2, h - 1, IVORY)
        px(a, 1, 0, GOLD[4]), px(a, 2, 0, GOLD[2])
    return a


def pegs(face, w, h):
    a = blank(w, h)
    for y in range(0, h, 2):
        px(a, 0, y, GOLD[4]), px(a, w - 1, y, GOLD[2])
    return a


def fretted(cube, s, kind):
    k = KINDS[kind]
    out, y = [], k['bottom']
    for i, (w, h) in enumerate(k['bouts']):
        out.append(cube(s, [-w / 2, y, k['front']], [w, h, k['d']], gear.faces(flank, north=belly(kind, i))))
        y += h
    if kind == 'vihuela':                                                                  # the ridge of its back
        out.append(cube(s, [-2, k['bottom'] + 1, 0], [4, 8, 2], gear.shade(CEDAR, 1), only=('south', 'east', 'west', 'up', 'down')))
    z, long = k['neck']
    out.append(cube(s, [-1, y, z], [2, long, 1], frets))
    n = k['head']
    out.append(cube(s, [-2, y + long, z - 0.25], [4, n, 1], head))
    out.append(cube(s, [-3, y + long, z + 0.25], [6, n, 0], pegs, only=('north',)))
    return out


# ===================================================================== the violin

def fiddle(z0, w_all, first, last):
    """The top of a bout, z running down it from {@code z0}: varnish, light along its left, black holes either side of the strings."""
    def paint(face, w, h):
        if face != 'up':
            a = gear.shade(VARNISH, 1)(face, w, h)
            return a
        a = blank(w, h)
        for y in range(h):
            for x in range(w):
                z = z0 + y
                rim = x in (0, w - 1) or first and y == 0 or last and y == h - 1
                px(a, x, y, VARNISH[1 if rim and x else 2 if rim else 4 if x == 1 and y % 3 == 0 else 3])
                if 0 <= z <= 1 and x in (w // 2 - 2, w // 2 + 1):
                    px(a, x, y, INK)
                if z == 2 and abs(x + 0.5 - w / 2) < 2:
                    px(a, x, y, IVORY)
        return a
    return paint


def board(face, w, h):
    """Fingerboard and strings, the tailpiece at its end."""
    a = blank(w, h, EBONY[0])
    if face == 'up':
        for y in range(h):
            px(a, 0, y, STEEL[4]), px(a, 1, y, EBONY[1] if y % 2 else EBONY[2])
        for x in range(w):
            px(a, x, h - 1, GOLD[3])
    elif face in ('east', 'west'):
        for x in range(w):
            px(a, x, 0, EBONY[2])
    return a


def violin(cube, s):
    y = -1.25
    return [cube(s, [-3, y, 0], [6, 2, 4], fiddle(0, 6, False, True)),
            cube(s, [-2, y, -2], [4, 2, 2], fiddle(-2, 4, False, False)),
            cube(s, [-3, y, -4], [6, 2, 2], fiddle(-4, 6, True, False)),
            cube(s, [-1, 0.25, -10], [2, 1, 13], board),
            cube(s, [-1, -0.5, -12], [2, 2, 2], gear.shade(VARNISH, 2)),
            cube(s, [-2, 0.25, -11], [4, 0, 1], pegs_flat, only=('up',)),
            cube(s, [-2.5, 0.25, 3.25], [2, 1, 1], gear.shade(EBONY, 1))]


def pegs_flat(face, w, h):
    a = blank(w, h)
    px(a, 0, 0, EBONY[2]), px(a, w - 1, 0, EBONY[1])
    return a


def bow(cube, s):
    """In his fist, along -z: a stick of dark wood with a frog of ebony and gold, the hair a card below it."""
    def hair(face, w, h):
        a = blank(w, h)
        for x in range(w):
            px(a, x, 0, IVORY if x % 5 else (214, 200, 176))
        return a

    def stick(face, w, h):
        a = blank(w, h)
        for y in range(h):
            for x in range(w):
                n = x if face in ('east', 'west') else y
                px(a, x, y, WOOD[3] if face == 'up' else WOOD[2] if n % 6 else WOOD[1])
        return a
    return [cube(s, [-10.5, 3.5, -16], [1, 1, 18], stick),
            cube(s, [-10, 2.5, -15], [0, 1, 15], hair, only=('east',)),
            cube(s, [-10.5, 2.5, 0], [1, 1, 2], lambda f, w, h: over_all(EBONY[1], w, h, GOLD[3])),
            cube(s, [-10.5, 2.5, -16], [1, 1, 1], gear.shade([IVORY], 0))]


def over_all(c, w, h, dot):
    a = blank(w, h, c)
    px(a, w // 2, h // 2, dot)
    return a


# ===================================================================== brass

def tube(face, w, h):
    """A pipe: the light runs along its top left, its foot in shade, a ring now and then."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            along = x if face in ('east', 'west') else y
            n = 4 if face == 'up' else 1 if face == 'down' else 3 if y == 0 else 2
            px(a, x, y, BRASS[n - 1 if along % 5 == 3 else n])
    return a


def casings(face, w, h):
    """The three valves side by side, a gold ring round each at the top and the foot."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            if face in ('east', 'west'):
                px(a, x, y, BRASS[4 if y == 0 else 1 if y == h - 1 else 3 if x % 2 == 0 else 2])
            else:
                px(a, x, y, BRASS[3 if face == 'up' else 1 if y == h - 1 else 2])
    return a


BELL = ['.4443.', '433333', '430023', '430023', '333332', '.2221.']


def bell(face, w, h):
    return gear.over(blank(w, h), BELL, {str(i): c for i, c in enumerate([(74, 34, 22)] + BRASS[1:])})


def trumpet(cube, s):
    cone = gear.shade(BRASS, 2)
    return [cube(s, [-0.5, -0.5, -9], [1, 1, 9], tube),
            cube(s, [-0.5, -2.5, -8], [1, 1, 7], tube),
            cube(s, [-0.5, -1.5, -8], [1, 1, 1], tube), cube(s, [-0.5, -1.5, -2], [1, 1, 1], tube),
            cube(s, [-1.25, -0.75, -6], [2, 3, 3], casings),
            cube(s, [-1, -1, -11], [2, 2, 2], cone),
            cube(s, [-2, -2, -12], [4, 4, 1], cone),
            cube(s, [-3, -3, -12.5], [6, 6, 0], bell, only=('north',))]


# ===================================================================== the coro's, the singer's

def gourd(face, w, h):
    """A maraca's head: red, a zigzag of yellow round its middle, a green band under it, the light on its shoulder."""
    a = blank(w, h)
    R = cal.RED
    for y in range(h):
        for x in range(w):
            n = 2 if face == 'down' or y == 0 and x < w - 1 else 0 if x == w - 1 or y == h - 1 else 1
            c = R[n]
            if face in ('north', 'south', 'east', 'west') and h == 3 and y == (1 if x % 2 else 0):
                c = cal.MARIGOLD[2]
            if face in ('north', 'south', 'east', 'west') and h == 3 and y == 2:
                c = cal.LEAF[1]
            px(a, x, y, c)
    return a


def maraca(cube, s, x):
    return [cube(s, [x + 0.5, 0, -1], [1, 4, 1], gear.shade(WOOD, 2)),
            cube(s, [x - 0.5, -5, -2], [3, 5, 3], gourd),
            cube(s, [x - 1.5, -4, -3], [5, 3, 5], gourd)]


def mesh(face, w, h):
    """Wire mesh: steel, a dark band round its middle."""
    k = {'down': 5, 'north': 4, 'west': 4, 'up': 1}.get(face, 3)
    a = blank(w, h, STEEL[k])
    if face not in ('up', 'down'):
        a[h // 2, :, :3] = STEEL[1]
    return a


def hand_mic(cube, s, x):
    return [cube(s, [x + 0.5, 0.5, -0.5], [1, 4, 1], gear.shade(gear.IRON, 1)),
            cube(s, [x, -0.5, -1], [2, 1, 2], relics.gold()),
            cube(s, [x - 0.5, -3.5, -1.5], [3, 3, 3], mesh)]


def ribs(face, w, h):
    """The old ribbon microphone (2026-12-25, touched up): a chrome head, two dark bands of mesh round it."""
    a, k = blank(w, h), {'up': 5, 'north': 4, 'south': 4, 'down': 1}.get(face, 3)
    for y in range(h):
        for x in range(w):
            slit = face not in ('up', 'down') and y in (1, 3)
            px(a, x, y, STEEL[1 if slit else max(1, k - (y == h - 1))])
    return a


GRILLE = (0, 5.4, -12.6)                                          # gen_band.MIC: the foot of its head
POST = (3, 6.0, -17.5)                                             # the top of the stand


def boom(cube, s):
    """The arm from the top of the stand to the microphone's yoke, drawn along z from the stand and turned onto it (it used to point past him, and the head hung in the air)."""
    from pose_solver import rot
    tilt = rot(-38, 0, 0)
    yoke = np.array(GRILLE) + tilt @ np.array([0, -1.5, 0])
    d = yoke - np.array(POST)
    n = int(round(np.linalg.norm(d)))
    best = min(((float(np.linalg.norm(rot(x, y, 0) @ np.array([0, 0, 1]) - d / np.linalg.norm(d))), x, y) for x in np.arange(-90, 90, 1.0) for y in np.arange(-90, 90, 1.0)))
    return n, [best[1], best[2], 0.0]


def stand(cube, s):
    """{bone: cubes, rotation}: a round-cornered foot of black iron, a chrome post with a collar where the arm turns."""
    foot = gear.shade(gear.IRON, 2)
    n, turn = boom(cube, s)
    return {'mic_stand': ([cube(s, [0, 0, -19.5], [6, 1, 4], foot), cube(s, [1, 0, -20.5], [4, 1, 1], foot), cube(s, [1, 0, -15.5], [4, 1, 1], foot),
                           cube(s, [2.5, 1, -18], [1, 4, 1], chrome), cube(s, [2, 5, -18.5], [2, 2, 2], wire)], None, None),
            'mic_boom': ([cube(s, [POST[0] - .5, POST[1] - .5, POST[2]], [1, 1, n], chrome)], list(map(float, POST)), turn),
            'mic_head': ([cube(s, [-0.5, 2.4, -13.1], [1, 3, 1], gear.shade(gear.IRON, 1)), cube(s, [-1, 4.4, -13.6], [2, 1, 2], wire), cube(s, [-2, 5.4, -14.1], [4, 5, 3], ribs)], None, None)}


NIGHT = [(14, 16, 34), (24, 30, 54), (38, 54, 84), (72, 104, 136)]


def lens(face, w, h):
    """Dark glass under a gold brow bar, two glints of light on it."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            c = wire(face, 1, 1)[0, 0, :3] if face not in ('north', 'south') or y == 0 else NIGHT[3 if (x, y) in ((1, 2), (2, 1)) else 0 if y == 1 else 1]
            px(a, x, y, c)
    return a


def wire(face, w, h):
    return blank(w, h, GOLD[3 if face in ('up', 'north', 'south') else 1 if face == 'down' else 2])


def shades(cube, s):
    """The singer's: two lenses, the bridge, and arms that run back outside his head (they were half in it)."""
    out = [cube(s, [x, 17.5, -9], [6, 4, 1], lens) for x in (-7, 1)] + [cube(s, [-1, 20.5, -9], [2, 1, 1], wire)]
    for c in out[:2]:
        c['inflate'] = 0.12                                       # off his eyelids' sides
    for x in (-9, 8):
        out.append(cube(s, [x, 20.5, -9], [1, 1, 10], wire))
        out.append(cube(s, [-8 if x < 0 else 7, 20.5, -9], [1, 1, 1], wire))
    return out


def chrome(face, w, h):
    return gear.shade(STEEL, 2)(face, w, h)


# ===================================================================== the chair

def woven(face, w, h):
    """The seat: palm woven over and under, four triangles meeting in the middle, the frame's blue round it."""
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            if face not in ('up', 'down'):
                px(a, x, y, BLUE[2])
                continue
            dx, dy = x + 0.5 - w / 2, y + 0.5 - h / 2
            across = abs(dx) * h > abs(dy) * w
            n = (y if across else x) % 2
            tone = 2 + n if (dx + dy < 0) else 1 + n
            if abs(abs(dx) * h - abs(dy) * w) < 8:
                tone = 0
            px(a, x, y, STRAW[tone] if face == 'up' else STRAW[max(0, tone - 1)])
            if x in (0, w - 1) or y in (0, h - 1):
                px(a, x, y, BLUE[3 if y == 0 or x == 0 else 1])
    return a


def rail(face, w, h):
    """A slat of its back: blue, flowers painted along it."""
    a = gear.shade(BLUE, 2)(face, w, h)
    if face in ('north', 'south') and h >= 3:
        for i, cx in enumerate(range(3, w - 2, 5)):
            c = (cal.ROSA[1], cal.MARIGOLD[1], cal.RED[1])[i % 3]
            for dx, dy in ((0, 0), (0, 2), (-1, 1), (1, 1)):
                px(a, cx + dx, dy, c)
            px(a, cx, 1, cal.MARIGOLD[2])
            px(a, cx + 2, 2, cal.LEAF[1]), px(a, cx - 2, 0, cal.LEAF[1])
    return a


def leg(face, w, h):
    a = blank(w, h)
    for y in range(h):
        for x in range(w):
            px(a, x, y, cal.MARIGOLD[1] if h > 4 and y == h - 2 else BLUE[2 if face in ('north', 'west') else 1])
    return a


def chair(cube, s):
    out = [cube(s, [-8, 6, -7], [16, 1, 15], woven)]
    for x in (-8, 7):
        out += [cube(s, [x, 0, z], [1, 6, 1], leg) for z in (-7, 7)]
        out.append(cube(s, [x, 7, 8], [1, 11, 1], leg))
    out.append(cube(s, [-7, 13, 8.2], [14, 3, 1], rail))
    out.append(cube(s, [-8.5, 18, 7.5], [17, 1, 2], gear.shade(BLUE, 2)))
    out.append(cube(s, [-7, 9, 8.2], [14, 1, 1], gear.shade(BLUE, 1)))
    return out


# ===================================================================== onto the bones

def moved(cubes, at):
    for c in cubes:
        c['origin'] = [round(o + p, 4) for o, p in zip(c['origin'], at)]
    return cubes


def stolen(cube, s):
    """The singer's requinto in his own hands (phase three), where gen_vendor.phase_three puts it."""
    from gen_vendor import HAND_R, P3_GUITAR
    return {'p3_guitar': moved(fretted(cube, s, 'requinto'), P3_GUITAR),
            'p3_guitar_carry': moved(fretted(cube, s, 'requinto'), [HAND_R[0], HAND_R[1] - 13, HAND_R[2] + 1.2])}


def patch(Sheet, cube):
    path = os.path.join(ASSETS, 'geo/entity/mariachi.geo.json')
    geo = json.load(open(path))
    by = {b['name']: b for b in geo['minecraft:geometry'][0]['bones']}
    s, new = Sheet(FREE), {}
    for k in KINDS:
        new[k] = lambda k=k: fretted(cube, s, k)
        new[k + '_floor'] = new[k]
    new.update(violin=lambda: violin(cube, s), violin_floor=lambda: violin(cube, s), trumpet=lambda: trumpet(cube, s),
               trumpet_floor=lambda: trumpet(cube, s) + [cube(s, [-0.75, 2.25, z], [1, 1, 1], lambda f, w, h: blank(w, h, IVORY)) for z in (-6, -4)],
               maraca_floor=lambda: maraca(cube, s, -0.5), hand_mic_floor=lambda: hand_mic(cube, s, -1))
    for name, make in new.items():
        by[name]['cubes'] = moved(make(), by[name]['pivot'])
    by['bow']['cubes'] = bow(cube, s)
    by['maraca']['cubes'] = maraca(cube, s, -11)
    by['hand_mic']['cubes'] = hand_mic(cube, s, 9)
    by['chair']['cubes'] = chair(cube, s)
    for name, (cubes, pivot, turn) in stand(cube, s).items():
        by[name]['cubes'] = cubes
        if turn:
            by[name]['pivot'], by[name]['rotation'] = pivot, turn
    by['shades']['cubes'] = shades(cube, s)
    s.pack()
    with open(path, 'w', newline='\n') as f:
        json.dump(geo_util.settle(geo), f, separators=(',', ':'))
    p = os.path.join(ASSETS, 'textures/entity/mariachi.png')
    im = np.asarray(Image.open(p).convert('RGBA')).copy()
    im[FREE:] = 0
    for (x, y), a in s.put:
        im[y:y + a.shape[0], x:x + a.shape[1]] = a
    Image.fromarray(im, 'RGBA').save(p)
