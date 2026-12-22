#!/usr/bin/env python3
"""The finale's props as Blockbench projects, to look at and turn round there (the shapes and pictures are made in finale_props/*/src/model.py: a change
made in Blockbench has to be carried back into the script).

    python3.11 tools/finale_props/to_bb.py strat table tankard mic      writes tools/blockbench/finale_<name>.bbmodel (a free model, one mesh, its texture)
"""
import base64
import json
import os
import sys
import uuid

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..')
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')


def project(name):
    m = json.load(open(os.path.join(ASSETS, 'meshes/finale_%s.json' % name)))
    png = open(os.path.join(ASSETS, m['texture'].split(':')[1]), 'rb').read()
    w, h = int.from_bytes(png[16:20], 'big'), int.from_bytes(png[20:24], 'big')
    ids = lambda k: str(uuid.uuid5(uuid.NAMESPACE_URL, 'papon/finale/%s/%s' % (name, k)))
    p, uv, verts, seen, faces = m['positions'], m['uvs'], {}, {}, {}
    for i in range(0, len(m['indices']), 4):
        f = {'uv': {}, 'vertices': [], 'texture': 0}
        for v in m['indices'][i:i + 4]:
            at = (round(-p[v * 3], 4) + 0.0, round(p[v * 3 + 1], 4), round(p[v * 3 + 2], 4))
            k = seen.setdefault(at, 'v%d' % len(seen))
            verts[k] = list(at)
            if k not in f['uv']:
                f['vertices'].append(k)
            f['uv'][k] = [round(uv[v * 2] * w, 3), round((1 - uv[v * 2 + 1]) * h, 3)]
        faces['f%d' % (i // 4)] = f
    mesh = {'name': name, 'type': 'mesh', 'uuid': ids('mesh'), 'origin': [0, 0, 0], 'rotation': [0, 0, 0], 'color': 0, 'visibility': True, 'vertices': verts, 'faces': faces}
    return {'meta': {'format_version': '4.10', 'model_format': 'free', 'box_uv': False}, 'name': 'finale_' + name, 'resolution': {'width': w, 'height': h},
            'elements': [mesh], 'outliner': [mesh['uuid']],
            'textures': [{'name': name + '.png', 'id': '0', 'uuid': ids('texture'), 'width': w, 'height': h, 'uv_width': w, 'uv_height': h, 'render_mode': 'default',
                          'source': 'data:image/png;base64,' + base64.b64encode(png).decode()}]}


if __name__ == '__main__':
    for n in sys.argv[1:]:
        out = os.path.normpath(os.path.join(ROOT, 'tools/blockbench/finale_%s.bbmodel' % n))
        json.dump(project(n), open(out, 'w'), separators=(',', ':'))
        print(out)
