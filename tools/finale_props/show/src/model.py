"""The show's props (3dixel; docs/FINALE.md §9; placed by finale/Show): the four's instruments, the drum kit, the amps, the lamps, the
breaker, the cue card, the banner. One pixel per unit. The guitars' origin is where the strumming hand meets the strings, the neck along +x
(the player's left), the front toward +z; the kit's is the floor under its kick drum, its front toward +z; a stick's is the hand's end.
"""
import importlib.util
import os

import numpy as np

_s = importlib.util.spec_from_file_location('act4_model', os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../act4/src/model.py'))
A = importlib.util.module_from_spec(_s)
_s.loader.exec_module(A)
box, solid, part, rgb, pal, write, FONT = A.box, A.solid, A.part, A.rgb, A.pal, A.write, A.FONT
STEEL, RED, PURPLE, CLOTH, YELLOW, OAK, BLUE = A.STEEL, A.RED, A.PURPLE, A.CLOTH, A.YELLOW, A.OAK, A.BLUE
FONT.update({'0': ['###', '#.#', '#.#', '#.#', '###'], '1': ['.#.', '##.', '.#.', '.#.', '###'], '7': ['###', '..#', '.#.', '.#.', '.#.'],
             'M': ['#.#', '###', '###', '#.#', '#.#'], 'X': ['#.#', '#.#', '.#.', '#.#', '#.#'], 'K': ['#.#', '#.#', '##.', '#.#', '#.#'], 'Z': ['###', '..#', '.#.', '#..', '###']})
MAPLE = pal('#6a4420', '#94642e', '#bc8a48', '#dcae6a', '#f2d29a')
ROSE = pal('#1c0f0a', '#2e1a12', '#42281a', '#5a3a26', '#78523a')
BLACK = pal('#060608', '#0e0e12', '#1a1a20', '#2a2a34', '#44444e')
BRASS = pal('#6a4a10', '#9a7018', '#c89a28', '#ecc44c', '#fff0a0')
CRIMSON = pal('#4a0408', '#7c0a10', '#b0141c', '#d82a30', '#ff6058')
BURST = pal('#1c0a04', '#46180a', '#8a3c10', '#d07a1c', '#ffc040')


def neck(x0, x1, ramp, strings, w=0.8):
    """A fretboard with its frets, dots and strings drawn on, x0..x1."""
    f, t = (x0, -w, 0.3), (x1, w, 1.1)
    tex = solid(f, t, ramp, 2)
    n = int(round(x1 - x0))
    img = rgb(np.full((8, n * 4), 1), ROSE)
    for i in range(0, n * 4, 6):
        img[:, i] = np.array(STEEL[3])
    for i in range(15, n * 4, 12):
        img[3:5, i] = np.array(CLOTH[3])
    for s in range(strings):
        img[1 + round(s * 6 / (strings - 1)), :] = np.array(STEEL[4]) * 0.85
    tex['front'] = img
    return part(f, t, tex)


def strings(x0, x1, n, w=0.8):
    return [box((x0, -w + 0.15 + i * (2 * w - 0.3) / (n - 1) - 0.05, 1.15), (x1, -w + 0.15 + i * (2 * w - 0.3) / (n - 1) + 0.05, 1.25), STEEL, 4) for i in range(n)]


def head(x, ramp, pegs, w=1.0):
    out = [box((x, -w, 0.1), (x + 4.5, w + 0.5, 0.9), ramp, 3)]
    for i in range(pegs):
        out.append(box((x + 0.6 + i * 0.9, w + 0.5, 0.3), (x + 1.1 + i * 0.9, w + 1.2, 0.7), STEEL, 4))
    return out


def strat():
    """The singer's: a double-cutaway in crimson with a white guard, three pickups, a maple neck."""
    b = [box((-7, -3.6, -0.7), (-1, 3.6, 0.9), CRIMSON, 2), box((-8, -2.6, -0.7), (-7, 2.6, 0.9), CRIMSON, 2), box((-1, -2.9, -0.7), (2, 2.9, 0.9), CRIMSON, 2),
         box((1, 2.2, -0.7), (5, 4.0, 0.9), CRIMSON, 3), box((1, -4.0, -0.7), (3.6, -2.2, 0.9), CRIMSON, 1),
         box((-4.5, -2.6, 0.9), (2.6, 1.9, 1.05), CLOTH, 4), box((-5.8, -1.3, 0.9), (-4.6, 1.3, 1.3), STEEL, 4)]
    b += [box((x, -1.1, 1.05), (x + 0.7, 1.1, 1.3), BLACK, 1) for x in (-3.6, -1.6, 0.4)]
    b += [box((-4.2 + i * 1.1, -2.4, 1.05), (-3.6 + i * 1.1, -1.8, 1.4), CLOTH, 3) for i in range(3)]
    return b + [neck(2, 16, MAPLE, 6)] + strings(-5, 16, 6) + head(16, MAPLE, 6)


def flyingv():
    """The lead's: a black flying V edged in violet that glows, an arrow for a head."""
    out = [box((-2, -2, -0.7), (3, 2, 0.9), BLACK, 3)]
    glow = pal('#5a20c0', '#7a30f0', '#a060ff', '#c090ff', '#f0e0ff')
    for s in (1, -1):
        tr = [((0, 0, 0), (0, 0, -26 * s))]
        y0, y1 = (-0.2, 3.4) if s > 0 else (-3.4, 0.2)
        out.append(part((-11, y0, -0.7), (1.5, y1, 0.9), solid((-11, y0, -0.7), (1.5, y1, 0.9), BLACK, 2), tr=tr))
        e0, e1 = (3.4, 3.7) if s > 0 else (-3.7, -3.4)
        out.append(part((-11, e0, -0.5), (1.5, e1, 1.0), solid((-11, e0, -0.5), (1.5, e1, 1.0), glow, 3, glow=True), tr=tr))
        out.append(part((-11.3, min(y0, e0), -0.5), (-11, max(y1, e1), 1.0), solid((-11.3, y0, -0.5), (-11, y1, 1.0), glow, 3, glow=True), tr=tr))
    out += [box((x, -1.1, 0.9), (x + 1, 1.1, 1.3), STEEL, 2) for x in (-2.2, 0.8)] + [box((-4.4, -1.2, 0.9), (-3.4, 1.2, 1.3), STEEL, 4)]
    out += [neck(3, 17, BLACK, 6)] + strings(-4, 17, 6)
    out += [part((17, -1.4, 0.1), (21.5, 1.4, 0.9), solid((17, -1.4, 0.1), (21.5, 1.4, 0.9), BLACK, 3)), part((19.5, -1, 0.2), (23, 1, 0.8), solid((19.5, -1, 0.2), (23, 1, 0.8), glow, 3, glow=True), tr=[((21, 0, 0), (0, 0, 45))])]
    return out


def bass():
    """The bass: a long one in tobacco sunburst, four strings, four big pegs."""
    f, t = (-8, -4, -0.7), (2, 4, 0.9)
    tex = solid(f, t, BURST, 1)
    h, w = 32, 40
    yy, xx = np.mgrid[0:h, 0:w]
    d = np.hypot((xx - w / 2) / (w / 2), (yy - h / 2) / (h / 2))
    tex['front'] = rgb(np.clip(4.6 - 3.6 * d, 0, 4).astype(int), BURST)
    out = [part(f, t, tex), box((-9, -2.8, -0.7), (-8, 2.8, 0.9), BURST, 1), box((1, 2.4, -0.7), (6.5, 4.4, 0.9), BURST, 1), box((1, -4.4, -0.7), (4.4, -2.4, 0.9), BURST, 1),
           box((-3, -3.6, 0.9), (2.6, -0.8, 1.05), BLACK, 2), box((-3.2, -1.2, 0.95), (-1.8, 1.2, 1.3), BLACK, 1), box((-6.6, -1.4, 0.9), (-5.2, 1.4, 1.3), STEEL, 4)]
    return out + [neck(2, 21, MAPLE, 4)] + strings(-6, 21, 4) + head(21, MAPLE, 4, 1.2)


def ring(r, y0, y1, ramp, base, n=8, glow=False, at=(0, 0)):
    """An upright n-gon drum (n/2 boxes turned about its middle), standing y0..y1."""
    a = r * np.tan(np.pi / n)
    x, z = at
    out = []
    for i in range(n // 2):
        f, t = (x - r, y0, z - a), (x + r, y1, z + a)
        out.append(part(f, t, solid(f, t, ramp, base + (i % 2), glow=glow), tr=[((x, 0, z), (0, 360 / n * i, 0))]))
    return out


def drums():
    """The kit, seen from the front (+z): kick with the 4 on its head, two toms on it, a snare and a floor tom, the stands."""
    out = []
    r, y, a = 8.5, 9.2, 8.5 * np.tan(np.pi / 8)
    for i in range(4):
        tr = [((0, y, 0), (0, 0, 45 * i))]
        f, t = (-r, y - a, -5), (r, y + a, 5)
        out.append(part(f, t, solid(f, t, CRIMSON, 1 + i % 2), tr=tr))
        f2, t2 = (-r - 0.4, y - a - 0.15, 4.4), (r + 0.4, y + a + 0.15, 5.4)
        tx = solid(f2, t2, BRASS, 2)
        out.append(part(f2, t2, tx, tr=tr))
        f3, t3 = (-r + 0.8, y - a + 0.3, 5.3), (r - 0.8, y + a - 0.3, 5.6)
        out.append(part(f3, t3, solid(f3, t3, CLOTH, 3), tr=tr))
    img = np.concatenate([rgb(np.full((10, 10), 3), CLOTH), np.ones((10, 10, 1))], -1)
    for rr, row in enumerate(('#..#.', '#..#.', '#####', '...#.', '...#.')):
        for c, ch in enumerate(row):
            if ch == '#':
                img[rr * 2:rr * 2 + 2, c * 2:c * 2 + 2, :3] = np.array(CRIMSON[2])
    out.append(part((-5, 4.2, 5.6), (5, 14.2, 5.7), {'front': img}))
    for x in (-4.6, 4.6):
        out += ring(3.8, 18.5, 23, CRIMSON, 2, at=(x, -1)) + ring(3.95, 22.6, 23.2, CLOTH, 3, at=(x, -1)) + [box((x * 0.4 - 0.4, 16, -1.4), (x * 0.4 + 0.4, 21, -0.6), STEEL, 3)]
    out += ring(4.2, 11, 14, STEEL, 3, at=(5, -9)) + ring(4.0, 13.8, 14.2, CLOTH, 4, at=(5, -9)) + [box((4.6, 0, -9.4), (5.4, 11, -8.6), STEEL, 2)]
    out += ring(4.6, 4, 13, CRIMSON, 2, at=(13, -11)) + ring(4.4, 12.8, 13.3, CLOTH, 3, at=(13, -11))
    for x, z, h in ((-11, -9, 17), (-11, 0, 27), (12, 0, 27)):
        out += [box((x - 0.35, 0, z - 0.35), (x + 0.35, h, z + 0.35), STEEL, 3), box((x - 3, 0, z - 0.3), (x + 3, 0.6, z + 0.3), STEEL, 2), box((x - 0.3, 0, z - 3), (x + 0.3, 0.6, z + 3), STEEL, 2)]
    # the seat
    return out + [box((-0.5, 0, -17.5), (0.5, 9, -16.5), STEEL, 3), box((-3.5, 9, -20), (3.5, 10.6, -14), BLACK, 3), box((-3, 0, -17.3), (3, 0.6, -16.7), STEEL, 2)]


def cymbal():
    return ring(5.2, -0.2, 0.15, BRASS, 3) + ring(1.4, 0.15, 0.7, BRASS, 4, at=(0, 0))


def hihat():
    return ring(3.7, -0.15, 0.15, BRASS, 3) + ring(1.1, 0.15, 0.6, BRASS, 4)


def stick():
    return [box((-0.3, -0.3, -1.5), (0.3, 0.3, 9), MAPLE, 3), box((-0.4, -0.4, 8.6), (0.4, 0.4, 9.8), MAPLE, 4)]


def amp():
    """A stack: a head with its knobs lit over two cabinets of cloth."""
    out = []
    for y in (0, 15):
        f, t = (-9, y, -4), (9, y + 15, 4)
        tex = solid(f, t, BLACK, 2)
        img = rgb(np.full((30, 36), 1), BLACK)
        img[2:28, 2:34] = np.array(BLACK[3]) * 0.8
        img[2:28:2, 2:34:2] = np.array(BLACK[4]) * 0.8
        for cx in (10, 26):
            for cy in (8, 22):
                yy, xx = np.mgrid[0:30, 0:36]
                img[np.abs(np.hypot(xx - cx + .5, yy - cy + .5) - 5) < .6] = np.array(BLACK[0])
        tex['front'] = img
        out.append(part(f, t, tex))
    out.append(box((-9, 30, -3.5), (9, 35, 3.5), BLACK, 3))
    out.append(box((-8, 32.6, 3.5), (8, 34.4, 3.7), BRASS, 3))
    out += [box((-7 + i * 2, 31, 3.5), (-6 + i * 2, 32, 4), CLOTH, 3) for i in range(6)]
    f, t = (6, 31, 3.5), (7.2, 32.2, 3.9)
    return out + [part(f, t, solid(f, t, pal('#801000', '#c02000', '#ff4020', '#ff8060', '#ffe0d0'), 3, glow=True))]


def lamp():
    """A stage lamp hung from its yoke (the origin), pointing along +z: its glass lit."""
    f, t = (-2.4, -4.6, 3.6), (2.4, 0.2, 3.9)
    return [box((-3.2, -2.6, -0.5), (-2.6, 0.6, 0.5), STEEL, 1), box((2.6, -2.6, -0.5), (3.2, 0.6, 0.5), STEEL, 1), box((-3.2, 0.2, -0.5), (3.2, 0.8, 0.5), STEEL, 1),
            box((-2.6, -4.8, -4), (2.6, 0.2, 3.6), BLACK, 2), part(f, t, solid(f, t, CLOTH, 4, glow=True))]


def truss():
    """A length of lighting truss, 64 px along x, hung by its middle."""
    out = [box((-32, y, z), (32, y + 0.8, z + 0.8), STEEL, 3) for y in (-3, 3) for z in (-3, 3)]
    for i in range(8):
        x = -32 + i * 8
        for z in (-2.8, 3.2):
            out.append(part((x, 0.2, z), (x + 9.8, 0.8, z + 0.5), solid((x, 0.2, z), (x + 9.8, 0.8, z + 0.5), STEEL, 2), tr=[((x + 4, 0.4, z), (0, 0, 38 if i % 2 else -38))]))
        out += [box((x, -3, -3), (x + 0.6, 3.6, -2.4), STEEL, 2), box((x, -3, 3.2), (x + 0.6, 3.6, 3.8), STEEL, 2)]
    return out


def breaker():
    """The venue's breaker: a grey box as tall as a man's chest, striped, POWER on it, a slot for its lever."""
    f, t = (-9, 0, -4), (9, 28, 0)
    tex = solid(f, t, STEEL, 2)
    img = rgb(np.full((56, 36), 2), STEEL)
    for i in range(56):
        for j in range(36):
            if i < 6 or i >= 50:
                img[i, j] = np.array(YELLOW[2] if (i + j) // 4 % 2 else BLACK[1])
    write(img, 'POWER', 8, 10, CRIMSON[3])
    img[18:48, 15:21] = np.array(BLACK[0])
    tex['front'] = img
    return [part(f, t, tex)]


def lever():
    """Its lever, from the hinge (the origin) up +y, a red grip on its end."""
    return [box((-0.8, 0, -0.8), (0.8, 11, 0.8), STEEL, 4), box((-3, 10, -1.2), (3, 13, 1.2), CRIMSON, 3)]


def card():
    """The cue card he reads: 9 x 6, writing on it."""
    img = rgb(np.full((24, 36), 4), A.PAPER)
    for r, w in ((4, 26), (8, 20), (12, 28), (16, 14)):
        img[r:r + 2, 4:4 + w] = np.array(A.SLATE[1])
    f, t = (-4.5, -3, -0.1), (4.5, 3, 0.1)
    tex = solid(f, t, A.PAPER, 3)
    tex['front'] = img
    return [part(f, t, tex)]


def banner():
    """LAST CALL, on the curtain behind the drums: gold on black, a potato-gold border (12 x 4 blocks)."""
    w, h = 96, 32
    img = rgb(np.full((h, w), 1), BLACK)
    img[1:3, 1:-1] = img[-3:-1, 1:-1] = np.array(BRASS[3])
    img[1:-1, 1:3] = img[1:-1, -3:-1] = np.array(BRASS[3])
    text = 'LAST CALL'
    for i, ch in enumerate(text):
        for r in range(5):
            for c in range(3):
                if FONT[ch][r][c] == '#':
                    x, y = 7 + i * 9 + c * 3 - (i > 4) * 0, 8 + r * 3
                    img[y:y + 3, x:x + 3] = np.array(BRASS[4 if r < 2 else 3])
    f, t = (-96, 0, 0), (96, 64, 1)
    tex = {k: v for k, v in solid((-24, 0, 0), (24, 16, 1), BLACK, 1).items()}
    tex['front'] = np.concatenate([img, np.full((h, w, 1), 1.0)], -1)
    return [part(f, t, tex)]


PROPS = {'strat': strat, 'flyingv': flyingv, 'bass': bass, 'drums': drums, 'cymbal': cymbal, 'hihat': hihat, 'stick': stick, 'amp': amp, 'lamp': lamp,
         'truss': truss, 'breaker': breaker, 'lever': lever, 'card': card, 'banner': banner}


def build_parts():
    out = []
    for i, fn in enumerate((strat, flyingv, bass, drums, amp, lamp, breaker)):
        for p in fn():
            q = dict(p)
            dx = (i - 3) * 44
            q['from'], q['to'] = (p['from'][0] + dx, *p['from'][1:]), (p['to'][0] + dx, *p['to'][1:])
            q['tr'] = [((pv[0] + dx, pv[1], pv[2]), r) for pv, r in p['tr']]
            out.append(q)
    return out
