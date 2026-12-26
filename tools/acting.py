#!/usr/bin/env python3
"""The acting pass: what turns keyed poses into a performance (2026-12-21, the user: "a lot of the animations you make are very very flat
and stiff and don't read like a real cutscene"; ideas after BBS2's keyframe tooling and the twelve principles of animation).

The clips were poses joined by curves: both arms keyed on the same frames and mirrored (90 of his 102 clips), every bone landing on a
pose in the same frame, a stop dead on every key. This pass reads a written GeckoLib animation file, and for each clip:

  detwin       the two arms never move in lockstep: the one that moves less trails by DETWIN s and travels a little less
  anticipate   a fast, big move on the torso or an arm is preceded by a small move the other way (the wind-up)
  overlap      the body follows the torso, the arms follow the shoulders, the hands and the hair follow the arms: each spring bone is a
               damped spring chasing its keyed angle, kicked by its parent's angular acceleration (drag): it trails a move, overshoots
               the stop and settles into the keyed pose (follow-through), so a hold still lands exactly on the key
  weight       (2026-12-25) the whole of him takes part: thrown-up arms take him up and stretch him, arms and head brought down sink and squash him; one arm up
               and he leans away from it, the head staying over his feet; a turn begins in the head
  breathe      a hold longer than HOLD s drifts a degree or two and settles back (a moving hold), never a statue

and bakes the result to linear keys every STEP s, thinned to TOL degrees. A loop is run three times and the last lap kept, so it joins.
Pure offline numbers: the game, the simulator and the animatic read the same baked keys. Of the position and scale channels only `weight` touches any.

Per clip, OFF names what to skip: {'g_clap': {'detwin'}} (contact poses: hands that must meet), or 'all'.

  from acting import perform
  perform(path, RIGS['finale_ghost'], off={...})
"""
import json
import math
import multiprocessing
import zlib

import numpy as np

STEP = 0.05                 # bake every tick
TOL = 0.25                  # degrees: a baked key a straight line predicts this well is dropped
DETWIN = 0.1                # s the trailing arm is behind
DETWIN_SCALE = 0.9          # how far the trailing arm travels, of the leading one's move
ANTICIPATE = 0.13           # of the move, back the other way first (at most ANT_MAX degrees)
ANT_MAX = 14.0
ANT_FAST = 0.6              # a move shorter than this (s) ...
ANT_BIG = 40.0              # ... and bigger than this (degrees) gets a wind-up
HOLD = 0.5                  # s: a hold this long breathes
HOLD_AMP = 1.6              # degrees
RISE, STRETCH, AWAY, LEAD, AHEAD = 1.8, 0.055, 5.0, 0.35, 0.12     # weight: px up, of his height, degrees off a lifted arm, of a turn led by the head, s before

# spring bones: (frequency Hz, damping ratio, drag gain on the parent's angular acceleration, max offset degrees)
ROLES = {
    'arm': (3.2, 0.42, 0.030, 18.0),
    'fore': (2.6, 0.38, 0.045, 22.0),
    'head': (2.8, 0.55, 0.035, 10.0),
    'hang': (1.7, 0.26, 0.080, 28.0),     # hair, wisps, a hat, a candle flame
    'wing': (2.2, 0.32, 0.050, 20.0),
    'push': (3.4, 0.45, 0.0, 9.0),        # (weight's: of 1)
}
RIGS = {
    # his ghost: the potato (body) on the torso, arms with a forearm and a hand, hair and wisps on top, wings in four joints
    'finale_ghost': {'parent': {'body': 'torso', 'arm_r': 'torso', 'arm_l': 'torso', 'fore_r': 'arm_r', 'fore_l': 'arm_l', 'hand_r': 'arm_r',
                                'hand_l': 'arm_l', 'hair': 'body', 'wisps': 'body', 'wing_r2': 'wing_r', 'wing_r3': 'wing_r2',
                                'wing_r4': 'wing_r3', 'wing_l2': 'wing_l', 'wing_l3': 'wing_l2', 'wing_l4': 'wing_l3'},
                     'role': {'body': 'head', 'arm_r': 'arm', 'arm_l': 'arm', 'hair': 'hang', 'wisps': 'hang', 'wing_r2': 'wing',
                              'wing_r3': 'wing', 'wing_r4': 'wing', 'wing_l2': 'wing', 'wing_l3': 'wing', 'wing_l4': 'wing'},
                     'lead': ['torso', 'arm_r', 'arm_l', 'body'], 'arms': ('arm_r', 'arm_l'), 'weight': 'root'},
    # the mourners (and the lady Papons, the bartender, the conga): a potato on legs
    'finale_mourner': {'parent': {'body': 'torso', 'arm_r': 'torso', 'arm_l': 'torso', 'sombrero': 'body', 'cap': 'body'},
                       'role': {'body': 'head', 'arm_r': 'arm', 'arm_l': 'arm', 'sombrero': 'hang', 'cap': 'hang'},
                       'lead': ['torso', 'arm_r', 'arm_l', 'body'], 'arms': ('arm_r', 'arm_l'), 'weight': 'torso'},
}


# ---------------------------------------------------------------- reading keys (GeckoLib's semantics: a key's easing is how it is reached)
def ease(name, t, arg=None):
    if name in (None, 'linear'):
        return t
    if name == 'easeInOutSine':
        return -(math.cos(math.pi * t) - 1) / 2
    if name == 'easeInSine':
        return 1 - math.cos(t * math.pi / 2)
    if name == 'easeOutSine':
        return math.sin(t * math.pi / 2)
    for k, n in {'Quad': 2, 'Cubic': 3, 'Quart': 4, 'Quint': 5, 'Expo': 6}.items():
        if name == 'easeIn' + k:
            return t ** n
        if name == 'easeOut' + k:
            return 1 - (1 - t) ** n
        if name == 'easeInOut' + k:
            return 2 ** (n - 1) * t ** n if t < 0.5 else 1 - (-2 * t + 2) ** n / 2
    if name in ('easeOutBack', 'easeInBack', 'easeInOutBack'):
        c1 = arg if arg is not None else 1.70158
        c3 = c1 + 1
        if name == 'easeOutBack':
            return 1 + c3 * (t - 1) ** 3 + c1 * (t - 1) ** 2
        if name == 'easeInBack':
            return c3 * t ** 3 - c1 * t ** 2
        c2 = c1 * 1.525
        return ((2 * t) ** 2 * ((c2 + 1) * 2 * t - c2)) / 2 if t < 0.5 else ((2 * t - 2) ** 2 * ((c2 + 1) * (t * 2 - 2) + c2) + 2) / 2
    if name == 'easeOutBounce':
        n1, d1 = 7.5625, 2.75
        if t < 1 / d1:
            return n1 * t * t
        if t < 2 / d1:
            t -= 1.5 / d1
            return n1 * t * t + 0.75
        if t < 2.5 / d1:
            t -= 2.25 / d1
            return n1 * t * t + 0.9375
        t -= 2.625 / d1
        return n1 * t * t + 0.984375
    if name == 'easeOutElastic':
        return 0 if t == 0 else 1 if t == 1 else 2 ** (-10 * t) * math.sin((t * 10 - 0.75) * 2 * math.pi / 3) + 1
    if name == 'step':
        return 0.0 if t < 1 else 1.0
    return t


class Channel:
    def __init__(self, keys):
        ks = sorted((float(k), v) for k, v in keys.items())
        self.t = [k for k, _ in ks]
        self.k = [v for _, v in ks]
        self.v = [np.array(v['vector'], float) for v in self.k]

    def at(self, t):
        if t <= self.t[0]:
            return self.v[0]
        if t >= self.t[-1]:
            return self.v[-1]
        i = int(np.searchsorted(self.t, t, side='right')) - 1
        t0, t1 = self.t[i], self.t[i + 1]
        u = (t - t0) / max(t1 - t0, 1e-9)
        a, b, kb = self.v[i], self.v[i + 1], self.k[i + 1]
        if kb.get('lerp_mode') == 'catmullrom':
            p0 = self.v[i - 1] if i > 0 else a
            p3 = self.v[i + 2] if i + 2 < len(self.v) else b
            return 0.5 * (2 * a + (-p0 + b) * u + (2 * p0 - 5 * a + 4 * b - p3) * u * u + (-p0 + 3 * a - 3 * b + p3) * u ** 3)
        return a + (b - a) * ease(kb.get('easing'), u, (kb.get('easingArgs') or [None])[0])


# ---------------------------------------------------------------- the passes
def moves(ch):
    """The keyed segments: (t0, t1, delta vector)."""
    return [(ch.t[i], ch.t[i + 1], ch.v[i + 1] - ch.v[i]) for i in range(len(ch.t) - 1)]


def anticipation(ch, times):
    """A wind-up before each fast, big move that starts out of stillness: -ANTICIPATE of it, eased out and back into the move."""
    out = np.zeros((len(times), 3))
    segs = moves(ch)
    for i, (t0, t1, d) in enumerate(segs):
        size, dur = float(np.linalg.norm(d)), t1 - t0
        if size < ANT_BIG or dur > ANT_FAST:
            continue
        before = segs[i - 1] if i > 0 else None
        still = before is None and t0 >= 0.25 or before is not None and float(np.linalg.norm(before[2])) < 6 and before[1] - before[0] >= 0.22
        if not still:
            continue
        back = -d / size * min(ANT_MAX, ANTICIPATE * size)
        a0, a1 = t0 - min(0.22, 0.6 * (before[1] - before[0]) if before else t0), t0 + 0.45 * dur
        for j, t in enumerate(times):
            if a0 < t <= t0:
                out[j] += back * ease('easeInOutSine', (t - a0) / (t0 - a0))
            elif t0 < t < a1:
                out[j] += back * (1 - ease('easeInOutSine', (t - t0) / (a1 - t0)))
    return out


def holds(ch, times, seed):
    """A slow drift through every long hold and back (a moving hold)."""
    out = np.zeros((len(times), 3))
    rnd = np.random.default_rng(seed)
    for t0, t1, d in moves(ch):
        if t1 - t0 < HOLD or float(np.linalg.norm(d)) > 3:
            continue
        axis = rnd.normal(size=3)
        axis /= np.linalg.norm(axis)
        amp = HOLD_AMP * (0.6 + 0.4 * rnd.random()) * min(1.0, (t1 - t0) / 1.2)
        for j, t in enumerate(times):
            if t0 < t < t1:
                out[j] += axis * amp * math.sin(math.pi * (t - t0) / (t1 - t0)) ** 2
    return out


def spring(target, drive, dt, role, loop):
    """A damped spring chasing {@code target} (degrees, per sample), kicked by -gain x the parent's angular acceleration; offsets clamped."""
    f, z, gain, cap = ROLES[role]
    w = 2 * math.pi * f
    n = len(target)
    acc = np.zeros_like(target) if drive is None else np.gradient(np.gradient(drive, dt, axis=0), dt, axis=0)
    laps = 3 if loop else 1
    sub = 4
    h = dt / sub
    x, v = target[0].copy(), np.zeros(3)
    out = np.zeros_like(target)
    for lap in range(laps):
        for i in range(n):
            j = min(i + 1, n - 1)
            for s in range(sub):
                k = s / sub
                tg = target[i] * (1 - k) + target[j] * k
                a = w * w * (tg - x) - 2 * z * w * v - gain * acc[i]
                v += a * h
                x += v * h
            off = np.clip(x - target[j], -cap, cap)
            x = target[j] + off
            if lap == laps - 1:
                out[j] = x
    out[0] = out[-1] if loop else target[0]
    return out


def up(v):
    """How far up an arm is: 0 hanging, 1 straight up."""
    r = np.radians(v)
    return (1 - np.cos(r[:, 0]) * np.cos(r[:, 2])) / 2


def weight(out, bones, rig, times, loop):
    """The torso's lean and the body's turn, added to {@code out}; and (the push up and down, per sample) for the place and the shape."""
    ar, al = (out.get(b) for b in rig['arms'])
    tor = out.get('torso')
    if ar is None or al is None or tor is None:
        return None
    grad = (lambda v: (np.roll(v, -1, 0) - np.roll(v, 1, 0)) / (2 * STEP)) if loop else (lambda v: np.gradient(v, STEP, axis=0))
    r, l = up(ar), up(al)
    push = np.tanh(grad(r + l) / 5.0 - 0.6 * np.clip(grad(tor[:, 0]), -400, 400) / 260.0)
    push = spring(np.repeat(push[:, None], 3, 1), None, STEP, 'push', loop)[:, 0]
    lean = AWAY * (r - l) * (0.4 if np.ptp(tor[:, 2]) > 8 else 1.0)
    n = max(1, int(round(AHEAD / STEP)))
    ahead = np.roll(tor[:, 1], -n) if loop else np.concatenate([tor[n:, 1], np.repeat(tor[-1, 1], n)])
    body = out.get('body', np.zeros((len(times), 3))).copy()
    lead = LEAD * (ahead - tor[:, 1])
    out['torso'] = tor + np.outer(lean, [0, 0, 1])
    body[:, 1] += lead
    body[:, 2] -= 0.7 * lean
    out['body'] = body
    return push


def pushed(bones, rig, times, push):
    """The push into the place of the whole of him and the shape of his body (less where the clip does it itself)."""
    if push is None or float(np.abs(push).max()) < 0.08:
        return
    for bone, ch, d in ((rig['weight'], 'position', None), ('body', 'scale', None)):
        keys = bones.get(bone, {}).get(ch)
        c = Channel(keys) if isinstance(keys, dict) and keys else None
        base = np.array([c.at(t) for t in times]) if c else np.tile([0.0, 0, 0] if ch == 'position' else [1.0, 1, 1], (len(times), 1))
        k = 0.4 if len({tuple(np.round(v, 2)) for v in base}) > 4 else 1.0
        vals = base + np.outer(push, [0, RISE * k, 0]) if ch == 'position' else base * (1 + np.outer(push, [-0.5 * STRETCH * k, STRETCH * k, -0.5 * STRETCH * k]))
        keep = thin(times, vals, 0.06 if ch == 'position' else 0.004)
        bones.setdefault(bone, {})[ch] = {format(times[i], '.4g'): {'vector': [round(float(x), 4) for x in vals[i]]} for i in keep}


def thin(times, vals, tol=TOL):
    """Keys a straight line between their neighbours predicts within TOL are dropped (Douglas-Peucker on each axis at once)."""
    keep = [0, len(times) - 1]

    def split(a, b):
        if b - a < 2:
            return
        ta, tb = times[a], times[b]
        u = (np.array(times[a + 1:b]) - ta) / (tb - ta)
        line = vals[a] + (vals[b] - vals[a]) * u[:, None]
        err = np.abs(vals[a + 1:b] - line).max(axis=1)
        m = int(err.argmax())
        if err[m] > tol:
            keep.append(a + 1 + m)
            split(a, a + 1 + m)
            split(a + 1 + m, b)

    split(0, len(times) - 1)
    return sorted(set(keep))


def act(name, clip, rig, off=()):
    """One clip, in place."""
    if off == 'all':
        return clip
    bones = clip.get('bones', {})
    length = float(clip.get('animation_length') or 0)
    loop = clip.get('loop') is True
    if length <= 0.1:
        return clip
    times = [round(i * STEP, 4) for i in range(int(round(length / STEP)) + 1)]
    chans = {b: Channel(c['rotation']) for b, c in bones.items() if isinstance(c.get('rotation'), dict) and c['rotation']}
    if not chans:
        return clip
    seed = zlib.crc32(name.encode())
    want = {b: np.array([chans[b].at(t) for t in times]) for b in chans}   # what the keys say, per sample
    out = {b: v.copy() for b, v in want.items()}

    # detwin: the arm that moves less trails the other and travels a little less
    ar, al = rig['arms']
    if 'detwin' not in off and ar in chans and al in chans and chans[ar].t == chans[al].t and len(chans[ar].t) > 2:
        travel = {b: float(np.abs(np.diff(want[b], axis=0)).sum()) for b in (ar, al)}
        if min(travel.values()) > 10:
            lead = ar if travel[ar] > travel[al] or travel[ar] == travel[al] and seed % 2 else al
            lag = al if lead == ar else ar
            ch = chans[lag]
            shifted = np.array([ch.at((t - DETWIN) % length if loop else max(0.0, t - DETWIN)) for t in times])
            # it travels a little less while moving, and lands on every held pose exactly
            speed = np.linalg.norm(np.gradient(want[lead], STEP, axis=0), axis=1)
            moving = np.convolve(np.clip(speed / 60.0, 0, 1), np.ones(7) / 7, mode='same')
            short = shifted + (shifted - shifted[0]) * (DETWIN_SCALE - 1) if not loop else shifted
            out[lag] = shifted + (short - shifted) * moving[:, None]
            # the trailing arm still arrives: the last DETWIN of a held clip lets it catch up
            if not loop:
                end = want[lag][-1]
                for j, t in enumerate(times):
                    k = (t - (length - 2.5 * DETWIN)) / (2.5 * DETWIN)
                    if k > 0:
                        out[lag][j] = out[lag][j] + (end - out[lag][j]) * ease('easeInOutSine', min(1.0, k))

    # the wind-ups and the moving holds, on the leading bones
    for b in rig['lead']:
        if b not in chans:
            continue
        if 'anticipate' not in off:
            out[b] = out[b] + anticipation(chans[b], times)
        if 'breathe' not in off:
            out[b] = out[b] + holds(chans[b], times, seed + zlib.crc32(b.encode()))

    if 'weight' not in off and 'weight' in rig:
        pushed(bones, rig, times, weight(out, bones, rig, times, loop))

    # overlap and follow-through: springs, parents first
    if 'overlap' not in off:
        order = sorted(rig['role'], key=lambda b: depth(b, rig['parent']))
        for b in order:
            if b not in out and b not in bones:
                continue
            parent = rig['parent'].get(b)
            drive = out.get(parent) if parent else None
            target = out.get(b, np.zeros((len(times), 3)))
            out[b] = spring(target, drive, STEP, rig['role'][b], loop)

    for b, vals in out.items():
        if b in chans and np.allclose(vals, want[b], atol=0.05):
            continue
        keep = thin(times, vals)
        bones.setdefault(b, {})['rotation'] = {format(times[i], '.4g'): {'vector': [round(float(x), 3) for x in vals[i]]} for i in keep}
    return clip


def depth(b, parent):
    d = 0
    while b in parent:
        b, d = parent[b], d + 1
    return d


def perform(path, rig, prefix='', off=None):
    """Every clip of an animation file, in place."""
    off = off or {}
    with open(path) as f:
        data = json.load(f)
    todo = [(full[len(prefix):] if full.startswith(prefix) else full, clip, rig) for full, clip in data['animations'].items()]
    todo = [t + (off.get(t[0], ()),) for t in todo]
    if len(todo) > 8:
        with multiprocessing.get_context('fork').Pool() as pool:
            done = pool.starmap(act, todo, chunksize=1)
    else:
        done = [act(*t) for t in todo]
    data['animations'] = dict(zip(data['animations'], done))
    with open(path, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))
    return path


def stiffness(path):
    """How stiff a file reads, for a before/after: arms keyed in lockstep, poses every bone reaches in one frame, dead holds."""
    data = json.load(open(path))['animations']
    twin = lock = holds_ = clips = 0
    for clip in data.values():
        b = clip.get('bones', {})
        r = {n: Channel(b[n]['rotation']) for n in ('arm_r', 'arm_l', 'torso') if isinstance(b.get(n, {}).get('rotation'), dict)}
        if len(r) < 3:
            continue
        clips += 1
        L = float(clip.get('animation_length') or 1)
        ts = np.arange(0, L, STEP)
        s = {n: np.array([c.at(t) for t in ts]) for n, c in r.items()}
        sp = {n: np.linalg.norm(np.gradient(v, STEP, axis=0), axis=1) for n, v in s.items()}
        twin += float(np.corrcoef(sp['arm_r'], sp['arm_l'])[0, 1]) > 0.97 if sp['arm_r'].std() > 1 and sp['arm_l'].std() > 1 else 0
        stops = [i for i in range(1, len(ts)) if sp['torso'][i - 1] > 20 and sp['torso'][i] < 2]
        lock += sum(1 for i in stops if sp['arm_r'][i] < 2 and sp['arm_l'][i] < 2)
        still = (sp['torso'] < 0.5) & (sp['arm_r'] < 0.5) & (sp['arm_l'] < 0.5)
        run = best = 0
        for x in still:
            run = run + 1 if x else 0
            best = max(best, run)
        holds_ += best * STEP > 0.6
    return {'clips': clips, 'arms in lockstep': twin, 'bones stopping together': lock, 'clips with a dead hold > 0.6 s': holds_}
