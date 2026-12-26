#!/usr/bin/env python3
"""The finale's actors (docs/FINALE.md, Act I; finale/FinaleActorEntity + client/FinaleActorRenderer), every animation made for
this scene alone (2026-12-17, the user: "don't copy anything from other cutscenes", "Papon doesn't even move his legs, isn't goofy",
"he isn't as charismatic as he should be"):

  papon_finale.animation.json    his ghost (finale_ghost: no legs, a tail, floating): g_*
  papon_mourner.animation.json   the twelve mourners (finale_mourner: tools/gen_finale_mourner.py): m_*, and m_*_c for the seven
                                 with candles (the same clip with both hands round the candle at the chest)

Played by name from the blocking (finale/OfrendaBlocking: G_CLIP, M_CLIP); their lengths are the beats' (finale/Ofrenda: keep in
step). No animation keys a face bone: the faces are finale/OfrendaFace's, set after the animation every frame. Every clip keys every
body bone (rest where it does nothing), so no pose leaks from one clip, or one mourner, into the next.

  python3.11 tools/gen_finale_anims.py                     everything (15 minutes)
  python3.11 tools/gen_finale_anims.py --only g_grin,g_bar  these of his clips, put into the built file
"""
import json
import math
import os
import sys

import numpy as np

import acting

from gen_boss_anims import B, SHOWN, wing_keys, write
from gen_npc_anims import Pinned

TICK = 1 / 20
# held longer than they last (2026-12-25: build/finale/touch/uses.py's list): they run on, breathing, instead of standing still (GB.live_on)
ALIVE = {n: 0.8 for n in ('g_preen', 'g_aside', 'g_read', 'g_remember', 'g_glare', 'g_love', 'g_listen', 'g_huh', 'g_fit', 'g_plonk', 'g_notlast', 'g_perk', 'g_cheer', 'g_told', 'g_closeit')}


def ticks(n):
    return round(n * TICK, 3)


# ===================================================================== him

# his wings: folded down his back (most of the scene), spread (the ta-da, the bow, the outrage), and tucked small in the van
FOLD = ([0, 70, -48], [60, 60, 60])
SPREAD = ([0, -12, 22], [-4, -4, -4])
DROOP = ([0, 76, -54], [64, 64, 64])
BODY = ['root', 'torso', 'body', 'arm_r', 'arm_l', 'hair', 'wisps']
TAIL = ['tail1', 'tail2', 'tail3', 'tail4', 'tail5']
GONE = {'leg_r', 'leg_l'}                      # (the ghost has none: tools/gen_finale_ghost.py KEEP)
REST = {'rotation': [0, 0, 0], 'position': [0, 0, 0], 'scale': [1, 1, 1]}


class GB(B):
    """A ghost animation: the boss's pins on the bones he has, the wings shown, every body bone keyed, and the tail alive: a wave
    running down it, streaming {@code trail} degrees a joint behind him (0 hanging, 20 flying), {@code lively} how hard it sways."""
    trail, lively = 5, 1.0
    curved = True                              # smooth(): off where the jitter is the point (g_pockets' rummage)
    alive = 0.0                                # seat clips: run on ALIVE_LEN with this much of a living idle after their last key
    streams = None                             # [(t, trail)]: the stream changing over the clip

    def shoulders(self):
        """His arms hang from halfway down him (the rig): thrown up, the shoulder goes up with the arm (up to 6 px), so the hands get
        over his head."""
        for arm in ('arm_r', 'arm_l'):
            rot = self.bones.get(arm, {}).get('rotation')
            if rot and 'position' not in self.bones[arm]:
                pos = {}
                for t, k in rot.items():
                    v = k['vector']
                    up = -math.cos(math.radians(v[0])) * math.cos(math.radians(v[2]))
                    pos[t] = {**k, 'vector': [0.0, round(6 * max(0, up), 3), 0.0]}
                self.bones[arm]['position'] = pos

    def compile(self):
        self.alive = self.alive or ALIVE.get(self.name, 0)
        if self.alive and self.loop is not True and self.loop != "loop":
            self.live_on()
        self.shoulders()
        for bone in BODY:
            for ch in ('rotation', 'position', 'scale'):
                if ch not in self.bones.get(bone, {}):
                    self._chan(bone, ch, [(0, REST[ch])], 'lin')
        n = max(1, round(self.length / 1.5))
        k = max(8, int(math.ceil(self.length / 0.15)))
        for i, bone in enumerate(TAIL):
            keys = []
            for j in range(k + 1):
                t = self.length * j / k
                tr = self.trail if not self.streams else float(np.interp(t, *zip(*self.streams)))
                ph = 2 * math.pi * n * j / k - i * 0.85
                keys.append((round(t, 3), [tr + self.lively * (3 + i) * math.sin(ph), 0, self.lively * (4 + 2.2 * i) * math.sin(ph * 1.0 + 1.2)]))
            self.rot(bone, keys, 'lin')
        for bone in list(self.bones):
            if bone not in HAS:
                del self.bones[bone]
        if self.curved:
            self.smooth()
        return super().compile()

    def live_on(self):
        """(2026-12-18, the user: "papon isn't animated") a held clip froze on its last pose till the next one, seconds of a statue at
        the wheel: from its end it runs on to ALIVE_LEN breathing, swaying, glancing about, the hands shifting on the wheel, all round
        that last pose (sines of unrelated periods, so it never repeats on the beat)."""
        end, k = self.length, self.alive
        if end >= ALIVE_LEN:
            return
        swing = {('torso', 'rotation'): [(3.0, 3.1, 0.3), (7.0, 4.3, 1.1), (4.5, 3.7, 2.0)],
                 ('root', 'position'): [(0, 1, 0), (0.45, 2.3, 0.5), (0, 1, 0)],
                 ('body', 'scale'): [(0.03, 2.3, 0.0), (-0.035, 2.3, 0.0), (0.03, 2.3, 0.0)],
                 ('arm_r', 'rotation'): [(5.0, 2.9, 0.7), (3.0, 4.1, 1.9), (3.0, 3.3, 0.2)],
                 ('arm_l', 'rotation'): [(5.0, 3.4, 2.4), (3.0, 3.8, 0.9), (3.0, 2.7, 1.5)]}
        ts = [round(end + 0.3 * i, 3) for i in range(1, int((ALIVE_LEN - end) / 0.3) + 1)]
        for (bone, ch), axes in swing.items():
            keys = self.bones.get(bone, {}).get(ch)
            last = keys[max(keys, key=float)]['vector'] if keys else REST[ch]
            for t in ts:
                ramp = min(1.0, (t - end) / 0.9)
                v = [last[i] + k * ramp * amp * math.sin(2 * math.pi * (t - end) / per + ph) for i, (amp, per, ph) in enumerate(axes)]
                self._chan(bone, ch, [(t, v)], 'cat')
        self.length = ALIVE_LEN

    def smooth(self):
        """(2026-12-18, the user: "smooth out all animations") his keys were written linear: every pose reached at a constant speed and
        left with a jolt. A move between two different poses is catmull-rom now (it flows through its keys); a hold (the same pose twice)
        stays still, and a key given its own easing keeps it."""
        for chans in self.bones.values():
            for ch in ('rotation', 'position'):
                keys = chans.get(ch)
                if not isinstance(keys, dict) or len(keys) < 2:
                    continue
                order = sorted(keys, key=float)
                for prev, cur in zip(order, order[1:]):
                    k = keys[cur]
                    if 'easing' not in k and 'lerp_mode' not in k and k['vector'] != keys[prev]['vector']:
                        k['lerp_mode'] = 'catmullrom'


def has_bones():
    with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/papon/geo/entity/finale_ghost.geo.json')) as f:
        return {b['name'] for b in json.load(f)['minecraft:geometry'][0]['bones']}


HAS = has_bones()


def ghost(name, length, loop, wings=None, trail=5, lively=1.0, streams=None):
    a = GB(name, length, loop)
    a.trail, a.lively, a.streams = trail, lively, streams
    for side in ('r', 'l'):
        a.scale('wing_' + side, [(0, SHOWN)], 'lin')
    if wings is None:
        wings = [(0, FOLD, None), (length, FOLD, None)]
    wing_keys(a, [(t, w[0], w[1], e) for t, w, e in wings])
    return a


def wave(t0, t1, step, a, b):
    """Keys alternating a, b from t0 to t1."""
    out, t, i = [], t0, 0
    while t <= t1 + 1e-6:
        out.append((round(t, 3), a if i % 2 == 0 else b))
        t += step
        i += 1
    return out


def stepping(a, t0, t1, cycle, swing, bob=0.8, sway=4):
    """Legs walking from t0 to t1 (a step every half cycle), the body bobbing on each, a sway (the mourners: he has no legs)."""
    n = max(1, int(round((t1 - t0) / cycle)))
    cyc = (t1 - t0) / n
    lr, ll, root, tz = [], [], [], []
    for k in range(n * 2 + 1):
        t = round(t0 + k * cyc / 2, 3)
        s = 1 if k % 2 == 0 else -1
        lr.append((t, [-swing * s, 0, 0]))
        ll.append((t, [swing * s, 0, 0]))
        tz.append((t, [0, 0, sway * s]))
    for k in range(n * 4 + 1):
        t = round(t0 + k * cyc / 4, 3)
        root.append((t, [0, bob if k % 2 else 0, 0]))
    return lr, ll, root, tz


def shake(t0, t1, base, d, step=0.07):
    """base trembling by +-d from t0 to t1."""
    return [(round(t0 + step * i, 3), [b + (x if i % 2 else -x) for b, x in zip(base, d)]) for i in range(int((t1 - t0) / step) + 1)]


def g_stuck():
    """RISE..STUCK_LINE (1.6 s): his head comes out of the photo and sticks at the shoulders: squeezed thin by the frame, two heaves
    (Ofrenda.CUES at 0.4 and 0.95 s), his arms flapping at his sides."""
    a = ghost('g_stuck', ticks(32), 'hold', lively=2.2)
    a.scale('root', [(0, [0.12, 0.3, 0.12]), (0.22, [0.66, 1.05, 0.66], 'easeOutBack'), (0.4, [0.8, 0.88, 0.8], 'easeOutBack'), (0.6, [0.68, 1.0, 0.68]),
                     (0.83, [0.62, 1.14, 0.62], 'easeInQuad'), (0.95, [0.84, 0.86, 0.84], 'easeOutBack'), (1.2, [0.7, 1.0, 0.7]), (1.6, [0.7, 1.0, 0.7])], 'lin')
    a.pos('root', [(0, [0, 0, 5]), (0.22, [0, 0, 2.5], 'easeOutBack'), (0.95, [0, 0, 1]), (1.6, [0, 0, 1])], 'lin')
    a.rot('torso', [(0, [0, 0, 0])] + [(round(0.3 + 0.11 * i, 3), [8, 0, 11 if i % 2 else -11]) for i in range(8)] + [(1.3, [6, 0, 0]), (1.6, [4, 0, 0])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [0, 0, 20 * s])] + [(round(0.3 + 0.09 * i, 3), [-20, 0, (70 if i % 2 else 26) * s]) for i in range(10)] + [(1.3, [-10, 0, 30 * s]), (1.6, [-10, 0, 24 * s])], 'lin')
    a.rot('wisps', wave(0, 1.2, 0.1, [0, 0, 20], [0, 0, -20]) + [(1.6, [0, 0, 0])], 'lin')
    return a


def g_polite():
    """STUCK_LINE..HEAVE1 (1.6 s): stuck fast at the hips in a picture frame, and perfectly polite about it. "One moment, please!": a hand wriggled out, one
    finger up, a bright little tilt of the head at everybody; the other hand quietly feeling along the frame for what is holding him."""
    a = ghost('g_polite', 1.8, 'hold', lively=2.0)
    a.scale('root', [(0, [0.7, 1.0, 0.7]), (0.18, [0.78, 1.08, 0.78], 'easeOutBack'), (0.9, [0.73, 1.0, 0.73]), (1.8, [0.7, 1.02, 0.7])], 'lin')
    a.pos('root', [(0, [0, 0, 1]), (1.8, [0, 0, 1])], 'lin')
    a.rot('arm_r', [(0, [-10, 0, 24]), (0.1, [-60, 0, 70], 'easeOutQuad'), (0.26, [-162, 0, 14], 'easeOutBack'), (0.5, [-150, 0, 26]), (0.7, [-162, 0, 8]), (0.9, [-150, 0, 26]), (1.15, [-160, 0, 12]), (1.8, [-150, 0, 20])], 'lin')
    a.rot('arm_l', [(0, [-10, 0, -24]), (0.6, [6, 0, -40]), (0.85, [16, 0, -22]), (1.1, [4, 0, -46]), (1.35, [18, 0, -20]), (1.8, [-20, 0, -50])], 'lin')
    a.rot('torso', [(0, [4, 0, 0]), (0.26, [-4, 8, -13], 'easeOutBack'), (0.7, [-2, -6, -7]), (1.0, [2, 8, 9], 'easeInOutSine'), (1.4, [6, 14, 5]), (1.8, [8, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('hair', wave(0, 1.7, 0.2, [4, 0, 6], [-4, 0, -6]) + [(1.8, [0, 0, 0])], 'lin')
    return a


def g_heave():
    """HEAVE1..POP (2.75 s): "I'm... making..." both hands flat on the frame and everything he has: three heaves, each bigger than the last (0, 0.62, 1.24), pulled
    long and snapping back short, one shoulder and then the other; then drawn all the way back in, tight as a spring, quivering. Out he comes on ENTRANCE."""
    a = ghost('g_heave', 2.8, 'hold', lively=2.6)
    sc, ps, tr, ar, al = [(0, [0.7, 1.0, 0.7])], [(0, [0, 0, 1])], [(0, [6, 0, 0])], [(0, [-30, 0, 60])], [(0, [-30, 0, -60])]
    for n, t in enumerate((0.0, 0.62, 1.24)):
        k, s = 1 + 0.35 * n, 1 if n % 2 else -1
        sc += [(t + 0.18, [0.78, 1 - 0.13 * k, 0.78]), (t + 0.36, [0.6, 1 + 0.17 * k, 0.6], 'easeOutQuad'), (t + 0.58, [0.74, 0.97, 0.74], 'easeOutBack')]
        ps += [(t + 0.18, [0, 0, 2.2 * k]), (t + 0.36, [1.2 * s * k, 1.2 * k, -3.4 * k], 'easeOutQuad'), (t + 0.58, [0, 0, 1])]
        tr += [(t + 0.18, [16 * k, 0, 6 * s]), (t + 0.36, [-15 * k, 14 * s * k, 13 * s * k], 'easeOutQuad'), (t + 0.58, [4, 0, 3 * s])]
        ar += [(t + 0.18, [-44, 0, 96]), (t + 0.36, [8, 0, 38 - 8 * k], 'easeOutQuad'), (t + 0.58, [-34, 0, 70])]
        al += [(t + 0.18, [-44, 0, -96]), (t + 0.36, [8, 0, -38 + 8 * k], 'easeOutQuad'), (t + 0.58, [-34, 0, -70])]
    sc += [(2.12, [0.9, 0.74, 0.9], 'easeInOutSine')] + [(round(2.18 + 0.05 * i, 3), [0.9 + (0.045 if i % 2 else -0.045), 0.72 - 0.006 * i, 0.9]) for i in range(12)] + [(2.8, [0.94, 0.62, 0.94])]
    ps += [(2.12, [0, 0, 3.2], 'easeInOutSine'), (2.8, [0, 0, 4])]
    tr += [(2.12, [20, 0, 0], 'easeInOutSine'), (2.8, [26, 0, 0])]
    ar += [(2.12, [-40, 0, 100], 'easeInOutSine'), (2.8, [-40, 0, 104])]
    al += [(2.12, [-40, 0, -100], 'easeInOutSine'), (2.8, [-40, 0, -104])]
    a.scale('root', sc, 'lin'); a.pos('root', ps, 'lin'); a.rot('torso', tr, 'lin'); a.rot('arm_r', ar, 'lin'); a.rot('arm_l', al, 'lin')
    a.rot('wisps', wave(0, 2.8, 0.07, [0, 0, 30], [0, 0, -30]), 'lin')
    a.rot('hair', wave(0, 2.8, 0.14, [8, 0, 10], [-8, 0, -10]), 'lin')
    a.curved = False
    return a


def g_pop():
    """POP..POP+12 (0.6 s): out like a cork: stretched long, flat out like Superman, one fist first."""
    a = ghost('g_pop', ticks(12), 'hold', [(0, FOLD, None), (0.45, FOLD, None), (0.6, SPREAD, None)], streams=[(0, 4), (0.15, 26), (0.6, 22)], lively=0.6)
    a.scale('root', [(0, [0.7, 0.8, 0.7]), (0.07, [0.72, 1.7, 0.72], 'easeOutQuad'), (0.3, [1.02, 1.06, 1.02]), (0.6, [1, 1, 1])], 'lin')
    a.rot('root', [(0, [10, 0, 0]), (0.07, [64, 0, 0], 'easeOutQuad'), (0.35, [40, 0, 0]), (0.6, [52, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-30, 0, 40]), (0.08, [-176, 0, 6], 'easeOutQuad'), (0.6, [-176, 0, 6])], 'lin')
    a.rot('arm_l', [(0, [-30, 0, -40]), (0.08, [30, 0, -14], 'easeOutQuad'), (0.6, [24, 0, -14])], 'lin')
    a.rot('wisps', [(0, [30, 0, 0]), (0.6, [40, 0, 0])], 'lin')
    return a


def g_fly():
    """POP+12..LAND-2 (2.2 s): his lap of honour: flat out, wings wide, a barrel roll (0.3-0.9), waving to the crowd as he goes by the
    moon (1.0-1.5), then a dive, arms back."""
    a = ghost('g_fly', ticks(44), 'hold', [(0, SPREAD, None), (0.35, ([0, 20, -8], [10, 10, 10]), None), (0.7, SPREAD, None), (1.1, ([0, 10, -4], [8, 8, 8]), None), (1.5, SPREAD, None),
                                           (1.75, FOLD, 'easeInQuad'), (2.2, SPREAD, 'easeOutBack')],
              streams=[(0, 20), (1.6, 20), (1.9, 26), (2.2, 4)], lively=0.8)
    a.rot('root', [(0, [52, 0, 0]), (0.3, [56, 0, 0]), (0.9, [56, 360, 0], 'easeInOutSine'), (1.15, [26, 360, 0], 'easeInOutSine'), (1.5, [26, 360, 0]), (1.75, [70, 360, 0], 'easeInOutSine'),
                   (2.0, [40, 360, 0]), (2.2, [-6, 360, 0], 'easeOutQuad')], 'lin')
    a.rot('arm_r', [(0, [-176, 0, 6]), (0.9, [-176, 0, 6]), (1.05, [-150, 0, 40], 'easeOutBack'), (1.15, [-150, 0, 14]), (1.25, [-150, 0, 46]), (1.35, [-150, 0, 14]), (1.45, [-150, 0, 46]),
                    (1.75, [36, 0, 16], 'easeInOutSine'), (2.2, [-10, 0, 124], 'easeOutBack')], 'lin')
    a.rot('arm_l', [(0, [24, 0, -14]), (0.3, [0, 0, -60]), (0.9, [0, 0, -60]), (1.1, [-50, 40, 0], 'easeInOutSine'), (1.5, [-50, 40, 0]), (1.75, [36, 0, -16], 'easeInOutSine'), (2.2, [-10, 0, -124], 'easeOutBack')], 'lin')
    a.rot('wisps', wave(0, 2.1, 0.1, [36, 0, 8], [44, 0, -8]), 'lin')
    return a


def g_tada():
    """LAND-2..SHOCK+4 (6.3 s): TA-DAAA. Arms flung up in a V, jazz hands, chest out, wings wide. He holds it. Holds it (the jazz hands
    peter out, 1.2-2.2). His eyes go left, right (the face). The arms sink an inch (3.7)... and he tries again: smaller, hopeful:
    "ta-da?" (4.4), one hand only, a wiggle of the fingers. Then the screams (6.1): he lights up."""
    a = ghost('g_tada', ticks(126), 'hold', [(0, SPREAD, None), (3.4, SPREAD, None), (4.2, ([0, 20, -6], [14, 14, 14]), 'easeInOutSine'), (4.45, SPREAD, 'easeOutBack'), (5.4, ([0, 10, 4], [4, 4, 4]), None),
                                             (6.1, ([0, 12, 2], [6, 6, 6]), None), (6.3, SPREAD, 'easeOutBack')], lively=1.2)
    a.scale('root', [(0, [1.0, 1.05, 1.0]), (0.1, [1.24, 0.76, 1.24], 'easeOutQuad'), (0.26, [0.9, 1.14, 0.9], 'easeOutBack'), (0.45, [1, 1, 1]), (4.3, [1, 0.97, 1]), (4.45, [0.97, 1.05, 0.97], 'easeOutBack'),
                     (4.7, [1, 1, 1]), (6.3, [1, 1, 1])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        jazz = [(round(0.3 + 0.06 * i, 3), [-14, 5 * (1 if i % 2 else -1), (150 + (5 if i % 2 else -5)) * s]) for i in range(16)]
        slow = [(1.45, [-14, 3, 150 * s]), (1.7, [-14, -3, 148 * s]), (2.05, [-14, 2, 149 * s]), (3.6, [-14, 0, 147 * s]), (4.2, [-16, 0, 118 * s], 'easeInOutSine')]
        again = ([(4.45, [-18, 0, 146 * s], 'easeOutBack')] + [(round(4.55 + 0.08 * i, 3), [-18, 5 * (1 if i % 2 else -1), 144 * s]) for i in range(6)] + [(5.2, [-18, 0, 142 * s]), (6.1, [-18, 0, 134 * s])]
                 if s > 0 else [(4.45, [-30, 0, 70 * s], 'easeInOutSine'), (6.1, [-30, 0, 62 * s])])
        a.rot(arm, [(0, [-10, 0, 124 * s]), (0.1, [-10, 0, 100 * s]), (0.24, [-14, 0, 156 * s], 'easeOutBack')] + jazz + slow + again + [(6.3, [-14, 0, 120 * s], 'easeOutBack')], 'lin')
    a.rot('torso', [(0, [14, 0, 0]), (0.1, [18, 0, 0]), (0.26, [-13, 0, 0], 'easeOutBack'), (3.4, [-10, 0, 0]), (4.2, [-2, 0, 0], 'easeInOutSine'), (4.45, [-6, 0, -9], 'easeOutBack'), (6.1, [-3, 0, -7]),
                    (6.3, [-10, 0, 0], 'easeOutBack')], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.3, [1.07, 1.04, 1.07], 'easeOutBack'), (3.4, [1.05, 1.03, 1.05]), (4.2, [1, 0.98, 1]), (6.1, [1, 1, 1]), (6.3, [1.06, 1.04, 1.06])], 'lin')
    a.rot('wisps', [(0, [0, 0, 30]), (0.2, [0, 0, -24]), (0.4, [0, 0, 14]), (0.6, [0, 0, 0]), (6.3, [0, 0, 0])], 'lin')
    return a


def g_preen():
    """SHOCK+4..BOW (4.9 s; the line from 1.3 s): it's an ovation. A hand flung to his heart (0.2), overcome, swooning back; "Ohhh, thank
    you!" (1.35) a kiss blown to the right; "Thank you!" (2.25) one to the left; "Please!" (2.9) patting the air down; "No applause!"
    (3.6) the hand cupped behind his ear for more."""
    a = ghost('g_preen', ticks(98), 'hold', [(0, SPREAD, None), (0.5, FOLD, 'easeInOutSine'), (4.9, FOLD, None)], lively=1.5)
    a.rot('arm_l', [(0, [-14, 0, -150]), (0.13, [-84, 0, -80], 'easeInOutSine'), (0.3, [-66, 48, 0], 'easeOutBack'), (2.1, [-66, 48, 0]), (2.2, [-128, 44, 0], 'easeInOutSine'), (2.42, [-96, 0, -50], 'easeOutBack'), (2.75, [-90, 0, -60]),
                    (3.0, [-70, 10, -20], 'easeInOutSine'), (3.12, [-56, 10, -20]), (3.26, [-72, 10, -20]), (3.4, [-56, 10, -20]), (3.65, [-50, 44, 0], 'easeInOutSine'), (4.9, [-50, 44, 0])], 'lin')
    a.rot('arm_r', [(0, [-14, 0, 120]), (0.3, [-118, -10, 50], 'easeOutBack'), (1.1, [-124, -20, 34]), (1.35, [-128, -44, 0], 'easeInOutSine'), (1.62, [-96, 0, 50], 'easeOutBack'), (2.0, [-90, 0, 64]),
                    (2.75, [-20, 0, 18], 'easeInOutSine'), (3.0, [-70, -10, 20], 'easeInOutSine'), (3.12, [-56, -10, 20]), (3.26, [-72, -10, 20]), (3.4, [-56, -10, 20]),
                    (3.72, [-146, 24, 34], 'easeOutBack'), (4.1, [-150, 24, 38]), (4.5, [-146, 24, 32]), (4.9, [-100, 0, 40], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [-8, 0, 0]), (0.3, [-18, 0, 8], 'easeOutBack'), (1.1, [-12, 6, 5]), (1.62, [8, 28, 4], 'easeOutBack'), (2.1, [2, 18, 2]), (2.42, [8, -28, -4], 'easeOutBack'), (2.75, [4, -18, -2]),
                    (3.0, [6, 0, 0], 'easeInOutSine'), (3.72, [10, -24, -10], 'easeOutBack'), (4.5, [12, -26, -12]), (4.9, [-4, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (1.2, [0, 0, 5]), (2.2, [0, 0, -5]), (3.2, [0, 0, 3]), (4.9, [0, 0, 0])])
    a.scale('body', [(0, [1.05, 1.03, 1.05]), (0.4, [1.0, 1.08, 1.0], 'easeOutBack'), (1.2, [1, 1, 1]), (4.9, [1, 1, 1])], 'lin')
    return a


def g_bow():
    """BOW..FAINT_LANDS+2 (2.2 s): the grand bow. Wings spread, the right hand sweeps a full circle to his middle, the left out behind, all
    the way down (his three hairs sweeping the ground) and held there; up again as the big one goes over (1.5 s)."""
    a = ghost('g_bow', 2.2, 'hold', [(0, FOLD, None), (0.2, FOLD, None), (0.6, SPREAD, 'easeOutBack'), (1.6, SPREAD, None),
                                     (2.2, FOLD, 'easeInOutSine')], streams=[(0, 5), (0.75, 22), (1.4, 22), (1.8, 5), (2.2, 5)])
    a.rot('arm_r', [(0, [-100, 0, 40]), (0.25, [-160, 0, 40], 'easeOutQuad'), (0.45, [-100, 0, 100], 'easeInOutSine'),
                    (0.7, [-50, -64, 10], 'easeInOutSine'), (1.4, [-50, -64, 10]), (1.8, [-20, 0, 20], 'easeInOutSine'), (2.2, [-14, 0, 12])], 'lin')
    a.rot('arm_l', [(0, [-50, 44, 0]), (0.45, [-30, 0, -70], 'easeInOutSine'), (0.7, [20, 0, -96]), (1.4, [20, 0, -96]),
                    (1.8, [-10, 0, -20], 'easeInOutSine'), (2.2, [-6, 0, -10])], 'lin')
    a.rot('torso', [(0, [-4, 0, 0]), (0.3, [-16, 0, 0], 'easeOutQuad'), (0.75, [74, 0, 0], 'easeInOutSine'), (1.4, [78, 0, 0]),
                    (1.75, [-6, 0, 0], 'easeOutBack'), (2.2, [0, 0, 0])], 'lin')
    a.rot('wisps', [(0, [0, 0, 0]), (0.8, [60, 0, 0]), (1.4, [70, 0, 0]), (1.8, [-30, 0, 0]), (2.2, [0, 0, 0])])
    a.pos('root', [(0, [0, 0, 0]), (0.75, [0, 1.5, 1.5], 'easeInOutSine'), (1.4, [0, 1.5, 1.5]), (1.8, [0, 0, 0]), (2.2, [0, 0, 0])], 'lin')
    return a


def g_glance():
    """(1.0 s) One of them is flat on its back: leaning over to look, a finger to his chin."""
    a = ghost('g_glance', 1.0, 'hold')
    a.rot('torso', [(0, [0, 0, 0]), (0.35, [14, 0, 14], 'easeOutBack'), (1.0, [16, 0, 16])], 'lin')
    a.rot('arm_r', [(0, [-14, 0, 12]), (0.35, [-118, -34, 0], 'easeInOutSine'), (1.0, [-120, -34, 0])], 'lin')
    a.rot('arm_l', [(0, [-6, 0, -10]), (0.35, [-56, 40, 0], 'easeInOutSine'), (1.0, [-56, 40, 0])], 'lin')
    return a


def g_glide():
    """1.2 s loop. Getting about: leaning into it, the arms trailing loose, the tail streaming behind."""
    a = ghost('g_glide', 1.2, True, trail=17, lively=0.8)
    a.rot('torso', [(0, [22, 0, 4]), (0.6, [22, 0, -4]), (1.2, [22, 0, 4])])
    a.rot('arm_r', [(0, [26, 0, 22]), (0.6, [32, 0, 30]), (1.2, [26, 0, 22])])
    a.rot('arm_l', [(0, [32, 0, -30]), (0.6, [26, 0, -22]), (1.2, [32, 0, -30])])
    return a


def g_pat():
    """PAT-2..DEAD-8 (1.8 s): there, there: a hand down on the small one's head (0.75 s)... and right through it. A look at the hand.
    Again (1.4), firmer: right through, to the shoulder; he nearly topples in after it."""
    a = ghost('g_pat', ticks(36), 'hold')
    a.rot('arm_l', [(0, [20, 0, -20]), (0.42, [-128, 0, -6], 'easeOutQuad'), (0.75, [-72, 14, 0], 'easeInQuad'), (0.9, [-34, 14, 0], 'easeOutQuad'), (1.2, [-134, 0, -6], 'easeInOutSine'),
                    (1.425, [-72, 14, 0], 'easeInQuad'), (1.575, [-20, 14, 0], 'easeOutQuad'), (1.8, [-30, 0, -4])], 'lin')
    a.rot('arm_r', [(0, [20, 0, 20]), (0.45, [-40, -34, 0]), (1.425, [-40, -34, 0]), (1.575, [-20, 0, 70], 'easeOutBack'), (1.8, [-20, 0, 50])], 'lin')
    a.rot('torso', [(0, [16, 0, 0]), (0.42, [8, 0, 8]), (0.75, [26, 0, 4], 'easeInQuad'), (0.93, [32, 0, 6]), (1.2, [8, 0, 4]), (1.425, [28, 0, 5], 'easeInQuad'), (1.605, [46, 0, -12], 'easeOutQuad'),
                    (1.8, [20, 0, -4], 'easeInOutSine')], 'lin')
    return a


def g_dead():
    """DEAD-8..FANTASTIC-4 (3.35 s): he brings the hand up before his eyes (0.4), turns it over; "Huh." (0.65); pokes the other hand
    through it (1.1-1.5), out, in; "I am... dead." (1.8) the hands sink; he looks at us."""
    a = ghost('g_dead', ticks(67), 'hold', lively=0.7)
    a.rot('arm_r', [(0, [-30, 0, 4]), (0.4, [-112, -26, 0], 'easeInOutSine'), (0.65, [-112, -10, 0]), (0.9, [-112, -34, 0]), (1.7, [-112, -26, 0]), (2.5, [-20, 0, 10], 'easeInOutSine'), (3.35, [-12, 0, 10])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -50]), (0.6, [-20, 0, -14]), (1.0, [-104, 6, -18], 'easeInOutSine'), (1.16, [-106, 44, 0], 'easeInQuad'), (1.3, [-104, 10, -12]), (1.46, [-106, 48, 0], 'easeInQuad'), (1.7, [-104, 20, -8]),
                    (2.5, [-20, 0, -10], 'easeInOutSine'), (3.35, [-12, 0, -10])], 'lin')
    a.rot('torso', [(0, [20, 0, 4]), (0.4, [10, 0, 0], 'easeInOutSine'), (0.65, [6, 0, 8], 'easeOutBack'), (1.7, [12, 0, 4]), (2.0, [0, 0, 0], 'easeInOutSine'), (2.5, [4, 0, 0]), (3.35, [4, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.8, [1.02, 1.03, 1.02]), (2.6, [1.04, 0.94, 1.04], 'easeInOutSine'), (3.35, [1.04, 0.94, 1.04])], 'lin')
    return a


def g_vain():
    """FANTASTIC-4..SWOOP2 (2.85 s): "...and I STILL..." (0.4) he brightens, swells, smooths his three hairs back; "look FANTASTIC!"
    (1.3) hand on the hip, the other arm thrown up, chin up, wings half out: a pose. A shimmy (1.9-2.5)."""
    half = ([0, 20, 4], [10, 10, 10])
    a = ghost('g_vain', ticks(57), 'hold', [(0, FOLD, None), (1.2, FOLD, None), (1.5, half, 'easeOutBack'), (2.5, half, None), (2.85, FOLD, 'easeInOutSine')], lively=1.4)
    a.scale('body', [(0, [1.04, 0.94, 1.04]), (0.35, [1.0, 1.1, 1.0], 'easeOutBack'), (1.5, [1.06, 1.04, 1.06], 'easeOutBack'), (2.85, [1.02, 1.01, 1.02])], 'lin')
    a.rot('arm_r', [(0, [-12, 0, 10]), (0.4, [-160, -24, 20], 'easeInOutSine'), (0.95, [-172, 10, 70], 'easeInOutSine'), (1.2, [-90, 0, 50]), (1.5, [-20, 0, 152], 'easeOutBack'), (2.5, [-20, 0, 148]), (2.85, [0, 0, 60])], 'lin')
    a.rot('arm_l', [(0, [-12, 0, -10]), (0.5, [-10, 0, -24]), (1.3, [10, 0, -40]), (1.5, [26, 60, -44], 'easeOutBack'), (2.5, [26, 60, -44]), (2.85, [0, 0, -30])], 'lin')
    a.rot('torso', [(0, [4, 0, 0]), (0.35, [-8, 0, 0], 'easeOutBack'), (0.95, [-10, -14, 4]), (1.3, [4, 10, 0]), (1.5, [-12, 18, -8], 'easeOutBack')]
          + [(round(1.9 + 0.1 * i, 3), [-12, 18, -8 + (5 if i % 2 else -3)]) for i in range(6)] + [(2.6, [-10, 14, -6]), (2.85, [6, 0, 0])], 'lin')
    a.rot('hair', [(0, [0, 0, 0]), (0.6, [0, 0, 0]), (0.95, [-12, 0, 0]), (1.2, [0, 0, 0])])
    a.rot('wisps', [(0, [0, 0, 0]), (0.55, [0, 0, 0]), (0.9, [-60, 0, 0], 'easeInOutSine'), (1.2, [14, 0, 0], 'easeOutBack'), (1.4, [0, 0, 0])])
    return a


def g_candle():
    """CANDLE-2..WISH (4.4 s): "A candle?" (0.7) leaning in, a finger at it; "...For ME?" (1.6) the hand to his chest, drawing back;
    "Ohhh" (2.65) both hands to his cheeks, melting; "you shouldn't HAVE!" (3.15) a coy swat at the air."""
    a = ghost('g_candle', ticks(86), 'hold', lively=1.3)
    a.rot('arm_r', [(0, [10, 0, 16]), (0.5, [-84, 0, 8], 'easeOutBack'), (1.3, [-82, 0, 8]), (1.65, [-70, -46, 0], 'easeOutBack'), (2.35, [-70, -46, 0]), (2.65, [-138, -34, 0], 'easeOutBack'), (3.1, [-138, -34, 0]),
                    (3.3, [-110, 0, 20]), (3.5, [-74, 0, 34], 'easeOutBack'), (3.75, [-100, 0, 18]), (4.3, [-80, -30, 0], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [10, 0, -16]), (0.5, [20, 0, -20]), (1.3, [10, 0, -20]), (1.7, [-40, 0, -40]), (2.65, [-138, 34, 0], 'easeOutBack'), (3.3, [-136, 34, 0]), (4.3, [-80, 30, 0], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [12, 0, 0]), (0.5, [26, 0, 6], 'easeOutBack'), (1.3, [24, 0, 6]), (1.65, [-10, 0, -4], 'easeOutBack'), (2.35, [-8, 0, -4]), (2.65, [4, 0, 10], 'easeInOutSine'), (2.95, [4, 0, -8], 'easeInOutSine'),
                    (3.5, [2, 22, -8], 'easeOutBack'), (4.3, [12, 0, 0], 'easeInOutSine')], 'lin')
    return a


def g_wish():
    """WISH..BLOW-8 (0.9 s): the hands clasped under his chin, eyes shut, a little wriggle: a wish."""
    a = ghost('g_wish', ticks(18), 'hold', lively=1.2)
    a.rot('arm_r', [(0, [-80, -30, 0]), (0.25, [-112, -36, 0], 'easeOutBack'), (0.9, [-112, -36, 0])], 'lin')
    a.rot('arm_l', [(0, [-80, 30, 0]), (0.25, [-112, 36, 0], 'easeOutBack'), (0.9, [-112, 36, 0])], 'lin')
    a.rot('torso', [(0, [12, 0, 0]), (0.3, [2, 0, 6], 'easeInOutSine'), (0.5, [2, 0, -6], 'easeInOutSine'), (0.7, [2, 0, 5], 'easeInOutSine'), (0.9, [0, 0, 0])], 'lin')
    return a


def g_blow():
    """BLOW-8..BLOWN+14 (1.45 s): a huge breath in (to 0.4), and he blows it out (0.4-0.9), bending right to it; up again, pleased."""
    a = ghost('g_blow', ticks(29), 'hold')
    a.scale('body', [(0, [1, 1, 1]), (0.38, [1.16, 1.12, 1.16], 'easeInOutSine'), (0.5, [0.96, 0.98, 1.02], 'easeOutQuad'), (0.9, [0.92, 0.94, 0.94]), (1.2, [1, 1, 1], 'easeOutBack')], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.38, [-18, 0, 0], 'easeInOutSine'), (0.5, [26, 0, 0], 'easeOutQuad'), (0.9, [32, 0, 0]), (1.25, [-4, 0, 0], 'easeInOutSine'), (1.45, [-4, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-112, -36, 0]), (0.38, [-40, 0, 40], 'easeInOutSine'), (0.5, [30, 0, 30], 'easeOutQuad'), (0.9, [30, 0, 30]), (1.45, [-10, 0, 14])], 'lin')
    a.rot('arm_l', [(0, [-112, 36, 0]), (0.38, [-40, 0, -40], 'easeInOutSine'), (0.5, [30, 0, -30], 'easeOutQuad'), (0.9, [30, 0, -30]), (1.45, [-10, 0, -14])], 'lin')
    return a


def g_proud():
    """BLOWN+14..CFAINT+10 (1.3 s): dusting his hands off: clap, clap; hands on his hips, a job well done."""
    a = ghost('g_proud', ticks(26), 'hold')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-10, 0, 14 * s]), (0.2, [-84 + 12 * s, -34 * s, 0], 'easeInOutSine'), (0.32, [-84 - 12 * s, -34 * s, 0]), (0.44, [-84 + 12 * s, -34 * s, 0]), (0.56, [-84 - 12 * s, -34 * s, 0]),
                    (0.85, [26, -60 * s, 44 * s], 'easeOutBack'), (1.3, [26, -60 * s, 44 * s])], 'lin')
    a.rot('torso', [(0, [-4, 0, 0]), (0.3, [6, 0, 0]), (0.85, [-10, 0, 0], 'easeOutBack'), (1.3, [-8, 0, 0])], 'lin')
    return a


def g_aside():
    """EFFECT..SPOT (3.5 s): "It happens." (0.28) a shrug, palms up; "I have that effect on people." (1.2) brushing the dust off his
    shoulder, leaning in to us on an elbow in mid-air, and the wink (2.65: the face) with a finger-gun."""
    a = ghost('g_aside', ticks(70), 'hold')
    a.rot('arm_r', [(0, [-120, -34, 0]), (0.3, [-40, 0, 64], 'easeOutBack'), (0.9, [-40, 0, 60]),
                    (1.2, [-112, 50, 0], 'easeInOutSine'), (1.35, [-104, 56, 0]), (1.5, [-112, 50, 0]), (1.65, [-104, 56, 0]),
                    (1.9, [-60, 0, 50], 'easeOutQuad'), (2.45, [-60, 0, 30]), (2.65, [-92, -14, 6], 'easeOutBack'), (2.78, [-108, -14, 6], 'easeOutQuad'), (2.95, [-90, -14, 6]),
                    (3.5, [-30, 0, 14], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-56, 40, 0]), (0.3, [-40, 0, -64], 'easeOutBack'), (0.9, [-40, 0, -60]), (1.2, [10, 40, -40], 'easeInOutSine'), (3.5, [10, 40, -36])], 'lin')
    a.pos('torso', [(0, [0, 0, 0]), (0.3, [0, 1.2, 0], 'easeOutBack'), (0.9, [0, 1.0, 0]), (1.15, [0, 0, 0], 'easeInOutSine'), (3.5, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [14, 0, 14]), (0.3, [-6, 0, -8], 'easeOutBack'), (0.9, [-4, 0, -6]), (1.2, [-2, 16, 6]), (1.8, [-8, -6, -4]),
                    (2.45, [10, 0, 8], 'easeInOutSine'), (2.65, [6, 0, -10], 'easeOutBack'), (2.95, [4, 0, -10]), (3.5, [-4, 0, -4])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (1.2, [0, 0, 0]), (1.9, [0, 0, 8], 'easeInOutSine'), (3.0, [0, 0, 8]), (3.5, [0, 0, 0])], 'lin')
    return a


def g_spot():
    """SPOT..STRUT (1.2 s): the glint. A double take over his shoulder (0.12 a glance, back; 0.42 the look), a finger up: "Oh?", both
    hands to his mouth: for ME?"""
    a = ghost('g_spot', ticks(24), 'hold')
    a.rot('torso', [(0, [-4, 0, -4]), (0.12, [-4, 30, 0], 'easeOutQuad'), (0.25, [-4, 0, 0], 'easeInQuad'), (0.42, [-12, 50, 0], 'easeOutBack'), (0.7, [-4, 10, 0]), (1.2, [4, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-30, 0, 14]), (0.42, [-156, -10, 16], 'easeOutBack'), (0.75, [-150, -10, 16]), (0.95, [-126, -36, 0], 'easeInOutSine'), (1.2, [-126, -36, 0])], 'lin')
    a.rot('arm_l', [(0, [10, 40, -36]), (0.42, [-30, 0, -50], 'easeOutBack'), (0.75, [-30, 0, -40]), (0.95, [-126, 36, 0], 'easeInOutSine'), (1.2, [-126, 36, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.42, [0, 3.0, 0], 'easeOutBack'), (0.8, [0, 1, 0]), (1.2, [0, 0, 0])], 'lin')
    return a


def g_beckon():
    """STRUT+24..READ (1.9 s): at the altar: up with the sleeves he hasn't got; one finger: come to papa (0.5 = TAKE: its ghost comes
    up); drawing it up out of there with both hands like a snake charmer, and round with it."""
    a = ghost('g_beckon', ticks(38), 'hold')
    a.rot('arm_r', [(0, [-60, 0, 10]), (0.2, [-96, 0, 4], 'easeOutQuad'), (0.32, [-112, 0, 4]), (0.42, [-94, 0, 4]), (0.52, [-114, 0, 4]), (1.2, [-130, 0, 14], 'easeInOutSine'), (1.5, [-96, 0, 26]), (1.9, [-92, 0, 24])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -14]), (0.4, [-20, 20, -14]), (0.65, [-86, 0, -14], 'easeInOutSine'), (1.2, [-130, 0, -14], 'easeInOutSine'), (1.5, [-96, 0, -26]), (1.9, [-92, 0, -24])], 'lin')
    a.rot('torso', [(0, [18, 0, 0]), (0.5, [22, 0, 0]), (1.2, [-6, 0, 0], 'easeInOutSine'), (1.9, [0, 0, 0])], 'lin')
    return a


def g_read():
    """READ..WITHOUT-2 (2.6 s): it hangs in front of him, upside down. He leans over sideways to read it, further, further (to 0.75);
    a flick of one finger (0.9 = FLICK): it spins right side up; he straightens, hands behind his back; leaning in, in, in... stops."""
    a = ghost('g_read', ticks(52), 'hold')
    a.rot('torso', [(0, [0, 0, 0]), (0.4, [8, 0, 26], 'easeInOutSine'), (0.72, [10, 0, 46], 'easeInOutSine'), (0.9, [4, 0, 10], 'easeInOutSine'), (1.1, [-4, 0, 0], 'easeOutBack'), (1.5, [8, 0, 0], 'easeInOutSine'),
                    (2.1, [22, 0, 0], 'easeInOutSine'), (2.6, [26, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-92, 0, 24]), (0.4, [-30, 0, 30]), (0.75, [-76, 0, 6], 'easeInOutSine'), (0.9, [-104, -16, 0], 'easeOutBack'), (1.15, [-96, -10, 4]), (1.5, [30, 30, 10], 'easeInOutSine'), (2.6, [30, 30, 10])], 'lin')
    a.rot('arm_l', [(0, [-92, 0, -24]), (0.4, [-20, 0, -24]), (1.5, [30, -30, -10], 'easeInOutSine'), (2.6, [30, -30, -10])], 'lin')
    return a


def g_outrage():
    """WITHOUT-2..CHASE (3.2 s; "The FINALE?!" 0.6, "...Without ME?!" from 1.7 = SCREAM_AT): a jolt back, the hand to his heart,
    staggering, looking at us, at it, at us; then he blows: both fists to the sky, swollen to twice himself, wings flung open."""
    s0 = 1.7
    a = ghost('g_outrage', ticks(64), 'hold', [(0, FOLD, None), (s0, FOLD, None), (s0 + 0.2, SPREAD, 'easeOutBack'), (2.8, SPREAD, None),
                                               (3.2, FOLD, 'easeInOutSine')], lively=1.6)
    a.rot('torso', [(0, [26, 0, 0]), (0.1, [30, 0, 0]), (0.3, [-24, 0, 6], 'easeOutBack'), (0.7, [-18, 0, 8]), (1.0, [-10, 16, -4], 'easeInOutSine'), (1.25, [-6, -16, 4], 'easeInOutSine'),
                    (s0 - 0.05, [30, 0, 0], 'easeInOutSine'), (s0 + 0.1, [-32, 0, 0], 'easeOutExpo')] + shake(s0 + 0.2, 2.85, [-30, 0, 0], [0, 0, 5]) + [(3.2, [-6, 0, 0])], 'lin')
    a.rot('arm_l', [(0, [30, 0, -16]), (0.3, [-70, 48, 0], 'easeOutBack'), (1.3, [-70, 48, 0]), (s0 - 0.05, [-20, 0, -24], 'easeInOutSine'), (s0 + 0.1, [-170, 0, -36], 'easeOutBack')]
          + shake(s0 + 0.2, 2.85, [-170, 0, -36], [0, 0, 8]) + [(3.2, [-40, 0, -30])], 'lin')
    a.rot('arm_r', [(0, [30, 0, 16]), (0.3, [-120, 0, 60], 'easeOutBack'), (0.9, [-110, 0, 54]), (1.1, [-88, 0, 10], 'easeInOutSine'), (1.3, [-96, 0, 10]), (s0 - 0.05, [-20, -20, 10], 'easeInOutSine'),
                    (s0 + 0.1, [-170, 0, 36], 'easeOutBack')] + shake(s0 + 0.2, 2.85, [-170, 0, 36], [0, 0, 8]) + [(3.2, [-40, 0, 30])], 'lin')
    a.scale('root', [(0, [1, 1, 1]), (0.3, [0.92, 1.12, 0.92], 'easeOutBack'), (1.2, [1, 1, 1]), (s0 - 0.05, [1.14, 0.8, 1.14], 'easeInOutSine'), (s0 + 0.12, [1.24, 1.36, 1.24], 'easeOutBack')]
            + [(round(s0 + 0.22 + 0.07 * i, 3), [1.26, 1.32, 1.26] if i % 2 else [1.2, 1.38, 1.2]) for i in range(12)] + [(2.9, [1.2, 1.3, 1.2]), (3.2, [1, 1, 1], 'easeInOutSine')], 'lin')
    a.rot('wisps', [(0, [0, 0, 0]), (0.3, [0, 0, 34]), (0.5, [0, 0, -24]), (0.7, [0, 0, 0]), (s0, [0, 0, 0])] + wave(s0 + 0.05, 2.9, 0.08, [0, 0, 34], [0, 0, -34]) + [(3.2, [0, 0, 0])], 'lin')
    return a


def g_rush():
    """0.6 s loop. After them: flat out, both arms reaching ahead."""
    a = ghost('g_rush', 0.6, True, trail=24, lively=0.8)
    a.rot('torso', [(0, [40, 0, 3]), (0.3, [40, 0, -3]), (0.6, [40, 0, 3])])
    a.rot('arm_r', [(0, [-160, 0, 8]), (0.3, [-150, 0, 14]), (0.6, [-160, 0, 8])])
    a.rot('arm_l', [(0, [-150, 0, -14]), (0.3, [-160, 0, -8]), (0.6, [-150, 0, -14])])
    return a


def g_call():
    """AUTOGRAPHS..DEFLATE (5.95 s): "Wait!" (0.36) a hand shot out after them; "Come back!" (1.0) beckoning with both arms;
    "AUTOGRAPHS..." (2.06) signing one in the air with a flourish, "...are FREE today!" (2.9) arms wide. Nobody (4.15). He holds it:
    then signs it anyway, smaller; the pen hand stays up."""
    a = ghost('g_call', ticks(119), 'hold', lively=1.3)
    a.rot('arm_r', [(0, [-150, 0, 14]), (0.36, [-96, 0, 2], 'easeOutBack'), (0.85, [-94, 0, 6]),
                    (1.05, [-110, 0, 22]), (1.2, [-60, 0, 22]), (1.35, [-110, 0, 22]), (1.5, [-60, 0, 22]), (1.75, [-100, 0, 22]),
                    (2.06, [-108, -30, 0], 'easeInOutSine'), (2.2, [-92, 4, 0]), (2.32, [-110, 8, 0]), (2.44, [-94, 14, 0]), (2.56, [-108, 20, 0]), (2.72, [-84, 40, 20], 'easeOutQuad'),
                    (2.95, [-44, 0, 96], 'easeOutBack'), (4.3, [-44, 0, 90]), (4.75, [-100, -20, 0], 'easeInOutSine'), (4.9, [-94, -6, 0]), (5.02, [-102, 0, 0]), (5.14, [-95, 6, 0]), (5.4, [-98, 8, 0]), (5.95, [-92, 8, 4])], 'lin')
    a.rot('arm_l', [(0, [-150, 0, -14]), (0.36, [-20, 0, -40], 'easeOutQuad'), (0.85, [-20, 0, -40]), (1.05, [-110, 0, -22]), (1.2, [-60, 0, -22]), (1.35, [-110, 0, -22]), (1.5, [-60, 0, -22]), (1.75, [-90, 10, -10]),
                    (2.06, [-84, 34, 0], 'easeInOutSine'), (2.72, [-84, 34, 0]), (2.95, [-44, 0, -96], 'easeOutBack'), (4.3, [-44, 0, -90]), (4.75, [-84, 34, 0], 'easeInOutSine'), (5.95, [-78, 34, 0])], 'lin')
    a.rot('torso', [(0, [30, 0, 0]), (0.36, [16, 10, 0], 'easeOutBack'), (0.85, [14, 8, 0]), (1.05, [4, 0, 0]), (1.2, [16, 0, 0]), (1.35, [4, 0, 0]), (1.5, [16, 0, 0]), (2.06, [6, 0, 0]), (2.72, [6, -10, 0]),
                    (2.95, [-12, 0, 0], 'easeOutBack'), (4.3, [-8, 0, 0]), (4.75, [6, 0, 0], 'easeInOutSine'), (5.95, [8, 0, 0])], 'lin')
    return a


def g_slump():
    """DEFLATE..PERK (1.3 s): nobody. The pen hand drops, the shoulders after it, the wings; he sinks an inch in the air."""
    a = ghost('g_slump', 1.3, 'hold', [(0, FOLD, None), (1.3, DROOP, 'easeInOutSine')], lively=0.5)
    a.rot('arm_r', [(0, [-92, 8, 4]), (0.4, [8, 0, 6], 'easeInQuad'), (0.6, [-4, 0, 4]), (1.3, [0, 0, 4])], 'lin')
    a.rot('arm_l', [(0, [-78, 34, 0]), (0.5, [8, 0, -6], 'easeInQuad'), (0.7, [-4, 0, -4]), (1.3, [0, 0, -4])], 'lin')
    a.rot('torso', [(0, [8, 0, 0]), (0.6, [26, 0, 0], 'easeInOutSine'), (1.3, [28, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.8, [0, -3.5, 0], 'easeInOutSine'), (1.3, [0, -3.5, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.6, [1.08, 0.9, 1.08], 'easeInOutSine'), (1.3, [1.08, 0.9, 1.08])], 'lin')
    return a


def g_perk():
    """PERK..SWOOP3 (0.6 s): somebody's still here: up with a start, the head round, a hand to his ear."""
    a = ghost('g_perk', ticks(12), 'hold', [(0, DROOP, None), (0.25, SPREAD, 'easeOutBack'), (0.6, FOLD, None)], lively=1.4)
    a.scale('body', [(0, [1.08, 0.9, 1.08]), (0.15, [0.92, 1.16, 0.92], 'easeOutBack'), (0.35, [1, 1, 1])], 'lin')
    a.pos('root', [(0, [0, -3.5, 0]), (0.15, [0, 2, 0], 'easeOutBack'), (0.4, [0, 0, 0]), (0.6, [0, -2, 0])], 'lin')
    a.rot('torso', [(0, [28, 0, 0]), (0.15, [-12, 0, 0], 'easeOutBack'), (0.6, [10, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 4]), (0.15, [-30, 0, 60], 'easeOutBack'), (0.6, [-150, 0, 10], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [0, 0, -4]), (0.15, [-30, 0, -60], 'easeOutBack'), (0.6, [-150, 0, -10], 'easeInOutSine')], 'lin')
    return a


# upside down: the rig turned over about its feet, lifted (px) so his face is level with the one sitting before him
# (OfrendaBlocking.HANG_LIFT: keep in step)
HANG = 25


def g_hang():
    """SWOOP3+12..UPRIGHT (5.65 s): down into the picture head first, nose to nose with the big one. "You STAYED!" (1.4) both hands to
    his cheeks, overcome; "A TRUE fan." (2.45) a hand to his heart, a tear in the voice; then they look at each other (3.6-4.6): a
    slow tip of the head, a tiny wave; it goes over; he peers "up" after it."""
    a = ghost('g_hang', ticks(113), 'hold', trail=-3, lively=1.2)
    a.pos('root', [(0, [0, HANG, 0]), (0.95, [0, HANG, 0]), (1.1, [0, HANG - 1.5, 0]), (1.3, [0, HANG, 0]), (5.65, [0, HANG, 0])], 'lin')
    a.rot('root', [(0, [0, 0, 180]), (1.1, [0, 0, 180]), (3.4, [0, 0, 180]), (4.1, [0, 0, 192], 'easeInOutSine'), (4.7, [0, 0, 180]), (5.65, [0, 0, 180])], 'lin')
    a.rot('arm_r', [(0, [-20, 0, 20]), (1.2, [-20, 0, 20]), (1.45, [-138, -30, 0], 'easeOutBack'), (2.2, [-138, -30, 0]), (2.45, [-66, -46, 0], 'easeInOutSine'), (3.3, [-66, -46, 0]),
                    (3.7, [-110, 0, 20], 'easeInOutSine'), (3.82, [-110, 0, 34]), (3.94, [-110, 0, 16]), (4.06, [-110, 0, 34]), (4.18, [-110, 0, 20]), (4.7, [-104, 0, 24]), (5.1, [-30, 0, 20], 'easeInOutSine'), (5.65, [-20, 0, 16])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -20]), (1.2, [-20, 0, -20]), (1.45, [-138, 30, 0], 'easeOutBack'), (2.2, [-138, 30, 0]), (2.6, [-30, 0, -30], 'easeInOutSine'), (5.65, [-20, 0, -16])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (1.45, [-8, 0, 6], 'easeOutBack'), (1.8, [-6, 0, -6]), (2.45, [4, 0, 0]), (4.7, [4, 0, 0]), (5.0, [22, 0, 0], 'easeInOutSine'), (5.65, [24, 0, 0])], 'lin')
    return a


def g_unflip():
    """UPRIGHT (0.6 s): the right way up again: a lazy roll in the air."""
    a = ghost('g_unflip', ticks(12), 'hold', streams=[(0, -3), (0.3, 14), (0.6, 5)])
    a.rot('root', [(0, [0, 0, 180]), (0.6, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.pos('root', [(0, [0, HANG, 0]), (0.6, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('arm_r', [(0, [-20, 0, 16]), (0.3, [0, 0, 70]), (0.6, [-10, 0, 12])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -16]), (0.3, [0, 0, -70]), (0.6, [-10, 0, -12])], 'lin')
    a.rot('torso', [(0, [24, 0, 0]), (0.6, [0, 0, 0])], 'lin')
    return a


def g_time():
    """TIME-4..LOOKUP (1.7 s): the wrist snapped up before his eyes: there is no watch; he taps it; holds it to his ear."""
    a = ghost('g_time', ticks(34), 'hold')
    a.rot('arm_l', [(0, [-10, 0, -12]), (0.2, [-96, 46, 0], 'easeOutBack'), (0.95, [-96, 46, 0]), (1.2, [-140, 30, -10], 'easeInOutSine'), (1.7, [-142, 30, -10])], 'lin')
    a.rot('arm_r', [(0, [-10, 0, 12]), (0.4, [-96, -34, 6], 'easeInOutSine'), (0.55, [-90, -44, 0]), (0.67, [-100, -34, 6]), (0.79, [-90, -44, 0]), (0.95, [-90, -30, 6]), (1.7, [-20, 0, 12], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.2, [14, 0, 6], 'easeOutBack'), (0.95, [16, 0, 6]), (1.25, [4, 0, -14], 'easeInOutSine'), (1.7, [4, 0, -14])], 'lin')
    return a


def g_lookup():
    """LOOKUP..BLANK (2.8 s): slowly up at the sky; the arm still crooked at his ear sinks."""
    a = ghost('g_lookup', ticks(56), 'hold', lively=0.5)
    a.rot('torso', [(0, [4, 0, -14]), (0.8, [-32, 0, 0], 'easeInOutSine'), (2.3, [-34, 0, 2]), (2.8, [-20, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-142, 30, -10]), (1.0, [-10, 0, -10], 'easeInOutSine'), (2.8, [0, 0, -6])], 'lin')
    a.rot('arm_r', [(0, [-20, 0, 12]), (2.8, [0, 0, 6])], 'lin')
    return a


def g_blank():
    """BLANK..LATE-2 (1.1 s): back down to us. Nothing moves, not even the tail."""
    a = ghost('g_blank', ticks(22), 'hold', lively=0.08)
    a.rot('torso', [(0, [-20, 0, 0]), (0.35, [0, 0, 0], 'easeOutQuad'), (1.1, [0, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 6])], 'lin')
    a.rot('arm_l', [(0, [0, 0, -6])], 'lin')
    return a


def g_fret():
    """LATE-2..KEYS (3.35 s): "AY!" (0.55) bolt upright, hands clapped to his head, hair on end; "DIOS MÍO!" the whole of him shaking;
    "I'm going to be LATE!!" (2.0) hands down his face, round in a panicked circle."""
    a = ghost('g_fret', ticks(67), 'hold', [(0, DROOP, None), (0.5, DROOP, None), (0.62, SPREAD, 'easeOutBack'), (1.6, SPREAD, None), (2.0, FOLD, None), (3.35, FOLD, None)], lively=2.6)
    a.scale('root', [(0, [1, 1, 1]), (0.45, [1.06, 0.86, 1.06], 'easeInOutSine'), (0.6, [0.86, 1.28, 0.86], 'easeOutBack')] + [(round(0.7 + 0.07 * i, 3), [0.9, 1.2, 0.9] if i % 2 else [0.87, 1.25, 0.87]) for i in range(14)]
            + [(1.9, [1, 1, 1]), (3.35, [1, 1, 1])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [0, 0, 6 * s]), (0.45, [-30, 0, 20 * s]), (0.62, [-166, -16 * s, 22 * s], 'easeOutBack')] + shake(0.72, 1.6, [-166, -16 * s, 22 * s], [3, 0, 4])
              + [(2.0, [-136, -28 * s, 0], 'easeInOutSine'), (2.6, [-112, -34 * s, 0], 'easeInOutSine'), (3.0, [-60, 0, 40 * s]), (3.35, [-40, -20 * s, 10 * s])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.45, [12, 0, 0]), (0.62, [-14, 0, 0], 'easeOutBack')] + shake(0.72, 1.6, [-12, 0, 0], [0, 0, 5]) + [(2.0, [4, 0, 0]), (3.35, [10, 0, 0])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (1.9, [0, 0, 0]), (2.15, [0, 24, 0], 'easeInOutSine'), (2.4, [0, -24, 0], 'easeInOutSine'), (2.65, [0, 24, 0], 'easeInOutSine'), (2.9, [0, -18, 0], 'easeInOutSine'), (3.35, [0, 0, 0])], 'lin')
    a.rot('wisps', [(0, [0, 0, 0]), (0.55, [0, 0, 0])] + wave(0.62, 3.2, 0.08, [-10, 0, 26], [10, 0, -26]) + [(3.35, [0, 0, 0])], 'lin')
    return a


def g_pockets():
    """KEYS..REMEMBER (2.9 s): patting himself down for the keys (he is a potato, dead: no pockets): chest and hips in time with "the
    keys, the KEYS" (0.3, 0.9 s; his hands go in and out of him), under a wing (1.3), "WHERE are the keys?!" (1.5) both hands right
    inside himself, rummaging about (1.6-2.3), and out again, empty, palms up."""
    under = ([0, 20, 10], [30, 50, 60])
    a = ghost('g_pockets', ticks(58), 'hold', [(0, FOLD, None), (1.0, FOLD, None), (1.15, under, 'easeOutBack'), (1.45, FOLD, None), (2.9, FOLD, None)], lively=2.2)
    a.rot('arm_r', [(0, [-40, -20, 10]), (0.2, [-20, -40, 4], 'easeOutQuad'), (0.32, [-50, -20, 12]), (0.5, [-64, -50, 0], 'easeOutQuad'), (0.62, [-40, -20, 12]), (0.9, [-20, -40, 4], 'easeOutQuad'),
                    (1.15, [-150, 30, 40], 'easeOutBack'), (1.4, [-150, 30, 40])] + [(round(1.6 + 0.1 * i, 3), [-50 + (14 if i % 2 else -6), -56, 0]) for i in range(8)] + [(2.5, [-44, 0, 66], 'easeOutBack'), (2.9, [-44, 0, 62])], 'lin')
    a.rot('arm_l', [(0, [-40, 20, -10]), (0.2, [-50, 20, -12]), (0.32, [-20, 40, -4], 'easeOutQuad'), (0.5, [-40, 20, -12]), (0.75, [-64, 50, 0], 'easeOutQuad'), (1.0, [-20, 10, -14]), (1.4, [-30, 10, -14])]
          + [(round(1.6 + 0.1 * i, 3), [-50 + (-6 if i % 2 else 14), 56, 0]) for i in range(8)] + [(2.5, [-44, 0, -66], 'easeOutBack'), (2.9, [-44, 0, -62])], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.3, [16, 14, 0]), (0.6, [14, -14, 0]), (0.9, [16, 10, 0]), (1.2, [10, -40, 12], 'easeInOutSine'), (1.45, [12, -10, 0]), (1.7, [30, 0, 6]), (1.95, [32, 0, -6]), (2.25, [30, 0, 6]),
                    (2.5, [-4, 0, 0], 'easeOutBack'), (2.9, [-2, 0, 0])], 'lin')
    a.rot('wisps', wave(0, 2.4, 0.1, [0, 0, 18], [0, 0, -18]) + [(2.9, [0, 0, 0])], 'lin')
    a.curved = False
    return a


def g_remember():
    """REMEMBER..GENEROUS (4.2 s): a finger up: he knows where they... (0.2). Stops. The finger curls slowly down (0.7-1.6). "Ah."
    (1.8) the hand to the back of his head; "Right." (2.9) it all goes out of him."""
    a = ghost('g_remember', ticks(84), 'hold', [(0, FOLD, None), (2.8, FOLD, None), (3.6, DROOP, 'easeInOutSine'), (4.2, DROOP, None)], lively=0.6)
    a.rot('arm_r', [(0, [-44, 0, 62]), (0.2, [-160, 0, 12], 'easeOutBack'), (0.7, [-158, 0, 12]), (1.6, [-112, 0, 10], 'easeInOutSine'), (1.95, [-164, 10, 60], 'easeInOutSine'), (2.2, [-160, 10, 66]), (2.45, [-166, 10, 58]),
                    (2.8, [-160, 10, 62]), (3.4, [-6, 0, 8], 'easeInOutSine'), (4.2, [0, 0, 6])], 'lin')
    a.rot('arm_l', [(0, [-44, 0, -62]), (0.3, [-10, 0, -14], 'easeInOutSine'), (4.2, [0, 0, -6])], 'lin')
    a.rot('torso', [(0, [-2, 0, 0]), (0.2, [-10, 0, 0], 'easeOutBack'), (0.7, [-8, 0, 0]), (1.6, [4, 0, 0], 'easeInOutSine'), (1.95, [6, 0, -10], 'easeInOutSine'), (2.8, [6, 0, -8]), (3.4, [18, 0, 0], 'easeInOutSine'), (4.2, [18, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.2, [1, 1.08, 1], 'easeOutBack'), (1.6, [1, 1, 1]), (2.7, [1.02, 1.03, 1.02]), (3.5, [1.07, 0.91, 1.07], 'easeInOutSine'), (4.2, [1.06, 0.92, 1.06])], 'lin')
    return a


def g_generous():
    """GENEROUS..CORNER (3.6 s): "So generous of me." (0.3) a hand on his heart, chin up, moved by himself; "...so STUPID." (1.7) the hand
    over his face, dragged down it."""
    a = ghost('g_generous', ticks(72), 'hold', [(0, DROOP, None), (0.5, FOLD, 'easeInOutSine'), (1.6, FOLD, None), (2.2, DROOP, 'easeInOutSine'), (3.6, DROOP, None)], lively=0.7)
    a.rot('arm_r', [(0, [0, 0, 6]), (0.4, [-68, -46, 0], 'easeOutBack'), (1.5, [-68, -46, 0]), (1.72, [-146, -38, 0], 'easeOutBack'), (2.1, [-146, -38, 0]), (2.9, [-112, -36, 0], 'easeInOutSine'), (3.6, [-6, 0, 8], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [0, 0, -6]), (0.5, [-20, 0, -40], 'easeInOutSine'), (1.5, [-20, 0, -44]), (1.8, [0, 0, -6], 'easeInOutSine'), (3.6, [0, 0, -6])], 'lin')
    a.rot('torso', [(0, [18, 0, 0]), (0.4, [-12, 0, 5], 'easeOutBack'), (1.5, [-12, 0, 6]), (1.72, [22, 0, 0], 'easeOutBack'), (2.1, [20, 0, 0]), (2.3, [20, 0, 5]), (2.5, [20, 0, -5]), (2.7, [20, 0, 4]), (2.9, [20, 0, 0]), (3.6, [14, 0, 0])], 'lin')
    return a


def g_walk():
    """1.6 s loop. On his way, the spring gone out of him: slumped, the arms dangling, a slow sway."""
    a = ghost('g_walk', 1.6, True, [(0, DROOP, None), (1.6, DROOP, None)], trail=13, lively=0.8)
    a.rot('torso', [(0, [18, 0, 4]), (0.8, [18, 0, -4]), (1.6, [18, 0, 4])])
    a.rot('arm_r', [(0, [14, 0, 6]), (0.8, [20, 0, 10]), (1.6, [14, 0, 6])])
    a.rot('arm_l', [(0, [20, 0, -10]), (0.8, [14, 0, -6]), (1.6, [20, 0, -10])])
    a.pos('root', [(0, [0, -1, 0]), (0.8, [0, 0.4, 0]), (1.6, [0, -1, 0])])
    return a


def g_stand():
    """3.0 s loop. Hanging in the air, easy."""
    a = ghost('g_stand', 3.0, True, [(0, DROOP, None), (3.0, DROOP, None)])
    a.rot('root', [(0, [0, 0, 2]), (1.5, [0, 0, -2]), (3.0, [0, 0, 2])])
    a.rot('arm_r', [(0, [-6, 0, 8]), (1.5, [-2, 0, 10]), (3.0, [-6, 0, 8])])
    a.rot('arm_l', [(0, [-6, 0, -8]), (1.5, [-2, 0, -10]), (3.0, [-6, 0, -8])])
    return a


def g_sigh():
    """VAN_LOOK..WALK (2.0 s): the old van. A long look; a big breath in, and a sigh out that deflates him."""
    a = ghost('g_sigh', 2.0, 'hold', [(0, DROOP, None), (0.9, ([0, 66, -44], [56, 56, 56]), 'easeInOutSine'), (2.0, DROOP, 'easeInOutSine')], lively=0.6)
    a.scale('body', [(0, [1, 1, 1]), (0.8, [1.06, 1.1, 1.06], 'easeInOutSine'), (1.0, [1.06, 1.1, 1.06]), (1.7, [1.1, 0.86, 1.1], 'easeInOutSine'), (2.0, [1.08, 0.9, 1.08])], 'lin')
    a.rot('torso', [(0, [4, 0, 0]), (0.8, [-10, 0, 0], 'easeInOutSine'), (1.0, [-10, 0, 0]), (1.7, [24, 0, 0], 'easeInOutSine'), (2.0, [22, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-6, 0, 8]), (0.9, [-4, 0, 14]), (1.7, [2, 0, 4]), (2.0, [2, 0, 4])], 'lin')
    a.rot('arm_l', [(0, [-6, 0, -8]), (0.9, [-4, 0, -14]), (1.7, [2, 0, -4]), (2.0, [2, 0, -4])], 'lin')
    return a


def g_door():
    """DOOR_OPEN - 6 .. CLIMB (0.9 s): at the driver's door. Reaches for the handle (0.3, the door swings out), pulls it wide and leans
    back from it, then a little flourish of the left hand: after me."""
    a = ghost('g_door', ticks(18), 'hold', [(0, DROOP, None), (0.5, FOLD, 'easeInOutSine'), (0.9, FOLD, None)], lively=0.6)
    a.rot('arm_r', [(0, [-6, 0, 8]), (0.28, [-78, -12, 14], 'easeOutQuad'), (0.34, [-80, -12, 14]), (0.6, [-52, 18, 46], 'easeOutBack'), (0.9, [-40, 14, 40])], 'lin')
    a.rot('arm_l', [(0, [-6, 0, -8]), (0.3, [-10, 0, -14]), (0.6, [-12, 0, -16]), (0.78, [-70, 24, -34], 'easeOutBack'), (0.9, [-64, 20, -30])], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.28, [18, -8, 0], 'easeOutQuad'), (0.6, [-8, 10, 0], 'easeOutBack'), (0.9, [-4, 6, 0])], 'lin')
    return a


def g_climb():
    """CLIMB .. BOARD (0.9 s): in behind the wheel, as he climbs in in the fight (enter_car): ducks into the doorway, both hands out
    for the wheel, wings tucked small under the roof, drops onto the seat (0.6) with a bounce and settles into g_drive's slump."""
    tucked = ([-24, 82, -62], [84, 84, 84])
    a = ghost('g_climb', ticks(18), 'hold', [(0, FOLD, None), (0.5, tucked, 'easeInOutSine'), (0.9, tucked, None)], trail=-10, lively=0.4)
    for side in ('r', 'l'):
        a.scale('wing_' + side, [(0, [1, 1, 1]), (0.5, [0.5, 0.5, 0.5], 'easeInOutSine'), (0.9, [0.5, 0.5, 0.5])], 'lin')
    a.rot('torso', [(0, [-4, 6, 0]), (0.25, [34, 0, 0], 'easeOutQuad'), (0.6, [24, 0, 0], 'easeInOutSine'), (0.75, [12, 0, 0], 'easeOutBack'), (0.9, [16, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-40, 14, 40]), (0.3, [-96, -10, 10], 'easeOutQuad'), (0.6, [-70, -16, 0], 'easeInOutSine'), (0.9, [-64, -16, 0])], 'lin')
    a.rot('arm_l', [(0, [-64, 20, -30]), (0.3, [-96, 10, -10], 'easeOutQuad'), (0.6, [-70, 16, 0], 'easeInOutSine'), (0.9, [-64, 16, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.3, [0, -2.5, 0], 'easeOutQuad'), (0.6, [0, 1, 0], 'easeInOutSine'), (0.75, [0, -1, 0], 'easeInQuad'), (0.9, [0, 0, 0], 'easeOutBack')], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.3, [1.04, 0.95, 1.04]), (0.66, [1, 1.02, 1]), (0.76, [1.1, 0.88, 1.1], 'easeInQuad'), (0.9, [1.05, 0.94, 1.05], 'easeOutBack')], 'lin')
    return a


def g_drive():
    """3.0 s loop. At the wheel of the old van, slumped: both hands on the wheel, the wings tucked small, the tail in the footwell."""
    tucked = ([-24, 82, -62], [84, 84, 84])
    a = ghost('g_drive', 3.0, True, [(0, tucked, None), (3.0, tucked, None)], trail=-16, lively=0.3)
    for side in ('r', 'l'):     # folded small down his back: under the van's roof
        a.scale('wing_' + side, [(0, [0.5, 0.5, 0.5])], 'lin')
    a.rot('arm_r', [(0, [-64, -16, 0]), (1.5, [-60, -16, 0]), (3.0, [-64, -16, 0])])
    a.rot('arm_l', [(0, [-64, 16, 0]), (1.5, [-60, 16, 0]), (3.0, [-64, 16, 0])])
    a.rot('torso', [(0, [16, 0, 0]), (1.5, [20, 0, 2]), (3.0, [16, 0, 0])])
    a.scale('body', [(0, [1.05, 0.94, 1.05]), (1.5, [1.08, 0.91, 1.08]), (3.0, [1.05, 0.94, 1.05])])
    return a


# ===================================================================== Act II: at the wheel (finale/Road; OfrendaBlocking G_CLIP)

TUCKED = ([-24, 82, -62], [84, 84, 84])
ALIVE_LEN = 12.0                                 # GB.live_on: how long a held seat clip runs on, idling
WHEEL_R, WHEEL_L = [-64, -16, 0], [-64, 16, 0]


def seat(name, length, lively=0.3):
    """A clip in the driver's seat: the wings tucked small under the roof (g_drive's), the tail in the footwell; the hands on the
    wheel and the slump unless the keys say otherwise."""
    a = ghost(name, length, 'hold', [(0, TUCKED, None), (length, TUCKED, None)], trail=-16, lively=lively)
    a.alive = 1.0
    # (2026-12-18, run in game) folded at half size they still came out through the roof of his van (his size since Act II): gone
    # (and every feather: GeckoLib still drew wing_r2..4 under a wing scaled to 0)
    for side in ('r', 'l'):
        for j in ('', '2', '3', '4'):
            a.scale('wing_' + side + j, [(0, [0, 0, 0])], 'lin')
    # (2026-12-18, the user: Act II "awful") he is all head: leaning his torso forward tips his face to the floor, and in the
    # windscreen shots we saw the top of his head ("...Show off.", the ectoplasm, the ride): his forward leans at the wheel halved
    rot = a.rot

    def upright(bone, keys, *rest):
        if bone == 'torso':
            keys = [(k[0], [k[1][0] * 0.45 if k[1][0] > 0 else k[1][0], k[1][1], k[1][2]]) + tuple(k[2:]) for k in keys]
        return rot(bone, keys, *rest)
    a.rot = upright
    return a


def g_rehearse1():
    """REHEARSE: "Ladies and gentlemen...": the right hand off the wheel, sweeping out to an imagined crowd, chin up."""
    a = seat('g_rehearse1', 2.4)
    a.rot('arm_r', [(0, WHEEL_R), (0.5, [-84, 10, 30], 'easeOutQuad'), (1.3, [-70, 34, 66], 'easeInOutSine'), (2.4, [-68, 32, 64])], 'lin')
    a.rot('arm_l', [(0, WHEEL_L), (2.4, WHEEL_L)], 'lin')
    a.rot('torso', [(0, [16, 0, 0]), (0.6, [6, 0, 0], 'easeOutQuad'), (2.4, [4, 0, 0])], 'lin')
    return a


def g_rehearse2():
    """REHEARSE2: "No, no. LADIES... and gentlemen...": both hands off the wheel, arms wide, chest out."""
    a = seat('g_rehearse2', 3.2)
    a.rot('arm_r', [(0, [-68, 32, 64]), (0.3, [-60, -10, 10], 'easeInQuad'), (0.9, [-92, 10, 62], 'easeOutBack'), (3.2, [-96, 12, 66])], 'lin')
    a.rot('arm_l', [(0, WHEEL_L), (0.5, WHEEL_L), (1.1, [-92, -10, -62], 'easeOutBack'), (3.2, [-96, -12, -66])], 'lin')
    a.rot('torso', [(0, [4, 0, 0]), (0.4, [14, 0, 0], 'easeInQuad'), (1.0, [-6, 0, 0], 'easeOutBack'), (3.2, [-8, 0, 0])], 'lin')
    a.scale('body', [(0, [1.05, 0.94, 1.05]), (1.0, [0.98, 1.06, 0.98], 'easeOutBack'), (3.2, [0.98, 1.06, 0.98])], 'lin')
    return a


def g_rehearse3():
    """REHEARSE3: the big one, "LAAADIES AND GENTLEMEEEN!": both arms straight up, head back, eyes shut (OfrendaFace), the van
    drifting."""
    a = seat('g_rehearse3', 3.6, lively=0.5)
    a.rot('arm_r', [(0, [-96, 12, 66]), (0.5, [-168, 0, 24], 'easeOutBack'), (2.0, [-172, 0, 18]), (3.6, [-170, 0, 22])], 'lin')
    a.rot('arm_l', [(0, [-96, -12, -66]), (0.5, [-168, 0, -24], 'easeOutBack'), (2.0, [-172, 0, -18]), (3.6, [-170, 0, -22])], 'lin')
    a.rot('torso', [(0, [-8, 0, 0]), (0.5, [-16, 0, 0], 'easeOutQuad'), (3.6, [-18, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.5, [0, 1.2, 0], 'easeOutBack'), (3.6, [0, 1.2, 0])], 'lin')
    a.scale('body', [(0, [0.98, 1.06, 0.98]), (0.5, [0.95, 1.1, 0.95], 'easeOutBack'), (3.6, [0.95, 1.1, 0.95])], 'lin')
    return a


def g_startle():
    """PIG_SEEN: eyes open on a pig in the lamps: the hands slapped back on the wheel, a fist down on the horn (HONK_PIG)."""
    a = seat('g_startle', 1.2, lively=0.8)
    a.rot('arm_r', [(0, [-170, 0, 22]), (0.15, WHEEL_R, 'easeInQuad'), (0.32, [-54, -16, 0], 'easeInQuad'), (0.42, [-34, -12, 0], 'easeInQuad'),
                    (0.6, [-56, -16, 0]), (0.8, [-40, -12, 0]), (1.2, WHEEL_R)], 'lin')
    a.rot('arm_l', [(0, [-170, 0, -22]), (0.15, WHEEL_L, 'easeInQuad'), (1.2, WHEEL_L)], 'lin')
    a.rot('torso', [(0, [-18, 0, 0]), (0.15, [26, 0, 0], 'easeOutQuad'), (1.2, [22, 0, 0])], 'lin')
    a.scale('body', [(0, [0.95, 1.1, 0.95]), (0.12, [1.12, 0.88, 1.12]), (0.3, [0.96, 1.06, 0.96]), (1.2, [1.04, 0.96, 1.04])], 'lin')
    return a


def g_brake():
    """THROUGH: on the brake after it: thrown at the wheel, back into the seat, arms locked straight."""
    a = seat('g_brake', 1.4, lively=0.6)
    a.rot('arm_r', [(0, WHEEL_R), (0.2, [-78, -16, 0], 'easeOutQuad'), (1.4, [-74, -16, 0])], 'lin')
    a.rot('arm_l', [(0, WHEEL_L), (0.2, [-78, 16, 0], 'easeOutQuad'), (1.4, [-74, 16, 0])], 'lin')
    a.rot('torso', [(0, [22, 0, 0]), (0.25, [38, 0, 0], 'easeOutQuad'), (0.65, [2, 0, 0], 'easeOutBack'), (1.4, [10, 0, 0])], 'lin')
    a.scale('body', [(0, [1.04, 0.96, 1.04]), (0.25, [1.1, 0.9, 1.1]), (0.65, [0.97, 1.04, 0.97]), (1.4, [1.02, 0.98, 1.02])], 'lin')
    return a


def g_lookback():
    """SORRY: twisted round out of his window (the turn is the pose's: Road.turn), his left arm along the sill, the right on the wheel
    behind him."""
    a = seat('g_lookback', 1.0)
    a.rot('arm_l', [(0, WHEEL_L), (0.5, [-46, 0, -58], 'easeOutBack'), (1.0, [-44, 0, -60])], 'lin')
    a.rot('arm_r', [(0, WHEEL_R), (0.5, [-20, 0, 14], 'easeOutQuad'), (1.0, [-18, 0, 14])], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.5, [6, 0, -10], 'easeOutQuad'), (1.0, [6, 0, -10])], 'lin')
    return a


def g_sniff():
    """DELICIOUS: a sniff of the air (up on the breath), a hand to his chin, and a little shrug: well, it did."""
    a = seat('g_sniff', 2.6)
    a.rot('arm_l', [(0, [-44, 0, -60]), (2.6, [-44, 0, -60])], 'lin')
    a.rot('arm_r', [(0, [-18, 0, 14]), (0.7, [-118, -34, -8], 'easeOutQuad'), (1.6, [-116, -34, -8]), (2.0, [-40, 0, 40], 'easeOutBack'), (2.6, [-30, 0, 30])], 'lin')
    a.rot('torso', [(0, [6, 0, -10]), (0.4, [-8, 0, -10], 'easeOutQuad'), (0.9, [2, 0, -10], 'easeInOutSine'), (2.6, [0, 0, -10])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.4, [0, 1.0, 0], 'easeOutQuad'), (0.9, [0, 0, 0]), (2.0, [0, 0.6, 0], 'easeOutBack'), (2.6, [0, 0, 0])], 'lin')
    return a


def g_mirror():
    """MIRROR (seen only out of his eyes, then the end of it): up to the mirror, tips it his way, leans in to it; pats his hair."""
    a = seat('g_mirror', 3.6)
    a.rot('arm_r', [(0, WHEEL_R), (0.4, [-150, -24, -10], 'easeOutQuad'), (0.8, [-150, -32, -16]), (1.3, [-164, 10, 30], 'easeInOutSine'),
                    (1.6, [-152, 10, 30]), (1.9, [-164, 10, 30]), (2.2, [-152, 10, 30]), (3.6, [-110, -40, -20], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, WHEEL_L), (3.6, WHEEL_L)], 'lin')
    a.rot('torso', [(0, [16, 0, 0]), (0.8, [22, 0, 0], 'easeOutQuad'), (3.6, [10, 0, 0])], 'lin')
    return a


def g_admire():
    """GORGEOUS: leaning in to the mirror anyway, chin up, a hand framing his jaw: "...Still gorgeous.\""""
    a = seat('g_admire', 2.4)
    a.rot('arm_r', [(0, [-110, -40, -20]), (0.5, [-112, -44, -22]), (1.4, [-116, -40, -14], 'easeInOutSine'), (2.4, [-114, -42, -18])], 'lin')
    a.rot('arm_l', [(0, WHEEL_L), (2.4, WHEEL_L)], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.6, [2, 0, 4], 'easeOutQuad'), (1.6, [0, 0, 6], 'easeInOutSine'), (2.4, [2, 0, 4])], 'lin')
    return a


def g_honest():
    """HONESTLY: turned to the pig's ghost (Road.turn), an open palm to it: "Tell me honestly.\""""
    a = seat('g_honest', 1.8)
    a.rot('arm_r', [(0, [-114, -42, -18]), (0.5, [-82, 30, 34], 'easeOutBack'), (1.8, [-80, 28, 32])], 'lin')
    a.rot('arm_l', [(0, WHEEL_L), (1.8, WHEEL_L)], 'lin')
    a.rot('torso', [(0, [2, 0, 4]), (0.5, [10, 0, 0], 'easeOutQuad'), (1.8, [10, 0, 0])], 'lin')
    return a


def g_smug():
    """IKNOW: a hand on his chest, a slow satisfied nod: "...I know.\""""
    a = seat('g_smug', 1.6)
    a.rot('arm_r', [(0, [-80, 28, 32]), (0.4, [-100, -54, -8], 'easeOutQuad'), (1.6, [-100, -54, -8])], 'lin')
    a.rot('arm_l', [(0, WHEEL_L), (1.6, WHEEL_L)], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.4, [-6, 0, 0], 'easeOutQuad'), (0.8, [6, 0, 0], 'easeInOutSine'), (1.2, [-4, 0, 0], 'easeInOutSine'), (1.6, [-4, 0, 0])], 'lin')
    return a


def g_wheel():
    """3.0 s loop. Act II at the wheel: g_drive's slump, both hands on the wheel, with no wings (seat)."""
    a = seat('g_wheel', 3.0, lively=0.3)
    a.rot('arm_r', [(0, WHEEL_R), (1.5, [-60, -16, 0]), (3.0, WHEEL_R)])
    a.rot('arm_l', [(0, WHEEL_L), (1.5, [-60, 16, 0]), (3.0, WHEEL_L)])
    a.rot('torso', [(0, [16, 0, 0]), (1.5, [20, 0, 2]), (3.0, [16, 0, 0])])
    a.loop = True
    return a


def beats(length, beat, f):
    """Keys on every beat of a clip: f(j) the vector on beat j (0..), the last at the clip's end."""
    n = int(round(length / beat))
    return [(round(min(length, beat * j), 3), f(j)) for j in range(n + 1)]


def g_groove():
    """2.82 s loop (six beats of the intro, 0.47 s). The radio on: really into it. His whole body bounces on every beat (squashing on
    the down, up on the off), swaying one way over two beats and back over the next two, his head turning with it; the right hand
    drums the wheel, the left slaps the dash on the two and four. (2026-12-18, the user: "papon isn't animated": the old one moved
    4 degrees, unseen over the dash.)"""
    a = seat('g_groove', 2.82, lively=0.9)
    bt, L = 0.47, 2.82
    a.rot('arm_r', beats(L, bt, lambda j: [-58 if j % 2 else -82, -16, 6 if j % 2 else -4]), 'cat')
    a.rot('arm_l', beats(L, bt, lambda j: [-96 if j % 2 else -64, 10, -24 if j % 2 else -12]), 'cat')
    a.rot('torso', beats(L, bt, lambda j: [8 if j % 2 else -4, (12 if (j // 2) % 2 else -12), (11 if (j // 2) % 2 else -11)]), 'cat')
    a.pos('root', beats(L, bt, lambda j: [0, 0 if j % 2 else 1.4, 0]), 'cat')
    a.scale('body', beats(L, bt, lambda j: [1.07, 0.92, 1.07] if j % 2 else [0.96, 1.06, 0.96]), 'cat')
    a.loop = True
    return a


def g_singalong():
    """SINGALONG (7.6 s): singing along with the first verse, eyes shut (OfrendaFace bliss), belting it: chin thrown up, the left
    arm out over his head with the phrases (up and out, a fist on the held notes, back to his chest), the right drumming the wheel,
    the whole body swaying wide and bouncing on the beat, squashing into the long notes."""
    a = seat('g_singalong', 7.6, lively=1.0)
    bt, L = 0.47, 7.6
    a.rot('arm_r', beats(L, bt, lambda j: [-56 if j % 2 else -80, -16, 6 if j % 2 else -4]), 'cat')
    a.rot('arm_l', [(0, WHEEL_L), (0.5, [-120, 0, -40], 'easeOutQuad'), (1.2, [-160, 10, -70]), (1.9, [-150, 0, -30]), (2.6, [-90, 30, -10]),
                    (3.3, [-170, 0, -60]), (4.0, [-176, 0, -20]), (4.7, [-120, 20, -70]), (5.4, [-168, 0, -50]), (6.2, [-178, 0, -10]),
                    (7.0, [-150, 0, -60]), (7.6, [-140, 0, -56])], 'cat')
    a.rot('torso', beats(L, bt, lambda j: [-14 if j % 2 else -6, (14 if (j // 2) % 2 else -14), (12 if (j // 2) % 2 else -12)]), 'cat')
    a.pos('root', beats(L, bt, lambda j: [0, 0 if j % 2 else 1.2, 0]), 'cat')
    a.scale('body', beats(L, bt, lambda j: [1.06, 0.93, 1.06] if j % 2 else [0.96, 1.07, 0.96]), 'cat')
    return a


def g_radio():
    """RADIO: the dead radio: a twist of its knob, another, a thump on the dash."""
    a = seat('g_radio', 1.5)
    a.rot('arm_r', [(0, [-100, -54, -8]), (0.3, [-82, -34, -10], 'easeOutQuad'), (0.45, [-82, -34, -24]), (0.6, [-82, -34, 4]), (0.75, [-82, -34, -24]),
                    (0.95, [-96, -34, -10], 'easeOutQuad'), (1.1, [-62, -34, -10], 'easeInQuad'), (1.5, [-70, -30, -8])], 'lin')
    a.rot('arm_l', [(0, WHEEL_L), (1.5, WHEEL_L)], 'lin')
    a.rot('torso', [(0, [-4, 0, 0]), (0.3, [20, 0, 0], 'easeOutQuad'), (1.1, [26, 0, 0]), (1.5, [16, 0, 0])], 'lin')
    return a


def g_sing():
    """SING: so he sings it himself: head back, a hand on his heart, the other out and up over the held note, trembling with it."""
    a = seat('g_sing', 5.5, lively=0.6)
    a.rot('arm_r', [(0, [-70, -30, -8]), (0.5, [-100, -56, -10], 'easeOutQuad'), (5.5, [-100, -56, -10])], 'lin')
    keys = [(0, WHEEL_L), (0.6, [-110, 0, -40], 'easeOutQuad'), (2.4, [-150, 0, -50], 'easeInOutSine')]
    keys += [(t, [-152 + (3 if i % 2 else -3), 0, -52]) for i, t in enumerate([2.5 + 0.1 * j for j in range(25)])]
    keys += [(5.5, [-150, 0, -50])]
    a.rot('arm_l', keys, 'lin')
    a.rot('torso', [(0, [16, 0, 0]), (0.5, [-12, 0, 0], 'easeOutQuad'), (2.4, [-20, 0, 0], 'easeInOutSine'), (5.0, [-22, 0, 0]), (5.5, [-10, 0, 0], 'easeOutQuad')], 'lin')
    a.scale('body', [(0, [1.04, 0.96, 1.04]), (0.6, [0.97, 1.05, 0.97], 'easeOutQuad'), (2.4, [0.94, 1.09, 0.94], 'easeInOutSine'), (5.0, [0.94, 1.09, 0.94]), (5.5, [1.0, 1.0, 1.0])], 'lin')
    return a


def g_yell():
    """CONCERT: out of his window at the jockey, his fist shaking: "I have a CONCERT, you little—!\""""
    a = seat('g_yell', 2.8, lively=0.7)
    keys = [(0, WHEEL_L), (0.3, [-150, 0, -40], 'easeOutBack')]
    keys += [(round(0.3 + 0.12 * j, 3), [-150 + (10 if j % 2 else -6), 0, -40]) for j in range(1, 19)]
    a.rot('arm_l', keys, 'lin')
    a.rot('arm_r', [(0, WHEEL_R), (2.8, WHEEL_R)], 'lin')
    a.rot('torso', [(0, [16, 0, 0]), (0.3, [8, 0, -14], 'easeOutQuad'), (2.8, [8, 0, -14])], 'lin')
    return a


def g_sulk():
    """SHOWOFF: slumped over the wheel, sulking: "...Show off.\""""
    a = seat('g_sulk', 1.6)
    a.rot('arm_r', [(0, WHEEL_R), (0.6, [-52, -16, 0], 'easeInOutSine'), (1.6, [-52, -16, 0])], 'lin')
    a.rot('arm_l', [(0, [-150, 0, -40]), (0.5, [-52, 16, 0], 'easeInOutSine'), (1.6, [-52, 16, 0])], 'lin')
    a.rot('torso', [(0, [8, 0, -14]), (0.6, [28, 0, 0], 'easeInOutSine'), (1.6, [28, 0, 0])], 'lin')
    a.scale('body', [(0, [1.0, 1.0, 1.0]), (0.6, [1.1, 0.88, 1.1], 'easeInOutSine'), (1.6, [1.1, 0.88, 1.1])], 'lin')
    return a


def g_coax():
    """ECTO: the engine coughing: leaning in, patting the dash, "Running a little low on ectoplasm...\""""
    a = seat('g_coax', 3.0)
    keys = [(0, WHEEL_R)] + [(round(0.3 + 0.3 * j, 3), [-72, -14, 0] if j % 2 else [-56, -14, 0]) for j in range(9)] + [(3.0, [-64, -14, 0])]
    a.rot('arm_r', keys, 'lin')
    a.rot('arm_l', [(0, WHEEL_L), (3.0, WHEEL_L)], 'lin')
    a.rot('torso', [(0, [16, 0, 0]), (0.4, [26, 0, 0], 'easeOutQuad'), (3.0, [28, 0, 0])], 'lin')
    return a


def g_crank():
    """COMEON: turning the key that will not catch, rocking at the wheel: "Come on, come on, come on...\""""
    a = seat('g_crank', 2.6, lively=0.6)
    a.rot('arm_r', [(0, [-64, -14, 0]), (0.25, [-48, -30, 22], 'easeOutQuad')] + [(round(0.25 + 0.35 * j, 3), [-48, -30, 34 if j % 2 else 10]) for j in range(1, 7)]
          + [(2.6, [-48, -30, 22])], 'lin')
    a.rot('arm_l', [(0, WHEEL_L), (2.6, WHEEL_L)], 'lin')
    a.rot('torso', [(0, [28, 0, 0])] + [(round(0.35 * j, 3), [12 if j % 2 else 28, 0, 0]) for j in range(1, 7)] + [(2.6, [20, 0, 0])], 'lin')
    return a


def g_chin():
    """RIDE: chin on the wheel, arms round it, deflated: "...I should have asked El Gigante for a ride.\""""
    a = seat('g_chin', 1.2)
    a.rot('arm_r', [(0, [-48, -30, 22]), (0.6, [-92, -32, 0], 'easeInOutSine'), (1.2, [-92, -32, 0])], 'lin')
    a.rot('arm_l', [(0, WHEEL_L), (0.6, [-92, 32, 0], 'easeInOutSine'), (1.2, [-92, 32, 0])], 'lin')
    a.rot('torso', [(0, [20, 0, 0]), (0.6, [40, 0, 0], 'easeInOutSine'), (1.2, [40, 0, 0])], 'lin')
    a.scale('body', [(0, [1.04, 0.96, 1.04]), (0.6, [1.1, 0.88, 1.1], 'easeInOutSine'), (1.2, [1.1, 0.88, 1.1])], 'lin')
    return a


def g_alarm():
    """GIGANTE: the ground rumbles: he sits bolt upright, hands up off the wheel: "...Gigante?\""""
    a = seat('g_alarm', 1.0, lively=0.8)
    a.rot('arm_r', [(0, [-92, -32, 0]), (0.25, [-46, -8, 24], 'easeOutBack'), (1.0, [-44, -8, 26])], 'lin')
    a.rot('arm_l', [(0, [-92, 32, 0]), (0.25, [-46, 8, -24], 'easeOutBack'), (1.0, [-44, 8, -26])], 'lin')
    a.rot('torso', [(0, [40, 0, 0]), (0.25, [-8, 0, 0], 'easeOutBack'), (1.0, [-6, 0, 0])], 'lin')
    a.scale('body', [(0, [1.1, 0.88, 1.1]), (0.25, [0.93, 1.1, 0.93], 'easeOutBack'), (1.0, [0.95, 1.07, 0.95])], 'lin')
    return a


def g_panic():
    """JOKE: at the hand: arms crossing over his head, waving it off: "NO NO NO, it was a JOKE!\""""
    a = seat('g_panic', 2.6, lively=1.0)
    r = [(0, [-44, -8, 26])] + [(round(0.2 + 0.18 * j, 3), [-160, 0, 40] if j % 2 == 0 else [-160, 0, -12]) for j in range(13)]
    l_ = [(0, [-44, 8, -26])] + [(round(0.2 + 0.18 * j, 3), [-160, 0, -40] if j % 2 == 0 else [-160, 0, 12]) for j in range(13)]
    a.rot('arm_r', r, 'lin')
    a.rot('arm_l', l_, 'lin')
    a.rot('torso', [(0, [-6, 0, 0])] + [(round(0.2 + 0.18 * j, 3), [-10, 0, 6 if j % 2 else -6]) for j in range(13)], 'lin')
    return a


def g_hold():
    """GRAB: lifted: rigid, gripping the wheel at arm's length, pressed back into the seat."""
    a = seat('g_hold', 1.0, lively=0.8)
    a.rot('arm_r', [(0, [-160, 0, 40]), (0.2, [-82, -16, 0], 'easeOutQuad'), (1.0, [-82, -16, 0])], 'lin')
    a.rot('arm_l', [(0, [-160, 0, -40]), (0.2, [-82, 16, 0], 'easeOutQuad'), (1.0, [-82, 16, 0])], 'lin')
    a.rot('torso', [(0, [-10, 0, 0]), (0.2, [-12, 0, 0]), (1.0, [-12, 0, 0])], 'lin')
    a.scale('body', [(0, [1.0, 1.0, 1.0]), (0.2, [0.94, 1.08, 0.94]), (1.0, [0.94, 1.08, 0.94])], 'lin')
    return a


def g_flat():
    """FLING: flicked: pressed flat into his seat, arms flung back."""
    a = seat('g_flat', 0.8, lively=1.4)
    a.rot('arm_r', [(0, [-82, -16, 0]), (0.15, [-20, 0, 78], 'easeOutQuad'), (0.8, [-24, 0, 74])], 'lin')
    a.rot('arm_l', [(0, [-82, 16, 0]), (0.15, [-20, 0, -78], 'easeOutQuad'), (0.8, [-24, 0, -74])], 'lin')
    a.rot('torso', [(0, [-12, 0, 0]), (0.15, [-30, 0, 0], 'easeOutQuad'), (0.8, [-28, 0, 0])], 'lin')
    a.scale('body', [(0, [0.94, 1.08, 0.94]), (0.15, [1.18, 0.82, 1.18]), (0.8, [1.15, 0.85, 1.15])], 'lin')
    return a


def g_dazed():
    """GRACIAS: unstuck from the seat, wobbling, a weak salute to the sky: "...Gracias, gordo.\""""
    a = seat('g_dazed', 2.4, lively=0.6)
    a.rot('arm_r', [(0, [-24, 0, 74]), (0.6, [-40, 0, 30], 'easeInOutSine'), (1.0, [-140, -20, 30], 'easeOutBack'), (1.6, [-138, -20, 30]), (2.4, [-60, -16, 4], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-24, 0, -74]), (0.6, [-50, 10, -20], 'easeInOutSine'), (2.4, WHEEL_L, 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [-28, 0, 0]), (0.5, [6, 6, 6], 'easeOutQuad'), (1.0, [4, -6, -6], 'easeInOutSine'), (1.5, [6, 6, 4], 'easeInOutSine'), (2.4, [8, 0, 0], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [1.15, 0.85, 1.15]), (0.5, [1.0, 1.0, 1.0], 'easeOutBack'), (2.4, [1.0, 1.0, 1.0])], 'lin')
    return a


def g_awe():
    """REVEAL: leaning forward over the wheel, looking up at the venue: "Now THAT... is a venue.\""""
    a = seat('g_awe', 1.6)
    a.rot('arm_r', [(0, [-60, -16, 4]), (0.8, [-78, -16, 0], 'easeInOutSine'), (1.6, [-78, -16, 0])], 'lin')
    a.rot('arm_l', [(0, WHEEL_L), (0.8, [-78, 16, 0], 'easeInOutSine'), (1.6, [-78, 16, 0])], 'lin')
    a.rot('torso', [(0, [8, 0, 0]), (0.8, [-14, 0, 0], 'easeInOutSine'), (1.6, [-16, 0, 0])], 'lin')
    a.scale('body', [(0, [1.0, 1.0, 1.0]), (0.8, [0.96, 1.06, 0.96], 'easeInOutSine'), (1.6, [0.96, 1.06, 0.96])], 'lin')
    return a


ACT2 = [g_wheel, g_groove, g_singalong, g_startle, g_brake, g_lookback, g_sniff, g_mirror, g_admire, g_honest, g_smug, g_coax, g_crank, g_chin, g_alarm, g_panic, g_hold, g_flat, g_dazed, g_awe]


# ===================================================================== Act III, the line (finale/Rope; docs/FINALE.md §7)

HALF = ([0, 20, 4], [10, 10, 10])


def g_getout():
    """OUT-2..LOOKS (1.8 s): out of the van: hunched through the doorway, then up straight with a stretch and a brush of the shoulders."""
    a = ghost('g_getout', ticks(36), 'hold', lively=1.2)
    a.rot('torso', [(0, [34, 0, 0]), (0.6, [30, 0, 4]), (0.95, [-14, 0, 0], 'easeOutBack'), (1.4, [-4, 0, 0]), (1.8, [2, 0, 0])], 'lin')
    a.scale('body', [(0, [1.06, 0.9, 1.06]), (0.7, [1.06, 0.9, 1.06]), (0.95, [0.94, 1.1, 0.94], 'easeOutBack'), (1.3, [1, 1, 1])], 'lin')
    a.rot('arm_r', [(0, [-30, 0, 10]), (0.7, [-30, 0, 10]), (0.95, [-170, 0, 30], 'easeOutBack'), (1.2, [-160, 0, 24]), (1.45, [-110, 30, 0], 'easeInOutSine'), (1.6, [-104, 40, 0]), (1.8, [-10, 0, 10], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-30, 0, -10]), (0.7, [-30, 0, -10]), (0.95, [-170, 0, -30], 'easeOutBack'), (1.2, [-160, 0, -24]), (1.45, [-110, -30, 0], 'easeInOutSine'), (1.7, [-104, -40, 0]), (1.8, [-10, 0, -10], 'easeInOutSine')], 'lin')
    return a


def g_cars():
    """LOOKS..PAT_ROOF-6 (1.9 s): the Skyline gleaming beside his heap: a long look at it, chin in hand; then round at his own."""
    a = ghost('g_cars', ticks(38), 'hold', lively=0.8)
    a.rot('arm_r', [(0, [-10, 0, 10]), (0.45, [-120, -40, 0], 'easeInOutSine'), (1.9, [-120, -40, 0])], 'lin')
    a.rot('arm_l', [(0, [-10, 0, -10]), (0.45, [-50, 40, 0], 'easeInOutSine'), (1.9, [-50, 40, 0])], 'lin')
    a.rot('torso', [(0, [2, 0, 0]), (0.45, [8, 0, -6], 'easeInOutSine'), (1.2, [10, 0, -8]), (1.6, [6, 0, 6], 'easeInOutSine'), (1.9, [6, 0, 6])], 'lin')
    return a


def g_roofpat():
    """PAT_ROOF-6..THUMP (3.5 s): three fond pats on the van's roof (0.3-0.95); "Hm." (0.8) a nod; "It looks good on them." a hand
    left on the roof, a small proud smile and a sigh."""
    a = ghost('g_roofpat', ticks(70), 'hold', lively=0.9)
    pats = [(0, [-50, 40, 0]), (0.3, [-74, 0, 18], 'easeInOutSine')]
    for i, t in enumerate((0.42, 0.64, 0.86)):
        pats += [(t, [-62, 0, 18], 'easeInQuad'), (round(t + 0.11, 3), [-78, 0, 18], 'easeOutQuad')]
    pats += [(1.2, [-68, 0, 18]), (3.0, [-68, 0, 18]), (3.5, [-10, 0, 10], 'easeInOutSine')]
    a.rot('arm_r', pats, 'lin')
    a.rot('arm_l', [(0, [-120, -40, 0]), (0.4, [-20, 0, -40], 'easeInOutSine'), (1.0, [-30, 60, -10], 'easeInOutSine'), (3.5, [-30, 60, -10])], 'lin')
    a.rot('torso', [(0, [6, 0, 6]), (0.3, [14, -8, 0], 'easeInOutSine'), (0.8, [20, -8, 0]), (0.95, [10, -8, 0]), (1.1, [18, -8, 0], 'easeInOutSine'), (2.4, [14, -10, 0]), (2.7, [10, -10, 0]), (3.5, [6, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (2.4, [1, 1, 1]), (2.7, [1.04, 1.06, 1.04], 'easeInOutSine'), (3.2, [1.02, 0.96, 1.02], 'easeInOutSine'), (3.5, [1, 1, 1])], 'lin')
    return a


def g_mustache():
    """SMOOTH..DOWNLINE (2.1 s): he sees the line, and gets ready: both hands smoothing his mustache out, twice, a tug at his front, chin up."""
    a = ghost('g_mustache', ticks(42), 'hold', [(0, DROOP, None), (0.4, FOLD, 'easeInOutSine'), (2.1, FOLD, None)], lively=1.0)
    a.rot('arm_r', [(0, [-6, 0, 8]), (0.35, [-120, -40, 0], 'easeInOutSine'), (0.6, [-118, -6, 24]), (0.8, [-120, -40, 0]), (1.05, [-118, -6, 24]), (1.4, [-40, 0, 14], 'easeInOutSine'),
                    (1.55, [-30, -20, 0]), (1.7, [-20, 0, 10]), (2.1, [-8, 0, 10])], 'lin')
    a.rot('arm_l', [(0, [-6, 0, -8]), (0.35, [-120, 40, 0], 'easeInOutSine'), (0.6, [-118, 6, -24]), (0.8, [-120, 40, 0]), (1.05, [-118, 6, -24]), (1.4, [-40, 0, -14], 'easeInOutSine'),
                    (1.55, [-30, 20, 0]), (1.7, [-20, 0, -10]), (2.1, [-8, 0, -10])], 'lin')
    a.rot('torso', [(0, [4, 0, 0]), (0.35, [-4, 0, 0]), (1.4, [-6, 0, 0]), (1.6, [-14, 0, 0], 'easeOutBack'), (2.1, [-10, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.6, [1.03, 1.08, 1.03], 'easeOutBack'), (2.1, [1.02, 1.05, 1.02])], 'lin')
    return a


def g_vip():
    """1.2 s loop. Up the line like he owns it: chin up, chest out, one hand out ahead parting the crowd, the other at the small of his back."""
    a = ghost('g_vip', 1.2, True, trail=12, lively=0.8)
    a.rot('torso', [(0, [-6, 4, 2]), (0.6, [-6, -4, -2]), (1.2, [-6, 4, 2])])
    a.rot('arm_r', [(0, [-70, -20, 30]), (0.3, [-74, 10, 40]), (0.6, [-70, -20, 30]), (0.9, [-74, 10, 40]), (1.2, [-70, -20, 30])])
    a.rot('arm_l', [(0, [30, -30, -14]), (0.6, [32, -30, -12]), (1.2, [30, -30, -14])])
    a.scale('body', [(0, [1.02, 1.05, 1.02]), (1.2, [1.02, 1.05, 1.02])])
    return a


def g_tiptoe():
    """1.0 s loop. Over the carpet of spiders and kobolds: hands up out of reach, picking each step, bobbing, wincing side to side."""
    a = ghost('g_tiptoe', 1.0, True, trail=4, lively=1.3)
    a.pos('root', [(0, [0, 0, 0]), (0.25, [0, 2.2, 0]), (0.5, [0, 0, 0]), (0.75, [0, 2.2, 0]), (1.0, [0, 0, 0])])
    a.rot('torso', [(0, [10, 0, 8]), (0.5, [10, 0, -8]), (1.0, [10, 0, 8])])
    a.rot('arm_r', [(0, [-160, 0, 34]), (0.25, [-150, 0, 44]), (0.5, [-160, 0, 34]), (0.75, [-150, 0, 44]), (1.0, [-160, 0, 34])])
    a.rot('arm_l', [(0, [-150, 0, -44]), (0.25, [-160, 0, -34]), (0.5, [-150, 0, -44]), (0.75, [-160, 0, -34]), (1.0, [-150, 0, -44])])
    a.rot('wisps', [(0, [0, 0, 10]), (0.5, [0, 0, -10]), (1.0, [0, 0, 10])])
    return a


def g_blasted():
    """ROAR-2..SCARY-6 (2.2 s): the Nehemoth roars in his face: blown back, eyes shut, arms and hair streaming behind, flapping in it;
    it stops; he hangs there, blown into shape."""
    a = ghost('g_blasted', ticks(44), 'hold', trail=-2, lively=2.0)
    a.rot('torso', [(0, [10, 0, 0]), (0.15, [-34, 0, 0], 'easeOutExpo')] + shake(0.2, 1.75, [-34, 0, 0], [0, 0, 4], 0.06) + [(2.2, [-30, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('arm_r', [(0, [-10, 0, 10]), (0.15, [40, 0, 60], 'easeOutExpo')] + shake(0.2, 1.75, [40, 0, 60], [6, 0, 6], 0.06) + [(2.2, [30, 0, 50])], 'lin')
    a.rot('arm_l', [(0, [-10, 0, -10]), (0.15, [40, 0, -60], 'easeOutExpo')] + shake(0.2, 1.75, [40, 0, -60], [6, 0, 6], 0.06) + [(2.2, [30, 0, -50])], 'lin')
    a.rot('hair', [(0, [0, 0, 0]), (0.15, [-60, 0, 0], 'easeOutExpo')] + wave(0.2, 1.75, 0.08, [-70, 0, 0], [-50, 0, 0]) + [(2.2, [-60, 0, 0])], 'lin')
    a.rot('wisps', [(0, [0, 0, 0])] + wave(0.15, 1.75, 0.07, [0, 0, 30], [0, 0, -30]) + [(2.2, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.15, [0.9, 1.04, 1.16], 'easeOutExpo'), (1.75, [0.9, 1.04, 1.16]), (2.2, [1, 1, 1], 'easeInOutSine')], 'lin')
    return a


def g_snoutpat():
    """SCARY-6..ONWARD (3.5 s): blown hair and all, unbothered: "Yes, yes." (0.3) two pats on its snout; "Very scary." (1.2) a third,
    slower, patronising; the hand back, a flick of the blown hair into place."""
    a = ghost('g_snoutpat', ticks(70), 'hold', lively=0.8)
    a.rot('arm_r', [(0, [30, 0, 50]), (0.3, [-96, 0, 14], 'easeInOutSine'), (0.45, [-84, 0, 14], 'easeInQuad'), (0.6, [-100, 0, 14], 'easeOutQuad'), (0.75, [-84, 0, 14], 'easeInQuad'),
                    (0.9, [-100, 0, 14], 'easeOutQuad'), (1.4, [-104, 0, 14]), (1.7, [-84, 0, 14], 'easeInOutSine'), (2.1, [-96, 0, 14]), (2.5, [-150, -30, 30], 'easeInOutSine'), (2.75, [-160, 10, 40]),
                    (3.5, [-10, 0, 10], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [30, 0, -50]), (0.4, [20, -40, -10], 'easeInOutSine'), (3.5, [20, -40, -10])], 'lin')
    a.rot('torso', [(0, [-30, 0, 0]), (0.3, [4, 0, 0], 'easeInOutSine'), (2.1, [8, 0, 0]), (2.5, [-4, 0, 4]), (3.5, [2, 0, 0])], 'lin')
    a.rot('hair', [(0, [-60, 0, 0]), (2.4, [-50, 0, 0]), (2.75, [0, 0, 0], 'easeOutBack'), (3.5, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [0.9, 1.04, 1.16]), (0.4, [1, 1, 1], 'easeInOutSine')], 'lin')
    return a


def g_listen():
    """CREEPER_AT-4..INLINE-4 (5.1 s): the old Creeper's speech: arms folded, a polite face, weight back, a slow tilt; a glance at us."""
    a = ghost('g_listen', ticks(102), 'hold', lively=0.7)
    a.rot('arm_r', [(0, [-10, 0, 10]), (0.5, [-64, -50, 0], 'easeInOutSine'), (5.1, [-64, -50, 0])], 'lin')
    a.rot('arm_l', [(0, [-10, 0, -10]), (0.5, [-58, 54, 0], 'easeInOutSine'), (5.1, [-58, 54, 0])], 'lin')
    a.rot('torso', [(0, [4, 0, 0]), (0.6, [-6, 0, 0], 'easeInOutSine'), (2.0, [-6, 0, 8], 'easeInOutSine'), (3.4, [-6, 0, 10]), (3.8, [-6, 20, 4], 'easeInOutSine'), (4.3, [-6, 20, 4]),
                    (4.7, [-4, 0, 6], 'easeInOutSine'), (5.1, [-4, 0, 6])], 'lin')
    return a


def g_inline():
    """INLINE-4..FLASH+2 (3.5 s): "...And yet," (0.2) a lean in; "here you are." an open hand to the Creeper, to the line behind it;
    "In LINE." (2.0) a finger down at its feet, twice, and a little shrug."""
    a = ghost('g_inline', ticks(70), 'hold', lively=1.0)
    a.rot('torso', [(0, [-4, 0, 6]), (0.3, [14, 0, 0], 'easeInOutSine'), (1.0, [12, -14, 0]), (1.6, [12, 14, 0], 'easeInOutSine'), (2.0, [18, 0, 0], 'easeInOutSine'), (2.9, [16, 0, 0]),
                    (3.2, [8, 0, 0], 'easeOutBack'), (3.5, [6, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-64, -50, 0]), (0.5, [-40, 0, 20], 'easeInOutSine'), (0.9, [-78, -10, 40], 'easeOutBack'), (1.5, [-70, 30, 50], 'easeInOutSine'), (1.9, [-110, 0, 10], 'easeInOutSine'),
                    (2.05, [-56, 0, 6], 'easeOutQuad'), (2.25, [-90, 0, 8]), (2.4, [-50, 0, 6], 'easeOutQuad'), (2.9, [-56, 0, 6]), (3.2, [-30, 0, 60], 'easeOutBack'), (3.5, [-20, 0, 40])], 'lin')
    a.rot('arm_l', [(0, [-58, 54, 0]), (0.5, [20, -30, -14], 'easeInOutSine'), (3.0, [20, -30, -14]), (3.2, [-30, 0, -60], 'easeOutBack'), (3.5, [-20, 0, -40])], 'lin')
    return a


def g_flinch():
    """FLASH+2..ROPE_GO (2.7 s): the Creeper flashes: he ducks, arms over his head, squashed small, shaking; the fizzle; one eye opens,
    he straightens up, brushes himself down as if nothing happened."""
    a = ghost('g_flinch', ticks(54), 'hold', [(0, FOLD, None), (0.1, DROOP, 'easeOutQuad'), (1.6, DROOP, None), (2.2, FOLD, 'easeInOutSine')], lively=1.6)
    a.rot('torso', [(0, [6, 0, 0]), (0.12, [40, 0, 0], 'easeOutExpo')] + shake(0.2, 1.3, [40, 0, 0], [0, 0, 3], 0.06) + [(1.6, [30, 10, 0], 'easeInOutSine'), (2.0, [0, 0, 0], 'easeOutBack'), (2.7, [2, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-20, 0, 40]), (0.12, [-170, 0, -20], 'easeOutExpo'), (1.5, [-170, 0, -20]), (2.0, [-60, 30, 0], 'easeInOutSine'), (2.2, [-50, 40, 0]), (2.35, [-60, 20, 0]), (2.7, [-10, 0, 10])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -40]), (0.12, [-170, 0, 20], 'easeOutExpo'), (1.5, [-170, 0, 20]), (2.0, [-60, -30, 0], 'easeInOutSine'), (2.25, [-50, -40, 0]), (2.4, [-60, -20, 0]), (2.7, [-10, 0, -10])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.12, [1.14, 0.78, 1.14], 'easeOutExpo'), (1.5, [1.12, 0.8, 1.12]), (2.0, [0.96, 1.06, 0.96], 'easeOutBack'), (2.4, [1, 1, 1])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.12, [0, -4, 0], 'easeOutExpo'), (1.5, [0, -4, 0]), (2.0, [0, 0, 0], 'easeOutBack')], 'lin')
    return a


def g_present():
    """TICKET..GULL (1.5 s): the FINALE ticket held up to the bouncers, high and proud, chin up."""
    a = ghost('g_present', ticks(30), 'hold', lively=0.9)
    a.rot('arm_r', [(0, [-8, 0, 10]), (0.35, [-150, 0, 14], 'easeOutBack'), (1.5, [-146, 0, 14])], 'lin')
    a.rot('arm_l', [(0, [-8, 0, -10]), (0.35, [20, -30, -14], 'easeInOutSine'), (1.5, [20, -30, -14])], 'lin')
    a.rot('torso', [(0, [2, 0, 0]), (0.35, [-12, 0, 0], 'easeOutBack'), (1.5, [-10, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.35, [1.03, 1.07, 1.03], 'easeOutBack'), (1.5, [1.03, 1.07, 1.03])], 'lin')
    return a


def g_snatched():
    """GULL..GENTLEMEN-4 (4.9 s): the gull takes it: the hand yanked with it; "HEY!" (0.5) up on his toes, a fist at it; "That's MY ticket!" (0.8-1.7) three jabs of a finger, the other hand on
    his chest; "You don't even LIKE music!" (2.0-3.0) both arms fall open, palms up: what does it want with it? And down they come."""
    a = ghost('g_snatched', ticks(98), 'hold', [(0, FOLD, None), (0.45, FOLD, None), (0.62, HALF, 'easeOutBack'), (1.8, HALF, None), (2.2, SPREAD, 'easeInOutSine'), (3.2, SPREAD, None), (4.0, DROOP, 'easeInOutSine'), (4.9, DROOP, None)], lively=1.4)
    a.rot('arm_r', [(0, [-146, 0, 14]), (0.08, [-176, 0, 4], 'easeOutExpo'), (0.34, [-150, 0, 16], 'easeInOutSine'), (0.52, [-176, 0, 30], 'easeOutBack'), (0.72, [-150, 0, 26]), (0.86, [-178, 0, 18], 'easeOutBack'), (1.04, [-152, 0, 22]),
                    (1.16, [-178, 0, 18], 'easeOutBack'), (1.34, [-152, 0, 22]), (1.48, [-180, 0, 16], 'easeOutBack'), (1.85, [-172, 0, 18]), (2.15, [-64, 0, 62], 'easeInOutSine'), (2.5, [-74, 0, 70]), (2.75, [-58, 0, 64], 'easeInOutSine'), (3.2, [-60, 0, 62]),
                    (3.9, [-8, 0, 14], 'easeInOutSine'), (4.9, [-6, 0, 12])], 'lin')
    a.rot('arm_l', [(0, [20, -30, -14]), (0.34, [-20, 0, -20]), (0.52, [-160, 0, -36], 'easeOutBack'), (0.78, [-140, 0, -40]), (0.98, [-30, 0, -46], 'easeInOutSine'), (1.85, [-26, 0, -44]), (2.2, [-60, 0, -64], 'easeInOutSine'), (2.55, [-70, 0, -72]), (2.8, [-54, 0, -66], 'easeInOutSine'),
                    (3.2, [-56, 0, -64]), (3.95, [-8, 0, -14], 'easeInOutSine'), (4.9, [-6, 0, -12])], 'lin')
    a.rot('torso', [(0, [-10, 0, 0]), (0.34, [4, 0, 0]), (0.52, [-22, 0, 6], 'easeOutBack'), (0.86, [-12, -8, 4], 'easeOutBack'), (1.04, [-18, -4, 4]), (1.16, [-10, -8, 4], 'easeOutBack'), (1.34, [-18, -4, 4]), (1.48, [-8, -10, 4], 'easeOutBack'), (1.85, [-14, -4, 2]),
                    (2.2, [-8, 0, -8], 'easeInOutSine'), (2.75, [-4, 0, 8], 'easeInOutSine'), (3.2, [-4, 0, 6]), (3.95, [12, 0, 0], 'easeInOutSine'), (4.9, [12, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.45, [0, -1, 0]), (0.56, [0, 5, 0], 'easeOutQuad'), (0.8, [0, 0, 0], 'easeInQuad'), (1.48, [0, 2, 0], 'easeOutBack'), (2.2, [0, 0, 0], 'easeInOutSine'), (4.0, [0, -3, 0], 'easeInOutSine'), (4.9, [0, -3, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.42, [1.05, 0.93, 1.05], 'easeInOutSine'), (0.55, [0.97, 1.12, 0.97], 'easeOutBack'), (1.0, [1, 1.02, 1]), (3.2, [1, 1, 1]), (4.0, [1.03, 0.95, 1.03], 'easeInOutSine'), (4.9, [1.02, 0.96, 1.02])], 'lin')
    return a


def g_gentlemen():
    """GENTLEMEN-4..LOOKAT+4 (4.1 s): composure back: a tug at his front, a hand to his heart: "Gentlemen." (0.2) a little bow;
    "Papon." (1.2) the hand to his chest; "The FINAL boss." (2.2) the arm swept out wide, the chin up, held."""
    a = ghost('g_gentlemen', ticks(82), 'hold', [(0, FOLD, None), (2.2, FOLD, None), (2.5, HALF, 'easeOutBack'), (3.6, HALF, None), (4.1, FOLD, 'easeInOutSine')], lively=1.1)
    a.rot('torso', [(0, [-14, 0, 0]), (0.3, [6, 0, 0], 'easeInOutSine'), (0.55, [28, 0, 0], 'easeInOutSine'), (0.9, [4, 0, 0], 'easeInOutSine'), (2.2, [0, 0, 0]), (2.5, [-12, 0, 0], 'easeOutBack'),
                    (4.1, [-10, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-20, 0, 12]), (0.3, [-40, 40, 0], 'easeInOutSine'), (0.9, [-40, 40, 0]), (1.25, [-64, 54, 0], 'easeInOutSine'), (2.1, [-64, 54, 0]), (2.28, [-92, 20, 50], 'easeInOutSine'), (2.5, [-60, 0, 110], 'easeOutBack'),
                    (3.6, [-58, 0, 104]), (4.1, [-20, 0, 20], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -12]), (0.3, [20, -30, -14], 'easeInOutSine'), (4.1, [20, -30, -14])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (2.2, [1, 1, 1]), (2.5, [1.04, 1.08, 1.04], 'easeOutBack'), (4.1, [1.02, 1.04, 1.02])], 'lin')
    return a


def g_wait():
    """LOOKAT+4..FINALBOSS-2 (3.5 s): the smile held while they look at each other, down at him, and to the back: hands clasped, a little
    rise on his toes, the smile going stiff; a glance to the back of the line himself."""
    a = ghost('g_wait', ticks(70), 'hold', lively=0.8)
    a.rot('arm_r', [(0, [-20, 0, 20]), (0.4, [-44, 30, 0], 'easeInOutSine'), (3.5, [-44, 30, 0])], 'lin')
    a.rot('arm_l', [(0, [20, -30, -14]), (0.4, [-44, -30, 0], 'easeInOutSine'), (3.5, [-44, -30, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.8, [0, 1.5, 0], 'easeInOutSine'), (1.2, [0, 0, 0], 'easeInOutSine'), (1.8, [0, 1.5, 0], 'easeInOutSine'), (2.2, [0, 0, 0], 'easeInOutSine'), (3.5, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [-10, 0, 0]), (0.5, [-2, 0, 0]), (2.4, [-2, 0, 0]), (2.75, [0, -40, 0], 'easeInOutSine'), (3.1, [0, -40, 0]), (3.5, [4, 0, 0], 'easeInOutSine')], 'lin')
    return a


def g_ego():
    """FINALBOSS-2..WHOAMI-2 (4.5 s): "I am the FINAL." (0.3) a thumb into his own chest; "BOSS." (1.0) again, harder, swelling;
    "Without me," (1.8) arms out to the venue, "there IS no finale!" (2.8) a finger jabbing up at them on each word."""
    a = ghost('g_ego', ticks(90), 'hold', [(0, FOLD, None), (1.8, FOLD, None), (2.1, HALF, 'easeOutBack'), (4.5, HALF, None)], lively=1.4)
    a.rot('arm_r', [(0, [-44, 30, 0]), (0.3, [-70, 60, 0], 'easeOutBack'), (0.55, [-60, 54, 0]), (0.9, [-40, 40, 0]), (1.0, [-72, 64, 0], 'easeOutExpo'), (1.5, [-66, 60, 0]),
                    (1.9, [-80, 0, 100], 'easeOutBack'), (2.6, [-80, 0, 96]), (2.85, [-150, 0, 10], 'easeInOutSine'), (3.0, [-124, 0, 10], 'easeOutQuad'), (3.2, [-150, 0, 10]), (3.4, [-124, 0, 10], 'easeOutQuad'),
                    (3.6, [-150, 0, 10]), (3.8, [-124, 0, 10], 'easeOutQuad'), (4.5, [-130, 0, 10])], 'lin')
    a.rot('arm_l', [(0, [-44, -30, 0]), (0.5, [20, -30, -14], 'easeInOutSine'), (1.7, [20, -30, -14]), (1.9, [-80, 0, -100], 'easeOutBack'), (2.6, [-80, 0, -96]), (2.9, [10, -30, -30], 'easeInOutSine'),
                    (4.5, [10, -30, -30])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.3, [-8, 0, 0]), (1.0, [-18, 0, 0], 'easeOutExpo'), (1.9, [-10, 0, 0]), (2.85, [10, 0, 0], 'easeInOutSine'), (3.0, [16, 0, 0]), (3.2, [8, 0, 0]),
                    (3.4, [16, 0, 0]), (3.6, [8, 0, 0]), (3.8, [16, 0, 0]), (4.5, [12, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.3, [1.04, 1.06, 1.04]), (1.0, [1.12, 1.16, 1.12], 'easeOutExpo'), (4.5, [1.14, 1.18, 1.14])], 'lin')
    return a


def g_whoami():
    """WHOAMI-2..SCRUFF (2.3 s): "Do you know who I AM?!" up in their faces: fists down at his sides, wings flung open, swollen,
    trembling with it; the last word held."""
    a = ghost('g_whoami', ticks(46), 'hold', [(0, HALF, None), (0.3, SPREAD, 'easeOutBack'), (2.3, SPREAD, None)], lively=1.8)
    a.rot('torso', [(0, [12, 0, 0]), (0.3, [-20, 0, 0], 'easeOutBack')] + shake(0.4, 2.3, [-22, 0, 0], [0, 0, 4], 0.07), 'lin')
    a.rot('arm_r', [(0, [-130, 0, 10]), (0.3, [20, 0, 30], 'easeOutBack')] + shake(0.4, 2.3, [24, 0, 30], [0, 0, 5], 0.07), 'lin')
    a.rot('arm_l', [(0, [10, -30, -30]), (0.3, [20, 0, -30], 'easeOutBack')] + shake(0.4, 2.3, [24, 0, -30], [0, 0, 5], 0.07), 'lin')
    a.scale('root', [(0, [1, 1, 1]), (0.3, [1.2, 1.3, 1.2], 'easeOutBack'), (2.3, [1.22, 1.32, 1.22])], 'lin')
    a.scale('body', [(0, [1.14, 1.18, 1.14]), (0.3, [1, 1, 1], 'easeInOutSine')], 'lin')
    a.rot('wisps', [(0, [0, 0, 0])] + wave(0.3, 2.3, 0.08, [0, 0, 30], [0, 0, -30]), 'lin')
    return a


def g_dangle():
    """1.6 s loop. Held up by the scruff, carried off: deflated to his normal size, arms folded in a huff, swinging with each of the
    bouncer's steps, the tail kicking."""
    a = ghost('g_dangle', 1.6, True, [(0, DROOP, None), (1.6, DROOP, None)], trail=-6, lively=1.6)
    a.rot('arm_r', [(0, [-64, -50, 0]), (1.6, [-64, -50, 0])])
    a.rot('arm_l', [(0, [-58, 54, 0]), (1.6, [-58, 54, 0])])
    a.rot('root', [(0, [6, 0, 6]), (0.4, [0, 0, 0]), (0.8, [6, 0, -6]), (1.2, [0, 0, 0]), (1.6, [6, 0, 6])])
    a.rot('torso', [(0, [-8, 0, 0]), (0.8, [-4, 0, 0]), (1.6, [-8, 0, 0])])
    a.scale('body', [(0, [1.04, 0.96, 1.04]), (1.6, [1.04, 0.96, 1.04])])
    return a


def g_plonk():
    """DROP..BIGGUY-4 (1.3 s): set down at the back: squashed by it, he springs up, tugs his front straight, sniffs."""
    a = ghost('g_plonk', ticks(26), 'hold', [(0, DROOP, None), (0.6, FOLD, 'easeInOutSine'), (1.3, FOLD, None)], lively=1.2)
    a.scale('body', [(0, [1.04, 0.96, 1.04]), (0.5, [1.2, 0.78, 1.2], 'easeInQuad'), (0.75, [0.94, 1.08, 0.94], 'easeOutBack'), (1.0, [1, 1, 1])], 'lin')
    a.rot('arm_r', [(0, [-64, -50, 0]), (0.5, [-10, 0, 40], 'easeInQuad'), (0.85, [-40, 30, 0], 'easeInOutSine'), (1.0, [-24, 20, 0]), (1.3, [-8, 0, 10])], 'lin')
    a.rot('arm_l', [(0, [-58, 54, 0]), (0.5, [-10, 0, -40], 'easeInQuad'), (0.85, [-40, -30, 0], 'easeInOutSine'), (1.0, [-24, -20, 0]), (1.3, [-8, 0, -10])], 'lin')
    a.rot('torso', [(0, [-6, 0, 0]), (0.5, [16, 0, 0], 'easeInQuad'), (0.8, [-10, 0, 0], 'easeOutBack'), (1.3, [-6, 0, 0])], 'lin')
    return a


def g_bigguy():
    """BIGGUY-4..POKE-2 (3.3 s): the huge Slime in front of him: craning left round it (0.2), right (0.9); "Hey, big guy." a little
    wave up at it; "I can't see the stage." (1.7) a hand flapped toward the doors."""
    a = ghost('g_bigguy', ticks(66), 'hold', lively=1.0)
    a.rot('torso', [(0, [-6, 0, 0]), (0.3, [-4, 0, 24], 'easeInOutSine'), (0.7, [-4, 0, 24]), (1.0, [-4, 0, -24], 'easeInOutSine'), (1.3, [-4, 0, -24]), (1.6, [-10, 0, 0], 'easeInOutSine'),
                    (2.6, [-8, 0, 0]), (3.3, [-6, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.3, [-3, 1, 0], 'easeInOutSine'), (0.7, [-3, 1, 0]), (1.0, [3, 1, 0], 'easeInOutSine'), (1.3, [3, 1, 0]), (1.6, [0, 0, 0], 'easeInOutSine'), (3.3, [0, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-8, 0, 10]), (1.3, [-8, 0, 10]), (1.45, [-140, 0, 20], 'easeOutBack'), (1.6, [-140, 0, 34]), (1.75, [-140, 0, 14]), (1.9, [-140, 0, 30]), (2.2, [-90, 0, -10], 'easeInOutSine'),
                    (2.4, [-100, 0, -30]), (2.6, [-90, 0, -10]), (2.8, [-100, 0, -30]), (3.3, [-20, 0, 10], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-8, 0, -10]), (0.4, [20, -30, -14], 'easeInOutSine'), (3.3, [20, -30, -14])], 'lin')
    return a


def g_poke():
    """POKE-2..PERFECTO-4 (2.3 s): one finger, a poke (0.1); a second, harder (0.35): it splits (0.6) and bowls him back a step,
    arms up; four slimes hop past him into the line; he watches them go, one by one."""
    a = ghost('g_poke', ticks(46), 'hold', lively=1.3)
    a.rot('arm_r', [(0, [-20, 0, 10]), (0.1, [-86, 0, 6], 'easeOutQuad'), (0.2, [-70, 0, 6]), (0.35, [-92, 0, 4], 'easeOutQuad'), (0.6, [-80, 0, 6]), (0.7, [-160, 0, 40], 'easeOutExpo'),
                    (1.3, [-150, 0, 36]), (1.7, [-20, 0, 14], 'easeInOutSine'), (2.3, [-14, 0, 12])], 'lin')
    a.rot('arm_l', [(0, [20, -30, -14]), (0.6, [20, -30, -14]), (0.7, [-160, 0, -40], 'easeOutExpo'), (1.3, [-150, 0, -36]), (1.7, [-20, 0, -14], 'easeInOutSine'), (2.3, [-14, 0, -12])], 'lin')
    a.rot('torso', [(0, [-6, 0, 0]), (0.1, [10, 0, 0]), (0.35, [14, 0, 0]), (0.6, [10, 0, 0]), (0.7, [-26, 0, 0], 'easeOutExpo'), (1.2, [-12, 0, 0]), (1.4, [-6, 30, 0], 'easeInOutSine'),
                    (1.7, [-6, 10, 0]), (2.0, [-6, -10, 0]), (2.3, [-6, -24, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.6, [1, 1, 1]), (0.7, [0.9, 1.14, 0.9], 'easeOutExpo'), (1.1, [1, 1, 1])], 'lin')
    return a


def g_perfecto():
    """PERFECTO-4..JEFE+4 (5.7 s): four more in front of him now. The arms drop; "...Perfecto." (0.2) flat, a slow sag; then arms
    folded, fingers drumming on his arm, a sigh, waiting at the very back."""
    a = ghost('g_perfecto', ticks(114), 'hold', [(0, FOLD, None), (0.4, DROOP, 'easeInOutSine'), (5.7, DROOP, None)], lively=0.6)
    a.rot('arm_r', [(0, [-14, 0, 12]), (0.4, [6, 0, 4], 'easeInOutSine'), (1.6, [6, 0, 4]), (2.1, [-64, -50, 0], 'easeInOutSine')]
          + wave(2.4, 5.3, 0.18, [-68, -50, 0], [-62, -46, 0]) + [(5.7, [-64, -50, 0])], 'lin')
    a.rot('arm_l', [(0, [-14, 0, -12]), (0.4, [6, 0, -4], 'easeInOutSine'), (1.6, [6, 0, -4]), (2.1, [-58, 54, 0], 'easeInOutSine'), (5.7, [-58, 54, 0])], 'lin')
    a.rot('torso', [(0, [-6, 0, 0]), (0.4, [14, 0, 0], 'easeInOutSine'), (1.6, [16, 0, 0]), (2.1, [2, 0, 0], 'easeInOutSine'), (3.4, [2, 0, 0]), (3.7, [-6, 0, 0], 'easeInOutSine'),
                    (4.1, [4, 0, 0], 'easeInOutSine'), (5.7, [4, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.4, [1.06, 0.92, 1.06], 'easeInOutSine'), (1.6, [1.06, 0.92, 1.06]), (2.1, [1, 1, 1]), (3.4, [1, 1, 1]), (3.7, [1.04, 1.06, 1.04], 'easeInOutSine'),
                    (4.1, [1.04, 0.94, 1.04], 'easeInOutSine'), (5.7, [1, 1, 1])], 'lin')
    return a


def g_glare():
    """GULL_LOOK-4..GULL_LOOK+30 (1.7 s): eye to eye with the gull, his ticket in its beak: two fingers to his eyes, then at it."""
    a = ghost('g_glare', ticks(34), 'hold', lively=0.9)
    a.rot('arm_r', [(0, [-20, 0, 14]), (0.3, [-130, -40, 0], 'easeInOutSine'), (0.7, [-130, -40, 0]), (0.95, [-120, 0, 10], 'easeOutBack'), (1.7, [-116, 0, 10])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -14]), (0.3, [20, -30, -14], 'easeInOutSine'), (1.7, [20, -30, -14])], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.3, [14, 0, 0]), (0.95, [24, 0, 0], 'easeOutBack'), (1.7, [22, 0, 0])], 'lin')
    return a


def g_told():
    """TOLD-4..ENTER (3.8 s): down by the bouncers on his way in: "Seeee?" (0.2) a thumb back at the doors; "I TOLD you." (1.7) a finger-gun at
    them and a click of the tongue; a little brush of the shoulder, chin up."""
    a = ghost('g_told', ticks(76), 'hold', [(0.0, FOLD, None), (1.6, HALF, 'easeOutBack'), (3.8, HALF, None)], lively=1.2)
    a.rot('arm_r', [(0.0, [-20, 0, 12]), (0.3, [-80, 0, -40], 'easeOutBack'), (1.4, [-80, 0, -40]), (1.7, [-90, 0, 40], 'easeInOutSine'), (1.98, [-110, 0, 40], 'easeOutQuad'), (2.6, [-96, 0, 40]),
                    (3.1, [-110, 40, 0], 'easeInOutSine'), (3.4, [-100, 50, 0]), (3.8, [-20, 0, 12], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0.0, [-20, 0, -12]), (0.771, [20, -30, -14], 'easeInOutSine'), (3.8, [20, -30, -14])], 'lin')
    a.rot('torso', [(0.0, [0, 0, 0]), (0.3, [-4, 20, 0], 'easeOutBack'), (1.7, [-8, -10, 0], 'easeInOutSine'), (1.98, [-12, -10, 0]), (3.4, [-10, 10, 4], 'easeInOutSine'), (3.8, [-10, 0, 0])], 'lin')
    a.scale('body', [(0.0, [1, 1, 1]), (1.7, [1.03, 1.06, 1.03], 'easeOutBack'), (3.8, [1.03, 1.06, 1.03])], 'lin')
    return a


def g_crossed():
    """WAIT_LINE-4..SIDLE-2 (3.6 s): set down at the very back: arms crossed hard, chin up; "Fine." (0.2) a turn of the head away;
    "I will WAIT." (0.6) a nod on WAIT; then the waiting: a tap of the fingers, a glance up the line, a sigh."""
    a = ghost('g_crossed', ticks(72), 'hold', [(0, FOLD, None), (3.6, FOLD, None)], lively=0.9)
    a.rot('arm_r', [(0, [-10, 0, 10]), (0.25, [-66, -52, 0], 'easeOutBack')] + wave(1.6, 3.0, 0.16, [-70, -52, 0], [-62, -48, 0]) + [(3.6, [-66, -52, 0])], 'lin')
    a.rot('arm_l', [(0, [-10, 0, -10]), (0.25, [-60, 56, 0], 'easeOutBack'), (3.6, [-60, 56, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.2, [-10, -26, 0], 'easeOutBack'), (0.6, [-12, -26, 0]), (0.8, [-4, -26, 0], 'easeOutQuad'), (1.0, [-10, -26, 0]),
                    (1.6, [-8, -20, 0], 'easeInOutSine'), (2.2, [-6, 18, 0], 'easeInOutSine'), (2.7, [-6, 18, 0]), (3.1, [4, 0, 0], 'easeInOutSine'), (3.6, [2, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.25, [1.04, 1.06, 1.04], 'easeOutBack'), (3.0, [1.04, 1.06, 1.04]), (3.3, [1.05, 0.93, 1.05], 'easeInOutSine'), (3.6, [1, 1, 1])], 'lin')
    return a


def g_sidle():
    """SIDLE-2..SPLIT-12 (3.0 s): not waiting at all. A lean to his left round the slime (0.1-0.5), up on his toes: it hops into his
    way (0.9), he jerks back; a lean to the right (1.6-2.0): it hops again (2.4), back again; a long flat look at it (2.5-3.0)."""
    a = ghost('g_sidle', ticks(60), 'hold', [(0, FOLD, None), (3.0, FOLD, None)], lively=1.1)
    a.rot('arm_r', [(0, [-66, -52, 0]), (0.3, [-20, 0, 30], 'easeInOutSine'), (0.9, [-20, 0, 30]), (1.0, [-50, -20, 10], 'easeOutBack'), (1.5, [-30, 0, 20], 'easeInOutSine'),
                    (2.0, [-60, 0, 60], 'easeInOutSine'), (2.4, [-60, 0, 60]), (2.5, [-30, 0, 20], 'easeOutBack'), (3.0, [-20, 0, 14], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-60, 56, 0]), (0.3, [-60, 0, -60], 'easeInOutSine'), (0.9, [-60, 0, -60]), (1.0, [-30, 0, -20], 'easeOutBack'), (1.5, [-30, 0, -20]),
                    (2.0, [-20, 0, -30], 'easeInOutSine'), (2.4, [-20, 0, -30]), (2.5, [-50, 20, -10], 'easeOutBack'), (3.0, [-20, 0, -14], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.5, [6, 10, -22], 'easeInOutSine'), (0.9, [6, 10, -24]), (1.05, [-10, 0, 4], 'easeOutBack'), (1.5, [-4, 0, 0], 'easeInOutSine'),
                    (2.0, [6, -10, 22], 'easeInOutSine'), (2.4, [6, -10, 24]), (2.55, [-10, 0, -4], 'easeOutBack'), (3.0, [-2, 0, 0], 'easeInOutSine')], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.5, [0, 1.5, 0], 'easeInOutSine'), (0.9, [0, 1.5, 0]), (1.05, [0, 0, 0], 'easeOutQuad'), (2.0, [0, 1.5, 0], 'easeInOutSine'), (2.4, [0, 1.5, 0]),
                   (2.55, [0, 0, 0], 'easeOutQuad'), (3.0, [0, 0, 0])], 'lin')
    return a


def g_thanks():
    """NEXT+3..PALM-2 (1.0 s): the rope is down and the door is open. For him! A hand to his heart, a nod to one of them, a nod to the other, chin up, and in."""
    a = ghost('g_thanks', 1.2, 'hold', [(0, FOLD, None), (0.3, HALF, 'easeOutBack'), (1.2, HALF, None)], lively=1.2)
    a.rot('arm_r', [(0, [-20, 0, 12]), (0.22, [-84, -58, 0], 'easeOutBack'), (0.7, [-80, -56, 0]), (1.0, [-20, 0, 24], 'easeInOutSine'), (1.2, [-16, 0, 20])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -12]), (0.3, [-6, 0, -44], 'easeOutBack'), (0.8, [-10, 0, -40]), (1.2, [14, 0, -22])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.25, [18, 20, 0], 'easeOutQuad'), (0.4, [2, 14, 0]), (0.6, [18, -20, 0], 'easeOutQuad'), (0.78, [0, -10, 0]), (1.0, [-10, 0, 0], 'easeOutBack'), (1.2, [-8, 0, 0])], 'lin')
    return a


def g_palmed():
    """PALM-2..HOGGO+11 (1.4 s): nose first into a hand the size of his head. Bent back off it, stock still; the eyes go to it; one finger comes up and tries it. It does not move."""
    a = ghost('g_palmed', 1.5, 'hold', [(0, HALF, None), (0.1, DROOP, 'easeOutExpo'), (1.5, DROOP, None)], lively=0.7)
    a.scale('root', [(0, [1, 1, 1]), (0.07, [1.08, 0.94, 0.82], 'easeOutQuad'), (0.24, [1, 1.03, 1], 'easeOutBack'), (1.5, [1, 1, 1])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.07, [0, 0, -1.4], 'easeOutQuad'), (0.3, [0, 0, 2], 'easeOutBack'), (1.5, [0, 0, 2])], 'lin')
    a.rot('torso', [(0, [-8, 0, 0]), (0.07, [8, 0, 0]), (0.24, [-22, 0, 0], 'easeOutBack'), (0.7, [-18, 0, 0]), (1.0, [-12, 0, 9], 'easeInOutSine'), (1.5, [-12, 0, 9])], 'lin')
    a.rot('arm_r', [(0, [-16, 0, 20]), (0.12, [-10, 0, 58], 'easeOutExpo'), (0.6, [-6, 0, 20]), (0.86, [-92, 0, 2], 'easeInOutSine'), (0.96, [-78, 0, 2]), (1.08, [-94, 0, 2]), (1.2, [-80, 0, 2]), (1.5, [-84, 0, 2])], 'lin')
    a.rot('arm_l', [(0, [14, 0, -22]), (0.12, [-10, 0, -58], 'easeOutExpo'), (0.6, [-4, 0, -14], 'easeInOutSine'), (1.5, [-4, 0, -14])], 'lin')
    return a


def g_duck():
    """HOGGO+11..JAM-6 (2.2 s): something the size of a truck goes by where he was: back in a squawk, arms over his head, down as small as he goes; one eye out as the back end passes; up."""
    a = ghost('g_duck', 2.2, 'hold', [(0, DROOP, None), (0.12, SPREAD, 'easeOutExpo'), (0.45, FOLD, None), (2.2, FOLD, None)], lively=1.6)
    a.scale('root', [(0, [1, 1, 1]), (0.12, [0.86, 1.2, 0.86], 'easeOutExpo'), (0.5, [1.16, 0.74, 1.16], 'easeInOutSine'), (1.3, [1.14, 0.76, 1.14]), (1.7, [1.04, 0.92, 1.04], 'easeInOutSine'), (2.2, [1, 1, 1], 'easeInOutSine')], 'lin')
    a.rot('arm_r', [(0, [-84, 0, 2]), (0.12, [-160, 0, 60], 'easeOutExpo'), (0.5, [-150, -44, 0], 'easeInOutSine'), (1.3, [-148, -44, 0]), (1.8, [-60, -20, 10], 'easeInOutSine'), (2.2, [-20, 0, 14])], 'lin')
    a.rot('arm_l', [(0, [-4, 0, -14]), (0.12, [-160, 0, -60], 'easeOutExpo'), (0.5, [-150, 44, 0], 'easeInOutSine'), (1.3, [-148, 44, 0]), (1.8, [-60, 20, -10], 'easeInOutSine'), (2.2, [-20, 0, -14])], 'lin')
    a.rot('torso', [(0, [-12, 0, 0]), (0.12, [-26, 0, 0], 'easeOutExpo'), (0.5, [26, 0, 0], 'easeInOutSine')] + shake(0.6, 1.25, [26, 0, 0], [3, 0, 4]) + [(1.6, [14, 16, 6], 'easeInOutSine'), (2.2, [4, 10, 0], 'easeInOutSine')], 'lin')
    return a


def g_fit():
    """FIT-4..BACK_LOOK (2.9 s): "HIM?!": the whole arm thrown at it, all of him after it, a hop; "He doesn't even FIT!" (0.95): both hands show how wide the door is, and how wide IT is, and drop."""
    a = ghost('g_fit', 3.1, 'hold', [(0, FOLD, None), (0.149, SPREAD, 'easeOutExpo'), (3.1, HALF, 'easeInOutSine')], lively=1.8)
    a.rot('arm_r', [(0, [-20, 0, 14]), (0.075, [-10, 0, 70]), (0.187, [-98, 0, -4], 'easeOutExpo')] + shake(0.3, 0.75, [-98, 0, -4], [4, 0, 3]) + [(0.9, [-92, -18, 0], 'easeInOutSine'), (1.25, [-90, -14, 0]), (1.6, [-80, 0, 72], 'easeOutBack'), (1.9, [-84, 0, 62]),
                    (2.1, [-80, 0, 76]), (2.6, [-10, 0, 18], 'easeInQuad'), (3.1, [-6, 0, 10])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -14]), (0.187, [20, 0, -50], 'easeOutExpo'), (0.7, [16, 0, -46]), (0.9, [-92, 18, 0], 'easeInOutSine'), (1.25, [-90, 14, 0]), (1.6, [-80, 0, -72], 'easeOutBack'), (1.9, [-84, 0, -62]), (2.1, [-80, 0, -76]),
                    (2.6, [-10, 0, -18], 'easeInQuad'), (3.1, [-6, 0, -10])], 'lin')
    a.rot('torso', [(0, [4, 0, 0]), (0.075, [-14, 20, 0]), (0.187, [20, -14, 0], 'easeOutExpo'), (0.7, [16, -12, 0]), (0.9, [8, 0, 0], 'easeInOutSine'), (1.6, [-16, 0, 0], 'easeOutBack'), (2.1, [-14, 0, 5]), (2.6, [12, 0, 0], 'easeInOutSine'), (3.1, [8, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.187, [0, 4, 0], 'easeOutQuad'), (0.355, [0, 0, 0], 'easeInQuad'), (1.39, [0, 0, 0]), (1.65, [0, 3.5, 0], 'easeOutQuad'), (1.85, [0, 0, 0], 'easeInQuad'), (3.1, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.187, [1.02, 1.12, 1.02], 'easeOutExpo'), (0.9, [0.98, 1, 0.98]), (1.6, [1.1, 1.08, 1.1], 'easeOutBack'), (2.6, [1.04, 0.94, 1.04], 'easeInOutSine'), (3.1, [1, 0.97, 1])], 'lin')
    return a


def g_notlast():
    """TINY+14..JEFE (3.0 s): something behind him. A look over his shoulder, down, further down; back to the front; he straightens up. He is not last."""
    a = ghost('g_notlast', 3.0, 'hold', [(0, DROOP, None), (1.6, DROOP, None), (1.9, HALF, 'easeOutBack'), (3.0, FOLD, 'easeInOutSine')], lively=0.8)
    a.rot('torso', [(0, [4, 0, 0]), (0.3, [4, 58, 4], 'easeInOutSine'), (0.6, [6, 60, 4]), (0.85, [22, 66, 10], 'easeInOutSine'), (1.35, [22, 66, 10]), (1.7, [0, 0, 0], 'easeInOutSine'), (1.95, [-14, 0, 0], 'easeOutBack'), (3.0, [-10, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-64, -50, 0]), (0.3, [-20, -10, 14], 'easeInOutSine'), (1.5, [-16, 0, 16]), (1.95, [-70, 40, 0], 'easeOutBack'), (2.2, [-50, 30, 0]), (2.6, [-10, 0, 16], 'easeInOutSine'), (3.0, [-8, 0, 14])], 'lin')
    a.rot('arm_l', [(0, [-58, 54, 0]), (0.3, [-20, 10, -14], 'easeInOutSine'), (1.5, [-16, 0, -16]), (1.95, [-70, -40, 0], 'easeOutBack'), (2.2, [-50, -30, 0]), (2.6, [-10, 0, -16], 'easeInOutSine'), (3.0, [-8, 0, -14])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.7, [1.03, 0.96, 1.03]), (1.95, [1.05, 1.1, 1.05], 'easeOutBack'), (3.0, [1.04, 1.07, 1.04])], 'lin')
    return a


def g_royal():
    """BACKUP+6..TOLD_AT (4 s loop): past every single one of them: chin up, a royal wave from the wrist to this side, a blown kiss to that one."""
    a = ghost('g_royal', 4.0, True, [(0, HALF, None), (4.0, HALF, None)], trail=12, lively=1.2)
    a.rot('arm_r', [(0, [-130, 0, 40])] + [(round(0.2 + 0.2 * i, 3), [-130, 24 * (1 if i % 2 else -1), 40]) for i in range(8)] + [(2.0, [-120, 0, 30]), (2.6, [-70, -20, 10], 'easeInOutSine'), (3.4, [-60, -10, 14]), (4.0, [-130, 0, 40], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [10, 0, -24]), (1.8, [8, 0, -26]), (2.15, [-124, 44, 0], 'easeInOutSine'), (2.45, [-124, 44, 0]), (2.75, [-96, 0, -58], 'easeOutBack'), (3.2, [-90, 0, -56]), (3.7, [0, 0, -26], 'easeInOutSine'), (4.0, [10, 0, -24])], 'lin')
    a.rot('torso', [(0, [-7, -14, 2]), (1.7, [-8, -16, 2]), (2.2, [-4, 12, -2], 'easeInOutSine'), (2.75, [1, 18, -2], 'easeOutBack'), (3.4, [-5, 12, -2]), (4.0, [-7, -14, 2], 'easeInOutSine')], 'lin')
    a.pos('root', [(0, [0, 0, 0])] + wave(0.5, 3.5, 0.5, [0, 1.4, 0], [0, 0, 0]) + [(4.0, [0, 0, 0])], 'lin')
    return a


def g_closeit():
    """CLOSEIT-3..PREP (4.4 s): "Wait, wait." (0.6-1.2) both palms up at him, a pat with each; "Close it." (1.45-2.0) shut, a hand to each leaf; then "...I'm making an ENTRANCE." (2.1-3.4): opened out in the air in front of them, slowly, the whole word."""
    a = ghost('g_closeit', 4.4, 'hold', [(0.0, FOLD, None), (2.4, FOLD, None), (2.95, SPREAD, 'easeInOutSine'), (4.4, SPREAD, None)], lively=1.1)
    for side, s in (('arm_r', 1), ('arm_l', -1)):
        late = 0 if s > 0 else 0.05
        a.rot(side, [(0.0, [-30, 0, 14 * s]), (round(0.45 + late, 3), [-108, 0, 26 * s], 'easeOutBack'), (0.72, [-92, 0, 24 * s], 'easeInOutSine'), (round(0.9 + late, 3), [-112, 0, 26 * s], 'easeOutBack'), (1.3, [-100, 0, 24 * s]), (1.45, [-96, 0, 62 * s], 'easeInOutSine'),
                     (round(1.72 + late, 3), [-94, 0, 8 * s], 'easeInOutSine'), (2.1, [-92, 0, 8 * s]), (2.4, [-108, 0, 24 * s], 'easeInOutSine'), (3.1, [-104, 0, 84 * s], 'easeInOutSine'), (4.4, [-98, 0, 88 * s])], 'lin')
    a.rot('torso', [(0.0, [-6, 0, 0]), (0.45, [6, 0, 0], 'easeOutBack'), (0.72, [2, 0, 0]), (0.9, [8, 0, 0], 'easeOutBack'), (1.3, [4, 0, 0]), (1.72, [12, 0, 0], 'easeInOutSine'), (2.1, [10, 0, 0]), (2.4, [6, 0, -5], 'easeInOutSine'), (3.1, [-14, 0, 0], 'easeInOutSine'), (4.4, [-16, 0, 0])], 'lin')
    a.scale('body', [(0.0, [1, 1, 1]), (2.3, [1, 0.97, 1], 'easeInOutSine'), (3.1, [1.06, 1.1, 1.06], 'easeInOutSine'), (4.4, [1.06, 1.1, 1.06])], 'lin')
    return a


def g_adored():
    """AUTOGRAPH-18..BOO2+2 (5.1 s), to a line that wants his head: for HIM? the hands to his chest (0.4); "Yes, yes," (1.0-1.5) patting the noise down, one hand and the other; "I love you TOO!" (1.6-2.4) both arms
    flung open to all of them; "...Autographs" (2.9-3.6) a name signed in the air, "AFTER the show." (3.7-4.3) one finger, and a bow."""
    a = ghost('g_adored', 5.1, 'hold', [(0, FOLD, None), (1.6, FOLD, None), (1.9, SPREAD, 'easeOutBack'), (2.7, SPREAD, None), (3.1, HALF, 'easeInOutSine'), (5.1, HALF, None)], lively=1.2)
    a.rot('arm_r', [(0, [-20, 0, 14]), (0.42, [-74, 0, 14], 'easeInOutSine'), (0.85, [-74, 0, 16]), (1.02, [-112, 0, 34], 'easeOutBack'), (1.2, [-84, 0, 34], 'easeInOutSine'), (1.45, [-104, 0, 36], 'easeInOutSine'), (1.65, [-80, 0, 20], 'easeInOutSine'), (1.95, [-122, 0, 78], 'easeOutBack'), (2.6, [-118, 0, 74]),
                    (2.9, [-116, 0, 30], 'easeInOutSine'), (3.02, [-128, 0, 14]), (3.14, [-104, 0, 22]), (3.26, [-128, 0, 30]), (3.38, [-104, 0, 38]), (3.55, [-122, 0, 60], 'easeOutQuad'), (3.82, [-150, 0, 20], 'easeOutBack'), (4.02, [-136, 0, 22]), (4.2, [-152, 0, 18], 'easeOutBack'), (4.6, [-146, 0, 20]), (5.1, [-90, 0, 34], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -14]), (0.5, [-70, 0, -14], 'easeInOutSine'), (0.95, [-72, 0, -16]), (1.12, [-90, 0, -36], 'easeInOutSine'), (1.28, [-114, 0, -34], 'easeOutBack'), (1.5, [-82, 0, -30], 'easeInOutSine'), (1.7, [-80, 0, -20]), (2.0, [-122, 0, -78], 'easeOutBack'), (2.6, [-116, 0, -74]),
                    (3.0, [-60, 0, -26], 'easeInOutSine'), (3.6, [-58, 0, -24]), (3.9, [-12, 0, -34], 'easeInOutSine'), (5.1, [-10, 0, -30])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.42, [-10, 0, 6], 'easeInOutSine'), (0.85, [-8, 0, 8]), (1.1, [4, 0, -5], 'easeInOutSine'), (1.35, [4, 0, 5], 'easeInOutSine'), (1.65, [8, 0, 0], 'easeInOutSine'), (1.95, [-18, 0, 0], 'easeOutBack'), (2.6, [-14, 0, 0]), (3.0, [6, 0, -7], 'easeInOutSine'), (3.6, [6, 0, -5]),
                    (3.85, [-6, 0, 6], 'easeOutBack'), (4.4, [-4, 0, 6]), (4.8, [22, 0, 0], 'easeInOutSine'), (5.1, [10, 0, 0], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.42, [1.02, 1.06, 1.02], 'easeInOutSine'), (1.6, [1.02, 0.96, 1.02], 'easeInOutSine'), (1.95, [1.05, 1.1, 1.05], 'easeOutBack'), (3.0, [1, 1, 1], 'easeInOutSine'), (5.1, [1, 1, 1])], 'lin')
    return a


def g_ready():
    """PREP..ROOM-8 (2.8 s), to himself, like a boxer in his corner: arms shaken loose, two hops from side to side (0-0.8); the neck, one way, the other (0.95, 1.2); both hands up his face and over his head (1.35-1.7); a long breath in, taller and taller (1.75-2.2);
    round to the doors, down and back, wound up (2.4-2.8)."""
    a = ghost('g_ready', 2.8, 'hold', [(0, FOLD, None), (1.7, FOLD, None), (2.2, SPREAD, 'easeInOutSine'), (2.6, DROOP, 'easeInOutSine'), (2.8, DROOP, None)], lively=1.6)
    loose = [(round(0.08 * i, 3), [-14 + 10 * (i % 2), 0, 26 + 16 * (1 if i % 2 else -1)]) for i in range(11)]
    a.rot('arm_r', loose + [(1.0, [-6, 0, 12]), (1.3, [-20, 0, 12]), (1.45, [-128, -40, 0], 'easeInOutSine'), (1.7, [-172, -20, 0]), (1.85, [-20, 0, 20], 'easeInOutSine'), (2.2, [-16, 0, 48], 'easeInOutSine'), (2.55, [40, 0, 40], 'easeInOutSine'), (2.8, [48, 0, 44])], 'lin')
    a.rot('arm_l', [(t, [v[0], 0, -v[2]]) for t, v in loose] + [(1.0, [-6, 0, -12]), (1.3, [-20, 0, -12]), (1.45, [-128, 40, 0], 'easeInOutSine'), (1.7, [-172, 20, 0]), (1.85, [-20, 0, -20], 'easeInOutSine'), (2.2, [-16, 0, -48], 'easeInOutSine'), (2.55, [40, 0, -40], 'easeInOutSine'), (2.8, [48, 0, -44])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.2, [2, 0, 10]), (0.4, [2, 0, -10]), (0.6, [2, 0, 10]), (0.8, [2, 0, -8]), (0.95, [0, 0, 24], 'easeOutBack'), (1.08, [0, 0, 20]), (1.2, [0, 0, -24], 'easeOutBack'), (1.32, [0, 0, -18]), (1.45, [10, 0, 0], 'easeInOutSine'), (1.7, [-10, 0, 0]),
                    (2.2, [-18, 0, 0], 'easeInOutSine'), (2.55, [26, 0, 0], 'easeInOutSine'), (2.8, [30, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.2, [3, 2, 0]), (0.4, [-3, 0, 0]), (0.6, [3, 2, 0]), (0.8, [0, 0, 0]), (2.8, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.72, [1, 0.97, 1]), (2.2, [1.12, 1.16, 1.12], 'easeInOutSine'), (2.55, [1.08, 0.88, 1.08], 'easeInOutSine'), (2.8, [1.1, 0.84, 1.1])], 'lin')
    return a


def g_charge():
    """ROOM-8..GREET1-5 (0.65 s): shoulder first through both doors (0.4), spinning out of it, arms wrapped round himself."""
    a = ghost('g_charge', 0.7, 'hold', [(0, DROOP, None), (0.36, FOLD, None), (0.7, FOLD, None)], streams=[(0, 4), (0.4, 26), (0.7, 12)], lively=1.0)
    a.rot('arm_r', [(0, [48, 0, 44]), (0.3, [-60, -60, 0], 'easeInQuad'), (0.7, [-70, -64, 0])], 'lin')
    a.rot('arm_l', [(0, [48, 0, -44]), (0.3, [-60, 60, 0], 'easeInQuad'), (0.7, [-66, 66, 0])], 'lin')
    a.rot('torso', [(0, [30, 0, 0]), (0.3, [22, 40, 0], 'easeInQuad'), (0.42, [30, 0, 0]), (0.7, [20, -14, 0], 'easeOutQuad')], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (0.36, [0, 0, 0]), (0.68, [0, -360, 0], 'easeOutQuad'), (0.7, [0, -360, 0])], 'lin')
    a.scale('body', [(0, [1.1, 0.84, 1.1]), (0.34, [0.92, 1.1, 0.92], 'easeInQuad'), (0.42, [1.12, 0.9, 1.12]), (0.7, [1.06, 0.88, 1.06])], 'lin')
    return a


def g_buenas():
    """GREET1-5..MISSME-3 (1.7 s): "BUENAS": down small, everything held in, and flung open: arms, wings, chest, head right back (0.25), up off the floor; the hands shaking with it all the way through "NOCHES!"; a stamp down (1.15)."""
    a = ghost('g_buenas', 2.4, 'hold', [(0, FOLD, None), (0.145, FOLD, None), (0.435, SPREAD, 'easeOutExpo'), (2.4, SPREAD, None)], lively=2.2)
    a.rot('arm_r', [(0, [-96, 0, 14]), (0.174, [-88, 0, 12]), (0.406, [-128, 0, 84], 'easeOutBack')] + shake(0.4, 1.45, [-126, 0, 80], [5, 0, 5]) + [(1.6, [-100, 0, 92], 'easeOutQuad'), (1.788, [-120, 0, 84]), (2.4, [-118, 0, 80])], 'lin')
    a.rot('arm_l', [(0, [-94, 0, -14]), (0.174, [-86, 0, -12]), (0.406, [-128, 0, -84], 'easeOutBack')] + shake(0.4, 1.45, [-126, 0, -80], [5, 0, 5]) + [(1.6, [-100, 0, -92], 'easeOutQuad'), (1.788, [-120, 0, -84]), (2.4, [-118, 0, -80])], 'lin')
    a.rot('torso', [(0, [20, 0, 0]), (0.174, [28, 0, 0]), (0.406, [-28, 0, 0], 'easeOutBack')] + shake(0.4, 1.4, [-24, 0, 0], [2, 0, 3]) + [(1.6, [-6, 0, 0], 'easeOutQuad'), (1.788, [-16, 0, 0], 'easeOutBack'), (2.4, [-14, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.174, [0, -1, 0]), (0.435, [0, 9, 0], 'easeOutQuad'), (1.45, [0, 8, 0]), (1.6, [0, -1, 0], 'easeInQuad'), (1.741, [0, 0, 0], 'easeOutBack'), (2.4, [0, 0, 0])], 'lin')
    a.scale('root', [(0, [1.06, 0.9, 1.06]), (0.174, [1.16, 0.76, 1.16]), (0.406, [0.88, 1.2, 0.88], 'easeOutQuad'), (0.725, [1.02, 1.04, 1.02]), (1.45, [1, 1.04, 1]), (1.6, [1.16, 0.82, 1.16], 'easeOutQuad'), (1.76, [0.98, 1.05, 0.98], 'easeOutBack'), (2.4, [1, 1, 1])], 'lin')
    return a


def g_missme():
    """MISSME-3..LOVE-6 (2.4 s): "Did you": down and in at them, both hands to his own chest; "MISS": (0.45) up on it, one arm round over his head like a bullring; "me?!": both hands out for it, come on, come on, louder."""
    a = ghost('g_missme', 3.0, 'hold', [(0, SPREAD, None), (0.2, HALF, 'easeInOutSine'), (0.5, SPREAD, 'easeOutBack'), (3.0, SPREAD, None)], lively=1.8)
    a.rot('arm_r', [(0, [-118, 0, 80]), (0.2, [-96, 0, 18], 'easeInOutSine'), (0.38, [-92, 0, 16]), (0.6, [-172, 0, 24], 'easeOutBack'), (0.85, [-160, 0, 44])] + wave(1.05, 2.6, 0.2, [-110, 0, 62], [-140, 0, 50]) + [(3.0, [-120, 0, 60])], 'lin')
    a.rot('arm_l', [(0, [-118, 0, -80]), (0.2, [-96, 0, -18], 'easeInOutSine'), (0.38, [-92, 0, -16]), (0.6, [-96, 0, -86], 'easeOutBack'), (0.85, [-100, 0, -80])] + wave(1.05, 2.6, 0.2, [-110, 0, -62], [-140, 0, -50]) + [(3.0, [-120, 0, -60])], 'lin')
    a.rot('torso', [(0, [-14, 0, 0]), (0.2, [22, 0, 0], 'easeOutQuad'), (0.38, [20, 10, 0]), (0.6, [-20, -16, 6], 'easeOutBack'), (0.95, [-10, -8, 4])] + wave(1.05, 2.6, 0.2, [10, 14, 0], [-6, -14, 0]) + [(3.0, [-10, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.38, [0, -1, 0]), (0.6, [0, 6, 0], 'easeOutQuad'), (0.82, [0, 0, 0], 'easeInQuad')] + wave(1.05, 2.6, 0.2, [0, 1.6, 0], [0, 0, 0]) + [(3.0, [0, 0, 0])], 'lin')
    return a


ACT3 = [g_adored, g_thanks, g_palmed, g_duck, g_fit, g_notlast, g_royal, g_closeit, g_ready, g_charge, g_buenas, g_missme, g_getout, g_cars, g_roofpat, g_vip, g_present, g_snatched,
        g_gentlemen, g_wait, g_ego, g_whoami, g_dangle, g_plonk, g_crossed, g_sidle, g_poke, g_perfecto, g_glare, g_told]


# ===================================================================== Act IV, the party (finale/Room; docs/FINALE.md §9)

def g_love():
    """ROOM+2..ROADIE (3.6 s): in through the doors to the roar: "Listen to them." (0.7) a hand cupped to his ear, leaning into it;
    "They LOVE me." (1.8) arms flung wide, chest out, head back, basking."""
    a = ghost('g_love', 3.6, 'hold', [(0, FOLD, None), (1.7, FOLD, None), (1.95, SPREAD, 'easeOutBack'), (3.6, SPREAD, None)], lively=1.3)
    a.rot('arm_r', [(0, [-20, 0, 12]), (0.5, [-110, -60, 0], 'easeInOutSine'), (1.5, [-110, -60, 0]), (1.85, [-150, 0, 70], 'easeOutBack'), (3.6, [-146, 0, 66])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -12]), (0.5, [-10, 0, -20]), (1.5, [-10, 0, -20]), (1.66, [-78, 0, -58], 'easeInOutSine'), (1.85, [-150, 0, -70], 'easeOutBack'), (3.6, [-146, 0, -66])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.5, [6, 0, -14], 'easeInOutSine'), (1.5, [6, 0, -16]), (1.85, [-22, 0, 0], 'easeOutBack'), (2.6, [-18, 0, 3]), (3.6, [-20, 0, -3])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.85, [1.05, 1.1, 1.05], 'easeOutBack'), (3.6, [1.04, 1.08, 1.04])], 'lin')
    return a


def g_huh():
    """ROADIE..T_PAT (1.7 s): the arms come down; a look left, right: every back is to him. The shoulders drop."""
    a = ghost('g_huh', 1.7, 'hold', [(0, SPREAD, None), (0.4, FOLD, 'easeInOutSine'), (1.2, FOLD, None), (1.7, DROOP, 'easeInOutSine')], lively=0.8)
    a.rot('arm_r', [(0, [-146, 0, 66]), (0.4, [-30, 0, 30], 'easeInOutSine'), (1.2, [-26, 0, 26]), (1.7, [-6, 0, 8], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-146, 0, -66]), (0.4, [-30, 0, -30], 'easeInOutSine'), (1.2, [-26, 0, -26]), (1.7, [-6, 0, -8], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [-20, 0, 0]), (0.4, [0, 22, 0], 'easeInOutSine'), (0.8, [0, -22, 0], 'easeInOutSine'), (1.1, [2, 0, 0]), (1.7, [10, 0, 0], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [1.04, 1.08, 1.04]), (1.1, [1, 1, 1]), (1.7, [1.04, 0.93, 1.04], 'easeInOutSine')], 'lin')
    return a


def g_coin():
    """TENON-2..SLAM (1.8 s): "Ten on the big one!": a coin slapped down on the table (0.35), a finger jabbed at the Enforcer."""
    a = ghost('g_coin', 1.8, 'hold', lively=1.3)
    a.rot('arm_r', [(0, [-20, 0, 12]), (0.2, [-150, 0, 16], 'easeOutQuad'), (0.35, [-56, 0, 10], 'easeInExpo'), (0.7, [-60, 0, 10]), (1.0, [-96, -30, -20], 'easeOutBack'),
                    (1.25, [-90, -30, -20]), (1.4, [-96, -30, -20]), (1.8, [-90, -30, -20])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -12]), (0.35, [20, -30, -14], 'easeInOutSine'), (1.8, [20, -30, -14])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.2, [-10, 0, 0]), (0.35, [24, 0, 0], 'easeInExpo'), (0.8, [10, 0, 0]), (1.0, [-6, 16, 0], 'easeOutBack'), (1.8, [-4, 16, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.35, [1.08, 0.9, 1.08], 'easeInExpo'), (0.6, [1, 1, 1])], 'lin')
    return a


def g_cheer():
    """1.6 s, held. Both fists up, a bounce (the arm through the table; Paimon's burst: the same jolt)."""
    a = ghost('g_cheer', 1.6, 'hold', [(0, FOLD, None), (0.15, SPREAD, 'easeOutBack'), (1.6, SPREAD, None)], lively=1.5)
    a.rot('arm_r', [(0, [-30, 0, 12]), (0.15, [-170, 0, 30], 'easeOutBack')] + wave(0.35, 1.4, 0.18, [-160, 0, 24], [-174, 0, 34]) + [(1.6, [-166, 0, 28])], 'lin')
    a.rot('arm_l', [(0, [-30, 0, -12]), (0.15, [-170, 0, -30], 'easeOutBack')] + wave(0.35, 1.4, 0.18, [-174, 0, -34], [-160, 0, -24]) + [(1.6, [-166, 0, -28])], 'lin')
    a.rot('torso', [(0, [4, 0, 0]), (0.15, [-16, 0, 0], 'easeOutBack'), (1.6, [-12, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0])] + wave(0.15, 1.4, 0.18, [0, 3, 0], [0, 0, 0]) + [(1.6, [0, 0, 0])], 'lin')
    return a


def g_photobomb():
    """FLASH-7..STRIP+24 (2.4 s): slid into the corner of the frame at the last moment: a peace sign by his grin, the other arm hooked
    round nobody, leaning into the shot; held through the flash; then a wink of a nod."""
    a = ghost('g_photobomb', 2.4, 'hold', [(0, FOLD, None), (0.25, HALF, 'easeOutBack'), (2.4, HALF, None)], lively=0.6)
    a.rot('arm_r', [(0, [-20, 0, 12]), (0.25, [-150, -40, -20], 'easeOutBack'), (2.4, [-148, -40, -20])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -12]), (0.25, [-90, 40, -70], 'easeOutBack'), (2.4, [-90, 40, -70])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.25, [6, -10, -18], 'easeOutBack'), (1.8, [6, -10, -18]), (2.1, [10, -10, -14], 'easeOutQuad'), (2.4, [6, -10, -18])], 'lin')
    return a


def g_shh():
    """1.6 s, held. A finger to his lips, down small, looking about (hide and seek; Scylla's hush)."""
    a = ghost('g_shh', 1.6, 'hold', [(0, FOLD, None), (1.6, DROOP, None)], lively=1.0)
    a.rot('arm_r', [(0, [-20, 0, 12]), (0.3, [-128, -46, 0], 'easeOutBack'), (1.6, [-126, -46, 0])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -12]), (0.3, [-20, 0, -30], 'easeInOutSine'), (1.6, [-20, 0, -30])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.3, [16, 14, 0], 'easeInOutSine'), (0.8, [16, -14, 0], 'easeInOutSine'), (1.3, [16, 6, 0], 'easeInOutSine'), (1.6, [16, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.3, [1.05, 0.9, 1.05], 'easeInOutSine'), (1.6, [1.05, 0.9, 1.05])], 'lin')
    return a


def g_skewer():
    """SKEWER-4..SKEWER+44 (2.4 s): a skewer off the Monstrosity's back: up to his nose, a long sniff (0.5), a bite (it goes through),
    chewing nothing, and a thumbs up to the imps anyway (1.6)."""
    a = ghost('g_skewer', 2.4, 'hold', lively=1.2)
    a.rot('arm_r', [(0, [-30, 0, 12]), (0.3, [-100, -30, 0], 'easeInOutSine'), (0.5, [-112, -36, 0]), (0.9, [-112, -36, 0]), (1.05, [-122, -40, 0], 'easeOutQuad'),
                    (1.2, [-104, -36, 0]), (1.5, [-100, -30, 0]), (2.4, [-80, -20, 6])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -12]), (1.4, [-20, 0, -12]), (1.65, [-90, 20, -40], 'easeOutBack'), (2.4, [-88, 20, -40])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.5, [10, 0, 0], 'easeInOutSine'), (0.75, [-6, 0, 0], 'easeInOutSine'), (1.05, [14, 0, 0], 'easeOutQuad'), (1.3, [6, 0, 4])]
          + wave(1.3, 1.6, 0.1, [6, 0, 4], [6, 0, -4]) + [(1.7, [-6, 0, 0], 'easeOutBack'), (2.4, [-4, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.5, [1.04, 1.07, 1.04], 'easeInOutSine'), (0.75, [1, 1, 1])], 'lin')
    return a


def g_limbo():
    """LOWER+8..ERUPT+4 (5.0 s): a look at the broom on the floor (0-1.0), a crack of the neck, up he floats, lays himself back flat in the
    air (1.1-1.6), arms at his sides, and drifts under at ankle height; up again, arms wide (4.6-5.0)."""
    a = ghost('g_limbo', 5.0, 'hold', [(0, FOLD, None), (4.6, FOLD, None), (5.0, SPREAD, 'easeOutBack')], trail=2, lively=0.4)
    a.rot('root', [(0, [0, 0, 0]), (1.1, [0, 0, 0]), (1.6, [-84, 0, 0], 'easeInOutSine'), (4.5, [-84, 0, 0]), (4.9, [0, 0, 0], 'easeOutBack'), (5.0, [0, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (1.1, [0, 0, 0]), (1.6, [0, 6, 0], 'easeInOutSine'), (4.5, [0, 6, 0]), (4.9, [0, 0, 0], 'easeOutBack')], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.5, [10, 0, 14]), (0.7, [10, 0, -14], 'easeOutQuad'), (1.0, [0, 0, 0]), (5.0, [0, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-20, 0, 12]), (1.1, [-20, 0, 12]), (1.6, [6, 0, 8], 'easeInOutSine'), (4.5, [6, 0, 8]), (5.0, [-150, 0, 66], 'easeOutBack')], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -12]), (1.1, [-20, 0, -12]), (1.6, [6, 0, -8], 'easeInOutSine'), (4.5, [6, 0, -8]), (5.0, [-150, 0, -66], 'easeOutBack')], 'lin')
    return a


def g_clap():
    """1.0 s loop. Clapping along to the conga over his head, swaying on the beat."""
    a = ghost('g_clap', 1.0, True, [(0, HALF, None), (1.0, HALF, None)], lively=1.2)
    a.rot('arm_r', [(0, [-150, -30, 0]), (0.25, [-150, -60, 10]), (0.5, [-150, -30, 0]), (0.75, [-150, -60, 10]), (1.0, [-150, -30, 0])])
    a.rot('arm_l', [(0, [-150, 30, 0]), (0.25, [-150, 60, -10]), (0.5, [-150, 30, 0]), (0.75, [-150, 60, -10]), (1.0, [-150, 30, 0])])
    a.rot('torso', [(0, [-6, 0, 8]), (0.5, [-6, 0, -8]), (1.0, [-6, 0, 8])])
    a.pos('root', [(0, [0, 0, 0]), (0.25, [0, 2, 0]), (0.5, [0, 0, 0]), (0.75, [0, 2, 0]), (1.0, [0, 0, 0])])
    return a


def g_snap():
    """BAR-2..ICE+20 (2.2 s): onto the stool, chin up: "Something STRONG." a hand up, a snap of the fingers (0.9)."""
    a = ghost('g_snap', 2.2, 'hold', lively=1.0)
    a.rot('arm_r', [(0, [-20, 0, 12]), (0.6, [-130, 0, 26], 'easeOutBack'), (0.85, [-134, 0, 26]), (0.95, [-124, 0, 22], 'easeOutQuad'), (1.6, [-124, 0, 22]),
                    (2.2, [-76, 20, 0], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -12]), (0.6, [-76, -20, 0], 'easeInOutSine'), (2.2, [-76, -20, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.6, [-10, 0, 0], 'easeOutBack'), (2.2, [4, 0, 0], 'easeInOutSine')], 'lin')
    return a


def g_bar():
    """3.0 s loop. Elbows on the bar, leaning on it, a slow sway: at ease."""
    a = ghost('g_bar', 3.0, True, [(0, FOLD, None), (3.0, FOLD, None)], lively=0.7)
    a.rot('arm_r', [(0, [-76, 20, 0]), (1.5, [-80, 24, 0]), (3.0, [-76, 20, 0])])
    a.rot('arm_l', [(0, [-76, -20, 0]), (1.5, [-80, -24, 0]), (3.0, [-76, -20, 0])])
    a.rot('torso', [(0, [6, 0, 2]), (1.5, [8, 0, -2]), (3.0, [6, 0, 2])])
    return a


def g_jarrito():
    """TWITCH-4..SMASH4+16 (5.5 s): the yellow one. A twitch (0.2-0.9, the left eye: the face); a slap at it (1.1): through; the other
    hand (2.0): through; leaning in nose to nose (2.4-3.1), a breath in, and he BLOWS (3.4); watching it tip and go (3.9-4.6); sat back,
    arms folded, satisfied (4.8)."""
    a = ghost('g_jarrito', 5.5, 'hold', lively=1.0)
    a.rot('arm_r', [(0, [-76, 20, 0]), (0.9, [-76, 20, 0]), (1.0, [-110, 0, 50], 'easeOutQuad'), (1.15, [-90, 0, -8], 'easeInExpo'), (1.4, [-88, 0, -8]), (1.7, [-70, 20, 0], 'easeInOutSine'),
                    (2.4, [-30, 0, 14], 'easeInOutSine'), (4.6, [-30, 0, 14]), (4.85, [-66, -52, 0], 'easeOutBack'), (5.5, [-66, -52, 0])], 'lin')
    a.rot('arm_l', [(0, [-76, -20, 0]), (1.8, [-76, -20, 0]), (1.9, [-110, 0, -50], 'easeOutQuad'), (2.05, [-90, 0, 4], 'easeInExpo'), (2.3, [-90, 0, 0]),
                    (2.6, [-30, 0, -14], 'easeInOutSine'), (4.6, [-30, 0, -14]), (4.85, [-60, 56, 0], 'easeOutBack'), (5.5, [-60, 56, 0])], 'lin')
    a.rot('torso', [(0, [6, 0, 0])] + shake(0.2, 0.9, [6, 0, 0], [0, 0, 2], 0.06) + [(1.0, [0, -14, 0], 'easeOutQuad'), (1.15, [10, 16, 0], 'easeInExpo'), (1.6, [6, 0, 0]),
                    (1.9, [0, 14, 0], 'easeOutQuad'), (2.05, [10, -16, 0], 'easeInExpo'), (2.4, [6, 0, 0]), (3.0, [30, 0, 0], 'easeInOutSine'), (3.3, [22, 0, 0], 'easeInOutSine'),
                    (3.45, [36, 0, 0], 'easeOutExpo'), (3.9, [30, 0, 0]), (4.6, [10, 0, 0], 'easeInOutSine'), (4.85, [-10, 0, 0], 'easeOutBack'), (5.5, [-8, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (3.0, [1, 1, 1]), (3.3, [1.1, 1.08, 1.1], 'easeInOutSine'), (3.45, [0.92, 0.96, 0.92], 'easeOutExpo'), (3.9, [1, 1, 1]),
                     (4.85, [1.03, 1.06, 1.03], 'easeOutBack'), (5.5, [1.03, 1.06, 1.03])], 'lin')
    return a


def g_hola():
    """HOLA-4..PAT_HAND (8.9 s): slid along to them, an elbow on the bar, the other hand offered palm up: "Hola, muchachas." (0.4); a
    hand to his heart at "ten thousand years on a throne" (2.2-4.0); "and tonight, I am FREE." arms out (4.4); "Which one of you wants
    to DANCE?" (6.2) the hand offered again with a little bow, held."""
    a = ghost('g_hola', 8.9, 'hold', [(0, FOLD, None), (4.2, FOLD, None), (4.5, HALF, 'easeOutBack'), (5.6, HALF, None), (6.0, FOLD, 'easeInOutSine'), (8.9, FOLD, None)], lively=1.2)
    a.rot('arm_r', [(0, [-76, 20, 0]), (0.5, [-80, 0, 30], 'easeOutBack'), (2.0, [-80, 0, 30]), (2.4, [-80, -60, 0], 'easeInOutSine'), (3.9, [-80, -60, 0]), (4.14, [-100, -14, 40], 'easeInOutSine'),
                    (4.4, [-110, 0, 60], 'easeOutBack'), (5.6, [-110, 0, 60]), (6.2, [-84, 0, 36], 'easeInOutSine'), (8.9, [-84, 0, 36])], 'lin')
    a.rot('arm_l', [(0, [-76, -20, 0]), (0.5, [-76, -20, 0], 'easeInOutSine'), (2.0, [-76, -20, 0]), (2.4, [-66, -20, 0], 'easeInOutSine'), (4.0, [-66, -20, 0]), (4.4, [-110, 0, -60], 'easeOutBack'), (5.6, [-110, 0, -60]),
                    (6.2, [-84, -20, 0], 'easeInOutSine'), (8.9, [-84, -20, 0])], 'lin')
    a.rot('torso', [(0, [6, 0, 0]), (0.5, [6, -10, -12], 'easeOutBack'), (2.0, [6, -10, -12]), (2.4, [-4, 0, -6], 'easeInOutSine'), (4.0, [-4, 0, -6]), (4.4, [-16, 0, 0], 'easeOutBack'),
                    (5.6, [-14, 0, 0]), (6.2, [16, -14, -8], 'easeInOutSine'), (8.9, [14, -14, -8])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (4.4, [1.05, 1.1, 1.05], 'easeOutBack'), (5.6, [1.05, 1.1, 1.05]), (6.2, [1, 1, 1])], 'lin')
    return a


def g_patted():
    """PAT_HAND..TAKEN+8 (1.9 s): his offered hand patted, sympathetically, through: he looks at it, the arm sinking."""
    a = ghost('g_patted', 1.9, 'hold', lively=0.6)
    a.rot('arm_r', [(0, [-84, 0, 36]), (0.6, [-84, 0, 36]), (1.9, [-50, 0, 20], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-84, -20, 0]), (0.6, [-88, -20, 0]), (1.9, [-80, -20, 0], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [14, -14, -8]), (0.6, [20, -6, 0], 'easeInOutSine'), (1.9, [10, 0, 0])], 'lin')
    return a


def g_fold():
    """SLUMP..CLAP (7.9 s): slowly onto the bar, chin on his folded arms, smaller and smaller ("...I cannot get ONE dance.")."""
    a = ghost('g_fold', 7.9, 'hold', [(0, FOLD, None), (1.6, DROOP, 'easeInOutSine'), (7.9, DROOP, None)], lively=0.4)
    a.rot('arm_r', [(0, [-60, 10, 10]), (1.6, [-96, 50, 0], 'easeInOutSine'), (7.9, [-96, 50, 0])], 'lin')
    a.rot('arm_l', [(0, [-60, -10, -10]), (1.6, [-96, -50, 0], 'easeInOutSine'), (7.9, [-96, -50, 0])], 'lin')
    a.rot('torso', [(0, [6, 0, 0]), (1.6, [40, 0, 0], 'easeInOutSine'), (5.0, [42, 0, 4]), (7.9, [44, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (1.6, [0, 0, -4.5], 'easeInOutSine'), (7.9, [0, 0, -4.5])])
    a.scale('body', [(0, [1, 1, 1]), (1.6, [0.92, 0.9, 0.92], 'easeInOutSine'), (7.9, [0.86, 0.84, 0.86], 'easeInOutSine')], 'lin')
    return a


def g_jolt():
    """CLAP..DRINKS (2.8 s): a clap on the back that does NOT go through: bolt upright (0.1), a look round at who did it; two fingers up
    to the bartender beside him (1.3): he watches."""
    a = ghost('g_jolt', 2.8, 'hold', [(0, DROOP, None), (0.1, SPREAD, 'easeOutExpo'), (0.6, FOLD, 'easeInOutSine'), (2.8, FOLD, None)], lively=1.1)
    a.rot('torso', [(0, [44, 0, 0]), (0.1, [-14, 0, 0], 'easeOutExpo'), (0.4, [-6, 14, 0], 'easeOutBack'), (2.8, [0, 10, 0])], 'lin')
    a.pos('root', [(0, [0, 0, -4.5]), (0.12, [0, 0, 0], 'easeOutExpo'), (2.8, [0, 0, 0])])
    a.scale('body', [(0, [0.86, 0.84, 0.86]), (0.1, [1.06, 1.1, 1.06], 'easeOutExpo'), (0.5, [1, 1, 1])], 'lin')
    a.rot('arm_r', [(0, [-96, 50, 0]), (0.1, [-30, 0, 40], 'easeOutExpo'), (0.6, [-64, 20, 0], 'easeInOutSine'), (2.8, [-70, 20, 0])], 'lin')
    a.rot('arm_l', [(0, [-96, -50, 0]), (0.1, [-30, 0, -40], 'easeOutExpo'), (0.6, [-64, -20, 0], 'easeInOutSine'), (2.8, [-70, -20, 0])], 'lin')
    return a


def g_reach():
    """DRINKS..SOULFIRE (1.9 s): reaching for his drink with his left (Ignis's side: the glass is never between his face and the camera, 2026-12-21): the hand goes into it, through it; pulled back, looked at."""
    a = ghost('g_reach', 1.9, 'hold', lively=0.8)
    a.rot('arm_l', [(0, [-70, -20, 0]), (0.5, [-92, 0, 0], 'easeInOutSine'), (0.75, [-90, -26, 0], 'easeInQuad'), (1.0, [-94, -4, 0]), (1.4, [-110, 40, 0], 'easeInOutSine'), (1.9, [-108, 40, 0])], 'lin')
    a.rot('arm_r', [(0, [-70, 20, 0]), (0.6, [-84, 20, 0], 'easeInOutSine'), (1.0, [-86, 20, 0]), (1.4, [-76, 20, 0], 'easeInOutSine'), (1.9, [-78, 20, 0])], 'lin')
    a.rot('torso', [(0, [0, 10, 0]), (0.6, [16, 0, 0], 'easeInOutSine'), (1.0, [20, 0, 0]), (1.4, [6, 0, 0], 'easeInOutSine'), (1.9, [8, 0, 0])], 'lin')
    return a


def g_amazed():
    """SOULFIRE..WHYSTART-4 (4.5 s): the blue fire round the glass; a careful hand to it (0.4): it holds. Lifted (1.1), looked at,
    turned in the light; then to Ignis (2.0), glass held at his chest."""
    a = ghost('g_amazed', 4.5, 'hold', lively=0.9)
    a.rot('arm_l', [(0, [-108, 40, 0]), (0.4, [-92, -22, 0], 'easeInOutSine'), (0.7, [-90, -22, 0]), (1.1, [-96, 24, 0], 'easeInOutSine'), (1.6, [-108, 30, 0]), (2.0, [-94, 28, 0]), (4.5, [-92, 28, 0])], 'lin')
    a.rot('arm_r', [(0, [-78, 20, 0]), (0.4, [-86, 20, 0], 'easeInOutSine'), (0.7, [-84, 20, 0]), (1.1, [-90, -30, 0], 'easeInOutSine'), (1.7, [-90, -30, 0]), (2.0, [-71, 20, 0], 'easeInOutSine'), (4.5, [-71, 20, 0])], 'lin')
    a.rot('torso', [(0, [8, 0, 0]), (0.4, [18, 0, 0], 'easeInOutSine'), (1.1, [-6, 0, 0], 'easeInOutSine'), (2.0, [0, 12, 0], 'easeInOutSine'), (4.5, [0, 12, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.1, [1.03, 1.06, 1.03], 'easeOutBack'), (4.5, [1.02, 1.04, 1.02])], 'lin')
    return a


def g_grin():
    """WHYSTART-4..NOTABLE-24 (3.2 s): "Ten thousand years, amigo. Why start now?": the old grin, a shrug with the free hand."""
    a = ghost('g_grin', 3.2, 'hold', [(0, FOLD, None), (0.9, HALF, 'easeOutBack'), (1.6, FOLD, 'easeInOutSine'), (3.2, FOLD, None)], lively=1.2)
    a.rot('arm_l', [(0, [-92, 28, 0]), (0.9, [-98, 28, 0], 'easeInOutSine'), (1.6, [-90, 28, 0]), (3.2, [-92, 28, 0])], 'lin')
    a.rot('arm_r', [(0, [-71, 20, 0]), (0.9, [-60, -30, 50], 'easeOutBack'), (1.5, [-60, -30, 50]), (2.0, [-71, 20, 0], 'easeInOutSine'), (3.2, [-72, 20, 0])], 'lin')
    a.rot('torso', [(0, [0, 12, 0]), (0.9, [-8, 12, 6], 'easeOutBack'), (1.6, [0, 12, 0], 'easeInOutSine'), (3.2, [2, 12, 0])], 'lin')
    return a


def g_notable():
    """NOTABLE-24..LAUGH (4.9 s): a while looking into the drink; then quieter, the beef set aside: "For the record..." a look across at
    him (1.4); "...you were VERY notable." a small nod, the glass tipped his way (2.8)."""
    a = ghost('g_notable', 4.9, 'hold', [(0, FOLD, None), (4.9, DROOP, None)], lively=0.5)
    a.rot('arm_l', [(0, [-92, 28, 0]), (1.0, [-84, 30, 0], 'easeInOutSine'), (2.6, [-84, 30, 0]), (3.0, [-98, 12, 0], 'easeInOutSine'), (4.9, [-94, 20, 0])], 'lin')
    a.rot('arm_r', [(0, [-72, 20, 0]), (1.0, [-82, 20, 0], 'easeInOutSine'), (1.4, [-75, 20, 0], 'easeInOutSine'), (2.8, [-75, 20, 0]), (3.0, [-80, 20, 0], 'easeInOutSine'), (3.3, [-75, 20, 0]), (4.9, [-75, 20, 0])], 'lin')
    a.rot('torso', [(0, [2, 12, 0]), (1.0, [14, 0, 0], 'easeInOutSine'), (1.4, [6, 14, 0], 'easeInOutSine'), (2.8, [6, 14, 0]), (3.0, [12, 14, 0], 'easeInOutSine'), (3.3, [6, 14, 0]), (4.9, [6, 14, 0])], 'lin')
    return a


def g_clink():
    """LAUGH..ENTERED3+40 (4.4 s): laughing with him (0-1.0), the glass up (1.0), the clink (1.2), a big drink (1.7-2.2: through, but
    it is the thought), the arm down, back to leaning on the bar."""
    a = ghost('g_clink', 4.4, 'hold', [(0, FOLD, None), (1.15, HALF, 'easeOutBack'), (1.8, FOLD, 'easeInOutSine'), (4.4, FOLD, None)], lively=1.3)
    a.rot('arm_l', [(0, [-94, 20, 0]), (0.7, [-92, 36, 0], 'easeInOutSine'), (1.0, [-102, 2, 0], 'easeOutQuad'), (1.25, [-100, 6, 0]), (1.7, [-122, 40, 0], 'easeInOutSine'), (2.2, [-128, 42, 0]),
                    (2.7, [-76, 10, 0], 'easeInOutSine'), (3.0, [-76, -20, 0], 'easeInOutSine'), (4.4, [-76, -20, 0])], 'lin')
    a.rot('arm_r', [(0, [-74, 20, 0]), (0.2, [-60, 0, 30]), (1.0, [-72, 20, 0]), (1.2, [-66, 20, 0]), (1.6, [-52, 20, 0], 'easeInOutSine'), (2.4, [-48, 20, 0]), (3.0, [-76, 20, 0], 'easeInOutSine'), (4.4, [-76, 20, 0])], 'lin')
    a.rot('torso', [(0, [6, 14, 0])] + wave(0.1, 0.9, 0.12, [-6, 14, 2], [4, 14, -2]) + [(1.2, [-4, 18, 0], 'easeOutQuad'), (1.6, [-18, 0, 0], 'easeInOutSine'), (2.4, [-22, 0, 0]),
                    (3.0, [6, 0, 0], 'easeInOutSine'), (4.4, [6, 0, 0])], 'lin')
    return a


def g_listen():
    """BANDONLY..HOLDDRINK-4 (2.0 s): nervous voices behind the BAND ONLY door: up straight, head over his shoulder, a long look; then
    round at Ignis."""
    a = ghost('g_listen', 2.0, 'hold', lively=0.7)
    a.rot('torso', [(0, [6, 0, 0]), (0.4, [-8, -20, 0], 'easeOutBack'), (1.4, [-8, -20, 0]), (1.8, [-4, 14, 0], 'easeInOutSine'), (2.0, [-4, 14, 0])], 'lin')
    a.rot('arm_r', [(0, [-76, 20, 0]), (2.0, [-80, 20, 0])], 'lin')
    a.rot('arm_l', [(0, [-76, -20, 0]), (0.4, [-30, 0, -12], 'easeInOutSine'), (2.0, [-30, 0, -12])], 'lin')
    return a


def g_holddrink():
    """HOLDDRINK-4..GOES (2.1 s): "Hold my drink.": the glass pushed along the bar to Ignis (0.4); up off the stool, tall, a brush of the
    shoulders, chin up: the showman knows that sound."""
    a = ghost('g_holddrink', 2.1, 'hold', [(0, FOLD, None), (1.0, HALF, 'easeOutBack'), (2.1, HALF, None)], lively=1.2)
    a.rot('arm_r', [(0, [-66, 20, 0]), (0.3, [-80, 20, 0], 'easeInOutSine'), (0.5, [-72, 20, 0]), (1.0, [-100, 50, 0], 'easeInOutSine'), (1.2, [-96, 56, 0]), (1.4, [-100, 50, 0]), (2.1, [-20, 0, 12], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-30, 0, -12]), (0.3, [-70, 0, 10], 'easeInOutSine'), (0.55, [-70, 0, -40]), (1.0, [-20, 0, -12], 'easeInOutSine'), (1.4, [-100, -50, 0], 'easeInOutSine'), (1.6, [-96, -56, 0]), (2.1, [-20, 0, -12], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [-4, 14, 0]), (0.3, [10, 20, 0], 'easeInOutSine'), (0.7, [-10, 0, 0], 'easeOutBack'), (2.1, [-12, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.7, [1.04, 1.1, 1.04], 'easeOutBack'), (2.1, [1.03, 1.08, 1.03])], 'lin')
    return a


def g_sneak():
    """1.0 s loop. Past the sleeping Leviathan: crouched, a finger to his lips, the other arm out for balance, each step picked."""
    a = ghost('g_sneak', 1.0, True, [(0, DROOP, None), (1.0, DROOP, None)], trail=4, lively=1.1)
    a.pos('root', [(0, [0, 0, 0]), (0.25, [0, 1.6, 0]), (0.5, [0, 0, 0]), (0.75, [0, 1.6, 0]), (1.0, [0, 0, 0])])
    a.rot('torso', [(0, [18, 0, 6]), (0.5, [18, 0, -6]), (1.0, [18, 0, 6])])
    a.rot('arm_r', [(0, [-128, -46, 0]), (1.0, [-128, -46, 0])])
    a.rot('arm_l', [(0, [-40, 0, -60]), (0.5, [-46, 0, -54]), (1.0, [-40, 0, -60])])
    a.scale('body', [(0, [1.04, 0.92, 1.04]), (1.0, [1.04, 0.92, 1.04])])
    return a


def g_greet():
    """GREET1-4..GREET2-34 (3.4 s): working the room: one hand up and round at everybody (0.2), a sweeping bow with the other folded across him
    (1.0-1.7), up again, both hands patting the air: please, please, stay as you are."""
    a = ghost('g_greet', 3.4, 'hold', [(0, FOLD, None), (0.3, HALF, 'easeOutBack'), (1.2, FOLD, 'easeInOutSine'), (1.9, HALF, 'easeOutBack'), (3.4, HALF, None)], lively=1.2)
    a.rot('arm_r', [(0, [-70, -20, 30]), (0.25, [-164, 0, 30], 'easeOutBack'), (0.42, [-160, 0, 6]), (0.6, [-164, 0, 40]), (0.78, [-160, 0, 8]), (1.2, [-70, -40, 10], 'easeInOutSine'), (1.7, [-70, -44, 10]),
                    (2.05, [-104, 0, 34], 'easeOutBack')] + wave(2.3, 3.2, 0.22, [-88, 0, 34], [-106, 0, 34]) + [(3.4, [-92, 0, 30])], 'lin')
    a.rot('arm_l', [(0, [30, -30, -14]), (0.9, [30, -30, -14]), (1.3, [40, -20, -44], 'easeInOutSine'), (1.7, [40, -20, -44]), (2.1, [-104, 0, -34], 'easeOutBack')]
          + wave(2.4, 3.2, 0.22, [-88, 0, -34], [-106, 0, -34]) + [(3.4, [-92, 0, -30])], 'lin')
    a.rot('torso', [(0, [-6, 0, 0]), (0.25, [-10, 16, 0], 'easeOutBack'), (0.8, [-8, -16, 0], 'easeInOutSine'), (1.35, [40, -6, 0], 'easeInOutSine'), (1.7, [42, -6, 0]), (2.05, [-12, 0, 0], 'easeOutBack'),
                    (2.7, [-6, 12, 0], 'easeInOutSine'), (3.4, [-6, -10, 0], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [1.02, 1.05, 1.02]), (1.35, [1.05, 0.94, 1.05], 'easeInOutSine'), (2.05, [1.04, 1.09, 1.04], 'easeOutBack'), (3.4, [1.02, 1.05, 1.02])], 'lin')
    return a


def g_little():
    """GREET3-4..MICCALL (4.8 s), FORME-4 (2 s): bent right down to someone very small, a hand to his heart, the other held out to them; a tilt
    of the head."""
    a = ghost('g_little', 4.8, 'hold', [(0, FOLD, None), (0.6, DROOP, 'easeInOutSine'), (4.8, DROOP, None)], lively=0.9)
    a.rot('torso', [(0, [-6, 0, 0]), (0.5, [28, 0, 0], 'easeInOutSine'), (1.5, [30, 4, 7], 'easeInOutSine'), (2.7, [26, -4, -6], 'easeInOutSine'), (3.6, [32, 0, 5], 'easeInOutSine'), (4.8, [26, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('arm_r', [(0, [-70, -20, 30]), (0.6, [-78, 50, 0], 'easeOutBack'), (2.4, [-76, 48, 0]), (3.0, [-84, 0, 6], 'easeInOutSine'), (3.25, [-96, 0, 6], 'easeOutQuad'), (3.5, [-84, 0, 6]), (4.8, [-80, 0, 8])], 'lin')
    a.rot('arm_l', [(0, [30, -30, -14]), (0.8, [-58, 0, -30], 'easeInOutSine'), (2.0, [-64, 0, -36]), (3.2, [-50, 0, -26], 'easeInOutSine'), (4.8, [-54, 0, -30])], 'lin')
    a.scale('body', [(0, [1.02, 1.05, 1.02]), (0.6, [1.04, 0.95, 1.04], 'easeInOutSine'), (4.8, [1, 1, 1], 'easeInOutSine')], 'lin')
    return a


def g_ring():
    """2.6 s loop, a beat of the song a quarter. The ringmaster at the microphone: one hand on the stand, the other sweeping the house: out, up,
    round, a fist on the big words; leaning over it, rearing back."""
    a = ghost('g_ring', 2.6, True, [(0, HALF, None), (1.3, SPREAD, 'easeInOutSine'), (2.6, HALF, 'easeInOutSine')], lively=1.2)
    a.rot('arm_r', [(0, [-150, 0, 40]), (0.65, [-96, 0, 74], 'easeOutBack'), (1.3, [-164, 0, 26], 'easeOutBack'), (1.95, [-104, -36, 10], 'easeOutBack'), (2.6, [-150, 0, 40], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-78, 10, -6]), (0.65, [-82, 14, -6]), (1.3, [-74, 8, -6]), (1.95, [-84, 14, -6]), (2.6, [-78, 10, -6])])
    a.rot('torso', [(0, [-10, -8, 0]), (0.65, [10, 14, 3], 'easeOutBack'), (1.3, [-14, -6, -3], 'easeOutBack'), (1.95, [14, -14, 3], 'easeOutBack'), (2.6, [-10, -8, 0], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [1.03, 1.07, 1.03]), (0.65, [1.0, 1.0, 1.0]), (1.3, [1.05, 1.1, 1.05], 'easeOutBack'), (1.95, [1.01, 0.98, 1.01]), (2.6, [1.03, 1.07, 1.03])])
    return a


# ---- the card (2026-12-22, the user: "looks weird because his arm is clipping into his body. And he reads for too long"): in his right fist from the
# first of these clips to the last (finale/Card, tools/finale_hand.py), held out beside his face to the right, so the room sees both: his short arm goes forward and
# OUT (y > 0), never across him (y < 0 puts it in his belly: tools/finale_limbs.py). Each clip begins as the one before it ends.
# (2026-12-22, the user: "its not centered on him and hes not looking at it") the card in both fists, before his chest, his head down to it: finale_hand.BOTH hangs it between them
HELD, HELD_L, READ = [-60, -41, -12], [-60, 41, 12], [7, 0, 0]                 # reading
NEAR, NEAR_L, NEAR_T = [-84, -48, -24], [-84, 48, 24], [4, 0, 0]               # brought right up to him
HUH, HUH_L, HUH_T = [-60, -41, -12], [-60, 41, 12], [9, 0, -3]                 # back at it, lost
TIRED, TIRED_L, TIRED_T = [-56, -41, -12], [-56, 41, 12], [10, 0, 0]           # laughed out


from finale_hand import BOTH      # when both fists have it (seconds, how much)


def card(name, length, right, left, torso, wings=None, lively=0.6, out=None, body=None):
    """right, left, torso: rotation keys; out: how far the right shoulder is up and forward [(t, up, forward)], always a little off his side."""
    a = ghost(name, length, 'hold', wings or [(0, DROOP, None), (length, DROOP, None)], lively=lively)
    a.rot('arm_r', right, 'lin')
    a.rot('arm_l', left, 'lin')
    a.rot('torso', torso, 'lin')
    # with the sheet in both fists they come in before his chest, onto its two edges (held at their own shoulders they were a third of a block off it on either side)
    keys = out or [(0, 1, 2), (length, 1, 2)]
    two = BOTH[name]
    at = lambda t, ks, i: float(np.interp(t, [k[0] for k in ks], [k[i] for k in ks]))
    times = sorted({round(k[0], 3) for k in keys} | {k[0] for k in two if k[0] <= length} | {0, length})
    a.pos('arm_r', [(t, [-1.0 + 1.2 * at(t, two, 1), at(t, keys, 1), -at(t, keys, 2) - 4.4 * at(t, two, 1)], *(['easeInOutSine'] if t else [])) for t in times], 'lin')
    a.pos('arm_l', [(t, [1.0 - 1.2 * at(t, two, 1), 1, -2 - 4.4 * at(t, two, 1)], *(['easeInOutSine'] if t else [])) for t in times], 'lin')
    if body:
        a.scale('body', body, 'lin')
    return a


def g_card():
    """CARD4+2.. (2.4 s): whipped out with a flourish (0.3) and held up for the room to admire; down before his chest, both hands on it (0.95), chin down to it:
    his night. Along the first line, back, along the second, all of him going with it."""
    return card('g_card', 2.4,
                [(0, [20, 0, 36]), (0.12, [30, 0, 42], 'easeInOutSine'), (0.34, [-112, 32, 10], 'easeOutBack'), (0.62, [-108, 32, 10]), (0.95, HELD, 'easeInOutSine'), (1.6, [-63, -40, -12], 'easeInOutSine'), (2.4, HELD, 'easeInOutSine')],
                [(0, [-20, 0, -20]), (0.34, [-36, -26, -44], 'easeOutBack'), (0.6, [-34, -20, -40]), (0.95, HELD_L, 'easeInOutSine'), (1.6, [-63, 40, 12], 'easeInOutSine'), (2.4, HELD_L, 'easeInOutSine')],
                [(0, [-4, 0, 0]), (0.34, [-14, 8, 6], 'easeOutBack'), (0.62, [-13, 7, 5]), (0.95, READ, 'easeInOutSine'), (1.2, [7, 7, 0], 'easeInOutSine'), (1.65, [8, -7, 0], 'easeInOutSine'), (1.8, [9, 6, 0], 'easeInOutSine'), (2.4, READ, 'easeInOutSine')],
                [(0, HALF, None), (0.34, SPREAD, 'easeOutBack'), (1.2, HALF, 'easeInOutSine'), (2.4, FOLD, 'easeInOutSine')], 0.9,
                [(0, 0, 0), (0.12, 0, 0), (0.34, 3, 2), (0.62, 3, 2), (0.95, 1, 2, 'easeInOutSine'), (2.4, 1, 2)],
                [(0, [1, 1, 1]), (0.34, [1.0, 1.09, 1.0], 'easeOutBack'), (0.95, [1.02, 1.05, 1.02]), (2.4, [1, 1, 1], 'easeInOutSine')])


def g_card_near():
    """CARD4+50.. (1.6 s): he stops dead: nothing of him moves for four tenths of a second. Then up straight, an inch, and it is brought right up to him (0.75)."""
    return card('g_card_near', 1.6, [(0, HELD), (0.4, HELD), (0.52, [-56, -38, -10], 'easeOutQuad'), (0.85, NEAR, 'easeOutBack'), (1.6, [-85, -48, -24])],
                [(0, HELD_L), (0.4, HELD_L), (0.52, [-56, 38, 10], 'easeOutQuad'), (0.85, NEAR_L, 'easeOutBack'), (1.6, [-85, 48, 24])],
                [(0, READ), (0.4, READ), (0.52, [-4, 0, 0], 'easeOutQuad'), (0.9, NEAR_T, 'easeInOutSine'), (1.6, [6, 0, -2])],
                [(0, FOLD, None), (0.52, HALF, 'easeOutBack'), (1.6, FOLD, 'easeInOutSine')], 0.12, [(0, 1, 2), (1.6, 1, 2)])


def g_card_over():
    """CARD4+82.. (1.5 s; it spins at 0.2-0.42 and 0.88-1.1: finale_hand.CARD): the back of it: nothing. Turned to the front. The same."""
    n, nl = [-85, -48, -24], [-85, 48, 24]
    return card('g_card_over', 1.5, [(0, n), (0.2, [-76, -34, -20], 'easeInOutSine'), (0.42, n, 'easeOutBack'), (0.86, n), (0.98, [-74, -32, -18], 'easeInOutSine'), (1.12, [-72, -44, -18], 'easeOutBack'), (1.5, HELD, 'easeInOutSine')],
                [(0, nl), (0.2, [-76, 34, 20], 'easeInOutSine'), (0.42, nl, 'easeOutBack'), (0.86, nl), (0.98, [-74, 32, 18], 'easeInOutSine'), (1.12, [-72, 44, 18], 'easeOutBack'), (1.5, HELD_L, 'easeInOutSine')],
                [(0, [6, 0, -2]), (0.2, [1, 0, 0], 'easeInOutSine'), (0.45, [8, 0, -8], 'easeOutBack'), (0.86, [9, 0, -9]), (1.1, [3, 0, 7], 'easeOutBack'), (1.5, READ, 'easeInOutSine')], lively=0.5)


def g_card_huh():
    """CARD4+112.. "...It's not ME?" (1.8 s, held): up off the paper and out at the room (0.25), one hand off it, open: somebody? Back at the card, both hands (1.3). Lost."""
    return card('g_card_huh', 1.8, [(0, HELD), (0.3, [-46, -30, -8], 'easeInOutSine'), (0.95, [-44, -28, -8]), (1.3, HUH, 'easeInOutSine'), (1.8, HUH)],
                [(0, HELD_L), (0.35, [-66, -36, -34], 'easeOutBack'), (0.6, [-56, -34, -30], 'easeInOutSine'), (0.95, [-62, -34, -32]), (1.3, HUH_L, 'easeInOutSine'), (1.8, HUH_L)],
                [(0, READ), (0.3, [-7, 10, 3], 'easeOutBack'), (0.95, [-6, 12, 4]), (1.3, HUH_T, 'easeInOutSine'), (1.8, [10, 0, -5])],
                [(0, FOLD, None), (0.4, DROOP, 'easeInOutSine'), (1.8, DROOP, None)], 0.3)


def g_card_shake():
    """CRAZY-2.. (1.5 s): his name must be stuck in it: turned upside down (0.2) in both hands and shaken, hard; a look at it; again, harder."""
    def both(v):
        return v, [v[0], -v[1], -v[2]]
    keys = [(0, HUH), (0.18, [-80, -44, -20], 'easeInOutSine')] + [(round(0.26 + 0.065 * i, 3), [-76 + (12 if i % 2 else -12), -44, -18]) for i in range(8)]
    keys += [(0.82, NEAR, 'easeInOutSine'), (0.93, NEAR)] + [(round(0.98 + 0.06 * i, 3), [-78 + (15 if i % 2 else -15), -44, -18]) for i in range(7)] + [(1.5, [-66, -42, -14], 'easeInOutSine')]
    return card('g_card_shake', 1.5, [(k[0], both(k[1])[0], *k[2:]) for k in keys], [(k[0], both(k[1])[1], *k[2:]) for k in keys],
                [(0, [10, 0, -5]), (0.2, [-4, 0, 0], 'easeInOutSine'), (0.5, [6, 0, 3]), (0.75, [6, 0, -3]), (0.88, [10, 0, -5], 'easeInOutSine'), (1.15, [4, 0, 4], 'easeInOutSine'), (1.5, [2, 0, 0], 'easeInOutSine')],
                [(0, DROOP, None), (0.2, HALF, 'easeOutBack'), (1.5, HALF, None)], 1.5, None,
                [(0, [1, 1, 1]), (0.4, [0.99, 0.95, 0.99]), (0.85, [1, 1.04, 1]), (1.2, [0.99, 0.94, 0.99]), (1.5, [1, 1, 1])])


def g_card_laugh():
    """CRAZY+28.. (1.8 s): he laughs, far too loudly: thrown back with it, the card flapping at the room in one hand (you got me!); it runs down, and it is in both again."""
    ha = [(round(0.2 + 0.13 * i, 3), [(-23 if i % 2 else -12) + 1.5 * i, 7 - i, 4 if i % 2 else -4]) for i in range(9)]
    flap = [(round(0.2 + 0.13 * i, 3), [-112 + (13 if i % 2 else -9), 34, 16]) for i in range(8)]
    return card('g_card_laugh', 1.8, [(0, [-66, -42, -14])] + flap + [(1.45, TIRED, 'easeInOutSine'), (1.8, TIRED)],
                [(0, [-66, 42, 14]), (0.25, [-84, -36, -36], 'easeOutBack'), (0.55, [-30, 0, -36], 'easeInOutSine'), (0.8, [-80, -36, -32], 'easeOutBack'), (1.1, [-24, 0, -30], 'easeInOutSine'), (1.45, TIRED_L, 'easeInOutSine'), (1.8, TIRED_L)],
                [(0, [2, 0, 0])] + ha + [(1.45, [4, 0, 0], 'easeInOutSine'), (1.8, TIRED_T, 'easeInOutSine')],
                [(0, HALF, None), (0.25, SPREAD, 'easeOutBack'), (1.2, HALF, 'easeInOutSine'), (1.8, DROOP, 'easeInOutSine')], 1.6, [(0, 1, 2), (0.3, 4, 2), (1.2, 2, 2), (1.45, 1, 2), (1.8, 1, 2)],
                [(0, [1, 1, 1])] + [(round(0.2 + 0.13 * i, 3), [1.0, 0.95, 1.0] if i % 2 else [0.98, 1.06, 0.98]) for i in range(9)] + [(1.8, [1.0, 0.96, 1.0], 'easeInOutSine')])


def g_card_lower():
    """SOFT.. "...Well. It IS their night." (3.0 s, held): a breath in, all of him, and out of it; the card sinks to his side; he straightens, his head
    to one side, looking at the four of them; the free hand opens toward them, and stays."""
    return card('g_card_lower', 3.0, [(0, TIRED), (0.6, [-60, -38, -12], 'easeInOutSine'), (1.05, [-40, -8, 6]), (1.5, [-18, 0, 16], 'easeOutSine'), (3.0, [-12, 0, 14])],
                [(0, TIRED_L), (0.6, [-58, 38, 12], 'easeInOutSine'), (1.4, [-12, 0, -14], 'easeInOutSine'), (2.2, [-54, -30, -16], 'easeInOutSine'), (3.0, [-50, -30, -15])],
                [(0, TIRED_T), (0.6, [-7, 0, 0], 'easeInOutSine'), (1.4, [11, 0, 0], 'easeInOutSine'), (2.2, [-3, 0, 6], 'easeInOutSine'), (3.0, [-4, 0, 7])],
                [(0, DROOP, None), (0.6, HALF, 'easeInOutSine'), (1.5, DROOP, 'easeInOutSine'), (3.0, FOLD, 'easeInOutSine')], 0.35, [(0, 1, 2), (0.6, 2, 2), (1.5, 0, 1, 'easeInOutSine'), (3.0, 0, 1)],
                [(0, [1.0, 0.96, 1.0]), (0.6, [1.0, 1.1, 1.0], 'easeInOutSine'), (1.4, [1.02, 0.92, 1.02], 'easeInOutSine'), (2.4, [1, 1.02, 1], 'easeInOutSine'), (3.0, [1, 1.01, 1])])


CARDS = [g_card, g_card_near, g_card_over, g_card_huh, g_card_shake, g_card_laugh, g_card_lower]


def g_mc():
    """ANN_X-4..IN_X-4 (4.6 s): the build-up: low and close, a hand by his mouth as if to tell them a secret; rising with it, the arm winding
    back behind him."""
    a = ghost('g_mc', 4.6, 'hold', [(0, FOLD, None), (2.6, FOLD, None), (4.6, HALF, 'easeInOutSine')], lively=1.1)
    a.rot('arm_r', [(0, [-60, 0, 30]), (0.4, [-108, -44, 0], 'easeOutBack'), (1.5, [-104, -40, 0]), (2.1, [-70, 0, 62], 'easeInOutSine'), (2.7, [-84, 0, 50], 'easeOutBack'), (3.4, [-60, 0, 66], 'easeInOutSine'), (4.6, [24, 0, 62], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-40, 0, -20]), (0.4, [20, -30, -20], 'easeInOutSine'), (2.0, [-60, 0, -50], 'easeInOutSine'), (2.7, [-86, 0, -60], 'easeOutBack'), (3.5, [-70, 0, -40], 'easeInOutSine'), (4.6, [-96, 0, -20], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.4, [22, -10, 0], 'easeInOutSine'), (1.5, [20, 10, 0], 'easeInOutSine'), (2.7, [6, -8, 0], 'easeInOutSine'), (4.6, [-12, 26, 0], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.4, [1.03, 0.94, 1.03], 'easeInOutSine'), (2.7, [1.02, 1.03, 1.02]), (4.6, [1.05, 1.1, 1.05], 'easeInOutSine')], 'lin')
    return a


def g_fling():
    """IN_X-4 (2.4 s, held): the name: the arm comes round and flung at them (0.12), everything after it; held, shaking; a fist up."""
    a = ghost('g_fling', 2.4, 'hold', [(0, HALF, None), (0.2, SPREAD, 'easeOutExpo'), (2.4, SPREAD, None)], lively=1.5)
    a.rot('arm_r', [(0, [24, 0, 62]), (0.16, [-98, 0, 46], 'easeOutExpo')] + shake(0.3, 0.9, [-96, 0, 46], [3, 0, 2]) + [(1.3, [-170, 0, 20], 'easeOutBack'), (1.55, [-150, 0, 20]), (1.8, [-172, 0, 20]), (2.4, [-164, 0, 20])], 'lin')
    a.rot('arm_l', [(0, [-96, 0, -20]), (0.16, [16, 0, -56], 'easeOutExpo'), (1.2, [12, 0, -50]), (1.5, [-150, 0, -30], 'easeOutBack'), (2.4, [-150, 0, -30])], 'lin')
    a.rot('torso', [(0, [-12, 26, 0]), (0.16, [16, -24, 0], 'easeOutExpo'), (0.9, [12, -22, 0]), (1.3, [-20, 0, 0], 'easeOutBack'), (2.4, [-16, 0, 0])], 'lin')
    a.scale('body', [(0, [1.05, 1.1, 1.05]), (0.16, [0.97, 1.05, 0.97], 'easeOutExpo'), (1.3, [1.06, 1.12, 1.06], 'easeOutBack'), (2.4, [1.05, 1.1, 1.05])], 'lin')
    return a


def g_knock():
    """KNOCK-24..LIMBO-10 (4.6 s): along with the room (knock at 1.4, 1.72, 2.05 s) on the bar's top; pleased; a fourth, for luck, harder
    (3.0): the fist goes clean through the wood, and him after it to the shoulder; he looks at where his arm was."""
    k = 1.4
    a = ghost('g_knock', 4.6, 'hold', [(0, FOLD, None), (3.0, FOLD, None), (3.15, SPREAD, 'easeOutExpo'), (4.6, HALF, 'easeInOutSine')], lively=1.2)
    a.rot('arm_r', [(0, [-60, 0, 20]), (0.9, [-128, 0, 10], 'easeInOutSine')] + [q for i in range(3) for q in ((round(k + 0.325 * i, 3), [-66, 0, 4], 'easeInQuad'), (round(k + 0.325 * i + 0.16, 3), [-100, 0, 6], 'easeOutQuad'))]
          + [(2.75, [-158, 0, 16], 'easeInOutSine'), (3.02, [-40, 0, 4], 'easeInQuad'), (3.9, [-34, 0, 4]), (4.6, [-34, 0, 4])], 'lin')
    a.rot('arm_l', [(0, [-40, 0, -20]), (2.7, [-46, 0, -24]), (3.1, [-120, 0, -60], 'easeOutBack'), (4.6, [-96, 0, -50], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.9, [-8, 0, 0], 'easeInOutSine')] + [q for i in range(3) for q in ((round(k + 0.325 * i, 3), [12, 0, 0], 'easeInQuad'), (round(k + 0.325 * i + 0.16, 3), [2, 0, 0], 'easeOutQuad'))]
          + [(2.75, [-16, 0, 0], 'easeInOutSine'), (3.02, [34, 0, 10], 'easeInQuad'), (3.4, [40, 0, 14]), (4.6, [34, 0, 12], 'easeInOutSine')], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (2.9, [0, 0, 0]), (3.05, [0, -3, -1], 'easeInQuad'), (4.6, [0, -3, -1])], 'lin')
    return a


def g_backup():
    """2.6 s loop (four taps of the song): the backup singer: step, sway, a hand out along the line; the other way; a turn of both wrists; the fist
    pulled down."""
    a = ghost('g_backup', 2.6, True, [(0, HALF, None), (1.3, FOLD, 'easeInOutSine'), (2.6, HALF, 'easeInOutSine')], lively=1.3)
    q = 0.65
    a.rot('arm_r', [(0, [-84, 0, 60]), (q, [-84, -30, 10], 'easeOutBack'), (2 * q, [-150, 0, 36], 'easeOutBack'), (3 * q, [-70, -44, 0], 'easeOutBack'), (4 * q, [-84, 0, 60], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-84, 30, -10]), (q, [-84, 0, -60], 'easeOutBack'), (2 * q, [-70, 40, 0], 'easeOutBack'), (3 * q, [-150, 0, -36], 'easeOutBack'), (4 * q, [-84, 30, -10], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [0, 16, 12]), (q, [0, -16, -12], 'easeInOutSine'), (2 * q, [-8, 14, 12], 'easeInOutSine'), (3 * q, [-8, -14, -12], 'easeInOutSine'), (4 * q, [0, 16, 12], 'easeInOutSine')], 'lin')
    a.scale('body', [(round(i * q / 2, 3), [1.0, 1.05, 1.0] if i % 2 == 0 else [1.04, 0.96, 1.04]) for i in range(9)])
    return a


def g_airguitar():
    """1.3 s loop (two taps). The solo, on a guitar that is not there, back to back with the one that is: bent back over it, the neck up and out on his left, his right going at the strings."""
    # the wings out of it: two arms and what is between them
    a = ghost('g_airguitar', 2.6, True, [(0, FOLD, None), (2.6, FOLD, None)], lively=1.2)
    a.rot('arm_l', [(0, [-14, 0, -118]), (0.4, [-22, 0, -106], 'easeInOutSine'), (0.9, [-12, 0, -124], 'easeInOutSine'), (1.28, [-8, 0, -136], 'easeOutBack'), (1.7, [-24, 0, -106], 'easeInOutSine'), (2.2, [-12, 0, -126], 'easeInOutSine'), (2.6, [-14, 0, -118], 'easeInOutSine')], 'lin')
    # (the neck up and out in his left, his right low over the strings: one line from hand to hand)
    # quick at the strings, and once the whole arm up and down through them
    quick = lambda at, n: [(round(at + i * 0.1, 2), [-34 if i % 2 == 0 else -56, -34, 0]) for i in range(n)]
    a.rot('arm_r', quick(0, 9) + [(1.12, [-164, 0, 36], 'easeOutBack'), (1.28, [-22, -30, 0], 'easeInQuad')] + quick(1.4, 12) + [(2.6, [-34, -34, 0])], 'lin')
    a.rot('torso', [(0, [-18, 6, 6]), (0.65, [-24, 2, 0], 'easeInOutSine'), (1.3, [-16, -6, -6], 'easeInOutSine'), (1.95, [-24, 0, 0], 'easeInOutSine'), (2.6, [-18, 6, 6], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [1.02, 1.05, 1.02]), (1.3, [1.0, 1.0, 1.0]), (2.6, [1.02, 1.05, 1.02])])
    return a


def g_conga():
    """2.6 s loop (four taps): at the head of the line: hands out before him, hips one way and the other, and up on the fourth; the wings folded (from the side, spread, they are one thin line)."""
    a = ghost('g_conga', 2.6, True, [(0, FOLD, None), (2.6, FOLD, None)], lively=1.5)
    q = 0.65
    for s, k in (('r', 1), ('l', -1)):
        a.rot('arm_' + s, [(0, [-84, 0, 8 * k]), (q, [-70, 0, 14 * k], 'easeInOutSine'), (2 * q, [-84, 0, 8 * k], 'easeInOutSine'), (3 * q, [-150, 0, 26 * k], 'easeOutBack'), (4 * q, [-84, 0, 8 * k], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [6, 10, 16]), (q, [6, -10, -16], 'easeInOutSine'), (2 * q, [6, 10, 16], 'easeInOutSine'), (3 * q, [-12, -8, -14], 'easeOutBack'), (4 * q, [6, 10, 16], 'easeInOutSine')], 'lin')
    a.scale('body', [(round(i * q / 2, 3), [1.0, 1.07, 1.0] if i % 2 == 0 else [1.05, 0.94, 1.05]) for i in range(9)])
    return a


def g_salsa():
    """2.6 s loop (four taps): dancing with somebody: hips one way and the other, a hand held up for hers, the other at her back; low, high."""
    a = ghost('g_salsa', 2.6, True, [(0, HALF, None), (1.3, SPREAD, 'easeInOutSine'), (2.6, HALF, 'easeInOutSine')], lively=1.5)
    q = 0.65
    a.rot('arm_r', [(0, [-90, 0, 14]), (q, [-104, 0, 24]), (2 * q, [-150, 0, 20], 'easeOutBack'), (3 * q, [-110, 0, 10]), (4 * q, [-90, 0, 14])], 'lin')
    a.rot('arm_l', [(0, [-70, 20, 0]), (q, [-76, 0, -20]), (2 * q, [-60, 0, -46], 'easeOutBack'), (3 * q, [-80, 10, -10]), (4 * q, [-70, 20, 0])], 'lin')
    a.rot('torso', [(0, [-4, 10, 16]), (q, [-4, -12, -16], 'easeInOutSine'), (2 * q, [-14, 12, 14], 'easeInOutSine'), (3 * q, [4, -12, -16], 'easeInOutSine'), (4 * q, [-4, 10, 16], 'easeInOutSine')], 'lin')
    a.scale('body', [(round(i * q / 2, 3), [1.0, 1.07, 1.0] if i % 2 == 0 else [1.05, 0.94, 1.05]) for i in range(9)])
    return a


# ===================================================================== the retouch (2026-12-25, the user: "Retouch the animations to make them all better")
# Clips that ended before their scene did (he stood still through the last three seconds of every announcement), and gestures used four times over:
# one clip a moment now, keyed to the words (voice/captions.json), alive to its last tick.

def played(a, rows):
    """Whole poses, one a row: (seconds, easing, torso, arm_r, arm_l, root's place, body's scale, body's own turn); None: that bone has no key there."""
    chans = (('torso', a.rot), ('arm_r', a.rot), ('arm_l', a.rot), ('root', a.pos), ('body', a.scale), ('body', a.rot))
    for i, (bone, put) in enumerate(chans):
        # (a loop flows through its poses; a performance comes to each of them)
        keys = [(r[0], r[2 + i]) + ((r[1],) if r[1] and not (r[1] == IO and a.loop is True) else ()) for r in rows if len(r) > 2 + i and r[2 + i] is not None]
        if keys:
            put(bone, keys, 'lin')
    return a


IO, OB, OQ, IQ, OX = 'easeInOutSine', 'easeOutBack', 'easeOutQuad', 'easeInQuad', 'easeOutExpo'
FLAT, TALL, SMALL, WIDE = [1.08, 0.9, 1.08], [1.03, 1.1, 1.03], [1.05, 0.92, 1.05], [1.06, 1.07, 1.06]
WOUND = ([-12, 26, 0], [24, 0, 62], [-96, 0, -20])           # the arm drawn back behind him: where every g_fling starts


def g_mc_mex():
    """ANN_MEX-4..IN_MEX-4 (7.2 s). "On the drums!" (0.2) three hits on drums that are not there; "He lives in a CAVE!" (1.0) under a low roof of his own arm, looking out from beneath it; "And he
    brought a weapon" (1.7) in close, the hand by his mouth; "you are ALL" (3.0) a finger along every one of them; "too familiar with" (4.1) and round to himself; "MYSTERIOUS" (5.1) fingers rising like
    smoke; "MEX!" (6.0) up; the arm wound back."""
    a = ghost('g_mc_mex', 7.2, 'hold', [(0, FOLD, None), (5.0, FOLD, None), (5.9, SPREAD, OB), (7.2, HALF, IO)], lively=1.2)
    return played(a, [
        (0, None, [6, 0, 0], [-60, 0, 20], [-60, 0, -20], [0, 0, 0], [1, 1, 1], [0, 0, 0]),
        (0.2, IO, [-6, 0, 0], [-136, 0, 14], [-96, 0, -14], [0, 1, 0], TALL),
        (0.34, IQ, [10, -10, 0], [-62, 0, 6], [-104, 0, -14], [0, -1, 0], FLAT, [0, 0, 8]),
        (0.5, IO, [2, 0, 0], [-104, 0, 14], [-136, 0, -14], [0, 0.6, 0], [1, 1.02, 1]),
        (0.62, IQ, [10, 10, 0], [-112, 0, 14], [-62, 0, -6], [0, -1, 0], FLAT, [0, 0, -8]),
        (0.8, IO, [-10, 0, 0], [-160, 0, 24], [-160, 0, -24], [0, 2.4, 0], TALL, [0, 0, 0]),
        (0.94, IQ, [14, 0, 0], [-70, 0, 22], [-70, 0, -22], [0, -1.4, 0], FLAT),
        (1.25, OB, [24, -14, 8], [-158, -40, -10], [-40, 0, -34], [0, -2.6, 0], SMALL, [-8, 14, 4]),
        (1.6, IO, [26, 14, -4], [-162, -40, -10], [-44, 0, -30], [0, -2.6, 0], SMALL, [-10, -16, -4]),
        (2.0, IO, [20, -12, -6], [-108, -44, 0], [16, -30, -20], [0, -1, 0], [1.03, 0.96, 1.03], [0, 0, -6]),
        (2.9, IO, [22, 10, -4], [-104, -40, 0], [14, -30, -22], [0, -0.6, 0], None, [0, 6, 6]),
        (3.15, OB, [10, 26, 0], [-92, -30, 8], [12, -30, -24], [0, 0, 0], [1, 1.02, 1], [0, 0, 0]),
        (4.1, IO, [12, -28, 0], [-92, 0, 58], [12, -30, -24], [0, 0, 0], None, [4, -6, 4]),
        (4.5, OB, [-4, -6, 4], [-74, -52, 0], [-30, 0, -40], [0, 0.4, 0], [1, 1, 1], [0, 0, 10]),
        (4.95, IO, [18, 0, 0], [-40, 0, 24], [-40, 0, -24], [0, -2, 0], SMALL, [8, 0, 0]),
        (5.15, IO, [16, 8, 0], [-70, 0, 34], [-62, 0, -30], [0, -1.4, 0], None, [4, 0, 6]),
        (5.35, IO, [8, -8, 0], [-86, 0, 22], [-96, 0, -36], [0, -0.4, 0], None, [0, 0, -6]),
        (5.55, IO, [2, 8, 0], [-118, 0, 36], [-108, 0, -22], [0, 0.8, 0], None, [-2, 0, 6]),
        (5.75, IO, [-4, 0, 0], [-128, 0, 24], [-134, 0, -34], [0, 1.6, 0], [1, 1.04, 1], [0, 0, 0]),
        (5.98, OB, [-22, 0, 0], [-174, 0, 26], [-150, 0, -48], [0, 4.5, 0], [1.05, 1.13, 1.05], [-6, 0, 0]),
        (6.5, IO, [-18, 6, 0], [-166, 0, 32], [-140, 0, -44], [0, 2.6, 0], TALL, [-4, 0, 3]),
        (7.2, IO, WOUND[0], WOUND[1], WOUND[2], [0, 0, 0], [1.05, 1.1, 1.05], [0, 0, 0])])


def g_mc_zero():
    """ANN_ZERO-4..IN_ZERO-4 (7.6 s). "On the bass!" (0.6) low, slapping at one, a nod on each; "He dug up half the Nether," (1.5) with a shovel: down, and over his shoulder, twice; "and beat everyone
    who lived in it" (3.1) a fist into his palm, again, again, and a look along the front row, who live there; "ZERO" (5.3) both arms the big round nought of it; "BARBECUE!" (6.0) burst open; the arm wound back."""
    a = ghost('g_mc_zero', 7.6, 'hold', [(0, FOLD, None), (5.2, FOLD, None), (6.1, SPREAD, OB), (7.6, HALF, IO)], lively=1.2)
    return played(a, [
        (0, None, [0, 0, 0], [-40, 0, 16], [-40, 0, -20], [0, 0, 0], [1, 1, 1], [0, 0, 0]),
        (0.45, IO, [-8, 14, 8], [-34, -30, 0], [-24, 0, -100], [0, 0.6, 0], [1, 1.03, 1]),
        (0.64, IQ, [2, 12, 10], [-60, -34, 0], [-22, 0, -106], [0, -0.8, 0], SMALL, [10, 0, 0]),
        (0.84, IO, [-6, 12, 8], [-32, -30, 0], [-26, 0, -96], [0, 0.6, 0], [1, 1.03, 1], [-4, 0, 0]),
        (1.02, IQ, [2, 12, 10], [-60, -34, 0], [-20, 0, -110], [0, -0.8, 0], SMALL, [10, 0, 0]),
        (1.3, IO, [-8, 8, 4], [-60, 0, 14], [-50, 0, -30], [0, 0.4, 0], [1, 1.03, 1], [0, 0, 0]),
        (1.66, IO, [36, -14, 0], [-54, -20, 4], [-68, 14, 0], [0, -2.4, 0], FLAT, [-10, 0, 0]),
        (1.98, OB, [-16, 34, 0], [-140, 0, 60], [-116, -20, -10], [0, 1.6, 0], TALL, [0, -14, 0]),
        (2.4, IO, [38, -16, 0], [-52, -20, 4], [-66, 14, 0], [0, -2.6, 0], FLAT, [-10, 0, 0]),
        (2.74, OB, [-18, 38, 0], [-146, 0, 64], [-120, -20, -10], [0, 2, 0], TALL, [0, -16, 0]),
        (3.05, IO, [4, 0, 0], [-92, 0, 40], [-78, -20, 0], [0, 0, 0], [1, 1, 1], [0, 0, 0]),
        (3.25, IQ, [16, 12, 0], [-78, -30, 0], [-76, -14, 0], [0, -1, 0], SMALL, [6, 0, 0]),
        (3.46, IO, [2, 2, 0], [-94, 0, 44], [-78, -20, 0], [0, 0.6, 0], [1, 1.02, 1]),
        (3.66, IQ, [18, 12, 0], [-78, -30, 0], [-76, -14, 0], [0, -1.2, 0], SMALL, [8, 0, 0]),
        (3.88, IO, [0, 0, 0], [-98, 0, 50], [-78, -20, 0], [0, 1, 0], [1, 1.03, 1]),
        (4.08, IQ, [22, 14, 0], [-78, -30, 0], [-74, -14, 0], [0, -1.6, 0], FLAT, [10, 0, 0]),
        (4.45, IO, [16, 26, 0], [-76, -34, 0], [-72, -10, 0], [0, 0, 0], [1, 1, 1], [4, 10, 6]),
        (5.0, IO, [16, -24, 0], [-76, -34, 0], [-72, -10, 0], [0, 0, 0], None, [4, -10, -6]),
        (5.25, IO, [18, 0, 0], [-66, -10, 0], [-66, 10, 0], [0, -1.6, 0], SMALL, [0, 0, 0]),
        (5.6, OB, [-10, 0, 0], [-160, 0, 34], [-160, 0, -34], [0, 2.4, 0], TALL, [-6, 0, 0]),
        (5.95, IO, [-6, 0, 0], [-152, -34, 14], [-152, 34, -14], [0, 1.4, 0], [1, 1.04, 1], [0, 0, 0]),
        (6.2, OB, [-22, 0, 0], [-128, 0, 84], [-128, 0, -84], [0, 4, 0], [1.08, 1.12, 1.08], [-6, 0, 0]),
        (6.8, IO, [-18, -6, 0], [-120, 0, 78], [-122, 0, -80], [0, 2, 0], TALL, [-4, 0, -3]),
        (7.6, IO, WOUND[0], WOUND[1], WOUND[2], [0, 0, 0], [1.05, 1.1, 1.05], [0, 0, 0])])


def g_mc_blind():
    """ANN_BLIND-4..IN_BLIND-4 (7.9 s). "On lead guitar!" (0.7) one great windmill at the strings; "He died" (1.55) shot: folded over it; "FOUR HUNDRED times..." (2.2) sagging lower with every hundred, one hand
    left up; "and he NEVER" (3.3) the head up first; "stayed down!" (4.1) up off the floor in one, a fist; "BLIND" (5.4) a hand across his eyes; "HUSTLER!" (6.0) flung off them; the arm wound back."""
    a = ghost('g_mc_blind', 7.9, 'hold', [(0, FOLD, None), (1.5, FOLD, None), (2.0, DROOP, IO), (3.9, DROOP, None), (4.2, SPREAD, OB), (5.3, FOLD, IO), (6.1, SPREAD, OB), (7.9, HALF, IO)], lively=1.3)
    return played(a, [
        (0, None, [0, 0, 0], [-40, 0, 16], [-40, 0, -20], [0, 0, 0], [1, 1, 1], [0, 0, 0]),
        (0.4, IO, [-14, 6, 6], [-120, 0, 40], [-16, 0, -112], [0, 0.6, 0], [1, 1.04, 1], [-6, 0, 0]),
        (0.66, IO, [-18, 4, 6], [-172, 0, 30], [-14, 0, -118], [0, 2, 0], TALL),
        (0.86, IQ, [2, 8, 8], [-26, -30, 0], [-20, 0, -108], [0, -1, 0], SMALL, [8, 0, 0]),
        (1.4, IO, [-6, 4, 6], [-44, -34, 0], [-16, 0, -114], [0, 0, 0], [1, 1.02, 1], [-4, 0, 0]),
        (1.6, OX, [32, 0, -6], [-72, -50, 0], [-62, 46, 0], [0, -1.5, 2], FLAT, [10, 0, -6]),
        (2.05, IO, [14, 0, 12], [-150, 0, 30], [-60, 46, 0], [0, -2, 0], [1.03, 0.97, 1.03], [-6, 0, 10]),
        (2.4, IQ, [26, 0, -12], [-134, 0, 46], [-56, 40, 0], [0, -4, 0], SMALL, [6, 0, -12]),
        (2.8, IQ, [34, 0, 10], [-120, 0, 40], [-30, 20, -6], [0, -6, 0], FLAT, [12, 0, 12]),
        (3.2, IQ, [40, 0, 0], [-60, 0, 26], [6, 0, -8], [0, -7.5, 0], [1.12, 0.84, 1.12], [16, 0, 0]),
        (3.6, IO, [38, 0, 0], [-10, 0, 12], [6, 0, -10], [0, -7.5, 0], None, [-24, 0, 4]),
        (4.0, IO, [44, 0, 0], [30, 0, 20], [30, 0, -20], [0, -8, 0], [1.16, 0.78, 1.16], [-6, 0, 0]),
        (4.22, OB, [-20, 0, 0], [-172, 0, 18], [-40, 0, -40], [0, 5, 0], [0.94, 1.18, 0.94], [-8, 0, 0]),
        (4.6, IO, [-14, 0, 4], [-160, 0, 24], [-30, 0, -34], [0, 1, 0], TALL, [0, 0, 4]),
        (5.2, IO, [8, 0, 0], [-112, -20, 14], [-20, 0, -20], [0, 0, 0], [1, 1, 1], [0, 0, 0]),
        (5.45, OQ, [14, 10, 4], [-122, -30, 14], [-20, 0, -24], [0, -0.8, 0], SMALL, [0, 0, 4]),
        (5.95, IO, [16, -10, -4], [-120, -28, 16], [-24, 0, -20], [0, -0.8, 0], None, [0, 0, -4]),
        (6.15, OX, [-20, -14, 0], [-116, 0, 88], [-110, 0, -60], [0, 3.6, 0], [1.06, 1.13, 1.06], [-6, 0, 0]),
        (6.9, IO, [-16, 0, 0], [-112, 0, 78], [-106, 0, -54], [0, 1.6, 0], TALL, [-4, 0, 3]),
        (7.9, IO, WOUND[0], WOUND[1], WOUND[2], [0, 0, 0], [1.05, 1.1, 1.05], [0, 0, 0])])


def g_mc_melvin():
    """ANN_MELVIN-4..IN_MELVIN-4 (8.2 s). "And on the microphone!" (0.2) the hand laid on top of it; "He was too busy BUILDING" (1.7) one block on another on another, higher, up on his toes for the last; "to do anything
    notable..." (3.1) and it is all let drop with a shrug; "but he's got" (4.1) in close, a look each way; "a NICE basement!" (5.0) a finger down at it, twice, and a slow nod (the whispering hand is the one away from the camera); "MELVIN!" (6.5) up; the arm wound back."""
    a = ghost('g_mc_melvin', 8.2, 'hold', [(0, FOLD, None), (6.4, FOLD, None), (6.75, SPREAD, OB), (8.2, HALF, IO)], lively=1.1)
    return played(a, [
        (0, None, [0, 0, 0], [-40, 0, 16], [-30, 0, -20], [0, 0, 0], [1, 1, 1], [0, 0, 0]),
        (0.35, OB, [8, 10, 0], [-98, -10, 0], [14, -30, -20], [0, 0.6, 0], [1, 1.04, 1], [0, 0, 6]),
        (0.8, IO, [4, 12, 0], [-92, -8, 0], [14, -30, -20], [0, 0, 0], None, [0, 0, 8]),
        (1.0, OQ, [10, 10, 0], [-102, -10, 0], [14, -30, -22], [0, -0.4, 0], None, [4, 0, 4]),
        (1.45, IO, [10, 0, 0], [-60, 0, 10], [-50, 0, -10], [0, -1, 0], SMALL, [0, 0, 0]),
        (1.75, OQ, [16, 0, 0], [-60, -8, 0], [-74, 8, 0], [0, -1.6, 0], None, [6, 0, -4]),
        (2.0, IO, [10, 0, 0], [-96, -8, 0], [-72, 8, 0], [0, -0.6, 0], [1, 1, 1], [0, 0, 4]),
        (2.25, IO, [4, 0, 0], [-92, -8, 0], [-116, 8, 0], [0, 0.6, 0], None, [-4, 0, -4]),
        (2.5, IO, [-4, 0, 0], [-138, -8, 0], [-112, 8, 0], [0, 1.8, 0], [1, 1.05, 1], [-8, 0, 4]),
        (2.8, OB, [-12, 0, 0], [-134, -8, 0], [-164, 8, 0], [0, 3.6, 0], TALL, [-12, 0, 0]),
        (3.15, IO, [-8, 0, 0], [-128, 0, 30], [-140, 0, -30], [0, 2, 0], None, [0, 0, 0]),
        (3.45, IQ, [12, 0, 6], [-50, 0, 62], [-50, 0, -62], [0, -1, 0], SMALL, [0, 0, 12]),
        (3.85, IO, [8, 0, 5], [-46, 0, 56], [-46, 0, -56], [0, -0.6, 0], None, [0, 0, 14]),
        (4.2, IO, [20, 10, 0], [-20, 0, 14], [-108, 44, 0], [0, -1, 0], [1.02, 0.97, 1.02], [0, 0, 0]),
        (4.55, IO, [22, 10, 0], [-20, 0, 14], [-106, 44, 0], [0, -1, 0], None, [0, 24, 4]),
        (4.95, IO, [22, 10, 0], [-20, 0, 14], [-108, 44, 0], [0, -1, 0], None, [0, -22, -4]),
        (5.25, OB, [12, -8, 0], [-64, -6, 4], [-104, 40, 0], [0, 0.4, 0], [1, 1.02, 1], [8, 0, 0]),
        (5.42, IQ, [18, -8, 0], [-34, -6, 4], [-102, 40, 0], [0, -0.6, 0], None, [12, 0, 0]),
        (5.62, IO, [14, -8, 0], [-62, -6, 4], [-104, 40, 0], [0, 0.2, 0], None, [2, 0, 4]),
        (5.8, IQ, [20, -8, 0], [-32, -6, 4], [-102, 40, 0], [0, -0.8, 0], None, [14, 0, 4]),
        (6.15, IO, [6, 0, 4], [-24, 0, 20], [-60, 30, -10], [0, 0, 0], [1.02, 1.03, 1.02], [-6, 0, 10]),
        (6.45, IO, [18, 0, 0], [-40, 0, 30], [-40, 0, -30], [0, -2, 0], SMALL, [10, 0, 6]),
        (6.72, OB, [-22, 0, 0], [-170, 0, 32], [-170, 0, -32], [0, 5, 0], [1.05, 1.14, 1.05], [-8, 0, 0]),
        (7.4, IO, [-16, 6, 0], [-158, 0, 38], [-160, 0, -36], [0, 2, 0], TALL, [-4, 0, 4]),
        (8.2, IO, WOUND[0], WOUND[1], WOUND[2], [0, 0, 0], [1.05, 1.1, 1.05], [0, 0, 0])])


def _fling(name, after, length=6.0):
    """IN_X-4: the name: the arm comes round and is flung at them (0.12), all of him after it; then what he does while they come on."""
    a = ghost(name, length, 'hold', [(0, HALF, None), (0.2, SPREAD, OX), (1.6, SPREAD, None), (2.6, HALF, IO), (length, FOLD, IO)], lively=1.5)
    a.alive = 0.8
    return played(a, [(0, None, WOUND[0], WOUND[1], WOUND[2], [0, 0, 0], [1.05, 1.1, 1.05], [0, 0, 0]),
                      (0.16, OX, [18, -26, 0], [-98, 0, 46], [16, 0, -56], [0, -1.4, -1.5], [0.97, 1.05, 0.97], [0, 10, 0]),
                      (0.5, IO, [13, -22, 0], [-94, 0, 48], [12, 0, -50], [0, 0, -1], [1, 1.03, 1], [0, 8, 3]),
                      (0.9, IO, [14, -23, 0], [-97, 0, 45], [14, 0, -52], [0, 0, -1], None, [0, 8, -2])] + after)


def g_fling_mex():
    """The name thrown; a jump at what he does with it: hands over his head, a look at the crowd: you remember; and clapping him on."""
    return _fling('g_fling_mex', [
        (1.3, OB, [-20, 0, 0], [-170, 0, 20], [-150, 0, -30], [0, 3, 0], TALL, [0, 0, 0]),
        (1.7, IO, [-14, 0, 0], [-150, 0, 30], [-140, 0, -40], [0, 0, 0], [1, 1.02, 1]),
        (2.3, IO, [-6, -20, 0], [-96, 0, 60], [-20, 0, -24], [0, 0, 0], [1, 1, 1], [0, -12, 6]),
        (3.0, IO, [-4, 20, 0], [-88, 0, 66], [-24, 0, -20], [0, 0, 0], None, [0, 14, -6]),
        (3.5, IO, [6, 0, 0], [-88, -10, 0], [-88, 10, 0], [0, 0, 0])]
        + [(round(3.65 + 0.2 * i, 2), IO, [8 if i % 2 else 3, 0, 0], [-88, -22 if i % 2 else 6, 0], [-88, 22 if i % 2 else -6, 0], [0, 0.8 if i % 2 else 0, 0]) for i in range(11)]
        + [(6.0, IO, [0, 0, 0], [-30, 0, 16], [-30, 0, -16], [0, 0, 0], [1, 1, 1], [0, 0, 0])])


def g_fling_zero():
    """The name thrown; nodding to the bass, a finger keeping time on it; a chin at the front row."""
    return _fling('g_fling_zero', [
        (1.4, IO, [-6, -14, 4], [-60, -40, 0], [20, -30, -14], [0, 0, 0], [1.02, 1.05, 1.02], [0, 0, 0])]
        + [(round(1.7 + 0.32 * i, 2), IO, [4 if i % 2 else -6, -12, 5 if i % 4 < 2 else -5], [-66 if i % 2 else -54, -38, 0], [20, -30, -14], [0, -1 if i % 2 else 0.8, 0],
            [1.03, 0.96, 1.03] if i % 2 else [0.99, 1.04, 0.99], [10 if i % 2 else -6, 0, 0]) for i in range(12)]
        + [(6.0, IO, [-4, 0, 0], [-40, -10, 14], [16, -20, -16], [0, 0, 0], [1, 1, 1], [0, 0, 0])])


def g_fling_blind():
    """The name thrown, and himself after it: a bow, low, the arm still out: the floor is yours."""
    return _fling('g_fling_blind', [
        (1.2, IO, [-10, -18, 0], [-120, 0, 60], [-10, 0, -40], [0, 0.6, 0], TALL),
        (1.8, IO, [44, -14, 0], [-70, 0, 84], [-64, 50, 0], [0, 0.4, 1], SMALL, [6, 0, 0]),
        (2.5, IO, [40, -14, 0], [-74, 0, 80], [-64, 50, 0], [0, 0.4, 1], None, [-10, -8, 0]),
        (3.2, IO, [-6, -8, 0], [-30, 0, 26], [-20, 0, -14], [0, 0, 0], [1, 1.03, 1], [0, 0, 4]),
        (6.0, IO, [-4, 6, 0], [-14, 0, 14], [-10, 0, -12], [0, 0, 0], [1, 1, 1], [0, 0, -3])])


def g_fling_melvin():
    """The last name thrown; both arms up for all four of them, turned from one side of the house to the other: more."""
    return _fling('g_fling_melvin', [
        (1.25, OB, [-20, 0, 0], [-168, 0, 34], [-168, 0, -34], [0, 4, 0], TALL, [-4, 0, 0])]
        + [(round(1.6 + 0.3 * i, 2), IO, [-10 if i % 2 else -16, 18 - 7 * i, 0], [-120 if i % 2 else -160, 0, 44], [-160 if i % 2 else -120, 0, -44], [0, 1.6 if i % 2 else 0, 0], None, [0, 0, 5 if i % 2 else -5]) for i in range(6)]
        + [(3.6, IO, [-12, 0, 0], [-150, 0, 40], [-150, 0, -40], [0, 0, 0], TALL, [0, 0, 0]), (6.0, IO, [-6, 0, 0], [-30, 0, 20], [-30, 0, -20], [0, 0, 0], [1, 1, 1])])


def g_host():
    """BACK4+8..GETUP-8 (4.4 s): four of the band and one more at the doors: up on his toes over the heads to see; the hands together, delighted; clapping them down the aisle, bouncing."""
    a = ghost('g_host', 4.4, 'hold', [(0, FOLD, None), (0.5, HALF, OB), (4.4, HALF, None)], lively=1.3)
    a.alive = 0.8
    return played(a, [
        (0, None, [-6, 0, 0], [-30, 0, 20], [-30, 0, -20], [0, 0, 0], [1, 1, 1], [0, 0, 0]),
        (0.4, OB, [-10, -10, 6], [-128, -36, 0], [10, 0, -26], [0, 3, 0], TALL, [-6, 0, 6]),
        (0.9, IO, [-6, 12, -6], [-128, -38, 0], [10, 0, -24], [0, 3.4, 0], None, [-6, 0, -8]),
        (1.4, OB, [-14, 0, 0], [-110, 0, 64], [-110, 0, -64], [0, 1, 0], [1.05, 1.08, 1.05], [-4, 0, 0])]
        + [(round(1.8 + 0.18 * i, 2), IO, [4 if i % 2 else -2, 8 - i, 0], [-100, -22 if i % 2 else 8, 0], [-100, 22 if i % 2 else -8, 0], [0, 1.4 if i % 2 else 0, 0], None, [0, 0, 4 if i % 4 < 2 else -4]) for i in range(14)]
        + [(4.4, IO, [0, -4, 0], [-88, -4, 0], [-88, 4, 0], [0, 0, 0], [1, 1, 1], [0, 0, 0])])


def g_getup():
    """GETUP-8..ANN_GO-8 (7.2 s). "Amigos!" (0.4) the arms wide; "What are you waiting for?" (1.0) the shoulders up, palms out; "Get UP here!" (2.2) down for it, and both arms hauling them up: once, and again; then a hand
    down to each as they come, a slap on a back, a look along the line of them, and a proud breath."""
    a = ghost('g_getup', 7.2, 'hold', [(0, HALF, None), (0.45, SPREAD, OB), (1.0, HALF, IO), (2.1, FOLD, IO), (2.5, SPREAD, OB), (3.6, HALF, IO), (7.2, HALF, None)], lively=1.3)
    a.alive = 0.8
    return played(a, [
        (0, None, [0, 0, 0], [-60, 0, 20], [-60, 0, -20], [0, 0, 0], [1, 1, 1], [0, 0, 0]),
        (0.25, IO, [10, 0, 0], [-60, -20, 0], [-60, 20, 0], [0, -1, 0], SMALL),
        (0.5, OB, [-14, 0, 0], [-104, 0, 74], [-104, 0, -74], [0, 2, 0], WIDE, [-4, 0, 0]),
        (0.95, IO, [-6, 0, 0], [-92, 0, 66], [-92, 0, -66], [0, 0, 0], [1, 1.02, 1]),
        (1.25, OB, [4, 0, 8], [-54, -10, 56], [-54, 10, -56], [0, 1.4, 0], [1.02, 0.97, 1.02], [0, 0, 14]),
        (1.8, IO, [6, 0, 7], [-50, -10, 60], [-50, 10, -60], [0, 1, 0], None, [0, 0, 16]),
        (2.15, IO, [30, 0, 0], [-40, 0, 34], [-40, 0, -34], [0, -2.6, 0], FLAT, [-4, 0, 0]),
        (2.5, OB, [-18, 0, 0], [-160, 0, 22], [-160, 0, -22], [0, 3.6, 0], TALL, [-6, 0, 0]),
        (2.85, IO, [20, 0, 0], [-46, 0, 16], [-46, 0, -16], [0, -1.6, 0], SMALL, [-6, 0, 0]),
        (3.15, OB, [-14, 0, 0], [-150, 0, 26], [-150, 0, -26], [0, 2.6, 0], TALL, [-4, 0, 0]),
        (3.7, IO, [22, 20, 0], [-62, -10, 14], [-20, 0, -30], [0, -0.6, 0], [1, 1, 1], [0, 8, 0]),
        (4.05, OB, [2, 14, 0], [-104, -10, 16], [-24, 0, -26], [0, 0.6, 0], None, [0, 6, 6]),
        (4.5, IO, [20, -20, 0], [-30, 0, 26], [-62, 10, -14], [0, -0.6, 0], None, [0, -8, 0]),
        (4.85, OB, [2, -14, 0], [-30, 0, 24], [-104, 10, -16], [0, 0.6, 0], None, [0, -6, -6]),
        (5.35, IO, [-2, 24, 0], [-30, 0, 20], [-40, 0, -20], [0, 0, 0], None, [0, 14, 4]),
        (6.0, IO, [-2, -22, 0], [-60, -46, 0], [-34, 0, -20], [0, 0, 0], None, [0, -14, -4]),
        (6.5, IO, [-14, 0, 0], [-66, -52, 0], [-20, 0, -26], [0, 1.4, 0], [1.05, 1.1, 1.05], [-6, 0, 0]),
        (7.2, IO, [2, 0, 0], [-60, 0, 20], [-20, 0, -20], [0, 0, 0], [1, 1, 1], [0, 0, 0])])


def g_groids():
    """GROIDS-8..DIM+4 (6.2 s). "Ladies and gentlemen..." (0.7) a hand out and a bow to this side, to that; "and other things with too many heads..." (2.1) his own arms up as two more of them, looking about, and at each other;
    "THE GROIDS!" (4.1) down small, and everything thrown up at the banner."""
    a = ghost('g_groids', 6.2, 'hold', [(0, FOLD, None), (0.8, HALF, OB), (3.9, FOLD, IO), (4.4, SPREAD, OB), (6.2, SPREAD, None)], lively=1.3)
    a.alive = 0.8
    return played(a, [
        (0, None, [-4, 0, 0], [-20, 0, 16], [-50, -30, -15], [0, 0, 0], [1, 1.01, 1], [0, 0, 0]),
        (0.45, IO, [-10, 14, 0], [-96, 0, 50], [16, -30, -18], [0, 1, 0], TALL),
        (0.9, IO, [22, 22, 0], [-72, 0, 74], [14, -30, -20], [0, 0, 0], SMALL, [4, 0, 0]),
        (1.25, IO, [-6, 0, 0], [-40, -20, 20], [-80, 0, -30], [0, 0.6, 0], [1, 1.02, 1]),
        (1.7, IO, [22, -22, 0], [14, 30, 20], [-72, 0, -74], [0, 0, 0], SMALL, [4, 0, 0]),
        (2.1, IO, [2, 0, 0], [-80, 0, 34], [-80, 0, -34], [0, 0, 0], [1, 1, 1]),
        (2.45, OB, [-4, 0, 6], [-158, 0, 40], [-128, 0, -56], [0, 1, 0], None, [0, 10, 6]),
        (2.85, IO, [-2, 0, -6], [-132, 0, 46], [-160, 0, -34], [0, 0.4, 0], None, [0, -18, -8]),
        (3.25, IO, [-4, 0, 5], [-162, 0, 22], [-140, 0, -24], [0, 1, 0], None, [-8, 16, 4]),
        (3.6, IO, [0, 0, 0], [-146, 0, 30], [-160, 0, -28], [0, 0.4, 0], None, [4, -12, 0]),
        (4.05, IO, [28, 0, 0], [-40, -20, 0], [-40, 20, 0], [0, -2.6, 0], FLAT, [0, 0, 0]),
        (4.35, OB, [-24, 0, 0], [-166, 0, 40], [-166, 0, -40], [0, 6, 0], [1.05, 1.16, 1.05], [-8, 0, 0]),
        (5.0, IO, [-18, 6, 0], [-154, 0, 46], [-158, 0, -44], [0, 3, 0], TALL, [-4, 0, 4]),
        (6.2, IO, [-16, -6, 0], [-158, 0, 42], [-152, 0, -46], [0, 2, 0], [1.03, 1.06, 1.03], [-4, 0, -4])])


def g_noise():
    """ANN_GO-8..CLICKS (9.8 s). "They beat every single one of you..." (0.6) a finger at one, at another, at a third, along the lot; "and you came ANYWAY!" (3.1) both hands to his heart, and open; "Make some NOISE!" (4.6) down,
    and up with both arms; a hand to his ear: is that all? (6.0) up again, higher, and the arms beating time for them till the sticks click."""
    a = ghost('g_noise', 9.8, 'hold', [(0, FOLD, None), (3.4, HALF, IO), (3.8, SPREAD, OB), (4.6, FOLD, IO), (5.0, SPREAD, OB), (6.2, HALF, IO), (6.9, SPREAD, OB), (9.8, SPREAD, None)], lively=1.4)
    a.alive = 0.8
    return played(a, [
        (0, None, [0, 0, 0], [-60, 0, 20], [-20, 0, -20], [0, 0, 0], [1, 1, 1], [0, 0, 0]),
        (0.5, IO, [-6, 20, 0], [-124, 0, 10], [16, -30, -16], [0, 0.6, 0], [1, 1.03, 1]),
        (0.72, OQ, [16, 22, 0], [-88, -20, 0], [16, -30, -16], [0, -0.8, 0], [1.02, 0.98, 1.02], [6, 0, 0]),
        (1.15, IO, [-4, 0, 0], [-122, 0, 16], [16, -30, -16], [0, 0.6, 0], [1, 1.03, 1], [0, 0, 0]),
        (1.36, OQ, [16, -2, 0], [-88, 0, 10], [16, -30, -16], [0, -0.8, 0], [1.02, 0.98, 1.02], [6, 0, 0]),
        (1.75, IO, [-4, -20, 0], [-122, 0, 30], [16, -30, -16], [0, 0.6, 0], [1, 1.03, 1], [0, 0, 0]),
        (1.95, OQ, [16, -24, 0], [-88, 0, 36], [16, -30, -16], [0, -0.8, 0], [1.02, 0.98, 1.02], [6, 0, 0]),
        (2.9, IO, [14, 24, 0], [-90, -34, 0], [16, -30, -16], [0, 0, 0], [1, 1, 1], [2, 8, 4]),
        (3.3, IO, [12, 0, 0], [-72, -50, 0], [-68, 50, 0], [0, -1, 0], SMALL, [6, 0, 6]),
        (3.75, OB, [-16, 0, 0], [-104, 0, 76], [-104, 0, -76], [0, 2, 0], WIDE, [-6, 0, 0]),
        (4.25, IO, [-10, 0, 0], [-98, 0, 70], [-98, 0, -70], [0, 0.4, 0], [1, 1.03, 1]),
        (4.65, IO, [32, 0, 0], [30, 0, 24], [30, 0, -24], [0, -3, 0], [1.14, 0.82, 1.14], [-8, 0, 0]),
        (4.98, OB, [-24, 0, 0], [-172, 0, 26], [-172, 0, -26], [0, 6, 0], [0.97, 1.17, 0.97], [-8, 0, 0]),
        (5.5, IO, [-16, 0, 0], [-160, 0, 34], [-160, 0, -34], [0, 1.6, 0], TALL),
        (6.05, IO, [10, 0, -14], [-120, -34, 30], [-20, 0, -30], [0, 0, 0], [1, 1, 1], [0, 0, -6]),
        (6.55, IO, [14, 0, -18], [-122, -34, 32], [-24, 0, -26], [0, -0.6, 0], None, [0, 0, -8]),
        (6.85, OB, [-24, 0, 0], [-174, 0, 22], [-174, 0, -22], [0, 7, 0], [0.96, 1.18, 0.96], [-8, 0, 0])]
        + [(round(7.2 + 0.26 * i, 2), IO, [-6 if i % 2 else -18, 12 if i % 4 < 2 else -12, 0], [-124 if i % 2 else -168, 0, 40], [-124 if i % 2 else -168, 0, -40], [0, 0 if i % 2 else 3, 0],
            [1.05, 0.96, 1.05] if i % 2 else [1, 1.09, 1], [6 if i % 2 else -4, 0, 0]) for i in range(10)]
        + [(9.8, IO, [-10, 0, 0], [-150, 0, 34], [-150, 0, -34], [0, 1, 0], [1, 1.03, 1], [0, 0, 0])])


def g_hurrah():
    """LASTHIT.. (12 s): the last chord: up with it, both fists; bouncing with the noise; turned to the band, an arm out to them; clapping them; a hand to his heart; and up once more."""
    a = ghost('g_hurrah', 12.0, 'hold', [(0, FOLD, None), (0.15, SPREAD, OB), (2.6, SPREAD, None), (3.4, HALF, IO), (8.6, HALF, None), (9.0, SPREAD, OB), (12.0, SPREAD, None)], lively=1.5)
    hop = [(round(0.35 + 0.22 * i, 2), IO, [-10 if i % 2 else -16, 10 if i % 4 < 2 else -10, 0], [-160 if i % 2 else -174, 0, 28], [-174 if i % 2 else -160, 0, -28], [0, 0 if i % 2 else 3.4, 0],
            [1.05, 0.95, 1.05] if i % 2 else [0.98, 1.08, 0.98], [0, 0, 5 if i % 4 < 2 else -5]) for i in range(11)]
    clap = [(round(5.0 + 0.2 * i, 2), IO, [4 if i % 2 else -4, -14 + 2 * i, 0], [-104, -22 if i % 2 else 8, 0], [-104, 22 if i % 2 else -8, 0], [0, 1.4 if i % 2 else 0, 0], None, [0, 0, 4 if i % 4 < 2 else -4]) for i in range(12)]
    more = [(round(9.3 + 0.24 * i, 2), IO, [-8 if i % 2 else -16, -10 if i % 4 < 2 else 10, 0], [-172 if i % 2 else -150, 0, 30], [-150 if i % 2 else -172, 0, -30], [0, 0 if i % 2 else 3, 0],
             [1.04, 0.96, 1.04] if i % 2 else [0.98, 1.07, 0.98], [0, 0, 5 if i % 4 < 2 else -5]) for i in range(11)]
    return played(a, [(0, None, [4, 0, 0], [-30, 0, 12], [-30, 0, -12], [0, 0, 0], [1.04, 0.92, 1.04], [0, 0, 0]),
                      (0.15, OB, [-18, 0, 0], [-172, 0, 30], [-172, 0, -30], [0, 5, 0], [0.96, 1.15, 0.96], [-6, 0, 0])] + hop
                  + [(3.1, IO, [-6, 22, 0], [-60, 0, 60], [-150, 0, -30], [0, 0, 0], [1, 1.02, 1], [0, 10, 6]),
                     (3.6, OB, [-8, -24, 0], [-92, 0, 72], [-20, 0, -30], [0, 0.6, 0], [1.03, 1.05, 1.03], [0, -8, -6]),
                     (4.6, IO, [-4, -26, 0], [-88, 0, 66], [-24, 0, -26], [0, 0, 0], [1, 1, 1], [0, -10, 4])] + clap
                  + [(7.7, IO, [14, 0, 0], [-72, -52, 0], [-20, 0, -20], [0, -0.6, 0], SMALL, [6, 0, 8]),
                     (8.5, IO, [18, 0, 0], [-70, -52, 0], [-16, 0, -20], [0, -1.4, 0], None, [4, 0, -6]),
                     (9.0, OB, [-22, 0, 0], [-174, 0, 26], [-174, 0, -26], [0, 6, 0], [0.96, 1.16, 0.96], [-8, 0, 0])] + more
                  + [(12.0, IO, [-10, 0, 0], [-160, 0, 28], [-160, 0, -28], [0, 0, 0], [1, 1.03, 1], [0, 0, 0])])


def g_mystand():
    """6.0 s loop. Hanging in the air, easy, and never idle: his weight to one side, a hand brushed down his front; to the other, a roll of the shoulder, a look round over it; back."""
    a = ghost('g_stand', 6.0, True, [(0, DROOP, None), (2.6, ([0, 66, -44], [56, 56, 56]), IO), (6.0, DROOP, IO)])
    return played(a, [
        (0, None, [0, 0, 2], [-8, 0, 12], [-4, 0, -10], [0, 0, 0], [1, 1, 1], [0, 0, 0]),
        (1.0, IO, [-3, 6, 6], [-14, 0, 14], [6, 0, -14], [0.8, 0.6, 0], [1.01, 1.03, 1.01], [0, 0, -5]),
        (1.7, IO, [-2, 8, 7], [-66, -44, 0], [8, 0, -16], [1, 0.4, 0], None, [4, 4, -6]),
        (2.2, IO, [-4, 6, 6], [-36, -34, 4], [8, 0, -14], [0.8, 0.6, 0], None, [2, 0, -4]),
        (2.9, IO, [2, -4, 0], [-10, 0, 12], [-8, 0, -12], [0, -0.4, 0], [1.02, 0.97, 1.02], [0, 0, 0]),
        (3.6, IO, [-4, -10, -6], [2, 0, 16], [-30, 0, -34], [-0.8, 0.6, 0], [1, 1.03, 1], [0, -12, 6]),
        (4.2, IO, [-3, -12, -6], [4, 0, 16], [10, 0, -26], [-1, 0.4, 0], None, [-2, -16, 7]),
        (5.0, IO, [0, -4, -3], [-6, 0, 12], [-4, 0, -12], [-0.4, 0, 0], None, [0, -4, 2]),
        (6.0, IO, [0, 0, 2], [-8, 0, 12], [-4, 0, -10], [0, 0, 0], [1, 1, 1], [0, 0, 0])])


def g_swagger():
    """2.4 s loop. Through them like he owns the place: the shoulders rolling, one hand out ahead parting the crowd, a nod to this side, two fingers to that."""
    a = ghost('g_vip', 2.4, True, trail=12, lively=1.0)
    return played(a, [
        (0, None, [-6, 13, 6], [-74, -24, 26], [32, -30, -12], [0.8, 0, 0], [1.04, 1.0, 1.04], [0, -8, -5]),
        (0.3, IO, [-9, 4, 1], [-80, 0, 38], [24, -26, -16], [0, 1.5, 0], [1.0, 1.08, 1.0], [-3, 0, 0]),
        (0.6, IO, [-5, -13, -6], [-72, 18, 44], [14, -20, -22], [-0.8, 0, 0], [1.04, 1.0, 1.04], [6, 10, 5]),
        (0.9, IO, [-9, -4, -1], [-78, 0, 34], [22, -26, -16], [0, 1.5, 0], [1.0, 1.08, 1.0], [-4, 0, 0]),
        (1.2, IO, [-6, 13, 6], [-66, -22, 24], [30, -30, -12], [0.8, 0, 0], [1.04, 1.0, 1.04], [0, -8, -5]),
        (1.5, IO, [-10, 4, 1], [-132, -20, 14], [24, -26, -16], [0, 1.7, 0], [1.0, 1.08, 1.0], [-4, 4, 4]),
        (1.72, OQ, [-5, -8, -4], [-112, -6, 34], [16, -22, -20], [-0.6, 0.3, 0], [1.03, 1.02, 1.03], [6, 12, 6]),
        (2.05, IO, [-9, -4, -1], [-84, 0, 36], [24, -28, -16], [0, 1.5, 0], [1.0, 1.08, 1.0], [-3, 0, 0]),
        (2.4, IO, [-6, 13, 6], [-74, -24, 26], [32, -30, -12], [0.8, 0, 0], [1.04, 1.0, 1.04], [0, -8, -5])])


def g_sway():
    """2.4 s loop. Getting about: leaning into it and banking slow from one side to the other, the arms trailing loose, one and then the other let out as he comes round; the tail streaming behind."""
    a = ghost('g_glide', 2.4, True, trail=17, lively=0.9)
    return played(a, [
        (0, None, [24, 6, 9], [22, 0, 18], [36, 0, -40], [0.8, 0, 0], [0.98, 1.04, 0.98], [-4, -6, -6]),
        (0.6, IO, [20, 0, 0], [30, 0, 26], [28, 0, -28], [0, 1.4, 0], [1.02, 1.0, 1.02], [-3, 0, 0]),
        (1.2, IO, [24, -6, -9], [36, 0, 40], [22, 0, -18], [-0.8, 0, 0], [0.98, 1.04, 0.98], [-4, 6, 6]),
        (1.8, IO, [20, 0, 0], [28, 0, 28], [30, 0, -26], [0, 1.4, 0], [1.02, 1.0, 1.02], [-3, 0, 0]),
        (2.4, IO, [24, 6, 9], [22, 0, 18], [36, 0, -40], [0.8, 0, 0], [0.98, 1.04, 0.98], [-4, -6, -6])])


def g_trudge():
    """1.6 s loop. On his way, the spring gone out of him: slumped, sinking at every step and dragged up out of it, the arms swinging like two wet towels."""
    a = ghost('g_walk', 1.6, True, [(0, DROOP, None), (1.6, DROOP, None)], trail=13, lively=0.9)
    return played(a, [
        (0, None, [20, 6, 9], [24, 0, 6], [-8, 0, -12], [1, -2, 0], [1.07, 0.92, 1.07], [10, -4, -6]),
        (0.4, IO, [15, 0, 0], [8, 0, 10], [8, 0, -10], [0, 0.6, 0], [1.01, 1.0, 1.01], [4, 0, 0]),
        (0.8, IO, [20, -6, -9], [-8, 0, 12], [24, 0, -6], [-1, -2, 0], [1.07, 0.92, 1.07], [10, 4, 6]),
        (1.2, IO, [15, 0, 0], [8, 0, 10], [8, 0, -10], [0, 0.6, 0], [1.01, 1.0, 1.01], [4, 0, 0]),
        (1.6, IO, [20, 6, 9], [24, 0, 6], [-8, 0, -12], [1, -2, 0], [1.07, 0.92, 1.07], [10, -4, -6])])


def g_carried():
    """3.2 s loop. Held up by the scruff, carried off: arms folded in a huff, swinging with each of the bouncer's steps; then they come undone: a finger back at the doors, shaken at the lot of them; and folded again, the head turned away."""
    a = ghost('g_dangle', 3.2, True, [(0, DROOP, None), (3.2, DROOP, None)], trail=-6, lively=1.7)
    a.rot('root', [(round(0.4 * i, 2), [8 if i % 2 == 0 else 1, 0, (0, 7, 0, -7)[(i + 1) % 4]]) for i in range(9)])
    return played(a, [
        (0, None, [-8, 0, 0], [-64, -50, 0], [-58, 54, 0], None, SMALL, [0, 14, 5]),
        (0.8, IO, [-4, 0, 0], [-68, -52, 0], [-62, 56, 0], None, [1.03, 0.97, 1.03], [6, 16, 6]),
        (1.1, IO, [2, -10, 0], [-60, -10, 20], [-50, 30, -10], None, SMALL, [0, 0, 0]),
        (1.35, OB, [-6, -26, 0], [-110, 0, 74], [-20, 0, -40], None, TALL, [0, -16, 0]),
        (1.55, OQ, [2, -28, 0], [-84, 0, 74], [-20, 0, -40], None, None, [8, -16, 0]),
        (1.75, OQ, [-4, -26, 0], [-112, 0, 72], [-24, 0, -38], None, None, [-4, -14, 0]),
        (1.95, OQ, [2, -28, 0], [-84, 0, 74], [-20, 0, -40], None, None, [8, -16, 0]),
        (2.4, IO, [-10, 0, 0], [-60, -20, 10], [-54, 20, -10], None, [1.03, 1.03, 1.03], [-4, 0, 0]),
        (2.7, OB, [-10, 4, 0], [-66, -52, 0], [-60, 56, 0], None, SMALL, [-6, 18, 6]),
        (3.2, IO, [-8, 0, 0], [-64, -50, 0], [-58, 54, 0], None, SMALL, [0, 14, 5])])


def g_atwheel(name='g_wheel'):
    """6.0 s loop. At the wheel, both hands on it: a little to the left with the road, back; the fingers of one hand drummed on it; a look in the mirror, a look at the window; a sigh, and up straight again."""
    a = seat(name, 6.0, lively=0.4)
    a.alive, a.loop = 0, True
    return played(a, [
        (0, None, [16, 0, 0], WHEEL_R, WHEEL_L, [0, 0, 0], [1.02, 0.98, 1.02], [0, 0, 0]),
        (0.7, IO, [14, 4, 6], [-78, -16, 4], [-52, 16, 4], [0, 0.3, 0], None, [0, 4, 3]),
        (1.4, IO, [16, -3, -4], [-54, -16, -4], [-76, 16, -4], [0, 0, 0], None, [0, -4, -3]),
        (1.9, IO, [16, 0, 0], [-62, -16, 0], [-64, 16, 0], [0, 0, 0], [1.0, 1.01, 1.0], [0, 0, 0]),
        (2.05, OQ, [16, 0, 1], [-70, -16, 0], None, None, None, [3, 0, 0]),
        (2.2, OQ, [16, 0, 2], [-60, -16, 0], None, None, None, [0, 0, 1]),
        (2.35, OQ, [16, 0, 2], [-70, -16, 0], None, None, None, [3, 0, 2]),
        (2.5, OQ, [16, 0, 2], [-60, -16, 0], [-64, 16, 0], None, None, [0, 0, 2]),
        (3.0, IO, [10, -6, 5], [-62, -16, 0], [-64, 16, 0], [0, 0.6, 0], [0.99, 1.04, 0.99], [-8, -16, 6]),
        (3.6, IO, [10, -6, 5], [-64, -16, 0], [-62, 16, 0], [0, 0.6, 0], None, [-8, -18, 7]),
        (4.2, IO, [14, 8, -4], [-62, -16, 0], [-66, 16, 0], [0, 0.2, 0], [1, 1, 1], [0, 16, -4]),
        (4.8, IO, [4, 2, 0], [-64, -16, 0], [-62, 16, 0], [0, 1, 0], [1.03, 1.07, 1.03], [-6, 4, 0]),
        (5.3, IO, [22, 0, 0], [-60, -16, 0], [-60, 16, 0], [0, -0.5, 0], [1.07, 0.92, 1.07], [6, 0, 0]),
        (6.0, IO, [16, 0, 0], WHEEL_R, WHEEL_L, [0, 0, 0], [1.02, 0.98, 1.02], [0, 0, 0])])


def g_ofdrive():
    """6.0 s loop. The same, out of the ofrenda's lane: both hands on the wheel, the wings tucked small."""
    return g_atwheel('g_drive')


def g_preened():
    """GORGEOUS (2.6 s): this side of his jaw in the mirror; that side; the chin lifted; a lick of the thumb along a brow; and he likes it: "...Still gorgeous.\""""
    a = seat('g_admire', 2.6)
    return played(a, [
        (0, None, [10, 0, 0], [-110, -40, -20], WHEEL_L, [0, 0, 0], [1, 1, 1], [0, 0, 0]),
        (0.35, OQ, [2, 8, 4], [-112, -44, -22], WHEEL_L, [0, 0.8, 0], [1, 1.03, 1], [0, 24, 8]),
        (0.8, IO, [2, -8, -4], [-114, -42, -20], None, [0, 0.8, 0], None, [0, -24, -8]),
        (1.2, IO, [-6, 0, 2], [-120, -36, -14], None, [0, 1.4, 0], [0.98, 1.06, 0.98], [-14, 0, 4]),
        (1.6, IO, [0, 6, 6], [-150, -30, -14], None, [0, 1, 0], None, [0, 10, 10]),
        (1.85, OQ, [0, 6, 6], [-148, -14, 0], None, [0, 1, 0], None, [0, 10, 12]),
        (2.6, IO, [4, 0, 4], [-112, -42, -18], WHEEL_L, [0, 0.4, 0], [1.02, 1.0, 1.02], [6, -4, 8])])


def g_frank():
    """HONESTLY (2.6 s): turned to the pig's ghost, leaning right over to it, an open palm: "Tell me honestly." The brow comes down to its level; the palm turned over: well?"""
    a = seat('g_honest', 2.6)
    return played(a, [
        (0, None, [2, 0, 4], [-114, -42, -18], WHEEL_L, [0, 0.4, 0], [1, 1, 1], [0, 0, 6]),
        (0.45, OB, [12, 0, 12], [-82, 30, 34], WHEEL_L, [1, 0, 0], [1.02, 0.98, 1.02], [6, 0, 10]),
        (1.0, IO, [14, 0, 14], [-72, 30, 40], None, [1.2, -0.2, 0], None, [10, 0, 14]),
        (1.3, OQ, [12, 0, 12], [-86, 30, 34], None, [1, 0.2, 0], None, [4, 0, 12]),
        (1.9, IO, [16, 0, 15], [-70, 34, 44], None, [1.4, -0.4, 0], [1.03, 0.96, 1.03], [10, 0, 18]),
        (2.6, IO, [15, 0, 14], [-74, 32, 42], WHEEL_L, [1.2, -0.2, 0], None, [8, 0, 16])])


def g_pleased():
    """IKNOW (2.4 s): it said so; the hand laid on his chest; back in the seat, taller; a slow nod, eyes shut, and another: "...I know.\""""
    a = seat('g_smug', 2.4)
    return played(a, [
        (0, None, [12, 0, 12], [-80, 28, 32], WHEEL_L, [1, 0, 0], [1, 1, 1], [8, 0, 14]),
        (0.4, OB, [-10, 0, 0], [-100, -54, -8], WHEEL_L, [0, 1.6, 0], [1.03, 1.08, 1.03], [-10, 0, 0]),
        (0.85, IO, [2, 0, -3], [-98, -54, -8], None, [0, 0.6, 0], [1.01, 1.0, 1.01], [16, -6, -4]),
        (1.25, IO, [-8, 0, 0], [-102, -54, -8], None, [0, 1.4, 0], [1.02, 1.06, 1.02], [-8, 0, 0]),
        (1.7, IO, [0, 0, 3], [-98, -54, -8], None, [0, 0.8, 0], [1.01, 1.01, 1.01], [12, 6, 5]),
        (2.4, IO, [-7, 0, 2], [-98, -52, -8], WHEEL_L, [0, 1.2, 0], [1.02, 1.04, 1.02], [-6, 4, 6])])


def g_wonder():
    """REVEAL (3.6 s): up off the seat over the wheel to see all of it: along the sign to one end, and to the other, and up; the breath let out: "Now THAT... is a venue."; a nod."""
    a = seat('g_awe', 3.6)
    return played(a, [
        (0, None, [8, 0, 0], [-60, -16, 4], WHEEL_L, [0, 0, 0], [1, 1, 1], [0, 0, 0]),
        (0.7, IO, [-12, 0, 0], [-80, -16, 0], [-80, 16, 0], [0, 1.6, -1], [0.96, 1.08, 0.96], [-8, 0, 0]),
        (1.3, IO, [-12, 0, 3], [-78, -16, 0], [-80, 16, 0], [0, 1.8, -1], None, [-10, 20, 5]),
        (2.0, IO, [-12, 0, -3], [-80, -16, 0], [-78, 16, 0], [0, 1.8, -1], None, [-10, -20, -5]),
        (2.5, IO, [-18, 0, 0], [-80, -16, 0], [-80, 16, 0], [0, 2.2, -1], [0.98, 1.1, 0.98], [-16, 0, 0]),
        (3.0, IO, [4, 0, 0], [-72, -16, 0], [-72, 16, 0], [0, 0.4, 0], [1.05, 0.96, 1.05], [10, 0, 4]),
        (3.6, IO, [-6, 0, 0], [-74, -16, 0], [-72, 16, 0], [0, 0.8, 0], [1.01, 1.02, 1.01], [-4, 0, 5])])



def longer(fn, length, rows, wings=None):
    """The clip run on to {@code length} with more poses (played's rows): what he does while the scene is still on him."""
    def make():
        a = fn()
        a.length = length
        if wings:
            wing_keys(a, [(t, w[0], w[1], e) for t, w, e in wings])
        return played(a, rows)
    make.__name__, make.__doc__ = fn.__name__, fn.__doc__
    return make


g_fit_on = longer(g_fit, 4.8, [      # and then the two of them are looked at, one, the other, hands at his sides: well?
    (3.1, IO, [8, 0, 0], [-6, 0, 10], [-6, 0, -10], [0, 0, 0], [1, 0.97, 1], [0, 0, 0]),
    (3.5, IO, [-4, 14, 4], [-40, 0, 46], [-12, 0, -16], [0, 0.4, 0], [1, 1.03, 1], [0, 16, 8]),
    (4.0, IO, [-4, -14, -4], [-44, 0, 50], [-44, 0, -50], [0, 0.4, 0], None, [0, -18, -8]),
    (4.5, IO, [-12, 0, 0], [-62, -50, 0], [-56, 54, 0], [0, 0.8, 0], [1.03, 1.07, 1.03], [-6, 0, 4]),
    (4.8, IO, [-10, 0, 0], [-64, -50, 0], [-58, 54, 0], [0, 0.6, 0], [1.02, 1.05, 1.02], [-4, 0, 4])])
g_plonk_on = longer(g_plonk, 3.5, [  # a brush of one shoulder, of the other; a look up the line and back over it: nobody saw that
    (1.3, IO, [-6, 0, 0], [-8, 0, 10], [-8, 0, -10], [0, 0, 0], [1, 1, 1], [0, 0, 0]),
    (1.6, OB, [-4, 0, 5], [-14, 0, 12], [-108, 52, 0], [0, 0.4, 0], [1, 1.02, 1], [0, -10, -8]),
    (1.78, OQ, [-4, 0, 5], [-14, 0, 12], [-98, 36, 0], None, None, [0, -8, -8]),
    (2.1, OB, [-4, 0, -5], [-108, -52, 0], [-14, 0, -12], [0, 0.4, 0], None, [0, 10, 8]),
    (2.28, OQ, [-4, 0, -5], [-98, -36, 0], [-14, 0, -12], None, None, [0, 8, 8]),
    (2.7, IO, [-2, 20, 0], [-14, 0, 12], [-10, 0, -10], [0, 0, 0], None, [0, 14, 0]),
    (3.1, IO, [-2, -18, 0], [-10, 0, 10], [-12, 0, -12], [0, 0, 0], None, [0, -14, 0]),
    (3.5, IO, [-6, 0, 0], [-12, 0, 12], [-12, 0, -12], [0, 0, 0], [1, 1.02, 1], [-4, 0, 0])])
g_notlast_on = longer(g_notlast, 6.2, [      # up and down on his toes; a gracious nod back at the small one; his front smoothed: things are looking up
    (3.0, IO, [-10, 0, 0], [-8, 0, 14], [-8, 0, -14], [0, 0, 0], [1.04, 1.07, 1.04], [0, 0, 0]),
    (3.35, IO, [-8, 0, 3], [24, -30, 16], [24, 30, -16], [0, 2, 0], [1, 1.09, 1], [-6, 0, 5]),
    (3.7, IO, [-4, 0, -3], [24, -30, 16], [24, 30, -16], [0, -0.6, 0], [1.05, 0.98, 1.05], [4, 0, -5]),
    (4.1, IO, [4, 48, 0], [20, -26, 16], [22, 28, -16], [0, 0, 0], [1, 1, 1], [0, 16, 0]),
    (4.35, OQ, [16, 50, 0], None, None, [0, -0.6, 0], None, [8, 16, 0]),
    (4.65, IO, [2, 46, 0], [10, -10, 16], [10, 10, -16], [0, 0, 0], None, [0, 12, 0]),
    (5.1, IO, [-8, 0, 0], [-74, -40, 0], [0, 0, -16], [0, 0.6, 0], [1.02, 1.05, 1.02], [0, 0, 0]),
    (5.5, IO, [-10, 0, 0], [-40, -34, 0], [0, 0, -16], [0, 0.8, 0], None, [-4, 0, 4]),
    (6.2, IO, [-8, 0, 0], [-10, 0, 14], [-8, 0, -14], [0, 0.2, 0], [1.02, 1.04, 1.02], [-2, 0, 3])])
g_huh_on = longer(g_huh, 3.5, [      # one of them tapped on the shoulder, or nearly: the hand stops, and comes back to his own chin
    (1.7, IO, [10, 0, 0], [-6, 0, 8], [-6, 0, -8], [0, 0, 0], [1.04, 0.93, 1.04], [0, 0, 0]),
    (2.1, IO, [12, -10, 0], [-88, -8, 0], [-6, 0, -10], [0, 0.4, 0], [1, 1.01, 1], [0, -8, 8]),
    (2.5, IO, [8, -8, 0], [-78, -4, 4], [-6, 0, -10], [0, 0.2, 0], None, [0, -6, 10]),
    (3.0, IO, [-2, 8, 4], [-112, -44, -8], [-50, 46, 0], [0, 0, 0], None, [0, 10, 8]),
    (3.5, IO, [0, 6, 4], [-110, -44, -8], [-52, 46, 0], [0, 0, 0], [1, 1, 1], [2, 6, 9])])
g_grin_on = longer(g_grin, 5.0, [    # a sideways look at the drink, at him; a lean in, and the shoulders going with a laugh he keeps to himself
    (2.4, IO, [6, 14, 4], None, None, None, [1.02, 0.98, 1.02], [6, 0, 6]),
    (3.0, IO, [2, 22, 4], [-73, 20, 0], [-90, 28, 0], None, [1, 1, 1], [0, 12, 8])]
    + [(round(3.3 + 0.16 * i, 2), IO, [5 if i % 2 else 0, 18, 3], None, None, [0, -0.5 if i % 2 else 0.5, 0], [1.03, 0.96, 1.03] if i % 2 else [1, 1.03, 1], [6 if i % 2 else 0, 8, 6]) for i in range(7)]
    + [(5.0, IO, [2, 12, 0], [-72, 20, 0], [-92, 28, 0], [0, 0, 0], [1, 1, 1], [0, 0, 2])])
LONGER = {fn.__name__: fn for fn in (g_fit_on, g_plonk_on, g_notlast_on, g_huh_on, g_grin_on)}


ACT4 = [g_greet, g_little, g_ring, *CARDS, g_fling, g_mc_mex, g_mc_zero, g_mc_blind, g_mc_melvin, g_fling_mex, g_fling_zero, g_fling_blind, g_fling_melvin, g_host, g_getup, g_groids, g_noise, g_hurrah, g_knock, g_backup, g_airguitar, g_conga, g_salsa, g_sneak, g_love, g_huh, g_coin, g_cheer, g_photobomb, g_shh, g_skewer, g_limbo, g_clap, g_snap, g_bar, g_jarrito, g_hola, g_patted, g_fold, g_jolt, g_reach,
        g_amazed, g_grin, g_notable, g_clink, g_listen, g_holddrink]


def m_idle():
    """2.4 s loop. A Papon at the party, at ease: a sway, a nod to the music."""
    a = M('m_idle', 2.4, True)
    a.rot('torso', [(0, [0, 0, 3]), (1.2, [2, 0, -3]), (2.4, [0, 0, 3])])
    a.rot('arm_r', [(0, [-8, 0, 6]), (1.2, [-4, 0, 8]), (2.4, [-8, 0, 6])])
    a.rot('arm_l', [(0, [-4, 0, -8]), (1.2, [-8, 0, -6]), (2.4, [-4, 0, -8])])
    return a


def m_bow():
    """2.0 s, held. The roadie, the mic stand set down: a hand to its chest, a little bow to the cheer, up, a wave."""
    a = M('m_bow', 2.0, 'hold')
    a.rot('torso', [(0, [0, 0, 0]), (0.4, [40, 0, 0], 'easeInOutSine'), (0.9, [40, 0, 0]), (1.2, [-6, 0, 0], 'easeOutBack'), (2.0, [-4, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-8, 0, 6]), (0.4, [-70, -50, 0], 'easeInOutSine'), (1.0, [-70, -50, 0]), (1.3, [-170, 0, 20], 'easeOutBack')] + wave(1.4, 2.0, 0.15, [-170, 0, 30], [-170, 0, 10]), 'lin')
    a.rot('arm_l', [(0, [-4, 0, -8]), (0.4, [20, 0, -10], 'easeInOutSine'), (2.0, [-4, 0, -8])], 'lin')
    return a


def m_tend():
    """3.2 s loop. The bartender: wiping a glass, a turn of the cloth, a look up."""
    a = M('m_tend', 3.2, True)
    a.rot('arm_r', [(0, [-70, -30, 0]), (0.4, [-70, -10, 10]), (0.8, [-70, -30, 0]), (1.2, [-70, -10, 10]), (1.6, [-70, -30, 0]), (2.4, [-60, -20, 0]), (3.2, [-70, -30, 0])])
    a.rot('arm_l', [(0, [-70, 30, 0]), (1.6, [-72, 30, 0]), (3.2, [-70, 30, 0])])
    a.rot('torso', [(0, [10, 0, 0]), (1.6, [10, 0, 0]), (2.0, [-2, 0, 0]), (2.8, [-2, 0, 0]), (3.2, [10, 0, 0])])
    return a


def m_perch():
    """3.0 s loop. On a bar stool: legs dangling and swinging, a hand on the bar, the head going to the music."""
    a = M('m_perch', 3.0, True)
    a.rot('leg_r', [(0, [-80, 0, 0]), (0.75, [-60, 0, 0]), (1.5, [-80, 0, 0]), (2.25, [-60, 0, 0]), (3.0, [-80, 0, 0])])
    a.rot('leg_l', [(0, [-60, 0, 0]), (0.75, [-80, 0, 0]), (1.5, [-60, 0, 0]), (2.25, [-80, 0, 0]), (3.0, [-60, 0, 0])])
    a.pos('root', [(0, [0, -3, 0])], 'lin')
    a.rot('arm_r', [(0, [-60, 0, 6]), (3.0, [-60, 0, 6])])
    a.rot('arm_l', [(0, [-20, 0, -10]), (1.5, [-24, 0, -12]), (3.0, [-20, 0, -10])])
    a.rot('torso', [(0, [0, 0, 4]), (1.5, [0, 0, -4]), (3.0, [0, 0, 4])])
    return a


def m_pity():
    """1.8 s, held. On the stool: a sympathetic pat on the hand he offered (it goes through: she does it anyway), twice, a head tilt."""
    a = M('m_pity', 1.8, 'hold')
    a.rot('leg_r', [(0, [-80, 0, 0])], 'lin')
    a.rot('leg_l', [(0, [-70, 0, 0])], 'lin')
    a.pos('root', [(0, [0, -3, 0])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -10]), (0.4, [-74, 30, 0], 'easeInOutSine'), (0.6, [-62, 30, 0]), (0.8, [-74, 30, 0]), (1.0, [-62, 30, 0]), (1.4, [-20, 0, -10], 'easeInOutSine'), (1.8, [-20, 0, -10])], 'lin')
    a.rot('arm_r', [(0, [-60, 0, 6]), (1.8, [-60, 0, 6])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.4, [10, -10, -12], 'easeInOutSine'), (1.4, [10, -10, -12]), (1.8, [4, 0, -6])], 'lin')
    return a


def m_conga():
    """1.0 s loop. In the conga: hands on the hips of whoever is in front, kick on the fourth beat, hips swinging."""
    a = M('m_conga', 1.0, True)
    lr, ll, root, tz = stepping(a, 0, 1.0, 1.0, 22, bob=0.6, sway=6)
    lr = [(0, [-10, 0, 0]), (0.25, [10, 0, 0]), (0.5, [-10, 0, 0]), (0.75, [-50, 0, 20], 'easeOutQuad'), (1.0, [-10, 0, 0])]
    a.rot('leg_r', lr)
    a.rot('leg_l', ll)
    a.pos('root', root)
    a.rot('torso', [(t, [6, 0, v[2] * 1.5]) for t, v in tz])
    a.rot('arm_r', [(0, [-80, -20, 0])], 'lin')
    a.rot('arm_l', [(0, [-80, 20, 0])], 'lin')
    return a


MOURN4 = [m_idle, m_bow, m_tend, m_perch, m_pity, m_conga]

def contact(fns):
    """Clips whose two hands must meet (a clap, the wheel, a candle, a glass in both hands): their arms stay in step (acting: no detwin)."""
    import re
    hit = re.compile(r'both hands|clap|wheel|candle|in both arms|hands together|hands round', re.I)
    return {fn().name: {'detwin'} for fn in fns if hit.search(fn.__doc__ or '')}


GHOST = [g_stuck, g_polite, g_heave, g_pop, g_fly, g_tada, g_preen, g_bow, g_glance, g_glide, g_pat, g_dead, g_vain, g_candle, g_wish, g_blow, g_proud, g_aside,
         g_spot, g_beckon, g_read, g_outrage, g_rush, g_call, g_slump, g_perk, g_hang, g_unflip, g_time, g_lookup, g_blank, g_fret, g_pockets, g_remember,
         g_generous, g_walk, g_stand, g_sigh, g_door, g_climb, g_drive] + ACT2 + ACT3 + ACT4
RETOUCHED = [g_mystand, g_swagger, g_sway, g_trudge, g_carried, g_atwheel, g_ofdrive, g_preened, g_frank, g_pleased, g_wonder]     # in place of the first ones of the same clip names (the clip's own name counts, not the function's)
_named = {fn().name for fn in RETOUCHED}
GHOST = [LONGER.get(fn.__name__, fn) for fn in GHOST if fn.__name__ not in _named] + RETOUCHED


# ===================================================================== the mourners (finale_mourner)

M_BODY = ['root', 'torso', 'body', 'arm_r', 'arm_l', 'leg_r', 'leg_l']
# both hands round the candle at the chest (the candle is on the body: tools/gen_finale_mourner.candle)
GRIP_R, GRIP_L = [-74, -30, 0], [-74, 30, 0]
KNEEL = [0, -3.5, 0]
KNEEL_LEG = [-88, 0, 0]


class M(Pinned):
    """A mourner's animation: every body bone keyed (rest where it does nothing)."""
    pins = []

    def compile(self):
        for bone in M_BODY:
            for ch in ('rotation', 'position', 'scale'):
                if ch not in self.bones.get(bone, {}):
                    self._chan(bone, ch, [(0, REST[ch])], 'lin')
        return super().compile()


def m_walk():
    """0.9 s loop. Walking in with an offering, head hung, heavy steps."""
    a = M('m_walk', 0.9, True)
    lr, ll, root, tz = stepping(a, 0, 0.9, 0.9, 20, bob=0.6, sway=3)
    a.rot('leg_r', lr)
    a.rot('leg_l', ll)
    a.pos('root', root)
    a.rot('torso', [(t, [16, 0, v[2]]) for t, v in tz])
    a.rot('arm_r', [(0, [-48, 0, 6])], 'lin')
    a.rot('arm_l', [(0, [10, 0, -4]), (0.45, [-10, 0, -4]), (0.9, [10, 0, -4])])
    return a


def m_weep():
    """2.4 s loop. Standing, the shoulders heaving with sobs (uneven), a fist rubbing an eye now and then."""
    a = M('m_weep', 2.4, True)
    a.pos('torso', [(0, [0, 0, 0]), (0.2, [0, 0.4, 0]), (0.35, [0, 0, 0]), (0.5, [0, 0.4, 0]), (0.7, [0, 0, 0]), (1.4, [0, 0, 0]),
                    (1.55, [0, 0.5, 0]), (1.7, [0, 0, 0]), (2.4, [0, 0, 0])])
    a.rot('torso', [(0, [12, 0, 0]), (0.5, [16, 0, 2]), (1.2, [12, 0, -2]), (2.4, [12, 0, 0])])
    a.rot('arm_r', [(0, [-8, 0, 6]), (0.7, [-8, 0, 6]), (0.95, [-132, -28, 0], 'easeInOutSine'), (1.1, [-126, -34, 0]), (1.25, [-132, -28, 0]),
                    (1.4, [-126, -34, 0]), (1.7, [-8, 0, 6], 'easeInOutSine'), (2.4, [-8, 0, 6])], 'lin')
    a.rot('arm_l', [(0, [-4, 0, -6]), (1.2, [-8, 0, -4]), (2.4, [-4, 0, -6])])
    return a


def m_place():
    """2.0 s. Laying the offering down: bending, the right hand out to the altar (0.6-1.0), a pat, back up, a hand to the heart."""
    a = M('m_place', 2.0, 'hold')
    a.rot('torso', [(0, [12, 0, 0]), (0.6, [42, 0, 0], 'easeInOutSine'), (1.1, [42, 0, 0]), (1.5, [10, 0, 0], 'easeInOutSine'), (2.0, [12, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-48, 0, 6]), (0.6, [-86, 0, 4], 'easeInOutSine'), (0.9, [-90, 0, 4]), (1.0, [-82, 0, 4]), (1.1, [-90, 0, 4]),
                    (1.5, [-70, 40, 0], 'easeInOutSine'), (2.0, [-66, 44, 0])], 'lin')
    a.rot('arm_l', [(0, [0, 0, -6]), (2.0, [0, 0, -6])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 0]), (0.6, [14, 0, 0]), (1.2, [14, 0, 0]), (1.6, [0, 0, 0])], 'lin')
    return a


def m_snack():
    """3.5 s (SNACK_T). Can't help it: takes a taco back off the plate (0.3-0.6, in the hand from 0.6), and eats it, sobbing, three
    big bites (0.8, 1.7, 2.6: Ofrenda.CUES), chewing miserably between them; the rest goes back down (3.1)."""
    a = M('m_snack', 3.5, 'hold')
    bite = [(0.8, 0.95), (1.7, 1.85), (2.6, 2.75)]
    ar = [(0, [-66, 44, 0]), (0.35, [-80, 0, 4], 'easeInOutSine'), (0.6, [-84, 0, 4]), (0.75, [-150, -34, 0], 'easeInOutSine')]
    for b0, b1 in bite:
        ar += [(b0, [-150, -34, 0]), (b0 + 0.06, [-160, -40, 0], 'easeOutQuad'), (b1, [-140, -30, 0]), (b1 + 0.4, [-138, -30, 0])]
    ar += [(3.1, [-80, 0, 4], 'easeInOutSine'), (3.5, [-10, 0, 6], 'easeInOutSine')]
    a.rot('arm_r', ar, 'lin')
    a.rot('torso', [(0, [12, 0, 0]), (0.35, [30, 0, 0], 'easeInOutSine'), (0.7, [8, 0, 0], 'easeInOutSine')]
          + [k for b0, b1 in bite for k in ((b0, [8, 0, 0]), (b0 + 0.06, [18, 0, 0]), (b1, [4, 0, 2]), (b1 + 0.2, [10, 0, -2]))]
          + [(3.1, [26, 0, 0], 'easeInOutSine'), (3.5, [12, 0, 0])], 'lin')
    a.pos('torso', [(0, [0, 0, 0])] + [(round(1.0 + 0.15 * i, 3), [0, 0.35 if i % 2 else 0, 0]) for i in range(14)] + [(3.5, [0, 0, 0])], 'lin')
    a.rot('arm_l', [(0, [0, 0, -6]), (0.8, [-30, 20, -10]), (3.1, [-30, 20, -10]), (3.5, [0, 0, -6])], 'lin')
    return a


def m_drape():
    """1.0 s loop. Thrown across the altar's step: bent double over it, both fists pounding in turn, legs kicking: a tantrum."""
    a = M('m_drape', 1.0, True)
    a.rot('torso', [(0, [80, 0, -3]), (0.5, [84, 0, 3]), (1.0, [80, 0, -3])])
    a.pos('torso', [(0, [0, -1, -1])], 'lin')
    a.rot('arm_r', [(0, [-150, 0, 10]), (0.125, [-108, 0, 10]), (0.25, [-150, 0, 10]), (0.375, [-108, 0, 10]), (0.5, [-150, 0, 10]),
                    (0.625, [-108, 0, 10]), (0.75, [-150, 0, 10]), (0.875, [-108, 0, 10]), (1.0, [-150, 0, 10])], 'lin')
    a.rot('arm_l', [(0, [-108, 0, -10]), (0.125, [-150, 0, -10]), (0.25, [-108, 0, -10]), (0.375, [-150, 0, -10]), (0.5, [-108, 0, -10]),
                    (0.625, [-150, 0, -10]), (0.75, [-108, 0, -10]), (0.875, [-150, 0, -10]), (1.0, [-108, 0, -10])], 'lin')
    a.rot('leg_r', [(0, [40, 0, 0]), (0.25, [-10, 0, 0]), (0.5, [40, 0, 0]), (0.75, [-10, 0, 0]), (1.0, [40, 0, 0])])
    a.rot('leg_l', [(0, [-10, 0, 0]), (0.25, [40, 0, 0]), (0.5, [-10, 0, 0]), (0.75, [40, 0, 0]), (1.0, [-10, 0, 0])])
    return a


def m_flagsob():
    """1.8 s loop. The little flag up in the right fist, waving ever more limply; the other hand at the face; shaking."""
    a = M('m_flagsob', 1.8, True)
    a.rot('arm_r', [(0, [-112, 0, 18]), (0.45, [-104, 0, 4]), (0.9, [-112, 0, 18]), (1.35, [-96, 0, 2]), (1.8, [-112, 0, 18])])
    a.rot('arm_l', [(0, [-128, 30, 0]), (0.9, [-122, 34, 0]), (1.8, [-128, 30, 0])])
    a.rot('torso', [(0, [10, 0, 0]), (0.3, [14, 0, 2]), (0.6, [10, 0, -2]), (0.9, [15, 0, 2]), (1.2, [10, 0, -2]), (1.5, [14, 0, 2]), (1.8, [10, 0, 0])])
    return a


def m_rock():
    """2.2 s loop. The big one on its knees, arms round itself, rocking back and forth."""
    a = M('m_rock', 2.2, True)
    a.pos('root', [(0, KNEEL)], 'lin')
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, KNEEL_LEG)], 'lin')
    a.rot('torso', [(0, [2, 0, 4]), (1.1, [34, 0, -3]), (2.2, [2, 0, 4])])
    a.rot('body', [(0, [-10, 0, 0]), (0.55, [-2, 0, 5]), (1.1, [10, 0, 0]), (1.65, [2, 0, -5]), (2.2, [-10, 0, 0])])
    a.scale('body', [(0, [0.98, 1.05, 0.98]), (1.1, [1.05, 0.93, 1.05]), (2.2, [0.98, 1.05, 0.98])])
    a.rot('arm_r', [(0, [-64, -44, 0]), (1.1, [-70, -48, 0]), (2.2, [-64, -44, 0])])
    a.rot('arm_l', [(0, [-64, 44, 0]), (1.1, [-70, 48, 0]), (2.2, [-64, 44, 0])])
    return a


def m_howl(kneel=False, name='m_howl'):
    """2.0 s loop. HOWLING: the head thrown back to the sky, both fists up shaking, stamping (or, on its knees, beating its chest)."""
    a = M(name, 2.0, True)
    if kneel:
        a.pos('root', [(0, KNEEL)], 'lin')
        for leg in ('leg_r', 'leg_l'):
            a.rot(leg, [(0, KNEEL_LEG)], 'lin')
    else:
        a.rot('leg_r', [(0, [0, 0, 0]), (0.25, [-36, 0, 0]), (0.4, [0, 0, 0]), (1.0, [0, 0, 0]), (1.25, [-36, 0, 0]), (1.4, [0, 0, 0]), (2.0, [0, 0, 0])], 'lin')
        a.rot('leg_l', [(0, [0, 0, 0]), (0.75, [0, 0, 0]), (0.9, [-36, 0, 0]), (1.05, [0, 0, 0]), (1.75, [0, 0, 0]), (1.9, [-36, 0, 0]), (2.0, [0, 0, 0])], 'lin')
    a.rot('torso', [(round(0.1 * i, 3), [-24 + (3 if i % 2 else -3), 0, 4 if i % 4 < 2 else -4]) for i in range(21)], 'lin')
    a.rot('arm_r', [(round(0.08 * i, 3), [-10, 0, 140 + (10 if i % 2 else -6)]) for i in range(26)], 'lin')
    a.rot('arm_l', [(round(0.08 * i, 3), [-10, 0, -140 + (6 if i % 2 else -10)]) for i in range(26)], 'lin')
    return a


def m_kneelhowl():
    return m_howl(True, 'm_kneelhowl')


def m_dab():
    """2.0 s loop. The small one dabbing its eyes with its hanky, dab, dab, sniff."""
    a = M('m_dab', 2.0, True)
    a.rot('arm_r', [(0, [-140, -30, 0]), (0.2, [-130, -24, 0]), (0.4, [-140, -30, 0]), (0.6, [-130, -24, 0]), (1.0, [-140, -30, 0]),
                    (1.4, [-100, -20, 0]), (2.0, [-140, -30, 0])])
    a.rot('torso', [(0, [10, 0, 0]), (1.2, [6, 0, 0]), (1.35, [-4, 0, 0]), (1.5, [8, 0, 0]), (2.0, [10, 0, 0])])
    a.pos('torso', [(0, [0, 0, 0]), (1.2, [0, 0, 0]), (1.35, [0, 0.6, 0]), (1.5, [0, 0, 0]), (2.0, [0, 0, 0])])
    return a


def m_honk():
    """2.3 s. The hanky to its face, a huge breath in (0-0.7), HONK (0.8: the whole body jolts, a hop), a wipe, a wobble."""
    a = M('m_honk', 2.3, 'hold')
    a.rot('arm_r', [(0, [-140, -30, 0]), (0.3, [-156, -14, 0]), (0.8, [-156, -14, 0]), (0.85, [-150, -14, 0]), (1.4, [-150, -14, 0]),
                    (1.6, [-146, 10, 0]), (1.8, [-150, -20, 0]), (2.3, [-140, -30, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.7, [1.04, 1.12, 1.04], 'easeInQuad'), (0.8, [1.12, 0.86, 1.12], 'easeOutExpo'), (1.0, [1, 1, 1], 'easeOutBack'),
                     (2.3, [1, 1, 1])], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.7, [-14, 0, 0], 'easeInQuad'), (0.8, [24, 0, 0], 'easeOutExpo'), (1.1, [8, 0, 0]),
                    (1.8, [8, 0, 6]), (2.0, [8, 0, -6]), (2.3, [10, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.8, [0, 0, 0]), (0.9, [0, 2.2, 0], 'easeOutQuad'), (1.05, [0, 0, 0], 'easeInQuad'), (2.3, [0, 0, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 0]), (0.85, [0, 0, 0]), (0.92, [0, 0, 14]), (1.05, [0, 0, 0])], 'lin')
    a.rot('leg_l', [(0, [0, 0, 0]), (0.85, [0, 0, 0]), (0.92, [0, 0, -14]), (1.05, [0, 0, 0])], 'lin')
    return a


def m_flail():
    """0.7 s loop. The small one, not to be outdone: arms windmilling, hopping on the spot."""
    a = M('m_flail', 0.7, True)
    a.rot('arm_r', [(0, [-170, 0, 20]), (0.175, [-60, 0, 60]), (0.35, [-170, 0, 20]), (0.525, [-60, 0, 60]), (0.7, [-170, 0, 20])], 'lin')
    a.rot('arm_l', [(0, [-60, 0, -60]), (0.175, [-170, 0, -20]), (0.35, [-60, 0, -60]), (0.525, [-170, 0, -20]), (0.7, [-60, 0, -60])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.175, [0, 2.0, 0]), (0.35, [0, 0, 0]), (0.525, [0, 2.0, 0]), (0.7, [0, 0, 0])])
    a.rot('torso', [(0, [-20, 0, 6]), (0.35, [-20, 0, -6]), (0.7, [-20, 0, 6])])
    return a


def m_procession():
    """1.3 s loop. The procession's shuffle: small steps, head bowed over the candle in both hands, a sway."""
    a = M('m_procession', 0.8, True)
    lr, ll, root, tz = stepping(a, 0, 0.8, 0.8, 22, bob=0.5, sway=4)
    a.rot('leg_r', lr)
    a.rot('leg_l', ll)
    a.pos('root', root)
    a.rot('torso', [(t, [20, 0, v[2]]) for t, v in tz])
    a.rot('arm_r', [(0, GRIP_R)], 'lin')
    a.rot('arm_l', [(0, GRIP_L)], 'lin')
    return a


def m_vigil():
    """4.6 s loop. Standing with the candle, head bowed, swaying; two sniffs up; a look at the flame, and down again."""
    a = M('m_vigil', 4.6, True)
    a.rot('torso', [(0, [18, 0, 4]), (1.0, [21, 0, -3]), (1.25, [10, 0, -2]), (1.4, [19, 0, -2]), (1.6, [9, 0, 0]), (1.8, [20, 0, 1]), (2.8, [15, 0, 4]), (3.6, [22, 0, -4]), (4.6, [18, 0, 4])])
    a.rot('body', [(0, [0, 0, -3]), (1.0, [4, 0, 3]), (2.0, [4, 0, 0]), (2.8, [-9, 6, -6]), (3.4, [6, 0, 2]), (4.6, [0, 0, -3])])
    a.pos('torso', [(0, [0, 0, 0]), (1.1, [0, 0, 0]), (1.25, [0, 0.6, 0]), (1.4, [0, 0, 0]), (1.6, [0, 0.7, 0]), (1.8, [0, 0, 0]), (4.6, [0, 0, 0])])
    a.rot('arm_r', [(0, GRIP_R)], 'lin')
    a.rot('arm_l', [(0, GRIP_L)], 'lin')
    return a


def m_freeze():
    """0.6 s. Stopped dead mid-wail, arms still half up, looking up."""
    a = M('m_freeze', 0.6, 'hold')
    a.rot('torso', [(0, [-14, 0, 0]), (0.15, [-16, 0, 0], 'easeOutQuad'), (0.6, [-16, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-10, 0, 120]), (0.15, [-10, 0, 96], 'easeOutQuad'), (0.6, [-10, 0, 94])], 'lin')
    a.rot('arm_l', [(0, [-10, 0, -120]), (0.15, [-10, 0, -96], 'easeOutQuad'), (0.6, [-10, 0, -94])], 'lin')
    return a


# keep in step with finale/Ofrenda (TICKET_FALL, TRACK, TICKET_LAND) and OfrendaBlocking.ticket
TICKET_FALL, TRACK, TICKET_LAND = 770, 816, 860


def m_track():
    """2.5 s. Following the ticket down, every one of them together: swaying with it as it rocks, the heads coming down as it
    falls (the ticket's own sway, OfrendaBlocking.ticket, from TRACK on)."""
    a = M('m_track', 2.5, 'hold')
    tor, ar, al = [], [], []
    for i in range(26):
        t = round(0.1 * i, 2)
        tick = TRACK + t * 20
        k = min(1.0, (tick - TICKET_FALL) / (TICKET_LAND - TICKET_FALL))
        swing = math.sin(k * math.pi * 3.5) * (1 - k)
        down = 1 - (1 - k) * (1 - k)
        tor.append((t, [-16 + 30 * down, 0, -16 * swing]))
        ar.append((t, [-10, 0, 94 - 70 * down]))
        al.append((t, [-10, 0, -94 + 70 * down]))
    a.rot('torso', tor, 'lin')
    a.rot('arm_r', ar, 'lin')
    a.rot('arm_l', al, 'lin')
    return a


def m_lean():
    """3.4 s. The photo glows: leaning in, closer, closer, up on its toes; a hop back at nothing (2.0), and closer than before."""
    a = M('m_lean', 3.4, 'hold')
    a.rot('torso', [(0, [14, 0, 0]), (1.0, [30, 0, 0], 'easeInOutSine'), (1.9, [34, 0, 3], 'easeInOutSine'), (2.05, [6, 0, 0], 'easeOutQuad'), (2.4, [10, 0, -3]), (3.0, [36, 0, 0], 'easeInOutSine'), (3.4, [38, 0, 2])], 'lin')
    a.rot('body', [(0, [0, 0, 0]), (1.0, [-10, 0, 0], 'easeInOutSine'), (1.9, [-12, 0, 8], 'easeInOutSine'), (2.05, [-4, 0, 0], 'easeOutQuad'), (3.0, [-16, 0, -7], 'easeInOutSine'), (3.4, [-16, 0, -8])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (1.0, [0, 0.8, -1.2], 'easeInOutSine'), (1.9, [0, 0.8, -1.6]), (1.98, [0, 2.2, -0.6], 'easeOutQuad'), (2.08, [0, 0, 0], 'easeInQuad'), (3.0, [0, 0.8, -1.8], 'easeInOutSine'), (3.4, [0, 0.9, -2.0])], 'lin')
    a.rot('arm_r', [(0, [-10, 0, 24]), (1.0, [-30, 0, 10])], 'lin')
    a.rot('arm_l', [(0, [-10, 0, -24]), (1.0, [-30, 0, -10])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 0]), (1.0, [-8, 0, 0])], 'lin')
    a.rot('leg_l', [(0, [0, 0, 0]), (1.0, [-8, 0, 0])], 'lin')
    return a


def m_jump():
    """0.6 s. Out of its skin: straight up, stretched, arms flung up, legs splayed, and down in a squash."""
    a = M('m_jump', 0.6, 'hold')
    a.pos('root', [(0, [0, 0, 0]), (0.05, [0, -0.6, 0]), (0.18, [0, 6.5, 0], 'easeOutQuad'), (0.38, [0, 0, 0], 'easeInQuad'), (0.6, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.05, [1.1, 0.88, 1.1]), (0.15, [0.84, 1.26, 0.84], 'easeOutQuad'), (0.38, [1.0, 1.0, 1.0]),
                     (0.43, [1.14, 0.84, 1.14]), (0.6, [1, 1, 1], 'easeOutBack')], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-30, 0, 20 * s]), (0.12, [-10, 0, 156 * s], 'easeOutBack'), (0.6, [-10, 0, 150 * s])], 'lin')
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (0.15, [0, 0, 30 * s], 'easeOutQuad'), (0.38, [0, 0, 6 * s]), (0.6, [0, 0, 8 * s])], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.15, [-14, 0, 0]), (0.6, [-6, 0, 0])], 'lin')
    return a


def quaking(name, length, looks):
    """Frozen, shaking like a leaf: fists to the mouth, knees knocking; and, one at a time (2026-12-25: ten of them shook as one for forty seconds), {@code looks}: (from, till, the
    torso's turn, the body's own, how far the fists come down, how much of the shaking is left)."""
    a = M(name, length, True)
    n = int(round(length / 0.075))
    root, leg, tor, bod, ar, al = [], [], [], [], [], []
    for i in range(n + 1):
        t, w = round(i * 0.075, 3), 1 if i % 2 == 0 else -1
        k, lean, turn, low, calm = 0.0, np.zeros(3), np.zeros(3), 0.0, 1.0
        for t0, t1, lo, tu, down, left in looks:
            u = min(1, max(0, min((t - t0) / 0.3, (t1 - t) / 0.3)))
            u = u * u * (3 - 2 * u)
            if u > k:
                k, lean, turn, low, calm = u, np.array(lo, float) * u, np.array(tu, float) * u, down * u, 1 + (left - 1) * u
        root.append((t, [0.3 * w * calm, 0, 0]))
        leg.append((t, [0, 0, -4 - 6 * w * calm]))
        tor.append((t, [-6 + lean[0], lean[1], lean[2] + 0.8 * w * calm]))
        bod.append((t, list(turn)))
        ar.append((t, [-135 + low - 3 * w * calm, -22, 0]))
        al.append((t, [-135 + low * 0.6 + 3 * w * calm, 22, 0]))
    a.pos('root', root, 'lin')
    a.rot('leg_r', leg, 'lin')
    a.rot('leg_l', [(t, [0, 0, -v[2]]) for t, v in leg], 'lin')
    for bone, keys in (('torso', tor), ('body', bod), ('arm_r', ar), ('arm_l', al)):
        a.rot(bone, keys, 'lin')
    return a


def m_quake():
    """3.0 s loop: a look to one side: are you seeing this? and up at him again, over lowered fists."""
    return quaking('m_quake', 3.0, [(0.6, 1.5, [2, 8, 4], [0, 16, 6], 16, 0.6), (2.0, 2.7, [-4, 0, 0], [-8, 0, 0], 40, 1.4)])


def m_quake2():
    """3.9 s loop: down behind its fists, and out from under them; a look to the other side."""
    return quaking('m_quake2', 3.9, [(0.45, 1.5, [22, 0, 0], [12, 0, 0], -14, 1.6), (2.4, 3.45, [0, -9, -4], [0, -16, -6], 20, 0.6)])


def m_quake3():
    """4.8 s loop: leaning further and further back from him; forward again, the fists down, to see better; and back quicker than it came."""
    return quaking('m_quake3', 4.8, [(0.3, 2.1, [-12, 0, 5], [-6, 0, 6], 6, 1.3), (2.7, 4.2, [16, 5, 0], [-10, 6, 0], 60, 0.4)])


def m_leap():
    """0.6 s. The small one leaps into the big one's arms: arms out, legs tucked."""
    a = M('m_leap', 0.6, 'hold')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-30, 0, 20 * s]), (0.15, [-120, 0, 40 * s], 'easeOutBack'), (0.6, [-150, 0, 26 * s])], 'lin')
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, [0, 0, 0]), (0.15, [-50, 0, 0]), (0.6, [-30, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.1, [0.86, 1.2, 0.86]), (0.35, [1, 1, 1])], 'lin')
    return a


def m_held():
    """0.3 s loop. Held up in the big one's arms, clinging round its neck, legs dangling, shaking."""
    a = M('m_held', 0.3, True)
    a.rot('arm_r', [(0, [-156, 0, 24]), (0.15, [-150, 0, 28]), (0.3, [-156, 0, 24])], 'lin')
    a.rot('arm_l', [(0, [-150, 0, -28]), (0.15, [-156, 0, -24]), (0.3, [-150, 0, -28])], 'lin')
    a.rot('leg_r', [(0, [-20, 0, 6]), (0.15, [-8, 0, 6]), (0.3, [-20, 0, 6])], 'lin')
    a.rot('leg_l', [(0, [-8, 0, -6]), (0.15, [-20, 0, -6]), (0.3, [-8, 0, -6])], 'lin')
    a.pos('root', [(0, [0.2, 0, 0]), (0.15, [-0.2, 0, 0]), (0.3, [0.2, 0, 0])], 'lin')
    return a


def m_hold():
    """0.3 s loop. The big one holding the small one up in both arms, both shaking."""
    a = M('m_hold', 0.3, True)
    a.rot('arm_r', [(0, [-84, 0, -10]), (0.15, [-80, 0, -12]), (0.3, [-84, 0, -10])], 'lin')
    a.rot('arm_l', [(0, [-80, 0, 12]), (0.15, [-84, 0, 10]), (0.3, [-80, 0, 12])], 'lin')
    a.pos('root', [(0, [0.25, 0, 0]), (0.15, [-0.25, 0, 0]), (0.3, [0.25, 0, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, -8]), (0.15, [0, 0, 2]), (0.3, [0, 0, -8])], 'lin')
    a.rot('leg_l', [(0, [0, 0, 8]), (0.15, [0, 0, -2]), (0.3, [0, 0, 8])], 'lin')
    a.rot('torso', [(0, [-8, 0, 0])], 'lin')
    return a


def m_faint():
    """1.4 s. The big one: a wobble, and over it goes backward, stiff as a board (0.4-1.0 s: OfrendaBlocking.down), a bounce."""
    a = M('m_faint', 1.4, 'hold')
    a.rot('torso', [(0, [-8, 0, 0]), (0.15, [-4, 0, 8]), (0.3, [-4, 0, -8]), (0.42, [0, 0, 0]), (1.4, [0, 0, 0])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (0.4, [0, 0, 0]), (1.0, [-90, 0, 0], 'easeInQuad'), (1.1, [-84, 0, 0], 'easeOutQuad'),
                   (1.2, [-90, 0, 0], 'easeInQuad'), (1.4, [-90, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-84, 0, -10]), (0.4, [0, 0, 4], 'easeInOutSine'), (1.4, [0, 0, 4])], 'lin')
    a.rot('arm_l', [(0, [-80, 0, 12]), (0.4, [0, 0, -4], 'easeInOutSine'), (1.4, [0, 0, -4])], 'lin')
    a.rot('leg_r', [(0, [0, 0, -8]), (0.4, [0, 0, 0]), (1.4, [0, 0, 0])], 'lin')
    a.rot('leg_l', [(0, [0, 0, 8]), (0.4, [0, 0, 0]), (1.4, [0, 0, 0])], 'lin')
    return a


def m_plop():
    """1.3 s. The small one dropped: onto its bottom, legs out, a bounce, arms out wobbling."""
    a = M('m_plop', 1.3, 'hold')
    a.pos('root', [(0, [0, 3, 0]), (0.2, [0, -2.2, 0], 'easeInQuad'), (0.3, [0, -1.4, 0], 'easeOutQuad'), (0.4, [0, -2.2, 0]), (1.3, [0, -2.2, 0])], 'lin')
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, [-30, 0, 0]), (0.2, [-84, 0, 0]), (1.3, [-84, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-150, 0, 24]), (0.25, [-40, 0, 70], 'easeOutQuad'), (0.5, [-40, 0, 56]), (0.75, [-40, 0, 70]), (1.3, [-20, 0, 40])], 'lin')
    a.rot('arm_l', [(0, [-150, 0, -24]), (0.25, [-40, 0, -70], 'easeOutQuad'), (0.5, [-40, 0, -56]), (0.75, [-40, 0, -70]), (1.3, [-20, 0, -40])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.25, [-12, 0, 0]), (0.5, [-4, 0, 8]), (0.75, [-4, 0, -8]), (1.3, [-4, 0, 0])], 'lin')
    return a


def m_flee():
    """0.4 s loop. RUN: legs going like pistons, arms flailing over its head."""
    a = M('m_flee', 0.4, True)
    lr, ll, root, _ = stepping(a, 0, 0.4, 0.4, 56, bob=1.6, sway=0)
    a.rot('leg_r', lr)
    a.rot('leg_l', ll)
    a.pos('root', root)
    a.rot('torso', [(0, [18, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-170, 0, 40]), (0.2, [-130, 0, 10]), (0.4, [-170, 0, 40])])
    a.rot('arm_l', [(0, [-130, 0, -10]), (0.2, [-170, 0, -40]), (0.4, [-130, 0, -10])])
    return a


def m_wake():
    """2.9 s (WAKE..FAINT_AGAIN). Flat on its back; it sits up (0.4-1.2: OfrendaBlocking.down), rubs its head, turns (1.9) and sees
    the ghost van go by with HIM at the wheel: arms up (2.0)... and goes over again (2.6-2.9)."""
    a = M('m_wake', 2.9, 'hold')
    a.rot('root', [(0, [-90, 0, 0]), (0.4, [-90, 0, 0]), (1.2, [0, 0, 0], 'easeInOutSine'), (1.7, [0, 0, 0]), (1.9, [0, -110, 0], 'easeOutQuad'),
                   (2.6, [0, -110, 0]), (2.9, [-90, -110, 0], 'easeInQuad')], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.4, [0, 0, 0]), (1.2, [0, -3.5, 0], 'easeInOutSine'), (2.6, [0, -3.5, 0]), (2.9, [0, 0, 0])], 'lin')
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, [0, 0, 0]), (0.4, [0, 0, 0]), (1.2, [-88, 0, 0], 'easeInOutSine'), (2.6, [-88, 0, 0]), (2.9, [0, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 4]), (1.2, [-30, 0, 10]), (1.35, [-160, -20, 20], 'easeInOutSine'), (1.5, [-150, -20, 30]), (1.65, [-160, -20, 20]),
                    (1.8, [-30, 0, 10]), (2.0, [-10, 0, 150], 'easeOutBack'), (2.6, [-10, 0, 150]), (2.9, [0, 0, 4])], 'lin')
    a.rot('arm_l', [(0, [0, 0, -4]), (1.2, [-30, 0, -10]), (2.0, [-10, 0, -150], 'easeOutBack'), (2.6, [-10, 0, -150]), (2.9, [0, 0, -4])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (1.2, [10, 0, 0]), (1.4, [10, 0, 10]), (1.6, [10, 0, -10]), (1.8, [0, 0, 0]), (2.0, [-16, 0, 0]),
                    (2.6, [-16, 0, 0]), (2.9, [0, 0, 0])], 'lin')
    return a


def m_cower():
    """0.4 s loop. The frame rattles: leaning well back from it, arms up before the face, shaking."""
    a = M('m_cower', 0.4, True)
    a.rot('torso', [(0, [-14, 0, 2]), (0.1, [-14, 0, -2]), (0.2, [-14, 0, 2]), (0.3, [-14, 0, -2]), (0.4, [-14, 0, 2])], 'lin')
    a.rot('arm_r', [(0, [-112, -26, 0]), (0.2, [-106, -22, 0]), (0.4, [-112, -26, 0])], 'lin')
    a.rot('arm_l', [(0, [-106, 22, 0]), (0.2, [-112, 26, 0]), (0.4, [-106, 22, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, -6]), (0.2, [0, 0, 2]), (0.4, [0, 0, -6])], 'lin')
    a.rot('leg_l', [(0, [0, 0, 6]), (0.2, [0, 0, -2]), (0.4, [0, 0, 6])], 'lin')
    return a


def m_blown():
    """0.8 s. The blast: off its feet, blown back (the path: 0.35 s), arms and legs streaming forward, down on its heels, windmilling."""
    a = M('m_blown', 0.8, 'hold')
    a.pos('root', [(0, [0, 0, 0]), (0.12, [0, 5, 0], 'easeOutQuad'), (0.35, [0, 0, 0], 'easeInQuad'), (0.8, [0, 0, 0])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (0.12, [-24, 0, 0], 'easeOutQuad'), (0.35, [-20, 0, 0]), (0.55, [12, 0, 0], 'easeInOutSine'), (0.8, [0, 0, 0])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-110, 0, 10 * s]), (0.1, [-80, 0, 30 * s]), (0.35, [-84, 0, 40 * s]), (0.45, [-170, 0, 50 * s]), (0.55, [-60, 0, 90 * s]), (0.65, [-150, 0, 60 * s]), (0.8, [-20, 0, 30 * s])], 'lin')
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (0.12, [-50, 0, 8 * s], 'easeOutQuad'), (0.35, [-24, 0, 4 * s]), (0.5, [0, 0, 4 * s])], 'lin')
    return a


def m_gawk():
    """3.0 s, held. Following him round the sky with its whole head, down with him to the ta-da (2.05 s = LAND)... and then not moving
    a muscle, arms hanging, jaw on the floor."""
    a = M('m_gawk', 8.2, 'hold')
    a.rot('torso', [(0, [0, 0, 0]), (0.3, [-28, 0, 0], 'easeOutQuad'), (0.8, [-34, 0, 12]), (1.3, [-32, 0, -10]), (1.7, [-26, 0, -6]), (2.05, [-8, 0, 0], 'easeInQuad'), (3.0, [-7, 0, 0]), (8.2, [-7, 0, 0])], 'lin')
    # (2026-12-25) every one of them, slowly, the same way: like dogs at a noise; and the other way
    a.rot('body', [(0, [0, 0, 0]), (4.4, [0, 0, 0]), (5.0, [0, 0, 17], 'easeInOutSine'), (6.6, [0, 0, 17]), (7.2, [0, 0, -15], 'easeInOutSine'), (8.2, [0, 0, -15])], 'lin')
    a.rot('arm_r', [(0, [-20, 0, 30]), (0.5, [2, 0, 6], 'easeInOutSine'), (3.0, [0, 0, 5])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -30]), (0.5, [2, 0, -6], 'easeInOutSine'), (3.0, [0, 0, -5])], 'lin')
    return a


def m_patted():
    """3.0 s, held. A ghost's hand through its head: shrunk down small, shoulders up round its ears; a shudder at each (0.2, 0.65 s)."""
    a = M('m_patted', 3.0, 'hold')
    sq = [(0, [1, 1, 1]), (0.12, [1.08, 0.86, 1.08], 'easeOutQuad')]
    a.scale('body', sq + [(0.2, [1.1, 0.82, 1.1]), (0.5, [1.07, 0.87, 1.07]), (0.65, [1.12, 0.78, 1.12], 'easeOutQuad'), (1.2, [1.07, 0.86, 1.07]), (3.0, [1.05, 0.9, 1.05])], 'lin')
    a.pos('root', [(round(0.06 * i, 3), [0.35 if i % 2 else -0.35, 0, 0]) for i in range(50)] + [(3.0, [0, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-138, -24, 0]), (3.0, [-134, -24, 0])], 'lin')
    a.rot('arm_l', [(0, [-138, 24, 0]), (3.0, [-134, 24, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, -8])], 'lin')
    a.rot('leg_l', [(0, [0, 0, 8])], 'lin')
    return a


def m_peer():
    """1.3 s. Its candle is out: looking down at the smoke (to 0.6), slowly up at him (1.0); swaying."""
    a = M('m_peer', 1.3, 'hold')
    a.rot('torso', [(0, [0, 0, 0]), (0.25, [24, 0, 0], 'easeInOutSine'), (0.65, [24, 0, 0]), (1.0, [-10, 0, 0], 'easeInOutSine'), (1.15, [-8, 0, 5]), (1.3, [-8, 0, -5])], 'lin')
    return a


def m_situp():
    """(BIG_WAKES; held) It comes round: up off its back to sitting (0.3-1.1: OfrendaBlocking.BIG_DOWN), rubbing its head, seeing stars;
    and then HE comes down before its nose (2.2 s), and it goes stiff: hands flat on the ground, leaning back, back."""
    a = M('m_situp', 5.0, 'hold')
    a.rot('root', [(0, [-90, 0, 0]), (0.3, [-90, 0, 0]), (1.1, [0, 0, 0], 'easeInOutSine'), (5.0, [0, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.3, [0, 0, 0]), (1.1, KNEEL, 'easeInOutSine'), (5.0, KNEEL)], 'lin')
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, [0, 0, 0]), (0.3, [0, 0, 0]), (1.1, KNEEL_LEG, 'easeInOutSine'), (5.0, KNEEL_LEG)], 'lin')
    a.rot('arm_r', [(0, [0, 0, 4]), (0.7, [30, 0, 20]), (1.1, [-30, 0, 10]), (1.3, [-156, -20, 20], 'easeInOutSine'), (1.45, [-148, -20, 30]), (1.6, [-156, -20, 20]), (1.75, [-148, -20, 30]), (2.05, [-40, 0, 14]),
                    (2.3, [34, 0, 26], 'easeOutBack'), (5.0, [38, 0, 26])], 'lin')
    a.rot('arm_l', [(0, [0, 0, -4]), (0.7, [30, 0, -20]), (1.1, [-20, 0, -10]), (2.05, [-20, 0, -10]), (2.3, [34, 0, -26], 'easeOutBack'), (5.0, [38, 0, -26])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (1.1, [14, 0, 0]), (1.35, [12, 0, 8]), (1.6, [12, 0, -8]), (1.85, [10, 0, 6]), (2.05, [6, 0, 0]), (2.3, [-18, 0, 0], 'easeOutBack'), (3.4, [-18, 0, 0]), (5.0, [-22, 0, 0])], 'lin')
    return a


def m_refaint():
    """1.0 s (FFAINT): from sitting, over backward (0-0.45: OfrendaBlocking.BIG_DOWN), legs up after it, and flat."""
    a = M('m_refaint', 1.0, 'hold')
    a.rot('root', [(0, [0, 0, 0]), (0.45, [-90, 0, 0], 'easeInQuad'), (0.55, [-82, 0, 0], 'easeOutQuad'), (0.65, [-90, 0, 0], 'easeInQuad'), (1.0, [-90, 0, 0])], 'lin')
    a.pos('root', [(0, KNEEL), (0.45, [0, 0, 0], 'easeInQuad'), (1.0, [0, 0, 0])], 'lin')
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, KNEEL_LEG), (0.45, [-70, 0, 0]), (0.8, [0, 0, 0], 'easeInQuad'), (1.0, [0, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [38, 0, 26]), (0.45, [-60, 0, 60]), (0.7, [0, 0, 60]), (1.0, [0, 0, 56])], 'lin')
    a.rot('arm_l', [(0, [38, 0, -26]), (0.45, [-60, 0, -60]), (0.7, [0, 0, -60]), (1.0, [0, 0, -56])], 'lin')
    a.rot('torso', [(0, [-22, 0, 0]), (0.45, [0, 0, 0])], 'lin')
    return a


MOURN = [m_walk, m_weep, m_place, m_snack, m_drape, m_flagsob, m_rock, m_howl, m_kneelhowl, m_dab, m_honk, m_flail, m_procession,
         m_vigil, m_freeze, m_track, m_lean, m_jump, m_quake, m_quake2, m_quake3, m_leap, m_held, m_hold, m_faint, m_plop, m_flee, m_wake, m_cower, m_blown, m_gawk, m_patted, m_peer, m_situp, m_refaint]


def candle(fn):
    """The clip for one of the seven: the same, both hands round its candle (the arms' keys replaced), the candle shaking with it."""
    def make():
        a = fn()
        a.name += '_c'
        for arm, grip in (('arm_r', GRIP_R), ('arm_l', GRIP_L)):
            a.bones.pop(arm, None)
            a.rot(arm, [(0, grip)], 'lin')
        return a
    return make


def bake(name, fns, prefix, rig, off):
    """The clips written and put through the acting pass (tools/acting.py): overlap, follow-through, wind-ups, the arms out of lockstep, holds
    that breathe; before the limbs are pulled out of his body, so nothing it adds goes through him."""
    path = write(name, fns, prefix)
    acting.perform(path, acting.RIGS[rig], prefix, off)
    return path


def tail_on(path, prefix='animation.papon_finale.'):
    """(2026-12-25) The top of his tail turns with his body (they hang from the same place: tipped without it, a slit opened between them and he was seen to be hollow); the joint under it takes most of it back."""
    data = json.load(open(path))
    for clip in data['animations'].values():
        bones = clip['bones']
        body = bones.get('body', {}).get('rotation')
        if not isinstance(body, dict) or 'tail1' not in bones or 'tail2' not in bones:
            continue
        c, length = acting.Channel(body), float(clip['animation_length'])
        times = [round(i * 0.05, 4) for i in range(int(round(length / 0.05)) + 1)]
        turn = np.array([c.at(t) for t in times])
        if np.abs(turn).max() < 0.8:
            continue
        for bone, k in (('tail1', 1.0), ('tail2', -0.65)):
            t0 = acting.Channel(bones[bone]['rotation'])
            vals = np.array([t0.at(t) for t in times]) + k * turn
            bones[bone]['rotation'] = {format(times[i], '.4g'): {'vector': [round(float(x), 3) for x in vals[i]]} for i in acting.thin(times, vals)}
    with open(path, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))


def unclip(path):
    import finale_limbs
    left = None
    for turn in (54, 54, 54, 75, 75, 90, 90):     # the last passes may turn further, for the few still touching (curved keys overshoot a little)
        finale_limbs.MAX_TURN = turn
        left = finale_limbs.unclip(path, left)       # (2026-12-17, the user: "make sure his limbs arent clipping into his body"); again till clear


def only(names):
    """--only a,b: these of his clips alone, put into the built file (every other clip untouched; the whole bake is 15 minutes)."""
    fns = [fn for fn in GHOST if fn().name in names]
    missing = set(names) - {fn().name for fn in fns}
    if missing:
        raise SystemExit('no clip of his named ' + ', '.join(sorted(missing)))
    prefix = 'animation.papon_finale.'
    tmp = bake('papon_finale_only', fns, prefix, 'finale_ghost', contact(GHOST))
    try:
        tail_on(tmp)
        unclip(tmp)
        new = json.load(open(tmp))['animations']
    finally:
        os.remove(tmp)
    path = tmp.replace('papon_finale_only', 'papon_finale')
    data = json.load(open(path))
    data['animations'].update(new)
    with open(path, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))
    print(path, ', '.join(new))


if __name__ == '__main__':
    if len(sys.argv) > 2 and sys.argv[1] == '--only':
        only(sys.argv[2].split(','))
        sys.exit()
    # (2026-12-23) beside the built file, put in its place once the arms are out of him: a bake stopped half way left 112 clips with an arm in his body
    tmp = bake('papon_finale_new', GHOST, 'animation.papon_finale.', 'finale_ghost', contact(GHOST))
    print(tmp, acting.stiffness(tmp))
    tail_on(tmp)
    unclip(tmp)
    path = tmp.replace('papon_finale_new', 'papon_finale')
    os.replace(tmp, path)
    print(path)
    path = bake('papon_mourner', MOURN + MOURN4 + [candle(fn) for fn in MOURN], 'animation.papon_mourner.', 'finale_mourner',
                contact(MOURN + MOURN4) | {fn.__name__ + '_c': {'detwin'} for fn in MOURN} | {n + c: {'weight'} for n in ('m_faint', 'm_refaint', 'm_wake', 'm_situp', 'm_plop') for c in ('', '_c')})
    print(path, acting.stiffness(path))
