#!/usr/bin/env python3.11
"""What cannot be, in the finale's pictures (2026-12-25, the user: "the possessed paladin walks right through a chair"): bodies through furniture, through walls and through each other; things that
are there and then are not, in a shot or over a cut that shows the place again. Only what the camera sees. Run tools/finale_sim.sh first; about half a minute.

  python3.11 tools/finale_through.py [from to] [--all]

Kinds: THING (somebody in a prop), WALL (in a block), BODY (two of them in one place), POPS (comes or goes, or moves on, within a shot), CUT (is elsewhere the other side of a cut, seen both sides).
The number is how much of the smaller of the two is inside the other, or how far it went; '*' = walking."""
import json
import math
import os
import sys
from multiprocessing import get_context

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'build/finale')
MESH = os.path.join(ROOT, 'src/main/resources/assets/papon/meshes')
SOFT = ('carpet', 'petal', 'grass{', 'torch', 'lantern', 'chain', 'flower', 'poppy', 'dandelion', 'fern', 'trapdoor', 'button', 'sign', 'leaves', 'campfire', 'candle', 'pressure', 'rail', 'path', 'slab')
# small things in hands and on tables, and what is meant to be gone through
SMALL = {'rope', 'card', 'glass', 'glass_blue', 'tankard', 'sweat', 'stick', 'straw_big', 'mic', 'phone', 'splat', 'groupcandle', 'lamp', 'banner', 'truss', 'bandonly', 'bigplate_empty', 'cake_slice', 'cake_slice_top',
         'cymbal', 'hihat', 'bass', 'flyingv', 'strat', 'roast', 'salad', 'bowl', 'end_coupon', 'end_flowers_0', 'end_flowers_1', 'end_flowers_2', 'mirrorframe'}
TL = json.load(open(os.path.join(OUT, 'act1_timeline.json')))
BOX = {}


def box(mesh):
    if mesh not in BOX:
        f = os.path.join(MESH, 'finale_%s.json' % mesh)
        if mesh.startswith('block:'):
            BOX[mesh] = (np.array([-.5, 0, -.5]), np.array([.5, 1, .5]))
        elif os.path.exists(f):
            p = np.array(json.load(open(f))['positions'], float).reshape(-1, 3) / 16
            BOX[mesh] = (p.min(0), p.max(0))
        else:
            BOX[mesh] = None
    return BOX[mesh]


def solids():
    """The blocks that stop a body: {(x, y, z): name}."""
    out = {}
    for x, y, z, n in TL['set']:
        if not any(s in n for s in SOFT):
            out[x, y, z] = n
    for x0, y0, z0, x1, y1, z1, n in TL['pieces']:
        if any(s in n for s in SOFT) or y1 < 64:
            continue
        for y in range(max(64, y0), min(y1, 90) + 1):
            for x in range(x0, x1 + 1):
                for z in range(z0, z1 + 1):
                    out[x, y, z] = n
    return out


def rot(yaw):
    a = math.radians(yaw)
    return np.array([[math.cos(a), 0, -math.sin(a)], [0, 1, 0], [math.sin(a), 0, math.cos(a)]])


def bodies(f):
    """name -> (at, yaw, half width, half depth, height, what it does)."""
    out = {}
    for n, r in f.get('rope', {}).items():
        c = TL['cast'].get(n)
        if c:
            s = r.get('size', 1)
            out[n] = (np.array(r['at'], float), r.get('yaw', 0), min(c['hx'], c['hz']) * s, c['h'] * s, r.get('anim', ''))
    g = f.get('ghost')
    if g and g.get('shown'):
        out['PAPON'] = (np.array(g['at'], float) + [0, 0.35, 0], g['yaw'], 0.62, 1.7, g['clip'])
    if f['t'] < 5300:
        for n, m in f.get('mourners', {}).items():
            if m.get('shown'):
                s = m['size']
                out['m:' + n] = (np.array(m['at'], float), m['yaw'], 0.56 * s, 1.5 * s, m['clip'])
    return out


def seen(f, p, margin=0.92):
    e = np.array(f['eye'], float)
    a = np.array(f['aim'], float) - e
    a /= np.linalg.norm(a)
    d = np.asarray(p, float) - e
    far = float(np.linalg.norm(d))
    if far < 0.3 or f.get('black', 0) > 0.9:
        return 0
    right = np.cross(a, [0, 1, 0])
    right /= np.linalg.norm(right)
    up = np.cross(right, a)
    z = d @ a
    if z <= 0.2:
        return 0
    k = math.tan(math.radians(f['fov'] / 2)) * z
    if abs(d @ up) > k * margin or abs(d @ right) > k * margin * 16 / 9:
        return 0
    return 1 / k                                             # how big a block is in the picture (halves of its height)


def frames(k):
    with open(os.path.join(OUT, 'act1_frames_%d.json' % k)) as f:
        for line in f:
            line = line.strip().rstrip(',').lstrip('[')
            if line.startswith('{'):
                yield json.loads(line.rstrip(']') if line.endswith(']') and not line.endswith('}') else line)


def full(f, base):
    if 'eye' in f and 'ghost' in f:
        return f
    return {**base, **f}


CUBE = np.array([(x, y, z) for x in (-.8, -.4, 0, .4, .8) for z in (-.8, -.4, 0, .4, .8) if x * x + z * z < 1 for y in (.12, .3, .5, .7)])


def inside(b, p):
    """How much of a body is in a prop's box."""
    bx = box(p['mesh'])
    if bx is None:
        return 0
    pts = CUBE * [b[2], b[3], b[2]] + b[0]
    q = (pts - np.array(p['at'], float)) @ rot(-p['yaw']) / p['scale']
    return float(((q > bx[0] + 0.03) & (q < bx[1] - 0.03)).all(1).mean())


def scan(k):
    base, hits, last, before = TL.get('base', {}), {}, None, None
    for raw in frames(k):
        f = full(raw, base)
        t = f['t']
        if t != int(t) or not (A <= t <= B):
            continue
        now = bodies(f)
        props = [p for p in f.get('props', ()) if p['scale'] > 0.05]
        cut = before is not None and before[0]['take'] != f['take']

        def hit(kind, a, b, much, where, walking=False):
            big = seen(f, where)
            if big * much < 0.004:
                return
            key = (f['take'], kind, a, b)
            old = hits.get(key)
            if old is None:
                hits[key] = [much, t, t, t, walking, big]
            else:
                if much > old[0]:
                    old[0], old[3] = much, t
                old[2], old[4], old[5] = t, old[4] or walking, max(old[5], big)
        names = list(now)
        at = np.array([now[n][0] for n in names]) if names else np.zeros((0, 3))
        went = {n: float(np.linalg.norm((now[n][0] - before[1][n][0])[[0, 2]])) if before and n in before[1] else 0 for n in names}
        if int(t) % 2 == 0:
            heavy = [p for p in props if p['mesh'] not in SMALL]
            for i, n in enumerate(names):
                b = now[n]
                if not seen(f, b[0] + [0, b[3] * 0.5, 0], 1.1):
                    continue
                for p in heavy:
                    if abs(p['at'][0] - at[i][0]) + abs(p['at'][2] - at[i][2]) < 6:
                        v = inside(b, p)
                        if v > 0.08:
                            hit('THING', n, p['mesh'] + ' at %.1f %.1f' % (p['at'][0], p['at'][2]), v, b[0] + [0, b[3] * 0.4, 0], went[n] > 0.02)
                pts = CUBE * [b[2] * 0.8, b[3], b[2] * 0.8] + b[0]
                on = [SOLID.get((math.floor(x), math.floor(y), math.floor(z))) for x, y, z in pts]
                v = sum(o is not None for o in on) / len(on)
                if v > 0.1:
                    hit('WALL', n, next(o for o in on if o).split(':')[1], v, b[0] + [0, b[3] * 0.4, 0], went[n] > 0.02)
            for i, n in enumerate(names):
                near = np.nonzero(np.abs(at[i + 1:] - at[i]).max(1) < 2.5)[0] + i + 1 if i + 1 < len(names) else ()
                for j in near:
                    m = names[j]
                    a, b = now[n], now[m]
                    d = math.hypot(*(a[0] - b[0])[[0, 2]])
                    if a[0][1] > b[0][1] + b[3] * 0.85 or b[0][1] > a[0][1] + a[3] * 0.85:
                        continue
                    v = (a[2] + b[2] - d) / (2 * min(a[2], b[2]))
                    crowd = n.startswith('crowd') and m.startswith('crowd')
                    if v > (0.6 if crowd else 0.4):
                        hit('BODY', n + ' (%s)' % a[4], m + ' (%s)' % b[4], min(v, 1), (a[0] + b[0]) / 2 + [0, min(a[3], b[3]) * 0.5, 0], went[n] > 0.02 or went[m] > 0.02)
        # ---- there, and not there
        if before:
            pf, pb, pp = before
            for n in set(now) | set(pb):
                a, b = pb.get(n), now.get(n)
                w = (b or a)[0] + [0, (b or a)[3] * 0.5, 0]
                if a is None or b is None:
                    if not cut and seen(f, w, 0.85) and seen(pf, w, 0.85):
                        hit('POPS', n, 'comes' if a is None else 'goes', 1, w)
                    elif cut and seen(f, w, 0.8) and seen(pf, w, 0.8):
                        hit('CUT', n, 'comes' if a is None else 'goes', 1, w)
                    continue
                far = float(np.linalg.norm(a[0] - b[0]))
                there = a[0] + [0, a[3] * .5, 0]
                if far > (0.6 if cut else 0.75) and seen(pf, there) and seen(f, w) and (not cut or seen(pf, w, .8) or seen(f, there, .8)):
                    hit('CUT' if cut else 'POPS', n, 'moves on', min(far, 2), w)
                elif cut and abs((a[1] - b[1] + 180) % 360 - 180) > 50 and seen(pf, a[0] + [0, a[3] * .5, 0]) and seen(f, w) and n != 'PAPON':
                    hit('CUT', n, 'turned %d' % abs((a[1] - b[1] + 180) % 360 - 180), 1, w)
            still = lambda p, l: any(q['mesh'] == p['mesh'] and abs(q['at'][0] - p['at'][0]) + abs(q['at'][1] - p['at'][1]) + abs(q['at'][2] - p['at'][2]) < 0.05 for q in l)
            left = [q for q in pp if not still(q, props)]
            for p in [p for p in props if not still(p, pp)]:
                best = min((q for q in left if q['mesh'].split(':0')[0].split(':1')[0] == p['mesh'].split(':0')[0].split(':1')[0]), key=lambda q: np.linalg.norm(np.subtract(q['at'], p['at'])), default=None)
                w = np.array(p['at'], float) + [0, 0.2, 0]
                if best is None:
                    if seen(f, w, .9) and seen(pf, w, .9):
                        hit('CUT' if cut else 'POPS', p['mesh'], 'comes %.1f %.1f' % (p['at'][0], p['at'][2]), 1, w)
                    continue
                left.remove(best)
                far = float(np.linalg.norm(np.subtract(best['at'], p['at'])))
                there = np.array(best['at'], float) + [0, .2, 0]
                if far > 0.45 and seen(f, w) and seen(pf, there) and (not cut or seen(pf, w, .8) or seen(f, there, .8)):
                    hit('CUT' if cut else 'POPS', p['mesh'], 'moves on', min(far, 2), w)
            for q in left:
                w = np.array(q['at'], float) + [0, 0.2, 0]
                if seen(f, w, .9) and seen(pf, w, .9):
                    hit('CUT' if cut else 'POPS', q['mesh'], 'goes %.1f %.1f' % (q['at'][0], q['at'][2]), 1, w)
        before = (f, now, props)
    return hits


def main():
    global A, B, SOLID
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    A, B = (float(args[0]), float(args[1])) if len(args) > 1 else (0, TL['end'])
    SOLID = solids()
    ks = [k for k in range(TL['chunks']) if k * TL['chunk'] <= B and (k + 1) * TL['chunk'] >= A]
    ks.sort(key=lambda k: -os.path.getsize(os.path.join(OUT, 'act1_frames_%d.json' % k)))
    with get_context('fork').Pool(7) as p:
        got = p.map(scan, ks, chunksize=1)
    rows = {}
    for h in got:
        for k, v in h.items():
            if k in rows:
                o = rows[k]
                rows[k] = [max(o[0], v[0]), min(o[1], v[1]), max(o[2], v[2]), o[3] if o[0] >= v[0] else v[3], o[4] or v[4], max(o[5], v[5])]
            else:
                rows[k] = v
    crowd = lambda s: s.startswith('crowd')
    for kind in ('THING', 'WALL', 'BODY', 'POPS', 'CUT'):
        these = [(k, v) for k, v in rows.items() if k[1] == kind]
        if '--all' not in sys.argv:
            these = [x for x in these if not crowd(x[0][2]) or x[1][5] > 0.25]
        these.sort(key=lambda x: -(x[1][0] * x[1][5] * (2 if x[1][4] else 1)))
        print('\n%s: %d' % (kind, len(these)))
        for (take, _, a, b), v in these[:None if "--all" in sys.argv else 90]:
            print('  %4.2f%s big %.2f  t %d-%d (%d)  %-11s %s | %s' % (v[0], '*' if v[4] else ' ', v[5], v[1], v[2], v[3], take, a, b))


if __name__ == '__main__':
    main()
