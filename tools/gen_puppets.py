#!/usr/bin/env python3
"""The finale's puppets (2026-12-21): rigs the scene poses itself, bone by bone (finale/Puppet), where the mob's own model has no
animation for what it is asked to do. One small file each, assets/papon/puppets/<name>.json:

  {"texture": "ns:path", "parts": [{"name", "parent" (index or -1), "pivot" [x y z], "rot" [x y z] radians, "tex" (index into "textures"),
    "quads": [[12 corner numbers, 8 uvs 0..1, 3 normal numbers], ...]}]}

in Minecraft's model space (y down, -z forward, 16 to a block, feet at y 24), corners from the part's pivot, rotations applied Z Y X.

  ignis         Cataclysm's Ignis, read out of its model class (build/finale/ignis/parts.json, tools' bytecode reading of 2026-12-21);
                its picture stays Cataclysm's own, named here and never copied
  cave_dweller  the Cave Dweller 1.6.4 (MIT): geometry converted from its Bedrock file, its picture copied (docs/THIRD_PARTY.md)

  python3.11 tools/gen_puppets.py [ignis,cave_dweller]
"""
import json
import math
import os
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
OUT = os.path.join(ASSETS, 'puppets')


def r4(v):
    return round(float(v), 4)


def box(o, s, uv, tw, th, inf=0.0, mirror=False):
    """ModelPart.Cube: six quads of corners, uvs and normal."""
    x0, y0, z0 = (o[i] - inf for i in range(3))
    x1, y1, z1 = (o[i] + s[i] + inf for i in range(3))
    if mirror:
        x0, x1 = x1, x0
    w, h, d = s
    u, v = uv
    us = [u, u + d, u + d + w, u + d + 2 * w, u + 2 * d + w, u + 2 * d + 2 * w]
    vs = [v, v + d, v + d + h]
    A, B, C, D = (x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)
    E, F, G, H = (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)
    faces = [((F, B, C, G), (us[2], vs[1], us[4], vs[2]), (1, 0, 0)), ((A, E, H, D), (us[0], vs[1], us[1], vs[2]), (-1, 0, 0)),
             ((F, E, A, B), (us[1], vs[0], us[2], vs[1]), (0, -1, 0)), ((C, D, H, G), (us[2], vs[1], us[3], vs[0]), (0, 1, 0)),
             ((B, A, D, C), (us[1], vs[1], us[2], vs[2]), (0, 0, -1)), ((E, F, G, H), (us[4], vs[1], us[5], vs[2]), (0, 0, 1))]
    out = []
    for c, (a, b, e, f), n in faces:
        if mirror:
            n = (-n[0], n[1], n[2])
        uv4 = ((e, b), (a, b), (a, f), (e, f))
        if abs(a - e) < 1e-6 or abs(b - f) < 1e-6:
            continue
        out.append([r4(x) for p in c for x in p] + [r4(q / m) for t in uv4 for q, m in zip(t, (tw, th))] + list(n))
    return out


def write(name, data):
    os.makedirs(OUT, exist_ok=True)
    p = os.path.join(OUT, name + '.json')
    json.dump(data, open(p, 'w'), separators=(',', ':'))
    print('%s: %d parts, %d quads, %.0f KB' % (name, len(data['parts']), sum(len(q['quads']) for q in data['parts']), os.path.getsize(p) / 1024))


def ignis():
    src = json.load(open(os.path.join(ROOT, 'build/finale/ignis/parts.json')))
    parts = src['parts'] if isinstance(src, dict) and 'parts' in src else list(src.values()) if isinstance(src, dict) else src
    names = [p['name'] for p in parts]
    out = []
    for p in parts:
        q = []
        for b in p['boxes']:
            q += box(b['o'], b['s'], b['uv'], 256, 256, b.get('inf', 0), b.get('mirror', False))
        out.append({'name': p['name'], 'parent': names.index(p['parent']) if p['parent'] in names else -1, 'pivot': [r4(v) for v in p['pivot']],
                    'rot': [r4(v) for v in p['rot']], 'tex': 0, 'quads': q})
    write('ignis', {'textures': ['cataclysm:textures/entity/ignis/ignis_idle_0.png'], 'parts': out})


def cave_dweller():
    base = os.path.join(ROOT, 'build/finale/cave/assets/cave_dweller')
    g = json.load(open(base + '/geo/cave_dweller.geo.json'))['minecraft:geometry'][0]
    tw, th = g['description']['texture_width'], g['description']['texture_height']
    names = [b['name'] for b in g['bones']]
    out = []

    def conv(p, piv=(0, 24, 0)):
        # Bedrock (y up, x mirrored) to model space (y down) -> from a pivot; the root's pivot is the model's own origin
        return [-(p[0] - piv[0]), -(p[1] - piv[1]), p[2] - piv[2]]

    def rot(r):
        return [math.radians(r[0]), -math.radians(r[1]), -math.radians(r[2])]    # file space turned half round Z

    def spin(v, r):
        x, y, z = v
        c, s = math.cos(r[0]), math.sin(r[0])
        y, z = y * c - z * s, y * s + z * c
        c, s = math.cos(r[1]), math.sin(r[1])
        x, z = x * c + z * s, -x * s + z * c
        c, s = math.cos(r[2]), math.sin(r[2])
        return [x * c - y * s, x * s + y * c, z]

    for b in g['bones']:
        par = b.get('parent')
        piv = b.get('pivot', [0, 0, 0])
        ppiv = next(x for x in g['bones'] if x['name'] == par).get('pivot', [0, 0, 0]) if par else [0, 24, 0]
        q = []
        for c in b.get('cubes', []):
            inf = c.get('inflate', 0)
            o, s = c['origin'], c['size']
            lo, hi = [o[i] - inf for i in range(3)], [o[i] + s[i] + inf for i in range(3)]
            x0, y0, z0 = lo
            x1, y1, z1 = hi
            # corners per face as Bedrock's per-face uv reads them: top left, top right, bottom right, bottom left from outside
            F = {'north': (((x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)), (0, 0, -1)), 'south': (((x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)), (0, 0, 1)),
                 'east': (((x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)), (-1, 0, 0)), 'west': (((x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)), (1, 0, 0)),
                 'up': (((x1, y1, z1), (x0, y1, z1), (x0, y1, z0), (x1, y1, z0)), (0, 1, 0)), 'down': (((x1, y0, z0), (x0, y0, z0), (x0, y0, z1), (x1, y0, z1)), (0, -1, 0))}
            for f, uv in c['uv'].items():
                co, n = F[f]
                (u, v), (us, vs) = uv['uv'], uv['uv_size']
                uv4 = ((u, v), (u + us, v), (u + us, v + vs), (u, v + vs))
                nn = [-n[0], -n[1], n[2]]
                pts = []
                for p in co:
                    if c.get('rotation'):
                        k = c.get('pivot', [0, 0, 0])
                        r = rot(c['rotation'])
                        w = spin([-(p[0] - k[0]), -(p[1] - k[1]), p[2] - k[2]], r)
                        kk = conv(k, piv)
                        pts.append([w[i] + kk[i] for i in range(3)])
                    else:
                        pts.append(conv(p, piv))
                if c.get('rotation'):
                    nn = spin(nn, rot(c['rotation']))
                q.append([r4(x) for p in pts for x in p] + [r4(a / m) for t in uv4 for a, m in zip(t, (tw, th))] + [r4(x) for x in nn])
        out.append({'name': b['name'], 'parent': names.index(par) if par else -1, 'pivot': [r4(v) for v in conv(piv, ppiv)],
                    'rot': [r4(v) for v in rot(b.get('rotation') or (0, 0, 0))], 'tex': 0, 'quads': q})
    dst = os.path.join(ASSETS, 'textures/entity/finale/cave_dweller.png')
    shutil.copyfile(base + '/textures/entity/cave_dweller_texture.png', dst)
    write('cave_dweller', {'textures': ['papon:textures/entity/finale/cave_dweller.png'], 'parts': out})


if __name__ == '__main__':
    for n in (sys.argv[1].split(',') if len(sys.argv) > 1 else ('ignis', 'cave_dweller')):
        globals()[n]()
