#!/usr/bin/env python3
"""The dead of phase four as they are painted (2026-12-22): the Walking Crops Papon turned to old bone, and that skull iced like a
sugar one, in the colours he always wore dead: marigold and pink petals turn about round the sockets, purple swirls on the cheeks,
marigolds on the brow, the temples, the crown of the head and between the shoulders, ribs round the back, and the stitched mouth he
always had. Arms, hands and legs bare bone: no dark marks on them (the user), and the bone never white (the user: "boney").

Used by gen_muertos.turned (the band, the fans, the muchachas) and gen_muertos_papon (Papon, the Final Guardian). Every tone comes
off a hue-shifted ramp (codixel's P.hueRamp: the dark end cooler, the light end warmer); no random noise anywhere. All on the wkcr
sheet's box UV, one texel a unit. Rects are (x, y, w, h) on the sheet.
"""
import colorsys
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

BONE = [(126, 112, 92), (176, 164, 136), (206, 197, 175), (226, 219, 201), (240, 234, 217)]      # dark to light: old bone, not white
MOTTLE = [(216, 208, 189), (234, 227, 210)]          # the steps between the last three
INK = (22, 16, 28)
HOLLOW = (66, 54, 52)          # between two ribs: dark, not black
MARIGOLD = [(178, 60, 22), (255, 150, 24), (255, 208, 64), (255, 226, 120)]
ROSA = [(124, 24, 96), (236, 46, 140), (244, 104, 150)]
TURQ = [(24, 92, 118), (34, 176, 176), (112, 224, 196)]
PURPLE = [(62, 34, 108), (122, 44, 186), (186, 112, 206)]
JADE = [(18, 78, 78), (28, 146, 108), (62, 210, 130), (150, 240, 176)]
RED = [(110, 20, 44), (190, 34, 40), (232, 92, 64)]
GOLD = [(104, 44, 26), (164, 88, 28), (218, 150, 34), (246, 204, 78), (255, 240, 166)]
LEAF = [(30, 84, 62), (52, 146, 66)]

# what they wear: (a hat's edge, its light, its band, a second colour)
FIESTA = {
    'marigold': (MARIGOLD[1], MARIGOLD[2], ROSA[1], TURQ[1]),
    'turquesa': (TURQ[1], TURQ[2], MARIGOLD[1], ROSA[1]),
    'rosa': (ROSA[1], ROSA[2], PURPLE[1], MARIGOLD[1]),
    'morado': (PURPLE[1], PURPLE[2], ROSA[1], TURQ[1]),
}
SOUL = ((40, 226, 255), (40, 226, 255), (210, 255, 255))        # the light in the dead's eyes
GUARDIAN = ((28, 170, 96), (110, 255, 150), (226, 255, 228))

# the sugar skull: K a hole in it, a A the petals round his eyes (marigold and pink, turn about), f its flowers' petals (h in the
# light), m their hearts, v the purple (swirls, dots, leaves), . bare bone (his own light and shade)
SKULL = [
    '.......hh.......',
    '.AAaAAfmmfAAaAA.',
    'aAKKKAaffaAKKKAa',                 # the sockets are where they always were: his eyes sit in the middle of them
    'aKKKKKa..aKKKKKa',
    'aKKKKKA..AKKKKKa',
    'AKKKKKA..AKKKKKA',
    'AaKKKaA..AaKKKaA',
    '.aaAaa....aaAaa.',
    '.......KK.......',
    '.vv...KKKK...vv.',
    'v.....K..K.....v',
    'v.v..........v.v',
    '.v............v.',
    '................',
    '..K.K.K.K.K.K.K.',                 # the mouth his skull always had: a line, stitches over and under it
    '..KKKKKKKKKKKKK.',
    '..K.K.K.K.K.K.K.',
    '.v............v.',
    '..v..........v..',
    '....v.v..v.v....',
]
FLOWER = ['.h.h.', 'hfffh', '.fmf.', 'hfffh', '.h.h.']
ROSETTE = ['...v.hh.v...',
           '....hffh....',
           '..hh.ff.hh..',
           'v.hffffffh.v',
           '.h.ffmmff.h.',
           'hfffmmmmfffh',
           'hfffmmmmfffh',
           '.h.ffmmff.h.',
           'v.hffffffh.v',
           '..hh.ff.hh..',
           '....hffh....',
           '...v.hh.v...']

_BASE = None


def base():
    """The wkcr Papon's own sheet: his light and shade, wherever the skin being painted was baked or tinted."""
    global _BASE
    if _BASE is None:
        im = np.asarray(Image.open(os.path.join(ROOT, 'tools/src/papon_base.png')).convert('RGBA')).astype(float)
        _BASE = 0.3 * im[..., 0] + 0.59 * im[..., 1] + 0.11 * im[..., 2]
    return _BASE


def tone(lum):
    """His skin's light (its few flat tones) as the bone's: every one of them kept, the mottle of old bone, folds a step or two down."""
    for step, c in ((159, BONE[4]), (150, MOTTLE[1]), (141, BONE[3]), (132, MOTTLE[0])):
        if lum > step:
            return c
    return BONE[2]


def is_skin(px):
    if px[3] == 0:
        return False
    h, s, v = colorsys.rgb_to_hsv(*(c / 255 for c in px[:3]))
    return 0.04 <= h <= 0.17 and s > 0.25 and v > 0.25


def bleach(img, rects, src=None):
    """Bone, all of it: every texel of these rects white, his own light and shade kept as the bone's ({@code src}: the sheet that
    light is read from; his base sheet where the rect lies on it, else the texels themselves, against the lightest of them)."""
    b = base()
    for x0, y0, w, h in rects:
        block = img[y0:y0 + h, x0:x0 + w]
        lum = block[..., :3].astype(float) @ np.array([0.3, 0.59, 0.11])
        wkcr = y0 + h <= 50 and x0 + w <= 64
        top = np.percentile(lum[block[..., 3] > 0], 60) if (block[..., 3] > 0).any() else 1
        for y in range(block.shape[0]):
            for x in range(block.shape[1]):
                if block[y, x, 3]:
                    block[y, x, :3] = tone(b[y0 + y, x0 + x] if wkcr else 162 * lum[y, x] / max(1, top))


def put(img, x, y, c):
    if 0 <= y < img.shape[0] and 0 <= x < img.shape[1]:
        img[y, x, :3] = c
        img[y, x, 3] = 255


PAINTS = {'K': INK, 'a': MARIGOLD[1], 'A': ROSA[1], 'f': MARIGOLD[1], 'h': MARIGOLD[2], 'm': ROSA[1], 'v': PURPLE[1]}


def stamp(img, x0, y0, art):
    c = PAINTS
    for y, row in enumerate(art):
        for x, k in enumerate(row):
            if k in c:
                put(img, x0 + x, y0 + y, c[k])


def face(img, u, v, w=16, h=20, d=16, eyes=SOUL, glow=None, chin=True, hair=False):
    """The skull on the front of a body whose box UV starts at (u, v) (bleached already); {@code chin}: the dots under his mouth
    (not where his scar or a bow tie is); {@code hair}: he has some, round his head and on top, so no flowers there."""
    fx, fy = u + d, v + d
    lum = base()
    for r in range(h):
        for x in range(w):
            k = SKULL[r][x]
            if r > 16 and not chin:
                k = '.'
            # his painted eyes and mouth are gone; what is left of his face is bone in his own light
            c = BONE[4] if r in (4, 13) and k == '.' else tone(lum[16 + r, 16 + x])
            put(img, fx + x, fy + r, PAINTS.get(k, c))
    # a light deep in each socket, two by two, its glint on the upper left
    if eyes:
        for cx in (2, 11):
            for dx, dy, e in ((0, 0, 2), (1, 0, 0), (0, 1, 0), (1, 1, 0)):
                put(img, fx + cx + dx, fy + 3 + dy, eyes[e])
                if glow is not None:
                    glow[fy + 3 + dy, fx + cx + dx] = np.append(eyes[e], 255)
    if hair:
        return
    stamp(img, u + d - 7, fy + 4, FLOWER)               # a flower at each temple
    stamp(img, u + d + w + 2, fy + 4, FLOWER)
    stamp(img, u + d + 2, v + 2, ROSETTE)                # a great one on the crown of his head


def ribs(img, u, v, w=16, h=20, d=16, hair=False):
    """The ribcage round his back and sides: the spine a column of blocks, dark between the ribs, each gap bending down as it comes
    round him and closing before it reaches his face."""
    y0 = v + d
    bx = u + 2 * d + w                      # the back face
    for r in range(3, h):                   # the spine
        k = (r - 3) % 3
        put(img, bx + 7, y0 + r, HOLLOW if k == 2 else BONE[4])
        put(img, bx + 8, y0 + r, HOLLOW if k == 2 else BONE[2])
        put(img, bx + 6, y0 + r, BONE[3] if k == 0 else HOLLOW if 4 <= r < 17 else BONE[2])
        put(img, bx + 9, y0 + r, BONE[2] if k == 0 else HOLLOW if 4 <= r < 17 else BONE[2])

    def at(s, i):                           # i texels out from the spine, round the corner onto his side
        x = bx + (5 - i if s < 0 else 10 + i)
        return u + 2 * d + w - (bx - x) if x < bx else u + (x - bx - w) if x >= bx + w else x
    for r, reach in ((4, 8), (7, 8), (10, 15), (13, 13))[2 if hair else 0:]:       # the upper two close short of the flower at his temple
        for s in (-1, 1):
            for i in range(reach):
                y = y0 + r + (0 if i < 3 else 1 if i < 9 else 2)
                put(img, at(s, i), y, HOLLOW if i < reach - 2 else BONE[0])
                put(img, at(s, i), y + 1, BONE[1] if i < reach - 1 else BONE[2])       # the lower rib's top, in the shade of the gap
                put(img, at(s, i), y + 2, BONE[4])
    # a flower between his shoulders, over the spine
    if not hair:
        stamp(img, bx + 5, y0 + 4, [r[:3] + r[2] + r[3:] for r in FLOWER])


def sides(u, v, w, h, d):
    """The four upright faces of a box UV cube."""
    return [(u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + 2 * d + w, v + d, w, h)]
