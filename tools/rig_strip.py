#!/usr/bin/env python3
"""The acting bosses (finale/Rigs, Body) in motion, out of the room: consecutive frames in a sheet, in a few seconds.
python3.11 tools/rig_strip.py out.png orion "talk@0 cheer@60" 0,4,8,12 [side=35] [up=0.15] [n=6] [size=300] [fit=6.5] [aim=x,y,z] [probe]
"wrestle:90" draws Helvar, the Enforcer, the table and the ledger (90 ticks from the hands locked to the slam). A walk: "walk=0.09@0". 0-60/4 = every fourth tick.
"orion+helvar" scene SLAM-8,SLAM,SLAM+4 eye=x,y,z aim=x,y,z fov=40: those of the cast as the film has them then, with the props round them (heights from the floor; lens: eye and aim of the
last picture); yaw= turns the eye round the aim, w= the picture's width over its height.
Uses the simulator's classes (tools/finale_sim.sh compiles them): build/finale/simclasses."""
import json
import math
import os
import subprocess
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import finale_animatic as F  # noqa: E402
import finale_raster as R  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
A = os.path.join(ROOT, 'src/main/resources/assets/papon')


def ticks(s):
    out = []
    for p in s.split(','):
        if '/' in p:
            r, st = p.split('/')
            a, b = r.lstrip('-').split('-') if not r.startswith('-') else ('-' + r[1:].split('-')[0], r[1:].split('-', 1)[1])
            out += [str(v) for v in np.arange(float(a), float(b) + 1e-6, float(st))]
        else:
            out.append(p)
    return ','.join(out)


def frames(who, clips, ts, probe=False):
    """What tools/java/RigStrip.java makes of it: the parts, and where each is, a frame."""
    java = os.path.join(subprocess.check_output(['/usr/libexec/java_home', '-v', '17'], text=True).strip(), 'bin')
    cls = os.path.join(ROOT, 'build/finale/simclasses')
    cp = ':'.join([cls, os.path.join(ROOT, 'src/main/resources'), os.path.join(ROOT, 'build/finale/lib/mclib-20.jar'), open(os.path.join(ROOT, 'build/finale/sim.classpath')).read().strip()])
    src = os.path.join(ROOT, 'tools/java/RigStrip.java')
    k = os.path.join(cls, 'com/groid/papon/finale/RigStrip.class')
    if not os.path.exists(k) or os.path.getmtime(k) < max(os.path.getmtime(src), os.path.getmtime(os.path.join(cls, 'com/groid/papon/finale/Rigs.class'))):
        subprocess.check_call([java + '/javac', '-nowarn', '-proc:none', '-d', cls, '-cp', cp, src])
    js = os.path.join(ROOT, 'build/finale/rig_strip_%d.json' % os.getpid())
    subprocess.check_call([java + '/java', '-cp', cp, 'com.groid.papon.finale.RigStrip', js, who, clips, ts if clips == 'scene' else ticks(ts)] + (['probe'] if probe else []))
    d = json.load(open(js))
    os.remove(js)
    return d


def main():
    out, who, clips, ts = sys.argv[1:5]
    o = dict(a.split('=', 1) if '=' in a else (a, '1') for a in sys.argv[5:])
    d = frames(who, clips, ts, 'probe' in o)
    for f in d['frames']:                     # a prop somebody has not made yet
        f['props'] = [p for p in f['props'] if os.path.exists(os.path.join(A, 'meshes/finale_%s.json' % p[0]))]
    at = R.Atlas()
    white = at.add('white', np.ones((1, 1, 4), np.float32))
    tex, parts = {}, {}
    for i, p in d['parts'].items():
        if p['tex'] not in tex:
            if p['tex'].endswith('white.png'):
                im = np.ones((2, 2, 4), np.float32)
            else:
                im = np.asarray(Image.open(os.path.join(A, p['tex'].split(':')[1])).convert('RGBA'), np.float32) / 255
            tex[p['tex']] = (at.add(p['tex'], im), im.shape)
        tid, sh = tex[p['tex']]
        q = np.array(p['quads'], float)
        c = np.array([p['rgb'] >> 16 & 255, p['rgb'] >> 8 & 255, p['rgb'] & 255]) / 255
        parts[i] = (q[:, :12].reshape(-1, 4, 3), q[:, 12:].reshape(-1, 4, 2) * [sh[1], sh[0]], tid, c, p['glow'])
    meshes = {n: F.Mesh(n, at) for n in {p[0] for f in d['frames'] for p in f['props']}}
    at.bake()
    N, side, up, fit = int(o.get('size', 300)), float(o.get('side', 35)), float(o.get('up', .15)), float(o.get('fit', 0))
    lo, hi = np.full(3, 1e9), np.full(3, -1e9)
    scenes = []
    for f in d['frames']:
        P, UV, T, C, G = [], [], [], [], []
        glass = []
        for e in f['parts']:
            p, uv, tid, c, glow = parts[e[0]]
            M = np.array(e[2:], float).reshape(4, 4).T
            if e[1] < 1:
                glass.append((p @ M[:3, :3].T + M[:3, 3], uv, np.full(len(p), tid, np.int64), np.repeat(np.tile(c, (len(p), 1))[:, None], 4, 1), e[1]))
                continue
            P.append(p @ M[:3, :3].T + M[:3, 3]); UV.append(uv); T.append(np.full(len(p), tid)); C.append(np.tile(c, (len(p), 1))); G.append(np.full(len(p), glow))
        b = np.concatenate(P).reshape(-1, 3)
        lo, hi = np.minimum(lo, b.min(0)), np.maximum(hi, b.max(0))
        for n, x, y, z, yaw, pitch, roll, k in f['props']:
            m = meshes[n]
            M = F.placed_at((x, y, z), yaw, pitch, roll, k)
            P.append(m.P @ M[:3, :3].T + M[:3, 3]); UV.append(m.UV); T.append(np.full(len(m.P), m.tid[''])); C.append(np.ones((len(m.P), 3))); G.append(np.zeros(len(m.P), bool))
        # the floor, squares a block wide
        g = 7
        ox, oz = (int(b[:, 0].mean()), int(b[:, 2].mean())) if clips == 'scene' else (0, 0)
        for i in range(ox - g, ox + g):
            for j in range(oz - g, oz + g + 6):
                P.append(np.array([[[i, 0, j], [i + 1, 0, j], [i + 1, 0, j + 1], [i, 0, j + 1]]], float)); UV.append(np.zeros((1, 4, 2)) + .5); T.append(np.full(1, -1)); C.append(np.full((1, 3), .42 if (i + j) % 2 else .5)); G.append(np.zeros(1, bool))
        scenes.append([np.concatenate(v) for v in (P, UV, T, C, G)] + [glass])
    mid, size = (lo + hi) / 2, fit or float(max(hi - lo))
    if 'aim' in o:
        mid = np.array([float(v) for v in o['aim'].split(',')])
    a = math.radians(side)
    v = np.array([math.sin(a), up, math.cos(a)])
    eye = mid + v / np.linalg.norm(v) * size * 1.55
    fov, W = float(o.get('fov', 40)), int(N * float(o.get('w', 1)))
    if 'lens' in o:
        eye, mid, fov = np.array([13.5, 4.4, 594.7]), np.array([13.5, 4.2, 603.5]), 52
    if 'eye' in o:
        eye = np.array([float(v) for v in o['eye'].split(',')])
        r = math.radians(float(o.get('yaw', 0)))
        d3 = eye - mid
        eye = mid + np.array([d3[0] * math.cos(r) + d3[2] * math.sin(r), d3[1], -d3[0] * math.sin(r) + d3[2] * math.cos(r)])
    n = int(o.get('n', 6))
    sheet = Image.new('RGB', (W * min(n, len(scenes)), N * ((len(scenes) + n - 1) // n)))
    for i, (P, UV, T, C, G, glass) in enumerate(scenes):
        cv = F.Canvas(W, N, eye, mid, fov, 0, at)
        cv.color[:] = (.20, .21, .26)
        nn = np.cross(P[:, 1] - P[:, 0], P[:, 2] - P[:, 0])
        nn /= np.linalg.norm(nn, axis=1, keepdims=True) + 1e-9
        s = np.where(G, 1.1, .55 + .45 * np.abs(nn @ np.array([.25, .85, .45])))
        fl = T < 0
        rgb = np.repeat((C * s[:, None])[:, None], 4, 1)
        cv.quads(P[~fl], UV[~fl], T[~fl].astype(np.int64), rgb[~fl])
        cv.quads(P[fl], UV[fl] * 0, white, rgb[fl])
        for p, uv, tid, c, al in glass:
            cv.quads(p, uv, tid, c, R.BLEND, al)
        im = Image.fromarray((np.clip(cv.color, 0, 1) * 255).astype(np.uint8))
        ImageDraw.Draw(im).text((4, 4), d['frames'][i]['t'], fill=(255, 255, 0))
        sheet.paste(im, (W * (i % n), N * (i // n)))
    sheet.save(out)
    print(out, 'from', lo.round(2), 'to', hi.round(2))


if __name__ == '__main__':
    main()
