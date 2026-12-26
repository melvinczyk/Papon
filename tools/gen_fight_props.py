"""tools/fight_props/src/model.py into the game (meshes/finale_<name>.json and its sheet: the props' one format, gen_finale_props.py).

  python3.11 tools/gen_fight_props.py [name ...]
"""
import sys

import gen_finale_props as G

if __name__ == '__main__':
    m = G.load('fight_props/src')
    for name in sys.argv[1:] or m.PROPS:
        print(name, G.export(name, m.PROPS[name]()))
