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


def mic():
    """The mic stand: a round foot, a pole 26 px, the mic on a short boom, angled at whoever sings."""
    return [box((-3, 0, -3), (3, 1, 3), STEEL, 2), box((-0.5, 1, -0.5), (0.5, 26, 0.5), STEEL, 3), box((-0.5, 25, -0.5), (0.5, 26, 4), STEEL, 3),
            box((-1, 24.5, 3.5), (1, 27, 6), STEEL, 1), box((-1.2, 26.4, 5), (1.2, 28.4, 7), STEEL, 4)]


def table():
    """A small round bar table (14 across, 12 high): pedestal, foot, top."""
    return [box((-4, 0, -4), (4, 1, 4), OAK, 1), box((-1, 1, -1), (1, 11, 1), OAK, 2), box((-7, 11, -5), (7, 12, 5), OAK, 3, streak=3),
            box((-5, 11, -7), (5, 12, 7), OAK, 3, streak=3)]


def table_broken():
    """The same table after Helvar's arm went through it: the top in two halves on the floor, the pedestal over on its side, splinters."""
    out = [part((-7, 0, -5), (0, 1, 5), solid((-7, 0, -5), (0, 1, 5), OAK, 3, streak=3), tr=[((0, 0, 0), (0, 0, 14))]),
           part((1, 0, -5), (8, 1, 5), solid((1, 0, -5), (8, 1, 5), OAK, 2, streak=3), tr=[((1, 0, 0), (0, 25, -10))]),
           box((-1, 0, 2), (9, 2, 4), OAK, 2)]
    for x, z in ((-9, -3), (-4, 7), (6, -8), (10, 5), (2, -6)):
        out.append(box((x, 0, z), (x + 2, 0.5, z + 1), OAK, 4))
    return out


def table_long():
    """The Twilight table: 9 blocks along x, 2 deep, 18 px high (room underneath for kobolds), a cloth over it hanging 5 px."""
    out = [box((-72, 17, -16), (72, 18, 16), OAK, 3, streak=4)]
    for x in (-68, 66):
        for z in (-13, 11):
            out.append(box((x, 0, z), (x + 2, 17, z + 2), OAK, 1))
    tex = solid((-73, 13, -17), (73, 18.5, 17), PURPLE, 2)
    tex['top'] = rgb(np.full(tex['top'].shape[:2], 3), PURPLE)
    tex['bottom'] = None
    out.append(part((-73, 13, -17), (73, 18.5, 17), tex))
    return out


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


def booth():
    """The photo booth: two side panels, a roof with FOTOS on it, a starry purple backdrop at the back; open in front (+z)."""
    out = [box((-26, 0, -18), (-24, 40, 2), RED, 2), box((24, 0, -18), (26, 40, 2), RED, 2), box((-26, 40, -18), (26, 44, 2), RED, 3)]
    back = rgb(np.full((40, 48), 1), PURPLE)
    rng = np.random.default_rng(4)
    for _ in range(40):
        back[rng.integers(0, 40), rng.integers(0, 48)] = np.array(YELLOW[3])
    tex = solid((-24, 0, -18), (24, 40, -17), PURPLE, 1)
    tex['front'] = back
    out.append(part((-24, 0, -18), (24, 40, -17), tex))
    sign = rgb(np.full((4, 52), 3), RED)
    write(sign, 'FOTOS', 16, -1, YELLOW[3])
    t2 = solid((-26, 40, 1.9), (26, 44, 2.4), RED, 3)
    t2['front'] = sign
    out.append(part((-26, 40, 1.9), (26, 44, 2.4), t2))
    return out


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


def bowl():
    """The punch bowl on its table: a glass bowl of red punch, a ladle, cups round it."""
    out = table()
    out += [box((-5, 12, -5), (5, 13, 5), CLOTH, 2), box((-5, 13, -5), (5, 17, 5), CLOTH, 1), box((-4, 16, -4), (4, 16.5, 4), RED, 3),
            box((3, 16, -0.5), (4, 21, 0.5), STEEL, 3)]
    for x, z in ((-6.5, 3), (5.5, 4.5), (-6, -5)):
        out.append(box((x, 12, z), (x + 1.5, 14, z + 1.5), RED, 4))
    return out


def buffet():
    """The buffet: a long table along z (16 deep, 96 along), a white cloth, platters (the roast chicken's empty one in the middle)."""
    out = [box((-8, 13, -48), (8, 14, 48), CLOTH, 3)]
    for z in (-46, 44):
        out.append(box((-7, 0, z), (-5, 13, z + 2), OAK, 1))
        out.append(box((5, 0, z), (7, 13, z + 2), OAK, 1))
    for z, ramp in ((-34, MEAT), (-18, YELLOW), (-2, STEEL), (14, AMBER), (30, MEAT)):
        out.append(box((-5, 14, z), (5, 15, z + 8), STEEL, 4))
        if ramp is not STEEL:
            out.append(box((-3, 15, z + 1), (3, 17, z + 7), ramp, 3))
    return out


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


def glass():
    """A tumbler of something strong."""
    return [box((-1.5, 0, -1.5), (1.5, 4, 1.5), AMBER, 3), box((-1.5, 4, -1.5), (1.5, 4.2, 1.5), AMBER, 4)]


def glass_blue():
    """The tumbler in Ignis's blue soul fire, the one thing a ghost can hold: glowing, a lick of flame off its rim."""
    return [box((-1.5, 0, -1.5), (1.5, 4, 1.5), BLUE, 3, glow=True), box((-1, 4, -1), (1, 6, 1), BLUE, 4, glow=True),
            box((-0.5, 6, -0.5), (0.5, 8, 0.5), BLUE, 4, glow=True)]


def ledger():
    """Helvar's ledger, open: red leather, two pages of ruled names."""
    out = [box((-6, 0, -4), (6, 1, 4), RED, 1)]
    for side in (-1, 1):
        f, t = ((0 if side > 0 else -5.5), 1, -3.5), ((5.5 if side > 0 else 0), 1.6, 3.5)
        tex = solid(f, t, PAPER, 3)
        img = tex['top'].copy()
        img[::2, 1:-1] = np.array(PAPER[1])
        tex['top'] = img
        out.append(part(f, t, tex))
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


def tankard():
    """The Enforcer's tankard: wooden staves, iron hoops, a head of foam."""
    return [box((-2.5, 0, -2.5), (2.5, 6, 2.5), OAK, 3, streak=2), box((-2.6, 1, -2.6), (2.6, 2, 2.6), STEEL, 2),
            box((-2.6, 4, -2.6), (2.6, 5, 2.6), STEEL, 2), box((-2.5, 6, -2.5), (2.5, 7.5, 2.5), FOAM, 3), box((2.5, 2, -0.5), (4.5, 5, 0.5), OAK, 2)]


def bandonly():
    """The sign over the backstage door: BAND ONLY, white on red, a brass frame."""
    w, h = 40, 9
    img = rgb(np.full((h, w), 2), RED)
    img[0, :] = img[-1, :] = img[:, 0] = img[:, -1] = np.array(YELLOW[2])
    write(img, 'BAND ONLY', 3, 2, CLOTH[4])
    tex = solid((-w / 2, 0, 0), (w / 2, h, 1), RED, 2)
    tex['front'] = img
    return [part((-w / 2, 0, 0), (w / 2, h, 1), tex)]


def stool():
    """A bar stool: four dark legs, a ring to rest the feet on, a round red seat (its top 9 px up)."""
    legs = [box((x - 0.5, 0, z - 0.5), (x + 0.5, 8, z + 0.5), OAK, 1) for x in (-3, 3) for z in (-3, 3)]
    ring = [box((-3.5, 3, -3.5), (3.5, 3.6, -2.5), STEEL, 2), box((-3.5, 3, 2.5), (3.5, 3.6, 3.5), STEEL, 2),
            box((-3.5, 3, -2.5), (-2.5, 3.6, 2.5), STEEL, 2), box((2.5, 3, -2.5), (3.5, 3.6, 2.5), STEEL, 2)]
    return legs + ring + [box((-4, 8, -4), (4, 9, 4), RED, 2), box((-3.5, 8.5, -4.5), (3.5, 9, 4.5), RED, 3), box((-4.5, 8.5, -3.5), (4.5, 9, 3.5), RED, 3)]


PROPS = {'mic': mic, 'table': table, 'table_broken': table_broken, 'table_long': table_long, 'reserved': reserved, 'booth': booth,
         'strip': strip, 'bowl': bowl, 'buffet': buffet, 'broom': broom, 'jarrito': jarrito, 'shards': shards, 'glass': glass,
         'glass_blue': glass_blue, 'ledger': ledger, 'cloak': cloak, 'skewer': skewer, 'cork': cork, 'earmuffs': earmuffs, 'dust': dust,
         'tankard': tankard, 'bandonly': bandonly, 'stool': stool}


def build_parts():
    out = []
    for i, fn in enumerate((mic, table, table_broken, bowl, booth, jarrito, glass_blue, ledger, tankard, bandonly, dust)):
        dx = (i - 5) * 40
        for p in fn():
            q = dict(p)
            q['from'] = (p['from'][0] + dx, p['from'][1], p['from'][2])
            q['to'] = (p['to'][0] + dx, p['to'][1], p['to'][2])
            q['tr'] = [((pv[0] + dx, pv[1], pv[2]), r) for pv, r in p['tr']]
            out.append(q)
    return out
