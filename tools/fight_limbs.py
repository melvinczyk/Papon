#!/usr/bin/env python3.11
"""His arms never through him in the fight's films: what tools/finale_limbs.py is for the ending, on his own rigs (its sums, his forearm slid along the
stretched arm as client/BossModel.forearm does it).
  python3.11 tools/fight_limbs.py [clip ...] [--all]      every cutscene clip, posed every 0.1 s: arms deeper in him than TOL px, and when
unclip(data) (run by tools/gen_boss_anims.py as it writes papon_boss.animation.json): those arms turned out of him, as little as clears them.
KEEP: clips whose hands are set to a prop (his guitar, the bow, the bottle at his mouth): a turned arm would leave it."""
import hashlib, json, os, sys
from concurrent.futures import ProcessPoolExecutor
import numpy as np
import finale_animatic as A
import finale_limbs as L

TOL, UPPER, STEP = 1.5, 4.0, 0.05
P4 = 'p4_bow p4_watch p4_talking p4_walk p4_honor p4_muchachas p4_goodtime d_rage d_rage_end p4_death'.split()
GOLD = 'p3_power p3_verdict p3_toss p3_felt p3_crush p3_showcar p3_go p3_dance p4_fall p4_riseup p4_ignis p4_prophecy p4_throne p4_brethren p4_souls p4_halfbaked'.split()
FIRST = '''p2_kneel p2_talk p2_season p2_scream p2_arrive p2_notice p2_march p2_wake p2_wait p2_kick p2_count p2_apology p2_resume p2_hype
p3_knockback p3_glare p3_glare_hold p3_stalk p3_snatch p3_blackout p3_serenade p3_ascend chug roar leap_out'''.split()
KEEP = set('p3_snatch p3_blackout p3_serenade p3_ascend p3_power p3_verdict p3_toss p4_bow chug'.split())
HERE = os.path.dirname(os.path.abspath(__file__))
PREFIX = 'animation.papon_boss.'
_RIGS = {}


def rig_of(clip):
    geo = 'papon_muertos' if clip in P4 else 'papon_ascended' if clip in GOLD else 'papon_boss'
    if geo not in _RIGS:
        g = json.load(open(os.path.join(A.ASSETS, 'geo/entity/%s.geo.json' % geo)))['minecraft:geometry'][0]
        r = A.Rig(geo, geo, 'papon_boss', A.R.Atlas())
        cb = {k: v[:1] for k, v in L.cubes(r, g).items() if k in ('body',) + L.ARMS}
        _RIGS[geo] = r, cb
    return _RIGS[geo]


def pose(rig, clip, t):
    out = rig.local(clip, float(t))
    for s in 'rl':
        m, f = rig.index['arm_%s_mesh' % s], rig.index['fore_' + s]
        out[0, f], out[2, f], out[1, f] = 0, out[2, m], out[1, m]
        out[1, f, 1] -= (out[2, m, 1] - 1) * UPPER
    return out


def runs(clip, anims=None):
    rig, cb = rig_of(clip)
    if anims: rig.anims, rig.clips = anims, {}
    out = {}
    for t in np.arange(0, (rig.channels(clip)[0] or 0.1) + 1e-6, 0.1):
        M = L._posed(rig, pose(rig, clip, t))
        for s in 'rl':
            d = L._depth(rig, cb, M, s)
            if d > TOL:
                r = out.setdefault(s, [])
                if r and t - r[-1][1] < 0.15: r[-1][1], r[-1][2] = t, max(r[-1][2], d)
                else: r.append([t, t, d])
    return out


def thin(times, vals):
    """The keys a straight line does not already say (0.2 degrees)."""
    keep = [0]
    while keep[-1] < len(times) - 1:
        a = keep[-1]
        b = a + 1
        while b + 1 < len(times):
            c = b + 1
            u = (times[a + 1:c] - times[a])[:, None] / (times[c] - times[a])
            if np.abs(vals[a] + (vals[c] - vals[a]) * u - vals[a + 1:c]).max() > 0.2: break
            b = c
        keep.append(b)
    return keep


def turned(job):
    """The two arms' rotation keys of a clip with nothing in him (only the arms that were)."""
    clip, anim = job
    rig, cb = rig_of(clip)
    rig.anims, rig.clips = {PREFIX + clip: anim}, {}
    length = rig.channels(clip)[0]
    if not length: return clip, {}
    times = np.round(np.arange(0, length + 1e-6, STEP), 3)
    if times[-1] < length - 1e-6: times = np.r_[times, round(length, 3)]
    P, n, out = [pose(rig, clip, t) for t in times], len(times), {}
    for s in 'rl':
        bad = np.array([L._depth(rig, cb, L._posed(rig, p), s) > TOL * 0.5 for p in P])
        if not bad.any(): continue
        arm = rig.index['arm_' + s]
        near = np.array([bad[max(0, k - 4):k + 5].any() for k in range(n)])
        tr, k = np.zeros((n, 3)), 0
        while k < n:
            if not near[k]: k += 1; continue
            e = k
            while e < n and near[e]: e += 1
            moves, need = L._segment(rig, cb, P[k:e:2], s)                # every other pose picks the way; each then eased
            need = np.interp(np.arange(e - k), np.arange(0, e - k, 2), need)
            env = np.array([need[max(0, j - 3):j + 4].max() for j in range(e - k)])
            w = np.array([1, 2, 3, 4, 3, 2, 1]) / 16
            pad = np.pad(env, 3, mode='edge')
            if k > 0: pad[:3] = 0
            if e < n: pad[-3:] = 0
            for i, d in moves: tr[k:e] += np.outer(np.convolve(pad, w, 'valid'), d)
            k = e
        vals = np.array([p[0, arm] for p in P]) + tr
        out['arm_' + s] = {'%g' % times[i]: {'vector': [round(float(x), 2) for x in vals[i]]} for i in thin(times, vals)}
    return clip, out


def unclip(anims):
    """Minutes of work, so only for the clips that changed: the last answers are kept in build/fight/limbs.json by what they were made from."""
    path, code = os.path.join(A.ROOT if hasattr(A, 'ROOT') else os.path.dirname(HERE), 'build', 'fight', 'limbs.json'), open(__file__, 'rb').read()
    try: old = json.load(open(path))
    except (OSError, ValueError): old = {}
    jobs = [(c, anims[PREFIX + c]) for c in FIRST + GOLD + P4 if c not in KEEP and PREFIX + c in anims]
    key = {c: hashlib.sha1(code + json.dumps(a, sort_keys=True).encode()).hexdigest() for c, a in jobs}
    new = {key[c]: old[key[c]] for c, _ in jobs if key[c] in old}
    todo = [j for j in jobs if key[j[0]] not in new]
    if todo:
        with ProcessPoolExecutor(max(2, min(6, (os.cpu_count() or 4) - 2))) as ex:
            for clip, arms in ex.map(turned, todo): new[key[clip]] = arms
    for clip, _ in jobs:
        for bone, keys in new[key[clip]].items(): anims[PREFIX + clip]['bones'][bone]['rotation'] = keys
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(new, open(path, 'w'))


def main():
    want = [a for a in sys.argv[1:] if a[0] != '-']
    have = rig_of('p2_kneel')[0].anims
    n = 0
    for clip in want or [c for c in FIRST + GOLD + P4]:
        if PREFIX + clip not in have: print(clip, 'no such clip'); continue
        r = runs(clip)
        n += bool(r) and clip not in KEEP
        if r or '--all' in sys.argv:
            print('%-14s %s%s' % (clip, '; '.join('%s %s' % ({'r': 'right', 'l': 'left'}[s], ', '.join('%.1f-%.1f s (%.1f px)' % tuple(x) for x in v)) for s, v in r.items()) or 'ok',
                                  '   (kept: hands on a prop)' if r and clip in KEEP else ''))
    print('%d clip(s) with an arm in him' % n)
    return n


if __name__ == '__main__': sys.exit(1 if main() else 0)
