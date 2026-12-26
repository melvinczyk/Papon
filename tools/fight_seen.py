"""Is his face in view? (2026-12-24; the user on scene 3: "blocked views".) Every tick of a scene as it is played (the poses and the camera of tools/fight_draw.sh, so
every tick must have been posed: tools/fight_draw.sh --list "apology:@0-99999"), a line from the lens to each eye and to his mouth: what is in the way, and is it in
the picture at all. His own body turning away does not count (that is where he looks); an arm, the rose, his crown or his fries do.

  python3.11 tools/fight_seen.py apology            each stretch of 3 ticks or more with both eyes, or 8 or more with one eye or the mouth, covered or out of the picture"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import finale_animatic as FA  # noqa: E402
import pose_solver as PS  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
DRAW = os.path.join(ROOT, 'build/fight/draw')
FACE = {'right eye': (-4.5, 19.5, -8.4), 'left eye': (4.5, 19.5, -8.4), 'mouth': (0, 10, -8.6)}
# on his face, or behind it
SKIN = {'body', 'eye_r', 'eye_l', 'brow_r', 'brow_l', 'lid_r', 'lid_l', 'mouth', 'lip_up', 'lip_low', 'mouth_in', 'teeth', 'tongue', 'mouth_corner_r', 'mouth_corner_l', 'blood', 'sweat', 'tears', 'star', 'blush', 'nose', 'apron', 'mustache', 'rose_bite'}


def main(scene='apology'):
    """Whichever of his rigs the scene has him in, one after the other (from scene 5 on he is the golden one; from scene 6 the skeleton)."""
    rigs = {f['rig'] for f in json.load(open(os.path.join(DRAW, scene + '.json')))['frames'] if f.get('rig')}
    return sum(look(scene, r) for r in ('papon_boss', 'papon_ascended', 'papon_muertos') if r in rigs)


def look(scene, which):
    j = json.load(open(os.path.join(DRAW, scene + '.json')))
    poses = FA.Poses(DRAW, scene)
    rig = FA.Rig(which, which, 'papon_boss', type('Atlas', (), {'add': lambda self, n, t: 0})())
    geo = json.load(open(os.path.join(ROOT, 'src/main/resources/assets/papon/geo/entity/%s.geo.json' % which)))['minecraft:geometry'][0]
    boxes = []
    for b in geo['bones']:
        if b['name'] in SKIN:
            continue
        for c in b.get('cubes', []):
            o, s = np.array(c['origin'], float), np.array(c['size'], float)
            R, pv = (PS.rot(*c['rotation']), np.array(c['pivot'], float)) if 'rotation' in c else (np.eye(3), np.zeros(3))
            boxes.append((rig.index[b['name']], b['name'], o - .02, o + s + .02, R, pv))
    of = np.array([b[0] for b in boxes])
    lo, hi, Rc, Pc = (np.array([b[i] for b in boxes]) for i in (2, 3, 4, 5))
    faces = {k: np.array(v, float) for k, v in FACE.items()}
    runs, seen, shots = {}, 0, {}
    for f in j['frames']:
        got = poses.get(f['time'], 'him ' + which)
        if got is None or f['rig'] != which:
            continue
        M, vis = rig.pose_game(*got)
        x, y, z, yaw = f['him'][:4]
        a, k = math.radians(180 - yaw), (f.get('scale') or {1: 1.5, 2: 1.75}.get(f['form'], 1.5)) / 16
        # the rig's x is the other way about from the model's
        E = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]]) @ np.diag([-k, k, k])
        at, eye = np.array([x, y, z]), np.array(f['eye'])
        lens = np.linalg.inv(E) @ (eye - at)                                              # the lens, in the rig's px
        aim = np.array(f['aim']) - eye
        aim /= np.linalg.norm(aim)
        mid = E @ (M[rig.index['body']] @ np.array([0, 15, -8, 1.0]))[:3] + at
        front = M[rig.index['body']][:3, :3] @ np.array([0, 0, -1.0])
        to = lens - (M[rig.index['body']] @ np.array([0, 15, -8, 1.0]))[:3]
        turned = math.degrees(math.acos(max(-1, min(1, float(front @ to) / np.linalg.norm(to)))))
        off = math.degrees(math.acos(max(-1, min(1, float((mid - eye) @ aim) / np.linalg.norm(mid - eye)))))
        if off > f['fov'] * .8 or turned > 75:
            if off <= f['fov'] * .8:
                runs.setdefault((f['take'], 'his back or side (%d deg)' % (round(turned / 30) * 30)), []).append(f['time'])
            continue
        seen += 1
        shots.setdefault(f['take'], []).append(turned)
        r = np.cross(aim, [0, 1, 0])
        r /= np.linalg.norm(r)
        u = np.cross(r, aim)
        roll = math.radians(f.get('roll', 0))
        r, u = r * math.cos(roll) + u * math.sin(roll), u * math.cos(roll) - r * math.sin(roll)
        th = math.tan(math.radians(f['fov'] / 2))
        ok = vis & (np.abs(np.linalg.det(M[:, :3, :3])) > 1e-6)              # (what is put away is scaled to nothing)
        inv = np.linalg.inv(np.where(ok[:, None, None], M, np.eye(4)))[of]
        show = ok[of]
        for n, p in faces.items():
            q = (M[rig.index['body']] @ np.r_[p, 1])[:3]
            w = E @ q + at - eye
            d = float(w @ aim)
            # the black bars leave 0.78 of the height (client/CineBars); a 16:9 picture
            if abs(w @ r) > d * th * 16 / 9 or abs(w @ u) > d * th * .79:
                runs.setdefault((f['take'], n + ' out of the picture'), []).append(f['time'])
                continue
            # the line, in every box's own place
            A = np.einsum('bij,j->bi', inv[:, :3, :3], lens) + inv[:, :3, 3]
            B = np.einsum('bij,j->bi', inv[:, :3, :3], q) + inv[:, :3, 3]
            A, B = np.einsum('bji,bj->bi', Rc, A - Pc) + Pc, np.einsum('bji,bj->bi', Rc, B - Pc) + Pc
            D = B - A
            D = np.where(np.abs(D) < 1e-9, 1e-9, D)
            t0, t1 = (lo - A) / D, (hi - A) / D
            near, far = np.minimum(t0, t1).max(1), np.maximum(t0, t1).min(1)
            hit = show & (near < far) & (far > 0) & (near < .995)
            for i in np.flatnonzero(hit):
                what = boxes[i][1]
                what = 'the rose' if what == 'rose' else 'an arm' if what.startswith(('arm', 'hand', 'fore')) else 'his crown' if what in ('fry_crown', 'butter') else 'his fries' if what.startswith(('wing', 'fry')) else what
                key = (f['take'], n + ' behind ' + what)
                if key not in runs or runs[key][-1] != f['time']:
                    runs.setdefault(key, []).append(f['time'])
    start = {}
    for f in j['frames']:
        start.setdefault(f['take'], (f['key'], f['tick']))
        start[f['take'], f['time']] = f['tick']
    bad = 0
    for (take, what), ts in runs.items():
        i = 0
        while i < len(ts):
            z = i
            while z + 1 < len(ts) and ts[z + 1] - ts[z] <= 2:
                z += 1
            n = ts[z] - ts[i] + 1
            both = 'eye' in what and any(k[0] == take and 'eye' in k[1] and k[1][:4] != what[:4] and sum(t in range(ts[i], ts[z] + 1) for t in v) >= 3 for k, v in runs.items())
            if n >= (3 if both else 12 if 'back' in what else 8):
                bad += 1
                print('  ! %-7s %s %d-%d: %s' % (take, start[take][0], start[take, ts[i]], start[take, ts[z]], what))
            i = z + 1
    print('his face (%s): %d ticks looked at, %s' % (which, seen, 'clear' if not bad else '%d places it is not' % bad))
    return bad


if __name__ == '__main__':
    sys.exit(1 if main(*sys.argv[1:]) else 0)
