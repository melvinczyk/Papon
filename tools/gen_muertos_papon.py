#!/usr/bin/env python3
"""El Rey de los Muertos: Chef Papon's truest form (phase four, form 4). Ascended Papon (gen_ascended.py) burnt down to the
bone and painted for the Day of the Dead:

  skin      every potato-coloured pixel of his body, arms and legs turned to bone (by its own light and shade), the
            joints and the knuckles inked
  face      a sugar skull painted on: black sockets round his eyes ringed with marigold and pink petals, a heart of a nose,
            the mouth stitched across (teeth inked over and under it), a flower on his brow, swirls on his cheeks
  eyes      ectoplasm blue, glowing
  back      a spine and ribs inked where the flag tattoo was
  hat       a Catrin's top hat: black, a marigold and rosa band round it, two marigolds and a feather on it (bone catrin_hat)
  hair      the horseshoe and the wisps turned to marigold petals
  wings     the eagle wings' four planes a side repainted as bone wings: the arm bones along the top, finger bones fanning
            down, and between them spectral feathers of blue light, translucent, their edges glowing
  hammer    the spirit hammer in his right fist (bone spirit_hammer, shown by client/BossModel while he holds it): a femur
            for a handle, a head of sugar-skull bone with a face on each striking end, banded in marigold, inside a
            shell of blue light

Same bones as papon_ascended (so papon_boss.animation.json drives it), two more. Writes geo/entity/papon_muertos.geo.json and
textures/entity/papon_muertos.png (+ _glowmask), 512 x 512.

  python tools/gen_muertos_papon.py          (after gen_ascended.py)
"""
import geo_util
import colorsys
import copy
import json
import math
import os

import numpy as np
from PIL import Image

import calavera as cal
import relics

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
TEX = 512

# (2026-10-04) Papon, the Final Guardian: the souls he took burn jade green in him (eyes, wings, the hammer's light)
ECTO = np.array([52, 255, 132])
ECTO_HI = np.array([214, 255, 220])
BLOOD = np.array([150, 10, 16])
BLOOD_HI = np.array([216, 40, 40])


class Sheet:
    def __init__(self):
        self.img = np.asarray(Image.open(os.path.join(ASSETS, 'textures/entity/papon_ascended.png')).convert('RGBA')).copy()
        g = os.path.join(ASSETS, 'textures/entity/papon_ascended_glowmask.png')
        self.glow = np.asarray(Image.open(g).convert('RGBA')).copy() if os.path.exists(g) else np.zeros((TEX, TEX, 4), np.uint8)
        self.x, self.y, self.row = 0, 384, 0

    def take(self, w, h):
        if self.x + w > TEX:
            self.x, self.y, self.row = 0, self.y + self.row + 1, 0
        if self.y + h > TEX:
            raise ValueError('texture full')
        at = (self.x, self.y)
        self.x += w + 1
        self.row = max(self.row, h)
        return at


S = None
FACES = {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}


SHARED = {}


def cube(origin, size, painter, skip=(), share=None):
    """A cube with its faces painted onto the sheet; with {@code share}, cubes of the same key reuse the first one's pixels."""
    if share is not None and share in SHARED:
        return {'origin': [round(float(v), 4) for v in origin], 'size': [round(float(v), 4) for v in size], 'uv': SHARED[share]}
    c = {'origin': [round(float(v), 4) for v in origin], 'size': [round(float(v), 4) for v in size], 'uv': {}}
    for face, (a, b) in FACES.items():
        if face in skip:
            continue
        fw, fh = max(1, int(math.ceil(size[a]))), max(1, int(math.ceil(size[b])))
        out = painter(face, fw, fh)
        img, glow = out if isinstance(out, tuple) else (out, None)
        x, y = S.take(fw, fh)
        S.img[y:y + fh, x:x + fw] = img
        if glow is not None:
            S.glow[y:y + fh, x:x + fw] = glow
        c['uv'][face] = {'uv': [x, y], 'uv_size': [fw, fh]}
    if share is not None:
        SHARED[share] = c['uv']
    return c


def rgba(rgb, a=255):
    return np.concatenate([np.clip(rgb, 0, 255), np.full(rgb.shape[:2] + (1,), a)], -1).astype(np.uint8)


# ===================================================================== his skin

def rect_list(cubes):
    """Every face rectangle of these cubes on the sheet (box UV or per-face)."""
    out = []
    for c in cubes:
        uv = c.get('uv')
        w, h, d = (int(math.ceil(v)) for v in c['size'])
        if isinstance(uv, dict):
            for f in uv.values():
                out.append((int(f['uv'][0]), int(f['uv'][1]), int(math.ceil(f['uv_size'][0])), int(math.ceil(f['uv_size'][1]))))
        elif uv is not None:
            u, v = int(uv[0]), int(uv[1])
            out.append((u, v, 2 * (w + d), d + h))
    return out


def mend_back(body):
    """The flag inked on his back (gen_ascended.tattoo) taken off: his own skin over it, from the side of him."""
    u0, v0 = int(body['uv'][0]), int(body['uv'][1])
    w, h, d = (int(v) for v in body['size'])
    x0, y0 = u0 + 2 * d + w, v0 + d
    S.img[y0 + 9:y0 + h, x0:x0 + w] = S.img[y0 + 9:y0 + h, u0 + d + w:u0 + d + w + w]
    S.glow[y0:y0 + h, x0:x0 + w] = 0


def eyes(by):
    for side in ('r', 'l'):
        for c in by['eye_' + side].get('cubes', []):
            cu, cv = (int(v) for v in geo_util.corner(c))
            cw, ch, cd = (int(math.ceil(x)) for x in c['size'])
            S.img[cv:cv + cd + ch, cu:cu + 2 * (cw + cd), :3] = ECTO
            S.img[cv + cd:cv + cd + ch, cu + cd + cw // 2, :3] = ECTO_HI
            S.glow[cv:cv + cd + ch, cu:cu + 2 * (cw + cd)] = np.append(ECTO_HI, 255)


def flowers(rects):
    """The horseshoe and the wisps turned to marigold petals."""
    rng = np.random.default_rng(7)
    for x0, y0, w, h in rects:
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                if S.img[y, x, 3] == 0:
                    continue
                k = rng.random()
                S.img[y, x, :3] = cal.MARIGOLD[2] if k < 0.3 else cal.MARIGOLD[1] if k < 0.8 else cal.ROSA[1]


def lips(by):
    for name in ('lip_up', 'lip_low'):
        for (x0, y0, w, h) in rect_list(by[name].get('cubes', [])):
            S.img[y0:y0 + h, x0:x0 + w, :3] = cal.INK
            S.img[y0:y0 + h, x0:x0 + w:2, :3] = cal.BONE[1]


# ===================================================================== the wings

def repaint_wings(bones):
    for b in bones:
        n = b['name']
        if not n.startswith('wing_'):
            continue
        seg = 0 if n in ('wing_r', 'wing_l') else int(n[-1]) - 1
        for c in b.get('cubes', []):
            for face, f in c['uv'].items():
                x, y = (int(v) for v in f['uv'])
                w, h = (int(math.ceil(v)) for v in f['uv_size'])
                img, glow = relics.wing(seg, 4)(face, w, h)
                if n.startswith('wing_r') == (face == 'north'):         # the same picture from both sides, or the two faces fight
                    img, glow = img[:, ::-1], glow[:, ::-1]
                S.img[y:y + h, x:x + w] = img
                S.glow[y:y + h, x:x + w] = glow


# ===================================================================== El Mazo de los Muertos

def turned(c, pivot, rot):
    """A cube turned about a point of its own."""
    c['pivot'], c['rotation'] = [round(float(v), 4) for v in pivot], [round(float(v), 4) for v in rot]
    return c


def sheet_of(origin, size, pic, glow=None):
    """A card: one face of a cube with no thickness (the renderer culls nothing, so it is seen from both sides)."""
    flat = size.index(0)
    keep = {0: 'east', 1: 'up', 2: 'north'}[flat]
    return cube(origin, size, relics.card(pic, glow), skip=[f for f in FACES if f != keep])


def hammer():
    """Gripped in the right fist (2026-10-05, the user: "sticking right out of his arm, it should be him holding it with his
    hand"; then: "the handle on his hand with the shaft going up, a -90 degree angle from the handle to the arm"): the shaft
    runs through the fist at a right angle to the forearm, the head out in front of the knuckles at rest, so with his arm
    held out it stands up to the sky; the pommel peeks out the other side. gen_boss_anims' d_martillo turns the wrist for
    the swings and the slam. The bone's pivot is the middle of the fist (arm_r_mesh's fist cube: x -12.5..-8.5, y 3.5..7.5).
    (2026-12-22) Made again, relics.py: the head no longer a box in a box of green light."""
    gx, gy = -10.5, 5.5
    blades = relics.teeth(3, 9, 3)
    left, right = np.rot90(blades, -1), np.rot90(blades, 1)            # points out to -x, and out to +x
    fire, burn = relics.flame('north', 12, 11)
    cubes = [
        cube([gx - 1, gy - 19, -1], [2, 22, 2], relics.femur((11, 21))),                       # the femur, its grip in the fist
        cube([gx - 1.5, gy + 3, -2.5], [3, 3, 3], relics.knuckle),                              # its two knuckles for a pommel
        cube([gx - 1.5, gy + 2.5, -0.5], [3, 3, 3], relics.knuckle),
        cube([gx - 2, gy - 20, -2], [4, 2, 4], relics.gold()),                                  # the collar
        cube([gx - 4, gy - 29, -4.5], [8, 9, 9], relics.greca),                                 # the drum
        cube([gx - 5, gy - 30, -5.5], [10, 11, 1], relics.gold(True)),                          # its hoops
        cube([gx - 5, gy - 30, 4.5], [10, 11, 1], relics.gold(True)),
        cube([gx - 4.5, gy - 29.5, -8.5], [9, 10, 3], relics.striker('north')),                 # the skulls it strikes with
        cube([gx - 4.5, gy - 29.5, 5.5], [9, 10, 3], relics.striker('south')),
        cube([gx - 3, gy - 30, -3.5], [6, 1, 7], relics.steps),                                 # the temple on its top
        cube([gx - 2, gy - 31, -2.5], [4, 1, 5], relics.steps),
        turned(sheet_of([gx - 6, gy - 42, 0], [12, 11, 0], fire, burn), [gx, gy - 31, 0], [0, 45, 0]),   # the souls' fire on it
        turned(sheet_of([gx - 6, gy - 42, 0], [12, 11, 0], fire, burn), [gx, gy - 31, 0], [0, -45, 0]),
    ]
    for y in (gy - 22, gy - 27):                                                               # obsidian down its flanks
        cubes.append(sheet_of([gx - 7, y, -4.5], [3, 0, 9], left))
        cubes.append(sheet_of([gx + 4, y, -4.5], [3, 0, 9], right))
    return {'name': 'spirit_hammer', 'parent': 'hand_r', 'pivot': [gx, gy, 0], 'rotation': [-90, 0, 0], 'cubes': cubes}


# ===================================================================== the Final Guardian (2026-10-04)

def penacho():
    """An Aztec feather headdress (a penacho, after Moctezuma's): a band of beaten gold round the top of the potato studded
    with jade, a sun disc at the front, and a great fan of quetzal feathers standing up behind, crimson at the tips with a turquoise
    eye in each, an inner row of crimson and gold. Bones: penacho > penacho_f0.. (each its own rotation)."""
    bones = [{'name': 'penacho', 'parent': 'body', 'pivot': [0, 24, 0], 'cubes': [
        cube([-9, 22, -9], [18, 3, 1], relics.band),                        # the band: front, back, sides
        cube([-9, 22, 8], [18, 3, 1], relics.band),
        cube([-9, 22, -8], [1, 3, 16], relics.band),
        cube([8, 22, -8], [1, 3, 16], relics.band),
        cube([-3.5, 21.5, -10], [7, 7, 1], relics.disc),                    # the sun disc over his brow
    ]}]
    rows = [
        # (count, picture, tilt back, spread degrees, radius)
        (15, relics.plume(relics.QUETZAL, relics.CRIMSON, 40, eye=cal.TURQ[1]), 24, 210, 7.5),
        (11, relics.plume(relics.CRIMSON, relics.GOLD[1:], 27), 14, 170, 6.5),
    ]
    k = 0
    for ri, (count, pic, tilt, spread, rad) in enumerate(rows):
        length, width = pic.shape[:2]
        for i in range(count):
            phi = math.radians(-spread / 2 + spread * i / (count - 1))       # 0 = straight behind him
            x, z = rad * math.sin(phi), rad * math.cos(phi)
            bones.append({'name': 'penacho_f%d' % k, 'parent': 'penacho', 'pivot': [round(x, 3), 24, round(z, 3)],
                          'rotation': [round(-tilt - 8 * abs(math.sin(phi)), 2), round(math.degrees(phi), 2), 0],       # leaning out, away from him (they crossed over his head)
                          'cubes': [cube([x - width / 2, 24, z], [width, length, 0], relics.card(pic), skip=('south', 'east', 'west', 'up', 'down'),
                                         share=('penacho', ri))]})
            k += 1
    # jade ear spools
    for sx in (-1, 1):
        bones[0]['cubes'].append(cube([8 if sx > 0 else -9, 13, -1.5], [1, 3, 3], relics.disc))
    return bones


# (2026-12-24, the user: "remake his scar, its very weak"; it was a thin red line under his mouth, a second mouth) What Ignis's sword left: one cut from over his left
# shoulder, round the corner of him and down across his front to his right leg, straight as the blade that made it. Read across the corner as one picture: U is blocks of his
# skin from the corner (his front the minus side, his flank the plus side), y as in the geo.
SCAR_RAMPS = {
    # char, burnt skin, raw, deep, then the fire still in it (glowing)
    False: (['#1a0a10', '#33121a', '#5a2018', '#8a3a1c'], ['#4a0a18', '#7c1220', '#b02424', '#dc4a34'], ['#b8260c', '#e8520e', '#ff8e22', '#ffcf66']),
    True: (['#0e1420', '#1c2630', '#34423e', '#6c7c66'], ['#06281e', '#0c4a34', '#148a52', '#2cc878'], ['#1ccc74', '#4cff98', '#a4ffc0', '#ecffec']),
}
SCAR_PARTS = {'scar_a': (3, 11), 'scar_b': (-3, 3), 'scar_c': (-8, -3)}          # it tears open from his shoulder down (client/BossModel): U from, to


def scar_line(U):
    return 11.6 + 1.13 * U + 0.35 * math.sin(U * 1.1)


def scar_wide(U):
    return max(0.35, 2.35 * (1 - (max(0, U - 1) / 10.5) ** 1.6) if U > 1 else 2.35 - 0.16 * (1 - U))


def scar_pixels(glowing):
    """{(column, row): (rgb, a, glows, how far it stands off him)}: column floor(U), row floor(y)."""
    char, raw, fire = ([np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)]) for h in ramp] for ramp in SCAR_RAMPS[glowing])
    r = np.random.default_rng(11)
    jag = r.uniform(-0.32, 0.32, (40, 2))
    out = {}
    for c in range(-8, 11):
        for y in range(3, 25):
            if c < 0 and y < 4:
                continue
            U = c + 0.5
            d = (y + 0.5 - scar_line(U)) * 0.66
            w = scar_wide(U)
            e = abs(d) + jag[(c + y) % 40][0 if d > 0 else 1] * min(1, w)
            up = d > 0                                                    # its upper lip hangs over, in the light; the lower one is under it
            if e < 0.30 * w:
                k = 2 if e < 0.17 * w else 1
                if k == 2 and (c * 5 + y * 3) % 7 == 0:
                    k = 3
                out[c, y] = (fire[k], 255, True, 0)
            elif e < 0.62 * w:
                out[c, y] = (raw[(1 if up else 2) + ((c + 2 * y) % 5 == 0)], 255, False, 0)
            elif e < 1.0 * w:
                out[c, y] = (char[(2 if up else 1) + (1 if up and (c + y) % 3 else 0)], 255, False, 1)
            elif not up and e < 1.0 * w + 0.45 and w > 1.2:
                out[c, y] = (char[0], 255, False, 0)                       # the shadow under it
    # cracks off it, along the skin, and the fire in the first of each
    for (c, y), way, n in (((5, 15), (1, -1), 3), ((3, 12), (1, 0), 3), ((0, 8), (1, -1), 3), ((-5, 6), (-1, 1), 2)):
        for i in range(n):
            at = (c + way[0] * i + (i // 2 if way[0] == 0 else 0), y + way[1] * i)
            if at in out and out[at][3]:
                continue
            if at not in out and 4 <= at[1] < 24 and -8 <= at[0] < 11:
                out[at] = (fire[0], 255, True, 0) if i == 0 else (char[0], 255, False, 0)
    return out


def scar(glowing=False):
    """The scar (phase four: it tears open): a sheet on his skin a piece of it, and its lips standing off it where they are clear of his mouth. The ember in it glows; on
    the Final Guardian it is the souls'. scar_blood: what runs out of it, scaled in Y from the top."""
    px = scar_pixels(glowing)
    bones = [{'name': 'scar', 'parent': 'body', 'pivot': [4, 7.5, -8.3], 'cubes': []}]

    def picture(cells):
        def paint(face, w, h):
            img, glow = np.zeros((h, w, 4), np.uint8), np.zeros((h, w, 4), np.uint8)
            for (i, j), (rgb, a, lit, _) in cells.items():
                img[j, w - 1 - i] = [*rgb, a]                              # (a face's first column is its high x, or its high z: geo_render.quads)
                if lit:
                    glow[j, w - 1 - i] = [*rgb, 255]
            return img, glow
        return paint
    for name, (u0, u1) in SCAR_PARTS.items():
        cubes = []
        mine = {k: v for k, v in px.items() if u0 <= k[0] < u1}
        for flank in (False, True):
            got = {k: v for k, v in mine.items() if (k[0] >= 0) == flank}
            if not got:
                continue
            cs, ys = [k[0] for k in got], [k[1] for k in got]
            c0, c1, y0, y1 = min(cs), max(cs) + 1, min(ys), max(ys) + 1
            paint = picture({(c - c0, y1 - 1 - y): v for (c, y), v in got.items()})
            if flank:
                cubes.append(cube([8.05, y0, -8 + c0], [0, y1 - y0, c1 - c0], paint, skip=('north', 'south', 'east', 'up', 'down')))
            else:
                cubes.append(cube([8 + c0, y0, -8.05], [c1 - c0, y1 - y0, 0], paint, skip=('east', 'south', 'west', 'up', 'down')))
            for c in range(c0, c1):                                       # the lips
                if c < -3:
                    continue
                run = [y for y in range(y0, y1 + 1) if got.get((c, y), (0, 0, 0, 0))[3]]
                while run:
                    n = 1
                    while n < len(run) and run[n] == run[0] + n:
                        n += 1
                    y, run = run[0], run[n:]
                    cells = [got[c, y + i][0] for i in range(n)]

                    def lip(face, w, h, cells=cells):
                        img = np.zeros((h, w, 4), np.uint8)
                        for j in range(h):
                            rgb = cells[len(cells) - 1 - min(j, len(cells) - 1)] if face not in ('up', 'down') else cells[-1 if face == 'up' else 0]
                            img[j, :] = [*np.clip(rgb * (1.25 if face == 'up' else 0.6 if face == 'down' else 1), 0, 255), 255]
                        return img
                    deep = 0.55 if c >= 0 else 0.42
                    cubes.append(cube([8, y, -8 + c], [deep, n, 1], lip, skip=('east',)) if flank else cube([8 + c, y, -8 - deep], [1, n, deep], lip, skip=('south',)))
        ends = [scar_line(max(u0, -8)), scar_line(min(u1, 9))]
        mid = (u0 + u1) / 2
        bones.append({'name': name, 'parent': 'scar', 'pivot': [8 if mid >= 0 else 8 + mid, round(sum(ends) / 2, 2), -8 + max(0, mid)], 'cubes': cubes})
    if not glowing:
        drips = []
        for c, l in ((-2, 3), (-4, 2), (-1, 2), (1, 4), (2, 2)):
            y = min(k[1] for k in px if k[0] == c and px[k][3])
            l = min(l, y - (4 if c < 0 else 3))

            def drip(face, w, h):
                rgb = np.ones((h, w, 3)) * BLOOD
                rgb[0, :], rgb[-1, :] = BLOOD * 0.7, BLOOD_HI
                return rgba(rgb)
            drips.append(cube([8, y - l, -7.95 + c], [0.3, l, 0.9], drip, skip=('east',)) if c >= 0 else cube([8.05 + c, y - l, -8.3], [0.9, l, 0.3], drip, skip=('south',)))
        bones.append({'name': 'scar_blood', 'parent': 'scar', 'pivot': [5, 9, -8], 'cubes': drips})
    return bones


SCARS = ('scar', 'scar_blood', *SCAR_PARTS)


def bow():
    """An Aztec war bow in his left fist (aztec_bow: shown by client/BossModel while spiritProp is 3), held across the arm's
    line: when the arm points at the moon the stave stands upright. A recurve (relics.py): each limb three lengths bent back toward
    the string and a tip curled away from it, gold at the joints, obsidian teeth down its outer edge, two plumes at the tip; the string
    straight (bow_string) or drawn back to his right hand (bow_drawn, keyed by p4_bow), and an arrow of the souls' light with an
    obsidian head (aztec_arrow, keyed by p4_bow)."""
    hx = 10.0
    out = [{'name': 'aztec_bow', 'parent': 'hand_l', 'pivot': [hx, 4.5, 0], 'cubes': [
        cube([hx - 1, 1, -2], [2, 3, 4], relics.grip),                                # the grip, bound in red
        cube([hx - 1.5, 1, -3], [3, 3, 1], relics.gold()),
        cube([hx - 1.5, 1, 2], [3, 3, 1], relics.gold()),
        cube([hx - 1.5, 0, -1.5], [3, 1, 3], relics.sun),                             # a sun on its brow
    ]}]
    # (length, its angle back toward the string, thickness across, thickness along the shot)
    segs = [(6, 6, 2, 2), (5, 16, 1, 2), (4, 14, 1, 1), (4, -38, 1, 1)]
    plume = relics.plume(relics.QUETZAL, relics.CRIMSON, 9, 3)
    red = relics.plume(relics.CRIMSON, relics.GOLD[1:], 7, 3)
    nock = None
    for sign, name in ((-1, 'u'), (1, 'l')):
        y, z = 2.5, 3.0
        cubes, tip = [], []

        def rod(L, a, wx, wy, paint, lift=0.0):
            c = cube([hx - wx / 2, y - wy / 2 + lift, z if sign > 0 else -z - L], [wx, wy, L], paint)
            return turned(c, [hx, y, z * sign], [a * sign, 0, 0])
        for i, (L, a, wx, wy) in enumerate(segs):
            into = tip if i == 3 else cubes
            into.append(rod(L, a, wx, wy, relics.stave() if i < 3 else relics.gold()))
            if i < 2:                                                                  # the teeth along its outer edge
                into.append(turned(sheet_of([hx, y - wy / 2 - 3, z if sign > 0 else -z - L], [0, 3, L], relics.teeth(2, L, 3)), [hx, y, z * sign], [a * sign, 0, 0]))
            z += L * math.cos(math.radians(a))
            y += L * math.sin(math.radians(a))
            if i < 2:                                                                  # gold round the joint
                b = (3, 2)[i]
                cubes.append(turned(cube([hx - b / 2, y - 1.5, z * sign - 0.5], [b, 3, 1], relics.gold()), [hx, y, z * sign], [(a + segs[i + 1][1]) / 2 * sign, 0, 0]))
            if i == 2:
                nock = (y, z)
        for pic, a in ((plume, -8), (red, 24)):                                        # the plumes, streaming off the tip
            n = pic.shape[0]
            side = np.rot90(pic, 1 if sign > 0 else -1)
            tip.append(turned(sheet_of([hx + (0.02 if a > 0 else -0.02), nock[0] - 1.5, nock[1] if sign > 0 else -nock[1] - n], [0, 3, n], side),
                              [hx, nock[0], nock[1] * sign], [a * sign, 0, 0]))
        out.append({'name': 'bow_limb_' + name, 'parent': 'aztec_bow', 'pivot': [hx, 2.5, 3.0 * sign], 'cubes': cubes})
        out.append({'name': 'bow_tip_' + name, 'parent': 'bow_limb_' + name, 'pivot': [hx, round(nock[0], 3), round(nock[1] * sign, 3)], 'cubes': tip})
    tip_y, tip_z = nock
    top = 14.1                                                                         # where his right hand draws it to (p4_bow)
    draw = top - tip_y
    out.append({'name': 'bow_string', 'parent': 'aztec_bow', 'pivot': [hx, tip_y, 0], 'cubes': [
        cube([hx - 0.12, tip_y - 0.12, -tip_z], [0.24, 0.24, 2 * tip_z], relics.cord)]})
    L = math.hypot(tip_z, draw)
    a = math.degrees(math.atan2(draw, tip_z))
    out.append({'name': 'bow_drawn', 'parent': 'aztec_bow', 'pivot': [hx, tip_y, 0], 'cubes': []})
    out.append({'name': 'bow_drawn_u', 'parent': 'bow_drawn', 'pivot': [hx, tip_y, -tip_z], 'rotation': [a, 0, 0],
                'cubes': [cube([hx - 0.12, tip_y - 0.12, -tip_z], [0.24, 0.24, L], relics.cord)]})
    out.append({'name': 'bow_drawn_l', 'parent': 'bow_drawn', 'pivot': [hx, tip_y, tip_z], 'rotation': [-a, 0, 0],
                'cubes': [cube([hx - 0.12, tip_y - 0.12, tip_z - L], [0.24, 0.24, L], relics.cord)]})
    ax = hx + 1.5                                                                      # past the grip's side, on the knuckle
    head, vanes = relics.arrowhead(), relics.fletching()
    hh, hw = head.shape[:2]
    out.append({'name': 'aztec_arrow', 'parent': 'aztec_bow', 'pivot': [ax, top, 0], 'cubes': [
        cube([ax - 0.5, top - 17, -0.5], [1, 17, 1], relics.shaft),
        sheet_of([ax - hw / 2, top - 15 - hh, 0], [hw, hh, 0], head),
        sheet_of([ax, top - 15 - hh, -hw / 2], [0, hh, hw], head),
        sheet_of([ax - 2.5, top - 8, 0], [5, 7, 0], vanes),
        sheet_of([ax, top - 8, -2.5], [0, 7, 5], vanes),
    ]})
    return out


def give_ascended_scar(bones):
    """The scar tears open while he is still Ascended (P4_FALL on): papon_ascended gets the bleeding scar bones, their pixels
    copied to the same place on its sheet (rows 384 on). Pinned to 0 in every animation; client/BossModel shows it."""
    geo_path = os.path.join(ASSETS, 'geo/entity/papon_ascended.geo.json')
    geo = json.load(open(geo_path))
    g = geo['minecraft:geometry'][0]
    g['bones'] = [b for b in g['bones'] if b['name'] not in SCARS] + [copy.deepcopy(b) for b in bones]
    with open(geo_path, 'w', newline='\n') as f:
        json.dump(geo_util.settle(geo), f, separators=(',', ':'))


# ===================================================================== the model

def build():
    global S
    S = Sheet()
    g = json.load(open(os.path.join(ASSETS, 'geo/entity/papon_ascended.geo.json')))['minecraft:geometry'][0]
    # Ascended's copies of the bones made here (give_ascended_*) are left out: built again below (they were piling up)
    bones = [b for b in copy.deepcopy(g['bones']) if b['name'] not in ('spirit_hammer', *SCARS)]
    by = {b['name']: b for b in bones}
    # every inch of him bone, iced (tools/calavera.py)
    body = by['body']['cubes'][0]
    u, v = (int(n) for n in body['uv'])
    mend_back(body)
    limbs = ('leg_r', 'leg_l', 'arm_r_mesh', 'arm_l_mesh', 'lid_r', 'lid_l')
    cal.bleach(S.img, [r for n in ('body',) + limbs for r in rect_list(by[n].get('cubes', []))])
    for side in 'rl':
        cal.bleach(S.img, rect_list([by['fore_' + side]['cubes'][i] for i in (0, 2)]))            # not the gold cuff between them
    S.glow[v:v + 36, u:u + 64] = 0
    cal.face(S.img, u, v, eyes=None, chin=False, hair=True)          # the sugar skull; his mouth and lips are as they always were
    cal.ribs(S.img, u, v, hair=True)
    eyes(by)
    lips(by)
    flowers(rect_list(by['hair'].get('cubes', [])) + rect_list(by['wisps'].get('cubes', [])))
    repaint_wings(bones)
    bones.append(hammer())
    # the Final Guardian: the penacho, the bow, the scar burning green (the bleeding one goes on Ascended, drawn first)
    ascended_scar = scar(False)
    bones.extend(penacho())
    bones.extend(bow())
    bones.extend(scar(True))
    geo = {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.papon_muertos', 'texture_width': TEX, 'texture_height': TEX,
                        'visible_bounds_width': 9, 'visible_bounds_height': 6, 'visible_bounds_offset': [0, 1.5, 0]},
        'bones': bones}]}
    out = os.path.join(ASSETS, 'geo/entity/papon_muertos.geo.json')
    with open(out, 'w', newline='\n') as f:
        json.dump(geo_util.settle(geo), f, separators=(',', ':'))
    Image.fromarray(S.img, 'RGBA').save(os.path.join(ASSETS, 'textures/entity/papon_muertos.png'))
    Image.fromarray(S.glow, 'RGBA').save(os.path.join(ASSETS, 'textures/entity/papon_muertos_glowmask.png'))
    give_ascended_hammer(bones)
    give_ascended_scar(ascended_scar)
    return out


def give_ascended_hammer(bones):
    """The hammer forms in his hand while he is still Ascended (P4_HAMMER, P4_STRIKE: the skeleton comes later), so
    papon_ascended gets the same spirit_hammer bone, its pixels copied to the same place on its sheet (rows 384 on, empty
    there). Pinned to 0 in every animation (gen_boss_anims B.pins); client/BossModel shows it."""
    geo_path = os.path.join(ASSETS, 'geo/entity/papon_ascended.geo.json')
    geo = json.load(open(geo_path))
    g = geo['minecraft:geometry'][0]
    g['bones'] = [b for b in g['bones'] if b['name'] not in ('spirit_hammer', *SCARS)] \
        + [copy.deepcopy(b) for b in bones if b['name'] == 'spirit_hammer']
    with open(geo_path, 'w', newline='\n') as f:
        json.dump(geo_util.settle(geo), f, separators=(',', ':'))
    for name, src in (('papon_ascended.png', S.img), ('papon_ascended_glowmask.png', S.glow)):
        path = os.path.join(ASSETS, 'textures/entity', name)
        im = np.asarray(Image.open(path).convert('RGBA')).copy()
        im[384:] = src[384:]
        Image.fromarray(im, 'RGBA').save(path)


if __name__ == '__main__':
    print(build())
