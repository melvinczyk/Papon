"""His ofrenda (3dixel): the altar the town built against the Taco Truck's shutters. Three tiers under cloths (purple, marigold
orange, white lace), lace fringes hanging off each front, a marigold arch over it all, a string of papel picado across the arch,
pillar candles at the tier corners (the flames drawn unlit), two sugar skulls, marigold petals scattered on the bottom step.
One pixel per unit; 16 units = a block. Its back is z 0 (the shutters), its front +z, centred on x 0.

Where the scene sets things on it (OfrendaScene keeps these in step): SPOTS.

  python ~/.claude/skills/3dixel/core/render.py tools/finale_props/altar/src --out tools/finale_props/altar --name vN
"""
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.expanduser('~'), '.claude/skills/3dixel/core'))
from kit import FACES, face_size, hexc, part  # noqa: E402


def pal(*h):
    return [hexc(x) for x in h]


PURPLE = pal('#1c1030', '#2e1844', '#46225c', '#5e2e74', '#7a3e8c', '#9a56a4', '#b878bc')
ORANGE = pal('#4a1a0c', '#7a2a0e', '#a8400e', '#d05e12', '#ec8420', '#f8ac3c', '#fcd070')
WHITE = pal('#5c5e72', '#8a8c9c', '#b4b4be', '#d6d4d6', '#ebe8e4', '#f8f6f0')
MARIGOLD = pal('#3a1606', '#6e2a08', '#a8440c', '#d86a10', '#f49420', '#fcc040', '#fde488')
LEAF = pal('#0e2410', '#1a3a18', '#2a5624')
WAX = pal('#6a5a4c', '#a89478', '#d8c8a8', '#efe4cc', '#fbf6e8')
FLAME = pal('#a83010', '#f07018', '#fcb830', '#fff0a0', '#ffffff')
BONE = pal('#6a6878', '#a4a2b0', '#d2d0d8', '#ecebf0', '#fdfcff')
PICADO = [pal('#7a1a4a', '#d03a7c', '#f47aac'), pal('#8a3a06', '#e8780e', '#fcb050'), pal('#3a1a6a', '#7a44c0', '#a884e8'),
          pal('#0e4a2a', '#22a05a', '#6ad890'), pal('#0e2e6a', '#2a6ad0', '#78a8f4'), pal('#7a6406', '#e8c418', '#fce878')]
STRING = pal('#2a2420', '#4a4038')

LIGHT = {'top': 1, 'front': 0, 'left': 0, 'right': -1, 'back': -1, 'bottom': -2}

# tiers: (half width, top y, depth from the shutters)
TIERS = [(24, 6, 18), (18, 12, 12), (11, 18, 6)]
CLOTHS = [PURPLE, ORANGE, WHITE]
# where the scene puts things (x, y on top of, z): the photo, the toque, the mustache, the plate, a mourner's marigold
SPOTS = {'photo': (0, 18, 3), 'toque': (-7, 12, 8), 'mustache': (7, 12, 8), 'plate': (0, 6, 13), 'flower': (-10, 6, 14),
         'ticket': (3, 18, 5.9)}


def rgb(idx, ramp):
    return np.array(ramp)[np.clip(idx, 0, len(ramp) - 1)]


def cloth_tex(f, t, ramp, seed, petals=False):
    """A cloth over a tier: the top with an embroidered border (a row of light stitches one in), the sides falling in folds
    (lit and shaded columns, wider apart toward the bottom), petals scattered on the bottom step."""
    out = {}
    rng = np.random.default_rng(seed)
    for face in FACES:
        h, w = face_size(f, t, face)
        base = 4 + LIGHT[face]
        idx = np.full((h, w), base)
        if face in ('front', 'left', 'right', 'back'):
            for c in range(w):
                k = (c + seed) % 4
                idx[:, c] += 1 if k == 0 else (-1 if k == 2 else 0)
            idx[-1, :] -= 1
            idx[0, :] += 1
            if h >= 4:
                idx[1, ::2] = base + 2
        elif face == 'top':
            idx[1, 1:-1] = idx[-2, 1:-1] = base + 1
            idx[1:-1, 1] = idx[1:-1, -2] = base + 1
            idx[2:-2:3, 2] = base + 2
        img = rgb(idx, ramp)
        if face == 'top' and petals:
            for _ in range(w * h // 9):
                y, x = rng.integers(2, h - 2), rng.integers(2, w - 2)
                img[y, x] = MARIGOLD[rng.integers(3, 6)]
        out[face] = img
    return out


def fringe_card(w, ramp, h=3):
    """Lace hanging off a tier's front edge: scallops, a hole in each, a light top row."""
    a = np.ones((h, w))
    idx = np.full((h, w), 4)
    idx[0, :] = 5
    for c in range(w):
        k = c % 4
        if k == 0 and h >= 3:
            a[h - 1, c] = 0
        if k == 2:
            a[1, c] = 0
        idx[h - 1, c] = 3
    img = np.zeros((h, w, 4))
    img[..., :3] = rgb(idx, ramp)
    img[..., 3] = a
    return img


def marigold_tex(f, t, seed):
    """A rope of marigolds: round heads packed along it, each lit on top with a dark heart, dark leaves in the gaps."""
    out = {}
    rng = np.random.default_rng(seed)
    for face in FACES:
        h, w = face_size(f, t, face)
        idx = np.full((h, w), 4 + LIGHT[face])
        img = rgb(idx, MARIGOLD)
        for y in range(h):
            for x in range(w):
                k = (x * 2 + y * 3 + seed) % 5
                if k == 0:
                    img[y, x] = MARIGOLD[2 + LIGHT[face] // 2]
                elif k == 3:
                    img[y, x] = MARIGOLD[min(6, 5 + LIGHT[face])]
                elif k == 4 and rng.random() < 0.3:
                    img[y, x] = LEAF[1]
        out[face] = img
    return out


def rod(p0, p1, th, tex_fn, seed):
    """A box of thickness th from p0 to p1 in the xy plane (the arch's segments)."""
    (x0, y0), (x1, y1) = p0, p1
    L = math.hypot(x1 - x0, y1 - y0)
    L = math.ceil(L - 1e-4)
    ang = math.degrees(math.atan2(y1 - y0, x1 - x0))
    f, t = (x0, y0 - th / 2, 1), (x0 + L, y0 + th / 2, 1 + th)
    return part(f, t, tex_fn(f, t, seed), [((x0, y0, 1 + th / 2), (0, 0, ang))])


def picado_card(colors, seed):
    """One flag of papel picado, 5 x 6: a solid top hem, a cut skull and diamonds, a scalloped bottom."""
    w, h = 5, 6
    a = np.ones((h, w))
    cut = ['.....', '.#.#.', '..#..', '.###.', '#.#.#', '.#.#.']
    for r, row in enumerate(cut):
        for c, ch in enumerate(row):
            if ch == '#' and r > 0:
                a[r, c] = 0
    a[h - 1, 0] = a[h - 1, w - 1] = 0
    idx = np.full((h, w), 1)
    idx[0, :] = 2
    idx[:, 0] = np.maximum(idx[:, 0], 1)
    img = np.zeros((h, w, 4))
    img[..., :3] = rgb(idx, colors)
    img[..., 3] = a
    return img


def wax_tex(f, t, flame=False):
    out = {}
    for face in FACES:
        h, w = face_size(f, t, face)
        idx = np.full((h, w), 3 + LIGHT[face])
        if face not in ('top', 'bottom'):
            idx[0, :] += 1
            idx[1:, 0] += 1
            if h >= 4:
                idx[2::3, w // 2] -= 1          # drips
        out[face] = rgb(idx, WAX)
    return out


def flame_card():
    """A candle flame, 2 x 3, drawn unlit: white heart, yellow, an orange tip."""
    img = np.zeros((3, 2, 4))
    img[0, :, :3] = [FLAME[1], FLAME[2]]
    img[1, :, :3] = [FLAME[2], FLAME[3]]
    img[2, :, :3] = [FLAME[3], FLAME[4]]
    img[..., 3] = 2.0
    img[0, 0, 3] = 0
    return img


def candle(x, y, z, hgt):
    parts = []
    f, t = (x - 1, y, z - 1), (x + 1, y + hgt, z + 1)
    parts.append(part(f, t, wax_tex(f, t)))
    fc = flame_card()
    for rot in (0, 90):
        p = part((x - 1, y + hgt, z), (x + 1, y + hgt + 3, z), {'front': fc, 'back': fc[:, ::-1]}, [((x, y + hgt, z), (0, rot, 0))])
        p['double'] = True
        parts.append(p)
    return parts


def skull_tex(f, t, seed):
    """A sugar skull: white sugar, two flower eyes (pink, blue), a little nose, a stitched grin, icing swirls on top."""
    out = {}
    for face in FACES:
        h, w = face_size(f, t, face)
        idx = np.full((h, w), 3 + LIGHT[face])
        img = rgb(idx, BONE)
        if face == 'front' and h >= 4 and w >= 4:
            eye_a, eye_b = PICADO[seed % 6][1], PICADO[(seed + 4) % 6][1]
            img[1, 0] = eye_a
            img[1, w - 1] = eye_b
            img[2, w // 2 - (0 if w % 2 else 1)] = BONE[0]
            img[h - 1, :] = BONE[1]
            img[h - 1, ::2] = PICADO[(seed + 2) % 6][1]
        if face == 'top':
            img[h // 2, :] = PICADO[(seed + 1) % 6][2]
        out[face] = img
    return out


def build_parts():
    parts = []
    for i, ((hw, top, depth), ramp) in enumerate(zip(TIERS, CLOTHS)):
        bottom = 0 if i == 0 else TIERS[i - 1][1]
        f, t = (-hw, bottom, 0), (hw, top, depth)
        parts.append(part(f, t, cloth_tex(f, t, ramp, 3 + i, petals=(i == 0))))
        card = fringe_card(2 * hw, ramp)
        p = part((-hw, top - 3, depth + 0.5), (hw, top, depth + 0.5), {'front': card, 'back': card[:, ::-1]})
        p['double'] = True
        parts.append(p)
    # the marigold arch: two posts and a half circle of rope
    R, base_y = 22, 30
    for side in (-1, 1):
        f, t = (side * R - 1.5, 0, 1), (side * R + 1.5, base_y, 4)
        parts.append(part(f, t, marigold_tex(f, t, 9 + side)))
    n = 8
    pts = [(R * math.cos(math.pi * k / n), base_y + R * math.sin(math.pi * k / n)) for k in range(n + 1)]
    for k in range(n):
        parts.append(rod(pts[k], pts[k + 1], 3, marigold_tex, 20 + k))
    # papel picado: a string across the arch, six flags hanging from it
    sy = base_y + 9
    f, t = (-18, sy, 2), (18, sy + 1, 3)
    parts.append(part(f, t, {face: rgb(np.full(face_size(f, t, face), 1), STRING) for face in FACES}))
    for k in range(6):
        x = -16 + k * 6.2
        x = round(x)
        card = picado_card(PICADO[k], k)
        p = part((x, sy - 6, 2.5), (x + 5, sy, 2.5), {'front': card, 'back': card[:, ::-1]},
                 [((x + 2.5, sy, 2.5), (0, 0, (k % 3 - 1) * 4))])
        p['double'] = True
        parts.append(p)
    # candles at the tier corners, tallest at the top
    for (hw, top, depth), hgt in zip(TIERS, (8, 6, 5)):
        for side in (-1, 1):
            parts += candle(side * (hw - 2), top, depth - 2, hgt)
    # two sugar skulls on the middle step, either side of the photo's tier
    for side, seed in ((-1, 1), (1, 4)):
        f, t = (side * 14 - 2, 12, 7), (side * 14 + 2, 16, 10)
        parts.append(part(f, t, skull_tex(f, t, seed)))
    return parts
PROPS = {'altar': build_parts}
