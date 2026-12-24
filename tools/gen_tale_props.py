"""Scene 5's memories (tools/tale_props/src/model.py) into the game: meshes/finale_tale_*.json, their textures, and the smoke they stand in (textures/entity/tale_smoke.png).
(2026-12-24, second version) tale_props/paint.js paints the smoke.
python3.11 tools/gen_tale_props.py [tale_name ...]"""
import os
import subprocess
import sys

import numpy as np
from PIL import Image

import gen_finale_props as G



def main():
    m = G.load('tale_props/src')
    only = [a for a in sys.argv[1:] if a.startswith('tale_')]
    for name, make in m.PROPS.items():
        if not only or name in only:
            print(name, '%d faces, %d px' % G.export(name, make()))
    for name, make in m.HORSE.items():
        for skin, r in m.COATS.items():
            if not only or name in only:
                G.export(name, make(r), skin)
    if only:
        return
    subprocess.run(['node', os.path.join(G.HERE, 'tale_props/paint.js')], check=True)          # the smoke (the codixel skill)
    print('windows:', ', '.join('{%gF, %gF, %gF}' % tuple(round(v, 1) for v in w) for w in m.CITY))


if __name__ == '__main__':
    main()
