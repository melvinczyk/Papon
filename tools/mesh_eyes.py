"""Eyes that look about for the two mesh faces (EDP445, Badlands Chugs; 2026-12-26): each eyeball of a mesh from mh_human.py on a bone of its own (`ball_r`, `ball_l`, at its middle),
turned by client/NpcFace.balls. Run on what mh_human.export wrote (it calls this itself); by hand: python3.11 tools/mesh_eyes.py edp445 badlands_chugs"""
import json
import os
import sys

import numpy as np

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/papon')
BOX = {'ball_r': (0.82, 0.93, 0.90, 0.99), 'ball_l': (0.91, 0.93, 0.99, 0.99)}          # mh_human.EYE_BOXES


def patch(name):
    mp, gp = os.path.join(A, 'meshes', name + '.json'), os.path.join(A, 'geo/entity', name + '_mesh.geo.json')
    mesh, geo = json.load(open(mp)), json.load(open(gp))
    bones = geo['minecraft:geometry'][0]['bones']
    if 'ball_r' in mesh['bones']: return print(name, 'has them')
    P, UV = np.array(mesh['positions']).reshape(-1, 3), np.array(mesh['uvs']).reshape(-1, 2)
    lid = {b['name'][-1]: b['pivot'] for b in bones if b['name'].startswith('lid_')}
    for ball, (u0, v0, u1, v1) in BOX.items():
        side, e = ball[-1], 1e-4
        at = [(UV[:, 0] >= u0 - e) & (UV[:, 0] <= u1 + e) & (v >= v0 - e) & (v <= v1 + e) for v in (UV[:, 1], 1 - UV[:, 1])]
        # (the teeth and tongue share a box's corner with them: only what is in his eye socket)
        on = max((m & (np.abs(P - lid[side]).max(1) < 0.42) for m in at), key=lambda m: m.sum())
        lo, hi = P[on].min(0), P[on].max(0)
        mid = (lo + hi) / 2
        print(name, ball, int(on.sum()), 'corners', 'middle', mid.round(3), 'size', (hi - lo).round(3), 'lid pivot', lid[side])
        k = len(mesh['bones'])
        mesh['bones'].append(ball)
        for i in np.flatnonzero(on):
            mesh['joints'][2 * i:2 * i + 2] = [k, k]
            mesh['weights'][2 * i:2 * i + 2] = [1, 0]
        bones.append({'name': ball, 'parent': 'head', 'pivot': lid[side]})
    json.dump(mesh, open(mp, 'w'), separators=(',', ':'))
    json.dump(geo, open(gp, 'w'), separators=(',', ':'))


if __name__ == '__main__':
    for n in sys.argv[1:]: patch(n)
