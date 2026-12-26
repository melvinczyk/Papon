"""The fight's own props, scene 4 (boss/GodScene, client/GodFx): the tumbleweed that crosses his spotlight and the bumper the old van leaves behind. One texel is a
sixteenth of a block, as everything of the finale's (tools/finale_props/pix.py). Built by tools/gen_god_props.py."""
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'finale_props'))
from pix import Pix, box, cut  # noqa: E402

N = 15


def tangle(seed):
    """A round scribble of dry stalks, one texel wide and corner to corner: rings that miss closing, spokes that hook back, lit from above."""
    r, p, m = np.random.default_rng(seed), Pix(N, N), (N - 1) / 2
    def dot(x, y, d=0):
        xi, yi = int(round(x)), int(round(y))
        far = math.hypot(xi - m, yi - m)
        if far > m + 0.3:
            return
        up = 2.6 - (yi - m) / m * 1.3 - far * 0.05 + d
        p.put(xi, yi, 'straw', float(np.clip(round(up), 0, 4)))
    for k, rad in enumerate((6.9, 5.4, 3.6, 1.9)):
        a0, turn = r.uniform(0, 6.28), 6.28 * r.uniform(0.8, 0.97)
        for i in range(int(rad * 14)):
            a = a0 + turn * i / (rad * 14)
            wob = rad + 0.55 * math.sin(a * (3 + k) + seed) - 0.3
            dot(m + math.cos(a) * wob, m + math.sin(a) * wob, 0 if k % 2 else 1)
    for k in range(6):
        a, x, y = k * 1.05 + r.uniform(-.2, .2), m, m
        for i in range(8):
            a += r.uniform(-.28, .34)
            x, y = x + math.cos(a), y + math.sin(a)
            dot(x, y, -1)
    return p


def tumbleweed():
    """Six cards of it through one middle, so it is a ball from anywhere; its middle is the origin."""
    out = []
    for i, tr in enumerate(((), ((0, 0, 0), (0, 90, 0)), ((0, 0, 0), (90, 0, 0)), ((0, 0, 0), (0, 45, 0)), ((0, 0, 0), (0, -45, 0)), ((0, 0, 0), (45, 0, 0)))):
        out += cut(tangle(11 + i), -N / 2, N / 2, -0.5, 0.5, tr=[tr] if tr else (), edge=(0, -1, 0, -1))
    return out


BLUE = ['#141c34', '#1f2c50', '#2b3f70', '#3a5590', '#5673ad', '#86a0cb']


def bumper():
    """The old van's front bumper: faded blue over black plastic, a corner scraped to the primer, a plate hanging by a screw, tape where it was put back the last time."""
    import pix
    if 'van' not in pix.RAMPS:
        pix.RAMPS['van'] = BLUE
        pix.PAL['van'] = np.array([pix.hexc(h) for h in BLUE])
        pix.KEYS.append('van')
    w, h = 30, 5
    f = Pix(w, h, 'van', 3)
    for x in range(w):
        for y in range(h):
            f.put(x, y, 'van', (5, 4, 3, 3, 1)[y] - (1 if (x * 7 + y * 3) % 11 == 0 else 0))
            if y == 3 and 6 <= x < 24:
                f.put(x, y, 'black2', 3 if x % 3 else 2)                        # the intake
            if y == 4:
                f.put(x, y, 'black2', 4 if x % 5 == 0 else 3)
    for x, y in ((0, 0), (1, 0), (2, 0), (0, 1), (1, 1), (0, 2), (3, 0), (1, 2)):
        f.put(x, y, 'steel', 3 if (x + y) % 2 else 2)                             # to the primer
    for x, y in ((17, 0), (18, 1), (18, 2), (19, 2)):
        f.put(x, y, 'black2', 1)                                                  # the crack
    for y in range(5):
        for x in (24, 25, 26):
            f.put(x, y, 'steel', 5 - (y > 2) - (x == 26))                         # tape
    top = Pix(w, 3, 'van', 4)
    for x in range(w):
        top.put(x, 0, 'van', 5 if x % 7 else 4)
        if 24 <= x < 27:
            for y in range(3):
                top.put(x, y, 'steel', 5)
    back = Pix(w, h, 'black2', 2)
    for x in range(0, w, 4):
        for y in range(h):
            back.put(x, y, 'black2', 4)                                           # its ribs
    out = [box((-15, 0, -1.5), (15, 5, 1.5), {'front': f, 'back': back, 'top': top, 'bottom': Pix(w, 3, 'black2', 1), 'left': Pix(3, h, 'van', 2), 'right': Pix(3, h, 'van', 2)})]
    side = Pix(5, h, 'van', 3)
    for x in range(5):
        for y in range(h):
            side.put(x, y, 'van', (4, 4, 3, 2, 1)[y] - (x > 3))
    for s in (1, -1):
        out.append(box((15 if s > 0 else -20, 0, -1.4), (20 if s > 0 else -15, 5, 1.4), {'front': side, 'back': Pix(5, h, 'black2', 2), 'top': Pix(5, 3, 'van', 4), 'bottom': Pix(5, 3, 'black2', 1), 'side': Pix(3, h, 'van', 2)},
                       tr=[((15 * s, 0, 0), (0, -38 * s, 0))]))
    plate = Pix.art(['wwwwwww', 'wrwrrwr', 'wwwwwww'], {'w': ('cream', 4), 'r': ('red', 2)})
    out.append(box((-4, 0.5, -2.2), (3, 3.5, -1.5), {'front': plate, 'back': Pix(7, 3, 'steel', 2), 'side': Pix(1, 3, 'steel', 3), 'ends': Pix(7, 1, 'steel', 3)}, tr=[((-4, 3.5, -2), (0, 0, -9))]))
    return out


PROPS = {'god_tumbleweed': tumbleweed, 'god_bumper': bumper}
