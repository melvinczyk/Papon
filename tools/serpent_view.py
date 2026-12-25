#!/usr/bin/env python3
"""A serpent's head (or body) as the game draws it, mouth as wide as asked, from any side, without the game.
python3.11 tools/serpent_view.py out.png ouros,boros 0,0.5,1 40:8,90:0,0:0   (kinds, how open 0..1, yaw:pitch of the camera: 0 is face to face)
python3.11 tools/serpent_view.py fights      faces in one plane (they flicker in the game)"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

ASSETS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/papon')


def rot(rx, ry, rz):
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    return (np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
            @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]))


def cube(c):
    """[(four corners, four uvs)] of a box, as ModelPart.Cube lays it out."""
    x0, y0, z0, w, h, d = c['box']
    g, (u, v) = c.get('grow', 0), c['uv']
    x1, y1, z1 = x0 + w + g, y0 + h + g, z0 + d + g
    x0, y0, z0 = x0 - g, y0 - g, z0 - g
    if c.get('mirror'):
        x0, x1 = x1, x0
    f = [u, u + d, u + d + w, u + d + w + w, u + d + w + d, u + d + w + d + w]
    r = [v, v + d, v + d + h]
    a, b, e, g_ = (x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)
    i, j, k, l = (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)
    out = []
    for q, (u1, v1, u2, v2) in (((j, i, a, b), (f[1], r[0], f[2], r[1])), ((e, g_, l, k), (f[2], r[1], f[3], r[0])), ((a, i, l, g_), (f[0], r[1], f[1], r[2])),
                                ((b, a, g_, e), (f[1], r[1], f[2], r[2])), ((j, b, e, k), (f[2], r[1], f[4], r[2])), ((i, j, k, l), (f[4], r[1], f[5], r[2]))):
        if u1 == u2 or v1 == v2:
            continue
        out.append((np.array(q, float), np.array([(u2, v1), (u1, v1), (u1, v2), (u2, v2)], float)))
    return out


def quads(model, pose):
    """pose(name, [x y z rx ry rz], scale) may change them: (pose, scale)."""
    parts, done, out = model['parts'], {}, []

    def world(n):
        if n is None:
            return np.eye(3), np.zeros(3)
        if n not in done:
            p, s = pose(n, list(parts[n]['pose']))
            R, t = world(parts[n]['parent'])
            done[n] = R @ rot(*p[3:]) @ np.diag(s), R @ np.array(p[:3], float) + t
        return done[n]

    for n, p in parts.items():
        R, t = world(n)
        for c in p['cubes']:
            for q, uv in cube(c):
                out.append((q @ R.T + t, uv, n))
    return out


def draw(qs, tex, yaw, pitch, size=(560, 420), dist=150, fov=34, at=(0, 12, -2), light=(0.35, 0.8, 0.5)):
    W, H = size
    img, z = np.tile(np.array([26, 30, 52.]), (H, W, 1)), np.full((H, W), 1e9)
    a, b = math.radians(yaw), math.radians(pitch)
    fwd = -np.array([math.sin(a) * math.cos(b), math.sin(b), -math.cos(a) * math.cos(b)])          # (he looks down -z: yaw 0 is in his face)
    right = np.cross(fwd, [0, 1, 0]); right /= np.linalg.norm(right)
    up = np.cross(right, fwd)
    mid = np.array([-at[0], 24 - at[1], at[2]], float)
    eye, k = mid - fwd * dist, H / 2 / math.tan(math.radians(fov / 2))
    L = np.array(light) / np.linalg.norm(light)
    who = np.full((H, W), -1)
    for i, (q, uv, n) in enumerate(qs):
        p = np.stack([-q[:, 0], 24 - q[:, 1], q[:, 2]], 1)
        nrm = np.cross(p[1] - p[0], p[2] - p[0])
        ln = np.linalg.norm(nrm)
        if ln < 1e-9:
            continue
        nrm /= ln
        if nrm @ (eye - p[0]) < 0:
            nrm = -nrm
        shade = 0.62 + 0.38 * max(0, nrm @ L) + 0.08 * nrm[1]
        c = p - eye
        X, Y, Z = c @ right, c @ up, c @ fwd
        if Z.min() < 1:
            continue
        sx, sy = W / 2 + X / Z * k, H / 2 - Y / Z * k
        for tri in ((0, 1, 2), (0, 2, 3)):
            t = list(tri)
            ax, ay = sx[t], sy[t]
            x0, x1, y0, y1 = max(0, int(ax.min())), min(W - 1, int(ax.max()) + 1), max(0, int(ay.min())), min(H - 1, int(ay.max()) + 1)
            det = (ay[1] - ay[2]) * (ax[0] - ax[2]) + (ax[2] - ax[1]) * (ay[0] - ay[2])
            if x1 < x0 or y1 < y0 or abs(det) < 1e-9:
                continue
            gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5)
            l0 = ((ay[1] - ay[2]) * (gx - ax[2]) + (ax[2] - ax[1]) * (gy - ay[2])) / det
            l1 = ((ay[2] - ay[0]) * (gx - ax[2]) + (ax[0] - ax[2]) * (gy - ay[2])) / det
            l2 = 1 - l0 - l1
            iz = l0 / Z[t[0]] + l1 / Z[t[1]] + l2 / Z[t[2]]
            zz = 1 / np.maximum(iz, 1e-9)
            u = (l0 * uv[t[0], 0] / Z[t[0]] + l1 * uv[t[1], 0] / Z[t[1]] + l2 * uv[t[2], 0] / Z[t[2]]) * zz
            v = (l0 * uv[t[0], 1] / Z[t[0]] + l1 * uv[t[1], 1] / Z[t[1]] + l2 * uv[t[2], 1] / Z[t[2]]) * zz
            tx = tex[np.clip(np.floor(v).astype(int), 0, tex.shape[0] - 1), np.clip(np.floor(u).astype(int), 0, tex.shape[1] - 1)]
            ok = (l0 >= -1e-6) & (l1 >= -1e-6) & (l2 >= -1e-6) & (zz < z[y0:y1 + 1, x0:x1 + 1]) & (tx[..., 3] > 25)
            z[y0:y1 + 1, x0:x1 + 1][ok] = zz[ok]
            img[y0:y1 + 1, x0:x1 + 1][ok] = tx[ok][:, :3] * shade
            who[y0:y1 + 1, x0:x1 + 1][ok] = i
    return np.clip(img, 0, 255).astype(np.uint8), who


def gape(k, time=0.0):
    """The parts of an open mouth: client/SerpentModel.gape has the same sums."""
    try:
        import serpent_mouth as M
        return lambda n, p: M.pose(n, p, k, time)
    except ImportError:
        return lambda n, p: ((p[:3] + [p[3] + 0.75 * k] + p[4:], (1, 1, 1)) if n == 'lower_jaw' else (p, (1, 1, 1)))


def load(kind, part='head'):
    return (json.load(open('%s/serpent/%s_%s.json' % (ASSETS, kind, part))),
            np.asarray(Image.open('%s/textures/entity/serpent_%s_%s.png' % (ASSETS, kind, part)).convert('RGBA')).astype(float))


def fights(kind, k, part='head', near=0.03):
    """Faces of two boxes in one plane, looking the same way, one over the other: they flicker (back to back they are inside both). [(area, part, part, where)]"""
    m, tex = load(kind, part)
    qs = [(q, n, i) for i, (q, uv, n) in enumerate(quads(m, gape(k))) if tex[int(uv[:, 1].min()):int(math.ceil(uv[:, 1].max())), int(uv[:, 0].min()):int(math.ceil(uv[:, 0].max())), 3].max() > 25]
    out = []
    for i, (a, n, _) in enumerate(qs):
        e1, e2 = a[1] - a[0], a[3] - a[0]
        l1, l2 = np.linalg.norm(e1), np.linalg.norm(e2)
        if l1 * l2 < 1e-6:
            continue
        e1, e2 = e1 / l1, e2 / l2
        nn = np.cross(e1, e2)
        for b, o, _ in qs[i + 1:]:
            if np.abs((b - a[0]) @ nn).max() > near:
                continue
            x, y = (b - a[0]) @ e1, (b - a[0]) @ e2
            if n == o and np.allclose(sorted(map(tuple, a.round(3))), sorted(map(tuple, b.round(3)))) or {n, o} == {'body', 'tail'}:
                continue                                      # (a card's two sides; and those two are never drawn together)
            if np.cross(b[1] - b[0], b[3] - b[0]) @ nn < 0:
                continue
            w, h = min(l1, x.max()) - max(0, x.min()), min(l2, y.max()) - max(0, y.min())
            if w > 0.3 and h > 0.3:
                out.append((round(w * h, 1), n, o, np.round(b.mean(0), 1).tolist()))
    return sorted(out, reverse=True)


def main():
    if sys.argv[1] == 'fights':
        for kind in ('ouros', 'boros'):
            for part, k in (('head', 0.12), ('head', 1.0), ('body', 0)):
                for f in fights(kind, k, part)[:14]:
                    print(kind, part, k, *f)
        return
    out, kinds, opens, views = sys.argv[1:5]
    rows = []
    for kind in kinds.split(','):
        m, tex = load(kind)
        for o in opens.split(','):
            row = []
            for v in views.split(','):
                y, p = map(float, v.split(':'))
                im = Image.fromarray(draw(quads(m, gape(float(o))), tex, y, p)[0])
                ImageDraw.Draw(im).text((6, 4), '%s open %s  %s' % (kind, o, v), fill=(255, 255, 255))
                row.append(np.asarray(im))
            rows.append(np.concatenate(row, 1))
    Image.fromarray(np.concatenate(rows, 0)).save(out)
    print(out, rows[0].shape)


if __name__ == '__main__':
    main()
