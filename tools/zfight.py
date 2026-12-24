"""Faces of one model lying in the same place, or as good as (they flicker in game: "z-fighting"): python3.11 tools/zfight.py [rig ...].
{@code --fix} puts them right (geo_util.settle).
Two kinds: a box with no thickness drawn on both sides (its front and its back are one plane; his models are drawn with no culling), and two boxes
whose faces look the same way less than GAP pixels apart and overlap. Rest pose; bones that turn on their own are compared as they rest."""
import itertools
import json
import os
import sys

import numpy as np

GEO = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/papon/geo/entity')
GAP = 0.045            # pixels: less than this flickers from across the arena
HIS = ['papon_boss', 'papon_ascended', 'papon_muertos', 'taco_vendor', 'wandering_papon', 'customer_papon', 'mariachi', 'arena_fan']


def flat(c):
    """The box has no thickness and both its sides."""
    s = c['size']
    k = [i for i in range(3) if s[i] == 0]
    if len(k) != 1 or c.get('inflate'):
        return False
    pair = (('east', 'west'), ('up', 'down'), ('north', 'south'))[k[0]]
    return isinstance(c['uv'], list) or all(f in c['uv'] for f in pair)


def faces(b, c):
    if c.get('rotation') and any(c['rotation']):
        return
    g = c.get('inflate') or 0
    lo = np.array(c['origin'], float) - g
    hi = lo + np.array(c['size'], float) + 2 * g
    for ax, (n, p) in enumerate((('west', 'east'), ('down', 'up'), ('north', 'south'))):
        for f, v, d in ((n, lo[ax], -1), (p, hi[ax], 1)):
            if isinstance(c['uv'], dict) and f not in c['uv']:
                continue
            o = [i for i in range(3) if i != ax]
            if all(hi[i] - lo[i] > 0 for i in o):
                yield b, f, ax, d, v, [(lo[i], hi[i]) for i in o]


HELD = ('bottle', 'flung', 'handle', 'molotov', 'tot', 'potato_gun', 'gun_barrels', 'tortilla', 'comal', 'torch', 'salt', 'p3_', 'shaker', 'cleaver', 'big_', 'floor', 'cup', 'piece', 'chicken',
        'maraca', 'foam', 'cap', 'sombrero', 'guitar', 'vihuela', 'violin', 'trumpet', 'requinto', 'bow', 'hand_mic', 'jarrito', 'grill', 'sack', 'taco', 'burrito', 'knife', 'ladle', 'spatula', 'tray', 'raft', 'llama')


def report(rig):
    bones = json.load(open(os.path.join(GEO, rig + '.geo.json')))['minecraft:geometry'][0]['bones']
    tw, lines, fs = {}, [], []
    for b in bones:
        n = sum(flat(c) for c in b.get('cubes', []))
        if n:
            tw[b['name']] = n
        if not (b.get('rotation') and any(b['rotation'])):
            for c in b.get('cubes', []):
                fs += list(faces(b['name'], c))
    pairs = {}
    for a, b in itertools.combinations(fs, 2):
        if '-a' not in sys.argv and (a[0] != b[0] and any(h in n for h in HELD for n in (a[0], b[0]))):
            continue                        # never both in his hands (-a: all of them)
        if a[2] != b[2] or a[3] != b[3] or abs(a[4] - b[4]) >= GAP:
            continue
        over = [min(x[1], y[1]) - max(x[0], y[0]) for x, y in zip(a[5], b[5])]
        if min(over) > 0.05:
            k = (a[0], b[0], a[1])
            pairs[k] = max(pairs.get(k, 0), over[0] * over[1])
    print('%s: %d boxes drawn twice over (%s), %d pairs of faces together' % (rig, sum(tw.values()), ', '.join('%s %d' % x for x in tw.items()), len(pairs)))
    for (a, b, f), area in sorted(pairs.items(), key=lambda x: -x[1]):
        print('   %-18s %-18s %-6s %.1f px' % (a, b, f, area))
    return sum(tw.values()) + len(pairs)


def fix(rig):
    import geo_util
    path = os.path.join(GEO, rig + '.geo.json')
    geo = geo_util.settle(json.load(open(path)))
    with open(path, 'w', newline='\n') as f:
        json.dump(geo, f, separators=(',', ':'))


if __name__ == '__main__':
    if '--fix' in sys.argv:                 # as the scripts that make them now do, on the models as they are
        sys.argv.remove('--fix')
        for n in HIS:
            if os.path.exists(os.path.join(GEO, n + '.geo.json')):
                fix(n)
    names = [a for a in sys.argv[1:] if a != '-a'] or [n for n in HIS if os.path.exists(os.path.join(GEO, n + '.geo.json'))]
    sys.exit(1 if sum([report(n) for n in names]) else 0)
