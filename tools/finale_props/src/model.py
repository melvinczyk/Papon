"""The finale's ofrenda props (3dixel): his framed photo, the toque and the fake mustache he tore off in the unmasking, and a
plate of three tacos a mourner leaves him. 16 units = a block, one texture pixel per unit (the photo inside the frame is a print
at sixteen pixels per unit: src/portrait.py).

  python ~/.claude/skills/3dixel/core/render.py tools/finale_props/src --out tools/finale_props --name vN
PROPS maps each prop to its own build function (tools/gen_finale_props.py exports them one geo model each).
"""
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.join(os.path.expanduser('~'), '.claude/skills/3dixel/core'))
from kit import FACES, face_size, hexc, part  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
RNG = np.random.default_rng


def pal(*hexes):
    return [hexc(h) for h in hexes]


# ramps, dark to light, hue shifted (shadows cool, lights warm)
WOOD = pal('#1c1220', '#2c1a22', '#3f2424', '#563126', '#6e4128', '#8a5630', '#a8703c')
GOLD = pal('#3a2418', '#6a4020', '#9c6424', '#c98e2c', '#e8b848', '#f8dc84')
LINEN = pal('#6e7084', '#9a9cac', '#bfbec6', '#dcd8d4', '#eeeae2', '#fbf8f0')
HAIR = pal('#0c0a12', '#1a141c', '#2a1e22', '#3e2c2c', '#5a4040', '#765450')
CLAY = pal('#3a1c1a', '#5c2a20', '#843c26', '#a8522e', '#c46e3c', '#dc9258')
CREAM = pal('#8a7a68', '#b8a68a', '#dccaa4', '#f0e4c4')
TALAVERA = pal('#141c4a', '#203476', '#2e52a4', '#5a82c8')
SHELL = pal('#6a3c18', '#9c6224', '#c98e34', '#e4b450', '#f4d47c', '#fcecac')
MEAT = pal('#2a1410', '#4a2016', '#6c301c', '#8e4626')
LEAF = pal('#14361c', '#22562a', '#3a7a34', '#62a044', '#94c45a')
CHEESE = pal('#c8a030', '#f0d060', '#fcec9c')
ONION = pal('#c8c4d4', '#ecebf4')
SALSA = pal('#6a1414', '#a82420', '#d8402c')
MARIGOLD = pal('#7a2a08', '#b84810', '#e87414', '#f8a428', '#fcd060')
STEM = pal('#1c3418', '#2e5424', '#4a7a30')

LIGHT_K = {'top': 1, 'front': 0, 'left': 0, 'right': -1, 'back': -1, 'bottom': -2}


def img(idx, ramp):
    idx = np.clip(idx, 0, len(ramp) - 1)
    return np.array(ramp)[idx]


def rgba(idx, ramp, alpha):
    out = np.zeros(idx.shape + (4,))
    out[..., :3] = img(idx, ramp)
    out[..., 3] = alpha
    return out


def lit(f, t, face, base, ramp, density=1, fall=1):
    """Index field for one face: the face's light step, darker toward the bottom on the sides."""
    h, w = face_size(f, t, face, density)
    idx = np.full((h, w), base + LIGHT_K[face])
    if face not in ('top', 'bottom') and h > 2:
        idx -= np.round(np.linspace(0, fall, h)).astype(int)[:, None]
    return idx


# ---------------------------------------------------------------- the frame
def grain_tex(f, t, seed, base=4):
    """Carved dark wood: grain running along the rail, a lit bevel on the top and left edges, a groove one in."""
    out = {}
    rng = RNG(seed)
    for face in FACES:
        idx = lit(f, t, face, base, WOOD)
        h, w = idx.shape
        long_rows = w >= h
        n = h if long_rows else w
        for k in range(n):
            phase = rng.integers(0, 5)
            for j in range(w if long_rows else h):
                if (j + phase) % 5 == 0 or (j + phase) % 7 == 0:
                    if long_rows:
                        idx[k, j] -= 1
                    else:
                        idx[j, k] -= 1
        if face == 'front' and h >= 3 and w >= 3:
            idx[0, :] += 1
            idx[:, 0] += 1
            idx[-1, :] -= 1
            idx[:, -1] -= 1
            if h >= 5 and w >= 5:
                idx[1, 1:-1] -= 1 if long_rows else 0
                idx[-2, 1:-1] -= 1 if long_rows else 0
        out[face] = img(idx, WOOD)
    return out


def gilt_tex(f, t, seed):
    """The inner gilt bead round the photo: gold, lit top-left, a dark seam every other unit."""
    out = {}
    for face in FACES:
        idx = lit(f, t, face, 3, GOLD)
        h, w = idx.shape
        idx[(np.arange(h)[:, None] + np.arange(w)[None, :]) % 2 == 0] -= 1
        if face == 'front':
            idx[0, :] += 1
            idx[:, 0] += 1
        out[face] = img(idx, GOLD)
    return out


PHOTO = ''           # which picture is in it ('' or '_left', '_right', '_empty': tools/gen_finale_props.py exports each)


def photo_tex(f, t):
    """The print, at sixteen pixels a unit, on the front; the frame's backing behind."""
    im = np.asarray(Image.open(os.path.join(HERE, '..', f'portrait{PHOTO}.png')).convert('RGB'), float) / 255
    out = {face: img(lit(f, t, face, 2, WOOD), WOOD) for face in FACES}
    out['front'] = im
    return out


def marigold_card(seed):
    """A sprig of marigold: a stem with two leaves and a ragged orange head, a full-pixel sprite."""
    w, h = 5, 7
    a = np.zeros((h, w))
    idx = np.zeros((h, w), int)
    tone = np.zeros((h, w), int)
    rng = RNG(seed)
    head = [(0, 1, 3), (1, 0, 4), (2, 0, 4), (3, 1, 3)]
    for r, c0, c1 in head:
        for c in range(c0, c1 + 1):
            a[r, c] = 1
            tone[r, c] = 1
            idx[r, c] = 4 - r // 2 - (1 if c in (c0, c1) else 0) + (rng.integers(0, 2) if r < 2 else 0)
    for r in range(4, 7):
        a[r, 2] = 1
        tone[r, 2] = 2
        idx[r, 2] = 1
    for r, c in ((5, 1), (4, 3)):
        a[r, c] = 1
        tone[r, c] = 2
        idx[r, c] = 2
    rgb = np.where((tone == 1)[..., None], img(idx, MARIGOLD), img(np.clip(idx, 0, 2), STEM))
    out = np.zeros((h, w, 4))
    out[..., :3] = rgb
    out[..., 3] = a
    return out


def frame():
    """Standing on y 0 round x 0, the print facing +z (front); a stand behind; a marigold sprig tucked in each top corner."""
    W, H, D = 15, 12, 2
    x0, x1, z0, z1 = -W / 2, W / 2, -D / 2, D / 2
    parts = []
    rails = [((x0, 0, z0), (x1, 2, z1)), ((x0, H - 2, z0), (x1, H, z1)), ((x0, 2, z0), (x0 + 2, H - 2, z1)),
             ((x1 - 2, 2, z0), (x1, H - 2, z1))]
    for i, (f, t) in enumerate(rails):
        parts.append(part(f, t, grain_tex(f, t, 11 + i)))
    # the gilt bead just inside, proud of the print
    for f, t in (((x0 + 2, 2, z1 - 1), (x1 - 2, 3, z1)), ((x0 + 2, H - 3, z1 - 1), (x1 - 2, H - 2, z1)),
                 ((x0 + 2, 3, z1 - 1), (x0 + 3, H - 3, z1)), ((x1 - 3, 3, z1 - 1), (x1 - 2, H - 3, z1))):
        parts.append(part(f, t, gilt_tex(f, t, 3)))
    # the print, 11 x 8 at sixteen pixels a unit, sunk half a unit behind the bead
    f, t = (x0 + 2, 2, z1 - 2), (x1 - 2, H - 2, z1 - 1)
    parts.append(part(f, t, photo_tex(f, t)))
    # a carved crest: a low arch over the top rail
    for f, t, tr in (((-3, H, -0.5), (3, H + 1, 0.5), ()), ((-1, H + 1, -0.5), (1, H + 2, 0.5), ())):
        parts.append(part(f, t, grain_tex(f, t, 31), tr))
    # the stand: a strut leaning back from the top rail to the ground
    f, t = (-1, 0, -1), (1, 10, 0)
    parts.append(part(f, t, grain_tex(f, t, 41, 3), [((0, 10, -1), (24, 0, 0))]))
    # marigolds tucked in the top corners, leaning out
    for side in (-1, 1):
        card = marigold_card(7 + side)
        x = (x1 - 2.5) * side
        f, t = (x - 2.5, H - 3, z1 + 0.1), (x + 2.5, H + 4, z1 + 0.1)
        p = part(f, t, {'front': card, 'back': card[:, ::-1]}, [((x, H - 3, z1), (0, 0, -24 * side))])
        p['double'] = True
        parts.append(p)
    return parts


# ---------------------------------------------------------------- the toque
def pleat_tex(f, t, seed, base=3):
    """White cotton in tall pleats: each pleat a lit left column and a shaded right one, softer toward the top."""
    out = {}
    for face in FACES:
        idx = lit(f, t, face, base, LINEN)
        h, w = idx.shape
        if face not in ('top', 'bottom'):
            for c in range(w):
                k = (c + seed) % 3
                idx[:, c] += 1 if k == 0 else (-1 if k == 2 else 0)
            idx[-1, :] -= 1
        else:
            yy, xx = np.mgrid[0:h, 0:w]
            d = np.hypot(yy - (h - 1) / 2, xx - (w - 1) / 2) / max(1, (w - 1) / 2)
            idx += np.where(d < 0.4, 1, np.where(d > 0.85, -1, 0))
        out[face] = img(idx, LINEN)
    return out


def band_tex(f, t):
    out = {}
    for face in FACES:
        idx = lit(f, t, face, 3, LINEN)
        h, w = idx.shape
        if face not in ('top', 'bottom') and h >= 3:
            idx[0, :] += 1
            idx[-1, :] -= 1
            idx[1, ::4] -= 1
        out[face] = img(idx, LINEN)
    return out


def toque():
    """Set down upright: a band, the puff over it rounded by four roof slabs, a cap; a crease where it was gripped."""
    parts = []
    f, t = (-4, 0, -4), (4, 3, 4)
    parts.append(part(f, t, band_tex(f, t)))
    f, t = (-5, 3, -5), (5, 8, 5)
    parts.append(part(f, t, pleat_tex(f, t, 0)))
    # the roof: four slabs hinged on the puff's top edges, tilted in
    for k, (f, t, piv, rot) in enumerate((((-5, 8, -5), (5, 9, -1), (0, 8, -5), (-20, 0, 0)),
                                          ((-5, 8, 1), (5, 9, 5), (0, 8, 5), (20, 0, 0)),
                                          ((-5, 8, -4), (-1, 9, 4), (-5, 8, 0), (0, 0, -20)),
                                          ((1, 8, -4), (5, 9, 4), (5, 8, 0), (0, 0, 20)))):
        parts.append(part(f, t, pleat_tex(f, t, k + 1, 4), [(piv, rot)]))
    f, t = (-3, 9, -3), (3, 10, 3)
    parts.append(part(f, t, pleat_tex(f, t, 2, 4)))
    return parts


# ---------------------------------------------------------------- the mustache
def hair_tex(f, t, seed, direction):
    """Coarse black hair: strands along the mustache (rows), a lit top edge, a dark underside, one in five strands lifted."""
    out = {}
    rng = RNG(seed)
    for face in FACES:
        idx = lit(f, t, face, 2, HAIR)
        h, w = idx.shape
        strands = rng.integers(0, 5, size=(h, w))
        idx += np.where(strands == 0, 1, np.where(strands == 4, -1, 0))
        if face == 'front' and h >= 2:
            idx[0, :] += 1
        out[face] = img(idx, HAIR)
    return out


def mustache():
    """The fake handlebar, propped up facing out as it was laid on the altar: a bushy middle three high, the wings sweeping
    out and down, the tips curled up."""
    parts = []
    f, t = (-3, 1, -1), (3, 4, 1)
    parts.append(part(f, t, hair_tex(f, t, 1, 'right')))
    for side in (-1, 1):
        x = 3 * side
        f, t = (min(x, x + 3 * side), 1, -1), (max(x, x + 3 * side), 3, 1)
        wing = [((x, 3, 0), (0, 0, -22 * side))]
        parts.append(part(f, t, hair_tex(f, t, 2 + side, 'right'), wing))
        tip = x + 3 * side
        f, t = (min(tip - side, tip + side), 1, -0.5), (max(tip - side, tip + side), 4, 0.5)
        parts.append(part(f, t, hair_tex(f, t, 5 + side, 'right'), [((tip, 1, 0), (0, 0, 24 * side))] + wing))
    return parts


# ---------------------------------------------------------------- the plate of tacos
def plate_tex(f, t, top_pattern):
    """Barro: terracotta with a cream band and a blue Talavera ring painted round the rim, the middle bare clay."""
    out = {}
    for face in FACES:
        idx = lit(f, t, face, 4, CLAY)
        out[face] = img(idx, CLAY)
    h, w = face_size(f, t, 'top')
    yy, xx = np.mgrid[0:h, 0:w]
    d = np.hypot(yy - (h - 1) / 2, xx - (w - 1) / 2) / ((w - 1) / 2)
    rgb = img(np.full((h, w), 4), CLAY)
    if top_pattern:
        cream = (d > 0.62) & (d < 0.86)
        rgb[cream] = img(np.full((h, w), 2), CREAM)[cream]
        ang = np.arctan2(yy - (h - 1) / 2, xx - (w - 1) / 2)
        dots = (d > 0.68) & (d < 0.8) & (np.round(ang / (math.pi / 6)) % 2 == 0)
        rgb[dots] = img(np.full((h, w), 2), TALAVERA)[dots]
        inner = (d > 0.56) & (d <= 0.62)
        rgb[inner] = img(np.full((h, w), 1), TALAVERA)[inner]
        rgb[d < 0.3] = img(np.full((h, w), 5), CLAY)[d < 0.3]
    out['top'] = rgb
    return out


def shell_tex(f, t, seed):
    """A fried corn shell: golden, toasted spots, the lit outer face, a darker inside."""
    out = {}
    rng = RNG(seed)
    for face in FACES:
        idx = lit(f, t, face, 3, SHELL)
        h, w = idx.shape
        spots = rng.random((h, w))
        idx[spots < 0.12] -= 2
        idx[spots > 0.9] += 1
        out[face] = img(idx, SHELL)
    return out


def filling_tex(f, t, seed):
    """Al pastor and the fixings seen from above: meat, then onion, cilantro and salsa in clumps (placed, not speckled)."""
    out = {face: img(lit(f, t, face, 2, MEAT), MEAT) for face in FACES}
    h, w = face_size(f, t, 'top')
    rng = RNG(seed)
    rgb = img(np.full((h, w), 2), MEAT)
    for r in range(h):
        for c in range(w):
            k = (r * 3 + c * 5 + seed) % 7
            if k == 0:
                rgb[r, c] = ONION[1]
            elif k in (2, 5):
                rgb[r, c] = LEAF[3 if (r + c) % 2 else 2]
            elif k == 3 and rng.random() < 0.6:
                rgb[r, c] = SALSA[2]
    out['top'] = rgb
    return out


def taco(x, z, yaw, seed):
    """A taco on its side-ish, the shell a U of two slabs leaning out, the filling between them."""
    parts = []
    tr = [((x, 1, z), (0, yaw, 0))]
    for side in (-1, 1):
        f, t = (x + side * 1.5 - 0.5, 1, z - 4), (x + side * 1.5 + 0.5, 4, z + 4)
        parts.append(part(f, t, shell_tex(f, t, seed + side), [((x + side * 1.5, 1, z), (0, 0, -16 * side))] + tr))
    f, t = (x - 1, 1, z - 4), (x + 1, 2, z + 4)
    parts.append(part(f, t, shell_tex(f, t, seed + 3), tr))
    # the filling heaped up out of the shell, its toppings on top
    f, t = (x - 1, 2, z - 3), (x + 1, 4, z + 3)
    parts.append(part(f, t, filling_tex(f, t, seed), tr))
    return parts


def plate():
    parts = []
    for k, (f, t) in enumerate((((-6, 0, -6), (6, 1, 6)), ((-7, 0, -4), (7, 1, 4)), ((-4, 0, -7), (4, 1, 7)))):
        parts.append(part(f, t, plate_tex(f, t, k == 0)))
    for i, (x, yaw) in enumerate(((-4.5, 10), (0, -6), (4.5, 8))):
        parts += taco(x, 0, yaw, 3 + i * 7)
    return parts


PROPS = {'frame': frame, 'toque': toque, 'mustache': mustache, 'plate': plate}


def shifted(parts, dx, dz=0):
    out = []
    for p in parts:
        q = dict(p)
        q['from'] = (p['from'][0] + dx, p['from'][1], p['from'][2] + dz)
        q['to'] = (p['to'][0] + dx, p['to'][1], p['to'][2] + dz)
        q['tr'] = [((pv[0] + dx, pv[1], pv[2] + dz), r) for pv, r in p['tr']]
        out.append(q)
    return out


def build_parts():
    """All four side by side, as they sit on the altar: the frame at the back, the toque and the mustache either side, the plate."""
    return shifted(frame(), 0, -6) + shifted(toque(), -14, 0) + shifted(mustache(), 14, 2) + shifted(plate(), 0, 10)
