#!/usr/bin/env python3
"""A puppet (tools/gen_puppets.py) at rest or posed, from a few sides: python3.11 tools/puppet_view.py ignis out.png ["head:0,30,0 right_arm:-60,0,0"] [hide=a,b] [clip=NAME@seconds] [side=yaw] [act='bone:x,y,z bone:...': turned about the body's own upright axes]
A sheet of the mod's own clips: python3.11 tools/puppet_view.py helvar out.png sheet=NAME@t,NAME@t,... [side=yaw]"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
import finale_raster as R  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
A = os.path.join(ROOT, 'src/main/resources/assets/papon')


def picture(name):
    ns, p = name.split(':')
    f = os.path.join(A, p) if ns == 'papon' else os.path.join(ROOT, 'run/mobcapture/cataclysm__ignis', ns + '__' + p.replace('/', '_'))
    return np.asarray(Image.open(f).convert('RGBA'), np.float32) / 255


ACT = {}


def zyx(r):
    (a, b, c) = r
    X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Z @ Y @ X


def main():
    m = json.load(open(os.path.join(A, 'puppets', sys.argv[1] + '.json')))
    pose, hide, clip, side = {}, [], None, None
    global ACT
    for a in sys.argv[3:]:
        if a.startswith('act='):
            ACT = {k.split(':')[0]: [math.radians(float(v)) for v in k.split(':')[1].split(',')] for k in a[4:].split()}
    sys.argv[3:] = [a for a in sys.argv[3:] if not a.startswith('act=')]
    for a in list(sys.argv[3:]):
        if a.startswith('side='):
            side = float(a[5:])
            sys.argv.remove(a)
    for a in sys.argv[3:]:
        if a.startswith('sheet='):
            hide = [h for b in sys.argv[3:] if b.startswith('hide=') for h in b[5:].split(',')]
            from PIL import ImageDraw
            tiles = []
            for c in a[6:].split(','):
                im = view(m, {}, hide, clipped(sys.argv[1], c), 30 if side is None else side, 300)
                ImageDraw.Draw(im).text((4, 4), c, fill=(255, 255, 0))
                tiles.append(im)
            w = min(6, len(tiles))
            out = Image.new('RGB', (300 * w, 300 * ((len(tiles) + w - 1) // w)))
            for i, im in enumerate(tiles):
                out.paste(im, (300 * (i % w), 300 * (i // w)))
            out.save(sys.argv[2])
            return
        if a.startswith('clip='):
            clip = clipped(sys.argv[1], a[5:])
            continue
        if a.startswith('hide='):
            hide = a[5:].split(',')
        else:
            pose = {k.split(':')[0]: [math.radians(float(v)) for v in k.split(':')[1].split(',')] for k in a.split()}
    view(m, pose, hide, clip, side, 460).save(sys.argv[2])


def clipped(rig, c):
    import bedrock_clip as B
    jar, inside = B.SOURCES[rig]
    n, _, t = c.partition('@')
    return B.sample(B.load(os.path.join(ROOT, jar), inside)[n], float(t or 0))


def view(m, pose, hide, clip, side, N):
    """The rig in a pose: from three sides, or from one ({@code side} degrees round from the front)."""
    clip = clip or {}
    M = []
    P, UV, TX = [], [], []
    gone = []
    for p in m['parts']:
        L = np.eye(4)
        r, v, k = clip.get(p['name'], ((0, 0, 0), (0, 0, 0), (1, 1, 1)))
        L[:3, :3] = zyx(np.add(np.add(p['rot'], np.radians(r)), pose.get(p['name'], (0, 0, 0)))) * np.array(k)
        L[:3, 3] = np.add(p['pivot'], v)
        G = (M[p['parent']] if p['parent'] >= 0 else np.eye(4)) @ L
        if p['name'] in ACT:
            G[:3, :3] = zyx(ACT[p['name']]) @ G[:3, :3]
        M.append(G)
        gone.append(p['name'] in hide or (p['parent'] >= 0 and gone[p['parent']]))
        if gone[-1]:
            continue
        for q in p['quads']:
            c = np.array(q[:12]).reshape(4, 3) @ M[-1][:3, :3].T + M[-1][:3, 3]
            P.append(np.stack([c[:, 0], 24 - c[:, 1], -c[:, 2]], -1) / 16)
            UV.append(np.array(q[12:20]).reshape(4, 2))
            TX.append(p['tex'])
    P, UV = np.array(P), np.array(UV)
    at = R.Atlas()
    imgs = [picture(x) for x in m['textures']]
    imgs = [i[:i.shape[1]] if i.shape[0] > i.shape[1] * 1.5 else i for i in imgs]
    tids = np.array([at.add('t%d' % k, i) for k, i in enumerate(imgs)], np.int64)
    TX = np.array(TX)
    UV = UV * np.array([[i.shape[1], i.shape[0]] for i in imgs], float)[TX][:, None, :]
    at.bake()
    lo, hi = P.reshape(-1, 3).min(0), P.reshape(-1, 3).max(0)
    print('from', lo.round(2), 'to', hi.round(2))
    mid, size = (lo + hi) / 2, max(hi - lo)
    if side is not None:
        mid, size = (mid, size) if 'fit' in sys.argv or clip is None or not clip else (np.array([0, 3.2, 0.0]), 7.5)
    shots = ((20, .15), (90, .05), (200, .2)) if side is None else ((side, .12),)
    out = Image.new('RGB', (N * len(shots), N))
    for k, (yaw, up) in enumerate(shots):
        a = math.radians(yaw)
        d = np.array([math.sin(a), up, math.cos(a)])
        eye = mid + d / np.linalg.norm(d) * size * 1.7
        f = (mid - eye) / np.linalg.norm(mid - eye)
        r = np.cross(f, [0, 1, 0])
        r /= np.linalg.norm(r)
        u = np.cross(r, f)
        col, dep = np.full((N, N, 3), .3, np.float32), np.full((N, N), 1e9, np.float32)
        n = np.cross(P[:, 1] - P[:, 0], P[:, 2] - P[:, 0])
        n /= np.linalg.norm(n, axis=1, keepdims=True) + 1e-9
        sh = .6 + .4 * np.abs(n @ np.array([.2, .9, .4]))
        rgb = np.ascontiguousarray(np.broadcast_to(sh[:, None, None], (len(P), 4, 3)), float)
        R.quads(np.ascontiguousarray(P, float), np.ascontiguousarray(UV, float), tids[TX], rgb,
                np.zeros(len(P), np.int64), np.ones((len(P), 4)), at.data, at.table, eye, r, u, f, N / 2 / math.tan(math.radians(20)), col, dep)
        out.paste(Image.fromarray((np.clip(col, 0, 1) * 255).astype(np.uint8)), (k * N, 0))
    return out


if __name__ == '__main__':
    main()
