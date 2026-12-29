#!/usr/bin/env python3
"""Generates the mariachi band's animations: assets/papon/animations/entity/mariachi.animation.json.

Conventions are the rest of the mod's (gen_anims.py): rot X < 0 swings a limb forward and tilts the
body back; arm_r Z > 0 / arm_l Z < 0 raise an arm outward; arm_r Y < 0 / arm_l Y > 0 swing it inward.
The arms are split (gen_vendor.rig_hands): reaches stretch `arm_*_mesh` and slide `hand_*`.

Every animation says outright what is shown: the suit pieces they put on (`jacket`, sleeves,
`sombrero`, `shades`) or their places off them (`jacket_chair` / `jacket_floor`, `sombrero_floor`), each instrument in
hand or on the floor (the renderer hides every instrument but the member's own), the eyelids.

The playing loops are only the pose and a gentle sway: client/MariachiModel lays the music over them
from the song's own data (assets/papon/song/cancion.json): the beat (foot taps, bobbing), the guitar
strums, the bowing, and the singer's lips (Rhubarb shapes), brows (his pitch) and sway.

Hand poses on the instruments (the bowing arm, the trumpet valves, the requinto, the coro's hand
mic) are solved on the rig by band_ik.py; the play loops key them, and they are written to
assets/papon/song/band_poses.json for MariachiModel to blend between in time with the music.

Only Gordo (the guitarron, the dozer) has a chair. Everyone else sleeps sitting on the stage floor, his
jacket folded behind him (`jacket_floor`): the animations that start in the chair are written twice,
as themselves and as `<name>_floor` (FLOOR_ROOT/FLOOR_LEG_*, the jacket picked up off the floor);
boss/MariachiEntity picks the floor ones for everyone but Gordo.

Lengths of one-shots = BandState durations in Java:
  startle 1.0, getup 3.0, resleep 2.0, jacket 2.5, hat 1.5, shades 1.0, grab_* 1.5, count 4.0
  (the singer: "uno" 0.2, "dos" 1.15, "uno, dos, tres" 2.1 / 2.55 / 3.05, the downbeat at 4.0),
  bow 2.5, whacked 2.5 (the singer, hit on the head: up in the air 0-0.9), jacket_slow 4.5,
  hat_slow 2.5, robbed 2.0, catch 1.5; loops: sleep_a/b/c 3.0, ready_* 2.0, play_* 1.88 (a bar of the song),
  scared 1.0, awed 3.48 (two bars of Para Siempre), nervous_a / nervous_b 2.4;
  phase four: jaw_drop 0.6 (then the loops shocked_a / shocked_b 2.4), listen_a/b/c 3.0, hype_* 3.2
"""
import json
import math
import os
import sys

import numpy as np

from gen_anims import guard_brows, EPS, Anim
from gen_boss_anims import stretch as boss_stretch
import band_ik
from gen_npc_anims import osc

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src/main/resources/assets/papon/animations/entity/mariachi.animation.json')
POSES_OUT = os.path.join(ROOT, 'src/main/resources/assets/papon/song/band_poses.json')
SHOWN, HIDDEN = [1, 1, 1], [0, 0, 0]

DRESSED = ['jacket', 'sleeve_r', 'sleeve_l', 'sombrero']
UNDRESSED = ['jacket_chair', 'sombrero_floor']
# where the jacket waits while he sleeps: on the chair's back, or (ON_FLOOR) folded on the floor behind him
JACKET_OFF = 'jacket_chair'
ON_FLOOR = False
GUITARS = ['guitar', 'vihuela', 'guitarron', 'requinto']
HELD = GUITARS + ['trumpet', 'violin', 'bow', 'maraca', 'hand_mic']
FLOOR = ['guitar_floor', 'vihuela_floor', 'guitarron_floor', 'trumpet_floor', 'violin_floor', 'requinto_floor',
         'maraca_floor', 'hand_mic_floor']
POSES = band_ik.all_poses()

SEAT_ROOT = [0, 3, 0]
SEAT_LEG_R = [-80, 8, 0]
SEAT_LEG_L = [-80, -8, 0]
# sitting on the stage floor, legs out in front (the crowd's seated pose, client/ColiseumCrowdRenderer)
FLOOR_ROOT = [0, -4, 0]
FLOOR_LEG_R = [-88, 8, 0]
FLOOR_LEG_L = [-88, -8, 0]
BAR = 1.882          # a bar of the song (127.5 bpm)


# Bones client/MariachiModel sets while the band plays, at their rest values: every animation keys
# whichever of these it leaves alone, so no member's pose is left over on the shared model for the
# next one drawn (GeckoLib leaves unkeyed bones as they were).
DEFAULTS = {
    'rotation': {b: [0, 0, 0] for b in ('arm_r', 'arm_l', 'bow', 'violin', 'trumpet', 'body', 'torso')},
    'position': {b: [0, 0, 0] for b in ('hand_r', 'hand_l', 'valve_1', 'valve_2', 'valve_3', 'lip_low', 'brow_r', 'brow_l', 'root')},
    'scale': {'arm_r_mesh': [1, 1, 1], 'arm_l_mesh': [1, 1, 1], 'mouth': [1, 1, 1], 'mouth_in': [1, 0.001, 1]},
}


class M(Anim):
    def compile(self):
        for chan, bones in DEFAULTS.items():
            for b, v in bones.items():
                if chan not in self.bones.get(b, {}):
                    self._chan(b, chan, [(0, v)], 'lin')
        bones = {b: {ch: dict(sorted(keys.items(), key=lambda kv: float(kv[0]))) for ch, keys in c.items()}
                 for b, c in self.bones.items()}
        a = {
            'loop': True if self.loop is True else ('hold_on_last_frame' if self.loop == 'hold' else False),
            'animation_length': self.length,
            'bones': bones,
        }
        if self.sounds:
            a['sound_effects'] = self.sounds
        return a


def girth(k):
    """A stretched arm thins out (MariachiModel uses the same rule)."""
    return max(0.55, min(1.0, 1 - (k - 1) * 0.26))


def stretch(a, arm, keys):
    a.scale(arm + '_mesh', [(t, [girth(k), k, girth(k)]) + tuple(rest) for t, k, *rest in keys], 'lin')
    a.pos('hand_' + arm[-1], [(t, [0, -(k - 1) * 6.5, 0]) + tuple(rest) for t, k, *rest in keys], 'lin')


def show(a, bones, on, t=0):
    for b in bones:
        if b not in a.bones or 'scale' not in a.bones[b]:
            a.scale(b, [(t, SHOWN if on else HIDDEN)], 'lin')


def state(a, dressed, held, shades=None, lids=False):
    """What is on and what is off for the whole animation (keys a bone only if the animation has not)."""
    show(a, DRESSED, dressed)
    show(a, [JACKET_OFF, 'sombrero_floor'], not dressed)
    show(a, ['jacket_floor' if JACKET_OFF == 'jacket_chair' else 'jacket_chair'], False)
    show(a, HELD, held)
    show(a, FLOOR, not held)
    show(a, ['shades'], dressed if shades is None else shades)
    show(a, ['eyelids'], lids)
    # the teeth and tongue only ever show in the lip sync, the cheeks only when a trumpet blows (client/MariachiModel)
    show(a, ['teeth', 'tongue', 'cheek_r', 'cheek_l'], False)
    return a


def seated(a, t0, t1):
    a.pos('root', [(t0, SEAT_ROOT), (t1, SEAT_ROOT)], 'lin')
    a.rot('leg_r', [(t0, SEAT_LEG_R), (t1, SEAT_LEG_R)], 'lin')
    a.rot('leg_l', [(t0, SEAT_LEG_L), (t1, SEAT_LEG_L)], 'lin')


def mouth(a, keys):
    """keys: [(t, open px)]: the lower lip drops, the dark inside grows down from the upper lip."""
    a.pos('lip_low', [(t, [0, -o, 0]) + tuple(r) for t, o, *r in keys])
    a.scale('mouth_in', [(t, [1, max(0.0, o - 0.2), 1]) + tuple(r) for t, o, *r in keys])


# ===================================================================== asleep

def sleep_a():
    """Leaning back in his chair, mouth open, snoring at the ceiling."""
    a = state(M('sleep_a', 3.0, True), False, False, lids=True)
    seated(a, 0, 3.0)
    a.rot('torso', [(0, [-14, 0, 2]), (1.5, [-17, 0, 2]), (3.0, [-14, 0, 2])])
    a.scale('body', [(0, [1, 1, 1]), (1.4, [1.03, 1.035, 1.03]), (3.0, [1, 1, 1])])
    a.rot('arm_r', [(0, [10, 0, 14]), (1.5, [12, 0, 16]), (3.0, [10, 0, 14])])
    a.rot('arm_l', [(0, [10, 0, -14]), (1.5, [12, 0, -16]), (3.0, [10, 0, -14])])
    mouth(a, [(0, 0.9), (1.4, 1.6), (2.2, 0.8), (3.0, 0.9)])
    for b, s in (('brow_r', 1), ('brow_l', -1)):
        a.rot(b, [(0, [0, 0, -6 * s])], 'lin')
    a.sound(1.3, 'snore')
    return a


def sleep_b():
    """Slumped forward, chin on his chest, arms hanging between his knees."""
    a = state(M('sleep_b', 3.0, True), False, False, lids=True)
    seated(a, 0, 3.0)
    a.rot('torso', [(0, [26, 0, 0]), (1.5, [29, 0, -2]), (3.0, [26, 0, 0])])
    a.scale('body', [(0, [1, 1, 1]), (1.5, [1.035, 1.03, 1.035]), (3.0, [1, 1, 1])])
    a.rot('arm_r', [(0, [-24, -10, 4]), (1.5, [-22, -10, 4]), (3.0, [-24, -10, 4])])
    a.rot('arm_l', [(0, [-24, 10, -4]), (1.5, [-22, 10, -4]), (3.0, [-24, 10, -4])])
    mouth(a, [(0, 0.6), (1.5, 1.1), (3.0, 0.6)])
    a.sound(1.6, 'snore_lo')
    return a


def sleep_c():
    """Sagging sideways in the chair, one arm hanging off it, the other on his belly."""
    a = state(M('sleep_c', 3.0, True), False, False, lids=True)
    seated(a, 0, 3.0)
    a.rot('root', [(0, [0, 0, 9]), (3.0, [0, 0, 9])], 'lin')
    a.rot('torso', [(0, [6, 0, 10]), (1.5, [8, 0, 12]), (3.0, [6, 0, 10])])
    a.scale('body', [(0, [1, 1, 1]), (1.6, [1.03, 1.03, 1.03]), (3.0, [1, 1, 1])])
    a.rot('arm_r', [(0, [0, 0, 30]), (1.5, [3, 0, 32]), (3.0, [0, 0, 30])])
    a.rot('arm_l', [(0, [-30, 40, 0]), (3.0, [-30, 40, 0])], 'lin')
    mouth(a, [(0, 0.8), (1.6, 1.6), (3.0, 0.8)])
    a.sound(1.7, 'snore')
    return a


# ===================================================================== waking up

def startle():
    """1.0 s. The clang: bolt upright in the chair, arms flung out, eyes wide."""
    a = state(M('startle', 1.0, 'hold'), False, False)
    a.vis('eyelids', True, [(0.06, False)])
    a.pos('root', [(0, SEAT_ROOT), (0.1, [0, 6, 0], 'easeOutQuad'), (0.32, SEAT_ROOT, 'easeInQuad'), (1.0, SEAT_ROOT)], 'lin')
    a.rot('leg_r', [(0, SEAT_LEG_R), (0.1, [-100, 14, 0]), (0.4, SEAT_LEG_R), (1.0, SEAT_LEG_R)])
    a.rot('leg_l', [(0, SEAT_LEG_L), (0.1, [-100, -14, 0]), (0.4, SEAT_LEG_L), (1.0, SEAT_LEG_L)])
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [10, 0, 14 * s]), (0.1, [-40, 0, 80 * s], 'easeOutExpo'), (0.5, [-30, 0, 60 * s]),
                    (1.0, [0, 0, 10 * s], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [-14, 0, 0]), (0.1, [-6, 0, 0], 'easeOutExpo'), (1.0, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.1, [0.9, 1.16, 0.9], 'easeOutExpo'), (0.35, [1.04, 0.96, 1.04]), (0.6, [1, 1, 1])], 'lin')
    for b, s in (('brow_r', 1), ('brow_l', -1)):
        a.pos(b, [(0, [0, 0, 0]), (0.1, [0, 1.2, 0]), (0.8, [0, 0.8, 0]), (1.0, [0, 0.4, 0])])
    mouth(a, [(0, 1.0), (0.1, 2.6, 'easeOutExpo'), (0.5, 1.5), (1.0, 0)])
    a.sound(0.05, 'gasp')
    return a


def getup():
    """3.0 s. Rubs his eyes, a huge yawn and a stretch, gets up out of the chair, scratches his belly."""
    a = state(M('getup', 3.0, 'hold'), False, False)
    a.pos('root', [(0, SEAT_ROOT), (1.9, SEAT_ROOT), (2.35, [0, 0.5, -1], 'easeOutQuad'), (2.6, [0, 0, 0], 'easeInOutSine'),
                   (3.0, [0, 0, 0])], 'lin')
    a.rot('leg_r', [(0, SEAT_LEG_R), (1.9, SEAT_LEG_R), (2.4, [0, 0, 0], 'easeInOutSine'), (3.0, [0, 0, 0])], 'lin')
    a.rot('leg_l', [(0, SEAT_LEG_L), (1.9, SEAT_LEG_L), (2.4, [0, 0, 0], 'easeInOutSine'), (3.0, [0, 0, 0])], 'lin')
    rub_r, rub_l = [-150, -40, 0], [-150, 40, 0]
    a.rot('arm_r', [(0, [0, 0, 10]), (0.25, rub_r, 'easeInOutSine')]
          + [(round(0.3 + 0.12 * i, 2), [-150 + (6 if i % 2 else -6), -40, 0]) for i in range(6)]
          + [(1.05, [-175, 0, 22], 'easeInOutSine'), (1.75, [-178, 0, 26]), (2.0, [-20, 0, 12], 'easeInOutSine'),
             (2.5, [-40, -50, 0], 'easeInOutSine'), (2.65, [-44, -44, 0]), (2.8, [-40, -50, 0]), (2.95, [-44, -44, 0]), (3.0, [-30, -30, 4])], 'lin')
    a.rot('arm_l', [(0, [0, 0, -10]), (0.25, rub_l, 'easeInOutSine')]
          + [(round(0.3 + 0.12 * i, 2), [-150 + (-6 if i % 2 else 6), 40, 0]) for i in range(6)]
          + [(1.05, [-175, 0, -22], 'easeInOutSine'), (1.75, [-178, 0, -26]), (2.0, [-20, 0, -12], 'easeInOutSine'), (3.0, [0, 0, -8])], 'lin')
    stretch(a, 'arm_r', [(0, 1), (0.25, 1.35), (1.0, 1.35), (1.05, 1.5), (1.75, 1.5), (2.0, 1), (2.5, 1.2), (3.0, 1.1)])
    stretch(a, 'arm_l', [(0, 1), (0.25, 1.35), (1.0, 1.35), (1.05, 1.5), (1.75, 1.5), (2.0, 1)])
    a.rot('torso', [(0, [0, 0, 0]), (1.05, [-16, 0, 0], 'easeInOutSine'), (1.75, [-18, 0, 0]), (2.1, [22, 0, 0], 'easeInOutSine'),
                    (2.6, [0, 0, 0], 'easeInOutSine'), (3.0, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.05, [0.95, 1.12, 0.95], 'easeInOutSine'), (1.75, [0.94, 1.14, 0.94]),
                     (2.0, [1.04, 0.96, 1.04], 'easeOutQuad'), (2.3, [1, 1, 1])], 'lin')
    a.vis('eyelids', True, [(0.9, False), (1.1, True), (1.8, False)])
    mouth(a, [(0, 0), (1.0, 0.2), (1.2, 3.2, 'easeOutQuad'), (1.7, 3.4), (1.95, 0, 'easeInQuad'), (3.0, 0)])
    a.sound(1.15, 'yawn').sound(2.35, 'grunt')
    return a


def resleep():
    """2.0 s. Up for a second, then he just... sits back down and is gone again."""
    a = state(M('resleep', 2.0, 'hold'), False, False)
    a.pos('root', [(0, [0, 0, 0]), (0.5, [0, 0, 0]), (0.9, SEAT_ROOT, 'easeInQuad'), (2.0, SEAT_ROOT)], 'lin')
    a.rot('leg_r', [(0, [0, 0, 0]), (0.5, [0, 0, 0]), (0.9, SEAT_LEG_R, 'easeInQuad'), (2.0, SEAT_LEG_R)], 'lin')
    a.rot('leg_l', [(0, [0, 0, 0]), (0.5, [0, 0, 0]), (0.9, SEAT_LEG_L, 'easeInQuad'), (2.0, SEAT_LEG_L)], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.9, [4, 0, 0]), (1.6, [26, 0, 0], 'easeInOutSine'), (2.0, [26, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 6]), (1.6, [-24, -10, 4]), (2.0, [-24, -10, 4])])
    a.rot('arm_l', [(0, [0, 0, -6]), (1.6, [-24, 10, -4]), (2.0, [-24, 10, -4])])
    a.vis('eyelids', False, [(1.2, True)])
    mouth(a, [(0, 0), (1.4, 0), (2.0, 0.6)])
    a.sound(1.9, 'snore_lo')
    return a


def jacket():
    """2.5 s. Turns round to the chair, takes his jacket off its back, shrugs it on, tugs the lapels straight."""
    a = state(M('jacket', 2.5, 'hold'), False, False)
    a.vis(JACKET_OFF, True, [(0.6, False)])
    a.scale('jacket', [(0, HIDDEN), (1.0 - EPS, HIDDEN), (1.0, [1.25, 0.5, 1.25]), (1.25, [0.96, 1.06, 0.96], 'easeOutBack'),
                       (1.4, SHOWN), (2.5, SHOWN)], 'lin')
    for s in ('sleeve_r', 'sleeve_l'):
        a.scale(s, [(0, HIDDEN), (1.05 - EPS, HIDDEN), (1.05, [1.2, 0.3, 1.2]), (1.3, SHOWN, 'easeOutBack'), (2.5, SHOWN)], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (0.45, [0, 165, 0], 'easeInOutSine'), (0.65, [0, 165, 0]), (1.0, [0, 0, 0], 'easeInOutSine'),
                   (2.5, [0, 0, 0])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [0, 0, 8 * s]), (0.45, [-70, 0, 10 * s], 'easeInOutSine'), (0.65, [-80, 0, 6 * s]),
                    (0.95, [50, 0, 40 * s], 'easeInOutSine'), (1.15, [30, 0, 20 * s]), (1.5, [-70, -40 * s, 0], 'easeInOutSine'),
                    (1.65, [-80, -40 * s, 0]), (1.8, [-70, -40 * s, 0]), (1.95, [-80, -40 * s, 0]), (2.3, [0, 0, 8 * s], 'easeInOutSine'),
                    (2.5, [0, 0, 8 * s])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.0, [1, 1, 1]), (1.1, [1.06, 0.92, 1.06], 'easeOutQuad'), (1.3, [0.98, 1.04, 0.98]),
                     (1.5, [1, 1, 1])], 'lin')
    bend = [(0.45, [44, 0, 0], 'easeInOutSine'), (0.65, [46, 0, 0]), (1.0, [0, 0, 0], 'easeInOutSine')] if ON_FLOOR else []
    a.rot('torso', [(0, [0, 0, 0])] + bend + [(1.65, [0, 0, 0]), (1.75, [-6, 0, 0]), (1.95, [-6, 0, 0]), (2.2, [0, 0, 0])])
    a.sound(0.6, 'cloth').sound(1.05, 'cloth').sound(1.7, 'flex')
    return a


def hat():
    """1.5 s. Bends down to the sombrero by his chair, puts it on with both hands, sets the brim."""
    a = state(M('hat', 1.5, 'hold'), True, False, shades=False)
    a.vis('sombrero_floor', True, [(0.5, False)])
    a.scale('sombrero', [(0, HIDDEN), (0.95 - EPS, HIDDEN), (0.95, [1.2, 1.2, 1.2]), (1.15, SHOWN, 'easeOutBounce'), (1.5, SHOWN)], 'lin')
    a.pos('sombrero', [(0, [0, 0, 0]), (0.95, [0, 4, 0]), (1.15, [0, 0, 0], 'easeOutBounce')], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.45, [34, 0, -16], 'easeInOutSine'), (0.55, [36, 0, -16]), (0.9, [-4, 0, 0], 'easeInOutSine'),
                    (1.5, [0, 0, 0])], 'lin')
    a.rot('arm_l', [(0, [0, 0, -8]), (0.45, [-50, 0, -40], 'easeInOutSine'), (0.55, [-54, 0, -40]),
                    (0.95, [-170, 0, -36], 'easeInOutSine'), (1.15, [-168, 0, -34]), (1.5, [0, 0, -8], 'easeInOutSine')], 'lin')
    a.rot('arm_r', [(0, [0, 0, 8]), (0.55, [0, 0, 8]), (0.95, [-170, 0, 36], 'easeInOutSine'), (1.15, [-168, 0, 34]),
                    (1.3, [-160, 0, 40]), (1.5, [0, 0, 8], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_l', [(0, 1), (0.45, 1.4), (0.55, 1.4), (0.95, 1.5), (1.15, 1.5), (1.5, 1)])
    stretch(a, 'arm_r', [(0, 1), (0.55, 1), (0.95, 1.5), (1.3, 1.5), (1.5, 1)])
    a.sound(0.5, 'pick').sound(1.0, 'cloth')
    return a


def shades():
    """1.0 s (the singer). Slides his aviators on. Cool."""
    a = state(M('shades', 1.0, 'hold'), True, False, shades=True)
    a.scale('shades', [(0, HIDDEN), (0.35 - EPS, HIDDEN), (0.35, SHOWN), (1.0, SHOWN)], 'lin')
    a.pos('shades', [(0, [0, 4, -1]), (0.35, [0, 4, -1]), (0.6, [0, 0, 0], 'easeOutQuad'), (1.0, [0, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 8]), (0.3, [-140, -38, 0], 'easeInOutSine'), (0.6, [-150, -36, 0]), (1.0, [0, 0, 8], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_r', [(0, 1), (0.3, 1.5), (0.6, 1.4), (1.0, 1)])
    a.rot('torso', [(0, [0, 0, 0]), (0.6, [-4, 0, 0]), (0.8, [-6, 0, 7], 'easeOutBack'), (1.0, [-4, 0, 5])], 'lin')
    a.sound(0.55, 'tie')
    return a


# ===================================================================== the instruments

def arm(a, side, pose, t0=0, t1=None):
    """Keys a solved arm pose (band_ik: rot + stretch) at t0 (and holds it to t1)."""
    keys = [(t0, pose['rot'])] + ([(t1, pose['rot'])] if t1 is not None else [])
    a.rot('arm_' + side, keys, 'lin')
    stretch(a, 'arm_' + side, [(t0, pose['k'])] + ([(t1, pose['k'])] if t1 is not None else []))


REQ = POSES['requinto']
BOW_MID = POSES['bow'][2]
TRUMPET_PLAY = POSES['trumpet']['play']
TRUMPET_DOWN = POSES['trumpet']['down']
CORO = POSES['coro']
GUITAR_R = [-62, -52, 0]         # the strumming hand over the soundhole
GUITAR_L = [-72, 6, -30]        # the fretting hand up the neck
TRUMPET_R = [-92, -30, 0]        # both hands at the horn, at his lips
TRUMPET_L = [-92, 30, 0]
VIOLIN_L = [-88, 8, -18]         # holding the neck out in front of his left shoulder
VIOLIN_R = [-64, -46, 0]         # the bow across the strings


def guitar_pose(a, t0, t1=None):
    a.rot('arm_r', [(t0, GUITAR_R)] + ([(t1, GUITAR_R)] if t1 else []), 'lin')
    a.rot('arm_l', [(t0, GUITAR_L)] + ([(t1, GUITAR_L)] if t1 else []), 'lin')


def grab(kind):
    """1.5 s. Bends down to it, picks it up (0.5 s), and gets into position to play."""
    held = {'guitar': GUITARS, 'violin': ['violin', 'bow'], 'trumpet': ['trumpet'], 'coro': ['maraca', 'hand_mic']}[kind]
    floor = {'guitar': ['guitar_floor', 'vihuela_floor', 'guitarron_floor', 'requinto_floor'], 'violin': ['violin_floor'],
             'trumpet': ['trumpet_floor'], 'coro': ['maraca_floor', 'hand_mic_floor']}[kind]
    a = M('grab_' + kind, 1.5, 'hold')
    for b in floor:
        a.vis(b, True, [(0.5, False)])
    for b in held:
        a.scale(b, [(0, HIDDEN), (0.5 - EPS, HIDDEN), (0.5, [1.1, 1.1, 1.1]), (0.7, SHOWN), (1.5, SHOWN)], 'lin')
    state(a, True, False)
    a.rot('torso', [(0, [0, 0, 0]), (0.4, [36, 0, -18], 'easeInOutSine'), (0.5, [38, 0, -18]), (0.9, [0, 0, 0], 'easeInOutSine'), (1.5, [0, 0, 0])], 'lin')
    end_r, end_l = {'guitar': (GUITAR_R, GUITAR_L), 'violin': (VIOLIN_R, VIOLIN_L), 'trumpet': ([0, 0, 10], [-40, 20, -6]),
                    'coro': ([-30, -10, 10], CORO['down']['rot'])}[kind]
    a.rot('arm_l', [(0, [0, 0, -8]), (0.4, [-50, 0, -40], 'easeInOutSine'), (0.5, [-54, 0, -40]), (1.0, end_l, 'easeInOutSine'), (1.5, end_l)], 'lin')
    a.rot('arm_r', [(0, [0, 0, 8]), (0.5, [0, 0, 8]), (1.0, end_r, 'easeInOutSine'), (1.5, end_r)], 'lin')
    stretch(a, 'arm_l', [(0, 1), (0.4, 1.4), (0.5, 1.4), (1.0, 1.2), (1.5, 1.2)])
    stretch(a, 'arm_r', [(0, 1), (0.5, 1), (1.0, 1.2), (1.5, 1.2)])
    if kind == 'trumpet':
        a.rot('trumpet', [(0, [50, 0, 0]), (1.5, [50, 0, 0])], 'lin')
        a.sound(1.25, 'toot')
    if kind == 'guitar':
        a.sound(1.2, 'strum')
    if kind == 'coro':
        a.sound(1.2, 'maraca')
    if kind == 'violin':
        a.sound(1.2, 'violin_tune')
    a.sound(0.5, 'pick')
    return a


def ready(kind):
    """2.0 s loop. Instrument ready, waiting on the singer: a foot tapping, a little sway, the trumpets
    resting their horns, the violins theirs under the arm."""
    a = state(M('ready_' + kind, 2.0, True), True, True)
    if kind == 'guitar':
        guitar_pose(a, 0)
    elif kind == 'violin':
        a.rot('arm_l', [(0, [-40, 10, -16])], 'lin')
        a.rot('arm_r', [(0, [-20, -20, 6])], 'lin')
        a.rot('violin', [(0, [40, 0, 0])], 'lin')
    elif kind == 'coro':
        a.rot('arm_r', [(0, [-30, -10, 10]), (0.5, [-36, -10, 10]), (1.0, [-30, -10, 10]), (1.5, [-36, -10, 10]), (2.0, [-30, -10, 10])])
        a.rot('arm_l', [(0, CORO['down']['rot'])], 'lin')
    else:
        a.rot('arm_r', [(0, [-30, -20, 6])], 'lin')
        a.rot('arm_l', [(0, [-30, 20, -6])], 'lin')
        a.rot('trumpet', [(0, [50, 0, 0])], 'lin')
    stretch(a, 'arm_l', [(0, 1.2)])
    stretch(a, 'arm_r', [(0, 1.2)])
    a.rot('leg_r', [(0, [0, 0, 0]), (0.4, [0, 0, 0]), (0.5, [-14, 0, 0]), (0.6, [0, 0, 0]), (1.4, [0, 0, 0]), (1.5, [-14, 0, 0]),
                    (1.6, [0, 0, 0]), (2.0, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, -2]), (1.0, [0, 0, 2]), (2.0, [0, 0, -2])])
    a.sound(0.55, 'tap').sound(1.55, 'tap')
    return a


SINGER_VOICE = os.path.join(ROOT, 'src/main/resources/assets/papon/voice/singer.json')


def count():
    """5.6 s (the singer, BandState.COUNT). Steps up to the microphone and throws his fist up over his head, leaning back
    for the breath; then "¡Un... dos... tres... CUATRO!" in his own voice (tools/gen_singer_voice.py:
    sounds/voice/band/count.ogg, played 1.7 s in), at half time, one word every other beat: a fist pump and a stomp on
    every number, the whole of him thrown into "¡CUATRO!", held while it rings, and his hand down onto the requinto for the
    first strum on the downbeat (5.6). The mouth follows the recording's loudness (voice/singer.json) right to the end of
    "cuatro" (it was cut off at "tres": the count used to run into the downbeat)."""
    voice = json.load(open(SINGER_VOICE, encoding='utf-8'))['count']
    words = voice['words']
    rate = voice['rate']
    env = voice['env']
    D = round(len(env) / rate, 2)       # the downbeat (the envelope runs from the count's start to it)
    a = state(M('count', D, 'hold'), True, True, shades=True)
    up = [-172, 0, -10]
    keys = [(0, [-30, 26, -10]), (0.5, [-40, 20, -12]), (1.1, up, 'easeOutBack'), (1.7, [-178, 0, -8])]
    for i, c in enumerate(words):
        last = i == len(words) - 1
        keys += [(round(c - 0.1, 2), [-178, 0, -8], 'easeOutQuad'), (round(c, 2), [-132 if not last else -158, 0, -16], 'easeOutBack'),
                 (round(c + 0.16, 2), [-160 if not last else -176, 0, -10])]
    # "cuatro" held up high while it rings, then down onto the requinto for the downbeat
    keys += [(round(D - 0.5, 2), [-166, 0, -10]), (round(D - 0.28, 2), [-150, 0, -12]),
             (round(D - 0.14, 2), REQ['low']['rot'], 'easeInOutSine'), (D, REQ['low']['rot'])]
    a.rot('arm_l', keys, 'lin')
    stretch(a, 'arm_l', [(0, 1.2), (1.1, 1.45), (round(D - 0.28, 2), 1.45), (round(D - 0.14, 2), REQ['low']['k'])])
    sr = REQ['strum']['rot']
    a.rot('arm_r', [(0, sr), (round(D - 0.3, 2), sr), (round(D - 0.12, 2), [sr[0] - 18, sr[1], sr[2]], 'easeOutQuad'),
                    (D, [sr[0] + 10, sr[1], sr[2]], 'easeInQuad')], 'lin')
    stretch(a, 'arm_r', [(0, REQ['strum']['k'])])
    stomps = [0.25, 0.55] + list(words)
    a.rot('leg_r', [(0, [0, 0, 0])] + [k for c in stomps for k in
                                      ((round(c - 0.1, 2), [-18, 0, 0]), (round(c, 2), [0, 0, 0], 'easeInQuad'))] + [(D, [0, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0])] + [k for c in stomps for k in
                                     ((round(c - 0.08, 2), [0, 0.9, 0]), (round(c, 2), [0, 0, 0], 'easeInQuad'))] + [(D, [0, 0, 0])], 'lin')
    # back for the breath, into each number, and the whole of him into the fourth
    tk = [(0, [0, 0, 0]), (0.6, [-2, 0, 0]), (1.2, [9, 0, 0], 'easeOutQuad'), (1.85, [10, 0, 0])]
    for i, c in enumerate(words):
        last = i == len(words) - 1
        tk += [(round(c - 0.06, 2), [6, 0, 0]), (round(c + 0.08, 2), [-14 if last else -7, 0, -4 if i % 2 else 4], 'easeOutQuad')]
    tk += [(round(D - 0.3, 2), [-12, 0, 0]), (round(D - 0.12, 2), [-10, 0, 0]), (D, [6, 0, 0], 'easeInQuad')]
    a.rot('torso', tk, 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.2, [1.04, 1.05, 1.04], 'easeOutQuad'), (round(words[0] - 0.12, 2), [1.05, 1.06, 1.05]),
                     (round(words[0], 2), [1, 1, 1]), (D, [1, 1, 1])], 'lin')
    # the mouth: the breath, then the recording's loudness from just before the first word to the downbeat
    mk = [(0, 0), (1.15, 0.9, 'easeOutQuad'), (1.45, 0.3)]
    t0 = round(words[0] - 0.25, 2)
    n = int((D - t0) * rate)
    for k in range(n + 1):
        t = round(t0 + k / rate, 2)
        i = int(round(t * rate))
        o = env[i] if i < len(env) else 0.0
        mk.append((t, round(min(2.6, 2.8 * o), 2)))
    mouth(a, mk)
    for c in words:
        a.sound(round(c, 2), 'count')
    for b, sg in (('brow_r', 1), ('brow_l', -1)):
        a.pos(b, [(0, [0, 0.6, 0]), (1.2, [0, 1.1, 0]), (round(words[-1], 2), [0, 1.3, 0]), (D, [0, 0.5, 0])])
    return a


def play(kind):
    """A bar-long loop: the pose, swaying side to side on the half bar. The music on top is code."""
    a = state(M('play_' + kind, BAR, True), True, True, shades=None)
    half = BAR / 2
    if kind == 'guitar':
        guitar_pose(a, 0)
        stretch(a, 'arm_r', [(0, 1.5)])
        stretch(a, 'arm_l', [(0, 1.6)])
    elif kind == 'singer':
        arm(a, 'r', REQ['strum'])
        arm(a, 'l', REQ['low'])
    elif kind == 'violin':
        arm(a, 'l', POSES['violin_l']['low'])
        arm(a, 'r', BOW_MID)
        a.rot('bow', [(0, BOW_MID['prop'])], 'lin')
        a.rot('violin', [(0, [0, 0, 0])], 'lin')
    elif kind == 'trumpet':
        arm(a, 'r', TRUMPET_PLAY['r'])
        arm(a, 'l', TRUMPET_PLAY['l'])
        a.rot('trumpet', [(0, [TRUMPET_PLAY['trumpet'], 0, 0])], 'lin')
        for v in ('valve_1', 'valve_2', 'valve_3'):
            a.pos(v, [(0, [0, 0, 0])], 'lin')
        for c in ('cheek_r', 'cheek_l'):
            a.scale(c, [(0, [0, 0, 0])], 'lin')
    elif kind == 'coro':
        arm(a, 'l', CORO['down'])
        a.rot('arm_r', [(0, [-40, -10, 12])], 'lin')
    a.rot('torso', [(0, [0, 0, -3]), (half, [0, 0, 3]), (BAR, [0, 0, -3])])
    a.rot('root', [(0, [0, 4, 0]), (half, [0, -4, 0]), (BAR, [0, 4, 0])])
    # everything MariachiModel sets outright each frame is keyed too (a single key: the rest pose)
    for b in ('arm_r', 'arm_l'):
        if b not in a.bones or 'rotation' not in a.bones[b]:
            a.rot(b, [(0, [0, 0, 0])], 'lin')
    for b in ('arm_r_mesh', 'arm_l_mesh'):
        if b not in a.bones or 'scale' not in a.bones[b]:
            a.scale(b, [(0, [1, 1, 1])], 'lin')
    for b in ('hand_r', 'hand_l'):
        if b not in a.bones or 'position' not in a.bones[b]:
            a.pos(b, [(0, [0, 0, 0])], 'lin')
    for b in ('bow', 'violin', 'body'):
        if b not in a.bones or 'rotation' not in a.bones[b]:
            a.rot(b, [(0, [0, 0, 0])], 'lin')
    # every bone MariachiModel adds the music to is keyed here, so each frame starts from the
    # animation (GeckoLib leaves unkeyed bones as they were, and the additions would pile up)
    a.pos('root', [(0, [0, 0, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 0])], 'lin')
    a.pos('lip_low', [(0, [0, 0, 0])], 'lin')
    a.scale('mouth_in', [(0, [1, 0.001, 1])], 'lin')
    a.scale('mouth', [(0, [1, 1, 1])], 'lin')
    for b in ('brow_r', 'brow_l'):
        a.pos(b, [(0, [0, 0, 0])], 'lin')
    if 'trumpet' not in a.bones or 'rotation' not in a.bones['trumpet']:
        a.rot('trumpet', [(0, [0, 0, 0])], 'lin')
    return a


def bow():
    """2.5 s. The last chord rings out: a deep bow, instrument and all, and he stays down."""
    a = state(M('bow', 2.5, 'hold'), True, True)
    a.rot('torso', [(0, [0, 0, 0]), (0.6, [42, 0, 0], 'easeInOutSine'), (2.5, [40, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-30, -20, 6]), (0.6, [-10, 0, 20], 'easeInOutSine'), (2.5, [-10, 0, 20])], 'lin')
    a.rot('arm_l', [(0, [-30, 20, -6]), (0.6, [-10, 0, -20], 'easeInOutSine'), (2.5, [-10, 0, -20])], 'lin')
    for b, s in (('brow_r', 1), ('brow_l', -1)):
        a.rot(b, [(0, [0, 0, 0]), (0.6, [0, 0, -10 * s])])
    return a


def whacked():
    """2.5 s (the singer). The boss's spatula on his sombrero-less head: squashed flat (0.0), then up
    out of his chair into the air (the animation flies him, so the chair stays put: up to 1.4 blocks
    at 0.42 s) with half a turn and his arms and legs everywhere, down on his feet in front of the
    chair (0.9) with a stagger; a hand to the bump, a look at the boss (the entity faces the front),
    and a long, unimpressed blink."""
    a = state(M('whacked', 2.5, 'hold'), False, False)
    a.vis('eyelids', True, [(0.04, False), (1.9, True), (2.15, False)])
    a.pos('root', [(0, SEAT_ROOT), (0.06, [0, 1.0, 0], 'easeOutQuad'), (0.42, [0, 22, 0], 'easeOutQuad'),
                   (0.88, [0, 0, -3], 'easeInQuad'), (1.0, [0, -0.8, -3]), (1.15, [0, 0, -3], 'easeOutQuad'), (2.5, [0, 0, -3])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (0.06, [0, 0, 0]), (0.5, [-14, 200, 10], 'easeOutQuad'), (0.88, [0, 360, 0], 'easeInQuad'),
                   (1.15, [0, 360, -6]), (1.4, [0, 360, 3]), (1.6, [0, 360, 0]), (2.5, [0, 360, 0])], 'lin')
    a.scale('body', [(0, [1.25, 0.72, 1.25]), (0.06, [1.25, 0.72, 1.25]), (0.16, [0.88, 1.18, 0.88], 'easeOutQuad'),
                     (0.4, [1, 1, 1]), (0.88, [1, 1, 1]), (0.96, [1.16, 0.84, 1.16], 'easeOutQuad'), (1.15, [0.98, 1.03, 0.98]),
                     (1.35, [1, 1, 1]), (2.5, [1, 1, 1])], 'lin')
    a.rot('leg_r', [(0, SEAT_LEG_R), (0.1, [-20, 0, 20]), (0.3, [30, 0, 30]), (0.5, [-40, 0, 14]), (0.8, [-10, 0, 6]),
                    (0.95, [0, 0, 6]), (1.2, [0, 0, 0]), (2.5, [0, 0, 0])])
    a.rot('leg_l', [(0, SEAT_LEG_L), (0.1, [30, 0, -24]), (0.3, [-40, 0, -30]), (0.5, [24, 0, -14]), (0.8, [-6, 0, -6]),
                    (0.95, [0, 0, -6]), (1.2, [0, 0, 0]), (2.5, [0, 0, 0])])
    a.rot('arm_r', [(0, [10, 0, 14]), (0.08, [-30, 0, 120], 'easeOutExpo'), (0.3, [-150, 0, 60]), (0.5, [-40, 0, 140]),
                    (0.8, [-20, 0, 70]), (1.0, [0, 0, 40]), (1.3, [-20, 0, 12]), (1.45, [-160, -40, 0], 'easeInOutSine'),
                    (1.6, [-170, -30, 4]), (1.75, [-160, -40, 0]), (1.9, [-170, -30, 4]), (2.2, [0, 0, 8], 'easeInOutSine'), (2.5, [0, 0, 8])], 'lin')
    a.rot('arm_l', [(0, [10, 0, -14]), (0.08, [-20, 0, -110], 'easeOutExpo'), (0.3, [-40, 0, -150]), (0.5, [-150, 0, -50]),
                    (0.8, [-30, 0, -70]), (1.0, [0, 0, -40]), (1.3, [-6, 0, -12]), (2.5, [0, 0, -8])], 'lin')
    stretch(a, 'arm_r', [(0, 1), (1.3, 1), (1.45, 1.55), (1.9, 1.55), (2.2, 1)])
    a.rot('torso', [(0, [-14, 0, 0]), (0.06, [6, 0, 0]), (0.3, [-20, 0, 0]), (0.8, [10, 0, 0]), (0.96, [16, 0, 0]),
                    (1.2, [-4, 0, 0]), (1.5, [6, 0, 0]), (2.5, [4, 0, 0])])
    for b, sgn in (('brow_r', 1), ('brow_l', -1)):
        a.pos(b, [(0, [0, 1.2, 0]), (0.9, [0, 1.0, 0]), (1.4, [0, -0.6, 0]), (2.5, [0, -0.6, 0])])
        a.rot(b, [(0, [0, 0, 0]), (1.3, [0, 0, 0]), (1.5, [0, 0, 14 * sgn]), (2.5, [0, 0, 14 * sgn])])
    mouth(a, [(0, 0.9), (0.06, 3.2, 'easeOutExpo'), (0.6, 2.8), (0.95, 1.4), (1.2, 0.2), (1.5, 0.6), (1.7, 0.1), (2.5, 0)])
    a.sound(0.04, 'bonk').sound(0.1, 'yelp').sound(0.92, 'thud').sound(1.55, 'grumble')
    return a


def jacket_slow():
    """4.5 s (the singer, under protest). A huge sigh, shoulders down; drags the jacket off the chair
    (it trails along the ground), shoves an arm in, then the other, with a roll of the eyes, and gives
    the lapels one tug: fine. Whatever."""
    a = state(M('jacket_slow', 4.5, 'hold'), False, False)
    a.vis(JACKET_OFF, True, [(1.5, False)])
    a.scale('jacket', [(0, HIDDEN), (2.3 - EPS, HIDDEN), (2.3, [1.2, 0.6, 1.2]), (2.7, [0.97, 1.04, 0.97], 'easeOutBack'), (3.0, SHOWN), (4.5, SHOWN)], 'lin')
    a.scale('sleeve_r', [(0, HIDDEN), (2.3 - EPS, HIDDEN), (2.3, [1.2, 0.3, 1.2]), (2.7, SHOWN, 'easeOutBack'), (4.5, SHOWN)], 'lin')
    a.scale('sleeve_l', [(0, HIDDEN), (3.0 - EPS, HIDDEN), (3.0, [1.2, 0.3, 1.2]), (3.4, SHOWN, 'easeOutBack'), (4.5, SHOWN)], 'lin')
    # the sigh: up, and all the way down
    a.scale('body', [(0, [1, 1, 1]), (0.5, [1.04, 1.06, 1.04], 'easeInOutSine'), (1.1, [1.03, 0.9, 1.03], 'easeInOutSine'), (1.4, [1, 0.94, 1]),
                     (3.8, [1, 0.96, 1]), (4.1, [1.02, 1.02, 1.02], 'easeOutQuad'), (4.5, [1, 1, 1])])
    dip = [(1.45, [40, 0, 0], 'easeInOutSine'), (1.6, [42, 0, 0]), (2.0, [10, 0, 0], 'easeInOutSine')] if ON_FLOOR else [(1.4, [10, 0, 0])]
    a.rot('torso', [(0, [0, 0, 0]), (0.5, [-6, 0, 0]), (1.1, [14, 0, 0], 'easeInOutSine')] + dip + [(3.8, [8, 0, 0]),
                    (4.1, [-4, 0, 0]), (4.5, [0, 0, 0])])
    a.rot('root', [(0, [0, 0, 0]), (1.1, [0, 0, 0]), (1.45, [0, 150, 0], 'easeInOutSine'), (1.6, [0, 150, 0]), (2.0, [0, 0, 0], 'easeInOutSine'), (4.5, [0, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 6]), (1.1, [10, 0, 4]), (1.45, [-60, 0, 8], 'easeInOutSine'), (1.6, [-66, 0, 8]), (2.0, [20, 0, 20]),
                    (2.3, [-30, 0, 70], 'easeInOutSine'), (2.6, [10, 0, 20]), (3.8, [0, 0, 6]), (3.95, [-80, -40, 0], 'easeInOutSine'),
                    (4.15, [-86, -36, 0]), (4.5, [0, 0, 6], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [0, 0, -6]), (1.1, [10, 0, -4]), (2.6, [10, 0, -4]), (3.0, [-30, 0, -70], 'easeInOutSine'), (3.3, [10, 0, -20]),
                    (3.8, [0, 0, -6]), (3.95, [-80, 40, 0], 'easeInOutSine'), (4.15, [-86, 36, 0]), (4.5, [0, 0, -6], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_r', [(0, 1), (1.45, 1.4), (1.6, 1.4), (2.0, 1), (3.8, 1), (3.95, 1.3), (4.15, 1.3), (4.5, 1)])
    stretch(a, 'arm_l', [(0, 1), (3.8, 1), (3.95, 1.3), (4.15, 1.3), (4.5, 1)])
    for b, sgn in (('brow_r', 1), ('brow_l', -1)):
        a.pos(b, [(0, [0, -0.5, 0]), (2.9, [0, -0.5, 0]), (3.1, [0, 1.0, 0]), (3.45, [0, 1.0, 0]), (3.7, [0, -0.5, 0]), (4.5, [0, -0.3, 0])])
        a.rot(b, [(0, [0, 0, 10 * sgn]), (2.9, [0, 0, 10 * sgn]), (3.1, [0, 0, -4 * sgn]), (3.7, [0, 0, 10 * sgn]), (4.5, [0, 0, 6 * sgn])])
    a.vis('eyelids', False, [(0.6, True), (1.0, False), (3.1, True), (3.4, False)])
    mouth(a, [(0, 0), (0.45, 0.6), (1.1, 1.6, 'easeOutQuad'), (1.4, 0.2), (3.0, 0), (3.2, 0.6), (3.4, 0), (4.5, 0)])
    a.sound(0.5, 'sigh').sound(1.5, 'cloth').sound(2.4, 'cloth').sound(3.1, 'cloth').sound(4.0, 'flex')
    return a


def hat_slow():
    """2.5 s (the singer, still sulking). Scoops the sombrero off the floor without bending much,
    drops it on his head, and pushes the brim up off his eyes with one finger."""
    a = state(M('hat_slow', 2.5, 'hold'), True, False, shades=False)
    a.vis('sombrero_floor', True, [(0.7, False)])
    a.scale('sombrero', [(0, HIDDEN), (1.35 - EPS, HIDDEN), (1.35, SHOWN), (2.5, SHOWN)], 'lin')
    a.pos('sombrero', [(0, [0, 0, 0]), (1.35, [0, 3, -1]), (1.5, [0, -1.2, -1.5], 'easeInQuad'), (1.6, [0, -1.0, -1.5]),
                       (2.0, [0, -1.0, -1.5]), (2.25, [0, 0, 0], 'easeOutBack'), (2.5, [0, 0, 0])], 'lin')
    a.rot('sombrero', [(0, [0, 0, 0]), (1.5, [10, 0, 6]), (2.0, [10, 0, 6]), (2.25, [-4, 0, 3], 'easeOutBack'), (2.5, [-4, 0, 3])], 'lin')
    a.rot('torso', [(0, [8, 0, 0]), (0.55, [26, 0, 16], 'easeInOutSine'), (0.75, [28, 0, 16]), (1.1, [6, 0, 0], 'easeInOutSine'), (2.5, [4, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 8]), (0.55, [-40, 0, 40], 'easeInOutSine'), (0.75, [-44, 0, 40]), (1.3, [-175, 0, 20], 'easeInOutSine'),
                    (1.45, [-170, 0, 22]), (1.7, [0, 0, 8], 'easeInOutSine'), (2.5, [0, 0, 8])], 'lin')
    stretch(a, 'arm_r', [(0, 1), (0.55, 1.45), (0.75, 1.45), (1.3, 1.5), (1.45, 1.5), (1.7, 1)])
    a.rot('arm_l', [(0, [0, 0, -8]), (1.8, [0, 0, -8]), (2.05, [-168, 12, 0], 'easeInOutSine'), (2.25, [-172, 12, 0]), (2.5, [0, 0, -8], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_l', [(0, 1), (1.8, 1), (2.05, 1.7), (2.25, 1.7), (2.5, 1)])
    for b, sgn in (('brow_r', 1), ('brow_l', -1)):
        a.pos(b, [(0, [0, -0.4, 0]), (2.5, [0, -0.4, 0])])
        a.rot(b, [(0, [0, 0, 8 * sgn]), (2.5, [0, 0, 8 * sgn])])
    a.sound(0.7, 'pick').sound(1.5, 'cloth')
    return a


# ===================================================================== phase three

def scared():
    """1.0 s loop. Cowering from the boss: down low, shoulders up, the forearms over the head, the instrument
    hugged in (whatever is strapped on stays where it is), trembling; brows up, mouth open."""
    a = state(M('scared', 1.0, True), True, True)
    a.pos('root', [(round(i * .05, 2), [.3 if i % 2 else -.3, -1.6, 0]) for i in range(21)], 'lin')
    a.rot('torso', [(round(i * .05, 2), [14, 0, 2.8 if i % 2 else -2.8]) for i in range(21)], 'lin')
    a.rot('arm_r', [(0, [-150, -40, 10])], 'lin')
    a.rot('arm_l', [(0, [-150, 40, -10])], 'lin')
    stretch(a, 'arm_r', [(0, 1.2)])
    stretch(a, 'arm_l', [(0, 1.2)])
    a.rot('leg_r', [(0, [-30, 0, 8])], 'lin')
    a.rot('leg_l', [(0, [-30, 0, -8])], 'lin')
    a.scale('body', osc(0, 1.0, 0.1, [1.0, 0.94, 1.0], [1.02, 0.92, 1.02]), 'lin')
    for b, s_ in (('brow_r', 1), ('brow_l', -1)):
        a.pos(b, [(0, [0, 1.1, 0])], 'lin')
        a.rot(b, [(0, [0, 0, -14 * s_])], 'lin')
    mouth(a, [(0, 1.2), (0.5, 1.5), (1.0, 1.2)])
    return a


def robbed():
    """2.0 s (the singer). His requinto torn out of his hands: spun half round by it (0-0.4), stumbles; looks down
    at his empty hands, held out (0.6-1.3), then up at the boss, and down he goes into a cower."""
    a = state(M('robbed', 2.0, 'hold'), True, True, shades=True)     # the renderer leaves his requinto off
    a.scale('requinto', [(0, HIDDEN)], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (0.1, [0, -70, -6], 'easeOutQuad'), (0.4, [0, 20, 4], 'easeOutBack'), (0.6, [0, 0, 0]), (2.0, [0, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.1, [0, 0.8, 0]), (0.4, [0, 0, 1.0]), (1.4, [0, 0, 1.0]), (1.8, [0, -1.6, 1.0], 'easeInOutSine'), (2.0, [0, -1.6, 1.0])], 'lin')
    for arm, sgn in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, REQ['strum']['rot'] if sgn > 0 else REQ['low']['rot']), (0.1, [-120, 0, 40 * sgn], 'easeOutQuad'),
                    (0.4, [-40, 0, 30 * sgn]), (0.6, [-64, 20 * sgn, 10 * sgn], 'easeInOutSine'), (1.3, [-66, 22 * sgn, 10 * sgn]),
                    (1.7, [-150, -40 * sgn, 10 * sgn], 'easeInOutSine'), (2.0, [-150, -40 * sgn, 10 * sgn])], 'lin')
    stretch(a, 'arm_r', [(0, REQ['strum']['k']), (0.4, 1.0), (0.6, 1.1), (1.3, 1.1), (1.7, 1.2), (2.0, 1.2)])
    stretch(a, 'arm_l', [(0, REQ['low']['k']), (0.4, 1.0), (0.6, 1.1), (1.3, 1.1), (1.7, 1.2), (2.0, 1.2)])
    a.rot('torso', [(0, [0, 0, 0]), (0.1, [-12, 0, 0]), (0.4, [10, 0, 0]), (0.6, [22, 0, 0], 'easeInOutSine'), (1.3, [22, 0, 0]),
                    (1.45, [-6, 0, 0], 'easeOutQuad'), (1.8, [24, 0, 0], 'easeInOutSine'), (2.0, [24, 0, 0])], 'lin')
    for b, s_ in (('brow_r', 1), ('brow_l', -1)):
        a.pos(b, [(0, [0, 0, 0]), (0.1, [0, 1.4, 0]), (2.0, [0, 1.1, 0])], 'lin')
        a.rot(b, [(0, [0, 0, 0]), (0.6, [0, 0, -14 * s_]), (2.0, [0, 0, -14 * s_])], 'lin')
    mouth(a, [(0, 0), (0.1, 2.4, 'easeOutQuad'), (0.5, 1.0), (1.45, 2.6, 'easeOutQuad'), (2.0, 1.2)])
    a.sound(0.1, 'yelp')
    return a


def awed():
    """3.48 s loop (two bars of Para Siempre). The boss is playing in the spotlight and they forget to be
    scared: up out of the crouch, hands clasped under the chin, swaying with it; brows up, mouths a little open."""
    L = 3.48
    a = state(M('awed', L, True), True, True)
    a.rot('torso', [(0, [6, 0, -4]), (L / 2, [6, 0, 4]), (L, [6, 0, -4])])
    a.rot('root', [(0, [0, -4, 0]), (L / 2, [0, 4, 0]), (L, [0, -4, 0])])
    a.rot('arm_r', [(0, [-100, -46, 0])], 'lin')
    a.rot('arm_l', [(0, [-100, 46, 0])], 'lin')
    stretch(a, 'arm_r', [(0, 1.15)])
    stretch(a, 'arm_l', [(0, 1.15)])
    for b, s_ in (('brow_r', 1), ('brow_l', -1)):
        a.pos(b, [(0, [0, 0.8, 0])], 'lin')
        a.rot(b, [(0, [0, 0, -10 * s_])], 'lin')
    mouth(a, [(0, 0.5)])
    return a


def give():
    """Held (the singer, phase four; boss/GuardianScene). The rest of them shook. He does not: up straight, his arms at his sides, looking the man in the eye while he comes over
    and for as long as it takes; a nod, once, slowly (p4.nod1); his fist to his heart; and it goes (p4.last), and all that moves is his chin."""
    t0 = tale_beat('singer') - 40
    nod, back, last = (round((tale_beat(n) - t0) / 20, 2) for n in ('nod1', 'nod2', 'last'))
    L = round(last + 4, 2)
    a = state(M('give', L, 'hold'), True, True, shades=False)
    a.rot('torso', [(0, [4, 0, 0]), (.7, [-5, 0, 0], 'easeInOutSine'), (nod, [-5, 0, 0]), (nod + .5, [15, 0, 0], 'easeInOutSine'), (nod + .8, [15, 0, 0]), (nod + 1.4, [-5, 0, 0], 'easeInOutSine'),
                    (last, [-5, 0, 0]), (last + .18, [-13, 0, 0], 'easeOutQuad'), (last + .7, [-11, 0, 0]), (last + 1.6, [-3, 0, 0], 'easeInOutSine'), (L, [-3, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 8]), (back - .1, [0, 0, 8]), (back + .5, [-66, -44, 4], 'easeInOutSine'), (L, [-66, -44, 4])], 'lin')
    a.rot('arm_l', [(0, [0, 0, -8]), (L, [0, 0, -8])], 'lin')
    stretch(a, 'arm_r', [(0, 1), (back - .1, 1), (back + .5, 1.15), (L, 1.15)])
    stretch(a, 'arm_l', [(0, 1)])
    a.scale('body', [(0, [1, 1, 1]), (last, [1, 1, 1]), (last + .16, [1.04, 1.05, 1.04], 'easeOutQuad'), (last + 1.0, [1, 1, 1], 'easeInOutSine'), (L, [1, 1, 1])], 'lin')
    brows(a, [(0, -.5, -9), (L, -.5, -9)])
    mouth(a, [(0, 0)])
    return a


def dread(name, sgn):
    """2.8 s loop (boss/GuardianScene: he has asked for their souls). None of them has said yes. His instrument held against him, shaking; at the man beside him: are you?;
    up at Papon; at the one on the other side; he swallows."""
    L = 2.8
    a = state(M(name, L, True), True, True)
    look = [(0, 0), (.18, 44 * sgn, 'easeOutQuad'), (.95, 40 * sgn), (1.12, 0, 'easeInOutSine'), (1.6, 0), (1.78, -44 * sgn, 'easeOutQuad'), (2.4, -40 * sgn), (2.6, 0, 'easeInOutSine'), (L, 0)]
    a.rot('root', [(t, [0, y, 0]) + tuple(e) for t, y, *e in look], 'lin')
    n = int(L / .05)
    a.rot('torso', [(round(i * .05, 2), [-7 if 1.12 <= i * .05 <= 1.65 else 5, 0, 1.7 if i % 2 else -1.7]) for i in range(n + 1)], 'lin')
    a.pos('root', [(round(i * .1, 2), [.18 if i % 2 else -.18, -.5, .6]) for i in range(int(L / .1) + 1)], 'lin')
    for arm, g in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-78, -40 * g, 4 * g])], 'lin')
        stretch(a, arm, [(0, 1.15)])
    a.rot('trumpet', [(0, [52, 0, 0])], 'lin')
    a.rot('violin', [(0, [40, 0, 0])], 'lin')
    brows(a, [(0, 1.7, 26), (1.12, 1.7, 26), (1.25, 2.2, 29, 'easeOutQuad'), (1.6, 2.2, 29), (1.78, 1.7, 26), (L, 1.7, 26)])
    mouth(a, [(0, .9), (.4, 1.6), (.95, .9), (1.2, 2.2, 'easeOutQuad'), (1.55, 1.8), (2.05, 1.3), (2.2, 0), (2.32, 0), (2.45, 1.3), (L, .9)])
    return a


def taken(name, sgn):
    """Held (boss/GuardianScene.LEAD ticks before his soul goes). At the man beside him, shaking his head; back at Papon, and he sees it is him now: it takes him by the chest, off
    his heels, his arms flung out behind it, his jaw as far as it goes; it is out; and he drops where he stands, and hangs there."""
    go, L = 1.1, 4.4
    a = state(M(name, L, 'hold'), True, True)
    a.rot('root', [(0, [0, 40 * sgn, 0]), (.2, [0, 48 * sgn, 0], 'easeInOutSine'), (.34, [0, 38 * sgn, 0], 'easeInOutSine'), (.48, [0, 48 * sgn, 0], 'easeInOutSine'), (.84, [0, 44 * sgn, 0]),
                   (.97, [0, 0, 0], 'easeOutQuad'), (L, [0, 0, 0])], 'lin')
    shake = [(round(i * .05, 2), [4 if i < 16 else -9, 0, 2 if i % 2 else -2]) for i in range(21)]
    a.rot('torso', shake + [(go, [-6, 0, 0]), (go + .12, [-19, 0, 0], 'easeOutExpo'), (go + .3, [-15, 0, 4 * sgn]), (go + .42, [-17, 0, 0]), (go + .75, [33, 0, 4 * sgn], 'easeInQuad'),
                            (go + .95, [26, 0, 4 * sgn], 'easeOutQuad'), (go + 2.0, [29, 0, 3 * sgn], 'easeInOutSine'), (L, [27, 0, 3 * sgn])], 'lin')
    a.pos('root', [(0, [0, -.5, .6]), (go, [0, -.5, .8]), (go + .12, [0, 3.4, -1.6], 'easeOutExpo'), (go + .42, [0, 3.0, -1.4]), (go + .7, [0, 0, 0], 'easeInQuad'), (L, [0, 0, 0])], 'lin')
    for arm, g in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-78, -40 * g, 4 * g]), (.72, [-78, -40 * g, 4 * g]), (.95, [-58, 0, 34 * g], 'easeOutQuad'), (go, [-58, 0, 34 * g]), (go + .12, [38, 0, 84 * g], 'easeOutExpo'), (go + .42, [32, 0, 76 * g]),
                    (go + .8, [-22, 0, 8 * g], 'easeInOutSine'), (go + 1.0, [-14, 0, 9 * g], 'easeInOutSine'), (L, [-18, 0, 8 * g])], 'lin')
        stretch(a, arm, [(0, 1.15), (.72, 1.15), (.95, 1), (L, 1)])
    for leg, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (go, [0, 0, 0]), (go + .12, [24, 0, 9 * g], 'easeOutExpo'), (go + .42, [20, 0, 8 * g]), (go + .7, [0, 0, 0], 'easeInQuad'), (L, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (go, [1, 1, 1]), (go + .12, [.93, 1.12, .93], 'easeOutExpo'), (go + .42, [.95, 1.08, .95]), (go + .72, [1.05, .9, 1.05], 'easeInQuad'), (go + 1.0, [1, 1, 1], 'easeInOutSine'), (L, [1, 1, 1])], 'lin')
    a.rot('trumpet', [(0, [52, 0, 0])], 'lin')
    a.rot('violin', [(0, [40, 0, 0])], 'lin')
    a.pos('sombrero', [(0, [0, 0, 0]), (go, [0, 0, 0]), (go + .14, [0, 3.2, 0], 'easeOutQuad'), (go + .5, [0, 0, 0], 'easeInQuad'), (L, [0, 0, 0])], 'lin')
    brows(a, [(0, 1.7, 26), (.84, 1.7, 26), (.97, 2.4, 30, 'easeOutQuad'), (go + .42, 2.4, 22), (go + .8, .2, 10), (L, .2, 10)])
    mouth(a, [(0, 1.0), (.25, 1.6), (.45, .8), (.65, 1.5), (.84, 1.0), (.97, 2.6, 'easeOutQuad'), (go, 1.8), (go + .1, JAW + .5, 'easeOutQuad'), (go + .42, JAW), (go + .8, .8, 'easeInOutSine'), (L, .8)])
    return a


# ------------------------------------------------------------------ his death (boss/DeathScene)

def end_beat(name, key=None):
    """A beat of the last scene, seconds into its state (voice/boss2.json: beats end.*)."""
    return json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/papon/voice/boss2.json'), encoding='utf-8'))['beats'][key or 'end.' + name] / 20


def end_run():
    """3.4 s loop (the singer), only ever seen out of eyes that are going: across the sand to him, both arms out, as slow as it is to somebody who has all the time there is left."""
    a = state(M('end_run', 3.4, True), True, False)
    show(a, FLOOR, False)
    for n, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(n, [(0, [-54 * g, 0, 0]), (1.7, [54 * g, 0, 0], 'easeInOutSine'), (3.4, [-54 * g, 0, 0], 'easeInOutSine')], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (.85, [0, 3.0, 0], 'easeOutQuad'), (1.7, [0, 0, 0], 'easeInQuad'), (2.55, [0, 3.0, 0], 'easeOutQuad'), (3.4, [0, 0, 0], 'easeInQuad')], 'lin')
    a.rot('torso', [(0, [18, 0, -5]), (1.7, [18, 0, 5], 'easeInOutSine'), (3.4, [18, 0, -5], 'easeInOutSine')], 'lin')
    for n, g in (('arm_r', 1), ('arm_l', -1)):
        a.rot(n, [(0, [-104, 0, 16 * g]), (1.7, [-88, 0, 20 * g], 'easeInOutSine'), (3.4, [-104, 0, 16 * g], 'easeInOutSine')], 'lin')
        stretch(a, n, [(0, 1.3)])
    mouth(a, [(0, .8), (3.4, .8)])
    return a


KNEES, ROUND_R, ROUND_L = [0, -3, 0], [-74, -6, 6], [-62, 20, -10]


def kneels(a):
    show(a, FLOOR, False)
    a.pos('root', [(0, KNEES)], 'lin')
    for n in ('leg_r', 'leg_l'):
        a.rot(n, [(0, [78, 0, 0])], 'lin')


def sniffs(t, v=16):
    """Up through his nose, in pieces: his shoulders go with it."""
    return [(t - .1, v), (t + .06, v - 7), (t + .16, v - 4), (t + .24, v - 9), (t + .36, v - 5), (t + .9, v + 2)]


def end_stop():
    """Held (the singer, end.catch): down on his knees in front of him, and he has him; and round with him, into his arms; he shakes him: no, no (end.no). He lets go and looks at his hands (end.hands), and they are
    red; he sniffs, twice (end.sniff)."""
    at_ = lambda k: round(end_beat(k) - end_beat('catch'), 2)
    end, jefe, hands, sniff = at_('fall_end'), at_('no'), at_('hands'), at_('sniff')
    a = state(M('end_stop', end, 'hold'), True, False)
    show(a, FLOOR, False)
    a.pos('root', [(0, [0, 1.5, 0]), (.12, KNEES, 'easeInQuad')], 'lin')
    for n in ('leg_r', 'leg_l'):
        a.rot(n, [(0, [30, 0, 0]), (.12, [78, 0, 0])], 'lin')
    ks = [(0, 24), (.12, 30), (.4, 14), (jefe, 14), (jefe + .15, 20), (jefe + .4, 12), (jefe + 1.0, 12), (jefe + 1.15, 21), (jefe + 1.4, 13), (hands - .2, 16), (hands + .02, 14)] + sniffs(hands + .4, 15) + [(sniff - .3, 17)] + sniffs(sniff, 17) + [(end, 21)]
    a.rot('torso', [(t, [v, 0, 0], 'easeInOutSine') for t, v in ks], 'lin')
    for n, g, q in (('arm_r', 1, ROUND_R), ('arm_l', -1, ROUND_L)):
        up = lambda s: [-100 + s, 28 * g, 0]
        a.rot(n, [(0, [-96, 0, 14 * g]), (.14, [-84, 0, 8 * g], 'easeOutQuad'), (jefe + .15, [-88, 0, 6 * g]), (jefe + .4, [-80, 0, 10 * g]), (jefe + 1.15, [-88, 0, 6 * g]), (jefe + 1.5, [-82, 0, 8 * g]), (hands - .1, [-80, 0, 8 * g]), (hands + .02, up(0), 'lin')]
              + [(round(hands + .1 + .12 * i, 2), up(2.4 if i % 2 else -2.4)) for i in range(int((end - hands - .2) / .12))] + [(end, up(0))], 'lin')
        stretch(a, n, [(0, 1.3), (hands - .05, 1.35), (hands + .02, 1.25), (end, 1.25)])
    mouth(a, [(0, 1.6), (.4, .5), (jefe, .3), (hands, .4), (end, .4)])
    return a


def end_hold():
    """4.0 s loop (the singer): on his knees behind him, an arm round him and a hand on him; his shoulders go, in fits."""
    a = state(M('end_hold', 4.0, True), True, False)
    kneels(a)
    keys = [(0, 15), (.5, 17), (.62, 14.5), (.74, 17), (.86, 14.5), (1.0, 17), (2.0, 15), (2.6, 18), (2.72, 15.5), (2.84, 18), (2.96, 16), (3.3, 17), (4.0, 15)]
    a.rot('torso', [(t, [v, 0, 0]) for t, v in keys], 'lin')
    a.rot('arm_r', [(0, ROUND_R), (2, [-72, -6, 6]), (4, ROUND_R)]).rot('arm_l', [(0, ROUND_L), (2, [-60, 20, -10]), (4, ROUND_L)])
    stretch(a, 'arm_r', [(0, 1.45)])
    stretch(a, 'arm_l', [(0, 1.35)])
    mouth(a, [(0, .4), (.6, .9), (.9, .3), (2.7, .9), (3.1, .3), (4.0, .4)])
    return a


def end_still():
    """The same, stopped (DeathScene.still): in the middle of one of them."""
    a = state(M('end_still', 1.0, 'hold'), True, False)
    kneels(a)
    a.rot('torso', [(0, [17, 0, 0])], 'lin').rot('arm_r', [(0, ROUND_R)], 'lin').rot('arm_l', [(0, ROUND_L)], 'lin')
    stretch(a, 'arm_r', [(0, 1.45)])
    stretch(a, 'arm_l', [(0, 1.35)])
    mouth(a, [(0, .8)])
    return a


def bowed(name, length, low, down):
    a = state(M(name, length, 'hold'), True, True)
    a.rot('torso', [(0, [0, 0, 0]), (down, [low, 0, 0], 'easeInOutSine'), (length, [low, 0, 0])], 'lin')
    k = low / 42
    for n, g in (('arm_r', 1), ('arm_l', -1)):
        a.rot(n, [(0, [-30, -20 * g, 6 * g]), (down, [-30 + 20 * k, -20 * g * (1 - k), (6 + 14 * k) * g], 'easeInOutSine'), (length, [-30 + 20 * k, -20 * g * (1 - k), (6 + 14 * k) * g])], 'lin')
    for b, s in (('brow_r', 1), ('brow_l', -1)):
        a.rot(b, [(0, [0, 0, 0]), (.4, [0, 0, -10 * s])])
    mouth(a, [(0, 0)])
    return a


def end_bow():
    """2.0 s, held: down, and they stay down."""
    return bowed('end_bow', 2.0, 42, 1.0)


def end_caught():
    """0.7 s, held: half way into one, when it all stops."""
    return bowed('end_caught', .7, 25, .65)


def fits(t0, t1, base, deep, every=1.5, fast=.12):
    """[(t, lean)]: crying, from t0 to t1: a few quick heaves, a long breath in, and again; no two alike."""
    out, t, i = [(round(t0, 2), base)], t0 + .05, 0
    while t < t1 - .9:
        for k in range(3 + i % 3):
            out += [(round(t, 2), base + deep * (1 - .15 * k)), (round(t + fast, 2), base + deep * .35)]
            t += fast * 2
            if t > t1 - .3:
                break
        out.append((round(min(t1 - .05, t + .35), 2), base - deep * .7))
        t += .35 + every * (.35 + .25 * (i * 7 % 4) / 3)
        i += 1
    return out + [(round(t1, 2), base)]


FACE_R, FACE_L = [-112, -34, 0], [-112, 34, 0]          # his hands over his face


HAT_SIDE, HAT_TURN, HAT_ARM = [14.5, -15, -1], [0, 0, 82], [-6, 0, -26]          # held down at his left side, the crown of it out


def gap(a, b):
    """Blocks from one of the singer's places in his last scene to another (boss/DeathScene)."""
    x, z = -2.4, -19.9
    P = {'HOLDS': (x + 1.95, z + .75), 'BEFORE': (x + .62, z - 2.75), 'TELLS': (-4.9, -26.2), 'PLAYS': (-4.75, -21.0)}
    return math.hypot(P[a][0] - P[b][0], P[a][1] - P[b][1])


def walks(t0, t1, far):
    """On his feet, not on wheels (2026-12-25, the user: "he just slides, he needs to walk"): (root's place, its roll, [(t, the right leg's swing)]), a step to every half block of it."""
    n = max(2, round(far / .5))
    T = [round(t0 + (t1 - t0) * i / n, 3) for i in range(n + 1)]
    up, roll = [], []
    for i, (p, q) in enumerate(zip(T, T[1:])):
        up += [(p, [0, 0, 0], 'easeInQuad'), (round((p + q) / 2, 3), [0, 1.1, 0], 'easeOutQuad')]
        roll.append((round((p + q) / 2, 3), [0, 0, 3.5 if i % 2 else -3.5], 'easeInOutSine'))
    return up + [(T[-1], [0, 0, 0], 'easeInQuad')], [(T[0], [0, 0, 0])] + roll + [(T[-1], [0, 0, 0], 'easeInOutSine')], [(t, 0 if i in (0, n) else 44 if i % 2 else -44) for i, t in enumerate(T)]


def end_front():
    """Held (the singer, from end.round_): round in front of him on his knees, and he never once lets go of what he is holding in; then he does. He looks up to ask it (end.which); he is
    told, and he holds that look (end.one); his head goes down, and all of him after it (end.breaks); no, no (end.cant): his head says it as well, his hands open, one of them flat on his
    chest; somebody up there is calling (end.name), and he turns to see; all of them; back to him, and what he is told (end.fine): he nods, and wipes his face."""
    at_ = lambda k: round(end_beat(k) - end_beat('round_'), 2)
    which, one, breaks, cant, name, alls, lifts, fine, end = (at_(k) for k in ('which', 'one', 'breaks', 'cant', 'name', 'all', 'lifts', 'fine', 'stands_up'))
    a = state(M('end_front', end, 'hold'), True, False)
    show(a, FLOOR, False)
    there = 2.5
    walk = walks(.4, there, gap('HOLDS', 'BEFORE') * 1.12)
    a.pos('root', [(0, KNEES), (.4, [0, 0, 0], 'easeInOutSine')] + walk[0][1:] + [(there + .4, KNEES, 'easeInOutSine'), (end, KNEES)], 'lin')
    for n, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(n, [(0, [78, 0, 0]), (.38, [0, 0, 0], 'easeInOutSine')] + [(t, [v * g, 0, 0], 'easeInOutSine') for t, v in walk[2]] + [(there + .4, [78, 0, 0], 'easeInOutSine'), (end, [78, 0, 0])], 'lin')
    lean = [(0, 15), (.4, 20)] + fits(.6, there, 20, 3) + [(there + .4, 14)] + fits(there + .5, which - .35, 14, 2.4) + [(which, 3), (which + 2.0, 5), (one, 2), (one + 1.0, 1), (breaks - .1, 3), (breaks + .35, 34)] + fits(breaks + .5, cant - .1, 32, 6) \
        + [(cant + .15, 12), (cant + 1.4, 10), (cant + 1.8, 16), (cant + 4.8, 8), (cant + 5.5, 12), (cant + 8.2, 22)] + fits(cant + 8.4, name + .2, 24, 5) + [(name + .9, 6), (alls + 2.4, 3), (lifts - .1, 4), (lifts + .8, 6)] + fits(lifts + 1.0, fine - .1, 7, 2) \
        + [(fine + .5, 5), (fine + 1.2, 13), (fine + 1.7, 5), (fine + 2.3, 14), (fine + 2.9, 8), (end, 10)]
    lean = [q for i, q in enumerate(sorted(lean)) if i == 0 or q[0] > sorted(lean)[i - 1][0]]
    a.rot('torso', [(t, [v, 0, 0], 'easeInOutSine') for t, v in lean], 'lin')
    shake = [(cant + .1 + .17 * i, (17 if i % 2 else -17) * (1 - i / 14)) for i in range(9)]
    a.rot('root', [(0, [0, 0, 0]), (which, [0, 0, 0]), (cant - .05, [0, 0, 0])] + [(round(t, 2), [0, y, 0], 'easeInOutSine') for t, y in shake] + [(cant + 2.0, [0, 0, 0]), (name + .2, [0, 0, 0]), (name + .8, [0, 62, 0], 'easeInOutSine'), (alls - .2, [0, 62, 0]),
                    (alls + .7, [0, -40, 0], 'easeInOutSine'), (alls + 2.4, [0, -40, 0]), (alls + 3.2, [0, 0, 0], 'easeInOutSine'), (end, [0, 0, 0])], 'lin')
    for n, g, face in (('arm_r', 1, FACE_R), ('arm_l', -1, FACE_L)):
        low, out, heart = [-34, -14 * g, 8 * g], [-62, 0, 26 * g], [-78, -48 * g, 0]
        a.rot(n, [(0, [-50, 0, 8 * g]), (.5, low, 'easeInOutSine'), (which - .3, low), (which + .4, [-52, -6 * g, 8 * g], 'easeInOutSine'), (breaks, [-52, -6 * g, 8 * g]), (breaks + .4, face, 'easeInOutSine'), (cant - .1, face), (cant + .25, out, 'easeOutQuad'), (cant + 1.6, out),
                  (cant + 2.1, heart if g > 0 else low, 'easeInOutSine'), (cant + 5.2, heart if g > 0 else low), (cant + 5.7, out, 'easeInOutSine'), (cant + 8.0, out), (cant + 8.5, face, 'easeInOutSine'), (name + .3, face), (name + .9, low, 'easeInOutSine'),
                  (fine + 2.8, low), (fine + 3.2, face if g > 0 else low, 'easeInOutSine'), (fine + 3.7, [-108, -20 * g, 0] if g > 0 else low), (end, low, 'easeInOutSine')], 'lin')
        stretch(a, n, [(0, 1.15), (cant + .25, 1.25), (cant + 8.0, 1.25), (cant + 8.5, 1.15), (end, 1.15)])
    brows(a, [(0, .8, 20), (which, 1.2, 24), (one, 1.6, 24), (breaks, 1.8, 30, 'easeOutQuad'), (name, 1.8, 30), (name + .8, 2.0, 16), (lifts, 1.4, 24), (end, .8, 20)])
    mouth(a, [(0, .3), (which - .2, .3), (one + .8, .5), (breaks + .1, .5), (breaks + .3, 2.0, 'easeOutQuad'), (cant - .1, 1.6), (cant + .1, .3), (cant + 8.3, .3), (cant + 8.6, 1.8), (name + .4, 1.2), (name + .9, .6), (end, .2)])
    return a


def end_tells():
    """Held (the singer, from end.stands_up): up off his knees, an arm across his eyes, and over to the other twelve, on his feet; he looks at them (end.men): a hand up, flat: hold it together. His
    fist to his heart: what we are. And when a mariachi cries (end.sings): and it has him: his eyes shut, his chin on his chest, that hand over his face (end.shuts). A breath, all the way up;
    he sings (end.hesings). His hat off (end.bandhats). His arm up, and he counts them in with it, one, two, three, four (end.count), and they have it."""
    at_ = lambda k: round(end_beat(k) - end_beat('stands_up'), 2)
    men, sings, shuts, he, hat, count, end = (at_(k) for k in ('men', 'sings', 'shuts', 'hesings', 'bandhats', 'count', 'leaves'))
    we = men + 2.35
    a = state(M('end_tells', end, 'hold'), True, False)
    show(a, FLOOR, False)
    walk = walks(.6, men - .3, gap('BEFORE', 'TELLS'))
    a.pos('root', [(0, KNEES), (.5, [0, 0, 0], 'easeInOutSine')] + walk[0] + [(end, [0, 0, 0])], 'lin')
    a.rot('root', [(0, [0, 0, 0])] + walk[1] + [(end, [0, 0, 0])], 'lin')
    for n, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(n, [(0, [78, 0, 0]), (.5, [0, 0, 0], 'easeInOutSine')] + [(t, [v * g, 0, 0], 'easeInOutSine') for t, v in walk[2]] + [(end, [0, 0, 0])], 'lin')
    beats = [round(count + .65 + 1.3 * i, 2) for i in range(4)]
    a.rot('torso', [(t, [v, 0, z], 'easeInOutSine') for t, v, z in [(0, 10, 0), (.3, 22, 0), (.8, 8, 0), (men - .3, 5, 0), (men + .1, -5, 0), (men + 1.6, -3, 0), (we, -7, 0), (we + 1.3, -5, 0)]
                    + [(we + 1.5 + .12 * i, -3 + (1.5 if i % 2 else -1.5), 0) for i in range(max(0, int((sings - we - 1.7) / .12)))] + [(sings, 0, 0), (shuts - .15, 5, 0), (shuts + .35, 23, 0)]
                    + [q + (0,) for q in fits(shuts + .5, he - .95, 22, 5, every=.6)[1:]] + [(he - .30, -6, 0), (he, -2, 0), (he + 1.2, 2, 0), (hat, 1, 0)] + [q for t in beats for q in ((t - .2, -4, 0), (t + .06, 5, 0), (t + .5, 2, 0))] + [(end, 4, 0)]], 'lin')
    OVER, UP_, BEAT_ = FACE_R, [-168, 0, 34], [-92, 0, 26]
    a.rot('arm_r', [(0, [-30, 0, 8]), (.55, OVER, 'easeInOutSine'), (1.1, [-108, -10, 4]), (1.6, [0, 0, 9], 'easeInOutSine'), (men, [0, 0, 9]), (men + .3, [-88, 0, 20], 'easeOutQuad'), (men + 1.5, [-84, 0, 20]), (we - .1, [-60, -20, 10], 'easeInOutSine'), (we + .2, [-76, -50, 0], 'easeInQuad'),
                    (shuts - .1, [-76, -50, 0]), (shuts + .45, OVER, 'easeInOutSine'), (he - 1.0, OVER), (he - .45, [-76, -50, 0], 'easeInOutSine'), (hat, [-76, -50, 0]), (hat + .6, [0, 0, 9], 'easeInOutSine'), (count - .1, [0, 0, 9])]
          + [q for t in beats for q in ((round(t - .22, 2), UP_, 'easeInOutSine'), (round(t + .06, 2), BEAT_, 'easeInQuad'), (round(t + .4, 2), [-104, 0, 27], 'easeOutQuad'))] + [(round(beats[-1] + 1.0, 2), [-110, 0, 30], 'easeInOutSine'), (end, [0, 0, 9], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-30, 0, -8]), (.6, [0, 0, -9], 'easeInOutSine'), (hat + .4, [0, 0, -9]), (hat + .75, [-10, 0, -150], 'easeOutQuad'), (hat + 1.4, HAT_ARM, 'easeInOutSine'), (end, HAT_ARM)], 'lin')
    a.pos('sombrero', [(0, [0, 0, 0]), (hat + .75, [0, 0, 0]), (hat + 1.0, [4, 4, 0], 'easeOutQuad'), (hat + 1.45, HAT_SIDE, 'easeInOutSine'), (end, HAT_SIDE)], 'lin')
    a.rot('sombrero', [(0, [0, 0, 0]), (hat + .75, [0, 0, 0]), (hat + 1.0, [0, 0, 12]), (hat + 1.45, HAT_TURN, 'easeInOutSine'), (end, HAT_TURN)], 'lin')
    a.scale('eyelids', [(0, HIDDEN), (shuts - .02, HIDDEN), (shuts + .10, SHOWN), (he - .40, SHOWN), (he - .28, HIDDEN), (end, HIDDEN)], 'lin')
    stretch(a, 'arm_r', [(0, 1.1), (men + .3, 1.3), (we - .1, 1.2), (hat + .6, 1.1), (count, 1.1), (count + .3, 1.35), (end - 1.0, 1.35), (end, 1.1)])
    stretch(a, 'arm_l', [(0, 1.1), (end, 1.1)])
    brows(a, [(0, 1.4, 24), (men, .2, 4, 'easeInOutSine'), (we + 1.4, .4, 10), (sings, 1.2, 22, 'easeInOutSine'), (shuts + .2, 1.9, 32, 'easeInOutSine'), (he - .5, 1.6, 28), (he, .5, 12, 'easeInOutSine'), (end, .8, 18)])
    mouth(a, [(0, .4), (men - .1, .1), (shuts, .1), (shuts + .35, 1.5, 'easeInOutSine'), (shuts + 1.0, .5), (shuts + 1.5, 1.6, 'easeInOutSine'), (he - .9, .7), (he - .5, .2, 'easeInOutSine'), (end, .1)])
    a.sound(hat + .75, 'cloth')
    return a


def end_cry(k):
    """The other twelve, and nobody is holding anything in: a, his face in his hands, folded up over them; b, his head back and his mouth wide open, like a boy; c, round to the man beside him and
    down on his shoulder, beating his own chest. 5.2 to 6.4 s loops, none of them together."""
    L = {'a': 5.2, 'b': 6.4, 'c': 5.8}[k]
    a = state(M('end_cry_' + k, L, True), True, True)
    ks = fits(0, L, *{'a': (24, 6), 'b': (-13, 5), 'c': (17, 5)}[k], every=1.1)
    a.rot('torso', [(t, [v, 0, {'a': 1.5, 'b': 4, 'c': -7}[k] * math.sin(2 * math.pi * t / L)], 'easeInOutSine') for t, v in ks], 'lin')
    a.pos('root', [(t, [0, (v - ks[0][1]) * -.07, 0], 'easeInOutSine') for t, v in ks], 'lin')
    if k == 'c':
        a.rot('root', [(0, [0, 38, 0]), (L / 2, [0, 46, 0], 'easeInOutSine'), (L, [0, 38, 0], 'easeInOutSine')], 'lin')
    if k == 'a':
        a.rot('arm_r', [(0, FACE_R)], 'lin').rot('arm_l', [(0, FACE_L)], 'lin')
    elif k == 'b':
        a.rot('arm_r', [(0, [-14, 0, 20]), (L * .3, [-30, 0, 34], 'easeInOutSine'), (L * .55, [-14, 0, 20], 'easeInOutSine'), (L * .68, FACE_R, 'easeInOutSine'), (L * .82, [-108, -12, 4]), (L, [-14, 0, 20], 'easeInOutSine')], 'lin')
        a.rot('arm_l', [(0, [-14, 0, -20]), (L * .3, [-30, 0, -34], 'easeInOutSine'), (L * .55, [-14, 0, -20], 'easeInOutSine'), (L, [-14, 0, -20])], 'lin')
    else:
        a.rot('arm_r', [(0, [-70, -44, 0])] + [q for i in range(4) for q in ((round(.7 + .55 * i, 2), [-54, -20, 14], 'easeInOutSine'), (round(.9 + .55 * i, 2), [-72, -46, 0], 'easeInQuad'))] + [(L, [-70, -44, 0])], 'lin')
        a.rot('arm_l', [(0, [-60, 10, -14])], 'lin')
    for n in ('arm_r', 'arm_l'):
        stretch(a, n, [(0, 1.1)])
    a.rot('trumpet', [(0, [58, 0, 0])], 'lin')
    a.rot('violin', [(0, [40, 0, 0])], 'lin')
    brows(a, [(t, 1.4 + (.6 if i % 2 else 0), 28) for i, (t, _) in enumerate(ks)])
    wide = {'a': .9, 'b': 2.6, 'c': 1.5}[k]
    mouth(a, [(t, wide * (1 if v > ks[0][1] else .45), 'easeInOutSine') for t, v in ks])
    return a


def end_play():
    """The singer, from when the band has the song to the end of it (client/MariachiModel sings it: no guitar, only his voice): to him, on his feet, his hat at his side; down on his
    knees beside him, the hat on the sand; a hand on his shoulder, and the other on his own heart. He listens to his own men, and it gets into his breath. He looks up to sing (end.word);
    and there is nobody under that hand (end.alone)."""
    at_ = lambda k: round(end_beat(k) - end_beat('leaves'), 2)
    down, warm, word, faces, alone, end = (at_(k) for k in ('kneels', 'warm', 'word', 'faces', 'alone', 'farewell_end'))
    a = state(M('end_play', end, 'hold'), True, False)
    show(a, FLOOR, False)
    walk = walks(.4, down - .4, gap('TELLS', 'PLAYS'))
    a.pos('root', [(0, [0, 0, 0])] + walk[0] + [(down, KNEES, 'easeInOutSine'), (end, KNEES)], 'lin')
    a.rot('root', [(0, [0, 0, 0])] + walk[1] + [(end, [0, 0, 0])], 'lin')
    for n, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(n, [(0, [0, 0, 0])] + [(t, [v * g, 0, 0], 'easeInOutSine') for t, v in walk[2]] + [(down, [78, 0, 0], 'easeInOutSine'), (end, [78, 0, 0])], 'lin')
    set_, ON_HIM, HEART = down + .7, [-88, 34, 26], [-78, 50, 0]
    a.rot('arm_r', [(0, [0, 0, 9])] + [(t, [-.45 * v, 0, 9], 'easeInOutSine') for t, v in walk[2]] + [(down, [-20, 0, 12], 'easeInOutSine'), (down + .3, [-20, 0, 12]), (down + 1.2, ON_HIM, 'easeInOutSine'), (warm, ON_HIM), (faces + 1.0, ON_HIM), (alone - .4, [-70, 20, 20], 'easeInOutSine'),
                    (alone + 1.2, [-30, 0, 10], 'easeInOutSine'), (end, [-30, 0, 10])], 'lin')
    a.rot('arm_l', [(0, HAT_ARM), (down, HAT_ARM), (set_, [-26, 0, -24], 'easeInOutSine'), (set_ + .15, [-26, 0, -24]), (set_ + 1.1, HEART, 'easeInOutSine'), (end, HEART)], 'lin')
    stretch(a, 'arm_r', [(0, 1), (down + .3, 1), (down + 1.2, 1.35), (faces + 1.0, 1.35), (alone, 1.1), (end, 1.1)])
    stretch(a, 'arm_l', [(0, 1), (set_, 1.05), (end, 1.15)])
    # (in his hand, and then it is the one on the sand)
    a.pos('sombrero', [(0, HAT_SIDE), (down, HAT_SIDE), (set_, [14.5, -17, -2], 'easeInOutSine'), (end, [14.5, -17, -2])], 'lin')
    a.rot('sombrero', [(0, HAT_TURN), (down, HAT_TURN), (set_ - .1, [0, 0, 34], 'easeInOutSine'), (set_, [0, 0, 0], 'easeInQuad'), (end, [0, 0, 0])], 'lin')
    a.scale('sombrero', [(0, SHOWN), (set_ + .04, SHOWN), (set_ + .05, HIDDEN), (end, HIDDEN)], 'lin')
    a.scale('sombrero_floor', [(0, HIDDEN), (set_ + .04, HIDDEN), (set_ + .05, SHOWN), (end, SHOWN)], 'lin')
    a.pos('sombrero_floor', [(0, [0, 3, 0])], 'lin')
    ks = [(0, 4), (.6, 9), (down - .4, 9), (down, 16), (set_, 19), (set_ + 1.2, 11)] + fits(set_ + 1.4, warm - .5, 12, 2.6, every=2.6) + [(warm + .8, 3), (warm + 3.0, 5), (warm + 5.0, 13), (word - 2.0, 13)]
    a.rot('torso', [(round(t, 2), [v, 0, 0 if t < down else 2 if i % 2 else -1], 'easeInOutSine') for i, (t, v) in enumerate(ks)] + [(word - .5, [2, 0, 0], 'easeInOutSine'), (word + .2, [-9, 0, 0], 'easeInOutSine')]
          + [(t, [-7 if i % 2 else -4, 0, 3 if i % 2 else -3], 'easeInOutSine') for i, t in enumerate(np_range(word + 2.7, alone - 1.5, 2.5))] + [(alone + 1.0, [10, 0, 0], 'easeInOutSine')]
          + [(t, [9 if i % 2 else 12, 0, 2 if i % 2 else -2], 'easeInOutSine') for i, t in enumerate(np_range(alone + 3.5, end - .5, 2.5))], 'lin')
    brows(a, [(0, .8, 18), (down, 1.2, 26), (warm, 1.6, 26), (word, 1.4, 28), (alone, 1.8, 30), (end, 1.4, 28)])
    mouth(a, [(0, 0)])
    return a


def np_range(a, b, step):
    out = []
    while a < b:
        out.append(round(a, 2))
        a += step
    return out


def end_bare():
    """1.5 s, held: the hat comes off and down to his right side, in that hand; what he plays hangs in the other (client/BandHands), or it is over his heart; his head
    goes down. (Not in front of him: a brim that wide is all of his face.)"""
    a = state(M('end_bare', 1.5, 'hold'), True, True)
    a.pos('sombrero', [(0, [0, 0, 0]), (.35, [-4, 4, 0], 'easeOutQuad'), (.9, [-14.5, -15, -1], 'easeInOutSine'), (1.5, [-14.5, -15, -1])], 'lin')
    a.rot('sombrero', [(0, [0, 0, 0]), (.35, [0, 0, -12]), (.9, [0, 0, -82], 'easeInOutSine'), (1.5, [0, 0, -82])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 8]), (.3, [-10, 0, 150], 'easeOutQuad'), (.9, [-6, 0, 26], 'easeInOutSine'), (1.5, [-6, 0, 26])], 'lin')
    a.rot('arm_l', [(0, [0, 0, -8]), (.4, [-20, 0, -14]), (1.0, [-84, 38, 0], 'easeInOutSine'), (1.5, [-84, 38, 0])], 'lin')
    a.pos('trumpet', [(0, [0, 0, 0]), (.4, [11.5, -5, 2], 'easeInOutSine'), (1.5, [11.5, -5, 2])], 'lin')
    a.rot('trumpet', [(0, [0, 0, 0]), (.4, [66, 0, 0], 'easeInOutSine'), (1.5, [66, 0, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (.8, [2, 0, 0]), (1.5, [13, 0, 0], 'easeInOutSine')], 'lin')
    show(a, HELD, False)
    mouth(a, [(0, 0)])
    a.sound(.3, 'cloth')
    return a


def catch():
    """1.5 s (the singer). The requinto comes spinning back at him: hands up, a fumble (it bounces off his
    palms, 0.1-0.5, the prop entity is it), a lunge, and he has it hugged to his chest (0.7); a relieved breath
    and into his playing position."""
    a = state(M('catch', 1.5, 'hold'), True, True, shades=True)
    a.rot('arm_r', [(0, [-150, -20, 20]), (0.15, [-120, -30, 30], 'easeOutQuad'), (0.3, [-160, 0, 10]), (0.45, [-100, -40, 30]),
                    (0.7, [-80, -50, 0], 'easeOutQuad'), (1.1, [-80, -50, 0]), (1.4, REQ['strum']['rot'], 'easeInOutSine'), (1.5, REQ['strum']['rot'])], 'lin')
    a.rot('arm_l', [(0, [-150, 20, -20]), (0.15, [-170, 10, -10], 'easeOutQuad'), (0.3, [-110, 30, -30]), (0.45, [-150, 20, -10]),
                    (0.7, [-80, 50, 0], 'easeOutQuad'), (1.1, [-80, 50, 0]), (1.4, REQ['low']['rot'], 'easeInOutSine'), (1.5, REQ['low']['rot'])], 'lin')
    stretch(a, 'arm_r', [(0, 1.3), (0.7, 1.2), (1.1, 1.2), (1.4, REQ['strum']['k']), (1.5, REQ['strum']['k'])])
    stretch(a, 'arm_l', [(0, 1.3), (0.7, 1.2), (1.1, 1.2), (1.4, REQ['low']['k']), (1.5, REQ['low']['k'])])
    a.pos('root', [(0, [0, 0, 0]), (0.5, [0, 0, -1.2], 'easeOutQuad'), (0.7, [0, -0.8, -1.2]), (1.1, [0, 0, 0], 'easeInOutSine'), (1.5, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [-10, 0, 0]), (0.3, [-14, 0, 6]), (0.5, [18, 0, -4], 'easeOutQuad'), (0.7, [24, 0, 0]), (0.9, [10, 0, 0]),
                    (1.1, [-6, 0, 0], 'easeInOutSine'), (1.5, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.9, [1, 1, 1]), (1.0, [1.04, 1.05, 1.04]), (1.3, [1, 0.97, 1]), (1.5, [1, 1, 1])], 'lin')
    mouth(a, [(0, 1.6), (0.3, 2.2), (0.7, 0.4), (1.0, 1.0), (1.3, 0), (1.5, 0)])
    a.sound(0.15, 'bump').sound(0.4, 'bump').sound(0.7, 'strum').sound(1.0, 'sigh')
    return a


def scramble(kind):
    """1.9 s, held (BandState.SCRAMBLE; everybody but the singer). "GO!!!": off the ground with it, into the man beside him and back; the hat clapped straight on his head, a tug at his jacket; and up
    straight, as if he had never been anything else. His left hand keeps what he plays (client/BandHands), the right does the rest."""
    L, g = 1.9, 1 if kind in ('guitar', 'trumpet') else -1
    a = state(M('scramble_' + kind, L, 'hold'), True, True)
    rest = {'guitar': GUITAR_R, 'violin': [-20, -20, 6], 'trumpet': [-30, -20, 6], 'coro': [-30, -10, 10]}[kind]
    left = {'guitar': GUITAR_L, 'violin': [-40, 10, -16], 'trumpet': [-30, 20, -6], 'coro': CORO['down']['rot']}[kind]
    a.pos('root', [(0, [0, 0, 0]), (.1, [0, 2.2, .6], 'easeOutQuad'), (.22, [0, 0, .6], 'easeInQuad'), (.36, [2.6 * g, .7, .3], 'easeOutQuad'), (.46, [3.0 * g, 0, 0]), (.6, [-1.6 * g, .7, 0], 'easeInOutSine'), (.72, [-1.8 * g, 0, 0]), (.86, [0, .5, 0]),
                   (.96, [0, 0, 0]), (1.32, [0, 0, 0]), (1.42, [0, .9, 0], 'easeOutQuad'), (1.52, [0, 0, 0], 'easeInQuad'), (L, [0, 0, 0])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (.22, [0, 0, 0]), (.4, [0, -26 * g, 0], 'easeOutQuad'), (.66, [0, 22 * g, 0], 'easeInOutSine'), (.92, [0, 0, 0], 'easeInOutSine'), (L, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [6, 0, 0]), (.1, [-13, 0, 0], 'easeOutQuad'), (.36, [7, 0, -7 * g]), (.6, [7, 0, 7 * g]), (.92, [9, 0, 0], 'easeInOutSine'), (1.3, [11, 0, 0]), (1.46, [-6, 0, 0], 'easeOutQuad'), (1.65, [-2, 0, 0], 'easeInOutSine'), (L, [-2, 0, 0])], 'lin')
    a.scale('body', [(0, [1, .97, 1]), (.1, [.93, 1.1, .93], 'easeOutQuad'), (.24, [1.05, .94, 1.05]), (.5, [1, 1, 1]), (1.3, [1.03, .95, 1.03], 'easeInOutSine'), (1.46, [.97, 1.05, .97], 'easeOutQuad'), (1.65, [1, 1, 1]), (L, [1, 1, 1])], 'lin')
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (.22, [0, 0, 0]), (.34, [-24 * s, 0, 6 * s]), (.46, [22 * s, 0, 0]), (.6, [-22 * s, 0, 0]), (.72, [18 * s, 0, 4 * s]), (.86, [-10 * s, 0, 0]), (.96, [0, 0, 0]), (L, [0, 0, 0])], 'lin')
    a.pos('sombrero', [(0, [0, 0, 0]), (.13, [0, 5.5, 0], 'easeOutQuad'), (.3, [0, .6, 0], 'easeInQuad'), (.86, [0, .6, 0]), (.96, [0, 0, 0], 'easeInQuad'), (L, [0, 0, 0])], 'lin')
    a.rot('sombrero', [(0, [-3, 0, 5 * g]), (.13, [-12, 0, 8 * g]), (.3, [-6, 0, 15 * g]), (.6, [-6, 0, 17 * g]), (.86, [-4, 0, 12 * g]), (.96, [0, 0, 0], 'easeOutBack'), (L, [0, 0, 0])], 'lin')
    # (the hat; his jacket; what he plays)
    hands(a, 'r', [(0, ([-60, -30, 8], 1.1)), (.12, ([-70, 0, 50], 1.1), 'easeOutQuad'), (.55, ([-60, -10, 40], 1.1)), (.86, [-14, 27, -4], 'easeInOutSine'), (.96, [-13, 24.6, -4], 'easeInQuad'), (1.06, [-13, 24.6, -4]),
                   (1.24, [-6, 8, -11], 'easeInOutSine'), (1.34, [-6, 5.5, -11], 'easeInQuad'), (1.56, (rest, 1.2), 'easeOutQuad'), (L, (rest, 1.2))])
    a.rot('arm_l', [(0, [-60, 30, -8]), (.12, [-50, 10, -30], 'easeOutQuad'), (.6, [-50, 10, -24]), (1.3, left, 'easeInOutSine'), (L, left)], 'lin')
    stretch(a, 'arm_l', [(0, 1.1), (L, 1.2)])
    if kind in ('violin', 'trumpet'):
        a.rot(kind, [(0, [40 if kind == 'violin' else 50, 0, 0])], 'lin')
    brows(a, [(0, 1.5, 16), (.12, 1.9, 18, 'easeOutQuad'), (1.0, 1.3, 12), (1.46, .4, 0, 'easeOutQuad'), (L, .2, -4)])
    mouth(a, [(0, 1.0), (.1, 2.6, 'easeOutQuad'), (.5, 1.4), (.9, 1.8), (1.1, .5), (1.4, .9), (1.6, 0), (L, 0)])
    a.sound(.05, 'gasp').sound(.94, 'cloth')
    return a


def scramble_singer():
    """The singer's (BandState.SCRAMBLE), on the scene's beats: off the ground; his hat straight, the requinto hitched up; a hand into his jacket; the glasses flicked open and on (go.shades, close on him),
    a finger to the bridge of them; and he is somebody else: his chin up, his hand down on the strings for the first note (go.end)."""
    v = json.load(open(os.path.join(ROOT, 'src/main/resources/assets/papon/voice/boss2.json'), encoding='utf-8'))['beats']
    t0 = v['go.go'] + 5
    L, sh = round((v['go.end'] - t0) / 20, 2), (v['go.shades'] - t0) / 20
    on, up = sh + .5, sh + .72                             # they are on; pushed up
    a = state(M('scramble_singer', L, 'hold'), True, True, shades=True)
    a.pos('root', [(0, [0, -.5, 1.4]), (.1, [0, 1.8, .8], 'easeOutQuad'), (.22, [0, 0, .3], 'easeInQuad'), (.5, [0, 0, 0], 'easeInOutSine'), (sh - .3, [0, 0, 0]), (sh - .2, [0, .8, 0], 'easeOutQuad'), (sh - .1, [0, 0, 0], 'easeInQuad'), (L, [0, 0, 0])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (.3, [0, 0, 0]), (.5, [0, 30, 0], 'easeOutQuad'), (.72, [0, -24, 0], 'easeInOutSine'), (.98, [0, 0, 0], 'easeInOutSine'), (L, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [-9, 0, 0]), (.1, [-13, 0, 0], 'easeOutQuad'), (.5, [4, 0, 3]), (.95, [7, 0, -2], 'easeInOutSine'), (sh - .1, [6, 0, 0]), (on - .12, [11, 0, 0], 'easeInOutSine'), (on + .06, [3, 0, 0], 'easeOutQuad'), (up, [-6, 0, 0], 'easeOutQuad'), (L - .3, [-7, 0, 3], 'easeInOutSine'), (L, [-1, 0, 0], 'easeInQuad')], 'lin')
    a.scale('body', [(0, [1.03, .91, 1.03]), (.1, [.94, 1.09, .94], 'easeOutQuad'), (.26, [1.03, .96, 1.03]), (.5, [1, 1, 1]), (up, [1, 1, 1]), (L - .3, [1.03, 1.04, 1.03], 'easeInOutSine'), (L, [1, 1, 1], 'easeInQuad')], 'lin')
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (.4, [0, 0, 0]), (.52, [-16 * s, 0, 0]), (.64, [14 * s, 0, 0]), (.78, [-12 * s, 0, 0]), (.92, [0, 0, 0]), (L, [0, 0, 0])], 'lin')
    a.pos('sombrero', [(0, [0, 0, 0]), (.13, [0, 4.5, 0], 'easeOutQuad'), (.3, [0, .5, 0], 'easeInQuad'), (.78, [0, .5, 0]), (.88, [0, 0, 0], 'easeInQuad'), (L, [0, 0, 0])], 'lin')
    a.rot('sombrero', [(0, [-4, 0, 9]), (.13, [-10, 0, 6]), (.3, [-5, 0, 13]), (.78, [-4, 0, 10]), (.88, [0, 0, 0], 'easeOutBack'), (L, [0, 0, 0])], 'lin')
    strum = REQ['strum']['rot'], REQ['strum']['k']
    hands(a, 'r', [(0, ([-104, -46, 0], 1.15)), (.12, ([-70, 0, 46], 1.1), 'easeOutQuad'), (.5, ([-60, -6, 34], 1.1)), (.78, [-14, 27, -4], 'easeInOutSine'), (.88, [-13, 24.6, -4], 'easeInQuad'), (1.0, [-13, 24.6, -4]),
                   (sh - .15, [-4, 8, -10.5], 'easeInOutSine'), (sh + .06, [-4, 8, -10.5]), (sh + .26, [-13, 14, -13], 'easeOutQuad'), (on, [-9.5, 19.5, -11.5], 'easeInOutSine'), (on + .08, [-9.5, 19.5, -11.5]), (up - .08, [-3, 15.5, -13.5], 'easeInOutSine'), (up, [-1.5, 17.5, -11.5], 'easeOutQuad'),
                   (up + .12, [-1.5, 17.5, -11.5]), (L - .16, ([strum[0][0] - 26, strum[0][1] + 8, strum[0][2]], strum[1]), 'easeInOutSine'), (L, strum, 'easeInQuad')])
    a.rot('arm_l', [(0, [-104, 46, 0]), (.12, [-60, 10, -34], 'easeOutQuad'), (.95, REQ['low']['rot'], 'easeInOutSine'), (L, REQ['low']['rot'])], 'lin')
    stretch(a, 'arm_l', [(0, 1.15), (.95, REQ['low']['k']), (L, REQ['low']['k'])])
    # (out of his jacket in his fist, swung open, and home)
    a.scale('shades', [(0, HIDDEN), (sh + .08 - EPS, HIDDEN), (sh + .08, [.8, .8, .8]), (sh + .26, SHOWN), (L, SHOWN)], 'lin')
    a.pos('shades', [(0, [-1, -10, -3]), (sh + .08, [-1, -10, -3]), (sh + .26, [-4, -4.5, -5.5], 'easeOutQuad'), (on, [0, -.6, -.4], 'easeInOutSine'), (up - .08, [0, -.9, -.3]), (up, [0, 0, 0], 'easeOutQuad'), (L, [0, 0, 0])], 'lin')
    a.rot('shades', [(0, [0, 0, 60]), (sh + .08, [0, 0, 60]), (sh + .26, [20, -20, 24], 'easeOutQuad'), (on, [4, 0, 0], 'easeInOutSine'), (up, [0, 0, 0]), (L, [0, 0, 0])], 'lin')
    brows(a, [(0, 1.5, 18), (.12, 1.9, 18, 'easeOutQuad'), (sh, 1.4, 14), (on, .8, 6), (up, -.3, -6, 'easeOutQuad'), (L, -.4, -7)])
    mouth(a, [(0, .8), (.1, 2.6, 'easeOutQuad'), (.5, 1.5), (.8, .8), (1.0, 1.6), (sh, .9), (on, .4), (up, 0), (L - .35, 0), (L - .15, 1.0, 'easeOutQuad'), (L, .4)])
    a.sound(.05, 'gasp').sound(.86, 'cloth').sound(sh + .06, 'pick').sound(on, 'tie')
    return a


def nervous(name, sgn):
    """2.4 s loop. The requinto is back and the boss has his back to them: nobody knows who goes first. Each
    looks at the man beside him, then the other side, back again (sgn: which way first), a gulp, a shrug of
    the instrument, brows up; no one plays."""
    a = state(M(name, 2.4, True), True, True)
    look = [(0, [0, 0, 0]), (0.25, [0, 38 * sgn, 0], 'easeOutQuad'), (0.85, [0, 38 * sgn, 0]), (1.1, [0, -34 * sgn, 0], 'easeOutQuad'),
            (1.7, [0, -34 * sgn, 0]), (2.0, [0, 0, 0], 'easeInOutSine'), (2.4, [0, 0, 0])]
    a.rot('root', look, 'lin')
    a.rot('torso', [(0, [4, 0, 0]), (1.0, [6, 0, 3 * sgn]), (2.0, [4, 0, -3 * sgn]), (2.4, [4, 0, 0])])
    a.rot('arm_r', [(0, [-40, -20, 8]), (2.0, [-40, -20, 8]), (2.15, [-52, -20, 18], 'easeOutQuad'), (2.4, [-40, -20, 8])], 'lin')
    a.rot('arm_l', [(0, [-40, 20, -8]), (2.0, [-40, 20, -8]), (2.15, [-52, 20, -18], 'easeOutQuad'), (2.4, [-40, 20, -8])], 'lin')
    stretch(a, 'arm_r', [(0, 1.15)])
    stretch(a, 'arm_l', [(0, 1.15)])
    a.pos('root', [(0, [0, 0, 0]), (2.0, [0, 0, 0]), (2.15, [0, 0.6, 0], 'easeOutQuad'), (2.4, [0, 0, 0])], 'lin')
    for b, s_ in (('brow_r', 1), ('brow_l', -1)):
        a.pos(b, [(0, [0, 1.0, 0])], 'lin')
        a.rot(b, [(0, [0, 0, -12 * s_])], 'lin')
    mouth(a, [(0, 0.2), (1.5, 0.2), (1.6, 0.8), (1.75, 0.1), (2.4, 0.2)])
    a.sound(1.6, 'gulp')
    return a


def quake():
    """6.0 s, held (the singer; BossState.P3_GO). The POTATO GOD turns round, and it is him he is looking at. Off the ground with it, his hat after him, down crooked;
    both fists up under his chin; his knees go, all of him goes; a gulp (1.0); a look at the others, who are no help (1.7); back up at him, and smaller."""
    L = 6.0
    a = state(M('quake', L, 'hold'), True, True, shades=False)
    n = int((L - .3) / .05)
    lean = lambda t: -6 if t < 1.7 else -2 if t < 2.4 else -9
    a.rot('torso', [(0, [4, 0, 0]), (.1, [-15, 0, 0], 'easeOutQuad')] + [(round(.3 + i * .05, 2), [lean(.3 + i * .05), 0, 2.4 if i % 2 else -2.4]) for i in range(n + 1)], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (.1, [0, 1.6, 1.0], 'easeOutQuad'), (.24, [0, 0, 1.4], 'easeInQuad')] + [(round(.3 + i * .05, 2), [.28 if i % 2 else -.28, -.5, 1.4]) for i in range(n + 1)], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (1.65, [0, 0, 0]), (1.8, [0, 34, 0], 'easeOutQuad'), (2.2, [0, 34, 0]), (2.4, [0, 0, 0], 'easeInOutSine'), (L, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (.1, [.96, 1.07, .96], 'easeOutQuad'), (.3, [1.02, .94, 1.02], 'easeInOutSine'), (2.6, [1.02, .94, 1.02]), (3.2, [1.03, .91, 1.03], 'easeInOutSine'), (L, [1.03, .91, 1.03])], 'lin')
    for leg, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (.3, [0, 0, 0])] + [(round(.4 + i * .1, 2), [0, 0, (-9 if i % 2 else 5) * g]) for i in range(int((L - .4) / .1) + 1)], 'lin')
    for arm, g in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-40, -20 * g, 8 * g]), (.1, [-62, 0, 48 * g], 'easeOutQuad'), (.35, [-104, -46 * g, 0], 'easeInOutSine'), (L, [-104, -46 * g, 0])], 'lin')
        stretch(a, arm, [(0, 1.15), (L, 1.15)])
    a.pos('sombrero', [(0, [0, 0, 0]), (.14, [0, 4.5, 0], 'easeOutQuad'), (.34, [0, 0, 0], 'easeInQuad'), (L, [0, 0, 0])], 'lin')
    a.rot('sombrero', [(0, [0, 0, 0]), (.14, [-8, 0, 4]), (.34, [-4, 0, 9], 'easeInQuad')] + [(round(.4 + i * .1, 2), [-4, 0, 10.5 if i % 2 else 8]) for i in range(int((L - .4) / .1) + 1)], 'lin')
    for b, s_ in (('brow_r', 1), ('brow_l', -1)):
        a.pos(b, [(0, [0, 1.0, 0]), (.1, [0, 1.7, 0]), (L, [0, 1.5, 0])], 'lin')
        a.rot(b, [(0, [0, 0, -12 * s_]), (.3, [0, 0, -18 * s_]), (L, [0, 0, -18 * s_])], 'lin')
    mouth(a, [(0, .2), (.1, 2.6, 'easeOutQuad'), (.5, 1.2)] + [(round(.55 + i * .1, 2), 1.3 if i % 2 else .8) for i in range(4)] + [(1.0, 0), (1.15, 0), (1.3, 1.0)] + [(round(1.4 + i * .1, 2), 1.3 if i % 2 else .7) for i in range(int((L - 1.4) / .1) + 1)])
    a.sound(.05, 'gasp').sound(1.0, 'gulp')
    return a


# ===================================================================== phase four

JAW = 3.3            # the jaw on the floor: how far the lower lip drops (px)
LIMP_R, LIMP_L = [6, 0, 7], [6, 0, -7]


def brows(a, keys):
    """keys: [(t, lift px, tilt deg)]: both brows up, the tilt raising their inner ends (worry, wonder)."""
    for b, s_ in (('brow_r', 1), ('brow_l', -1)):
        a.pos(b, [(t, [0, up, 0]) + tuple(r) for t, up, tilt, *r in keys])
        a.rot(b, [(t, [0, 0, -tilt * s_]) + tuple(r) for t, up, tilt, *r in keys])


def jaw_drop():
    """0.6 s (into shocked_a / shocked_b). The scar has opened again: a jolt back on his heels, the brows shoot up and
    the jaw drops (a little bounce at the bottom), the arms falling to his sides, instrument forgotten on its strap."""
    a = state(M('jaw_drop', 0.6, 'hold'), True, True)
    a.pos('root', [(0, [0, 0, 0]), (0.12, [0, 0.5, 0.8], 'easeOutQuad'), (0.35, [0, 0, 0.6], 'easeInOutSine'), (0.6, [0, 0, 0.6])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.12, [-12, 0, 0], 'easeOutQuad'), (0.4, [-7, 0, 0], 'easeInOutSine'), (0.6, [-7, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.1, [0.93, 1.09, 0.93], 'easeOutQuad'), (0.3, [1.02, 0.98, 1.02]), (0.45, [1, 1, 1]), (0.6, [1, 1, 1])], 'lin')
    a.rot('arm_r', [(0, [-30, -20, 6]), (0.15, [-20, 0, 24], 'easeOutQuad'), (0.45, LIMP_R, 'easeInOutSine'), (0.6, LIMP_R)], 'lin')
    a.rot('arm_l', [(0, [-30, 20, -6]), (0.15, [-20, 0, -24], 'easeOutQuad'), (0.45, LIMP_L, 'easeInOutSine'), (0.6, LIMP_L)], 'lin')
    stretch(a, 'arm_r', [(0, 1.0), (0.6, 1.0)])
    stretch(a, 'arm_l', [(0, 1.0), (0.6, 1.0)])
    a.rot('trumpet', [(0, [52, 0, 0])], 'lin')
    a.rot('violin', [(0, [40, 0, 0])], 'lin')
    brows(a, [(0, 0, 0), (0.08, 1.7, 8, 'easeOutQuad'), (0.6, 1.5, 8)])
    mouth(a, [(0, 0), (0.18, JAW + 0.5, 'easeOutQuad'), (0.3, JAW - 0.3, 'easeInOutSine'), (0.42, JAW), (0.6, JAW)])
    return a


def tale_beat(name):
    """A beat of scene 5, ticks into its state (voice/boss2.json: beats p4.*)."""
    return json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/papon/voice/boss2.json'), encoding='utf-8'))['beats']['p4.' + name]


def agape():
    """Held (the singer; BossState.P4_FALL, p4.jaw - 8 ticks). He cannot believe it. Nothing of him moves but his face: his jaw goes, and goes again, past where a jaw goes; his
    shades slip a notch down his nose (p4.slide), another, hang off the end of it; and off (p4.off), end over end, onto the boards (p4.tink). His eyes were that wide the
    whole time. A blink. The jaw stays where it is."""
    t0 = tale_beat('jaw') - 8
    jaw, slide, off, tink = (round((tale_beat(n) - t0) / 20, 2) for n in ('jaw', 'slide', 'off', 'tink'))
    L = round(tink + 2.6, 2)
    a = state(M('agape', L, 'hold'), True, True)
    a.pos('root', [(0, [0, 0, .6]), (L, [0, 0, .6])], 'lin')
    a.rot('torso', [(0, [-7, 0, 0]), (jaw, [-7, 0, 0]), (jaw + .2, [-2, 0, 0], 'easeOutQuad'), (off, [2, 0, 0], 'easeInOutSine'), (L, [2, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (jaw, [1, 1, 1]), (jaw + .14, [.97, 1.05, .97], 'easeOutQuad'), (jaw + .4, [1, 1, 1], 'easeInOutSine'), (L, [1, 1, 1])], 'lin')
    for arm, limp in (('arm_r', LIMP_R), ('arm_l', LIMP_L)):
        a.rot(arm, [(0, limp)], 'lin')
        stretch(a, arm, [(0, 1.0)])
    a.rot('trumpet', [(0, [52, 0, 0])], 'lin')
    a.rot('violin', [(0, [40, 0, 0])], 'lin')
    a.pos('sombrero', [(0, [0, 0, 0]), (jaw, [0, 0, 0]), (jaw + .1, [0, 1.6, 0], 'easeOutQuad'), (jaw + .24, [0, 0, 0], 'easeInQuad'), (L, [0, 0, 0])], 'lin')
    brows(a, [(0, .8, 4), (jaw, .8, 4), (jaw + .12, 1.9, 10, 'easeOutQuad'), (off + .1, 1.9, 10), (off + .25, 2.3, 13, 'easeOutQuad'), (L, 2.3, 13)])
    mouth(a, [(0, 1.0), (jaw - .05, 1.0), (jaw + .15, JAW + .5, 'easeOutQuad'), (jaw + .3, JAW - .2), (jaw + .45, JAW), (slide, JAW), (slide + .12, JAW + .7, 'easeOutQuad'), (off, JAW + .7), (off + .2, JAW + 1.2, 'easeOutQuad'), (L, JAW + 1.2)])
    # down his nose a notch at a time, then over the end of it; the floor is 18.6 px under them (his feet are at 0)
    n2 = round((slide + off) / 2, 2)
    a.pos('shades', [(0, [0, 0, 0]), (slide, [0, 0, 0]), (slide + .1, [0, -1.3, -.3], 'easeOutQuad'), (n2, [0, -1.3, -.3]), (n2 + .1, [0, -2.8, -.6], 'easeOutQuad'), (off - .22, [0, -3.1, -.7]), (off, [0, -3.9, -1.6], 'easeInQuad'),
                     (tink, [5.4, -18.4, -4.2], 'easeInQuad'), (tink + .1, [6.8, -15.4, -4.8], 'easeOutQuad'), (tink + .21, [8.2, -18.4, -5.2], 'easeInQuad'), (tink + .28, [8.8, -17.3, -5.4], 'easeOutQuad'), (tink + .35, [9.2, -18.4, -5.5], 'easeInQuad'), (L, [9.2, -18.4, -5.5])], 'lin')
    a.rot('shades', [(0, [0, 0, 0]), (slide, [0, 0, 0]), (slide + .1, [0, 0, 5], 'easeOutQuad'), (n2, [0, 0, 5]), (n2 + .1, [12, 0, -7], 'easeOutQuad'), (off - .22, [16, 0, -7]), (off, [48, 0, -10], 'easeInQuad'), (tink, [214, 10, -30]), (tink + .21, [338, 22, 9]),
                     (tink + .35, [354, 24, 0], 'easeOutQuad'), (L, [354, 24, 0])], 'lin')
    # one blink, once he can be seen to
    a.scale('eyelids', [(0, HIDDEN), (tink + .75 - EPS, HIDDEN), (tink + .75, SHOWN), (tink + .87, SHOWN), (tink + .87 + EPS, HIDDEN), (L, HIDDEN)], 'lin')
    a.sound(round(jaw + .02, 2), 'gasp')
    return a


def shocked(name, hands):
    """2.4 s loop. Jaw on the floor, staring: a slow shake of the head (he cannot believe it), a swallow; brows
    right up. hands=False: arms hanging limp; True: both hands up on the sides of his head, under the sombrero."""
    L = 2.4
    a = state(M(name, L, True), True, True)
    a.pos('root', [(0, [0, 0, 0.6])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (0.5, [0, -9, 0]), (1.0, [0, 8, 0]), (1.5, [0, -6, 0]), (2.0, [0, 0, 0]), (L, [0, 0, 0])])
    a.rot('torso', [(0, [-7, 0, 0]), (1.2, [-8, 0, 1]), (L, [-7, 0, 0])])
    a.scale('body', [(0, [1, 1, 1]), (1.2, [1.015, 1.02, 1.015]), (L, [1, 1, 1])])
    if hands:
        # the heels of his hands to his temples, fingers up under the brim
        a.rot('arm_r', [(0, [-156, -30, 30]), (1.2, [-154, -32, 32]), (L, [-156, -30, 30])])
        a.rot('arm_l', [(0, [-156, 30, -30]), (1.2, [-154, 32, -32]), (L, [-156, 30, -30])])
        stretch(a, 'arm_r', [(0, 1.5)])
        stretch(a, 'arm_l', [(0, 1.5)])
    else:
        a.rot('arm_r', [(0, LIMP_R), (1.2, [4, 0, 8]), (L, LIMP_R)])
        a.rot('arm_l', [(0, LIMP_L), (1.2, [4, 0, -8]), (L, LIMP_L)])
        stretch(a, 'arm_r', [(0, 1.0)])
        stretch(a, 'arm_l', [(0, 1.0)])
    a.rot('trumpet', [(0, [52, 0, 0])], 'lin')
    a.rot('violin', [(0, [40, 0, 0])], 'lin')
    brows(a, [(0, 1.5, 8), (1.2, 1.7, 10), (L, 1.5, 8)])
    # hanging open, a tremble in it; a gulp (closes and drops again) at 1.8
    mouth(a, [(0, JAW), (0.6, JAW - 0.2), (1.2, JAW + 0.1), (1.7, JAW), (1.8, 0.6, 'easeInQuad'), (1.95, JAW, 'easeOutQuad'), (L, JAW)])
    return a


def bounce(a, L, step=0.4, h=0.9):
    """Up on his toes on every count, legs stomping in turn: the hype's beat."""
    a.pos('root', osc(0, L, step / 2, [0, 0, 0], [0, h, 0]), 'cat')
    keys_r, keys_l = [], []
    t, i = 0.0, 0
    while t <= L + 1e-6:
        keys_r.append((round(t, 4), [-16, 0, 0] if i % 4 == 1 else [0, 0, 0]))
        keys_l.append((round(t, 4), [-16, 0, 0] if i % 4 == 3 else [0, 0, 0]))
        t += step / 2
        i += 1
    a.rot('leg_r', keys_r, 'lin')
    a.rot('leg_l', keys_l, 'lin')


PUMP_R = [-170, 4, 30]          # a fist (or whatever is in it) punched up, out past the brim
PUMP_K = 1.7                     # (stretched: his arms are short and the sombrero is wide)


LISTEN_L = 3.0


def listen(name, v):
    """3.0 s loop (phase four, his story: the prophecy, the Moctezuma, the moon): the band LISTENS, intently. Nothing is played
    and nothing is sung (2026-10-06, the user: "the band is animated singing while papon monologues... they should be listening
    intently to what papon is saying"): the mouth shut, leaning in a little toward him, still, a slow nod at the heavy lines, the
    brows drawn down a hair in concentration. v 0: hands clasped low in front of him; 1: a hand to the chin, the other arm under
    its elbow; 2: arms folded. (The entity turns him to face Papon: MariachiEntity.turnTo.)"""
    L = LISTEN_L
    a = state(M(name, L, True), True, True)
    s = -1 if v == 1 else 1
    a.pos('root', [(0, [0, 0, -0.4]), (L, [0, 0, -0.4])], 'lin')
    # leaning in; two slow nods and the weight shifting a little from side to side
    a.rot('torso', [(0, [9, 0, 1.2 * s]), (0.55, [13.5, 0, 0.4 * s], 'easeInOutSine'), (1.0, [9.5, 0, -0.6 * s], 'easeInOutSine'),
                    (1.9, [9, 0, -1.2 * s]), (2.4, [14, 0, -0.2 * s], 'easeInOutSine'), (L, [9, 0, 1.2 * s], 'easeInOutSine')])
    a.rot('root', [(0, [0, 1.6 * s, 0]), (L / 2, [0, -1.6 * s, 0]), (L, [0, 1.6 * s, 0])])
    a.scale('body', [(0, [1, 1, 1]), (1.5, [1.012, 1.016, 1.012]), (L, [1, 1, 1])])
    if v == 0:
        a.rot('arm_r', [(0, [-62, -34, 0]), (1.5, [-64, -36, 0]), (L, [-62, -34, 0])])
        a.rot('arm_l', [(0, [-62, 34, 0]), (1.5, [-64, 36, 0]), (L, [-62, 34, 0])])
        stretch(a, 'arm_r', [(0, 1.1)])
        stretch(a, 'arm_l', [(0, 1.1)])
    elif v == 1:
        # the right hand up to the chin, the left forearm across his belly to hold the elbow
        a.rot('arm_r', [(0, [-134, -30, 8]), (1.5, [-136, -31, 8]), (L, [-134, -30, 8])])
        a.rot('arm_l', [(0, [-66, 40, 0]), (1.5, [-68, 42, 0]), (L, [-66, 40, 0])])
        stretch(a, 'arm_r', [(0, 1.25)])
        stretch(a, 'arm_l', [(0, 1.1)])
    else:
        a.rot('arm_r', [(0, [-76, -54, 4]), (1.5, [-78, -55, 4]), (L, [-76, -54, 4])])
        a.rot('arm_l', [(0, [-76, 54, -4]), (1.5, [-78, 55, -4]), (L, [-76, 54, -4])])
        stretch(a, 'arm_r', [(0, 1.2)])
        stretch(a, 'arm_l', [(0, 1.2)])
    a.rot('trumpet', [(0, [52, 0, 0])], 'lin')
    a.rot('violin', [(0, [40, 0, 0])], 'lin')
    brows(a, [(0, 0.3, -6), (0.55, 0.7, -3), (1.0, 0.3, -6), (2.4, 0.8, -3), (L, 0.3, -6)])
    mouth(a, [(0, 0), (L, 0)])
    return a


def hype(kind):
    """3.2 s loop: phase four, after he has risen: no fear and nothing played (2026-10-06, the user: "they are supposed to be hyping
    each other out"): up on their toes, turning to the bandmate on each side in turn, a fist pumped, a finger flung out at the man
    next to them, arms up overhead. guitar / violin: the fist pumps and the other hand points; trumpet / coro: both arms up cheering
    (the coro's meeting overhead). Voiced by the band's lines (boss/PaponBossEntity: p4_hype_*); the mouth a grin."""
    L = 3.2
    a = state(M('hype_' + kind, L, True), True, True)
    bounce(a, L)
    flip = 1 if kind in ('guitar', 'trumpet') else -1
    a.rot('torso', [(0, [-3, 0, -5]), (0.8, [-5, 0, 5]), (1.6, [-3, 0, -5]), (2.4, [-6, 0, 5]), (L, [-3, 0, -5])])
    # to the man on one side, then the other: the whole body turns to him
    a.rot('root', [(0, [0, -24 * flip, 0]), (0.55, [0, -24 * flip, 0]), (0.85, [0, 22 * flip, 0], 'easeInOutSine'), (1.6, [0, 22 * flip, 0]),
                   (1.9, [0, -24 * flip, 0], 'easeInOutSine'), (L, [0, -24 * flip, 0])])
    rest_r, rest_l = [-40, -10, 12], [-40, 10, -12]
    if kind in ('guitar', 'violin'):
        fist = [(0, rest_r), (0.2, PUMP_R, 'easeOutBack'), (0.5, rest_r, 'easeInQuad'), (0.7, PUMP_R, 'easeOutBack'), (1.0, rest_r, 'easeInQuad'),
                (1.8, rest_r), (2.0, PUMP_R, 'easeOutBack'), (2.3, rest_r, 'easeInQuad'), (2.5, PUMP_R, 'easeOutBack'), (2.8, rest_r, 'easeInQuad'), (L, rest_r)]
        point = [(0, rest_l), (1.05, rest_l), (1.25, [-84, 0, -72], 'easeOutBack'), (1.7, [-84, 0, -72]), (1.95, rest_l, 'easeInOutSine'), (L, rest_l)]
        a.rot('arm_r' if flip > 0 else 'arm_l', fist if flip > 0 else [(t, [r[0], -r[1], -r[2]]) + tuple(rest) for t, r, *rest in fist], 'lin')
        a.rot('arm_l' if flip > 0 else 'arm_r', point if flip > 0 else [(t, [r[0], -r[1], -r[2]]) + tuple(rest) for t, r, *rest in point], 'lin')
        ks_f = [(0, 1.2), (0.2, PUMP_K), (0.5, 1.2), (0.7, PUMP_K), (1.0, 1.2), (1.8, 1.2), (2.0, PUMP_K), (2.3, 1.2), (2.5, PUMP_K), (2.8, 1.2), (L, 1.2)]
        ks_p = [(0, 1.2), (1.05, 1.2), (1.25, 1.55), (1.7, 1.55), (1.95, 1.2), (L, 1.2)]
        stretch(a, 'arm_r' if flip > 0 else 'arm_l', ks_f)
        stretch(a, 'arm_l' if flip > 0 else 'arm_r', ks_p)
        shouts = [0.2, 0.7, 2.0, 2.5]
    else:
        up_r, up_l = PUMP_R, [PUMP_R[0], -PUMP_R[1], -PUMP_R[2]]
        if kind == 'coro':
            up_r, up_l = [-150, -30, 14], [-150, 30, -14]                    # the hands meeting over his head
        a.rot('arm_r', [(0, rest_r), (0.25, up_r, 'easeOutBack'), (0.7, [up_r[0] + 14, up_r[1], up_r[2] + 8]), (1.1, up_r), (1.5, [up_r[0] + 14, up_r[1], up_r[2] + 8]),
                        (1.9, rest_r, 'easeInOutSine'), (2.3, up_r, 'easeOutBack'), (2.9, [up_r[0] + 14, up_r[1], up_r[2] + 8]), (L, rest_r, 'easeInOutSine')], 'lin')
        a.rot('arm_l', [(0, rest_l), (0.25, up_l, 'easeOutBack'), (0.7, [up_l[0] + 14, up_l[1], up_l[2] - 8]), (1.1, up_l), (1.5, [up_l[0] + 14, up_l[1], up_l[2] - 8]),
                        (1.9, rest_l, 'easeInOutSine'), (2.3, up_l, 'easeOutBack'), (2.9, [up_l[0] + 14, up_l[1], up_l[2] - 8]), (L, rest_l, 'easeInOutSine')], 'lin')
        ks = [(0, 1.2), (0.25, PUMP_K), (1.5, PUMP_K), (1.9, 1.2), (2.3, PUMP_K), (2.9, PUMP_K), (L, 1.2)]
        stretch(a, 'arm_r', ks)
        stretch(a, 'arm_l', ks)
        shouts = [0.25, 1.1, 2.3]
    a.rot('trumpet', [(0, [52, 0, 0])], 'lin')
    a.rot('violin', [(0, [40, 0, 0])], 'lin')
    # a grin, not a song: the mouth only a little open (what they say is the band's recorded lines, MariachiModel.talk)
    mouth(a, [(0, 0.5), (L, 0.5)])
    brows(a, [(0, 0.8, -3)] + [k for t in shouts for k in ((t, 1.3, -6, 'easeOutQuad'), (t + 0.4, 0.8, -3))] + [(L, 0.8, -3)])
    return a


# ===================================================================== the lamplighter

def lamp_walk():
    """0.8 s loop (the third of the coro, off to the floodlight and back): a brisk little walk, the
    maraca and the hand mic kept up, a bob on every step."""
    a = state(M('lamp_walk', 0.8, True), True, True)
    a.rot('leg_r', [(0, [-28, 0, 0]), (0.4, [28, 0, 0]), (0.8, [-28, 0, 0])])
    a.rot('leg_l', [(0, [28, 0, 0]), (0.4, [-28, 0, 0]), (0.8, [28, 0, 0])])
    a.pos('root', [(0, [0, 0, 0]), (0.2, [0, 0.8, 0]), (0.4, [0, 0, 0]), (0.6, [0, 0.8, 0]), (0.8, [0, 0, 0])])
    a.rot('arm_r', [(0, [-24, -10, 10]), (0.4, [-40, -10, 10]), (0.8, [-24, -10, 10])])
    a.rot('arm_l', [(0, CORO['down']['rot'])], 'lin')
    stretch(a, 'arm_l', [(0, 1.2)])
    stretch(a, 'arm_r', [(0, 1.2)])
    a.rot('torso', [(0, [4, 0, -3]), (0.4, [4, 0, 3]), (0.8, [4, 0, -3])])
    a.sound(0.0, 'step').sound(0.4, 'step')
    return a


def march(kind):
    """0.8 s loop (the hired band, boss/HiredMariachiEntity: walking behind whoever holds El Requinto): lamp_walk's
    brisk step with his instrument carried as he holds it ready (ready_<kind>), a bob and a sway on every step."""
    a = state(M('march_' + kind, 0.8, True), True, True)
    a.rot('leg_r', [(0, [-28, 0, 0]), (0.4, [28, 0, 0]), (0.8, [-28, 0, 0])])
    a.rot('leg_l', [(0, [28, 0, 0]), (0.4, [-28, 0, 0]), (0.8, [28, 0, 0])])
    a.pos('root', [(0, [0, 0, 0]), (0.2, [0, 0.8, 0]), (0.4, [0, 0, 0]), (0.6, [0, 0.8, 0]), (0.8, [0, 0, 0])])
    if kind == 'guitar':
        guitar_pose(a, 0)
    elif kind == 'violin':
        a.rot('arm_l', [(0, [-40, 10, -16])], 'lin')
        a.rot('arm_r', [(0, [-20, -20, 6]), (0.4, [-8, -20, 6]), (0.8, [-20, -20, 6])])
        a.rot('violin', [(0, [40, 0, 0])], 'lin')
    elif kind == 'coro':
        a.rot('arm_r', [(0, [-24, -10, 10]), (0.4, [-40, -10, 10]), (0.8, [-24, -10, 10])])
        a.rot('arm_l', [(0, CORO['down']['rot'])], 'lin')
    else:
        a.rot('arm_r', [(0, [-30, -20, 6])], 'lin')
        a.rot('arm_l', [(0, [-30, 20, -6])], 'lin')
        a.rot('trumpet', [(0, [50, 0, 0])], 'lin')
    stretch(a, 'arm_l', [(0, 1.2)])
    stretch(a, 'arm_r', [(0, 1.2)])
    a.rot('torso', [(0, [4, 0, -3]), (0.4, [4, 0, 3]), (0.8, [4, 0, -3])])
    a.sound(0.0, 'step').sound(0.4, 'step')
    return a


def lamp_switch():
    """2.0 s. Up on his toes, the maraca hand up to the floodlight's chain, a tug (0.8 s: the light),
    a pleased little shake of the maraca at it, and back down."""
    a = state(M('lamp_switch', 2.0, 'hold'), True, True)
    a.rot('arm_r', [(0, [-30, -10, 10]), (0.45, [-165, 0, 28], 'easeInOutSine'), (0.7, [-170, 0, 26]), (0.8, [-140, 0, 26], 'easeOutQuad'),
                    (0.95, [-165, 0, 28]), (1.1, [-110, 0, 40], 'easeInOutSine'), (1.25, [-118, 0, 46]), (1.4, [-106, 0, 36]),
                    (1.55, [-118, 0, 46]), (2.0, [-30, -10, 10], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_r', [(0, 1.2), (0.45, 1.55), (0.8, 1.45), (1.1, 1.2), (2.0, 1.2)])
    a.rot('arm_l', [(0, CORO['down']['rot'])], 'lin')
    stretch(a, 'arm_l', [(0, 1.2)])
    a.pos('root', [(0, [0, 0, 0]), (0.45, [0, 1.6, 0], 'easeOutQuad'), (0.8, [0, 1.4, 0]), (0.95, [0, 0, 0], 'easeInQuad'), (2.0, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.45, [-10, 0, 6], 'easeInOutSine'), (0.8, [-6, 0, 6]), (1.1, [0, 0, 0]), (1.4, [0, 0, 4]),
                    (2.0, [0, 0, 0])])
    for b in ('brow_r', 'brow_l'):
        a.pos(b, [(0, [0, 0, 0]), (0.8, [0, 0, 0]), (0.9, [0, 1.0, 0]), (1.6, [0, 0.8, 0]), (2.0, [0, 0, 0])])
    mouth(a, [(0, 0), (0.85, 0), (1.0, 1.8, 'easeOutQuad'), (1.5, 1.4), (2.0, 0)])
    a.sound(0.8, 'pick').sound(1.15, 'shake').sound(1.45, 'shake')
    return a


# ===================================================================== the finale (Act III): the trumpeter out of the venue's doors

def fin_mop():
    """2.4 s, held for as long as the shot (it breathes on to 7.2). Out for air between numbers: he slumps over his hip, the trumpet hung from his left hand; the back of his right wrist twice
    across his brow; it is flicked dry; a puff of the cheeks and the shoulders go down with it; he fans his face, and goes on breathing."""
    S, L = 'easeInOutSine', 7.2
    a = state(M('fin_mop', L, 'hold'), True, True)
    a.rot('arm_l', [(0, [-30, 20, -6]), (0.32, [-12, 10, -12], S), (1.2, [-16, 10, -14], S), (1.45, [-6, 8, -8], S), (2.4, [-11, 10, -11], S), (3.7, [-14, 10, -13], S), (5.4, [-9, 10, -9], S), (L, [-12, 10, -12], S)], 'lin')
    a.rot('trumpet', [(0, [52, 0, 0]), (0.36, [86, 0, 0], S), (0.6, [77, 0, 0], S), (1.2, [82, 0, 3], S), (1.5, [74, 0, -4], S), (1.8, [83, 0, 2], S), (2.4, [80, 0, 0], S), (3.8, [77, 0, 3], S), (5.5, [82, 0, -2], S), (L, [80, 0, 0], S)], 'lin')
    a.rot('arm_r', [(0, [-30, -20, 6]), (0.1, [-22, -16, 14], S), (0.38, [-150, 44, -30], S), (0.6, [-152, 6, -30], S), (0.72, [-150, 14, -30], S), (0.95, [-150, 42, -30], S), (1.12, [-128, 20, 0], S),
                    (1.22, [-62, -14, 26], 'easeInQuad'), (1.32, [-48, -14, 20], 'easeOutQuad'), (1.45, [-70, 10, 6], S), (1.62, [-86, 30, 0], S), (1.75, [-78, -8, 0], S), (1.88, [-86, 30, 0], S), (2.01, [-78, -8, 0], S),
                    (2.14, [-85, 26, 0], S), (2.55, [-28, -10, 12], S), (3.7, [-32, -10, 14], S), (5.4, [-25, -8, 10], S), (L, [-28, -10, 12], S)], 'lin')
    stretch(a, 'arm_l', [(0, 1.2), (1.2, 1.26, S), (2.4, 1.2, S), (L, 1.2)])
    stretch(a, 'arm_r', [(0, 1.2), (0.38, 1.35, S), (1.0, 1.35), (1.22, 1.42, S), (1.45, 1.22, S), (L, 1.2)])
    a.rot('torso', [(0, [0, 0, 0]), (0.14, [5, 0, -2], S), (0.42, [-9, 4, 5], S), (0.6, [-10, -3, 3], S), (0.95, [-9, 5, 5], S), (1.2, [6, -4, -3], S), (1.4, [9, 0, -4], S), (1.9, [3, 0, -5], S), (2.5, [1, 0, -4], S), (3.7, [-1.5, 0, -3], S), (5.4, [2, 0, 3], S), (L, [0, 0, 2], S)], 'lin')
    a.rot('body', [(0, [0, 0, 0]), (0.46, [-10, 0, 3], S), (0.68, [-13, -6, 2], S), (1.0, [-13, 6, 4], S), (1.26, [7, -4, -4], S), (1.48, [10, 0, -3], S), (1.95, [-3, 0, -5], S), (2.6, [1, 0, -3], S), (3.8, [-2, 4, -2], S), (5.5, [2, -2, 3], S), (L, [0, 0, 1], S)], 'lin')
    mouth(a, [(0, 0), (0.42, 0.35, S), (1.15, 0.2, S), (1.28, 0, S), (1.38, 1.4, 'easeOutQuad'), (1.62, 0.25, 'easeInQuad'), (2.6, 0.3), (3.7, 0.5, S), (4.6, 0.15, S), (5.5, 0.4, S), (L, 0.15, S)])
    brows(a, [(0, 0.6, -2), (0.4, 1.2, -6, 'easeOutQuad'), (1.2, 0.2, 2, S), (1.4, 1.0, -5, 'easeOutQuad'), (2.4, 0.6, -2, S), (L, 0.6, -2)])
    a.pos('root', [(0, [0, 0, 0]), (0.4, [0.5, 0, 0], S), (1.2, [-0.5, 0, 0], S), (2.5, [-0.6, 0, 0], S), (4.2, [0.4, 0, 0], S), (L, [0.2, 0, 0], S)], 'lin')
    a.scale('torso', [(0, [1, 1, 1]), (0.14, [1.02, 0.97, 1.02], S), (0.42, [0.985, 1.03, 0.985], S), (1.3, [0.98, 1.04, 0.98], S), (1.5, [1.03, 0.95, 1.03], S), (2.0, [1, 1, 1], S), (3.7, [0.99, 1.02, 0.99], S), (4.6, [1.01, 0.985, 1.01], S), (5.5, [0.99, 1.02, 0.99], S), (L, [1, 1, 1], S)], 'lin')
    return a


def fin_double():
    """0.9 s, held. The double take: a glance down the line, back to the street, he goes small; and the head snaps back, the whole of him off the floor after it, the brows up, the trumpet nearly
    dropped and caught again; and he shakes, held (to 3.0)."""
    S, L = 'easeInOutSine', 3.0
    a = state(M('fin_double', L, 'hold'), True, True)
    shake = [(round(1.0 + 0.1 * i, 2), (1 if i % 2 else -1) * max(0.25, 1 - i * 0.045)) for i in range(20)]
    a.rot('arm_l', [(0, [-10, 10, -10]), (0.36, [-4, 8, -6], S), (0.45, [-2, 8, -6]), (0.56, [-62, 32, -30], 'easeOutQuad'), (0.7, [-30, 20, -10], S), (0.84, [-48, 26, -18], S), (1.0, [-42, 24, -15], S), (L, [-40, 24, -14], S)], 'lin')
    a.rot('trumpet', [(0, [80, 0, 0]), (0.45, [84, 0, 0]), (0.58, [18, 0, 0], 'easeOutQuad'), (0.72, [74, 0, 10], S), (0.86, [36, 0, -4], S), (1.02, [47, 0, 0], S)] + [(t, [45 + 2.5 * k, 0, 0]) for t, k in shake if t > 1.05] + [(L, [44, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-30, -10, 10]), (0.36, [-20, -8, 6], S), (0.45, [-18, -8, 6]), (0.57, [-72, -22, 44], 'easeOutQuad'), (0.74, [-50, -16, 26], S), (0.9, [-56, -18, 30], S)] + [(t, [-54 + 2 * k, -16, 28]) for t, k in shake] + [(L, [-54, -16, 28])], 'lin')
    stretch(a, 'arm_l', [(0, 1.2), (0.56, 1.34, 'easeOutQuad'), (0.84, 1.2, S), (L, 1.2)])
    stretch(a, 'arm_r', [(0, 1.2), (0.57, 1.36, 'easeOutQuad'), (0.84, 1.22, S), (L, 1.2)])
    a.pos('root', [(0, [0, 0, 0]), (0.45, [0, 0, 0]), (0.56, [0, 2.4, 0], 'easeOutQuad'), (0.7, [0, 0, 0.8], 'easeInQuad'), (L, [0, 0, 0.8])], 'lin')
    a.scale('torso', [(0, [1, 1, 1]), (0.36, [1.03, 0.94, 1.03], S), (0.45, [1.03, 0.94, 1.03]), (0.55, [0.95, 1.09, 0.95], 'easeOutQuad'), (0.72, [1.05, 0.93, 1.05], S), (0.88, [0.99, 1.02, 0.99], S), (1.05, [1, 1, 1], S), (L, [1, 1, 1])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.36, [5, 0, 0], S), (0.45, [6, 0, 0]), (0.56, [-15, 0, 0], 'easeOutQuad'), (0.76, [-4, 0, 0], S), (0.95, [-8, 0, 0], S)] + [(t, [-7, 0, 0.9 * k]) for t, k in shake if t > 0.96] + [(L, [-6, 0, 0])], 'lin')
    mouth(a, [(0, 0), (0.45, 0), (0.55, 1.6, 'easeOutQuad'), (0.9, 1.2), (1.6, 1.0, S), (2.1, 1.3, S), (L, 1.1, S)])
    brows(a, [(0, 0.6, -2), (0.36, 0.2, 2, S), (0.45, 0.2, 2), (0.55, 1.9, -8, 'easeOutQuad'), (0.9, 1.6, -7), (L, 1.7, -8, S)])
    return a


def fin_wave():
    """2.0 s loop. "¿JEFE?! ...Get in here!": the free arm scoops them in, from out at his side right up to his hat, twice; the trumpet up in the other, pumped behind it; up on his toes with each and down
    on the other foot. (The mouth is the line's own, MariachiModel.talk.)"""
    S, L = 'easeInOutSine', 2.0
    a = state(M('fin_wave', L, True), True, True)
    r, l, tr, root, torso, body, sc = [], [], [], [], [], [], []
    for i in range(2):
        t, w = i * 1.0, 1 if i == 0 else -1
        r += [(t, [-26, 0, 62], S), (t + 0.12, [-20, 0, 54], S), (t + 0.42, [-6, 0, 128], S), (t + 0.56, [-8, 0, 150], 'easeOutQuad'), (t + 0.66, [-12, 0, 146], S), (t + 0.88, [-30, 0, 78], 'easeInQuad')]
        l += [(t, [-150, 0, 34], S), (t + 0.14, [-142, 0, 30], S), (t + 0.5, [-174, 0, 46], S), (t + 0.86, [-146, 0, 32], S)]
        tr += [(t, [-34, -22, 0], S), (t + 0.2, [-26, -20, 4], S), (t + 0.56, [-66, -28, -4], S), (t + 0.92, [-30, -20, 0], S)]
        root += [(t, [0.4 * w, 0, 0], S), (t + 0.12, [0.4 * w, 0, 0]), (t + 0.42, [0, 1.5, 0], 'easeOutQuad'), (t + 0.7, [-0.3 * w, 0, 0], 'easeInQuad')]
        torso += [(t, [5, 5, 2 * w], S), (t + 0.42, [-11, -7, -4 * w], S), (t + 0.82, [9, 9, -2 * w], S)]
        body += [(t, [4, 4, 2 * w], S), (t + 0.48, [-7, -6, -5 * w], S), (t + 0.88, [8, 7, -1 * w], S)]
        sc += [(t, [1.015, 0.97, 1.015], S), (t + 0.42, [0.975, 1.045, 0.975], S), (t + 0.76, [1.03, 0.95, 1.03], S)]
    for bone, ks in (('arm_r', r), ('arm_l', l), ('trumpet', tr), ('torso', torso), ('body', body)):
        a.rot(bone, ks + [(L, ks[0][1], S)], 'lin')
    a.pos('root', root + [(L, root[0][1], S)], 'lin')
    a.scale('torso', sc + [(L, sc[0][1], S)], 'lin')
    stretch(a, 'arm_r', [(0, 1.3), (0.42, 1.44, S), (0.85, 1.26, S), (1.0, 1.3, S), (1.42, 1.44, S), (1.85, 1.26, S), (L, 1.3, S)])
    stretch(a, 'arm_l', [(0, 1.36), (0.5, 1.44, S), (1.0, 1.36, S), (1.5, 1.44, S), (L, 1.36, S)])
    brows(a, [(0, 1.4, -6), (0.45, 1.8, -9, S), (1.0, 1.4, -6, S), (1.45, 1.8, -9, S), (L, 1.4, -6, S)])
    return a


def fin_maestro():
    """6.6 s, held (the singer; finale/Room.maestro moves and turns him). He sees who it is; the hat pushed off his head, both hands up to his mouth; he runs, arms out (1.9); they shut on
    nobody (2.65), and he goes on a step with them shut; looks at them; round (3.6), and up at him; a sniff (4.8), his wrist across his eyes; and he nods."""
    # (2026-12-26) and between looking up and the sniff, HOLD seconds of telling him how much he missed him, crying: his shoulders heave (everything from 4.6 on is that much later)
    HOLD = 6.2
    L = 6.6 + HOLD
    late = lambda t: round(t + HOLD, 2) if t > 4.6 else t
    keys = lambda ks: [(late(k[0]),) + tuple(k[1:]) for k in ks]
    sobs = [(round(4.9 + .62 * i + d, 2), v, 'easeInOutSine') for i in range(10) for d, v in ((0, [-12, 0, 0]), (.2, [-4, 0, 0]), (.4, [-9, 0, 0]))]
    a = state(M('fin_maestro', L, 'hold'), True, False, shades=False)
    show(a, FLOOR, False)
    on_back(a, .75, 1.05)
    steps(a, 1.9, 2.85, 6, swing=50)
    a.pos('root', [(0, [0, 0, 0]), (.25, [0, 0, 0]), (.35, [0, .9, 0], 'easeOutQuad'), (.47, [0, 0, 0], 'easeInQuad'), (1.9, [0, 0, 0])]
          + [(round(1.9 + .08 * (i + 1), 2), [0, 0 if i % 2 else 1.3, 0]) for i in range(10)] + [(2.85, [0, 0, 0]), (L, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (.25, [0, 0, 0]), (.36, [-9, 0, 0], 'easeOutQuad'), (.9, [-4, 0, 0], 'easeInOutSine'), (1.7, [3, 0, 0], 'easeInOutSine'), (1.88, [-5, 0, 0], 'easeInOutSine'), (2.1, [15, 0, 0], 'easeOutQuad'),
                    (2.6, [13, 0, 0]), (2.85, [21, 0, 0], 'easeOutQuad'), (3.15, [11, 0, 0], 'easeInOutSine'), (3.6, [13, 0, 0]), (4.2, [-9, 0, 0], 'easeInOutSine'), (4.6, [-9, 0, 0])] + sobs + keys([(4.75, [-9, 0, 0]), (4.9, [-14, 0, 0], 'easeOutQuad'),
                    (5.1, [-5, 0, 0], 'easeInOutSine'), (5.5, [-8, 0, 0], 'easeInOutSine'), (5.8, [2, 0, 0], 'easeInOutSine'), (6.05, [-8, 0, 0], 'easeInOutSine'), (6.25, [0, 0, 0], 'easeInOutSine'), (6.6, [-8, 0, 0], 'easeInOutSine')]), 'lin')
    for n, g in (('arm_r', 1), ('arm_l', -1)):
        hang, mouth_, wide_, shut = [4, 0, 9 * g], [-112, -34 * g, 0], [-88, 0, 48 * g], [-74, -46 * g, 0]
        top = [(.72, [-150, -8 * g, 20 * g], 'easeInOutSine'), (.95, [-120, 0, 24 * g])] if g > 0 else [(.72, hang), (.95, hang)]
        a.rot(n, [(0, hang), (.25, hang), (.38, [-26, 0, 24 * g], 'easeOutQuad')] + top + [(1.25, mouth_, 'easeInOutSine'), (1.8, mouth_), (2.05, wide_, 'easeOutQuad'), (2.55, wide_), (2.7, shut, 'easeInQuad'), (3.1, shut),
                  (3.35, [-58, -30 * g, 0], 'easeInOutSine'), (3.7, [-52, -8 * g, 6 * g], 'easeInOutSine'), (4.2, [-6, 0, 9 * g], 'easeInOutSine'), (4.6, [-6, 0, 9 * g]), (late(4.95), [-6, 0, 9 * g])]
              + (keys([(5.15, [-128, -30, 0], 'easeInOutSine'), (5.35, [-128, 6, 0], 'easeInOutSine'), (5.6, [-78, -48, 0], 'easeInOutSine')]) + [(L, [-78, -48, 0])] if g > 0 else [(L, hang)]), 'lin')
        stretch(a, n, [(0, 1.2), (1.8, 1.2), (2.05, 1.35, 'easeOutQuad'), (2.7, 1.2), (L, 1.2)])
    mouth(a, [(0, 0), (.25, 0), (.36, 1.5, 'easeOutQuad'), (1.0, 1.1), (1.8, .5), (2.05, 1.5, 'easeOutQuad'), (2.6, 1.3), (2.75, .2, 'easeInQuad'), (3.3, .6), (4.0, .6), (4.6, .3), (late(4.8), .15), (late(5.0), .5), (late(5.5), .2), (L, .2)])
    brows(a, [(0, .2, 0), (.25, .2, 0), (.36, 1.8, 2, 'easeOutQuad'), (1.0, 1.6, 14, 'easeInOutSine'), (2.6, 1.6, 14), (2.8, 1.9, 0, 'easeOutQuad'), (3.4, 1.0, 12), (4.2, 1.6, 18, 'easeInOutSine'), (L, 1.3, 16)])
    a.sound(.76, 'cloth')
    return a


# ------------------------------------------------------------------ the goodbye (boss/GuardianBand)

import duo

# how each of them is drawn (boss/BandRole, client/MariachiRenderer.SCALE)
BUILT = {'trumpet_1': (1.0, 1.02), 'trumpet_2': (1.28, .92), 'violin_1': (1.04, 1.06), 'violin_2': (.9, 1.22), 'guitarron': (1.46, 1.1), 'vihuela': (.94, .94),
         'coro_1': (1.06, 1.08), 'coro_2': (.92, 1.2), 'coro_3': (1.22, .98)}


def p4_beat(name):
    """A beat of the last song's scene, seconds into its state (voice/boss2.json: beats p4.*)."""
    return end_beat('x', 'p4.' + name)


def spot(who, ahead, side, up):
    """A place in blocks from him ({@code side} to his left), in his own px."""
    w, h = BUILT[who]
    return duo.facing(ahead, side, up, 1.12 * w, 1.12 * h)


def hands(a, side, keys, ahead=0.0, lean=(0, 0, 0)):
    """keys: [(t, where his hand is (px) or ([turn], stretch), ease)]: the arm that puts it there."""
    last, rot, st = None, [], []
    for t, to, *e in keys:
        r, k = to if isinstance(to, tuple) else duo.reach(side, to, ahead, lean=lean)[:2]
        last = r if last is None else duo.near(r, last)
        rot.append((round(t, 3), last) + tuple(e))
        st.append((round(t, 3), k) + tuple(e))
    a.rot('arm_' + side, rot, 'lin')
    stretch(a, 'arm_' + side, st)


def both(a, keys, **kw):
    """The same with both hands: each key's place is the right hand's, the left's the other side of him."""
    hands(a, 'r', keys, **kw)
    hands(a, 'l', [(t, (([to[0][0], -to[0][1], -to[0][2]], to[1]) if isinstance(to, tuple) else [-to[0], to[1], to[2]])) + tuple(e) for t, to, *e in keys], **kw)


def on_back(a, t0, t1, t2=None):
    """The hat pushed off: it hangs down his back by its cord from {@code t1} on."""
    a.pos('sombrero', [(0, [0, 0, 0]), (t0, [0, 0, 0]), ((t0 + t1) / 2, [0, 1.5, 8], 'easeOutQuad'), (t1, [0, -11, 10], 'easeInQuad'), (t1 + .12, [0, -10.4, 10.6], 'easeOutQuad'), (t1 + .24, [0, -11, 10])], 'lin')
    a.rot('sombrero', [(0, [0, 0, 0]), (t0, [0, 0, 0]), ((t0 + t1) / 2, [-52, 0, 0]), (t1, [-90, 0, 0]), (t1 + .12, [-84, 0, 0]), (t1 + .24, [-90, 0, 0])], 'lin')


def gaze(name, v):
    """3.0 s loop: the moon has opened its mouth. Leant back to see the top of it, the jaw hanging. v 0: a hand on his hat; 1: both arms hanging; 2: a hand at his heart."""
    L = 3.0
    a = state(M(name, L, True), True, True)
    s = 1 if v != 1 else -1
    a.rot('torso', [(0, [-19, 0, 1.5 * s]), (1.1, [-22, 0, 0]), (2.0, [-20, 0, -1.5 * s]), (L, [-19, 0, 1.5 * s])])
    a.pos('root', [(0, [0, 0, .8]), (L, [0, 0, .8])], 'lin')
    if v == 0:
        hands(a, 'r', [(0, [-12, 23, -4]), (1.5, [-12, 23.4, -4.4], 'easeInOutSine'), (L, [-12, 23, -4], 'easeInOutSine')])
    elif v == 1:
        a.rot('arm_r', [(0, [8, 0, 10]), (1.5, [11, 0, 12]), (L, [8, 0, 10])])
    else:
        hands(a, 'r', [(0, [-3, 9, -9.5]), (1.5, [-3, 9.5, -9.7], 'easeInOutSine'), (L, [-3, 9, -9.5], 'easeInOutSine')], ahead=3)
        a.pos('arm_r', [(0, [0, 0, -3])], 'lin')
    a.rot('arm_l', [(0, [8, 0, -12]), (1.4, [12, 0, -10]), (L, [8, 0, -12])])
    a.rot('trumpet', [(0, [52, 0, 0])], 'lin')
    a.rot('violin', [(0, [40, 0, 0])], 'lin')
    brows(a, [(0, 1.7, 9), (1.3, 2.0, 11), (L, 1.7, 9)])
    mouth(a, [(0, 2.0), (1.0, 2.4), (1.9, 1.8), (L, 2.0)])
    return a


def stoic():
    """5.0 s loop, the singer: in front of all of it, his back to them, his hands on the strings, and nothing moves but his breath."""
    L = 5.0
    a = state(M('stoic', L, True), True, True)
    a.rot('arm_r', [(0, REQ['strum']['rot'])], 'lin').rot('arm_l', [(0, REQ['low']['rot'])], 'lin')
    stretch(a, 'arm_r', [(0, REQ['strum']['k'])])
    stretch(a, 'arm_l', [(0, REQ['low']['k'])])
    a.scale('body', [(0, [1, 1, 1]), (2.2, [1.008, 1.014, 1.008]), (L, [1, 1, 1])])
    a.rot('torso', [(0, [2, 0, 0]), (2.2, [.6, 0, 0]), (L, [2, 0, 0])])
    brows(a, [(0, -.5, -7), (L, -.5, -7)])
    mouth(a, [(0, 0), (L, 0)])
    return a


def solo():
    """The singer: one nod, to him; a breath, his hand off the strings; eight beats of it on his own, every note of them picked; and his arm up for the first of the song."""
    nod, one, song = p4_beat('nod'), p4_beat('solo'), p4_beat('song')
    at, half = one - nod + .1, (song - one) / 16
    L = round(song - nod + .1, 3)
    a = state(M('solo', L, 'hold'), True, True)
    strum, low, high = REQ['strum']['rot'], REQ['low'], REQ['high']
    r = [(0, strum), (at - .75, strum), (at - .3, [strum[0] - 26, strum[1] + 10, strum[2]], 'easeOutQuad')]
    for i in range(16):
        t = at + i * half
        r += [(t, [strum[0] + 9, strum[1], strum[2]], 'easeInQuad'), (t + half * .5, [strum[0] - 7, strum[1], strum[2]], 'easeOutQuad')]
    r = [k for k in r if k[0] < L - half * 1.4] + [(L - half * .7, [strum[0] - 52, strum[1] + 16, strum[2] + 12], 'easeOutQuad'), (L, [strum[0] + 9, strum[1], strum[2]], 'easeInQuad')]
    a.rot('arm_r', r, 'lin')
    stretch(a, 'arm_r', [(0, REQ['strum']['k'])])
    walk = [(0, 0), (at, 0)] + [(at + i * half + .06, [.1, .5, .8, .35, .6, 1, .7, .25][i % 8]) for i in range(16)]
    mix = lambda k: [round(u + (v - u) * k, 2) for u, v in zip(low['rot'], high['rot'])]
    a.rot('arm_l', [(round(t, 3), mix(k)) for t, k in walk], 'lin')
    stretch(a, 'arm_l', [(round(t, 3), low['k'] + (high['k'] - low['k']) * k) for t, k in walk])
    a.rot('torso', [(0, [2, 0, 0]), (.1, [2, 0, 0]), (.42, [17, 0, 0], 'easeInOutSine'), (.62, [16, 0, 0]), (1.0, [-3, 0, 0], 'easeInOutSine'), (at, [8, 0, 0], 'easeInOutSine')]
          + [(at + 4 * i * half, [11, 0, 3 if i % 2 else -3], 'easeInOutSine') for i in range(1, 4)] + [(L - half, [-9, 0, 0], 'easeInOutSine'), (L, [2, 0, 0], 'easeInQuad')], 'lin')
    a.rot('leg_r', [k for i in range(8) for k in ((at + 2 * i * half - .12, [-14, 0, 0]), (at + 2 * i * half, [0, 0, 0], 'easeInQuad'), (at + 2 * i * half + .2, [0, 0, 0]))][:-1] + [(L, [0, 0, 0])], 'lin')
    brows(a, [(0, -.5, -7), (.9, .6, -3, 'easeInOutSine'), (at, -.3, -5, 'easeInOutSine'), (L - half * 2, -.3, -5), (L - half, 1.4, -8, 'easeOutQuad'), (L, 1.0, -8)])
    mouth(a, [(0, 0), (L, 0)])
    return a


def tip(kind):
    """2.7 s: all of them to the one who leads them: his hand to the brim of his hat (or on his heart, what he plays with in it), and down; he stays down; and up."""
    a = state(M('tip_' + kind, 2.7, 'hold'), True, True)
    low = 33
    a.rot('torso', [(0, [0, 0, 0]), (.3, [-5, 0, 0], 'easeOutQuad'), (.8, [low, 0, 0], 'easeInOutSine'), (1.8, [low + 2, 0, 0]), (2.35, [-2, 0, 0], 'easeInOutSine'), (2.7, [0, 0, 0])], 'lin')
    rest = ([-30, -20, 6], 1.2)
    if kind in ('guitar', 'trumpet'):
        hat = [-12.4, 23.4, -5]
        hands(a, 'r', [(0, rest), (.35, hat, 'easeOutQuad'), (2.2, hat), (2.7, rest, 'easeInOutSine')])
        a.rot('sombrero', [(0, [0, 0, 0]), (.35, [0, 0, 0]), (.7, [9, 0, 0], 'easeInOutSine'), (2.0, [9, 0, 0]), (2.3, [0, 0, 0], 'easeInOutSine')], 'lin')
    else:
        heart = [-2.6, 10, -10.4]
        hands(a, 'r', [(0, rest), (.4, heart, 'easeOutQuad'), (2.2, heart), (2.7, rest, 'easeInOutSine')], ahead=3)
        a.pos('arm_r', [(0, [0, 0, 0]), (.4, [0, 0, -3], 'easeOutQuad'), (2.2, [0, 0, -3]), (2.7, [0, 0, 0], 'easeInOutSine')], 'lin')
        a.rot('bow', [(0, [0, 0, 0]), (.4, [0, 58, 0], 'easeOutQuad'), (2.2, [0, 58, 0]), (2.7, [0, 0, 0], 'easeInOutSine')], 'lin')
    left = {'guitar': GUITAR_L, 'violin': [-40, 10, -16], 'coro': CORO['down']['rot'], 'trumpet': [-30, 20, -6]}[kind]
    a.rot('arm_l', [(0, left)], 'lin')
    stretch(a, 'arm_l', [(0, 1.2)])
    a.rot('trumpet', [(0, [52, 0, 0])], 'lin')
    a.rot('violin', [(0, [40, 0, 0])], 'lin')
    for b, z in (('leg_r', -1), ('leg_l', 1)):
        a.rot(b, [(0, [0, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (.8, [0, 0, 1.6], 'easeInOutSine'), (1.8, [0, 0, 1.6]), (2.35, [0, 0, 0], 'easeInOutSine')], 'lin')
    show(a, ['eyelids'], False)
    brows(a, [(0, .4, -2), (.8, .2, 6), (1.8, .2, 6), (2.35, .8, -5), (2.7, .8, -5)])
    mouth(a, [(0, 0), (2.7, 0)])
    return a


def gather(kind):
    """1.5 s: grab(kind), out of somebody's arms: his hat up over his head again as he straightens."""
    a = grab(kind)
    a.name = 'gather_' + kind
    end = [(t, v) for t, v in a.bones['arm_r']['rotation'].items()]
    last = end[-1][1]
    last = last.get('vector', last.get('post', last)) if isinstance(last, dict) else last
    for b, ch in (('arm_r', 'rotation'), ('arm_r_mesh', 'scale'), ('hand_r', 'position')):
        a.bones[b].pop(ch)
    hands(a, 'r', [(0, ([0, 0, 8], 1)), (.42, [-10.5, 22, 7], 'easeOutQuad'), (.55, [-10.5, 22, 7]), (.8, [-11, 27, 2], 'easeInOutSine'), (.98, [-12, 24, -3], 'easeInQuad'), (1.12, [-12, 24, -3]), (1.45, (list(last), 1.2), 'easeInOutSine')])
    a.pos('sombrero', [(0, [0, -11, 10]), (.5, [0, -11, 10]), (.8, [0, 3, 6], 'easeInOutSine'), (.98, [0, 0, 0], 'easeInQuad'), (1.5, [0, 0, 0])], 'lin')
    a.rot('sombrero', [(0, [-90, 0, 0]), (.5, [-90, 0, 0]), (.8, [-34, 0, 0], 'easeInOutSine'), (.98, [0, 0, 0], 'easeInQuad'), (1.5, [0, 0, 0])], 'lin')
    brows(a, [(0, .9, 8), (.9, .3, 0), (1.5, .2, -5)])
    return a


# two of them together (GuardianBand.Pair, the same numbers): side by side, turned in on each other, their faces to whoever is out in front (a head as wide as he is has no face from the side):
# {who: (the other, on which hand of him he is himself: -1 his right, how far apart, how far each is turned in)}, holding on to each other, and before that
PAIRS = {'violin_1': ('violin_2', -1, 1.20, 10), 'violin_2': ('violin_1', 1, 1.20, 10), 'trumpet_1': ('trumpet_2', -1, 1.38, 10), 'trumpet_2': ('trumpet_1', 1, 1.38, 10), 'vihuela': ('guitarron', -1, 1.46, 8), 'guitarron': ('vihuela', 1, 1.46, 8)}
FISTS = {'trumpet_1': ('trumpet_2', -1, 1.8, 18), 'trumpet_2': ('trumpet_1', 1, 1.8, 18), 'violin_1': ('violin_2', -1, 1.8, 26), 'violin_2': ('violin_1', 1, 1.8, 26)}


def on(who, pair, ahead, side, up):
    """A place on the one he is with, in that one's own terms (blocks before him, to his left, off the ground), in {@code who}'s px."""
    import math
    _, g, d, turn = pair[who]
    t, r = math.radians(turn), math.radians(-2 * g * turn)
    return spot(who, d * math.sin(t) + ahead * math.cos(r) + side * math.sin(r), -g * d * math.cos(t) - ahead * math.sin(r) + side * math.cos(r), up)


def between(who, pair, ahead, up, side=0.0):
    """A place out in front of the middle of the two of them ({@code side}: to their left), in {@code who}'s px."""
    import math
    _, g, d, turn = pair[who]
    t = math.radians(turn)
    s = side - g * d / 2
    return spot(who, s * -g * math.sin(t) + ahead * math.cos(t), s * math.cos(t) + g * ahead * math.sin(t), up)


def tall(who):
    return 1.12 * BUILT[who][1] / 16


def wide(who):
    return 8 * 1.12 * BUILT[who][0] / 16


def steps(a, t0, t1, n, swing=22):
    """n steps between those."""
    r, l, d = [(0, [0, 0, 0]), (t0, [0, 0, 0])], [(0, [0, 0, 0]), (t0, [0, 0, 0])], (t1 - t0) / n
    for i in range(n):
        m = t0 + (i + .5) * d
        (r if i % 2 == 0 else l).append((m, [-swing, 0, 0], 'easeInOutSine'))
        (l if i % 2 == 0 else r).append((m, [swing, 0, 0], 'easeInOutSine'))
    for leg, ks in (('leg_r', r), ('leg_l', l)):
        a.rot(leg, ks + [(t1 + .05, [0, 0, 0], 'easeInOutSine')], 'lin')


def crying(a, meet, L, first):
    """Held on to: his eyes shut, his brows up in the middle; a breath that shakes, and then another."""
    a.bones['eyelids'].pop('scale')
    a.scale('eyelids', [(0, HIDDEN), (meet + .15 - EPS, HIDDEN), (meet + .15, SHOWN), (L, SHOWN)], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (meet, [1, 1, 1]), (meet + .12, [.95, 1.02, 1.03], 'easeOutQuad'), (meet + .4, [1, 1, 1], 'easeInOutSine')]
            + [(meet + 1.0 + first * .3 + i * .16, [1.0, 1.02 if i % 2 == 0 else .985, 1.0], 'easeInOutSine') for i in range(6)] + [(meet + 2.6, [1, .97, 1], 'easeInOutSine'), (L, [1, 1, 1], 'easeInOutSine')], 'lin')


def hug(who):
    """Held, 12 s: the hat pushed down his back, his arms open; and side by side, head to head: one arm round behind the other, one hand in his in front of them; eyes shut; the hand on
    the other's back thumps it, and then only holds on."""
    other, g, far, _ = PAIRS[who]
    L, slow = 12.0, .55 if who.startswith('trumpet') else 0
    a = state(M('hug_' + who, L, 'hold'), True, False)
    on_back(a, .05, .38)
    steps(a, .15, .85, 2)
    meet, first = .72 + slow * .4, 1 if g < 0 else 0
    near_, out, o = ('l', 'r', -1) if g < 0 else ('r', 'l', 1)           # (the arm on his side)
    back = on(who, PAIRS, -wide(other) - .10, -g * wide(other) * .45, 10.5 * tall(other))
    pats = []
    for i in range(3):
        t = meet + .5 + i * .34 + first * .17
        pats += [(t, back + [0, .6, 2.6], 'easeOutQuad'), (t + .13, back, 'easeInQuad')]
    hold = between(who, PAIRS, wide(who) + .34, 5.6 * tall('violin_1'), .05 * g)
    grip = [(round(meet + .3 + i * .3, 3), hold + [0, -1.2 if i % 2 else .4, 0], 'easeInOutSine') for i in range(4)]
    first_hat = lambda q: [(0, ([-20, 0, -10 * q], 1)), (.08, [11 * q, 23, 0], 'easeOutQuad'), (.24, [11 * q, 24, 3])] if q < 0 else [(0, ([-20, 0, -10], 1))]
    hands(a, near_, first_hat(-1 if near_ == 'r' else 1) + [(.5, ([-50, -6 * -o, -66 * -o], 1.15), 'easeInOutSine'), (meet, back, 'easeInOutSine')] + pats + [(L, back)], ahead=-5)
    hands(a, out, first_hat(-1 if out == 'r' else 1) + [(.5, ([-66, 6 * -o, 50 * -o], 1.15), 'easeInOutSine'), (meet + .05, hold, 'easeInOutSine')] + grip + [(L, hold, 'easeInOutSine')], ahead=3)
    a.pos('arm_' + near_, [(0, [0, 0, 0]), (.5, [0, 0, 0]), (meet, [0, 0, 5], 'easeInOutSine'), (L, [0, 0, 5])], 'lin')
    a.pos('arm_' + out, [(0, [0, 0, 0]), (.5, [0, 0, 0]), (meet, [0, 0, -3], 'easeInOutSine'), (L, [0, 0, -3])], 'lin')
    lean = -4 * g
    sway = [(meet + .5 + i * 1.3, [5 + (1.5 if i % 2 else 0), 0, lean + (2.0 if i % 2 else -2.0)], 'easeInOutSine') for i in range(8)]
    a.rot('torso', [(0, [0, 0, 0]), (.4, [-9, 0, -lean * .5], 'easeOutQuad'), (meet, [6, 0, lean * 1.3], 'easeInOutSine')] + sway + [(L, [5, 0, lean])], 'lin')
    crying(a, meet, L, first)
    brows(a, [(0, 1.0, 10), (meet, 1.6, 16), (meet + .3, .7, 20), (L, .7, 20)])
    mouth(a, [(0, .5), (.4, 1.0), (meet + .2, .3), (meet + 1.2, .9), (meet + 1.8, .4), (L, .3)])
    a.sound(meet + .02, 'cloth')
    return a


LIFT = .42


def hug_gordo():
    """Held, 12 s: his arms out, all of him; round the little one beside him, and up off the ground with him, cheek to cheek, side to side; and he does not put him down."""
    who, L = 'guitarron', 12.0
    a = state(M('hug_guitarron', L, 'hold'), True, False)
    on_back(a, .1, .42)
    back = lambda up: on(who, PAIRS, -wide('vihuela') - .10, -wide('vihuela') * .5, up + 9 * tall('vihuela'))
    belly = lambda up: on(who, PAIRS, wide('vihuela') + .12, -wide('vihuela') * .1, up + 4.5 * tall('vihuela'))
    hands(a, 'r', [(0, ([-20, 0, 10], 1)), (.12, [-11, 23, 0], 'easeOutQuad'), (.28, [-11, 24, 3]), (.55, ([-60, 4, 70], 1.25), 'easeOutBack'), (1.0, ([-64, 4, 66], 1.25)), (1.35, back(-.1), 'easeInOutSine'), (1.75, back(LIFT), 'easeInOutSine'), (L, back(LIFT))], ahead=-5)
    hands(a, 'l', [(0, ([-20, 0, -10], 1)), (.5, ([-60, -4, -70], 1.25), 'easeOutBack'), (1.0, ([-64, -4, -66], 1.25)), (1.35, belly(-.1), 'easeInOutSine'), (1.75, belly(LIFT), 'easeInOutSine'), (L, belly(LIFT))], ahead=3)
    a.pos('arm_r', [(0, [0, 0, 0]), (1.0, [0, 0, 0]), (1.35, [0, 0, 5], 'easeInOutSine'), (L, [0, 0, 5])], 'lin')
    a.pos('arm_l', [(0, [0, 0, 0]), (1.0, [0, 0, 0]), (1.35, [0, 0, -3], 'easeInOutSine'), (L, [0, 0, -3])], 'lin')
    rock = [(2.1 + i * .42, [-5, 0, 0 if i % 2 else -12], 'easeInOutSine') for i in range(6)] + [(4.9 + i * 1.2, [-3, 0, -4 if i % 2 else -9], 'easeInOutSine') for i in range(6)]
    a.rot('torso', [(0, [0, 0, 0]), (.5, [-9, 0, 5], 'easeOutQuad'), (1.05, [-6, 0, 5]), (1.4, [9, 0, -12], 'easeInOutSine'), (1.75, [-7, 0, 2], 'easeOutQuad')] + rock + [(L, [-3, 0, -6])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (1.3, [0, 0, 0]), (1.45, [0, -1.0, 0], 'easeInOutSine'), (1.75, [0, 0, 0], 'easeOutQuad')], 'lin')
    for leg, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (.6, [0, 0, 7 * g], 'easeInOutSine'), (L, [0, 0, 7 * g])], 'lin')
    a.bones['eyelids'].pop('scale')
    a.scale('eyelids', [(0, HIDDEN), (1.7 - EPS, HIDDEN), (1.7, SHOWN), (L, SHOWN)], 'lin')
    brows(a, [(0, 1.3, 4), (.5, 1.8, 4), (1.4, 1.0, 12), (1.75, 1.6, 18), (L, 1.0, 18)])
    mouth(a, [(0, 1.0), (.5, 2.2), (1.3, 1.0), (1.75, 1.8), (3.0, 1.0), (L, .8)])
    a.sound(1.36, 'cloth')
    return a


def hug_vihuela():
    """Held, 12 s, the little one: both hands up, no, no; he has him; his feet leave the ground, and kick; and then his arm goes round what it can reach of him, and his eyes shut."""
    who, L, up = 'vihuela', 12.0, LIFT / tall('vihuela')
    a = state(M('hug_vihuela', L, 'hold'), True, False)
    on_back(a, .2, .5)
    no = np_(-9, 15, -9)
    back = on(who, PAIRS, -wide('guitarron') - .08, -.1, 13 * tall('guitarron')) - [0, up, 0]
    belly = on(who, PAIRS, wide('guitarron') + .06, -.25, 8 * tall('guitarron')) - [0, up, 0]
    hands(a, 'r', [(0, ([-20, 0, 10], 1)), (.15, [-11, 23, 0], 'easeOutQuad'), (.35, [-11, 24, 3]), (.7, no, 'easeOutQuad'), (.85, no + np_(1, 0, 0)), (1.0, no), (1.15, no + np_(1, 0, 0)), (1.35, ([-60, 0, 70], 1.1), 'easeOutQuad'), (1.75, ([-80, 0, 110], 1.1), 'easeOutQuad')]
          + [(1.75 + i * .2, ([-80, 0, 110 if i % 2 else 70], 1.1), 'easeInOutSine') for i in range(1, 5)] + [(3.1, belly, 'easeInOutSine'), (L, belly)], ahead=3)
    hands(a, 'l', [(0, ([-20, 0, -10], 1)), (.6, [9, 15, -9], 'easeOutQuad'), (.75, [8, 15, -9]), (.9, [9, 15, -9]), (1.05, [8, 15, -9]), (1.35, ([-20, 0, -100], 1.1), 'easeOutQuad'), (1.75, back, 'easeOutQuad'), (L, back)], ahead=-4)
    a.pos('arm_r', [(0, [0, 0, 0]), (.6, [0, 0, -3], 'easeOutQuad'), (L, [0, 0, -3])], 'lin')
    a.pos('arm_l', [(0, [0, 0, 0]), (1.05, [0, 0, 0]), (1.6, [0, 0, 4], 'easeInOutSine'), (L, [0, 0, 4])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (.75, [0, 0, 1.2], 'easeOutQuad'), (1.3, [0, 0, .4], 'easeInOutSine'), (1.42, [0, 0, 0]), (1.75, [0, up + .8, 0], 'easeOutQuad'), (1.95, [0, up, 0], 'easeInOutSine'), (L, [0, up, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (.7, [-8, 0, -5], 'easeOutQuad'), (1.35, [0, 0, 6]), (1.75, [-8, 0, 10], 'easeOutQuad')] + [(2.1 + i * .42, [-2, 0, 0 if i % 2 else 12], 'easeInOutSine') for i in range(6)]
          + [(4.9 + i * 1.2, [2, 0, 4 if i % 2 else 9], 'easeInOutSine') for i in range(6)] + [(L, [2, 0, 7])], 'lin')
    for leg, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (1.5, [0, 0, 0])] + [(1.75 + i * .2, [(26 if (i % 2 == 0) == (g > 0) else -26), 0, 0], 'easeInOutSine') for i in range(7)] + [(3.3, [10, 0, 0], 'easeInOutSine'), (L, [10, 0, 0])], 'lin')
    a.bones['eyelids'].pop('scale')
    a.scale('eyelids', [(0, HIDDEN), (3.2 - EPS, HIDDEN), (3.2, SHOWN), (L, SHOWN)], 'lin')
    brows(a, [(0, 1.0, 6), (.7, 1.9, 12), (1.75, 2.3, 8, 'easeOutQuad'), (2.8, 1.8, 12), (3.2, .8, 20), (L, .8, 20)])
    mouth(a, [(0, .5), (.7, 1.4), (1.4, .6), (1.75, 2.8, 'easeOutQuad'), (2.5, 1.8), (3.2, .5), (L, .5)])
    return a


def np_(*v):
    import numpy as np
    return np.array(v, float)


CORO_APART = 1.65


def arms_over(a, who, sway=None):
    """The coro in a row, arms across each other's shoulders (GuardianBand: {@link CORO_APART} blocks apart)."""
    def shoulder(side, other):
        g = -1 if side == 'r' else 1
        near_ = CORO_APART - 8 * 1.12 * BUILT[other][0] / 16
        w, h = BUILT[who]
        p = spot(who, 0, g * near_, 14.5 * 1.12 * BUILT[other][1] / 16)
        p[0] += 1.0 * g
        p[2] = (8 * BUILT[other][0] + 3.2) / w
        return p
    fist = {'r': [-4, 10.5, -10], 'l': [4, 10.5, -10]}
    out = {'coro_1': ('r', 'l', 'coro_2'), 'coro_3': ('l', 'r', 'coro_2')}
    if who == 'coro_2':
        hands(a, 'r', [(0, shoulder('r', 'coro_1'))])
        hands(a, 'l', [(0, shoulder('l', 'coro_3'))])
        return None
    free, over, other = out[who]
    hands(a, over, [(0, shoulder(over, other))])
    return free


def hug_coro(who):
    """3.6 s loop: the three of them, arms across each other's shoulders, heads down, side to side, slowly."""
    L = 3.6
    a = state(M('hug_' + who, L, True), True, False)
    free = arms_over(a, who)
    if free:
        g = -1 if free == 'r' else 1
        p = [3.2 * g, 10, -10.4]
        hands(a, free, [(0, p), (L / 2, [p[0], p[1] + .4, p[2]], 'easeInOutSine'), (L, p, 'easeInOutSine')], ahead=3)
        a.pos('arm_' + free, [(0, [0, 0, -3])], 'lin')
    a.rot('torso', [(0, [11, 0, -3.5]), (L / 2, [11, 0, 3.5]), (L, [11, 0, -3.5])])
    a.scale('eyelids', [(0, SHOWN)], 'lin') if 'scale' not in a.bones.get('eyelids', {}) else None
    a.bones['eyelids'].pop('scale')
    a.scale('eyelids', [(0, SHOWN)], 'lin')
    brows(a, [(0, .8, 18), (L, .8, 18)])
    mouth(a, [(0, .3), (L, .3)])
    return a


def pump_coro(who):
    """1.0 s loop: a wall of them, arms across each other's shoulders, off the ground together, twice a second, roaring."""
    L = 1.0
    a = state(M('pump_' + who, L, True), True, False)
    free = arms_over(a, who)
    if free:
        g = 1 if free == 'r' else -1
        up, down = ([PUMP_R[0], PUMP_R[1] * g, PUMP_R[2] * g], PUMP_K), ([-112, 0, 40 * g], 1.2)
        hands(a, free, [(0, down), (.18, up, 'easeOutBack'), (.5, down, 'easeInQuad'), (.68, up, 'easeOutBack'), (L, down, 'easeInQuad')])
    a.pos('root', [(0, [0, 0, 0]), (.08, [0, -.8, 0]), (.28, [0, 4.2, 0], 'easeOutQuad'), (.48, [0, 0, 0], 'easeInQuad'), (.56, [0, -.8, 0]), (.76, [0, 4.2, 0], 'easeOutQuad'), (.96, [0, 0, 0], 'easeInQuad'), (L, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1.05, .93, 1.05]), (.26, [.97, 1.05, .97], 'easeOutQuad'), (.5, [1.05, .93, 1.05], 'easeInQuad'), (.76, [.97, 1.05, .97], 'easeOutQuad'), (L, [1.05, .93, 1.05], 'easeInQuad')], 'lin')
    a.rot('torso', [(0, [5, 0, 0]), (.28, [-9, 0, 0]), (.5, [5, 0, 0]), (.78, [-9, 0, 0]), (L, [5, 0, 0])])
    for leg, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (.28, [16 * g, 0, 0]), (.48, [0, 0, 0]), (.76, [-16 * g, 0, 0]), (.96, [0, 0, 0]), (L, [0, 0, 0])], 'lin')
    brows(a, [(0, .6, -9), (.26, 1.4, -13), (.5, .6, -9), (.76, 1.4, -13), (L, .6, -9)])
    mouth(a, [(0, 1.2), (.26, 2.8), (.5, 1.2), (.76, 2.8), (L, 1.2)])
    return a


def pump_trumpet(who):
    """Held (P4_TOBAND): side by side, a hand round the back of each other's neck, the other two locked in one fist before them, and shaken: were we not born for this?; to the BONES; apart; and
    into each other off the ground; and both of them roaring at the house, fists up, until they see who is coming."""
    bones, bump, L = p4_beat('huesos'), p4_beat('bump'), 13.0
    a = state(M('pump_' + who, L, 'hold'), True, False)
    _, g, far, turn = FISTS[who]
    near_, out, o = ('l', 'r', -1) if g < 0 else ('r', 'l', 1)
    lead = who == 'trumpet_2'                                  # (it is his line first)
    other = FISTS[who][0]
    fist = lambda up: between(who, FISTS, .92, up)
    neck = on(who, FISTS, -.1, g * (wide(other) + .06), 15.2 * tall(other))
    ks, ns, tor = [], [], []
    t, i = 0.0, 0
    while t < bump - .5:
        mine = lead if t < bones - .1 else not lead
        ks += [(t, fist(.44 + (.05 if i % 2 else 0)), 'easeInOutSine'), (t + .16, fist(.14), 'easeInQuad')]
        ns += [(t, neck, 'easeInOutSine')]
        tor += [(t, [-7 if mine else -3, 0, -5 * g], 'easeInOutSine'), (t + .16, [13 if mine else 5, 0, -8 * g], 'easeInQuad')]
        t, i = t + .42, i + 1
    m = lambda r, k: ([r[0], r[1] * -o, r[2] * -o], k)
    fly = lambda up_: [(bump - .38, m([-20, 0, 72], 1.1), 'easeInOutSine'), (bump - .1, m([20, 0, 100], 1.1), 'easeOutQuad'), (bump, m([10, 0, 120], 1.1)), (bump + .3, m([-40, 0, 60], 1.1), 'easeInOutSine'), (bump + .55, m(PUMP_R, PUMP_K), 'easeOutBack')] \
        + [(round(bump + .55 + j * .22, 3), (m([PUMP_R[0] + 34, 0, 40], 1.25) if (j % 2) == up_ else m(PUMP_R, PUMP_K)), 'easeInOutSine') for j in range(1, 24)]
    hands(a, out, ks + fly(1), ahead=3)
    m = lambda r, k: ([r[0], r[1] * o, r[2] * o], k)
    hands(a, near_, ns + fly(1), ahead=0)
    a.pos('arm_' + out, [(0, [0, 0, -3]), (bump - .5, [0, 0, -3]), (bump - .3, [0, 0, 0]), (L, [0, 0, 0])], 'lin')
    a.rot('torso', tor + [(bump - .38, [-4, 0, 10 * g], 'easeInOutSine'), (bump - .16, [8, 0, 13 * g], 'easeInOutSine'), (bump - .02, [-8, 0, -13 * g], 'easeOutQuad'), (bump + .12, [-8, 0, -7 * g]), (bump + .36, [6, 0, 0], 'easeInOutSine'), (bump + .55, [-14, 0, 0], 'easeOutQuad')]
          + [(round(bump + .55 + j * .44, 3), [-15 if j % 2 else -9, 0, 4 if j % 2 else -4], 'easeInOutSine') for j in range(1, 12)], 'lin')
    import math
    px_ = 16 / (1.12 * BUILT[who][0])
    # (d blocks nearer the other: ahead of him by the sine of how far he is turned in, to that side of him by the cosine; a keyed x is the other way round)
    to = lambda d, up_=0: [round(g * d * math.cos(math.radians(turn)) * px_, 2), up_, round(-d * math.sin(math.radians(turn)) * px_, 2)]
    hit = (far - (wide(who) + wide(other)) * .98) / 2
    a.pos('root', [(0, [0, 0, 0]), (bump - .5, [0, 0, 0]), (bump - .28, to(-.28), 'easeInOutSine'), (bump - .18, to(-.28, -1.0)), (bump, to(hit, 5.2), 'easeOutQuad'), (bump + .06, to(hit, 5.4)), (bump + .3, to(-.1), 'easeInQuad'), (bump + .5, [0, 0, 0], 'easeInOutSine')]
          + [(round(bump + .55 + j * .22, 3), [0, 0 if j % 2 else 1.8, 0], 'easeInOutSine') for j in range(1, 24)], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (bump - .02, [.95, 1.06, .95]), (bump + .04, [.86, 1.04, 1.06], 'easeOutQuad'), (bump + .2, [1, 1, 1], 'easeInOutSine'), (L, [1, 1, 1])], 'lin')
    for leg, q in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [-9 * q, 0, 0]), (bump - .5, [-9 * q, 0, 0]), (bump - .28, [16 * q, 0, 0], 'easeInOutSine'), (bump, [24, 0, 6 * q], 'easeOutQuad'), (bump + .3, [0, 0, 0], 'easeInQuad'), (L, [0, 0, 0])], 'lin')
    brows(a, [(0, 1.0, -11), (bump - .3, 1.0, -11), (bump, 0, -16), (bump + .1, 0, -16), (bump + .5, 1.8, -12), (L, 1.6, -12)])
    # (what he says is on top of it: client/MariachiModel.talk)
    mouth(a, [(0, .4), (bump - .3, .4), (bump, .1), (bump + .1, .8), (bump + .5, 3.0, 'easeOutQuad'), (bump + 1.6, 2.6), (bump + 1.9, 1.0), (bump + 2.2, 2.8), (L, 2.4)])
    a.sound(bump, 'bump')
    return a


def pump_violin(who):
    """1.92 s loop: right hands, left hands, both; both again behind the shoulders, a shake of the fists at each other; round once more."""
    L, b = 1.92, .24
    a = state(M('pump_' + who, L, True), True, False)
    mid, away = between(who, FISTS, .80, 1.42), ([-120, 0, 44], 1.1)
    mir = lambda p: ([p[0][0], -p[0][1], -p[0][2]], p[1]) if isinstance(p, tuple) else [-p[0], p[1], p[2]]
    q = 1 if who == 'violin_1' else -1
    side = between(who, FISTS, .80, 1.3, -.16)
    low, high = between(who, FISTS, .80, .95, -.14), between(who, FISTS, .80, 1.3, -.14)
    r = [(0, away), (b * .8, mid, 'easeInQuad'), (b * 1.6, away, 'easeOutQuad'), (b * 2.8, ([-90, 0, 40], 1.1)), (b * 3.6, side, 'easeInQuad'), (b * 4.2, high, 'easeOutQuad'), (b * 5, low, 'easeInOutSine'), (b * 5.8, high, 'easeInOutSine'), (b * 6.6, low, 'easeInOutSine'), (b * 7.4, ([-96, 0, 40], 1.1), 'easeOutQuad'), (L, away, 'easeInOutSine')]
    l = [(0, mir(away)), (b * 1.2, mir(away)), (b * 2.2, mid, 'easeInQuad'), (b * 3, mir(([-90, 0, 40], 1.1)), 'easeOutQuad'), (b * 3.6, mir(side), 'easeInQuad'), (b * 4.2, mir(high), 'easeOutQuad'), (b * 5, mir(low), 'easeInOutSine'), (b * 5.8, mir(high), 'easeInOutSine'), (b * 6.6, mir(low), 'easeInOutSine'), (b * 7.4, mir(([-96, 0, 40], 1.1)), 'easeOutQuad'), (L, mir(away), 'easeInOutSine')]
    hands(a, 'r', r, ahead=3)
    hands(a, 'l', l, ahead=3)
    for s in ('r', 'l'):
        a.pos('arm_' + s, [(0, [0, 0, -3])], 'lin')
    a.rot('torso', [(0, [-5, 0, 4]), (b * .8, [5, 9, 0]), (b * 1.5, [-5, 0, -4]), (b * 2.2, [5, -9, 0]), (b * 3, [-7, 0, 0]), (b * 3.6, [7, 0, 0]), (b * 4.4, [-3, 0, 4]), (b * 5.2, [7, 0, -3]), (b * 6, [-3, 0, 3]), (b * 6.8, [6, 0, -3]), (L, [-5, 0, 4])])
    a.pos('root', [(0, [0, 0, 0]), (b * .5, [0, 1.6, 0]), (b, [0, 0, 0]), (b * 1.9, [0, 1.6, 0]), (b * 2.5, [0, 0, 0]), (b * 3.3, [0, 2.4, 0]), (b * 4, [0, 0, 0]), (b * 5, [0, 1.2, 0]), (b * 6, [0, 0, 0]), (b * 7, [0, 1.2, 0]), (L, [0, 0, 0])])
    for leg, q in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (b * 2, [-13 * q, 0, 0]), (b * 4, [0, 0, 0]), (b * 6, [13 * q, 0, 0]), (L, [0, 0, 0])])
    brows(a, [(0, 1.3, -9), (b * 4, .8, -12), (L, 1.3, -9)])
    mouth(a, [(0, 1.6), (b * 1.5, .9), (b * 3.6, 2.6), (b * 5, 1.4), (b * 6, 2.4), (L, 1.6)])
    a.sound(b * .8, 'slap').sound(b * 2.2, 'slap').sound(b * 3.6, 'slap')
    return a


GOODBYE = [lambda: gaze('gaze_a', 0), lambda: gaze('gaze_b', 1), lambda: gaze('gaze_c', 2), stoic, solo] + [(lambda k=k: tip(k)) for k in ('guitar', 'violin', 'trumpet', 'coro')] \
    + [(lambda k=k: gather(k)) for k in ('guitar', 'violin', 'trumpet', 'coro')] + [(lambda k=k: hug(k)) for k in ('violin_1', 'violin_2', 'trumpet_1', 'trumpet_2')] + [hug_gordo, hug_vihuela] + [(lambda k=k: hug_coro(k)) for k in ('coro_1', 'coro_2', 'coro_3')] \
    + [(lambda k=k: pump_coro(k)) for k in ('coro_1', 'coro_2', 'coro_3')] + [(lambda k=k: pump_trumpet(k)) for k in ('trumpet_1', 'trumpet_2')] + [(lambda k=k: pump_violin(k)) for k in ('violin_1', 'violin_2')]

ALL = [sleep_a, sleep_b, sleep_c, startle, getup, resleep, jacket, hat, shades,
       lambda: grab('guitar'), lambda: grab('violin'), lambda: grab('trumpet'), lambda: grab('coro'),
       lambda: ready('guitar'), lambda: ready('violin'), lambda: ready('trumpet'), lambda: ready('coro'),
       count, lambda: play('guitar'), lambda: play('singer'), lambda: play('violin'), lambda: play('trumpet'),
       lambda: play('coro'), bow, whacked, jacket_slow, hat_slow, lamp_walk, lamp_switch, scared, robbed, awed, give, quake, end_run, end_stop, end_hold, end_still, end_bow, end_caught, end_play, end_bare, end_front, end_tells, lambda: end_cry('a'), lambda: end_cry('b'), lambda: end_cry('c'), catch, scramble_singer, lambda: scramble('guitar'), lambda: scramble('violin'), lambda: scramble('trumpet'), lambda: scramble('coro'),
       lambda: nervous('nervous_a', 1), lambda: nervous('nervous_b', -1),
       lambda: dread('dread_a', 1), lambda: dread('dread_b', -1), lambda: taken('taken_a', 1), lambda: taken('taken_b', -1),
       jaw_drop, agape, lambda: shocked('shocked_a', False), lambda: shocked('shocked_b', True),
       lambda: hype('guitar'), lambda: hype('trumpet'), lambda: hype('violin'), lambda: hype('coro'),
       lambda: listen('listen_a', 0), lambda: listen('listen_b', 1), lambda: listen('listen_c', 2),
       lambda: march('guitar'), lambda: march('violin'), lambda: march('trumpet'), lambda: march('coro'),
       fin_mop, fin_double, fin_wave, fin_maestro] + GOODBYE


# the ones that start in a chair: written again sitting on the floor (everyone but Gordo)
FROM_CHAIR = [sleep_a, sleep_b, sleep_c, startle, getup, jacket, whacked, jacket_slow]


def floor_variants():
    """The FROM_CHAIR animations as `<name>_floor`: sat on the stage, the jacket folded behind him."""
    global SEAT_ROOT, SEAT_LEG_R, SEAT_LEG_L, JACKET_OFF, ON_FLOOR
    saved = SEAT_ROOT, SEAT_LEG_R, SEAT_LEG_L, JACKET_OFF, ON_FLOOR
    SEAT_ROOT, SEAT_LEG_R, SEAT_LEG_L, JACKET_OFF, ON_FLOOR = FLOOR_ROOT, FLOOR_LEG_R, FLOOR_LEG_L, 'jacket_floor', True
    try:
        out = []
        for fn in FROM_CHAIR:
            a = fn()
            a.name += '_floor'
            out.append(a)
        return out
    finally:
        SEAT_ROOT, SEAT_LEG_R, SEAT_LEG_L, JACKET_OFF, ON_FLOOR = saved


def in_hand(data, names=('fin_mop', 'fin_double', 'fin_wave')):
    """(2026-12-25) The finale's trumpeter: the game keeps no hands on instruments for him (client/BandHands leaves actors out), and his trumpet hung in the air before his mouth. Where it is comes
    from his left hand at every moment of the clip; how it is turned is the clip's."""
    import finale_animatic as fa
    import finale_raster as raster
    rig = fa.Rig('mariachi', 'mariachi', 'mariachi', raster.Atlas())
    rig.anims = data['animations']
    horn, hand, body = (rig.index[n] for n in ('trumpet', 'hand_l', 'body'))
    grip, fist = np.array([1.3, 10.1, -12.8, 1]), np.array([10, 5.4, 0, 1])
    for name in names:
        clip = data['animations'].get('animation.mariachi.' + name)
        if clip is None:
            continue
        keys, length = {}, float(clip['animation_length'])
        clip['bones']['trumpet'].pop('position', None)
        for i in range(int(round(length / 0.05)) + 1):
            t = min(round(i * 0.05, 4), length - 1e-4)
            m = rig.pose(name, t)[0]
            off = np.linalg.solve(m[body][:3, :3], (m[hand] @ fist - m[horn] @ grip)[:3])
            keys[format(round(i * 0.05, 4), '.4g')] = {'vector': [round(float(x), 3) for x in off]}
        clip['bones']['trumpet']['position'] = keys
        rig.clips.pop(name, None)
        t = length * 0.37
        m = rig.pose(name, t)[0]
        print(name, 'the trumpet is', round(float(np.linalg.norm((m[hand] @ fist - m[horn] @ grip)[:3])), 2), 'px from his hand')


def only(names):
    """Those clips into the file, and nothing else of it touched: python3.11 tools/gen_band_anims.py --only solo,stoic (or the goodbye's: --goodbye)."""
    with open(OUT, encoding='utf-8') as f:
        data = json.load(f)
    named = [fn for fn in ALL if names and fn.__name__ in names]
    for fn in GOODBYE if names is None else named if len(named) == len(names) else ALL:
        a = fn()
        if names is None or a.name in names:
            data['animations']['animation.mariachi.' + a.name] = guard_brows(a.compile())
            print(a.name, a.length)
    in_hand(data, [n for n in ('fin_mop', 'fin_double', 'fin_wave') if names and n in names])
    with open(OUT, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))


def main():
    if len(sys.argv) > 1:
        return only(None if sys.argv[1] == '--goodbye' else sys.argv[2].split(','))
    data = {'format_version': '1.8.0', 'animations': {}}
    for a in [fn() for fn in ALL] + floor_variants():
        data['animations']['animation.mariachi.' + a.name] = guard_brows(a.compile())
    in_hand(data)
    with open(OUT, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))
    print(OUT, len(data['animations']), 'animations')
    with open(POSES_OUT, 'w', newline='\n') as f:
        json.dump(POSES, f, separators=(',', ':'))
    print(POSES_OUT)


if __name__ == '__main__':
    main()
