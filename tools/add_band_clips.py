"""Puts single clips of gen_band_anims.py into mariachi.animation.json and leaves the rest as it is (a whole run rewrites the violins' and the coro's too).
python3.11 tools/add_band_clips.py end_run end_play"""
import json
import sys

import gen_band_anims as G


def main():
    data = json.load(open(G.OUT, encoding='utf-8'))
    for name in sys.argv[1:]:
        a = getattr(G, name)()
        data['animations']['animation.mariachi.' + a.name] = G.guard_brows(a.compile())
        print(a.name)
    with open(G.OUT, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))


if __name__ == '__main__':
    main()
