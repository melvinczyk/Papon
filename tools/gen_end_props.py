"""Scene 7's things (tools/end_props/src/model.py) into the game: meshes/finale_end_*.json and their textures. python3.11 tools/gen_end_props.py [sheet.png]"""
import json
import os
import subprocess
import sys

import numpy as np
from PIL import Image

import gen_finale_props as G
from geo_util import ASSETS


def frost():
    """The throne again, nothing of it but ice (client/DeathFx): its mesh, a skin of frost where its own is."""
    m = json.load(open(os.path.join(ASSETS, 'meshes/finale_end_throne.json')))
    own = m['texture'].split(':')[-1]
    im = np.asarray(Image.open(os.path.join(ASSETS, own)).convert('RGBA'))
    rs, (h, w) = np.random.RandomState(3), im.shape[:2]
    big = np.kron(rs.rand(h // 6 + 1, w // 6 + 1), np.ones((6, 6)))[:h, :w] * .55 + np.kron(rs.rand(h // 2 + 1, w // 2 + 1), np.ones((2, 2)))[:h, :w] * .3 + rs.rand(h, w) * .15
    out = np.zeros_like(im)
    for low, c, a in ((.36, (150, 196, 236), 120), (.48, (196, 226, 248), 200), (.62, (240, 250, 255), 245)):
        out[big > low] = (*c, a)
    out[im[..., 3] == 0] = 0
    Image.fromarray(out).save(os.path.join(ASSETS, own.replace('end_throne', 'end_frost')))
    m['texture'] = m['texture'].replace('end_throne', 'end_frost')
    json.dump(m, open(os.path.join(ASSETS, 'meshes/finale_end_frost.json'), 'w'), separators=(',', ':'))


def main():
    m = G.load('end_props/src')
    for name, make in m.PROPS.items():
        print(name, '%d faces, %d px' % G.export(name, make()))
    frost()
    if len(sys.argv) > 1:
        subprocess.run([sys.executable, os.path.join(G.HERE, 'finale_props/look.py'), sys.argv[1], 'size=420x420', 'cols=4', 'end_throne:-24,10', 'end_throne:0,4', 'end_step:-24,20', 'end_landing:-14,20', 'end_stain_0:0,80', 'end_bloom_0:0,80', 'end_frost:-24,10', 'end_hand:-24,20',
                        'end_leg:-24,20', 'end_key:0,0', 'end_flowers_0:-24,24', 'end_drift:0,80', 'end_petal_0:0,0', 'end_sun:0,0', 'end_moon:0,0', 'end_coupon:0,0'], check=True)


if __name__ == '__main__':
    main()
