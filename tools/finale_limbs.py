#!/usr/bin/env python3
"""Checks the finale ghost's arms never sink into his body (2026-12-17, the user: "make sure his limbs arent clipping into his
body"). Every clip of papon_finale.animation.json posed as the animatic poses it (tools/finale_animatic.Rig), every 0.05 s: points
through each arm cube (arm_*_mesh, fore_*) taken into the body cube's own frame; one deeper than TOL px inside it is a clip.
  python3.11 tools/finale_limbs.py [clip ...]        exit 1 if any clip goes into him
unclip(path) (run by tools/gen_finale_anims.py after it writes his clips): wherever an arm would go into him, the arm is slid out
of him (its bone turned, every 0.05 s, as little as clears it: out to the side, then less across him), so the gesture reads
the same with the arm on his skin instead of in it.
"""
import os
import sys

os.environ.setdefault('VECLIB_MAXIMUM_THREADS', '1')     # small matrices, a worker a core

import numpy as np

import finale_animatic as A

TOL = 0.75          # px: a sleeve brushing his side is fine, an arm in it is not
SHOULDER = 5.0      # px round the shoulder joint not counted (see _depth): the upper sleeve meets his side there
ARMS = ('arm_r_mesh', 'fore_r', 'arm_l_mesh', 'fore_l')


def cubes(rig, geo):
    out = {}
    for b in geo['bones']:
        for c in b.get('cubes', []):
            lo = np.array(c['origin'], float)
            out.setdefault(b['name'], []).append((lo, lo + np.array(c['size'], float)))
    return out


def grid(lo, hi, n=4):
    ax = [np.linspace(lo[k], hi[k], n) for k in range(3)]
    return np.array(np.meshgrid(*ax, indexing='ij')).reshape(3, -1).T


def check(names=None):
    import json
    import os
    geo = json.load(open(os.path.join(A.ASSETS, 'geo/entity/finale_ghost.geo.json')))['minecraft:geometry'][0]
    atlas = A.R.Atlas()
    rig = A.Rig('finale_ghost', 'finale_ghost', 'papon_finale', atlas)
    cb = cubes(rig, geo)
    blo, bhi = cb['body'][0]
    clips = sorted(k[len(rig.prefix):] for k in rig.anims if k.startswith(rig.prefix))
    bad = []
    for clip in clips:
        if names and clip not in names:
            continue
        length = rig.channels(clip)[0] or 0.05
        worst = (0.0, 0.0, '')
        for t in np.arange(0, length + 1e-6, 0.05):
            M, _ = rig.pose(clip, float(t))
            for side in ('r', 'l'):
                d = _depth(rig, cb, M, side)
                if d > worst[0]:
                    worst = (d, float(t), 'arm_' + side)
        flag = worst[0] > TOL
        print('%-12s %s %5.2f px at %.2f s (%s)' % (clip, 'CLIPS' if flag else 'ok   ', worst[0], worst[1], worst[2]))
        if flag:
            bad.append(clip)
    return bad


STEP = 0.05
MAX_TURN = 54       # degrees: the most a gesture is turned to keep a hand out of him


def _rig():
    import json
    import os
    geo = json.load(open(os.path.join(A.ASSETS, 'geo/entity/finale_ghost.geo.json')))['minecraft:geometry'][0]
    rig = A.Rig('finale_ghost', 'finale_ghost', 'papon_finale', A.R.Atlas())
    return rig, cubes(rig, geo)


def _depth(rig, cb, M, side):
    """How deep this side's arm is in him (px, 0 clear) in a pose. The sleeve's corner round the shoulder joint itself is left
    out: it turns into his side whenever the arm is raised (the joint sits on his skin), unseen, and no turn takes it out."""
    blo, bhi = cb['body'][0]
    inv = np.linalg.inv(M[rig.index['body']])
    deepest = 0.0
    for arm in ('arm_%s_mesh' % side, 'fore_' + side):
        pivot = rig.pivot[rig.index['arm_' + side]]
        for lo, hi in cb.get(arm, []):
            p = grid(lo, hi, 5)
            p = p[np.linalg.norm(p - pivot, axis=1) > SHOULDER]
            q = (inv @ (M[rig.index[arm]] @ np.c_[p, np.ones(len(p))].T)).T[:, :3]
            deepest = max(deepest, float(np.minimum(q - blo, bhi - q).min(axis=1).max()))
    return deepest


def _posed(rig, L):
    hide = np.zeros(len(rig.names), bool)
    return A.R.hierarchy(rig.parent, rig.pivot, L[0] + rig.rest, L[1], L[2], hide)[0]


# the ways an arm can be turned out of him (degrees per step, x y z): about each axis either way, and the two across-and-out
# pairs; the smallest turn that clears it wins (the arm stays on its shoulder: sliding it would leave it floating off him)
TURNS = [np.array(v, float) for v in ((0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1), (1, 0, 0), (-1, 0, 0),
                                      (0, 1, 1), (0, -1, -1), (0, 1, -1), (0, -1, 1))]


def _clears(rig, cb, L, moves, side, amount):
    """How deep the arm is with each (bone, way) of moves turned by amount degrees."""
    L2 = L.copy()
    for i, d in moves:
        L2[0, i] = L[0, i] + d * amount
    return _depth(rig, cb, _posed(rig, L2), side)


def _options(rig, side):
    """The ways out: the shoulder's TURNS alone (2026-12-17, the user: "His arms bend and we dont want that": the elbows stay straight),
    then two of them together."""
    arm = rig.index['arm_' + side]
    one = [((arm, d),) for d in TURNS]
    two = [((arm, (d + e) / np.linalg.norm(d + e)),) for k, d in enumerate(TURNS) for e in TURNS[k + 1:] if np.linalg.norm(d + e) > 0.5]
    return one, two


def _segment(rig, cb, Ls, side):
    """One way out for a run of poses that clip (switching ways between frames would blend into neither): the one that clears
    every pose with the least turn; the moves, and per pose the degrees along them."""
    best = None
    one, two = _options(rig, side)
    for opts in (one, two):
        for moves in opts:
            need, worst = [], 0.0
            for L in Ls:
                if _depth(rig, cb, _posed(rig, L), side) <= TOL * 0.5:
                    need.append(0.0)
                    continue
                least = (_depth(rig, cb, _posed(rig, L), side), 0.0)
                for step in range(1, MAX_TURN // 3 + 1):
                    depth = _clears(rig, cb, L, moves, side, 3.0 * step)
                    if depth <= TOL * 0.5:
                        need.append(3.0 * step)
                        break
                    least = min(least, (depth, 3.0 * step))
                else:
                    # no turn this small clears it: as far as helps most (a gesture turned past recognition is worse than a touch)
                    need.append(least[1])
                    worst = max(worst, least[0])
                if worst > 0 and best is not None and round(worst, 1) > best[0][0]:
                    break
            if len(need) < len(Ls):
                continue
            key = (round(worst, 1), max(need))
            if best is None or key < best[0]:
                best = (key, moves, np.array(need))
        if best[0][0] == 0:
            break
    return best[1], best[2]


_W = {}


def _clear(key):
    """One clip of the file in _W (each worker has its own copy), its arms turned out of him; the clip."""
    rig, cb = _W['rig'], _W['cb']
    anim = rig.anims[key]
    clip = key[len(rig.prefix):]
    length = rig.channels(clip)[0]
    if not length:
        return anim
    times = np.round(np.arange(0, length + 1e-6, STEP), 3)
    if times[-1] < length - 1e-6:
        times = np.r_[times, round(length, 3)]
    Ls = [rig.local(clip, float(t)) for t in times]
    n = len(times)
    for side in ('r', 'l'):
        bad = np.array([_depth(rig, cb, _posed(rig, L), side) > TOL * 0.5 for L in Ls])
        if not bad.any():
            continue
        # runs of clipping poses, two samples either side so the arm turns out before it would touch him and back after
        near = np.array([bad[max(0, k - 2):k + 3].any() for k in range(n)])
        turns = {}
        k = 0
        while k < n:
            if not near[k]:
                k += 1
                continue
            e = k
            while e < n and near[e]:
                e += 1
            moves, need = _segment(rig, cb, Ls[k:e], side)
            m = len(need)
            env = np.array([need[max(0, j - 2):j + 3].max() for j in range(m)])
            sm = np.array([0.25 * env[max(0, j - 1)] + 0.5 * env[j] + 0.25 * env[min(m - 1, j + 1)] for j in range(m)])
            sm = np.minimum(np.maximum(sm, need) * 1.1, MAX_TURN)
            # the eased turn must not itself push an arm into him (at the run's edges it can): there, the nearest amount that
            # is clear, down to what that pose needs, else up
            for j in range(m):
                if _clears(rig, cb, Ls[k + j], moves, side, sm[j]) > TOL * 0.5:
                    tries = list(np.arange(sm[j], need[j] - 1e-6, -1.5)) + list(np.arange(sm[j], MAX_TURN + 1, 1.5))
                    sm[j] = next((a for a in tries if _clears(rig, cb, Ls[k + j], moves, side, a) <= TOL * 0.5), sm[j])
            for i, d in moves:
                turns.setdefault(i, np.zeros((n, 3)))[k:e] += np.outer(sm, d)
            k = e
        for i, tr in turns.items():
            bone = rig.names[i]
            rot = anim['bones'].setdefault(bone, {}).get('rotation')
            ch = A.Channel(rot) if rot else None
            keys = {}
            for t, m in zip(times, tr):
                base = ch.at(float(t)) if ch else np.zeros(3)
                keys['%g' % t] = {'vector': [round(float(base[c] + m[c]), 2) for c in range(3)]}
            anim['bones'][bone]['rotation'] = keys
    return anim


def unclip(path, only=None):
    """{@code only}: these clips (the ones the pass before had to touch); returns the ones this pass touched."""
    import json
    import multiprocessing
    data = json.load(open(path))
    rig, cb = _rig()
    rig.anims, rig.clips = data['animations'], {}
    _W.update(rig=rig, cb=cb)
    # (2026-12-25) a clip to a worker, the longest first: the whole bake went from 15 minutes to about 2
    keys = sorted(data['animations'] if only is None else only, key=lambda k: -float(data['animations'][k].get('animation_length') or 0))
    touched = []
    with multiprocessing.get_context('fork').Pool() as pool:
        for key, anim in zip(keys, pool.map(_clear, keys, chunksize=1)):
            if any(anim['bones'].get(b, {}).get('rotation') != data['animations'][key]['bones'].get(b, {}).get('rotation') for b in ('arm_r', 'arm_l')):
                touched.append(key)
            data['animations'][key] = anim
    # GeckoLib leaves an unkeyed bone as the last clip left it: every clip keys the elbows straight
    for anim in data['animations'].values():
        for side in ('r', 'l'):
            anim['bones'].setdefault('fore_' + side, {})['rotation'] = {'0': {'vector': [0, 0, 0]}}
    with open(path, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))
    return touched


if __name__ == '__main__':
    bad = check(set(sys.argv[1:]) or None)
    print('%d clip(s) into him: %s' % (len(bad), ', '.join(bad)) if bad else 'no arm goes into him')
    sys.exit(1 if bad else 0)
