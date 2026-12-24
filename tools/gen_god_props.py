"""The fight's props (tools/god_props/src/model.py) into the game: meshes/finale_god_*.json and their textures. python3.11 tools/gen_god_props.py [sheet.png]"""
import subprocess
import sys

import gen_finale_props as G


def main():
    m = G.load('god_props/src')
    for name, make in m.PROPS.items():
        print(name, '%d faces, %d px' % G.export(name, make()))
    if len(sys.argv) > 1:
        subprocess.run([sys.executable, G.os.path.join(G.HERE, 'finale_props/look.py'), sys.argv[1], 'size=420x320', 'god_tumbleweed:-30,20', 'god_tumbleweed:60,-10', 'god_bumper:-30,20', 'god_bumper:160,25'], check=True)


if __name__ == '__main__':
    main()
