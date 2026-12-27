#!/usr/bin/env python3.11
"""One of his moves, drawn without the game: him on a floor of blocks, a player's height beside him, from two sides (2026-12-26, the fight's polish: every attack is looked at here before it is run).

    python3.11 tools/move_view.py out.png swipe [n=12] [views=34,side,top] [skin=papon_boss] [from=0] [to=1.2] [you=3] [size=300] [hide=apron,...]
    python3.11 tools/move_view.py out.mp4 swipe views=34 size=480          the clip itself, 20 pictures a second, three times over

you: how far in front of him the player stands (0: nobody). Ticks are printed on every picture."""
import os
import subprocess
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import finale_animatic as A
import finale_raster as R

VIEWS = {'34': (-3.4, 2.3, -4.4), 'side': (-5.6, 1.6, -.6), 'front': (0, 1.7, -5.6), 'back': (2.6, 2.6, 4.6), 'top': (-.6, 7.0, -2.2), 'left': (5.6, 1.6, -.6), 'close': (-1.5, 1.9, -2.6), 'you': (.35, 1.62, -4.2)}
SCALE = {'papon_boss': 1.5, 'papon_boss_baked': 1.75, 'papon_ascended': 2.0, 'papon_muertos': 2.2}
FACE_OFF = ('tears', 'sweat')


def box(lo, hi):
    (x, y, z), (X, Y, Z) = lo, hi
    return np.array([[[x, y, z], [X, y, z], [X, Y, z], [x, Y, z]], [[X, y, Z], [x, y, Z], [x, Y, Z], [X, Y, Z]], [[x, y, Z], [x, y, z], [x, Y, z], [x, Y, Z]],
                     [[X, y, z], [X, y, Z], [X, Y, Z], [X, Y, z]], [[x, Y, z], [X, Y, z], [X, Y, Z], [x, Y, Z]]], float)


def floor():
    r = np.random.default_rng(4)
    t = np.ones((32, 32, 4), np.float32)
    for i in range(2):
        for j in range(2):
            v = (.40 if (i + j) % 2 else .45) + r.normal(0, .010, (16, 16, 1))
            t[i * 16:i * 16 + 16, j * 16:j * 16 + 16, :3] = v * np.array([1.05, 1.0, .90])
    return t * np.array([255, 255, 255, 255], np.float32) if A.Tex.papon('textures/entity/papon_boss.png').max() > 2 else t


class Stage:
    def __init__(self, skin):
        self.atlas = R.Atlas()
        self.rig = A.Rig('papon_boss' if skin.startswith('papon_boss') else skin, skin, 'papon_boss', self.atlas)
        f = floor()
        self.ft = self.atlas.add('floor', f)
        g = np.ones((8, 8, 4), np.float32)
        g[..., :3] = f[..., :3].mean() * np.array([.62, .74, 1.0])
        g[..., 3] = f[..., 3].max()
        self.yt = self.atlas.add('you', g)
        self.atlas.bake()
        self.k = SCALE.get(skin, 1.5)

    def draw(self, clip, t, eye, size, you, hide=(), aim=(0, 1.15, -.5), fov=44):
        rig = self.rig
        M, vis = rig.pose(clip, t, hidden=hide)
        P, UV, sh = rig.world(A.S(self.k), M, vis)
        cv = A.Canvas(size, size, eye, aim, fov, 0, self.atlas)
        cv.color[:] = (.17, .18, .22)
        q = [np.array([[x, 0, z], [x + 2, 0, z], [x + 2, 0, z + 2], [x, 0, z + 2]], float) for x in range(-8, 8, 2) for z in range(-10, 6, 2)]
        uv = np.tile(np.array([[0, 0], [32, 0], [32, 32], [0, 32]], float), (len(q), 1, 1))
        cv.quads(np.array(q), uv, np.full(len(q), self.ft, np.int64), np.ones((len(q), 3)))
        if you:
            b = np.concatenate([box((-.25, .72, -you - .12), (.25, 1.42, -you + .12)), box((-.25, 1.42, -you - .25), (.25, 1.8, -you + .25)), box((-.24, 0, -you - .11), (-.02, .72, -you + .11)), box((.02, 0, -you - .11), (.24, .72, -you + .11))])
            u = np.tile(np.array([[1, 1], [7, 1], [7, 7], [1, 7]], float), (len(b), 1, 1))
            sh2 = np.tile([.8, .8, .6, .6, 1.0], len(b) // 5)
            cv.quads(b, u, np.full(len(b), self.yt, np.int64), np.outer(sh2, np.ones(3)))
        cv.quads(P, UV, rig.tid, np.outer(.42 + .58 * sh, np.ones(3)))
        return cv, M


def main():
    out, clip = sys.argv[1:3]
    o = dict(a.split('=', 1) for a in sys.argv[3:] if '=' in a)
    skin = o.get('skin', 'papon_boss')
    st = Stage(skin)
    length = st.rig.channels(clip)[0]
    a, z = float(o.get('from', 0)), float(o.get('to', length))
    views = o.get('views', '34,side').split(',')
    size, you = int(o.get('size', 300)), float(o.get('you', 3))
    hide = tuple(x for x in o.get('hide', '').split(',') if x)
    movie = out.endswith('.mp4')
    times = [a + i / 20 for i in range(int(round((z - a) * 20)) + 1)] if movie else [a + (z - a) * i / (int(o.get('n', 12)) - 1) for i in range(int(o.get('n', 12)))]
    rows = []
    for v in views:
        row = []
        for t in times:
            cv, M = st.draw(clip, t, VIEWS[v], size, you, hide)
            im = cv.image() if hasattr(cv, 'image') else Image.fromarray((np.clip(cv.color, 0, 1) * 255).astype(np.uint8))
            ImageDraw.Draw(im).text((5, 4), '%s %d' % (clip, round(t * 20)), fill=(255, 236, 160))
            row.append(im)
        rows.append(row)
    if movie:
        w, h = size * len(views), size
        p = subprocess.Popen(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-s', '%dx%d' % (w, h), '-r', '20', '-i', '-', '-pix_fmt', 'yuv420p', '-crf', '18', out], stdin=subprocess.PIPE)
        for _ in range(int(o.get('times', 3))):
            for i in range(len(times)):
                page = Image.new('RGB', (w, h))
                for j, r in enumerate(rows):
                    page.paste(r[i], (size * j, 0))
                p.stdin.write(page.tobytes())
        p.stdin.close()
        p.wait()
    else:
        across = int(o.get('across', 6))
        page = Image.new('RGB', (size * min(across, len(times)), size * sum(-(-len(r) // across) for r in rows)))
        y = 0
        for r in rows:
            for i, im in enumerate(r):
                page.paste(im, (size * (i % across), y + size * (i // across)))
            y += size * -(-len(r) // across)
        page.save(out)
    print(out, '%d ticks' % round(length * 20))


if __name__ == '__main__':
    main()
