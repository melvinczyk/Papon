"""What he holds, pointed where it should point, and what goes through what (2026-12-24; the user on scene 3: "clipping body parts, blocked views").

  holds(clip, prop, turns(clip, side, length), keys, length)   what is in the fist points where the keys say (a direction on his body)
  python3.11 tools/fight_body.py p2_apology [chug ...]   every place in a clip where an arm, or the rose, is inside him (px, ticks)

Arms are 4x8x6 boxes hung on his sides and his body is a 16x20x16 one: a short arm turned in across his chest has to come round the corner of it. Up to
{@link DEEP} px is what the approved scenes do."""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/papon')
REACH, DEEP = 6.5, 1.6
PIVOT = {'r': np.array([-8.0, 11, 0]), 'l': np.array([8.0, 11, 0])}
FIST = {'r': np.array([-2.0, -6.5, 0]), 'l': np.array([2.0, -6.5, 0])}
BODY = np.array([[-8.0, 4, -8], [8.0, 24, 8]])


def turn(r):
    """A keyed rotation as the game turns a bone (finale_raster.hierarchy): Rz Ry Rx, x and z the other way about."""
    a, b, c = math.radians(-r[0]), math.radians(r[1]), math.radians(-r[2])
    ca, sa, cb, sb, cc, sc = math.cos(a), math.sin(a), math.cos(b), math.sin(b), math.cos(c), math.sin(c)
    return np.array([[cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa], [sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa], [-sb, cb * sa, cb * ca]])


def keys(M):
    """The rotation to key for a turn: the other way round."""
    b = math.asin(max(-1, min(1, -M[2, 0])))
    a, c = (math.atan2(M[2, 1], M[2, 2]), math.atan2(M[1, 0], M[0, 0])) if abs(M[2, 0]) < .9999 else (0.0, math.atan2(-M[0, 1], M[1, 1]))
    return [round(-math.degrees(a), 1), round(math.degrees(b), 1), round(-math.degrees(c), 1)]


def _grid(lo, hi, step=1.0):
    ax = [np.linspace(lo[i], hi[i], int(round((hi[i] - lo[i]) / step)) + 1) for i in range(3)]
    return np.stack(np.meshgrid(*ax, indexing='ij'), -1).reshape(-1, 3)


def inside(p, box=BODY):
    """How deep each point is in the box (px; 0 outside)."""
    return np.clip(np.minimum(p - box[0], box[1] - p).min(-1), 0, None)


def swing(u):
    """The least turn that points an arm (at rest: down) along {@code u}: no twist in it, so a path of them has none either."""
    d = np.array([0, -1.0, 0])
    c, v = float(d @ u), np.cross(d, u)
    if c < -.9999:
        return np.diag([1.0, -1, -1])
    K = np.array([[0, -v[2], v[1]], [v[2], 0, -v[0]], [-v[1], v[0], 0]])
    return np.eye(3) + K + K @ K / (1 + c)


def near(e, last):
    """The same turn, keyed as near the last as can be: nothing spins between two samples."""
    out = None
    for q in (e, [e[0] + 180, 180 - e[1], e[2] + 180]):
        q = [v + 360 * round((w - v) / 360) for v, w in zip(q, last)]
        if out is None or sum(abs(v - w) for v, w in zip(q, last)) < sum(abs(v - w) for v, w in zip(out, last)):
            out = q
    return out


STEP = .05


def path(keys_, length, lively=1.0):
    """[(t, (x, y, z), ease)] sampled every {@link STEP}, with some give in it: a hand arrives, goes a little past and settles (a spring that leads by its own lag)."""
    import anim_preview as AP
    T = np.arange(int(round(length / STEP)) + 1) * STEP
    ks = sorted(keys_, key=lambda k: k[0])

    def at(t):
        if t <= ks[0][0]:
            return np.array(ks[0][1], float)
        for p, q in zip(ks, ks[1:]):
            if t <= q[0]:
                u = (t - p[0]) / max(1e-6, q[0] - p[0])
                return np.array(p[1], float) + (np.array(q[1], float) - np.array(p[1], float)) * AP.ease(q[2] if len(q) > 2 else 'easeInOutSine', u, None)
        return np.array(ks[-1][1], float)
    if not lively:
        return T, np.array([at(t) for t in T])
    w, z, dt, sub = 26.0, .62, STEP / 5, 5
    x, v, out = at(0), np.zeros(3), []
    for t in T:
        out.append(x.copy())
        for i in range(sub):
            v = v + dt * (w * w * (at(t + i * dt + 2 * z / w) - x) - 2 * z * w * v)
            x = x + dt * v
    return T, np.array(out)


def thin(T, V, tol):
    keep = [0, len(T) - 1]

    def split(a, b):
        if b - a < 2:
            return
        line = V[a] + (V[b] - V[a]) * ((T[a + 1:b] - T[a]) / (T[b] - T[a]))[:, None]
        err = np.abs(V[a + 1:b] - line).max(1)
        m = int(err.argmax())
        if err[m] > tol:
            keep.append(a + 1 + m)
            split(a, a + 1 + m)
            split(a + 1 + m, b)
    split(0, len(T) - 1)
    return sorted(set(keep))


def _keyed(add, bone, T, V, tol, digits=2):
    add(bone, [(round(float(T[i]), 2), [round(float(v), digits) for v in V[i]]) for i in thin(T, V, tol)], 'lin')


def turns(a, side, length):
    """The arm's turn at every {@link STEP} of a clip that has keyed it, for {@link #holds}."""
    from acting import Channel
    ch = Channel(a.compile()['bones']['arm_' + side]['rotation'])
    return [turn(ch.at(t)) for t in np.arange(int(round(length / STEP)) + 1) * STEP]


def holds(a, prop, turns, keys_, length, roll=0):
    """What is in that fist (at rest it runs on past the end of the arm) points where the keys say, on his body, whatever the arm does."""
    T, W = path(keys_, length, 1)
    out, last = [], [0.0, 0.0, 0.0]
    for M, w in zip(turns, W):
        last = near(keys(M.T @ swing(w / np.linalg.norm(w)) @ turn([0, roll, 0])), last)
        out.append(last)
    _keyed(a.rot, prop, T, np.array(out), .6, 1)


# ---------------------------------------------------------------- an arm kept out of him

_RIG = None


def clear(a, name, length, ahead=(), deep=1.3, under=1.0, most=75, sides='rl'):
    """The arms of a finished clip, moved as little as it takes: an arm that would be in his side, his head or the floor is turned away from him, toward straight out from
    its shoulder, eased in and out. {@code ahead}: ((side, from, till, px), ...), a hand that is meant to be at his face: its shoulder comes forward instead."""
    global _RIG
    from acting import Channel
    _RIG = _RIG or Rig()
    rig, R = _RIG, _RIG.rig
    clip = a.compile()
    R.anims[R.prefix + name] = clip
    T = np.round(np.arange(int(round(length / STEP)) + 1) * STEP, 3)
    body = R.index['body']
    for side, g in (('r', -1.0), ('l', 1.0)):
        if side not in sides:
            continue
        arm, mesh = 'arm_' + side, 'arm_%s_mesh' % side
        keyed = clip['bones'].get(arm, {})
        if 'rotation' not in keyed:
            continue
        turn_, at = Channel(keyed['rotation']), Channel(keyed['position']) if 'position' in keyed else None
        P = rig.points(mesh)
        low = P[:, 1] < 8.5
        front = np.zeros(len(T))
        for s_, t0, t1, px in ahead:
            if s_ == side:
                front = np.maximum(front, px * np.clip(np.minimum(T - t0 + .2, t1 + .2 - T) / .2, 0, 1))
        front = front * front * (3 - 2 * front / max(1e-6, front.max())) / max(1e-6, front.max()) if front.any() else front
        need, turned = np.zeros(len(T)), []
        for i, t in enumerate(T):
            M, _ = R.pose(name, min(float(t), length))
            up = M[R.parent[R.index[arm]]]
            back = np.linalg.inv(M[body])
            r = turn(turn_.at(float(t)))
            pv = PIVOT[side] + (np.array(at.at(float(t)), float) * [-1, 1, 1] if at else 0)
            q = P @ M[R.index[mesh]][:3, :3].T + M[R.index[mesh]][:3, 3]
            q = (q - up[:3, 3]) @ np.linalg.inv(up[:3, :3]).T                                    # (on his chest, the shoulder where it is)
            u, out = r @ np.array([0, -1.0, 0]), np.array([g, 0, 0])
            ax = np.cross(u, out)
            ax = ax / np.linalg.norm(ax) if np.linalg.norm(ax) > 1e-3 else np.array([0, 0, 1.0])
            turned.append((r, ax))
            for d in range(0, most + 1, 3):
                w = (q - pv) @ _about(ax, math.radians(d)).T + pv + [0, 0, -front[i]]
                w = w @ up[:3, :3].T + up[:3, 3]
                if float((inside(w @ back[:3, :3].T + back[:3, 3]) * low).max()) <= deep and -w[:, 1].min() <= under:
                    break
            need[i] = d
        if not need.any() and not front.any():
            continue
        # what it takes, and a little time to get there: never less than what is needed at any moment
        wide = np.array([need[max(0, i - 2):i + 3].max() for i in range(len(T))])
        soft = np.array([np.average(wide[max(0, i - 2):i + 3], weights=[1, 2, 3, 2, 1][max(0, 2 - i):5 - max(0, i + 3 - len(T))]) for i in range(len(T))])
        soft = np.maximum(soft, need)
        keysout, last = [], [0.0, 0.0, 0.0]
        for (r, ax), d in zip(turned, soft):
            last = near(keys(_about(ax, math.radians(d)) @ r), last)
            keysout.append(last)
        a.bones[arm].pop('rotation')                                # (all of its keys, or the old ones between the samples stay)
        _keyed(a.rot, arm, T, np.array(keysout), .7, 1)
        if front.any():
            a.bones[arm].pop('position', None)
            _keyed(a.pos, arm, T, np.array([(np.array(at.at(float(t)), float) if at else np.zeros(3)) + [0, 0, -f] for t, f in zip(T, front)]), .08)
    return a


def _about(ax, w):
    K = np.array([[0, -ax[2], ax[1]], [ax[2], 0, -ax[0]], [-ax[1], ax[0], 0]])
    return np.eye(3) + math.sin(w) * K + (1 - math.cos(w)) * K @ K


# ---------------------------------------------------------------- the check

class Rig:
    def __init__(self, geo='papon_boss'):
        import finale_animatic as FA
        import finale_raster as R
        stub = type('Atlas', (), {'add': lambda self, n, t: 0})()
        self.rig, self.R = FA.Rig(geo, 'papon_boss', 'papon_boss', stub), R
        g = json.load(open(os.path.join(ASSETS, 'geo/entity/%s.geo.json' % geo)))['minecraft:geometry'][0]
        self.bones = {b['name']: b for b in g['bones']}

    def points(self, bone, step=1.0):
        out = []
        for c in self.bones[bone].get('cubes', []):
            o, s = np.array(c['origin'], float), np.array(c['size'], float)
            p = _grid(o, o + s, step)
            if 'rotation' in c:
                import pose_solver as PS
                p = (PS.rot(*c['rotation']) @ (p - np.array(c['pivot'], float)).T).T + np.array(c['pivot'], float)
            out.append(p)
        return np.concatenate(out) if out else np.zeros((0, 3))


def through(rig, M, arm, p):
    """How deep these points (the world's) are inside an arm's boxes."""
    back, deep = np.linalg.inv(M[rig.rig.index[arm]]), 0.0
    q = p @ back[:3, :3].T + back[:3, 3]
    for c in rig.bones[arm].get('cubes', []):
        o, s = np.array(c['origin'], float), np.array(c['size'], float)
        deep = max(deep, float(np.minimum(q - o, o + s - q).min(1).max()))
    return deep


def check(clip, rig, every=.05):
    n = rig.rig.anims[rig.rig.prefix + clip]['animation_length']
    body, found = rig.rig.index['body'], []
    pts = {b: rig.points(b) for b in ('arm_r_mesh', 'arm_l_mesh')}
    pts.update({b: rig.points(b, 2.0) for b in ('rose', 'rose_bite') if b in rig.bones})
    for i in range(int(n / every) + 1):
        t = i * every
        M, vis = rig.rig.pose(clip, t)
        back = np.linalg.inv(M[body])
        for b, p in pts.items():
            j = rig.rig.index[b]
            if not vis[j]:
                continue
            keep = p[:, 1] < 8.5 if b.startswith('arm') else np.ones(len(p), bool)
            w = p @ M[j][:3, :3].T + M[j][:3, 3]
            q = w @ back[:3, :3].T + back[:3, 3]
            found.append((round(t, 2), b, float((inside(q) * keep).max()), float(-min(0, w[:, 1].min()))))
            if b in ('rose', 'rose_bite'):                            # his arms through it: the fist that holds it may, the other never
                for arm in ('arm_r_mesh', 'arm_l_mesh'):
                    held = b == 'rose' and arm == 'arm_r_mesh' or b == 'rose_bite' and any(vis[rig.rig.index['rose']] != rig.rig.pose(clip, max(0, t + k))[1][rig.rig.index['rose']] for k in (-.15, .15))
                    if not held:
                        found.append((round(t, 2), arm[:5] + ' in ' + b, through(rig, M, arm, w), 0.0))
    return found


def main():
    rig = Rig()
    bad = 0
    for clip in sys.argv[1:] or ['p2_apology']:
        f = check(clip, rig)
        for b in ('arm_r_mesh', 'arm_l_mesh', 'rose', 'rose_bite', 'arm_l in rose', 'arm_r in rose_bite', 'arm_l in rose_bite'):
            d = [(t, x) for t, n, x, _ in f if n == b]
            if not d:
                continue
            runs, lim = [], 1.2 if ' in ' in b or b == 'rose' else DEEP                     # (px: a petal may touch his shoulder, a stem is between his teeth)
            for t, x in d:
                if x > lim:
                    if runs and t - runs[-1][1] < .16:
                        runs[-1][1:] = [t, max(runs[-1][2], x)]
                    else:
                        runs.append([t, t, x])
            low = max((y, t) for t, n, _, y in f if n == b)
            runs = [r for r in runs if r[1] - r[0] >= .1 or r[2] > lim + 2]
            bad += len(runs)
            print('%-12s %-18s deepest %.1f px%s%s' % (clip, b, max(x for _, x in d), '; under the floor %.1f px at %.2f' % low if low[0] > .6 else '', ''.join('\n      %.2f-%.2f s: %.1f px' % tuple(r) for r in runs)))
    print('clipping: %s' % ('none' if not bad else '%d places' % bad))
    return bad


if __name__ == '__main__':
    sys.exit(1 if main() else 0)
