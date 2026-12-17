#!/usr/bin/env python3
"""The finale's actors (docs/FINALE.md, Act I; finale/FinaleActorEntity + client/FinaleActorRenderer), every animation made for
this scene alone (2026-12-17, the user: "don't copy anything from other cutscenes", "Papon doesn't even move his legs, isn't goofy",
"he isn't as charismatic as he should be"):

  papon_finale.animation.json    his ghost (papon_ascended at 1.3x, see-through): g_*
  papon_mourner.animation.json   the twelve mourners (finale_mourner: tools/gen_finale_mourner.py): m_*, and m_*_c for the seven
                                 with candles (the same clip with both hands round the candle at the chest)

Played by name from the blocking (finale/OfrendaBlocking: G_CLIP, M_CLIP); their lengths are the beats' (finale/Ofrenda: keep in
step). No animation keys a face bone: the faces are finale/OfrendaFace's, set after the animation every frame. Every clip keys every
body bone (rest where it does nothing), so no pose leaks from one clip, or one mourner, into the next.

  python3.11 tools/gen_finale_anims.py
"""
import math

from gen_boss_anims import B, SHOWN, wing_keys, write
from gen_npc_anims import Pinned

TICK = 1 / 20


def ticks(n):
    return round(n * TICK, 3)


# ===================================================================== him

# his wings: folded down his back (most of the scene), spread (the ta-da, the bow, the outrage), and tucked small in the van
FOLD = ([0, 70, -48], [60, 60, 60])
SPREAD = ([0, -12, 22], [-4, -4, -4])
DROOP = ([0, 76, -54], [64, 64, 64])
BODY = ['root', 'torso', 'body', 'arm_r', 'arm_l', 'leg_r', 'leg_l', 'hair', 'wisps']
REST = {'rotation': [0, 0, 0], 'position': [0, 0, 0], 'scale': [1, 1, 1]}


class GB(B):
    """A ghost animation: the boss's pins (every prop away), the wings shown, and every body bone keyed."""

    def compile(self):
        for bone in BODY:
            for ch in ('rotation', 'position', 'scale'):
                if ch not in self.bones.get(bone, {}):
                    self._chan(bone, ch, [(0, REST[ch])], 'lin')
        return super().compile()


def ghost(name, length, loop, wings=None):
    a = GB(name, length, loop)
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
    """Legs walking from t0 to t1 (a step every half cycle), the body bobbing on each, a sway."""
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


def g_stuck():
    """RISE..POP (2.3 s): his head comes out of the photo and sticks at the shoulders: squeezed thin by the frame, three heaves
    (squeak, squeak, squeak: Ofrenda.CUES at 0.6, 1.15, 1.7 s), arms flapping at his sides, his legs kicking behind him."""
    a = ghost('g_stuck', ticks(46), 'hold')
    heaves = [0.6, 1.15, 1.7]
    sx = [(0, [0.25, 0.5, 0.25]), (0.35, [0.72, 0.95, 0.72], 'easeOutQuad')]
    for h in heaves:
        sx += [(h - 0.12, [0.66, 1.12, 0.66], 'easeInQuad'), (h, [0.9, 0.9, 0.9], 'easeOutBack'), (h + 0.18, [0.74, 1.0, 0.74])]
    sx += [(2.3, [0.7, 1.08, 0.7])]
    a.scale('root', sx, 'lin')
    a.pos('root', [(0, [0, 0, 4]), (0.35, [0, 0, 2]), (0.6, [0, 0, 1.2]), (1.15, [0, 0, 0.6]), (1.7, [0, 0, 0]), (2.3, [0, 0, -0.6])], 'lin')
    a.rot('torso', [(0, [0, 0, 0])] + [(round(0.4 + 0.11 * i, 3), [6, 0, 12 if i % 2 else -12]) for i in range(17)] + [(2.3, [10, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 20])] + [(round(0.4 + 0.09 * i, 3), [-20, 0, 70 if i % 2 else 30]) for i in range(21)] + [(2.3, [-30, 0, 60])], 'lin')
    a.rot('arm_l', [(0, [0, 0, -20])] + [(round(0.4 + 0.09 * i, 3), [-20, 0, -30 if i % 2 else -70]) for i in range(21)] + [(2.3, [-30, 0, -60])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 0])] + [(round(0.4 + 0.075 * i, 3), [50 if i % 2 else 10, 0, 0]) for i in range(25)] + [(2.3, [30, 0, 0])], 'lin')
    a.rot('leg_l', [(0, [0, 0, 0])] + [(round(0.4 + 0.075 * i, 3), [10 if i % 2 else 50, 0, 0]) for i in range(25)] + [(2.3, [30, 0, 0])], 'lin')
    a.rot('wisps', wave(0, 2.3, 0.1, [0, 0, 20], [0, 0, -20]), 'lin')
    return a


def g_pop():
    """POP..LAND (0.9 s): out like a cork: stretched long, a double pirouette in the air (arms out, legs together, wings opening
    from 0.5 s), landing in a squash on LAND."""
    a = ghost('g_pop', ticks(18), 'hold', [(0, FOLD, None), (0.5, FOLD, None), (0.9, SPREAD, 'easeOutBack')])
    a.scale('root', [(0, [0.7, 1.08, 0.7]), (0.08, [0.8, 1.35, 0.8], 'easeOutQuad'), (0.3, [1, 1, 1]), (0.78, [1, 1, 1]),
                     (0.9, [1.2, 0.8, 1.2], 'easeInQuad')], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (0.75, [0, 720, 0], 'easeOutQuad'), (0.9, [0, 720, 0])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-30, 0, 60 * s]), (0.15, [0, 0, 100 * s], 'easeOutQuad'), (0.7, [0, 0, 96 * s]), (0.9, [-10, 0, 130 * s])], 'lin')
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [30, 0, 0]), (0.15, [0, 0, -4 * s]), (0.7, [0, 0, -4 * s]), (0.82, [-30, 0, 0]), (0.9, [0, 0, 14 * s])], 'lin')
    a.rot('wisps', [(0, [0, 0, 30]), (0.3, [0, 0, -30]), (0.6, [0, 0, 20]), (0.9, [0, 0, -10])], 'lin')
    return a


def g_tada():
    """LAND..PREEN (1.2 s): TA-DA. Feet planted wide, one heel out, arms flung up in a V with jazz hands, chest out, wings spread
    (folded again from 0.7 s); eyebrows waggling (the face)."""
    a = ghost('g_tada', ticks(24), 'hold', [(0, SPREAD, None), (0.7, SPREAD, None), (1.2, FOLD, 'easeInOutSine')])
    a.scale('root', [(0, [1.2, 0.8, 1.2]), (0.12, [0.92, 1.1, 0.92], 'easeOutBack'), (0.3, [1, 1, 1]), (1.2, [1, 1, 1])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.2, [1.06, 1.03, 1.06], 'easeOutBack'), (1.2, [1.04, 1.02, 1.04])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-10, 0, 130 * s]), (0.12, [-14, 0, 148 * s], 'easeOutBack')]
              + [(round(0.2 + 0.06 * i, 3), [-14, 4 * (1 if i % 2 else -1), (148 + (4 if i % 2 else -4)) * s]) for i in range(14)]
              + [(1.2, [-20, 0, 140 * s])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 14]), (0.12, [0, 0, 18]), (1.2, [0, 0, 18])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -14]), (0.12, [-20, 0, -26], 'easeOutBack'), (1.2, [-20, 0, -26])], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.15, [-10, 0, 0], 'easeOutBack'), (1.2, [-8, 0, 3])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.15, [0, 0.6, 0], 'easeOutQuad'), (0.3, [0, 0, 0]), (1.2, [0, 0, 0])], 'lin')
    return a


def g_preen():
    """PREEN..BOW (3.2 s): the screaming is an ovation. A hand on his heart, swaying, bashful; "Please, please..." (from 0.5 s) the
    right hand patting the air down twice; "...no applause" a little flick of the wrist away; then he smooths his three hairs back,
    chin up. A coy toe tap."""
    a = ghost('g_preen', 3.2, 'hold')
    a.rot('arm_l', [(0, [-20, 0, -40]), (0.35, [-62, 44, 0], 'easeOutBack'), (2.7, [-62, 44, 0]), (3.2, [-10, 10, -10], 'easeInOutSine')], 'lin')
    a.rot('arm_r', [(0, [-20, 0, 40]), (0.45, [-74, -14, 18], 'easeInOutSine'),
                    (0.62, [-62, -14, 18]), (0.78, [-78, -14, 18]), (0.95, [-62, -14, 18]), (1.1, [-78, -14, 18]),   # please, please
                    (1.4, [-60, -10, 20]), (1.6, [-56, 30, 78], 'easeOutBack'), (1.85, [-50, 26, 74]),             # no applause (flick)
                    (2.2, [-168, -10, 46], 'easeInOutSine'), (2.55, [-150, 0, 78], 'easeInOutSine'),             # smooths his hair
                    (3.2, [-14, 0, 10], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [-8, 0, 0]), (0.4, [4, 10, -5], 'easeInOutSine'), (0.9, [4, -8, 5], 'easeInOutSine'), (1.4, [2, 8, -4], 'easeInOutSine'),
                    (1.8, [0, -6, 3]), (2.3, [-6, 0, 0], 'easeInOutSine'), (2.7, [-10, 0, 0]), (3.2, [-6, 0, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 6]), (0.5, [0, 0, 4]), (0.62, [-18, 0, 4]), (0.74, [0, 0, 4]), (0.86, [-18, 0, 4]), (0.98, [0, 0, 4]),
                    (3.2, [0, 0, 4])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -6]), (3.2, [0, 0, -4])], 'lin')
    a.rot('hair', [(0, [0, 0, 0]), (2.2, [0, 0, 0]), (2.45, [0, 0, -16], 'easeOutQuad'), (2.7, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1.04, 1.02, 1.04]), (0.6, [1.0, 1.0, 1.0]), (2.6, [1.0, 1.0, 1.0]), (2.9, [1.05, 1.04, 1.05], 'easeOutBack'),
                     (3.2, [1.03, 1.02, 1.03])], 'lin')
    return a


def g_bow():
    """BOW..FAINT_LANDS+2 (2.2 s): the grand bow. Wings spread (0.2-0.6), the right foot back, the right hand sweeps a full circle
    to his middle, the left out to the side, down to the waist and held there, eyes shut (the face), and up again as the big one
    goes over (1.5 s), wings folding."""
    a = ghost('g_bow', 2.2, 'hold', [(0, FOLD, None), (0.2, FOLD, None), (0.6, SPREAD, 'easeOutBack'), (1.6, SPREAD, None),
                                     (2.2, FOLD, 'easeInOutSine')])
    a.rot('arm_r', [(0, [-14, 0, 10]), (0.25, [-160, 0, 40], 'easeOutQuad'), (0.45, [-100, 0, 100], 'easeInOutSine'),
                    (0.7, [-50, -64, 10], 'easeInOutSine'), (1.4, [-50, -64, 10]), (1.8, [-20, 0, 20], 'easeInOutSine'), (2.2, [-14, 0, 12])], 'lin')
    a.rot('arm_l', [(0, [-10, 10, -10]), (0.45, [-30, 0, -70], 'easeInOutSine'), (0.7, [-20, 0, -86]), (1.4, [-20, 0, -86]),
                    (1.8, [-10, 0, -20], 'easeInOutSine'), (2.2, [-6, 0, -10])], 'lin')
    a.rot('torso', [(0, [-6, 0, 0]), (0.3, [-12, 0, 0], 'easeOutQuad'), (0.75, [58, 0, 0], 'easeInOutSine'), (1.4, [58, 0, 0]),
                    (1.75, [-4, 0, 0], 'easeOutBack'), (2.2, [0, 0, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 4]), (0.5, [30, 0, 0], 'easeInOutSine'), (1.4, [30, 0, 0]), (1.8, [0, 0, 4]), (2.2, [0, 0, 4])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -4]), (0.6, [-12, 0, -4], 'easeInOutSine'), (1.4, [-12, 0, -4]), (1.8, [0, 0, -4]), (2.2, [0, 0, -4])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.75, [0, -0.8, 0.6], 'easeInOutSine'), (1.4, [0, -0.8, 0.6]), (1.8, [0, 0, 0]), (2.2, [0, 0, 0])], 'lin')
    return a


def g_glance():
    """(0.8 s) He comes up out of the bow to find the big one flat on its back: leaning over to look, a finger to his chin."""
    a = ghost('g_glance', 0.8, 'hold')
    a.rot('torso', [(0, [0, 0, 0]), (0.35, [12, 0, 10], 'easeOutQuad'), (0.8, [12, 0, 12])], 'lin')
    a.rot('arm_r', [(0, [-14, 0, 12]), (0.35, [-118, -34, 0], 'easeInOutSine'), (0.8, [-120, -34, 0])], 'lin')
    a.rot('arm_l', [(0, [-6, 0, -10]), (0.35, [-56, 40, 0], 'easeInOutSine'), (0.8, [-56, 40, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 4]), (0.8, [0, 0, 4])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -4]), (0.3, [-14, 0, -4]), (0.8, [-14, 0, -4])], 'lin')
    return a


def g_aside():
    """EFFECT..SPOT (3.55 s): "It happens." a shrug, palms up (0-0.7); "I have that effect on people." brushing the dust off his
    shoulder (1.0-1.8), the weight on one hip, chin up, and the wink to us at the end (the face), a finger-gun with it."""
    a = ghost('g_aside', 3.55, 'hold')
    a.rot('arm_r', [(0, [-120, -34, 0]), (0.3, [-40, 0, 64], 'easeOutBack'), (0.75, [-40, 0, 64]),
                    (1.05, [-112, 50, 0], 'easeInOutSine'), (1.2, [-104, 56, 0]), (1.35, [-112, 50, 0]), (1.5, [-104, 56, 0]),
                    (1.7, [-60, 0, 70], 'easeOutQuad'), (2.4, [-20, 0, 16], 'easeInOutSine'), (2.8, [-82, -20, 10], 'easeOutBack'),
                    (3.1, [-86, -20, 10]), (3.55, [-30, 0, 14], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-56, 40, 0]), (0.3, [-40, 0, -64], 'easeOutBack'), (0.75, [-40, 0, -64]), (1.0, [-20, 20, -40], 'easeInOutSine'),
                    (1.8, [-10, 30, -36]), (3.55, [-10, 30, -36])], 'lin')
    a.pos('torso', [(0, [0, 0, 0]), (0.3, [0, 0.9, 0], 'easeOutBack'), (0.75, [0, 0.9, 0]), (1.0, [0, 0, 0], 'easeInOutSine'), (3.55, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [12, 0, 12]), (0.3, [-4, 0, -6], 'easeOutQuad'), (0.75, [-4, 0, -6]), (1.1, [-2, 14, 4]), (1.8, [-8, -6, -4]),
                    (2.8, [-6, 0, -6]), (3.1, [0, 0, -8]), (3.55, [-4, 0, -4])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (1.0, [0, 0, 0]), (1.4, [0, 0, 4], 'easeInOutSine'), (3.55, [0, 0, 4])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 4]), (1.4, [0, 0, -2]), (3.55, [0, 0, -2])], 'lin')
    a.rot('leg_l', [(0, [-14, 0, -4]), (1.0, [0, 0, -4]), (1.4, [-10, 0, -16], 'easeInOutSine'), (3.55, [-10, 0, -16])], 'lin')
    return a


def g_spot():
    """SPOT (1.0 s): the glint. A double take over his shoulder at the altar, a finger up: "Oh?" (he turns round on 0.7-1.1)."""
    a = ghost('g_spot', 1.0, 'hold')
    a.rot('torso', [(0, [-4, 0, -4]), (0.12, [-4, 30, 0], 'easeOutQuad'), (0.25, [-4, 0, 0], 'easeInQuad'), (0.42, [-8, 46, 0], 'easeOutBack'),
                    (1.0, [-4, 20, 0])], 'lin')
    a.rot('arm_r', [(0, [-30, 0, 14]), (0.42, [-150, -20, 10], 'easeOutBack'), (1.0, [-140, -20, 10])], 'lin')
    a.rot('arm_l', [(0, [-10, 30, -36]), (0.4, [-30, 30, -20]), (1.0, [-30, 30, -20])], 'lin')
    a.rot('leg_r', [(0, [0, 0, -2]), (1.0, [0, 0, 2])], 'lin')
    a.rot('leg_l', [(0, [-10, 0, -16]), (0.3, [0, 0, -4]), (1.0, [0, 0, -4])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.42, [0, 1.0, 0], 'easeOutQuad'), (0.6, [0, 0, 0], 'easeInQuad'), (1.0, [0, 0, 0])], 'lin')
    return a


def g_strut():
    """0.65 s loop. The strut: chest out, hips swinging, a little bounce on every step, arms swinging wide and loose."""
    a = ghost('g_strut', 0.65, True)
    lr, ll, root, tz = stepping(a, 0, 0.65, 0.65, 30, bob=1.0, sway=6)
    a.rot('leg_r', lr)
    a.rot('leg_l', ll)
    a.pos('root', root)
    a.rot('torso', [(t, [-8, 12 * (1 if v[2] > 0 else -1), v[2]]) for t, v in tz])
    a.rot('arm_r', [(0, [34, 0, 16]), (0.325, [-40, 0, 22]), (0.65, [34, 0, 16])])
    a.rot('arm_l', [(0, [-40, 0, -22]), (0.325, [34, 0, -16]), (0.65, [-40, 0, -22])])
    a.scale('body', [(0, [1.04, 1.02, 1.04])], 'lin')
    return a


def g_stand():
    """3.0 s loop. Standing easy: the weight from foot to foot, breathing, the hands loose."""
    a = ghost('g_stand', 3.0, True)
    a.rot('root', [(0, [0, 0, 2]), (1.5, [0, 0, -2]), (3.0, [0, 0, 2])])
    a.scale('body', [(0, [1, 1, 1]), (1.5, [1.02, 1.02, 1.02]), (3.0, [1, 1, 1])])
    a.rot('arm_r', [(0, [-6, 0, 8]), (1.5, [-2, 0, 10]), (3.0, [-6, 0, 8])])
    a.rot('arm_l', [(0, [-6, 0, -8]), (1.5, [-2, 0, -10]), (3.0, [-6, 0, -8])])
    a.rot('leg_r', [(0, [0, 0, 2])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -2])], 'lin')
    return a


def g_pickup():
    """PICKUP..TURN_OUT (1.6 s): bending to the altar, the left hand through the ticket (TAKE, 1.1 s: its ghost comes away in it),
    up to his chest, delighted."""
    a = ghost('g_pickup', 1.6, 'hold')
    a.rot('torso', [(0, [0, 0, 0]), (0.6, [38, 0, 0], 'easeInOutSine'), (1.15, [38, 0, 0]), (1.6, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-10, 0, -8]), (0.6, [-62, 10, 0], 'easeInOutSine'), (1.1, [-66, 12, 0]), (1.6, [-104, 30, 0], 'easeOutBack')], 'lin')
    a.rot('arm_r', [(0, [-6, 0, 10]), (0.6, [10, 0, 30]), (1.6, [-20, 0, 14])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 2]), (0.6, [18, 0, 2], 'easeInOutSine'), (1.15, [18, 0, 2]), (1.6, [0, 0, 2])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -2]), (0.6, [-6, 0, -2]), (1.6, [0, 0, -2])], 'lin')
    return a


def g_hold():
    """TURN_OUT..READ (0.8 s): two quick steps back out from the altar, the ticket at his chest."""
    a = ghost('g_hold', 0.8, 'hold')
    lr, ll, root, _ = stepping(a, 0, 0.8, 0.8, 24, bob=0.7, sway=0)
    a.rot('leg_r', lr)
    a.rot('leg_l', ll)
    a.pos('root', root)
    a.rot('arm_l', [(0, [-104, 30, 0]), (0.8, [-104, 30, 0])], 'lin')
    a.rot('arm_r', [(0, [-20, 0, 14]), (0.4, [10, 0, 12]), (0.8, [-10, 0, 12])], 'lin')
    return a


READ_ARM = [-116, 34, 0]


def g_read():
    """READ..CREDITS (2.2 s): reading it. The ticket up before his face (not over it), the other hand to his chin, leaning in
    closer and closer, a slow nod; at the end he squints right into it."""
    a = ghost('g_read', 2.2, 'hold')
    a.rot('arm_l', [(0, [-104, 30, 0]), (0.5, READ_ARM, 'easeInOutSine'), (2.2, [-118, 34, 0])], 'lin')
    a.rot('arm_r', [(0, [-10, 0, 12]), (0.5, [-110, -36, 0], 'easeInOutSine'), (2.2, [-112, -36, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.5, [8, 0, 0], 'easeInOutSine'), (1.0, [12, 0, 0]), (1.3, [8, 0, 0]), (1.7, [14, 0, 0]),
                    (2.2, [20, 0, 4], 'easeInQuad')], 'lin')
    a.rot('leg_r', [(0, [0, 0, 2])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -2])], 'lin')
    return a


def g_outrage():
    """CREDITS..CHASE (2.7 s; "The ending credits?! ...Without ME?!", the scream from 1.3 s = SCREAM_AT): a double take, jolting back,
    the ticket at arm's length, a hand to his cheek, trembling; then he blows: both fists to the sky, shaking, stamping his feet,
    swelling, wings flung open."""
    s0 = 1.3
    a = ghost('g_outrage', 2.7, 'hold', [(0, FOLD, None), (s0, FOLD, None), (s0 + 0.3, SPREAD, 'easeOutBack'), (2.3, SPREAD, None),
                                         (2.7, FOLD, 'easeInOutSine')])
    a.rot('torso', [(0, [20, 0, 4]), (0.1, [26, 0, 0]), (0.25, [-20, 0, 0], 'easeOutBack')]
          + [(round(0.35 + 0.08 * i, 3), [-18, 0, 2 if i % 2 else -2]) for i in range(11)]
          + [(s0, [14, 0, 0], 'easeInQuad'), (s0 + 0.12, [-28, 0, 0], 'easeOutExpo')]
          + [(round(s0 + 0.2 + 0.07 * i, 3), [-28, 0, 4 if i % 2 else -4]) for i in range(14)] + [(2.7, [-14, 0, 0])], 'lin')
    a.rot('arm_l', [(0, READ_ARM), (0.25, [-88, 20, 0], 'easeOutQuad')] + [(round(0.35 + 0.08 * i, 3), [-88 + (3 if i % 2 else -3), 20, 0]) for i in range(11)]
          + [(s0, [-40, 0, -30], 'easeInQuad'), (s0 + 0.12, [-170, 0, -30], 'easeOutBack')]
          + [(round(s0 + 0.2 + 0.07 * i, 3), [-170, 0, -30 + (6 if i % 2 else -6)]) for i in range(14)] + [(2.7, [-100, 0, -40])], 'lin')
    a.rot('arm_r', [(0, [-112, -36, 0]), (0.25, [-150, -30, 26], 'easeOutBack'), (1.15, [-150, -30, 26]),
                    (s0, [-40, 0, 30], 'easeInQuad'), (s0 + 0.12, [-170, 0, 30], 'easeOutBack')]
          + [(round(s0 + 0.2 + 0.07 * i, 3), [-170, 0, 30 + (6 if i % 2 else -6)]) for i in range(14)] + [(2.7, [-100, 0, 40])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.25, [0.9, 1.14, 0.9], 'easeOutBack'), (1.2, [0.92, 1.12, 0.92]), (s0, [1.1, 0.9, 1.1], 'easeInQuad'),
                     (s0 + 0.14, [0.9, 1.26, 0.9], 'easeOutExpo')]
            + [(round(s0 + 0.22 + 0.07 * i, 3), [0.92, 1.22, 0.92] if i % 2 else [0.88, 1.28, 0.88]) for i in range(13)]
            + [(2.7, [1, 1.06, 1])], 'lin')
    # stamping: right, left, right
    a.rot('leg_r', [(0, [0, 0, 2]), (s0 + 0.2, [0, 0, 2]), (s0 + 0.35, [-50, 0, 4], 'easeOutQuad'), (s0 + 0.45, [0, 0, 2], 'easeInQuad'),
                    (s0 + 0.85, [0, 0, 2]), (s0 + 1.0, [-50, 0, 4], 'easeOutQuad'), (s0 + 1.1, [0, 0, 2], 'easeInQuad'), (2.7, [0, 0, 2])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -2]), (s0 + 0.5, [0, 0, -2]), (s0 + 0.65, [-50, 0, -4], 'easeOutQuad'), (s0 + 0.75, [0, 0, -2], 'easeInQuad'),
                    (2.7, [0, 0, -2])], 'lin')
    a.rot('wisps', [(0, [0, 0, 0]), (0.25, [0, 0, 34]), (0.4, [0, 0, -24]), (0.6, [0, 0, 0])] + wave(s0, 2.6, 0.08, [0, 0, 30], [0, 0, -30]), 'lin')
    a.sound(s0 + 0.45, 'stomp').sound(s0 + 0.75, 'stomp').sound(s0 + 1.1, 'stomp')
    return a


def g_run():
    """0.4 s loop. After them: running flat out, arms pumping."""
    a = ghost('g_run', 0.4, True)
    lr, ll, root, _ = stepping(a, 0, 0.4, 0.4, 52, bob=1.6, sway=0)
    a.rot('leg_r', lr)
    a.rot('leg_l', ll)
    a.pos('root', root)
    a.rot('torso', [(0, [16, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-70, 0, 20]), (0.2, [40, 0, 20]), (0.4, [-70, 0, 20])])
    a.rot('arm_l', [(0, [40, 0, -20]), (0.2, [-70, 0, -20]), (0.4, [40, 0, -20])])
    return a


def g_call():
    """AUTOGRAPHS..DEFLATE (3.3 s), stopped where the chase ran out, up on his toes after them: "Oigan!" a hand cupped to his mouth and the other waving high;
    "Come back!" (1.0) both arms beckoning; "Autographs are FREE today!" (1.8) mimes signing one in the air, then jazz hands."""
    a = ghost('g_call', 3.3, 'hold')
    a.rot('leg_r', [(0, [0, 0, 2]), (0.2, [14, 0, 2], 'easeOutQuad'), (0.9, [14, 0, 2]), (1.05, [0, 0, 4]), (3.3, [0, 0, 4])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -2]), (0.2, [-22, 0, -2], 'easeOutQuad'), (0.9, [-22, 0, -2]), (1.05, [-10, 0, -4]), (3.3, [-10, 0, -4])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.2, [0, 0.8, 0], 'easeOutQuad'), (0.9, [0, 0.8, 0]), (1.1, [0, 0, 0]), (3.3, [0, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-6, 0, 8]), (0.2, [-160, 0, 30], 'easeOutBack')] + [(round(0.3 + 0.12 * i, 3), [-160, 0, 30 if i % 2 else 8]) for i in range(6)]
          + [(1.05, [-92, 0, 22], 'easeInOutSine'), (1.25, [-64, 0, 22]), (1.45, [-92, 0, 22]), (1.65, [-64, 0, 22]),
             (1.9, [-78, -24, 0], 'easeInOutSine')] + [(round(2.0 + 0.08 * i, 3), [-78 + (6 if i % 2 else -4), -24 + (6 if i % 3 else -6), 0]) for i in range(8)]
          + [(2.75, [-40, 0, 88], 'easeOutBack'), (3.3, [-40, 0, 84])], 'lin')
    a.rot('arm_l', [(0, [-6, 0, -8]), (0.2, [-128, 56, -8], 'easeOutQuad'), (0.9, [-128, 56, -8]),
                    (1.05, [-92, 0, -22], 'easeInOutSine'), (1.25, [-64, 0, -22]), (1.45, [-92, 0, -22]), (1.65, [-64, 0, -22]),
                    (1.9, [-74, 26, 0], 'easeInOutSine'), (2.6, [-74, 26, 0]), (2.75, [-40, 0, -88], 'easeOutBack'), (3.3, [-40, 0, -84])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.3, [-10, 0, 0], 'easeOutQuad'), (0.9, [-8, 0, 0]), (1.1, [14, 0, 0]), (1.7, [12, 0, 0]),
                    (1.9, [8, 0, 0]), (2.75, [-8, 0, 0], 'easeOutBack'), (3.3, [-6, 0, 0])], 'lin')
    return a


def g_slump():
    """DEFLATE..LOOKUP (1.3 s): nobody. The arms drop, the shoulders after them, the wings droop."""
    a = ghost('g_slump', 1.3, 'hold', [(0, FOLD, None), (1.3, DROOP, 'easeInOutSine')])
    a.rot('arm_r', [(0, [-40, 0, 84]), (0.5, [6, 0, 6], 'easeInQuad'), (0.7, [-2, 0, 4]), (1.3, [0, 0, 4])], 'lin')
    a.rot('arm_l', [(0, [-40, 0, -84]), (0.55, [6, 0, -6], 'easeInQuad'), (0.75, [-2, 0, -4]), (1.3, [0, 0, -4])], 'lin')
    a.rot('torso', [(0, [-6, 0, 0]), (0.6, [18, 0, 0], 'easeInOutSine'), (1.3, [20, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.6, [1.06, 0.93, 1.06], 'easeInOutSine'), (1.3, [1.06, 0.93, 1.06])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 4]), (1.3, [0, 0, 2])], 'lin')
    a.rot('leg_l', [(0, [-10, 0, -4]), (0.6, [0, 0, -2]), (1.3, [0, 0, -2])], 'lin')
    return a


def g_lookup():
    """LOOKUP..LATE (4.3 s): up at the sky for his moon. The head back, hands hanging; a long breath out (2.5 s)."""
    a = ghost('g_lookup', 4.3, 'hold', [(0, DROOP, None), (4.3, DROOP, None)])
    a.rot('torso', [(0, [20, 0, 0]), (1.0, [-30, 0, 0], 'easeInOutSine'), (2.4, [-34, 0, 4]), (3.4, [-30, 0, -3]), (4.3, [-20, 0, 0])], 'lin')
    a.scale('body', [(0, [1.06, 0.93, 1.06]), (1.0, [1, 1, 1]), (2.2, [1.03, 1.05, 1.03]), (3.0, [1.06, 0.94, 1.06], 'easeInOutSine'),
                     (4.3, [1.02, 0.99, 1.02])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 4]), (4.3, [2, 0, 6])], 'lin')
    a.rot('arm_l', [(0, [0, 0, -4]), (4.3, [2, 0, -6])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 2])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -2])], 'lin')
    return a


def g_fret():
    """0.7 s loop. "Ay, Dios mío...": scurrying on the spot, little quick steps, wringing his hands, turning this way and that."""
    a = ghost('g_fret', 0.7, True, [(0, DROOP, None), (0.35, ([0, 60, -40], [50, 50, 50]), None), (0.7, DROOP, None)])
    lr, ll, root, _ = stepping(a, 0, 0.7, 0.35, 26, bob=1.0, sway=0)
    a.rot('leg_r', lr)
    a.rot('leg_l', ll)
    a.pos('root', root)
    a.rot('root', [(0, [0, 18, 0]), (0.35, [0, -18, 0]), (0.7, [0, 18, 0])])
    a.rot('arm_r', [(0, [-58, -30, 0]), (0.175, [-66, -40, 4]), (0.35, [-58, -30, 0]), (0.525, [-66, -40, 4]), (0.7, [-58, -30, 0])])
    a.rot('arm_l', [(0, [-66, 40, -4]), (0.175, [-58, 30, 0]), (0.35, [-66, 40, -4]), (0.525, [-58, 30, 0]), (0.7, [-66, 40, -4])])
    a.rot('torso', [(0, [12, 0, 4]), (0.35, [12, 0, -4]), (0.7, [12, 0, 4])])
    return a


def g_pockets():
    """1.6 s loop. "Where did I leave the keys?": patting himself down (he is a potato: no pockets), checking under a wing, then the
    sole of his foot."""
    a = ghost('g_pockets', 1.6, True, [(0, DROOP, None), (0.6, DROOP, None), (0.75, ([0, 20, 10], [30, 50, 60]), 'easeOutQuad'),
                                       (1.0, DROOP, 'easeInQuad'), (1.6, DROOP, None)])
    a.rot('arm_r', [(0, [-20, -30, 10]), (0.12, [-8, -26, 6]), (0.24, [-20, -30, 10]), (0.36, [-8, -26, 6]),
                    (0.6, [-150, 30, 40], 'easeInOutSine'), (0.95, [-150, 30, 40]), (1.15, [30, 0, 20]), (1.4, [36, 0, 26]), (1.6, [-20, -30, 10])], 'lin')
    a.rot('arm_l', [(0, [-8, 26, -6]), (0.12, [-20, 30, -10]), (0.24, [-8, 26, -6]), (0.36, [-20, 30, -10]), (0.6, [-30, 0, -20]),
                    (1.15, [-60, 30, -10]), (1.4, [-64, 30, -10]), (1.6, [-8, 26, -6])], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.6, [6, -30, 10], 'easeInOutSine'), (0.95, [6, -30, 10]), (1.2, [40, 0, 0], 'easeInOutSine'),
                    (1.4, [42, 0, 0]), (1.6, [10, 0, 0])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -2]), (1.05, [0, 0, -2]), (1.2, [70, 0, -10], 'easeOutQuad'), (1.45, [70, 0, -10]), (1.6, [0, 0, -2])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 2]), (1.6, [0, 0, 2])], 'lin')
    a.sound(0.12, 'pat').sound(0.36, 'pat')
    return a


def g_remember():
    """REMEMBER..CORNER (3.7 s): he stops dead. A finger up. A long beat. "...Ah. Right." (1.2 s): the hand to the back of his
    head, a sheepish little laugh in the shoulders, a shrug."""
    a = ghost('g_remember', 3.7, 'hold', [(0, DROOP, None), (0.5, FOLD, 'easeOutBack'), (3.7, FOLD, None)])
    a.rot('arm_r', [(0, [-20, -30, 10]), (0.25, [-150, -24, 10], 'easeOutBack'), (1.1, [-150, -24, 10]), (1.5, [-164, 10, 64], 'easeInOutSine'),
                    (2.6, [-164, 10, 64]), (3.1, [-10, 0, 10], 'easeInOutSine'), (3.7, [-8, 0, 8])], 'lin')
    a.rot('arm_l', [(0, [-8, 26, -6]), (0.4, [-2, 0, -8], 'easeInOutSine'), (3.7, [-2, 0, -8])], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.25, [-2, 0, 0], 'easeOutQuad'), (1.1, [-2, 0, 0]), (1.5, [6, 0, -6], 'easeInOutSine'),
                    (1.7, [4, 0, -4]), (1.9, [7, 0, -6]), (2.1, [4, 0, -4]), (2.6, [6, 0, -6]), (3.1, [0, 0, 0], 'easeInOutSine'), (3.7, [0, 0, 0])], 'lin')
    a.pos('torso', [(0, [0, 0, 0]), (1.6, [0, 0, 0]), (1.7, [0, 0.5, 0]), (1.8, [0, 0, 0]), (1.9, [0, 0.5, 0]), (2.0, [0, 0, 0]), (3.7, [0, 0, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 2])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -2])], 'lin')
    return a


def g_walk():
    """0.8 s loop. Walking, the spring gone out of it."""
    a = ghost('g_walk', 0.8, True, [(0, DROOP, None), (0.8, DROOP, None)])
    lr, ll, root, tz = stepping(a, 0, 0.8, 0.8, 26, bob=0.7, sway=3)
    a.rot('leg_r', lr)
    a.rot('leg_l', ll)
    a.pos('root', root)
    a.rot('torso', [(t, [10, 0, v[2]]) for t, v in tz])
    a.rot('arm_r', [(0, [18, 0, 6]), (0.4, [-22, 0, 6]), (0.8, [18, 0, 6])])
    a.rot('arm_l', [(0, [-22, 0, -6]), (0.4, [18, 0, -6]), (0.8, [-22, 0, -6])])
    return a


def g_sigh():
    """VAN_LOOK..WALK (2.8 s): the old van. A long look; a big breath in and a sigh out that deflates him; a hand over his face."""
    a = ghost('g_sigh', 2.8, 'hold', [(0, DROOP, None), (1.2, ([0, 66, -44], [56, 56, 56]), 'easeInOutSine'), (2.8, DROOP, 'easeInOutSine')])
    a.scale('body', [(0, [1, 1, 1]), (1.0, [1.04, 1.07, 1.04], 'easeInOutSine'), (1.3, [1.04, 1.07, 1.04]), (2.2, [1.08, 0.9, 1.08], 'easeInOutSine'),
                     (2.8, [1.06, 0.92, 1.06])], 'lin')
    a.rot('torso', [(0, [4, 0, 0]), (1.0, [-8, 0, 0], 'easeInOutSine'), (1.3, [-8, 0, 0]), (2.2, [20, 0, 0], 'easeInOutSine'), (2.8, [18, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-6, 0, 8]), (1.6, [-6, 0, 8]), (2.1, [-152, -40, 0], 'easeInOutSine'), (2.8, [-150, -40, 0])], 'lin')
    a.rot('arm_l', [(0, [-6, 0, -8]), (2.8, [0, 0, -4])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 2])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -2])], 'lin')
    return a


def g_drive():
    """3.0 s loop. At the wheel of the old van, slumped: knees up, both hands on the wheel, the wings tucked small."""
    tucked = ([-24, 82, -62], [84, 84, 84])
    a = ghost('g_drive', 3.0, True, [(0, tucked, None), (3.0, tucked, None)])
    for side in ('r', 'l'):     # folded small down his back: under the van's roof
        a.scale('wing_' + side, [(0, [0.5, 0.5, 0.5])], 'lin')
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, [-84, 0, 0]), (3.0, [-84, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-64, -16, 0]), (1.5, [-60, -16, 0]), (3.0, [-64, -16, 0])])
    a.rot('arm_l', [(0, [-64, 16, 0]), (1.5, [-60, 16, 0]), (3.0, [-64, 16, 0])])
    a.rot('torso', [(0, [16, 0, 0]), (1.5, [20, 0, 2]), (3.0, [16, 0, 0])])
    a.scale('body', [(0, [1.05, 0.94, 1.05]), (1.5, [1.08, 0.91, 1.08]), (3.0, [1.05, 0.94, 1.05])])
    return a


GHOST = [g_stuck, g_pop, g_tada, g_preen, g_bow, g_glance, g_aside, g_spot, g_strut, g_stand, g_pickup, g_hold, g_read, g_outrage,
         g_run, g_call, g_slump, g_lookup, g_fret, g_pockets, g_remember, g_walk, g_sigh, g_drive]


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
    a.rot('torso', [(0, [6, 0, 0]), (1.1, [30, 0, 0]), (2.2, [6, 0, 0])])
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
    """3.0 s loop. Standing with the candle, head bowed, a sniffle now and then."""
    a = M('m_vigil', 3.0, True)
    a.rot('torso', [(0, [18, 0, 0]), (1.2, [20, 0, 1]), (1.4, [12, 0, 0]), (1.55, [20, 0, 0]), (3.0, [18, 0, 0])])
    a.pos('torso', [(0, [0, 0, 0]), (1.3, [0, 0, 0]), (1.4, [0, 0.4, 0]), (1.55, [0, 0, 0]), (3.0, [0, 0, 0])])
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
TICKET_FALL, TRACK, TICKET_LAND = 690, 736, 780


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
    """1.0 s. The photo glows: leaning in, closer, closer, up on its toes."""
    a = M('m_lean', 1.0, 'hold')
    a.rot('torso', [(0, [14, 0, 0]), (1.0, [30, 0, 0], 'easeInOutSine')], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (1.0, [0, 0.8, -1.2], 'easeInOutSine')], 'lin')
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


def m_quake():
    """0.3 s loop. Frozen, shaking like a leaf: fists to the mouth, knees knocking."""
    a = M('m_quake', 0.3, True)
    a.pos('root', [(0, [0.3, 0, 0]), (0.075, [-0.3, 0, 0]), (0.15, [0.3, 0, 0]), (0.225, [-0.3, 0, 0]), (0.3, [0.3, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-138, -24, 0]), (0.15, [-132, -20, 0]), (0.3, [-138, -24, 0])], 'lin')
    a.rot('arm_l', [(0, [-132, 20, 0]), (0.15, [-138, 24, 0]), (0.3, [-132, 20, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, -10]), (0.15, [0, 0, 2]), (0.3, [0, 0, -10])], 'lin')
    a.rot('leg_l', [(0, [0, 0, 10]), (0.15, [0, 0, -2]), (0.3, [0, 0, 10])], 'lin')
    a.rot('torso', [(0, [-6, 0, 0])], 'lin')
    return a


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


MOURN = [m_walk, m_weep, m_place, m_snack, m_drape, m_flagsob, m_rock, m_howl, m_kneelhowl, m_dab, m_honk, m_flail, m_procession,
         m_vigil, m_freeze, m_track, m_lean, m_jump, m_quake, m_leap, m_held, m_hold, m_faint, m_plop, m_flee, m_wake]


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


if __name__ == '__main__':
    print(write('papon_finale', GHOST, 'animation.papon_finale.'))
    print(write('papon_mourner', MOURN + [candle(fn) for fn in MOURN], 'animation.papon_mourner.'))
