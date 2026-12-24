"""His arms, placed by where the hand has to be, and what goes through what (2026-12-24; the user on scene 3: "clipping body parts, blocked views").

  hands(clip, side, keys, length)   keys an arm by the places its fist goes through, [(t, (x, y, z), ease)] (px on his body: x to his left, y up from his feet,
                               -z out of his face): solved every frame, with follow-through, the shoulder sliding forward only as far as keeps the arm out of him
  holds(clip, prop, turns, keys, length)   what is in the fist points where the keys say (a direction on his body)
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


ARM = {'r': _grid([-4.0, -7, -3], [0.0, 1, 3]), 'l': _grid([0.0, -7, -3], [4.0, 1, 3])}      # about the shoulder


def inside(p, box=BODY):
    """How deep each point is in the box (px; 0 outside)."""
    return np.clip(np.minimum(p - box[0], box[1] - p).min(-1), 0, None)


def deep(side, rot, pos, k):
    """The deepest an arm goes into him, its shoulder (where it joins him) left out."""
    p = ARM[side] * [1, k, 1]
    q = p @ turn(rot).T + PIVOT[side] + pos
    return float((inside(q) * (p[:, 1] < -2.5)).max())


def swing(u):
    """The least turn that points an arm (at rest: down) along {@code u}: no twist in it, so a path of them has none either."""
    d = np.array([0, -1.0, 0])
    c, v = float(d @ u), np.cross(d, u)
    if c < -.9999:
        return np.diag([1.0, -1, -1])
    K = np.array([[0, -v[2], v[1]], [v[2], 0, -v[0]], [-v[1], v[0], 0]])
    return np.eye(3) + K + K @ K / (1 + c)


def _point(side, hand, pos):
    """(turn, stretch) for a fist at {@code hand} off a shoulder moved by {@code pos}: the fist is 2 px off the arm's own line, so a few rounds of it."""
    d, M, k = hand - PIVOT[side] - pos, np.eye(3), 1.0
    for _ in range(8):
        v = d - M @ np.array([FIST[side][0], 0, 0])
        n = max(1.0, float(np.linalg.norm(v)))
        M, k = swing(v / n), n / REACH
    return M, k


def _deep(side, M, pos, k):
    p = ARM[side] * [1, k, 1]
    return float((inside(p @ M.T + PIVOT[side] + pos) * (p[:, 1] < -2.5)).max())


def _out(hand, by=2.3):
    """A fist is never in him: out to the nearest side of his body."""
    box = BODY + [[-by] * 3, [by] * 3]
    d = np.stack([hand - box[0], box[1] - hand])
    if (d <= 0).any():
        return hand
    d[0, 1], d[1, 2] = 99, d[1, 2] + 3                                       # (not down through his feet; round the front rather than the back)
    i, j = np.unravel_index(int(d.argmin()), d.shape)
    h = hand.copy()
    h[j] = box[i, j]
    return h


def _slide(side, hand):
    """How far forward the shoulder has to come (px) for the arm to miss him: no further."""
    best = None
    for z in np.arange(0, 11.1, .5):
        pos = np.array([0, 0, -z])
        M, k = _point(side, hand, pos)
        d = _deep(side, M, pos, k)
        if d < .7:
            return z
        if best is None or d < best[0] - .2:
            best = (d, z)
    return best[1]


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


def hands(a, side, keys_, length, lively=1.0):
    """Keys an arm of clip {@code a} by where its fist goes. Returns the arm's turn at every {@link STEP}, for {@link #holds}."""
    T, H = path(keys_, length, lively)
    H = np.array([_out(h) for h in H])
    memo = {}
    for h in H:
        q = tuple(np.round(h, 1))
        if q not in memo:
            memo[q] = _slide(side, h)
    z = np.array([memo[tuple(np.round(h, 1))] for h in H])
    # the shoulder is there before the arm needs it to be, and does not hop
    w = 3
    wide = np.array([z[max(0, i - w):i + w + 1].max() for i in range(len(z))])
    g = np.exp(-.5 * (np.arange(-w, w + 1) / 1.6) ** 2)
    z = np.convolve(np.pad(wide, w, mode='edge'), g / g.sum(), 'valid')
    R, P, K, M_, last = [], [], [], [], [0.0, 0.0, 0.0]
    for h, s in zip(H, z):
        pos = np.array([0, 0, -s])
        M, k = _point(side, h, pos)
        last = near(keys(M), last)
        R.append(last)
        P.append(pos)
        K.append(k)
        M_.append(M)
    arm, K = 'arm_' + side, np.array(K)[:, None]
    _keyed(a.rot, arm, T, np.array(R), .5, 1)
    _keyed(a.pos, arm, T, np.array(P), .08)
    _keyed(a.scale, arm + '_mesh', T, np.hstack([K * 0 + 1, K, K * 0 + 1]), .012, 3)
    _keyed(a.pos, 'hand_' + side, T, np.hstack([K * 0, -(K - 1) * REACH, K * 0]), .08)
    return M_


def holds(a, prop, turns, keys_, length, roll=0):
    """What is in that fist (at rest it runs on past the end of the arm) points where the keys say, on his body, whatever the arm does."""
    T, W = path(keys_, length, 1)
    out, last = [], [0.0, 0.0, 0.0]
    for M, w in zip(turns, W):
        last = near(keys(M.T @ swing(w / np.linalg.norm(w)) @ turn([0, roll, 0])), last)
        out.append(last)
    _keyed(a.rot, prop, T, np.array(out), .6, 1)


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
