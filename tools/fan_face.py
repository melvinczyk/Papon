#!/usr/bin/env python3
"""The stands' faces (2026-12-25, the user: "just make a normal moving mouth like papon or the mariachi has"): the mariachi's own mouth on arena_fan, bone for bone and pixel for
pixel (gen_band.mouth_rig: mouth > lip_up, mouth_in, teeth, lip_low > tongue), with Papon's corners (gen_vendor.face_rig: they drop for a sob), his eyelids, eyes that look about
(tools/band_eyes.py) and tears. The painted mouth goes. Moved by client/FanFace.
python3.11 tools/fan_face.py   (gen_band.py and gen_muertos.py band run it last)"""
import json
import os

import numpy as np
from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/papon')
ROW = 100                                                     # free on all four sheets
FACE = 16                                                     # the body's box: its front starts at (16, 16)
SHEETS = {'arena_fan': 'mariachi', 'arena_fan_muertos': 'mariachi_muertos', 'arena_fan_muertos_1': 'mariachi_muertos', 'arena_fan_muertos_2': 'mariachi_muertos'}
OURS = ('mouth', 'lip_up', 'mouth_in', 'teeth', 'lip_low', 'tongue', 'mouth_corner_r', 'mouth_corner_l', 'eye_r', 'eye_l', 'lid_r', 'lid_l', 'tear_r', 'tear_l', 'drop_r', 'drop_l')
# bone: parent, pivot, origin, size, u, where the mariachi has the same box
BOXES = {
    'lip_up': ('mouth', (0, 10.5, -8), (-5, 10, -8.16), (10, 1, 1), 0, (64, 0)),
    'mouth_in': ('mouth', (0, 10, -8), (-4, 9, -8.06), (8, 1, 1), 24, (86, 0)),
    'teeth': ('mouth', (0, 10, -8), (-3.5, 9.4, -8.1), (7, 1, 1), 44, (104, 0)),
    'lip_low': ('mouth', (0, 10, -8), (-4.5, 9.3, -8.15), (9, 1, 1), 62, (120, 0)),
    'tongue': ('lip_low', (0, 9.5, -8), (-2, 9.4, -8.08), (4, 1, 1), 84, (140, 0)),
    'mouth_corner_r': ('mouth', (-4.5, 10.5, -8), (-5, 10, -8.18), (1, 1, 1), 96, None),
    'mouth_corner_l': ('mouth', (4.5, 10.5, -8), (4, 10, -8.18), (1, 1, 1), 96, None),
    'lid_r': ('body', (-4.5, 21, -8), (-7, 18, -8.09), (5, 3, 1), 102, (234, 0)),
    'lid_l': ('body', (4.5, 21, -8), (2, 18, -8.09), (5, 3, 1), 102, (234, 0)),
}
EYE, TEAR = (120, ROW), (124, ROW)


def geo():
    path = os.path.join(ASSETS, 'geo/entity/arena_fan.geo.json')
    g = json.load(open(path))
    bones = g['minecraft:geometry'][0]['bones']
    bones[:] = [b for b in bones if b['name'] not in OURS]
    i = next(i for i, b in enumerate(bones) if b['name'] == 'body') + 1
    new = [{'name': 'mouth', 'pivot': [0.0, 10.5, -8.0], 'parent': 'body'}]
    for n, (parent, pivot, o, s, u, _) in BOXES.items():
        new.append({'name': n, 'pivot': [float(v) for v in pivot], 'parent': parent, 'cubes': [{'origin': [float(v) for v in o], 'size': [float(v) for v in s], 'uv': [u, ROW]}]})
    flat = lambda n, piv, o, s, uv, px: {'name': n, 'pivot': piv, 'parent': 'body', 'cubes': [{'origin': o, 'size': [*s, 0.0], 'uv': {'north': {'uv': list(uv), 'uv_size': px}}}]}
    for n, x in (('eye_r', -6.0), ('eye_l', 3.0)):
        new.append(flat(n, [x + 1, 20.0, -8.0], [x, 19.0, -8.06], [2.0, 2.0], EYE, [2, 2]))
    for n, x in (('tear_r', -5.9), ('tear_l', 5.0), ('drop_r', -4.6), ('drop_l', 3.7)):             # one that runs: a bead, and its wet way behind it (client/FanFace, Tears)
        new.append(flat(n, [x + .45, 18.7, -8.0], [x, 14.5, -8.2], [.9, 4.2], TEAR, [1, 8]))
    bones[i:i] = new
    with open(path, 'w', newline='\n') as f:
        json.dump(g, f, separators=(',', ':'))


def sheet(name, of):
    path = os.path.join(ASSETS, 'textures/entity/%s.png' % name)
    im = np.asarray(Image.open(path).convert('RGBA')).copy()
    band = np.asarray(Image.open(os.path.join(ASSETS, 'textures/entity/%s.png' % of)).convert('RGBA'))
    f, dead = FACE, of != 'mariachi'
    if not (im[ROW:ROW + 10, :130, 3] > 0).any():
        # the eyes off the face and onto their plate; and the mouth off it
        plate = np.zeros((2, 2, 4), np.uint8)
        if dead:
            plate[:] = im[f + 3:f + 5, f + 2:f + 4]
            for x in (2, 11):
                im[f + 3:f + 5, f + x:f + x + 2] = im[f + 5, f + 3]
            im[f + 14:f + 17, f + 1:f + 15] = im[f + 13, f + 1:f + 15]
        else:
            plate[1, 1] = im[f + 4, f + 3]
            for x in (3, 12):
                im[f + 4, f + x] = im[f + 4, f + 2]
            im[f + 13:f + 15, f + 2:f + 14] = band[f + 13:f + 15, f + 2:f + 14]
        im[EYE[1]:EYE[1] + 2, EYE[0]:EYE[0] + 2] = plate
    for n, (_, _, _, s, u, at) in BOXES.items():
        w, h = 2 * (s[0] + s[2]), s[1] + s[2]
        if at:
            im[ROW:ROW + h, u:u + w] = band[at[1]:at[1] + h, at[0]:at[0] + w]
        else:
            im[ROW:ROW + h, u:u + w] = band[1, 65]                # the end of the upper lip
    for y in range(8):
        im[TEAR[1] + y, TEAR[0]] = [*((176, 214, 226), (170, 216, 234), (160, 216, 242), (146, 212, 248), (132, 208, 252), (240, 252, 255), (120, 204, 255), (104, 190, 250))[y], 255]
    Image.fromarray(im, 'RGBA').save(path)


def fresh(im):
    """A sheet just painted over a living one that has its face already: as if it had none yet (gen_muertos.py band)."""
    a = np.asarray(im.convert('RGBA')).copy()
    a[ROW:ROW + 10, :130] = 0
    return Image.fromarray(a, 'RGBA')


def patch(*names):
    geo()
    for n in names or SHEETS:
        sheet(n, SHEETS[n])


if __name__ == '__main__':
    patch()
