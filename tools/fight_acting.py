"""What makes a blow of his read as one (2026-12-26, the fight's polish; the audit: wind-ups that froze for half a second, an off hand that hung there, clips that popped out of their last pose).

  poses(a, rows)       a clip written as whole-body key poses, one row each: every part of him says where it is at that moment. On a strike the hips go first, then the
                       torso, the arm, and the thing in his hand last of all.
  combat(clip, ...)    what no one keys by hand, on the written clip: a held wind-up keeps winding (a slow creep the way it was going, and a tremble that grows until the
                       blow), the wrist drags behind the arm and snaps through, the off hand and the hair follow the body and settle.

Only rotations, and never the arm that strikes: a blow lands on its key, because the server hits on that tick."""
import math
import zlib

import numpy as np

import acting

STEP = 0.025
acting.ROLES.update({'off': (3.4, 0.55, 0.020, 14.0), 'wrist': (6.0, 0.50, 0.012, 26.0), 'sprout': (3.0, 0.20, 0.060, 38.0), 'hair': (2.6, 0.30, 0.030, 9.0)})
EARLY = {'r_at': 0.03, 'l_at': 0.03, 'hip': 0.05, 'at': 0.04, 'torso': 0.03, 'leg_r': 0.05, 'leg_l': 0.05, 'wrist': -0.03, 'wrist_l': -0.03}      # s ahead of the arm, on a strike
REACH = 6.5
# what else a clip may turn that another leaves alone: said in every clip (GeckoLib leaves an unkeyed bone as it was)
SAID = ('hair', 'wisps', 'big_spatula', 'cleaver_r', 'cleaver_l', 'comal', 'bottle')


def poses(a, rows, wrist='big_spatula', wrist_l=None):
    """rows: (t, ease, {part: value}), ease 'strike' for a blow. Parts: hip (root's turn), at (root's place, px), torso, r / l (the arms), rr / lr (how far they reach, 1 is
    the stub), r_at / l_at (the shoulder's place: brought forward, an arm goes across in front of him instead of through him), leg_r / leg_l, body (its shape: one number is a stretch, volume kept), wrist / wrist_l (what is in the fist)."""
    bone = {'hip': 'root', 'torso': 'torso', 'r': 'arm_r', 'l': 'arm_l', 'leg_r': 'leg_r', 'leg_l': 'leg_l', 'wrist': wrist, 'wrist_l': wrist_l}
    tracks = {}
    for t, how, parts in rows:
        strike = how == 'strike'
        for p, v in parts.items():
            at = max(0.0, t - EARLY.get(p, 0)) if strike else t
            tracks.setdefault(p, []).append((round(at, 3), v, 'easeInCubic' if strike else how))
    for p, keys in tracks.items():
        keys.sort(key=lambda k: k[0])
        keys = [k for i, k in enumerate(keys) if i == 0 or k[0] > keys[i - 1][0]]
        def put(f):
            return [(t, f(v)) + ((e,) if e else ()) for t, v, e in keys]
        if p in ('rr', 'lr'):
            s = p[0]
            a.scale('arm_%s_mesh' % s, put(lambda v: [1, v, 1]), 'lin')
            a.pos('hand_' + s, put(lambda v: [0, -(v - 1) * REACH, 0]), 'lin')
        elif p in ('r_at', 'l_at'):
            a.pos('arm_' + p[0], put(list), 'lin')
        elif p == 'at':
            a.pos('root', put(list), 'lin')
        elif p == 'body':
            a.scale('body', put(lambda v: v if isinstance(v, (list, tuple)) else [round(v ** -.5, 3), v, round(v ** -.5, 3)]), 'lin')
        elif bone[p]:
            a.rot(bone[p], put(list), 'lin')
    return a


def _channel(clip, bone):
    r = clip['bones'].get(bone, {}).get('rotation')
    return acting.Channel(r) if isinstance(r, dict) and r else None


def combat(name, clip, strikes=(), arm='arm_r', weapon='big_spatula', tremble=1.0, both=False):
    """The pass, in place. strikes: when his blows land (s). arm: the one that strikes, left exactly as it is keyed but for the tremble. both: neither arm is the off one."""
    n = float(clip['animation_length'])
    ts = [round(i * STEP, 4) for i in range(int(round(n / STEP)) + 1)]
    T = np.array(ts)
    loop = clip.get('loop') is True
    have = {b: _channel(clip, b) for b in ('torso', 'root', 'arm_r', 'arm_l', 'hair', 'wisps', *((weapon,) if weapon else ()))}
    val = {b: np.array([c.at(t) for t in ts]) if c else np.zeros((len(ts), 3)) for b, c in have.items()}
    val['root'][:, 1] = np.degrees(np.unwrap(np.radians(val['root'][:, 1])))         # (a turn put back to where it began is no jolt)
    seed = zlib.crc32(name.encode())
    other = 'arm_l' if arm == 'arm_r' else 'arm_r'
    # held: how still the striking arm is, and how near the next blow
    speed = np.linalg.norm(np.gradient(val[arm], STEP, axis=0), axis=1)
    still = np.convolve(np.clip(1 - speed / 70.0, 0, 1), np.ones(3) / 3, mode='same')
    near = np.zeros(len(ts))
    for s in strikes:
        k = np.clip(1 - (s - .06 - T) / .55, 0, 1) * (T < s - .05)
        near = np.maximum(near, k)
    out = {b: v.copy() for b, v in val.items()}
    for b, amp, axis in (('torso', .7, (.6, .3, 1.0)), ('arm_r', 1.5, (1.0, .3, .6)), ('arm_l', 1.3, (1.0, .3, .6))):
        ph = (seed >> 3) % 7 + len(b)
        shake = np.sin(2 * math.pi * 9.5 * T + ph) * near * still * amp * tremble
        breath = np.sin(2 * math.pi * T / (n if loop else 1.15) + ph) * still * (1 - near) * .9
        if loop or not strikes:
            breath *= 0 if loop else 1
        out[b] = out[b] + np.outer(shake + breath, axis)
    body = out['torso'] + val['root']
    if not both:
        out[other] = acting.spring(out[other], body, STEP, 'off', loop)
    if weapon:
        out[weapon] = acting.spring(out[weapon], out[arm], STEP, 'wrist', loop)
    out['hair'] = acting.spring(out['hair'], body, STEP, 'hair', loop)
    out['wisps'] = acting.spring(out['wisps'], body, STEP, 'sprout', loop)
    for b, v in out.items():
        if b in (None, 'root'):
            continue
        keep = acting.thin(ts, v, .22)
        clip['bones'].setdefault(b, {})['rotation'] = {format(ts[i], '.4g') if ts[i] else '0.0': {'vector': [round(float(x), 2) for x in v[i]]} for i in keep}
    return clip


def said(clips):
    """Every clip says where these are, if only at rest."""
    for c in clips.values():
        for b in SAID:
            c.setdefault('bones', {}).setdefault(b, {}).setdefault('rotation', {'0.0': {'vector': [0, 0, 0]}})
