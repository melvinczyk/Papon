#!/usr/bin/env python3
"""The fight's props as they stand, against the ones they replace: tools/fight_props/props.png.   python3.11 tools/fight_props/look.py [name,name]"""
import io
import json
import os
import subprocess
import sys

import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [os.path.join(HERE, 'src'), os.path.join(HERE, '..'), os.path.join(os.path.expanduser('~'), '.claude/skills/3dixel/core')]
import kit  # noqa: E402
import model  # noqa: E402
import render  # noqa: E402


def shot(parts, yaw, size, view, bg=(88, 92, 104)):
    return render.shot(parts, yaw, size, view, shadow=False, bg=bg)


ROOT = os.path.join(HERE, '..', '..')
ASSETS = 'src/main/resources/assets/papon/'
FACE = {'north': 'front', 'south': 'back', 'east': 'left', 'west': 'right', 'up': 'top', 'down': 'bottom'}


def was(path):
    return subprocess.run(['git', 'show', REV + ':' + ASSETS + path], cwd=ROOT, capture_output=True, check=True).stdout


REV = '9910440'                 # before any of these


def sheet(path):
    a = np.asarray(Image.open(io.BytesIO(was(path))).convert('RGBA'), float) / 255
    a = a.copy()
    a[..., 3] = np.where(a[..., 3] < 0.5, 0, 1)
    return a


def old(name):
    """What it was, out of git: a bone of his, or an item's model; turned to face +z."""
    bone = {'bottle': ('bottle', 'bottle_liquid'), 'empty': ('bottle',), 'handle': ('handle', 'handle_liquid'), 'glass': ('cup_r',), 'coupon': ('fraud_coupon',)}.get(name)
    out = []

    def add(o, size, tex):
        (x, y, z), (w, h, d) = o, size
        p = kit.part((-x - w, y, -z - d), (-x, y + h, -z), tex)
        p['double'] = 0 in size
        out.append(p)
    if bone:
        a = sheet('textures/entity/papon_boss.png')
        for b in json.loads(was('geo/entity/papon_boss.geo.json'))['minecraft:geometry'][0]['bones']:
            for c in b.get('cubes', []) if b['name'] in bone else []:
                w, h, d = (int(v) for v in c['size'])
                uv = c['uv']
                if isinstance(uv, list):
                    u, v = (int(q) for q in uv)
                    r = {'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d), 'east': (u, v + d, d, h), 'north': (u + d, v + d, w, h), 'west': (u + d + w, v + d, d, h), 'south': (u + 2 * d + w, v + d, w, h)}
                else:
                    r = {k: tuple(int(q) for q in (*f['uv'], *f['uv_size'])) for k, f in uv.items()}
                add(c['origin'], c['size'], {FACE[k]: a[y:y + q, x:x + p] for k, (x, y, p, q) in r.items() if p and q})
    elif name != 'rose':
        a = sheet('textures/item/%s.png' % name)
        for e in json.loads(was('models/item/%s.json' % name))['elements']:
            tex = {}
            for k, f in e['faces'].items():
                x0, y0, x1, y1 = (int(round(q * a.shape[0] / 16)) for q in f['uv'])
                tex[FACE[k]] = a[min(y0, y1):max(y0, y1), min(x0, x1):max(x0, x1)]
            add([e['from'][0] - 8, e['from'][1], e['from'][2] - 8], np.subtract(e['to'], e['from']), tex)
    return out


def main():
    names = sys.argv[1].split(',') if len(sys.argv) > 1 else list(model.PROPS)
    W, H = 250, 300
    rows = []
    for n in names:
        parts = model.build_parts(n)
        for q in kit.mixels(parts):
            print('mixel', n, q)
        row = []
        o = old(n)
        tilt = {'chancla': 34}.get(n, 14)
        if o:
            row.append(('before', shot(o, -28, (W, H), render.fit(o, (W, H), tilt))))
        view = render.fit(parts, (W, H), tilt)
        row += [(t, shot(parts, y, (W, H), view)) for t, y in (('new, front', -28), ('left', 62), ('back', 160))]
        top = render.fit(parts, (W, H), 58)
        row.append(('from above', shot(parts, -28, (W, H), top)))
        px = dict(view, scale=3.0)
        row.append(('small', shot(parts, -28, (W // 2, H), px)))
        im = Image.new('RGB', (sum(i.width for _, i in row) + 4 * len(row), H + 22), (30, 30, 36))
        x = 0
        for t, i in row:
            im.paste(i, (x, 22))
            ImageDraw.Draw(im).text((x + 6, 5), n + ': ' + t, (240, 240, 240))
            x += i.width + 4
        rows.append(im)
        print(n, len(parts), 'boxes', np.ptp(render.points(parts), axis=0).round(1))
    page = Image.new('RGB', (max(r.width for r in rows), sum(r.height for r in rows)))
    y = 0
    for r in rows:
        page.paste(r, (0, y))
        y += r.height
    page.save(os.path.join(HERE, 'props.png'))
    print(os.path.join(HERE, 'props.png'))


main()
