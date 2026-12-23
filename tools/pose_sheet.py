#!/usr/bin/env python3
"""A contact sheet of one GeckoLib animation, drawn in software: poses checked without Blockbench or the game.

  python3.11 tools/pose_sheet.py <geo> <animation file> <animation> <out.png> <t,t,...> [yaw,pitch] [zoom] [texture]

geo_render's rasterizer, the bones moved by the animation's keys (easings, catmull-rom, holds). yaw 0 = in front of his face,
negative = from his right. zoom 1 = the whole body.
"""
import json, math, os, sys
import numpy as np
from PIL import Image, ImageDraw

import geo_render as G


def ease(name, x):
    if name in (None, 'linear'): return x
    if name == 'easeInOutSine': return -(math.cos(math.pi * x) - 1) / 2
    if name == 'easeOutSine': return math.sin(x * math.pi / 2)
    if name == 'easeInSine': return 1 - math.cos(x * math.pi / 2)
    if name == 'easeOutQuad': return 1 - (1 - x) ** 2
    if name == 'easeInQuad': return x * x
    if name == 'easeInOutQuad': return 2 * x * x if x < .5 else 1 - (-2 * x + 2) ** 2 / 2
    if name == 'easeOutCubic': return 1 - (1 - x) ** 3
    if name == 'easeInCubic': return x ** 3
    if name == 'easeOutExpo': return 1 if x >= 1 else 1 - 2 ** (-10 * x)
    if name == 'easeInExpo': return 0 if x <= 0 else 2 ** (10 * x - 10)
    if name == 'easeOutBack': return 1 + 2.70158 * (x - 1) ** 3 + 1.70158 * (x - 1) ** 2
    if name == 'easeOutBounce':
        for a, b, c in ((1 / 2.75, 0, 0), (2 / 2.75, 1.5, .75), (2.5 / 2.75, 2.25, .9375), (9, 2.625, .984375)):
            if x < a: return 7.5625 * (x - b / 2.75) ** 2 + c
    return x


def channel(keys, t, rest):
    if keys is None: return np.array(rest, float)
    if isinstance(keys, list): return np.array(keys, float)
    if 'vector' in keys: return np.array(keys['vector'], float)
    ks = sorted((float(k), v) for k, v in keys.items())
    vec = lambda v: np.array(v['vector'] if isinstance(v, dict) and 'vector' in v else v if isinstance(v, list) else v['post']['vector'], float)
    if t <= ks[0][0]: return vec(ks[0][1])
    for i in range(1, len(ks)):
        if t <= ks[i][0]:
            (t0, a), (t1, b) = ks[i - 1], ks[i]
            x = (t - t0) / max(1e-9, t1 - t0)
            A, B = vec(a), vec(b)
            if isinstance(b, dict) and b.get('lerp_mode') == 'catmullrom':
                P, Q = vec(ks[max(0, i - 2)][1]), vec(ks[min(len(ks) - 1, i + 1)][1])
                return .5 * (2 * A + (B - P) * x + (2 * P - 5 * A + 4 * B - Q) * x * x + (3 * A - P - 3 * B + Q) * x ** 3)
            return A + (B - A) * ease(b.get('easing') if isinstance(b, dict) else None, x)
    return vec(ks[-1][1])


def posed(geo, anim, t):
    """geo_render.quads with every bone where the animation has it at t."""
    bones = {b['name']: b for b in geo['bones']}
    memo = {}

    def mat(name):
        if name in memo: return memo[name]
        b = bones[name]
        a = anim['bones'].get(name, {})
        r = np.array(b.get('rotation', [0, 0, 0]), float) + channel(a.get('rotation'), t, [0, 0, 0])
        p, s, pv = channel(a.get('position'), t, [0, 0, 0]), channel(a.get('scale'), t, [1, 1, 1]), np.array(b.get('pivot', [0, 0, 0]), float)
        L = G.rot(*r) @ np.diag(s)
        o = pv + p - L @ pv
        if b.get('parent'):
            Lp, op = mat(b['parent'])
            L, o = Lp @ L, Lp @ o + op
        memo[name] = (L, o)
        return memo[name]
    out = []
    for b in geo['bones']:
        L, o = mat(b['name'])
        if not b.get('cubes') or abs(np.linalg.det(L)) < 1e-6: continue
        lone = {'bones': [dict(name='x', pivot=[0, 0, 0], cubes=b['cubes'])]}
        out += [((L @ p.T).T + o, uv) for p, uv in REST(lone)]
    return out


REST = G.quads


def sheet(geo_name, file, name, out, times, view=(-25, 6), zoom=1.0, tex=None, size=(300, 340), cols=6, at=None):
    geo = json.load(open(os.path.join(G.ASSETS, 'geo/entity', geo_name + '.geo.json')))['minecraft:geometry'][0]
    anims = json.load(open(os.path.join(G.ASSETS, 'animations/entity', file + '.animation.json')))['animations']
    anim = next(v for k, v in anims.items() if k == name or k.endswith('.' + name))
    T = Image.open(os.path.join(G.ASSETS, 'textures/entity', (tex or geo_name) + '.png'))
    ims = []
    c, h = np.array(at if at else [0, 16, -2], float), 20 / zoom
    for t in times:
        qs = posed(geo, anim, t)
        im = frame(geo, T, view, size, c, h, qs)
        ImageDraw.Draw(im).text((6, 4), '%.2f' % t, fill=(20, 20, 20))
        ims.append(im)
    rows = (len(ims) + cols - 1) // cols
    s = Image.new('RGB', (size[0] * min(cols, len(ims)), size[1] * rows), (255, 255, 255))
    for i, im in enumerate(ims): s.paste(im, (i % cols * size[0], i // cols * size[1]))
    s.save(out)
    print(out)


def frame(geo, T, view, size, c, h, qs):
    """geo_render.render, framed on c with h pixels either way instead of on the model's box."""
    G.quads = lambda g: qs
    im = G.render(geo, T, *view, size=size, about=(c, h * .96))
    G.quads = REST
    return im


if __name__ == '__main__':
    a = sys.argv
    v = tuple(float(x) for x in a[6].split(',')) if len(a) > 6 else (-25, 6)
    sheet(a[1], a[2], a[3], a[4], [float(x) for x in a[5].split(',')], v, float(a[7]) if len(a) > 7 else 1.0, a[8] if len(a) > 8 else None)
