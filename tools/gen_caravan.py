#!/usr/bin/env python3
"""Generates Papon's van: a 2001 Dodge Caravan (4th generation, short wheelbase) in Patriot Blue, the boss's car, a drivable
vehicle (papon:caravan) and, in the finale, the ghost he summons and drives.

Rebuilt 2026-12-18 (the user: "redesign the car, make it smoother like the actual other GT car, but still make it look busted
up"). It was boxes; it is a triangle mesh now, built like the Skyline's (tools/gen_skyline.py: its Mesh, loft, box and
revolve are used here as they are) and drawn the same way by client/CaravanRenderer over the rig's bones:
  - the lower body a loft of cross-sections along its length (the nose rounded in plan, the hood rising to the cowl, the
    rocker tucked under, the arches cut round the wheels), the nose and the tail closed by panels painted as the fascia
    and the hatch
  - the greenhouse a second loft on the belt line: the raked windshield, the long roof and the near-upright hatch glass
    one surface; black pillars, three side windows a side
  - his van has had a life: dents (the hood, the driver's front corner, a crease down the sliding door, the passenger's
    rear quarter, the roof), a grey primer passenger fender, the clear coat peeling off the roof and the hood, rust
    round the arches and along the sills, a cracked windshield, "WASH ME" in the dirt on the back glass, a yellowed
    headlamp, a tail lamp held in with duct tape, the rear bumper sagging off its passenger side, a bent antenna and a
    bent roof bar, the driver's front hubcap gone (a rusty steel wheel) and a space-saver spare on the passenger's rear
  - inside: the dash, a three-spoke wheel, cloth seats for seven (one torn and taped), the fuzzy dice, trash
The rig is the old van's (same bones, pivots and size), so CaravanEntity's seats, the finale's door marks and every
animation keep working:
  root > body > door_l (the driver's door, hinged at its front edge), steering_wheel, dice
  root > steer_fl > wheel_fl, steer_fr > wheel_fr, wheel_rl, wheel_rr
Front is -Z, +X the driver's side (the model's left), 1.15x real: 89 px long, 34 wide, 34 tall, a 53 px wheelbase, 13 px tyres.

Writes, under src/main/resources/assets/papon/:
  geo/entity/caravan.geo.json (the bones, no cubes), meshes/caravan.json (groups: opaque, glass, lamps, brake, gloss),
  textures/entity/caravan.png (the atlas), textures/entity/caravan_lamps.png (what glows, the same layout),
  animations/entity/caravan.animation.json (door_open, door_close, engine_idle, parked)

  python3.11 tools/gen_caravan.py
  python3.11 tools/mesh_preview.py caravan out.png
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import gen_skyline as gs
from gen_skyline import region_uv, planar, font, curve
from geo_util import ASSETS

TEX = gs.TEX                                       # 1024: region_uv works in gen_skyline's atlas size

# ---------------------------------------------------------------- dimensions (px), the old van's
Z_NOSE, Z_FAXLE, Z_COWL, Z_ROOF0, Z_ROOF1, Z_DECK, Z_RAXLE, Z_TAIL = -44.4, -26.0, -27.5, -11.5, 40.0, 42.2, 27.0, 43.2
ROOF_H = 32.3
WHEEL_R, WHEEL_X, TYRE_W = 6.5, 14.5, 4.0
ARCH_R = 8.1
DOOR_Z0, DOOR_Z1 = -18.0, -3.5                     # the driver's door (+X)
SLIDE_Z0, SLIDE_Z1 = -3.0, 14.0                    # the sliding door (-X)
# the side windows along z: quarter glass, the front door's, the slider's, the rear quarter's (the rest black pillar, the D
# pillar paint)
GLASS_RUNS = [(-24.0, -18.6), (-17.6, -3.9), (-1.0, 13.6), (16.0, 37.0)]

TOP = curve([(Z_NOSE, 13.0), (-43.6, 14.1), (-42.0, 14.8), (-35.0, 16.7), (-29.0, 18.5), (Z_COWL, 18.9), (-20.0, 19.6),
             (0.0, 19.9), (30.0, 20.0), (41.0, 20.0), (Z_TAIL, 19.6)])
HALF = curve([(Z_NOSE, 15.2), (-43.6, 15.9), (-41.5, 16.45), (-34.0, 16.8), (-26.0, 17.0), (-10.0, 17.0), (20.0, 17.0), (36.0, 16.9),
              (41.0, 16.6), (Z_TAIL, 16.0)])
BOTTOM = curve([(Z_NOSE, 3.3), (-40.0, 3.6), (-30.0, 4.2), (20.0, 4.2), (38.0, 4.4), (Z_TAIL, 4.6)])
ROOFW = curve([(Z_COWL, 15.7), (-20.0, 15.3), (Z_ROOF0, 14.9), (20.0, 14.8), (Z_ROOF1, 14.9), (Z_DECK, 15.3)])
CHAR = 13.2                                         # the body-side character line


def roof_y(z):
    """The greenhouse's top along its length: up the windshield, the roof, down the hatch glass."""
    if z <= Z_COWL:
        return float(TOP(z))
    if z < Z_ROOF0:
        k = (z - Z_COWL) / (Z_ROOF0 - Z_COWL)
        k = 1 - (1 - k) ** 1.3                        # a curve over into the roof
        return float(TOP(Z_COWL)) + (ROOF_H - float(TOP(Z_COWL))) * k
    if z <= Z_ROOF1:
        return ROOF_H - 0.2 * ((z - Z_ROOF0) / (Z_ROOF1 - Z_ROOF0)) ** 2
    if z < Z_DECK:
        k = ((z - Z_ROOF1) / (Z_DECK - Z_ROOF1)) ** 1.6
        return (ROOF_H - 0.2) + (float(TOP(Z_DECK)) - (ROOF_H - 0.2)) * k
    return float(TOP(z))


def arch_floor(z):
    for za in (Z_FAXLE, Z_RAXLE):
        d = z - za
        if abs(d) < ARCH_R:
            return WHEEL_R + math.sqrt(ARCH_R * ARCH_R - d * d)
    return None


# ---------------------------------------------------------------- the damage: dents pushed into the panels
# (centre, radii, depth, the way it pushes): applied to every ring point after both halves are made (the dents are not mirrored)
DENTS = [
    ((5.0, 16.5, -36.0), (3.4, 3.0, 3.4), 0.75, (0, -1, 0)),          # the hood: something landed on it
    ((16.5, 9.0, -42.5), (3.2, 4.0, 3.6), 1.2, (-0.7, 0, 0.7)),       # the driver's front corner, crumpled
    ((-17.0, 13.8, 6.0), (2.0, 1.5, 6.5), 0.75, (1, 0, 0)),           # a long crease down the sliding door
    ((-17.0, 9.5, 35.5), (2.0, 3.2, 3.6), 1.0, (1, 0, 0)),            # the passenger's rear quarter, backed into a post
    ((-4.0, 32.5, 20.0), (5.0, 2.0, 5.5), 0.55, (0, -1, 0)),          # the roof
    ((17.0, 15.5, -8.5), (2.0, 1.6, 2.0), 0.4, (-1, 0, 0)),           # a door ding, the driver's door
    ((14.0, 12.0, 43.5), (3.5, 3.0, 2.0), 0.6, (0, 0, -1)),           # the hatch's corner
]


def bust(p):
    x, y, z = p
    d = np.zeros(3)
    for c, r, depth, ax in DENTS:
        g = math.exp(-((x - c[0]) / r[0]) ** 2 - ((y - c[1]) / r[1]) ** 2 - ((z - c[2]) / r[2]) ** 2)
        if g > 1e-3:
            a = np.array(ax, float)
            d += a / np.linalg.norm(a) * depth * g
    return (x + d[0], y + d[1], z + d[2])


# ---------------------------------------------------------------- the atlas
A = gs.Atlas()
gs.A = A
PAINT = (46, 66, 110)                               # Patriot Blue, faded
PRIMER = (128, 128, 122)
for name, rgba, glow in (
        ('paint', PAINT, None), ('under', (22, 21, 20), None), ('well', (14, 13, 13), None), ('trim', (20, 20, 22), None),
        ('clad', (62, 62, 66), None), ('clad_dark', (44, 44, 47), None), ('chrome', (180, 184, 190), None),
        ('glass', (40, 52, 66, 112), None), ('glass_dark', (16, 18, 22, 190), None), ('mirror', (120, 132, 148), None),
        ('interior', (70, 68, 64), None), ('carpet', (46, 44, 42), None), ('headliner', (150, 142, 128), None),
        ('dash', (50, 50, 53), None), ('rubber', (24, 24, 25), None), ('steel', (40, 40, 43), None), ('rust', (118, 62, 32), None),
        ('lamp_white', (214, 218, 222), (255, 250, 232)), ('lamp_haze', (196, 182, 128), (205, 185, 120)),
        ('lamp_amber', (226, 128, 30), (255, 150, 40)), ('lamp_red', (150, 18, 22), (255, 34, 36)),
        ('lamp_red_dim', (120, 14, 18), (190, 24, 26)), ('reverse', (200, 200, 204), None), ('tape', (168, 170, 172), None),
        ('tape_red', (170, 26, 30), None), ('plate', (226, 222, 206), None), ('cup', (230, 70, 50), None),
        ('cup_lid', (236, 236, 232), None), ('paper', (214, 196, 160), None), ('dice', (244, 244, 244), None),
        ('black', (12, 12, 13), None), ('string', (200, 200, 200), None)):
    A.swatch(name, rgba, glow)

# detail regions (x, y, w, h) in texels; swatches fill the bottom 64 rows
R_HOOD = (0, 0, 512, 256)
R_ROOF = (0, 256, 512, 256)
R_FRONT = (512, 0, 512, 256)
R_TAIL = (512, 256, 512, 256)
R_SIDE = {1: (0, 512, 1024, 128), -1: (0, 640, 1024, 128)}       # u along z, v down y (SIDE_Y0 .. SIDE_Y1)
R_WSHIELD = (0, 768, 256, 128)
R_TREAD = (256, 768, 256, 32)
R_SIDEWALL = (256, 800, 256, 32)
R_HEADLINER = (256, 832, 256, 128)
R_HUBCAP = (512, 768, 128, 128)
R_STEEL = (640, 768, 128, 128)
R_FABRIC = (768, 768, 128, 128)
R_DASH = (896, 768, 128, 128)
R_BACKGLASS = (512, 896, 256, 64)
R_TORN = (768, 896, 128, 64)
SIDE_Y0, SIDE_Y1 = 33.0, 2.0


def noise(shape, blur, seed):
    """Smooth noise in 0..1."""
    r = np.random.default_rng(seed)
    g = r.normal(0, 1, shape)
    im = Image.fromarray(((g - g.min()) / np.ptp(g) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(blur))
    a = np.asarray(im, float)
    return (a - a.min()) / max(np.ptp(a), 1e-6)


def paste(region, rgb, alpha=None):
    x0, y0, w, h = region
    a = np.clip(rgb, 0, 255).astype(np.uint8)
    if alpha is not None:
        a = np.dstack([a, np.clip(alpha, 0, 255).astype(np.uint8)])
        A.img.paste(Image.fromarray(a, 'RGBA'), (x0, y0))
    else:
        A.img.paste(Image.fromarray(a, 'RGB').convert('RGBA'), (x0, y0))


def rust_rgb(n):
    """Rust from noise 0..1: dark brown pits to orange."""
    return np.stack([90 + 90 * n, 44 + 46 * n, 22 + 18 * n], -1)


def faded_paint(k, chalk, seed):
    """The blue under its light k, gone chalky where `chalk` (0..1) and flecked."""
    r = np.random.default_rng(seed)
    base = np.array(PAINT, float)
    rgb = base * (k[..., None] + r.normal(0, 0.025, k.shape)[..., None])
    pale = np.array([150, 160, 178], float)
    return rgb * (1 - chalk[..., None]) + pale * chalk[..., None] * k[..., None]


def peel(Z, X, seed, amount):
    """The clear coat coming off a top surface: chalky patches with ragged, flaking edges (0..1)."""
    n = noise(Z.shape, 18, seed)
    f = noise(Z.shape, 2.0, seed + 1)
    m = np.clip((n - (1 - amount)) * 8 + (f - 0.5) * 0.35, 0, 1)
    return m


# ---------------------------------------------------------------- painting
def paint_sides():
    """Both flanks (u along z, v down y): the faded blue lit from above, the character line, the rub strip (half of it gone on
    the slider), the doors' shut lines and handles, the sliding door's track, the fuel door; the primer fender on the
    passenger's side, rust round the arches and along the sills, a key scratch down the passenger's side, road grime."""
    for sx in (1, -1):
        x0, y0, w, h = R_SIDE[sx]
        S = 2
        W, H = w * S, h * S
        zs = Z_NOSE + (np.arange(W) + 0.5) / W * (Z_TAIL - Z_NOSE)
        ys = SIDE_Y0 - (np.arange(H) + 0.5) / H * (SIDE_Y0 - SIDE_Y1)
        Z, Y = np.meshgrid(zs, ys)
        k = np.clip(0.62 + 0.45 * (Y - 4) / 16.0, 0.6, 1.08)
        k = np.where((Y < CHAR) & (Y > CHAR - 0.6), k * 0.8, k)                 # the shadow under the character line
        k = np.where((Y >= CHAR) & (Y < CHAR + 0.35), k * 1.12, k)
        chalk = np.clip((Y - 15) / 6, 0, 1) * 0.35 * noise(Z.shape, 8, 20 + sx)
        rgb = faded_paint(k, chalk, 30 + sx)
        # the primer fender: the passenger's front, feathered out where it was sanded
        if sx < 0:
            edge = DOOR_Z0 - 0.3 + 0.6 * noise(Z.shape, 3, 5)
            m = np.clip((edge - Z) * 1.5, 0, 1) * (Y < 20.3)
            prim = np.array(PRIMER, float) * (0.82 + 0.2 * np.clip((Y - 4) / 16, 0, 1))[..., None] * (0.94 + 0.12 * noise(Z.shape, 1, 6)[..., None])
            sand = np.clip(1 - np.abs(edge - Z) / 1.2, 0, 1) * (Y < 20.3)          # the sanded ring round it: the blue's undercoat
            rgb = rgb * (1 - m[..., None]) + prim * m[..., None]
            rgb = rgb * (1 - 0.5 * sand[..., None]) + np.array([170, 168, 158]) * 0.5 * sand[..., None]
        # the rub strip at y 10..11 (dark grey plastic); on the slider half of it is gone, its glue left
        strip = (Y > 10.0) & (Y < 11.0) & (Z > -18.0) & (Z < 35.0)
        gone = strip & (sx < 0) & (Z > 1.0) & (Z < 11.5)
        rgb[strip & ~gone] = [54, 54, 58]
        rgb[gone] = [150, 146, 128]
        # rust: the arches' lips and the sills, bubbling up the bottom of the doors
        rn = noise(Z.shape, 4, 40 + sx)
        fine = noise(Z.shape, 1.0, 41 + sx)
        for za in (Z_FAXLE, Z_RAXLE):
            d = np.sqrt((Z - za) ** 2 + (Y - WHEEL_R) ** 2) - ARCH_R
            lip = (d > 0) & (d < 0.6)
            rgb[lip] = rgb[lip] * 0.5
            m = (d > 0.2) & (d < 0.4 + 1.6 * rn) & (rn > 0.5 - 0.08 * (za > 0))
            rgb[m] = rust_rgb(0.6 * rn[m] + 0.4 * fine[m])
        sill = (Y < 5.0 + 1.6 * rn) & (rn > 0.56)
        rgb[sill] = rust_rgb(0.6 * rn[sill] + 0.4 * fine[sill])
        # the shut lines: doors (and the slider's track on the passenger's side), the hood's at the fender
        lines = [DOOR_Z0, DOOR_Z1] + ([SLIDE_Z0, SLIDE_Z1] if sx < 0 else [])
        for zl in lines:
            m = (np.abs(Z - zl) < 0.09) & (Y > 5.0) & (Y < 20.0)
            rgb[m] = rgb[m] * 0.35
        if sx < 0:
            m = (np.abs(Y - 18.6) < 0.18) & (Z > SLIDE_Z1) & (Z < 36.5)
            rgb[m] = [18, 18, 20]
        # road grime up from the bottom
        g = np.clip((8.5 - Y) / 5.0, 0, 1) * (0.5 + 0.5 * noise(Z.shape, 4, 50 + sx))
        rgb = rgb * (1 - 0.55 * g[..., None]) + np.array([88, 74, 56]) * 0.55 * g[..., None]
        im = Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8)).convert('RGBA')
        d = ImageDraw.Draw(im)

        def P(z, y):
            return ((z - Z_NOSE) / (Z_TAIL - Z_NOSE) * W, (SIDE_Y0 - y) / (SIDE_Y0 - SIDE_Y1) * H)
        # door handles: the front doors' near their back edge, the slider's at its front edge
        for hz in ([DOOR_Z1 - 3.2] + ([SLIDE_Z0 + 0.6] if sx < 0 else [])):
            d.rounded_rectangle([P(hz, 17.3), P(hz + 2.4, 16.5)], radius=3, fill=(20, 20, 22, 255))
            d.line([P(hz + 0.2, 17.25), P(hz + 2.2, 17.25)], fill=(70, 72, 78, 255), width=2)
        if sx > 0:                                                                       # the fuel door
            d.rounded_rectangle([P(24.6, 17.4), P(27.2, 15.0)], radius=4, outline=(18, 20, 28, 255), width=2)
        else:                                                                            # a key down the passenger's side
            pts = [P(z, 15.6 + 0.25 * math.sin(z * 0.7) + 0.1 * math.sin(z * 2.3)) for z in np.arange(-14, 24, 0.5)]
            d.line(pts, fill=(196, 204, 214, 255), width=2)
        im = im.resize((w, h), Image.LANCZOS)
        A.img.paste(im, (x0, y0))


def side_uv(p):
    x, y, z = p
    return region_uv(R_SIDE[1 if x >= 0 else -1], (z - Z_NOSE) / (Z_TAIL - Z_NOSE), float(np.clip((SIDE_Y0 - y) / (SIDE_Y0 - SIDE_Y1), 0, 1)))


def top_paint(region, zlo, zhi, seed, amount, extra=None):
    x0, y0, w, h = region
    S = 2
    W, H = w * S, h * S
    xs = -17 + (np.arange(W) + 0.5) / W * 34
    zs = zlo + (np.arange(H) + 0.5) / H * (zhi - zlo)
    X, Z = np.meshgrid(xs, zs)
    k = np.full(X.shape, 1.1) - 0.08 * (np.abs(X) / 17) ** 3
    m = peel(Z, X, seed, amount)
    rgb = faded_paint(k, 0.25 * noise(X.shape, 10, seed + 2), seed + 3)
    # where the clear coat has gone: dull chalky blue, the flakes' edges catching light
    dull = np.array([112, 124, 148], float) * (0.9 + 0.15 * noise(X.shape, 1, seed + 4))[..., None]
    rgb = rgb * (1 - m[..., None]) + dull * m[..., None]
    edge = (m > 0.2) & (m < 0.45)
    rgb[edge] = rgb[edge] * 0.75 + np.array([200, 206, 216]) * 0.25
    if extra:
        rgb = extra(X, Z, rgb)
    im = Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8)).convert('RGBA').resize((w, h), Image.LANCZOS)
    A.img.paste(im, (x0, y0))


def paint_hood():
    def extra(X, Z, rgb):
        # the dent: a shadow on its near side, a highlight on its far rim
        c = DENTS[0][0]
        d = np.sqrt(((X - c[0]) / 3.4) ** 2 + ((Z - c[2]) / 3.4) ** 2)
        rgb = rgb * (1 - 0.15 * np.exp(-(d / 0.7) ** 2))[..., None]
        cr = noise(X.shape, 0.8, 79) > 0.6
        m = cr & (d < 0.35)
        rgb[m] = [150, 156, 166]                                                   # the paint cracked where it bent
        # rust by the cowl and round the crumpled corner; leaves in the cowl
        rn = noise(X.shape, 1.5, 77)
        m = ((Z > Z_COWL - 1.6) | ((X > 12) & (Z < -41))) & (rn > 0.5)
        rgb[m] = rust_rgb(rn[m])
        lv = (Z > Z_COWL - 0.8) & (noise(X.shape, 0.8, 78) > 0.75)
        rgb[lv] = [96, 70, 30]
        # a bird got it
        for bx, bz in ((-7.0, -38.0), (-6.2, -37.4)):
            b = np.sqrt((X - bx) ** 2 + (Z - bz) ** 2) < 0.35
            rgb[b] = [230, 228, 220]
        # the hood's edge at the fender: a shut line
        rgb[np.abs(np.abs(X) - 15.7) < 0.08] *= 0.4
        return rgb
    top_paint(R_HOOD, Z_NOSE - 0.5, Z_COWL + 0.5, 60, 0.3, extra)


def hood_uv(p):
    x, y, z = p
    return region_uv(R_HOOD, (x + 17) / 34, (z - (Z_NOSE - 0.5)) / ((Z_COWL + 0.5) - (Z_NOSE - 0.5)))


def paint_roof():
    def extra(X, Z, rgb):
        c = DENTS[4][0]
        d = np.sqrt(((X - c[0]) / 5) ** 2 + ((Z - c[2]) / 5.5) ** 2)
        rgb = rgb * (1 - 0.18 * np.exp(-(d / 0.6) ** 2))[..., None]
        # rust where the rails' feet bolt on, streaking back
        rn = noise(X.shape, 1.2, 90)
        for fx in (-13, 13):
            for fz in (-6, 38):
                m = (np.sqrt((X - fx) ** 2 + ((Z - fz) * 0.6) ** 2) < 1.2 + rn) & (rn > 0.35)
                rgb[m] = rust_rgb(rn[m])
        return rgb
    top_paint(R_ROOF, Z_ROOF0 - 1, Z_ROOF1 + 1, 70, 0.42, extra)


def roof_uv(p):
    x, y, z = p
    return region_uv(R_ROOF, (x + 17) / 34, (z - (Z_ROOF0 - 1)) / ((Z_ROOF1 + 1) - (Z_ROOF0 - 1)))


FRONT_Y0, FRONT_Y1 = 15.5, 2.5


def paint_front():
    """The fascia (u across from the passenger's side, v down): the crosshair grille, the badge, the intake, the plate (one
    screw gone, hanging), the paint chipped by stones; the lamps are their own parts."""
    x0, y0, w, h = R_FRONT
    S = 2
    W, H = w * S, h * S
    xs = -18 + (np.arange(W) + 0.5) / W * 36
    ys = FRONT_Y0 - (np.arange(H) + 0.5) / H * (FRONT_Y0 - FRONT_Y1)
    X, Y = np.meshgrid(xs, ys)
    k = 0.8 + 0.2 * np.clip((Y - 3) / 11, 0, 1)
    rgb = faded_paint(k, 0.1 * noise(X.shape, 6, 3), 4)
    chips = noise(X.shape, 0.6, 5) > 0.82
    rgb[chips] = [176, 172, 164]
    rn = noise(X.shape, 1.2, 6)
    m = (Y < 5 + 1.5 * rn) & (rn > 0.5)
    rgb[m] = rust_rgb(rn[m])
    im = Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8)).convert('RGBA')
    d = ImageDraw.Draw(im)

    def P(x, y):
        return ((x + 18) / 36 * W, (FRONT_Y0 - y) / (FRONT_Y0 - FRONT_Y1) * H)
    # the grille: a black mesh in a chrome surround, the crosshair, the badge (the passenger's half of the surround gone dull)
    g0, g1 = P(-7, 13.4), P(7, 10.2)
    d.rounded_rectangle([g0, g1], radius=14, fill=(14, 14, 15, 255), outline=(176, 180, 186, 255), width=8)
    d.line([P(-6.6, 11.8), P(6.6, 11.8)], fill=(170, 174, 180, 255), width=8)
    d.line([P(0, 13.2), P(0, 10.4)], fill=(170, 174, 180, 255), width=8)
    d.ellipse([P(-1.1, 12.5), P(1.1, 11.1)], fill=(196, 200, 206, 255), outline=(120, 124, 130, 255), width=3)
    d.arc([g0, g1], 90, 270, fill=(110, 110, 112, 255), width=8)
    # the intake under the bumper line, the bumper's crease
    d.rounded_rectangle([P(-9, 6.4), P(9, 4.6)], radius=10, fill=(16, 16, 17, 255))
    d.line([P(-17, 8.6), P(17, 8.6)], fill=(26, 30, 44, 255), width=4)
    # the plate, hanging off one screw
    pl = Image.new('RGBA', (int(8 * W / 36), int(2.6 * H / (FRONT_Y0 - FRONT_Y1))), (226, 222, 206, 255))
    pd = ImageDraw.Draw(pl)
    pd.rectangle([0, 0, pl.width - 1, pl.height - 1], outline=(40, 60, 120, 255), width=4)
    pd.text((pl.width / 2, pl.height / 2), 'PAPON', fill=(36, 54, 120, 255), font=font(int(pl.height * 0.6)), anchor='mm')
    pl = pl.rotate(-9, expand=True, resample=Image.BICUBIC)
    im.alpha_composite(pl, (int(P(-4, 0)[0]), int(P(0, 8.1)[1])))
    A.img.paste(im.resize((w, h), Image.LANCZOS), (x0, y0))


def front_uv(p):
    return region_uv(R_FRONT, (p[0] + 18) / 36, float(np.clip((FRONT_Y0 - p[1]) / (FRONT_Y0 - FRONT_Y1), 0, 1)))


TAIL_Y0, TAIL_Y1 = 21.0, 3.5


def paint_tail():
    """The hatch's lower panel seen from behind (u from the driver's side... as gen_skyline's tail): the plate, the badges, the
    taco sticker and a peeling one, rust along its bottom, the handle."""
    x0, y0, w, h = R_TAIL
    S = 2
    W, H = w * S, h * S
    xs = 18 - (np.arange(W) + 0.5) / W * 36
    ys = TAIL_Y0 - (np.arange(H) + 0.5) / H * (TAIL_Y0 - TAIL_Y1)
    X, Y = np.meshgrid(xs, ys)
    k = 0.78 + 0.25 * np.clip((Y - 4) / 15, 0, 1)
    rgb = faded_paint(k, 0.2 * noise(X.shape, 6, 13), 14)
    rn = noise(X.shape, 1.3, 15)
    m = (Y < 8.5 + 2 * rn) & (rn > 0.45)
    rgb[m] = rust_rgb(rn[m])
    g = np.clip((10 - Y) / 6, 0, 1) * (0.5 + 0.5 * noise(X.shape, 4, 16))
    rgb = rgb * (1 - 0.5 * g[..., None]) + np.array([88, 74, 56]) * 0.5 * g[..., None]
    im = Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8)).convert('RGBA')
    d = ImageDraw.Draw(im)

    def P(x, y):
        return ((18 - x) / 36 * W, (TAIL_Y0 - y) / (TAIL_Y0 - TAIL_Y1) * H)
    d.rounded_rectangle([P(4.2, 13.2), P(-4.2, 9.2)], radius=8, fill=(214, 210, 194, 255), outline=(30, 44, 100, 255), width=5)
    d.text(((P(0, 0)[0]), P(0, 11.2)[1]), 'TACO 4U', fill=(36, 54, 120, 255), font=font(int(H * 0.12)), anchor='mm')
    d.rounded_rectangle([P(1.2, 16.6), P(-1.2, 15.6)], radius=6, fill=(160, 164, 170, 255))           # the handle
    d.text(P(-9.5, 15.4), 'CARAVAN', fill=(186, 190, 196, 255), font=font(int(H * 0.06)), anchor='mm')
    d.text(P(9.5, 15.4), 'DODG', fill=(186, 190, 196, 255), font=font(int(H * 0.06)), anchor='mm')   # the E fell off
    # the taco sticker, and an honor-roll one half peeled
    t0 = P(13.5, 7.8)
    d.rounded_rectangle([t0, P(6.5, 5.2)], radius=6, fill=(250, 244, 226, 255))
    cx, cy = P(10, 6.5)
    d.pieslice([cx - 26, cy - 20, cx + 26, cy + 32], 180, 360, fill=(232, 186, 80, 255))
    d.ellipse([cx - 18, cy - 12, cx - 6, cy], fill=(96, 178, 60, 255))
    d.ellipse([cx + 2, cy - 14, cx + 14, cy - 2], fill=(222, 62, 48, 255))
    d.polygon([P(-7, 7.8), P(-13.5, 7.8), P(-13.5, 5.6), P(-10.5, 5.2)], fill=(236, 236, 240, 255))
    d.text(P(-10.2, 6.7), 'MY POTATO', fill=(40, 40, 120, 255), font=font(int(H * 0.035)), anchor='mm')
    A.img.paste(im.resize((w, h), Image.LANCZOS), (x0, y0))


def tail_uv(p):
    return region_uv(R_TAIL, (18 - p[0]) / 36, float(np.clip((TAIL_Y0 - p[1]) / (TAIL_Y0 - TAIL_Y1), 0, 1)))


def paint_glass():
    """The windshield (cracked: a star where a stone hit the passenger's side, a long run across to the driver's) and the back
    glass (dirty, WASH ME written in it)."""
    x0, y0, w, h = R_WSHIELD
    S = 2
    W, H = w * S, h * S
    im = Image.new('RGBA', (W, H), (40, 52, 66, 108))
    d = ImageDraw.Draw(im)
    r = np.random.default_rng(81)
    # dust at the bottom where the wipers never reach, the wipers' arcs cleaner
    for yy in range(int(H * 0.88), H):
        d.line([(0, yy), (W, yy)], fill=(96, 88, 72, 150))
    for cx in (W * 0.3, W * 0.72):
        d.arc([cx - W * 0.28, H * 0.5, cx + W * 0.28, H * 1.5], 180, 360, fill=(70, 82, 96, 120), width=3)
    sx, sy = W * 0.28, H * 0.56                                       # u 0 is the passenger's side
    d.ellipse([sx - 5, sy - 5, sx + 5, sy + 5], fill=(220, 230, 240, 210))
    for k in range(9):
        a = 2 * math.pi * k / 9 + r.normal(0, 0.2)
        L = r.uniform(14, 40)
        pts = [(sx, sy)]
        for j in range(1, 5):
            pts.append((sx + math.cos(a) * L * j / 4 + r.normal(0, 1.5), sy + math.sin(a) * L * j / 4 + r.normal(0, 1.5)))
        d.line(pts, fill=(222, 232, 240, 200), width=2)
    pts = [(sx, sy)]
    x, y = sx, sy
    while x < W * 0.92:
        x += r.uniform(10, 22)
        y += r.normal(-1.5, 4)
        pts.append((x, y))
    d.line(pts, fill=(222, 232, 240, 190), width=2)
    A.img.paste(im.resize((w, h), Image.LANCZOS), (x0, y0))
    # the back glass
    x0, y0, w, h = R_BACKGLASS
    W, H = w * S, h * S
    n = noise((H, W), 3, 82)
    a = 150 + 70 * n
    rgb = np.stack([70 + 40 * n, 64 + 34 * n, 52 + 26 * n], -1)
    im = Image.fromarray(np.dstack([rgb, a]).astype(np.uint8), 'RGBA')
    d = ImageDraw.Draw(im)
    d.text((W / 2, H * 0.5), 'WASH ME', fill=(34, 46, 60, 96), font=font(int(H * 0.36)), anchor='mm')
    d.text((W * 0.78, H * 0.82), 'no', fill=(34, 46, 60, 96), font=font(int(H * 0.16)), anchor='mm')
    A.img.paste(im.resize((w, h), Image.LANCZOS), (x0, y0))


def paint_details():
    S = 2
    # tread: worn blocks
    x0, y0, w, h = R_TREAD
    im = Image.new('RGBA', (w, h), (30, 30, 31, 255))
    d = ImageDraw.Draw(im)
    for k in range(0, w, 7):
        d.line([(k, 0), (k + 3, h)], fill=(20, 20, 21, 255), width=2)
    d.line([(0, h * 0.5), (w, h * 0.5)], fill=(18, 18, 19, 255), width=2)
    A.img.paste(im, (x0, y0))
    x0, y0, w, h = R_SIDEWALL
    im = Image.new('RGBA', (w * 4, h * 4), (34, 34, 35, 255))
    d = ImageDraw.Draw(im)
    for k in range(2):
        d.text(((k + 0.5) * w * 2, h * 2), 'ROADMASTER  215/65 R16', fill=(70, 70, 72, 255), font=font(int(h * 4 * 0.3)), anchor='mm')
    A.img.paste(im.resize((w, h), Image.LANCZOS), (x0, y0))
    # the hubcap: silver plastic, seven slots, scuffed at its rim, cracked
    x0, y0, w, h = R_HUBCAP
    W, H = w * S, h * S
    yy, xx = np.mgrid[0:H, 0:W]
    dx, dy = (xx - W / 2) / (W / 2), (yy - H / 2) / (H / 2)
    rr, aa = np.sqrt(dx * dx + dy * dy), np.arctan2(dy, dx)
    v = 178 - 50 * rr + 18 * np.cos(aa * 1 - 0.8)
    slot = (rr > 0.42) & (rr < 0.8) & (np.cos(aa * 7) > 0.55)
    v = np.where(slot, 24, v)
    v = np.where(np.abs(rr - 0.88) < 0.03, v * 0.7, v)
    scuff = (rr > 0.9) & (noise((H, W), 1, 83) > 0.55)
    v = np.where(scuff, v * 0.6, v)
    rgb = np.stack([v, v * 1.01, v * 1.04], -1)
    im = Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8)).convert('RGBA')
    d = ImageDraw.Draw(im)
    d.ellipse([W * 0.42, H * 0.42, W * 0.58, H * 0.58], fill=(140, 144, 150, 255), outline=(90, 92, 96, 255), width=3)
    d.line([(W * 0.5, H * 0.08), (W * 0.56, H * 0.22), (W * 0.52, H * 0.34)], fill=(60, 60, 62, 255), width=3)
    A.img.paste(im.resize((w, h), Image.LANCZOS), (x0, y0))
    # the steel wheel under the missing hubcap: black, rusty, its holes, five lug nuts
    x0, y0, w, h = R_STEEL
    v = 44 - 10 * rr
    rgb = np.stack([v, v, v * 1.05], -1)
    rn = noise((H, W), 1.5, 84)
    m = (rn > 0.55) & (rr > 0.3)
    rgb[m] = rust_rgb(rn[m])
    im = Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8)).convert('RGBA')
    d = ImageDraw.Draw(im)
    for k in range(6):
        a = 2 * math.pi * k / 6
        c = (W / 2 + math.cos(a) * W * 0.3, H / 2 + math.sin(a) * H * 0.3)
        d.ellipse([c[0] - W * 0.06, c[1] - H * 0.06, c[0] + W * 0.06, c[1] + H * 0.06], fill=(8, 8, 9, 255))
    for k in range(5):
        a = 2 * math.pi * k / 5 + 0.3
        c = (W / 2 + math.cos(a) * W * 0.14, H / 2 + math.sin(a) * H * 0.14)
        d.ellipse([c[0] - W * 0.03, c[1] - H * 0.03, c[0] + W * 0.03, c[1] + H * 0.03], fill=(150, 150, 152, 255))
    d.ellipse([W * 0.45, H * 0.45, W * 0.55, H * 0.55], fill=(20, 20, 22, 255))
    A.img.paste(im.resize((w, h), Image.LANCZOS), (x0, y0))
    # seat cloth: a grey-beige weave with a little pattern, a coffee stain
    x0, y0, w, h = R_FABRIC
    yy, xx = np.mgrid[0:h, 0:w]
    v = 104 + 10 * ((xx // 2 + yy // 2) % 2) - 8 * ((xx // 8 + yy // 8) % 2) + 6 * noise((h, w), 0.6, 85)
    rgb = np.stack([v, v * 0.96, v * 0.88], -1)
    st = np.sqrt((xx - w * 0.62) ** 2 + (yy - h * 0.4) ** 2) < w * 0.12
    rgb[st] = rgb[st] * np.array([0.7, 0.6, 0.48])
    paste(R_FABRIC, rgb)
    # the torn one: foam showing, silver tape across it
    x0, y0, w, h = R_TORN
    yy, xx = np.mgrid[0:h, 0:w]
    v = 104 + 10 * ((xx // 2 + yy // 2) % 2)
    rgb = np.stack([v, v * 0.96, v * 0.88], -1)
    im = Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8)).convert('RGBA')
    d = ImageDraw.Draw(im)
    d.polygon([(w * 0.2, h * 0.3), (w * 0.5, h * 0.2), (w * 0.8, h * 0.5), (w * 0.45, h * 0.7)], fill=(222, 200, 120, 255))
    d.polygon([(w * 0.12, h * 0.38), (w * 0.88, h * 0.3), (w * 0.9, h * 0.52), (w * 0.14, h * 0.6)], fill=(168, 170, 172, 255))
    A.img.paste(im, (x0, y0))
    # the dash: grained grey plastic, cracked by the sun
    x0, y0, w, h = R_DASH
    v = 50 + 10 * noise((h, w), 0.7, 86)
    im = Image.fromarray(np.stack([v, v, v * 1.05], -1).astype(np.uint8)).convert('RGBA')
    d = ImageDraw.Draw(im)
    d.line([(w * 0.1, h * 0.3), (w * 0.35, h * 0.36), (w * 0.6, h * 0.3), (w * 0.9, h * 0.38)], fill=(24, 24, 26, 255), width=2)
    A.img.paste(im, (x0, y0))
    # the headliner: beige, sagging stains
    x0, y0, w, h = R_HEADLINER
    n = noise((h, w), 6, 87)
    v = 150 - 30 * np.clip(n - 0.55, 0, 1) * 3
    paste(R_HEADLINER, np.stack([v, v * 0.94, v * 0.84], -1))


# ---------------------------------------------------------------- the mesh
BONES = ['body', 'door_l', 'steering_wheel', 'dice', 'steer_fl', 'steer_fr', 'wheel_fl', 'wheel_fr', 'wheel_rl', 'wheel_rr', 'root']
gs.BONES = BONES
gs.B = {n: i for i, n in enumerate(BONES)}
M = gs.Mesh()
gs.M = M
sw, box, loft, revolve, disc, cylinder_z = gs.sw, gs.box, gs.loft, gs.revolve, gs.disc, gs.cylinder_z


def z_samples():
    zs = set(np.round(np.arange(Z_NOSE, Z_TAIL + 0.01, 1.0), 3))
    for za in (Z_FAXLE, Z_RAXLE):
        zs |= set(np.round(np.arange(za - ARCH_R, za + ARCH_R + 0.01, 0.5), 3))
    zs |= {Z_NOSE, Z_NOSE + 0.3, Z_NOSE + 0.8, Z_COWL, Z_ROOF0, Z_ROOF1, Z_DECK, DOOR_Z0, DOOR_Z1, Z_TAIL - 0.4, Z_TAIL}
    for a, b in GLASS_RUNS:
        zs |= {a, b}
    zs |= set(np.round(np.arange(Z_COWL, Z_ROOF0, 0.75), 3)) | set(np.round(np.arange(Z_ROOF1, Z_DECK, 0.4), 3))
    return sorted(z for z in zs if Z_NOSE <= z <= Z_TAIL)


# the body ring, right half: 0 bottom centre, 1, 2 under, 3 the rocker's round, 4..13 up the side, 14 the shoulder, 15 the top
# edge (the belt: the greenhouse sits on it; the hood's edge in front), 16, 17 to the top centre
SIDE_PTS = 10
BODY_N = 18
J_TOP = 15


def body_ring(z):
    w = float(HALF(z))
    t = float(TOP(z))
    yb = float(BOTTOM(z))
    arch = arch_floor(z)
    endk = max(0.0, min(1.0, (z - Z_NOSE) / 2.2, (Z_TAIL - z) / 1.4))
    if arch is not None:
        yb = max(yb, arch)
    side_lo = yb + 0.55
    side_hi = t - 0.9
    hood = z < Z_COWL + 0.3
    crown = 0.7 if hood else 0.4
    pts = [(0, yb), (w * 0.55, yb), (w - 1.6, yb), (w - 0.55, yb + 0.5)]
    for i in range(SIDE_PTS):
        f = i / (SIDE_PTS - 1)
        y = side_lo + f * max(side_hi - side_lo, 0.1)
        x = w - 0.4 * (1 - f) ** 3 - 0.35 * f ** 4
        if abs(y - CHAR) < 0.8:
            x += 0.12 * (1 - abs(y - CHAR) / 0.8)
        pts.append((x, y))
    pts += [(w - 0.45, t - 0.25), (w - 1.1, t), (w * 0.55, t + crown * 0.8), (0, t + crown)]
    out = []
    for i, (x, y) in enumerate(pts):
        if i >= 1:
            x = x - (1 - endk) * 1.4 * min(1.0, x / max(w, 1e-3))      # the nose and the tail rounded in plan
        out.append((x, y, z))
    return out


CAB_N = 7


def cabin_ring(z):
    h0 = body_ring(z)[J_TOP]
    wb, b = h0[0], h0[1]
    wr = float(ROOFW(z))
    y = roof_y(z)
    h = max(0.0, y - b)
    crown = 0.35 * min(1.0, h / 4)
    y1 = b + min(0.45, h * 0.15)
    y2 = b + max(h - 1.5, h * 0.6)
    y3 = b + max(h - 0.6, h * 0.84)
    y4 = b + max(h - 0.05, h * 0.97)
    x2 = wb + (wr + 0.3 - wb) * (1.0 if h > 1.6 else h / 1.6)
    pts = [(wb, b), (wb - 0.15, y1), (x2, y2), (wr + 0.1, y3), (wr - 1.1, y4), (wr * 0.5, y + crown * 0.7), (0, y + crown)]
    return [(x, yy, z) for x, yy in pts]


def mirrored(halves, side):
    rings = [[((-x if side < 0 else x), y, z) for (x, y, z) in h] for h in halves]
    if side < 0:
        rings = [list(reversed(r)) for r in rings]
    return [[bust(p) for p in r] for r in rings]


def in_glass(z):
    return any(a < z < b for a, b in GLASS_RUNS)


def ws_uv(p):
    x, y, z = p
    return region_uv(R_WSHIELD, (x + 16) / 32, float(np.clip((Z_ROOF0 - z) / (Z_ROOF0 - Z_COWL), 0, 1)))


def back_uv(p):
    x, y, z = p
    return region_uv(R_BACKGLASS, (15.5 - x) / 31, float(np.clip((z - Z_ROOF1) / (Z_DECK - Z_ROOF1), 0, 1)))


def build_body():
    zs = z_samples()
    halves = [body_ring(z) for z in zs]
    for side in (1, -1):
        rings = mirrored(halves, side)

        def ri(r):
            return r if side > 0 else BODY_N - 2 - r

        def mats(s, r):
            j = ri(r)
            z = 0.5 * (zs[s] + zs[s + 1])
            under_cabin = Z_COWL + 0.1 < z < Z_DECK - 0.1
            in_arch = arch_floor(z) is not None
            if j <= 2:
                return ('well' if in_arch else 'under', None, ())
            if j >= J_TOP and under_cabin:
                return None
            if j >= J_TOP - 1 and z < Z_COWL + 0.1:
                return ('paint', hood_uv, ('gloss',))
            if j >= J_TOP:
                return ('paint', side_uv, ('gloss',))
            return ('paint', side_uv, ('gloss',))

        def bone_of(s, r):
            z = 0.5 * (zs[s] + zs[s + 1])
            j = ri(r)
            if side > 0 and DOOR_Z0 <= z <= DOOR_Z1 and 4 <= j <= J_TOP - 1:
                return 'door_l'
            return 'body'

        def inner(s, r):
            z = 0.5 * (zs[s] + zs[s + 1])
            j = ri(r)
            if Z_COWL + 0.5 < z < Z_DECK - 0.5 and 4 <= j <= J_TOP - 1:
                return 'interior'
            return None
        creases = sorted([ri(c) for c in (3, J_TOP)] if side > 0 else [BODY_N - 1 - c for c in (3, J_TOP)])
        loft(rings, mats, bone_of, crease_r=creases, inner=inner)

    # the nose and the tail, closed by panels painted with the fascia and the hatch
    for end, z in (('front', zs[0]), ('tail', zs[-1])):
        h = body_ring(z)
        ring = [bust((-x, y, z)) for (x, y, _) in reversed(h)] + [bust((x, y, z)) for (x, y, _) in h[1:]]
        cy = 0.5 * (h[0][1] + h[-1][1])
        c = (0.0, cy, z + (-0.15 if end == 'front' else 0.1))
        n = (0, 0, -1) if end == 'front' else (0, 0, 1)
        for i in range(len(ring) - 1):
            a, b2 = ring[i], ring[i + 1]
            tri = [c, b2, a] if end == 'front' else [c, a, b2]
            uvs = [front_uv(p) if end == 'front' else tail_uv(p) for p in tri]
            M.quad(tri, [n] * 3, uvs, 'body', 'opaque', ('gloss',))


def build_cabin():
    zs = [z for z in z_samples() if Z_COWL <= z <= Z_DECK]
    halves = [cabin_ring(z) for z in zs]
    for side in (1, -1):
        rings = mirrored(halves, side)

        def ri(r):
            return r if side > 0 else CAB_N - 2 - r

        def mats(s, r):
            k = ri(r)
            z = 0.5 * (zs[s] + zs[s + 1])
            if k == 0:
                return ('trim', None, ())
            if k == 1:
                if in_glass(z):
                    return ('glass', None, ('gloss',))
                if z > GLASS_RUNS[-1][1]:
                    return ('paint', side_uv, ('gloss',))                  # the D pillar
                return ('trim', None, ())
            if k == 2:
                return ('trim', None, ()) if -24.5 < z < GLASS_RUNS[-1][1] + 0.5 else ('paint', side_uv, ('gloss',))
            if k == 3:
                return ('trim', None, ()) if z < Z_ROOF0 - 0.1 else ('paint', roof_uv, ('gloss',))
            if z < Z_ROOF0 - 0.1:
                return ('glass', ws_uv, ('gloss',))
            if z > Z_ROOF1 + 0.1:
                return ('glass', back_uv, ('gloss',))
            return ('paint', roof_uv, ('gloss',))

        def bone_of(s, r):
            z = 0.5 * (zs[s] + zs[s + 1])
            if side > 0 and DOOR_Z0 <= z <= DOOR_Z1 and ri(r) <= 2:
                return 'door_l'
            return 'body'

        def inner(s, r):
            k = ri(r)
            z = 0.5 * (zs[s] + zs[s + 1])
            if k >= 3 and Z_ROOF0 - 0.1 <= z <= Z_ROOF1 + 0.1:
                return ('headliner', lambda p: region_uv(R_HEADLINER, (p[0] + 16) / 32, (p[2] - Z_ROOF0) / (Z_ROOF1 - Z_ROOF0)))
            if k in (2, 3) or (k == 1 and not in_glass(z)):
                return 'trim'
            return None
        creases = sorted([ri(c) for c in (1, 3)] if side > 0 else [CAB_N - 1 - c for c in (1, 3)])
        cs = [zs.index(Z_ROOF0), zs.index(Z_ROOF1)]
        loft(rings, mats, bone_of, crease_r=creases, crease_s=cs, inner=inner)


def build_wheels():
    for name, sx, z in (('fl', 1, Z_FAXLE), ('fr', -1, Z_FAXLE), ('rl', 1, Z_RAXLE), ('rr', -1, Z_RAXLE)):
        bone = 'wheel_' + name
        spare = name == 'rr'                         # the space saver: narrow, on a black steel wheel
        tw = 2.6 if spare else TYRE_W
        c = (sx * WHEEL_X, WHEEL_R, z)
        hw = tw / 2
        rim_r = 3.9
        prof = [(-hw + 0.1, rim_r), (-hw - 0.1, rim_r + 0.8), (-hw, 5.5), (-hw + 0.4, 6.15), (-hw + 0.9, WHEEL_R),
                (hw - 0.9, WHEEL_R), (hw - 0.4, 6.15), (hw, 5.5), (hw + 0.1, rim_r + 0.8), (hw - 0.1, rim_r)]

        def tuv(i, a, k, prof=prof, sx=sx):
            if i == 4:
                return region_uv(R_TREAD, a, k)
            rr = prof[i][1] + (prof[i + 1][1] - prof[i][1]) * k
            return region_uv(R_SIDEWALL, a if sx > 0 else 1 - a, float(np.clip((WHEEL_R - rr) / (WHEEL_R - rim_r), 0, 1)))
        revolve(prof, c, 24, bone, lambda i: 'rubber', tuv, side=sx)
        face_x = sx * (WHEEL_X + hw - 0.3)
        revolve([(hw - 0.1, rim_r), (hw - 0.3, rim_r - 0.3), (-hw + 0.3, rim_r - 0.3)], c, 24, bone, lambda i: 'steel', side=sx)
        if name in ('fr', 'rl'):
            # a hubcap: a shallow dish over the wheel's face
            revolve([(hw - 0.05, rim_r - 0.1), (hw + 0.25, rim_r - 0.6)], c, 24, bone, lambda i: 'chrome', side=sx)
            disc((sx * (WHEEL_X + hw + 0.3), c[1], c[2]), rim_r - 0.55, 'x', sx, bone, uv_center_region=R_HUBCAP, seg=24)
        else:
            disc((face_x, c[1], c[2]), rim_r - 0.3, 'x', sx, bone, uv_center_region=R_STEEL, seg=20)
        disc((sx * (WHEEL_X - hw + 0.2), c[1], c[2]), rim_r - 0.3, 'x', -sx, bone, mat='steel', seg=16)


def build_wells():
    for z0 in (Z_FAXLE, Z_RAXLE):
        for sx in (1, -1):
            x_in, x_out = sx * 11.2, sx * 17.2
            seg = 14
            for j in range(seg):
                a0 = math.pi * (-0.08 + 1.16 * j / seg)
                a1 = math.pi * (-0.08 + 1.16 * (j + 1) / seg)
                r = ARCH_R - 0.05
                p = [(x_in, WHEEL_R + r * math.sin(a0), z0 + r * math.cos(a0)), (x_out, WHEEL_R + r * math.sin(a0), z0 + r * math.cos(a0)),
                     (x_out, WHEEL_R + r * math.sin(a1), z0 + r * math.cos(a1)), (x_in, WHEEL_R + r * math.sin(a1), z0 + r * math.cos(a1))]
                n = [(0, -math.sin(a), -math.cos(a)) for a in (a0, a0, a1, a1)]
                if sx < 0:
                    p, n = p[::-1], n[::-1]
                M.quad(p, n, sw('well'), 'body')
            box((min(x_in, x_in - sx * 0.3), 3.6, z0 - ARCH_R), (max(x_in, x_in - sx * 0.3), WHEEL_R + ARCH_R, z0 + ARCH_R), 'well')
    box((-15.5, 3.3, -43.0), (15.5, 3.7, 42.5), 'under')


def build_interior():
    fab = planar(R_FABRIC, 8.0)
    box((-16.0, 4.3, Z_COWL), (16.0, 4.9, 41.5), 'carpet')
    box((-16.0, 13.0, -28.0), (16.0, 19.4, -22.0), 'dash', bevel=1.0, uvface=planar(R_DASH, 4.0))
    box((3.5, 19.0, -26.5), (12.5, 20.4, -22.6), 'dash', bevel=0.6)                        # the binnacle's hood
    box((-2.4, 9.5, -24.0), (2.4, 16.5, -18.0), 'dash', bevel=0.6)                          # the centre stack
    box((7.0, 17.6, -23.2), (9.0, 19.6, -19.4), 'trim', bevel=0.4, rot=(-35, 0, 0), pivot=(8, 18.6, -21))   # the column
    # front seats: cushion, back (reclined), headrest; the passenger's torn and taped
    for x0, x1, torn in ((3.0, 13.0, False), (-13.0, -3.0, True)):
        box((x0, 7.0, -14.0), (x1, 12.0, -6.0), 'interior', bevel=1.2, uvface=planar(R_TORN, 6.0) if torn else fab)
        box((x0, 12.0, -6.4), (x1, 25.0, -4.0), 'interior', bevel=1.0, uvface=fab, rot=(10, 0, 0), pivot=(0, 12, -5))
        box((x0 + 2.5, 25.4, -5.0), (x1 - 2.5, 28.2, -3.2), 'interior', bevel=0.8, uvface=fab, rot=(10, 0, 0), pivot=(0, 12, -5))
    for z0 in (4.0, 24.0):                                                                    # the benches
        box((-14.0, 7.0, z0), (14.0, 12.0, z0 + 7.5), 'interior', bevel=1.2, uvface=fab)
        box((-14.0, 12.0, z0 + 7.4), (14.0, 23.0, z0 + 9.6), 'interior', bevel=1.0, uvface=fab, rot=(8, 0, 0), pivot=(0, 12, z0 + 8.5))
    # trash: a soda cup in the console, a fast food bag on the passenger's floor, a taco wrapper on the dash
    box((-0.9, 12.0, -16.0), (0.9, 15.4, -14.2), 'cup', bevel=0.3)
    box((-0.95, 15.4, -16.05), (0.95, 15.8, -14.15), 'cup_lid', bevel=0.15)
    box((-11.0, 4.9, -19.0), (-6.5, 8.6, -15.6), 'paper', bevel=0.3, rot=(0, 25, 8))
    box((-12.5, 19.4, -26.0), (-9.0, 19.7, -23.5), 'paper', rot=(0, -20, 0))
    # the rear-view mirror
    box((-2.2, 28.0, -13.2), (2.2, 29.4, -12.2), 'trim', bevel=0.3)
    box((-0.3, 29.4, -12.9), (0.3, 30.8, -12.5), 'trim')


def build_steering_wheel():
    """A three-spoke wheel on its bone (the rig tilts it), its rim a torus round z."""
    cx, cy, cz = 8.0, 21.5, -19.0
    R, r = 3.2, 0.42
    seg, ring = 22, 6
    for i in range(seg):
        a0, a1 = 2 * math.pi * i / seg, 2 * math.pi * (i + 1) / seg
        for j in range(ring):
            b0, b1 = 2 * math.pi * j / ring, 2 * math.pi * (j + 1) / ring
            pts, nrm = [], []
            for a, b in ((a0, b0), (a1, b0), (a1, b1), (a0, b1)):
                n = (math.cos(a) * math.cos(b), math.sin(a) * math.cos(b), math.sin(b))
                pts.append((cx + math.cos(a) * (R + r * math.cos(b)), cy + math.sin(a) * (R + r * math.cos(b)), cz + r * math.sin(b)))
                nrm.append(n)
            M.quad(pts[::-1], nrm[::-1], sw('trim'), 'steering_wheel')
    for a in (0, 180, 270):
        box((cx - 0.3, cy - 0.35, cz - 0.3), (cx + R, cy + 0.35, cz + 0.3), 'trim', 'steering_wheel', rot=(0, 0, a), pivot=(cx, cy, cz))
    box((cx - 1.1, cy - 1.1, cz - 0.6), (cx + 1.1, cy + 1.1, cz + 0.3), 'dash', 'steering_wheel', bevel=0.5)


def build_details():
    # the cowl and the wipers lying on the glass
    box((-15.5, 18.6, -28.2), (15.5, 19.4, -26.6), 'trim')
    for x0 in (-13.0, 1.0):
        box((x0, 19.3, -27.0), (x0 + 11.0, 19.7, -26.6), 'trim', rot=(-40, 0, 6), pivot=(x0, 19.5, -26.8))
    # headlamps wrapping the corners (the passenger's yellowed), the amber markers round them
    for sx, mat in ((1, 'lamp_white'), (-1, 'lamp_haze')):
        x0, x1 = (8.0, 15.4) if sx > 0 else (-15.4, -8.0)
        box((x0, 10.6, -44.6), (x1, 14.0, -41.8), mat, bevel=0.6, extra=('lamps',))
        mx0, mx1 = (14.8, 16.2) if sx > 0 else (-16.2, -14.8)
        box((mx0, 10.8, -42.6), (mx1, 13.6, -40.0), 'lamp_amber', bevel=0.4, extra=('lamps',))
    # bumpers: the front's chin, cracked off on the driver's corner; the rear's sagging off the passenger's side
    box((-15.6, 2.6, -45.0), (12.0, 4.4, -41.0), 'clad', bevel=0.5)
    box((-16.6, 3.9, 42.6), (16.6, 8.2, 45.6), 'clad', bevel=0.8, rot=(0, 0, 2.6), pivot=(16.6, 8.0, 44.0))
    box((-9.6, 3.8, 42.0), (-8.0, 5.0, 46.8), 'rust', bevel=0.3)                             # the exhaust, rusted
    # tail lamps up the D pillars' corners: the passenger's taped back in
    for sx in (1, -1):
        x0, x1 = (13.6, 16.8) if sx > 0 else (-16.8, -13.6)
        box((x0, 12.0, 41.4), (x1, 26.0, 43.6), 'lamp_red', bevel=0.6, extra=('lamps', 'brake'))
        box((x0 + 0.3, 12.6, 43.4), (x1 - 0.3, 14.6, 43.8), 'reverse', bevel=0.2)
    for y in (15.5, 19.5, 23.0):
        box((-17.0, y, 42.9), (-13.4, y + 1.2, 44.0), 'tape', rot=(0, 0, 8 - y * 0.4), pivot=(-15.2, y + 0.6, 43.4))
    # mirrors: the driver's, the passenger's hanging by tape, its glass gone
    box((16.6, 19.6, -20.4), (20.0, 22.8, -18.6), 'trim', bevel=0.5)
    box((19.0, 19.9, -18.7), (19.9, 22.5, -18.5), 'mirror')
    box((-20.0, 18.6, -20.4), (-16.6, 21.8, -18.6), 'trim', bevel=0.5, rot=(0, 0, -28), pivot=(-16.6, 21.8, -19.5))
    box((-17.4, 20.0, -20.6), (-16.0, 22.4, -18.4), 'tape', rot=(0, 0, -10), pivot=(-16.6, 21.2, -19.5))
    # roof rails, a cross bar bent in the middle
    for x0 in (12.2, -14.2):
        box((x0, ROOF_H - 0.2, -6.0), (x0 + 2.0, ROOF_H + 1.0, 38.0), 'trim', bevel=0.4)
    box((-12.2, ROOF_H + 0.9, 9.6), (0.0, ROOF_H + 1.5, 10.8), 'trim', bevel=0.2, rot=(0, 0, -4), pivot=(-12.2, ROOF_H + 1.2, 10.2))
    box((0.0, ROOF_H + 0.9, 9.6), (12.2, ROOF_H + 1.5, 10.8), 'trim', bevel=0.2, rot=(0, 0, 4), pivot=(12.2, ROOF_H + 1.2, 10.2))
    # the mast antenna on the passenger's fender, bent over
    box((-15.85, 17.0, -33.25), (-15.35, 24.2, -32.75), 'black')
    box((-15.85, 23.9, -33.25), (-15.35, 28.9, -32.75), 'black', rot=(0, 0, 50), pivot=(-15.6, 24.0, -33.0))


def build_dice():
    box((-0.08, 25.4, -12.1), (0.08, 29.0, -11.9), 'string', 'dice')
    for (x, y, z), rot in (((-1.0, 24.2, -12.0), (20, 30, 10)), ((0.9, 23.6, -11.7), (-15, -20, 25))):
        box((x - 0.9, y - 0.9, z - 0.9), (x + 0.9, y + 0.9, z + 0.9), 'dice', 'dice', bevel=0.25, rot=rot, pivot=(x, y, z))


def build():
    paint_hood()
    paint_roof()
    paint_front()
    paint_tail()
    paint_glass()
    paint_details()
    paint_sides()
    build_body()
    build_cabin()
    build_wells()
    build_interior()
    build_steering_wheel()
    build_wheels()
    build_details()
    build_dice()


# ---------------------------------------------------------------- the rig and the files
def rig():
    def bone(name, pivot, parent=None, rotation=None):
        b = {'name': name, 'pivot': [float(v) for v in pivot]}
        if parent:
            b['parent'] = parent
        if rotation:
            b['rotation'] = [float(v) for v in rotation]
        return b
    bones = [bone('root', (0, 0, 0)), bone('body', (0, 8, 0), 'root'), bone('door_l', (17, 13, DOOR_Z0), 'body'),
             bone('steering_wheel', (8, 21, -19), 'body', rotation=(-35, 0, 0)), bone('dice', (0, 29, -11.5), 'body')]
    for name, sx, z, steer in (('fl', 1, Z_FAXLE, True), ('fr', -1, Z_FAXLE, True), ('rl', 1, Z_RAXLE, False), ('rr', -1, Z_RAXLE, False)):
        parent = 'root'
        if steer:
            parent = 'steer_' + name
            bones.append(bone(parent, (sx * WHEEL_X, WHEEL_R, z), 'root'))
        bones.append(bone('wheel_' + name, (sx * WHEEL_X, WHEEL_R, z), parent))
    return {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.caravan', 'texture_width': TEX, 'texture_height': TEX,
                        'visible_bounds_width': 7, 'visible_bounds_height': 3.5, 'visible_bounds_offset': [0, 1.2, 0]},
        'bones': bones}]}


def write_mesh():
    order = ['opaque', 'glass']
    flagged = ['lamps', 'brake', 'gloss']
    idx, groups = [], {}
    for g in order + flagged:
        groups[g] = [len(idx), len(M.groups.get(g, []))]
        idx.extend(M.groups.get(g, []))
    pos = [round(v, 4) for p in M.pos for v in p]
    nrm = [round(v, 3) for n in M.nrm for v in n]
    uv = [round(v, 5) for t in M.uv for v in (t[0], 1 - t[1])]
    joints, weights = [], []
    for b in M.bone:
        joints += [b, 0]
        weights += [1.0, 0.0]
    mesh = {'credit': 'tools/gen_caravan.py', 'texture': 'papon:textures/entity/caravan.png', 'bones': BONES, 'corners': 4,
            'groups': groups, 'positions': pos, 'normals': nrm, 'uvs': uv, 'indices': idx, 'joints': joints, 'weights': weights}
    out = os.path.join(ASSETS, 'meshes/caravan.json')
    with open(out, 'w', newline='\n') as f:
        json.dump(mesh, f, separators=(',', ':'))
    print(out, len(M.pos), 'vertices', len(idx) // 4, 'quads drawn', {k: v[1] // 4 for k, v in groups.items()})
    geo = os.path.join(ASSETS, 'geo/entity/caravan.geo.json')
    with open(geo, 'w', newline='\n') as f:
        json.dump(rig(), f, separators=(',', ':'))
    print(geo)
    A.img.save(os.path.join(ASSETS, 'textures/entity/caravan.png'))
    A.glow.save(os.path.join(ASSETS, 'textures/entity/caravan_lamps.png'))
    print('textures/entity/caravan.png, caravan_lamps.png')


# ---------------------------------------------------------------- animations
def animations():
    def kf(pairs):
        return {('%.4g' % t if t else '0.0'): {'vector': v} for t, v in pairs}
    # the van's driver's door (door_l, on the model's +X): the mirror of the Skyline's, so +62 swings it out in the game (2026-12-17,
    # the user, of the finale: "the cardoor opens the wrong way, it opens inwards instead of outwards")
    door_out = [0, 62, 0]
    # the Skyline's driver's door (right-hand drive, gen_skyline.py: door_r, on the model's -X). GeckoLib negates an
    # animation's Y rotation and the cubes' x: +62 here turned its back edge into the cabin (2026-10-06, the user: "the
    # door opens in towards the car"); -62 swings it out
    door_out_r = [0, -62, 0]
    anims = {
        'animation.caravan.door_open': {
            'loop': 'hold_on_last_frame', 'animation_length': 0.5,
            'bones': {'door_l': {'rotation': {
                '0.0': {'vector': [0, 0, 0]},
                '0.35': {'vector': [0, 66, 0], 'easing': 'easeOutQuad'},
                '0.5': {'vector': door_out, 'easing': 'easeOutBack'}}},
                'door_r': {'rotation': {
                    '0.0': {'vector': [0, 0, 0]},
                    '0.35': {'vector': [0, -66, 0], 'easing': 'easeOutQuad'},
                    '0.5': {'vector': door_out_r, 'easing': 'easeOutBack'}}}},
            'sound_effects': {'0.0': {'effect': 'door_open'}},
        },
        'animation.caravan.door_close': {
            'loop': 'hold_on_last_frame', 'animation_length': 0.5,
            'bones': {
                'door_l': {'rotation': {
                    '0.0': {'vector': door_out},
                    '0.3': {'vector': [0, 0, 0], 'easing': 'easeInQuad'},
                    '0.5': {'vector': [0, 0, 0]}}},
                'door_r': {'rotation': {
                    '0.0': {'vector': door_out_r},
                    '0.3': {'vector': [0, 0, 0], 'easing': 'easeInQuad'},
                    '0.5': {'vector': [0, 0, 0]}}},
                'body': {'rotation': kf([(0, [0, 0, 0]), (0.3, [0, 0, 0]), (0.36, [0, 0, 1.2]), (0.5, [0, 0, 0])])}},
            'sound_effects': {'0.3': {'effect': 'door_close'}},
        },
        # engine running: a fast idle shudder through the body
        'animation.caravan.engine_idle': {
            'loop': True, 'animation_length': 0.4,
            'bones': {'body': {'position': kf([(0, [0, 0, 0]), (0.1, [0, 0.12, 0]), (0.2, [0, 0, 0]),
                                                (0.3, [0, 0.1, 0]), (0.4, [0, 0, 0])])}},
        },
        'animation.caravan.parked': {
            'loop': True, 'animation_length': 1.0,
            'bones': {'body': {'position': kf([(0, [0, 0, 0])])}},
        },
    }
    return {'format_version': '1.8.0', 'animations': anims}



def main():
    build()
    write_mesh()
    anim = os.path.join(ASSETS, 'animations/entity/caravan.animation.json')
    with open(anim, 'w', newline='\n') as f:
        json.dump(animations(), f, separators=(',', ':'))
    print(anim)


if __name__ == '__main__':
    main()
