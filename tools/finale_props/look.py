#!/usr/bin/env python3
"""The finale's props as the game gets them (their exported meshes; vanilla things out of the jars), each turned to its best side: a sheet to judge them by.

    python3.11 tools/finale_props/look.py out.png strat table:-30,20 chest amp:200,10,1.4 ...      name[:yaw[,pitch[,zoom]]] ("chest": the vanilla one, full, open); name*2: two tiles wide
    @stage.flyingv: straight from its script (finale_props/stage/src/model.py), before it is exported
    options: cols=4 size=320x360 title=Text   k=v before the names; aa is 3
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..'))
import finale_animatic as F  # noqa: E402
from finale_animatic import R, T, Rx, Ry, Rz  # noqa: E402

AA = 3
BACK = np.array([0.155, 0.15, 0.185])


def heap():
    """finale/Vanilla.HEAP, read out of the Java."""
    import re
    s = open(os.path.join(F.ROOT, 'src/main/java/com/groid/papon/finale/Vanilla.java')).read()
    s = s[s.index('HEAP = {') + 8:]
    return [[float(v.strip().rstrip('F')) for v in r.split(',')] for r in re.findall(r'\{([^{}]*)\}', s[:s.index('};')])]


def pieces(name):
    """[(mesh name, matrix)] of what is drawn for a name."""
    if name == 'chest':
        out = [('chest:1.00', np.eye(4))]
        for b, x, y, z, yaw, pitch, roll, k, up in heap():
            m = T(x / 16, (y + up) / 16, z / 16) @ Ry(yaw) @ Rx(pitch) @ Rz(roll) @ np.diag([k, k, k, 1])
            out.append(('block:minecraft:netherite_block' if b else 'item:minecraft:netherite_ingot', m))
        return out
    if name == 'tempest':
        return [(F.TEMPEST, np.eye(4))]
    return [(name, np.eye(4))]


class Fresh:
    """A prop out of its script as a Mesh is."""
    mods = {}

    def __init__(self, name, atlas):
        import gen_finale_props as G
        folder, fn = name[1:].split('.')
        m = self.mods.setdefault(folder, None) or G.load('finale_props/%s/src' % folder)
        self.mods[folder] = m
        fs = G.faces(getattr(m, fn)())
        rects, img = G.pack([f[1] for f in fs])
        self.P = np.array([f[0] for f in fs]) / 16 * getattr(m, 'SCALE', {}).get(fn, 1)
        self.UV = np.array([[(x, y), (x, y + h), (x + w, y + h), (x + w, y)] for x, y, w, h in rects], float)
        self.glow = np.array([f[2] for f in fs])
        self.tid = {'': atlas.add(name, img.astype(np.float32) / 255)}


def tile(spec, W, H):
    name, _, view = spec.partition(':') if not spec.startswith(('item:', 'block:')) else (*spec.rsplit('@', 1)[:1], '', spec.rsplit('@', 1)[1] if '@' in spec else '')
    v = [float(x) for x in view.split(',')] if view else []
    yaw, pitch, zoom = (v + [32, 20, 1.0][len(v):])[:3]
    a = R.Atlas()
    a.add('white', np.ones((1, 1, 4), np.float32))
    got = [(Fresh(n, a) if n[0] == '@' else F.Real(n, a) if ':' in n else F.Mesh(n, a), m) for n, m in pieces(name)]
    a.bake()
    quads = []
    for m, M in got:
        if isinstance(m, F.Real):
            P, UV, tid = m.frames[0]
            glow = np.full(len(P), m.glow)
        else:
            P, UV, tid, glow = m.P, m.UV, np.full(len(m.P), m.tid['']), m.glow
        quads.append((P @ M[:3, :3].T + M[:3, 3], UV, tid, glow))
    lo = np.min([q[0].min((0, 1)) for q in quads], 0)
    hi = np.max([q[0].max((0, 1)) for q in quads], 0)
    c = (lo + hi) / 2
    # the camera far off with a long lens; the thing fills its tile
    d = (Ry(yaw) @ Rx(-pitch))[:3, 2]
    far = 40.0
    cv = F.Canvas(W * AA, H * AA, c + d * far, c, 10, 0, a)
    pts = np.concatenate([q[0].reshape(-1, 3) for q in quads]) - c
    ex, ey = np.abs(pts @ cv.r).max(), np.abs(pts @ cv.u).max()
    half = max(ey / (H * 0.84), ex / (W * 0.88)) * H / zoom
    cv.focal = (H * AA / 2) / (half / far)
    cv.color[:] = BACK
    for P, UV, tid, glow in quads:
        n = np.cross(P[:, 1] - P[:, 0], P[:, 3] - P[:, 0])
        n /= np.maximum(np.linalg.norm(n, axis=1, keepdims=True), 1e-9)
        n *= np.sign((n * d).sum(1, keepdims=True) + 1e-9)
        # the game's two lights on an entity: both from above, one from each side
        s = np.clip(0.4 + 0.6 * (np.maximum(0, n @ np.array([0.16, 0.81, 0.56])) + np.maximum(0, n @ np.array([-0.16, 0.81, -0.56]))), 0, 1)
        s = np.where(glow, 1, s)
        cv.quads(P, UV, tid, np.repeat(s[:, None], 3, 1))
    im = Image.fromarray((np.clip(cv.color, 0, 1) * 255).astype(np.uint8)).resize((W, H), Image.BOX)
    return im, (hi - lo) * 16


def main():
    args = [a for a in sys.argv[2:]]
    opt = dict(a.split('=') for a in args if '=' in a and '[' not in a)
    names = [a for a in args if not ('=' in a and '[' not in a)]
    cols = int(opt.get('cols', 4))
    W, H = (int(x) for x in opt.get('size', '320x340').split('x'))
    at, x, y = [], 0, 0
    for n in names:
        n, _, w = n.partition('*')
        w, _, v = w.partition(':')
        w = int(w or 1)
        if x + w > cols:
            x, y = 0, y + 1
        at.append((n + (':' + v if v else ''), x, y, w))
        x += w
    rows = y + 1
    top = 34 if 'title' in opt else 0
    out = Image.new('RGB', (cols * W, rows * H + top), tuple((BACK * 255).astype(int)))
    d = ImageDraw.Draw(out)
    f = ImageFont.truetype('/System/Library/Fonts/Helvetica.ttc', 15)
    if top:
        d.text((12, 8), opt['title'].replace('_', ' '), fill=(235, 230, 215), font=ImageFont.truetype('/System/Library/Fonts/Helvetica.ttc', 19))
    for n, x, y, w in at:
        im, size = tile(n, W * w, H)
        x, y = x * W, y * H + top
        out.paste(im, (x, y))
        d.rectangle((x, y, x + W * w - 1, y + H - 1), outline=(58, 56, 68))
        d.text((x + 8, y + H - 22), n.split(':')[0] if not n.startswith(('item:', 'block:')) else n, fill=(200, 196, 205), font=f)
    out.save(sys.argv[1])
    print(sys.argv[1], out.size)


if __name__ == '__main__':
    main()
