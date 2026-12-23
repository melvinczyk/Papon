#!/usr/bin/env python3.11
"""The harsh half of the fight's critic: the bodies. The engine's critic (tools/fight_sim.sh) sees a camera and one box a person; this looks at
everybody in shot as posed by GeckoLib and the game's own code, every tick, and fails what an animation supervisor would send back:
  limb     an arm (or a forearm) through its owner's own body
  touch    two people inside one another, or an arm through somebody else
  floor    standing over the ground or in it
  pop      a body, a hand or the head jumping: one tick's move out of line with those beside it (a clip that does not join the last)
  slide    walking without his feet: the body carried along while the planted foot slides
  dead     nobody home: him or whoever speaks not moving a hair for over a second
  twin     both arms doing the same thing at the same time, mirrored
  snap     turning on the spot faster than a body turns (over 25 degrees a tick)
Only what the camera shows counts, and a jump exactly on a cut is hidden by it.
  tools/fight_bodies.py [scene ...] [--all]      build/fight/<scene>_bodies.txt, and the worst of each on the screen (--all: every one)"""
import json, math, multiprocessing as mp, os, subprocess, sys, time
os.environ['NUMBA_NUM_THREADS'] = os.environ['VECLIB_MAXIMUM_THREADS'] = '1'
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import finale_animatic as F
import finale_raster as R

ROOT, DRAW = F.ROOT, os.path.join(F.ROOT, 'build/fight/draw')
SCENES = 'unmasking salt coliseum siempre guardian last_song storm end_of_the_world farewell'.split()
HIM = {'taco_vendor': 1.5, 'papon_boss': 1.5, 'papon_ascended': 2.0, 'papon_muertos': 2.25}
WIDE = [(1.12, 1.22), (1.0, 1.02), (1.28, 0.92), (0.9, 1.16), (1.04, 1.06), (0.9, 1.22), (1.3, 0.96), (1.1, 1.0), (0.94, 0.94), (1.46, 1.1), (1.06, 1.08), (0.92, 1.2), (1.22, 0.98)]
ARMS = {'r': ('arm_r_mesh', 'arm_r', 'fore_r'), 'l': ('arm_l_mesh', 'arm_l', 'fore_l')}
LIMB, TOUCH, FLOOR, SHOULDER = 1.5, 0.06, 0.08, 7.0      # px of the rig; blocks; blocks; px round the shoulder joint not counted
FLY = {'P2_ARRIVE', 'P2_SCREAM', 'P4_SOULS', 'P4_HALFBAKED', 'P3_KNOCKBACK', 'P4_FALL', 'P3_ASCEND', 'P3_TO_CAR', 'LEAP_OUT'}
_GEO = {}


def geo(name):
    """The rig, and its body, arms and legs as boxes (first cube of each: the flesh, not what is worn)."""
    if name not in _GEO:
        g = json.load(open(os.path.join(F.ASSETS, 'geo/entity/%s.geo.json' % name)))['minecraft:geometry'][0]
        r = F.Rig(name, name, {'taco_vendor': 'papon_npc', 'mariachi': 'mariachi', 'salsa_dancer': 'salsa_dancer', 'wandering_papon': 'wandering_papon'}.get(name, 'papon_boss'), R.Atlas())
        box = {}
        for b in g['bones']:
            if b['name'] in ('body', 'leg_r', 'leg_l') + ARMS['r'] + ARMS['l'] and b.get('cubes'):
                c = b['cubes'][0]
                lo = np.array(c['origin'], float)
                box[b['name']] = lo, lo + np.array(c['size'], float)
        _GEO[name] = r, box
    return _GEO[name]


_GRID = {}


def grid(lo, hi, n):
    """Points through a box: its faces only (what is in deepest shows there too)."""
    k = lo.tobytes(), hi.tobytes(), n
    if k not in _GRID:
        p = _grid(lo, hi, n)
        _GRID[k] = p[((p == lo) | (p == hi)).any(1)]
    return _GRID[k]


def _grid(lo, hi, n):
    ax = [np.linspace(lo[k], hi[k], n) for k in range(3)]
    return np.array(np.meshgrid(*ax, indexing='ij')).reshape(3, -1).T


def into(p, M, lo, hi):
    """How deep the deepest of world points p is in a box posed by M (box units; <= 0 outside)."""
    q = (np.linalg.inv(M) @ np.c_[p, np.ones(len(p))].T).T[:, :3]
    return float(np.minimum(q - lo, hi - q).min(1).max())


class One:
    """Somebody at a tick: every flesh box's world matrix."""

    def __init__(self, who, rig, at, yaw, scale, pose):
        self.who, self.at, self.yaw, self.rig = who, np.array(at, float), yaw, rig
        r, self.box = geo(rig)
        M, vis = r.pose_game(*pose)
        s = np.diag([scale[0], scale[1], scale[0], 1.0]) if np.ndim(scale) else F.S(scale)
        self.unit = (scale[0] if np.ndim(scale) else scale) / 16
        self.E = F.T(*at) @ F.Ry(180 - yaw) @ s @ F.S(1 / 16) @ F.MIR
        self.M = {n: self.E @ M[r.index[n]] for n in self.box if vis[r.index[n]]}
        self.local = {n: M[r.index[n]] for n in list(self.box) + ['arm_r', 'arm_l']}
        self.pivot = {s: r.pivot[r.index['arm_' + s]] for s in 'rl'}
        self.mesh = {n: M[r.index['arm_%s' % n[4]]] if n.startswith('arm') else M[r.index[n]] for n in self.box}

    def pts(self, bone, n=4):
        lo, hi = self.box[bone]
        return grid(lo, hi, n)

    def world(self, bone, p): return (self.M[bone] @ np.c_[p, np.ones(len(p))].T).T[:, :3]

    def centre(self, bone):
        lo, hi = self.box[bone]
        return self.world(bone, np.array([(lo + hi) / 2]))[0]

    def hand(self, s):
        b = 'fore_' + s if 'fore_' + s in self.M else 'arm_%s_mesh' % s if 'arm_%s_mesh' % s in self.M else 'arm_' + s
        if b not in self.M: return self.centre('body')
        lo, hi = self.box[b]
        return self.world(b, np.array([[(lo[0] + hi[0]) / 2, lo[1], (lo[2] + hi[2]) / 2]]))[0]

    def head(self):
        lo, hi = self.box['body']
        return self.world('body', np.array([[0, hi[1], 0]]))[0]

    def foot(self, s):
        lo, hi = self.box['leg_' + s]
        return self.world('leg_' + s, np.array([[(lo[0] + hi[0]) / 2, lo[1], 0]]))[0]

    def limbs(self):
        lo, hi = self.box['body']
        inv = np.linalg.inv(self.local['body'])
        for s in 'rl':
            deep, at = 0, (self.local['arm_' + s] @ np.r_[self.pivot[s], 1])[:3]
            for b in ARMS[s]:
                if b not in self.M: continue
                p = self.pts(b, 5)
                w = (self.local[b] @ np.c_[p, np.ones(len(p))].T).T
                w = w[np.linalg.norm(w[:, :3] - at, axis=1) > SHOULDER]       # the armpit
                if len(w):
                    q = (inv @ w.T).T[:, :3]
                    deep = max(deep, float(np.minimum(q - lo, hi - q).min(1).max()))
            yield s, deep


class Lens:
    def __init__(self, fr):
        self.eye = np.array(fr['eye'], float)
        f = np.array(fr['aim'], float) - self.eye
        f /= np.linalg.norm(f)
        r = np.cross(f, [0, 1, 0]); r /= np.linalg.norm(r)
        self.f, self.r, self.u, self.t = f, r, np.cross(r, f), math.tan(math.radians(fr['fov']) / 2)

    def sees(self, p, m=1.0):
        d = p - self.eye
        z = d @ self.f
        return z > 0.1 and abs(d @ self.r) < m * z * self.t * 16 / 9 and abs(d @ self.u) < m * 0.8 * z * self.t

    def big(self, p, h): return h / max(0.1, (p - self.eye) @ self.f) / 2 / self.t       # share of the picture's height


def angle(a, b): return (a - b + 180) % 360 - 180


def cast(fr, poses):
    """Everybody the camera sees at this tick."""
    lens, out, t = Lens(fr), {}, fr['time']
    def put(who, rig, b, scale, pose):
        if pose is None: return
        mid = np.array(b[:3], float) + [0, b[4] * 0.5, 0]
        if not lens.sees(mid, 1.15) and not lens.sees(mid + [0, b[4] * 0.35, 0], 1.05): return
        out[who] = One(who, rig, b[:3], b[3], scale, pose)
        out[who].big = lens.big(mid, b[4])
    if not fr['pov']: put('him', fr['rig'], fr['him'], {1: 1.5, 2: 1.75}.get(fr['form'], HIM[fr['rig']]), poses.get(t, 'him ' + fr['rig']))
    for i, b in enumerate(fr['band']):
        put('band %d' % i, 'mariachi', b, (1.12 * WIDE[i][0], 1.12 * WIDE[i][1]), poses.get(t, 'band %d' % i))
    for i, b in enumerate(fr['dancers']):
        small = fr['key'].startswith('V_') or fr['key'] in ('LEAP_OUT', 'CHUG', 'ROAR')
        put('small' if small else 'girl %d' % i, 'wandering_papon' if small else 'salsa_dancer', b, 1.0 if small else 1.6, poses.get(t, 'small' if small else 'girl %d' % i))
    return out


def look(scene):
    j = json.load(open(os.path.join(DRAW, scene + '_bodies.json')))
    poses, faults, hist, hang = F.Poses(DRAW, scene + '_bodies'), {}, {}, {}
    frames = j['frames']
    cuts = {b['time'] for a, b in zip(frames, frames[1:]) if (a['key'], a['take']) != (b['key'], b['take'])}
    def fault(kind, who, fr, v, unit, say):
        k = kind, who, fr['key'], fr['take']
        f = faults.setdefault(k, [fr['tick'], fr['tick'], 0, 0, unit, say])
        f[1], f[2] = fr['tick'], f[2] + (2 if kind in ('limb', 'touch') else 1)
        if abs(v) > abs(f[3]): f[3], f[5] = v, say
    for n, fr in enumerate(frames):
        t, now = fr['time'], cast(fr, poses)
        fl = fr['floors']
        for who, o in now.items():
            if o.big < 0.08: continue
            for s, d in o.limbs() if n % 2 == 0 else ():
                if d > LIMB: fault('limb', who, fr, d, 'px', '%s arm in the body' % ('right' if s == 'r' else 'left'))
            i = 0 if who == 'him' else 2 + int(who[5:]) if who.startswith('band') else 2 + len(fr['band']) + int(who[5:] or 0)
            low = min(o.world(b, o.pts(b, 2))[:, 1].min() for b in ('leg_r', 'leg_l', 'body') if b in o.M) if 'leg_r' in o.M else o.at[1]
            gap = low - fl[min(i, len(fl) - 1)]
            if who.startswith('band') and fl[i] > -50 and fr['key'] != 'P4_HALFBAKED' and (gap > 0.45 or gap < -FLOOR) or who == 'him' and fr['rig'] != 'taco_vendor' and fr['key'] not in FLY and (gap > FLOOR or gap < -FLOOR) and fl[0] > -50:
                # a leap goes up and comes down again: only hanging there is a fault
                up = hang.get(who, (0, -9))
                hang[who] = up = (up[0] + 1 if up[1] == t - 1 else 1, t)
                if gap < 0 or up[0] > 14: fault('floor', who, fr, gap, 'blocks', 'over the floor' if gap > 0 else 'in the floor')
        if 'him' in now and fr['rig'] != 'taco_vendor' and 'step' in fr and now['him'].big >= 0.08 and now['him'].at[1] < fr['step'] - 0.25: fault('set', 'him', fr, fr['step'] - now['him'].at[1], 'blocks', 'stands in the set')
        # each other: arms and bodies against bodies
        l = [o for o in now.values() if o.big >= 0.08] if n % 2 == 0 else []
        for a in l:
            for b in l:
                if a is b or np.hypot(*(a.at - b.at)[[0, 2]]) > 4.5: continue
                lo, hi = b.box['body']
                for part in ('body',) + ARMS['r'] + ARMS['l']:
                    if part not in a.M or part == 'body' and a.who > b.who: continue
                    d = into(a.world(part, a.pts(part, 6)), b.M['body'], lo, hi) * b.unit
                    if d > TOUCH: fault('touch', '%s / %s' % (a.who, b.who), fr, d, 'blocks', '%s in the other' % ('body' if part == 'body' else 'arm'))
        # motion: him against his own last ticks
        for who, o in now.items():
            key = dict(head=o.head(), hand_r=o.hand('r'), hand_l=o.hand('l'), at=o.at.copy(), yaw=o.yaw, t=t, fr=fr, rig=o.rig, big=o.big,
                       feet=[o.foot(s) for s in 'rl'] if 'leg_r' in o.M and 'leg_l' in o.M else None, floor=fl[0])
            h = hist.setdefault(who, [])
            if h and (h[-1]['t'] != t - 1 or t in cuts or h[-1]['rig'] != o.rig): h.clear()
            h.append(key)
            if len(h) > 45: h.pop(0)
            if o.big < 0.12: continue
            if len(h) >= 2 and abs(angle(h[-1]['yaw'], h[-2]['yaw'])) > 25: fault('snap', who, fr, abs(angle(h[-1]['yaw'], h[-2]['yaw'])), 'deg/tick', 'turned in one tick')
            if len(h) >= 4:
                a, b, c, d = h[-4:]
                for p in ('head', 'hand_r', 'hand_l'):
                    s0, s1, s2 = (np.linalg.norm(y[p] - x[p]) / (o.unit * 24) for x, y in ((a, b), (b, c), (c, d)))    # in heights of him
                    if s1 > (0.16 if p == 'head' else 0.32) and s1 > 3.2 * max(s0, s2, 0.004): fault('pop', who, c['fr'], s1, 'heights in a tick', p.replace('_', ' ') + ' jumps')
            if who == 'him' and len(h) >= 5 and key['feet'] and fr['key'] not in FLY and all(abs(x['at'][1] - x['floor']) < 0.06 for x in h[-5:]):
                go = np.hypot(*(h[-1]['at'] - h[-5]['at'])[[0, 2]]) / 4
                if go > 0.03 and all(x['feet'] for x in h[-5:]):
                    # (over two ticks and the two before: between them he may change feet)
                    slip = min(min(np.hypot(*(h[j]['feet'][k] - h[j - 2]['feet'][k])[[0, 2]]) / 2 for k in (0, 1)) for j in (-1, -3))
                    if slip > 0.65 * go: fault('slide', who, fr, slip / go, 'of the walk', 'the planted foot goes along')
            says = {'him': 'him', 'singer': 'band 0'}.get(fr.get('who', ''), '')
            if (who == 'him' or who == says) and len(h) >= 22 and o.big > 0.3:
                w = h[-22:]
                m = max(np.ptp([x[p] for x in w], 0).max() for p in ('head', 'hand_r', 'hand_l'))
                if m < 0.012 * o.unit * 16: fault('dead', who, fr, 1, '', 'does not move at all')
            if who == 'him' and len(h) >= 24:
                w = h[-24:]
                lr = np.array([[(x['hand_%s' % s] - x['at']) for s in 'rl'] for x in w])
                a = math.radians(o.yaw)
                side = np.array([-math.cos(a), 0, -math.sin(a)])
                mir = lr[:, 1] - 2 * (lr[:, 1] @ side)[:, None] * side
                go = np.linalg.norm(np.diff(lr[:, 0], axis=0), axis=1).sum()
                if go > 0.5 and np.abs(np.diff(lr[:, 0], axis=0) - np.diff(mir, axis=0)).sum() < 0.12 * go: fault('twin', who, fr, 1, '', 'both arms move as one')
    return scene, faults, len(frames)


SPAN = {'set': 3, 'limb': 3, 'touch': 3, 'floor': 4, 'slide': 6, 'dead': 1, 'twin': 10, 'pop': 1, 'snap': 1}


def main():
    names = [a for a in sys.argv[1:] if a[0] != '-'] or SCENES
    t0 = time.time()
    # the scenes in three lots, each posed by a run of its own, the longest first
    size = {'guardian': 32, 'siempre': 27, 'last_song': 19, 'coliseum': 19, 'unmasking': 11}
    lots = [[], [], []]
    for n in sorted(names, key=lambda n: -size.get(n, 5)): min(lots, key=lambda l: sum(size.get(m, 5) for m in l)).append(n)
    if '--again' not in sys.argv:
        env = dict(os.environ, SIM_NONE='1', SIM_BODIES='1')
        subprocess.run(['tools/fight_sim.sh', '--compile'], cwd=ROOT, env=env, check=True)
        env['SIM_BUILT'] = '1'
        if any([r.wait() for r in [subprocess.Popen(['tools/fight_sim.sh', '--draw'] + l, cwd=ROOT, env=env, stdout=subprocess.DEVNULL) for l in lots if l]]): sys.exit('the simulator failed')
        print('posed, %.0f s' % (time.time() - t0))
    total = 0
    with mp.get_context('spawn').Pool(min(4, len(names))) as pool:
        for scene, faults, n in pool.imap(look, names):
            l = sorted(((k, f) for k, f in faults.items() if f[2] >= SPAN[k[0]]), key=lambda x: (names.index(scene), list(SPAN).index(x[0][0]), -abs(x[1][3])))
            lines = ['[%s] %s.%s  %s: %s, %.2f %s (tick %d-%d, %d ticks)' % (k[0], k[2], k[3], k[1], f[5], f[3], f[4], f[0], f[1], f[2]) for k, f in l]
            open(os.path.join(ROOT, 'build/fight/%s_bodies.txt' % scene), 'w').write('\n'.join(lines) + '\n')
            kinds = {}
            for k, _ in l: kinds[k[0]] = kinds.get(k[0], 0) + 1
            total += len(l)
            print('%-17s %4d faults in %d ticks  %s' % (scene, len(l), n, '  '.join('%s %d' % x for x in kinds.items())))
            if '--all' in sys.argv: print('   ' + '\n   '.join(lines))
    print('%d faults, %.0f s' % (total, time.time() - t0))
    return total


if __name__ == '__main__': sys.exit(1 if main() else 0)
