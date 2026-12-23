"""The FINALE ticket (3dixel): a gold admission ticket, a little curled from the fall, four texture pixels per unit (it is seen
up close: the insert shot reads it). 15 x 6 units, one pixel thick, in three panels bent along its length.

  python ~/.claude/skills/3dixel/core/render.py tools/finale_props/ticket/src --out tools/finale_props/ticket --name vN
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.expanduser('~'), '.claude/skills/3dixel/core'))
from kit import hexc, part  # noqa: E402

D = 4                       # texture pixels per unit
L, H, T = 15, 6, 0.25       # length, height, thickness (one pixel)
GOLD = [hexc(h) for h in ('#4a2a14', '#7a4a1c', '#a86e24', '#d4982e', '#eec050', '#fadc84', '#fff2c0')]
INK = hexc('#3a160e')

# a 5 x 7 pixel font, just the letters it needs
FONT = {
    'F': ['#####', '#....', '#....', '####.', '#....', '#....', '#....'],
    'I': ['#####', '..#..', '..#..', '..#..', '..#..', '..#..', '#####'],
    'N': ['#...#', '##..#', '#.#.#', '#.#.#', '#..##', '#...#', '#...#'],
    'A': ['.###.', '#...#', '#...#', '#####', '#...#', '#...#', '#...#'],
    'L': ['#....', '#....', '#....', '#....', '#....', '#....', '#####'],
    'E': ['#####', '#....', '#....', '####.', '#....', '#....', '#####'],
}


def face_art():
    """The whole front, 48 x 24: a gold card lit from the top left with a diagonal sheen, a double rule border, a perforated
    stub on the right with a star, FINALE across the middle in dark ink with a darker drop shadow under each letter."""
    w, h = L * D, H * D
    yy, xx = np.mgrid[0:h, 0:w]
    v = 0.72 - 0.35 * yy / h - 0.2 * xx / w
    sheen = np.abs((xx + yy * 1.4) - w * 0.42) < 3
    idx = np.clip(np.round(v * 5).astype(int) + 1, 2, 5)
    idx[sheen] += 1
    rgb = np.array(GOLD)[idx]
    # the borders: an outer dark rule, a light one inside it, an inner ink rule
    for k, tone in ((0, 1), (1, 5)):
        rgb[k, k:w - k] = rgb[h - 1 - k, k:w - k] = GOLD[tone]
        rgb[k:h - k, k] = rgb[k:h - k, w - 1 - k] = GOLD[tone]
    rgb[3, 3:w - 3] = rgb[h - 4, 3:w - 3] = INK
    rgb[3:h - 3, 3] = rgb[3:h - 3, w - 4] = INK
    # the stub: perforations and a star
    stub = w - 11
    for y in range(2, h - 2, 2):
        rgb[y, stub] = GOLD[1]
    star = ['..#..', '..#..', '#####', '.###.', '.#.#.']
    for r, row in enumerate(star):
        for c, ch in enumerate(row):
            if ch == '#':
                rgb[h // 2 - 2 + r, stub + 2 + c] = INK
    # FINALE
    text = 'FINALE'
    tw = len(text) * 6 - 1
    x0, y0 = 3 + (stub - 3 - tw) // 2, (h - 7) // 2
    for i, ch in enumerate(text):
        for r, row in enumerate(FONT[ch]):
            for c, px in enumerate(row):
                if px == '#':
                    rgb[y0 + r, x0 + i * 6 + c] = INK
                    if r == 6 or FONT[ch][r + 1][c] == '.':
                        rgb[y0 + r + 1, x0 + i * 6 + c + 1] = GOLD[2]
    return rgb


def back_art():
    """The back: plain card, lighter, a faded stamp."""
    w, h = L * D, H * D
    yy, xx = np.mgrid[0:h, 0:w]
    idx = np.clip(np.round(3.4 - 1.4 * yy / h + ((xx // 3 + yy // 3) % 2) * 0.4).astype(int), 2, 4)
    rgb = np.array(GOLD)[idx]
    cy, cx = h // 2, w // 3
    ring = np.abs(np.hypot(yy - cy, xx - cx) - 6) < 0.7
    rgb[ring] = GOLD[2]
    return rgb


def edge(n_long, n_short):
    return np.array(GOLD)[np.full((n_short, n_long), 2)]


PANELS = 3
CURL = (8, 0, -10)          # each panel's turn about its left edge (degrees about y), relative to the one before


def build_parts():
    front, back = face_art(), back_art()
    pw = L // PANELS
    parts = []
    tr = []
    x = 0.0
    for k in range(PANELS):
        f, t = (x, 0, -T / 2), (x + pw, H, T / 2)
        tr = [((x, 0, 0), (0, CURL[k], 0))] + tr
        sl = slice(k * pw * D, (k + 1) * pw * D)
        tex = {'front': front[:, sl], 'back': back[:, ::-1][:, (PANELS - 1 - k) * pw * D:(PANELS - k) * pw * D],
               'top': edge(pw * D, 1), 'bottom': edge(pw * D, 1)}
        if k == 0:
            tex['left'] = edge(1, H * D)
        if k == PANELS - 1:
            tex['right'] = edge(1, H * D)
        parts.append(part(f, t, tex, list(tr)))
        x += pw
    # centred on the origin, standing on y 0
    for p in parts:
        p['from'] = (p['from'][0] - L / 2, p['from'][1], p['from'][2])
        p['to'] = (p['to'][0] - L / 2, p['to'][1], p['to'][2])
        p['tr'] = [((pv[0] - L / 2, pv[1], pv[2]), r) for pv, r in p['tr']]
    return parts
PROPS = {'ticket': build_parts}
