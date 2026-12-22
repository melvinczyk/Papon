#!/usr/bin/env python3
"""A moment of the finale put in Blockbench as it stands (every part of the cast's rigs and the props as meshes, 16 to a block), and looked at from several sides.
python3.11 tools/bb_scene.py out.png helvar+enforcer SLAM-20,SLAM,SLAM+52 4.6,1.4,574.2 [sides=front,side,back,above] [dist=5] [keep]
Blockbench must be open with its MCP plugin. It opens its own project and closes only that one (keep: left open)."""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

import bb_mcp
import rig_strip

ROOT, A = rig_strip.ROOT, rig_strip.A
SIDES = {'front': (1, .25, 0), 'side': (0, .2, 1), 'back': (-1, .25, 0), 'away': (0, .2, -1), 'above': (.02, 1, 0), 'below': (.7, -.35, .5), 'three': (.75, .4, .55)}


def ev(js):
    out = bb_mcp.tool('risky_eval', {'code': js})
    if out.startswith(('[isError]', 'ERROR')):
        raise RuntimeError(out[:600])
    return out


def main():
    out, who, ts, aim = sys.argv[1:5]
    o = dict(a.split('=', 1) if '=' in a else (a, '1') for a in sys.argv[5:])
    mid = np.array([float(v) for v in aim.split(',')])
    d = rig_strip.frames(who, 'scene', ts)
    sides, dist, rows = o.get('sides', 'front,side,back,above').split(','), float(o.get('dist', 5)), []
    for f in d['frames']:
        tex, meshes = {}, []

        def add(name, png, P, UV):
            tex.setdefault(png, None)
            meshes.append({'name': name, 'tex': png, 'p': ((P - mid) * 16).round(3).tolist(), 'uv': UV.round(5).tolist()})
        for e in f['parts']:
            p = d['parts'][e[0]]
            if e[1] < 1 or p['glow'] and 'glow' in e[0]:
                continue
            q, M = np.array(p['quads'], float), np.array(e[2:], float).reshape(4, 4).T
            add(e[0], os.path.join(A, p['tex'].split(':')[1]), q[:, :12].reshape(-1, 4, 3) @ M[:3, :3].T + M[:3, 3], q[:, 12:].reshape(-1, 4, 2))
        for n, x, y, z, yaw, pitch, roll, k in f['props']:
            m = json.load(open(os.path.join(A, 'meshes/finale_%s.json' % n)))
            pos = np.array(m['positions'], float).reshape(-1, 3) / 16 * [-1, 1, 1]
            uv = np.array(m['uvs'], float).reshape(-1, 2)
            idx, M = np.array(m['indices'], int).reshape(-1, 4), rig_strip.F.placed_at((x, y, z), yaw, pitch, roll, k)
            uv[:, 1] = 1 - uv[:, 1]
            add(n, os.path.join(A, m['texture'].split(':')[1]), pos[idx] @ M[:3, :3].T + M[:3, 3], uv[idx])
        js = '/tmp/bb_scene_%d.json' % os.getpid()
        json.dump({'tex': list(tex), 'meshes': meshes}, open(js, 'w'))
        name = 'finale_scene_%d' % os.getpid()
        bb_mcp.tool('create_project', {'name': name, 'format': 'free'})
        # Blockbench reads the file itself: nothing big goes through the call
        print(ev('''(function(){ const d = JSON.parse(require("fs").readFileSync(%s, "utf8")), T = {};
          for (const p of d.tex) { const t = new Texture({name: p.split("/").pop()}).fromPath(p).add(false); T[p] = t; }
          let n = 0;
          for (const m of d.meshes) {
            const e = new Mesh({name: m.name, vertices: {}, faces: {}}).init();
            m.p.forEach((q, i) => { const k = e.addVertices(...q); const uv = {}; k.forEach((v, j) => { uv[v] = [m.uv[i][j][0], m.uv[i][j][1]]; }); e.addFaces(new MeshFace(e, {vertices: k, uv, texture: T[m.tex].uuid})); n++; });
          }
          return n + " faces"; })()''' % json.dumps(js)))
        ev('''(function(){ for (const m of Mesh.all) { const t = Texture.all.find(t => t.uuid == Object.values(m.faces)[0].texture); if (!t) continue; const w = t.getUVWidth ? t.getUVWidth() : Project.texture_width, h = t.getUVHeight ? t.getUVHeight() : Project.texture_height;
          for (const k in m.faces) for (const v in m.faces[k].uv) { m.faces[k].uv[v][0] *= w; m.faces[k].uv[v][1] *= h; } }
          Canvas.updateAll(); return true; })()''')
        vid = 'papon_scene'
        try:
            bb_mcp.tool('delete_offscreen_view', {'id': vid})
        except Exception:
            pass
        bb_mcp.tool('create_offscreen_view', {'id': vid, 'width': 560, 'height': 420, 'antialias': False, 'copy_view': 'none'})
        for s in sides:
            v = np.array(SIDES[s], float)
            r = bb_mcp.tool('set_camera_angle', {'view': vid, 'position': (v / np.linalg.norm(v) * dist * 16).tolist(), 'target': [0, 0, 0], 'projection': 'perspective'})
            im = Image.open(next(x for x in r.splitlines() if x.startswith('IMAGE '))[6:]).convert('RGB')
            ImageDraw.Draw(im).text((6, 4), f['t'] + ' ' + s, fill=(255, 210, 90))
            rows.append(im)
        os.remove(js)
        if 'keep' not in o:
            ev('(function(){ const p = ModelProject.all.find(p => p.name == %s); if (p) p.close(true); return true; })()' % json.dumps(name))
    w, h = rows[0].size
    n = len(sides)
    sheet = Image.new('RGB', (w * n, h * (len(rows) // n)))
    for i, im in enumerate(rows):
        sheet.paste(im, (w * (i % n), h * (i // n)))
    sheet.save(out)
    print(out)


if __name__ == '__main__':
    main()
