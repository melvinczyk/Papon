"""Scene 5's coupon and scene 6's crust (tools/tale_props/src/model.py) into the game: meshes/finale_tale_*.json and their textures.
python3.11 tools/gen_tale_props.py [tale_name ...]"""
import sys

import gen_finale_props as G


def main():
    m = G.load('tale_props/src')
    only = [a for a in sys.argv[1:] if a.startswith('tale_')]
    for name, make in m.PROPS.items():
        if not only or name in only:
            print(name, '%d faces, %d px' % G.export(name, make()))


if __name__ == '__main__':
    main()
