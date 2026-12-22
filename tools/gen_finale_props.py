"""The finale's props, from their 3dixel models (tools/finale_props/{src,ticket/src,altar/src,extras/src}/model.py: PROPS; those the finale's Act IV uses are in venue, stage and house, on pix.py) into
the game: one quad mesh per prop (assets/papon/meshes/finale_<prop>.json, the SkinnedMesh format, one bone) and its texture atlas
(textures/entity/finale/<prop>.png). Every face is placed with the same transforms the 3dixel renderer uses, so the game shows
exactly the previews. Faces drawn unlit in 3dixel (alpha > 1.5: candle flames) go in the mesh's "glow" group, the rest in "lit".

  python3 tools/gen_finale_props.py            # all of them
  python3 tools/gen_finale_props.py --sheet out.png   # also a contact sheet of the exported meshes, rendered back from the json
"""
import importlib.util
import json
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'papon')
CORE = os.path.join(os.path.expanduser('~'), '.claude', 'skills', '3dixel', 'core')
sys.path.insert(0, CORE)
from render import OPPOSITE, apply_transforms, box_faces  # noqa: E402

MODELS = ['finale_props/src', 'finale_props/ticket/src', 'finale_props/altar/src', 'finale_props/extras/src', 'finale_props/act3/src', 'finale_props/act4/src', 'finale_props/show/src', 'finale_props/party/src', 'finale_props/venue/src', 'finale_props/stage/src', 'finale_props/house/src']


def load(folder):
    spec = importlib.util.spec_from_file_location('m_' + folder.replace('/', '_'), os.path.join(HERE, folder, 'model.py'))
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


def faces(parts):
    """(corners 4x3 in the order o, o+v, o+u+v, o+u: counter-clockwise seen from outside), texture (h, w, 3|4), glow)."""
    out = []
    for p in parts:
        for name, (o, u, v) in box_faces(p['from'], p['to']).items():
            tex = p['tex'].get(name)
            if tex is None:
                continue
            o = np.asarray(o, float)
            pts = [o, o + v, o + np.add(u, v), o + u]
            w = np.array([apply_transforms(q, p['tr']) for q in pts])
            if np.linalg.norm(np.cross(w[3] - w[0], w[1] - w[0])) < 1e-9:
                continue
            glow = tex.shape[-1] == 4 and float(tex[..., 3].max()) > 1.5
            out.append((w, tex, glow))
            if p.get('double') and p['tex'].get(OPPOSITE[name]) is None:
                # the card's back: the same picture seen from behind (as the 3dixel renderer draws it)
                out.append((w[[3, 2, 1, 0]], tex[:, ::-1], glow))
    return out


def pack(texes):
    """Shelf-pack the face pictures (1 pixel gutter of repeated edge) into a power-of-two atlas: rects (x, y, w, h) + image."""
    order = sorted(range(len(texes)), key=lambda i: -texes[i].shape[0])
    size = 16
    while True:
        rects, x, y, row = [None] * len(texes), 0, 0, 0
        ok = True
        for i in order:
            h, w = texes[i].shape[:2]
            if x + w + 2 > size:
                x, y, row = 0, y + row, 0
            if y + h + 2 > size or w + 2 > size:
                ok = False
                break
            rects[i] = (x + 1, y + 1, w, h)
            x += w + 2
            row = max(row, h + 2)
        if ok:
            break
        size *= 2
    img = np.zeros((size, size, 4), np.uint8)
    for (x, y, w, h), t in zip(rects, texes):
        rgb = np.clip(np.round(t[..., :3] * 255), 0, 255).astype(np.uint8)
        a = ((t[..., 3] > 0.5) * 255).astype(np.uint8) if t.shape[-1] == 4 else np.full((h, w), 255, np.uint8)
        tile = np.dstack([rgb, a])
        tile = np.pad(tile, ((1, 1), (1, 1), (0, 0)), mode='edge')
        img[y - 1:y + h + 1, x - 1:x + w + 1] = tile
    return rects, img


def export(name, parts, skin='', k=1.0):
    """k: how much smaller than drawn the mesh is (a prop the scene draws bigger: its texels still come out a sixteenth of a block)."""
    fs = faces(parts)
    order = [i for i, f in enumerate(fs) if not f[2]] + [i for i, f in enumerate(fs) if f[2]]
    fs = [fs[i] for i in order]
    rects, img = pack([f[1] for f in fs])
    S = img.shape[0]
    pos, nrm, uvs, idx = [], [], [], []
    for (w, tex, glow), (x, y, tw, th) in zip(fs, rects):
        n = np.cross(w[1] - w[0], w[3] - w[0])
        n = -n / np.linalg.norm(n)
        # o, o+v, o+u+v, o+u  ->  texture (0,0), (0,1), (1,1), (1,0) of the face's rect
        for (q, (a, b)) in zip(w, ((0, 0), (0, 1), (1, 1), (1, 0))):
            idx.append(len(pos) // 3)
            pos += [round(-q[0] * k, 4), round(q[1] * k, 4), round(q[2] * k, 4)]   # SkinnedMesh mirrors x back on load
            nrm += [round(-n[0], 4), round(n[1], 4), round(n[2], 4)]
            uvs += [round((x + a * tw) / S, 6), round(1 - (y + b * th) / S, 6)]
    if skin:
        Image.fromarray(img).save(os.path.join(ASSETS, 'textures', 'entity', 'finale', f'{name}_{skin}.png'))
        return len(fs), S
    lit = sum(1 for f in fs if not f[2])
    mesh = {'credit': 'tools/gen_finale_props.py', 'texture': f'papon:textures/entity/finale/{name}.png', 'bones': ['root'],
            'corners': 4, 'influences': 1, 'groups': {'lit': [0, lit * 4], 'glow': [lit * 4, (len(fs) - lit) * 4]},
            'positions': pos, 'normals': nrm, 'uvs': uvs, 'indices': idx, 'joints': [0] * (len(pos) // 3),
            'weights': [1] * (len(pos) // 3)}
    with open(os.path.join(ASSETS, 'meshes', f'finale_{name}.json'), 'w') as f:
        json.dump(mesh, f, separators=(',', ':'))
    os.makedirs(os.path.join(ASSETS, 'textures', 'entity', 'finale'), exist_ok=True)
    Image.fromarray(img).save(os.path.join(ASSETS, 'textures', 'entity', 'finale', f'{name}.png'))
    return len(fs), S


def sheet(names, out):
    """Render each exported mesh back from its json + atlas (not from the 3dixel parts): what the game will get."""
    import render as R
    tiles = []
    for name in names:
        m = json.load(open(os.path.join(ASSETS, 'meshes', f'finale_{name}.json')))
        atlas = np.asarray(Image.open(os.path.join(ASSETS, 'textures', 'entity', 'finale', f'{name}.png')).convert('RGBA'), float) / 255
        P = np.array(m['positions']).reshape(-1, 3) * [-1, 1, 1]
        UV = np.array(m['uvs']).reshape(-1, 2)
        S = atlas.shape[0]
        glow0 = m['groups']['glow'][0]
        parts = []
        for k in range(0, len(m['indices']), 4):
            q = P[k:k + 4]
            uv = UV[k:k + 4]
            x0, y0 = int(round(uv[0][0] * S)), int(round((1 - uv[0][1]) * S))
            x1, y1 = int(round(uv[2][0] * S)), int(round((1 - uv[2][1]) * S))
            tex = atlas[y0:y1, x0:x1].copy()
            if k >= glow0:
                tex[..., 3] = np.where(tex[..., 3] > 0.5, 2.0, 0)
            # a quad as a zero-thickness box: o = q[0], u = q[3]-q[0], v = q[1]-q[0]; rebuild via a frame
            parts.append(('quad', q, tex))
        tiles.append((name, parts))
    # draw with a tiny rasteriser that mirrors render.render for quads
    imgs = []
    for name, quads in tiles:
        imgs.append(R_quads(quads, name))
    w = sum(i.width for i in imgs)
    canvas = Image.new('RGB', (w, max(i.height for i in imgs)), (40, 40, 44))
    x = 0
    for i in imgs:
        canvas.paste(i, (x, 0))
        x += i.width
    canvas.save(out)
    print(out)


def R_quads(quads, name, size=(300, 300), yaw=-35, pitch=24):
    import render as R
    pts = np.concatenate([q for _, q, _ in quads])
    c = (pts.min(0) + pts.max(0)) / 2
    span = np.linalg.norm(pts.max(0) - pts.min(0))
    sc = size[0] * 0.8 / max(span, 1)
    cam = R.rot_matrix(pitch, 0, 0) @ R.rot_matrix(0, yaw, 0)
    W, H = size
    color = np.full((H, W, 3), 40 / 255)
    depth = np.full((H, W), -1e9)
    view = cam.T @ np.array([0, 0, 1.0])

    def proj(p):
        q = cam @ (p - c)
        return np.array([W / 2 + q[0] * sc, H / 2 - q[1] * sc]), q[2]
    for _, q, tex in quads:
        o, u, v = q[0], q[3] - q[0], q[1] - q[0]
        n = np.cross(u, v)
        n = -n / np.linalg.norm(n)
        if np.dot(n, view) <= 0:
            continue
        s0, d0 = proj(o)
        su, du = proj(o + u)
        sv, dv = proj(o + v)
        su, sv, du, dv = su - s0, sv - s0, du - d0, dv - d0
        m = np.array([[su[0], sv[0]], [su[1], sv[1]]])
        if abs(np.linalg.det(m)) < 1e-6:
            continue
        inv = np.linalg.inv(m)
        cs = np.array([s0, s0 + su, s0 + sv, s0 + su + sv])
        xa, ya = np.maximum(np.floor(cs.min(0)).astype(int), 0)
        xb, yb = np.minimum(np.ceil(cs.max(0)).astype(int), [W - 1, H - 1])
        if xa > xb or ya > yb:
            continue
        gx, gy = np.meshgrid(np.arange(xa, xb + 1) + 0.5, np.arange(ya, yb + 1) + 0.5)
        px, py = gx - s0[0], gy - s0[1]
        a = inv[0, 0] * px + inv[0, 1] * py
        b = inv[1, 0] * px + inv[1, 1] * py
        inside = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
        d = d0 + a * du + b * dv
        th, tw = tex.shape[:2]
        texel = tex[np.clip((b * th).astype(int), 0, th - 1), np.clip((a * tw).astype(int), 0, tw - 1)]
        win = inside & (d > depth[ya:yb + 1, xa:xb + 1]) & (texel[..., 3] > 0.5)
        shade = 0.58 + 0.42 * max(0.0, float(np.dot(n, R.LIGHT)))
        shade = np.where(texel[..., 3] > 1.5, 1.0, shade)[..., None]
        sub = color[ya:yb + 1, xa:xb + 1]
        sub[win] = (texel[..., :3] * shade)[win]
        depth[ya:yb + 1, xa:xb + 1][win] = d[win]
    return Image.fromarray(np.clip(color * 255, 0, 255).astype(np.uint8))


def main():
    names = []
    only = sys.argv[sys.argv.index('--only') + 1] if '--only' in sys.argv else ''      # a folder: --only show
    want = sys.argv[sys.argv.index('--names') + 1].split(',') if '--names' in sys.argv else None      # some props: --names amp,chair
    for folder in MODELS:
        if only and only not in folder.split('/'):
            continue
        mod = load(folder)
        for name, fn in mod.PROPS.items():
            if want and name not in want:
                continue
            n, S = export(name, fn(), k=getattr(mod, 'SCALE', {}).get(name, 1.0))
            names.append(name)
            print(f'{name}: {n} faces, atlas {S}')
        # the pictures his photo turns into (OfrendaBlocking.PHOTOS): the same mesh, other textures (frame_<skin>.png)
        if 'frame' in mod.PROPS and not want:
            for skin in ('left', 'right', 'empty'):
                mod.PHOTO = '_' + skin
                export('frame', mod.PROPS['frame'](), skin)
            mod.PHOTO = ''
        # the altar's candles while the photo is alive (OfrendaFx.flames): altar_blue.png
        if 'altar' in mod.PROPS and not want:
            was, mod.FLAME = mod.FLAME, mod.pal('#1c3cb0', '#2e78f0', '#58b8ff', '#b4ecff', '#ffffff')
            export('altar', mod.PROPS['altar'](), 'blue')
            mod.FLAME = was
    if '--sheet' in sys.argv:
        sheet(names, sys.argv[sys.argv.index('--sheet') + 1])


if __name__ == '__main__':
    main()
