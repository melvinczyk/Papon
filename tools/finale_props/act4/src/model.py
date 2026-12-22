"""Act IV's props (3dixel), the party (docs/FINALE.md §9; placed by finale/Room.props): the mic stand, the small round tables (and one
broken in two by the arm wrestle), the Twilight table and its RESERVED card, the photo booth and its strip of photos, the punch bowl, the
buffet, the limbo broom, the drinks (a yellow Jarrito and its shards, a tumbler, the tumbler in Ignis's blue soul fire), Helvar's
ledger, the cloak he gives away, a skewer, a cork, the Warden's earmuffs, Paimon's gem dust, a tankard, the BAND ONLY sign. One pixel
per unit; each stands on y 0 with its front toward +z. PROPS = one build function each.

  python ~/.claude/skills/3dixel/core/render.py tools/finale_props/act4/src --out tools/finale_props/act4 --name vN
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.expanduser('~'), '.claude/skills/3dixel/core'))
from kit import FACES, face_size, hexc, part  # noqa: E402


def pal(*h):
    return [hexc(x) for x in h]


OAK = pal('#22140c', '#341e12', '#4a2c18', '#5e3a20', '#744a2a')
STEEL = pal('#1c1c22', '#33343c', '#55575f', '#7c7f88', '#b4b7bf')
CLOTH = pal('#8a8a98', '#b4b4c2', '#d8d8e2', '#eeeef4', '#ffffff')
PURPLE = pal('#2a1840', '#3e2460', '#583486', '#7448aa', '#9a6cd0')
RED = pal('#3a060c', '#5e0c16', '#861624', '#a82434', '#c84050')
YELLOW = pal('#7a5200', '#b88000', '#e8b010', '#ffd840', '#fff0a0')
AMBER = pal('#4a2008', '#7a3a10', '#a85a1c', '#d08030', '#f0b060')
BLUE = pal('#0c2a6a', '#1c4cb0', '#2e78f0', '#58b8ff', '#b4ecff')
PAPER = pal('#8a7a5a', '#b8a882', '#ddd0aa', '#f0e6c8', '#fffaf0')
TEAL = pal('#0a3a38', '#127068', '#20a898', '#50dcc8', '#b0fff0')
SLATE = pal('#141824', '#1e2436', '#2c344c', '#3e4864', '#58648a')
FOAM = pal('#c8c0a8', '#e0d8c0', '#f4eedc', '#ffffff', '#ffffff')
MEAT = pal('#3a1408', '#5e2410', '#84381a', '#a8542a', '#c87440')
LIGHT = {'top': 1, 'front': 0, 'left': 0, 'right': -1, 'back': -1, 'bottom': -2}


def rgb(idx, ramp):
    return np.array(ramp)[np.clip(idx, 0, len(ramp) - 1)]


def solid(f, t, ramp, base, streak=0, glow=False):
    out = {}
    for face in FACES:
        h, w = face_size(f, t, face)
        idx = np.full((h, w), base + (0 if glow else LIGHT[face]))
        if streak and face not in ('top', 'bottom'):
            idx[:, ::streak] += 1
        img = rgb(idx, ramp)
        if glow:
            img = np.concatenate([img, np.full(img.shape[:2] + (1,), 2.0)], -1)
        out[face] = img
    return out


def box(f, t, ramp, base, **k):
    return part(f, t, solid(f, t, ramp, base, **k))


FONT = {'A': ['.#.', '#.#', '###', '#.#', '#.#'], 'B': ['##.', '#.#', '##.', '#.#', '##.'], 'D': ['##.', '#.#', '#.#', '#.#', '##.'],
        'E': ['###', '#..', '##.', '#..', '###'], 'F': ['###', '#..', '##.', '#..', '#..'], 'G': ['.##', '#..', '#.#', '#.#', '.##'],
        'H': ['#.#', '#.#', '###', '#.#', '#.#'], 'I': ['###', '.#.', '.#.', '.#.', '###'], 'L': ['#..', '#..', '#..', '#..', '###'],
        'N': ['#.#', '###', '###', '#.#', '#.#'], 'O': ['.#.', '#.#', '#.#', '#.#', '.#.'], 'R': ['##.', '#.#', '##.', '#.#', '#.#'],
        'S': ['.##', '#..', '.#.', '..#', '##.'], 'T': ['###', '.#.', '.#.', '.#.', '.#.'], 'V': ['#.#', '#.#', '#.#', '#.#', '.#.'],
        'W': ['#.#', '#.#', '###', '###', '#.#'], 'Y': ['#.#', '#.#', '.#.', '.#.', '.#.'], 'P': ['##.', '#.#', '##.', '#..', '#..'],
        'C': ['.##', '#..', '#..', '#..', '.##'], 'U': ['#.#', '#.#', '#.#', '#.#', '###'], ':': ['...', '.#.', '...', '.#.', '...'],
        ' ': ['...', '...', '...', '...', '...']}


def write(img, text, x, y, color):
    """Pixel letters (3 x 5, a column apart) into an image, rows from the top."""
    for i, ch in enumerate(text):
        g = FONT[ch]
        for r in range(5):
            for c in range(3):
                if g[r][c] == '#' and 0 <= y + r < img.shape[0] and 0 <= x + i * 4 + c < img.shape[1]:
                    img[y + r, x + i * 4 + c, :3] = color


def reserved():
    """The card on the Twilight table: RESERVED / TWILIGHT FOREST, in a faded font, on a little stand."""
    w, h = 64, 17
    img = rgb(np.full((h, w), 3), PAPER)
    img[0, :] = img[-1, :] = img[:, 0] = img[:, -1] = np.array(PAPER[1])
    write(img, 'RESERVED', 16, 2, PAPER[0])
    write(img, 'TWILIGHT FOREST', 2, 10, np.array(PURPLE[2]))
    tex = solid((-w / 2, 0, -1), (w / 2, h, 0), PAPER, 2)
    tex['front'] = img
    tex['back'] = img[:, ::-1]
    return [part((-w / 2, 0, -1), (w / 2, h, 0), tex, tr=[((0, 0, 0), (-12, 0, 0))])]


def strip():
    """The strip of photos out of the booth: white, four frames down it (him in every one, as a gold grin)."""
    img = rgb(np.full((18, 5), 4), CLOTH)
    for i in range(4):
        img[1 + i * 4:4 + i * 4, 1:4] = np.array(PURPLE[2])
        img[2 + i * 4, 2] = np.array(YELLOW[3])
    tex = solid((-2.5, 0, 0), (2.5, 18, 0.2), CLOTH, 3)
    tex['front'] = img
    tex['back'] = img[:, ::-1]
    return [part((-2.5, 0, 0), (2.5, 18, 0.2), tex)]


def broom():
    """The limbo broom: a handle 56 px along x, bristles at one end."""
    return [box((-28, -0.5, -0.5), (24, 0.5, 0.5), OAK, 3), box((24, -2, -1.5), (31, 2, 1.5), YELLOW, 1)]


def jarrito():
    """A yellow Jarrito: a ribbed glass bottle, a cap."""
    return [box((-1.5, 0, -1.5), (1.5, 6, 1.5), YELLOW, 3, streak=2), box((-1, 6, -1), (1, 8, 1), YELLOW, 4), box((-1, 8, -1), (1, 9, 1), STEEL, 3)]


def shards():
    """The Jarrito after it hit the floor: a yellow puddle, bits of glass."""
    out = [box((-5, 0, -4), (5, 0.2, 4), YELLOW, 2)]
    for x, z in ((-3, -2), (2, 1), (-1, 3), (4, -3), (0, -1)):
        out.append(box((x, 0.2, z), (x + 1, 0.8, z + 1), YELLOW, 4))
    return out


def cloak():
    """Helvar's cloak round Maledictus's shoulders: a collar, a drape down his back (hangs from y 0 down)."""
    return [box((-9, -2, -5), (9, 0, 5), SLATE, 3), box((-9, -22, -6), (9, -2, -4), SLATE, 2, streak=3)]


def skewer():
    """A skewer of meat off the Monstrosity's back: a stick 14 along x, three chunks."""
    out = [box((-7, -0.25, -0.25), (7, 0.25, 0.25), OAK, 4)]
    for x in (-4, -1, 2):
        out.append(box((x, -1, -1), (x + 2, 1, 1), MEAT, 3))
    return out


def cork():
    return [box((-1, 0, -1), (1, 2, 1), AMBER, 3)]


def earmuffs():
    """The Warden's earmuffs (a band over its head, two pink pads), 18 across."""
    pink = pal('#6a1a3a', '#a02a5a', '#d84a86', '#f07ab0', '#ffb4d8')
    return [box((-8, 8, -1), (8, 9, 1), STEEL, 3), box((-9, 0, -3), (-7, 8, 3), pink, 3), box((7, 0, -3), (9, 8, 3), pink, 3)]


def dust():
    """Paimon, broken: a drift of gem dust on the floor, glittering."""
    out = [box((-12, 0, -9), (12, 1, 9), TEAL, 1), box((-7, 1, -5), (8, 2, 6), TEAL, 2)]
    for x, z in ((-9, -6), (-3, 4), (5, -3), (9, 6), (0, -7), (-6, 7)):
        out.append(box((x, 1, z), (x + 1, 2, z + 1), TEAL, 4, glow=True))
    return out


PROPS = {'reserved': reserved, 
         'strip': strip, 'broom': broom, 'jarrito': jarrito, 'shards': shards, 
         'cloak': cloak, 'skewer': skewer, 'cork': cork, 'earmuffs': earmuffs, 'dust': dust,
         }


def build_parts():
    out = []
    for i, fn in enumerate((jarrito, broom, skewer, cork, dust)):
        dx = (i - 5) * 40
        for p in fn():
            q = dict(p)
            q['from'] = (p['from'][0] + dx, p['from'][1], p['from'][2])
            q['to'] = (p['to'][0] + dx, p['to'][1], p['to'][2])
            q['tr'] = [((pv[0] + dx, pv[1], pv[2]), r) for pv, r in p['tr']]
            out.append(q)
    return out
