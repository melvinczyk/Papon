#!/usr/bin/env python3
"""The band's eyes as bones of their own (eye_r, eye_l), so they can look at somebody (client/MariachiModel.gaze). They were painted on: the white of a living eye, the light in a dead one's
socket. The paint goes, and the very same pixels stand on a plate a hair before the face: at rest nothing looks any different.   python3.11 tools/band_eyes.py   (gen_band.py and gen_muertos.py
band run it last)"""
import json
import os

import numpy as np
from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/papon')
AT = (0, 196)                                                 # free on both sheets (above the instruments' rows)
FACE = 16                                                     # the body's box: its front starts at (16, 16)


def geo():
    path = os.path.join(ASSETS, 'geo/entity/mariachi.geo.json')
    g = json.load(open(path))
    bones = g['minecraft:geometry'][0]['bones']
    bones[:] = [b for b in bones if b['name'] not in ('eye_r', 'eye_l')]
    i = next(i for i, b in enumerate(bones) if b['name'] == 'eyelids')
    for n, x in (('eye_l', 3.0), ('eye_r', -6.0)):
        bones.insert(i, {'name': n, 'pivot': [x + 1, 20.0, -8.0], 'parent': 'body',
                         'cubes': [{'origin': [x, 19.0, -8.06], 'size': [2.0, 2.0, 0.0], 'uv': {'north': {'uv': list(AT), 'uv_size': [2, 2]}}}]})
    with open(path, 'w', newline='\n') as f:
        json.dump(g, f, separators=(',', ':'))


def skin(name):
    path = os.path.join(ASSETS, 'textures/entity/%s.png' % name)
    im = np.asarray(Image.open(path).convert('RGBA')).copy()
    (u, v), f = AT, FACE
    plate = np.zeros((2, 2, 4), np.uint8)
    if name == 'mariachi':
        if im[f + 4, f + 3, :3].min() < 240:
            return                                            # (done already)
        plate[1, 1] = im[f + 4, f + 3]
        for x in (3, 12):
            im[f + 4, f + x] = im[f + 4, f + 2]               # (as dark as the rest of the eye)
    else:
        if im[f + 3, f + 3, 1] < 150:
            return
        plate[:] = im[f + 3:f + 5, f + 2:f + 4]
        for x in (2, 11):
            im[f + 3:f + 5, f + x:f + x + 2] = im[f + 5, f + 3]
    im[v:v + 2, u:u + 2] = plate
    Image.fromarray(im, 'RGBA').save(path)


def patch(*names):
    geo()
    for n in names or ('mariachi', 'mariachi_muertos'):
        skin(n)


if __name__ == '__main__':
    patch()
