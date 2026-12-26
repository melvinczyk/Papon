"""Scene 7's things (tools/end_props/src/model.py) into the game: meshes/finale_end_*.json and their textures. python3.11 tools/gen_end_props.py [sheet.png]"""
import os
import subprocess
import sys

import numpy as np
from PIL import Image

import gen_finale_props as G
from geo_util import ASSETS


def main():
    m = G.load('end_props/src')
    for name, make in m.PROPS.items():
        print(name, '%d faces, %d px' % G.export(name, make()))
    if len(sys.argv) > 1:
        subprocess.run([sys.executable, os.path.join(G.HERE, 'finale_props/look.py'), sys.argv[1], 'size=420x420', 'cols=4', 'end_throne:-24,10', 'end_throne:0,4', 'end_step:-24,20', 'end_landing:-14,20', 'end_stain_0:0,80', 'end_bloom_0:0,80', 'end_frost:-24,10', 'end_hand:-24,20',
                        'end_leg:-24,20', 'end_key:0,0', 'end_flowers_0:-24,24', 'end_drift:0,80', 'end_petal_0:0,0', 'end_sun:0,0', 'end_moon:0,0', 'end_coupon:0,0'], check=True)


if __name__ == '__main__':
    main()
